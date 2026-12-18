// Jam local en Android: levantar el servidor del anfitrión,
// detectar la IP correcta de la red local y unir invitados.
//
// Descubrimiento «Cerca de ti» por broadcast UDP propio
// (LocalJamDiscovery): el invitado ve la sala en la app y
// solo teclea el código de confirmación de 4 cifras de la
// pantalla del anfitrión; nadie busca IP ni puerto. El
// código/QR queda de respaldo (cámara del sistema, sin
// permiso de cámara en la app) y lleva la confirmación
// incluida. NSD/mDNS se descartó: en hotspot y routers
// caseros el multicast se filtra en muchos Android.
package com.aural.player.radio

import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import androidx.core.content.ContextCompat
import com.aural.player.shared.LOCAL_JAM_DEFAULT_PORT
import com.aural.player.shared.LocalJamInvite
import com.aural.player.shared.LocalJamHostTransport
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
    private var announcer: LocalJamAnnouncer? = null
    /** Código de la sala que este teléfono anuncia, si es
     *  anfitrión: su propio «Cerca de ti» nunca la enseña. */
    var hostingCode: String? = null
        private set
    private var controllerRef: WeakReference<RadioJamController>? =
        null
    private var appContext: Context? = null

    val isRunning: Boolean get() = server != null

    /**
     * Crea la Jam local: detecta la IP de WiFi/hotspot, levanta
     * el servidor con el anfitrión ya registrado como
     * participante y entra en su sala en proceso, sin socket
     * contra sí mismo (lógica Zapya/ShareMe). Solo los
     * invitados se unen por red. Los errores salen como aviso
     * con salida, nunca en silencio.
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
        stopHosting()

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
        // Identidad efimera de ESTA sala: el id publico va
        // al servidor local y el secreto se queda en el
        // controlador, nunca en preferencias.
        val hostClientId = controller.prepareLocalHostIdentity()
        // La invitación enseñada se reconstruye cuando el
        // código de confirmación rota (puerto ya conocido).
        var boundPort = 0
        lateinit var newServer: LocalJamServer
        newServer = LocalJamServer(
            roomCode = code,
            roomName = roomName,
            mode = mode,
            hostClientId = hostClientId,
            hostName = name,
            hostAvatar = controller.profileAvatarDataUrl(),
            onHostEnvelope = { text ->
                controller.receiveLocalHostEnvelope(text)
            },
            onRoomEnded = {
                // El anfitrión salió: fuera anuncio,
                // notificación y servidor. Solo si este
                // servidor sigue siendo el vigente: el fin
                // tardío de una sala anterior no apaga la
                // nueva.
                if (server === newServer) stopHosting()
            },
            onPinChanged = { pin ->
                if (boundPort != 0) {
                    controller.updateLocalInviteText(
                        LocalJamInvite(
                            lanIp, boundPort, code, pin,
                            fingerprint =
                                newServer.hostFingerprint
                        ).typedText
                    )
                }
            }
        )
        val port = try {
            // Solo la IP local: el anfitrión ya no entra por
            // loopback y nadie más debe poder hablar con el
            // servidor desde dentro del teléfono.
            newServer.start(
                bindAddresses = listOf(
                    InetAddress.getByName(lanIp)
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
        hostingCode = code
        boundPort = port
        val invite = LocalJamInvite(
            lanIp, port, code, newServer.confirmationPin(),
            fingerprint = newServer.hostFingerprint
        )
        // Anuncio «Cerca de ti» mientras la sala viva: sin
        // código de confirmación, solo sala/anfitrión/oyentes.
        announcer = LocalJamAnnouncer(
            context = app,
            code = code,
            port = port,
            fingerprint = newServer.hostFingerprint,
            info = { newServer.announcementInfo() }
        ).also { it.start() }
        startService(app, code)
        // Si la sesión del anfitrión termina, servidor,
        // anuncio y notificación se apagan con ella. Solo si
        // este servidor sigue vigente (una sala nueva no se
        // apaga por el fin de la anterior).
        controller.onLocalSessionEnded = {
            if (server === newServer) stopHosting()
        }
        controller.createLocalRoom(
            transport = LocalJamHostTransport { text ->
                newServer.hostSend(text)
            },
            code = code,
            roomName = roomName,
            mode = mode,
            name = name,
            inviteText = invite.typedText,
            fingerprint = newServer.hostFingerprint
        )
        // Ya dentro como anfitrión: el servidor entrega el
        // sync inicial en proceso, sin pasar por la red.
        newServer.attachHost()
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
                        "Mejor toca la sala en «Cerca de " +
                        "ti» y teclea el código de " +
                        "confirmación del anfitrión, o " +
                        "escanea su QR con la cámara."
                } else {
                    "Esa no es una invitación local. " +
                        "Toca la sala en «Cerca de ti» o " +
                        "escanea el QR del anfitrión."
                }
            )
            return
        }
        controller.onLocalSessionEnded = null
        controller.joinLocalRoom(
            wsUrl = invite.wsUrl,
            code = invite.code,
            name = name,
            inviteText = invite.typedText,
            pin = invite.pin,
            fingerprint = invite.fingerprint
        )
    }

    /**
     * Unirse a una sala vista en «Cerca de ti»: la app ya
     * sabe IP/puerto/código por el anuncio; la persona solo
     * tecleó el código de confirmación del anfitrión.
     */
    fun joinNearby(
        controller: RadioJamController,
        room: com.aural.player.shared.LocalJamNearbyRoom,
        pin: String,
        name: String
    ) {
        val invite = LocalJamInvite(
            room.host, room.port, room.code,
            pin.trim().takeIf { it.isNotEmpty() },
            fingerprint = room.fingerprint
        )
        controller.onLocalSessionEnded = null
        controller.joinLocalRoom(
            wsUrl = invite.wsUrl,
            code = invite.code,
            name = name,
            inviteText = invite.typedText,
            pin = invite.pin,
            fingerprint = room.fingerprint
        )
    }

    /**
     * Apaga todo lo del anfitrión: anuncio «Cerca de ti»,
     * servidor (avisando a los invitados fuera del hilo
     * principal, que closeRoom espera un respiro) y
     * notificación. Idempotente.
     */
    private fun stopHosting() {
        announcer?.stop()
        announcer = null
        hostingCode = null
        val oldServer = server
        server = null
        if (oldServer != null) {
            Thread { oldServer.closeRoom() }.start()
        }
        appContext?.let { stopService(it) }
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
            stopHosting()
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
