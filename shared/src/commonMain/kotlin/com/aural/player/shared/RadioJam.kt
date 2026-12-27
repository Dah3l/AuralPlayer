// Radio Aural + salas Jam: cliente compartido (Android y PC).
//
// El servidor NO transmite audio: solo sincroniza estado por
// WebSocket (canción, posición, cola, chat) con sobres JSON
// {type, payload} y cada equipo reproduce la canción por su
// cuenta con el streaming que Aural ya tiene. Código propio,
// reimplementado desde la instrucción de Dahel (2026-12-10/14);
// nada copiado de LastWave.
//
// Dos caminos al mismo servidor (bloque A4, 2026-12-15): el
// principal entra por la web de Aural en Render
// ([RADIO_JAM_WS_URL], puente hacia Cloudflare, abre sin VPN) y
// el de respaldo va directo al Worker de Cloudflare
// ([RADIO_JAM_WS_FALLBACK_URL]). El protocolo no cambia: solo
// cambia la dirección. Si ninguno responde, la pantalla lo dice
// claro y la app sigue normal, sin bloquear lo local.
package com.aural.player.shared

import kotlin.concurrent.Volatile

import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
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
 * Camino principal («vía web»): puente en la web de Aural en
 * Render, que reenvía /ws y /rooms al Worker de Cloudflare.
 * Es el que abre sin VPN en Cuba, así que siempre se prueba
 * primero al entrar a una sala o estación.
 */
const val RADIO_JAM_WS_URL: String =
    "wss://auralplayer.onrender.com/ws"

/**
 * Camino de respaldo («vía directo»): el Worker de Cloudflare
 * de siempre, sin puente. Solo se usa si el handshake por la
 * web no completa, o si el camino que funcionó falla dos
 * veces seguidas al reconectar.
 */
const val RADIO_JAM_WS_FALLBACK_URL: String =
    "wss://aural-radio-server.feisbucfalzo.workers.dev/ws"

/** Origen https del puente web (GET /rooms y GET /salud). */
const val RADIO_JAM_WEB_HTTP_BASE: String =
    "https://auralplayer.onrender.com"

/** Origen https directo de Cloudflare (GET /rooms de respaldo). */
const val RADIO_JAM_DIRECT_HTTP_BASE: String =
    "https://aural-radio-server.feisbucfalzo.workers.dev"

/** Plazo del handshake WS: Render despierto responde al
 *  instante; dormido tarda ~1 min y no se espera mirando. */
private const val RADIO_JAM_HANDSHAKE_TIMEOUT_MS: Long = 6_000L

/** Plazo de cada intento GET /rooms (el cliente HTTP de
 *  plataforma ya corta a 5 s; esto acota igual en PC). */
private const val RADIO_JAM_ROOMS_TIMEOUT_MS: Long = 6_000L

/** Freno del toque GET /salud al abrir Emisoras: abrir y
 *  cerrar la pestaña no martilla Render. */
private const val RADIO_JAM_WAKE_THROTTLE_MS: Long = 120_000L

/** Camino de conexión a Radio/Jam, con su etiqueta visible. */
private enum class RadioJamPath(
    val label: String,
    val wsUrl: String,
    val httpBase: String
) {
    WEB("vía web", RADIO_JAM_WS_URL, RADIO_JAM_WEB_HTTP_BASE),
    DIRECT(
        "vía directo",
        RADIO_JAM_WS_FALLBACK_URL,
        RADIO_JAM_DIRECT_HTTP_BASE
    );

    fun other(): RadioJamPath =
        if (this == WEB) DIRECT else WEB
}

/** True si hay servidor configurado (ambos caminos). */
fun radioJamConfigured(): Boolean =
    (RADIO_JAM_WS_URL.startsWith("ws://") ||
        RADIO_JAM_WS_URL.startsWith("wss://")) &&
        (RADIO_JAM_WS_FALLBACK_URL.startsWith("ws://") ||
            RADIO_JAM_WS_FALLBACK_URL.startsWith("wss://"))

/**
 * Origen https público del enlace de invitación
 * /join/<código>: el dominio de la web de Aural, como el
 * Aural Link, que en Cuba abre sin VPN. El mismo puente
 * sirve la página de aterrizaje de la sala y el botón
 * «Ir a Aural» abre Party con el código ya puesto. Los
 * enlaces anteriores de Render y los viejos de Cloudflare
 * siguen funcionando: la app los lee igual. Esto es solo
 * el enlace que se comparte; el WS, /rooms y /salud
 * siguen por el puente de Render de siempre.
 */
const val RADIO_JAM_SHARE_HTTP_BASE: String =
    "https://auralplayer.dpdns.org"

fun radioJamHttpBase(): String? =
    if (radioJamConfigured()) RADIO_JAM_SHARE_HTTP_BASE else null

/**
 * Una canción del protocolo: en internet el id es el
 * videoId online. En Jam local una canción del dispositivo
 * viaja con source "local", id "local-<aleatorio>" (sin
 * relación con el token de audio: el id se ve en la cola
 * y el token no debe viajar dentro de él) y [streamUrl]
 * http de la red local del dueño del archivo (con token;
 * solo la conocen los participantes que recibieron la
 * pista en la sala). Fuera de Jam local ese campo no se
 * manda ni se acepta como fuente.
 */
data class JamTrack(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val coverUrl: String? = null,
    val durationMs: Long = 0L,
    val source: String = "youtube",
    val suggestedBy: String? = null,
    val streamUrl: String? = null,
    /**
     * Solo Party local: identidad efímera de quien sirve
     * el archivo, para que al expulsar/refrescar pueda
     * rotar sus tokens y reemitir la URL (y para purgar
     * su cola si sale/expulsado). Nunca viaja online.
     */
    val ownerId: String? = null
) {
    val isLocalFile: Boolean
        get() = source == "local" && !streamUrl.isNullOrBlank()
}


/** Resultado de parsear una importación DJ pegada. */
data class JamStationImport(
    val tracks: List<JamTrack>,
    val errors: List<String>
)

/**
 * Formato de importación DJ, una canción por línea:
 * `videoId | título | artista | duración_segundos | portada_url`
 * La portada es opcional; líneas vacías y las que empiezan
 * con # se ignoran. La duración también acepta m:ss.
 * Devuelve las que entran y el motivo de cada salto, para
 * la vista previa: nada se aplica a medias sin confirmar.
 */
fun parseStationImport(
    text: String,
    existingIds: Set<String>,
    replace: Boolean
): JamStationImport {
    val tracks = mutableListOf<JamTrack>()
    val errors = mutableListOf<String>()
    val seen = mutableSetOf<String>()
    val idPattern = Regex("^[A-Za-z0-9_-]{6,20}$")
    text.lines().forEachIndexed { index, rawLine ->
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith("#")) {
            return@forEachIndexed
        }
        val lineNo = index + 1
        val parts = line.split("|").map { it.trim() }
        if (parts.size !in 4..5) {
            errors += "Línea $lineNo: formato, " +
                "se esperan 4 o 5 campos separados por |"
            return@forEachIndexed
        }
        val videoId = parts[0]
        val title = parts[1]
        val artist = parts[2]
        if (!idPattern.matches(videoId)) {
            errors += "Línea $lineNo: videoId no válido"
            return@forEachIndexed
        }
        if (title.isBlank() || artist.isBlank()) {
            errors += "Línea $lineNo: falta título o artista"
            return@forEachIndexed
        }
        val durationSec = parseImportDuration(parts[3])
        if (durationSec == null || durationSec <= 0L) {
            errors += "Línea $lineNo: duración no válida"
            return@forEachIndexed
        }
        if (videoId in seen) {
            errors += "Línea $lineNo: duplicada en el texto"
            return@forEachIndexed
        }
        if (!replace && videoId in existingIds) {
            errors += "Línea $lineNo: ya está en la lista"
            return@forEachIndexed
        }
        val cover = parts.getOrNull(4)
            ?.takeIf { it.isNotBlank() }
        // Portada de importación: solo https. Un http
        // pegado aquí acabaría cargándose en los teléfonos
        // de la emisora sin cifrar; se salta con motivo.
        if (cover != null &&
            validJamCoverUrl(cover, allowLanHttp = false) == null
        ) {
            errors += "Línea $lineNo: portada no válida"
            return@forEachIndexed
        }
        seen += videoId
        tracks += JamTrack(
            id = videoId,
            title = title.take(200),
            artist = artist.take(200),
            coverUrl = cover?.let {
                validJamCoverUrl(it, allowLanHttp = false)
            },
            durationMs = durationSec * 1000L
        )
    }
    val baseSize = if (replace) 0 else existingIds.size
    if (baseSize + tracks.size > 200) {
        val allowed = (200 - baseSize).coerceAtLeast(0)
        errors += "La lista admite máximo 200: " +
            "sobran ${baseSize + tracks.size - 200}"
        return JamStationImport(tracks.take(allowed), errors)
    }
    return JamStationImport(tracks, errors)
}

private fun parseImportDuration(raw: String): Long? {
    val value = raw.trim()
    value.toLongOrNull()?.let { return it }
    val parts = value.split(":")
    if (parts.size !in 2..3) return null
    val numbers = parts.map { it.toLongOrNull() ?: return null }
    if (numbers.any { it < 0L }) return null
    return numbers.fold(0L) { acc, part -> acc * 60L + part }
}

/** Participante de una sala. role: host / cohost / listener / admin. */
data class JamParticipant(
    val id: String,
    val name: String,
    val role: String = "listener",
    val muted: Boolean = false,
    /** Foto de perfil chica (data URL JPEG) o null:
     *  viaja solo al entrar y en la lista inicial;
     *  clientes viejos la ignoran y cae a inicial. */
    val avatar: String? = null,
    /** Listo/resuelto en la espera de arranque Jam. */
    val startReady: Boolean = false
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
    val serverTimeMs: Long = 0L,
    /** Secuencia del servidor (paginación); 0 = aún sin eco. */
    val seq: Long = 0L,
    /** UUID de envío: idempotencia y eco optimista. */
    val clientMsgId: String? = null,
    /** Compatibilidad: los borrados ya no se pintan, desaparecen. */
    val deleted: Boolean = false,
    /** En la bandeja de salida, esperando eco del servidor. */
    val pending: Boolean = false
)

/** Quien está escribiendo ahora (efímero, expira solo). */
data class JamTypingUser(
    val id: String,
    val name: String,
    /** Expiración en reloj monotónico local. */
    val expiresAtMs: Long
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

/** Espera de arranque Jam: todos listos o tope (bloque 8). */
data class JamPendingStart(
    val startId: String,
    val videoId: String,
    /** Tope en reloj del servidor; 0 = placeholder local. */
    val deadlineMs: Long = 0L,
    val kind: String = "manual"
)

/** Estado de reproducción sincronizado que manda el servidor. */
data class JamPlayback(
    val track: JamTrack? = null,
    val positionMs: Long = 0L,
    val serverTimeMs: Long = 0L,
    val isPlaying: Boolean = false,
    val queue: List<JamTrack> = emptyList(),
    val revision: Long = 0L,
    /** Cuenta atrás del servidor al cambiar de canción: la
     *  pista nace en 0 y empieza a sonar en este instante
     *  (reloj del servidor). 0 = sin cuenta atrás. */
    val startsAtMs: Long = 0L,
    /** Instante monotónico local en que [positionMs] era la
     *  posición real, ya normalizada al recibir el evento.
     *  La esperada avanza desde aquí con el reloj local, sin
     *  volver a sumar el tiempo desde anclas viejas del
     *  servidor (doble conteo: barra llena y arranque en 0). */
    val anchorLocalMs: Long = 0L,
    /** Arranque Jam en espera; null en radio y sin espera. */
    val pendingStart: JamPendingStart? = null
)

enum class JamConnection { IDLE, CONNECTING, CONNECTED, RECONNECTING, UNCONFIGURED, ERROR }

/**
 * Diagnóstico temporal visible en pantalla (2026-12-15): la radio
 * llegó tres veces al teléfono sin sonar, así que la sala muestra
 * el estado real del reproductor contra el del servidor. Discreto
 * y fácil de quitar cuando Dahel confirme que suena.
 */
data class JamDiagnostic(
    val playerState: String = "sin pista",
    val localVideoId: String? = null,
    val serverVideoId: String? = null,
    val loadingVideoId: String? = null,
    val generation: Long = 0L,
    val positionMs: Long = 0L,
    val expectedMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val lastError: String? = null,
    val lastAction: String? = null,
    /**
     * Última acción de sala: intent enviado (change_room_mode,
     * queue_update, queue_add, leave_room) y la respuesta o el
     * error del servidor que lo cerró. Lo pinta la pantalla como
     * «Última acción de sala» para que un botón que no hace nada
     * se vea: si aquí no cambia, el intent ni salió.
     */
    val lastRoomAction: String? = null,
    /** Tiempo de resolución del stream de la pista actual. */
    val resolutionMs: Long? = null,
    /** De dónde salió el stream: caché, prefetch o resolución. */
    val resolutionSource: String? = null,
    /**
     * Camino por el que entró la conexión actual: «vía web»
     * (puente Render) o «vía directo» (Cloudflare). Null si
     * esta sesión aún no entró; el último error dice qué
     * camino falló si ninguno entró.
     */
    val connectionPath: String? = null,
    /** Deriva con signo en ms: posición local − esperada. */
    val driftMs: Long = 0L,
    /** Offset de reloj aplicado (servidor − local), en ms. */
    val clockOffsetMs: Long = 0L,
    /** Mejor RTT de la ventana de reloj; null sin muestra. */
    val bestRttMs: Long? = null,
    /** Micro-velocidad de sincronía aplicada (1 = normal). */
    val syncSpeed: Float = 1f,
    /** Edad del ancla real del que manda; null sin ancla. */
    val anchorAgeMs: Long? = null,
    /** Rama de normalizePlayback del último playback. */
    val normalizeBranch: String? = null,
    /** Fuente de la pista de la sala (local/youtube/…). */
    val trackSource: String? = null,
    /** Prefetch de la siguiente: estado real (aceptado,
     *  descartado, caché lista, falló) y ms ya cargados. */
    val prefetchInfo: String? = null
)

/** Cómo se resolvió el stream de una pista (diagnóstico). */
data class JamResolutionInfo(
    val videoId: String,
    val durationMs: Long,
    val source: String
)

/** Lista DJ guardada de una estación (solo la ve el admin). */
data class JamStationList(
    val id: String,
    val name: String,
    val trackCount: Int = 0,
    val active: Boolean = false,
    val revision: Long = 1L,
    val updatedAtMs: Long = 0L
)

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
    /**
     * Lista de la estación EN EDICIÓN en la pestaña DJ
     * (solo llega con admin): editar no es estar en el
     * aire. La que suena es [activeStationList].
     */
    val stationList: List<JamTrack> = emptyList(),
    /** Lista en el aire (anterior/siguiente del DJ). */
    val activeStationList: List<JamTrack> = emptyList(),
    /** Listas guardadas de la estación (solo admin). */
    val stationLists: List<JamStationList> = emptyList(),
    val activeStationListId: String? = null,
    val editingStationListId: String? = null,
    /** Revisión de la lista en edición (anti-conflicto). */
    val stationListRevision: Long = 0L,
    val adminAuthed: Boolean = false,
    val notice: String? = null,
    /**
     * Fin del cooldown SOLO de chat (monotónico local), 0 = libre.
     * El cooldown de reproducción no vive aquí: lo absorbe la
     * puerta de acciones del controlador y nunca bloquea el
     * compositor del chat.
     */
    val chatCooldownUntilMs: Long = 0L,
    /** «Está escribiendo» de los demás (sin uno mismo). */
    val typingUsers: List<JamTypingUser> = emptyList(),
    /** Queda historial anterior por paginar hacia arriba. */
    val chatHasMore: Boolean = false,
    val chatLoadingOlder: Boolean = false,
    /** Resueltos en la espera de arranque (start_progress). */
    val startReadyIds: Set<String> = emptySet(),
    val startExpectedCount: Int = 0,
    /**
     * Hay pista anterior de la sesión guardada en el controlador
     * (para el botón anterior de quien manda; en radio DJ la
     * anterior sale además de la lista de la estación).
     */
    val hasPreviousTrack: Boolean = false,
    val displayName: String = "",
    /** Mi foto de perfil chica para Radio/Party. */
    val profileAvatar: String? = null,
    /**
     * Pausa solo en este teléfono (bloque 7): el oyente que no
     * manda pausó en local y el directo sigue en el servidor
     * sin él. No se difunde nada; al reanudar se vuelve a la
     * posición en directo de ese momento, nunca a donde pausó.
     * Quien manda nunca la tiene: su pausa se difunde.
     */
    val localPaused: Boolean = false,
    /**
     * Jam local (anfitrión en la misma WiFi/hotspot, sin
     * servidor de internet): misma sala y protocolo, distinto
     * transporte. La pantalla lo enseña discreto.
     */
    val isLocal: Boolean = false,
    /**
     * Invitación local para enseñar/copiar dentro de la sala
     * («IP:puerto CÓDIGO»); null fuera de Jam local.
     */
    val localInviteText: String? = null,
    /**
     * Huella efímera del anfitrión local (corta para
     * enseñar en la sala y compararla con «Cerca de ti»
     * del invitado antes de que teclee el PIN). Null
     * fuera de Party local o con anfitrión viejo.
     */
    val localHostFingerprint: String? = null,
    /** Diagnóstico temporal de reproducción (ver JamDiagnostic). */
    val diagnostic: JamDiagnostic = JamDiagnostic()
) {
    val inRoom: Boolean get() = room != null
    val isHost: Boolean get() = selfRole == "host"
    val isCohost: Boolean get() = selfRole == "cohost"
    /** Puede mandar la reproducción: anfitrión, co-anfitrión o admin en vivo. */
    val canControl: Boolean
        get() = isHost || isCohost ||
            (adminAuthed && room?.isStation == true)
    /**
     * Puede añadir a la cola de una sala Jam: quien manda,
     * o todos en colaborativo. En estación NUNCA: la lista
     * de la estación se edita desde la pestaña DJ, y el
     * admin en vivo no debe ver «Añadir a la lista del Jam»
     * en radio (inconsistencia cerrada en bloque 5).
     */
    val canAddToQueue: Boolean
        get() = room?.isStation != true &&
            (canControl || room?.isCollaborative == true)
    /**
     * Puede pausar solo en su teléfono: quien NO manda la
     * reproducción. Hoy solo difunde pausa quien tiene
     * [canControl] (la UI y el tick así lo hacen); en sala
     * colaborativa el no-anfitrión añade a la cola pero no
     * manda, así que también pausa en local.
     */
    val canPauseLocally: Boolean
        get() = inRoom && !canControl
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

    /** videoId del segundo item ya metido en el reproductor. */
    fun upcomingVideoId(): String? = null

    /**
     * Avanza dentro del reproductor a la siguiente ya precargada
     * (sin recargar ni resolver de nuevo), en [positionMs].
     * Solo se llama si [upcomingVideoId] es la pista del servidor.
     */
    fun advanceToUpcoming(positionMs: Long, playing: Boolean) {}

    fun setPlaying(playing: Boolean)
    fun seekTo(positionMs: Long)

    /**
     * Micro-velocidad de sincronía (0,98-1,02): la deriva
     * pequeña se corrige sonando una pizca más rápido o más
     * lento, sin saltos ni reubicaciones. 1f = normal. Solo
     * la usa el controlador en sesión; fuera, la velocidad
     * del usuario manda como siempre.
     */
    fun setSyncSpeed(speed: Float) {}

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

    /**
     * Listo para el arranque Jam en espera: la pista actual
     * es la del arranque, no bufferiza y hay buffer de al
     * menos min(5 s, duración) cargado.
     */
    fun isReadyForStart(
        videoId: String,
        durationMs: Long
    ): Boolean {
        if (currentVideoId() != videoId) return false
        if (isBuffering()) return false
        val needed = if (durationMs > 0L) {
            minOf(5_000L, durationMs)
        } else {
            5_000L
        }
        return bufferedPositionMs() >= needed
    }

    /** De dónde sale la pista: local, cache o stream. */
    fun startSource(videoId: String): String = "stream"

    /** Reanuda en [positionMs] preparando el reproductor si hace falta. */
    fun resumeAt(positionMs: Long) {
        seekTo(positionMs)
        setPlaying(true)
    }

    /** Último videoId que no se pudo reproducir en este equipo. */
    fun failedVideoId(): String? = null

    /** Olvida el fallo guardado (reintento explícito del usuario). */
    fun clearFailedVideoId() {}

    /**
     * Intención de reproducir del reproductor, distinta de
     * [isPlaying]: cargando es playWhenReady=true con
     * isPlaying=false. Cargar NO es pausar, y confundirlos hacía
     * que el tick difundiera pausa o rearrancara la carga.
     */
    fun playWhenReady(): Boolean = isPlaying()

    /** Etiqueta corta del estado real, para el diagnóstico. */
    fun playerStateLabel(): String = when {
        isBuffering() -> "cargando"
        isPlaying() -> "sonando"
        playWhenReady() -> "quiere sonar, sin audio aún"
        else -> "pausado/idle"
    }

    /** Último error de reproducción, para el diagnóstico. */
    fun lastPlaybackError(): String? = null

    /**
     * Seek hecho por el usuario en el reproductor (Now Playing),
     * consumido una vez. El tick solo difunde seeks reales así;
     * la deriva por red lenta nunca se difunde como seek.
     */
    fun consumeUserSeekMs(): Long? = null

    /** Activa/desactiva el salto silencioso ante fallos (Radio/Jam). */
    fun setJamActive(active: Boolean) {}

    /** Última resolución de stream, para el diagnóstico. */
    fun lastResolutionInfo(): JamResolutionInfo? = null

    /** Estado del prefetch de la siguiente, diagnóstico. */
    fun prefetchDiagnostic(): String? = null

    /**
     * Rota los tokens de audio local ya servidos por este
     * teléfono (expulsión, salida o refresco de acceso en
     * la sala): devuelve mapa URL vieja -> URL nueva de
     * las pistas registradas. Las URL viejas dejan de
     * servir en el acto. Sin audio local, mapa vacío.
     */
    fun rotateLocalAudioTokens(): Map<String, String> =
        emptyMap()
}

/**
 * Identidad pública EFÍMERA de una sala: aleatoria segura
 * nueva por sala, nunca la persistente del equipo. Se ve
 * en la lista de participantes, así que por sí sola no
 * acredita nada: la reconexión se acredita con
 * [newJamReconnectToken], que nunca se difunde.
 */
fun newJamClientId(): String {
    val hex = jamSecureRandomHex(16)
    return hex.take(8) + "-" + hex.substring(8, 12) +
        "-4" + hex.substring(13, 16) + "-" +
        hex.substring(16, 20) + "-" + hex.substring(20, 32)
}

/**
 * Secreto de reconexión de una sala (32 bytes seguros en
 * hex): viaja solo en create_room/join_room de esa sala,
 * vive solo en memoria de la sesión y el servidor guarda
 * su hash. Sala nueva, secreto nuevo.
 */
fun newJamReconnectToken(): String = jamSecureRandomHex(32)

/**
 * Endpoint ws:// de Party local válido: solo IP privada
 * LAN, puerto explícito y ruta /ws, sin credenciales ni
 * query (la query de sala la añade el controlador). Es
 * la única puerta cleartext del cliente Party/Radio: el
 * resto va wss/https, y un ws:// arbitrario recibido se
 * rechaza por código aunque Android permita cleartext.
 */
fun isValidLocalJamWsUrl(text: String?): Boolean {
    val url = text?.trim() ?: return false
    if (!url.startsWith("ws://")) return false
    val rest = url.removePrefix("ws://")
    if (rest.contains('@') || rest.contains('?') ||
        rest.contains('#') || rest.contains(' ')
    ) {
        return false
    }
    val slash = rest.indexOf('/')
    if (slash <= 0) return false
    if (rest.substring(slash) != "/ws") return false
    val authority = rest.substring(0, slash)
    val host = authority.substringBefore(':')
    val port = authority.substringAfter(':', "")
        .toIntOrNull() ?: return false
    return isPrivateLanIpv4(host) && port in 1024..65535
}

/**
 * Transporte en proceso del anfitrión Jam local (lógica
 * Zapya/ShareMe): el servidor vive en el mismo teléfono y el
 * controlador le entrega sus sobres llamando directo, sin
 * WebSocket contra sí mismo. Lo implementa la capa Android
 * sobre su servidor local; los sobres de vuelta entran por
 * [RadioJamController.receiveLocalHostEnvelope]. Solo el
 * invitado descubre la sala y se une por red.
 */
fun interface LocalJamHostTransport {
    fun sendEnvelope(text: String)
}

/**
 * Cliente Radio/Jam: conexión WebSocket con reconexión y backoff,
 * sincronía de reproducción, pausa local del oyente con vuelta
 * al directo (el salto del oyente sí se deshace), salas privadas
 * con anfitrión y modo admin/DJ.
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

    // Sesión y deseo de conexión como StateFlow: los escribe la
    // UI (entrar/salir) y los lee el bucle en Dispatchers.Default;
    // un var pelado no garantiza visibilidad entre hilos.
    private val session =
        MutableStateFlow<DefaultClientWebSocketSession?>(null)
    private var connectionJob: Job? = null
    private var tickJob: Job? = null
    private var pingJob: Job? = null

    // Intención de sala: qué pedir al (re)conectar.
    private sealed interface Intent {
        data class Join(val code: String) : Intent
        data class Create(
            val roomName: String,
            val mode: String,
            /** Solo Jam local: código ya generado por el
             *  anfitrión para poder enseñar el QR antes de
             *  que su propio cliente entre a crearla. */
            val code: String? = null
        ) : Intent
    }

    // Identidad efímera de ESTA sala (contrato 2026-12-17):
    // client_id público nuevo por sala + reconnect_token
    // secreto (32 bytes) solo en memoria, nunca difundido
    // ni guardado en preferencias. Reconectar a la misma
    // sala reusa el par; sala nueva, par nuevo. Antes el
    // client_id era persistente y era a la vez identidad
    // pública y credencial: quien lo veía en la lista de
    // participantes podía suplantar a su dueño.
    @Volatile
    private var sessionClientId: String = newJamClientId()
    @Volatile
    private var sessionReconnectToken: String =
        newJamReconnectToken()
    /** Identidad preparada para crear Party local: el
     *  servidor local necesita el id del anfitrión antes
     *  de que el controlador entre en su sala. */
    @Volatile
    private var pendingHostIdentity: Pair<String, String>? =
        null

    /** Par nuevo para una sala nueva. */
    private fun freshSessionIdentity() {
        sessionClientId = newJamClientId()
        sessionReconnectToken = newJamReconnectToken()
    }

    /** Olvida el par al salir: no se reusa en otra sala. */
    private fun clearSessionIdentity() {
        sessionClientId = newJamClientId()
        sessionReconnectToken = newJamReconnectToken()
        pendingHostIdentity = null
    }

    /**
     * Prepara la identidad efímera del anfitrión local y
     * devuelve su id público para registrarlo en su
     * servidor. El token queda aquí, en memoria.
     */
    fun prepareLocalHostIdentity(): String {
        val identity = newJamClientId() to
            newJamReconnectToken()
        pendingHostIdentity = identity
        return identity.first
    }

    private var intent: Intent? = null
    private val wantConnected = MutableStateFlow(false)

    // Jam local: endpoint alternativo ws://IP:puerto/ws. El
    // controlador es el mismo y el protocolo no cambia; solo
    // cambia quién responde (el teléfono anfitrión). Null =
    // servidor de internet de siempre. Lo escriben la UI al
    // crear/unirse en local y lo lee el bucle de conexión.
    @Volatile
    private var endpointOverride: String? = null
    @Volatile
    private var localInviteText: String? = null
    /** Código de confirmación Jam local tecleado/escaneado:
     *  viaja solo en el join_room local, nunca a internet.
     *  Tras entrar, el anfitrión reconoce este equipo y la
     *  reconexión no lo vuelve a pedir aunque el código
     *  haya rotado para la siguiente persona. */
    @Volatile
    private var localPin: String? = null
    /**
     * Huella esperada del anfitrión local (anuncio «Cerca
     * de ti» o QR): antes de enviar nombre/PIN/identidad
     * se exige que el desafío traiga esta misma huella.
     * Null con invitación vieja sin huella.
     */
    @Volatile
    private var expectedLocalFingerprint: String? = null
    /** Nonce del desafío de esta conexión local. */
    @Volatile
    private var localChallengeNonce: String? = null
    /** Huella que trajo el desafío verificado. */
    @Volatile
    private var localChallengeFingerprint: String? = null
    /** Esperando desafío: aún no salió join_room. */
    @Volatile
    private var localAwaitingChallenge: Boolean = false
    /** Anfitrión viejo sin desafío: join como antes. */
    @Volatile
    private var localLegacyJoin: Boolean = false
    /** La sesión local ya recibió sync_state alguna vez. */
    @Volatile
    private var localEverSynced: Boolean = false
    /** Primer fallo seguido de la sesión local (monotónico). */
    @Volatile
    private var localFirstFailureAtMs: Long = 0L
    /**
     * Salida terminal local (sala cerrada / código que no
     * existe / anfitrión inalcanzable tras el presupuesto):
     * el bucle de conexión para y la sala se cierra con este
     * aviso, sin reconexión eterna contra una IP muerta.
     */
    @Volatile
    private var localTerminalNotice: String? = null

    /**
     * Jam local anfitrión: la sesión local terminó (salida
     * terminal o el anfitrión salió antes de que el sync
     * confirmara). La capa Android apaga servidor, anuncio
     * «Cerca de ti» y notificación: sin esto la sala muerta
     * seguía anunciándose y el anfitrión la veía en su
     * propio «Cerca de ti» como si fuera un invitado.
     */
    var onLocalSessionEnded: (() -> Unit)? = null

    /**
     * Anfitrión Jam local en proceso: transporte y generación
     * de su sesión. Con transporte presente no hay socket, ni
     * bucle de conexión, ni presupuesto de búsqueda: la sala
     * es real y CONNECTED desde el gesto de crear.
     */
    @Volatile
    private var localHostTransport: LocalJamHostTransport? = null
    @Volatile
    private var localHostGeneration: Long = -1L
    /** Bandeja serial de sobres del servidor local: se
     *  procesan en orden, como llegaban por el socket. */
    private var localHostInbox: Channel<String>? = null
    private var localHostInboxJob: Job? = null

    /** Id público efímero de la sesión actual. */
    fun localClientId(): String = sessionClientId

    /** Hay camino de envío vivo: socket o anfitrión local. */
    private fun hasTransport(): Boolean =
        session.value != null || localHostTransport != null

    /**
     * Sobre del servidor local para el anfitrión. Lo llama la
     * capa Android en orden; aquí se encola y se procesa en
     * serie por el mismo handleMessage de siempre, atado a la
     * generación de ESTA sesión: un sobre tardío de una sala
     * anterior no resucita nada.
     */
    fun receiveLocalHostEnvelope(text: String) {
        val generation = localHostGeneration
        if (localHostTransport == null ||
            generation != sessionGeneration.value ||
            !wantConnected.value
        ) {
            return
        }
        localHostInbox?.trySend(text)
    }

    /**
     * Generación de sesión: cada connect() y cada leaveRoom()
     * la suben. El bucle de conexión, handleMessage y el tick
     * comprueban la suya antes de tocar estado: un mensaje o
     * una reconexión de la sesión anterior no resucita la sala
     * tras salir (Salir se quedaba «cargando» para siempre).
     */
    private val sessionGeneration = MutableStateFlow(0L)

    /** Último sync_state/room_created recibido (monotónico): el
     *  backoff solo se resetea tras conexión estable de verdad. */
    private val lastSyncStateAtMs = MutableStateFlow(0L)

    /** Un solo refresco de estaciones en vuelo: el de 20 s, el
     *  manual y el de salir de sala no se duplican. */
    private val stationsRefreshing = MutableStateFlow(false)

    /** Último toque GET /salud a Render (freno anti-martillo). */
    @Volatile
    private var lastWakeWebBridgeMs: Long = 0L

    // Chat bloque 6: bandeja de salida idempotente, typing
    // propio con heartbeat y paginación de historial.
    private var chatRoomCode: String? = null
    private var chatInFlightId: String? = null
    private var chatRetryJob: Job? = null
    private var chatHistoryJob: Job? = null
    private var selfTyping: Boolean = false
    private var typingJob: Job? = null
    // Arranque Jam en espera: confirmación track_ready una
    // vez por start_id (y reenviada al reconectar).
    private var readyJob: Job? = null
    private var readyWatchStartId: String? = null
    private var readySentStartId: String? = null

    private var lastRecordedError: String? = null
    private var lastRecordedErrorAtMs: Long = 0L
    private var displayName: String = ""

    /** Foto de perfil chica (data URL JPEG, tope duro):
     *  la pone la capa de plataforma al cambiar la foto
     *  en Ajustes; viaja en join/create y se pinta en
     *  «En sala», chips y chat. Sin foto, inicial. */
    private var profileAvatar: String? = null

    fun setProfileAvatar(dataUrl: String?) {
        val clean = dataUrl?.takeIf {
            it.length in 1..8192 &&
                it.startsWith("data:image/jpeg;base64,")
        }
        if (clean == profileAvatar) return
        profileAvatar = clean
        update { state ->
            state.copy(
                profileAvatar = clean,
                participants = state.participants.map { person ->
                    if (person.id == state.selfId) {
                        person.copy(avatar = clean)
                    } else {
                        person
                    }
                }
            )
        }
    }

    fun profileAvatarDataUrl(): String? = profileAvatar

    /** Clave admin en memoria de sesión; jamás a disco. */
    private var adminKey: String? = null

    // Reloj del servidor: serverNow = localNow + offset.
    private var serverOffsetMs: Long = 0L
    /**
     * Mejor muestra ping/pong (menor RTT en la ventana
     * reciente): el offset de reloj sale de ella, con
     * corrección RTT/2, y no de restar server_time al
     * recibir un sync (eso deja a cada teléfono por detrás
     * su latencia de ida: en online era ~1 s de desfase
     * entre teléfonos). Vale en Jam local (contra el
     * anfitrión) y en Jam online (contra el servidor de
     * salas); el anfitrión local no mide nada: su reloj ES
     * la referencia.
     */
    @Volatile
    private var bestClockRttMs: Long = Long.MAX_VALUE
    @Volatile
    private var bestClockOffsetMs: Long = 0L
    @Volatile
    private var bestClockSampleAtMs: Long = 0L
    /** Último seek de deriva (anti-seek en bucle). */
    @Volatile
    private var lastDriftSeekMs: Long = 0L
    /** Micro-velocidad de sincronía aplicada ahora. */
    @Volatile
    private var syncSpeed: Float = 1f
    /** Ticks seguidos con deriva grande en el mismo sentido. */
    private var driftStreak: Int = 0
    private var driftStreakSign: Int = 0

    // Ancla real de quien manda (2026-12-16): el anfitrión
    // local / comandante online reporta su posición REAL
    // cada ~4 s y el servidor la reenvía como sync_anchor.
    // El invitado/oyente calcula la esperada desde ahí, no
    // desde la línea teórica: la teoría no conoce la
    // latencia de arranque del que manda y perseguirla
    // dejaba ~1 s clavado entre teléfonos. Sin ancla fresca
    // (cliente viejo al mando, estación) manda la teórica.
    @Volatile
    private var anchorTrackId: String? = null
    @Volatile
    private var anchorPositionMs: Long = 0L
    /** Instante de captura en reloj del servidor. */
    @Volatile
    private var anchorServerMs: Long = 0L
    @Volatile
    private var anchorPlaying: Boolean = false
    @Volatile
    private var anchorReceivedLocalMs: Long = 0L
    /** Último envío de ancla propio (freno 4 s). */
    @Volatile
    private var lastAnchorSentMs: Long = 0L
    /** Pista+revisión+suelta ya alineados (una vez). */
    private var initialAlignKey: String? = null
    /** Muestra baja aún sin confirmar como estable. */
    private var initialAlignStableKey: String? = null
    private var initialAlignStableTicks: Int = 0
    /** Rama de la última normalización (diagnóstico). */
    @Volatile
    private var lastNormalizeBranch: String? = null

    private fun clearAnchor() {
        anchorTrackId = null
        anchorPlaying = false
        anchorReceivedLocalMs = 0L
    }

    private fun storeAnchor(payload: JsonObject) {
        val trackId = payload.str("track_id") ?: return
        val position = payload.long("position_ms") ?: return
        val serverMs = payload.long("server_time_ms") ?: return
        // Ancla vieja reenviada en un sync_state: no es
        // referencia de nada, la fresca llega en ~4 s.
        if (serverNowMs() - serverMs > 15_000L) return
        anchorTrackId = trackId
        anchorPositionMs = position.coerceAtLeast(0L)
        anchorServerMs = serverMs
        anchorPlaying = payload.bool("is_playing") ?: true
        anchorReceivedLocalMs = nowMs()
    }

    /** Ancla usable para esta pista: fresca y sonando. */
    private fun freshAnchorFor(trackId: String?): Boolean =
        trackId != null && anchorTrackId == trackId &&
            anchorPlaying && anchorReceivedLocalMs > 0L &&
            nowMs() - anchorReceivedLocalMs < 15_000L

    private fun hasFreshClockSample(): Boolean {
        if (localHostTransport != null) return false
        val windowMs = if (endpointOverride != null) {
            30_000L
        } else {
            60_000L
        }
        return bestClockSampleAtMs > 0L &&
            nowMs() - bestClockSampleAtMs < windowMs
    }

    private fun resetClockSample() {
        bestClockRttMs = Long.MAX_VALUE
        bestClockOffsetMs = 0L
        bestClockSampleAtMs = 0L
        lastDriftSeekMs = 0L
        driftStreak = 0
        driftStreakSign = 0
        clearAnchor()
        lastAnchorSentMs = 0L
        initialAlignKey = null
        initialAlignStableKey = null
        initialAlignStableTicks = 0
    }

    /**
     * Tras cambiar de pista o reanudar, la primera ancla
     * real sale en el primer tick estable: esperar el
     * freno de 4 s dejaba al invitado corrigiéndose contra
     * la teoría justo cuando nace el desfase.
     */
    private fun armImmediateAnchor() {
        lastAnchorSentMs = 0L
    }

    /** Mini-cuenta de suelta/reanudación según modalidad. */
    private fun resumeCountdownMs(): Long =
        if (endpointOverride != null) 500L else 800L

    /** Aplica micro-velocidad solo si cambia de verdad. */
    private fun applySyncSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.98f, 1.02f)
        if (kotlin.math.abs(clamped - syncSpeed) > 0.0005f) {
            syncSpeed = clamped
            bridge.setSyncSpeed(clamped)
        }
    }

    private fun resetSyncSpeed() {
        driftStreak = 0
        driftStreakSign = 0
        applySyncSpeed(1f)
    }
    private var lastRevision: Long = -1L

    // Aplicación de playback SERIALIZADA (2026-12-15): un solo
    // job con generación creciente. Antes applyPlayback, el tick
    // y queue_updated lanzaban playTracks concurrentes y cada uno
    // reiniciaba la carga; con una gracia fija de 3-4 s que la
    // red lenta supera de sobra, la radio rearrancaba en bucle y
    // nunca sonaba, y la cola optimista del Jam se vaciaba.
    private var playbackJob: Job? = null
    private var playGeneration: Long = 0L
    /** Track que se está cargando: reaplicarlo se ignora. */
    private var loadingVideoId: String? = null
    private var loadingSinceMs: Long = 0L
    private var loadingNoticeSentFor: String? = null
    /**
     * Vigilancia de carga que no estabiliza: sin progreso
     * de buffer durante un tramo largo hay UN reintento
     * de la misma pista y después fallo Jam para que el
     * servidor resuelva el salto. Antes era aviso a los
     * 30 s y espera infinita en silencio.
     */
    private var loadingRetryKey: String? = null
    private var loadingLastBufferedMs: Long = -1L
    private var loadingLastProgressMs: Long = 0L
    /** Ventana de silencio tras aplicar un evento remoto. */
    private var silenceUntilMs: Long = 0L
    private var lastRadioCheckMs: Long = 0L
    private var lastLagNoticeMs: Long = 0L
    private var lastBroadcastMs: Long = 0L
    private var lastLocalNoticeMs: Long = 0L
    /** Difusión del anfitrión esperando eco del servidor. */
    private var pendingBroadcastKey: String? = null
    private var pendingBroadcastUntilMs: Long = 0L
    /**
     * Cambio de modo optimista esperando room_mode_changed:
     * [pendingModeTarget] es el modo ya pintado en pantalla y
     * [pendingModePrevious] el último modo confirmado por el
     * servidor, al que se revierte si en 3 s no llega la
     * confirmación. Los escribe la UI (changeRoomMode) y los
     * lee/cierra handleMessage en Dispatchers.Default, igual
     * que pendingBroadcastKey.
     */
    private var pendingModeJob: Job? = null
    private var pendingModeTarget: String? = null
    private var pendingModePrevious: String? = null
    /**
     * Pista anterior de la sesión (de los syncs): el servidor
     * no tiene prev, así que quien manda la pone con
     * change_track por la puerta. Se limpia al salir.
     */
    private var previousTrack: JamTrack? = null

    /**
     * «Empezar Jam» desde un álbum/playlist (parte 4): pistas
     * ya resueltas esperando a que el servidor confirme la
     * sala creada y el rol de anfitrión. Se guardan aquí, en
     * el controlador, porque crear la sala es asíncrono
     * (socket + room_created/sync_state) y la pantalla que
     * lo pidió puede ya no estar: al confirmarse, la primera
     * pista sale como change_track y el resto como queue_add,
     * todo por la puerta. [generation] ata las pendientes a
     * ESTA sesión: salir o cambiar de sala las cancela y un
     * sync de otra sesión nunca las dispara.
     */
    private class PendingJamStart(
        val tracks: List<JamTrack>,
        val summary: String?,
        val generation: Long
    )

    private var pendingJamStart: PendingJamStart? = null
    private var pendingJamStartJob: Job? = null

    // ------------------------------------------------------
    // Puerta única de acciones (2026-12-15, parte 1)
    //
    // El servidor tiene UN cooldown de 700 ms compartido por
    // play/pause/seek/skip_next/change_track/queue_add y
    // queue_update. Antes cada botón enviaba al instante y
    // tocar dos cosas seguidas perdía la segunda con cartel.
    // Ahora todo playback_action y queue_update sale por esta
    // cola serializada con >=800 ms entre envíos:
    // - queue_update y play/pausa (y seek/change_track)
    //   fusionan: solo sale el último valor.
    // - queue_add entra en orden y no se pierde ninguna
    //   (sustituye el encadenado de 750 ms).
    // - Las difusiones automáticas del tick van con menor
    //   prioridad: un toque del usuario no espera detrás de
    //   difusiones encoladas y las obsoletas se descartan
    //   al llegar su turno (guard) o se fusionan.
    // - Si aun así llega cooldown, la acción se reintenta
    //   tras retry_after_ms sin cartel y sin bloquear el
    //   chat ni revertir el modo.
    // La lista vive en un StateFlow y se muta con CAS: la
    // escriben la UI y Dispatchers.Default a la vez.
    // ------------------------------------------------------
    private class GateAction(
        val kind: String,
        val type: String,
        val mergeKey: String?,
        val user: Boolean,
        val label: String,
        val sessionGen: Long,
        val buildPayload: () -> JsonObject,
        val guard: (() -> Boolean)? = null,
        val onSent: (() -> Unit)? = null,
        /**
         * Urgente (play/pausa/skip/change_track del
         * usuario): adelanta a las altas masivas de cola
         * en espera. Sin esto, añadir un álbum entero
         * dejaba la pausa detrás de decenas de queue_add
         * a 800 ms cada uno.
         */
        val urgent: Boolean = false,
        /**
         * Lote queue_add solo Party local (el servidor es
         * nuestro y acepta tracks[]): las altas que llegan
         * mientras una espera en la puerta se suman a su
         * lote en vez de salir una a una. Online no: el
         * servidor de internet espera track a track y ahí
         * manda la prioridad urgente.
         */
        val batchTracks: MutableList<JamTrack>? = null
    ) {
        var attempts: Int = 0
    }

    private val gatePending =
        MutableStateFlow<List<GateAction>>(emptyList())
    private val gateRunning = MutableStateFlow(false)
    private var gateBlockedUntilMs: Long = 0L
    private var lastGateSentMs: Long = 0L
    private var lastGateSentAction: GateAction? = null
    /** Último intent enviado y cuándo, para atribuir un
     *  cooldown/error a lo que de verdad lo provocó: puerta,
     *  chat o cambio de modo. Sin esto, cualquier cooldown
     *  revertía el modo optimista y bloqueaba el chat. */
    private var lastIntentKind: String = ""
    private var lastIntentAtMs: Long = 0L
    /** Fallo ya resuelto por servidor (track+revisión). */
    private var failedHandledKey: String? = null
    /** Siguiente ya metida como segundo item (actual:siguiente). */
    private var preloadedKey: String? = null
    private var lastResolutionMs: Long? = null
    private var lastResolutionSource: String? = null
    /** Cuándo empezó la pausa local: gracia para no confundir
     *  la foto vieja del reproductor con un play externo. */
    private var localPausedSinceMs: Long = 0L
    /**
     * Pausa local puesta por el temporizador de quien manda:
     * el tick no la limpia por «ahora mandas» (esa limpieza
     * es para el oyente al que hacen anfitrión), porque esta
     * pausa local es deliberada y solo sale con «Volver al
     * directo» o un play explícito.
     */
    @Volatile
    private var localPauseForSleepTimer: Boolean = false

    // ------------------------------------------------------
    // Optimismo local de quien manda (puntos-2 bloque 4)
    //
    // Quien manda no espera puerta -> servidor -> eco para
    // notar su toque: play/pausa, seek y cambio de pista se
    // aplican al instante en estado y puente (corte seco a
    // la precargada, NUNCA fundido: bloque 2) y la puerta
    // sigue serializando el envío igual que antes. El eco
    // confirma; un eco viejo o intermedio no pisa lo
    // optimista; un sync más nuevo que no coincide (otro
    // actor o el servidor manda) limpia y aplica servidor;
    // timeout/error revierte al último playback del
    // servidor con aviso, y el reintento por cooldown
    // extiende el plazo en vez de revertir.
    // ------------------------------------------------------
    private enum class OptimisticKind {
        PLAY_PAUSE, SEEK, TRACK
    }

    private class PendingOptimistic(
        val kind: OptimisticKind,
        val trackId: String?,
        val playing: Boolean,
        val positionMs: Long,
        val revisionAtTouch: Long,
        val sessionGen: Long,
        val startedAtMs: Long,
        var deadlineMs: Long,
        /** Saltos skip_next aún sin confirmar en cadena. */
        val skipCount: Int,
        /** Destinos de la cadena (intermedios y final). */
        val destinations: List<String>,
        /** Pista del servidor al tocar (eco anterior). */
        val serverTrackIdAtTouch: String?
    )

    @Volatile
    private var pendingOptimistic: PendingOptimistic? = null
    private var pendingOptimisticJob: Job? = null
    /** Último playback confirmado por el servidor. */
    @Volatile
    private var lastServerPlayback: JamPlayback? = null

    /**
     * Reloj local de la sincronía: monotónico, nunca el de
     * pared. Todas las duraciones, anclas locales y plazos
     * se miden con él (inmune a la hora puesta y a saltos
     * del reloj del equipo) y [serverOffsetMs] lo mapea a
     * la línea que dicta el host/servidor. La pared solo
     * queda para sellos que se pintan (chat).
     */
    private fun nowMs(): Long = SystemDates.monotonicMs()
    private fun serverNowMs(): Long = nowMs() + serverOffsetMs

    /**
     * Espera entre envíos de la puerta: en internet respeta
     * el cooldown de 700 ms del servidor; en Jam local el
     * servidor es el teléfono anfitrión (cooldown corto) y
     * la puerta baja a 120 ms, para que un álbum entero
     * entre en segundos y los controles respondan parejos.
     */
    private fun gateSpacingMs(): Long =
        if (endpointOverride != null) 120L else 800L

    private fun update(transform: (RadioJamState) -> RadioJamState) {
        // Atómico: socket, tick e interfaz actualizan desde
        // hilos distintos; sin esto una copia vieja pisaba
        // mensajes recién fusionados y el chat se veía
        // desordenado o perdiendo mensajes.
        _state.update(transform)
    }

    fun setNotice(text: String?) = update { it.copy(notice = text) }

    /**
     * Jam local, anfitrión: el código de confirmación rotó
     * (entró un invitado nuevo o venció) y la invitación que
     * se enseña en la sala —QR incluido— pasa a la nueva sin
     * tocar la sesión. Fuera de Jam local no hace nada.
     */
    fun updateLocalInviteText(text: String) {
        if (endpointOverride == null) return
        localInviteText = text
        update { it.copy(localInviteText = text) }
    }

    /**
     * Anota la última acción de sala en el diagnóstico sin tocar
     * nada más (ni la foto del reproductor: esto corre también
     * desde el hilo de la UI al tocar un botón).
     */
    private fun recordRoomAction(text: String) {
        update {
            it.copy(
                diagnostic = it.diagnostic.copy(lastRoomAction = text)
            )
        }
    }

    /**
     * Registra el optimismo del toque y arma su plazo
     * (~4 s). Un toque nuevo sustituye al anterior (manda
     * el último, como la fusión de la puerta), heredando
     * la cadena de saltos sin confirmar para que un eco
     * intermedio no lo revierta.
     */
    private fun registerOptimistic(
        kind: OptimisticKind,
        trackId: String?,
        playing: Boolean,
        positionMs: Long,
        skipCount: Int = 0,
        destinations: List<String> = emptyList()
    ) {
        val previous = pendingOptimistic
        val carrySkips = if (previous != null &&
            kind != OptimisticKind.TRACK &&
            lastServerPlayback?.track?.id != previous.trackId
        ) {
            previous.skipCount
        } else {
            0
        }
        val carryDestinations = if (carrySkips > 0) {
            previous?.destinations ?: emptyList()
        } else {
            emptyList()
        }
        val now = nowMs()
        val pending = PendingOptimistic(
            kind = kind,
            trackId = trackId,
            playing = playing,
            positionMs = positionMs,
            revisionAtTouch = lastRevision,
            sessionGen = sessionGeneration.value,
            startedAtMs = now,
            deadlineMs = now + 4000L,
            skipCount = skipCount + carrySkips,
            destinations = (carryDestinations +
                destinations).distinct(),
            serverTrackIdAtTouch =
                lastServerPlayback?.track?.id
                    ?: previous?.serverTrackIdAtTouch
        )
        pendingOptimistic = pending
        scheduleOptimisticDeadline(pending)
    }

    private fun scheduleOptimisticDeadline(
        pending: PendingOptimistic
    ) {
        pendingOptimisticJob?.cancel()
        pendingOptimisticJob = scope.launch {
            val waitMs = pending.deadlineMs - nowMs()
            if (waitMs > 0L) delay(waitMs)
            if (pendingOptimistic === pending &&
                pending.sessionGen ==
                sessionGeneration.value &&
                wantConnected.value
            ) {
                revertOptimistic(
                    "La sala no confirmó tu toque; " +
                        "vuelves a lo que manda el servidor."
                )
            }
        }
    }

    /** Eco confirmado o servidor manda: fuera el pendiente. */
    private fun clearOptimistic() {
        pendingOptimistic = null
        pendingOptimisticJob?.cancel()
        pendingOptimisticJob = null
    }

    /**
     * Revierte al último playback del servidor y avisa.
     * La acción de la puerta, si aún sale después, manda
     * por su eco como cualquier sync nuevo.
     */
    private fun revertOptimistic(notice: String) {
        val pending = pendingOptimistic ?: return
        clearOptimistic()
        if (pending.sessionGen != sessionGeneration.value ||
            !wantConnected.value
        ) {
            return
        }
        setNotice(notice)
        recordRoomAction(
            "optimismo local revertido: $notice"
        )
        lastServerPlayback?.let { server ->
            applyPlayback(server, force = true)
        }
    }

    /** True si hay optimismo vivo (sin vencer). */
    private fun hasLiveOptimistic(): Boolean {
        val pending = pendingOptimistic ?: return false
        return pending.sessionGen ==
            sessionGeneration.value &&
            nowMs() <= pending.deadlineMs + 1000L
    }

    /**
     * Pausa optimista en curso sobre [trackId]: una cuenta
     * atrás vieja no debe soltar el play por encima.
     */
    private fun optimisticPausedFor(trackId: String): Boolean {
        val pending = pendingOptimistic ?: return false
        return pending.kind == OptimisticKind.PLAY_PAUSE &&
            !pending.playing &&
            pending.trackId == trackId &&
            hasLiveOptimistic()
    }

    /**
     * Arranca la pista destino en local ya, corte seco:
     * avance a la precargada si es ella; si no, launchTrack
     * optimista sin cuenta atrás. Nunca fundido (bloque 2):
     * este camino no toca crossfade ni en radio ni en Jam,
     * aunque el ajuste esté activado.
     */
    private fun launchOptimisticTrack(
        target: JamTrack,
        optimisticPlayback: JamPlayback,
        preparePaused: Boolean = false
    ) {
        if (!bridge.canPlayOnline) return
        if (_state.value.localPaused) return
        if (bridge.currentVideoId() == target.id) {
            bridge.seekTo(0L)
            bridge.setPlaying(!preparePaused)
            ensureUpcoming(optimisticPlayback)
            return
        }
        if (bridge.upcomingVideoId() == target.id) {
            playbackJob?.cancel()
            playGeneration++
            loadingVideoId = target.id
            loadingSinceMs = nowMs()
            loadingNoticeSentFor = null
            silenceUntilMs = nowMs() + 2500L
            preloadedKey = null
            bridge.advanceToUpcoming(0L, !preparePaused)
            ensureUpcoming(optimisticPlayback)
            updateDiagnostic(
                lastAction = if (preparePaused) {
                    "siguiente precargada, preparada en " +
                        "pausa esperando a la sala"
                } else {
                    "siguiente precargada, avance local " +
                        "al toque (corte seco)"
                }
            )
            return
        }
        launchTrack(target, optimisticPlayback, 0L)
    }

    /**
     * Pinta el cambio de pista optimista (destino conocido)
     * y lo arranca en local. La cola optimista ya viene
     * desplazada por quien llama.
     */
    private fun optimisticTrackChange(
        target: JamTrack,
        optimisticQueue: List<JamTrack>,
        skipCount: Int,
        destinations: List<String>
    ) {
        val state = _state.value
        val current = state.playback.track
        if (current != null && current.id != target.id) {
            previousTrack = current
        }
        // Bloque 8: en Jam el optimismo NO salta la espera:
        // quien manda prepara en pausa y muestra la espera
        // como los demás; suena cuando el servidor suelta.
        // En radio nunca se espera: suena ya, corte seco.
        val waitForRoom = state.room?.isStation != true
        if (waitForRoom) armImmediateAnchor()
        val optimisticPlayback = state.playback.copy(
            track = target,
            positionMs = 0L,
            isPlaying = !waitForRoom,
            queue = optimisticQueue,
            startsAtMs = 0L,
            anchorLocalMs = nowMs(),
            pendingStart = if (waitForRoom) {
                JamPendingStart(
                    startId = "",
                    videoId = target.id,
                    deadlineMs = nowMs() + 12_000L
                )
            } else {
                null
            }
        )
        // Saltar/poner pista es querer oírla: la pausa local
        // del temporizador se limpia, como «Volver al
        // directo» pero a la pista nueva.
        localPauseForSleepTimer = false
        update {
            it.copy(
                playback = optimisticPlayback,
                hasPreviousTrack = previousTrack != null,
                localPaused = false
            )
        }
        localPausedSinceMs = 0L
        registerOptimistic(
            kind = OptimisticKind.TRACK,
            trackId = target.id,
            playing = !waitForRoom,
            positionMs = 0L,
            skipCount = skipCount,
            destinations = destinations
        )
        launchOptimisticTrack(
            target, optimisticPlayback,
            preparePaused = waitForRoom
        )
    }

    /** Encola una acción en la puerta (ver campos de la puerta). */
    private fun enqueueGate(action: GateAction) {
        // Lote local: una alta más se suma al lote en
        // espera (tope 50 por lote) y no ocupa ventana.
        if (action.kind == "queue_add" &&
            endpointOverride != null &&
            action.batchTracks != null
        ) {
            val existing = gatePending.value.firstOrNull {
                it.kind == "queue_add" &&
                    it.sessionGen == action.sessionGen &&
                    it.batchTracks != null &&
                    it.batchTracks.size < 50
            }
            if (existing?.batchTracks != null) {
                existing.batchTracks.addAll(action.batchTracks)
                ensureGateWorker()
                return
            }
        }
        while (true) {
            val current = gatePending.value
            val mergeKey = action.mergeKey
            val existingIndex = if (mergeKey == null) {
                -1
            } else {
                current.indexOfFirst { it.mergeKey == mergeKey }
            }
            val next = when {
                existingIndex < 0 -> current + action
                // Una difusión no pisa un toque del usuario ya
                // encolado con la misma clave: se descarta.
                !action.user && current[existingIndex].user -> {
                    ensureGateWorker()
                    return
                }
                // Fusión: el último valor ocupa el hueco del
                // anterior, sin perder su sitio en la cola.
                else -> current.toMutableList().also {
                    it[existingIndex] = action
                }
            }
            if (gatePending.compareAndSet(current, next)) break
        }
        ensureGateWorker()
    }

    private fun hasPendingGate(mergeKey: String): Boolean =
        gatePending.value.any { it.mergeKey == mergeKey }

    private fun ensureGateWorker() {
        if (gateRunning.compareAndSet(false, true)) {
            scope.launch { gateLoop() }
        }
    }

    /**
     * Bucle único de la puerta: un envío cada >=800 ms.
     * Mientras espera la ventana reelige cada 50 ms, para que
     * un toque del usuario adelante a las difusiones encoladas
     * y una fusión sustituya a la acción que esperaba.
     */
    private suspend fun gateLoop() {
        while (true) {
            try {
            val pending = gatePending.value
            if (pending.isEmpty()) {
                gateRunning.value = false
                if (gatePending.value.isEmpty()) return
                if (!gateRunning.compareAndSet(false, true)) {
                    return
                }
                continue
            }
            // Prioridad real: primero lo urgente del
            // usuario (play/pausa/skip/change_track),
            // después el resto de toques que no sean altas
            // de cola, después las altas en su orden y al
            // final las difusiones del tick. Excepción: un
            // play sin pista en la sala no adelanta a las
            // altas que lo alimentan (Reproducir la cola
            // tras añadir: el servidor necesita la cola).
            val urgentFirst =
                _state.value.playback.track != null
            val action = if (urgentFirst) {
                pending.firstOrNull { it.user && it.urgent }
            } else {
                null
            } ?: pending.firstOrNull {
                it.user && it.kind != "queue_add"
            } ?: pending.firstOrNull { it.user }
                ?: pending.first()
            if (action.sessionGen != sessionGeneration.value ||
                !wantConnected.value
            ) {
                removeGate(action)
                continue
            }
            val waitMs = maxOf(
                lastGateSentMs + gateSpacingMs() - nowMs(),
                gateBlockedUntilMs - nowMs()
            )
            if (waitMs > 0L) {
                delay(minOf(waitMs, 50L))
                continue
            }
            if (!hasTransport()) {
                // Sin camino (reconectando): la acción espera
                // en la puerta, no se pierde en un envío vacío.
                delay(200L)
                continue
            }
            // Obsoleta al llegar su turno (la sala ya cambió,
            // el eco ya coincide, otro toque la sustituyó en
            // los hechos): fuera sin consumir ventana.
            if (action.guard?.invoke() == false) {
                removeGate(action)
                continue
            }
            if (!removeGate(action)) continue
            val now = nowMs()
            lastGateSentMs = now
            lastGateSentAction = action
            lastIntentKind = "gate"
            lastIntentAtMs = now
            action.onSent?.invoke()
            val sent = sendEnvelope(
                action.type, action.buildPayload()
            )
            if (!sent) {
                // No salió (socket caído al enviar): se
                // reintenta un par de veces en la misma
                // sesión y si no, se avisa. Antes se tragaba
                // y el toque desaparecía en silencio.
                if (action.attempts < 2 &&
                    action.sessionGen ==
                    sessionGeneration.value &&
                    wantConnected.value
                ) {
                    action.attempts++
                    while (true) {
                        val current = gatePending.value
                        if (action in current) break
                        if (gatePending.compareAndSet(
                                current,
                                listOf(action) + current
                            )
                        ) {
                            break
                        }
                    }
                    delay(500L)
                } else if (action.user) {
                    setNotice(
                        "No se pudo enviar: " +
                            "${action.label}. Revisa tu " +
                            "conexión e inténtalo de nuevo."
                    )
                    recordRoomAction(
                        "${action.kind} → no salió"
                    )
                }
            }
            } catch (e: CancellationException) {
            throw e
            } catch (e: Exception) {
            // La puerta no muere por una acción: se registra
            // en el diagnóstico y sigue con la siguiente.
            recordError("puerta de acciones", e)
            delay(200L)
            }
        }
    }

    private fun removeGate(action: GateAction): Boolean {
        while (true) {
            val current = gatePending.value
            if (action !in current) return false
            val next = current.filter { it !== action }
            if (gatePending.compareAndSet(current, next)) {
                return true
            }
        }
    }

    /** Vacía la puerta al salir o cambiar de sala. */
    private fun clearGate() {
        gatePending.value = emptyList()
        gateBlockedUntilMs = 0L
        lastGateSentAction = null
        previousTrack = null
    }

    /**
     * El servidor frenó una acción de la puerta: se reintenta
     * tras retry_after_ms en vez de perderse, sin cartel. Si
     * ya hay encolada una acción más nueva con la misma clave
     * de fusión, la nueva manda y el reintento sobra. Tope de
     * reintentos para no girar en bucle si el servidor sigue
     * frenando: al agotarlo se avisa una vez.
     */
    private fun retryGateAfterCooldown(retryMs: Long): Boolean {
        val action = lastGateSentAction ?: return false
        if (action.sessionGen != sessionGeneration.value ||
            !wantConnected.value
        ) {
            return false
        }
        val mergeKey = action.mergeKey
        if (mergeKey != null && hasPendingGate(mergeKey)) {
            recordRoomAction(
                "cooldown → ${action.label} sustituida por " +
                    "una acción más nueva, sin reintento"
            )
            gateBlockedUntilMs =
                maxOf(gateBlockedUntilMs, nowMs() + retryMs)
            ensureGateWorker()
            return true
        }
        if (action.attempts >= 5) {
            // Cooldown agotado: el optimismo de ese toque se
            // revierte al servidor, con el aviso de abajo.
            if (pendingOptimistic != null) {
                val pending = pendingOptimistic
                clearOptimistic()
                if (pending != null &&
                    pending.sessionGen ==
                    sessionGeneration.value
                ) {
                    lastServerPlayback?.let { server ->
                        applyPlayback(server, force = true)
                    }
                }
            }
            setNotice(
                "La sala va con freno: ${action.label} no " +
                    "salió tras varios reintentos. " +
                    "Inténtalo de nuevo."
            )
            recordRoomAction(
                "cooldown → ${action.label} sin reintentos"
            )
            return true
        }
        action.attempts++
        // El reintento por cooldown extiende el plazo del
        // optimismo: no revierte mientras la puerta reintenta.
        pendingOptimistic?.let { pending ->
            pending.deadlineMs = maxOf(
                pending.deadlineMs,
                nowMs() + retryMs + 4000L
            )
            scheduleOptimisticDeadline(pending)
        }
        gateBlockedUntilMs =
            maxOf(gateBlockedUntilMs, nowMs() + retryMs)
        // Vuelve a la puerta por delante: era anterior a lo
        // que siga encolado (salvo fusión, ya descartada).
        while (true) {
            val current = gatePending.value
            if (action in current) break
            if (gatePending.compareAndSet(
                    current, listOf(action) + current
                )
            ) {
                break
            }
        }
        recordRoomAction(
            "cooldown → ${action.label} se reintenta en " +
                "${retryMs} ms (intento ${action.attempts})"
        )
        ensureGateWorker()
        return true
    }

    /**
     * El servidor confirmó el modo que se pintó optimista:
     * se cancela el temporizador de reversión.
     */
    private fun confirmPendingMode(mode: String) {
        if (pendingModeTarget != mode) return
        pendingModeJob?.cancel()
        pendingModeJob = null
        pendingModeTarget = null
        pendingModePrevious = null
    }

    /**
     * Deshace el modo optimista sin tocar el aviso: quien llama
     * (error/cooldown del servidor) ya pone su mensaje como
     * notice. Solo revierte si lo pintado sigue siendo el modo
     * optimista; si el servidor ya mandó otro modo, manda él.
     */
    private fun revertPendingMode() {
        val target = pendingModeTarget ?: return
        val previous = pendingModePrevious
        pendingModeJob?.cancel()
        pendingModeJob = null
        pendingModeTarget = null
        pendingModePrevious = null
        if (previous == null) return
        update { state ->
            if (state.room?.mode == target) {
                state.copy(room = state.room.copy(mode = previous))
            } else {
                state
            }
        }
    }

    // ----------------------------------------------------------
    // Estaciones (GET /rooms)
    // ----------------------------------------------------------

    /**
     * Refresca las estaciones permanentes con oyentes en vivo.
     * Primero GET /rooms por la web (puente Render, sin VPN) y
     * si falla —error, timeout o respuesta vacía— por el
     * directo de Cloudflare, dentro del mismo refresco. Un
     * solo refresco en vuelo: si el anterior sigue, este se
     * salta y el siguiente ciclo de 20 s lo reintenta, sin
     * duplicar peticiones ni martillar ninguno de los dos.
     */
    fun refreshStations() {
        if (!radioJamConfigured()) {
            update {
                it.copy(
                    connection = JamConnection.UNCONFIGURED,
                    stationsError = null,
                    loadingStations = false
                )
            }
            return
        }
        if (!stationsRefreshing.compareAndSet(false, true)) {
            return
        }
        update { it.copy(loadingStations = true, stationsError = null) }
        scope.launch {
            try {
                val web = fetchRooms(RadioJamPath.WEB)
                val result = if (web.rooms?.isNotEmpty() == true) {
                    web
                } else {
                    fetchRooms(RadioJamPath.DIRECT)
                }
                val rooms = result.rooms
                when {
                    rooms != null && rooms.isNotEmpty() -> update {
                        it.copy(
                            loadingStations = false,
                            stations = rooms,
                            stationsError = null
                        )
                    }
                    // Algún camino respondió OK pero sin
                    // estaciones: eso manda sobre el error del
                    // otro camino, no es «sin conexión».
                    rooms != null || web.rooms != null -> update {
                        it.copy(
                            loadingStations = false,
                            stations = rooms ?: web.rooms.orEmpty(),
                            stationsError = "El servidor no devolvió " +
                                "estaciones todavía."
                        )
                    }
                    else -> {
                        val statusCode =
                            result.statusCode ?: web.statusCode
                        update {
                            it.copy(
                                loadingStations = false,
                                stationsError = if (statusCode != null) {
                                    "El servidor de radio no responde " +
                                        "($statusCode). La app sigue normal."
                                } else {
                                    "Sin conexión con el servidor de " +
                                        "radio. Revisa tu internet; tu " +
                                        "música local sigue igual."
                                }
                            )
                        }
                    }
                }
            } finally {
                stationsRefreshing.value = false
            }
        }
    }

    /** Resultado de un intento GET /rooms por un camino. */
    private class RoomsFetch(
        val rooms: List<JamRoom>?,
        val statusCode: Int?
    )

    /**
     * Un intento GET /rooms con plazo corto. rooms null =
     * ese camino falló (timeout, red o HTTP no OK) y
     * toca probar el otro; nunca lanza salvo cancelación real.
     */
    private suspend fun fetchRooms(path: RadioJamPath): RoomsFetch {
        val client = createHttpClient()
        try {
            return withTimeoutOrNull(RADIO_JAM_ROOMS_TIMEOUT_MS) {
                val response = client.get("${path.httpBase}/rooms")
                if (response.status != HttpStatusCode.OK) {
                    RoomsFetch(null, response.status.value)
                } else {
                    RoomsFetch(parseRooms(response.bodyAsText()), null)
                }
            } ?: RoomsFetch(null, null)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return RoomsFetch(null, null)
        } finally {
            client.close()
        }
    }

    /**
     * Toque anti-sueño al abrir Emisoras: GET /salud a Render
     * en segundo plano para que el puente despierte mientras
     * se miran las tarjetas. No bloquea UI, no enseña error
     * si falla y lleva freno para no martillar al abrir y
     * cerrar la pestaña. La petición ya despierta a Render
     * aunque la respuesta tarde y el cliente corte a 5 s.
     */
    fun wakeWebBridge() {
        val now = nowMs()
        if (now - lastWakeWebBridgeMs <
            RADIO_JAM_WAKE_THROTTLE_MS
        ) {
            return
        }
        lastWakeWebBridgeMs = now
        scope.launch {
            val client = createHttpClient()
            try {
                client.get("$RADIO_JAM_WEB_HTTP_BASE/salud")
                    .bodyAsText()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Sin error visible a propósito: es solo un
                // toque de despertar, no una acción del usuario.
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
        // Ya en esa misma sala/estación de internet: nada que
        // reconectar. En Jam local el mismo código es otra
        // sala (la del anfitrión), así que sí se cambia.
        val current = intent
        if (endpointOverride == null &&
            wantConnected.value && current is Intent.Join &&
            current.code == cleanCode
        ) {
            return
        }
        clearLocalEndpoint()
        switchTo(Intent.Join(cleanCode))
    }

    fun createRoom(roomName: String, mode: String, name: String) {
        clearLocalEndpoint()
        displayName = name.trim().ifBlank { "Invitado" }
        switchTo(
            Intent.Create(
                roomName.trim().ifBlank { "Sala de $displayName" },
                if (mode == "host_only") "host_only" else "collaborative"
            )
        )
    }

    private fun clearLocalEndpoint() {
        endpointOverride = null
        localInviteText = null
        localPin = null
        expectedLocalFingerprint = null
        localChallengeNonce = null
        localChallengeFingerprint = null
        localAwaitingChallenge = false
        localLegacyJoin = false
        localEverSynced = false
        localFirstFailureAtMs = 0L
        localTerminalNotice = null
        resetClockSample()
        resetSyncSpeed()
    }

    /**
     * Crear Jam local como anfitrión en proceso (lógica
     * Zapya/ShareMe): el servidor ya escucha en este teléfono
     * (lo levanta la capa Android) y el anfitrión ya está
     * registrado en él como participante. Aquí NO se abre
     * socket contra uno mismo ni corre el bucle de conexión:
     * la sala es real y CONNECTED en el mismo gesto, sin
     * presupuesto de 20 s ni «Buscando al anfitrión» jamás
     * para quien la creó —también con VPN activa, que puede
     * bloquear hasta 127.0.0.1—. Los sobres salen por
     * [transport] y vuelven por [receiveLocalHostEnvelope],
     * por el mismo handleMessage, la misma puerta de
     * acciones y el mismo tick de siempre. La capa Android
     * pide el sync inicial al servidor justo después de esta
     * llamada. [inviteText] es la invitación con la IP de la
     * red local que se enseña dentro de la sala.
     */
    fun createLocalRoom(
        transport: LocalJamHostTransport,
        code: String,
        roomName: String,
        mode: String,
        name: String,
        inviteText: String,
        fingerprint: String? = null
    ) {
        // Sesión anterior fuera primero (si era otro Jam
        // local de anfitrión, su leave_room cierra aquella
        // sala y apaga su servidor; nunca dos a la vez).
        val hadSession = wantConnected.value ||
            session.value != null ||
            localHostTransport != null ||
            connectionJob?.isActive == true
        if (hadSession) {
            teardownSession()
        }
        // Identidad efímera de esta sala: la preparada para
        // registrar al anfitrión en su servidor, o una
        // nueva si nadie la preparó.
        val hostIdentity = pendingHostIdentity
        pendingHostIdentity = null
        if (hostIdentity != null) {
            sessionClientId = hostIdentity.first
            sessionReconnectToken = hostIdentity.second
        } else {
            freshSessionIdentity()
        }
        displayName = name.trim().ifBlank { "Invitado" }
        // Marcador de sesión local: el resto del controlador
        // distingue local/internet por endpointOverride. No
        // es una dirección y nunca se conecta a ella.
        endpointOverride = "local://host"
        localInviteText = inviteText
        localPin = null
        expectedLocalFingerprint =
            normalizeLocalJamFingerprint(fingerprint)
        localChallengeNonce = null
        localChallengeFingerprint =
            expectedLocalFingerprint
        localAwaitingChallenge = false
        localLegacyJoin = false
        localEverSynced = false
        localFirstFailureAtMs = 0L
        localTerminalNotice = null
        val cleanCode = code.trim().uppercase()
        val cleanRoomName = roomName.trim()
            .ifBlank { "Sala de $displayName" }
        val cleanMode = if (mode == "host_only") {
            "host_only"
        } else {
            "collaborative"
        }
        intent = Intent.Join(cleanCode)
        wantConnected.value = true
        val generation = ++sessionGeneration.value
        localHostTransport = transport
        localHostGeneration = generation
        val inbox = Channel<String>(Channel.UNLIMITED)
        localHostInbox = inbox
        localHostInboxJob = scope.launch {
            for (text in inbox) {
                if (generation != sessionGeneration.value ||
                    !wantConnected.value
                ) {
                    break
                }
                try {
                    handleMessage(text, generation)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    recordError("mensaje local", e)
                }
            }
        }
        bridge.setJamActive(true)
        update {
            it.copy(
                connection = JamConnection.CONNECTED,
                displayName = displayName,
                room = JamRoom(
                    code = cleanCode,
                    name = cleanRoomName,
                    mode = cleanMode,
                    hostId = sessionClientId,
                    listeners = 1
                ),
                participants = listOf(
                    JamParticipant(
                        id = sessionClientId,
                        name = displayName,
                        role = "host",
                        avatar = profileAvatar
                    )
                ),
                selfId = sessionClientId,
                selfRole = "host",
                isLocal = true,
                localInviteText = inviteText,
                localHostFingerprint =
                    shortLocalJamFingerprint(fingerprint),
                notice = null,
                diagnostic = it.diagnostic.copy(
                    connectionPath = "local"
                )
            )
        }
        // Sin ping de reloj: el anfitrión es la referencia
        // y su offset es cero por definición.
        resetClockSample()
        serverOffsetMs = 0L
        resetSyncSpeed()
        startTick(generation)
        recordRoomAction(
            "Aural Party local → anfitrión dentro de su sala " +
                "$cleanCode (en proceso, sin socket)"
        )
    }

    /**
     * Unirse a una Jam local del anfitrión en [wsUrl]
     * (ws://IP:puerto/ws) con su código. Si el anfitrión no
     * aparece o cierra, la sesión termina con aviso y salida
     * (presupuesto en el bucle de conexión), nunca colgada.
     */
    fun joinLocalRoom(
        wsUrl: String,
        code: String,
        name: String,
        inviteText: String,
        pin: String? = null,
        fingerprint: String? = null
    ) {
        // Cleartext solo LAN validada por código: un
        // ws:// que no sea IP privada con puerto y /ws no
        // se abre, venga de donde venga la invitación.
        if (!isValidLocalJamWsUrl(wsUrl)) {
            setNotice(
                "Esa invitación local no apunta a una red " +
                    "local válida. Toca la sala en «Cerca " +
                    "de ti» o escanea el QR del anfitrión."
            )
            return
        }
        displayName = name.trim().ifBlank { "Invitado" }
        endpointOverride = wsUrl
        localInviteText = inviteText
        localPin = pin?.trim()?.takeIf { it.isNotEmpty() }
        expectedLocalFingerprint =
            normalizeLocalJamFingerprint(fingerprint)
        localChallengeNonce = null
        localChallengeFingerprint = null
        localAwaitingChallenge = false
        localLegacyJoin = false
        localEverSynced = false
        localFirstFailureAtMs = 0L
        localTerminalNotice = null
        // Reloj nuevo (otro anfitrión): la muestra anterior
        // no vale contra este teléfono.
        resetClockSample()
        switchTo(Intent.Join(code.trim().uppercase()))
        // Estado local visible desde el gesto (antes solo
        // llegaba con el sync o al cerrar otra sesión).
        update {
            it.copy(
                isLocal = true,
                localInviteText = inviteText,
                localHostFingerprint =
                    shortLocalJamFingerprint(fingerprint)
            )
        }
    }

    /**
     * «Empezar Jam» con una colección (álbum/playlist): crea
     * la sala con [roomName] y guarda [tracks] como
     * pendientes del controlador. Nada sale al servidor
     * hasta que un sync confirme sala + rol anfitrión
     * (ver [maybeFirePendingJamStart]); entonces la primera
     * pista va como change_track para que suene enseguida y
     * el resto como queue_add detrás, todo por la puerta de
     * acciones en orden. [summary] es el resumen visible de
     * la resolución (no encontradas / recorte a 100) y se
     * enseña como aviso de la sala al dispararse; si crear
     * falla o no se confirma en 30 s, el aviso lo dice y
     * las pistas no se añaden a ninguna otra sala.
     * Si ya había una sala/estación, switchTo la cierra: la
     * confirmación de salir es de quien llama, antes.
     */
    fun createRoomWithQueue(
        roomName: String,
        mode: String,
        name: String,
        tracks: List<JamTrack>,
        summary: String? = null
    ) {
        if (tracks.isEmpty()) {
            setNotice(
                "No hay canciones para empezar el Aural Party."
            )
            return
        }
        createRoom(roomName, mode, name)
        queuePendingJamStart(tracks, summary)
    }

    /**
     * Pistas pendientes de una sala recién creada (online
     * o local): se atan a la generación actual y se
     * disparan cuando el sync confirme sala + anfitrión
     * (en local ya lo está en el gesto de crear). Si no
     * se confirma en 30 s, aviso y no entran a otra sala.
     */
    fun queuePendingJamStart(
        tracks: List<JamTrack>,
        summary: String? = null
    ) {
        if (tracks.isEmpty()) return
        val pending = PendingJamStart(
            tracks = tracks,
            summary = summary,
            generation = sessionGeneration.value
        )
        pendingJamStart = pending
        recordRoomAction(
            "crear sala con cola → ${tracks.size} canciones " +
                "esperando confirmación de la sala"
        )
        pendingJamStartJob?.cancel()
        pendingJamStartJob = scope.launch {
            delay(30_000L)
            if (pendingJamStart === pending) {
                pendingJamStart = null
                pendingJamStartJob = null
                setNotice(
                    "No se pudo crear la sala Aural Party: el servidor " +
                        "no la confirmó y las " +
                        "${pending.tracks.size} canciones no " +
                        "se añadieron. Inténtalo de nuevo."
                )
                recordRoomAction(
                    "crear sala con cola → sin confirmación " +
                        "en 30 s, pendientes canceladas"
                )
            }
        }
        maybeFirePendingJamStart()
    }

    /**
     * Dispara las pendientes de «Empezar Jam» si el servidor
     * ya confirmó ESTA sala y el rol de anfitrión. Se llama
     * al cerrar cada sync_state/room_created, al cambiar el
     * anfitrión y al guardar las pendientes; sin sala, sin
     * rol o con generación de otra sesión no hace nada y
     * las pendientes siguen esperando (o vencen con aviso).
     */
    private fun maybeFirePendingJamStart() {
        val pending = pendingJamStart ?: return
        val state = _state.value
        val room = state.room ?: return
        if (room.isStation || !state.isHost ||
            pending.generation != sessionGeneration.value ||
            !wantConnected.value
        ) {
            return
        }
        pendingJamStart = null
        pendingJamStartJob?.cancel()
        pendingJamStartJob = null
        recordRoomAction(
            "sala confirmada → primera pista ahora y " +
                "${pending.tracks.size - 1} a la cola " +
                "por la puerta"
        )
        // Primera como change_track (suena enseguida) y el
        // resto queue_add detrás: la puerta respeta el orden
        // de toque entre acciones del usuario.
        playTrackNow(pending.tracks.first())
        pending.tracks.drop(1).forEach { addToQueue(it) }
        pending.summary?.let { setNotice(it) }
    }

    /**
     * Crear la sala falló con error del servidor antes de
     * confirmarse: las pendientes se cancelan con aviso
     * visible, nunca quedan esperando a otra sala.
     */
    private fun failPendingJamStart(message: String): Boolean {
        val pending = pendingJamStart ?: return false
        if (_state.value.room != null) return false
        pendingJamStart = null
        pendingJamStartJob?.cancel()
        pendingJamStartJob = null
        setNotice(
            "No se pudo crear la sala Aural Party: $message " +
                "Las ${pending.tracks.size} canciones no " +
                "se añadieron."
        )
        recordRoomAction(
            "crear sala con cola → error del servidor, " +
                "pendientes canceladas"
        )
        return true
    }

    /**
     * Cambia de sala/estación con sesión activa: el socket viejo
     * está atado por ?room= a la sala anterior, así que mandar
     * la intención por él dejaba la sesión de Cuba al pulsar
     * INTERNACIONAL (y igual con Jam). Se cierra el socket
     * anterior, se limpia todo el estado de la sala y se
     * reconecta con la intención nueva. Sirve estación→estación,
     * estación→sala, sala→estación y sala→sala.
     */
    private fun switchTo(newIntent: Intent) {
        val hadSession = wantConnected.value ||
            session.value != null ||
            localHostTransport != null ||
            connectionJob?.isActive == true
        if (hadSession) {
            teardownSession()
        }
        // Sala nueva = identidad efímera y token nuevos.
        // La reconexión dentro de esta sesión reusa el par.
        freshSessionIdentity()
        intent = newIntent
        connect()
    }

    /** Cierra la sesión actual y limpia el estado de la sala. */
    private fun teardownSession() {
        sessionGeneration.value++
        wantConnected.value = false
        val current = session.value
        val hostTransport = localHostTransport
        val hadRoom = _state.value.room != null
        session.value = null
        localHostTransport = null
        localHostGeneration = -1L
        localHostInbox?.close()
        localHostInbox = null
        localHostInboxJob?.cancel()
        localHostInboxJob = null
        playbackJob?.cancel()
        playbackJob = null
        playGeneration++
        loadingVideoId = null
        loadingNoticeSentFor = null
        pendingBroadcastKey = null
        // Salir (o cambiar de sala) cancela la reversión del
        // modo optimista: fuera de la sala no hay nada que
        // revertir ni aviso que enseñar.
        pendingModeJob?.cancel()
        pendingModeJob = null
        pendingModeTarget = null
        pendingModePrevious = null
        // Fuera acciones encoladas y pista anterior: son de
        // esta sesión, no de la siguiente sala. Igual las
        // pistas de un «Empezar Jam» sin confirmar: salir o
        // cambiar de sala lo cancela, nunca se cuelan en la
        // sala siguiente.
        pendingJamStart = null
        pendingJamStartJob?.cancel()
        pendingJamStartJob = null
        clearOptimistic()
        selfTyping = false
        typingJob?.cancel()
        typingJob = null
        chatInFlightId = null
        chatRetryJob?.cancel()
        chatRetryJob = null
        chatHistoryJob?.cancel()
        chatHistoryJob = null
        chatRoomCode = null
        readyJob?.cancel()
        readyJob = null
        readyWatchStartId = null
        readySentStartId = null
        lastServerPlayback = null
        localPauseForSleepTimer = false
        clearGate()
        failedHandledKey = null
        preloadedKey = null
        lastRevision = -1L
        // Salir o cambiar de sala/estación limpia la pausa
        // local: no queda reproductor pausado fantasma fuera.
        localPausedSinceMs = 0L
        tickJob?.cancel()
        pingJob?.cancel()
        connectionJob?.cancel()
        resetSyncSpeed()
        bridge.setPlaying(false)
        bridge.setJamActive(false)
        if (current != null) {
            scope.launch {
                runCatching {
                    current.send(
                        Frame.Text(envelope("leave_room", buildJsonObject { }))
                    )
                }
                runCatching { current.close() }
            }
        }
        if (hostTransport != null) {
            // Anfitrión local que sale o cambia de sala: su
            // leave_room en proceso termina la sala para los
            // invitados con aviso y apaga el servidor, igual
            // que salir por socket. Fuera del hilo de UI: el
            // servidor espera un respiro al avisar.
            scope.launch {
                runCatching {
                    hostTransport.sendEnvelope(
                        envelope("leave_room", buildJsonObject { })
                    )
                }
            }
        }
        update {
            it.copy(
                connection = JamConnection.CONNECTING,
                room = null,
                participants = emptyList(),
                playback = JamPlayback(),
                chat = emptyList(),
                typingUsers = emptyList(),
                chatHasMore = false,
                chatLoadingOlder = false,
                startReadyIds = emptySet(),
                startExpectedCount = 0,
                selfId = null,
                selfRole = "listener",
                stationMode = null,
                stationList = emptyList(),
                activeStationList = emptyList(),
                stationLists = emptyList(),
                activeStationListId = null,
                editingStationListId = null,
                stationListRevision = 0L,
                adminAuthed = false,
                notice = null,
                chatCooldownUntilMs = 0L,
                hasPreviousTrack = false,
                localPaused = false,
                isLocal = endpointOverride != null,
                localInviteText = localInviteText,
                localHostFingerprint =
                    shortLocalJamFingerprint(
                        expectedLocalFingerprint
                    ),
                diagnostic = JamDiagnostic()
            )
        }
        // Tras el reseteo del diagnóstico queda anotada la
        // salida como última acción de sala.
        if (hadRoom) {
            recordRoomAction(
                if (current != null || hostTransport != null) {
                    "leave_room → enviado"
                } else {
                    "leave_room → sin sesión, salida local"
                }
            )
        }
    }

    /**
     * Sale de la sala: libera los controles al instante.
     *
     * Primero se invalida la sesión (generación nueva +
     * wantConnected false) para que ningún mensaje en curso ni
     * reconexión en vuelo resucite la sala; después se pausa lo
     * local, se limpia el aviso y se cierra el socket directo,
     * sin depender del job de conexión cancelado.
     */
    fun leaveRoom() {
        // Anfitrión local que sale (también antes del sync):
        // su servidor y su anuncio se apagan con él.
        val wasLocalHost = _state.value.isLocal &&
            _state.value.isHost
        teardownSession()
        intent = null
        adminKey = null
        clearSessionIdentity()
        clearLocalEndpoint()
        update {
            it.copy(
                isLocal = false,
                localInviteText = null,
                localHostFingerprint = null
            )
        }
        update {
            it.copy(
                connection = if (radioJamConfigured()) {
                    JamConnection.IDLE
                } else {
                    JamConnection.UNCONFIGURED
                }
            )
        }
        if (wasLocalHost) {
            runCatching { onLocalSessionEnded?.invoke() }
        }
        refreshStations()
    }

    private fun connect() {
        if (endpointOverride == null && !radioJamConfigured()) {
            update {
                it.copy(
                    connection = JamConnection.UNCONFIGURED,
                    notice = "El servidor de Radio Aural aún no está " +
                        "configurado en esta versión."
                )
            }
            return
        }
        // Nunca se reutiliza un socket anterior: está atado por
        // ?room= a su sala. switchTo ya cerró el viejo; aquí
        // siempre se abre conexión nueva para la intención.
        wantConnected.value = true
        val generation = ++sessionGeneration.value
        // El bucle anterior se cancela y se ESPERA dentro del
        // nuevo antes del primer intento: nunca dos sockets
        // vivos a la vez, ni siquiera cambiando de sala con un
        // handshake aún en curso.
        val previousJob = connectionJob
        previousJob?.cancel()
        connectionJob = scope.launch {
            previousJob?.join()
            var backoffMs = 1000L
            // Camino de esta sesión (bloque A4): se entra siempre
            // primero por la web. Si el handshake no completa,
            // ese mismo ciclo cae al directo. Una conexión que
            // ya entró y se cae reconecta por el camino que
            // funcionó; solo si ese camino falla dos veces
            // seguidas se prueba el otro, también en el mismo
            // ciclo. El camino solo cambia ENTRE intentos, con
            // el socket anterior ya cerrado: nunca con la sala
            // sonando. Todo vive en variables del bucle, así que
            // una sesión nueva (otra sala) vuelve a la web.
            var preferredPath = RadioJamPath.WEB
            var failuresOnPreferred = 0
            var everEntered = false
            while (wantConnected.value &&
                generation == sessionGeneration.value
            ) {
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
                var cycleStable = false
                var nextPath = preferredPath
                // Máximo dos intentos por ciclo de reconexión:
                // el preferido y, solo en los casos de arriba,
                // el otro. Entre intentos no hay backoff; el
                // backoff se aplica una vez al cerrar el ciclo.
                while (wantConnected.value &&
                    generation == sessionGeneration.value
                ) {
                    val path = nextPath
                    val result = attemptSocket(generation, path)
                    if (!wantConnected.value ||
                        generation != sessionGeneration.value
                    ) {
                        break
                    }
                    // Backoff honesto: solo se resetea si esta
                    // conexión recibió sync_state y se mantuvo
                    // estable unos segundos. Resetear en el mero
                    // handshake convertía cualquier muerte
                    // inmediata en un bucle de ~2 s con
                    // «Reconectando» eterno. Esa misma estabilidad
                    // es la que confirma el camino: entró, sonó
                    // y al caer se vuelve por él sin contar fallo.
                    val syncAtMs = lastSyncStateAtMs.value
                    val stable = result.entered &&
                        syncAtMs > result.attemptStartMs &&
                        nowMs() - syncAtMs >= 5000L
                    if (stable) {
                        cycleStable = true
                        everEntered = true
                        preferredPath = path
                        failuresOnPreferred = 0
                        break
                    }
                    if (endpointOverride != null) {
                        // Jam local: un solo camino (el teléfono
                        // anfitrión), sin respaldo web/directo.
                        // El presupuesto de búsqueda/salida de
                        // abajo acota la reconexión.
                        everEntered = everEntered || result.entered
                        break
                    }
                    if (!result.entered && !everEntered) {
                        // Entrada nueva que aún no entró por
                        // ningún camino: si la web no completó
                        // el handshake, el directo se prueba ya,
                        // en este ciclo. Si el directo tampoco
                        // entra, el ciclo siguiente vuelve a
                        // empezar por la web.
                        if (path == RadioJamPath.WEB) {
                            nextPath = RadioJamPath.DIRECT
                            continue
                        }
                        preferredPath = RadioJamPath.WEB
                        failuresOnPreferred = 0
                        break
                    }
                    // Entró pero cayó sin estabilizar, o ya había
                    // entrado antes y este intento falló: cuenta
                    // como fallo de ese camino. El primer fallo
                    // reintenta el mismo camino tras el backoff;
                    // el segundo seguido prueba el otro en este
                    // mismo ciclo, y ese otro pasa a ser el
                    // preferido con su cuenta desde uno.
                    everEntered = true
                    if (path == preferredPath) {
                        failuresOnPreferred++
                    } else {
                        preferredPath = path
                        failuresOnPreferred = 1
                    }
                    if (failuresOnPreferred >= 2) {
                        nextPath = path.other()
                        continue
                    }
                    break
                }
                if (!wantConnected.value ||
                    generation != sessionGeneration.value
                ) {
                    break
                }
                if (cycleStable) {
                    backoffMs = 1000L
                }
                // Jam local sin anfitrión: presupuesto acotado.
                // Nunca entró (IP/código mal o distinta WiFi):
                // ~20 s buscando y salida con qué revisar. Ya
                // estaba dentro y se cayó (WiFi que vuelve):
                // 90 s para reentrar al directo; pasado eso, el
                // anfitrión cerró o se fue y se sale con aviso,
                // sin reconectar eternamente a una IP muerta.
                if (endpointOverride != null) {
                    val terminal = localTerminalNotice
                    if (terminal != null) {
                        exitLocalRoom(terminal)
                        break
                    }
                    val now = nowMs()
                    if (localFirstFailureAtMs == 0L) {
                        localFirstFailureAtMs = now
                    }
                    val budgetMs = if (localEverSynced) {
                        90_000L
                    } else {
                        20_000L
                    }
                    if (now - localFirstFailureAtMs > budgetMs) {
                        exitLocalRoom(
                            if (localEverSynced) {
                                "El anfitrión cerró la sala. " +
                                    "Tu reproducción sigue normal."
                            } else {
                                "No se encontró al anfitrión. " +
                                    "¿Están en la misma WiFi o " +
                                    "conectados a su punto de " +
                                    "acceso? Revisa la IP y el " +
                                    "código de su pantalla."
                            }
                        )
                        break
                    }
                }
                update {
                    it.copy(
                        connection = JamConnection.RECONNECTING,
                        notice = when {
                            endpointOverride != null &&
                                !localEverSynced ->
                                "Buscando al anfitrión… " +
                                    "¿Misma WiFi o punto de acceso?"
                            endpointOverride != null ->
                                "Conexión con el anfitrión " +
                                    "perdida. Reintentando…"
                            else ->
                                "Conexión perdida. Reintentando…"
                        }
                    )
                }
                delay(backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
            }
        }
    }

    /** Resultado de un intento de socket por un camino. */
    private class SocketAttempt(
        val entered: Boolean,
        val attemptStartMs: Long
    )

    /**
     * Un intento de conexión por [path], de principio a fin:
     * handshake con plazo de 6 s y, si entra, la sesión entera
     * hasta que el socket muere. El plazo solo cubre el
     * handshake: se espera la señal de «ya entró» con
     * withTimeoutOrNull mientras el socket corre en un async
     * hijo; si vence, se cancela ese hijo, se cierra su cliente
     * (aborta el handshake en curso en OkHttp/CIO) y se espera
     * su fin con join ANTES de devolver, así el intento de
     * respaldo nunca convive con un socket zombie. Si el
     * handshake falla rápido, la señal se completa en el
     * finally del hijo y el error real sale por await sin
     * esperar los 6 s. La cancelación de la sesión (salir o
     * cambiar de sala) se propaga tal cual, sin convertirse
     * en timeout ni en fallo de camino.
     */
    private suspend fun attemptSocket(
        generation: Long,
        path: RadioJamPath
    ): SocketAttempt {
        val client = createRadioHttpClient()
        val attemptStartMs = nowMs()
        var entered = false
        // Vence el plazo justo cuando el handshake completaba:
        // el bloque del socket lo comprueba al entrar y se
        // cierra sin publicar sesión ni enviar la intención,
        // para no crear una sala que el respaldo duplicaría.
        val handshakeExpired = MutableStateFlow(false)
        try {
            coroutineScope {
                val enteredSignal = CompletableDeferred<Unit>()
                val socketJob = async {
                    try {
                        // Jam local: el endpoint es el teléfono
                        // anfitrión y crear lleva el código ya
                        // elegido (la invitación se enseña antes
                        // de que el socket entre). Internet: el
                        // camino web/directo de A4.
                        val baseUrl = endpointOverride ?: path.wsUrl
                        val socketUrl = when (val current = intent) {
                            is Intent.Create ->
                                if (current.code != null) {
                                    "$baseUrl?create=1" +
                                        "&room=${current.code}"
                                } else {
                                    "$baseUrl?create=1"
                                }
                            is Intent.Join ->
                                "$baseUrl?room=${current.code}"
                            null -> baseUrl
                        }
                        client.webSocket(urlString = socketUrl) {
                            if (generation !=
                                sessionGeneration.value ||
                                !wantConnected.value ||
                                handshakeExpired.value
                            ) {
                                // Salió mientras conectaba (o el
                                // plazo venció en el mismo
                                // instante): no se resucita la
                                // sesión ni se envía intención.
                                return@webSocket
                            }
                            entered = true
                            enteredSignal.complete(Unit)
                            session.value = this
                            // Party local invitado: primero
                            // desafío, sin enviar nombre,
                            // PIN ni identidad. Solo tras
                            // verificar la huella del
                            // anfitrión sale join_room (ver
                            // local_challenge). En internet
                            // y anfitrión local, como siempre.
                            val localGuest =
                                endpointOverride != null &&
                                    localHostTransport == null
                            if (localGuest) {
                                localAwaitingChallenge = true
                                localChallengeNonce = null
                                localChallengeFingerprint =
                                    null
                            }
                            bridge.setJamActive(true)
                            update {
                                it.copy(
                                    connection =
                                        JamConnection.CONNECTED,
                                    diagnostic = it.diagnostic.copy(
                                        connectionPath = if (endpointOverride != null) {
                                            "local"
                                        } else {
                                            path.label
                                        }
                                    )
                                )
                            }
                            if (localGuest) {
                                val roomCode =
                                    (intent as? Intent.Join)
                                        ?.code ?: ""
                                val helloSent = sendEnvelope(
                                    "local_hello",
                                    buildJsonObject {
                                        put("code", roomCode)
                                    }
                                )
                                if (!helloSent) {
                                    localAwaitingChallenge =
                                        false
                                    recordError(
                                        "desafío local",
                                        IllegalStateException(
                                            "no salió el saludo " +
                                                "al anfitrión"
                                        )
                                    )
                                }
                            } else {
                                sendIntent()
                                // Re-autenticar admin tras
                                // reconectar (la clave sigue
                                // solo en memoria de esta
                                // sesión y atada a ella).
                                val stamp = captureStamp()
                                adminKey?.let { key ->
                                    scope.launch {
                                        if (stampStillValid(
                                                stamp
                                            )
                                        ) {
                                            sendEnvelope(
                                                "admin_auth",
                                                buildJsonObject {
                                                    put(
                                                        "admin_key",
                                                        key
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            startPing(generation)
                            startTick(generation)
                            for (frame in incoming) {
                                if (frame is Frame.Text) {
                                    // Blindaje: un error procesando
                                    // un mensaje se registra en el
                                    // diagnóstico, NUNCA tumba el
                                    // socket. Antes una excepción
                                    // aquí mataba la conexión en
                                    // cada vuelta, se tragaba en
                                    // silencio y la sala se
                                    // recargaba cada ~2 s sin llegar
                                    // a sonar.
                                    try {
                                        handleMessage(
                                            frame.readText(),
                                            generation
                                        )
                                    } catch (
                                        e: CancellationException
                                    ) {
                                        throw e
                                    } catch (e: Exception) {
                                        recordError("mensaje", e)
                                    }
                                }
                            }
                        }
                    } finally {
                        // Despierta la espera del handshake si el
                        // socket murió antes de entrar: el error
                        // real lo relanza await, sin esperar el
                        // plazo entero por un fallo ya ocurrido.
                        if (!enteredSignal.isCompleted) {
                            enteredSignal.complete(Unit)
                        }
                    }
                }
                val handshakeDone = withTimeoutOrNull(
                    RADIO_JAM_HANDSHAKE_TIMEOUT_MS
                ) {
                    enteredSignal.await()
                } != null
                if (!handshakeDone) {
                    handshakeExpired.value = true
                    socketJob.cancel()
                    client.close()
                    // Sin join no hay respaldo: el socket de
                    // este intento tiene que estar muerto antes
                    // de abrir el del otro camino.
                    socketJob.join()
                    if (generation == sessionGeneration.value) {
                        recordError(
                            "conexión ${path.label}",
                            IllegalStateException(
                                "handshake sin completar en 6 s"
                            )
                        )
                    }
                } else {
                    socketJob.await()
                }
            }
        } catch (e: CancellationException) {
            client.close()
            throw e
        } catch (e: Exception) {
            // Servidor caído / sin red / handshake rechazado: el
            // bucle decide respaldo o backoff, pero la causa
            // queda anotada con su camino, no se traga.
            if (generation == sessionGeneration.value) {
                recordError("conexión ${path.label}", e)
            }
        } finally {
            if (generation == sessionGeneration.value) {
                session.value = null
            }
            client.close()
        }
        return SocketAttempt(entered, attemptStartMs)
    }

    /**
     * Salida terminal de Jam local: cierra la sesión, pausa lo
     * local (teardown) y deja el aviso visible en el lobby.
     * No refresca estaciones: sin internet solo añadiría ruido.
     */
    private fun exitLocalRoom(notice: String) =
        exitRoomTerminal(notice)

    /**
     * Salida terminal de la sala con aviso claro y sin
     * reconectar: expulsión, código que ya no sirve o sala
     * local muerta. Pausa lo local (teardown), libera los
     * controles y deja el aviso visible en el lobby.
     */
    private fun exitRoomTerminal(notice: String) {
        val wasLocal = _state.value.isLocal
        teardownSession()
        intent = null
        adminKey = null
        clearSessionIdentity()
        clearLocalEndpoint()
        update {
            it.copy(
                connection = JamConnection.IDLE,
                isLocal = false,
                localInviteText = null,
                localHostFingerprint = null,
                notice = notice
            )
        }
        recordRoomAction("Aural Party → salida: $notice")
        if (!wasLocal) refreshStations()
        // Si éramos el anfitrión, Android apaga servidor,
        // anuncio y notificación: la sala muerta no se sigue
        // anunciando en «Cerca de ti».
        runCatching { onLocalSessionEnded?.invoke() }
    }

    /**
     * Anota un error en el diagnóstico visible, con freno para
     * no repintar el mismo error cada 500 ms desde el tick.
     * Nada se traga en silencio: si algo muere, se ve qué fue.
     */
    private fun recordError(where: String, e: Exception) {
        val message = "$where: ${e.message ?: e.toString()}"
        val now = nowMs()
        if (message == lastRecordedError &&
            now - lastRecordedErrorAtMs < 10_000L
        ) {
            return
        }
        lastRecordedError = message
        lastRecordedErrorAtMs = now
        runCatching { updateDiagnostic(lastError = message) }
    }

    private suspend fun sendIntent() {
        when (val current = intent) {
            is Intent.Join -> sendEnvelope("join_room", buildJsonObject {
                put("code", current.code)
                put("name", displayName)
                profileAvatar?.let { put("avatar", it) }
                put("client_id", sessionClientId)
                put("reconnect_token", sessionReconnectToken)
                // Solo Party local: el PIN nunca va en claro
                // contra un anfitrión con desafío; va su
                // prueba atada a nonce+huella. Contra un
                // anfitrión viejo sin desafío (localLegacyJoin)
                // se manda como antes para no romper la
                // entrada, y en internet localPin es null.
                if (endpointOverride != null) {
                    val pin = localPin
                    val nonce = localChallengeNonce
                    val fingerprint =
                        localChallengeFingerprint
                    if (pin != null && nonce != null &&
                        fingerprint != null
                    ) {
                        put(
                            "local_pin_proof",
                            localJamPinProof(
                                pin, nonce, fingerprint
                            )
                        )
                    } else if (pin != null &&
                        localLegacyJoin
                    ) {
                        put("local_pin", pin)
                    }
                }
            })
            is Intent.Create -> sendEnvelope("create_room", buildJsonObject {
                put("name", displayName)
                profileAvatar?.let { put("avatar", it) }
                put("mode", current.mode)
                put("room_name", current.roomName)
                put("client_id", sessionClientId)
                put("reconnect_token", sessionReconnectToken)
            })
            null -> Unit
        }
    }

    /**
     * Dos pings distintos:
     * - Mantenimiento EXACTO {"type":"ping","payload":{}}:
     *   el servidor lo responde en el runtime sin despertar
     *   la sala (auto-response). Es el único cuando no
     *   suena nada en la sala o la estación.
     * - Reloj, con client_time_ms: mide RTT y offset estilo
     *   NTP contra el anfitrión (Jam local, ráfaga 1 s x10
     *   y luego cada 3 s, barato en LAN) o contra el
     *   servidor de salas (Jam online solo con sala activa
     *   y pista sonando: ráfaga 1 s x8 al arrancar y luego
     *   cada 12 s; estación sonando: ráfaga 1 s x4 y luego
     *   cada 20 s, para que el offset de la radio deje de
     *   llevar la latencia de ida sin despertar el objeto
     *   más de lo justo; sin nada sonando no se despierta
     *   cada pocos segundos). El servidor ya respondía el
     *   pong de reloj en cualquier sala, estación incluida:
     *   esto es solo cliente. El anfitrión local no
     *   pinguea: su reloj es la referencia.
     */
    private fun startPing(generation: Long) {
        pingJob?.cancel()
        if (localHostTransport != null) return
        pingJob = scope.launch {
            var clockSent = 0
            var lastMaintenanceMs = 0L
            while (wantConnected.value && hasTransport() &&
                generation == sessionGeneration.value
            ) {
                if (localHostTransport != null) return@launch
                if (endpointOverride != null) {
                    sendEnvelope("ping", buildJsonObject {
                        put("client_time_ms", nowMs())
                    })
                    clockSent++
                    delay(if (clockSent < 10) 1_000L else 2_000L)
                } else {
                    val state = _state.value
                    val roomActive = state.room != null &&
                        state.playback.isPlaying &&
                        state.playback.track != null
                    if (roomActive) {
                        val isStation =
                            state.room?.isStation == true
                        sendEnvelope("ping", buildJsonObject {
                            put("client_time_ms", nowMs())
                        })
                        clockSent++
                        delay(
                            when {
                                isStation && clockSent < 4 ->
                                    1_000L
                                isStation -> 20_000L
                                clockSent < 8 -> 1_000L
                                else -> 12_000L
                            }
                        )
                    } else {
                        clockSent = 0
                        if (nowMs() - lastMaintenanceMs >=
                            240_000L
                        ) {
                            lastMaintenanceMs = nowMs()
                            sendEnvelope(
                                "ping", buildJsonObject { }
                            )
                        }
                        delay(5_000L)
                    }
                }
            }
        }
    }

    // ----------------------------------------------------------
    // Acciones del cliente
    // ----------------------------------------------------------

    /**
     * Envía al chat con eco optimista y bandeja de salida:
     * el mensaje se pinta ya como pendiente con su
     * client_msg_id y sale en orden, uno esperando eco del
     * siguiente. Si el socket está caído o el servidor
     * frena por cooldown, se reintenta al reconectar o al
     * vencer el freno; el servidor deduplica por
     * (cliente, client_msg_id), así que llega una sola vez.
     * Nunca se pierde en silencio limpiando el campo.
     */
    fun sendChat(text: String, replyTo: String? = null) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val state = _state.value
        if (state.room == null) {
            setNotice("Entra a una sala para escribir en el chat.")
            return
        }
        val clientMsgId = newJamClientId()
        val message = JamChatMessage(
            id = "local-$clientMsgId",
            userId = state.selfId ?: sessionClientId,
            userName = displayName.ifBlank {
                state.displayName.ifBlank { "Invitado" }
            },
            text = clean,
            replyTo = replyTo,
            // Sello para pintar/ordenar: pared, nunca
            // sincroniza nada.
            serverTimeMs = SystemDates.nowEpochMillis(),
            clientMsgId = clientMsgId,
            pending = true
        )
        update {
            it.copy(chat = (it.chat + message).takeLast(600))
        }
        setChatTyping(false)
        flushChatOutbox()
    }

    /** Manda el primer pendiente si no hay uno en vuelo. */
    private fun flushChatOutbox() {
        if (!hasTransport() || chatInFlightId != null) {
            return
        }
        val next = _state.value.chat
            .firstOrNull { it.pending } ?: return
        val clientMsgId = next.clientMsgId ?: return
        chatInFlightId = clientMsgId
        lastIntentKind = "chat"
        lastIntentAtMs = nowMs()
        // Atado a la sala donde se escribió: si cambiaste
        // de sala con el mensaje en la bandeja, no sale
        // hacia la nueva; se descarta con aviso.
        val stamp = captureStamp()
        scope.launch {
            if (!stampStillValid(stamp)) {
                chatInFlightId = null
                dropPendingChat()
                setNotice(
                    "Ese mensaje era de la sala anterior " +
                        "y no se envió a esta."
                )
                return@launch
            }
            val sent = sendEnvelope(
                "send_chat", buildJsonObject {
                    put("text", next.text)
                    next.replyTo?.let {
                        put("reply_to", it)
                    }
                    put("client_msg_id", clientMsgId)
                }
            )
            if (!sent && chatInFlightId == clientMsgId) {
                // Queda pendiente y el reintento de 6 s lo
                // vuelve a intentar en la misma sala.
                recordRoomAction(
                    "send_chat → no salió, reintento"
                )
            }
        }
        // Sin eco en 6 s (socket caído a mitad): se reenvía
        // el mismo client_msg_id, el servidor deduplica.
        chatRetryJob?.cancel()
        chatRetryJob = scope.launch {
            delay(6_000L)
            if (chatInFlightId == clientMsgId) {
                chatInFlightId = null
                flushChatOutbox()
            }
        }
    }

    /** Reintenta la bandeja tras [delayMs] (cooldown). */
    private fun scheduleChatFlush(delayMs: Long) {
        chatRetryJob?.cancel()
        chatRetryJob = scope.launch {
            delay(delayMs.coerceAtLeast(0L))
            flushChatOutbox()
        }
    }

    /** Fuera pendientes (muteado/vacío): el aviso ya lo dice. */
    private fun dropPendingChat() {
        chatInFlightId = null
        chatRetryJob?.cancel()
        chatRetryJob = null
        update { state ->
            state.copy(
                chat = state.chat.filter { !it.pending }
            )
        }
    }

    /**
     * «Está escribiendo» propio: true al pasar de vacío a
     * texto con heartbeat cada 3 s; false al vaciar, enviar
     * o salir de la pestaña. Fuera de la puerta de
     * reproducción y del cooldown de chat.
     */
    fun setChatTyping(typing: Boolean) {
        if (typing == selfTyping) return
        if (typing && _state.value.room == null) return
        selfTyping = typing
        typingJob?.cancel()
        typingJob = null
        sendTyping(typing)
        if (typing) {
            typingJob = scope.launch {
                while (selfTyping && wantConnected.value) {
                    delay(3_000L)
                    if (selfTyping) sendTyping(true)
                }
            }
        }
    }

    private fun sendTyping(typing: Boolean) {
        scope.launch {
            sendEnvelope("chat_typing", buildJsonObject {
                put("typing", typing)
            })
        }
    }

    /**
     * Página anterior del historial al llegar arriba del
     * scroll: pide antes del seq más viejo conocido y al
     * llegar se antepone deduplicando por id.
     */
    fun requestOlderChat() {
        val state = _state.value
        if (!state.chatHasMore || state.chatLoadingOlder) {
            return
        }
        val oldestSeq = state.chat
            .filter { it.seq > 0L }
            .minOfOrNull { it.seq } ?: return
        update { it.copy(chatLoadingOlder = true) }
        scope.launch {
            sendEnvelope(
                "chat_history_request",
                buildJsonObject {
                    put("before_seq", oldestSeq)
                    put("limit", 50)
                }
            )
        }
        chatHistoryJob?.cancel()
        chatHistoryJob = scope.launch {
            delay(6_000L)
            update { it.copy(chatLoadingOlder = false) }
        }
    }

    /**
     * Rota los tokens de audio local ya servidos y reemite
     * las URLs de mis pistas en la sala (actual y cola).
     * Se llama al expulsar a alguien, al irse alguien y
     * al refrescar el acceso: quien salió se queda con
     * URLs muertas aunque las hubiera guardado. Los
     * demás reciben local_track_url_update y recargan la
     * pista si es la que suena; la posición no se mueve
     * (el servidor no reinicia el ancla).
     */
    private fun rotateLocalAudioAndReissue() {
        if (endpointOverride == null) return
        val rotated = runCatching {
            bridge.rotateLocalAudioTokens()
        }.getOrDefault(emptyMap())
        if (rotated.isEmpty()) return
        val playback = _state.value.playback
        val mine = listOfNotNull(playback.track) +
            playback.queue
        mine.forEach { track ->
            val oldUrl = track.streamUrl ?: return@forEach
            val newUrl = rotated[oldUrl]
                ?: return@forEach
            sendSensitive(
                "local_track_url_update",
                buildJsonObject {
                    put("track_id", track.id)
                    put("stream_url", newUrl)
                },
                "renovar el acceso a tu música local"
            )
        }
        recordRoomAction(
            "tokens de audio local rotados (" +
                rotated.size + ")"
        )
    }

    /** Borra un mensaje del historial (solo admin estación). */
    fun deleteChatMessage(messageId: String) {
        sendSensitive(
            "admin_moderate",
            buildJsonObject {
                put("action", "delete_message")
                put("message_id", messageId)
            },
            "borrar ese mensaje"
        )
    }


    /** Limpia el chat de la emisora (solo admin). */
    fun clearStationChat() {
        sendSensitive(
            "admin_moderate",
            buildJsonObject {
                put("action", "clear_chat")
            },
            "limpiar el chat"
        )
    }

    /**
     * Fusiona mensajes entrantes con los que ya hay, por id
     * y por client_msg_id (el eco sustituye al optimista).
     * Al reconectar no se reemplaza la lista perdiendo lo
     * paginado ni lo pendiente de la bandeja.
     */
    private fun mergeChat(
        existing: List<JamChatMessage>,
        incoming: List<JamChatMessage>
    ): List<JamChatMessage> {
        val byId = LinkedHashMap<String, JamChatMessage>()
        existing.forEach { byId[it.id] = it }
        incoming.forEach { message ->
            val optimistic = byId.values.firstOrNull {
                it.pending &&
                    message.clientMsgId != null &&
                    it.clientMsgId == message.clientMsgId
            }
            if (optimistic != null) {
                byId.remove(optimistic.id)
            }
            byId[message.id] = message
        }
        // Orden estable por secuencia del servidor, nunca
        // por reloj del teléfono: confirmados por seq y
        // pendientes detrás en su orden de envío (la
        // ordenación de Kotlin es estable). Antes el
        // desempate por serverTimeMs mezclaba pendientes
        // según el reloj de cada teléfono.
        return byId.values.sortedWith(
            compareBy<JamChatMessage> {
                if (it.seq > 0L) 0 else 1
            }.thenBy { it.seq }
        ).takeLast(600)
    }

    /** typing del servidor a reloj local, sin uno mismo. */
    private fun parseTypingUsers(
        array: JsonArray?,
        selfId: String?
    ): List<JamTypingUser>? {
        array ?: return null
        val now = nowMs()
        return array.mapNotNull { element ->
            val obj = element as? JsonObject
                ?: return@mapNotNull null
            val id = obj.str("user_id") ?: obj.str("id")
                ?: return@mapNotNull null
            if (id == selfId) return@mapNotNull null
            if (obj.bool("typing") == false) {
                return@mapNotNull null
            }
            val serverExpires = obj.long("expires_at_ms")
                ?: 0L
            val localExpires = if (serverExpires > 0L) {
                now + (serverExpires - serverNowMs())
            } else {
                now + 4_000L
            }
            if (localExpires <= now) {
                return@mapNotNull null
            }
            JamTypingUser(
                id = id,
                name = obj.str("user_name")
                    ?: obj.str("name") ?: "Invitado",
                expiresAtMs = localExpires
            )
        }
    }

    /**
     * Añade una canción a la cola (colaborativo o quien
     * manda). Por la puerta, en orden de toque y sin perder
     * ninguna: una multiselección ya no se come el cooldown
     * compartido ni frena a las demás acciones.
     *
     * Devuelve false sin encolar nada si ya no hay sala,
     * es estación o se perdió el permiso: la guarda vive
     * también aquí, no solo en la UI, cerrando la carrera
     * para todos los llamadores. El flujo de sala nueva no
     * se rompe: al disparar ya es anfitrión confirmado.
     */
    fun addToQueue(track: JamTrack): Boolean {
        val state = _state.value
        if (state.room == null ||
            state.room.isStation ||
            !state.canAddToQueue
        ) {
            recordRoomAction(
                "queue_add → rechazado en el controlador " +
                    "(sin sala, estación o sin permiso)"
            )
            return false
        }
        // Tope de altas en espera: una multiselección
        // gigante no deja la puerta ocupada minutos ni
        // crece sin límite en memoria.
        val pendingAdds = gatePending.value.count {
            it.kind == "queue_add"
        }
        if (pendingAdds >= 100) {
            setNotice(
                "La cola ya tiene muchas canciones en " +
                    "camino; espera a que entren."
            )
            return false
        }
        val suggested = track.copy(
            suggestedBy = displayName,
            ownerId = if (track.isLocalFile) {
                sessionClientId
            } else {
                track.ownerId
            }
        )
        val title = track.title.ifBlank { track.id }
        recordRoomAction("queue_add → «$title» en la puerta")
        val batch = mutableListOf(suggested)
        enqueueGate(
            GateAction(
                kind = "queue_add",
                type = "playback_action",
                mergeKey = null,
                user = true,
                label = "añadir «$title»",
                sessionGen = sessionGeneration.value,
                batchTracks = batch,
                buildPayload = {
                    buildJsonObject {
                        put("action", "queue_add")
                        if (batch.size == 1) {
                            put(
                                "track",
                                trackToJson(batch.first())
                            )
                        } else {
                            put("tracks", buildJsonArray {
                                batch.forEach {
                                    add(trackToJson(it))
                                }
                            })
                        }
                    }
                },
                onSent = {
                    recordRoomAction(
                        "queue_add → «$title» enviado"
                    )
                }
            )
        )
        return true
    }

    /**
     * Pone una canción ahora (solo quien manda / admin en
     * vivo): tocando una de la cola o con el botón anterior.
     * Por la puerta y fusionando: si tocas dos seguidas solo
     * sale la última. Quien la sugirió se conserva si ya
     * venía en la cola; si no, eres tú.
     */
    fun playTrackNow(track: JamTrack): Boolean {
        // Con optimismo local, un oyente no puede mover su
        // reproductor por esta vía: solo quien manda.
        if (!_state.value.canControl) return false
        bridge.clearFailedVideoId()
        failedHandledKey = null
        val suggested = if (track.suggestedBy.isNullOrBlank()) {
            track.copy(suggestedBy = displayName)
        } else {
            track
        }
        val title = track.title.ifBlank { track.id }
        // Optimismo local: destino conocido, suena ya en
        // este teléfono (corte seco) y la cola optimista
        // pierde la pista puesta; el eco confirma.
        optimisticTrackChange(
            target = track,
            optimisticQueue = _state.value.playback.queue
                .filterNot { it.id == track.id },
            skipCount = 0,
            destinations = listOf(track.id)
        )
        enqueueGate(
            GateAction(
                kind = "change_track",
                type = "playback_action",
                mergeKey = "change_track",
                user = true,
                label = "poner «$title»",
                urgent = true,
                sessionGen = sessionGeneration.value,
                buildPayload = {
                    buildJsonObject {
                        put("action", "change_track")
                        put("track", trackToJson(suggested))
                        put("position_ms", 0L)
                        put("is_playing", true)
                    }
                },
                onSent = {
                    recordRoomAction(
                        "change_track → «$title» enviado"
                    )
                }
            )
        )
        return true
    }

    fun hostPlayPause(playing: Boolean) {
        // Solo quien manda difunde: un oyente que llegue aquí
        // por un control externo no manda nada a la sala.
        if (!_state.value.canControl) return
        // Durante la espera Jam: pausa cancela la espera
        // (optimista al instante); play pide soltar ya por
        // la puerta sin sonar antes que la sala.
        val pendingAtTouch =
            _state.value.playback.pendingStart
        if (pendingAtTouch != null && playing) {
            enqueueGate(
                GateAction(
                    kind = "play",
                    type = "playback_action",
                    mergeKey = "playpause",
                    user = true,
                    label = "play",
                    urgent = true,
                    sessionGen = sessionGeneration.value,
                    buildPayload = {
                        buildJsonObject {
                            put("action", "play")
                            put("position_ms", 0L)
                            put("is_playing", true)
                        }
                    }
                )
            )
            return
        }
        if (pendingAtTouch != null && !playing) {
            update {
                it.copy(
                    playback = it.playback.copy(
                        pendingStart = null,
                        isPlaying = false,
                        positionMs = 0L,
                        startsAtMs = 0L,
                        anchorLocalMs = nowMs()
                    )
                )
            }
        }
        // Play repetido durante la mini-cuenta de
        // reanudación: ya viene la suelta sincronizada;
        // sonar al toque rompería justo lo que se arregla.
        if (playing &&
            _state.value.playback.isPlaying &&
            _state.value.playback.startsAtMs > serverNowMs()
        ) {
            return
        }
        if (playing) {
            // Reintento explícito: el fallo anterior no veta.
            bridge.clearFailedVideoId()
            failedHandledKey = null
        }
        val stateAtTouch = _state.value
        // Pausa local del temporizador y play explícito:
        // volver al directo; si la sala ya sonaba, no hay
        // nada que difundir.
        if (playing && stateAtTouch.localPaused) {
            localPauseForSleepTimer = false
            resumeLive()
            if (stateAtTouch.playback.isPlaying) return
        }
        // Sin pista y play con cola: destino conocido (la
        // primera), arranque local ya como cambio de pista.
        val queueHead = stateAtTouch.playback.queue
            .firstOrNull()
        if (playing &&
            stateAtTouch.playback.track == null &&
            queueHead != null
        ) {
            optimisticTrackChange(
                target = queueHead,
                optimisticQueue = stateAtTouch.playback.queue
                    .drop(1),
                skipCount = 0,
                destinations = listOf(queueHead.id)
            )
        } else if (stateAtTouch.playback.track != null) {
            // Optimismo local: icono, posición esperada y
            // puente cambian al toque; el doble toque se
            // calcula desde este estado y deshace. La puerta
            // fusiona y deja el último valor.
            val expected = expectedPositionMs(
                stateAtTouch.playback
            )
            // Reanudar en Jam es una suelta sincronizada,
            // igual que el arranque: quien manda tampoco
            // suena al toque. Prepara en pausa y espera el
            // starts_at del servidor (500 ms local, 800 ms
            // online); la radio no espera, como siempre.
            val waitResume = playing &&
                !stateAtTouch.playback.isPlaying &&
                stateAtTouch.room?.isStation != true
            val countdownMs = if (waitResume) {
                resumeCountdownMs()
            } else {
                0L
            }
            if (waitResume) {
                armImmediateAnchor()
                // Clavar la pausa en la posición de la
                // sala antes de soltar: si el puente
                // quedó unos ms corrido al pausar, la
                // suelta no hereda ese desfase.
                if (bridge.canPlayOnline &&
                    bridge.currentVideoId() ==
                    stateAtTouch.playback.track.id &&
                    kotlin.math.abs(
                        bridge.currentPositionMs() - expected
                    ) > 120L &&
                    expected <= bridge.bufferedPositionMs()
                ) {
                    bridge.seekTo(expected)
                }
            }
            update {
                it.copy(
                    playback = it.playback.copy(
                        isPlaying = playing,
                        positionMs = expected,
                        startsAtMs = if (waitResume) {
                            serverNowMs() + countdownMs
                        } else {
                            0L
                        },
                        anchorLocalMs = nowMs() + countdownMs
                    )
                )
            }
            registerOptimistic(
                kind = OptimisticKind.PLAY_PAUSE,
                trackId = stateAtTouch.playback.track.id,
                playing = playing,
                positionMs = expected
            )
            if (bridge.canPlayOnline &&
                !_state.value.localPaused &&
                !waitResume
            ) {
                bridge.setPlaying(playing)
            }
        }
        val capturedTrackId = _state.value.playback.track?.id
        // Por la puerta fusionando al último valor: play y
        // pausa seguidos no se comen el cooldown entre sí.
        // La posición se calcula al salir, no al tocar: si
        // esperó en la puerta, no se pausa hacia atrás.
        enqueueGate(
            GateAction(
                kind = if (playing) "play" else "pause",
                type = "playback_action",
                mergeKey = "playpause",
                user = true,
                label = if (playing) "play" else "pausa",
                urgent = true,
                sessionGen = sessionGeneration.value,
                buildPayload = {
                    val playback = _state.value.playback
                    // Sin pista actual, la posición local es de
                    // otra canción (o de nada): mandar 0 y el
                    // servidor arranca la cola desde el
                    // principio de su primera canción. Si la
                    // pista cambió esperando, manda la
                    // esperada de la nueva.
                    val positionMs = when {
                        playback.track == null -> 0L
                        playback.track.id == capturedTrackId &&
                            bridge.currentVideoId() ==
                            capturedTrackId ->
                            bridge.currentPositionMs()
                        else -> expectedPositionMs(playback)
                    }
                    buildJsonObject {
                        put(
                            "action",
                            if (playing) "play" else "pause"
                        )
                        put("position_ms", positionMs)
                        put("is_playing", playing)
                    }
                }
            )
        )
    }

    /**
     * Anterior de quien manda, sin prev en el servidor: si la
     * actual lleva más de 3 s, reinicia con seek a 0 (misma
     * convención que el reproductor local); si no, pone la
     * anterior guardada de la sesión con change_track por la
     * puerta. En radio con DJ, la anterior de la lista de la
     * estación (con vuelta al final de la lista).
     */
    fun hostSkipPrevious() = hostSkipPrevious(direct = false)

    private fun hostSkipPrevious(direct: Boolean) {
        val state = _state.value
        if (!state.canControl) return
        val current = state.playback.track ?: return
        if (!direct &&
            expectedPositionMs(state.playback) > 3_000L
        ) {
            hostSeek(0L)
            return
        }
        val stationPrevious = if (state.room?.isStation == true) {
            val list = state.activeStationList
                .ifEmpty { state.stationList }
            val index = list.indexOfFirst { it.id == current.id }
            if (index >= 0 && list.size > 1) {
                list[(index - 1 + list.size) % list.size]
            } else {
                null
            }
        } else {
            null
        }
        val target = stationPrevious
            ?: previousTrack?.takeIf { it.id != current.id }
        if (target == null) {
            setNotice(
                "No hay canción anterior en esta sesión."
            )
            return
        }
        playTrackNow(target)
    }

    // ----------------------------------------------------------
    // Pausa local del oyente y vuelta al directo (bloque 7)
    // ----------------------------------------------------------

    /**
     * Pausa solo en este teléfono: quien no manda la
     * reproducción ([RadioJamState.canPauseLocally]) deja de
     * oír el directo sin difundir nada. La sesión sigue viva
     * (socket, chat, cola y estado se actualizan) y si la
     * canción cambia en el servidor no arranca en local.
     * Quien manda no entra aquí: su pausa es [hostPlayPause].
     */
    fun pauseLocally() = pauseLocallyInternal(
        allowControl = false
    )

    /**
     * Pausa local del temporizador de suspensión en sesión:
     * nunca se difunde, también si quien manda lo usa (su
     * pausa local, como la del oyente). «Volver al directo»
     * reincorpora igual que al oyente.
     */
    fun pauseLocallyForSleepTimer() = pauseLocallyInternal(
        allowControl = true
    )

    private fun pauseLocallyInternal(allowControl: Boolean) {
        val state = _state.value
        if (state.localPaused) return
        if (!allowControl && !state.canPauseLocally) return
        if (allowControl && !state.inRoom) return
        if (!bridge.canPlayOnline) return
        if (state.playback.track == null ||
            (!state.playback.isPlaying &&
                state.playback.pendingStart == null)
        ) {
            return
        }
        localPauseForSleepTimer = allowControl
        update { it.copy(localPaused = true) }
        localPausedSinceMs = nowMs()
        // Un arranque en curso (carga o cuenta atrás) no puede
        // sonar después de pausar: se cancela y su generación
        // queda invalidada. Al reanudar se arranca el directo
        // de ese momento, sea la misma pista o la nueva.
        playbackJob?.cancel()
        playbackJob = null
        playGeneration++
        loadingVideoId = null
        bridge.setPlaying(false)
        updateDiagnostic(lastAction = "pausado en tu teléfono")
    }

    /**
     * «Volver al directo»: limpia la pausa local y reincorpora
     * a la posición esperada AHORA. Nunca sigue donde pausó:
     * misma pista, seek a la esperada y play; pista cambiada
     * mientras pausaba (o nada local), arranque normal de la
     * actual en su posición en directo.
     */
    fun resumeLive() {
        if (!_state.value.localPaused) return
        localPauseForSleepTimer = false
        update { it.copy(localPaused = false) }
        localPausedSinceMs = 0L
        resumeToLive()
    }

    /**
     * Reincorpora al directo con la pausa local ya limpia.
     * Respeta la guarda «ya cargando» (no relanza la misma
     * pista que ya carga), la generación y la cuenta atrás
     * del servidor vía [launchTrack] cuando toca arrancar.
     * Si el servidor está en pausa, se queda en pausa en su
     * posición: volver al directo no es dar play por el
     * anfitrión.
     */
    private fun resumeToLive() {
        val playback = _state.value.playback
        val track = playback.track
        if (track == null) {
            bridge.setPlaying(false)
            updateDiagnostic(lastAction = "sin pista en el servidor")
            return
        }
        if (!bridge.canPlayOnline) {
            updateDiagnostic()
            return
        }
        // Reanudar es reintento explícito: el fallo guardado
        // de esta pista no veta la vuelta al directo.
        if (bridge.failedVideoId() == track.id) {
            bridge.clearFailedVideoId()
            failedHandledKey = null
        }
        val expected = expectedPositionMs(playback)
        // Ventana de silencio: la foto del reproductor tarda
        // en reflejar el play y el tick no debe leerla como
        // una pausa externa nueva.
        silenceUntilMs = nowMs() + 2500L
        val countdownPending = playback.isPlaying &&
            playback.startsAtMs > serverNowMs()
        when {
            bridge.currentVideoId() == track.id &&
                loadingVideoId == track.id -> {
                // Ya cargando esta pista: no se relanza. Con
                // cuenta atrás manda el arranque programado;
                // sin ella, play/pausa según el servidor.
                if (!countdownPending) {
                    bridge.setPlaying(playback.isPlaying)
                }
                updateDiagnostic(
                    lastAction = "volviendo al directo, ya cargando"
                )
            }
            bridge.currentVideoId() == track.id &&
                !countdownPending -> {
                if (playback.isPlaying) {
                    bridge.resumeAt(expected)
                } else {
                    bridge.seekTo(expected)
                    bridge.setPlaying(false)
                }
                updateDiagnostic(lastAction = "de vuelta al directo")
            }
            else -> launchTrack(track, playback, expected)
        }
    }

    /**
     * Si quien pausaba en local pasa a mandar (le hacen
     * anfitrión/co-anfitrión o el admin toma el control), la
     * pausa local se limpia y se reincorpora al directo: no
     * queda un reproductor pausado fantasma con controles de
     * anfitrión. Con [resume] false solo se limpia la marca
     * porque el evento que sigue (sync) ya aplica el directo.
     * Devuelve true si había pausa local que limpiar.
     */
    private fun clearLocalPauseIfCanControl(
        resume: Boolean = true
    ): Boolean {
        val state = _state.value
        if (!state.localPaused || !state.canControl) return false
        // Pausa local del temporizador de quien manda: no
        // se limpia sola; sale con play/«Volver al directo».
        if (localPauseForSleepTimer) return false
        update { it.copy(localPaused = false) }
        localPausedSinceMs = 0L
        if (resume) resumeToLive()
        return true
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
        if (!_state.value.canControl) return
        val stateAtTouch = _state.value
        val targetMs = positionMs.coerceAtLeast(0L)
        if (stateAtTouch.playback.track != null) {
            // Optimismo local: posición, ancla y audio se
            // mueven al soltar; el ticker del Now Playing ya
            // lee la posición nueva y el pulgar no rebota.
            // Seek durante la mini-cuenta: cancela la
            // suelta y queda en pausa en la posición
            // pedida; el play siguiente suelta parejo.
            val cancelCountdown =
                stateAtTouch.playback.isPlaying &&
                    stateAtTouch.playback.startsAtMs >
                    serverNowMs()
            update {
                it.copy(
                    playback = it.playback.copy(
                        isPlaying = stateAtTouch.playback
                            .isPlaying && !cancelCountdown,
                        positionMs = targetMs,
                        startsAtMs = 0L,
                        anchorLocalMs = nowMs(),
                        // Seek en espera: cancela la espera.
                        pendingStart = null
                    )
                )
            }
            registerOptimistic(
                kind = OptimisticKind.SEEK,
                trackId = stateAtTouch.playback.track.id,
                playing = stateAtTouch.playback.isPlaying &&
                    !cancelCountdown,
                positionMs = targetMs
            )
            if (cancelCountdown && bridge.canPlayOnline) {
                bridge.setPlaying(false)
            }
            if (bridge.canPlayOnline &&
                bridge.currentVideoId() ==
                stateAtTouch.playback.track.id
            ) {
                bridge.seekTo(targetMs)
            }
        }
        val capturedTrackId = _state.value.playback.track?.id
        // Por la puerta fusionando: varios seeks seguidos
        // solo mandan el último. Si la pista cambió mientras
        // esperaba, el seek era de la anterior: se descarta.
        enqueueGate(
            GateAction(
                kind = "seek",
                type = "playback_action",
                mergeKey = "seek",
                user = true,
                label = "seek",
                sessionGen = sessionGeneration.value,
                buildPayload = {
                    buildJsonObject {
                        put("action", "seek")
                        put(
                            "position_ms",
                            positionMs.coerceAtLeast(0L)
                        )
                    }
                },
                guard = {
                    capturedTrackId == null ||
                        _state.value.playback.track?.id ==
                        capturedTrackId
                }
            )
        )
    }

    fun hostSkipNext() {
        if (!_state.value.canControl) return
        val stateAtTouch = _state.value
        // Destino conocido: la primera de la cola (en
        // estación, si la cola derivada no la trae, la
        // siguiente de la lista). Avance local ya, corte
        // seco a la precargada; la cola optimista se
        // desplaza y el contador de saltos encadena toques.
        val fromQueue = stateAtTouch.playback.queue
            .firstOrNull()
        val stationNext = if (fromQueue == null &&
            stateAtTouch.room?.isStation == true
        ) {
            val list = stateAtTouch.activeStationList
                .ifEmpty { stateAtTouch.stationList }
            val index = list.indexOfFirst {
                it.id == stateAtTouch.playback.track?.id
            }
            if (index >= 0 && list.size > 1) {
                list[(index + 1) % list.size]
            } else {
                null
            }
        } else {
            null
        }
        val destination = fromQueue ?: stationNext
        if (destination != null) {
            val previousPending = pendingOptimistic
            val chained = previousPending != null &&
                previousPending.kind ==
                OptimisticKind.TRACK &&
                lastServerPlayback?.track?.id !=
                previousPending.trackId
            optimisticTrackChange(
                target = destination,
                optimisticQueue = if (fromQueue != null) {
                    stateAtTouch.playback.queue.drop(1)
                } else {
                    stateAtTouch.playback.queue
                        .filterNot { it.id == destination.id }
                },
                skipCount = if (chained) {
                    (previousPending?.skipCount ?: 0) + 1
                } else {
                    1
                },
                destinations = if (chained) {
                    (previousPending?.destinations
                        ?: emptyList()) + destination.id
                } else {
                    listOf(destination.id)
                }
            )
        }
        // Por la puerta sin fusionar: dos toques de
        // siguiente saltan dos, aunque el eco del primero
        // llegue antes de que salga el segundo.
        enqueueGate(
            GateAction(
                kind = "skip_next",
                type = "playback_action",
                mergeKey = null,
                user = true,
                label = "siguiente",
                urgent = true,
                sessionGen = sessionGeneration.value,
                buildPayload = {
                    buildJsonObject {
                        put("action", "skip_next")
                        put("position_ms", 0L)
                    }
                }
            )
        )
    }

    // ----------------------------------------------------------
    // Controles de fuera de la sala (parte 2): MiniPlayer, Now
    // Playing, notificación y auriculares NO tocan el
    // reproductor crudo en sesión; entran por aquí y manda la
    // sala según el rol. Quien manda produce el mismo intent
    // que el botón de la sala (por la puerta de la parte 1);
    // el oyente pausa en su teléfono o vuelve al directo, y
    // su salto/seek es no-op con aviso, nunca desincroniza.
    // Devuelve true si la sala se quedó el control (también
    // en el no-op): fuera de sala devuelve false y el
    // reproductor normal sigue como siempre. El tick queda
    // como red de seguridad (llamadas, foco de audio), ya no
    // como mecanismo principal.
    // ----------------------------------------------------------

    /** Play/pausa externo ya resuelto a intención. */
    fun externalPlayPause(playing: Boolean): Boolean {
        val state = _state.value
        if (!state.inRoom) return false
        if (state.canControl) {
            if (playing && state.playback.track == null) {
                playQueueNow()
            } else if (playing !=
                (state.playback.isPlaying ||
                    state.playback.pendingStart != null) ||
                pendingOptimistic != null ||
                state.localPaused
            ) {
                // El estado ya es el optimista: el doble
                // toque calcula contra él y deshace, no
                // repite la misma intención.
                hostPlayPause(playing)
            }
            return true
        }
        if (playing) {
            when {
                state.localPaused -> resumeLive()
                state.playback.isPlaying -> Unit
                else -> noticeLiveBlocked(
                    if (state.room?.isStation == true) {
                        "La radio está en pausa."
                    } else {
                        "La sala está en pausa: el play lo " +
                            "manda quien controla la sala."
                    }
                )
            }
        } else if (!state.localPaused) {
            pauseLocally()
        }
        return true
    }

    /** Toggle externo: manda el estado de la sala, no el
     *  isPlaying local (cargando no es pausado). */
    fun externalTogglePlayPause(): Boolean {
        val state = _state.value
        if (!state.inRoom) return false
        return externalPlayPause(
            playing = state.localPaused ||
                !(state.playback.isPlaying ||
                    state.playback.pendingStart != null)
        )
    }

    fun externalSkipNext(): Boolean {
        val state = _state.value
        if (!state.inRoom) return false
        if (state.canControl) {
            hostSkipNext()
        } else {
            noticeLiveBlocked(liveBlockedNotice(state))
        }
        return true
    }

    /** [direct] = anterior de verdad, sin la regla de 3 s
     *  (gesto de la isla, seekToPreviousMediaItem). */
    fun externalSkipPrevious(direct: Boolean = false): Boolean {
        val state = _state.value
        if (!state.inRoom) return false
        if (state.canControl) {
            hostSkipPrevious(direct)
        } else {
            noticeLiveBlocked(liveBlockedNotice(state))
        }
        return true
    }

    fun externalSeek(positionMs: Long): Boolean {
        val state = _state.value
        if (!state.inRoom) return false
        if (state.canControl) {
            hostSeek(positionMs)
        } else {
            noticeLiveBlocked(liveBlockedNotice(state))
        }
        return true
    }

    /** Seek relativo externo (seekBack/seekForward, FF/RW
     *  de auriculares): sobre la posición local real. */
    fun externalSeekRelative(deltaMs: Long): Boolean {
        if (!_state.value.inRoom) return false
        return externalSeek(
            (bridge.currentPositionMs() + deltaMs)
                .coerceAtLeast(0L)
        )
    }

    /**
     * Tocar una canción de la cola fuera de la sala (Now
     * Playing, cola de Android Auto): quien manda la pone
     * ahora con change_track por la puerta; el oyente no
     * salta. [videoId] es el id de la sala, suene local u
     * online en este teléfono.
     */
    fun externalPlayTrack(videoId: String?): Boolean {
        val state = _state.value
        if (!state.inRoom) return false
        if (!state.canControl) {
            noticeLiveBlocked(liveBlockedNotice(state))
            return true
        }
        if (videoId != null &&
            videoId == state.playback.track?.id
        ) {
            hostSeek(0L)
            return true
        }
        val target = state.playback.queue
            .firstOrNull { it.id == videoId }
            ?: state.activeStationList
                .firstOrNull { it.id == videoId }
        if (target != null) {
            playTrackNow(target)
        } else {
            setNotice(
                "Esa canción ya no está en la cola de la sala."
            )
        }
        return true
    }

    private fun liveBlockedNotice(
        state: RadioJamState
    ): String = if (state.room?.isStation == true) {
        "Estás en la radio en vivo: el salto se deshace " +
            "solo; la pausa en tu teléfono sí se respeta."
    } else {
        "Estás en directo: el salto lo manda quien " +
            "controla la sala; la pausa en tu teléfono " +
            "sí se respeta."
    }

    /** Aviso de directo con freno: arrastrar el seek de la
     *  notificación o tocar siguiente diez veces no apila
     *  carteles (mismo freno que enforceLive). */
    private fun noticeLiveBlocked(text: String) {
        if (nowMs() - lastLocalNoticeMs <= 10_000L) return
        lastLocalNoticeMs = nowMs()
        setNotice(text)
    }

    /**
     * Reordena/quita de la cola: se manda la cola completa nueva.
     *
     * Optimista: el orden nuevo se pinta al instante (la papelera
     * y las flechas se notan sin esperar el eco), adelantando el
     * queue_updated que el servidor va a mandar. Por la puerta
     * fusionando: solo sale el último estado de la cola, y
     * mientras una edición espera en la puerta, un eco anterior
     * no la pisa ni «resucita» lo quitado (ver queue_updated y
     * applyPlayback). Sin edición en espera, la cola del
     * servidor manda. Solo se toca la cola en pantalla: ni la
     * pista actual, ni su posición, ni la revisión; la precarga
     * de la siguiente sigue saliendo de esta misma cola vía el
     * tick (ensureUpcoming), así que si el servidor rechazara el
     * cambio, el segundo item se vuelve a sustituir con su cola
     * al llegar el eco.
     */
    fun updateQueue(queue: List<JamTrack>) {
        update { state ->
            state.copy(
                playback = if (state.room != null) {
                    state.playback.copy(queue = queue)
                } else {
                    state.playback
                },
                diagnostic = state.diagnostic.copy(
                    lastRoomAction = "queue_update → " +
                        "${queue.size} canciones en la puerta"
                )
            )
        }
        enqueueGate(
            GateAction(
                kind = "queue_update",
                type = "queue_update",
                mergeKey = "queue_update",
                user = true,
                label = "actualizar la cola",
                sessionGen = sessionGeneration.value,
                buildPayload = {
                    buildJsonObject {
                        put("queue", buildJsonArray {
                            queue.forEach {
                                add(trackToJson(it))
                            }
                        })
                    }
                },
                onSent = {
                    recordRoomAction(
                        "queue_update → ${queue.size} " +
                            "canciones enviado"
                    )
                }
            )
        )
    }

    /**
     * Expulsa a una persona de la sala (solo quien manda:
     * anfitrión o co-anfitrión; el servidor lo comprueba).
     * El expulsado sale con aviso y su identidad queda
     * vetada en esta sala, así que ni con el código nuevo
     * reentra mientras la sala viva.
     */
    fun kickUser(userId: String) = hostAction("kick_user", userId)

    /**
     * Refresca el código de acceso: el anterior deja de
     * servir para entrar (online el servidor emite uno
     * nuevo y lo difunde; en local rota el código de 4
     * cifras y quien no esté dentro necesitará el nuevo).
     * Solo quien manda; el servidor lo comprueba.
     */
    fun refreshRoomCode() {
        sendSensitive(
            "refresh_room_code",
            buildJsonObject { },
            "refrescar el código de acceso"
        )
    }

    fun grantCohost(userId: String) = hostAction("grant_host", userId)
    fun transferHost(userId: String) = hostAction("transfer_host", userId)
    fun revokeCohost(userId: String) = hostAction("revoke_host", userId)

    private fun hostAction(type: String, userId: String) {
        val label = when (type) {
            "kick_user" -> "expulsar a esa persona"
            "grant_host" -> "nombrar co-anfitrión"
            "transfer_host" -> "traspasar el anfitrión"
            "revoke_host" -> "quitar el co-anfitrión"
            else -> "esa acción de sala"
        }
        sendSensitive(
            type,
            buildJsonObject { put("target_id", userId) },
            label
        )
    }

    /**
     * Cambia el modo de la sala pintándolo al instante: el botón
     * tocado se marca ya, sin esperar el eco. Si en 3 s no llega
     * room_mode_changed confirmando ese modo, se revierte al
     * último modo confirmado y se avisa; un error del servidor
     * revierte antes y su mensaje es el aviso. Tocar de nuevo
     * mientras se espera reenvía y reinicia el plazo, pero la
     * reversión sigue siendo al modo confirmado original, no al
     * optimista intermedio.
     */
    fun changeRoomMode(mode: String) {
        val target = if (mode == "host_only") {
            "host_only"
        } else {
            "collaborative"
        }
        val room = _state.value.room
        if (room == null ||
            (room.mode == target && pendingModeTarget == null)
        ) {
            // Sin sala o ya en ese modo confirmado: se manda
            // igual que antes, sin optimista ni temporizador
            // (un no-op del servidor no debe acabar en aviso).
            recordRoomAction("change_room_mode → $target enviado")
            sendSensitive(
                "change_room_mode",
                buildJsonObject { put("mode", target) },
                "cambiar el modo de la sala",
                intentKind = "mode"
            )
            return
        }
        if (pendingModeTarget == null) {
            pendingModePrevious = room.mode
        }
        pendingModeTarget = target
        val generation = sessionGeneration.value
        update { state ->
            state.copy(
                room = state.room?.copy(mode = target),
                diagnostic = state.diagnostic.copy(
                    lastRoomAction = "change_room_mode → $target " +
                        "enviado, esperando confirmación"
                )
            )
        }
        pendingModeJob?.cancel()
        pendingModeJob = scope.launch {
            delay(3_000L)
            if (generation != sessionGeneration.value) return@launch
            if (pendingModeTarget != target) return@launch
            val previous = pendingModePrevious
            pendingModeJob = null
            pendingModeTarget = null
            pendingModePrevious = null
            update { state ->
                state.copy(
                    // Solo se revierte si lo pintado sigue siendo
                    // el optimista; si el servidor mandó otro
                    // modo entretanto, el suyo manda.
                    room = if (previous != null &&
                        state.room?.mode == target
                    ) {
                        state.room.copy(mode = previous)
                    } else {
                        state.room
                    },
                    notice = "No se pudo cambiar el modo. " +
                        "Revisa tu conexión.",
                    diagnostic = state.diagnostic.copy(
                        lastRoomAction = "change_room_mode → " +
                            "$target sin confirmación en 3 s, " +
                            "revertido"
                    )
                )
            }
        }
        // El modo no tiene cooldown de servidor ni va por la
        // puerta; solo se anota el intent para que un error
        // suyo revierta el optimista y uno ajeno no.
        sendSensitive(
            "change_room_mode",
            buildJsonObject { put("mode", target) },
            "cambiar el modo de la sala",
            intentKind = "mode"
        )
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
        // La clave queda solo en memoria de ESTA sesión y
        // sale atada a su sala: si cambiaste de sala entre
        // teclear y enviar, no viaja a la nueva. Si la
        // clave es válida, el servidor responde
        // admin_authenticated y ahí se pide la lista; si
        // no, error unauthorized tal cual.
        adminKey = clean
        sendSensitive(
            "admin_auth",
            buildJsonObject { put("admin_key", clean) },
            "entrar como admin"
        )
    }

    fun adminTakeover() {
        sendSensitive(
            "admin_takeover",
            buildJsonObject { },
            "tomar el mando de la emisora"
        )
    }

    fun adminRelease() {
        sendSensitive(
            "admin_release",
            buildJsonObject { },
            "soltar el mando de la emisora"
        )
    }

    /** action: mute / unmute / kick. */
    fun adminModerate(action: String, userId: String) {
        sendSensitive(
            "admin_moderate",
            buildJsonObject {
                put("action", action)
                put("target_id", userId)
            },
            "moderar a esa persona"
        )
    }

    /**
     * Pide una lista de la estación (solo admin): sin id,
     * la que se está editando o la que suena.
     */
    fun requestStationPlaylist(listId: String? = null) {
        val targetId = listId
            ?: _state.value.editingStationListId
        sendSensitive(
            "station_playlist_get",
            buildJsonObject {
                targetId?.let { put("list_id", it) }
            },
            "pedir la lista de la emisora"
        )
    }

    /** Pide las listas guardadas de la estación (admin). */
    fun requestStationLists() {
        sendSensitive(
            "station_lists_get",
            buildJsonObject { },
            "pedir las listas de la emisora"
        )
    }

    /** Abre una lista en edición (no la pone al aire). */
    fun selectStationList(listId: String) {
        update { it.copy(editingStationListId = listId) }
        requestStationPlaylist(listId)
    }

    /**
     * Crea una lista guardada; [copyFromActive] la crea
     * desde la que suena. Al llegar station_lists con
     * created_list_id se abre en edición.
     */
    fun createStationList(
        name: String,
        copyFromActive: Boolean
    ) {
        val copyFrom = if (copyFromActive) {
            _state.value.activeStationListId
        } else {
            null
        }
        sendSensitive(
            "station_list_create",
            buildJsonObject {
                put("name", name.trim())
                copyFrom?.let {
                    put("copy_from_list_id", it)
                }
            },
            "crear la lista de la emisora"
        )
    }

    fun renameStationList(listId: String, name: String) {
        sendSensitive(
            "station_list_rename",
            buildJsonObject {
                put("list_id", listId)
                put("name", name.trim())
            },
            "renombrar la lista"
        )
    }

    fun deleteStationList(listId: String) {
        sendSensitive(
            "station_list_delete",
            buildJsonObject {
                put("list_id", listId)
            },
            "borrar la lista"
        )
    }

    /**
     * Aplica una lista: [now] false = desde la siguiente
     * canción sin cortar la que suena; true = corte del
     * DJ a la primera con cuenta atrás.
     */
    fun activateStationList(listId: String, now: Boolean) {
        recordRoomAction(
            "station_list_activate → " +
                if (now) "ahora" else "desde la siguiente"
        )
        sendSensitive(
            "station_list_activate",
            buildJsonObject {
                put("list_id", listId)
                put(
                    "mode",
                    if (now) "now" else "next_track"
                )
            },
            "aplicar la lista de la emisora"
        )
    }

    /**
     * Añade un track a la lista EN EDICIÓN (solo admin).
     * Sin lista en edición conocida va sin list_id y el
     * servidor lo mete en la activa, como antes.
     */
    fun stationPlaylistAdd(track: JamTrack) {
        val listId = _state.value.editingStationListId
        sendSensitive(
            "station_playlist_add",
            buildJsonObject {
                put("track", trackToJson(track))
                listId?.let { put("list_id", it) }
            },
            "añadir a la lista de la emisora"
        )
    }

    /** Quita un videoId de la lista en edición (admin). */
    fun stationPlaylistRemove(videoId: String) {
        val listId = _state.value.editingStationListId
        sendSensitive(
            "station_playlist_remove",
            buildJsonObject {
                put("video_id", videoId)
                listId?.let { put("list_id", it) }
            },
            "quitar de la lista de la emisora"
        )
    }

    /**
     * Reordena la lista en edición (solo admin) con su
     * revisión base: si otro dispositivo la cambió, el
     * servidor responde list_conflict + la lista fresca.
     */
    fun stationPlaylistReorder(videoIds: List<String>) {
        val state = _state.value
        val listId = state.editingStationListId
        val revision = state.stationListRevision
        sendSensitive(
            "station_playlist_reorder",
            buildJsonObject {
                put("video_ids", buildJsonArray {
                    videoIds.forEach {
                        add(JsonPrimitive(it))
                    }
                })
                listId?.let { put("list_id", it) }
                if (revision > 0L) {
                    put("base_revision", revision)
                }
            },
            "reordenar la lista de la emisora"
        )
    }


    /**
     * Importa de golpe a la lista en edición (solo admin):
     * añadir al final o reemplazar, con la revisión base
     * anti-conflicto de siempre. El servidor valida otra
     * vez y responde con la lista fresca.
     */
    fun stationPlaylistImport(
        tracks: List<JamTrack>,
        replace: Boolean
    ) {
        if (tracks.isEmpty()) return
        val state = _state.value
        val listId = state.editingStationListId
        val revision = state.stationListRevision
        sendSensitive(
            "station_playlist_import",
            buildJsonObject {
                put("tracks", buildJsonArray {
                    tracks.forEach {
                        add(trackToJson(it))
                    }
                })
                put(
                    "mode",
                    if (replace) "replace" else "append"
                )
                listId?.let { put("list_id", it) }
                if (revision > 0L) {
                    put("base_revision", revision)
                }
            },
            "importar la lista de la emisora"
        )
    }

    // ----------------------------------------------------------
    // Mensajes del servidor
    // ----------------------------------------------------------

    /**
     * A qué intent atribuir un cooldown/error del servidor:
     * "gate" (reproducción/cola), "chat", "mode" u "other".
     * Si el payload nombra la acción, manda eso; si no, el
     * último intent enviado hace poco. Sin atribución no se
     * bloquea el chat ni se revierte el modo por un freno
     * ajeno, que era el defecto: todo cooldown hacía ambas.
     */
    private fun intentAttribution(payload: JsonObject): String {
        val named = listOf(
            payload.str("action"),
            payload.str("for_action"),
            payload.str("scope"),
            payload.str("kind"),
            payload.str("code")
        ).firstNotNullOfOrNull { it?.lowercase() }
        if (named != null) {
            when {
                "chat" in named -> return "chat"
                "mode" in named -> return "mode"
                named in setOf(
                    "play", "pause", "seek", "skip_next",
                    "change_track", "queue_add", "queue_update",
                    "playback_action", "playback", "queue"
                ) -> return "gate"
            }
        }
        return if (nowMs() - lastIntentAtMs <= 15_000L &&
            lastIntentKind.isNotBlank()
        ) {
            lastIntentKind
        } else {
            "other"
        }
    }

    private fun handleMessage(text: String, generation: Long) {
        // Mensaje de una sesión anterior (ya salió o reentró):
        // no resucita la sala ni toca el reproductor.
        if (generation != sessionGeneration.value ||
            !wantConnected.value
        ) {
            return
        }
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull()
            as? JsonObject ?: return
        val type = root.str("type") ?: return
        val payload = (root["payload"] as? JsonObject) ?: root
        when (type) {
            "local_challenge" -> {
                // Desafío del anfitrión local: verificar la
                // huella ANTES de enviar nombre, PIN o
                // identidad. Si la invitación/anuncio traía
                // huella y no coincide, no sale nada: era
                // otra sala (posible falsa con el mismo
                // nombre) y se sale con aviso claro.
                if (endpointOverride == null ||
                    localHostTransport != null ||
                    !localAwaitingChallenge
                ) {
                    return
                }
                val nonce = payload.str("nonce")
                    ?.trim()?.takeIf { it.length in 16..128 }
                val fingerprint =
                    normalizeLocalJamFingerprint(
                        payload.str("host_fingerprint")
                    )
                val expected = expectedLocalFingerprint
                if (nonce == null || fingerprint == null ||
                    (expected != null &&
                        expected != fingerprint)
                ) {
                    localAwaitingChallenge = false
                    exitLocalRoom(
                        "Esa sala no es la del anfitrión " +
                            "que elegiste (la huella no " +
                            "coincide), así que no se envió " +
                            "tu nombre ni el código. Toca " +
                            "la sala de «Cerca de ti» cuya " +
                            "huella enseñe su pantalla, o " +
                            "escanea su QR."
                    )
                    return
                }
                localChallengeNonce = nonce
                localChallengeFingerprint = fingerprint
                expectedLocalFingerprint = fingerprint
                localAwaitingChallenge = false
                update {
                    it.copy(
                        localHostFingerprint =
                            shortLocalJamFingerprint(
                                fingerprint
                            )
                    )
                }
                scope.launch {
                    if (generation ==
                        sessionGeneration.value &&
                        wantConnected.value
                    ) {
                        sendIntent()
                    }
                }
            }
            "room_created" -> {
                // Guardar el código recibido: la intención pasa
                // de crear a unirse, para que cualquier
                // reconexión reentre a ESTA sala. Antes cada
                // reconexión creaba una sala nueva vacía con
                // código nuevo y la cola «desaparecía».
                val code = payload.obj("room")?.str("code")
                    ?: payload.str("code")
                if (!code.isNullOrBlank()) {
                    intent = Intent.Join(code.trim().uppercase())
                }
                applySyncState(payload)
                if (code.isNullOrBlank()) {
                    _state.value.room?.code
                        ?.takeIf { it.isNotBlank() }
                        ?.let { intent = Intent.Join(it.uppercase()) }
                }
            }
            "sync_state" -> applySyncState(payload)
            "sync_anchor" -> storeAnchor(payload)
            "sync_playback" -> {
                // Acción nueva de la sala (seek/pausa/cambio):
                // el ancla anterior ya no describe esta
                // reproducción; la siguiente llega en ~4 s.
                clearAnchor()
                val playbackObj = (payload["playback"] as? JsonObject) ?: payload
                // Eco propio: actor_id soy yo; applyPlayback ya no
                // toca nada si lo local coincide con lo esperado.
                applyPlayback(
                    parsePlayback(playbackObj),
                    force = false,
                    actorId = payload.str("actor_id")
                        ?: playbackObj.str("actor_id")
                )
                payload.obj("room")?.let { roomObj ->
                    update { it.copy(room = parseRoom(roomObj, it.room)) }
                    // Un sync que ya trae el modo optimista también
                    // lo confirma: no revertir tras reconectar. Solo
                    // si el modo viene en el payload: parseRoom
                    // hereda el anterior (el optimista) si falta, y
                    // eso no confirma nada.
                    roomObj.str("mode")?.let { confirmPendingMode(it) }
                }
                // La sala actualizada puede dar el control
                // (p. ej. estación con admin ya autenticado).
                clearLocalPauseIfCanControl()
            }
            "start_progress" -> applyStartProgress(payload)
            "queue_updated" -> {
                val queue = payload.trackList("queue")
                    ?: payload.trackList("tracks")
                    ?: emptyList()
                val revision = payload.long("revision")
                if (revision != null && revision < lastRevision) return
                if (revision != null) lastRevision = revision
                // La cola manda en el servidor y en pantalla; al
                // reproductor solo entra la SIGUIENTE como segundo
                // item precargado. Si la cola cambió, se actualiza
                // ese segundo item sin tocar la actual. Pero si
                // hay una edición optimista esperando en la
                // puerta, este eco es anterior a ella: pisarla
                // «resucitaba» lo quitado hasta que salía la
                // edición. Se conserva la optimista; el eco de
                // la edición, ya sin nada en la puerta, manda.
                if (hasPendingGate("queue_update")) {
                    recordRoomAction(
                        "queue_updated → eco anterior ignorado, " +
                            "hay edición de cola en la puerta"
                    )
                } else {
                    update {
                        it.copy(
                            playback = it.playback.copy(
                                queue = queue
                            ),
                            diagnostic = it.diagnostic.copy(
                                lastRoomAction =
                                    "queue_updated → " +
                                    "${queue.size} canciones " +
                                    "del servidor"
                            )
                        )
                    }
                }
                // La cola se actualiza en pantalla también en
                // pausa local, pero no se precarga nada en el
                // reproductor mientras dure.
                if (!_state.value.localPaused) {
                    ensureUpcoming(_state.value.playback)
                }
            }
            "user_joined" -> {
                val participant = parseParticipant(
                    payload.obj("user") ?: payload.obj("participant") ?: payload
                ) ?: return
                update { state ->
                    if (state.participants.any { it.id == participant.id }) {
                        state.copy(
                            participants = state.participants.map {
                                if (it.id == participant.id) {
                                    it.copy(
                                        name = participant.name,
                                        avatar = participant.avatar
                                            ?: it.avatar
                                    )
                                } else {
                                    it
                                }
                            }
                        )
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
                        participants = state.participants.filter { it.id != userId },
                        typingUsers = state.typingUsers
                            .filter { it.id != userId }
                    )
                }
                // Se fue alguien de la sala local: las URLs
                // de mi música que ya vio dejan de servir.
                if (userId != _state.value.selfId) {
                    rotateLocalAudioAndReissue()
                }
            }
            "chat_message" -> {
                val message = parseChat(
                    payload.obj("message") ?: payload
                ) ?: return
                if (message.clientMsgId != null &&
                    message.clientMsgId == chatInFlightId
                ) {
                    chatInFlightId = null
                    chatRetryJob?.cancel()
                    chatRetryJob = null
                }
                update { state ->
                    state.copy(
                        chat = mergeChat(
                            state.chat, listOf(message)
                        ),
                        typingUsers = state.typingUsers
                            .filter {
                                it.id != message.userId
                            }
                    )
                }
                flushChatOutbox()
            }
            "chat_typing" -> {
                val userId = payload.str("user_id")
                    ?: payload.str("id") ?: return
                if (userId == _state.value.selfId) return
                val typing = payload.bool("typing") ?: true
                update { state ->
                    val others = state.typingUsers
                        .filter {
                            it.id != userId &&
                                it.expiresAtMs > nowMs()
                        }
                    state.copy(
                        typingUsers = if (typing) {
                            val serverExpires =
                                payload.long("expires_at_ms")
                                    ?: 0L
                            val localExpires =
                                if (serverExpires > 0L) {
                                    nowMs() +
                                        (serverExpires -
                                            serverNowMs())
                                } else {
                                    nowMs() + 4_000L
                                }
                            others + JamTypingUser(
                                id = userId,
                                name = payload
                                    .str("user_name")
                                    ?: payload.str("name")
                                    ?: "Invitado",
                                expiresAtMs = localExpires
                            )
                        } else {
                            others
                        }
                    )
                }
            }
            "chat_history" -> {
                val messages = (payload["messages"]
                    as? JsonArray)?.mapNotNull { element ->
                    (element as? JsonObject)?.let { obj ->
                        parseChat(obj)
                    }
                } ?: emptyList()
                chatHistoryJob?.cancel()
                chatHistoryJob = null
                update { state ->
                    state.copy(
                        chat = mergeChat(state.chat, messages),
                        chatHasMore = payload
                            .bool("has_more") ?: false,
                        chatLoadingOlder = false
                    )
                }
            }
            "chat_message_deleted" -> {
                // Borrado duro: desaparece del chat de
                // todos, sin «mensaje eliminado», y las
                // citas a él dejan de mostrarse.
                val messageId = payload.str("message_id")
                    ?: payload.str("id") ?: return
                update { state ->
                    state.copy(
                        chat = state.chat
                            .filter { it.id != messageId }
                            .map { message ->
                                if (message.replyTo ==
                                    messageId
                                ) {
                                    message.copy(
                                        replyTo = null
                                    )
                                } else {
                                    message
                                }
                            }
                    )
                }
            }
            "chat_cleared" -> {
                update { state ->
                    state.copy(
                        chat = emptyList(),
                        chatHasMore = false,
                        chatLoadingOlder = false
                    )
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
                        next = next.copy(
                            participants = mergeParticipantAvatars(
                                next.participants, participants
                            )
                        )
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
                // Te hicieron anfitrión/co-anfitrión pausando
                // en local: se limpia y vuelves al directo.
                clearLocalPauseIfCanControl()
                maybeFirePendingJamStart()
            }
            "room_mode_changed" -> {
                val mode = payload.str("mode") ?: return
                // Confirmación del optimista (si era el nuestro):
                // fuera temporizador de reversión.
                confirmPendingMode(mode)
                update { state ->
                    state.copy(
                        room = state.room?.copy(mode = mode),
                        diagnostic = state.diagnostic.copy(
                            lastRoomAction = "room_mode_changed → " +
                                "$mode confirmado por el servidor"
                        )
                    )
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
                // Admin toma el control pausando en local.
                clearLocalPauseIfCanControl()
            }
            "station_playlist_import_result" -> {
                val added = payload.long("added") ?: 0L
                val skipped = payload.long("skipped") ?: 0L
                setNotice(
                    if (skipped > 0L) {
                        "Lista importada: $added canciones " +
                            "dentro, $skipped saltadas."
                    } else {
                        "Lista importada: $added canciones."
                    }
                )
            }
            "station_playlist" -> {
                // Solo llega a conexiones admin: recibirla
                // confirma que el admin_auth fue válido.
                // Trae list_id/revision: solo pinta el
                // editor si es la lista en edición (o aún
                // no hay ninguna abierta); si es la activa,
                // actualiza también la que suena.
                val list = payload.trackList("tracks")
                    ?: payload.trackList("playlist")
                    ?: payload.trackList("list")
                    ?: payload.trackList("queue")
                    ?: emptyList()
                val listId = payload.str("list_id")
                val isActive = payload.bool("active") ?: false
                update { state ->
                    val editingId =
                        state.editingStationListId
                    val forEditor = listId == null ||
                        editingId == null ||
                        listId == editingId
                    state.copy(
                        stationList = if (forEditor) {
                            list
                        } else {
                            state.stationList
                        },
                        stationListRevision = if (forEditor) {
                            payload.long("revision")
                                ?: state.stationListRevision
                        } else {
                            state.stationListRevision
                        },
                        editingStationListId =
                            editingId ?: listId,
                        activeStationList = if (
                            isActive || listId == null
                        ) {
                            list
                        } else {
                            state.activeStationList
                        },
                        activeStationListId = if (isActive) {
                            listId
                        } else {
                            state.activeStationListId
                        },
                        adminAuthed = true
                    )
                }
                clearLocalPauseIfCanControl()
            }
            "station_lists" -> {
                val lists = (payload["lists"] as? JsonArray)
                    ?.mapNotNull { element ->
                        val obj = element as? JsonObject
                            ?: return@mapNotNull null
                        val id = obj.str("id")
                            ?: return@mapNotNull null
                        JamStationList(
                            id = id,
                            name = obj.str("name") ?: "",
                            trackCount = (obj
                                .long("track_count") ?: 0L)
                                .toInt(),
                            active = obj.bool("active")
                                ?: false,
                            revision = obj.long("revision")
                                ?: 1L,
                            updatedAtMs = obj
                                .long("updated_at") ?: 0L
                        )
                    } ?: emptyList()
                val activeId = payload
                    .str("active_list_id")
                    ?: lists.firstOrNull { it.active }?.id
                val createdId = payload
                    .str("created_list_id")
                var openListId: String? = null
                update { state ->
                    val editingId = when {
                        createdId != null -> createdId
                        state.editingStationListId != null &&
                            lists.any {
                                it.id ==
                                    state.editingStationListId
                            } -> state.editingStationListId
                        else -> activeId
                    }
                    if (editingId != null &&
                        editingId !=
                        state.editingStationListId
                    ) {
                        openListId = editingId
                    }
                    state.copy(
                        stationLists = lists,
                        activeStationListId = activeId,
                        editingStationListId = editingId,
                        adminAuthed = true
                    )
                }
                openListId?.let { requestStationPlaylist(it) }
            }
            "admin_authenticated" -> {
                update { it.copy(adminAuthed = true, notice = null) }
                clearLocalPauseIfCanControl()
                requestStationLists()
                requestStationPlaylist()
            }
            "moderation" -> {
                val action = payload.str("action") ?: ""
                val targetId = payload.str("target_id")
                    ?: payload.str("user_id")
                if (targetId != null && targetId == _state.value.selfId &&
                    action == "kick"
                ) {
                    exitRoomTerminal(
                        "Te expulsaron de la sala."
                    )
                    return
                }
                if (targetId != null) {
                    update { state ->
                        state.copy(
                            typingUsers = if (
                                action == "mute" ||
                                action == "kick"
                            ) {
                                state.typingUsers.filter {
                                    it.id != targetId
                                }
                            } else {
                                state.typingUsers
                            },
                            participants = if (
                                action == "kick"
                            ) {
                                state.participants.filter {
                                    it.id != targetId
                                }
                            } else {
                                state.participants.map {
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
                            }
                        )
                    }
                }
                if (action == "kick" &&
                    targetId != null &&
                    targetId != _state.value.selfId
                ) {
                    rotateLocalAudioAndReissue()
                }
            }
            "room_code_changed" -> {
                // Código de acceso refrescado por quien manda:
                // el nuevo se pinta en la cabecera, se comparte
                // como el de siempre y la reconexión entra por
                // él; el anterior ya no sirve para entrar. En
                // local el código de 4 cifras viaja solo a la
                // pantalla del anfitrión (invitación/QR), aquí
                // solo llega el aviso.
                val newCode = payload.str("code")
                    ?.trim()?.uppercase()
                    ?.takeIf { it.isNotBlank() }
                if (newCode != null &&
                    endpointOverride == null
                ) {
                    intent = Intent.Join(newCode)
                    update { state ->
                        state.copy(
                            room = state.room?.copy(
                                code = newCode
                            ),
                            notice = "Código nuevo: " +
                                "$newCode. El anterior " +
                                "ya no sirve para entrar."
                        )
                    }
                } else {
                    setNotice(
                        payload.str("message")
                            ?: "Código de acceso " +
                                "refrescado: el anterior " +
                                "ya no sirve para entrar."
                    )
                }
                recordRoomAction(
                    "código de acceso refrescado"
                )
                // Acceso refrescado: también rotan los
                // tokens de audio local ya servidos.
                rotateLocalAudioAndReissue()
            }
            "room_closed" -> {
                // Jam local: el anfitrión cerró la sala (o su
                // app murió y su servidor avisó al cerrar).
                // Salida limpia con aviso, sin reconectar.
                if (endpointOverride != null) {
                    localTerminalNotice =
                        payload.str("message")
                            ?: "El anfitrión cerró la sala."
                    exitLocalRoom(localTerminalNotice!!)
                }
            }
            "room_left" -> {
                // Confirmación del servidor al salir.
                if (!wantConnected.value) {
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
                val message = payload.str("message")
                    ?: "Espera un momento antes de seguir."
                // Atribuir el freno a lo que lo provocó: una
                // acción de la puerta se reintenta sin cartel
                // y sin tocar chat ni modo; el chat solo se
                // bloquea por su propio cooldown; el modo solo
                // se revierte si lo frenado fue el modo.
                when (intentAttribution(payload)) {
                    "gate" -> {
                        if (!retryGateAfterCooldown(retryMs)) {
                            recordRoomAction(
                                "cooldown del servidor: $message"
                            )
                        }
                    }
                    "chat" -> {
                        // Con bandeja de salida el freno se
                        // absorbe reintentando, sin cartel:
                        // el mensaje pendiente ya se ve en
                        // el chat como «Enviando…».
                        val hasPending = _state.value.chat
                            .any { it.pending }
                        if (hasPending) {
                            chatInFlightId = null
                            scheduleChatFlush(retryMs + 150L)
                        }
                        update {
                            it.copy(
                                chatCooldownUntilMs =
                                    nowMs() + retryMs,
                                notice = if (hasPending) {
                                    it.notice
                                } else {
                                    message
                                },
                                diagnostic = it.diagnostic.copy(
                                    lastRoomAction =
                                        "cooldown de chat: $message"
                                )
                            )
                        }
                    }
                    "mode" -> {
                        val pendingTarget = pendingModeTarget
                        revertPendingMode()
                        update {
                            it.copy(
                                notice = message,
                                diagnostic = it.diagnostic.copy(
                                    lastRoomAction =
                                        "change_room_mode → " +
                                        "$pendingTarget frenado: " +
                                        message
                                )
                            )
                        }
                    }
                    else -> recordRoomAction(
                        "cooldown del servidor: $message"
                    )
                }
            }
            "pong" -> {
                val serverTime = payload.long("server_time_ms")
                val clientTime = payload.long("client_time_ms")
                if (serverTime != null && clientTime != null &&
                    localHostTransport == null
                ) {
                    val now = nowMs()
                    val rtt = (now - clientTime).coerceAtLeast(0L)
                    val offset = serverTime + rtt / 2 - now
                    // Se queda la muestra de menor RTT de la
                    // ventana; una muestra vieja caduca y la
                    // siguiente manda, para seguir cambios de
                    // red. El offset mapea el reloj monotónico
                    // local a la línea del host/servidor, así
                    // que su magnitud no dice nada de la hora
                    // puesta: se valida por RTT, no por tamaño
                    // (la vieja guarda de 120 s dejaba sin
                    // sincronía a un reloj de pared corrido).
                    val windowMs = if (endpointOverride != null) {
                        30_000L
                    } else {
                        60_000L
                    }
                    if (rtt <= 10_000L &&
                        (now - bestClockSampleAtMs > windowMs ||
                            rtt <= bestClockRttMs)
                    ) {
                        bestClockRttMs = rtt
                        bestClockOffsetMs = offset
                        bestClockSampleAtMs = now
                        serverOffsetMs = offset
                    }
                } else if (serverTime != null &&
                    localHostTransport == null &&
                    !hasFreshClockSample()
                ) {
                    // Estimado de una vía (sesgado por la
                    // latencia de ida) solo hasta la primera
                    // muestra ping/pong.
                    serverOffsetMs = serverTime - nowMs()
                }
            }
            "identity_notice" -> {
                // Identidad efímera asignada por el servidor
                // (auditoría 1.6.0): se adopta el self.id si
                // viene y se avisa claro, sin salir de la sala
                // ni tocar la reproducción.
                val assignedId = payload.obj("self")?.str("id")
                    ?: payload.str("self_id")
                    ?: payload.str("id")
                val message = payload.str("message")
                    ?.trim()?.takeIf { it.isNotBlank() }
                    ?: ("Tu identidad en esta sala la asignó " +
                        "el servidor por seguridad. Sigues " +
                        "dentro y la música no se corta.")
                update { state ->
                    state.copy(
                        selfId = assignedId ?: state.selfId,
                        notice = message
                    )
                }
            }
            "error" -> {
                val code = payload.str("code") ?: ""
                // Anfitrión local viejo sin desafío: responde
                // unknown_type al local_hello. Se entra como
                // antes (join con PIN) para no romper salas
                // de versiones anteriores; la identidad ya
                // es efímera y el token viaja igual.
                if (endpointOverride != null &&
                    localHostTransport == null &&
                    localAwaitingChallenge &&
                    code == "unknown_type"
                ) {
                    localAwaitingChallenge = false
                    localLegacyJoin = true
                    scope.launch {
                        if (generation ==
                            sessionGeneration.value &&
                            wantConnected.value
                        ) {
                            sendIntent()
                        }
                    }
                    return
                }
                // El error del servidor se muestra tal cual:
                // duplicate_track, playlist_full,
                // playlist_empty_not_allowed, forbidden_radio,
                // admin_takeover_required, unauthorized…
                val message = payload.str("message")
                    ?: "El servidor devolvió un error."
                // Jam local, código que no existe en ese
                // anfitrión: terminal con salida, no un bucle
                // de reconexión contra la misma IP.
                if (endpointOverride != null &&
                    (code == "room_not_found" ||
                        code == "room_mismatch" ||
                        code == "room_closed")
                ) {
                    exitLocalRoom(
                        "Esa sala local no existe en ese " +
                            "anfitrión. Revisa el código de " +
                            "su pantalla o escanea su QR."
                    )
                    return
                }
                // Expulsado: salida terminal con aviso, sin
                // bucle de reconexión contra la misma sala.
                if (code == "kicked") {
                    exitRoomTerminal(
                        "Te expulsaron de la sala."
                    )
                    return
                }
                // Código online que no existe o que ya no
                // sirve tras un refresco: terminal con el
                // mensaje del servidor, no reconectar en
                // bucle con un código muerto.
                if (endpointOverride == null &&
                    code == "room_not_found"
                ) {
                    exitRoomTerminal(message)
                    return
                }
                // Confirmación local rechazada: terminal con
                // el mensaje del anfitrión, sin reintentar en
                // bucle contra su servidor (quemaría intentos).
                if (endpointOverride != null &&
                    (code == "local_pin_invalid" ||
                        code == "local_pin_locked")
                ) {
                    exitLocalRoom(message)
                    return
                }
                val retryMs = payload.long("retry_after_ms")
                val attribution = intentAttribution(payload)
                // Con retry_after y acción de la puerta: es un
                // cooldown disfrazado de error; se reintenta
                // sin cartel, sin bloquear el chat y sin
                // revertir el modo.
                if (code != "unauthorized" &&
                    retryMs != null && retryMs > 0L &&
                    attribution == "gate" &&
                    retryGateAfterCooldown(retryMs)
                ) {
                    return
                }
                // El modo optimista solo se revierte si lo que
                // falló fue el cambio de modo; un error de cola
                // o de chat no lo toca (su temporizador de 3 s
                // sigue siendo la red si no llega confirmación).
                val pendingTarget = pendingModeTarget
                val modeFailed = attribution == "mode" &&
                    code != "unauthorized"
                if (modeFailed) revertPendingMode()
                recordRoomAction(
                    if (modeFailed && pendingTarget != null) {
                        "change_room_mode → $pendingTarget " +
                            "error del servidor: $message"
                    } else {
                        "error del servidor: $message"
                    }
                )
                updateDiagnostic(lastError = message)
                // Error creando la sala de un «Empezar Jam»:
                // pendientes fuera con aviso propio, que el
                // when de abajo no pisa.
                val jamStartFailed =
                    code != "unauthorized" &&
                        attribution != "chat" &&
                        attribution != "mode" &&
                        failPendingJamStart(message)
                // Error de la puerta sin reintento: el
                // optimismo de ese toque se revierte al
                // último servidor; el aviso de abajo dice
                // el error tal cual.
                if (code != "unauthorized" &&
                    attribution == "gate" &&
                    pendingOptimistic != null
                ) {
                    val pending = pendingOptimistic
                    clearOptimistic()
                    if (pending != null &&
                        pending.sessionGen ==
                        sessionGeneration.value
                    ) {
                        lastServerPlayback?.let { server ->
                            applyPlayback(server, force = true)
                        }
                    }
                }
                if (attribution == "chat" &&
                    (code == "muted" || code == "empty_chat")
                ) {
                    dropPendingChat()
                }
                when {
                    code == "unauthorized" -> {
                        adminKey = null
                        update {
                            it.copy(
                                adminAuthed = false,
                                notice = message
                            )
                        }
                    }
                    retryMs != null && retryMs > 0L &&
                        attribution == "chat" -> update {
                        it.copy(
                            chatCooldownUntilMs =
                                nowMs() + retryMs,
                            notice = message
                        )
                    }
                    // Si el error era crear la sala del Jam,
                    // el aviso ya dice que no se creó y que
                    // las canciones no entraron: no pisarlo.
                    else -> if (!jamStartFailed) {
                        setNotice(message)
                    }
                }
            }
        }
    }

    private fun roleOf(state: RadioJamState): String {
        val self = state.participants.firstOrNull { it.id == state.selfId }
        return self?.role ?: state.selfRole
    }

    private fun applySyncState(payload: JsonObject) {
        lastSyncStateAtMs.value = nowMs()
        if (endpointOverride != null) {
            localEverSynced = true
            localFirstFailureAtMs = 0L
        }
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
            // Con muestra ping/pong local fresca manda ella:
            // restar aquí dejaría al invitado por detrás la
            // latencia de ida del sync.
            if (!hasFreshClockSample() &&
                localHostTransport == null
            ) {
                serverOffsetMs = serverTime - nowMs()
            }
        }
        val stationList = payload.trackList("station_list")
            ?: payload.trackList("station_tracks")
            ?: payload.trackList("list")
        val isAdmin = payload.bool("is_admin")
            ?: selfObj?.bool("is_admin")
        val resolvedParticipants = mergeParticipantAvatars(
            _state.value.participants, participants
        ).map { person ->
            person.copy(
                avatar = person.avatar ?: if (
                    person.id == selfId
                ) {
                    profileAvatar
                } else {
                    null
                },
                role = when (person.id) {
                    roomObj?.str("host_id") -> "host"
                    roomObj?.str("cohost_id") -> "cohost"
                    roomObj?.str("admin_id") -> "admin"
                    else -> person.role
                }
            )
        }
        // Chat: fusión por id/client_msg_id dentro de la
        // misma sala (reconexión no pierde lo paginado ni
        // la bandeja); sala distinta, lista nueva.
        val incomingChat = chat?.mapNotNull {
            (it as? JsonObject)?.let { obj -> parseChat(obj) }
        }
        val sameChatRoom = room?.code != null &&
            room.code == chatRoomCode
        if (room?.code != null) chatRoomCode = room.code
        val mergedChat = when {
            incomingChat == null -> _state.value.chat
            sameChatRoom -> mergeChat(
                _state.value.chat, incomingChat
            )
            else -> mergeChat(emptyList(), incomingChat)
        }
        val typingUsers = parseTypingUsers(
            payload["typing"] as? JsonArray, selfId
        ) ?: _state.value.typingUsers.filter {
            it.expiresAtMs > nowMs()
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
                chat = mergedChat,
                typingUsers = typingUsers,
                chatHasMore = payload.bool("chat_has_more")
                    ?: if (incomingChat == null) {
                        state.chatHasMore
                    } else {
                        false
                    },
                chatLoadingOlder = false,
                isLocal = endpointOverride != null,
                localInviteText = localInviteText,
                notice = null
            )
        }
        // Sync tras reconectar que ya trae el modo optimista:
        // confirmado, fuera temporizador. Solo si el modo viene
        // en el payload (parseRoom hereda el optimista si falta).
        roomObj?.str("mode")?.let { confirmPendingMode(it) }
        val playbackObj = payload.obj("playback")
        // El sync puede dar el control (reconexión como
        // anfitrión/admin): la pausa local se limpia. Si viene
        // playback, applyPlayback ya reincorpora al directo;
        // si no, se reincorpora aquí. Si sigues oyente, la
        // pausa local sobrevive a la reconexión.
        clearLocalPauseIfCanControl(resume = playbackObj == null)
        if (playbackObj != null) {
            var playback = parsePlayback(playbackObj)
            // La cola puede venir fuera del playback.
            if (playback.queue.isEmpty()) {
                payload.trackList("queue")?.let { queue ->
                    playback = playback.copy(queue = queue)
                }
            }
            applyPlayback(playback, force = true)
            playbackObj.obj("sync_anchor")?.let {
                storeAnchor(it)
            }
        }
        // Sala + anfitrión confirmados por este sync: si un
        // «Empezar Jam» esperaba, sus pistas salen ahora.
        maybeFirePendingJamStart()
        // Bandeja de chat: lo pendiente de antes de la
        // reconexión sale ahora (idempotente en servidor).
        chatInFlightId = null
        flushChatOutbox()
        // Espera de arranque tras reconectar: progreso del
        // sync y track_ready reenviado aunque ya saliera
        // antes de la caída.
        payload.obj("start_progress")?.let {
            applyStartProgress(it)
        }
        if (_state.value.playback.pendingStart != null) {
            readySentStartId = null
            watchPendingStart(
                _state.value.playback.pendingStart
            )
        }
    }

    /**
     * Normaliza la posición al recibir el evento, una sola vez.
     *
     * El servidor manda position_ms calculado en
     * server_time_ms y, si hay mini-cuenta atrás,
     * starts_at_ms es el instante en que la posición
     * empieza a avanzar: antes de él no avanza nada.
     * La posición actual es por tanto
     * position_ms + max(0, serverNow - max(server_time,
     * starts_at)). La rama anterior solo entraba en
     * cuenta atrás si starts_at estaba a más de 250 ms
     * en el futuro; procesar la suelta en esos últimos
     * 250 ms o ya pasado starts_at caía a la rama
     * genérica y sumaba serverNow - server_time, con lo
     * que la esperada nacía adelantada en toda la
     * mini-cuenta (500 ms local, ~800 ms online): el
     * segundo clavado entre teléfonos, fuera quien fuera
     * el anfitrión (él recibe en proceso y caía bien).
     * - Cuenta atrás aún futura: posición intacta y ancla
     *   local en starts_at.
     * - server_time cerca de ahora (≤15 s): avanzar desde
     *   max(server_time, starts_at).
     * - Ancla vieja o resultado más allá de la duración:
     *   confiar en position_ms como posición actual.
     * El resultado queda anclado al reloj monotónico local
     * de recepción y expectedPositionMs avanza desde ahí.
     * La rama usada queda en el diagnóstico.
     */
    private fun normalizePlayback(playback: JamPlayback): JamPlayback {
        val now = nowMs()
        val duration = playback.track?.durationMs ?: 0L
        fun clamp(pos: Long): Long =
            if (duration > 0L) pos.coerceIn(0L, duration)
            else pos.coerceAtLeast(0L)
        if (!playback.isPlaying) {
            lastNormalizeBranch = "pausa"
            return playback.copy(
                positionMs = clamp(playback.positionMs),
                anchorLocalMs = now
            )
        }
        val serverNow = serverNowMs()
        if (playback.startsAtMs > serverNow) {
            // Cuenta atrás: nace en starts_at_ms, sin
            // umbral: procesarla tarde ya no sesga.
            lastNormalizeBranch = "cuenta atrás"
            return playback.copy(
                positionMs = clamp(playback.positionMs),
                anchorLocalMs = now + (playback.startsAtMs - serverNow)
            )
        }
        val anchorServerMs = playback.serverTimeMs
        // La posición solo avanza desde que la mini-cuenta
        // soltó: si el payload se generó antes de
        // starts_at, el tramo de cuenta atrás no cuenta.
        val advanceFromMs = maxOf(
            anchorServerMs, playback.startsAtMs
        )
        val elapsedMs = if (anchorServerMs > 0L) {
            serverNow - advanceFromMs
        } else {
            0L
        }
        val currentMs = when {
            anchorServerMs <= 0L -> {
                lastNormalizeBranch = "sin sello servidor"
                playback.positionMs
            }
            elapsedMs in 0L..15_000L -> {
                val candidate = playback.positionMs + elapsedMs
                // Si sumar se pasa de la duración, era doble
                // conteo: position_ms ya era la actual.
                if (duration > 0L && candidate > duration &&
                    playback.positionMs <= duration
                ) {
                    lastNormalizeBranch = "doble conteo evitado"
                    playback.positionMs
                } else {
                    lastNormalizeBranch =
                        if (playback.startsAtMs > anchorServerMs) {
                            "suelta tardía"
                        } else {
                            "avance desde sello"
                        }
                    candidate
                }
            }
            // Ancla vieja (o futura por desfase): position_ms
            // ya viene avanzado del servidor, es la actual.
            else -> {
                lastNormalizeBranch = "ancla vieja"
                playback.positionMs
            }
        }
        return playback.copy(
            positionMs = clamp(currentMs),
            anchorLocalMs = now
        )
    }

    /** Progreso de la espera: chips spinner/check. */
    private fun applyStartProgress(payload: JsonObject) {
        val startId = payload.str("start_id") ?: return
        val pending = _state.value.playback.pendingStart
        if (pending != null &&
            pending.startId.isNotEmpty() &&
            pending.startId != startId
        ) {
            return
        }
        val readyIds = (payload["ready_ids"] as? JsonArray)
            ?.mapNotNull {
                (it as? JsonPrimitive)?.contentOrNull
            }?.toSet() ?: emptySet()
        val expected = (payload.long("expected_count")
            ?: 0L).toInt()
        update { state ->
            state.copy(
                startReadyIds = readyIds,
                startExpectedCount = expected,
                participants = state.participants.map {
                    it.copy(startReady = it.id in readyIds)
                }
            )
        }
    }

    /**
     * Vigila la preparación de la pista en espera y manda
     * track_ready una vez por start_id: listo con buffer
     * suficiente, exento en pausa local o PC sin audio,
     * o fallido (cuenta como resuelto; si mandas tú, se
     * pide la siguiente como con cualquier fallo).
     */
    private fun watchPendingStart(
        pending: JamPendingStart?
    ) {
        if (pending == null || pending.startId.isEmpty()) {
            if (pending == null) {
                readyJob?.cancel()
                readyJob = null
                readyWatchStartId = null
            }
            return
        }
        if (readyWatchStartId == pending.startId &&
            readyJob?.isActive == true
        ) {
            return
        }
        readyJob?.cancel()
        readyWatchStartId = pending.startId
        val sessionGen = sessionGeneration.value
        readyJob = scope.launch {
            while (sessionGen == sessionGeneration.value &&
                wantConnected.value &&
                _state.value.playback.pendingStart
                    ?.startId == pending.startId
            ) {
                val state = _state.value
                val track = state.playback.track
                when {
                    readySentStartId == pending.startId ->
                        return@launch
                    state.localPaused ||
                        !bridge.canPlayOnline -> {
                        sendTrackReady(
                            pending, ready = true,
                            exempt = true
                        )
                        return@launch
                    }
                    bridge.failedVideoId() ==
                        pending.videoId -> {
                        sendTrackReady(
                            pending, ready = false,
                            error = bridge
                                .lastPlaybackError()
                                ?: "no se pudo reproducir"
                        )
                        if (track != null &&
                            track.id == pending.videoId
                        ) {
                            handleTrackFailure(
                                track, state.playback,
                                bridge.lastPlaybackError()
                            )
                        }
                        return@launch
                    }
                    track != null &&
                        isReadyForPendingStart(pending, track) -> {
                        sendTrackReady(
                            pending, ready = true,
                            exempt = false
                        )
                        return@launch
                    }
                    else -> delay(250L)
                }
            }
        }
    }

    /**
     * Listo para el arranque en espera. En internet, el
     * criterio de siempre (buffer de hasta 5 s). En Jam
     * local la fuente es archivo o LAN: basta la pista
     * montada sin bufferizar y ~1,5 s cargados, para que
     * la espera no se alargue sin ganar sincronía.
     */
    private fun isReadyForPendingStart(
        pending: JamPendingStart,
        track: JamTrack
    ): Boolean {
        if (endpointOverride == null) {
            return bridge.isReadyForStart(
                pending.videoId, track.durationMs
            )
        }
        if (bridge.currentVideoId() != pending.videoId) {
            return false
        }
        if (bridge.isBuffering()) return false
        val needed = if (track.durationMs > 0L) {
            minOf(1_500L, track.durationMs)
        } else {
            1_500L
        }
        return bridge.bufferedPositionMs() >= needed ||
            bridge.isPlaying()
    }

    private fun sendTrackReady(
        pending: JamPendingStart,
        ready: Boolean,
        exempt: Boolean = false,
        error: String? = null
    ) {
        if (readySentStartId == pending.startId) return
        readySentStartId = pending.startId
        recordRoomAction(
            "track_ready → " + when {
                exempt -> "exento (pausa local o sin audio)"
                ready -> "listo"
                else -> "fallo, cuenta como resuelto"
            }
        )
        scope.launch {
            sendEnvelope("track_ready", buildJsonObject {
                put("start_id", pending.startId)
                put("video_id", pending.videoId)
                put("ready", ready)
                put(
                    "buffered_ms",
                    bridge.bufferedPositionMs()
                )
                put(
                    "source",
                    if (exempt) {
                        "exempt"
                    } else {
                        bridge.startSource(pending.videoId)
                    }
                )
                if (exempt) put("exempt", true)
                error?.let { put("error", it) }
            })
        }
    }

    /**
     * Suelta programada: la pista ya preparada en pausa
     * suena en starts_at_ms (mini-cuenta del servidor),
     * sin rearrancar la carga.
     */
    private fun scheduleCountdownPlay(
        trackId: String,
        startsAtMs: Long
    ) {
        val sessionGen = sessionGeneration.value
        val generation = playGeneration
        scope.launch {
            val waitMs = startsAtMs - serverNowMs()
            if (waitMs > 0L) delay(waitMs)
            if (sessionGen == sessionGeneration.value &&
                generation == playGeneration &&
                bridge.currentVideoId() == trackId &&
                !_state.value.localPaused &&
                _state.value.playback.isPlaying &&
                _state.value.playback.track?.id == trackId &&
                !optimisticPausedFor(trackId)
            ) {
                if (serverNowMs() - startsAtMs > 120L) {
                    // La suelta llegó tarde a este teléfono:
                    // entrar en la esperada, no desde 0.
                    bridge.resumeAt(
                        expectedPositionMs(
                            _state.value.playback
                        )
                    )
                } else {
                    bridge.setPlaying(true)
                }
                updateDiagnostic(
                    lastAction = "arranque parejo, a sonar"
                )
            }
        }
    }

    /**
     * Aplica el playback del servidor al reproductor local.
     *
     * Arranque serializado con generación: reaplicar el mismo
     * track mientras carga se ignora, y una petición nueva
     * cancela la anterior (una resolución vieja que llega tarde
     * se descarta en el puente). Al reproductor entran la actual
     * y la siguiente de la cola del servidor como segundo item,
     * para que ExoPlayer la prepare mientras suena la actual,
     * como en la reproducción online. El servidor sigue mandando:
     * avanza por alarma al terminar cada canción.
     *
     * Cargar no es pausar: mientras [loadingVideoId] está puesto
     * o el reproductor bufferiza, aquí no se hace seek, no se
     * rearranca y el tick no difunde nada.
     */
    private fun applyPlayback(
        rawPlayback: JamPlayback,
        force: Boolean,
        actorId: String? = null
    ) {
        if (!force && rawPlayback.revision in 1 until lastRevision) return
        if (rawPlayback.revision > 0L) {
            if (!force && rawPlayback.revision < lastRevision) return
            lastRevision = maxOf(lastRevision, rawPlayback.revision)
        }
        if (rawPlayback.serverTimeMs > 0L &&
            !hasFreshClockSample() &&
            localHostTransport == null
        ) {
            val estimated = rawPlayback.serverTimeMs - nowMs()
            serverOffsetMs = estimated
        }
        val normalized = normalizePlayback(rawPlayback)
        // Progreso de espera: arranque nuevo, contadores a
        // cero; sin espera, chips limpios.
        update { state ->
            val newPending = normalized.pendingStart
            when {
                newPending == null -> state.copy(
                    startReadyIds = emptySet(),
                    startExpectedCount = 0,
                    participants = state.participants.map {
                        if (it.startReady) {
                            it.copy(startReady = false)
                        } else {
                            it
                        }
                    }
                )
                newPending.startId.isNotEmpty() &&
                    newPending.startId !=
                    state.playback.pendingStart?.startId ->
                    state.copy(
                        startReadyIds = emptySet(),
                        startExpectedCount = 0
                    )
                else -> state
            }
        }
        // Confirmación/reversión del optimismo local
        // (bloque 4), espejo de la protección de cola: eco
        // viejo (revisión <= la del toque) o intermedio
        // (aún hay acción en la puerta o saltos en cadena)
        // conserva los campos optimistas sin relanzar ni
        // setPlaying viejo, haya o no actor_id; eco que
        // coincide confirma; sync más nuevo que no coincide
        // (otro actor o el servidor manda) limpia el
        // pendiente y se aplica normal abajo.
        val pending = pendingOptimistic
        if (pending != null &&
            pending.sessionGen == sessionGeneration.value
        ) {
            val gateWaiting = when (pending.kind) {
                OptimisticKind.PLAY_PAUSE ->
                    hasPendingGate("playpause")
                OptimisticKind.SEEK ->
                    hasPendingGate("seek")
                OptimisticKind.TRACK ->
                    hasPendingGate("change_track") ||
                        gatePending.value.any {
                            it.kind == "skip_next" && it.user
                        }
            }
            val pendingExpected = if (pending.playing) {
                pending.positionMs +
                    (nowMs() - pending.startedAtMs)
                        .coerceAtLeast(0L)
            } else {
                pending.positionMs
            }
            val matches = normalized.track?.id ==
                pending.trackId &&
                normalized.isPlaying == pending.playing &&
                (pending.kind != OptimisticKind.SEEK ||
                    kotlin.math.abs(
                        expectedPositionMs(normalized) -
                            pendingExpected
                    ) <= 2000L)
            val oldRevision = rawPlayback.revision > 0L &&
                pending.revisionAtTouch > 0L &&
                rawPlayback.revision <=
                pending.revisionAtTouch
            val intermediateTrack = normalized.track?.id !=
                pending.trackId &&
                (normalized.track?.id in
                    pending.destinations ||
                    normalized.track?.id ==
                    pending.serverTrackIdAtTouch) &&
                (pending.skipCount > 0 || gateWaiting)
            when {
                matches && !gateWaiting -> {
                    clearOptimistic()
                    lastServerPlayback = normalized
                    val playback = if (
                        hasPendingGate("queue_update")
                    ) {
                        normalized.copy(
                            queue = _state.value.playback.queue
                        )
                    } else {
                        normalized
                    }
                    update {
                        it.copy(
                            playback = playback,
                            hasPreviousTrack =
                                previousTrack != null
                        )
                    }
                    if (!_state.value.localPaused &&
                        bridge.canPlayOnline &&
                        playback.track != null &&
                        bridge.currentVideoId() ==
                        playback.track.id
                    ) {
                        ensureUpcoming(playback)
                        // Eco de la reanudación sincronizada:
                        // quien manda espera la suelta como
                        // los demás; si el eco llega ya
                        // pasada, entra en la esperada.
                        if (playback.isPlaying &&
                            playback.startsAtMs >
                            serverNowMs()
                        ) {
                            scheduleCountdownPlay(
                                playback.track.id,
                                playback.startsAtMs
                            )
                        } else if (playback.isPlaying &&
                            playback.startsAtMs > 0L &&
                            !bridge.playWhenReady() &&
                            !bridge.isBuffering()
                        ) {
                            val expected =
                                expectedPositionMs(playback)
                            if (serverNowMs() -
                                playback.startsAtMs > 120L &&
                                expected <=
                                bridge.bufferedPositionMs()
                            ) {
                                bridge.resumeAt(expected)
                            } else {
                                bridge.setPlaying(true)
                            }
                        }
                        // Corrector único si la cuenta atrás
                        // que los demás esperaron nos dejó
                        // adelantados >700 ms; si no, ni
                        // tocar lo que ya suena.
                        if (pending.kind ==
                            OptimisticKind.TRACK &&
                            playback.isPlaying &&
                            !bridge.isBuffering() &&
                            // El anfitrión local es la
                            // referencia: ninguna ruta de
                            // sincronía lo reubica.
                            localHostTransport == null
                        ) {
                            val expected =
                                expectedPositionMs(playback)
                            val drift = kotlin.math.abs(
                                bridge.currentPositionMs() -
                                    expected
                            )
                            if (drift > 700L &&
                                expected <=
                                bridge.bufferedPositionMs()
                            ) {
                                bridge.seekTo(expected)
                            }
                        }
                    } else if (!_state.value.localPaused &&
                        bridge.canPlayOnline &&
                        playback.track != null &&
                        bridge.currentVideoId() !=
                        playback.track.id &&
                        loadingVideoId != playback.track.id
                    ) {
                        // El arranque optimista no llegó a
                        // montar la pista (fallo de carga):
                        // el eco manda y se arranca normal.
                        launchTrack(
                            playback.track, playback,
                            expectedPositionMs(playback)
                        )
                    }
                    watchPendingStart(playback.pendingStart)
                    updateDiagnostic(
                        lastAction = if (
                            playback.pendingStart != null
                        ) {
                            "esperando a que todos estén " +
                                "listos"
                        } else {
                            "toque confirmado por la sala"
                        }
                    )
                    return
                }
                !force && (oldRevision || gateWaiting ||
                    intermediateTrack) -> {
                    // Eco viejo/intermedio: se guarda como
                    // último servidor conocido (para revertir
                    // si toca) y se conservan los campos
                    // optimistas; la cola sí se refresca
                    // salvo en cambio de pista, donde la
                    // optimista ya va desplazada.
                    lastServerPlayback = normalized
                    if (pending.kind !=
                        OptimisticKind.TRACK &&
                        !hasPendingGate("queue_update")
                    ) {
                        update {
                            it.copy(
                                playback = it.playback.copy(
                                    queue = normalized.queue
                                )
                            )
                        }
                    }
                    updateDiagnostic(
                        lastAction = "eco anterior, " +
                            "se conserva tu toque"
                    )
                    return
                }
                else -> {
                    // Sync más nuevo que no coincide: manda
                    // el servidor (u otro actor).
                    clearOptimistic()
                }
            }
        }
        lastServerPlayback = normalized
        val previousStateTrack = _state.value.playback.track
        val previousTrackId = previousStateTrack?.id
        // Pista anterior de la sesión para el botón anterior:
        // la que sonaba antes de este cambio, de los syncs.
        if (previousStateTrack != null &&
            normalized.track != null &&
            normalized.track.id != previousStateTrack.id
        ) {
            previousTrack = previousStateTrack
        }
        // Edición de cola optimista en la puerta: el sync trae
        // la cola anterior y no debe «resucitar» lo quitado;
        // se conserva la optimista hasta su eco.
        val playback = if (hasPendingGate("queue_update")) {
            normalized.copy(
                queue = _state.value.playback.queue
            )
        } else {
            normalized
        }
        update {
            it.copy(
                playback = playback,
                hasPreviousTrack = previousTrack != null
            )
        }
        // Token de audio local rotado en la pista que
        // suena (expulsión/salida/refresco en el teléfono
        // dueño): misma pista, URL nueva. Se recarga en
        // la posición esperada sin mover el ancla de la
        // sala. Si la pista es mía no: mi reproductor ya
        // tiene el archivo y recargar sería un corte.
        val rotatedTrack = playback.track
        if (rotatedTrack != null &&
            previousStateTrack != null &&
            rotatedTrack.id == previousStateTrack.id &&
            rotatedTrack.streamUrl != null &&
            previousStateTrack.streamUrl != null &&
            rotatedTrack.streamUrl !=
            previousStateTrack.streamUrl &&
            rotatedTrack.ownerId != _state.value.selfId &&
            !_state.value.localPaused &&
            bridge.canPlayOnline &&
            bridge.currentVideoId() == rotatedTrack.id
        ) {
            launchTrack(
                rotatedTrack, playback,
                expectedPositionMs(playback)
            )
            updateDiagnostic(
                lastAction = "URL local renovada, " +
                    "recarga en posición"
            )
            return
        }
        // Cambio o reanudación mandados por otro: si soy
        // el anfitrión, mi primera ancla real sale en el
        // primer tick estable, sin esperar el freno.
        if (_state.value.isHost &&
            playback.track != null &&
            (previousTrackId != playback.track.id ||
                playback.startsAtMs > serverNowMs())
        ) {
            armImmediateAnchor()
        }
        // Pausa local: el estado y la pantalla ya reflejan el
        // directo (también si la canción cambió), pero el
        // reproductor no arranca, no se reincorpora ni corrige
        // deriva hasta «Volver al directo». Si de paso ahora
        // manda, la marca se limpia y se aplica normal.
        if (_state.value.localPaused &&
            !clearLocalPauseIfCanControl(resume = false)
        ) {
            // Exento de la espera: cuenta como resuelto
            // sin sonar, no bloquea la sala.
            watchPendingStart(playback.pendingStart)
            updateDiagnostic(lastAction = "pausado en tu teléfono")
            return
        }
        if (!bridge.canPlayOnline) {
            watchPendingStart(playback.pendingStart)
            updateDiagnostic()
            return
        }
        val track = playback.track
        if (track == null) {
            // Sin pista en el servidor no se arranca la cola en
            // local: eso lo manda el anfitrión con play y el
            // servidor responde con la pista. Si veníamos de una
            // pista y el servidor paró, se pausa lo local.
            if (previousTrackId != null) {
                playbackJob?.cancel()
                playGeneration++
                loadingVideoId = null
                bridge.setPlaying(false)
            }
            updateDiagnostic(lastAction = "sin pista en el servidor")
            return
        }
        if (bridge.failedVideoId() == track.id) {
            handleTrackFailure(track, playback, null)
            return
        }
        val expected = expectedPositionMs(playback)
        val localId = bridge.currentVideoId()
        val sameTrack = localId == track.id
        val ownEcho = actorId != null && actorId == _state.value.selfId
        val remoteAction = !ownEcho

        // Espera Jam: preparar en pausa en 0 y confirmar
        // track_ready al estar listo. Nada suena hasta la
        // suelta del servidor, tampoco quien manda.
        if (playback.pendingStart != null) {
            when {
                sameTrack -> {
                    ensureUpcoming(playback)
                    if (loadingVideoId != track.id) {
                        if (bridge.currentPositionMs() >
                            1_500L
                        ) {
                            bridge.seekTo(0L)
                        }
                        bridge.setPlaying(false)
                    }
                }
                bridge.upcomingVideoId() == track.id -> {
                    playbackJob?.cancel()
                    playGeneration++
                    loadingVideoId = track.id
                    loadingSinceMs = nowMs()
                    loadingNoticeSentFor = null
                    silenceUntilMs = nowMs() + 2500L
                    preloadedKey = null
                    bridge.advanceToUpcoming(0L, false)
                    ensureUpcoming(playback)
                }
                loadingVideoId == track.id -> Unit
                else -> launchTrack(track, playback, 0L)
            }
            watchPendingStart(playback.pendingStart)
            updateDiagnostic(
                lastAction = "esperando a que todos " +
                    "estén listos"
            )
            return
        }

        // Suelta de la espera (o cuenta atrás) sobre la
        // pista ya preparada: sonar en starts_at_ms sin
        // rearrancar la carga.
        if (sameTrack && playback.isPlaying &&
            playback.startsAtMs > serverNowMs()
        ) {
            ensureUpcoming(playback)
            if (!bridge.playWhenReady() &&
                kotlin.math.abs(
                    bridge.currentPositionMs() - expected
                ) > 120L &&
                expected <= bridge.bufferedPositionMs()
            ) {
                bridge.seekTo(expected)
            }
            scheduleCountdownPlay(
                track.id, playback.startsAtMs
            )
            updateDiagnostic(
                lastAction = if (expected <= 5_000L) {
                    "suelta en cuenta atrás"
                } else {
                    "reanudación en cuenta atrás"
                }
            )
            return
        }

        if (sameTrack) {
            // La siguiente de la cola, precargada como segundo
            // item; si la cola cambió, se actualiza sin tocar
            // la actual.
            ensureUpcoming(playback)
            if (loadingVideoId == track.id) {
                // Ya cargando esta canción: reaplicarla reiniciaba
                // la carga en bucle y la radio nunca sonaba. Solo
                // se refleja un cambio play/pausa remoto, que no
                // reinicia nada.
                if (remoteAction &&
                    bridge.playWhenReady() != playback.isPlaying &&
                    !(playback.isPlaying &&
                        playback.startsAtMs > serverNowMs())
                ) {
                    // Durante la cuenta atrás no se arranca antes
                    // de tiempo: manda el job de arranque. Si
                    // la suelta ya pasó cargando, entrar en
                    // la esperada y no desde donde pausó.
                    if (playback.isPlaying &&
                        playback.startsAtMs > 0L &&
                        serverNowMs() - playback.startsAtMs >
                        120L &&
                        expected <= bridge.bufferedPositionMs()
                    ) {
                        bridge.resumeAt(expected)
                    } else {
                        bridge.setPlaying(playback.isPlaying)
                    }
                }
                updateDiagnostic(lastAction = "ya cargando, ignorado")
                return
            }
            if (bridge.isBuffering()) {
                loadingVideoId = track.id
                loadingSinceMs = nowMs()
                // Suelta ya pasada y bufferizando en pausa:
                // playWhenReady a true para que suene al
                // cargar, en la esperada si ya está en
                // buffer. En cuenta atrás no: manda el job.
                if (remoteAction && playback.isPlaying &&
                    playback.startsAtMs <= serverNowMs() &&
                    !bridge.playWhenReady()
                ) {
                    if (playback.startsAtMs > 0L &&
                        serverNowMs() - playback.startsAtMs >
                        120L &&
                        expected <= bridge.bufferedPositionMs()
                    ) {
                        bridge.resumeAt(expected)
                    } else {
                        bridge.setPlaying(true)
                    }
                }
                updateDiagnostic(lastAction = "buffering, se espera")
                return
            }
            val drift = abs(bridge.currentPositionMs() - expected)
            if (bridge.playWhenReady() != playback.isPlaying) {
                if (_state.value.canControl && !remoteAction) {
                    // Pausa/reanudación propia aún sin difundir:
                    // manda el tick, no se deshace aquí.
                    return
                }
                // Play/pausa remoto sobre pista estable.
                silenceUntilMs = nowMs() + 2500L
                // Reanudación sincronizada recibida tarde:
                // el umbral de 1,5 s dejaba plantado el
                // desfase de la suelta; con starts_at
                // reciente basta >120 ms para entrar en
                // la esperada.
                val sinceReleaseMs =
                    serverNowMs() - playback.startsAtMs
                val resumeRelease = playback.isPlaying &&
                    playback.startsAtMs > 0L &&
                    (sinceReleaseMs in 0L..15_000L)
                // Umbral en variable tipada: `drift > if (...)`
                // sin paréntesis deja que el else se trague el
                // `&&` siguiente y no compila.
                val resumeThresholdMs: Long =
                    if (resumeRelease) 120L else 1500L
                if (playback.isPlaying &&
                    drift > resumeThresholdMs &&
                    expected <= bridge.bufferedPositionMs()
                ) {
                    bridge.resumeAt(expected)
                } else {
                    bridge.setPlaying(playback.isPlaying)
                }
                updateDiagnostic(lastAction = "play/pausa remoto")
                return
            }
            if (playback.isPlaying && !bridge.isPlaying()) {
                // Misma pista, quiere sonar y no suena (ended,
                // error o parada del sistema): reanudar sin
                // rearrancar la carga desde cero.
                if (expected <= bridge.bufferedPositionMs()) {
                    bridge.resumeAt(expected)
                } else {
                    bridge.setPlaying(true)
                }
                updateDiagnostic(lastAction = "reanudar misma pista")
                return
            }
            // Deriva solo por evento, umbral 1,5 s, y solo dentro
            // de lo ya cargado: saltar fuera del buffer reinicia
            // la carga. Quien manda no se autocorrige: su seek
            // real se difunde por consumeUserSeekMs.
            if (playback.isPlaying && drift > 1500L &&
                !_state.value.canControl &&
                expected <= bridge.bufferedPositionMs()
            ) {
                bridge.seekTo(expected)
                updateDiagnostic(lastAction = "deriva corregida en buffer")
                return
            }
            updateDiagnostic(lastAction = "ya sincronizado")
            return
        }

        if (bridge.upcomingVideoId() == track.id) {
            // El servidor anunció la siguiente y ya está
            // precargada en el reproductor: avanzar dentro de
            // él, sin recargar ni resolver de nuevo. La cuenta
            // atrás, si la hay, la respeta el arranque normal.
            val countdownWaitMs = if (playback.isPlaying &&
                playback.startsAtMs > serverNowMs()
            ) {
                playback.startsAtMs - serverNowMs()
            } else {
                0L
            }
            if (countdownWaitMs in 1L..5000L) {
                // Con cuenta atrás: avanzar pausado a la
                // precargada y sonar en starts_at_ms, sin
                // recargar tampoco.
                playbackJob?.cancel()
                val generation = ++playGeneration
                loadingVideoId = track.id
                loadingSinceMs = nowMs()
                loadingNoticeSentFor = null
                silenceUntilMs = nowMs() + 2500L
                preloadedKey = null
                bridge.advanceToUpcoming(expected, false)
                ensureUpcoming(playback)
                val sessionGen = sessionGeneration.value
                scope.launch {
                    delay(countdownWaitMs)
                    if (generation == playGeneration &&
                        sessionGen == sessionGeneration.value &&
                        bridge.currentVideoId() == track.id &&
                        !_state.value.localPaused &&
                        !optimisticPausedFor(track.id)
                    ) {
                        bridge.setPlaying(true)
                    }
                }
                updateDiagnostic(
                    lastAction = "siguiente precargada, cuenta atrás"
                )
                return
            }
            playbackJob?.cancel()
            playGeneration++
            loadingVideoId = track.id
            loadingSinceMs = nowMs()
            loadingNoticeSentFor = null
            silenceUntilMs = nowMs() + 2500L
            preloadedKey = null
            bridge.advanceToUpcoming(expected, playback.isPlaying)
            ensureUpcoming(playback)
            updateDiagnostic(
                lastAction = "siguiente precargada, avance sin recargar"
            )
            return
        }

        launchTrack(track, playback, expected)
    }

    /**
     * Mete la siguiente de la cola del servidor como segundo
     * item del reproductor (precarga real: ExoPlayer la prepara
     * y bufferiza mientras suena la actual). Una vez por pareja
     * actual:siguiente; si la cola se edita, la clave cambia y
     * se sustituye el segundo item sin tocar la actual. Sin
     * siguiente conocida se limpia el segundo item viejo para
     * que el reproductor no avance solo a algo que ya no toca.
     */
    private fun ensureUpcoming(playback: JamPlayback) {
        val track = playback.track ?: return
        if (!bridge.canPlayOnline) return
        if (bridge.currentVideoId() != track.id) return
        val next = playback.queue.firstOrNull()
            ?.takeIf { it.id != track.id }
        val key = track.id + ":" + (next?.id ?: "-") +
            ":" + (next?.streamUrl ?: "-")
        if (preloadedKey == key) return
        if (bridge.upcomingVideoId() == next?.id && next != null) {
            preloadedKey = key
            return
        }
        preloadedKey = key
        val sessionGen = sessionGeneration.value
        scope.launch {
            if (sessionGen != sessionGeneration.value) return@launch
            runCatching {
                bridge.replaceUpcoming(
                    if (next == null) emptyList() else listOf(next)
                )
            }
        }
    }

    /**
     * Arranca la canción del servidor con la siguiente de su
     * cola como segundo item precargado, cancelando cualquier
     * arranque anterior. El puente resuelve el stream de la
     * actual antes de preparar y mete la posición inicial en la
     * misma carga, sin seek posterior; la siguiente se registra
     * y se pre-resuelve en segundo plano, sin bloquear.
     */
    private fun launchTrack(
        track: JamTrack,
        playback: JamPlayback,
        expectedMs: Long
    ) {
        val generation = ++playGeneration
        playbackJob?.cancel()
        // Pista nueva: velocidad normal hasta medir su
        // deriva ya sonando.
        resetSyncSpeed()
        loadingVideoId = track.id
        loadingSinceMs = nowMs()
        loadingNoticeSentFor = null
        silenceUntilMs = nowMs() + 2500L
        if (failedHandledKey?.startsWith(track.id + ":") != true) {
            // Track nuevo: el fallo anterior ya no aplica.
            if (bridge.failedVideoId() != track.id) {
                failedHandledKey = null
            }
        }
        val isStation = _state.value.room?.isStation == true
        if (isStation && playback.isPlaying &&
            track.durationMs > 0L &&
            expectedMs >= track.durationMs - 3000L
        ) {
            // Directo casi al final: no se arranca esta pista
            // ni se reinicia en 0; se espera la siguiente del
            // servidor, que avanza por alarma.
            updateDiagnostic(
                lastAction = "directo al final, esperando la siguiente"
            )
            return
        }
        // Red de seguridad del punto 0, SOLO para pista nueva
        // puesta por el anfitrión (cuenta atrás reciente o
        // futura): nunca nace casi al final. Al entrar a una
        // sala/estación ya en curso se retoma la posición real,
        // aunque vaya avanzada.
        val freshHostTrack = !isStation &&
            playback.startsAtMs > 0L &&
            playback.startsAtMs >= serverNowMs() - 15_000L
        val safeExpectedMs = if (freshHostTrack &&
            playback.positionMs <= 5_000L &&
            track.durationMs > 0L &&
            expectedMs >= track.durationMs - 3000L
        ) {
            0L
        } else {
            expectedMs
        }
        // Cuenta atrás del servidor: preparar ya, sonar en
        // starts_at_ms según el reloj corregido.
        val countdownWaitMs = if (playback.isPlaying &&
            playback.startsAtMs > 0L
        ) {
            (playback.startsAtMs - serverNowMs()).coerceIn(0L, 5000L)
        } else {
            0L
        }
        updateDiagnostic(
            lastAction = if (countdownWaitMs > 0L) {
                "preparando «${track.title}» (cuenta atrás)"
            } else {
                "cargando «${track.title}»"
            }
        )
        val sessionGen = sessionGeneration.value
        playbackJob = scope.launch {
            try {
                val next = playback.queue.firstOrNull()
                    ?.takeIf { it.id != track.id }
                preloadedKey = track.id + ":" + (next?.id ?: "-")
                bridge.playTracks(
                    tracks = if (next == null) {
                        listOf(track)
                    } else {
                        listOf(track, next)
                    },
                    startIndex = 0,
                    // En cuenta atrás se prepara en la
                    // posición congelada de la suelta: 0 en
                    // pista nueva, la de pausa al reanudar.
                    positionMs = safeExpectedMs,
                    playing = playback.isPlaying &&
                        countdownWaitMs == 0L
                )
                if (_state.value.localPaused) {
                    // Pausó en local mientras cargaba: la carga
                    // que llegó tarde no suena por encima.
                    bridge.setPlaying(false)
                    return@launch
                }
                if (generation == playGeneration &&
                    sessionGen == sessionGeneration.value &&
                    countdownWaitMs > 0L
                ) {
                    val remainingMs =
                        playback.startsAtMs - serverNowMs()
                    if (remainingMs > 0L) {
                        delay(remainingMs)
                        if (generation == playGeneration &&
                            sessionGen == sessionGeneration.value &&
                            !_state.value.localPaused &&
                            !optimisticPausedFor(track.id)
                        ) {
                            bridge.setPlaying(true)
                        }
                    } else if (-remainingMs > 120L) {
                        // La preparación terminó tarde respecto
                        // a starts_at: entrar en la posición
                        // esperada actual. Antes, hasta 1500 ms
                        // tarde se reproducía desde 0 sin seek
                        // y ese retraso quedaba plantado toda
                        // la canción.
                        bridge.resumeAt(
                            expectedPositionMs(playback)
                        )
                    } else {
                        bridge.setPlaying(true)
                    }
                }
                bridge.lastResolutionInfo()
                    ?.takeIf { it.videoId == track.id }
                    ?.let { info ->
                        lastResolutionMs = info.durationMs
                        lastResolutionSource = info.source
                    }
                if (generation != playGeneration ||
                    sessionGen != sessionGeneration.value
                ) {
                    // Arranque superado: manda el evento nuevo.
                    // Solo se pausa si salió de la sala y no ha
                    // vuelto a entrar; pausar en otro caso
                    // callaría la canción nueva que ya suena.
                    if (sessionGen != sessionGeneration.value &&
                        !wantConnected.value
                    ) {
                        bridge.setPlaying(false)
                    }
                    return@launch
                }
                updateDiagnostic(lastAction = "carga lanzada")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation != playGeneration ||
                    sessionGen != sessionGeneration.value
                ) {
                    return@launch
                }
                loadingVideoId = null
                val reason = e.message ?: "error de arranque"
                updateDiagnostic(lastError = reason)
                handleTrackFailure(track, playback, reason)
            }
        }
    }

    /**
     * Una canción no pudo sonar en este teléfono (tras los
     * reintentos de resolución del reproductor). No hay salto
     * local ni cola optimista: si quien manda soy yo, se pide
     * skip_next al servidor y él avanza para todos; si soy
     * oyente, se avisa claro y se espera la siguiente del
     * servidor, sin quedarse pegado ni en silencio sin explicación.
     */
    private fun handleTrackFailure(
        track: JamTrack,
        playback: JamPlayback,
        reason: String?
    ) {
        // En pausa local nada suena ni se avisa de fallos: al
        // volver al directo se reintenta la pista de entonces.
        if (_state.value.localPaused) return
        val key = track.id + ":" + playback.revision
        if (failedHandledKey == key) return
        failedHandledKey = key
        if (loadingVideoId == track.id) loadingVideoId = null
        val state = _state.value
        val title = track.title.ifBlank { "Esa canción" }
        updateDiagnostic(
            lastError = reason ?: bridge.lastPlaybackError()
                ?: "no se pudo reproducir",
            lastAction = "fallo de «$title»"
        )
        if (state.canControl &&
            (playback.queue.isNotEmpty() || state.room?.isStation == true)
        ) {
            setNotice(
                "«$title» no se pudo reproducir en tu teléfono; " +
                    "pido la siguiente a la sala."
            )
            // Por la puerta como difusión automática (menor
            // prioridad que un toque): un skip pegado al play
            // se rechazaba por cooldown y la cola se vaciaba
            // sin sonar nada. Si la sala ya avanzó o el
            // usuario ya saltó, la guarda lo descarta.
            enqueueGate(
                GateAction(
                    kind = "skip_next",
                    type = "playback_action",
                    mergeKey = null,
                    user = false,
                    label = "siguiente por fallo",
                    sessionGen = sessionGeneration.value,
                    buildPayload = {
                        buildJsonObject {
                            put("action", "skip_next")
                            put("position_ms", 0L)
                        }
                    },
                    guard = {
                        _state.value.playback.track?.id ==
                            track.id &&
                            _state.value.canControl &&
                            !_state.value.localPaused
                    }
                )
            )
        } else if (state.canControl) {
            setNotice(
                "«$title» no se pudo reproducir en tu teléfono y " +
                    "la cola está vacía: añade otra canción."
            )
        } else {
            setNotice(
                "«$title» no se pudo reproducir en tu teléfono; " +
                    "sigues en la siguiente de la sala."
            )
        }
    }

    /** True si lo local ya está estable contra el servidor. */
    private fun isStableLocal(playback: JamPlayback): Boolean {
        val track = playback.track ?: return false
        if (bridge.currentVideoId() != track.id) return false
        if (bridge.isBuffering()) return false
        if (bridge.playWhenReady() != playback.isPlaying) return false
        return !playback.isPlaying || bridge.isPlaying()
    }

    /** Refresca el diagnóstico visible con el estado real. */
    private fun updateDiagnostic(
        lastError: String? = null,
        lastAction: String? = null
    ) {
        val playback = _state.value.playback
        val previous = _state.value.diagnostic
        update {
            it.copy(
                diagnostic = JamDiagnostic(
                    playerState = if (bridge.canPlayOnline) {
                        bridge.playerStateLabel()
                    } else {
                        "sin audio en este equipo"
                    },
                    localVideoId = bridge.currentVideoId(),
                    serverVideoId = playback.track?.id,
                    loadingVideoId = loadingVideoId,
                    generation = playGeneration,
                    positionMs = bridge.currentPositionMs(),
                    expectedMs = expectedPositionMs(playback),
                    bufferedMs = bridge.bufferedPositionMs(),
                    lastError = lastError ?: bridge.lastPlaybackError()
                        ?: previous.lastError,
                    lastAction = lastAction ?: previous.lastAction,
                    lastRoomAction = previous.lastRoomAction,
                    resolutionMs = lastResolutionMs
                        ?: previous.resolutionMs,
                    resolutionSource = lastResolutionSource
                        ?: previous.resolutionSource,
                    connectionPath = previous.connectionPath,
                    driftMs = bridge.currentPositionMs() -
                        expectedPositionMs(playback),
                    clockOffsetMs = serverOffsetMs,
                    bestRttMs = if (
                        bestClockRttMs == Long.MAX_VALUE
                    ) {
                        null
                    } else {
                        bestClockRttMs
                    },
                    syncSpeed = syncSpeed,
                    anchorAgeMs = if (
                        anchorReceivedLocalMs > 0L
                    ) {
                        nowMs() - anchorReceivedLocalMs
                    } else {
                        null
                    },
                    normalizeBranch = lastNormalizeBranch,
                    trackSource = playback.track?.source,
                    prefetchInfo = bridge.prefetchDiagnostic()
                        ?: previous.prefetchInfo
                )
            )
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
        val duration = playback.track?.durationMs ?: 0L
        fun clamp(pos: Long): Long =
            if (duration > 0L) pos.coerceIn(0L, duration)
            else pos.coerceAtLeast(0L)
        if (!playback.isPlaying) {
            return clamp(playback.positionMs)
        }
        // Ancla real de quien manda: su posición de verdad
        // más el tiempo desde la captura en reloj del
        // servidor. Es la referencia del invitado/oyente;
        // la teórica de abajo solo manda sin ancla fresca.
        if (playback.startsAtMs <= serverNowMs() &&
            freshAnchorFor(playback.track?.id)
        ) {
            val elapsed = (serverNowMs() - anchorServerMs)
                .coerceAtLeast(0L)
            return clamp(anchorPositionMs + elapsed)
        }
        // Posición normalizada al recibir: avanza con el reloj
        // local desde el ancla de recepción (en cuenta atrás el
        // ancla es futura y aún no avanza). Sin doble conteo.
        if (playback.anchorLocalMs > 0L) {
            val elapsed = (nowMs() - playback.anchorLocalMs)
                .coerceAtLeast(0L)
            return clamp(playback.positionMs + elapsed)
        }
        // Playback sin normalizar (defensivo): ancla del
        // servidor solo si está cerca de ahora.
        if (playback.serverTimeMs <= 0L) {
            return clamp(playback.positionMs)
        }
        val elapsed = (serverNowMs() - playback.serverTimeMs)
            .coerceAtLeast(0L)
        return if (elapsed <= 15_000L) {
            clamp(playback.positionMs + elapsed)
        } else {
            clamp(playback.positionMs)
        }
    }

    // ----------------------------------------------------------
    // Vigilancia: deriva, radio en vivo y difusión del anfitrión
    // ----------------------------------------------------------

    private fun startTick(generation: Long) {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (wantConnected.value && hasTransport() &&
                generation == sessionGeneration.value
            ) {
                delay(500L)
                // Registrar, no tragar: el tick moría cada 500 ms
                // en silencio y la vigilancia llevaba muerta sin
                // dejar rastro en pantalla.
                try {
                    tick(generation)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    recordError("vigilancia", e)
                }
            }
        }
    }

    /**
     * Vigilancia sin pelear con la carga:
     * - Cargando/buffering: no se difunde, no se hace seek, no se
     *   rearranca. Cargar no es pausar.
     * - Ventana de silencio tras un evento remoto.
     * - Quien manda difunde solo acciones reales con el
     *   reproductor estable (pausa/reanudación, seek del usuario,
     *   cambio a una canción conocida de la cola).
     * - Oyente en pausa local: manos fuera (ni reincorporar,
     *   ni rearrancar, ni deriva, ni difundir, ni precargar);
     *   solo se vigila un play externo para volver al directo.
     * - Oyente de radio: la pausa externa se vuelve pausa
     *   local y la deriva se revisa cada 2 s con umbral 4 s,
     *   solo dentro del buffer.
     * - En salas privadas la deriva se corrige por eventos
     *   (applyPlayback), no por sondeo.
     */
    private fun tick(generation: Long) {
        if (generation != sessionGeneration.value ||
            !wantConnected.value
        ) {
            return
        }
        val state = _state.value
        val room = state.room ?: return
        // Red de seguridad de rol: si alguna transición a
        // mandar no limpió la pausa local, aquí se limpia y
        // se reincorpora, sin reproductor pausado fantasma.
        if (clearLocalPauseIfCanControl()) return
        val playback = state.playback
        val track = playback.track ?: run {
            updateDiagnostic()
            return
        }
        if (!bridge.canPlayOnline) return
        updateDiagnostic()
        // Sin sonar no hay deriva que corregir: velocidad
        // normal, que al reanudar no herede la micro.
        if (!playback.isPlaying) resetSyncSpeed()

        // En espera Jam el tick no difunde, no corrige ni
        // reincorpora: solo vigila la preparación.
        if (playback.pendingStart != null) {
            resetSyncSpeed()
            watchPendingStart(playback.pendingStart)
            return
        }

        if (state.localPaused) {
            // Pausa local: ni reincorporar, ni rearrancar, ni
            // corregir deriva, ni difundir, ni precargar. La
            // sesión sigue viva por el socket; aquí solo se
            // vigila el play externo (notificación/MiniPlayer/
            // auriculares o fin de una llamada) sobre la pista
            // del servidor, con gracia para no confundir la
            // foto vieja del reproductor con un play real:
            // ese play es «Volver al directo», con seek a la
            // posición en directo, no seguir donde pausó.
            if (nowMs() - localPausedSinceMs > 2000L &&
                bridge.currentVideoId() == track.id &&
                bridge.playWhenReady()
            ) {
                if (playback.isPlaying) {
                    resumeLive()
                } else {
                    // El servidor está en pausa: el play local
                    // no manda sobre la sala, se vuelve a pausar.
                    localPausedSinceMs = nowMs()
                    bridge.setPlaying(false)
                }
            }
            return
        }

        if (bridge.failedVideoId() == track.id) {
            handleTrackFailure(track, playback, null)
            return
        }

        val localId = bridge.currentVideoId()
        val isStation = room.isStation
        val controls = state.canControl

        // Precarga real: la siguiente como segundo item desde
        // que se conoce, no solo su URL a 30 s del final.
        if (localId == track.id) ensureUpcoming(playback)

        // La siguiente va montada como segundo item y la
        // pre-resuelve el mismo prefetch de la reproducción
        // online (MusicService.prefetchOnlineAround al
        // cambiar la línea de tiempo), sin un camino de
        // sesión aparte compitiendo por la conexión.

        // --- Arranque en curso: manos fuera hasta que estabilice.
        if (loadingVideoId != null) {
            if (isStableLocal(playback)) {
                loadingVideoId = null
                loadingRetryKey = null
                silenceUntilMs = maxOf(silenceUntilMs, nowMs() + 1000L)
                updateDiagnostic(lastAction = "estable, sonando en sala")
            } else {
                val now = nowMs()
                val buffered = bridge.bufferedPositionMs()
                if (buffered > loadingLastBufferedMs + 250L) {
                    loadingLastBufferedMs = buffered
                    loadingLastProgressMs = now
                }
                if (loadingLastProgressMs == 0L) {
                    loadingLastProgressMs = loadingSinceMs
                }
                val stalledMs = now - loadingLastProgressMs
                val loadingMs = now - loadingSinceMs
                val retryKey = track.id + ":" +
                    sessionGeneration.value
                when {
                    // Plazo vencido sin progreso: un solo
                    // reintento relanzando la misma pista en
                    // la posición esperada de la sala.
                    loadingMs > 25_000L &&
                        stalledMs > 12_000L &&
                        loadingRetryKey != retryKey -> {
                        loadingRetryKey = retryKey
                        loadingLastBufferedMs = -1L
                        loadingLastProgressMs = now
                        setNotice(
                            "«${track.title.ifBlank { "La canción" }}» " +
                                "no arrancaba; reintentando una vez."
                        )
                        updateDiagnostic(
                            lastAction = "carga sin progreso, " +
                                "reintento único"
                        )
                        launchTrack(
                            track, playback,
                            expectedPositionMs(playback)
                        )
                    }
                    // Tras el reintento sigue sin progreso:
                    // fallo Jam, el servidor resuelve el
                    // salto (o avisa si mandas tú). Nunca
                    // avance local ni silencio infinito.
                    loadingMs > 25_000L &&
                        stalledMs > 12_000L &&
                        loadingRetryKey == retryKey -> {
                        loadingVideoId = null
                        loadingRetryKey = null
                        updateDiagnostic(
                            lastAction = "carga muerta tras " +
                                "reintento, fallo Jam"
                        )
                        handleTrackFailure(
                            track, playback,
                            "la canción no cargó en tu teléfono"
                        )
                    }
                    loadingMs > 30_000L &&
                        loadingNoticeSentFor != loadingVideoId -> {
                        loadingNoticeSentFor = loadingVideoId
                        setNotice(
                            "«${track.title.ifBlank { "La canción" }}» sigue " +
                                "cargando en tu teléfono."
                        )
                        updateDiagnostic(
                            lastAction = "carga larga con " +
                                "progreso, esperando"
                        )
                    }
                }
            }
            return
        }
        if (localId == track.id && bridge.isBuffering()) {
            // Rebuffer: tampoco es pausa ni deriva que corregir.
            return
        }
        if (nowMs() < silenceUntilMs) return

        // Optimismo local vivo: el tick no difunde play/
        // pausa ni seek, no broadcastChangeTrack ni
        // enforceLive contra el toque, y en estación no
        // corrige deriva. La confirmación llega por eco o
        // vence el plazo y se revierte.
        if (hasLiveOptimistic()) return

        // Seek real del usuario en el reproductor.
        val userSeek = bridge.consumeUserSeekMs()
        if (userSeek != null && controls && localId == track.id) {
            broadcastSeek(userSeek)
            return
        }

        if (localId != track.id) {
            val expected = expectedPositionMs(playback)
            val nearEnd = track.durationMs > 0L &&
                expected >= track.durationMs - 3000L
            if (nearEnd && playback.isPlaying) {
                // La canción termina y el servidor avanza por
                // alarma: esperar su sync, no rearrancar esta.
                return
            }
            val known = if (localId != null) {
                playback.queue.firstOrNull { it.id == localId }
                    ?: state.activeStationList
                        .firstOrNull { it.id == localId }
            } else {
                null
            }
            if (controls && known != null &&
                pendingBroadcastKey != "track:" + known.id
            ) {
                // Quien manda saltó a una canción de la cola: se
                // difunde y el servidor la quita de la cola.
                broadcastChangeTrack(known, bridge.currentPositionMs())
            } else if (pendingBroadcastKey == "track:" + localId &&
                nowMs() < pendingBroadcastUntilMs
            ) {
                // Esperando el eco del servidor, sin repetir.
                return
            } else {
                // Oyente fuera del directo, o quien manda se fue a
                // una canción ajena a la sala: de vuelta a la del
                // servidor, una sola carga serializada.
                enforceLive(state)
            }
            return
        }

        // Mini-cuenta de suelta/reanudación: el puente
        // está en pausa a propósito hasta starts_at. El
        // tick no lo lee como pausa externa ni lo difunde;
        // manda el job programado.
        if (playback.isPlaying &&
            playback.startsAtMs > serverNowMs()
        ) {
            resetSyncSpeed()
            return
        }

        // Misma pista y estable.
        if (bridge.playWhenReady() != playback.isPlaying) {
            if (controls) {
                broadcastPlayPause(
                    bridge.playWhenReady(),
                    bridge.currentPositionMs()
                )
            } else if (playback.isPlaying &&
                !bridge.playWhenReady()
            ) {
                // Pausa externa del oyente (notificación/
                // MiniPlayer/auriculares/llamada): se vuelve
                // pausa local, ya no se deshace. Solo aquí,
                // con la pista estable: cargando/buffering y
                // la ventana de silencio ya volvieron antes
                // (cargar no es pausar), y en cuenta atrás o
                // casi al final no se convierte, porque ese
                // playWhenReady en false es del arranque o
                // del fin de la pista, no del oyente.
                val countdownPending =
                    playback.startsAtMs > serverNowMs()
                val nearEnd = track.durationMs > 0L &&
                    expectedPositionMs(playback) >=
                    track.durationMs - 3000L
                if (!countdownPending && !nearEnd) {
                    pauseLocally()
                }
            } else {
                // Servidor en pausa y lo local sonando: manda
                // la sala, se deshace el play local.
                enforceLive(state)
            }
            return
        }

        // Quien manda reporta su posición real cada ~4 s
        // (ancla sync_anchor): el invitado se alinea a lo
        // que el anfitrión/comandante oye de verdad, no a
        // la línea teórica. Fuera de la puerta de acciones,
        // con su propio freno; en estación no (radio
        // intacta) y solo sonando estable.
        // Solo el anfitrión reporta: un co-anfitrión se
        // alinea al ancla como un invitado más, y dos
        // anclas peleando serían peor que ninguna.
        if (state.isHost && !isStation && playback.isPlaying &&
            bridge.isPlaying() && localId == track.id &&
            nowMs() - lastAnchorSentMs >=
            (if (state.isLocal) 2_000L else 4_000L)
        ) {
            lastAnchorSentMs = nowMs()
            val anchorPayload = buildJsonObject {
                put("track_id", track.id)
                put(
                    "position_ms",
                    bridge.currentPositionMs()
                )
                put("captured_server_ms", serverNowMs())
                put("is_playing", true)
            }
            scope.launch {
                sendEnvelope("sync_anchor", anchorPayload)
            }
        }

        // Deriva fina con micro-velocidad (forma óptima:
        // reloj medido + arranque programado + corregir
        // sonando una pizca más rápido/lento, sin saltos).
        // Quién se corrige: el invitado Jam local (también
        // si es co-anfitrión: se alinea al anfitrión, que
        // es la referencia y NUNCA se reubica) y el oyente
        // Jam online (quien manda online no se autocorrige
        // en el tick). Banda muerta: por debajo no se oye
        // desfase y tocar la velocidad saldría más caro.
        // Seek solo con deriva grande, persistente en el
        // mismo sentido 3 ticks, dentro de lo ya cargado y
        // como mucho uno cada 10 s: canción constante,
        // sin reubicaciones a cada rato.
        val isLocalGuest = endpointOverride != null &&
            localHostTransport == null
        val isOnlineListener = endpointOverride == null &&
            !isStation && !controls
        if ((isLocalGuest || isOnlineListener) &&
            playback.isPlaying && bridge.isPlaying() &&
            playback.startsAtMs <= serverNowMs()
        ) {
            val expected = expectedPositionMs(playback)
            val signedDrift =
                bridge.currentPositionMs() - expected
            val drift = abs(signedDrift)
            val nearEnd = track.durationMs > 0L &&
                expected >= track.durationMs - 3_000L
            val deadBandMs = if (isLocalGuest) 50L else 150L
            // Con ancla real el seek sí cierra el desfase:
            // 400 ms local / 600 ms online, persistente y
            // dentro de buffer (antes 900/1200 dejaban ~1 s
            // estable toda la canción).
            val seekThresholdMs =
                if (isLocalGuest) 300L else 600L
            // Alineación inicial única por suelta: clave
            // por pista+revisión+starts_at, así se rearma
            // en cada cambio, reanudación y suelta, no
            // solo en la primera canción. Con ancla
            // fresca y deriva sobre el umbral (120 ms en
            // local, 250 ms online), un salto dentro de
            // buffer. Una deriva baja NO la consume con
            // una sola muestra: hacen falta dos ticks
            // seguidos bajos con la misma clave, porque
            // la foto extrapolada puede cantar bajo justo
            // cuando el desfase aún se está plantando.
            val alignKey = track.id + ":" +
                playback.revision + ":" +
                playback.startsAtMs
            val alignThresholdMs =
                if (isLocalGuest) 90L else 250L
            if (initialAlignKey != alignKey &&
                freshAnchorFor(track.id) &&
                nowMs() - playback.anchorLocalMs >
                (if (isLocalGuest) 1_200L else 2_000L)
            ) {
                when {
                    nearEnd -> {
                        initialAlignKey = alignKey
                        initialAlignStableKey = null
                        initialAlignStableTicks = 0
                    }
                    drift <= alignThresholdMs -> {
                        if (initialAlignStableKey ==
                            alignKey
                        ) {
                            initialAlignStableTicks++
                        } else {
                            initialAlignStableKey = alignKey
                            initialAlignStableTicks = 1
                        }
                        if (initialAlignStableTicks >= 2) {
                            initialAlignKey = alignKey
                            initialAlignStableKey = null
                            initialAlignStableTicks = 0
                        }
                    }
                    expected <= bridge.bufferedPositionMs() -> {
                        initialAlignKey = alignKey
                        initialAlignStableKey = null
                        initialAlignStableTicks = 0
                        lastDriftSeekMs = nowMs()
                        resetSyncSpeed()
                        bridge.seekTo(expected)
                        updateDiagnostic(
                            lastAction = "alineación inicial " +
                                "al ancla (${drift} ms)"
                        )
                        return
                    }
                    else -> {
                        // Destino fuera de buffer: no se
                        // consume; la micro-velocidad de
                        // abajo trabaja mientras tanto.
                        initialAlignStableKey = null
                        initialAlignStableTicks = 0
                    }
                }
            }
            when {
                nearEnd || drift <= deadBandMs ->
                    resetSyncSpeed()
                drift > seekThresholdMs &&
                    expected <= bridge.bufferedPositionMs() -> {
                    val sign =
                        if (signedDrift > 0L) 1 else -1
                    if (sign == driftStreakSign) {
                        driftStreak++
                    } else {
                        driftStreakSign = sign
                        driftStreak = 1
                    }
                    val streakNeeded =
                        if (isLocalGuest) 2 else 3
                    val seekCooldownMs =
                        if (isLocalGuest) 6_000L else 10_000L
                    if (driftStreak >= streakNeeded &&
                        nowMs() - lastDriftSeekMs >=
                        seekCooldownMs
                    ) {
                        lastDriftSeekMs = nowMs()
                        resetSyncSpeed()
                        bridge.seekTo(expected)
                        updateDiagnostic(
                            lastAction = "deriva grande " +
                                "corregida (${drift} ms)"
                        )
                        return
                    }
                    // Mientras se confirma la persistencia,
                    // micro-velocidad a tope suave.
                    applySyncSpeed(
                        1f - sign * 0.02f
                    )
                }
                else -> {
                    driftStreak = 0
                    driftStreakSign = 0
                    // Adelantado: más lento; atrasado: más
                    // rápido. Desviación proporcional a la
                    // deriva, tope ~1,2 % inaudible con la
                    // corrección de tono de Media3.
                    val sign =
                        if (signedDrift > 0L) 1 else -1
                    val deviation = if (isLocalGuest) {
                        (0.008f + drift / 18_000f)
                            .coerceAtMost(0.02f)
                    } else {
                        (0.006f + drift / 25_000f)
                            .coerceAtMost(0.02f)
                    }
                    applySyncSpeed(1f - sign * deviation)
                }
            }
        } else if (syncSpeed != 1f) {
            // Anfitrión local, quien manda online, estación
            // o pausa: velocidad normal siempre.
            resetSyncSpeed()
        }

        if (isStation && playback.isPlaying && bridge.isPlaying() &&
            nowMs() - lastRadioCheckMs >= 2000L
        ) {
            lastRadioCheckMs = nowMs()
            val expected = expectedPositionMs(playback)
            val drift = abs(bridge.currentPositionMs() - expected)
            if (drift > 4000L &&
                expected <= bridge.bufferedPositionMs()
            ) {
                // Solo dentro de lo ya cargado: fuera del buffer
                // el salto reinicia la carga y no suena nunca.
                bridge.seekTo(expected)
                updateDiagnostic(lastAction = "radio reincorporada")
            } else if (drift > 15_000L &&
                nowMs() - lastLagNoticeMs > 60_000L
            ) {
                lastLagNoticeMs = nowMs()
                setNotice(
                    "Tu conexión va por detrás del directo; sigues " +
                        "escuchando sin cortes y te reincorporas en " +
                        "cuanto la carga alcance."
                )
            }
        }
    }

    /** Reincorpora al directo sin rearrancar lo que ya carga. */
    private fun enforceLive(state: RadioJamState) {
        if (state.playback.pendingStart != null) return
        // Con optimismo vivo no se pelea contra el toque.
        if (hasLiveOptimistic()) return
        // En pausa local nunca se reincorpora a la fuerza.
        if (state.localPaused && !state.canControl) return
        val playback = state.playback
        val track = playback.track ?: return
        if (loadingVideoId == track.id) return
        if (bridge.currentVideoId() != track.id) {
            launchTrack(track, playback, expectedPositionMs(playback))
        } else if (bridge.isBuffering()) {
            return
        } else {
            val expected = expectedPositionMs(playback)
            if (playback.isPlaying &&
                expected <= bridge.bufferedPositionMs() &&
                abs(bridge.currentPositionMs() - expected) > 1500L
            ) {
                bridge.resumeAt(expected)
            } else {
                bridge.setPlaying(playback.isPlaying)
            }
        }
        if (state.room?.isStation == true &&
            nowMs() - lastLocalNoticeMs > 10_000L
        ) {
            lastLocalNoticeMs = nowMs()
            setNotice(
                "Estás en la radio en vivo: el salto se deshace " +
                    "solo; la pausa en tu teléfono sí se respeta."
            )
        }
        updateDiagnostic(lastAction = "reincorporado al directo")
    }

    /**
     * Difusiones del anfitrión SIN estado optimista: la cola y el
     * playback en pantalla son siempre los del servidor. Van
     * por la puerta con menor prioridad que el toque del
     * usuario y fusionando con su clave: un toque no espera
     * detrás de difusiones encoladas, una difusión obsoleta
     * se descarta en su guarda al llegar su turno y, si el
     * servidor aun así frena con cooldown, la puerta la
     * reintenta sin cartel.
     */
    private fun broadcastPlayPause(playing: Boolean, positionMs: Long) {
        if (_state.value.playback.pendingStart != null) return
        // En pausa local no se difunde nada.
        if (_state.value.localPaused) return
        if (hasLiveOptimistic()) return
        val key = "playpause:$playing"
        if (pendingBroadcastKey == key &&
            nowMs() < pendingBroadcastUntilMs
        ) return
        if (nowMs() - lastBroadcastMs < 1000L) return
        lastBroadcastMs = nowMs()
        pendingBroadcastKey = key
        pendingBroadcastUntilMs = nowMs() + 4000L
        val capturedTrackId = _state.value.playback.track?.id
        enqueueGate(
            GateAction(
                kind = if (playing) "play" else "pause",
                type = "playback_action",
                mergeKey = "playpause",
                user = false,
                label = if (playing) {
                    "play del reproductor"
                } else {
                    "pausa del reproductor"
                },
                sessionGen = sessionGeneration.value,
                buildPayload = {
                    buildJsonObject {
                        put(
                            "action",
                            if (playing) "play" else "pause"
                        )
                        put(
                            "position_ms",
                            if (_state.value.playback.track?.id ==
                                capturedTrackId
                            ) {
                                bridge.currentPositionMs()
                            } else {
                                positionMs
                            }
                        )
                        put("is_playing", playing)
                    }
                },
                guard = {
                    val state = _state.value
                    state.canControl && !state.localPaused &&
                        state.playback.track?.id ==
                        capturedTrackId &&
                        state.playback.isPlaying != playing &&
                        bridge.playWhenReady() == playing
                },
                onSent = {
                    lastBroadcastMs = nowMs()
                    pendingBroadcastKey = key
                    pendingBroadcastUntilMs = nowMs() + 4000L
                }
            )
        )
    }

    private fun broadcastSeek(positionMs: Long) {
        if (_state.value.playback.pendingStart != null) return
        if (_state.value.localPaused) return
        if (hasLiveOptimistic()) return
        if (nowMs() - lastBroadcastMs < 1000L) return
        lastBroadcastMs = nowMs()
        pendingBroadcastKey = "seek:$positionMs"
        pendingBroadcastUntilMs = nowMs() + 4000L
        val capturedTrackId = _state.value.playback.track?.id
        enqueueGate(
            GateAction(
                kind = "seek",
                type = "playback_action",
                mergeKey = "seek",
                user = false,
                label = "seek del reproductor",
                sessionGen = sessionGeneration.value,
                buildPayload = {
                    buildJsonObject {
                        put("action", "seek")
                        put("position_ms", positionMs)
                    }
                },
                guard = {
                    val state = _state.value
                    state.canControl && !state.localPaused &&
                        state.playback.track?.id ==
                        capturedTrackId
                },
                onSent = {
                    lastBroadcastMs = nowMs()
                    pendingBroadcastKey = "seek:$positionMs"
                    pendingBroadcastUntilMs = nowMs() + 4000L
                }
            )
        )
    }

    private fun broadcastChangeTrack(track: JamTrack, positionMs: Long) {
        if (_state.value.playback.pendingStart != null) return
        if (_state.value.localPaused) return
        if (hasLiveOptimistic()) return
        if (nowMs() - lastBroadcastMs < 1000L) return
        lastBroadcastMs = nowMs()
        pendingBroadcastKey = "track:" + track.id
        pendingBroadcastUntilMs = nowMs() + 15_000L
        enqueueGate(
            GateAction(
                kind = "change_track",
                type = "playback_action",
                mergeKey = "change_track",
                user = false,
                label = "cambio a «" +
                    track.title.ifBlank { track.id } + "»",
                sessionGen = sessionGeneration.value,
                buildPayload = {
                    buildJsonObject {
                        put("action", "change_track")
                        put("track", trackToJson(track))
                        put(
                            "position_ms",
                            if (bridge.currentVideoId() ==
                                track.id
                            ) {
                                bridge.currentPositionMs()
                            } else {
                                positionMs
                            }
                        )
                        put(
                            "is_playing",
                            bridge.playWhenReady()
                        )
                    }
                },
                guard = {
                    val state = _state.value
                    state.canControl && !state.localPaused &&
                        state.playback.track?.id != track.id &&
                        bridge.currentVideoId() == track.id
                },
                onSent = {
                    lastBroadcastMs = nowMs()
                    pendingBroadcastKey = "track:" + track.id
                    pendingBroadcastUntilMs = nowMs() + 15_000L
                }
            )
        )
    }

    // ----------------------------------------------------------
    // JSON del protocolo (tolerante a alias de campos)
    // ----------------------------------------------------------

    private fun envelope(type: String, payload: JsonObject): String =
        buildJsonObject {
            put("type", type)
            put("payload", payload)
        }.toString()

    /**
     * Envía un sobre y dice si salió. Antes tragaba todo
     * fallo (sin sesión, socket roto) y un botón sensible
     * podía no hacer nada en silencio o, peor, salir por
     * la sesión siguiente. Quien manda algo sensible usa
     * [sendSensitive]; el resto (ping, typing, ancla)
     * puede ignorar el resultado.
     */
    private suspend fun sendEnvelope(
        type: String,
        payload: JsonObject
    ): Boolean {
        // Anfitrión Jam local: directo al servidor en proceso,
        // sin red. El resto, por el socket de siempre.
        val hostTransport = localHostTransport
        if (hostTransport != null) {
            return runCatching {
                hostTransport.sendEnvelope(envelope(type, payload))
            }.isSuccess
        }
        val current = session.value ?: return false
        return runCatching {
            current.send(Frame.Text(envelope(type, payload)))
        }.isSuccess
    }

    // ------------------------------------------------------
    // Acciones sensibles atadas a sesión y sala
    //
    // Expulsar, roles, refrescar código, admin_key,
    // borrar/limpiar chat e importar listas capturan
    // generación + sala AL TOCAR. Antes de enviar se
    // revalida: si la sesión cambió (saliste, cambiaste
    // de sala, otra sala ocupó el socket), la acción NO
    // sale hacia la sala nueva y se avisa. Si el envío
    // falla, también se avisa: nunca silencio.
    // ------------------------------------------------------
    private class SessionStamp(
        val generation: Long,
        val roomCode: String?,
        val isLocal: Boolean
    )

    private fun captureStamp(): SessionStamp = SessionStamp(
        generation = sessionGeneration.value,
        roomCode = _state.value.room?.code,
        isLocal = endpointOverride != null
    )

    private fun stampStillValid(stamp: SessionStamp): Boolean {
        if (stamp.generation != sessionGeneration.value ||
            !wantConnected.value
        ) {
            return false
        }
        if (stamp.isLocal != (endpointOverride != null)) {
            return false
        }
        val roomCode = _state.value.room?.code
        // Si al tocar había sala, debe seguir siendo esa.
        // Sin sala al tocar (p. ej. modo sin confirmar)
        // manda la generación, que cambia al cambiar de
        // sesión.
        return stamp.roomCode == null ||
            roomCode == stamp.roomCode
    }

    private fun sendSensitive(
        type: String,
        payload: JsonObject,
        label: String,
        intentKind: String = "other"
    ) {
        val stamp = captureStamp()
        lastIntentKind = intentKind
        lastIntentAtMs = nowMs()
        scope.launch {
            if (!stampStillValid(stamp)) {
                setNotice(
                    "No se envió: $label era de la sala " +
                        "anterior y ya no estás en ella."
                )
                recordRoomAction(
                    "$type → cancelado, la sala cambió"
                )
                return@launch
            }
            if (!sendEnvelope(type, payload)) {
                setNotice(
                    "No se pudo enviar: $label. Revisa tu " +
                        "conexión e inténtalo de nuevo."
                )
                recordRoomAction("$type → no salió")
            }
        }
    }

    private fun trackToJson(track: JamTrack): JsonObject = buildJsonObject {
        put("id", track.id)
        put("title", track.title)
        put("artist", track.artist)
        put("album", track.album)
        // Portada saliente validada según contexto: https,
        // o LAN solo dentro de Party local.
        validJamCoverUrl(
            track.coverUrl,
            allowLanHttp = endpointOverride != null
        )?.let { put("cover_url", it) }
        put("duration_ms", track.durationMs)
        put("source", track.source)
        // La URL local solo viaja en Party local y solo si
        // es LAN validada /audio/<token>: en internet una
        // pista local no entra (se resuelve equivalente) y
        // su dirección de LAN no sale del teléfono.
        if (endpointOverride != null && track.isLocalFile &&
            isValidLocalJamAudioUrl(track.streamUrl)
        ) {
            put("stream_url", track.streamUrl)
            put(
                "owner_id",
                track.ownerId ?: sessionClientId
            )
        }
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
        val source = obj.str("source") ?: obj.str("fuente")
            ?: "youtube"
        val inLocalRoom = endpointOverride != null
        // stream_url solo se acepta en Party local, con
        // source local e id local-<aleatorio> y URL LAN
        // validada. En online se descarta siempre: una
        // pista recibida no puede mandar este teléfono a
        // una URL http arbitraria.
        val streamUrl = if (inLocalRoom &&
            source == "local" &&
            id.startsWith("local-") &&
            isValidLocalJamAudioUrl(obj.str("stream_url"))
        ) {
            obj.str("stream_url")
        } else {
            null
        }
        return JamTrack(
            id = id,
            title = obj.str("title") ?: "",
            artist = obj.str("artist") ?: "",
            album = obj.str("album") ?: "",
            coverUrl = validJamCoverUrl(
                obj.str("cover_url") ?: obj.str("coverUrl")
                    ?: obj.str("thumbnail_url")
                    ?: obj.str("thumbnailUrl")
                    ?: obj.str("artwork_url")
                    ?: obj.str("portada"),
                allowLanHttp = inLocalRoom
            ),
            durationMs = durationMs,
            source = source,
            suggestedBy = obj.str("suggested_by") ?: obj.str("suggestedBy"),
            streamUrl = streamUrl,
            ownerId = if (streamUrl != null) {
                obj.str("owner_id")
                    ?.takeIf { it.length in 8..64 }
            } else {
                null
            }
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
            nowPlayingCoverUrl = validJamCoverUrl(
                obj.obj("now_playing")?.obj("track")
                    ?.str("cover_url")
                    ?: obj.obj("now_playing")?.str("cover_url"),
                allowLanHttp = endpointOverride != null
            ) ?: previous?.nowPlayingCoverUrl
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
            muted = obj.bool("muted") ?: false,
            avatar = obj.str("avatar")?.takeIf {
                it.length in 1..8192 &&
                    it.startsWith("data:image/jpeg;base64,")
            }
        )
    }

    /** Fusiona participantes conservando la foto ya
     *  conocida si la difusión nueva no la trae (el
     *  servidor solo la manda al entrar y en sync). */
    private fun mergeParticipantAvatars(
        old: List<JamParticipant>,
        new: List<JamParticipant>
    ): List<JamParticipant> {
        if (old.isEmpty()) return new
        val known = old.associate { it.id to it.avatar }
        return new.map { person ->
            if (person.avatar == null &&
                known[person.id] != null
            ) {
                person.copy(avatar = known[person.id])
            } else {
                person
            }
        }
    }

    private fun parseChat(obj: JsonObject): JamChatMessage? {
        // Borrado duro: un mensaje marcado borrado (servidor
        // viejo) ni se pinta.
        if (obj.bool("deleted") == true) return null
        val text = obj.str("text") ?: return null
        return JamChatMessage(
            id = obj.str("id") ?: "${obj.str("user_id")}-${obj.long("server_time_ms")}-$text",
            userId = obj.str("sender_id") ?: obj.str("user_id") ?: "",
            userName = obj.str("sender_name") ?: obj.str("user_name")
                ?: obj.str("name") ?: "",
            text = text,
            replyTo = obj.str("reply_to"),
            serverTimeMs = obj.long("server_time_ms") ?: obj.long("ts") ?: 0L,
            seq = obj.long("seq") ?: 0L,
            clientMsgId = obj.str("client_msg_id"),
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
            startsAtMs = obj.long("starts_at_ms") ?: 0L,
            revision = obj.long("revision") ?: 0L,
            pendingStart = obj.obj("pending_start")?.let {
                pendingObj ->
                val startId = pendingObj.str("start_id")
                val videoId = pendingObj.str("video_id")
                if (startId.isNullOrBlank() ||
                    videoId.isNullOrBlank()
                ) {
                    null
                } else {
                    JamPendingStart(
                        startId = startId,
                        videoId = videoId,
                        deadlineMs = pendingObj
                            .long("deadline_ms") ?: 0L,
                        kind = pendingObj.str("kind")
                            ?: "manual"
                    )
                }
            }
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
