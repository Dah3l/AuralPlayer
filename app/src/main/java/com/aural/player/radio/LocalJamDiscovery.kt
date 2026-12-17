// Jam local «Cerca de ti»: descubrimiento automático en la
// red local por broadcast UDP propio.
//
// Decisión (2026-12-15, pedido de Dahel: nada de buscar IP ni
// puerto): broadcast UDP en vez de NSD/mDNS. En hotspot del
// propio teléfono y en routers caseros el multicast mDNS se
// filtra o se duerme en muchos Android; el broadcast a
// 255.255.255.255 y al broadcast de la subred atraviesa la
// misma WiFi/hotspot donde luego va el WebSocket, sin
// dependencias ni permiso de ubicación. El anuncio es texto
// mínimo (ver encodeLocalJamAnnouncement en shared): sala,
// anfitrión y oyentes; nunca el código de confirmación, que
// se teclea aparte y valida el servidor del anfitrión. La IP
// de la sala sale del paquete recibido, no del contenido.
package com.aural.player.radio

import android.content.Context
import android.net.wifi.WifiManager
import com.aural.player.shared.LOCAL_JAM_DISCOVERY_PORT
import com.aural.player.shared.LocalJamNearbyRoom
import com.aural.player.shared.decodeLocalJamAnnouncement
import com.aural.player.shared.encodeLocalJamAnnouncement
import com.aural.player.shared.isPrivateLanIpv4
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InterfaceAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Cada cuánto anuncia el anfitrión y cuándo caduca una
 *  sala vista si deja de anunciar (cerró o se fue). */
private const val ANNOUNCE_INTERVAL_MS = 2_000L
private const val NEARBY_TTL_MS = 7_000L

private fun acquireMulticastLock(
    context: Context,
    tag: String
): WifiManager.MulticastLock? = runCatching {
    val wifi = context.applicationContext
        .getSystemService(Context.WIFI_SERVICE) as? WifiManager
    wifi?.createMulticastLock(tag)?.apply {
        setReferenceCounted(false)
        acquire()
    }
}.getOrNull()

private fun releaseMulticastLock(
    lock: WifiManager.MulticastLock?
) {
    runCatching {
        if (lock?.isHeld == true) lock.release()
    }
}

/** Broadcasts alcanzables: el global y el de cada subred
 *  privada activa (algunos hotspots solo dejan pasar uno). */
private fun broadcastAddresses(): List<InetAddress> {
    val result = linkedSetOf<InetAddress>()
    runCatching {
        result.add(InetAddress.getByName("255.255.255.255"))
    }
    runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces()
        while (interfaces.hasMoreElements()) {
            val networkInterface = interfaces.nextElement()
            if (!networkInterface.isUp ||
                networkInterface.isLoopback
            ) {
                continue
            }
            for (address: InterfaceAddress in
                networkInterface.interfaceAddresses) {
                val broadcast = address.broadcast ?: continue
                val ip = broadcast.hostAddress ?: continue
                if (isPrivateLanIpv4(ip) ||
                    ip == "255.255.255.255"
                ) {
                    result.add(broadcast)
                }
            }
        }
    }
    return result.toList()
}

/**
 * Anunciante del anfitrión: repite el anuncio mientras la
 * sala vive. [info] se lee en cada envío para que nombre y
 * oyentes vayan al día sin reiniciar nada.
 */
class LocalJamAnnouncer(
    private val context: Context,
    private val code: String,
    private val port: Int,
    /** Huella efimera del anfitrion de esta sala. */
    private val fingerprint: String? = null,
    private val info: () -> Triple<String, String, Int>
) {
    @Volatile
    private var running = false
    private var socket: DatagramSocket? = null
    private var lock: WifiManager.MulticastLock? = null

    fun start() {
        if (running) return
        running = true
        lock = acquireMulticastLock(context, "aural-jam-local")
        thread(name = "jam-local-announce", isDaemon = true) {
            val udp = try {
                DatagramSocket().apply { broadcast = true }
            } catch (_: Exception) {
                running = false
                return@thread
            }
            socket = udp
            while (running) {
                runCatching {
                    val (roomName, hostName, listeners) = info()
                    val text = encodeLocalJamAnnouncement(
                        code, port, roomName, hostName,
                        listeners, fingerprint
                    )
                    val bytes = text.toByteArray(Charsets.UTF_8)
                    for (target in broadcastAddresses()) {
                        runCatching {
                            udp.send(
                                DatagramPacket(
                                    bytes, bytes.size, target,
                                    LOCAL_JAM_DISCOVERY_PORT
                                )
                            )
                        }
                    }
                }
                try {
                    Thread.sleep(ANNOUNCE_INTERVAL_MS)
                } catch (_: InterruptedException) {
                    break
                }
            }
            runCatching { udp.close() }
        }
    }

    fun stop() {
        running = false
        runCatching { socket?.close() }
        socket = null
        releaseMulticastLock(lock)
        lock = null
    }
}

/**
 * Escucha de salas cercanas mientras el lobby está abierto.
 * Una sala que deja de anunciar caduca sola en unos
 * segundos; nada se guarda al salir de la pantalla.
 */
class LocalJamNearbyScanner(
    private val context: Context
) {
    private val _rooms =
        MutableStateFlow<List<LocalJamNearbyRoom>>(emptyList())
    val rooms: StateFlow<List<LocalJamNearbyRoom>> =
        _rooms.asStateFlow()

    @Volatile
    private var running = false
    private var socket: DatagramSocket? = null
    private var lock: WifiManager.MulticastLock? = null
    private val seen =
        mutableMapOf<String, Pair<LocalJamNearbyRoom, Long>>()

    fun start() {
        if (running) return
        running = true
        lock = acquireMulticastLock(context, "aural-jam-nearby")
        thread(name = "jam-local-nearby", isDaemon = true) {
            val udp = try {
                DatagramSocket(LOCAL_JAM_DISCOVERY_PORT).apply {
                    broadcast = true
                    reuseAddress = true
                    soTimeout = 1_000
                }
            } catch (_: Exception) {
                // Puerto ocupado u otro fallo: el lobby sigue
                // con QR/código tecleado, sin romper nada.
                running = false
                return@thread
            }
            socket = udp
            val buffer = ByteArray(512)
            while (running) {
                try {
                    val packet = DatagramPacket(
                        buffer, buffer.size
                    )
                    udp.receive(packet)
                    val from = packet.address?.hostAddress
                        ?: continue
                    val text = String(
                        packet.data, packet.offset,
                        packet.length, Charsets.UTF_8
                    )
                    val room = decodeLocalJamAnnouncement(
                        text, from
                    ) ?: continue
                    synchronized(seen) {
                        // Tope anti-DoS: anuncios falsos en
                        // rafaga no hacen crecer el mapa.
                        if (room.key in seen ||
                            seen.size < 64
                        ) {
                            seen[room.key] = room to
                                android.os.SystemClock
                                    .elapsedRealtime()
                        }
                        publishLocked()
                    }
                } catch (_: SocketTimeoutException) {
                    synchronized(seen) { publishLocked() }
                } catch (_: Exception) {
                    if (!running) break
                    synchronized(seen) { publishLocked() }
                }
            }
            runCatching { udp.close() }
        }
    }

    private fun publishLocked() {
        val now = android.os.SystemClock.elapsedRealtime()
        seen.entries.removeAll { now - it.value.second > NEARBY_TTL_MS }
        _rooms.value = seen.values.map { it.first }
            .sortedBy { it.roomName.lowercase() }
    }

    fun stop() {
        running = false
        runCatching { socket?.close() }
        socket = null
        releaseMulticastLock(lock)
        lock = null
        synchronized(seen) {
            seen.clear()
            _rooms.value = emptyList()
        }
    }
}
