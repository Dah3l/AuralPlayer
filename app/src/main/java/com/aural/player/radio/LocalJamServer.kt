// Jam local: servidor de UNA sala Jam en el teléfono anfitrión.
//
// DECISIÓN DE TRANSPORTE (escrita aquí como pide la instrucción):
// WebSocket RFC 6455 propio sobre java.net.ServerSocket, sin
// dependencias nuevas. Ktor servidor CIO 3.6.1 (ktor-server-core
// + ktor-server-cio + ktor-server-websockets + ktor-network)
// metería varios cientos de KB/más de un MB en el APK —con la
// minificación apagada en release entra entero— y un motor de
// selectores pensado para servidores, para hablar JSON de texto
// con unos pocos teléfonos en la misma WiFi. Una librería mínima
// tipo Java-WebSocket sería otra dependencia que auditar. El
// protocolo que hace falta es pequeño y conocido: handshake
// HTTP, frames de texto con máscara de cliente, fragmentación,
// ping/pong y close. Eso es lo que hay aquí, con topes de tamaño
// y de conexiones, y cero peso en el APK. El cliente sigue
// siendo el RadioJamController de siempre (Ktor cliente),
// apuntando a ws://IP:puerto/ws: mismo protocolo, mismo camino.
//
// La lógica de sala replica la sala privada del servidor
// Cloudflare (aural-radio-server): create/join, sync_state y
// sync_playback con revisiones, cola, chat efímero con reply y
// typing, cooldowns, cuenta atrás y arranque sincronizado
// esperando listos con tope. Fuera de local v1: estaciones,
// listas DJ, historial persistente, ADMIN_KEY y moderación.
// El reloj del anfitrión es la referencia: server_time_ms sale
// del reloj monotónico (elapsedRealtime) de este teléfono,
// nunca del de pared: la hora puesta en el equipo ni un salto
// de reloj mueven la sala. Solo el sello de chat va en pared,
// para pintar/ordenar, y nunca sincroniza nada.
//
// Diferencias deliberadas con internet:
// - Solo hay UNA sala y vive lo que vive este proceso: si el
//   anfitrión cierra o la app muere, la sala termina y los
//   invitados reciben room_closed (o se les cae el socket y su
//   presupuesto de reconexión los saca con aviso).
// - El anfitrión NO se conecta a su propio servidor por red
//   (lógica Zapya/ShareMe): es un participante registrado al
//   crear la sala y habla con el servidor en proceso, por
//   callback en memoria. Solo el invitado descubre la sala y
//   se une por WebSocket. Así el anfitrión entra al instante
//   aunque una VPN bloquee hasta la conexión a 127.0.0.1, y
//   nadie de la red puede quedarse con su rol: create_room
//   por socket se rechaza siempre.
// - El anfitrión no se traspasa (es este teléfono); sí puede
//   nombrar co-anfitrión para mandar la reproducción.
// - Se escucha solo en la IP de la red local, nunca en
//   loopback ni en la interfaz de datos móviles.
// - Entrar exige el código de confirmación de 4 cifras que
//   enseña la pantalla del anfitrión (local_pin en join_room,
//   solo local; internet no lo conoce). El anuncio «Cerca de
//   ti» nunca lo lleva. Rota al entrar un invitado nuevo y
//   cada 10 min; quien ya entró reconecta por su identidad
//   sin volver a teclearlo. Intentos fallidos por IP: 5 y
//   bloqueo de 2 min, para que la WiFi compartida no sea
//   una puerta abierta ni un campo de fuerza bruta.
package com.aural.player.radio

import com.aural.player.shared.isValidLocalJamAudioUrl
import com.aural.player.shared.localJamPinProof
import com.aural.player.shared.validJamCoverUrl
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.Semaphore
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

// Constantes espejo del servidor Cloudflare (sala privada).
private const val LOCAL_MAX_NAME = 40
private const val LOCAL_MAX_ROOM_NAME = 60
private const val LOCAL_MAX_CHAT_TEXT = 500
private const val LOCAL_CHAT_RING_LIMIT = 50
private const val LOCAL_TYPING_TTL_MS = 4_000L
private const val LOCAL_TYPING_MIN_INTERVAL_MS = 2_000L
private const val LOCAL_QUEUE_LIMIT = 100
private const val LOCAL_MAX_MESSAGE_BYTES = 262_144
private const val LOCAL_CHAT_COOLDOWN_MS = 1_200L
// Cooldown corto: el servidor es el teléfono anfitrión en
// LAN y la puerta del cliente ya serializa a 120 ms; con
// 700 ms un álbum entero tardaría medio minuto en entrar.
private const val LOCAL_PLAYBACK_COOLDOWN_MS = 100L
private const val LOCAL_TRACK_COUNTDOWN_MS = 1_000L
private const val LOCAL_PENDING_MANUAL_MS = 8_000L
private const val LOCAL_PENDING_AUTO_MS = 4_000L
// Mini-cuenta de suelta en LAN: 500 ms basta para que el
// sync llegue y ambos programen el play en el mismo
// instante del reloj del anfitrión.
private const val LOCAL_PENDING_RELEASE_COUNTDOWN_MS = 500L
private const val LOCAL_MAX_CONNECTIONS = 32
/** Pendientes desde accept() (handshake incluido). */
private const val LOCAL_MAX_PENDING = 16
/** Conexiones (pendientes + dentro) por IP. */
private const val LOCAL_MAX_PER_IP = 6
/** Handshake HTTP/WS: corto, nadie tarda 10 min en eso. */
private const val LOCAL_HANDSHAKE_TIMEOUT_MS = 5_000
/** Escritura bloqueada más de esto: socket fuera. */
private const val LOCAL_WRITE_TIMEOUT_MS = 10_000L
/** Confirmación de entrada: vigencia e intentos por IP. */
private const val LOCAL_PIN_TTL_MS = 10 * 60_000L
private const val LOCAL_PIN_MAX_FAILURES = 5
private const val LOCAL_PIN_LOCK_MS = 2 * 60_000L

/**
 * Servidor Jam local de una sala. [onRoomEnded] se llama una
 * sola vez cuando la sala termina por sí misma (el
 * anfitrión sale), para que la capa Android
 * apague el servicio en primer plano.
 */
class LocalJamServer(
    val roomCode: String,
    roomName: String,
    mode: String,
    /** Identidad y nombre del anfitrión: queda registrado
     *  como participante desde el arranque, sin socket. */
    private val hostClientId: String,
    private val hostName: String,
    /** Foto chica del anfitrión (data URL) o null. */
    private val hostAvatar: String? = null,
    /** Sobres del servidor para el anfitrión, en orden y en
     *  un hilo propio: el controlador los procesa igual que
     *  si llegaran por WebSocket, pero sin red de por medio. */
    private val onHostEnvelope: (String) -> Unit,
    private val onRoomEnded: () -> Unit,
    /** El código de confirmación rotó: la capa Android
     *  refresca la invitación/QR que enseña el anfitrión. */
    private val onPinChanged: (String) -> Unit = {}
) {
    private val lock = Any()
    private val scheduler: ScheduledExecutorService =
        Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(runnable, "jam-local-scheduler").apply {
                isDaemon = true
            }
        }

    @Volatile
    private var running = false
    private var endedNotified = false
    private val serverSockets = mutableListOf<ServerSocket>()
    private val connections = mutableSetOf<ClientConnection>()
    /**
     * Topes anti-DoS local: las pendientes cuentan desde
     * accept() (antes el handshake no contaba y un hilo
     * por socket sin tope dejaba agotar hilos/memoria
     * desde la WiFi), pool acotado de lectores, límite
     * por IP y escritores acotados por el mismo tope de
     * conexiones.
     */
    private var pendingCount = 0
    private val pendingByIp = mutableMapOf<String, Int>()
    private val connectionSlots =
        Semaphore(LOCAL_MAX_CONNECTIONS)
    private val readerPool = ThreadPoolExecutor(
        4, LOCAL_MAX_CONNECTIONS, 30L, TimeUnit.SECONDS,
        LinkedBlockingQueue(LOCAL_MAX_PENDING)
    ) { runnable ->
        Thread(runnable, "jam-local-client").apply {
            isDaemon = true
        }
    }
    private var alarmFuture: ScheduledFuture<*>? = null
    /** Participante anfitrión en proceso (sin socket). */
    private var hostConnection: ClientConnection? = null
    private var hostAttached = false
    /** Cierre ya en marcha: avisar/apagar una sola vez. */
    private var ending = false

    /** Puerto real en escucha (tras [start]). */
    @Volatile
    var port: Int = 0
        private set

    // --- Estado de la sala (todo bajo [lock]) ---
    private var roomName: String = cleanString(
        roomName, LOCAL_MAX_ROOM_NAME
    ).ifBlank { "Sala $roomCode" }
    private var mode: String =
        if (mode == "host_only") "host_only" else "collaborative"
    private var hostId: String? = null
    private var cohostId: String? = null

    private var track: JSONObject? = null
    private var isPlaying = false
    private var basePositionMs = 0L
    private var anchorServerTimeMs = nowMs()
    private var startsAtMs = 0L
    private var revision = 0L
    /** Ancla real del anfitrión (sync_anchor): su posición
     *  de verdad, para que el invitado se alinee a ella y
     *  no a la línea teórica. Null sin ancla fresca. */
    private var syncAnchor: JSONObject? = null
    private var lastAnchorAtMs = 0L
    private val queue = mutableListOf<JSONObject>()

    private class PendingStart(
        val startId: String,
        val videoId: String,
        val deadlineMs: Long,
        val kind: String,
        val expectedIds: MutableList<String>,
        val readyIds: MutableList<String> = mutableListOf(),
        val failedIds: MutableList<String> = mutableListOf()
    )

    private var pendingStart: PendingStart? = null
    private val chatRing = mutableListOf<JSONObject>()
    private var chatSeq = 0L
    private val chatByClientMsg = mutableMapOf<String, JSONObject>()
    private val typingUsers =
        mutableMapOf<String, Pair<String, Long>>()

    // --- Confirmación de entrada (bajo [lock]) ---
    private val pinRandom = SecureRandom()
    private var currentPin: String = generatePin()
    private var pinExpiresAtMs: Long = nowMs() + LOCAL_PIN_TTL_MS
    private var pinFuture: ScheduledFuture<*>? = null
    /** Equipos que ya confirmaron una vez: reconectan sin
     *  código aunque haya rotado para la siguiente persona. */
    private val authorizedClientIds = mutableSetOf<String>()
    /**
     * Hash SHA-256 del reconnect_token por client_id
     * efímero. El token en claro nunca se guarda: con
     * solo el id público (que se difunde en la lista de
     * participantes) nadie puede suplantar a un invitado
     * o co-anfitrión ni reconectar en su nombre.
     */
    private val tokenHashByClientId =
        mutableMapOf<String, String>()
    /**
     * Secreto efímero de ESTA sala y su huella pública:
     * la huella va en el anuncio UDP y en el QR para que
     * el invitado compare con la pantalla del anfitrión
     * antes de teclear el PIN, y el desafío de entrada
     * la trae para atar la prueba del PIN a este
     * anfitrión y a esta conexión.
     */
    private val roomSecretHex: String = run {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        bytes.joinToString("") { "%02x".format(it) }
    }
    val hostFingerprint: String =
        sha256Hex("aural-jam-host-v1|$roomSecretHex")
            .take(32)
    /** Desafío vigente por conexión (nonce de un uso). */
    private val challengeByConnection =
        mutableMapOf<ClientConnection, String>()

    // Expulsados de esta sala: su identidad no reentra
    // mientras la sala viva, ni con el código nuevo.
    private val kickedClientIds = mutableSetOf<String>()
    /** IP -> (fallos seguidos, bloqueada hasta). */
    private val pinFailures =
        mutableMapOf<String, Pair<Int, Long>>()

    private fun generatePin(): String =
        "%04d".format(pinRandom.nextInt(10_000))

    private fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /** Comparación sin atajo por primer byte distinto. */
    private fun constantTimeEquals(
        a: String,
        b: String
    ): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    private fun randomHex(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        pinRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /** Código vigente para enseñar en la pantalla anfitriona. */
    fun confirmationPin(): String = synchronized(lock) {
        rotatePinIfExpiredLocked()
        currentPin
    }

    private fun rotatePinIfExpiredLocked() {
        if (nowMs() >= pinExpiresAtMs) rotatePinLocked()
    }

    private fun rotatePinLocked() {
        var next = generatePin()
        while (next == currentPin) next = generatePin()
        currentPin = next
        pinExpiresAtMs = nowMs() + LOCAL_PIN_TTL_MS
        runCatching { onPinChanged(currentPin) }
    }

    /**
     * Registra al anfitrión como participante (bajo [lock]):
     * presente en la lista, en el anuncio y en la espera de
     * arranque desde el primer momento, sin conexión fantasma
     * que pueda caerse. Idempotente.
     */
    private fun ensureHostConnectionLocked(): ClientConnection {
        hostConnection?.let { return it }
        val clientId = validClientId(hostClientId)
        hostId = clientId
        authorizedClientIds.add(clientId)
        val conn = ClientConnection(
            socket = null,
            input = null,
            output = null,
            queryRoom = roomCode,
            queryCreate = false,
            deliverText = onHostEnvelope
        )
        conn.joined = true
        conn.clientId = clientId
        conn.name = cleanName(hostName)
        conn.avatar = cleanAvatar(hostAvatar)
        conn.joinedAtMs = nowMs()
        connections.add(conn)
        hostConnection = conn
        conn.startWriter()
        return conn
    }

    /**
     * El controlador anfitrión ya está escuchando: se le
     * entrega room_created + sync_state en proceso, igual que
     * antes le llegaban por el socket loopback, pero sin red.
     * La capa Android lo llama justo tras crear la sesión en
     * el controlador, para que ningún sobre se pierda.
     */
    fun attachHost() {
        synchronized(lock) {
            if (!running) return
            val conn = ensureHostConnectionLocked()
            if (hostAttached) {
                send(conn, "sync_state", syncStatePayload(conn))
                return
            }
            hostAttached = true
            send(
                conn, "room_created",
                JSONObject()
                    .put("code", roomCode)
                    .put("room", roomPayload())
            )
            send(conn, "sync_state", syncStatePayload(conn))
            broadcastUserJoined(conn)
        }
    }

    /**
     * Entrada en proceso del anfitrión: sus mensajes
     * (playback_action, queue_update, chat, leave_room…)
     * entran por la misma lógica que los de un invitado.
     */
    fun hostSend(text: String) {
        val conn = synchronized(lock) {
            if (!running) return
            ensureHostConnectionLocked()
        }
        handleMessage(conn, text)
    }

    /** Datos públicos del anuncio «Cerca de ti»: sin PIN. */
    fun announcementInfo(): Triple<String, String, Int> =
        synchronized(lock) {
            val people = participantsLocked()
            val hostName = people.firstOrNull {
                it.clientId == hostId
            }?.name ?: ""
            Triple(roomName, hostName, people.size)
        }

    private fun nowMs(): Long =
        android.os.SystemClock.elapsedRealtime()

    /**
     * Empieza a escuchar en [bindAddresses] (solo la IP
     * local). Puerto fijo preferido; si está ocupado se
     * prueba el siguiente y, en último caso, uno libre: el
     * puerto real queda en [port] y va en la invitación.
     */
    fun start(
        bindAddresses: List<InetAddress>,
        preferredPort: Int
    ): Int {
        synchronized(lock) {
            check(!running) { "Aural Party local ya está en marcha" }
            val candidates = listOf(
                preferredPort, preferredPort + 1,
                preferredPort + 2, 0
            ).distinct()
            var lastError: IOException? = null
            for (candidate in candidates) {
                val opened = mutableListOf<ServerSocket>()
                try {
                    var chosenPort = candidate
                    for (address in bindAddresses) {
                        val socket = ServerSocket(
                            chosenPort, 16, address
                        )
                        if (chosenPort == 0) {
                            chosenPort = socket.localPort
                        }
                        opened.add(socket)
                    }
                    serverSockets.addAll(opened)
                    port = chosenPort
                    lastError = null
                    break
                } catch (e: IOException) {
                    lastError = e
                    opened.forEach { runCatching { it.close() } }
                }
            }
            if (lastError != null) throw lastError
            running = true
            ensureHostConnectionLocked()
        }
        for (serverSocket in serverSockets) {
            thread(name = "jam-local-accept", isDaemon = true) {
                acceptLoop(serverSocket)
            }
        }
        // Ping de protocolo cada 30 s: el cliente (OkHttp)
        // responde pong solo y un invitado muerto se detecta
        // al fallar la escritura, sin esperar al TCP.
        scheduler.scheduleWithFixedDelay(
            {
                val targets = synchronized(lock) {
                    connections.toList()
                }
                for (conn in targets) conn.sendPing()
            },
            30, 30, TimeUnit.SECONDS
        )
        // La confirmación caduca sola aunque nadie entre: la
        // pantalla del anfitrión siempre enseña la vigente.
        pinFuture = scheduler.scheduleWithFixedDelay(
            {
                synchronized(lock) {
                    if (running) rotatePinIfExpiredLocked()
                }
            },
            30, 30, TimeUnit.SECONDS
        )
        return port
    }

    /**
     * Cierre ordenado por el anfitrión: avisa a los invitados
     * («El anfitrión cerró la sala») y apaga. El cliente del
     * propio anfitrión no recibe el aviso: su salida la manda
     * la capa Android (leaveRoom) en el mismo gesto.
     */
    fun closeRoom(message: String = "El anfitrión cerró la sala.") {
        val targets: List<ClientConnection>
        synchronized(lock) {
            if (!running || ending) return
            ending = true
            targets = connections.filter {
                it.joined && it.clientId != hostId
            }
        }
        val text = envelope(
            "room_closed",
            JSONObject().put("message", message)
        )
        for (conn in targets) conn.enqueueText(text)
        // Un respiro para que el aviso salga antes de cerrar
        // los sockets; si no llega, el presupuesto del cliente
        // invitado lo saca igual con el mismo mensaje.
        Thread.sleep(250L)
        stop()
    }

    /** Apaga sin avisar (la sala ya terminó o se sustituye). */
    fun stop() {
        val toClose: List<ClientConnection>
        synchronized(lock) {
            if (!running && serverSockets.isEmpty()) return
            running = false
            toClose = connections.toList()
            connections.clear()
            for (socket in serverSockets) {
                runCatching { socket.close() }
            }
            serverSockets.clear()
            alarmFuture?.cancel(false)
            pinFuture?.cancel(false)
        }
        for (conn in toClose) conn.closeSocket()
        readerPool.shutdownNow()
        scheduler.shutdownNow()
    }

    private fun notifyRoomEndedOnce() {
        val shouldNotify = synchronized(lock) {
            if (endedNotified) {
                false
            } else {
                endedNotified = true
                true
            }
        }
        if (shouldNotify) {
            runCatching { onRoomEnded() }
        }
    }

    // ----------------------------------------------------------
    // Aceptación y handshake
    // ----------------------------------------------------------

    private fun acceptLoop(serverSocket: ServerSocket) {
        while (running) {
            val socket = try {
                serverSocket.accept()
            } catch (_: IOException) {
                return // socket cerrado al parar
            }
            val remoteIp = socket.inetAddress
                ?.hostAddress ?: "?"
            val accepted = synchronized(lock) {
                val perIp = (pendingByIp[remoteIp] ?: 0) +
                    connections.count {
                        !it.isInProcess &&
                            it.remoteIp == remoteIp
                    }
                if (pendingCount >= LOCAL_MAX_PENDING ||
                    connections.size >=
                    LOCAL_MAX_CONNECTIONS ||
                    perIp >= LOCAL_MAX_PER_IP ||
                    !connectionSlots.tryAcquire()
                ) {
                    false
                } else {
                    pendingCount++
                    pendingByIp[remoteIp] =
                        (pendingByIp[remoteIp] ?: 0) + 1
                    true
                }
            }
            if (!accepted) {
                runCatching { socket.close() }
                continue
            }
            try {
                readerPool.execute {
                    try {
                        serveConnection(socket)
                    } finally {
                        synchronized(lock) {
                            pendingCount--
                            val left =
                                (pendingByIp[remoteIp]
                                    ?: 1) - 1
                            if (left <= 0) {
                                pendingByIp.remove(remoteIp)
                            } else {
                                pendingByIp[remoteIp] = left
                            }
                        }
                        connectionSlots.release()
                    }
                }
            } catch (_: Exception) {
                synchronized(lock) {
                    pendingCount--
                    val left = (pendingByIp[remoteIp] ?: 1) - 1
                    if (left <= 0) {
                        pendingByIp.remove(remoteIp)
                    } else {
                        pendingByIp[remoteIp] = left
                    }
                }
                connectionSlots.release()
                runCatching { socket.close() }
            }
        }
    }

    private fun serveConnection(socket: Socket) {
        var connection: ClientConnection? = null
        try {
            socket.tcpNoDelay = true
            socket.keepAlive = true
            // Handshake con plazo corto: una conexión que
            // no completa el upgrade en 5 s se cierra y
            // libera su hueco pendiente.
            socket.soTimeout = LOCAL_HANDSHAKE_TIMEOUT_MS
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()
            val request = readHttpRequest(input) ?: run {
                socket.close()
                return
            }
            val path = request.path.substringBefore('?')
            if (request.method == "GET" && path == "/salud") {
                writeHttpResponse(output, 200, "ok")
                socket.close()
                return
            }
            val upgrade = request.headers["upgrade"]
                ?.lowercase() == "websocket"
            val key = request.headers["sec-websocket-key"]
            if (path != "/ws" || !upgrade || key.isNullOrBlank()) {
                writeHttpResponse(output, 404, "no")
                socket.close()
                return
            }
            val accept = websocketAccept(key)
            val handshake = "HTTP/1.1 101 Switching Protocols\r\n" +
                "Upgrade: websocket\r\n" +
                "Connection: Upgrade\r\n" +
                "Sec-WebSocket-Accept: $accept\r\n\r\n"
            output.write(handshake.toByteArray(Charsets.US_ASCII))
            output.flush()

            val query = parseQuery(
                request.path.substringAfter('?', "")
            )
            val conn = ClientConnection(
                socket = socket,
                input = input,
                output = output,
                queryRoom = query["room"]?.uppercase(),
                queryCreate = query["create"] == "1"
            )
            connection = conn
            synchronized(lock) { connections.add(conn) }
            // Ya dentro del protocolo: sin mensajes en
            // 10 min (el cliente manda ping de aplicación
            // cada 4 min) la conexión se da por muerta.
            socket.soTimeout = 600_000
            conn.startWriter()
            readFrames(conn)
        } catch (_: Exception) {
            // Socket caído o handshake roto: la limpieza de
            // abajo saca al participante si había entrado.
        } finally {
            val conn = connection
            if (conn != null) {
                synchronized(lock) {
                    connections.remove(conn)
                    challengeByConnection.remove(conn)
                }
                handleDeparture(conn, explicitLeave = false)
                conn.closeSocket()
            } else {
                runCatching { socket.close() }
            }
        }
    }

    private class HttpRequest(
        val method: String,
        val path: String,
        val headers: Map<String, String>
    )

    private fun readHttpRequest(input: InputStream): HttpRequest? {
        val buffer = ByteArrayOutputStream()
        var matched = 0
        val terminator = byteArrayOf(13, 10, 13, 10)
        while (buffer.size() < 16_384) {
            val byte = input.read()
            if (byte < 0) return null
            buffer.write(byte)
            matched = if (byte.toByte() == terminator[matched]) {
                matched + 1
            } else if (byte == 13) {
                1
            } else {
                0
            }
            if (matched == 4) break
        }
        if (matched != 4) return null
        val lines = buffer.toString(Charsets.US_ASCII.name())
            .split("\r\n")
        val first = lines.firstOrNull()?.split(' ')
            ?: return null
        if (first.size < 2) return null
        val headers = mutableMapOf<String, String>()
        for (line in lines.drop(1)) {
            val name = line.substringBefore(':', "")
                .trim().lowercase()
            val value = line.substringAfter(':', "").trim()
            if (name.isNotEmpty()) headers[name] = value
        }
        return HttpRequest(first[0], first[1], headers)
    }

    private fun writeHttpResponse(
        output: OutputStream,
        status: Int,
        body: String
    ) {
        val reason = if (status == 200) "OK" else "Not Found"
        val response = "HTTP/1.1 $status $reason\r\n" +
            "Content-Type: text/plain; charset=utf-8\r\n" +
            "Content-Length: ${body.length}\r\n" +
            "Connection: close\r\n\r\n" + body
        runCatching {
            output.write(response.toByteArray(Charsets.UTF_8))
            output.flush()
        }
    }

    private fun websocketAccept(key: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(
            (key.trim() +
                "258EAFA5-E914-47DA-95CA-C5AB0DC85B11")
                .toByteArray(Charsets.US_ASCII)
        )
        return Base64.getEncoder().encodeToString(digest)
    }

    private fun parseQuery(query: String): Map<String, String> {
        if (query.isEmpty()) return emptyMap()
        return query.split('&').mapNotNull { pair ->
            val name = pair.substringBefore('=', "")
            val value = pair.substringAfter('=', "")
            if (name.isEmpty()) null else name to value
        }.toMap()
    }

    // ----------------------------------------------------------
    // Conexión de un cliente: cola de escritura propia para que
    // un invitado muerto nunca bloquee la sala al difundir.
    // ----------------------------------------------------------

    private inner class ClientConnection(
        val socket: Socket?,
        val input: InputStream?,
        private val output: OutputStream?,
        val queryRoom: String?,
        val queryCreate: Boolean,
        /** Solo anfitrión en proceso: entrega de sobres en
         *  memoria, sin socket ni frames. Null = invitado. */
        private val deliverText: ((String) -> Unit)? = null
    ) {
        val isInProcess: Boolean get() = deliverText != null
        val remoteIp: String =
            socket?.inetAddress?.hostAddress ?: "local"
        @Volatile var joined = false
        @Volatile var clientId: String? = null
        @Volatile var name: String = "Oyente"
        @Volatile var avatar: String? = null
        @Volatile var joinedAtMs: Long = 0L
        var lastChatAtMs = 0L
        var lastPlaybackAtMs = 0L
        var lastTypingAtMs = 0L

        private val outbox = LinkedBlockingQueue<ByteArray>(64)
        /** Cola del anfitrión: sin tope, perder un sync por
         *  llenarla sería peor que acumular unos sobres. */
        private val textOutbox = LinkedBlockingQueue<String>()
        @Volatile private var closed = false
        @Volatile private var writerThread: Thread? = null

        fun startWriter() {
            writerThread = thread(
                name = "jam-local-writer", isDaemon = true
            ) {
                try {
                    val deliver = deliverText
                    if (deliver != null) {
                        // Anfitrión en proceso: sobres en orden
                        // por callback, mismo orden que por
                        // socket. Un fallo del controlador no
                        // mata la sala ni al resto.
                        while (!closed) {
                            val text = textOutbox.take()
                            runCatching { deliver(text) }
                        }
                    } else {
                        val out = output ?: return@thread
                        while (!closed) {
                            val frame = outbox.take()
                            // Vigilante de escritura: si el
                            // socket no drena en el plazo, se
                            // cierra y la escritura bloqueada
                            // muere con él (un invitado muerto
                            // no retiene hilo ni cola).
                            val watchdog = thread(
                                name = "jam-local-write-wd",
                                isDaemon = true
                            ) {
                                try {
                                    Thread.sleep(
                                        LOCAL_WRITE_TIMEOUT_MS
                                    )
                                    closeSocket()
                                } catch (_: Exception) {
                                    // Escritura a tiempo.
                                }
                            }
                            try {
                                // Mismo cerrojo que sendClose:
                                // los frames no se entrelazan.
                                synchronized(out) {
                                    out.write(frame)
                                    out.flush()
                                }
                            } finally {
                                watchdog.interrupt()
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Escritura rota: se cierra y el lector
                    // saca al participante.
                    closeSocket()
                }
            }
        }

        fun enqueueText(text: String) {
            if (isInProcess) {
                if (!closed) textOutbox.offer(text)
            } else {
                enqueueFrame(
                    buildFrame(0x1, text.toByteArray(Charsets.UTF_8))
                )
            }
        }

        fun sendPing() {
            if (!isInProcess) {
                enqueueFrame(buildFrame(0x9, ByteArray(0)))
            }
        }

        fun sendPong(payload: ByteArray) {
            if (!isInProcess) {
                enqueueFrame(buildFrame(0xA, payload))
            }
        }

        fun sendClose(code: Int, reason: String) {
            val out = output ?: return
            val reasonBytes = reason.toByteArray(Charsets.UTF_8)
                .copyOf(minOf(60, reason.length))
            val payload = ByteArray(2 + reasonBytes.size)
            payload[0] = (code ushr 8).toByte()
            payload[1] = code.toByte()
            reasonBytes.copyInto(payload, 2)
            // El close va directo, sin cola: tras él se cierra.
            synchronized(out) {
                runCatching {
                    out.write(buildFrame(0x8, payload))
                    out.flush()
                }
            }
        }

        private fun enqueueFrame(frame: ByteArray) {
            if (closed) return
            if (!outbox.offer(frame)) {
                // No drena: fuera, antes de acumular sin límite.
                closeSocket()
            }
        }

        fun closeSocket() {
            if (closed) return
            closed = true
            writerThread?.interrupt()
            runCatching { socket?.close() }
        }
    }

    private fun buildFrame(opcode: Int, payload: ByteArray): ByteArray {
        val header = ByteArrayOutputStream()
        header.write(0x80 or opcode)
        when {
            payload.size < 126 -> header.write(payload.size)
            payload.size <= 0xFFFF -> {
                header.write(126)
                header.write(payload.size ushr 8)
                header.write(payload.size)
            }
            else -> {
                header.write(127)
                var shift = 56
                while (shift >= 0) {
                    header.write(
                        (payload.size.toLong() ushr shift).toInt()
                    )
                    shift -= 8
                }
            }
        }
        header.write(payload)
        return header.toByteArray()
    }

    /** Bucle de frames RFC 6455 de una conexión. */
    private fun readFrames(conn: ClientConnection) {
        val input = conn.input ?: return
        var fragmentOpcode = -1
        val fragment = ByteArrayOutputStream()
        while (running) {
            val first = input.read()
            if (first < 0) return
            val second = input.read()
            if (second < 0) return
            val fin = first and 0x80 != 0
            val opcode = first and 0x0F
            val masked = second and 0x80 != 0
            var length = (second and 0x7F).toLong()
            if (length == 126L) {
                length = ((readByte(input) shl 8) or
                    readByte(input)).toLong()
            } else if (length == 127L) {
                length = 0L
                repeat(8) {
                    length = (length shl 8) or
                        readByte(input).toLong()
                }
            }
            if (length < 0 || length > LOCAL_MAX_MESSAGE_BYTES) {
                conn.sendClose(1009, "message_too_large")
                return
            }
            val maskKey = if (masked) {
                ByteArray(4).also { readFully(input, it) }
            } else {
                null
            }
            val payload = ByteArray(length.toInt())
            readFully(input, payload)
            if (maskKey != null) {
                for (i in payload.indices) {
                    payload[i] = (payload[i].toInt() xor
                        maskKey[i % 4].toInt()).toByte()
                }
            }
            when (opcode) {
                0x8 -> { // close
                    conn.sendClose(1000, "bye")
                    return
                }
                0x9 -> conn.sendPong(payload) // ping -> pong
                0xA -> Unit // pong: la conexión sigue viva
                0x0, 0x1, 0x2 -> {
                    if (opcode != 0x0) {
                        fragmentOpcode = opcode
                        fragment.reset()
                    }
                    fragment.write(payload)
                    if (fragment.size() >
                        LOCAL_MAX_MESSAGE_BYTES
                    ) {
                        conn.sendClose(1009, "message_too_large")
                        return
                    }
                    if (fin) {
                        val message = fragment.toByteArray()
                        val messageOpcode = fragmentOpcode
                        fragment.reset()
                        fragmentOpcode = -1
                        if (messageOpcode == 0x1) {
                            handleMessage(
                                conn,
                                String(message, Charsets.UTF_8)
                            )
                        } else {
                            sendError(
                                conn, "binary_not_supported",
                                "Solo se aceptan mensajes de " +
                                    "texto JSON."
                            )
                        }
                    }
                }
                else -> {
                    conn.sendClose(1002, "protocol_error")
                    return
                }
            }
        }
    }

    private fun readByte(input: InputStream): Int {
        val value = input.read()
        if (value < 0) throw IOException("socket cerrado")
        return value
    }

    private fun readFully(input: InputStream, target: ByteArray) {
        var offset = 0
        while (offset < target.size) {
            val read = input.read(
                target, offset, target.size - offset
            )
            if (read < 0) throw IOException("socket cerrado")
            offset += read
        }
    }

    // ----------------------------------------------------------
    // Utilidades de protocolo (espejo del servidor Cloudflare)
    // ----------------------------------------------------------

    private fun cleanString(value: Any?, maxLength: Int): String {
        val text = value as? String ?: return ""
        return text.trim().take(maxLength)
    }

    private fun cleanName(value: Any?): String =
        cleanString(value, LOCAL_MAX_NAME).ifBlank { "Oyente" }

    /** Foto de perfil chica: solo data URL JPEG con
     *  tope duro; cualquier otra cosa se descarta sin
     *  tumbar la entrada (cae a inicial). */
    private fun cleanAvatar(value: Any?): String? {
        val text = value as? String ?: return null
        return text.takeIf {
            it.length in 1..8192 &&
                it.startsWith("data:image/jpeg;base64,") &&
                it.substring(23).all { char ->
                    char.isLetterOrDigit() ||
                        char == '+' || char == '/' ||
                        char == '='
                }
        }
    }

    private fun validClientId(value: Any?): String {
        val text = value as? String
        return if (text != null &&
            Regex("^[A-Za-z0-9_-]{8,64}$").matches(text)
        ) {
            text
        } else {
            UUID.randomUUID().toString()
        }
    }

    private fun envelope(type: String, payload: JSONObject): String =
        JSONObject().put("type", type).put("payload", payload)
            .toString()

    private fun send(conn: ClientConnection, type: String, payload: JSONObject) {
        conn.enqueueText(envelope(type, payload))
    }

    private fun broadcast(
        type: String,
        payload: JSONObject,
        except: ClientConnection? = null
    ) {
        val text = envelope(type, payload)
        val targets = synchronized(lock) {
            connections.filter { it.joined && it !== except }
        }
        for (conn in targets) conn.enqueueText(text)
    }

    private fun sendError(
        conn: ClientConnection,
        code: String,
        message: String,
        retryAfterMs: Long? = null
    ) {
        val payload = JSONObject()
            .put("code", code)
            .put("message", message)
        if (retryAfterMs != null) {
            payload.put(
                "retry_after_ms",
                maxOf(0L, retryAfterMs)
            )
        }
        send(conn, "error", payload)
    }

    private fun sendCooldown(
        conn: ClientConnection,
        scope: String,
        retryAfterMs: Long
    ) {
        send(
            conn, "cooldown",
            JSONObject()
                .put("code", "cooldown")
                .put("scope", scope)
                .put(
                    "message",
                    "Vas muy rápido, espera un momento."
                )
                .put(
                    "retry_after_ms",
                    maxOf(0L, retryAfterMs)
                )
        )
    }

    /**
     * Track normalizado o null. [ownerId] es quien lo
     * mete en la sala segun la conexion (nunca lo que
     * diga el payload). En queue_update el dueno se
     * conserva del track ya en cola con el mismo id.
     */
    private fun normalizeTrack(
        raw: JSONObject?,
        suggestedBy: String,
        ownerId: String? = null,
        preserveOwnerFrom: List<JSONObject> = emptyList()
    ): JSONObject? {
        if (raw == null) return null
        val id = cleanString(raw.opt("id"), 64)
        val title = cleanString(raw.opt("title"), 200)
        if (id.isEmpty() || title.isEmpty()) return null
        var durationMs = raw.optLong("duration_ms", 0L)
        if (durationMs < 0L) durationMs = 0L
        val source = cleanString(raw.opt("source"), 40)
            .ifBlank { "youtube" }
        // Canción local del dispositivo: solo entra con id
        // local-<token> y URL http de red privada con token
        // largo, servida por el teléfono dueño del archivo.
        // Nada de URLs públicas ni de rutas del sistema: la
        // sala local no expone la biblioteca fuera de la LAN
        // ni a quien no recibió la pista dentro de la sala.
        val streamUrl = cleanString(raw.opt("stream_url"), 300)
        if (source == "local") {
            // Solo LAN privada validada y ruta
            // /audio/<token>: nada de http arbitrario.
            val validLocal = id.startsWith("local-") &&
                isValidLocalJamAudioUrl(streamUrl)
            if (!validLocal) return null
        }
        val preservedOwner = preserveOwnerFrom
            .firstOrNull { it.optString("id") == id }
            ?.optString("owner_id")
            ?.takeIf { it.isNotBlank() }
        val effectiveOwner = if (source == "local") {
            preservedOwner ?: ownerId
        } else {
            null
        }
        return JSONObject()
            .put("id", id)
            .put("title", title)
            .put("artist", cleanString(raw.opt("artist"), 200))
            .put("album", cleanString(raw.opt("album"), 200))
            .put(
                "cover_url",
                // Portada https, o http solo LAN privada.
                validJamCoverUrl(
                    cleanString(
                        raw.optString("cover_url")
                            .ifBlank {
                                raw.optString("cover")
                            },
                        1000
                    ),
                    allowLanHttp = true
                ) ?: ""
            )
            .put(
                "owner_id",
                effectiveOwner ?: JSONObject.NULL
            )
            .put("duration_ms", durationMs)
            .put("source", source)
            .put(
                "stream_url",
                if (source == "local") {
                    streamUrl
                } else {
                    JSONObject.NULL
                }
            )
            .put(
                "suggested_by",
                cleanString(raw.opt("suggested_by"), LOCAL_MAX_NAME)
                    .ifBlank { suggestedBy }
            )
    }

    private fun participantsLocked(): List<ClientConnection> {
        val byId = LinkedHashMap<String, ClientConnection>()
        for (conn in connections) {
            val id = conn.clientId
            if (!conn.joined || id == null) continue
            val previous = byId[id]
            if (previous == null ||
                conn.joinedAtMs >= previous.joinedAtMs
            ) {
                byId[id] = conn
            }
        }
        return byId.values.sortedBy { it.joinedAtMs }
    }

    private fun participantPayload(
        conn: ClientConnection
    ): JSONObject = JSONObject()
        .put("id", conn.clientId)
        .put("name", conn.name)
        .apply {
            conn.avatar?.let { put("avatar", it) }
        }
        .put("is_host", hostId == conn.clientId)
        .put("is_cohost", cohostId == conn.clientId)
        .put("is_admin", false)
        .put("joined_at", conn.joinedAtMs)

    private fun participantsPayload(): JSONArray {
        val array = JSONArray()
        synchronized(lock) {
            for (conn in participantsLocked()) {
                array.put(participantPayload(conn))
            }
        }
        return array
    }

    private fun roomPayload(): JSONObject = synchronized(lock) {
        JSONObject()
            .put("code", roomCode)
            .put("name", roomName)
            .put("mode", mode)
            .put("permanent", false)
            .put("radio", false)
            .put("station_mode", JSONObject.NULL)
            .put("host_id", hostId ?: JSONObject.NULL)
            .put("cohost_id", cohostId ?: JSONObject.NULL)
            .put("admin_id", JSONObject.NULL)
            .put(
                "participants_count",
                participantsLocked().size
            )
    }

    private fun positionMsLocked(atMs: Long = nowMs()): Long {
        val current = track ?: return 0L
        var position = basePositionMs
        if (isPlaying) {
            position += maxOf(0L, atMs - anchorServerTimeMs)
        }
        val duration = current.optLong("duration_ms", 0L)
        if (duration > 0L) position = minOf(position, duration)
        return maxOf(0L, position)
    }

    private fun pendingStartPayload(): Any {
        val pending = synchronized(lock) { pendingStart }
            ?: return JSONObject.NULL
        return JSONObject()
            .put("start_id", pending.startId)
            .put("video_id", pending.videoId)
            .put("deadline_ms", pending.deadlineMs)
            .put("kind", pending.kind)
    }

    private fun startProgressPayload(): JSONObject? {
        val pending = synchronized(lock) { pendingStart }
            ?: return null
        val ready = JSONArray()
        val failed = JSONArray()
        synchronized(lock) {
            (pending.readyIds + pending.failedIds)
                .distinct().forEach { ready.put(it) }
            pending.failedIds.forEach { failed.put(it) }
        }
        return JSONObject()
            .put("start_id", pending.startId)
            .put("ready_ids", ready)
            .put("failed_ids", failed)
            .put("expected_count", pending.expectedIds.size)
    }

    private fun broadcastStartProgress() {
        startProgressPayload()?.let {
            broadcast("start_progress", it)
        }
    }

    private fun playbackPayload(
        action: String? = null,
        actorId: String? = null
    ): JSONObject = synchronized(lock) {
        val queueArray = JSONArray()
        queue.forEach { queueArray.put(it) }
        JSONObject()
            .put("track", track ?: JSONObject.NULL)
            .put("position_ms", positionMsLocked())
            .put("server_time_ms", nowMs())
            .put("starts_at_ms", startsAtMs)
            .put("is_playing", isPlaying)
            .put("queue", queueArray)
            .put("revision", revision)
            .put("action", action ?: JSONObject.NULL)
            .put("actor_id", actorId ?: JSONObject.NULL)
            .put("pending_start", pendingStartPayload())
            .put(
                "sync_anchor",
                syncAnchor ?: JSONObject.NULL
            )
    }

    private fun typingPayload(exceptClientId: String?): JSONArray {
        val now = nowMs()
        val array = JSONArray()
        synchronized(lock) {
            val expired = typingUsers.entries
                .filter { it.value.second <= now }
                .map { it.key }
            expired.forEach { typingUsers.remove(it) }
            for ((clientId, entry) in typingUsers) {
                if (clientId == exceptClientId) continue
                array.put(
                    JSONObject()
                        .put("user_id", clientId)
                        .put("user_name", entry.first)
                        .put("typing", true)
                        .put("expires_at_ms", entry.second)
                )
            }
        }
        return array
    }

    private fun chatHistoryPage(
        beforeSeq: Long,
        limit: Int
    ): JSONObject {
        val cap = limit.coerceIn(1, LOCAL_CHAT_RING_LIMIT)
        synchronized(lock) {
            val eligible = if (beforeSeq > 0L) {
                chatRing.filter { it.optLong("seq") < beforeSeq }
            } else {
                chatRing.toList()
            }
            val messages = eligible.takeLast(cap)
            val array = JSONArray()
            messages.forEach { array.put(it) }
            return JSONObject()
                .put("messages", array)
                .put("has_more", eligible.size > messages.size)
                .put(
                    "oldest_seq",
                    messages.firstOrNull()?.optLong("seq") ?: 0L
                )
        }
    }

    private fun syncStatePayload(
        conn: ClientConnection
    ): JSONObject {
        val chatPage = chatHistoryPage(0L, LOCAL_CHAT_RING_LIMIT)
        val queueArray = JSONArray()
        synchronized(lock) { queue.forEach { queueArray.put(it) } }
        return JSONObject()
            .put(
                "self",
                JSONObject()
                    .put("id", conn.clientId)
                    .put("name", conn.name)
                    .put("is_host", hostId == conn.clientId)
                    .put(
                        "is_cohost",
                        cohostId == conn.clientId
                    )
                    .put("is_admin", false)
            )
            .put("room", roomPayload())
            .put("participants", participantsPayload())
            .put("playback", playbackPayload())
            .put("queue", queueArray)
            .put("chat_history", chatPage.optJSONArray("messages"))
            .put("chat_has_more", chatPage.optBoolean("has_more"))
            .put("chat_oldest_seq", chatPage.optLong("oldest_seq"))
            .put("pending_start", pendingStartPayload())
            .put(
                "start_progress",
                startProgressPayload() ?: JSONObject.NULL
            )
            .put("typing", typingPayload(conn.clientId))
            .put("server_time_ms", nowMs())
    }

    // ----------------------------------------------------------
    // Motor de reproducción (espejo de la sala privada)
    // ----------------------------------------------------------

    /** Programa la próxima alarma: tope de espera o fin de pista. */
    private fun scheduleAlarmLocked() {
        alarmFuture?.cancel(false)
        alarmFuture = null
        if (!running) return
        val candidates = mutableListOf<Long>()
        pendingStart?.let { candidates.add(it.deadlineMs) }
        val current = track
        if (current != null && isPlaying) {
            val duration = current.optLong("duration_ms", 0L)
            if (duration > 0L) {
                candidates.add(
                    anchorServerTimeMs +
                        (duration - basePositionMs)
                )
            }
        }
        val next = candidates.minOrNull() ?: return
        val delayMs = maxOf(250L, next - nowMs())
        alarmFuture = scheduler.schedule(
            { onAlarm() }, delayMs, TimeUnit.MILLISECONDS
        )
    }

    private fun onAlarm() {
        synchronized(lock) {
            if (!running) return
            val pending = pendingStart
            if (pending != null && nowMs() >= pending.deadlineMs) {
                releasePendingStartLocked()
                return
            }
            if (!reconcileEndedLocked()) {
                scheduleAlarmLocked()
            }
        }
    }

    private fun beginPendingStartLocked(
        kind: String,
        timeoutMs: Long
    ): Boolean {
        val expected = participantsLocked()
            .mapNotNull { it.clientId }
        val current = track
        if (expected.isEmpty() || current == null) {
            pendingStart = null
            return false
        }
        pendingStart = PendingStart(
            startId = UUID.randomUUID().toString(),
            videoId = current.optString("id"),
            deadlineMs = nowMs() + timeoutMs,
            kind = kind,
            expectedIds = expected.toMutableList()
        )
        isPlaying = false
        basePositionMs = 0L
        anchorServerTimeMs = nowMs()
        startsAtMs = 0L
        return true
    }

    /** Suelta el arranque: play con mini-cuenta de 500 ms. */
    private fun releasePendingStartLocked(
        action: String = "start_release",
        actorId: String? = null
    ): Boolean {
        if (pendingStart == null) return false
        pendingStart = null
        if (track == null) return false
        syncAnchor = null
        lastAnchorAtMs = 0L
        isPlaying = true
        basePositionMs = 0L
        anchorServerTimeMs =
            nowMs() + LOCAL_PENDING_RELEASE_COUNTDOWN_MS
        startsAtMs = anchorServerTimeMs
        revision++
        scheduleAlarmLocked()
        broadcast(
            "sync_playback",
            playbackPayload(action, actorId)
        )
        return true
    }

    private fun maybeReleasePendingStartLocked(): Boolean {
        val pending = pendingStart ?: return false
        val resolved = (pending.readyIds + pending.failedIds)
            .toSet()
        return if (pending.expectedIds.all { it in resolved }) {
            releasePendingStartLocked()
        } else {
            false
        }
    }

    private fun advanceToNextLocked(
        overflowMs: Long,
        keepPlaying: Boolean,
        countdownMs: Long = 0L
    ): Boolean {
        if (queue.isEmpty()) return false
        track = queue.removeAt(0)
        val countdown = maxOf(0L, countdownMs)
        basePositionMs = if (countdown > 0L) {
            0L
        } else {
            maxOf(0L, overflowMs)
        }
        anchorServerTimeMs = nowMs() + countdown
        startsAtMs = if (countdown > 0L) {
            anchorServerTimeMs
        } else {
            0L
        }
        isPlaying = keepPlaying
        return true
    }

    /** Avance automático al terminar la pista (con espera Jam). */
    private fun reconcileEndedLocked(): Boolean {
        val current = track ?: return false
        if (!isPlaying) return false
        val duration = current.optLong("duration_ms", 0L)
        if (duration <= 0L) return false
        var position = basePositionMs +
            maxOf(0L, nowMs() - anchorServerTimeMs)
        if (position < duration) return false
        var changed = false
        var guard = 0
        while (guard++ < 1000) {
            val currentTrack = track ?: break
            val currentDuration =
                currentTrack.optLong("duration_ms", 0L)
            if (currentDuration <= 0L) break
            val overflow = position - currentDuration
            val countdown = if (overflow <
                LOCAL_TRACK_COUNTDOWN_MS
            ) {
                LOCAL_TRACK_COUNTDOWN_MS - overflow
            } else {
                0L
            }
            val jamWait = countdown > 0L &&
                participantsLocked().isNotEmpty()
            if (!advanceToNextLocked(
                    overflow, true,
                    if (jamWait) 0L else countdown
                )
            ) {
                basePositionMs = currentDuration
                anchorServerTimeMs = nowMs()
                startsAtMs = 0L
                isPlaying = false
                changed = true
                break
            }
            changed = true
            if (jamWait) {
                beginPendingStartLocked(
                    "auto", LOCAL_PENDING_AUTO_MS
                )
                break
            }
            position = basePositionMs
            val nextDuration =
                track?.optLong("duration_ms", 0L) ?: 0L
            if (nextDuration <= 0L || position < nextDuration) {
                break
            }
        }
        if (changed) {
            revision++
            scheduleAlarmLocked()
            broadcast(
                "sync_playback",
                playbackPayload("auto_advance", null)
            )
            broadcastStartProgress()
        }
        return changed
    }

    private fun commitPlaybackLocked(
        action: String,
        actorId: String?
    ) {
        // Toda acción de reproducción invalida el ancla
        // anterior y rearma la inmediata: la primera
        // posición real tras cambiar/reanudar no espera
        // el freno de 2 s ni un joiner hereda la vieja.
        syncAnchor = null
        lastAnchorAtMs = 0L
        revision++
        scheduleAlarmLocked()
        broadcast(
            "sync_playback",
            playbackPayload(action, actorId)
        )
    }

    private fun isHostOrCohost(conn: ClientConnection): Boolean =
        hostId == conn.clientId || cohostId == conn.clientId

    private fun checkCooldown(
        conn: ClientConnection,
        isChat: Boolean,
        cooldownMs: Long,
        scope: String
    ): Boolean {
        val last = if (isChat) {
            conn.lastChatAtMs
        } else {
            conn.lastPlaybackAtMs
        }
        val elapsed = nowMs() - last
        if (elapsed < cooldownMs) {
            sendCooldown(conn, scope, cooldownMs - elapsed)
            return false
        }
        if (isChat) {
            conn.lastChatAtMs = nowMs()
        } else {
            conn.lastPlaybackAtMs = nowMs()
        }
        return true
    }

    private fun requireJoined(conn: ClientConnection): Boolean {
        if (!conn.joined) {
            sendError(
                conn, "not_joined",
                "Primero entra a una sala " +
                    "(create_room o join_room)."
            )
            return false
        }
        return true
    }

    // ----------------------------------------------------------
    // Mensajes entrantes
    // ----------------------------------------------------------

    private fun handleMessage(
        conn: ClientConnection,
        text: String
    ) {
        val envelope = try {
            JSONObject(text)
        } catch (_: Exception) {
            sendError(
                conn, "invalid_json",
                "El mensaje no es JSON válido."
            )
            return
        }
        val type = envelope.optString("type")
        val payload = envelope.optJSONObject("payload")
            ?: JSONObject()
        synchronized(lock) {
            if (!running) return
            when (type) {
                "ping" -> send(
                    conn, "pong",
                    JSONObject()
                        .put("server_time_ms", nowMs())
                        .put(
                            "client_time_ms",
                            if (payload.has("client_time_ms")) {
                                payload.optLong("client_time_ms")
                            } else {
                                JSONObject.NULL
                            }
                        )
                )
                "create_room" -> handleCreateRoom(conn, payload)
                "local_hello" -> handleLocalHello(conn, payload)
                "join_room" -> handleJoinRoom(conn, payload)
                "local_track_url_update" ->
                    handleLocalTrackUrlUpdate(conn, payload)
                "leave_room" -> handleLeaveRoom(conn)
                "send_chat" -> handleChat(conn, payload)
                "chat_typing" -> handleChatTyping(conn, payload)
                "chat_history_request" -> {
                    if (requireJoined(conn)) {
                        send(
                            conn, "chat_history",
                            chatHistoryPage(
                                payload.optLong("before_seq", 0L),
                                payload.optInt(
                                    "limit",
                                    LOCAL_CHAT_RING_LIMIT
                                )
                            )
                        )
                    }
                }
                "playback_action" ->
                    handlePlaybackAction(conn, payload)
                "sync_anchor" -> handleSyncAnchor(conn, payload)
                "track_ready" -> handleTrackReady(conn, payload)
                "queue_update" -> handleQueueUpdate(conn, payload)
                "grant_host" -> handleGrantHost(conn, payload)
                "revoke_host" -> handleRevokeHost(conn, payload)
                "transfer_host" -> sendError(
                    conn, "local_no_transfer",
                    "En Aural Party local el anfitrión es el teléfono " +
                        "que creó la sala y no se puede " +
                        "traspasar. Puedes nombrar " +
                        "co-anfitrión."
                )
                "change_room_mode" ->
                    handleChangeRoomMode(conn, payload)
                "kick_user" -> handleKickUser(conn, payload)
                "refresh_room_code" ->
                    handleRefreshRoomCode(conn)
                "admin_auth", "admin_takeover", "admin_release",
                "admin_moderate", "station_playlist_get",
                "station_playlist_add", "station_playlist_remove",
                "station_playlist_reorder", "station_lists_get",
                "station_list_create", "station_list_rename",
                "station_list_delete", "station_list_get",
                "station_list_activate" -> sendError(
                    conn, "not_available_local",
                    "Eso no existe en Aural Party local."
                )
                else -> sendError(
                    conn, "unknown_type",
                    "Tipo de mensaje no conocido: $type"
                )
            }
        }
    }

    /**
     * Ancla real del anfitrión: solo él (en proceso, nunca
     * por socket), solo con la pista actual sonando. Se
     * guarda, se difunde a los invitados sin tocar
     * revisiones ni cola, y re-ancla la línea del servidor
     * a su posición real: la alarma de fin de pista pasa
     * a caer cuando el anfitrión oye el final, no ~1 s
     * antes según la teoría. Freno propio de 2 s, exceso
     * se descarta en silencio.
     */
    private fun handleSyncAnchor(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (conn.clientId != hostId || !conn.isInProcess) {
            return
        }
        val current = track ?: return
        if (!isPlaying || pendingStart != null) return
        if (payload.optString("track_id") !=
            current.optString("id")
        ) {
            return
        }
        val now = nowMs()
        if (now - lastAnchorAtMs < 1_500L) return
        val captured = payload.optLong(
            "captured_server_ms", now
        )
        var position = payload.optLong("position_ms", -1L)
        if (position < 0L) return
        // Posición al recibir: la captura viaja en reloj
        // del servidor (el del propio anfitrión).
        if (captured in (now - 10_000L)..(now + 1_000L)) {
            position += maxOf(0L, now - captured)
        }
        val duration = current.optLong("duration_ms", 0L)
        if (duration > 0L) {
            position = minOf(position, duration)
        }
        // Un ancla disparatada contra la teoría no manda:
        // seek/pausa reales llegan por playback_action.
        if (kotlin.math.abs(
                position - positionMsLocked()
            ) > 10_000L
        ) {
            return
        }
        lastAnchorAtMs = now
        basePositionMs = position
        anchorServerTimeMs = now
        startsAtMs = 0L
        val anchor = JSONObject()
            .put("track_id", current.optString("id"))
            .put("position_ms", position)
            .put("server_time_ms", now)
            .put("is_playing", true)
            .put("actor_id", conn.clientId)
        syncAnchor = anchor
        scheduleAlarmLocked()
        broadcast("sync_anchor", anchor, except = conn)
    }

    private fun handleCreateRoom(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        // La sala ya existe y su anfitrión está registrado en
        // proceso: por socket nadie crea ni se queda el rol,
        // ni desde la red ni desde otra app del teléfono.
        sendError(
            conn, "forbidden_local_create",
            "La sala local la crea el teléfono anfitrión. " +
                "Únete con su código."
        )
        conn.sendClose(4003, "forbidden_local_create")
    }

    /**
     * Saludo previo a entrar: el invitado nuevo no manda
     * nombre, PIN ni identidad hasta verificar al
     * anfitrion. Recibe nonce de un uso + huella + nombre
     * de sala/anfitrion para compararlos con lo
     * anunciado/QR. Si la huella no es la esperada, el
     * cliente corta sin enviar nada.
     */
    private fun handleLocalHello(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (conn.joined || conn.isInProcess) return
        val requested = cleanString(payload.opt("code"), 8)
            .uppercase().ifBlank { conn.queryRoom ?: "" }
        if (requested != roomCode) {
            sendError(
                conn, "room_not_found",
                "Esa sala no existe. Revisa el codigo."
            )
            conn.sendClose(4004, "room_not_found")
            return
        }
        val nonce = randomHex(24)
        challengeByConnection[conn] = nonce
        val info = announcementInfo()
        send(
            conn, "local_challenge",
            JSONObject()
                .put("nonce", nonce)
                .put("host_fingerprint", hostFingerprint)
                .put("room_name", info.first)
                .put("host_name", info.second)
                .put("code", roomCode)
        )
    }

    /**
     * URL de audio local renovada tras rotar tokens: solo
     * el dueno del track puede reemitirla, solo LAN
     * validada, sin mover posicion ni ancla.
     */
    private fun handleLocalTrackUrlUpdate(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (!requireJoined(conn)) return
        val trackId = cleanString(
            payload.opt("track_id"), 64
        )
        val streamUrl = cleanString(
            payload.opt("stream_url"), 300
        )
        if (trackId.isEmpty() ||
            !isValidLocalJamAudioUrl(streamUrl)
        ) {
            sendError(
                conn, "invalid_track_url",
                "Esa URL local no es valida."
            )
            return
        }
        var changed = false
        val current = track
        if (current != null &&
            current.optString("id") == trackId &&
            current.optString("owner_id") == conn.clientId
        ) {
            current.put("stream_url", streamUrl)
            changed = true
        }
        for (queued in queue) {
            if (queued.optString("id") == trackId &&
                queued.optString("owner_id") ==
                conn.clientId
            ) {
                queued.put("stream_url", streamUrl)
                changed = true
            }
        }
        if (!changed) {
            sendError(
                conn, "track_url_not_owned",
                "Esa cancion local no es tuya en la sala."
            )
            return
        }
        revision++
        val queueArray = JSONArray()
        queue.forEach { queueArray.put(it) }
        broadcast(
            "queue_updated",
            JSONObject()
                .put("queue", queueArray)
                .put("revision", revision)
                .put("actor_id", conn.clientId)
        )
        if (current != null &&
            current.optString("id") == trackId
        ) {
            commitPlaybackLocked(
                "local_track_url_update", conn.clientId
            )
        }
    }

    private fun handleJoinRoom(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (conn.joined) {
            sendError(
                conn, "already_joined",
                "Ya estás dentro de una sala en esta conexión."
            )
            return
        }
        val requested = cleanString(payload.opt("code"), 8)
            .uppercase().ifBlank { conn.queryRoom ?: "" }
        if (requested != roomCode) {
            sendError(
                conn, "room_not_found",
                "Esa sala no existe. Revisa el código."
            )
            conn.sendClose(4004, "room_not_found")
            return
        }
        val clientId = validClientId(payload.opt("client_id"))
        if (clientId == hostId) {
            // El anfitrión vive en proceso y nunca entra por
            // socket: quien reclame su identidad por red es
            // un impostor, fuera sin tocar su participación.
            sendError(
                conn, "forbidden_local_host",
                "Esa identidad es la del anfitrión."
            )
            conn.sendClose(4003, "forbidden_local_host")
            return
        }
        if (clientId in kickedClientIds) {
            sendError(
                conn, "kicked",
                "Te expulsaron de esta sala."
            )
            conn.sendClose(4003, "kicked")
            return
        }
        // Identidad efimera + secreto: el id publico se
        // difunde, asi que reconectar como alguien ya
        // autorizado exige su reconnect_token (aqui solo
        // vive su hash). Sin token valido, ese id no
        // entra aunque sepa el PIN: es de otra persona.
        val offeredToken = cleanString(
            payload.opt("reconnect_token"), 256
        )
        val storedHash = tokenHashByClientId[clientId]
        val alreadyKnown = clientId in authorizedClientIds
        if (alreadyKnown && storedHash != null) {
            val offeredHash = if (offeredToken.length >= 32) {
                sha256Hex(offeredToken)
            } else {
                ""
            }
            if (!constantTimeEquals(offeredHash, storedHash)) {
                sendError(
                    conn, "identity_mismatch",
                    "Esa identidad ya esta en la sala y no " +
                        "se pudo verificar. Vuelve a entrar " +
                        "desde la app."
                )
                conn.sendClose(4003, "identity_mismatch")
                return
            }
        } else {
            // Persona nueva: confirmacion con las 4 cifras
            // vigentes, como prueba atada al desafio si
            // vino por local_hello, o en claro solo en el
            // camino viejo sin desafio.
            rotatePinIfExpiredLocked()
            val remoteIp = conn.remoteIp
            val failure = pinFailures[remoteIp]
            if (failure != null &&
                failure.second > nowMs()
            ) {
                sendError(
                    conn, "local_pin_locked",
                    "Demasiados intentos. Espera un par de " +
                        "minutos y pide el codigo de " +
                        "confirmacion al anfitrion."
                )
                conn.sendClose(4008, "local_pin_locked")
                return
            }
            val nonce = challengeByConnection.remove(conn)
            val proof = cleanString(
                payload.opt("local_pin_proof"), 128
            )
            val offeredPin = cleanString(
                payload.opt("local_pin"), 8
            )
            val pinOk = when {
                nonce != null && proof.isNotEmpty() ->
                    constantTimeEquals(
                        proof,
                        localJamPinProof(
                            currentPin, nonce,
                            hostFingerprint
                        )
                    )
                nonce == null && offeredPin.isNotEmpty() ->
                    offeredPin == currentPin
                else -> false
            }
            if (!pinOk) {
                val failures = (failure?.first ?: 0) + 1
                if (pinFailures.size > 256) {
                    pinFailures.clear()
                }
                pinFailures[remoteIp] = if (
                    failures >= LOCAL_PIN_MAX_FAILURES
                ) {
                    0 to (nowMs() + LOCAL_PIN_LOCK_MS)
                } else {
                    failures to 0L
                }
                sendError(
                    conn, "local_pin_invalid",
                    "Codigo de confirmacion incorrecto. " +
                        "Teclea las 4 cifras que ensena " +
                        "la pantalla del anfitrion."
                )
                conn.sendClose(4008, "local_pin_invalid")
                return
            }
            pinFailures.remove(remoteIp)
            authorizedClientIds.add(clientId)
            if (offeredToken.length >= 32) {
                tokenHashByClientId[clientId] =
                    sha256Hex(offeredToken)
            }
            // Un solo uso por persona nueva: rota ya.
            rotatePinLocked()
        }
        joinConnectionLocked(conn, clientId, payload)
        send(conn, "sync_state", syncStatePayload(conn))
        broadcastStartProgress()
        broadcastUserJoined(conn)
    }

    /** Marca la conexión como dentro, sustituyendo la vieja
     *  del mismo cliente (reconexión = misma persona). */
    private fun joinConnectionLocked(
        conn: ClientConnection,
        clientId: String,
        payload: JSONObject
    ) {
        val previous = connections.firstOrNull {
            it !== conn && !it.isInProcess &&
                it.joined && it.clientId == clientId
        }
        if (previous != null) {
            previous.joined = false
            previous.sendClose(4001, "replaced")
            previous.closeSocket()
        }
        conn.joined = true
        conn.clientId = clientId
        conn.name = cleanName(payload.opt("name"))
        conn.avatar = cleanAvatar(payload.opt("avatar"))
        conn.joinedAtMs = nowMs()
        val pending = pendingStart
        if (pending != null &&
            clientId !in pending.expectedIds
        ) {
            pending.expectedIds.add(clientId)
        }
    }

    private fun broadcastUserJoined(conn: ClientConnection) {
        broadcast(
            "user_joined",
            JSONObject()
                .put("user", participantPayload(conn))
                .put(
                    "participants_count",
                    participantsLocked().size
                ),
            except = conn
        )
    }

    /**
     * Expulsa a una persona (solo quien manda: anfitrión o
     * co-anfitrión). Sale con aviso claro, su identidad
     * queda vetada en esta sala y pierde la autorización
     * de reentrada sin código.
     */
    private fun handleKickUser(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (!requireJoined(conn)) return
        if (!isHostOrCohost(conn)) {
            sendError(
                conn, "forbidden",
                "Solo quien manda puede expulsar."
            )
            return
        }
        val targetId = cleanString(
            payload.opt("target_id"), 64
        )
        if (targetId.isEmpty() || targetId == hostId ||
            targetId == conn.clientId
        ) {
            sendError(
                conn, "invalid_target",
                "Esa persona no se puede expulsar."
            )
            return
        }
        val target = connections.firstOrNull {
            it.joined && it.clientId == targetId &&
                !it.isInProcess
        }
        if (target == null) {
            sendError(
                conn, "user_not_found",
                "Esa persona ya no está en la sala."
            )
            return
        }
        kickedClientIds.add(targetId)
        authorizedClientIds.remove(targetId)
        tokenHashByClientId.remove(targetId)
        // Sus canciones locales en cola salen con el.
        val queueBefore = queue.size
        queue.removeAll {
            it.optString("owner_id") == targetId
        }
        if (queue.size != queueBefore) {
            revision++
            val queueArray = JSONArray()
            queue.forEach { queueArray.put(it) }
            broadcast(
                "queue_updated",
                JSONObject()
                    .put("queue", queueArray)
                    .put("revision", revision)
                    .put("actor_id", conn.clientId)
            )
        }
        val targetName = target.name
        sendError(
            target, "kicked",
            "Te expulsaron de la sala."
        )
        handleDepartureLocked(target, explicitLeave = false)
        // Cierre con respiro: el aviso va en cola y el
        // close directo no debe adelantarlo.
        thread(name = "jam-local-kick", isDaemon = true) {
            Thread.sleep(300L)
            target.sendClose(4003, "kicked")
            target.closeSocket()
        }
        broadcast(
            "moderation",
            JSONObject()
                .put("action", "kick")
                .put("target_id", targetId)
                .put("target_name", targetName)
                .put("actor_id", conn.clientId)
        )
    }

    /**
     * Refresca el código de acceso local (solo quien
     * manda): las 4 cifras rotan ya —la pantalla y el QR
     * del anfitrión se actualizan vía onPinChanged— y
     * quien no esté dentro ahora necesitará el código
     * nuevo; el anterior y cualquier invitación vieja
     * dejan de servir. Los de dentro siguen dentro y
     * pueden reconectar sin teclear nada.
     */
    private fun handleRefreshRoomCode(
        conn: ClientConnection
    ) {
        if (!requireJoined(conn)) return
        if (!isHostOrCohost(conn)) {
            sendError(
                conn, "forbidden",
                "Solo quien manda puede refrescar " +
                    "el código de acceso."
            )
            return
        }
        rotatePinLocked()
        val present = connections
            .filter { it.joined }
            .mapNotNull { it.clientId }
            .toSet()
        authorizedClientIds.retainAll(present)
        tokenHashByClientId.keys.retainAll(present)
        broadcast(
            "room_code_changed",
            JSONObject()
                .put("local", true)
                .put(
                    "message",
                    "Código de acceso refrescado: " +
                        "el anterior ya no sirve " +
                        "para entrar."
                )
        )
    }

    private fun handleLeaveRoom(conn: ClientConnection) {
        if (!requireJoined(conn)) return
        val wasHost = hostId == conn.clientId
        handleDepartureLocked(conn, explicitLeave = true)
        send(
            conn, "room_left",
            JSONObject().put("code", roomCode)
        )
        conn.sendClose(1000, "left")
        if (wasHost) {
            // El anfitrión salió: la sala local termina para
            // todos, con aviso, y el servidor se apaga.
            endRoomFromHostLocked()
        }
    }

    /**
     * Salida por desconexión (la llama el hilo lector al
     * morir el socket del invitado).
     */
    private fun handleDeparture(
        conn: ClientConnection,
        explicitLeave: Boolean
    ) {
        synchronized(lock) {
            handleDepartureLocked(conn, explicitLeave)
        }
    }

    private fun handleDepartureLocked(
        conn: ClientConnection,
        explicitLeave: Boolean
    ) {
        if (!conn.joined) return
        conn.joined = false
        val clientId = conn.clientId ?: return
        val remaining = participantsLocked()
        val stillPresent = remaining.any {
            it.clientId == clientId
        }

        val pending = pendingStart
        if (pending != null && !stillPresent) {
            pending.expectedIds.remove(clientId)
            pending.readyIds.remove(clientId)
            pending.failedIds.remove(clientId)
            if (remaining.isEmpty()) {
                pendingStart = null
            } else {
                broadcastStartProgress()
                maybeReleasePendingStartLocked()
            }
        }

        if (!stillPresent && cohostId == clientId) {
            cohostId = null
            broadcast(
                "cohost_changed",
                JSONObject()
                    .put("cohost_id", JSONObject.NULL)
                    .put("cohost_name", JSONObject.NULL)
                    .put("previous_cohost_id", clientId)
                    .put("participants", participantsPayload())
            )
        }
        if (!stillPresent) {
            clearTypingLocked(clientId, conn.name)
        }
        broadcast(
            "user_left",
            JSONObject()
                .put(
                    "user",
                    JSONObject()
                        .put("id", clientId)
                        .put("name", conn.name)
                )
                .put(
                    "reason",
                    if (explicitLeave) "left" else "disconnected"
                )
                .put("participants_count", remaining.size)
        )

        if (!explicitLeave && hostId == clientId &&
            !stillPresent && running
        ) {
            // El anfitrión en proceso no se cae por red: si
            // su participación desaparece sin salir, la sala
            // termina y los invitados reciben el aviso en vez
            // de quedarse colgados. Sin gracia ni reconexión:
            // no hay socket que pueda volver.
            endRoomFromHostLocked()
        }
    }

    /** Fin de la sala por el anfitrión: aviso y apagado. */
    private fun endRoomFromHostLocked() {
        if (ending) return
        ending = true
        val targets = connections.filter {
            it.joined && it.clientId != hostId
        }
        val text = envelope(
            "room_closed",
            JSONObject().put(
                "message", "El anfitrión cerró la sala."
            )
        )
        for (conn in targets) conn.enqueueText(text)
        // Apagar fuera del lock y con un respiro para que el
        // aviso salga; el callback apaga el servicio Android.
        thread(name = "jam-local-end", isDaemon = true) {
            Thread.sleep(250L)
            stop()
            notifyRoomEndedOnce()
        }
    }

    // ----------------------------------------------------------
    // Chat efímero con reply y typing
    // ----------------------------------------------------------

    private fun clearTypingLocked(clientId: String, name: String) {
        if (typingUsers.remove(clientId) == null) return
        broadcast(
            "chat_typing",
            JSONObject()
                .put("user_id", clientId)
                .put("user_name", name)
                .put("typing", false)
                .put("expires_at_ms", 0L)
        )
    }

    private fun handleChat(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (!requireJoined(conn)) return
        val text = cleanString(
            payload.opt("text"), LOCAL_MAX_CHAT_TEXT
        )
        if (text.isEmpty()) {
            sendError(conn, "empty_chat", "El mensaje está vacío.")
            return
        }
        // Idempotencia: reenviar el mismo client_msg_id tras
        // reconectar devuelve el eco guardado, sin duplicar
        // ni pagar cooldown.
        val clientMsgId = cleanString(
            payload.opt("client_msg_id"), 64
        ).takeIf { it.isNotBlank() }
        if (clientMsgId != null) {
            val existing = chatByClientMsg[
                "${conn.clientId}:$clientMsgId"
            ]
            if (existing != null) {
                send(conn, "chat_message", existing)
                return
            }
        }
        if (!checkCooldown(
                conn, isChat = true,
                LOCAL_CHAT_COOLDOWN_MS, "chat"
            )
        ) {
            return
        }
        val message = JSONObject()
            .put("id", UUID.randomUUID().toString())
            .put("room_code", roomCode)
            .put("sender_id", conn.clientId)
            .put("sender_name", conn.name)
            .put("text", text)
            .put(
                "reply_to",
                cleanString(payload.opt("reply_to"), 64)
                    .takeIf { it.isNotEmpty() } ?: JSONObject.NULL
            )
            .put("server_time_ms", System.currentTimeMillis())
            .put("seq", ++chatSeq)
            .put(
                "client_msg_id",
                clientMsgId ?: JSONObject.NULL
            )
            .put("deleted", false)
        chatRing.add(message)
        while (chatRing.size > LOCAL_CHAT_RING_LIMIT) {
            chatRing.removeAt(0)
        }
        if (clientMsgId != null) {
            chatByClientMsg["${conn.clientId}:$clientMsgId"] =
                message
            val alive = chatRing.mapNotNull { stored ->
                val storedClientMsg =
                    stored.optString("client_msg_id")
                if (storedClientMsg.isEmpty()) {
                    null
                } else {
                    "${stored.optString("sender_id")}:" +
                        storedClientMsg
                }
            }.toSet()
            chatByClientMsg.keys.retainAll(alive)
        }
        conn.clientId?.let { clearTypingLocked(it, conn.name) }
        broadcast("chat_message", message)
    }

    private fun handleChatTyping(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (!conn.joined) return // silencio, como en internet
        val clientId = conn.clientId ?: return
        if (payload.optBoolean("typing", false)) {
            val now = nowMs()
            if (now - conn.lastTypingAtMs <
                LOCAL_TYPING_MIN_INTERVAL_MS
            ) {
                return
            }
            conn.lastTypingAtMs = now
            val expiresAtMs = now + LOCAL_TYPING_TTL_MS
            typingUsers[clientId] = conn.name to expiresAtMs
            broadcast(
                "chat_typing",
                JSONObject()
                    .put("user_id", clientId)
                    .put("user_name", conn.name)
                    .put("typing", true)
                    .put("expires_at_ms", expiresAtMs),
                except = conn
            )
        } else {
            clearTypingLocked(clientId, conn.name)
        }
    }

    // ----------------------------------------------------------
    // Reproducción y cola
    // ----------------------------------------------------------

    private fun handlePlaybackAction(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (!requireJoined(conn)) return
        val action = payload.optString("action")
        val actions = setOf(
            "play", "pause", "seek", "skip_next",
            "change_track", "queue_add"
        )
        if (action !in actions) {
            sendError(
                conn, "unknown_action",
                "Acción de reproducción no conocida: $action"
            )
            return
        }
        val canAdd = action == "queue_add" &&
            mode == "collaborative"
        if (!canAdd && !isHostOrCohost(conn)) {
            sendError(
                conn, "forbidden",
                if (action == "queue_add") {
                    "En esta sala solo el anfitrión añade " +
                        "a la cola."
                } else {
                    "Solo el anfitrión o co-anfitrión " +
                        "controla la reproducción."
                }
            )
            return
        }
        if (!checkCooldown(
                conn, isChat = false,
                LOCAL_PLAYBACK_COOLDOWN_MS, "playback"
            )
        ) {
            return
        }
        val requestedPosition = if (payload.has("position_ms")) {
            payload.optLong("position_ms", 0L)
        } else {
            null
        }

        if (action == "queue_add") {
            if (queue.size >= LOCAL_QUEUE_LIMIT) {
                sendError(
                    conn, "queue_full", "La cola está llena."
                )
                return
            }
            // Lote local (tracks[]) o una a una (track):
            // el lote entra entero o no entra.
            val batch = payload.optJSONArray("tracks")
            val raws = mutableListOf<JSONObject?>()
            if (batch != null && batch.length() > 0) {
                if (batch.length() > 50) {
                    sendError(
                        conn, "invalid_track",
                        "Lote demasiado grande."
                    )
                    return
                }
                for (i in 0 until batch.length()) {
                    raws.add(batch.optJSONObject(i))
                }
            } else {
                raws.add(payload.optJSONObject("track"))
            }
            if (queue.size + raws.size >
                LOCAL_QUEUE_LIMIT
            ) {
                sendError(
                    conn, "queue_full", "La cola está llena."
                )
                return
            }
            val parsed = mutableListOf<JSONObject>()
            for (raw in raws) {
                val newTrack = normalizeTrack(
                    raw, conn.name,
                    ownerId = conn.clientId
                )
                if (newTrack == null) {
                    sendError(
                        conn, "invalid_track",
                        "El track necesita id (videoId) " +
                            "y título."
                    )
                    return
                }
                parsed.add(newTrack)
            }
            queue.addAll(parsed)
            revision++
            val queueArray = JSONArray()
            queue.forEach { queueArray.put(it) }
            broadcast(
                "queue_updated",
                JSONObject()
                    .put("queue", queueArray)
                    .put("revision", revision)
                    .put("actor_id", conn.clientId)
            )
            return
        }

        var pendingCreated = false
        when (action) {
            "play" -> {
                if (pendingStart != null) {
                    // Play explícito durante la espera: suelta
                    // ya con la mini-cuenta.
                    releasePendingStartLocked(
                        "play", conn.clientId
                    )
                    return
                }
                var startedNewTrack = false
                if (track == null) {
                    if (!advanceToNextLocked(0L, true, 0L)) {
                        sendError(
                            conn, "nothing_to_play",
                            "No hay nada que reproducir."
                        )
                        return
                    }
                    startedNewTrack = true
                    pendingCreated = beginPendingStartLocked(
                        "first", LOCAL_PENDING_MANUAL_MS
                    )
                }
                if (!startedNewTrack) {
                    val duration =
                        track?.optLong("duration_ms", 0L) ?: 0L
                    val wasPlaying = isPlaying
                    basePositionMs = when {
                        requestedPosition != null ->
                            requestedPosition.coerceIn(
                                0L,
                                if (duration > 0L) {
                                    duration
                                } else {
                                    Long.MAX_VALUE
                                }
                            )
                        !isPlaying -> positionMsLocked()
                        else -> basePositionMs
                    }
                    if (!wasPlaying) {
                        // Reanudar es una suelta sincronizada
                        // igual que el arranque: posición
                        // congelada y mini-cuenta de 500 ms
                        // en el reloj del anfitrión. Quien
                        // manda tampoco suena al toque; sin
                        // esto arrancaba en el toque y el
                        // invitado puerta+tránsito después.
                        anchorServerTimeMs = nowMs() +
                            LOCAL_PENDING_RELEASE_COUNTDOWN_MS
                        startsAtMs = anchorServerTimeMs
                    } else {
                        anchorServerTimeMs = nowMs()
                        startsAtMs = 0L
                    }
                }
                isPlaying = !pendingCreated
            }
            "pause" -> {
                pendingStart = null
                val current = track
                if (current == null) {
                    sendError(
                        conn, "nothing_to_play",
                        "No hay nada sonando."
                    )
                    return
                }
                val duration =
                    current.optLong("duration_ms", 0L)
                basePositionMs = if (requestedPosition != null) {
                    requestedPosition.coerceIn(
                        0L,
                        if (duration > 0L) {
                            duration
                        } else {
                            Long.MAX_VALUE
                        }
                    )
                } else {
                    positionMsLocked()
                }
                anchorServerTimeMs = nowMs()
                startsAtMs = 0L
                isPlaying = false
            }
            "seek" -> {
                pendingStart = null
                val current = track
                if (current == null || requestedPosition == null) {
                    sendError(
                        conn, "invalid_seek",
                        "seek necesita track sonando y " +
                            "position_ms."
                    )
                    return
                }
                val duration =
                    current.optLong("duration_ms", 0L)
                basePositionMs = requestedPosition.coerceIn(
                    0L,
                    if (duration > 0L) {
                        duration
                    } else {
                        Long.MAX_VALUE
                    }
                )
                // Seek en plena mini-cuenta: cancela la
                // suelta y queda en pausa en la posición
                // pedida; el play siguiente suelta parejo.
                if (isPlaying && startsAtMs > nowMs()) {
                    isPlaying = false
                }
                anchorServerTimeMs = nowMs()
                startsAtMs = 0L
            }
            "skip_next" -> {
                val wasPlaying = isPlaying || track == null ||
                    pendingStart != null
                pendingStart = null
                if (!advanceToNextLocked(0L, wasPlaying, 0L)) {
                    track = null
                    basePositionMs = 0L
                    anchorServerTimeMs = nowMs()
                    startsAtMs = 0L
                    isPlaying = false
                } else if (wasPlaying) {
                    pendingCreated = beginPendingStartLocked(
                        "manual", LOCAL_PENDING_MANUAL_MS
                    )
                    if (!pendingCreated) isPlaying = true
                }
            }
            "change_track" -> {
                val newTrack = normalizeTrack(
                    payload.optJSONObject("track"), conn.name,
                    ownerId = conn.clientId,
                    preserveOwnerFrom = listOfNotNull(track) +
                        queue
                )
                if (newTrack == null) {
                    sendError(
                        conn, "invalid_track",
                        "El track necesita id (videoId) y título."
                    )
                    return
                }
                track = newTrack
                // La que entra a sonar sale de la cola (una
                // ocurrencia), igual que en internet.
                val queueIndex = queue.indexOfFirst {
                    it.optString("id") ==
                        newTrack.optString("id")
                }
                if (queueIndex >= 0) queue.removeAt(queueIndex)
                val willPlay =
                    payload.optBoolean("is_playing", true)
                pendingStart = null
                basePositionMs = 0L
                if (willPlay) {
                    anchorServerTimeMs = nowMs()
                    startsAtMs = 0L
                    isPlaying = false
                    pendingCreated = beginPendingStartLocked(
                        "manual", LOCAL_PENDING_MANUAL_MS
                    )
                    if (!pendingCreated) isPlaying = true
                } else {
                    anchorServerTimeMs = nowMs()
                    startsAtMs = 0L
                    isPlaying = false
                }
            }
        }
        commitPlaybackLocked(action, conn.clientId)
        if (pendingCreated) broadcastStartProgress()
    }

    private fun handleTrackReady(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (!requireJoined(conn)) return
        val pending = pendingStart ?: return
        // Ack de un arranque viejo: ignorado en silencio.
        if (payload.optString("start_id") != pending.startId ||
            payload.optString("video_id") != pending.videoId
        ) {
            return
        }
        val clientId = conn.clientId ?: return
        if (clientId !in pending.expectedIds) {
            pending.expectedIds.add(clientId)
        }
        val ready = payload.optBoolean("ready", true)
        val addTo = if (ready) {
            pending.readyIds
        } else {
            pending.failedIds
        }
        val removeFrom = if (ready) {
            pending.failedIds
        } else {
            pending.readyIds
        }
        if (clientId !in addTo) addTo.add(clientId)
        removeFrom.remove(clientId)
        broadcastStartProgress()
        maybeReleasePendingStartLocked()
    }

    private fun handleQueueUpdate(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (!requireJoined(conn)) return
        if (!isHostOrCohost(conn)) {
            sendError(
                conn, "forbidden",
                "Solo el anfitrión o co-anfitrión ordena " +
                    "la cola."
            )
            return
        }
        if (!checkCooldown(
                conn, isChat = false,
                LOCAL_PLAYBACK_COOLDOWN_MS, "playback"
            )
        ) {
            return
        }
        val newQueue = payload.optJSONArray("queue")
        if (newQueue != null) {
            if (newQueue.length() > LOCAL_QUEUE_LIMIT) {
                sendError(
                    conn, "queue_full",
                    "La cola admite máximo " +
                        "$LOCAL_QUEUE_LIMIT canciones."
                )
                return
            }
            val parsed = mutableListOf<JSONObject>()
            for (i in 0 until newQueue.length()) {
                val parsedTrack = normalizeTrack(
                    newQueue.optJSONObject(i), conn.name,
                    ownerId = conn.clientId,
                    preserveOwnerFrom = queue
                )
                if (parsedTrack == null) {
                    sendError(
                        conn, "invalid_track",
                        "El track necesita id (videoId) " +
                            "y título."
                    )
                    return
                }
                parsed.add(parsedTrack)
            }
            queue.clear()
            queue.addAll(parsed)
        } else {
            when (payload.optString("action")) {
                "clear" -> queue.clear()
                "remove" -> {
                    val index = payload.optInt("index", -1)
                    if (index !in queue.indices) {
                        sendError(
                            conn, "invalid_index",
                            "Índice de cola fuera de rango."
                        )
                        return
                    }
                    queue.removeAt(index)
                }
                "move" -> {
                    val from = payload.optInt("from_index", -1)
                    val to = payload.optInt("to_index", -1)
                    if (from !in queue.indices ||
                        to !in queue.indices
                    ) {
                        sendError(
                            conn, "invalid_index",
                            "Índices de cola fuera de rango."
                        )
                        return
                    }
                    val moved = queue.removeAt(from)
                    queue.add(to, moved)
                }
                else -> {
                    sendError(
                        conn, "invalid_queue_update",
                        "queue_update necesita queue, o " +
                            "action clear/remove/move."
                    )
                    return
                }
            }
        }
        revision++
        val queueArray = JSONArray()
        queue.forEach { queueArray.put(it) }
        broadcast(
            "queue_updated",
            JSONObject()
                .put("queue", queueArray)
                .put("revision", revision)
                .put("actor_id", conn.clientId)
        )
    }

    // ----------------------------------------------------------
    // Roles y modo
    // ----------------------------------------------------------

    private fun targetConnection(
        conn: ClientConnection,
        payload: JSONObject
    ): ClientConnection? {
        val targetId = cleanString(
            payload.optString("target_id")
                .ifBlank { payload.optString("user_id") },
            64
        )
        val target = participantsLocked().firstOrNull {
            it.clientId == targetId
        }
        if (target == null) {
            sendError(
                conn, "target_not_found",
                "Esa persona no está en la sala."
            )
        }
        return target
    }

    private fun handleGrantHost(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (!requireJoined(conn)) return
        if (hostId != conn.clientId) {
            sendError(
                conn, "forbidden",
                "Solo el anfitrión nombra co-anfitrión."
            )
            return
        }
        val target = targetConnection(conn, payload) ?: return
        if (target.clientId == conn.clientId) {
            sendError(
                conn, "invalid_target",
                "Ya eres el anfitrión."
            )
            return
        }
        val previous = cohostId
        cohostId = target.clientId
        broadcast(
            "cohost_changed",
            JSONObject()
                .put("cohost_id", cohostId)
                .put("cohost_name", target.name)
                .put(
                    "previous_cohost_id",
                    previous ?: JSONObject.NULL
                )
                .put("participants", participantsPayload())
        )
    }

    private fun handleRevokeHost(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (!requireJoined(conn)) return
        if (hostId != conn.clientId) {
            sendError(
                conn, "forbidden",
                "Solo el anfitrión quita al co-anfitrión."
            )
            return
        }
        val targetId = cleanString(
            payload.optString("target_id")
                .ifBlank { payload.optString("user_id") },
            64
        )
        if (targetId.isNotEmpty() && targetId != cohostId) {
            sendError(
                conn, "invalid_target",
                "Esa persona no es el co-anfitrión."
            )
            return
        }
        val previous = cohostId
        cohostId = null
        broadcast(
            "cohost_changed",
            JSONObject()
                .put("cohost_id", JSONObject.NULL)
                .put("cohost_name", JSONObject.NULL)
                .put(
                    "previous_cohost_id",
                    previous ?: JSONObject.NULL
                )
                .put("participants", participantsPayload())
        )
    }

    private fun handleChangeRoomMode(
        conn: ClientConnection,
        payload: JSONObject
    ) {
        if (!requireJoined(conn)) return
        if (hostId != conn.clientId) {
            sendError(
                conn, "forbidden",
                "Solo el anfitrión cambia el modo de la sala."
            )
            return
        }
        val newMode = payload.optString("mode")
        if (newMode != "collaborative" && newMode != "host_only") {
            sendError(
                conn, "invalid_mode",
                "mode debe ser collaborative u host_only."
            )
            return
        }
        mode = newMode
        broadcast(
            "room_mode_changed",
            JSONObject()
                .put("mode", mode)
                .put("actor_id", conn.clientId)
        )
    }
}
