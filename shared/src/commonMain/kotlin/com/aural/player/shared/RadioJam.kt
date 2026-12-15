// Radio Aural + salas Jam: cliente compartido (Android y PC).
//
// El servidor NO transmite audio: solo sincroniza estado por
// WebSocket (canción, posición, cola, chat) con sobres JSON
// {type, payload} y cada equipo reproduce la canción por su
// cuenta con el streaming que Aural ya tiene. Código propio,
// reimplementado desde la instrucción de Dahel (2026-12-10/14);
// nada copiado de LastWave.
//
// La URL del servidor es UNA constante configurable:
// [RADIO_JAM_WS_URL]. El Worker ya está desplegado por Dahel
// (2026-12-14) y GET /rooms sale del mismo origen (wss -> https).
// Si el servidor no responde, la pantalla lo dice claro y la app
// sigue normal, sin crashear ni bloquear la reproducción local.
package com.aural.player.shared

import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlin.math.abs

/**
 * URL WebSocket del servidor de Radio/Jam (Cloudflare Workers,
 * desplegado por Dahel el 2026-12-14). Es el único sitio que hay
 * que tocar si cambia: las estaciones se piden por GET /rooms
 * derivado de este origen.
 */
const val RADIO_JAM_WS_URL: String =
    "wss://aural-radio-server.feisbucfalzo.workers.dev/ws"

/** True si hay servidor configurado. */
fun radioJamConfigured(): Boolean =
    RADIO_JAM_WS_URL.startsWith("ws://") || RADIO_JAM_WS_URL.startsWith("wss://")

/** Origen https del servidor, derivado del wss configurado. */
fun radioJamHttpBase(): String? {
    if (!radioJamConfigured()) return null
    val http = when {
        RADIO_JAM_WS_URL.startsWith("wss://") ->
            "https://" + RADIO_JAM_WS_URL.removePrefix("wss://")
        else -> "http://" + RADIO_JAM_WS_URL.removePrefix("ws://")
    }
    // Fuera la ruta del socket (/ws): /rooms cuelga de la raíz.
    val schemeEnd = http.indexOf("://") + 3
    val pathStart = http.indexOf('/', schemeEnd)
    return if (pathStart < 0) http else http.substring(0, pathStart)
}

/** Una canción del protocolo: el id es el videoId online. */
data class JamTrack(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val coverUrl: String? = null,
    val durationMs: Long = 0L,
    val source: String = "youtube",
    val suggestedBy: String? = null
)

/** Participante de una sala. role: host / cohost / listener / admin. */
data class JamParticipant(
    val id: String,
    val name: String,
    val role: String = "listener",
    val muted: Boolean = false
) {
    val isHost: Boolean get() = role == "host"
    val isCohost: Boolean get() = role == "cohost"
}

/** Mensaje de chat de la sala. */
data class JamChatMessage(
    val id: String,
    val userId: String = "",
    val userName: String = "",
    val text: String,
    val replyTo: String? = null,
    val serverTimeMs: Long = 0L
)

/** Sala (permanente de radio o privada Jam). */
data class JamRoom(
    val code: String,
    val name: String = "",
    val mode: String = "collaborative",
    val permanent: Boolean = false,
    val radio: Boolean = false,
    val hostId: String? = null,
    val listeners: Int = 0,
    val stationMode: String? = null,
    val listSize: Int = 0,
    val nowPlayingTitle: String? = null,
    val nowPlayingArtist: String? = null,
    val nowPlayingCoverUrl: String? = null
) {
    val isStation: Boolean get() = permanent || radio
    val isCollaborative: Boolean get() = mode != "host_only"
}

/** Estado de reproducción sincronizado que manda el servidor. */
data class JamPlayback(
    val track: JamTrack? = null,
    val positionMs: Long = 0L,
    val serverTimeMs: Long = 0L,
    val isPlaying: Boolean = false,
    val queue: List<JamTrack> = emptyList(),
    val revision: Long = 0L
)

enum class JamConnection { IDLE, CONNECTING, CONNECTED, RECONNECTING, UNCONFIGURED, ERROR }

/** Estado completo que pinta la pantalla Radio/Jam. */
data class RadioJamState(
    val connection: JamConnection = JamConnection.IDLE,
    val stations: List<JamRoom> = emptyList(),
    val stationsError: String? = null,
    val loadingStations: Boolean = false,
    val room: JamRoom? = null,
    val participants: List<JamParticipant> = emptyList(),
    val playback: JamPlayback = JamPlayback(),
    val chat: List<JamChatMessage> = emptyList(),
    val selfId: String? = null,
    val selfRole: String = "listener",
    /** auto / admin en estaciones permanentes; null en privadas. */
    val stationMode: String? = null,
    /** Lista curada de la estación (solo llega con admin o en el sync). */
    val stationList: List<JamTrack> = emptyList(),
    val adminAuthed: Boolean = false,
    val notice: String? = null,
    /** Fin del cooldown de chat/acciones (epoch ms local), 0 = libre. */
    val cooldownUntilMs: Long = 0L,
    val displayName: String = ""
) {
    val inRoom: Boolean get() = room != null
    val isHost: Boolean get() = selfRole == "host"
    val isCohost: Boolean get() = selfRole == "cohost"
    /** Puede mandar la reproducción: anfitrión, co-anfitrión o admin en vivo. */
    val canControl: Boolean
        get() = isHost || isCohost ||
            (adminAuthed && room?.isStation == true)
    /** Puede añadir a la cola: quien manda, o todos en colaborativo. */
    val canAddToQueue: Boolean
        get() = canControl ||
            (room?.isStation != true && room?.isCollaborative == true)
}

/**
 * Puente al reproductor de cada plataforma. Android lo implementa
 * con el streaming online que ya tiene (videoId -> Song); PC aún
 * no reproduce online por videoId, así que su puente es honesto:
 * [canPlayOnline] false y la pantalla lo avisa sin fingir audio.
 */
interface JamPlaybackBridge {
    val canPlayOnline: Boolean get() = true

    /** Pone [tracks] como cola desde [startIndex] en [positionMs]. */
    suspend fun playTracks(
        tracks: List<JamTrack>,
        startIndex: Int,
        positionMs: Long,
        playing: Boolean
    )

    /** Sustituye lo que viene después de la actual sin reiniciarla. */
    suspend fun replaceUpcoming(tracks: List<JamTrack>)

    fun setPlaying(playing: Boolean)
    fun seekTo(positionMs: Long)

    /** videoId de lo que suena ahora, o null si es local / nada. */
    fun currentVideoId(): String?
    fun currentPositionMs(): Long
    fun isPlaying(): Boolean
    fun isBuffering(): Boolean

    /**
     * Hasta dónde hay audio ya cargado de la pista actual.
     * La corrección de deriva solo salta dentro de ese tramo:
     * saltar fuera reinicia la carga y, en red lenta, cada
     * salto vuelve a pagar la espera completa sin sonar.
     */
    fun bufferedPositionMs(): Long = 0L

    /** Reanuda en [positionMs] preparando el reproductor si hace falta. */
    fun resumeAt(positionMs: Long) {
        seekTo(positionMs)
        setPlaying(true)
    }

    /** Último videoId que no se pudo reproducir en este equipo. */
    fun failedVideoId(): String? = null

    /** Activa/desactiva el salto silencioso ante fallos (Radio/Jam). */
    fun setJamActive(active: Boolean) {}

    /**
     * Identidad privada persistente de este equipo (UUID), para
     * que el servidor reconozca reconexiones. Nunca se muestra.
     */
    fun clientId(): String = newJamClientId()
}

/** UUID aleatorio sin dependencias (identidad privada Jam). */
fun newJamClientId(): String {
    val hex = "0123456789abcdef"
    val random = kotlin.random.Random(SystemDates.nowEpochMillis())
    fun part(length: Int): String =
        (1..length).map { hex[random.nextInt(16)] }.joinToString("")
    return "${part(8)}-${part(4)}-4${part(3)}-" +
        "${"89ab"[random.nextInt(4)]}${part(3)}-${part(12)}"
}

/**
 * Cliente Radio/Jam: conexión WebSocket con reconexión y backoff,
 * sincronía de reproducción, radio en vivo que deshace pausa/salto
 * del oyente, salas privadas con anfitrión y modo admin/DJ.
 *
 * La clave de admin vive SOLO en memoria de sesión (nunca se
 * persiste ni va en la APK): se pide en la pantalla y se olvida
 * al salir de la sala.
 */
class RadioJamController(
    private val bridge: JamPlaybackBridge
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow(
        RadioJamState(
            connection = if (radioJamConfigured()) {
                JamConnection.IDLE
            } else {
                JamConnection.UNCONFIGURED
            }
        )
    )
    val state: StateFlow<RadioJamState> = _state.asStateFlow()

    private var session: DefaultClientWebSocketSession? = null
    private var connectionJob: Job? = null
    private var tickJob: Job? = null
    private var pingJob: Job? = null

    // Intención de sala: qué pedir al (re)conectar.
    private sealed interface Intent {
        data class Join(val code: String) : Intent
        data class Create(val roomName: String, val mode: String) : Intent
    }

    private val clientId: String = bridge.clientId()

    private var intent: Intent? = null
    private var wantConnected = false
    private var displayName: String = ""

    /** Clave admin en memoria de sesión; jamás a disco. */
    private var adminKey: String? = null

    // Reloj del servidor: serverNow = localNow + offset.
    private var serverOffsetMs: Long = 0L
    private var lastRevision: Long = -1L

    // Gracia tras aplicar un sync: no pelear con el reproductor
    // mientras carga la pista (buffering, seek en curso).
    private var applyGraceUntilMs: Long = 0L
    private var lastEnforceMs: Long = 0L
    private var lastFailedNoticeId: String? = null
    private var lastLagNoticeMs: Long = 0L
    private var lastBroadcastMs: Long = 0L
    private var lastLocalNoticeMs: Long = 0L

    private fun nowMs(): Long = SystemDates.nowEpochMillis()
    private fun serverNowMs(): Long = nowMs() + serverOffsetMs

    private fun update(transform: (RadioJamState) -> RadioJamState) {
        _state.value = transform(_state.value)
    }

    fun setNotice(text: String?) = update { it.copy(notice = text) }

    // ----------------------------------------------------------
    // Estaciones (GET /rooms)
    // ----------------------------------------------------------

    /** Refresca las estaciones permanentes con oyentes en vivo. */
    fun refreshStations() {
        val base = radioJamHttpBase()
        if (base == null) {
            update {
                it.copy(
                    connection = JamConnection.UNCONFIGURED,
                    stationsError = null,
                    loadingStations = false
                )
            }
            return
        }
        update { it.copy(loadingStations = true, stationsError = null) }
        scope.launch {
            val client = createHttpClient()
            try {
                val response = client.get("$base/rooms")
                if (response.status != HttpStatusCode.OK) {
                    update {
                        it.copy(
                            loadingStations = false,
                            stationsError = "El servidor de radio no responde " +
                                "(${response.status.value}). La app sigue normal."
                        )
                    }
                    return@launch
                }
                val rooms = parseRooms(response.bodyAsText())
                update {
                    it.copy(
                        loadingStations = false,
                        stations = rooms,
                        stationsError = if (rooms.isEmpty()) {
                            "El servidor no devolvió estaciones todavía."
                        } else {
                            null
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                update {
                    it.copy(
                        loadingStations = false,
                        stationsError = "Sin conexión con el servidor de radio. " +
                            "Revisa tu internet; tu música local sigue igual."
                    )
                }
            } finally {
                client.close()
            }
        }
    }

    private fun parseRooms(text: String): List<JamRoom> {
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull()
            ?: return emptyList()
        val array: JsonArray = when (root) {
            is JsonArray -> root
            is JsonObject -> (root["rooms"] as? JsonArray)
                ?: (root["stations"] as? JsonArray)
                ?: return emptyList()
            else -> return emptyList()
        }
        return array.mapNotNull { element ->
            (element as? JsonObject)?.let { parseRoom(it) }
        }
    }

    // ----------------------------------------------------------
    // Entrar / crear / salir
    // ----------------------------------------------------------

    fun joinRoom(code: String, name: String) {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.isEmpty()) {
            setNotice("Escribe el código de la sala.")
            return
        }
        displayName = name.trim().ifBlank { "Invitado" }
        intent = Intent.Join(cleanCode)
        connect()
    }

    fun createRoom(roomName: String, mode: String, name: String) {
        displayName = name.trim().ifBlank { "Invitado" }
        intent = Intent.Create(
            roomName.trim().ifBlank { "Sala de $displayName" },
            if (mode == "host_only") "host_only" else "collaborative"
        )
        connect()
    }

    /** Sale de la sala: libera los controles al instante. */
    fun leaveRoom() {
        wantConnected = false
        bridge.setJamActive(false)
        intent = null
        adminKey = null
        val current = session
        session = null
        tickJob?.cancel()
        pingJob?.cancel()
        connectionJob?.cancel()
        scope.launch {
            runCatching {
                if (current != null) {
                    current.send(
                        Frame.Text(envelope("leave_room", buildJsonObject { }))
                    )
                    current.close()
                }
            }
        }
        lastRevision = -1L
        update {
            it.copy(
                connection = if (radioJamConfigured()) {
                    JamConnection.IDLE
                } else {
                    JamConnection.UNCONFIGURED
                },
                room = null,
                participants = emptyList(),
                playback = JamPlayback(),
                chat = emptyList(),
                selfId = null,
                selfRole = "listener",
                stationMode = null,
                stationList = emptyList(),
                adminAuthed = false,
                cooldownUntilMs = 0L
            )
        }
        refreshStations()
    }

    private fun connect() {
        if (!radioJamConfigured()) {
            update {
                it.copy(
                    connection = JamConnection.UNCONFIGURED,
                    notice = "El servidor de Radio Aural aún no está " +
                        "configurado en esta versión."
                )
            }
            return
        }
        if (connectionJob?.isActive == true && session != null) {
            // Ya hay socket: se manda la intención directamente.
            scope.launch { sendIntent() }
            return
        }
        wantConnected = true
        connectionJob?.cancel()
        connectionJob = scope.launch {
            var backoffMs = 1000L
            while (wantConnected) {
                update {
                    it.copy(
                        connection = if (backoffMs > 1000L) {
                            JamConnection.RECONNECTING
                        } else {
                            JamConnection.CONNECTING
                        },
                        displayName = displayName
                    )
                }
                val client = createRadioHttpClient()
                try {
                    val socketUrl = when (val current = intent) {
                        is Intent.Create -> "$RADIO_JAM_WS_URL?create=1"
                        is Intent.Join ->
                            "$RADIO_JAM_WS_URL?room=${current.code}"
                        null -> RADIO_JAM_WS_URL
                    }
                    client.webSocket(urlString = socketUrl) {
                        session = this
                        bridge.setJamActive(true)
                        backoffMs = 1000L
                        update { it.copy(connection = JamConnection.CONNECTED) }
                        sendIntent()
                        // Re-autenticar admin tras reconectar (la clave
                        // sigue solo en memoria de esta sesión).
                        adminKey?.let { key ->
                            sendEnvelope("admin_auth", buildJsonObject {
                                put("admin_key", key)
                            })
                        }
                        startPing()
                        startTick()
                        for (frame in incoming) {
                            if (frame is Frame.Text) {
                                handleMessage(frame.readText())
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    client.close()
                    throw e
                } catch (_: Exception) {
                    // Servidor caído / sin red: se reintenta con
                    // backoff sin bloquear nada de la app.
                } finally {
                    session = null
                    client.close()
                }
                if (!wantConnected) break
                update {
                    it.copy(
                        connection = JamConnection.RECONNECTING,
                        notice = "Conexión perdida. Reintentando…"
                    )
                }
                delay(backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
            }
        }
    }

    private suspend fun sendIntent() {
        when (val current = intent) {
            is Intent.Join -> sendEnvelope("join_room", buildJsonObject {
                put("code", current.code)
                put("name", displayName)
                put("client_id", clientId)
            })
            is Intent.Create -> sendEnvelope("create_room", buildJsonObject {
                put("name", displayName)
                put("mode", current.mode)
                put("room_name", current.roomName)
                put("client_id", clientId)
            })
            null -> Unit
        }
    }

    /**
     * Ping de mantenimiento EXACTO {"type":"ping","payload":{}}:
     * el servidor lo responde en el runtime sin despertar la sala
     * (auto-response). Nada de pings frecuentes: uno al conectar
     * y luego cada 4 minutos.
     */
    private fun startPing() {
        pingJob?.cancel()
        pingJob = scope.launch {
            while (wantConnected && session != null) {
                sendEnvelope("ping", buildJsonObject { })
                delay(240_000L)
            }
        }
    }

    // ----------------------------------------------------------
    // Acciones del cliente
    // ----------------------------------------------------------

    fun sendChat(text: String, replyTo: String? = null) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        scope.launch {
            sendEnvelope("send_chat", buildJsonObject {
                put("text", clean)
                if (replyTo != null) put("reply_to", replyTo)
            })
        }
    }

    /** Añade una canción a la cola (colaborativo o quien manda). */
    fun addToQueue(track: JamTrack) {
        val suggested = track.copy(suggestedBy = displayName)
        scope.launch {
            sendEnvelope("playback_action", buildJsonObject {
                put("action", "queue_add")
                put("track", trackToJson(suggested))
            })
        }
    }

    /** Pone una canción ahora (solo quien manda / admin en vivo). */
    fun playTrackNow(track: JamTrack) {
        scope.launch {
            sendEnvelope("playback_action", buildJsonObject {
                put("action", "change_track")
                put("track", trackToJson(track.copy(suggestedBy = displayName)))
                put("position_ms", 0L)
                put("is_playing", true)
            })
        }
    }

    fun hostPlayPause(playing: Boolean) {
        // Sin pista actual, la posición local es de otra canción
        // (o de nada): mandar 0 y el servidor arranca la cola
        // desde el principio de su primera canción.
        val positionMs = if (_state.value.playback.track != null) {
            bridge.currentPositionMs()
        } else {
            0L
        }
        scope.launch {
            sendEnvelope("playback_action", buildJsonObject {
                put("action", if (playing) "play" else "pause")
                put("position_ms", positionMs)
                put("is_playing", playing)
            })
        }
    }

    /**
     * Reproduce la cola de la sala: si ya hay pista, la reanuda;
     * si no, el servidor toma la primera de la cola. Es el botón
     * «Reproducir la cola» de quien manda.
     */
    fun playQueueNow() {
        val playback = _state.value.playback
        if (playback.track == null && playback.queue.isEmpty()) {
            setNotice(
                "La cola está vacía: añade la primera canción " +
                    "y después toca Reproducir."
            )
            return
        }
        hostPlayPause(true)
    }

    fun hostSeek(positionMs: Long) {
        scope.launch {
            sendEnvelope("playback_action", buildJsonObject {
                put("action", "seek")
                put("position_ms", positionMs.coerceAtLeast(0L))
            })
        }
    }

    fun hostSkipNext() {
        scope.launch {
            sendEnvelope("playback_action", buildJsonObject {
                put("action", "skip_next")
                put("position_ms", 0L)
            })
        }
    }

    /** Reordena/quita de la cola: se manda la cola completa nueva. */
    fun updateQueue(queue: List<JamTrack>) {
        scope.launch {
            sendEnvelope("queue_update", buildJsonObject {
                put("queue", buildJsonArray {
                    queue.forEach { add(trackToJson(it)) }
                })
            })
        }
    }

    fun grantCohost(userId: String) = hostAction("grant_host", userId)
    fun transferHost(userId: String) = hostAction("transfer_host", userId)
    fun revokeCohost(userId: String) = hostAction("revoke_host", userId)

    private fun hostAction(type: String, userId: String) {
        scope.launch {
            sendEnvelope(type, buildJsonObject { put("target_id", userId) })
        }
    }

    fun changeRoomMode(mode: String) {
        scope.launch {
            sendEnvelope("change_room_mode", buildJsonObject {
                put("mode", if (mode == "host_only") "host_only" else "collaborative")
            })
        }
    }

    // ----------------------------------------------------------
    // Admin / DJ (clave solo en memoria de sesión)
    // ----------------------------------------------------------

    fun adminAuth(key: String) {
        val clean = key.trim()
        if (clean.isEmpty()) {
            setNotice("Escribe la clave de admin.")
            return
        }
        adminKey = clean
        scope.launch {
            // Si la clave es válida, el servidor responde
            // admin_authenticated y ahí se pide la lista; si no,
            // error unauthorized tal cual y no se abre nada.
            sendEnvelope("admin_auth", buildJsonObject {
                put("admin_key", clean)
            })
        }
    }

    fun adminTakeover() {
        scope.launch {
            sendEnvelope("admin_takeover", buildJsonObject { })
        }
    }

    fun adminRelease() {
        scope.launch {
            sendEnvelope("admin_release", buildJsonObject { })
        }
    }

    /** action: mute / unmute / kick. */
    fun adminModerate(action: String, userId: String) {
        scope.launch {
            sendEnvelope("admin_moderate", buildJsonObject {
                put("action", action)
                put("target_id", userId)
            })
        }
    }

    /** Pide la lista curada de la estación (solo admin). */
    fun requestStationPlaylist() {
        scope.launch {
            sendEnvelope("station_playlist_get", buildJsonObject { })
        }
    }

    /** Añade un track completo a la lista de la estación (solo admin). */
    fun stationPlaylistAdd(track: JamTrack) {
        scope.launch {
            sendEnvelope("station_playlist_add", buildJsonObject {
                put("track", trackToJson(track))
            })
        }
    }

    /** Quita un videoId de la lista de la estación (solo admin). */
    fun stationPlaylistRemove(videoId: String) {
        scope.launch {
            sendEnvelope("station_playlist_remove", buildJsonObject {
                put("video_id", videoId)
            })
        }
    }

    /** Reordena la lista de la estación (solo admin). */
    fun stationPlaylistReorder(videoIds: List<String>) {
        scope.launch {
            sendEnvelope("station_playlist_reorder", buildJsonObject {
                put("video_ids", buildJsonArray {
                    videoIds.forEach { add(JsonPrimitive(it)) }
                })
            })
        }
    }

    // ----------------------------------------------------------
    // Mensajes del servidor
    // ----------------------------------------------------------

    private fun handleMessage(text: String) {
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull()
            as? JsonObject ?: return
        val type = root.str("type") ?: return
        val payload = (root["payload"] as? JsonObject) ?: root
        when (type) {
            "room_created", "sync_state" -> applySyncState(payload)
            "sync_playback" -> {
                val playbackObj = (payload["playback"] as? JsonObject) ?: payload
                // Eco propio: actor_id soy yo; applyPlayback ya no
                // toca nada si lo local coincide con lo esperado.
                applyPlayback(parsePlayback(playbackObj), force = false)
                payload.obj("room")?.let { roomObj ->
                    update { it.copy(room = parseRoom(roomObj, it.room)) }
                }
            }
            "queue_updated" -> {
                val queue = payload.trackList("queue")
                    ?: payload.trackList("tracks")
                    ?: emptyList()
                val revision = payload.long("revision")
                if (revision != null && revision < lastRevision) return
                if (revision != null) lastRevision = revision
                update {
                    it.copy(playback = it.playback.copy(queue = queue))
                }
                scope.launch {
                    if (bridge.canPlayOnline) bridge.replaceUpcoming(queue)
                }
            }
            "user_joined" -> {
                val participant = parseParticipant(
                    payload.obj("user") ?: payload.obj("participant") ?: payload
                ) ?: return
                update { state ->
                    if (state.participants.any { it.id == participant.id }) {
                        state
                    } else {
                        state.copy(
                            participants = state.participants + participant
                        )
                    }
                }
            }
            "user_left" -> {
                val userId = payload.str("user_id") ?: payload.str("id")
                    ?: payload.str("target_id")
                    ?: payload.obj("user")?.str("id")
                    ?: payload.obj("participant")?.str("id") ?: return
                update { state ->
                    state.copy(
                        participants = state.participants.filter { it.id != userId }
                    )
                }
            }
            "chat_message" -> {
                val message = parseChat(
                    payload.obj("message") ?: payload
                ) ?: return
                update { state ->
                    if (state.chat.any { it.id == message.id }) {
                        state
                    } else {
                        state.copy(chat = (state.chat + message).takeLast(200))
                    }
                }
            }
            "host_changed", "cohost_changed" -> {
                val participants = payload.participantList()
                val hostId = payload.str("host_id")
                val cohostId = payload.str("cohost_id")
                    ?: payload.str("user_id")
                update { state ->
                    var next = state
                    if (participants != null) {
                        next = next.copy(participants = participants)
                    } else if (type == "host_changed" && hostId != null) {
                        next = next.copy(
                            participants = next.participants.map {
                                it.copy(
                                    role = if (it.id == hostId) {
                                        "host"
                                    } else if (it.role == "host") {
                                        "listener"
                                    } else {
                                        it.role
                                    }
                                )
                            },
                            room = next.room?.copy(hostId = hostId)
                        )
                    } else if (type == "cohost_changed" && cohostId != null) {
                        val granted = payload.bool("granted") ?: true
                        next = next.copy(
                            participants = next.participants.map {
                                if (it.id == cohostId && !it.isHost) {
                                    it.copy(
                                        role = if (granted) "cohost" else "listener"
                                    )
                                } else {
                                    it
                                }
                            }
                        )
                    }
                    next.copy(selfRole = roleOf(next))
                }
            }
            "room_mode_changed" -> {
                val mode = payload.str("mode") ?: return
                update { state ->
                    state.copy(room = state.room?.copy(mode = mode))
                }
            }
            "station_mode" -> {
                val mode = payload.str("station_mode")
                    ?: payload.str("mode") ?: return
                update { state ->
                    state.copy(
                        stationMode = mode,
                        // Si el servidor confirma modo admin tras
                        // admin_auth/takeover, la clave era buena.
                        adminAuthed = state.adminAuthed ||
                            (adminKey != null && mode == "admin")
                    )
                }
            }
            "station_playlist" -> {
                // Solo llega a conexiones admin: recibirla confirma
                // que el admin_auth fue válido y abre el editor.
                val list = payload.trackList("tracks")
                    ?: payload.trackList("playlist")
                    ?: payload.trackList("list")
                    ?: payload.trackList("queue")
                    ?: emptyList()
                update {
                    it.copy(stationList = list, adminAuthed = true)
                }
            }
            "admin_authenticated" -> {
                update { it.copy(adminAuthed = true, notice = null) }
                requestStationPlaylist()
            }
            "moderation" -> {
                val action = payload.str("action") ?: ""
                val targetId = payload.str("target_id")
                    ?: payload.str("user_id")
                if (targetId != null && targetId == _state.value.selfId &&
                    action == "kick"
                ) {
                    setNotice("Te han expulsado de la sala.")
                    leaveRoom()
                    return
                }
                if (targetId != null) {
                    update { state ->
                        state.copy(
                            participants = state.participants.map {
                                if (it.id == targetId) {
                                    it.copy(
                                        muted = when (action) {
                                            "mute" -> true
                                            "unmute" -> false
                                            else -> it.muted
                                        }
                                    )
                                } else {
                                    it
                                }
                            }
                        )
                    }
                }
            }
            "room_left" -> {
                // Confirmación del servidor al salir.
                if (!wantConnected) {
                    update {
                        it.copy(
                            room = null,
                            participants = emptyList(),
                            playback = JamPlayback(),
                            chat = emptyList()
                        )
                    }
                }
            }
            "cooldown" -> {
                val retryMs = payload.long("retry_after_ms")
                    ?: payload.long("retry_after")?.let {
                        if (it < 600L) it * 1000L else it
                    }
                    ?: 3000L
                update {
                    it.copy(
                        cooldownUntilMs = nowMs() + retryMs,
                        notice = payload.str("message")
                            ?: "Espera un momento antes de seguir."
                    )
                }
            }
            "pong" -> {
                val serverTime = payload.long("server_time_ms")
                val clientTime = payload.long("client_time_ms")
                if (serverTime != null && clientTime != null) {
                    val rtt = (nowMs() - clientTime).coerceAtLeast(0L)
                    serverOffsetMs = serverTime + rtt / 2 - nowMs()
                } else if (serverTime != null) {
                    serverOffsetMs = serverTime - nowMs()
                }
            }
            "error" -> {
                val code = payload.str("code") ?: ""
                // El error del servidor se muestra tal cual:
                // duplicate_track, playlist_full,
                // playlist_empty_not_allowed, forbidden_radio,
                // admin_takeover_required, unauthorized…
                val message = payload.str("message")
                    ?: "El servidor devolvió un error."
                val retryMs = payload.long("retry_after_ms")
                if (code == "unauthorized") {
                    adminKey = null
                    update { it.copy(adminAuthed = false, notice = message) }
                } else if (retryMs != null && retryMs > 0L) {
                    update {
                        it.copy(
                            cooldownUntilMs = nowMs() + retryMs,
                            notice = message
                        )
                    }
                } else {
                    setNotice(message)
                }
            }
        }
    }

    private fun roleOf(state: RadioJamState): String {
        val self = state.participants.firstOrNull { it.id == state.selfId }
        return self?.role ?: state.selfRole
    }

    private fun applySyncState(payload: JsonObject) {
        val roomObj = payload.obj("room")
        val room = roomObj?.let { parseRoom(it, _state.value.room) }
            ?: _state.value.room
        val participants = payload.participantList()
            ?: _state.value.participants
        val selfObj = payload.obj("self") ?: payload.obj("you")
        val selfId = selfObj?.str("id") ?: payload.str("self_id")
            ?: payload.str("user_id") ?: _state.value.selfId
        val selfRole = selfObj?.str("role")
            ?: participants.firstOrNull { it.id == selfId }?.role
            ?: _state.value.selfRole
        val chat = (payload["chat_history"] as? JsonArray)
            ?: (payload["messages"] as? JsonArray)
            ?: (payload["chat"] as? JsonArray)
        val stationMode = roomObj?.str("station_mode")
            ?: payload.str("station_mode")
            ?: _state.value.stationMode
        payload.long("server_time_ms")?.let { serverTime ->
            val estimated = serverTime - nowMs()
            if (abs(estimated) < 120_000L) serverOffsetMs = estimated
        }
        val stationList = payload.trackList("station_list")
            ?: payload.trackList("station_tracks")
            ?: payload.trackList("list")
        val isAdmin = payload.bool("is_admin")
            ?: selfObj?.bool("is_admin")
        val resolvedParticipants = participants.map { person ->
            person.copy(
                role = when (person.id) {
                    roomObj?.str("host_id") -> "host"
                    roomObj?.str("cohost_id") -> "cohost"
                    roomObj?.str("admin_id") -> "admin"
                    else -> person.role
                }
            )
        }
        update { state ->
            state.copy(
                room = room,
                participants = resolvedParticipants,
                selfId = selfId,
                selfRole = selfRole,
                stationMode = stationMode,
                stationList = stationList ?: state.stationList,
                adminAuthed = isAdmin ?: state.adminAuthed,
                chat = chat?.mapNotNull {
                    (it as? JsonObject)?.let { obj -> parseChat(obj) }
                } ?: state.chat,
                notice = null
            )
        }
        val playbackObj = payload.obj("playback")
        if (playbackObj != null) {
            var playback = parsePlayback(playbackObj)
            // La cola puede venir fuera del playback.
            if (playback.queue.isEmpty()) {
                payload.trackList("queue")?.let { queue ->
                    playback = playback.copy(queue = queue)
                }
            }
            applyPlayback(playback, force = true)
        }
    }

    /**
     * Aplica el playback del servidor al reproductor local.
     * Descarta revisiones viejas y el eco propio: si lo local ya
     * coincide con lo esperado (misma pista, mismo play/pausa,
     * deriva <= 1,5 s) no se toca nada.
     */
    private fun applyPlayback(playback: JamPlayback, force: Boolean) {
        if (!force && playback.revision in 1 until lastRevision) return
        if (playback.revision > 0L) {
            if (!force && playback.revision < lastRevision) return
            lastRevision = maxOf(lastRevision, playback.revision)
        }
        if (playback.serverTimeMs > 0L) {
            // Estimación de offset con el mensaje recién llegado;
            // el ping lo afina con el RTT medido.
            val estimated = playback.serverTimeMs - nowMs()
            if (abs(estimated) < 120_000L) serverOffsetMs = estimated
        }
        update { it.copy(playback = playback) }
        if (!bridge.canPlayOnline) return
        var track = playback.track ?: playback.queue.firstOrNull() ?: return
        var queue = if (playback.track != null) {
            playback.queue
        } else {
            playback.queue.drop(1)
        }
        if (bridge.failedVideoId() == track.id) {
            // No reproducible aquí: directo a la siguiente.
            val next = queue.firstOrNull() ?: return
            queue = queue.drop(1)
            track = next
        }
        val expected = expectedPositionMs(playback)
        val localId = bridge.currentVideoId()
        val localPos = bridge.currentPositionMs()
        val sameTrack = localId == track.id
        val drift = abs(localPos - expected)
        if (!force && sameTrack &&
            bridge.isPlaying() == playback.isPlaying && drift <= 1500L
        ) {
            // Eco propio o ya sincronizado: solo refrescar la cola.
            scope.launch { bridge.replaceUpcoming(queue) }
            return
        }
        if (sameTrack && bridge.isBuffering()) {
            // Cargando la pista del directo: un seek ahora reinicia
            // la carga y la canción nunca llega a sonar (posición
            // corriendo en pantalla, barra gris, silencio). Solo se
            // refresca la cola; al estar lista, el tick corrige la
            // deriva dentro de lo ya cargado.
            scope.launch { bridge.replaceUpcoming(queue) }
            return
        }
        if (sameTrack && bridge.isPlaying() && drift <= 15_000L) {
            // Reconexión o sync repetido con la pista ya sonando:
            // reiniciar la cola aquí mataba el audio en cada
            // reconexión. Solo cola y play/pausa; la deriva fina
            // la corrige el tick dentro del buffer.
            scope.launch {
                bridge.replaceUpcoming(queue)
                if (bridge.isPlaying() != playback.isPlaying) {
                    bridge.setPlaying(playback.isPlaying)
                }
            }
            return
        }
        applyGraceUntilMs = nowMs() + 4000L
        scope.launch {
            if (sameTrack && !force) {
                bridge.replaceUpcoming(queue)
                // Solo dentro de lo ya cargado: fuera del buffer
                // el salto reinicia la carga y no suena nunca.
                if (drift > 1500L &&
                    expected <= bridge.bufferedPositionMs()
                ) {
                    bridge.seekTo(expected)
                }
                bridge.setPlaying(playback.isPlaying)
            } else {
                bridge.playTracks(
                    tracks = listOf(track) + queue,
                    startIndex = 0,
                    positionMs = expected,
                    playing = playback.isPlaying
                )
            }
        }
    }

    /**
     * Posición esperada ahora: la del servidor más el tiempo
     * transcurrido según su reloj, acotada a la duración de la pista.
     */
    /** Posición esperada de la pista actual, para pintar el progreso. */
    fun currentExpectedPositionMs(): Long =
        expectedPositionMs(_state.value.playback)

    private fun expectedPositionMs(playback: JamPlayback): Long {
        if (!playback.isPlaying || playback.serverTimeMs <= 0L) {
            return playback.positionMs.coerceAtLeast(0L)
        }
        // Sin tope de tiempo transcurrido: el servidor no manda
        // sync periódico, así que caparlo congelaba la posición
        // esperada a los 15 s y el tick hacía seek hacia atrás en
        // bucle. El offset de reloj ya viene acotado (±120 s) y
        // el resultado se acota a la duración de la pista.
        val elapsed = (serverNowMs() - playback.serverTimeMs)
            .coerceAtLeast(0L)
        val expected = playback.positionMs + elapsed
        val duration = playback.track?.durationMs ?: 0L
        return if (duration > 0L) {
            expected.coerceIn(0L, duration)
        } else {
            expected.coerceAtLeast(0L)
        }
    }

    // ----------------------------------------------------------
    // Vigilancia: deriva, radio en vivo y difusión del anfitrión
    // ----------------------------------------------------------

    private fun startTick() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (wantConnected && session != null) {
                delay(500L)
                runCatching { tick() }
            }
        }
    }

    private fun tick() {
        val state = _state.value
        val room = state.room ?: return
        val playback = state.playback
        val track = playback.track ?: return
        if (!bridge.canPlayOnline) return
        if (nowMs() < applyGraceUntilMs) return
        val expected = expectedPositionMs(playback)
        val localId = bridge.currentVideoId()
        val localPos = bridge.currentPositionMs()
        val localPlaying = bridge.isPlaying()
        val isStation = room.isStation
        val controls = state.canControl

        // Track no reproducible en este equipo: salto en silencio
        // y reincorporación en la siguiente, nunca pegado ni
        // peleando por volver a la que falló (radio y salas).
        if (bridge.failedVideoId() == track.id) {
            if (lastFailedNoticeId != track.id) {
                lastFailedNoticeId = track.id
                setNotice(
                    "«${track.title.ifBlank { "Esa canción" }}» no " +
                        "se pudo reproducir en tu teléfono; " +
                        "sigues en la siguiente."
                )
            }
            val next = playback.queue.firstOrNull {
                it.id != track.id && it.id != bridge.failedVideoId()
            }
            if (localId == track.id && next != null) {
                applyGraceUntilMs = nowMs() + 3000L
                scope.launch {
                    bridge.playTracks(
                        tracks = listOf(next) +
                            playback.queue.dropWhile { it.id != next.id }
                                .drop(1),
                        startIndex = 0,
                        positionMs = 0L,
                        playing = playback.isPlaying
                    )
                }
            }
            // Si ya suena la siguiente o no hay siguiente, se
            // espera en silencio al próximo sync del servidor.
            return
        }

        if (localId == track.id && bridge.isBuffering()) {
            // Buffering no es pausa: isPlaying sale false mientras
            // carga, y tratarlo como pausa del oyente hacía seek al
            // directo cada ~2 s, reiniciando la carga para siempre.
            // Se espera a que suene; la deriva se corrige después.
            return
        }

        if (localId != track.id) {
            // Fin natural: lo local ya saltó a la siguiente de la
            // cola y el servidor está a punto de hacerlo también.
            val nextId = playback.queue.firstOrNull()?.id
            val nearEnd = track.durationMs > 0L &&
                expected >= track.durationMs - 3000L
            if (localId != null && localId == nextId && nearEnd && !controls) {
                return
            }
            if (controls && localId != null) {
                // El anfitrión saltó (MiniPlayer/notificación/
                // auriculares): se difunde el cambio de pista.
                broadcastChangeTrack(localId, localPos)
            } else {
                // Oyente de radio o invitado que se fue a otra
                // canción (o a una local): de vuelta al directo.
                enforceLive(state, forceTrack = true)
            }
            return
        }

        if (localPlaying != playback.isPlaying) {
            if (controls && !isStation) {
                broadcastPlayPause(localPlaying, localPos)
            } else if (controls && isStation) {
                // Admin en vivo pausando la estación: también manda.
                broadcastPlayPause(localPlaying, localPos)
            } else {
                // Pausa del oyente (notificación/MiniPlayer/
                // auriculares): se deshace y sigue el directo.
                enforceLive(state, forceTrack = false)
            }
            return
        }

        val drift = abs(localPos - expected)
        if (drift > 1500L && !bridge.isBuffering()) {
            if (controls && !isStation) {
                // Seek del anfitrión: se difunde su posición.
                broadcastSeek(localPos)
            } else if (expected <= bridge.bufferedPositionMs()) {
                // Corrección al directo SOLO dentro de lo ya
                // cargado: ese salto es instantáneo. Saltar
                // fuera del buffer reinicia la carga; en red
                // lenta la espera de arranque (colchón de ~9 s)
                // dejaba la deriva siempre >1,5 s al sonar, el
                // tick saltaba otra vez y la radio nunca se
                // escuchaba: posición corriendo y silencio.
                // Fuera del buffer se espera a que la carga por
                // delante alcance el directo y entonces se salta.
                if (!isStation || nowMs() - lastEnforceMs >= 2000L) {
                    lastEnforceMs = nowMs()
                    bridge.seekTo(expected)
                }
            } else if (isStation && drift > 15_000L &&
                nowMs() - lastLagNoticeMs > 60_000L
            ) {
                // Por detrás del directo por la conexión: se
                // sigue escuchando sin cortes y se dice claro.
                lastLagNoticeMs = nowMs()
                setNotice(
                    "Tu conexión va por detrás del directo; " +
                        "sigues escuchando sin cortes y te " +
                        "reincorporas en cuanto la carga alcance."
                )
            }
        }
    }

    /** Reincorpora al directo: pista, posición y play del servidor. */
    private fun enforceLive(state: RadioJamState, forceTrack: Boolean) {
        if (nowMs() - lastEnforceMs < 2000L && !forceTrack) return
        lastEnforceMs = nowMs()
        val playback = state.playback
        val track = playback.track ?: return
        val expected = expectedPositionMs(playback)
        applyGraceUntilMs = nowMs() + 3000L
        scope.launch {
            if (forceTrack || bridge.currentVideoId() != track.id) {
                bridge.playTracks(
                    tracks = listOf(track) + playback.queue,
                    startIndex = 0,
                    positionMs = expected,
                    playing = playback.isPlaying
                )
            } else if (!bridge.isBuffering() &&
                expected <= bridge.bufferedPositionMs()
            ) {
                // Dentro de lo cargado: salto instantáneo al
                // directo, preparando el reproductor si estaba
                // parado o en error (seek+play sin prepare no
                // revive un reproductor en idle).
                bridge.resumeAt(expected)
            } else {
                // Cargando o directo fuera del buffer: solo
                // reanudar; el tick corrige al alcanzar.
                bridge.setPlaying(playback.isPlaying)
            }
        }
        if (state.room?.isStation == true &&
            nowMs() - lastLocalNoticeMs > 10_000L
        ) {
            lastLocalNoticeMs = nowMs()
            setNotice("Estás en la radio en vivo: la pausa y el salto " +
                "se deshacen solos. Sal de la estación para mandar tú.")
        }
    }

    private fun broadcastPlayPause(playing: Boolean, positionMs: Long) {
        if (nowMs() - lastBroadcastMs < 1000L) return
        lastBroadcastMs = nowMs()
        // Estado local optimista: sin esto el tick pelearía con
        // el eco hasta que el servidor responda.
        update {
            it.copy(
                playback = it.playback.copy(
                    isPlaying = playing,
                    positionMs = positionMs,
                    serverTimeMs = serverNowMs()
                )
            )
        }
        scope.launch {
            sendEnvelope("playback_action", buildJsonObject {
                put("action", if (playing) "play" else "pause")
                put("position_ms", positionMs)
                put("is_playing", playing)
            })
        }
    }

    private fun broadcastSeek(positionMs: Long) {
        if (nowMs() - lastBroadcastMs < 1000L) return
        lastBroadcastMs = nowMs()
        update {
            it.copy(
                playback = it.playback.copy(
                    positionMs = positionMs,
                    serverTimeMs = serverNowMs()
                )
            )
        }
        scope.launch {
            sendEnvelope("playback_action", buildJsonObject {
                put("action", "seek")
                put("position_ms", positionMs)
            })
        }
    }

    private fun broadcastChangeTrack(videoId: String, positionMs: Long) {
        if (nowMs() - lastBroadcastMs < 1000L) return
        lastBroadcastMs = nowMs()
        val known = _state.value.playback.queue.firstOrNull { it.id == videoId }
        val track = known ?: JamTrack(id = videoId, title = "")
        update { state ->
            state.copy(
                playback = state.playback.copy(
                    track = track,
                    queue = state.playback.queue.filter { it.id != videoId },
                    positionMs = positionMs,
                    serverTimeMs = serverNowMs(),
                    isPlaying = bridge.isPlaying()
                )
            )
        }
        scope.launch {
            sendEnvelope("playback_action", buildJsonObject {
                put("action", "change_track")
                put("track", trackToJson(track))
                put("position_ms", positionMs)
                put("is_playing", bridge.isPlaying())
            })
        }
    }

    // ----------------------------------------------------------
    // JSON del protocolo (tolerante a alias de campos)
    // ----------------------------------------------------------

    private fun envelope(type: String, payload: JsonObject): String =
        buildJsonObject {
            put("type", type)
            put("payload", payload)
        }.toString()

    private suspend fun sendEnvelope(type: String, payload: JsonObject) {
        val current = session ?: return
        runCatching { current.send(Frame.Text(envelope(type, payload))) }
    }

    private fun trackToJson(track: JamTrack): JsonObject = buildJsonObject {
        put("id", track.id)
        put("title", track.title)
        put("artist", track.artist)
        put("album", track.album)
        track.coverUrl?.let { put("cover_url", it) }
        put("duration_ms", track.durationMs)
        put("source", track.source)
        track.suggestedBy?.let { put("suggested_by", it) }
    }

    private fun parseTrack(obj: JsonObject): JamTrack? {
        val id = obj.str("id") ?: obj.str("video_id") ?: obj.str("videoId")
            ?: return null
        if (id.isBlank()) return null
        val durationMs = obj.long("duration_ms") ?: obj.long("durationMs")
            ?: obj.long("duration_sec")?.times(1000L)
            ?: obj.long("duration")?.let { if (it < 10_000L) it * 1000L else it }
            ?: 0L
        return JamTrack(
            id = id,
            title = obj.str("title") ?: "",
            artist = obj.str("artist") ?: "",
            album = obj.str("album") ?: "",
            coverUrl = obj.str("cover_url") ?: obj.str("coverUrl")
                ?: obj.str("thumbnail_url") ?: obj.str("thumbnailUrl")
                ?: obj.str("artwork_url") ?: obj.str("portada"),
            durationMs = durationMs,
            source = obj.str("source") ?: obj.str("fuente") ?: "youtube",
            suggestedBy = obj.str("suggested_by") ?: obj.str("suggestedBy")
        )
    }

    private fun parseRoom(obj: JsonObject, previous: JamRoom? = null): JamRoom {
        val code = obj.str("code") ?: obj.str("id") ?: previous?.code ?: ""
        return JamRoom(
            code = code,
            name = obj.str("name") ?: previous?.name ?: code,
            mode = obj.str("mode") ?: previous?.mode ?: "collaborative",
            permanent = obj.bool("permanent") ?: previous?.permanent ?: false,
            radio = obj.bool("radio") ?: previous?.radio ?: false,
            hostId = obj.str("host_id") ?: previous?.hostId,
            listeners = (obj.long("listeners") ?: obj.long("listener_count")
                ?: obj.long("oyentes") ?: obj.long("count")
                ?: obj.long("participants_count")
                ?: previous?.listeners?.toLong() ?: 0L).toInt(),
            stationMode = obj.str("station_mode") ?: previous?.stationMode,
            listSize = (obj.long("list_size")
                ?: previous?.listSize?.toLong() ?: 0L).toInt(),
            // El servidor manda now_playing.track{...}; la forma
            // plana se acepta también por si cambia el sobre.
            nowPlayingTitle = obj.obj("now_playing")?.obj("track")
                ?.str("title")
                ?: obj.obj("now_playing")?.str("title")
                ?: previous?.nowPlayingTitle,
            nowPlayingArtist = obj.obj("now_playing")?.obj("track")
                ?.str("artist")
                ?: obj.obj("now_playing")?.str("artist")
                ?: previous?.nowPlayingArtist,
            nowPlayingCoverUrl = obj.obj("now_playing")?.obj("track")
                ?.str("cover_url")
                ?: obj.obj("now_playing")?.str("cover_url")
                ?: previous?.nowPlayingCoverUrl
        )
    }

    private fun parseParticipant(obj: JsonObject): JamParticipant? {
        val id = obj.str("id") ?: obj.str("user_id") ?: return null
        return JamParticipant(
            id = id,
            name = obj.str("name") ?: obj.str("user_name") ?: "Invitado",
            role = obj.str("role") ?: when {
                obj.bool("is_host") == true -> "host"
                obj.bool("is_cohost") == true -> "cohost"
                obj.bool("is_admin") == true -> "admin"
                else -> "listener"
            },
            muted = obj.bool("muted") ?: false
        )
    }

    private fun parseChat(obj: JsonObject): JamChatMessage? {
        val text = obj.str("text") ?: return null
        return JamChatMessage(
            id = obj.str("id") ?: "${obj.str("user_id")}-${obj.long("server_time_ms")}-$text",
            userId = obj.str("sender_id") ?: obj.str("user_id") ?: "",
            userName = obj.str("sender_name") ?: obj.str("user_name")
                ?: obj.str("name") ?: "",
            text = text,
            replyTo = obj.str("reply_to"),
            serverTimeMs = obj.long("server_time_ms") ?: obj.long("ts") ?: 0L
        )
    }

    private fun parsePlayback(obj: JsonObject): JamPlayback {
        val trackObj = obj.obj("track") ?: obj.obj("current_track")
        return JamPlayback(
            track = trackObj?.let { parseTrack(it) },
            positionMs = obj.long("position_ms") ?: obj.long("positionMs") ?: 0L,
            serverTimeMs = obj.long("server_time_ms")
                ?: obj.long("serverTimeMs") ?: 0L,
            isPlaying = obj.bool("is_playing") ?: obj.bool("isPlaying") ?: false,
            queue = obj.trackList("queue") ?: emptyList(),
            revision = obj.long("revision") ?: 0L
        )
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.long(key: String): Long? =
        (this[key] as? JsonPrimitive)?.longOrNull

    private fun JsonObject.bool(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.booleanOrNull

    private fun JsonObject.obj(key: String): JsonObject? =
        this[key] as? JsonObject

    private fun JsonObject.trackList(key: String): List<JamTrack>? =
        (this[key] as? JsonArray)?.mapNotNull {
            (it as? JsonObject)?.let { obj -> parseTrack(obj) }
        }

    private fun JsonObject.participantList(): List<JamParticipant>? {
        val array = (this["participants"] as? JsonArray)
            ?: (this["users"] as? JsonArray)
            ?: return null
        return array.mapNotNull {
            (it as? JsonObject)?.let { obj -> parseParticipant(obj) }
        }
    }
}
