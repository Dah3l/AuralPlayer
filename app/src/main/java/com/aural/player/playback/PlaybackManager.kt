// Enlace entre la interfaz (ViewModel) y el servicio Media3 mediante MediaController
package com.aural.player.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionToken
import com.aural.player.data.PlayHistoryStore
import com.aural.player.data.Song
import com.aural.player.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Modos de repetición del reproductor. */
enum class RepeatMode { OFF, ONE, ALL }

/** Parada programada: al terminar la canción actual o la lista entera. */
enum class StopMode { SONG, QUEUE }

/**
 * Fundido de audio EN CURSO (lo publica MusicService SOLO al arrancar
 * y al pausar/reanudar, nunca por paso de la rampa): la canción que
 * sale, la que entra y la duración efectiva. La UI anima la portada
 * entrante localmente a ritmo de pantalla con esa duración, en la
 * misma ventana temporal del fundido de audio. Publicar el avance
 * cada 50 ms hacía el fundido escalonado (20 fps) y recomponía medio
 * Now Playing por paso. Null = no hay fundido corriendo (con el
 * fundido al saltar apagado, Prev/Next nunca lo publica: el cambio
 * manual es instantáneo, sin fundido de audio ni de imagen).
 * [startedAtElapsedMs]/[pausedDurationMs]/[pausedSinceElapsedMs]
 * (SystemClock.elapsedRealtime) permiten a la UI abrirse a mitad de
 * fundido en el punto correcto y congelarse en pausa como la rampa.
 * Al completar, el estado se mantiene (capa a alpha 1) hasta que la
 * canción actual ya sea la entrante: retirarlo antes dejaba ver unos
 * frames la portada saliente del carrusel (flash al cerrar el fade).
 */
data class CrossfadeVisualState(
    val fromSongId: Long?,
    val toSongId: Long?,
    val durationMs: Long,
    val fadeId: Long,
    val startedAtElapsedMs: Long,
    val paused: Boolean = false,
    val pausedDurationMs: Long = 0L,
    val pausedSinceElapsedMs: Long? = null
)

/** Nivel de conexión del stream online según la velocidad real
 *  de carga medida (rangos pensados para Cuba): alimenta la
 *  pill de conexión del Now Playing. */
enum class ConnectionLevel { MUY_LENTA, LENTA, REGULAR, BUENA }

/** Estado observable de la reproducción que consume la interfaz. */
data class PlayerUiState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    /** El reproductor está cargando (arranque o rebuffer): el
     *  Now Playing lo muestra como estado de espera en pistas
     *  online para que no parezca trabado. */
    val isBuffering: Boolean = false,
    /** Bitrate real (KBPS) del stream online actual, o null
     *  si aún no se resolvió o la pista es local: alimenta la
     *  pill de calidad junto a «En línea». */
    val streamBitrateKbps: Int? = null,
    /** Formato real del stream online (M4A/OPUS), o null en
     *  local/podcast: la pill nunca inventa un formato. */
    val streamFormatLabel: String? = null,
    /** El stream vigente salió del ahorro temporal (ajuste en
     *  Calidad forzado a un bitrate menor): la pill va
     *  naranja; en cualquier otro caso, verde. */
    val streamSaverForced: Boolean = false,
    /** Nivel de conexión del stream online actual, o null si
     *  aún no hay medición de esa pista o es local. */
    val connectionLevel: ConnectionLevel? = null,
    /** La pista actual es un episodio de podcast: anterior y
     *  siguiente se convierten en −15 s/+30 s. */
    val isPodcastEpisode: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    /** Velocidad de reproducción actual (0.5..2, 1 = normal):
     *  la lee el controlador; Ajustes la muestra y el menú del
     *  Now Playing la cambia, con el mismo valor. */
    val playbackSpeed: Float = 1f,
    val isReady: Boolean = false,
    /**
     * Índices de la cola vecinos de [currentIndex] para el carrusel de
     * portada del Now Playing. Con aleatorio activado siguen el orden
     * aleatorio del timeline; con aleatorio desactivado son
     * currentIndex±1. [C.INDEX_UNSET] = no hay vecino (extremo).
     */
    val prevNeighborIndex: Int = C.INDEX_UNSET,
    val nextNeighborIndex: Int = C.INDEX_UNSET,
    /** Índices del timeline en orden de reproducción: con aleatorio
     *  sigue el orden aleatorio; sin él, el orden de la cola. La
     *  hoja de la cola se pinta en este orden. */
    val queueOrderIndices: List<Int> = emptyList()
)

/**
 * Foto del reproductor para Radio/Jam, publicada SOLO desde el
 * hilo principal (publishState y el ticker de 500 ms). El
 * controlador Jam corre en Dispatchers.Default y leer el
 * MediaController desde ahí lanza IllegalStateException
 * (Media3 exige su hilo de aplicación): esa excepción mataba
 * el socket en cada conexión, se tragaba en silencio y la
 * sala se recargaba cada ~2 s sin llegar a sonar nunca. El
 * puente Jam lee esta foto, nunca el controlador.
 */
data class JamPlayerSnapshot(
    val positionMs: Long = 0L,
    /** Cuándo se tomó la foto (epoch ms): la posición se
     *  extrapola desde aquí si suena, porque el ticker
     *  publica cada 500 ms y la deriva fina de Jam local
     *  no puede medir contra una posición vieja. */
    val updatedAtMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val playWhenReady: Boolean = false,
    val isPlaying: Boolean = false,
    /** Velocidad real al tomar la foto: la posición se
     *  extrapola con ella (micro-velocidad de sincronía). */
    val playbackSpeed: Float = 1f,
    val isBuffering: Boolean = false,
    val playbackState: Int = Player.STATE_IDLE,
    val currentVideoId: String? = null,
    /** Siguiente ya metida como segundo item precargado. */
    val nextVideoId: String? = null
) {
    /** Etiqueta corta del estado real, para el diagnóstico Jam. */
    val stateLabel: String
        get() = when {
            isBuffering -> "cargando"
            isPlaying -> "sonando"
            playWhenReady -> "quiere sonar, sin audio aún"
            playbackState == Player.STATE_READY -> "listo en pausa"
            else -> "idle/sin preparar"
        }
}

/**
 * Mando de la sala Radio/Jam para los controles de fuera
 * (MiniPlayer, Now Playing, notificación, auriculares): en
 * sesión esos controles no tocan el reproductor crudo, los
 * resuelve el controlador de sala según el rol (quien manda
 * difunde por la puerta de acciones; el oyente pausa en su
 * teléfono o vuelve al directo). Lo registra el ViewModel al
 * crear el controlador Jam; PlaybackManager y MusicService
 * solo conocen esta interfaz, sin depender de shared.
 * Cada método devuelve true si la sala se quedó el control
 * (también en el no-op del oyente); false solo fuera de sala.
 */
interface JamRoomControl {
    /** True si este teléfono manda la reproducción. */
    val controlsRoom: Boolean
    fun togglePlayPause(): Boolean
    fun playPause(playing: Boolean): Boolean
    fun skipNext(): Boolean
    fun skipPrevious(direct: Boolean): Boolean
    fun seek(positionMs: Long): Boolean
    fun seekRelative(deltaMs: Long): Boolean
    fun playTrack(videoId: String?): Boolean
}

/**
 * Controlador de reproducción conectado al [MusicService].
 * Expone un StateFlow con todo lo que la UI necesita y métodos de acción.
 */
@OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackManager(private val context: Context) {

    private var controller: MediaController? = null
    private val settings = SettingsStore(context)

    /** Parada programada activa (null = ninguna). La consume el diálogo del temporizador. */
    private val _stopMode = MutableStateFlow<StopMode?>(null)
    val stopMode: StateFlow<StopMode?> = _stopMode.asStateFlow()

    /** Aviso corto para la UI (p. ej. un streaming que no resolvió). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    fun showMessage(text: String) {
        _message.value = text
    }

    /**
     * Radio/Jam activo: si un track online no se puede reproducir
     * en este teléfono (tras los reintentos de resolución de
     * onPlayerError), NO hay salto local: se marca el fallo, se
     * avisa en pantalla y el controlador Jam resuelve el avance
     * por el servidor (skip_next de quien manda). El salto local
     * con cola optimista vaciaba la cola del Jam sin sonar nada.
     */
    @Volatile
    private var jamMode = false

    /**
     * La misma sesión Radio/Jam como flow, para MusicService:
     * en sesión no hay crossfade (el cambio de canción lo manda
     * el servidor y fundir rompe la sincronía), así que el
     * servicio lo colecciona para cancelar un fundido preparado
     * o corriendo al entrar, y lee su valor en el vigilante de
     * fundidos. Solo lo escribe setJamMode, el único escritor
     * de jamMode; leerlo no toca el MediaController.
     */
    private val _jamModeActive = MutableStateFlow(false)
    val jamModeActive: StateFlow<Boolean> = _jamModeActive.asStateFlow()

    /**
     * Mando de sala registrado (ver [JamRoomControl]). Solo
     * se consulta con [jamMode] activo: fuera de sesión los
     * controles externos van al reproductor como siempre.
     * Si en sesión no hubiera mando registrado, el control
     * externo se traga antes que desincronizar la sala
     * tocando el reproductor crudo; «Salir» sigue libre.
     */
    @Volatile
    var jamRoomControl: JamRoomControl? = null

    private val _jamFailedVideoId = MutableStateFlow<String?>(null)
    val jamFailedVideoId: StateFlow<String?> = _jamFailedVideoId.asStateFlow()

    /** Último error en Radio/Jam, para el diagnóstico visible. */
    private val _jamLastError = MutableStateFlow<String?>(null)
    val jamLastError: StateFlow<String?> = _jamLastError.asStateFlow()

    /**
     * Seek del usuario registrado para el tick. Desde la
     * parte 2 el seek externo se resuelve en el origen
     * (seekTo enruta a la sala) y ya nadie lo escribe: queda
     * la lectura del tick como red de seguridad inerte.
     */
    @Volatile
    private var jamUserSeekMs: Long? = null

    /**
     * Identidad Jam por índice de la cola: una pista de la sala
     * puede sonar desde el archivo local (descargada o coincidencia
     * de biblioteca) y ese Song no trae onlineVideoId, pero la
     * foto Jam debe seguir reportando el id de la sala o el
     * controlador no reconoce su propia pista. Por índice, no por
     * songId: el mismo archivo puede servir a dos pistas distintas
     * (actual y siguiente). Mapas inmutables que se sustituyen
     * enteros: se escriben en Main (montar cola/siguiente) y se
     * limpian al salir de sesión, que puede venir de Default.
     */
    @Volatile
    private var jamIdentityByIndex: Map<Int, String> = emptyMap()

    /**
     * Respaldo online de cada índice servido desde local: si el
     * archivo falla al cargar, se cambia ese item por su Song
     * online una vez, en la misma posición, sin marcar la pista
     * como fallida ni saltarla. Al usarlo se retira: un segundo
     * fallo ya es online y sigue el camino Jam de siempre.
     */
    @Volatile
    private var jamLocalFallbackByIndex: Map<Int, Song> = emptyMap()

    /** Pista Jam que cayó de local a online, para el diagnóstico. */
    private val _jamLocalFallbackVideoId =
        MutableStateFlow<String?>(null)
    val jamLocalFallbackVideoId: StateFlow<String?> =
        _jamLocalFallbackVideoId.asStateFlow()

    /** Id Jam del item [index]: el de la sala si se montó como
     *  tal; si no, el onlineVideoId propio de la canción. */
    private fun jamVideoIdAt(index: Int, song: Song?): String? =
        jamIdentityByIndex[index] ?: song?.onlineVideoId

    fun setJamMode(active: Boolean) {
        jamMode = active
        _jamModeActive.value = active
        if (!active) {
            _jamFailedVideoId.value = null
            jamUserSeekMs = null
            jamIdentityByIndex = emptyMap()
            jamLocalFallbackByIndex = emptyMap()
            _jamLocalFallbackVideoId.value = null
        }
    }

    /**
     * UNICA decision biblioteca-vs-Party: en sesion, tocar
     * musica fuera de la sala se bloquea con aviso. Nunca
     * controlador conectado con jamMode=false ni tick
     * reincorporando la pista contra lo que el usuario
     * puso: para oir tu biblioteca, Salir de la sala.
     */
    private fun blockedByJamSession(): Boolean {
        if (!jamMode) return false
        _message.value =
            "Estas en Aural Party: sal de la sala para " +
                "poner tu biblioteca."
        return true
    }

    /** Olvida el fallo guardado (reintento explícito). */
    fun clearJamFailed() {
        _jamFailedVideoId.value = null
    }

    /**
     * Foto del reproductor para Radio/Jam (ver JamPlayerSnapshot).
     * Se actualiza en publishState y en el ticker, siempre en el
     * hilo principal; leerla desde cualquier hilo es seguro.
     */
    private val _jamSnapshot = MutableStateFlow(JamPlayerSnapshot())
    val jamSnapshot: StateFlow<JamPlayerSnapshot> =
        _jamSnapshot.asStateFlow()

    /** Intención de reproducir: cargando no es pausar. Lee la
     *  foto publicada en Main, nunca el MediaController: quien
     *  llama (controlador Jam) corre en Dispatchers.Default. */
    fun playWhenReady(): Boolean = _jamSnapshot.value.playWhenReady

    /** Consume el seek del usuario en Jam, una sola vez. */
    fun consumeJamUserSeek(): Long? {
        val seek = jamUserSeekMs
        jamUserSeekMs = null
        return seek
    }

    /** Guarda cola y posición para retomar tras actualizar la app. */
    fun savePlaybackForUpdate() {
        val c = controller ?: return
        val current = currentSongFor(c) ?: return
        val queueIds = (0 until c.mediaItemCount).mapNotNull { index ->
            c.getMediaItemAt(index).mediaId.toLongOrNull()
        }
        if (queueIds.isEmpty()) return
        val positionMs = c.currentPosition.coerceAtLeast(0L)
        ioScope.launch {
            try {
                settings.setLastPlayback(current.id, queueIds, positionMs)
            } catch (_: Exception) {
            }
        }
    }

    /** Diagnóstico completo de la escalera agotada (cliente,
     *  status y reason por cliente). Se muestra en un modal con
     *  botón de copiar y queda hasta que el usuario lo cierra;
     *  no se pierde al saltar a la siguiente canción. */
    private val _diagnosticReport = MutableStateFlow<String?>(null)
    val diagnosticReport: StateFlow<String?> = _diagnosticReport.asStateFlow()

    fun clearDiagnosticReport() {
        _diagnosticReport.value = null
    }

    /** Índices online que ya fallaron en esta cola (anti-bucle al saltar). */
    private val failedOnlineIndices = mutableSetOf<Int>()

    /**
     * Resultado cacheado de la detección MP2-disfrazado por canción.
     * Solo se rellena tras un fallo real de arranque (o cuando la
     * pista suena bien: false), nunca como compuerta previa.
     */
    private val mp2DisguisedById = mutableMapOf<Long, Boolean>()

    /** Vigilante de arranque MP2: espera ~2,5 s a que la posición avance. */
    private var mp2WatchdogJob: kotlinx.coroutines.Job? = null

    /** Peldaños de la escalera sin VPN ya intentados por video:
     *  1 NewPipe fresco, 2 InnerTube, 3 progresivo. Se limpia
     *  cuando la canción suena (READY). */
    private val onlineRetryAttempts = mutableMapOf<String, Int>()

    /** Videos ya bajados a 48 por vía de tiempo en este
     *  episodio (máximo una vez por canción en curso); el set
     *  se limpia al cambiar de ítem. */
    private val saverDowngradedVideoIds = mutableSetOf<String>()
    private var saverEpisodeVideoId: String? = null

    /** Videos que ya gastaron su único reintento dentro de la
     *  ventana del final; se limpia cuando la canción suena. */
    private val endRetryVideoIds = mutableSetOf<String>()

    /** Videos donde ya se cayó de Opus a M4A por rechazo del
     *  decodificador: un solo intento por video, sin bucle. */
    private val decoderFallbackVideoIds = mutableSetOf<String>()

    /** Canción online en curso para la libertad condicional
     *  del ahorro temporal: si suena limpia de principio a
     *  fin (sin rebuffer tras los 30 s), el ahorro se levanta
     *  al terminar. */
    private var cleanTrackVideoId: String? = null
    private var cleanTrackLateRebuffer: Boolean = false

    /** Bajada a 48 dentro de la misma canción, SOLO por vía
     *  de tiempo: si el ahorro temporal está activo y la
     *  pista sigue por encima de 48, se re-prepara el ítem
     *  en su posición actual; la nueva resolución con
     *  effectiveQuality=false elige 48. Sin markFailed: la
     *  URL no falló. Nunca en el refresco a nivel byte. */
    private fun maybeDowngradeToSaver(c: Player) {
        val current = currentSongFor(c) ?: return
        if (!current.isOnline) return
        val videoId = current.onlineVideoId ?: return
        if (saverEpisodeVideoId != videoId) {
            saverDowngradedVideoIds.clear()
            saverEpisodeVideoId = videoId
        }
        if (videoId in saverDowngradedVideoIds) return
        if (!com.aural.player.youtube.YouTubeStreamResolver.isSaverForced()) return
        val bitrate = com.aural.player.youtube.YouTubeStreamResolver
            .streamBitrateKbps(videoId) ?: return
        // Suelo de ahorro por formato: Opus ~50/70 ya es
        // ahorro; bajarlo otra vez sería un seek inútil.
        val saverFloor = if (
            com.aural.player.youtube.YouTubeStreamResolver
                .streamFormatLabel(videoId) == "OPUS"
        ) {
            50
        } else {
            48
        }
        if (bitrate <= saverFloor) return
        val pos = c.currentPosition
        if (pos <= 3_000L) return
        val curIdx = c.currentMediaItemIndex
        if (curIdx < 0) return
        saverDowngradedVideoIds += videoId
        c.seekTo(curIdx, pos)
        c.prepare()
        c.playWhenReady = true
        publishState()
    }

    private val _endlessDjActive = MutableStateFlow(false)
    /** Si la Sesión DJ infinita está activa (la lleva el servicio). */
    val endlessDjActive: StateFlow<Boolean> = _endlessDjActive.asStateFlow()

    /** Marca la Sesión DJ infinita como activa o no (lo llama el servicio). */
    fun setEndlessDjActive(active: Boolean) {
        _endlessDjActive.value = active
    }

    /** Registro de escucha para Estadísticas. */
    private val playHistory = PlayHistoryStore(context)

    /**
     * Segundos acumulados por canción en esta sesión (id -> título, artista,
     * milisegundos). Se vuelca al registro al cambiar de canción, al
     * pausar y cada minuto; nunca interfiere con la reproducción.
     */
    private data class TrackedListen(
        val title: String, val artist: String, val album: String,
        val millis: Long, val hour: Int
    )
    private val trackedMillis = mutableMapOf<Long, TrackedListen>()
    private var lastTrackedId: Long? = null
    private var tickerTickCount = 0

    /** Caché de metadatos personalizados: songId -> (título, artista, álbum). */
    private var customMetadataCache: Map<Long, Triple<String, String, String>> = emptyMap()
    /** Caché de portadas personalizadas: songId -> URL. */
    private var customCoversCache: Map<Long, String> = emptyMap()

    // Declarado ANTES del init: los collectors lanzados en init leen
    // _state y si la corrutina corre antes de que el constructor termine
    // de asignarlo, el acceso da NullPointerException (crash 2026-11-15).
    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    /** Fundido de audio en curso para el fundido visual de la portada. */
    private val _crossfadeVisual = MutableStateFlow<CrossfadeVisualState?>(null)
    val crossfadeVisual: StateFlow<CrossfadeVisualState?> =
        _crossfadeVisual.asStateFlow()

    /**
     * Cierre completado pendiente de retirar (fadeId): la capa ya va a
     * alpha 1 pero se mantiene hasta que publishState vea la entrante
     * como canción actual. Retirarla en finishFade revelaba unos
     * frames la portada saliente, porque el carrusel se deriva de
     * currentIndex y ese cambio llega asíncrono vía MediaController.
     */
    private var crossfadeVisualPendingFinishFadeId: Long? = null
    private var crossfadeVisualFinishTimeoutJob: kotlinx.coroutines.Job? = null

    /** Lo llama MusicService SOLO al arrancar el fundido de audio. */
    fun publishCrossfadeVisual(
        fromSongId: Long?,
        toSongId: Long?,
        durationMs: Long,
        fadeId: Long
    ) {
        crossfadeVisualFinishTimeoutJob?.cancel()
        crossfadeVisualFinishTimeoutJob = null
        crossfadeVisualPendingFinishFadeId = null
        _crossfadeVisual.value = CrossfadeVisualState(
            fromSongId = fromSongId,
            toSongId = toSongId,
            durationMs = durationMs.coerceAtLeast(1L),
            fadeId = fadeId,
            startedAtElapsedMs = android.os.SystemClock.elapsedRealtime()
        )
    }

    /**
     * Pausa/reanudación en pleno fundido (lo llama MusicService): la
     * animación de la portada se congela y sigue como la rampa de
     * audio, sin publicar avance por paso.
     */
    fun setCrossfadeVisualPaused(paused: Boolean) {
        // Cierre completado pendiente de retirar: la capa ya está a
        // alpha 1; una pausa tardía no debe tocarla.
        if (crossfadeVisualPendingFinishFadeId != null) return
        val current = _crossfadeVisual.value ?: return
        if (current.paused == paused) return
        val now = android.os.SystemClock.elapsedRealtime()
        _crossfadeVisual.value = if (paused) {
            current.copy(paused = true, pausedSinceElapsedMs = now)
        } else {
            val pausedFor = current.pausedSinceElapsedMs
                ?.let { (now - it).coerceAtLeast(0L) } ?: 0L
            current.copy(
                paused = false,
                pausedDurationMs = current.pausedDurationMs + pausedFor,
                pausedSinceElapsedMs = null
            )
        }
    }

    /**
     * Lo llama MusicService al COMPLETAR el fundido: marca el cierre
     * como pendiente de retirar y la capa (ya a alpha 1) se mantiene
     * hasta que publishState vea la entrante como canción actual; en
     * esa misma recomposición la guarda de la UI
     * (incoming.id != currentCoverItem.id) la retira sin flash.
     * Timeout de seguridad por si el evento del controlador no llega.
     */
    fun finishCrossfadeVisual() {
        val current = _crossfadeVisual.value ?: return
        val toSongId = current.toSongId
        if (toSongId == null || _state.value.currentSong?.id == toSongId) {
            clearCrossfadeVisual()
            return
        }
        crossfadeVisualPendingFinishFadeId = current.fadeId
        crossfadeVisualFinishTimeoutJob?.cancel()
        crossfadeVisualFinishTimeoutJob = scope.launch {
            delay(1_500L)
            if (crossfadeVisualPendingFinishFadeId == current.fadeId &&
                _crossfadeVisual.value?.fadeId == current.fadeId
            ) {
                clearCrossfadeVisual()
            }
        }
    }

    /**
     * Lo llama MusicService al CANCELAR el fundido (abortFade): la
     * actual nunca pasa a ser la entrante, así que la capa se retira
     * al instante, como siempre.
     */
    fun clearCrossfadeVisual() {
        crossfadeVisualFinishTimeoutJob?.cancel()
        crossfadeVisualFinishTimeoutJob = null
        crossfadeVisualPendingFinishFadeId = null
        _crossfadeVisual.value = null
    }

    /**
     * Precarga en Coil la portada grande entrante cuando el servicio
     * prepara el segundo reproductor, con el mismo request que usará
     * la capa del fundido (misma URI seleccionada que CoverArt con
     * preferLarge, mismo tamaño objetivo y misma diskCacheKey): al
     * arrancar el fundido el bitmap ya está en caché y la capa no
     * funde el placeholder mientras decodifica.
     */
    fun preloadCrossfadeCover(songId: Long?) {
        val song = songId?.let { libraryById[it] } ?: return
        val custom = customCoversCache[song.id]
        val selected = when {
            !custom.isNullOrBlank() -> custom
            !song.albumArtLargeUri.isNullOrBlank() ->
                if (com.aural.player.data.DataSaverGate.active(context)) {
                    cappedCoverUrl(song.albumArtLargeUri!!)
                } else {
                    song.albumArtLargeUri
                }
            else -> song.albumArtUri?.let {
                if (it.startsWith("http")) {
                    com.aural.player.data.smallCoverUrl(it)
                } else {
                    it
                }
            }
        }
        if (selected.isNullOrBlank()) return
        val metrics = context.resources.displayMetrics
        // Mismo tamaño que la capa y el carrusel: ancho de pantalla
        // menos 88 dp (48 dp de padding de la columna del Now
        // Playing + 40 dp de márgenes de la portada). La clave de
        // memoria de Coil incluye el tamaño: si no coincide, la
        // precarga no da hit y la capa decodifica igual al montar.
        val targetPx = (metrics.widthPixels - 88f * metrics.density)
            .toInt().coerceAtLeast(1)
        coil.Coil.imageLoader(context).enqueue(
            coil.request.ImageRequest.Builder(context)
                .data(android.net.Uri.parse(selected))
                .size(targetPx)
                .diskCacheKey(selected)
                // Mismo par de claves que CoverArt: la precarga deja
                // el bitmap bajo la clave que la capa/carrusel pide
                // como placeholder síncrono.
                .memoryCacheKey("$selected@$targetPx")
                .placeholderMemoryCacheKey(
                    coil.memory.MemoryCache.Key("$selected@$targetPx")
                )
                .build()
        )
    }

    /** Espejo de cappedCoverUrl de CommonComponents (ahorro de datos). */
    private fun cappedCoverUrl(url: String): String {
        var result = url.replace("maxresdefault", "sddefault")
        result = Regex("=w(\\d+)-h(\\d+)").replace(result) { match ->
            val w = match.groupValues[1].toIntOrNull() ?: 640
            val h = match.groupValues[2].toIntOrNull() ?: 640
            "=w${minOf(w, 640)}-h${minOf(h, 640)}"
        }
        result = Regex("=s(\\d+)").replace(result) { match ->
            val s = match.groupValues[1].toIntOrNull() ?: 640
            "=s${minOf(s, 640)}"
        }
        return result
    }

    // Scopes reutilizados: crear un CoroutineScope por llamada no
    // cancela nada y reserva objetos de más (los dos collectors del
    // init corren toda la vida del proceso). Se declaran ANTES del
    // init: el init los usa y las propiedades se inicializan en
    // orden textual.
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private val ioScope = CoroutineScope(Dispatchers.IO)

    /** PNG de la portada predeterminada (signo de música) para canciones
     *  sin arte. Declarada ANTES del init por la misma razón que _state:
     *  el init lanza su pre-render en IO y si esa corrutina corre antes
     *  de que el constructor asigne el delegado lazy, el acceso da
     *  NullPointerException (crash 2026-11-25, primera apertura tras
     *  actualizar; era el único lazy declarado tras el init). */
    private val defaultCoverBytes: ByteArray by lazy { renderDefaultCover() }

    /** Cola cacheada para publishState: se reconstruye solo cuando
     *  cambia el timeline (firma = ids de los MediaItems en orden). */
    private var cachedQueue: List<Song> = emptyList()
    private var cachedQueueIds: List<String> = emptyList()
    private var cachedQueueIdsLong: List<Long> = emptyList()

    /** Ajustes del fundido en caché (los saltos los leen sin suspender). */
    private var crossfadeEnabledCache = false
    private var skipFadeEnabledCache = true
    private var djMixEnabledCache = false

    init {
        ioScope.launch { settings.crossfadeEnabled.collect { crossfadeEnabledCache = it } }
        ioScope.launch { settings.skipFadeEnabled.collect { skipFadeEnabledCache = it } }
        ioScope.launch { settings.djMixEnabled.collect { djMixEnabledCache = it } }
        // Observar cambios en personalizaciones y refrescar notificación si afecta la canción actual
        ioScope.launch {
            settings.customMetadata.collect { newMeta ->
                val oldMeta = customMetadataCache
                customMetadataCache = newMeta
                // La cola cacheada puede tener Songs con la metadata
                // vieja: invalidarla para que el próximo publishState
                // la reconstruya (igual que antes del caché).
                cachedQueueIds = emptyList()
                refreshCurrentIfAffected(oldMeta, newMeta)
            }
        }
        ioScope.launch {
            settings.customCovers.collect { newCovers ->
                val oldCovers = customCoversCache
                customCoversCache = newCovers
                cachedQueueIds = emptyList()
                refreshCurrentIfCoverAffected(oldCovers, newCovers)
            }
        }
        // La portada por defecto se renderiza aquí (hilo IO), no en
        // el primer uso en el hilo principal (toMediaItem).
        ioScope.launch { defaultCoverBytes }
    }

    /** Si la canción actual fue editada, actualiza su metadata en el reproductor. */
    private fun refreshCurrentIfAffected(
        old: Map<Long, Triple<String, String, String>>,
        new: Map<Long, Triple<String, String, String>>
    ) {
        val currentId = _state.value.currentSong?.id ?: return
        if (old[currentId] != new[currentId]) {
            refreshCurrentMediaItem()
        }
    }

    private fun refreshCurrentIfCoverAffected(
        old: Map<Long, String>,
        new: Map<Long, String>
    ) {
        val currentId = _state.value.currentSong?.id ?: return
        if (old[currentId] != new[currentId]) {
            refreshCurrentMediaItem()
        }
    }

    /**
     * Cambia la fuente de la canción actual por otra versión
     * del mismo Song (p. ej. el episodio recién descargado):
     * reemplaza el MediaItem conservando posición y estado de
     * reproducción, sin reiniciar la cola.
     */
    fun replaceCurrentSongSource(song: Song) {
        scope.launch {
            try {
                val c = controller ?: return@launch
                val index = c.currentMediaItemIndex
                if (index < 0) return@launch
                if (_state.value.currentSong?.id != song.id) return@launch
                registerKnownSongs(listOf(song))
                val position = c.currentPosition.coerceAtLeast(0L)
                val wasPlaying = c.playWhenReady
                c.replaceMediaItem(index, song.toMediaItem())
                c.seekTo(index, position)
                c.prepare()
                c.playWhenReady = wasPlaying
                publishState()
            } catch (e: Exception) {
                android.util.Log.e(
                    "PlaybackManager",
                    "Error cambiando la fuente actual: ${e.message}",
                    e
                )
            }
        }
    }

    /** Reconstruye el MediaItem actual con los metadatos actualizados. */
    private fun refreshCurrentMediaItem() {
        // MediaController debe usarse en el hilo principal
        scope.launch {
            try {
                val c = controller ?: return@launch
                val index = c.currentMediaItemIndex
                if (index < 0) return@launch
                val song = _state.value.currentSong ?: return@launch
                c.replaceMediaItem(index, song.toMediaItem())
            } catch (e: Exception) {
                // Ignorar si falla
            }
        }
    }

    /** Canciones conocidas por id, para reconstruir la cola desde MediaItems. */
    private var libraryById: Map<Long, Song> = emptyMap()

    /** Última reproducción guardada (canción + cola), para no escribir de más. */
    private var lastSavedPlayback: Pair<Long, List<Long>>? = null

    /** Restauración pendiente si el controlador aún no estaba listo. */
    private var pendingRestore: Triple<List<Song>, Int, Long>? = null

    private var tickerJob: kotlinx.coroutines.Job? = null

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publishState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            publishState()
            if (isPlaying) {
                _state.value.currentSong?.onlineVideoId?.let {
                    com.aural.player.youtube.YouTubeStreamResolver
                        .notePlaybackResumed(it)
                    com.aural.player.youtube.YouTubeStreamResolver
                        .noteFirstSound(it)
                }
                // El día de racha cuenta al comenzar a escuchar.
                ioScope.launch { playHistory.markDayStarted() }
                startTicker()
            } else {
                // Buffering también pone isPlaying=false: solo
                // es pausa del usuario si playWhenReady cayó.
                if (controller?.playWhenReady == false) {
                    _state.value.currentSong?.onlineVideoId?.let {
                        com.aural.player.youtube.YouTubeStreamResolver
                            .notePlaybackPaused(it)
                    }
                }
                stopTicker()
                flushTracking()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            // La lista terminó sola (sin repetir): la parada programada
            // ya no tiene nada que hacer.
            if (playbackState == Player.STATE_ENDED && _stopMode.value != null) {
                _stopMode.value = null
            }
            // La canción suena: el reintento de ese video se reinicia.
            if (playbackState == Player.STATE_READY) {
                _state.value.currentSong?.onlineVideoId?.let { videoId ->
                    onlineRetryAttempts.remove(videoId)
                    endRetryVideoIds.remove(videoId)
                    com.aural.player.youtube.YouTubeStreamResolver.clearFailed(videoId)
                    com.aural.player.youtube.YouTubeStreamResolver
                        .noteCushionReady(videoId)
                }
            }
            // Traba en curso: si el ahorro temporal está activo,
            // bajar a 48 por vía de tiempo en esta misma canción.
            if (playbackState == Player.STATE_BUFFERING) {
                controller?.let { c ->
                    // Rebuffer con la canción establecida: esta
                    // canción ya no cuenta como limpia para
                    // levantar el ahorro al terminar.
                    val current = currentSongFor(c)
                    if (current?.isOnline == true &&
                        c.currentPosition > 30_000L &&
                        cleanTrackVideoId == current.onlineVideoId
                    ) {
                        cleanTrackLateRebuffer = true
                    }
                    maybeDowngradeToSaver(c)
                }
            }
            // La cola terminó con la última canción limpia:
            // el ahorro temporal se levanta.
            if (playbackState == Player.STATE_ENDED) {
                if (cleanTrackVideoId != null && !cleanTrackLateRebuffer) {
                    com.aural.player.youtube.YouTubeStreamResolver
                        .clearTemporarySaver()
                }
                cleanTrackVideoId = null
                cleanTrackLateRebuffer = false
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // Transición automática: la canción anterior sonó
            // hasta el final. Si fue online y limpia (sin
            // rebuffer tras los 30 s), el ahorro temporal se
            // levanta antes de los 10 min.
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                cleanTrackVideoId != null &&
                !cleanTrackLateRebuffer
            ) {
                com.aural.player.youtube.YouTubeStreamResolver
                    .clearTemporarySaver()
            }
            val newVideoId = mediaItem?.mediaId?.toLongOrNull()
                ?.let { libraryById[it]?.onlineVideoId }
            if (newVideoId != cleanTrackVideoId) {
                cleanTrackVideoId = newVideoId
                cleanTrackLateRebuffer = false
            }
            // MP2 disfrazado: primero sonar. Si la pista local
            // que entra no avanza en ~2,5 s, el vigilante mira
            // la cabecera y avisa en vez de quedarse mudo.
            val entered = mediaItem?.mediaId?.toLongOrNull()
                ?.let { libraryById[it] }
            if (entered != null && controller?.playWhenReady == true) {
                armMp2Watchdog(entered)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            // Motor simple: ante un error online —también si ni
            // empieza— hasta dos reintentos con StreamInfo
            // fresco excluyendo la URL fallida, conservando la
            // posición. Si aun así falla, aviso corto y salto.
            val c = controller ?: return
            val current = currentSongFor(c) ?: return
            current.onlineVideoId?.let { videoId ->
                com.aural.player.youtube.YouTubeStreamResolver
                    .notePlaybackError(
                        videoId, "error ${error.errorCode}"
                    )
            }
            if (!current.isOnline) {
                // En Radio/Jam, si esta pista sonaba desde el
                // archivo local, el fallo no marca la pista ni
                // la salta: se reintenta online una vez en la
                // misma posición. Solo si ese online también
                // falla entra el camino de fallo Jam de abajo.
                if (jamMode && jamFallbackToOnline(c)) return
                if (jamMode) {
                    // Sin fallback (p. ej. cancion local de
                    // otro telefono por LAN): fallo Jam
                    // para que el servidor resuelva el
                    // salto. Nunca avance local ni silencio.
                    val idx = c.currentMediaItemIndex
                    _jamFailedVideoId.value =
                        jamIdentityByIndex[idx]
                            ?: current.onlineVideoId
                    _jamLastError.value =
                        error.message
                            ?: "error ${error.errorCode}"
                    _message.value =
                        "«${current.title}» no se pudo " +
                            "reproducir en tu telefono."
                    c.pause()
                    publishState()
                    return
                }
                // Error local: si es un MP2 con nombre .mp3 se
                // avisa y se pausa; no se salta en silencio.
                checkMp2AfterStall(current)
                return
            }
            // Decodificador rechaza Opus: caída a M4A en la
            // misma posición, sin cambiar el ajuste guardado
            // y sin gastar los reintentos normales. En
            // Radio/Party tampoco salta la canción: solo si
            // M4A también falla entra el fallo de sesión.
            val decoderVideoId = current.onlineVideoId
            val causeNames = generateSequence<Throwable>(error) {
                it.cause
            }.map { it.javaClass.simpleName }.toList()
            val decoderError = error.errorCode in 4000..4999 ||
                causeNames.any {
                    it.contains("Decoder") ||
                        it.contains("MediaCodec")
                }
            if (decoderError && decoderVideoId != null &&
                decoderVideoId !in decoderFallbackVideoIds &&
                com.aural.player.youtube.YouTubeStreamResolver
                    .markOpusDecoderRejected(decoderVideoId)
            ) {
                decoderFallbackVideoIds += decoderVideoId
                com.aural.player.youtube.YouTubeStreamResolver
                    .markFailed(decoderVideoId)
                val retryIdx = c.currentMediaItemIndex
                val retryPos = c.currentPosition
                if (retryIdx >= 0) {
                    c.seekTo(retryIdx, retryPos)
                    c.prepare()
                    c.playWhenReady = c.playWhenReady || !jamMode
                    publishState()
                    return
                }
            }
            // Error cerca del final: ventana corta de ~5 s y
            // gatillo SOLO por playhead (el de bufferedPosition
            // saltaba canciones con el buffer lleno y el
            // playhead atrás). La duración del reproductor en
            // online a veces no está disponible: la conocida
            // de los metadatos respalda el reconocimiento del
            // final. Aun dentro de la ventana se hace UN
            // reintento conservando posición antes de avanzar.
            val durations = listOf(
                c.duration,
                current.durationMs,
                _state.value.durationMs
            ).filter { it > 0L }
            val nearEnd = durations.any { endDuration ->
                c.currentPosition >= endDuration - 5_000L
            }
            if (nearEnd) {
                val endVideoId = current.onlineVideoId
                if (endVideoId != null && endVideoId !in endRetryVideoIds) {
                    endRetryVideoIds += endVideoId
                    com.aural.player.youtube.YouTubeStreamResolver
                        .markFailed(endVideoId)
                    val retryIdx = c.currentMediaItemIndex
                    val retryPos = c.currentPosition
                    if (retryIdx >= 0) {
                        c.seekTo(retryIdx, retryPos)
                        c.prepare()
                        // En sesión se respeta la pausa de
                        // cuenta atrás: sonar solo cuando el
                        // servidor suelta (starts_at).
                        c.playWhenReady =
                            c.playWhenReady || !jamMode
                        publishState()
                        return
                    }
                }
                if (jamMode) {
                    // Cerca del final en sesion: tampoco
                    // avance local. Fallo Jam y el servidor
                    // resuelve el salto.
                    val idx = c.currentMediaItemIndex
                    _jamFailedVideoId.value =
                        jamIdentityByIndex[idx] ?: endVideoId
                    _jamLastError.value =
                        error.message
                            ?: "error ${error.errorCode}"
                    _message.value =
                        "«${current.title}» no se pudo " +
                            "reproducir en tu telefono."
                    c.pause()
                    publishState()
                    return
                }
                val endIdx = c.currentMediaItemIndex
                val afterIdx = if (endIdx >= 0 && c.currentTimeline.windowCount > 0) {
                    c.currentTimeline.getNextWindowIndex(
                        endIdx, c.repeatMode, c.shuffleModeEnabled
                    )
                } else C.INDEX_UNSET
                if (afterIdx != C.INDEX_UNSET && afterIdx != endIdx) {
                    c.seekTo(afterIdx, 0L)
                    c.prepare()
                    // En sesión se respeta la pausa de
                    // cuenta atrás: sonar solo cuando el
                    // servidor suelta (starts_at).
                    c.playWhenReady =
                        c.playWhenReady || !jamMode
                }
                publishState()
                return
            }
            val videoId = current.onlineVideoId
            if (videoId != null) {
                val attempts = (onlineRetryAttempts[videoId] ?: 0) + 1
                if (attempts <= 2) {
                    onlineRetryAttempts[videoId] = attempts
                    com.aural.player.youtube.YouTubeStreamResolver.markFailed(videoId)
                    val curIdx = c.currentMediaItemIndex
                    val pos = c.currentPosition
                    if (curIdx >= 0) {
                        c.seekTo(curIdx, pos)
                        c.prepare()
                        // En sesión se respeta la pausa de
                        // cuenta atrás: sonar solo cuando el
                        // servidor suelta (starts_at).
                        c.playWhenReady =
                            c.playWhenReady || !jamMode
                        publishState()
                        return
                    }
                }
                onlineRetryAttempts.remove(videoId)
                com.aural.player.youtube.YouTubeStreamResolver.invalidate(videoId)
            }
            val curIdx = c.currentMediaItemIndex
            failedOnlineIndices += curIdx
            val nextIdx = if (curIdx >= 0 && c.currentTimeline.windowCount > 0) {
                c.currentTimeline.getNextWindowIndex(
                    curIdx, Player.REPEAT_MODE_OFF, c.shuffleModeEnabled
                )
            } else C.INDEX_UNSET
            // Motivo simple del fallo para el modal: sin detalle
            // de clientes, solo la causa probable y la salida.
            if (jamMode) {
                // Radio/Jam: sin salto local. Se marca el fallo,
                // se pausa esta pista y el controlador pide el
                // avance al servidor; el fallo se dice claro,
                // nunca silencio sin explicación. El id marcado
                // es el de la sala, también si la pista venía de
                // un archivo local y cayó a online.
                _jamFailedVideoId.value =
                    jamIdentityByIndex[curIdx] ?: videoId
                _jamLastError.value =
                    error.message ?: "error ${error.errorCode}"
                _message.value =
                    "«${current.title}» no se pudo reproducir " +
                        "en tu teléfono."
                c.pause()
                publishState()
                return
            }
            _diagnosticReport.value =
                "No se pudo reproducir en línea.\n" +
                    "La conexión o la región pueden estar bloqueando " +
                    "el audio de YouTube. Con VPN la experiencia " +
                    "suele ser mejor."
            if (nextIdx == C.INDEX_UNSET || nextIdx in failedOnlineIndices) {
                _message.value = "No se pudo reproducir en línea"
                publishState()
                return
            }
            _message.value = "No se pudo reproducir en línea. Saltando…"
            c.seekTo(nextIdx, 0L)
            c.prepare()
            c.playWhenReady = true
            publishState()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            // Solo importan los saltos automáticos (una canción que
            // termina y pasa a la siguiente, o que vuelve a empezar).
            if (reason != Player.DISCONTINUITY_REASON_AUTO_TRANSITION) return
            val c = controller ?: return
            if (jamMode) {
                // Parada programada de la cola local no actúa
                // en sesión: ni pausa cruda que desincronice
                // ni difusión. En sala el temporizador es la
                // pausa local por minutos del ViewModel.
                _stopMode.value = null
                return
            }
            when (_stopMode.value) {
                StopMode.SONG -> {
                    // Queda en pausa al inicio de la siguiente canción.
                    c.pause()
                    _stopMode.value = null
                    publishState()
                }
                StopMode.QUEUE -> {
                    // Con repetir-todo, la lista "termina" al volver al
                    // inicio: se vuelve a la última canción y se pausa.
                    // Con una sola canción en la cola (o repetir-una) no
                    // hay vuelta al inicio: la lista termina al reiniciar
                    // la canción y también hay que parar.
                    // Con aleatorio el orden no es lineal y la vuelta no
                    // aplica, salvo que la cola tenga una sola canción.
                    val wrapped = newPosition.windowIndex < oldPosition.windowIndex
                    val singleItem = c.mediaItemCount <= 1
                    val repeatOne = c.repeatMode == Player.REPEAT_MODE_ONE
                    if ((wrapped && !c.shuffleModeEnabled) || singleItem || repeatOne) {
                        c.seekTo(oldPosition.windowIndex, 0L)
                        c.pause()
                        _stopMode.value = null
                        publishState()
                    }
                }
                null -> {}
            }
        }
    }

    /** Activa o cancela la parada programada. */
    fun setStopMode(mode: StopMode?) {
        _stopMode.value = mode
    }

    /** Vuelca al registro los segundos acumulados en esta sesión. */
    private fun flushTracking() {
        if (trackedMillis.isEmpty()) return
        val snapshot = trackedMillis.toMap()
        trackedMillis.clear()
        ioScope.launch {
            try {
                snapshot.forEach { (id, data) ->
                    val seconds = data.millis / 1000
                    if (seconds > 0) {
                        playHistory.record(
                            id, data.title, data.artist, seconds,
                            album = data.album,
                            hour = data.hour
                        )
                    }
                }
            } catch (e: Exception) {
                // El registro nunca debe romper la reproducción
            }
        }
    }

    /** Debe llamarse una vez al iniciar la app: conecta con el servicio. */
    fun connect() {
        scope.launch {
            val token = SessionToken(
                context,
                ComponentName(context, MusicService::class.java)
            )
            // await() suspendido hasta que el controlador esté disponible
            val result = MediaController.Builder(context, token).buildAsync().await()
            controller = result
            result.addListener(playerListener)
            _state.value = _state.value.copy(isReady = true)
            publishState()
            // Si la restauración al abrir llegó antes que el controlador,
            // se aplica ahora (sin pisar nada que ya esté sonando).
            // La cola DJ pendiente va primero: es la intención más nueva.
            pendingDjQueue?.let { songs ->
                pendingDjQueue = null
                applyDjQueue(songs)
            }
            pendingRestore?.let { (songs, index, positionMs) ->
                pendingRestore = null
                applyRestore(songs, index, positionMs)
            }
        }
    }

    /**
     * Registra la biblioteca para poder mapear MediaItems a canciones.
     * Conserva las online ya conocidas (id negativo): la cola mixta
     * debe seguir resolviéndose aunque la biblioteca local recargue.
     */
    fun setLibrary(songs: List<Song>) {
        val onlineKnown = libraryById.filterKeys { it < 0L }
        libraryById = songs.associateBy { it.id } + onlineKnown
        publishState()
    }

    /** Registra canciones (locales u online) que entran a la cola. */
    fun registerKnownSongs(songs: List<Song>) {
        if (songs.isEmpty()) return
        libraryById = libraryById + songs.associateBy { it.id }
        cachedQueueIds = emptyList()
    }

    /**
     * Inserta o actualiza una canción en la biblioteca en memoria y
     * republica el estado al instante, sin esperar al re-escaneo de
     * MediaStore. Se usa tras editar los tags del archivo: el re-escaneo
     * puede devolver la fila vieja si MediaStore aún está re-indexando
     * el archivo reemplazado (caso M4A), y sin esto la pantalla se queda
     * con la información vieja hasta cambiar de canción.
     */
    fun refreshSongMetadata(song: Song) {
        registerKnownSongs(listOf(song))
        publishState()
    }

    // ----------------------------- Acciones -----------------------------

    /**
     * Reemplaza la cola con las canciones dadas e inicia en [startIndex].
     * El modo (aleatorio + repetir) es estado del reproductor, no de la
     * lista: [shuffle] null = sin cambio, se conserva el modo actual.
     * Solo una acción explícita (botón aleatorio de una lista, sesión
     * DJ) pasa un valor y lo cambia.
     */
    fun playQueue(
        songs: List<Song>,
        startIndex: Int = 0,
        shuffle: Boolean? = null,
        startPositionMs: Long = 0L
    ) {
        if (blockedByJamSession()) return
        val c = controller ?: return
        if (songs.isEmpty()) return
        // Cola nueva = intención nueva: se apaga la sesión DJ infinita
        // y se cancela la parada programada.
        setEndlessDj(false)
        _stopMode.value = null
        failedOnlineIndices.clear()
        registerKnownSongs(songs)
        val items = songs.map { it.toMediaItem() }
        c.setMediaItems(
            items,
            startIndex.coerceIn(0, items.size - 1),
            startPositionMs.coerceAtLeast(0L)
        )
        if (shuffle != null) c.shuffleModeEnabled = shuffle
        val startSong = songs[startIndex.coerceIn(0, items.size - 1)]
        startSong.onlineVideoId?.let { videoId ->
            com.aural.player.youtube.YouTubeStreamResolver
                .notePlaybackIntent(videoId, "foreground")
        }
        c.prepare()
        c.playWhenReady = true
        armMp2Watchdog(startSong)
        publishState()
    }

    /**
     * Cola de Radio/Jam: orden fijo del servidor (sin aleatorio ni
     * repetir), posición y play/pausa exactos del sync. El fundido
     * no interviene: la sincronía manda.
     */
    fun jamPlayQueue(
        songs: List<Song>,
        startIndex: Int = 0,
        startPositionMs: Long = 0L,
        playing: Boolean = true,
        // Id de la sala y respaldo online por canción, en el
        // mismo orden: una pista puede venir como archivo local
        // (sin onlineVideoId) y la foto Jam reporta su id de
        // sala; el respaldo solo viene en las servidas en local.
        jamIds: List<String?> = emptyList(),
        jamFallbacks: List<Song?> = emptyList()
    ) {
        val c = controller ?: run {
            _message.value =
                "El reproductor aún no está listo; " +
                    "sal y vuelve a entrar a la radio."
            return
        }
        if (songs.isEmpty()) return
        // Volumen pleno: un fundido interrumpido podía dejar el
        // reproductor principal por debajo de 1 y la radio
        // «sonaba» sin escucharse.
        c.volume = 1f
        // La pista que falló antes no queda vetada para siempre:
        // si la cola nueva empieza en otra, se olvida el fallo.
        // El id de arranque es el de la sala: si suena en local,
        // el Song no trae onlineVideoId que comparar.
        val safeStart = startIndex.coerceIn(0, songs.size - 1)
        val startVideoId = jamIds.getOrNull(safeStart)
            ?: songs[safeStart].onlineVideoId
        if (_jamFailedVideoId.value != startVideoId) {
            _jamFailedVideoId.value = null
        }
        // Identidad y respaldo de la cola nueva, por índice; lo
        // de la cola anterior no sobrevive a este montaje.
        jamIdentityByIndex = songs.indices.mapNotNull { index ->
            jamIds.getOrNull(index)?.let { index to it }
        }.toMap()
        jamLocalFallbackByIndex = songs.indices.mapNotNull { index ->
            jamFallbacks.getOrNull(index)?.let { index to it }
        }.toMap()
        _jamLocalFallbackVideoId.value = null
        setJamMode(true)
        setEndlessDj(false)
        _stopMode.value = null
        failedOnlineIndices.clear()
        registerKnownSongs(songs)
        val items = songs.map { it.toMediaItem() }
        c.setMediaItems(
            items,
            startIndex.coerceIn(0, items.size - 1),
            startPositionMs.coerceAtLeast(0L)
        )
        c.shuffleModeEnabled = false
        c.repeatMode = Player.REPEAT_MODE_OFF
        songs[safeStart].onlineVideoId?.let { videoId ->
            com.aural.player.youtube.YouTubeStreamResolver
                .notePlaybackIntent(videoId, "Radio/Party")
        }
        c.prepare()
        c.playWhenReady = playing
        publishState()
    }

    /** Play/pausa directo (sync de Radio/Jam). */
    fun setPlaying(playing: Boolean) {
        val c = controller ?: return
        if (playing) {
            c.volume = 1f
            // En idle/error/ended, playWhenReady solo no revive
            // el reproductor: hay que preparar de nuevo. Sin
            // esto, un error de carga dejaba la radio en
            // silencio para siempre con la posición corriendo.
            if (c.playbackState == Player.STATE_IDLE ||
                c.playbackState == Player.STATE_ENDED
            ) {
                c.prepare()
            }
        }
        c.playWhenReady = playing
        publishState()
    }

    /** Seek del controlador Jam (deriva): no es seek del usuario. */
    fun jamSeekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        publishState()
    }

    /** Hasta dónde hay audio cargado de la pista actual, desde
     *  la foto publicada en Main (el controlador Jam corre en
     *  Dispatchers.Default y no puede tocar el MediaController). */
    fun bufferedPositionMs(): Long = _jamSnapshot.value.bufferedMs

    /**
     * Reanuda Radio/Jam en una posición preparando el
     * reproductor si estaba parado, en idle o en error.
     */
    fun jamResumeAt(positionMs: Long) {
        val c = controller ?: return
        c.volume = 1f
        val index = c.currentMediaItemIndex
        if (c.playbackState == Player.STATE_IDLE ||
            c.playbackState == Player.STATE_ENDED
        ) {
            if (index >= 0) {
                c.seekTo(index, positionMs.coerceAtLeast(0L))
            }
            c.prepare()
        } else {
            c.seekTo(positionMs.coerceAtLeast(0L))
        }
        c.playWhenReady = true
        publishState()
    }

    /**
     * Avanza a la siguiente ya precargada como segundo item,
     * sin recargar: el servidor anunció esa pista y ExoPlayer
     * ya la preparó mientras sonaba la anterior. Solo si el
     * segundo item sigue siendo [expectedVideoId]; si no, no
     * se toca nada y el controlador Jam rearranca normal.
     */
    fun jamAdvanceToNext(
        expectedVideoId: String,
        positionMs: Long,
        playing: Boolean
    ) {
        val c = controller ?: return
        val nextIndex = c.currentMediaItemIndex + 1
        if (nextIndex !in 0 until c.mediaItemCount) return
        val nextSong = c.getMediaItemAt(nextIndex).mediaId
            .toLongOrNull()?.let { libraryById[it] } ?: return
        // La siguiente puede estar precargada como archivo local:
        // manda su id de sala, no el onlineVideoId que no trae.
        if (jamVideoIdAt(nextIndex, nextSong) != expectedVideoId) {
            return
        }
        c.volume = 1f
        _jamLocalFallbackVideoId.value = null
        setJamMode(true)
        c.seekTo(nextIndex, positionMs.coerceAtLeast(0L))
        if (c.playbackState == Player.STATE_IDLE ||
            c.playbackState == Player.STATE_ENDED
        ) {
            c.prepare()
        }
        c.playWhenReady = playing
        publishState()
    }

    /**
     * Sustituye lo que viene después de la canción actual sin
     * reiniciarla (cola de la sala actualizada).
     */
    fun replaceUpcomingSongs(
        songs: List<Song>,
        // Id de sala y respaldo online por canción entrante, en
        // el mismo orden (ver jamPlayQueue): la siguiente puede
        // entrar como archivo local precargado.
        jamIds: List<String?> = emptyList(),
        jamFallbacks: List<Song?> = emptyList()
    ) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) return
        registerKnownSongs(songs)
        val from = c.currentMediaItemIndex + 1
        if (from < c.mediaItemCount) {
            c.removeMediaItems(from, c.mediaItemCount)
        }
        if (songs.isNotEmpty()) {
            c.addMediaItems(from, songs.map { it.toMediaItem() })
        }
        // Identidad/respaldo: fuera lo que había desde `from`,
        // dentro lo nuevo en sus índices; la actual no se toca.
        jamIdentityByIndex =
            jamIdentityByIndex.filterKeys { it < from } +
                songs.indices.mapNotNull { offset ->
                    jamIds.getOrNull(offset)
                        ?.let { (from + offset) to it }
                }.toMap()
        jamLocalFallbackByIndex =
            jamLocalFallbackByIndex.filterKeys { it < from } +
                songs.indices.mapNotNull { offset ->
                    jamFallbacks.getOrNull(offset)
                        ?.let { (from + offset) to it }
                }.toMap()
        publishState()
    }

    /**
     * La pista Jam actual sonaba desde el archivo local y falló:
     * se cambia su item por el Song online de respaldo, en la
     * misma posición y con el mismo play/pausa (cuenta atrás
     * incluida), una sola vez. La identidad de sala no cambia,
     * así que el controlador sigue viendo su pista y no hay
     * salto ni marca de fallo. True si hubo respaldo que montar;
     * sin respaldo (o ya usado) devuelve false y manda el
     * camino de error de siempre. Solo hilo principal.
     */
    private fun jamFallbackToOnline(c: MediaController): Boolean {
        val index = c.currentMediaItemIndex
        if (index < 0) return false
        val fallback = jamLocalFallbackByIndex[index] ?: return false
        // Una sola vez: se retira antes de montar el online.
        jamLocalFallbackByIndex =
            jamLocalFallbackByIndex - index
        _jamLocalFallbackVideoId.value =
            jamIdentityByIndex[index] ?: fallback.onlineVideoId
        registerKnownSongs(listOf(fallback))
        val positionMs = c.currentPosition.coerceAtLeast(0L)
        val wasPlaying = c.playWhenReady
        c.replaceMediaItem(index, fallback.toMediaItem())
        c.seekTo(index, positionMs)
        c.prepare()
        c.playWhenReady = wasPlaying
        publishState()
        return true
    }

    /**
     * Restaura una cola en pausa (reanudar al abrir): deja la canción
     * indicada cargada y lista, sin sonar. Si el controlador aún no está
     * listo, queda pendiente y se aplica al conectar. Nunca pisa una
     * cola que ya tenga algo en reproducción.
     */
    fun restoreQueue(songs: List<Song>, startIndex: Int, startPositionMs: Long = 0L) {
        if (blockedByJamSession()) return
        if (songs.isEmpty() || startIndex !in songs.indices) return
        if (controller == null) {
            pendingRestore = Triple(songs, startIndex, startPositionMs)
            return
        }
        applyRestore(songs, startIndex, startPositionMs)
    }

    private fun applyRestore(songs: List<Song>, startIndex: Int, startPositionMs: Long = 0L) {
        val c = controller ?: return
        if (c.mediaItemCount > 0) return
        registerKnownSongs(songs)
        c.setMediaItems(
            songs.map { it.toMediaItem() },
            startIndex,
            startPositionMs.coerceAtLeast(0L)
        )
        c.prepare()
        c.playWhenReady = false
        publishState()
    }

    /** Añade una canción al final de la cola y la reproduce si nada suena. */
    fun enqueue(song: Song) {
        if (blockedByJamSession()) return
        val c = controller ?: return
        registerKnownSongs(listOf(song))
        c.addMediaItem(song.toMediaItem())
        if (c.mediaItemCount == 1) {
            c.prepare()
            c.playWhenReady = true
        }
        publishState()
    }

    /** Añade varias canciones al final de la cola (selección múltiple). v1.0.7. */
    /** Inserta una canción justo después de la actual ("reproducir siguiente"). */
    fun enqueueNext(song: Song) {
        if (blockedByJamSession()) return
        val c = controller ?: return
        registerKnownSongs(listOf(song))
        if (c.mediaItemCount == 0) {
            c.addMediaItem(song.toMediaItem())
            c.prepare()
            c.playWhenReady = true
        } else {
            c.addMediaItem(c.currentMediaItemIndex + 1, song.toMediaItem())
        }
        publishState()
    }

    fun enqueueAll(songs: List<Song>) {
        if (blockedByJamSession()) return
        if (songs.isEmpty()) return
        val c = controller ?: return
        registerKnownSongs(songs)
        val wasEmpty = c.mediaItemCount == 0
        c.addMediaItems(songs.map { it.toMediaItem() })
        if (wasEmpty) {
            c.prepare()
            c.playWhenReady = true
        }
        publishState()
    }

    private var pausedForOwnMic = false

    /** Punto 10: el micrófono de reconocimiento propio pausa la música
     *  mientras escucha; reanuda al cerrar solo si estaba sonando. */
    fun pauseForOwnMic() {
        MusicService.ownMicCapture = true
        // En sesion no se pausa el crudo: desincroniza la
        // sala. El reconocimiento puede oir la musica;
        // es el precio de no pelear con Party.
        if (jamMode) return
        val c = controller ?: return
        if (c.playWhenReady && !pausedForOwnMic) {
            pausedForOwnMic = true
            c.pause()
            publishState()
        }
    }

    fun resumeAfterOwnMic() {
        MusicService.ownMicCapture = false
        if (jamMode) {
            pausedForOwnMic = false
            return
        }
        val c = controller ?: return
        if (pausedForOwnMic) {
            pausedForOwnMic = false
            c.play()
            publishState()
        }
    }

    fun togglePlayPause() {
        // En Radio/Jam manda la sala, no este botón: quien
        // manda difunde play/pausa, el oyente pausa en su
        // teléfono o vuelve al directo. Nunca el crudo.
        if (jamMode) {
            jamRoomControl?.togglePlayPause()
            return
        }
        val c = controller ?: return
        // Fuera de sesión manda playWhenReady, no isPlaying:
        // bufferizando, «pausar» pausaba al revés (daba
        // play). El icono sigue isPlaying optimista de
        // publishState, preciso como la notificación.
        if (c.playWhenReady) {
            c.pause()
        } else {
            val current = currentSongFor(c)
            c.play()
            if (current != null) armMp2Watchdog(current)
        }
        publishState()
    }

    private fun currentSongFor(c: Player): Song? =
        c.currentMediaItem?.mediaId?.toLongOrNull()?.let { libraryById[it] }
            ?: _state.value.currentSong

    fun seekToNext() {
        if (jamMode) {
            jamRoomControl?.skipNext()
            return
        }
        val c = controller ?: return
        // Podcast: siguiente adelanta 30 s dentro del episodio.
        if (currentSongFor(c)?.isPodcastEpisode == true) {
            val duration = c.duration
            val target = c.currentPosition + 30_000L
            c.seekTo(if (duration > 0L) minOf(target, duration) else target)
            publishState()
            return
        }
        // Con fundido, el salto lo hace el servicio (segundo reproductor
        // y cruce de volúmenes); si no se pudo, salto normal.
        if (crossfadeEnabledCache && (skipFadeEnabledCache || djMixEnabledCache)) {
            sendCrossfadeCommand(MusicService.CMD_CROSSFADE_NEXT) {
                c.seekToNext()
                publishState()
            }
            return
        }
        c.seekToNext()
        publishState()
    }

    fun seekToPrevious() {
        if (jamMode) {
            jamRoomControl?.skipPrevious(direct = false)
            return
        }
        val c = controller ?: return
        // Podcast: anterior retrocede 15 s dentro del episodio.
        if (currentSongFor(c)?.isPodcastEpisode == true) {
            c.seekTo(maxOf(0L, c.currentPosition - 15_000L))
            publishState()
            return
        }
        // Convención habitual: si lleva más de 3 s, volver al inicio
        if (c.currentPosition > 3_000) {
            c.seekTo(0L)
            publishState()
            return
        }
        if (crossfadeEnabledCache && (skipFadeEnabledCache || djMixEnabledCache)) {
            sendCrossfadeCommand(MusicService.CMD_CROSSFADE_PREV) {
                c.seekToPrevious()
                publishState()
            }
            return
        }
        c.seekToPrevious()
        publishState()
    }

    /** Anterior directo, sin la regla de los 3 segundos (gesto de la isla).
     *  OJO: no se puede usar controller.seekToPrevious() porque ExoPlayer
     *  trae la regla de los 3 s implementada DENTRO y reiniciaría igual:
     *  se salta directo al índice anterior. */
    fun seekToPreviousSong() {
        if (jamMode) {
            jamRoomControl?.skipPrevious(direct = true)
            return
        }
        val c = controller ?: return
        // Anterior de verdad: con aleatorio es la anterior del orden
        // aleatorio (timeline), no currentIndex-1.
        fun goPrevious() {
            val timeline = c.currentTimeline
            val prevIndex = if (timeline.windowCount > 0) {
                timeline.getPreviousWindowIndex(
                    c.currentMediaItemIndex,
                    if (c.repeatMode == Player.REPEAT_MODE_ALL) {
                        Player.REPEAT_MODE_ALL
                    } else {
                        Player.REPEAT_MODE_OFF
                    },
                    c.shuffleModeEnabled
                )
            } else C.INDEX_UNSET
            if (prevIndex != C.INDEX_UNSET &&
                prevIndex != c.currentMediaItemIndex
            ) {
                c.seekTo(prevIndex, 0L)
            } else {
                c.seekTo(0L)
            }
            publishState()
        }
        if (crossfadeEnabledCache && (skipFadeEnabledCache || djMixEnabledCache)) {
            sendCrossfadeCommand(MusicService.CMD_CROSSFADE_PREV) { goPrevious() }
            return
        }
        goPrevious()
    }

    /**
     * Enciende o apaga la Sesión DJ infinita. Ya NO manda ningún comando
     * al servicio: el flag es el único canal — el servicio lo colecciona
     * y arranca/para el motor, y la tarjeta lo colecciona para mostrarse.
     * La cola la pone el cliente con playDjQueue, así el arranque no
     * depende de que un comando llegue al servicio.
     */
    fun setEndlessDj(enabled: Boolean) {
        if (enabled && blockedByJamSession()) return
        setEndlessDjActive(enabled)
    }

    /** Cola de Sesión DJ que llegó antes que el controlador (igual que pendingRestore). */
    private var pendingDjQueue: List<Song>? = null

    /**
     * Pone la cola de la Sesión DJ y la reproduce. Si el controlador aún
     * no está conectado (recién instalada), la cola queda pendiente y se
     * aplica al conectar. La parada programada se cancela y el repeat se
     * apaga: la sesión es infinita por relleno, no por repetir la cola.
     * El flag de sesión NO se toca aquí: lo pone quien arranca la sesión.
     */
    fun playDjQueue(songs: List<Song>) {
        if (blockedByJamSession()) return
        if (songs.isEmpty()) return
        if (controller == null) {
            pendingDjQueue = songs
            return
        }
        applyDjQueue(songs)
    }

    private fun applyDjQueue(songs: List<Song>) {
        if (jamMode) return
        val c = controller ?: return
        _stopMode.value = null
        failedOnlineIndices.clear()
        registerKnownSongs(songs)
        val items = songs.map { it.toMediaItem() }
        c.setMediaItems(items, 0, 0L)
        c.shuffleModeEnabled = false
        c.repeatMode = Player.REPEAT_MODE_OFF
        c.prepare()
        c.playWhenReady = true
        publishState()
    }

    /**
     * Pide al servicio un fundido hacia la siguiente/anterior canción.
     * Si el servicio dice que no (sin fundido, sin siguiente, parada
     * programada...), corre el [onFallback] con el salto normal.
     */
    private fun sendCrossfadeCommand(action: String, onFallback: () -> Unit) {
        val c = controller ?: return
        scope.launch {
            val ok = try {
                val result = c.sendCustomCommand(
                    SessionCommand(action, Bundle.EMPTY), Bundle.EMPTY
                ).await()
                result.resultCode == SessionResult.RESULT_SUCCESS
            } catch (_: Exception) {
                false
            }
            if (!ok) onFallback()
        }
    }

    fun seekTo(positionMs: Long) {
        // En Radio/Jam el seek de la UI (Now Playing) lo
        // resuelve la sala en el origen: quien manda lo
        // difunde por la puerta, el oyente no se mueve del
        // directo (aviso). Ya no se toca el crudo ni se deja
        // para que el tick lo corrija tarde; los seeks
        // internos del controlador Jam van por
        // jamSeekTo/jamResumeAt, no por aquí.
        if (jamMode) {
            val control = jamRoomControl
            control?.seek(positionMs)
            if (control?.controlsRoom == true) {
                // Optimista solo quien manda: su eco confirma.
                _state.value = _state.value.copy(
                    positionMs = positionMs
                )
            }
            return
        }
        controller?.seekTo(positionMs)
        _state.value = _state.value.copy(positionMs = positionMs)
    }

    /**
     * Índice de la cola tocado desde fuera de la sala
     * (seekTo(index) de un controlador externo): se traduce
     * al id de la sala de ese índice y lo resuelve el mando.
     * True si había sesión y el control quedó en la sala.
     */
    fun routeJamExternalIndex(index: Int): Boolean {
        if (!jamMode) return false
        val videoId = jamVideoIdAt(
            index, songAtTimelineIndex(index)
        )
        jamRoomControl?.playTrack(videoId)
        return true
    }

    /**
     * Posición en vivo del reproductor, sin esperar al ticker de 500 ms.
     * La usa la pantalla de letras para que la línea activa no vaya por
     * detrás del audio. Sin controlador, cae a la última posición
     * conocida del estado.
     */
    fun currentPositionMs(): Long =
        controller?.currentPosition?.coerceAtLeast(0) ?: _state.value.positionMs

    /** Salta directamente a un elemento de la cola. */
    fun playAt(index: Int) {
        // Tocar la cola en el Now Playing durante la sesión
        // es control externo: quien manda pone esa canción
        // ahora en la sala; el oyente no salta.
        if (jamMode) {
            routeJamExternalIndex(index)
            return
        }
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) {
            val target = songAtTimelineIndex(index)
            target?.onlineVideoId?.let { videoId ->
                com.aural.player.youtube.YouTubeStreamResolver
                    .notePlaybackIntent(videoId, "foreground")
            }
            c.seekTo(index, 0L)
            c.playWhenReady = true
            if (target != null) armMp2Watchdog(target)
        }
        publishState()
    }

    /**
     * Resuelve el [Song] de un índice del timeline de Media3 (o null si ese
     * item no está en la biblioteca). Misma resolución que [publishState]:
     * UN SOLO espacio de índices en toda la app (el del timeline), sin
     * mezclar con listas filtradas.
     */
    fun songAtTimelineIndex(index: Int): Song? {
        val c = controller ?: return null
        if (index !in 0 until c.mediaItemCount) return null
        return c.getMediaItemAt(index).mediaId.toLongOrNull()?.let { libraryById[it] }
    }

    /** Elimina un elemento de la cola. */
    fun removeFromQueue(index: Int) {
        removeFromQueueReturning(index)
    }

    /**
     * Elimina de la cola local y devuelve la canción
     * quitada para poder deshacer. En sesión devuelve
     * null: la cola es de la sala y manda el servidor.
     */
    fun removeFromQueueReturning(index: Int): Song? {
        if (jamMode) return null
        val c = controller ?: return null
        if (index !in 0 until c.mediaItemCount) return null
        val removed = songAtTimelineIndex(index)
        c.removeMediaItem(index)
        publishState()
        return removed
    }

    /** Reinserta en la cola local en su índice (deshacer). */
    fun insertIntoQueue(index: Int, song: Song) {
        if (jamMode) return
        val c = controller ?: return
        registerKnownSongs(listOf(song))
        c.addMediaItem(
            index.coerceIn(0, c.mediaItemCount),
            song.toMediaItem()
        )
        if (c.mediaItemCount == 1) {
            c.prepare()
            c.playWhenReady = true
        }
        publishState()
    }

    /**
     * Quita de la cola todas las canciones indicadas (por id). Si la que
     * suena está entre ellas, ExoPlayer avanza sola a la siguiente.
     * v1.0.9 (eliminar canciones).
     */
    fun removeSongsFromQueue(songIds: Set<Long>) {
        // La cola en sesión es de la sala (y su segundo
        // item es la precarga): fuera no se edita.
        if (jamMode) return
        val c = controller ?: return
        if (songIds.isEmpty() || c.mediaItemCount == 0) return
        // Índices descendentes para que no se muevan al borrar.
        val indices = (c.mediaItemCount - 1 downTo 0).filter { i ->
            c.getMediaItemAt(i).mediaId.toLongOrNull() in songIds
        }
        indices.forEach { c.removeMediaItem(it) }
        publishState()
    }

    /** Mueve un elemento dentro de la cola (para reordenar por arrastre). */
    fun moveInQueue(fromIndex: Int, toIndex: Int) {
        // La cola en sesión es de la sala (y su segundo
        // item es la precarga): fuera no se edita.
        if (jamMode) return
        val c = controller ?: return
        if (fromIndex in 0 until c.mediaItemCount &&
            toIndex in 0 until c.mediaItemCount && fromIndex != toIndex
        ) {
            c.moveMediaItem(fromIndex, toIndex)
        }
        publishState()
    }

    fun setPlaybackSpeed(speed: Float) {
        // En sesión la velocidad la manda el directo.
        if (jamMode) return
        controller?.setPlaybackSpeed(speed)
        publishState()
    }

    /**
     * Micro-velocidad de sincronía Jam (solo en sesión,
     * 0,98-1,02): corrige deriva pequeña sin saltos.
     * Media3 mantiene el tono (Sonic), así que ±1 % no se
     * oye como cambio de velocidad. La llama el puente en
     * Main; fuera de sesión no hace nada.
     */
    fun jamSetSyncSpeed(speed: Float) {
        if (!jamMode) return
        controller?.setPlaybackSpeed(
            speed.coerceIn(0.98f, 1.02f)
        )
    }

    /** Velocidad normal al entrar/salir de sesión. Main. */
    fun resetPlaybackSpeed() {
        controller?.setPlaybackSpeed(1f)
    }

    fun toggleShuffle() {
        if (jamMode) return
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
        publishState()
    }

    /** Cicla: sin repetir → repetir todo → repetir uno. */
    fun cycleRepeatMode() {
        if (jamMode) return
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        publishState()
    }

    /**
     * Ciclo único del botón de modo de Now Playing:
     * sin repetir → repetir todo → repetir uno → aleatorio → sin repetir.
     * El aleatorio activa la mezcla CON repetir todo (bucle), para que la
     * música no se detenga al terminar la cola.
     */
    fun cyclePlayMode() {
        // También cubre el botón repetir de la notificación.
        if (jamMode) return
        val c = controller ?: return
        when {
            c.shuffleModeEnabled -> {
                c.shuffleModeEnabled = false
                c.repeatMode = Player.REPEAT_MODE_OFF
            }
            c.repeatMode == Player.REPEAT_MODE_OFF ->
                c.repeatMode = Player.REPEAT_MODE_ALL
            c.repeatMode == Player.REPEAT_MODE_ALL ->
                c.repeatMode = Player.REPEAT_MODE_ONE
            else -> {
                c.repeatMode = Player.REPEAT_MODE_ALL
                c.shuffleModeEnabled = true
            }
        }
        publishState()
    }

    fun stop() {
        _stopMode.value = null
        // Dejar de reproducir dentro de la lista apaga la sesión infinita.
        setEndlessDj(false)
        flushTracking()
        if (jamMode) {
            jamRoomControl?.playPause(false)
            return
        }
        controller?.stop()
        publishState()
    }

    fun release() {
        flushTracking()
        stopTicker()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
    }

    // ----------------------------- Internos -----------------------------

    /** Publica el estado derivado del reproductor en el StateFlow. */
    private fun publishState() {
        val c = controller ?: return
        // La cola solo se reconstruye cuando cambia el timeline: en
        // cada evento (play/pausa, seek, cambio de pista) los ids son
        // los mismos y se reutiliza la lista anterior — misma instancia,
        // así los coleccionistas que solo leen la cola no recomponen.
        val ids = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).mediaId }
        val items = if (ids == cachedQueueIds) {
            cachedQueue
        } else {
            val rebuilt = ids.mapNotNull { id ->
                id.toLongOrNull()?.let { libraryById[it] }
            }
            cachedQueueIds = ids
            cachedQueue = rebuilt
            cachedQueueIdsLong = rebuilt.map { it.id }
            rebuilt
        }
        val current = c.currentMediaItem?.mediaId?.toLongOrNull()?.let { libraryById[it] }
        val curIdx = c.currentMediaItemIndex
        // Vecinos del carrusel de portada: con aleatorio activado siguen el
        // orden aleatorio del timeline; con aleatorio desactivado son
        // currentIndex±1. Con repetir-todo hay wrap en los extremos,
        // igual que al avanzar solo o con el botón siguiente (antes el
        // carrusel se quedaba sin vecina justo donde la reproducción
        // sí envolvía). Repetir-una no envuelve el carrusel.
        val timeline = c.currentTimeline
        val shuffle = c.shuffleModeEnabled
        val neighborRepeat = if (c.repeatMode == Player.REPEAT_MODE_ALL) {
            Player.REPEAT_MODE_ALL
        } else {
            Player.REPEAT_MODE_OFF
        }
        val prevNeighbor = if (curIdx >= 0 && timeline.windowCount > 0) {
            timeline.getPreviousWindowIndex(curIdx, neighborRepeat, shuffle)
        } else C.INDEX_UNSET
        val nextNeighbor = if (curIdx >= 0 && timeline.windowCount > 0) {
            timeline.getNextWindowIndex(curIdx, neighborRepeat, shuffle)
        } else C.INDEX_UNSET
        // Orden de reproducción para la hoja de la cola: con aleatorio
        // es el recorrido del orden aleatorio, no el del timeline.
        val queueOrder = if (timeline.windowCount == 0) {
            emptyList()
        } else if (!shuffle) {
            (0 until timeline.windowCount).toList()
        } else {
            val order = ArrayList<Int>(timeline.windowCount)
            var idx = timeline.getFirstWindowIndex(true)
            while (idx != C.INDEX_UNSET && idx !in order &&
                order.size < timeline.windowCount
            ) {
                order += idx
                idx = timeline.getNextWindowIndex(
                    idx, Player.REPEAT_MODE_OFF, true
                )
            }
            // Red de seguridad: si el recorrido no cubre todo, se
            // completa con los que falten en orden de timeline.
            if (order.size < timeline.windowCount) {
                for (i in 0 until timeline.windowCount) {
                    if (i !in order) order += i
                }
            }
            order
        }
        val nextJamSong = if (curIdx + 1 in 0 until c.mediaItemCount) {
            c.getMediaItemAt(curIdx + 1).mediaId.toLongOrNull()
                ?.let { libraryById[it] }
        } else {
            null
        }
        _jamSnapshot.value = JamPlayerSnapshot(
            positionMs = c.currentPosition.coerceAtLeast(0L),
            updatedAtMs = android.os.SystemClock.elapsedRealtime(),
            bufferedMs = c.bufferedPosition.coerceAtLeast(0L),
            playWhenReady = c.playWhenReady,
            isPlaying = c.isPlaying,
            playbackSpeed = c.playbackParameters.speed,
            isBuffering = c.playbackState == Player.STATE_BUFFERING,
            playbackState = c.playbackState,
            // Id de la sala aunque la pista suene en local: sin
            // esto el controlador no reconoce su propia pista.
            currentVideoId = jamVideoIdAt(curIdx, current),
            nextVideoId = jamVideoIdAt(curIdx + 1, nextJamSong)
        )
        _state.value = _state.value.copy(
            currentSong = current,
            // isPlaying optimista: quiere sonar y está
            // cargando cuenta como sonando para el icono,
            // igual que la notificación; isBuffering sigue
            // diciendo la carga por su lado.
            isPlaying = c.isPlaying ||
                (c.playWhenReady &&
                    c.playbackState ==
                    Player.STATE_BUFFERING),
            isBuffering = c.playbackState == Player.STATE_BUFFERING,
            streamBitrateKbps = current?.takeIf { it.isOnline }
                ?.onlineVideoId?.let { videoId ->
                com.aural.player.youtube.YouTubeStreamResolver.streamBitrateKbps(videoId)
            } ?: current?.takeIf { !it.isOnline }?.streamBitrateKbps,
            streamFormatLabel = current?.takeIf { it.isOnline }
                ?.onlineVideoId?.let { videoId ->
                com.aural.player.youtube.YouTubeStreamResolver
                    .streamFormatLabel(videoId)
            },
            streamSaverForced = current?.takeIf { it.isOnline }
                ?.onlineVideoId?.let { videoId ->
                com.aural.player.youtube.YouTubeStreamResolver.streamSaverForced(videoId)
            } ?: false,
            connectionLevel = connectionLevelFor(c, current),
            isPodcastEpisode = current?.isPodcastEpisode == true,
            durationMs = if (current != null) current.durationMs.coerceAtLeast(c.duration.coerceAtLeast(0)) else 0L,
            queue = items,
            currentIndex = curIdx,
            shuffleEnabled = shuffle,
            playbackSpeed = c.playbackParameters.speed,
            repeatMode = when (c.repeatMode) {
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                else -> RepeatMode.OFF
            },
            prevNeighborIndex = prevNeighbor,
            nextNeighborIndex = nextNeighbor,
            queueOrderIndices = queueOrder
        )
        // Cierre del fundido visual pendiente de retirar: en cuanto la
        // actual ya es la entrante, la capa sobra. El estado ya se
        // publicó arriba, así que el carrusel y la retirada llegan en
        // la misma recomposición, sin flash de la portada saliente.
        val pendingFade = _crossfadeVisual.value
        if (pendingFade != null &&
            crossfadeVisualPendingFinishFadeId == pendingFade.fadeId &&
            pendingFade.toSongId != null &&
            current?.id == pendingFade.toSongId
        ) {
            clearCrossfadeVisual()
        }
        // Guardar última reproducción (solo cuando cambia la canción o la cola,
        // para no escribir en cada evento del reproductor).
        if (current != null && items.isNotEmpty()) {
            val snapshot = current.id to cachedQueueIdsLong
            if (snapshot != lastSavedPlayback) {
                lastSavedPlayback = snapshot
                ioScope.launch {
                    try {
                        settings.setLastPlayback(current.id, cachedQueueIdsLong)
                    } catch (e: Exception) {
                        // No bloquear la reproducción si falla el guardado
                    }
                }
            }
        }
    }

    /** Nivel de conexión de la pista online actual desde la
     *  velocidad medida por el resolver. Sin muestra de esa
     *  pista: null (la pill no se muestra). Con rebuffer real
     *  activo, el nivel cae a Lenta/Muy lenta. */
    private fun connectionLevelFor(player: Player, current: Song?): ConnectionLevel? {
        val videoId = current?.onlineVideoId ?: return null
        val kbps = com.aural.player.youtube.YouTubeStreamResolver
            .connectionKbps(videoId) ?: return null
        val rebuffering = player.playbackState == Player.STATE_BUFFERING &&
            player.currentPosition > 3_000L
        return when {
            rebuffering -> if (kbps < 80) ConnectionLevel.MUY_LENTA else ConnectionLevel.LENTA
            kbps < 80 -> ConnectionLevel.MUY_LENTA
            kbps <= 200 -> ConnectionLevel.LENTA
            kbps <= 500 -> ConnectionLevel.REGULAR
            else -> ConnectionLevel.BUENA
        }
    }

    /** Actualiza la posición cada 500 ms mientras suena. */
    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (true) {
                controller?.let {
                    // Actual y siguiente desde el controlador,
                    // no desde _state: si el reproductor avanzó
                    // solo a la precargada, la foto lo refleja
                    // ya y el controlador Jam no rearranca.
                    val idx = it.currentMediaItemIndex
                    fun videoIdAt(i: Int): String? =
                        if (i in 0 until it.mediaItemCount) {
                            // Id de la sala si la pista suena en
                            // local; si no, su onlineVideoId.
                            jamVideoIdAt(
                                i,
                                it.getMediaItemAt(i).mediaId
                                    .toLongOrNull()
                                    ?.let { id -> libraryById[id] }
                            )
                        } else {
                            null
                        }
                    _jamSnapshot.value = JamPlayerSnapshot(
                        positionMs = it.currentPosition.coerceAtLeast(0L),
                        updatedAtMs = android.os.SystemClock.elapsedRealtime(),
                        bufferedMs = it.bufferedPosition.coerceAtLeast(0L),
                        playWhenReady = it.playWhenReady,
                        isPlaying = it.isPlaying,
                        playbackSpeed =
                            it.playbackParameters.speed,
                        isBuffering =
                            it.playbackState == Player.STATE_BUFFERING,
                        playbackState = it.playbackState,
                        currentVideoId = videoIdAt(idx),
                        nextVideoId = videoIdAt(idx + 1)
                    )
                    _state.value = _state.value.copy(
                        positionMs = it.currentPosition.coerceAtLeast(0),
                        durationMs = if (_state.value.durationMs <= 0) it.duration.coerceAtLeast(0)
                        else _state.value.durationMs,
                        connectionLevel = connectionLevelFor(it, _state.value.currentSong)
                    )
                    maybeDowngradeToSaver(it)
                }
                // Registro de escucha: 500 ms más para la canción actual.
                try {
                    val current = _state.value.currentSong
                    // Radio y podcasts fuera de las estadísticas de canciones.
                    if (current != null && !current.isRadioStation &&
                        !current.isPodcastEpisode
                    ) {
                        if (current.id != lastTrackedId) {
                            flushTracking()
                            lastTrackedId = current.id
                        }
                        val prev = trackedMillis[current.id]
                        val meta = customMetadataCache[current.id]
                        val title = meta?.first?.ifBlank { current.title }
                            ?: current.title
                        val artist = meta?.second?.ifBlank { current.artist }
                            ?: current.artist
                        val album = meta?.third?.ifBlank { current.album }
                            ?: current.album
                        trackedMillis[current.id] = TrackedListen(
                            title, artist, album,
                            (prev?.millis ?: 0L) + 500L,
                            prev?.hour ?: java.util.Calendar.getInstance()
                                .get(java.util.Calendar.HOUR_OF_DAY)
                        )
                        tickerTickCount++
                        if (tickerTickCount >= 120) {
                            tickerTickCount = 0
                            flushTracking()
                        }
                    }
                } catch (e: Exception) {
                    // El registro nunca debe romper el ticker
                }
                delay(500)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    /** Dibuja el signo de música sobre fondo neutro y lo devuelve como PNG. */
    private fun renderDefaultCover(): ByteArray {
        val size = 512
        val bitmap = android.graphics.Bitmap.createBitmap(
            size, size, android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.parseColor("#333333"))
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            style = android.graphics.Paint.Style.FILL
            isAntiAlias = true
        }
        // Cabeza de la nota (elipse inclinada)
        canvas.save()
        canvas.rotate(-20f, 190f, 380f)
        canvas.drawOval(android.graphics.RectF(120f, 330f, 260f, 430f), paint)
        canvas.restore()
        // Tallo
        canvas.drawRect(android.graphics.RectF(240f, 110f, 275f, 380f), paint)
        // Bandera
        val flag = android.graphics.Path().apply {
            moveTo(275f, 110f)
            cubicTo(360f, 120f, 400f, 160f, 385f, 230f)
            cubicTo(360f, 190f, 320f, 175f, 275f, 190f)
            close()
        }
        canvas.drawPath(flag, paint)
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        return stream.toByteArray()
    }

    private fun warnDisguisedMp2() {
        _message.value =
            "Este archivo está en formato MP2 aunque se llame .mp3; " +
                "conviértelo a MP3 para escucharlo"
    }

    /**
     * MP2 disfrazado de MP3: la pista intenta sonar primero
     * y solo si no avanza se mira la cabecera. Caso
     * verificado: MediaStore sí indexa el archivo y conoce
     * su duración; en algunos teléfonos la cadena de
     * reproducción se queda muda ante Layer II, pero otros
     * sí lo decodifican, así que bloquear por la cabecera
     * castigaba canciones que sí podían sonar.
     */
    /**
     * Vigilante de arranque: la pista local intenta sonar sin
     * compuerta previa (hay teléfonos que sí decodifican Layer
     * II). Si a los ~2,5 s en playWhenReady la posición no
     * avanzó, recién entonces se mira la cabecera.
     */
    private fun armMp2Watchdog(song: Song) {
        if (song.isOnlineStream || song.isPodcastEpisode || song.isRadioStation) return
        if (mp2DisguisedById[song.id] == false) return
        mp2WatchdogJob?.cancel()
        val startPos = controller?.currentPosition?.coerceAtLeast(0) ?: 0L
        mp2WatchdogJob = scope.launch {
            delay(2500)
            val c = controller ?: return@launch
            if (!c.playWhenReady) return@launch
            if (currentSongFor(c)?.id != song.id) return@launch
            val pos = c.currentPosition.coerceAtLeast(0)
            if (pos > startPos + 200 || pos > 1000) {
                // Suena: este teléfono lo decodifica y punto.
                mp2DisguisedById[song.id] = false
                return@launch
            }
            checkMp2AfterStall(song)
        }
    }

    /**
     * Tras un arranque sin avance (o un error del reproductor):
     * si la cabecera confirma MP2, pausa y aviso; si no, se
     * trata como un error local normal, sin aviso MP2.
     */
    private fun checkMp2AfterStall(song: Song) {
        if (song.isOnlineStream || song.isPodcastEpisode || song.isRadioStation) return
        when (mp2DisguisedById[song.id]) {
            true -> pauseForDisguisedMp2(song)
            false -> Unit
            null -> scope.launch {
                val disguised = withContext(Dispatchers.IO) {
                    isMp2DisguisedAsMp3(song)
                }
                mp2DisguisedById[song.id] = disguised
                if (disguised) pauseForDisguisedMp2(song)
            }
        }
    }

    private fun pauseForDisguisedMp2(song: Song) {
        val c = controller ?: return
        if (currentSongFor(c)?.id != song.id) return
        // En Radio/Jam un MP2 local que no avanza no pausa la
        // sala ni se vuelve pausa local: cae a online una vez,
        // como cualquier fallo del archivo.
        if (jamMode && jamFallbackToOnline(c)) return
        c.playWhenReady = false
        c.pause()
        warnDisguisedMp2()
        publishState()
    }

    private fun isMp2DisguisedAsMp3(song: Song): Boolean {
        return try {
            val uri = android.net.Uri.parse(song.uri)
            val displayName = queryDisplayName(uri)
                ?: uri.lastPathSegment
                ?: song.uri
            if (!displayName.lowercase().endsWith(".mp3")) return false
            val input = context.contentResolver.openInputStream(uri) ?: return false
            input.use { stream ->
                // Saltar la etiqueta ID3 completa: con una portada
                // grande puede pasar de 256 KB y esconder el frame.
                val head = ByteArray(10)
                var headRead = 0
                while (headRead < head.size) {
                    val read = stream.read(head, headRead, head.size - headRead)
                    if (read <= 0) break
                    headRead += read
                }
                var prefix = head.copyOf(headRead)
                if (headRead >= 10 && head[0] == 'I'.code.toByte() &&
                    head[1] == 'D'.code.toByte() &&
                    head[2] == '3'.code.toByte()
                ) {
                    val tagSize = ((head[6].toInt() and 0x7F) shl 21) or
                        ((head[7].toInt() and 0x7F) shl 14) or
                        ((head[8].toInt() and 0x7F) shl 7) or
                        (head[9].toInt() and 0x7F)
                    var toSkip = tagSize.toLong() +
                        if ((head[5].toInt() and 0x10) != 0) 10L else 0L
                    while (toSkip > 0) {
                        val skipped = stream.skip(toSkip)
                        if (skipped <= 0) break
                        toSkip -= skipped
                    }
                    prefix = ByteArray(0)
                }
                val bytes = ByteArray(prefix.size + 256 * 1024)
                prefix.copyInto(bytes)
                var total = prefix.size
                while (total < bytes.size) {
                    val read = stream.read(bytes, total, bytes.size - total)
                    if (read <= 0) break
                    total += read
                }
                firstMpegLayerIsMp2(bytes, total)
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun queryDisplayName(uri: android.net.Uri): String? {
        if (uri.scheme != "content") return null
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.MediaStore.Audio.Media.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * MP2 solo si DOS frames consecutivos consistentes lo
     * confirman: con el primer candidato se calcula el tamaño
     * del frame y se exige otro sync válido (misma versión,
     * capa y frecuencia) en el offset exacto siguiente. Sin
     * esa confirmación se sigue escaneando: así los syncs
     * falsos dentro de portadas y etiquetas rotas no cuentan.
     */
    private fun firstMpegLayerIsMp2(bytes: ByteArray, total: Int): Boolean {
        if (total < 4) return false
        var offset = 0
        if (total >= 10 && bytes[0] == 'I'.code.toByte() &&
            bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte()
        ) {
            val size = ((bytes[6].toInt() and 0x7F) shl 21) or
                ((bytes[7].toInt() and 0x7F) shl 14) or
                ((bytes[8].toInt() and 0x7F) shl 7) or
                (bytes[9].toInt() and 0x7F)
            offset = 10 + size + if ((bytes[5].toInt() and 0x10) != 0) 10 else 0
        }
        var i = offset.coerceAtLeast(0)
        while (i + 3 < total) {
            val header = mpegHeaderAt(bytes, i, total)
            if (header != null) {
                val second = mpegHeaderAt(bytes, i + header.frameLength, total)
                if (second != null &&
                    second.version == header.version &&
                    second.layer == header.layer &&
                    second.sampleIndex == header.sampleIndex
                ) {
                    // Bits de capa MPEG: 10 = Layer II (MP2).
                    return header.layer == 2
                }
            }
            i++
        }
        return false
    }

    private data class MpegHeader(
        val version: Int,
        val layer: Int,
        val sampleIndex: Int,
        val frameLength: Int
    )

    private fun mpegHeaderAt(bytes: ByteArray, i: Int, total: Int): MpegHeader? {
        if (i + 3 >= total) return null
        val b0 = bytes[i].toInt() and 0xFF
        val b1 = bytes[i + 1].toInt() and 0xFF
        if (b0 != 0xFF || (b1 and 0xE0) != 0xE0) return null
        val version = (b1 shr 3) and 0x03
        val layer = (b1 shr 1) and 0x03
        val bitrateIndex = (bytes[i + 2].toInt() shr 4) and 0x0F
        val sampleIndex = (bytes[i + 2].toInt() shr 2) and 0x03
        val padding = (bytes[i + 2].toInt() shr 1) and 0x01
        if (version == 1 || layer == 0 || bitrateIndex == 0 ||
            bitrateIndex == 15 || sampleIndex == 3
        ) return null
        val bitrate = mpegBitrateKbps(version, layer, bitrateIndex)
        val sampleRate = mpegSampleRate(version, sampleIndex)
        if (bitrate <= 0 || sampleRate <= 0) return null
        val frameLength = when (layer) {
            3 -> ((12 * bitrate * 1000 / sampleRate) + padding) * 4
            2 -> 144 * bitrate * 1000 / sampleRate + padding
            else -> if (version == 3) {
                144 * bitrate * 1000 / sampleRate + padding
            } else {
                72 * bitrate * 1000 / sampleRate + padding
            }
        }
        if (frameLength < 4) return null
        return MpegHeader(version, layer, sampleIndex, frameLength)
    }

    private fun mpegBitrateKbps(version: Int, layer: Int, index: Int): Int {
        val table = when {
            version == 3 && layer == 3 -> intArrayOf(
                0, 32, 64, 96, 128, 160, 192, 224, 256, 288, 320, 352, 384, 416, 448
            )
            version == 3 && layer == 2 -> intArrayOf(
                0, 32, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 384
            )
            version == 3 -> intArrayOf(
                0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320
            )
            layer == 3 -> intArrayOf(
                0, 32, 48, 56, 64, 80, 96, 112, 128, 144, 160, 176, 192, 224, 256
            )
            else -> intArrayOf(
                0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160
            )
        }
        return table.getOrElse(index) { 0 }
    }

    private fun mpegSampleRate(version: Int, index: Int): Int = when (version) {
        3 -> intArrayOf(44100, 48000, 32000)[index]
        2 -> intArrayOf(22050, 24000, 16000)[index]
        0 -> intArrayOf(11025, 12000, 8000)[index]
        else -> 0
    }

    /** Convierte una canción en MediaItem con metadatos para la notificación. */
    private fun Song.toMediaItem(): MediaItem {
        val meta = customMetadataCache[id]
        val displayTitle = meta?.first?.ifBlank { title } ?: title
        val displayArtist = meta?.second?.ifBlank { artist } ?: artist
        val displayAlbum = meta?.third?.ifBlank { album } ?: album
        val artworkUri = customCoversCache[id] ?: albumArtUri

        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(displayTitle)
            .setArtist(displayArtist)
            .setAlbumTitle(displayAlbum)
        if (!artworkUri.isNullOrBlank()) {
            metadataBuilder.setArtworkUri(android.net.Uri.parse(artworkUri))
        } else {
            // Sin portada: el signo de música como arte directo
            metadataBuilder.setArtworkData(defaultCoverBytes)
        }
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }
}
