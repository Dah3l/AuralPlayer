// Jam local en Android: levantar el servidor del anfitrión,
// detectar la IP correcta de la red local y unir invitados.
//
// NSD/mDNS queda fuera de v1 a propósito: muchos routers lo
// filtran y en teléfonos viejos da guerra; el código/QR (con
// escaneo por la cámara del sistema, sin permiso de cámara en
// la app) funciona igual en WiFi compartida y en hotspot.
// Si algún día sale limpio, «Salas cerca de ti» se añade encima
// de esta misma invitación sin cambiar el protocolo.
package com.aural.player.radio

import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import androidx.core.content.ContextCompat
import com.aural.player.shared.LOCAL_JAM_DEFAULT_PORT
import com.aural.player.shared.LocalJamInvite
import com.aural.player.shared.RadioJamController
import com.aural.player.shared.isPrivateLanIpv4
import com.aural.player.shared.looksLikeLocalJamInvite
import com.aural.player.shared.parseLocalJamInvite
import java.lang.ref.WeakReference
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.security.SecureRandom

/**
 * Dueño del servidor local mientras la sala vive. El servicio
 * en primer plano ([LocalJamService]) es solo la notificación
 * «Jam local activa» con cerrar sala; el servidor vive en el
 * proceso, igual que el reproductor.
 */
object LocalJamHost {

    private var server: LocalJamServer? = null
    private var controllerRef: WeakReference<RadioJamController>? =
        null
    private var appContext: Context? = null

    val isRunning: Boolean get() = server != null

    /**
     * Crea la Jam local: detecta la IP de WiFi/hotspot, levanta
     * el servidor y entra como anfitrión por loopback con el
     * mismo controlador de siempre. Los errores salen como
     * aviso con salida, nunca en silencio.
     */
    fun create(
        context: Context,
        controller: RadioJamController,
        roomName: String,
        mode: String,
        name: String
    ) {
        val app = context.applicationContext
        appContext = app
        controllerRef = WeakReference(controller)
        // Una sala local anterior que quedara viva se cierra
        // antes de abrir otra (nunca dos servidores).
        server?.closeRoom()
        server = null

        val lanIp = detectLanIpv4(app)
        if (lanIp == null) {
            controller.setNotice(
                "No se encontró una red local. Activa la WiFi " +
                    "(misma red que tus invitados) o crea un " +
                    "punto de acceso y vuelve a intentarlo."
            )
            return
        }
        val code = generateRoomCode()
        val newServer = LocalJamServer(
            roomCode = code,
            roomName = roomName,
            mode = mode,
            onRoomEnded = {
                // El anfitrión salió o no reentró: fuera
                // notificación y servidor.
                server = null
                appContext?.let { stopService(it) }
            }
        )
        val port = try {
            newServer.start(
                bindAddresses = listOf(
                    InetAddress.getByName(lanIp),
                    InetAddress.getLoopbackAddress()
                ),
                preferredPort = LOCAL_JAM_DEFAULT_PORT
            )
        } catch (_: Exception) {
            controller.setNotice(
                "No se pudo abrir la sala local en este " +
                    "teléfono. Revisa que la WiFi o el punto " +
                    "de acceso estén activos e inténtalo " +
                    "de nuevo."
            )
            return
        }
        server = newServer
        val invite = LocalJamInvite(lanIp, port, code)
        startService(app, code)
        controller.createLocalRoom(
            wsUrl = "ws://127.0.0.1:$port/ws",
            code = code,
            roomName = roomName,
            mode = mode,
            name = name,
            inviteText = invite.typedText
        )
    }

    /**
     * Une a una Jam local desde la invitación tecleada, pegada
     * o escaneada con la cámara del sistema.
     */
    fun join(
        controller: RadioJamController,
        inviteText: String,
        name: String
    ) {
        val invite = parseLocalJamInvite(inviteText)
        if (invite == null) {
            controller.setNotice(
                if (looksLikeLocalJamInvite(inviteText)) {
                    "Esa invitación local no se entiende. " +
                        "Copia tal cual lo que enseña el " +
                        "anfitrión: IP:puerto y código, " +
                        "por ejemplo 192.168.1.5:47821 ABC123."
                } else {
                    "En Jam local el código solo no basta: " +
                        "hace falta la IP del anfitrión. " +
                        "Teclea lo que enseña su pantalla " +
                        "(IP:puerto y código) o escanea su " +
                        "QR con la cámara."
                }
            )
            return
        }
        controller.joinLocalRoom(
            wsUrl = invite.wsUrl,
            code = invite.code,
            name = name,
            inviteText = invite.typedText
        )
    }

    /** «Cerrar sala» de la notificación del anfitrión. */
    fun closeFromNotification(context: Context) {
        appContext = context.applicationContext
        val controller = controllerRef?.get()
        if (controller != null &&
            controller.state.value.isLocal &&
            controller.state.value.isHost
        ) {
            // Salir como anfitrión cierra la sala para todos
            // (el servidor avisa a los invitados y se apaga).
            controller.leaveRoom()
        } else {
            server?.closeRoom()
            server = null
        }
        stopService(context)
    }

    private fun startService(context: Context, code: String) {
        val intent = Intent(context, LocalJamService::class.java)
            .putExtra(LocalJamService.EXTRA_ROOM_CODE, code)
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private fun stopService(context: Context) {
        runCatching {
            context.stopService(
                Intent(context, LocalJamService::class.java)
            )
        }
    }

    /** Código de sala con el alfabeto del servidor (sin
     *  caracteres que se confunden al dictarlo). */
    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return (1..6).map {
            alphabet[random.nextInt(alphabet.length)]
        }.joinToString("")
    }

    /**
     * IP IPv4 de la red local donde los invitados pueden
     * llegar: la del punto de acceso si este teléfono es el
     * hotspot (su IP de pasarela, p. ej. 192.168.43.1) o la
     * de la WiFi compartida. Nunca datos móviles (rmnet y
     * familia) ni VPN (tun): esas interfaces se descartan por
     * nombre y solo se aceptan direcciones privadas.
     */
    fun detectLanIpv4(context: Context): String? {
        class Candidate(val ip: String, val score: Int)

        val candidates = mutableListOf<Candidate>()
        fun consider(ip: String, interfaceName: String) {
            if (!isPrivateLanIpv4(ip)) return
            val name = interfaceName.lowercase()
            val excluded = listOf(
                "rmnet", "ccmni", "tun", "ppp", "dummy",
                "ip6tnl", "sit", "clat", "vpn", "lo"
            ).any { name.startsWith(it) }
            if (excluded) return
            var score = when {
                name.startsWith("ap") ||
                    name.startsWith("swlan") -> 100
                name.startsWith("wlan") -> 90
                name.startsWith("eth") -> 80
                name.startsWith("rndis") -> 70
                else -> 10
            }
            if (ip.startsWith("192.168.43.")) score += 20
            if (ip.startsWith("192.168.")) score += 10
            candidates.add(Candidate(ip, score))
        }

        runCatching {
            val interfaces = NetworkInterface
                .getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (!networkInterface.isUp ||
                    networkInterface.isLoopback
                ) {
                    continue
                }
                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (address is Inet4Address) {
                        consider(
                            address.hostAddress ?: continue,
                            networkInterface.name ?: ""
                        )
                    }
                }
            }
        }
        // Respaldo WiFi clásico: la IP que el sistema asignó
        // a la conexión WiFi actual (permiso normal
        // ACCESS_WIFI_STATE, sin prompt).
        runCatching {
            val wifi = context.applicationContext
                .getSystemService(Context.WIFI_SERVICE)
                as? WifiManager
            @Suppress("DEPRECATION")
            val ipInt = wifi?.connectionInfo?.ipAddress ?: 0
            if (ipInt != 0) {
                val ip = listOf(
                    ipInt and 0xFF,
                    ipInt shr 8 and 0xFF,
                    ipInt shr 16 and 0xFF,
                    ipInt shr 24 and 0xFF
                ).joinToString(".")
                consider(ip, "wlan0")
            }
        }
        return candidates.maxByOrNull { it.score }?.ip
    }
}
