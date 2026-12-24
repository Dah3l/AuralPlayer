// Servicio de reproducción en segundo plano basado en Media3
package com.aural.player.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlayerId
import androidx.media3.exoplayer.source.LoadEventInfo
import androidx.media3.exoplayer.source.MediaLoadData
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.exoplayer.source.TrackGroupArray
import androidx.media3.exoplayer.trackselection.ExoTrackSelection
import androidx.media3.exoplayer.upstream.Allocator
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.aural.player.AuralApp
import com.aural.player.AuralMainActivity
import com.aural.player.R
import com.aural.player.data.MusicRepository
import com.aural.player.ui.island.IslandOverlayContent
import com.aural.player.ui.theme.AppTheme
import com.aural.player.ui.theme.AuralTheme
import com.aural.player.ui.island.QuickAction
import com.aural.player.youtube.StreamingFormatPreference
import com.aural.player.youtube.YouTubeStreamResolver
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * MediaSessionService que mantiene la reproducción activa cuando la app
 * pasa a segundo plano, publica una notificación multimedia propia y
 * expone los controles a auriculares y dispositivos Bluetooth.
 *
 * v1.0.7: notificación propia con botones personalizados — anterior,
 * play/pausa, siguiente (estándar de Media3) + favorita y rotación del
 * modo de repetición. La barra de progreso arrastrable la dibuja el
 * sistema desde la MediaSession (duración + posición/velocidad +
 * ACTION_SEEK_TO que publica Media3); no es un RemoteViews.
 */
@UnstableApi
class MusicService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** Listener que (re)inicializa el ecualizador cuando ExoPlayer crea su sesión de audio. */
    private var eqSessionListener: androidx.media3.common.Player.Listener? = null
    private var lastEqSessionId: Int = 0

    // ------------------------- Fundido entre canciones -------------------------
    // Segundo reproductor para el crossfade: mientras el principal apaga la
    // canción que termina, este enciende la siguiente y se cruzan los
    // volúmenes. Al terminar el fundido intercambian los papeles
    // (MediaSession.setPlayer) y el que era principal queda de reserva.
    private var fadePlayer: androidx.media3.exoplayer.ExoPlayer? = null

    /**
     * Envoltorio de sesión por reproductor crudo (parte 2):
     * la MediaSession ve el wrapper, que en Radio/Jam
     * intercepta los comandos de controladores externos
     * (notificación, auriculares, sistema) y los resuelve
     * en la sala según el rol, sin tocar el crudo. Fuera de
     * sesión, y para el controlador propio de la app (que
     * ya enruta en PlaybackManager y es el camino interno
     * del puente Jam), delega todo tal cual: el camino
     * normal no cambia. Un wrapper por ExoPlayer, reutilizado
     * al intercambiar principal/reserva en el fundido.
     */
    private val sessionWrappers =
        java.util.WeakHashMap<ExoPlayer, JamRoomForwardingPlayer>()

    private fun wrapperFor(
        raw: ExoPlayer
    ): JamRoomForwardingPlayer =
        sessionWrappers.getOrPut(raw) {
            JamRoomForwardingPlayer(raw)
        }

    /** Reproductor crudo que hoy manda en la sesión. */
    private fun sessionRawPlayer(): ExoPlayer? =
        when (val player = mediaSession?.player) {
            is JamRoomForwardingPlayer ->
                player.wrappedPlayer as? ExoPlayer
            else -> player as? ExoPlayer
        }

    private fun isSessionPlayer(owner: Player): Boolean =
        owner === sessionRawPlayer()
    private var fadeEqListener: androidx.media3.common.Player.Listener? = null
    private var lastFadeEqSessionId: Int = 0
    private var fadeWatchJob: Job? = null
    private var recordingCallback: android.media.AudioManager.AudioRecordingCallback? = null
    private var pausedForMicCapture = false
    private var rampJob: Job? = null
    private var crossfadeActive = false
    /** Índice del timeline para el que está preparado el segundo
     *  reproductor (-1 = sin preparar). */
    private var fadePreparedForIndex = -1
    private var fadeEffectiveMs = 0L
    /** Secuencia de fundidos: identifica cada fundido visual. */
    private var crossfadeVisualSeq = 0L
    private var crossfadeEnabledCache = false
    private var crossfadeSecondsCache = 5
    /** Fundido al saltar (Ajustes): la notificación funde
     *  igual que la app fuera de sesión, consistente. */
    private var skipFadeEnabledCache = true
    /** Calidad de streaming en caché (true = Calidad). */
    @Volatile
    private var streamingQualityCache = false

    /** Formato de streaming en caché: M4A por defecto. */
    @Volatile
    private var streamingFormatCache =
        StreamingFormatPreference.M4A

    /** Caché de disco del streaming (una sola instancia por proceso). */
    @Volatile
    private var streamCache: SimpleCache? = null
    private val streamCacheLock = Any()

    // ------------------------- Mezcla DJ -------------------------
    /** Mezcla DJ activada (implica fundido). */
    private var djMixEnabledCache = false

    /** Ahorro de batería en reproducción (offload, experimental). */
    private var batterySaverPlaybackCache = false
    private var lastOffloadEnabled: Boolean? = null
    /** BPM guardados (songId -> BPM real, sin plegar). */
    private var bpmCache: Map<Long, Float> = emptyMap()
    /** Velocidad de la voz del fundido en este fundido (1f = sin igualar). */
    private var fadeTargetRate = 1f
    /** Si este fundido lleva cambio de bajos (tempo igualado o compatible). */
    private var fadeBassSwap = false
    /** Velocidad que el usuario tiene puesta (la del selector del Now
     *  Playing): a ella vuelve la canción tras la mezcla. */
    private var userSpeed = 1f
    /** Última velocidad puesta por el glide (para distinguir sus cambios
     *  de los del usuario en onPlaybackParametersChanged). */
    private var lastGlideSpeed = 1f
    /** Glide de vuelta al tempo tras una mezcla (null = no hay). */
    @Volatile
    private var tempoRecoveryJob: Job? = null
    // Sesión DJ infinita: la cola se reordena sola por tempo y se
    // rellena sola cuando se acaba. El pool es toda la biblioteca.
    private var endlessDjSession = false
    private var endlessPool: List<MediaItem> = emptyList()
    // Carpetas ocultas vigentes (se sigue en vivo): el pool de la
    // sesión infinita nunca trae canciones de carpetas ocultas, ni
    // siquiera si se ocultan con la sesión ya andando.
    @Volatile
    private var currentHiddenFolders: Set<String> = emptySet()
    private var currentIncludedFolders: Set<String> = emptySet()

    private fun isServiceFolderVisible(path: String): Boolean {
        if (path in currentHiddenFolders) return false
        if (currentIncludedFolders.isEmpty()) return true
        return currentIncludedFolders.any { inc ->
            path == inc || path.startsWith(inc.trimEnd('/') + "/")
        }
    }
    private var endlessPoolFolders: Map<Long, String> = emptyMap()
    private val endlessRecentlyPlayed = ArrayDeque<Long>()
    private var lastBpmMapSize = 0

    /** Análisis de BPM en curso (ids) + trabajo de análisis. */
    private var analysisJob: Job? = null
    private val analyzingIds = mutableSetOf<Long>()
    private val analyzedIds = mutableSetOf<Long>()
    private var lastAnalyzedSongId: Long? = null

    companion object {
        /** Canal de reproducción v2: importancia normal para que los
         *  ROM chinos no supriman la tarjeta de medios del sistema. */
        private const val PLAYBACK_CHANNEL_ID = "aural_playback_v2"
        private const val PLAYBACK_NOTIFICATION_ID = 1001
        const val CMD_TOGGLE_FAVORITE = "aural_toggle_favorite"
        const val CMD_CYCLE_REPEAT = "aural_cycle_repeat"
        /** Fundido al saltar a la siguiente/anterior (lo pide PlaybackManager). */
        const val CMD_CROSSFADE_NEXT = "aural_crossfade_next"
        const val CMD_CROSSFADE_PREV = "aural_crossfade_prev"
        /** Rellenar la cola infinita cuando quedan pocas canciones. */
        private const val ENDLESS_REFILL_THRESHOLD = 5
        /** Canciones recientes que el relleno no repite. */
        private const val ENDLESS_RECENT_CAP = 50
        /** Acción del despertador: sonar la canción o playlist elegida. */
        /** Punto 10: el micrófono de reconocimiento de Aural está
         *  abierto. AudioRecordingConfiguration no expone uid ni
         *  paquete, así que la captura propia se ignora con esta
         *  bandera (la pone PlaybackManager al abrir/cerrar). */
        @Volatile
        var ownMicCapture: Boolean = false
        const val ACTION_ALARM_PLAY = "com.aural.player.ALARM_PLAY"
        const val EXTRA_ALARM_SONG_IDS = "alarm_song_ids"
    }

    /**
     * Fábrica de fuentes con resolución de streaming: las pistas
     * online viajan como `aural-online://youtube/<videoId>` y la URL
     * real se resuelve aquí, en el hilo de carga, al reproducir.
     * Lo local pasa intacto por el DataSource por defecto.
     */
    /**
     * Buffer con tope de memoria por reproductor: el principal
     * carga hasta ~180 s por delante (bajar 15 min especulativos
     * tiraba datos al saltar canciones), acotado por bytes
     * (16 MB) para no disparar la RAM en teléfonos modestos;
     * el de fundido solo necesita el colchón de la siguiente
     * (máx 30 s, tope 4 MB).
     */
    // Estado para el colchón de arranque adaptativo: lo
    // actualizan los listeners del reproductor principal y lo
    // lee ColdStartLoadControl al decidir si la canción puede
    // empezar a sonar.
    @Volatile
    private var coldGateOnline: Boolean = false
    @Volatile
    private var coldGateStarted: Boolean = false
    @Volatile
    private var coldGateDurationMs: Long = -1L
    @Volatile
    private var coldGatePlayingWindow: Int = -1

    private fun createLoadControl(fadePlayer: Boolean = false): LoadControl =
        if (fadePlayer) {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    15_000,
                    30_000,
                    4_000,
                    8_000
                )
                .setTargetBufferBytes(4 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
        } else {
            ColdStartLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(
                        60_000,
                        180_000,
                        // Arranque casi instantáneo: con la URL ya
                        // pre-resuelta, 1.8 s de colchón bastan para
                        // sonar; la carga sigue detrás hasta ~180 s
                        // y el rebuffer conserva su colchón de 8 s.
                        // En red lenta, ColdStartLoadControl exige
                        // ~9 s antes del primer sonido.
                        1_800,
                        8_000
                    )
                    .setTargetBufferBytes(16 * 1024 * 1024)
                    .setPrioritizeTimeOverSizeThresholds(false)
                    .build(),
                {
                    ColdGateState(
                        online = coldGateOnline,
                        started = coldGateStarted,
                        durationMs = coldGateDurationMs,
                        slowNetwork = YouTubeStreamResolver.networkSlowHint() ||
                            YouTubeStreamResolver.isSaverForced(),
                        playingWindowIndex = coldGatePlayingWindow
                    )
                },
                {
                    com.aural.player.data.DataSaverGate.active(this)
                }
            )
        }

    /**
     * Caché de disco del streaming (256 MB, disco no RAM). Se
     * calienta en un hilo de fondo al arrancar el servicio
     * para que su creación (IO de disco) no corra en el hilo
     * principal; el doble chequeo hace seguro el primer uso
     * desde cualquier hilo.
     */
    private fun getStreamCache(): SimpleCache {
        streamCache?.let { return it }
        return synchronized(streamCacheLock) {
            streamCache ?: SimpleCache(
                File(cacheDir, "aural-stream-cache"),
                LeastRecentlyUsedCacheEvictor(256L * 1024L * 1024L),
                StandaloneDatabaseProvider(this)
            ).also { streamCache = it }
        }
    }

    private fun createMediaSourceFactory(): DefaultMediaSourceFactory =
        DefaultMediaSourceFactory(createStreamingDataSourceFactory())

    /**
     * Cadena de datos del streaming online (resolución
     * aural-online + caché compartida de 256 MB + rangos).
     * La usa la reproducción y también el análisis DJ de
     * canciones online: los bytes analizados quedan en la
     * caché con las mismas claves y la reproducción los
     * sirve de ahí.
     */
    private fun createStreamingDataSourceFactory(): DataSource.Factory {
        val resolver = object : ResolvingDataSource.Resolver {
            override fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
                val uri = dataSpec.uri
                if (uri.scheme != "aural-online") return dataSpec
                val videoId = uri.lastPathSegment
                    ?: throw IOException("Streaming sin video")
                val resolved = YouTubeStreamResolver.resolveStream(
                    videoId,
                    streamingQualityCache,
                    streamingFormatCache
                ) ?: throw IOException("No se pudo resolver el streaming")
                return dataSpec.buildUpon()
                    .setUri(android.net.Uri.parse(resolved.url))
                    .setKey(resolved.cacheKey)
                    .setHttpRequestHeaders(resolved.requestHeaders)
                    .build()
            }
        }
        // Cliente de streaming con timeouts cortos (4/5 s) y
        // sin User-Agent propio: la identidad la manda el
        // DataSpec (requestHeaders del cliente que acuñó la
        // URL), nunca un disfraz de navegador encima.
        // La cancelación de un rango va por Call.cancel(),
        // nunca cerrando el body mientras otro hilo lee:
        // OkHttp, al cerrar un FixedLengthSource, descarta
        // bytes y limpia el timeout del socket; si el hilo
        // lector está entrando en AsyncTimeout en ese
        // instante, Okio puede lanzar AssertionError y
        // tumbar el proceso. La fábrica envolvente captura
        // la Call de cada fuente y difiere el close() del
        // delegado al hilo dueño de la lectura.
        val upstreamFactory = CancellableStreamingDataSourceFactory(
            this,
            YouTubeStreamResolver.streamingHttpClient,
            mapOf(
                "Accept" to "*/*",
                "Accept-Language" to "en-US,en;q=0.9"
            )
        )
        val networkFactory = ChunkedRangeDataSourceFactory(
            upstreamFactory
        ) { failedSpec ->
            // 403/410 o corte: URL fresca de StreamInfo, sin la que falló.
            val videoId = failedSpec.key
                ?.split(":")
                ?.takeIf { it.size >= 2 && it[0] == "yt" }
                ?.get(1)
                ?: return@ChunkedRangeDataSourceFactory null
            val refreshed = YouTubeStreamResolver.refreshStream(
                videoId,
                streamingQualityCache,
                streamingFormatCache,
                failedSpec.uri.toString(),
                failedSpec.key
            ) ?: return@ChunkedRangeDataSourceFactory null
            failedSpec.buildUpon()
                .setUri(android.net.Uri.parse(refreshed.url))
                .setKey(refreshed.cacheKey)
                .setHttpRequestHeaders(refreshed.requestHeaders)
                .build()
        }
        val cacheFactory = CacheDataSource.Factory()
            .setCache(getStreamCache())
            .setUpstreamDataSourceFactory(networkFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        return ResolvingDataSource.Factory(
            OnlineAwareDataSourceFactory(cacheFactory, DefaultDataSource.Factory(this)),
            resolver
        )
    }

    private fun onlineVideoId(item: MediaItem?): String? {
        val uri = item?.localConfiguration?.uri ?: return null
        return if (uri.scheme == "aural-online") uri.lastPathSegment else null
    }

    /**
     * True si la pista suena desde un archivo del dispositivo
     * (las descargas cuentan como locales). Streaming de
     * YouTube, emisoras y episodios sin descargar no lo son.
     * La Mezcla DJ y el análisis de BPM solo trabajan con
     * locales: en línea manda el crossfade y no se gasta
     * ni un byte en analizar.
     */
    private fun isLocalMediaItem(item: MediaItem?): Boolean {
        val scheme = item?.localConfiguration?.uri?.scheme ?: return false
        return scheme != "aural-online" && scheme != "http" &&
            scheme != "https"
    }

    /**
     * Cadencia del vigilante de fundidos: 250 ms con reproducción
     * activa y (fundido o Mezcla DJ activos, o streaming en
     * curso — la ventana del streaming depende de este tick);
     * 2 s en cualquier otro estado.
     */
    private fun nextFadeWatchDelayMs(): Long {
        val main = mediaSession?.player ?: return 2_000L
        if (!main.playWhenReady) return 2_000L
        if (main.playbackState == Player.STATE_IDLE ||
            main.playbackState == Player.STATE_ENDED
        ) return 2_000L
        val streaming = !isLocalMediaItem(main.currentMediaItem) &&
            main.currentMediaItem != null
        return if (streaming || crossfadeEnabledCache || djMixEnabledCache) {
            250L
        } else {
            2_000L
        }
    }

    /** Batería por debajo del 20% y sin cargar. */
    private fun isBatteryLowNotCharging(): Boolean {
        val intent = registerReceiver(
            null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ) ?: return false
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return false
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return level * 100 / scale < 20 && !charging
    }

    /**
     * Audio offload (DSP) solo para reproducción local plana:
     * interruptor experimental activo, canción local, sin
     * efectos, sin fundido ni Mezcla DJ y velocidad normal.
     * Fuera de eso, ruta normal. Solo se toca el reproductor
     * de la sesión y solo cuando la elegibilidad cambia.
     */
    private fun applyOffloadPreferences() {
        val main = sessionRawPlayer() ?: return
        val effectsOff = !EqualizerManager.enabled &&
            !EqualizerManager.loudnessEnabled &&
            !EqualizerManager.bassBoostEnabled &&
            !EqualizerManager.virtualizerEnabled
        val eligible = batterySaverPlaybackCache &&
            !crossfadeEnabledCache && !djMixEnabledCache &&
            !crossfadeActive && effectsOff &&
            userSpeed == 1f &&
            isLocalMediaItem(main.currentMediaItem)
        if (eligible == lastOffloadEnabled) return
        lastOffloadEnabled = eligible
        val prefs =
            androidx.media3.common.TrackSelectionParameters
                .AudioOffloadPreferences.Builder()
                .setAudioOffloadMode(
                    if (eligible) {
                        androidx.media3.common.TrackSelectionParameters
                            .AudioOffloadPreferences
                            .AUDIO_OFFLOAD_MODE_ENABLED
                    } else {
                        androidx.media3.common.TrackSelectionParameters
                            .AudioOffloadPreferences
                            .AUDIO_OFFLOAD_MODE_DISABLED
                    }
                )
                .setIsGaplessSupportRequired(true)
                .build()
        main.trackSelectionParameters = main.trackSelectionParameters
            .buildUpon()
            .setAudioOffloadPreferences(prefs)
            .build()
    }

    /** Mide la velocidad real de carga del stream online para
     *  el indicador de conexión del Now Playing: cada carga
     *  completada de googlevideo aporta bytes/tiempo al
     *  medidor del resolver (sin gastar datos extra). */
    private val connectionAnalyticsListener = object : AnalyticsListener {
        override fun onLoadStarted(
            eventTime: AnalyticsListener.EventTime,
            loadEventInfo: LoadEventInfo,
            mediaLoadData: MediaLoadData
        ) {
            val uri = loadEventInfo.dataSpec.uri
            val videoId = if (uri.scheme == "aural-online") {
                uri.lastPathSegment
            } else {
                val parts = loadEventInfo.dataSpec.key?.split(":")
                if (parts != null && parts.size >= 2 &&
                    parts[0] == "yt"
                ) {
                    parts[1]
                } else {
                    null
                }
            } ?: return
            YouTubeStreamResolver.noteLoadStarted(videoId)
        }

        override fun onLoadCompleted(
            eventTime: AnalyticsListener.EventTime,
            loadEventInfo: LoadEventInfo,
            mediaLoadData: MediaLoadData
        ) {
            // La carga viaja con la URI interna (la resolución
            // ocurre dentro de open), así que el video sale de
            // la URI; la clave de caché es el respaldo.
            val uri = loadEventInfo.dataSpec.uri
            val videoId = if (uri.scheme == "aural-online") {
                uri.lastPathSegment
            } else {
                val parts = loadEventInfo.dataSpec.key?.split(":")
                if (parts != null && parts.size >= 2 && parts[0] == "yt") parts[1] else null
            } ?: return
            YouTubeStreamResolver.noteConnectionLoad(
                videoId, loadEventInfo.bytesLoaded, loadEventInfo.loadDurationMs
            )
            YouTubeStreamResolver.noteFirstLoadCompleted(
                videoId,
                loadEventInfo.bytesLoaded,
                loadEventInfo.loadDurationMs
            )
            // Diagnóstico honesto de precarga: hasta qué ms
            // de esa pista hay bytes cargados de verdad.
            YouTubeStreamResolver.noteLoadedUntil(
                videoId, mediaLoadData.mediaEndTimeMs
            )
            checkAbr(videoId)
        }
    }

    // Regla ABR estilo YouTube: si el throughput sostenido cae
    // por debajo de ~1,3× el bitrate vigente Y el colchón se
    // está encogiendo, tras 3 chequeos bajos seguidos se marca
    // la bajada a 48. Tendencia + salud del colchón, nunca un
    // solo rango malo.
    private var abrVideoId: String? = null
    private var abrLastBufferedAheadMs: Long = -1L
    private var abrLowChecks: Int = 0
    private var abrHealthyChecks: Int = 0

    private fun checkAbr(videoId: String) {
        val player = mediaSession?.player ?: return
        if (onlineVideoId(player.currentMediaItem) != videoId) return
        val bufferedAhead = player.bufferedPosition - player.currentPosition
        if (abrVideoId != videoId) {
            abrVideoId = videoId
            abrLowChecks = 0
            abrHealthyChecks = 0
            abrLastBufferedAheadMs = bufferedAhead
            return
        }
        val bitrate = YouTubeStreamResolver.streamBitrateKbps(videoId)
        val kbps = YouTubeStreamResolver.connectionKbps(videoId)
        val shrinking = bufferedAhead < abrLastBufferedAheadMs
        val saverFloor = if (
            YouTubeStreamResolver.streamFormatLabel(videoId) == "OPUS"
        ) {
            70
        } else {
            48
        }
        val low = bitrate != null && bitrate > saverFloor &&
            kbps != null && kbps < bitrate * 1.3 &&
            shrinking &&
            bufferedAhead < 45_000L
        abrLastBufferedAheadMs = bufferedAhead
        if (low) {
            abrHealthyChecks = 0
            abrLowChecks++
            if (abrLowChecks >= 3) {
                YouTubeStreamResolver.noteRebuffer()
                abrLowChecks = 0
            }
        } else {
            abrLowChecks = 0
            // Rama sana: throughput sostenido por encima del
            // bitrate y colchón sin encogerse. Con 3 chequeos
            // seguidos así, el ahorro temporal se levanta
            // antes de los 10 min (libertad condicional).
            val healthy = bitrate != null && kbps != null &&
                kbps >= bitrate * 1.3 && !shrinking
            if (healthy) {
                abrHealthyChecks++
                if (abrHealthyChecks >= 3) {
                    YouTubeStreamResolver.clearTemporarySaver()
                    abrHealthyChecks = 0
                }
            } else {
                abrHealthyChecks = 0
            }
        }
    }

    // Lo urgente manda: con el colchón del reproductor bajo
    // se pausa lo especulativo (ventana paralela más allá del
    // siguiente rango y precargas) hasta que recupere salud,
    // con histéresis para no parpadear. Sin pista online, se
    // reanuda.
    private fun updateSpeculativePause() {
        val player = mediaSession?.player
        if (player == null || onlineVideoId(player.currentMediaItem) == null) {
            YouTubeStreamResolver.setSpeculativePaused(false)
            return
        }
        val bufferedAhead = player.bufferedPosition - player.currentPosition
        when {
            bufferedAhead < 15_000L ->
                YouTubeStreamResolver.setSpeculativePaused(true)
            bufferedAhead > 30_000L ->
                YouTubeStreamResolver.setSpeculativePaused(false)
        }
    }

    private fun prefetchOnlineAround(player: Player) {
        // Actual + las tres siguientes de la cola (respetando
        // aleatorio y repetición): resolver solo la siguiente
        // dejaba la tercera en frío si el usuario saltaba.
        // La siguiente INMEDIATA va exenta de la pausa
        // especulativa (es la que suena al cambiar; en
        // sesión Radio/Party el puente hace lo mismo con la
        // suya): descartarla con el colchón bajo dejaba el
        // cambio pagando la resolución entera. Las demás
        // siguen cediendo la conexión a la que suena.
        val seen = mutableSetOf<String>()
        fun prefetchItem(
            item: MediaItem?,
            sessionNext: Boolean,
            immediateNext: Boolean = false
        ) {
            onlineVideoId(item)?.let { videoId ->
                if (seen.add(videoId)) {
                    YouTubeStreamResolver.prefetch(
                        videoId, streamingQualityCache,
                        streamingFormatCache,
                        sessionNext = sessionNext,
                        immediateNext = immediateNext
                    )
                }
            }
        }
        if (!jamSessionActive()) {
            prefetchItem(player.currentMediaItem, sessionNext = false)
        }
        val timeline = player.currentTimeline
        if (timeline.windowCount == 0) return
        var index = player.currentMediaItemIndex
        var step = 0
        repeat(3) {
            index = timeline.getNextWindowIndex(
                index, player.repeatMode, player.shuffleModeEnabled
            )
            if (index == C.INDEX_UNSET ||
                index == player.currentMediaItemIndex ||
                index !in 0 until player.mediaItemCount
            ) {
                return
            }
            step++
            val inSession = jamSessionActive()
            if (inSession && step > 1) return
            prefetchItem(
                player.getMediaItemAt(index),
                sessionNext = step == 1 && inSession,
                immediateNext = step == 1 && !inSession
            )
        }
    }

    override fun onCreate() {
        super.onCreate()

        // La caché de streaming nace en fondo: su IO no debe
        // correr en el hilo principal al construir los players.
        serviceScope.launch(Dispatchers.IO) { getStreamCache() }

        // Carpetas ocultas vigentes para el pool infinito y la alarma.
        (application as? AuralApp)?.let { app ->
            serviceScope.launch {
                app.settings.hiddenFolders.collect { hidden ->
                    currentHiddenFolders = hidden
                }
            }
            serviceScope.launch {
                app.settings.includedFolders.collect { included ->
                    currentIncludedFolders = included
                }
            }
        }

        // Configuración del reproductor ExoPlayer
        val player = androidx.media3.exoplayer.ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true // gestiona automáticamente el foco de audio
            )
            .setMediaSourceFactory(createMediaSourceFactory())
            .setLoadControl(createLoadControl())
            .setWakeMode(C.WAKE_MODE_NETWORK) // streaming 1.3.0: CPU + Wi-Fi despiertos con pantalla apagada
            // v1.0.9: al desconectar los audífonos (cable o Bluetooth) la música
            // se pausa sola (Android avisa con AUDIO_BECOMING_NOISY).
            .setHandleAudioBecomingNoisy(true)
            .build()
        // Precarga de BYTES de la siguiente (Media3 1.11,
        // PreloadConfiguration): sin esto el segundo item
        // montado solo garantizaba identidad, no audio
        // bufferizado, y al cambiar (radio, Party, online
        // normal) tocaba cargar desde cero. 15 s bastan para
        // arrancar y cumplir el listo de Party; con el
        // ahorro de datos el LoadControl ya corta la
        // precarga a 30 s, así que el tope se respeta.
        // DefaultLoadControl solo precarga cuando no está
        // cargando para la reproducción en curso: no le
        // roba la conexión a la canción que suena.
        player.setPreloadConfiguration(
            ExoPlayer.PreloadConfiguration(15_000_000L)
        )
        player.addAnalyticsListener(connectionAnalyticsListener)

        // Punto 10: Android no manda pérdida de foco cuando otra app
        // graba con el micrófono (nota de voz, grabadora). Se escucha la
        // captura ajena y se pausa mientras dure; al terminar reanuda
        // solo si estaba sonando. La captura propia (reconocimiento de
        // Aural) se maneja en el ViewModel y aquí se ignora con la
        // bandera ownMicCapture (la configuración no expone uid).
        runCatching {
            val am = getSystemService(android.content.Context.AUDIO_SERVICE)
                as android.media.AudioManager
            val cb = object : android.media.AudioManager.AudioRecordingCallback() {
                override fun onRecordingConfigChanged(
                    configs: MutableList<android.media.AudioRecordingConfiguration>
                ) {
                    val others = configs.isNotEmpty() && !ownMicCapture
                    val pl = mediaSession?.player ?: return
                    if (others) {
                        if (pl.playWhenReady && !pausedForMicCapture) {
                            pausedForMicCapture = true
                            pl.pause()
                        }
                    } else if (pausedForMicCapture) {
                        pausedForMicCapture = false
                        pl.play()
                    }
                }
            }
            recordingCallback = cb
            am.registerAudioRecordingCallback(
                cb, android.os.Handler(android.os.Looper.getMainLooper())
            )
        }

        // Ecualizador y normalización atados a la sesión de audio
        EqualizerManager.init(this, player.audioSessionId)
        // v1.2.0: player.audioSessionId es 0 hasta que suena el primer audio,
        // así que el init de arriba no crea nada en ese caso. Re-inicializar
        // cuando la sesión se crea de verdad (o cambia).
        val eqListener = object : androidx.media3.common.Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != 0 && audioSessionId != lastEqSessionId) {
                    lastEqSessionId = audioSessionId
                    EqualizerManager.init(this@MusicService, audioSessionId)
                }
            }
        }
        eqSessionListener = eqListener
        player.addListener(eqListener)
        // Nota: ExoPlayer realiza transiciones gapless (sin silencio entre pistas)
        // de forma automática cuando las pistas consecutivas son compatibles.

        // Sesión de medios: conecta el reproductor con la notificación y controles externos
        val sessionBuilder = MediaSession.Builder(
            this, wrapperFor(player)
        )
            .setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    packageManager.getLaunchIntentForPackage(packageName),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setCallback(AuralSessionCallback())
        mediaSession = sessionBuilder.build()

        // Notificación multimedia de Media3 sobre un canal propio con
        // importancia normal (el canal por defecto de Media3 nace en
        // baja y los ROM chinos suprimen la tarjeta de bloqueo). El
        // canal se crea antes y después del provider para que la
        // importancia normal gane cree el canal quien lo cree.
        ensurePlaybackChannel()
        val notificationProvider = DefaultMediaNotificationProvider(
                this,
                DefaultMediaNotificationProvider.NotificationIdProvider {
                    PLAYBACK_NOTIFICATION_ID
                },
                PLAYBACK_CHANNEL_ID,
                R.string.notification_channel_playback
            )
        // Icono propio de Aural en la tarjeta/notificación (el de
        // Media3 por defecto es un play genérico).
        notificationProvider.setSmallIcon(R.drawable.ic_stat_aural)
        setMediaNotificationProvider(notificationProvider)
        ensurePlaybackChannel()
        // En pausa el servicio sigue en primer plano: bajar a fondo
        // hace que HyperOS/MIUI congelen el proceso y desaparezcan
        // notificación y sesión.
        setForegroundServiceTimeoutMs(Long.MAX_VALUE)
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                // En pausa el primer plano se mantiene; al terminar
                // la cola el servicio baja a fondo.
                setForegroundServiceTimeoutMs(
                    if (playbackState == Player.STATE_ENDED) 0L
                    else Long.MAX_VALUE
                )
            }
        })

        // v1.0.7: botones personalizados en la notificación (favorita + repetición).
        // Se reconstruyen cuando cambian la canción, los favoritos o el modo.
        startCustomLayoutUpdates()
        // v1.0.7: isla dinámica (overlay) cuando está activada y hay música
        // cargada fuera de la app.
        startIslandOverlay()
        // Fundido entre canciones: segundo reproductor + vigilancia.
        startCrossfadeEngine(player)
        // Análisis de BPM en segundo plano (para la Mezcla DJ).
        startBpmAnalysis()
    }

    /** Crea el segundo reproductor del fundido y arranca su vigilancia. */
    private fun startCrossfadeEngine(mainPlayer: androidx.media3.exoplayer.ExoPlayer) {
        val app = application as? AuralApp ?: return
        // El segundo reproductor NO gestiona el foco de audio (eso lo hace
        // el principal: si lo pidiera también, al arrancar el fundido le
        // quitaría el foco al principal y lo pausaría) ni el ruido al
        // desconectar audífonos (el espejo de play/pausa lo cubre).
        val fade = androidx.media3.exoplayer.ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ false
            )
            .setMediaSourceFactory(createMediaSourceFactory())
            .setLoadControl(createLoadControl(fadePlayer = true))
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setHandleAudioBecomingNoisy(false)
            .build()
        // Misma precarga que el principal: tras un fundido
        // intercambian papeles y el que queda mandando debe
        // seguir precargando la siguiente igual.
        fade.setPreloadConfiguration(
            ExoPlayer.PreloadConfiguration(15_000_000L)
        )
        fade.addAnalyticsListener(connectionAnalyticsListener)
        fade.volume = 0f
        fadePlayer = fade
        // Ecualizador del segundo reproductor (su propio juego de efectos).
        val fadeEq = object : androidx.media3.common.Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != 0 && audioSessionId != lastFadeEqSessionId) {
                    lastFadeEqSessionId = audioSessionId
                    EqualizerManager.initSecondSession(this@MusicService, audioSessionId)
                }
            }
        }
        fadeEqListener = fadeEq
        fade.addListener(fadeEq)
        // Espejo de play/pausa y cancelación del fundido, en ambos.
        fade.addListener(makeFadeControlListener(fade))
        mainPlayer.addListener(makeFadeControlListener(mainPlayer))
        // Ajustes del fundido en caché (el motor los lee sin suspender).
        serviceScope.launch {
            app.settings.crossfadeEnabled.collect { crossfadeEnabledCache = it }
        }
        serviceScope.launch {
            app.settings.crossfadeSeconds.collect { crossfadeSecondsCache = it }
        }
        serviceScope.launch {
            app.settings.skipFadeEnabled.collect {
                skipFadeEnabledCache = it
            }
        }
        serviceScope.launch {
            var firstQuality = true
            app.settings.streamingQuality.collect {
                streamingQualityCache = it == "quality"
                if (!firstQuality) {
                    // Deja que la generación nueva cancele lo
                    // viejo antes de preparar la siguiente.
                    delay(300L)
                    sessionRawPlayer()?.let { player ->
                        prefetchOnlineAround(player)
                    }
                }
                firstQuality = false
            }
        }
        serviceScope.launch {
            var firstFormat = true
            app.settings.streamingFormat.collect {
                streamingFormatCache =
                    StreamingFormatPreference.fromSetting(it)
                if (!firstFormat) {
                    delay(300L)
                    sessionRawPlayer()?.let { player ->
                        prefetchOnlineAround(player)
                    }
                }
                firstFormat = false
            }
        }
        serviceScope.launch {
            app.settings.batterySaverPlayback.collect {
                batterySaverPlaybackCache = it
            }
        }
        // Ajustes y BPM de la Mezcla DJ en caché.
        serviceScope.launch {
            app.settings.djMixEnabled.collect {
                djMixEnabledCache = it
                // Apagar la Mezcla DJ apaga la sesión infinita.
                if (!it && endlessDjSession) {
                    endlessDjSession = false
                    app.playback.setEndlessDjActive(false)
                }
            }
        }
        // Sesión DJ infinita: el cliente enciende el flag y el servicio
        // arranca/para el motor. Sin comandos: el flag es el único canal
        // y no se puede perder en silencio.
        serviceScope.launch {
            app.playback.endlessDjActive.collect { active ->
                if (active) startEndlessEngine() else endlessDjSession = false
            }
        }
        // Sesión Radio/Jam: sin crossfade, el cambio de canción
        // lo manda el servidor y fundir rompe la sincronía. Al
        // entrar se cancela el fundido preparado o corriendo;
        // al salir no se toca nada y el fundido de Ajustes
        // vuelve tal cual (sus cachés no se mueven). La guarda
        // del vigilante cubre además cualquier entrada que esta
        // colección no viera a tiempo.
        serviceScope.launch {
            app.playback.jamModeActive.collect { active ->
                if (active) abortFadeForJamSession()
            }
        }
        serviceScope.launch {
            app.settings.bpmMap.collect {
                bpmCache = it
                // Sesión infinita: cada BPM nuevo reordena la cola
                // que viene por tempo.
                if (endlessDjSession && it.size > lastBpmMapSize) {
                    reorderDjTail()
                }
                lastBpmMapSize = it.size
            }
        }
        // Vigilancia con cadencia adaptativa: 250 ms solo con
        // reproducción activa y fundido/DJ o streaming en curso
        // (el fundido debe arrancar a tiempo y la ventana del
        // streaming se alimenta de este tick); en cualquier otro
        // estado, 2 s. En pausa el tick no hace trabajo útil.
        fadeWatchJob = serviceScope.launch {
            while (true) {
                delay(nextFadeWatchDelayMs())
                try {
                    updateSpeculativePause()
                    fadeWatchTick()
                    applyOffloadPreferences()
                } catch (_: Exception) {
                    // La vigilancia nunca debe romper la reproducción
                }
            }
        }
    }

    /**
     * Listener de control del fundido, uno por reproductor: solo actúa
     * cuando su reproductor es el de la sesión (el otro es la voz del
     * fundido y no manda). Como el filtro es dinámico, no hay que mover
     * listeners al intercambiar los papeles.
     */
    private fun makeFadeControlListener(owner: Player) = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isSessionPlayer(owner)) return
            // La canción ya suena: el colchón de arranque
            // adaptativo deja de aplicar a este ítem.
            if (isPlaying) {
                coldGateStarted = true
                // Diagnóstico de arranque: sin esto, primer
                // sonido y colchón salían «no medido» con la
                // canción sonando (nadie los alimentaba).
                onlineVideoId(owner.currentMediaItem)
                    ?.let { videoId ->
                        YouTubeStreamResolver
                            .noteCushionReady(videoId)
                        YouTubeStreamResolver
                            .noteFirstSound(videoId)
                    }
            }
            if (!crossfadeActive) return
            val fade = fadePlayer ?: return
            if (fade === owner) return
            // Pausa/reanudación durante el fundido: la segunda voz sigue
            // a la principal (si no, seguiría sonando con todo en pausa)
            // y la animación de la portada se congela/sigue igual.
            (application as? AuralApp)?.playback
                ?.setCrossfadeVisualPaused(!isPlaying)
            if (isPlaying) fade.play() else fade.pause()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (!isSessionPlayer(owner)) return
            if (playbackState == Player.STATE_READY) {
                onlineVideoId(owner.currentMediaItem)
                    ?.let { videoId ->
                        YouTubeStreamResolver
                            .noteCushionReady(videoId)
                    }
            }
            if (owner.duration > 0L) coldGateDurationMs = owner.duration
            // El rebuffer solo cuenta con la canción establecida
            // (~30 s de posición): el buffering de la fase fría
            // no activa el ahorro temporal ni castiga la
            // siguiente canción.
            if (playbackState == Player.STATE_BUFFERING &&
                owner.playWhenReady &&
                owner.currentPosition > 30_000L &&
                onlineVideoId(owner.currentMediaItem) != null
            ) {
                YouTubeStreamResolver.noteRebuffer()
            }
            if (!crossfadeActive) return
            // La principal terminó en pleno fundido: cerrar ya
            // para que no avance sola y choque con la que entra.
            if (playbackState == Player.STATE_ENDED) {
                finishFade()
                return
            }
            // Parada total (botón parar) en pleno fundido: cancelar.
            if (playbackState == Player.STATE_IDLE) abortFade()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            if (!isSessionPlayer(owner)) return
            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                // El usuario buscó con el slider: se cancela el fundido
                // (si lo había) y el glide de vuelta al tempo, y la
                // canción sigue a la velocidad del usuario.
                if (crossfadeActive) abortFade()
                stopTempoRecovery()
                resetSpeedToUser()
                return
            }
            if (!crossfadeActive) return
            if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                // La canción terminó antes de que la rampa acabara
                // (retraso del bucle): cerrar el fundido ya, que la
                // segunda voz está casi a todo volumen.
                finishFade()
            }
        }

        override fun onPlaybackParametersChanged(
            playbackParameters: androidx.media3.common.PlaybackParameters
        ) {
            if (!isSessionPlayer(owner)) return
            // En sesión Jam/Radio la velocidad la manda el
            // directo: la micro-velocidad de sincronía
            // (±2 %) no es del usuario y nunca se guarda
            // como tal, o resetSpeedToUser la reaplicaría
            // en seeks y cambios de pista creando deriva.
            if (jamSessionActive()) return
            // Los sets del glide se mueven de a milésimas: si el cambio
            // es así de pequeño, es el glide, no el usuario (llega por
            // el looper con retraso, así que no vale un flag).
            if (abs(playbackParameters.speed - lastGlideSpeed) < 0.005f) return
            // Cambio de velocidad del usuario (selector del Now Playing):
            // anota la elegida y cancela el glide (el selector ya puso
            // la velocidad; aquí solo se para el glide).
            userSpeed = playbackParameters.speed
            stopTempoRecovery()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (!isSessionPlayer(owner)) return
            onlineVideoId(mediaItem)?.let { videoId ->
                YouTubeStreamResolver.notePlaybackIntent(
                    videoId,
                    when {
                        jamSessionActive() -> "Radio/Party"
                        crossfadeActive -> "fundido"
                        reason ==
                            Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ->
                            "preload/auto"
                        else -> "foreground"
                    }
                )
            }
            // Ítem nuevo: el colchón de arranque adaptativo
            // vuelve a aplicar si la red viene lenta.
            coldGateOnline = onlineVideoId(mediaItem) != null
            coldGateStarted = false
            coldGateDurationMs = owner.duration
            coldGatePlayingWindow = owner.currentMediaItemIndex
            prefetchOnlineAround(owner)
            if (crossfadeActive) return
            // La canción cambió sola sin fundido (o el usuario saltó
            // directo): se acabó el glide y la nueva suena a la
            // velocidad del usuario, no a la que dejó el glide a medias.
            stopTempoRecovery()
            resetSpeedToUser()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            if (!isSessionPlayer(owner)) return
            prefetchOnlineAround(owner)
            // Cola nueva o reordenada: lo preparado ya no vale.
            fadePreparedForIndex = -1
            if (crossfadeActive) abortFade()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_ALARM_PLAY) {
            handleAlarmPlay(intent)
        }
        return super.onStartCommand(intent, flags, startId)
    }

    /**
     * La alarma: pone la canción o playlist elegida en el orden
     * configurado. Si ya está sonando música (el usuario está despierto
     * y escuchando), no roba la cola.
     */
    private fun handleAlarmPlay(intent: Intent) {
        serviceScope.launch {
            try {
                val player = mediaSession?.player ?: return@launch
                if (player.isPlaying) return@launch
                val idArray = intent.getLongArrayExtra(EXTRA_ALARM_SONG_IDS)
                    ?: return@launch
                if (idArray.isEmpty()) return@launch
                val order = idArray.withIndex().associate { it.value to it.index }
                // Mismo filtro de ocultas: si la carpeta se ocultó
                // tras programarla, esa canción no suena.
                val matched = withContext(Dispatchers.IO) {
                    MusicRepository(this@MusicService).scanSongs()
                }.filter { it.id in order }
                // Mismo filtro de ocultas, pero la alarma suena
                // igual si todo quedó oculto tras programarla.
                val songs = matched
                    .filter { isServiceFolderVisible(it.folderPath) }
                    .ifEmpty { matched }
                    .sortedBy { order[it.id] }
                if (songs.isEmpty()) return@launch
                val items = songs.map { song ->
                    MediaItem.Builder()
                        .setMediaId(song.id.toString())
                        .setUri(song.uri)
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(song.title)
                                .setArtist(song.artist)
                                .setAlbumTitle(song.album)
                                .build()
                        )
                        .build()
                }
                player.setMediaItems(items)
                player.prepare()
                player.playWhenReady = true
            } catch (e: Exception) {
                // La alarma nunca debe crashear el servicio
            }
        }
    }

    /** Callback de sesión: comandos personalizados de la notificación. */
    private inner class AuralSessionCallback : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            // Los comandos personalizados deben estar autorizados para
            // que la tarjeta de medios del sistema (Android 13+) pinte
            // los botones de favorita y repetir.
            val sessionCommands =
                MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    .add(SessionCommand(CMD_TOGGLE_FAVORITE, Bundle.EMPTY))
                    .add(SessionCommand(CMD_CYCLE_REPEAT, Bundle.EMPTY))
                    .add(SessionCommand(CMD_CROSSFADE_NEXT, Bundle.EMPTY))
                    .add(SessionCommand(CMD_CROSSFADE_PREV, Bundle.EMPTY))
                    .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        /**
         * Auriculares y botones de la notificación en
         * sesión: el evento se resuelve en la sala según el
         * rol y se consume, nunca llega al reproductor
         * crudo. Fuera de sesión, false y Media3 hace lo de
         * siempre. (Los comandos de controlador del sistema
         * —tarjeta de medios, asistente— los intercepta el
         * wrapper de sesión; esto cubre la vía media button,
         * cuya atribución de controlador no siempre viene.)
         */
        @Suppress("DEPRECATION")
        override fun onMediaButtonEvent(
            session: MediaSession,
            controllerInfo: MediaSession.ControllerInfo,
            intent: Intent
        ): Boolean {
            if (!jamSessionActive()) return false
            val event = if (
                Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.TIRAMISU
            ) {
                intent.getParcelableExtra(
                    Intent.EXTRA_KEY_EVENT,
                    android.view.KeyEvent::class.java
                )
            } else {
                intent.getParcelableExtra<android.view.KeyEvent>(
                    Intent.EXTRA_KEY_EVENT
                )
            } ?: return false
            val control = (application as? AuralApp)
                ?.playback?.jamRoomControl
            val handled = when (event.keyCode) {
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY,
                android.view.KeyEvent.KEYCODE_MEDIA_PAUSE,
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                android.view.KeyEvent.KEYCODE_HEADSETHOOK,
                android.view.KeyEvent.KEYCODE_MEDIA_NEXT,
                android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                android.view.KeyEvent.KEYCODE_MEDIA_STOP,
                android.view.KeyEvent
                    .KEYCODE_MEDIA_FAST_FORWARD,
                android.view.KeyEvent.KEYCODE_MEDIA_REWIND -> true
                else -> false
            }
            if (!handled) return false
            // Solo la pulsación actúa; la suelta y las
            // repeticiones se consumen sin repetir el intent.
            if (event.action !=
                android.view.KeyEvent.ACTION_DOWN ||
                event.repeatCount > 0
            ) {
                return true
            }
            when (event.keyCode) {
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY ->
                    control?.playPause(true)
                android.view.KeyEvent.KEYCODE_MEDIA_PAUSE,
                android.view.KeyEvent.KEYCODE_MEDIA_STOP ->
                    control?.playPause(false)
                android.view.KeyEvent
                    .KEYCODE_MEDIA_PLAY_PAUSE,
                android.view.KeyEvent.KEYCODE_HEADSETHOOK ->
                    control?.togglePlayPause()
                android.view.KeyEvent.KEYCODE_MEDIA_NEXT ->
                    control?.skipNext()
                android.view.KeyEvent
                    .KEYCODE_MEDIA_PREVIOUS ->
                    control?.skipPrevious(direct = false)
                android.view.KeyEvent
                    .KEYCODE_MEDIA_FAST_FORWARD ->
                    control?.seekRelative(10_000L)
                android.view.KeyEvent.KEYCODE_MEDIA_REWIND ->
                    control?.seekRelative(-10_000L)
            }
            return true
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            val app = application as? AuralApp ?: return Futures.immediateFuture(
                SessionResult(SessionResult.RESULT_ERROR_UNKNOWN)
            )
            when (customCommand.customAction) {
                CMD_TOGGLE_FAVORITE -> {
                    val songId = app.playback.state.value.currentSong?.id
                    if (songId != null) {
                        CoroutineScope(Dispatchers.IO).launch {
                            app.settings.toggleFavorite(songId)
                        }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                CMD_CYCLE_REPEAT -> {
                    app.playback.cyclePlayMode()
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                CMD_CROSSFADE_NEXT -> {
                    val ok = crossfadeToNext()
                    return Futures.immediateFuture(
                        SessionResult(
                            if (ok) SessionResult.RESULT_SUCCESS
                            else SessionResult.RESULT_ERROR_UNKNOWN
                        )
                    )
                }
                CMD_CROSSFADE_PREV -> {
                    val ok = crossfadeToPrev()
                    return Futures.immediateFuture(
                        SessionResult(
                            if (ok) SessionResult.RESULT_SUCCESS
                            else SessionResult.RESULT_ERROR_UNKNOWN
                        )
                    )
                }
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    /** Reconstruye el custom layout con el estado actual. */
    private fun startCustomLayoutUpdates() {
        val app = application as? AuralApp ?: return
        val session = mediaSession ?: return
        serviceScope.launch {
            combine(
                app.playback.state,
                app.settings.favorites,
                app.settings.iconStyle
            ) { playerState, favorites, iconStyle ->
                // El layout solo depende de la canción, si es favorita y
                // el modo de repetición: la posición (que cambia cada
                // 500 ms) no lo mueve, así que se mapea a esos tres
                // valores y se deduplica.
                Triple(
                    playerState.currentSong?.id,
                    playerState.currentSong?.id?.let { favorites.contains(it) } ?: false,
                    Triple(playerState.repeatMode, playerState.shuffleEnabled, iconStyle)
                )
            }
                .distinctUntilChanged()
                .collect { (songId, isFav, mode) ->
                    if (songId == null) return@collect
                    val (repeatMode, shuffleEnabled, iconStyle) = mode
                    // Con aleatorio el botón muestra aleatorio, como
                    // en el Now Playing y la isla (antes enseñaba
                    // repetir-todo aunque sonara en aleatorio).
                    fun notifIcon(name: String): Int = when (iconStyle) {
                        "pixelart" -> when (name) {
                            "shuffle" -> R.drawable.ic_notif_pixelart_shuffle
                            "repeat_one" -> R.drawable.ic_notif_pixelart_repeat_one
                            "repeat" -> R.drawable.ic_notif_pixelart_repeat
                            "repeat_off" -> R.drawable.ic_notif_pixelart_repeat_off
                            "favorite" -> R.drawable.ic_notif_pixelart_favorite
                            else -> R.drawable.ic_notif_pixelart_favorite_border
                        }
                        "solar" -> when (name) {
                            "shuffle" -> R.drawable.ic_notif_solar_shuffle
                            "repeat_one" -> R.drawable.ic_notif_solar_repeat_one
                            "repeat" -> R.drawable.ic_notif_solar_repeat
                            "repeat_off" -> R.drawable.ic_notif_solar_repeat_off
                            "favorite" -> R.drawable.ic_notif_solar_favorite
                            else -> R.drawable.ic_notif_solar_favorite_border
                        }
                        "sticker" -> when (name) {
                            "shuffle" -> R.drawable.ic_notif_sticker_shuffle
                            "repeat_one" -> R.drawable.ic_notif_sticker_repeat_one
                            "repeat" -> R.drawable.ic_notif_sticker_repeat
                            "repeat_off" -> R.drawable.ic_notif_sticker_repeat_off
                            "favorite" -> R.drawable.ic_notif_sticker_favorite
                            else -> R.drawable.ic_notif_sticker_favorite_border
                        }
                        else -> when (name) {
                            "shuffle" -> R.drawable.ic_notif_lucide_shuffle
                            "repeat_one" -> R.drawable.ic_notif_lucide_repeat_one
                            "repeat" -> R.drawable.ic_notif_lucide_repeat
                            "repeat_off" -> R.drawable.ic_notif_lucide_repeat_off
                            "favorite" -> R.drawable.ic_notif_lucide_favorite
                            else -> R.drawable.ic_notif_lucide_favorite_border
                        }
                    }
                    val repeatIcon = when {
                    shuffleEnabled -> notifIcon("shuffle")
                    repeatMode == RepeatMode.ONE -> notifIcon("repeat_one")
                    repeatMode == RepeatMode.ALL -> notifIcon("repeat")
                    else -> notifIcon("repeat_off")
                }
                val repeatName = when {
                    shuffleEnabled -> "Aleatorio"
                    repeatMode == RepeatMode.ONE -> "Repetir: una"
                    repeatMode == RepeatMode.ALL -> "Repetir: todas"
                    else -> "Repetir: desactivado"
                }
                session.setMediaButtonPreferences(
                    listOf(
                        CommandButton.Builder(CommandButton.ICON_UNDEFINED)
                            .setCustomIconResId(
                                if (isFav) notifIcon("favorite")
                                else notifIcon("favorite_border")
                            )
                            .setDisplayName(if (isFav) "Quitar de favoritas" else "Marcar favorita")
                            .setSessionCommand(
                                SessionCommand(CMD_TOGGLE_FAVORITE, Bundle.EMPTY)
                            )
                            .setSlots(CommandButton.SLOT_OVERFLOW)
                            .build(),
                        CommandButton.Builder(CommandButton.ICON_UNDEFINED)
                            .setCustomIconResId(repeatIcon)
                            .setDisplayName(repeatName)
                            .setSessionCommand(
                                SessionCommand(CMD_CYCLE_REPEAT, Bundle.EMPTY)
                            )
                            .setSlots(CommandButton.SLOT_OVERFLOW)
                            .build()
                    )
                )
            }
        }
    }

    /** Crea (o reafirma) el canal de reproducción con importancia
     *  normal, sin sonido ni vibración. */
    private fun ensurePlaybackChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            PLAYBACK_CHANNEL_ID,
            getString(R.string.notification_channel_playback),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(channel)
    }

    /** El sistema llama a este método para entregar la sesión a los clientes. */
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    // =======================================================================
    // FUNDIDO ENTRE CANCIONES (crossfade)
    // El principal suena; el segundo entra con la siguiente canción unos
    // segundos antes del final y se cruzan los volúmenes con curva de
    // potencia igual (el oído percibe el volumen constante, como Spotify).
    // Al acabar, la sesión cambia al segundo reproductor y los papeles se
    // intercambian: la cola, el aleatorio y la repetición viajan con los
    // MediaItems, así que nada de eso se toca.
    // =======================================================================

    /** Siguiente canción del timeline (null si no hay: fin de cola sin repetir). */
    private fun nextWindowIndex(player: Player): Int? =
        nextWindowIndexFrom(player, player.currentMediaItemIndex)

    /** Siguiente canción desde [fromIndex] (para encadenar varias). */
    private fun nextWindowIndexFrom(player: Player, fromIndex: Int): Int? {
        val timeline = player.currentTimeline
        if (timeline.windowCount == 0) return null
        val idx = timeline.getNextWindowIndex(
            fromIndex, player.repeatMode, player.shuffleModeEnabled
        )
        if (idx == C.INDEX_UNSET || idx == fromIndex) return null
        return idx
    }

    /** Como el de arriba, pero sobre una foto del timeline ya tomada
     *  (el análisis de BPM no puede releer el timeline vivo: al abrir,
     *  la cola se está aplicando y cambia entre dos lecturas). */
    private fun nextWindowIndexFrom(timeline: Timeline, player: Player, fromIndex: Int): Int? {
        if (timeline.windowCount == 0) return null
        val idx = timeline.getNextWindowIndex(
            fromIndex, player.repeatMode, player.shuffleModeEnabled
        )
        if (idx == C.INDEX_UNSET || idx == fromIndex) return null
        return idx
    }

    /** Canción anterior del timeline (null si no hay). */
    private fun prevWindowIndex(player: Player): Int? {
        val timeline = player.currentTimeline
        if (timeline.windowCount == 0) return null
        val idx = timeline.getPreviousWindowIndex(
            player.currentMediaItemIndex, player.repeatMode, player.shuffleModeEnabled
        )
        if (idx == C.INDEX_UNSET || idx == player.currentMediaItemIndex) return null
        return idx
    }

    /** True con sesión Radio/Jam activa: sin crossfade, manda
     *  el servidor. Se lee del flow de PlaybackManager, sin
     *  tocar el MediaController. */
    private fun jamSessionActive(): Boolean =
        (application as? AuralApp)?.playback?.jamModeActive?.value == true

    /**
     * Reproductor que ve la MediaSession. Solo intercepta
     * en sesión Radio/Jam y solo comandos cuyo controlador
     * de origen no es esta app
     * ([MediaSession.controllerForCurrentRequest]): el
     * controlador propio ya enruta en PlaybackManager y es
     * además el camino interno legítimo del puente Jam
     * (arrancar, pausa local, volver al directo, precarga,
     * avance a la precargada), que debe pasar intacto. Las
     * llamadas directas del servicio (alarma, micrófono,
     * fundido) no traen controlador y delegan igual. Los
     * comandos se siguen anunciando todos: los botones de
     * la notificación se pintan como siempre, solo cambia
     * a dónde va el toque.
     */
    private inner class JamRoomForwardingPlayer(
        delegate: ExoPlayer
    ) : ForwardingPlayer(delegate) {

        /** True si este comando es externo y hay sesión:
         *  lo resuelve la sala y el crudo no se toca. */
        private fun externalInJam(): Boolean {
            if (!jamSessionActive()) return false
            val controller =
                mediaSession?.controllerForCurrentRequest
                    ?: return false
            return controller.packageName != packageName
        }

        private fun roomControl(): JamRoomControl? =
            (application as? AuralApp)
                ?.playback?.jamRoomControl

        /**
         * Comando de un controlador externo (notificación,
         * auriculares, Auto) fuera de sesión: el salto funde
         * como en la app si el fundido al saltar está activo
         * (decisión bloque 4: consistente, no corte seco en
         * la notificación y fundido en la app). En sesión
         * Radio/Jam nunca: corte seco, manda el servidor
         * (bloque 2). El controlador propio ya decidió en
         * PlaybackManager y no se le dobla el fundido.
         */
        private fun externalSkipFade(): Boolean {
            if (jamSessionActive()) return false
            val controller =
                mediaSession?.controllerForCurrentRequest
                    ?: return false
            if (controller.packageName == packageName) {
                return false
            }
            return crossfadeEnabledCache &&
                (skipFadeEnabledCache || djMixEnabledCache)
        }

        override fun play() {
            if (externalInJam()) {
                roomControl()?.playPause(true)
                return
            }
            super.play()
        }

        override fun pause() {
            if (externalInJam()) {
                roomControl()?.playPause(false)
                return
            }
            super.pause()
        }

        override fun setPlayWhenReady(
            playWhenReady: Boolean
        ) {
            if (externalInJam()) {
                roomControl()?.playPause(playWhenReady)
                return
            }
            super.setPlayWhenReady(playWhenReady)
        }

        override fun stop() {
            // Parar desde fuera en sesión es pausar según
            // el rol, no tumbar el reproductor de la sala.
            if (externalInJam()) {
                roomControl()?.playPause(false)
                return
            }
            super.stop()
        }

        override fun seekTo(positionMs: Long) {
            if (externalInJam()) {
                roomControl()?.seek(positionMs)
                return
            }
            super.seekTo(positionMs)
        }

        override fun seekTo(
            mediaItemIndex: Int,
            positionMs: Long
        ) {
            if (externalInJam()) {
                val playback =
                    (application as? AuralApp)?.playback
                if (mediaItemIndex ==
                    wrappedPlayer.currentMediaItemIndex
                ) {
                    roomControl()?.seek(positionMs)
                } else {
                    playback?.routeJamExternalIndex(
                        mediaItemIndex
                    )
                }
                return
            }
            super.seekTo(mediaItemIndex, positionMs)
        }

        override fun seekToDefaultPosition() {
            if (externalInJam()) {
                roomControl()?.seek(0L)
                return
            }
            super.seekToDefaultPosition()
        }

        override fun seekToDefaultPosition(
            mediaItemIndex: Int
        ) {
            if (externalInJam()) {
                (application as? AuralApp)?.playback
                    ?.routeJamExternalIndex(mediaItemIndex)
                return
            }
            super.seekToDefaultPosition(mediaItemIndex)
        }

        override fun seekToNext() {
            if (externalInJam()) {
                roomControl()?.skipNext()
                return
            }
            if (externalSkipFade() && crossfadeToNext()) {
                return
            }
            super.seekToNext()
        }

        override fun seekToNextMediaItem() {
            if (externalInJam()) {
                roomControl()?.skipNext()
                return
            }
            if (externalSkipFade() && crossfadeToNext()) {
                return
            }
            super.seekToNextMediaItem()
        }

        override fun seekToPrevious() {
            if (externalInJam()) {
                roomControl()?.skipPrevious(direct = false)
                return
            }
            // Misma convención que la app: >3 s reinicia,
            // no salta ni funde a la anterior.
            if (wrappedPlayer.currentPosition <= 3_000L &&
                externalSkipFade() && crossfadeToPrev()
            ) {
                return
            }
            super.seekToPrevious()
        }

        override fun seekToPreviousMediaItem() {
            if (externalInJam()) {
                roomControl()?.skipPrevious(direct = true)
                return
            }
            if (externalSkipFade() && crossfadeToPrev()) {
                return
            }
            super.seekToPreviousMediaItem()
        }

        override fun seekBack() {
            if (externalInJam()) {
                roomControl()?.seekRelative(
                    -wrappedPlayer.seekBackIncrement
                )
                return
            }
            super.seekBack()
        }

        override fun seekForward() {
            if (externalInJam()) {
                roomControl()?.seekRelative(
                    wrappedPlayer.seekForwardIncrement
                )
                return
            }
            super.seekForward()
        }

        // Modo y velocidad los manda el directo en sesión.
        override fun setShuffleModeEnabled(
            shuffleModeEnabled: Boolean
        ) {
            if (externalInJam()) return
            super.setShuffleModeEnabled(shuffleModeEnabled)
        }

        override fun setRepeatMode(repeatMode: Int) {
            if (externalInJam()) return
            super.setRepeatMode(repeatMode)
        }

        override fun setPlaybackSpeed(speed: Float) {
            if (externalInJam()) return
            super.setPlaybackSpeed(speed)
        }

        override fun setPlaybackParameters(
            playbackParameters:
                androidx.media3.common.PlaybackParameters
        ) {
            if (externalInJam()) return
            super.setPlaybackParameters(playbackParameters)
        }

        // La cola en sesión es de la sala y su segundo item
        // es la precarga: un controlador externo no la
        // reescribe (asistente, Android Auto).
        override fun setMediaItem(mediaItem: MediaItem) {
            if (externalInJam()) return
            super.setMediaItem(mediaItem)
        }

        override fun setMediaItem(
            mediaItem: MediaItem,
            resetPosition: Boolean
        ) {
            if (externalInJam()) return
            super.setMediaItem(mediaItem, resetPosition)
        }

        override fun setMediaItem(
            mediaItem: MediaItem,
            startPositionMs: Long
        ) {
            if (externalInJam()) return
            super.setMediaItem(mediaItem, startPositionMs)
        }

        override fun setMediaItems(
            mediaItems: MutableList<MediaItem>
        ) {
            if (externalInJam()) return
            super.setMediaItems(mediaItems)
        }

        override fun setMediaItems(
            mediaItems: MutableList<MediaItem>,
            resetPosition: Boolean
        ) {
            if (externalInJam()) return
            super.setMediaItems(mediaItems, resetPosition)
        }

        override fun setMediaItems(
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long
        ) {
            if (externalInJam()) return
            super.setMediaItems(
                mediaItems, startIndex, startPositionMs
            )
        }

        override fun addMediaItem(mediaItem: MediaItem) {
            if (externalInJam()) return
            super.addMediaItem(mediaItem)
        }

        override fun addMediaItem(
            index: Int,
            mediaItem: MediaItem
        ) {
            if (externalInJam()) return
            super.addMediaItem(index, mediaItem)
        }

        override fun addMediaItems(
            mediaItems: MutableList<MediaItem>
        ) {
            if (externalInJam()) return
            super.addMediaItems(mediaItems)
        }

        override fun addMediaItems(
            index: Int,
            mediaItems: MutableList<MediaItem>
        ) {
            if (externalInJam()) return
            super.addMediaItems(index, mediaItems)
        }

        override fun removeMediaItem(index: Int) {
            if (externalInJam()) return
            super.removeMediaItem(index)
        }

        override fun removeMediaItems(
            fromIndex: Int,
            toIndex: Int
        ) {
            if (externalInJam()) return
            super.removeMediaItems(fromIndex, toIndex)
        }

        override fun replaceMediaItem(
            index: Int,
            mediaItem: MediaItem
        ) {
            if (externalInJam()) return
            super.replaceMediaItem(index, mediaItem)
        }

        override fun replaceMediaItems(
            fromIndex: Int,
            toIndex: Int,
            mediaItems: MutableList<MediaItem>
        ) {
            if (externalInJam()) return
            super.replaceMediaItems(
                fromIndex, toIndex, mediaItems
            )
        }

        override fun moveMediaItem(
            currentIndex: Int,
            newIndex: Int
        ) {
            if (externalInJam()) return
            super.moveMediaItem(currentIndex, newIndex)
        }

        override fun moveMediaItems(
            fromIndex: Int,
            toIndex: Int,
            newIndex: Int
        ) {
            if (externalInJam()) return
            super.moveMediaItems(fromIndex, toIndex, newIndex)
        }

        override fun clearMediaItems() {
            if (externalInJam()) return
            super.clearMediaItems()
        }
    }

    /**
     * Cancela el fundido al entrar en Radio/Jam: si corría, se
     * aborta (segunda voz en pausa, volumen principal a 1); si
     * solo estaba preparado, abortFade no limpia el índice
     * (sale temprano sin fundido activo), así que se limpia
     * aquí. Al salir de la sesión, el vigilante vuelve a
     * preparar desde cero según el ajuste.
     */
    private fun abortFadeForJamSession() {
        if (crossfadeActive) abortFade()
        fadePreparedForIndex = -1
    }

    /** Vigilancia del final de la canción: prepara y dispara el fundido. */
    private fun fadeWatchTick() {
        // Radio/Jam: ni preparar ni arrancar fundido, y si uno
        // venía preparado o corriendo de antes de entrar, se
        // cancela aquí aunque la colección del flow no lo
        // hubiera visto todavía. Va antes que el resto de
        // guardas: con un fundido corriendo, la guarda de
        // crossfadeActive de abajo saldría sin cancelarlo.
        if (jamSessionActive()) {
            abortFadeForJamSession()
            return
        }
        val main = mediaSession?.player ?: return
        // Con playWhenReady basta: si la principal entra en
        // BUFFERING justo al final, el fundido igual debe
        // poder arrancar con el colchón de la siguiente.
        if (!main.playWhenReady || crossfadeActive) return
        if (main.playbackState == Player.STATE_IDLE ||
            main.playbackState == Player.STATE_ENDED
        ) return
        if (!crossfadeEnabledCache) return
        // Con parada programada no hay fundido: la canción termina y la
        // pausa la gestiona PlaybackManager como siempre.
        if ((application as? AuralApp)?.playback?.stopMode?.value != null) return
        // Repetir una: la "siguiente" es la misma canción, no se funde.
        if (main.repeatMode == Player.REPEAT_MODE_ONE) return
        val duration = main.duration
        if (duration <= 0) return
        val nextIndex = nextWindowIndex(main) ?: return
        val fadeMs = crossfadeSecondsCache * 1000L
        val remaining = duration - main.currentPosition
        // Preparar la siguiente con margen amplio: una canción
        // online tarda en resolver y cargar su colchón, y con
        // 5 s el fundido arrancaba en seco. Si la cola cambió,
        // el índice ya no vale.
        if (fadePreparedForIndex != nextIndex) {
            if (remaining <= fadeMs + 20_000) prepareFadePlayer(nextIndex)
            return
        }
        if (remaining <= fadeMs + 250) {
            // Solo fundir con colchón real ya cargado en la
            // siguiente; si no llegó, esperar al próximo tick
            // (y si la canción termina antes, la transición
            // normal la hace sonar sin fundido).
            val fade = fadePlayer ?: return
            val cushionNeeded = fadeMs + 2_000
            val fadeDuration = fade.duration
            val needed = if (fadeDuration > 0) minOf(cushionNeeded, fadeDuration)
            else cushionNeeded
            if (fade.bufferedPosition >= needed) startFade(nextIndex)
        }
    }

    /**
     * Carga en el segundo reproductor la cola completa (en el orden del
     * timeline del principal) empezando en [targetIndex], lista para
     * sonar en silencio. El aleatorio se conserva trasplantando el
     * orden exacto del principal: setMediaItems vuelve a barajar
     * (cloneAndSet), así que después se fija ese mismo orden con
     * DefaultShuffleOrder. (Antes se fijaba un orden identidad sobre
     * la lista en orden de timeline: tras el fundido el interruptor
     * seguía en true pero la cola sonaba en orden, sin aleatorio.)
     */
    private fun prepareFadePlayer(targetIndex: Int): Boolean {
        val main = mediaSession?.player ?: return false
        val fade = fadePlayer ?: return false
        if (main.mediaItemCount == 0 || targetIndex !in 0 until main.mediaItemCount) return false
        return try {
            val items = (0 until main.mediaItemCount).map { main.getMediaItemAt(it) }
            fade.volume = 0f
            // Orden aleatorio vigente del principal, recorrido del
            // timeline antes de tocar el segundo reproductor.
            val shuffleOrder = if (main.shuffleModeEnabled) {
                val timeline = main.currentTimeline
                val order = ArrayList<Int>(items.size)
                var idx = timeline.getFirstWindowIndex(true)
                while (idx != C.INDEX_UNSET && idx !in order &&
                    order.size < items.size
                ) {
                    order += idx
                    idx = timeline.getNextWindowIndex(
                        idx, Player.REPEAT_MODE_OFF, true
                    )
                }
                if (order.size < items.size) {
                    for (i in items.indices) if (i !in order) order += i
                }
                order.toIntArray()
            } else null
            fade.setMediaItems(items, targetIndex, 0L)
            fade.shuffleModeEnabled = main.shuffleModeEnabled
            fade.repeatMode = main.repeatMode
            if (shuffleOrder != null) {
                fade.setShuffleOrder(
                    ShuffleOrder.DefaultShuffleOrder(
                        shuffleOrder, System.nanoTime()
                    )
                )
            } else {
                fade.setShuffleOrder(
                    ShuffleOrder.UnshuffledShuffleOrder(items.size)
                )
            }
            // Mezcla DJ: la que entra toma el tempo de la que sale (o
            // suena a su tempo si son doble/mitad); sin mezcla, la
            // segunda voz copia la velocidad del usuario, como antes.
            // La mezcla solo aplica si la que sale Y la que entra
            // son locales: si alguna suena en línea, la transición
            // es crossfade normal, aunque haya BPM guardado.
            val bothLocal = isLocalMediaItem(main.currentMediaItem) &&
                isLocalMediaItem(items[targetIndex])
            val match = if (djMixEnabledCache && bothLocal) {
                val outId = main.currentMediaItem?.mediaId?.toLongOrNull()
                val inId = items[targetIndex].mediaId.toLongOrNull()
                BpmAnalysis.matchTempo(
                    bpmOutRaw = outId?.let { bpmCache[it] },
                    bpmInRaw = inId?.let { bpmCache[it] },
                    speedOut = main.playbackParameters.speed,
                    baseSpeed = userSpeed
                )
            } else null
            fadeTargetRate = match?.rate ?: main.playbackParameters.speed
            fadeBassSwap = match?.bassSwap ?: false
            if (match != null) {
                setDjRate(fade, fadeTargetRate)
            } else {
                fade.setPlaybackParameters(main.playbackParameters)
            }
            fade.prepare()
            fade.playWhenReady = false
            fadePreparedForIndex = targetIndex
            // Portada grande entrante precargada ya: al arrancar el
            // fundido la capa visual no espera decodificación.
            (application as? AuralApp)?.playback?.preloadCrossfadeCover(
                items[targetIndex].mediaId.toLongOrNull()
            )
            true
        } catch (_: Exception) {
            fadePreparedForIndex = -1
            false
        }
    }

    /** Arranca el fundido hacia [targetIndex]. Devuelve false si no se pudo. */
    private fun startFade(targetIndex: Int): Boolean {
        // Radio/Jam: nunca fundir, ni automático ni al saltar;
        // false deja al llamador hacer el corte normal.
        if (jamSessionActive()) return false
        val main = mediaSession?.player ?: return false
        val fade = fadePlayer ?: return false
        if (crossfadeActive || !crossfadeEnabledCache) return false
        if ((application as? AuralApp)?.playback?.stopMode?.value != null) return false
        if (targetIndex == main.currentMediaItemIndex ||
            targetIndex !in 0 until main.mediaItemCount
        ) return false
        if (fadePreparedForIndex != targetIndex && !prepareFadePlayer(targetIndex)) return false
        // Fundido efectivo: el ajuste, limitado a la mitad de cada canción
        // para que las cortas también fundan en vez de saltarse el efecto.
        val durMain = main.duration.takeIf { it > 0 } ?: return false
        val durTarget = fade.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        val effective = minOf(crossfadeSecondsCache * 1000L, durMain / 2, durTarget / 2)
        if (effective < 1000) return false
        fadeEffectiveMs = effective
        crossfadeActive = true
        // Fundido visual: se publica SOLO el arranque (desde/hacia y
        // duración efectiva); la UI anima la portada entrante
        // localmente a ritmo de pantalla. Publicar el avance en cada
        // paso de 50 ms lo hacía ir a tirones (20 fps) y recomponía
        // medio Now Playing por paso.
        (application as? AuralApp)?.playback?.publishCrossfadeVisual(
            main.currentMediaItem?.mediaId?.toLongOrNull(),
            main.getMediaItemAt(targetIndex).mediaId.toLongOrNull(),
            effective,
            ++crossfadeVisualSeq
        )
        // Un glide anterior no sigue: la nueva mezcla manda.
        stopTempoRecovery()
        fade.volume = 0f
        fade.playWhenReady = true
        // Cambio de bajos: la que sale pierde los graves y la que entra
        // los gana, durante el fundido (misma t que el volumen).
        val bassSwap = fadeBassSwap
        val savedBassDb = if (bassSwap) EqualizerManager.getSavedBandLevelDb(0) else 0
        val minBassDb = if (bassSwap) EqualizerManager.levelRangeDb().first else 0
        if (bassSwap) EqualizerManager.bassSwapActive = true
        rampJob?.cancel()
        rampJob = serviceScope.launch {
            while (crossfadeActive) {
                // t avanza con la posición real de la segunda voz: si se
                // pausa en pleno fundido, la rampa se congela y sigue al
                // reanudar, sin saltos de volumen.
                val t = (fade.currentPosition.toFloat() / fadeEffectiveMs).coerceIn(0f, 1f)
                fade.volume = sin(t * PI / 2).toFloat()
                main.volume = cos(t * PI / 2).toFloat()
                if (bassSwap) {
                    val outBass = (savedBassDb + (minBassDb - savedBassDb) * t).roundToInt()
                    val inBass = (minBassDb + (savedBassDb - minBassDb) * t).roundToInt()
                    EqualizerManager.setBandLevelTransient(false, 0, outBass)
                    EqualizerManager.setBandLevelTransient(true, 0, inBass)
                } else if (main.playbackParameters.speed != fade.playbackParameters.speed ||
                    main.playbackParameters.pitch != fade.playbackParameters.pitch
                ) {
                    // Sin mezcla, la segunda voz sigue a la principal si
                    // el usuario cambia la velocidad en pleno fundido.
                    // Con mezcla no: su velocidad es el tempo igualado.
                    fade.setPlaybackParameters(main.playbackParameters)
                }
                if (t >= 1f) {
                    finishFade()
                    break
                }
                delay(50)
            }
        }
        return true
    }

    /** Cierra el fundido: la segunda voz queda de principal y se intercambian los papeles. */
    private fun finishFade() {
        if (!crossfadeActive) return
        crossfadeActive = false
        // Cierre completado, no cancelación: la capa visual se
        // mantiene a alpha 1 hasta que la actual ya sea la entrante
        // (limpiarla aquí revelaba unos frames la portada saliente,
        // porque el cambio de canción llega asíncrono al controlador).
        (application as? AuralApp)?.playback?.finishCrossfadeVisual()
        rampJob?.cancel()
        rampJob = null
        val oldMain = sessionRawPlayer() ?: return
        val fade = fadePlayer ?: return
        fade.volume = 1f
        oldMain.volume = 0f
        // Pausar antes del cambio: si no, al terminar su canción avanzaría
        // solo a la siguiente y sonaría dos veces.
        oldMain.pause()
        mediaSession?.setPlayer(wrapperFor(fade))
        fadePlayer = oldMain
        fadePreparedForIndex = -1
        // Los papeles se intercambian también en el ecualizador: cada
        // juego de efectos sigue a su sesión (re-crear el juego
        // principal con init() dejaba al nuevo principal con DOS EQs
        // y a la reserva sin ninguno).
        EqualizerManager.swapRoles()
        // Los bajos vuelven a su nivel: la nueva principal ya está en
        // el suyo (la rampa terminó ahí) y la reserva se restaura.
        if (fadeBassSwap) {
            EqualizerManager.setBandLevelTransient(
                true, 0, EqualizerManager.getSavedBandLevelDb(0)
            )
            EqualizerManager.bassSwapActive = false
        }
        fadeBassSwap = false
        // La que entra venía al tempo de la que sale: vuelve sola a la
        // velocidad del usuario en ~30 s (si no era ya esa).
        if (fadeTargetRate != userSpeed) {
            startTempoRecovery(fromRate = fadeTargetRate, toRate = userSpeed)
        }
        fadeTargetRate = 1f
    }

    /** Cancela el fundido y deja todo como estaba (sin cambiar de canción). */
    private fun abortFade() {
        if (!crossfadeActive) return
        crossfadeActive = false
        (application as? AuralApp)?.playback?.clearCrossfadeVisual()
        rampJob?.cancel()
        rampJob = null
        fadePlayer?.pause()
        fadePlayer?.volume = 0f
        mediaSession?.player?.volume = 1f
        fadePreparedForIndex = -1
        // Los bajos vuelven a su nivel en los dos juegos.
        if (fadeBassSwap) {
            val saved = EqualizerManager.getSavedBandLevelDb(0)
            EqualizerManager.setBandLevelTransient(false, 0, saved)
            EqualizerManager.setBandLevelTransient(true, 0, saved)
            EqualizerManager.bassSwapActive = false
        }
        fadeBassSwap = false
        fadeTargetRate = 1f
    }

    /** Fundido al saltar a la siguiente (lo pide PlaybackManager).
     *  En Radio/Jam devuelve false y PlaybackManager hace el
     *  salto normal, sin fundido. */
    private fun crossfadeToNext(): Boolean {
        if (jamSessionActive()) return false
        val main = mediaSession?.player ?: return false
        val target = nextWindowIndex(main) ?: return false
        return startFade(target)
    }

    /** Fundido al saltar a la anterior (lo pide PlaybackManager).
     *  En Radio/Jam devuelve false y PlaybackManager hace el
     *  salto normal, sin fundido. */
    private fun crossfadeToPrev(): Boolean {
        if (jamSessionActive()) return false
        val main = mediaSession?.player ?: return false
        val target = prevWindowIndex(main) ?: return false
        return startFade(target)
    }

    // =======================================================================
    // MEZCLA DJ: vuelta al tempo + análisis de BPM
    // =======================================================================

    /** Para el glide de vuelta al tempo (sin tocar la velocidad). */
    private fun stopTempoRecovery() {
        tempoRecoveryJob?.cancel()
        tempoRecoveryJob = null
    }

    /**
     * Velocidad DJ en modo varispeed: el tono sigue al ajuste de tempo
     * (pitch = rate / userSpeed), como un pitch fader. Así el ajuste
     * DJ no pasa por el estiramiento de tiempo de Sonic, que era la
     * fuente de los artifacts del glide (issue #3). Al volver a
     * [userSpeed], el pitch queda en 1 (tono normal).
     */
    private fun setDjRate(player: Player, rate: Float) {
        val pitch = if (userSpeed > 0f) rate / userSpeed else 1f
        val target = androidx.media3.common.PlaybackParameters(rate, pitch)
        if (!samePlaybackParameters(player.playbackParameters, target)) {
            player.setPlaybackParameters(target)
        }
    }

    /** True si dos parámetros de reproducción son el mismo a
     *  efectos prácticos: reaplicar los mismos reinicia el
     *  procesado de audio y se oye un bajón de calidad de
     *  medio segundo (p. ej. tras buscar con el slider). */
    private fun samePlaybackParameters(
        a: androidx.media3.common.PlaybackParameters,
        b: androidx.media3.common.PlaybackParameters
    ): Boolean = abs(a.speed - b.speed) < 0.001f &&
        abs(a.pitch - b.pitch) < 0.001f

    /** Deja la velocidad en la que el usuario tiene puesta,
     *  solo si de verdad difiere: en el seek normal ya es la
     *  suya y reaplicarla degradaba el audio medio segundo. */
    private fun resetSpeedToUser() {
        // En sesión la velocidad es la micro de sincronía
        // del controlador: un seek de sala no la pisa con
        // la del usuario (el controlador cree que sigue
        // aplicada y no la repondría).
        if (jamSessionActive()) return
        val main = mediaSession?.player ?: return
        val target = androidx.media3.common.PlaybackParameters(userSpeed, 1f)
        if (!samePlaybackParameters(main.playbackParameters, target)) {
            main.setPlaybackParameters(target)
        }
    }

    /**
     * Vuelta al tempo: la velocidad vuelve sola de [fromRate] a [toRate]
     * en ~30 s. Se congela en pausa (solo avanza lo que suena) y se
     * cancela al saltar, cambiar de canción o tocar la velocidad a mano.
     */
    private fun startTempoRecovery(fromRate: Float, toRate: Float) {
        tempoRecoveryJob?.cancel()
        val totalMs = 30_000L
        tempoRecoveryJob = serviceScope.launch {
            val songId = mediaSession?.player?.currentMediaItem?.mediaId
                ?: return@launch
            var playedMs = 0L
            while (playedMs < totalMs) {
                val main = mediaSession?.player ?: break
                if (main.currentMediaItem?.mediaId != songId) break
                if (main.playbackState == Player.STATE_IDLE ||
                    main.playbackState == Player.STATE_ENDED
                ) break
                if (main.isPlaying) {
                    // Pasos de 200 ms en modo varispeed (setDjRate): el
                    // tono sigue al tempo y no hay estiramiento Sonic
                    // que reajustar, así que los pasos pueden ser finos
                    // sin producir los artifacts del glide anterior.
                    playedMs += 200
                    val t = (playedMs.toFloat() / totalMs).coerceIn(0f, 1f)
                    // Curva ease-in-out (coseno) en vez de rampa lineal
                    // (issue #3): el cambio de velocidad es más lento al
                    // principio y al final del glide — donde el oído caza
                    // los pasos — y más rápido en el centro.
                    val eased = (1f - kotlin.math.cos(t * kotlin.math.PI.toFloat())) / 2f
                    val rate = fromRate + (toRate - fromRate) * eased
                    lastGlideSpeed = rate
                    setDjRate(main, rate)
                    delay(200)
                } else {
                    delay(200)
                }
            }
            // Cierre: velocidad exacta del usuario (sin decimales a
            // medias). Solo si el glide terminó y sigue la misma canción.
            if (playedMs >= totalMs) {
                val main = mediaSession?.player
                if (main != null && main.currentMediaItem?.mediaId == songId &&
                    main.playbackParameters.speed != toRate
                ) {
                    lastGlideSpeed = toRate
                    setDjRate(main, toRate)
                }
            }
            tempoRecoveryJob = null
        }
    }

    /**
     * Análisis de BPM en segundo plano: al cambiar de canción se
     * analiza la actual y las 3 siguientes de la cola (las que van a
     * necesitar el BPM), una por una y en orden. Las ya analizadas no
     * se repiten. No depende de que la Mezcla DJ esté activada: así la
     * biblioteca se cubre sola mientras se escucha normal.
     */
    private fun startBpmAnalysis() {
        val app = application as? AuralApp ?: return
        serviceScope.launch {
            app.playback.state.collect { playerState ->
                val songId = playerState.currentSong?.id ?: return@collect
                if (songId == lastAnalyzedSongId) return@collect
                lastAnalyzedSongId = songId
                triggerBpmAnalysis(songId)
                if (endlessDjSession) {
                    endlessRecentlyPlayed.addLast(songId)
                    while (endlessRecentlyPlayed.size > ENDLESS_RECENT_CAP) {
                        endlessRecentlyPlayed.removeFirst()
                    }
                    refillEndlessQueueIfNeeded()
                    reorderDjTail()
                }
            }
        }
    }

    private fun triggerBpmAnalysis(currentSongId: Long) {
        val player = mediaSession?.player ?: return
        val app = application as? AuralApp ?: return
        // Al abrir, la cola restaurada se está aplicando (setMediaItems)
        // mientras el estado ya se publicó: currentMediaItemIndex puede
        // ser >= 0 con el timeline todavía vacío, y getMediaItemAt
        // revienta con IndexOutOfBoundsException (crash al abrir).
        // Se lee el timeline UNA vez y se camina solo sobre esa foto,
        // con los índices acotados a ella; si la foto no cuadra con la
        // canción que disparó el análisis, se sale y el próximo cambio
        // lo reintenta. El análisis nunca debe tumbar la app.
        val timeline = player.currentTimeline
        if (timeline.isEmpty) return
        val currentIndex = player.currentMediaItemIndex
        if (currentIndex < 0 || currentIndex >= timeline.windowCount) return
        val window = Timeline.Window()
        val currentItem = timeline.getWindow(currentIndex, window).mediaItem
        if (currentItem.mediaId.toLongOrNull() != currentSongId) return
        // Solo archivos locales: el análisis de BPM nunca se
        // dispara por streaming (analizar una canción online
        // costaría datos móviles del usuario). Las descargas
        // cuentan como locales porque suenan desde el archivo.
        val wanted = ArrayList<Pair<Long, android.net.Uri>>()
        val currentUri = currentItem.localConfiguration?.uri
        if (currentUri != null && isLocalMediaItem(currentItem)) {
            wanted += currentSongId to currentUri
        }
        var idx = currentIndex
        var steps = 0
        while (steps < 3) {
            val next = nextWindowIndexFrom(timeline, player, idx) ?: break
            if (next < 0 || next >= timeline.windowCount) break
            val item = timeline.getWindow(next, window).mediaItem
            val id = item.mediaId.toLongOrNull()
            val uri = item.localConfiguration?.uri
            if (id != null && uri != null && isLocalMediaItem(item)) {
                wanted += id to uri
            }
            idx = next
            steps++
        }
        if (wanted.isEmpty()) return
        analysisJob?.cancel()
        analysisJob = serviceScope.launch(Dispatchers.IO) {
            for ((id, uri) in wanted) {
                if (id in analyzedIds || id in analyzingIds) continue
                if (bpmCache.containsKey(id)) {
                    analyzedIds += id
                    continue
                }
                // El análisis NO corre mientras el glide está activo:
                // decodificar 75 s + analizar (autocorrelación) a la vez
                // que Sonic estira el tiempo satura la CPU y se oye el
                // tirón al volver al tempo. El glide dura 30 s como
                // mucho y el BPM no corre prisa (la siguiente transición
                // está a minutos). La espera va ANTES de marcar el id
                // como analizando: si cancelan el trabajo esperando,
                // la canción se reintenta en el próximo cambio.
                while (tempoRecoveryJob?.isActive == true) delay(500)
                // Con batería baja sin cargar no se inician
                // análisis nuevos (el empezado termina). Se
                // reanuda al cargar o superar el umbral: el
                // próximo cambio de canción lo reintenta.
                if (isBatteryLowNotCharging()) break
                analyzingIds += id
                try {
                    val bpm = BpmAnalysis.analyzeBpm(this@MusicService, uri)
                    if (bpm != null) {
                        app.settings.setBpm(id, bpm)
                    }
                    analyzedIds += id
                } catch (_: Exception) {
                    // El análisis nunca debe romper la reproducción
                } finally {
                    analyzingIds -= id
                }
            }
        }
    }

    // =======================================================================
    // SESIÓN DJ INFINITA: la cola no se acaba nunca. Arranca con toda la
    // biblioteca mezclada; cada BPM nuevo reordena la cola que viene por
    // tempo (la más cercana primero, doble/mitad como cercanos) y cuando
    // quedan pocas canciones se rellena sola sin repetir las recientes.
    // Nunca se mueve la que suena ni la siguiente (el fundido la tiene
    // preparada) y no se reordena en mitad de un fundido ni con el
    // aleatorio o la repetición activados (entonces manda el usuario).
    // =======================================================================

    /**
     * Arranca el MOTOR de la sesión infinita: construye el pool con toda
     * la biblioteca (para rellenar) y activa el reorden por tempo. La
     * COLA ya la puso el cliente (PlaybackManager.playDjQueue): el
     * servicio nunca toca los media items al arrancar, solo reordena y
     * rellena lo que suena. Si el flag se apagó mientras se escaneaba,
     * no se arranca nada.
     */
    private fun startEndlessEngine() {
        serviceScope.launch {
            val app = application as? AuralApp ?: return@launch
            val songs = withContext(Dispatchers.IO) {
                MusicRepository(this@MusicService).scanSongs()
            }.filter { isServiceFolderVisible(it.folderPath) }
            if (songs.isEmpty()) return@launch
            if (!app.playback.endlessDjActive.value) return@launch
            endlessPoolFolders = songs.associate { it.id to it.folderPath }
            endlessPool = songs.map { song ->
                MediaItem.Builder()
                    .setMediaId(song.id.toString())
                    .setUri(song.uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(song.title)
                            .setArtist(song.artist)
                            .setAlbumTitle(song.album)
                            .build()
                    )
                    .build()
            }
            endlessRecentlyPlayed.clear()
            endlessDjSession = true
        }
    }

    /** Reordena la cola que viene (desde la tercera en adelante) por tempo. */
    private fun reorderDjTail() {
        if (!endlessDjSession || !djMixEnabledCache) return
        if (crossfadeActive) return
        // Durante el glide de vuelta al tempo no se toca la cola
        // (issue #3): los moveMediaItem compiten con el reproductor
        // justo cuando Sonic está estirando el tiempo. El reorden se
        // dispara otra vez con el próximo BPM o cambio de canción.
        if (tempoRecoveryJob?.isActive == true) return
        val player = mediaSession?.player ?: return
        if (player.shuffleModeEnabled || player.repeatMode != Player.REPEAT_MODE_OFF) return
        val timeline = player.currentTimeline
        if (timeline.isEmpty) return
        val currentIndex = player.currentMediaItemIndex
        if (currentIndex < 0 || currentIndex >= timeline.windowCount) return
        // Ancla: el BPM de la siguiente (la que va a mezclar). Si aún no
        // tiene BPM, el de la que suena. Sin ancla no se puede ordenar.
        val window = Timeline.Window()
        val nextIndex = nextWindowIndexFrom(timeline, player, currentIndex) ?: return
        val nextId = timeline.getWindow(nextIndex, window).mediaItem.mediaId.toLongOrNull()
        val currentId = timeline.getWindow(currentIndex, window).mediaItem.mediaId.toLongOrNull()
        val anchor = (nextId?.let { bpmCache[it] } ?: currentId?.let { bpmCache[it] })
            ?.let { BpmAnalysis.foldBpm(it) } ?: return
        // Cola que viene: desde la tercera en adelante. La siguiente no
        // se toca: el fundido ya la tiene preparada.
        val tailStart = currentIndex + 2
        if (tailStart >= timeline.windowCount) return
        val tailIds = ArrayList<Long>(timeline.windowCount - tailStart)
        for (i in tailStart until timeline.windowCount) {
            timeline.getWindow(i, window).mediaItem.mediaId.toLongOrNull()?.let { tailIds += it }
        }
        if (tailIds.size < 2) return
        val ordered = orderByTempo(tailIds, anchor)
        if (ordered == tailIds) return
        // Aplicar el orden con moveMediaItem, espejando cada movimiento
        // en la lista local para no perder la cuenta de los índices.
        val mirror = tailIds.toMutableList()
        for (pos in ordered.indices) {
            val id = ordered[pos]
            val from = mirror.indexOf(id)
            if (from < 0 || from == pos) continue
            player.moveMediaItem(tailStart + from, tailStart + pos)
            mirror.removeAt(from)
            mirror.add(pos, id)
        }
    }

    /** Cadena por tempo: cada id sigue al más cercano en BPM (doble/mitad
     *  como cercanos). Los sin BPM van al final, en su orden actual: ya
     *  se ordenarán cuando se analicen. */
    /** Cadena de tempo: la lógica pura vive en BpmAnalysis (la usa también el ViewModel). */
    private fun orderByTempo(ids: List<Long>, anchorBpm: Float): List<Long> =
        BpmAnalysis.orderByTempo(ids, bpmCache, anchorBpm)

    /** Si quedan pocas canciones en la cola, la rellena con canciones del
     *  pool que no estén en la cola ni hayan sonado hace poco. Si no queda
     *  ninguna elegible, se olvida el historial reciente (salvo la que
     *  suena y la siguiente) y se reintenta: la sesión no se acaba nunca. */
    private fun refillEndlessQueueIfNeeded() {
        if (!endlessDjSession) return
        // Igual que el reorden: durante el glide no se toca la cola
        // (issue #3); el relleno se reintenta en la próxima transición.
        if (tempoRecoveryJob?.isActive == true) return
        val player = mediaSession?.player ?: return
        val timeline = player.currentTimeline
        if (timeline.isEmpty) return
        val currentIndex = player.currentMediaItemIndex
        if (currentIndex < 0 || currentIndex >= timeline.windowCount) return
        if (timeline.windowCount - currentIndex - 1 > ENDLESS_REFILL_THRESHOLD) return
        val window = Timeline.Window()
        val inQueue = HashSet<Long>()
        for (i in 0 until timeline.windowCount) {
            timeline.getWindow(i, window).mediaItem.mediaId.toLongOrNull()?.let { inQueue += it }
        }
        val keepRecent = HashSet<Long>()
        timeline.getWindow(currentIndex, window).mediaItem.mediaId.toLongOrNull()?.let { keepRecent += it }
        nextWindowIndexFrom(timeline, player, currentIndex)?.let { ni ->
            timeline.getWindow(ni, window).mediaItem.mediaId.toLongOrNull()?.let { keepRecent += it }
        }
        // Ocultas vigentes en este momento: si una carpeta se
        // ocultó con la sesión andando, el relleno deja de traerla.
        fun eligible(id: Long): Boolean =
            id !in inQueue && id !in endlessRecentlyPlayed &&
                endlessPoolFolders[id]?.let { isServiceFolderVisible(it) } == true
        var candidates = endlessPool
            .mapNotNull { it.mediaId.toLongOrNull() }
            .filter { eligible(it) }
        if (candidates.isEmpty()) {
            endlessRecentlyPlayed.removeAll { it !in keepRecent }
            candidates = endlessPool
                .mapNotNull { it.mediaId.toLongOrNull() }
                .filter { eligible(it) }
            if (candidates.isEmpty()) return
        }
        val wanted = candidates.toSet()
        player.addMediaItems(endlessPool.filter { it.mediaId.toLongOrNull() in wanted })
    }

    // =======================================================================
    // ISLA DINÁMICA (v1.0.7): overlay con WindowManager.
    // Visible solo si: activada en ajustes + hay canción cargada + app en
    // segundo plano. Requiere permiso SYSTEM_ALERT_WINDOW.
    // =======================================================================

    private var islandView: ComposeView? = null
    private var islandParams: WindowManager.LayoutParams? = null
    private var islandLifecycle: IslandLifecycleOwner? = null
    // La X oculta la isla "por ahora" (NO la apaga en ajustes): reaparece con
    // canción nueva, cambio de play/pausa o al salir y volver a entrar a Aural.
    private var islandDismissed = false
    private var lastIslandSongId: Long? = null
    private var lastIslandPlaying: Boolean? = null
    private var lastIslandForeground: Boolean? = null
    private val windowManager: WindowManager by lazy {
        getSystemService(WINDOW_SERVICE) as WindowManager
    }

    private fun startIslandOverlay() {
        val app = application as? AuralApp ?: return
        serviceScope.launch {
            combine(
                app.settings.islandEnabled,
                app.playback.state,
                app.isForeground
            ) { enabled, playerState, foreground ->
                Triple(enabled, playerState, foreground)
            }.collect { (enabled, playerState, foreground) ->
                val songId = playerState.currentSong?.id
                val playing = playerState.isPlaying
                if (songId != lastIslandSongId || playing != lastIslandPlaying ||
                    (lastIslandForeground == true && !foreground)
                ) {
                    islandDismissed = false
                }
                lastIslandSongId = songId
                lastIslandPlaying = playing
                lastIslandForeground = foreground
                val show = enabled &&
                        songId != null &&
                        !foreground &&
                        !islandDismissed &&
                        Settings.canDrawOverlays(this@MusicService)
                if (show) showIslandOverlay() else hideIslandOverlay()
            }
        }
    }

    private fun showIslandOverlay() {
        if (islandView != null) return
        val app = application as? AuralApp ?: return
        // Posición FIJA: centrada, justo debajo de la barra de estado
        // (donde cae el orificio de la cámara). Sin arrastre.
        val density = resources.displayMetrics.density
        val statusBarId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusBarPx = if (statusBarId > 0) resources.getDimensionPixelSize(statusBarId)
        else (24 * density).toInt()
        val params = WindowManager.LayoutParams(
            // v1.0.8: tamaño exacto de la píldora (ver collapsedWindowPx())
            // en vez de WRAP_CONTENT, para no bloquear toques fuera de ella.
            collapsedWindowPx().first,
            collapsedWindowPx().second,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            // -16dp: compensa el padding anti-recorte de la sombra para
            // que la píldora quede a statusBar + 10dp como antes.
            y = statusBarPx + (10 * density).toInt() - (16 * density).toInt()
        }
        val composeView = ComposeView(this).apply {
            // El servicio no es un LifecycleOwner; se usa un ciclo de vida
            // manual mínimo para que Compose funcione en el overlay.
            // OJO: el SavedStateRegistry debe hacer attach con el lifecycle
            // en INITIALIZED (si no, SavedStateRegistryController lanza
            // "Restarter must be created only during owner's initialization stage").
            val owner = IslandLifecycleOwner()
            val savedStateOwner = IslandSavedStateOwner(owner.lifecycle)
            owner.doResume()
            islandLifecycle = owner
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(IslandViewModelStoreOwner())
            setViewTreeSavedStateRegistryOwner(savedStateOwner)
            setContent {
                // La isla vive en un overlay del servicio: se envuelve en el
                // tema guardado para que siga al tema de la app.
                val themeName by app.settings.appTheme
                    .collectAsState(initial = "BOSQUE")
                val theme = try {
                    AppTheme.valueOf(themeName)
                } catch (_: Exception) {
                    AppTheme.BOSQUE
                }
                AuralTheme(theme = theme) {
                    IslandOverlayContent(
                        app = app,
                        onClose = {
                            // La X la oculta por ahora; NO toca el ajuste.
                            islandDismissed = true
                            hideIslandOverlay()
                        },
                        onWindowSync = { w, h -> syncIslandWindow(w, h) }
                    )
                }
            }
        }
        try {
            windowManager.addView(composeView, params)
            islandView = composeView
            islandParams = params
        } catch (_: Exception) {
            // Sin permiso de overlay o fallo del WindowManager: no se muestra.
            islandView = null
            islandParams = null
        }
    }

    // La ventana sigue el morph de la isla cuadro por cuadro (vía
    // onWindowSync): +32dp de aire para que la sombra (14dp) respire sin
    // recortarse. Sin saltos instantáneos de tamaño, que en algunos equipos
    // descentraban la píldora unos milisegundos (se veía como un panel que
    // entraba desde la derecha al abrir, o una pill desde la izquierda al
    // cerrar). La gravedad la mantiene siempre centrada.
    private fun syncIslandWindow(wDp: Float, hDp: Float) {
        val view = islandView ?: return
        val params = islandParams ?: return
        val metrics = resources.displayMetrics
        val d = metrics.density
        params.width = ((wDp + 32f) * d).toInt()
            .coerceAtMost(metrics.widthPixels)
        params.height = ((hDp + 32f) * d).toInt()
            .coerceAtMost(metrics.heightPixels)
        params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) { }
    }

    /**
     * v1.0.8: tamaño exacto de la ventana en estado colapsado.
     * La píldora mide 135×44dp + 16dp de aire anti-recorte por lado.
     * Antes era WRAP_CONTENT, pero la caja exterior (fillMaxSize, del fix
     * de la sombra) medía la pantalla completa y la ventana invisible
     * bloqueaba los toques de la app de abajo en toda la pantalla.
     */
    private fun collapsedWindowPx(): Pair<Int, Int> {
        val d = resources.displayMetrics.density
        return Pair(((135f + 32f) * d).toInt(), ((44f + 32f) * d).toInt())
    }

    private fun hideIslandOverlay() {
        val view = islandView ?: return
        val lifecycle = islandLifecycle
        islandView = null
        islandParams = null
        islandLifecycle = null
        // Desmontaje diferido al final de la cola principal: el cierre puede
        // pedirse desde el gesto de la propia isla, a mitad de su ciclo de
        // dibujo; desmontar en línea dejaba un dibujo pendiente grabando la
        // capa alfa sobre un lienzo ya liberado (SIGSEGV en Android 9).
        view.post {
            try {
                view.disposeComposition()
            } catch (_: Exception) { }
            try {
                windowManager.removeViewImmediate(view)
            } catch (_: Exception) { }
            try {
                lifecycle?.doDestroy()
            } catch (_: Exception) { }
        }
    }

    /** Ciclo de vida mínimo para el ComposeView del overlay.
     *  Se crea en INITIALIZED y se avanza manualmente: el
     *  SavedStateRegistryController exige INITIALIZED en el attach. */
    private class IslandLifecycleOwner : androidx.lifecycle.LifecycleOwner {
        private val registry = androidx.lifecycle.LifecycleRegistry(this)

        fun doResume() {
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_CREATE)
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_START)
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_RESUME)
        }

        fun doDestroy() {
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_PAUSE)
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_STOP)
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_DESTROY)
        }

        override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
    }

    private class IslandViewModelStoreOwner :
        androidx.lifecycle.ViewModelStoreOwner {
        override val viewModelStore = androidx.lifecycle.ViewModelStore()
    }

    private class IslandSavedStateOwner(
        private val parentLifecycle: androidx.lifecycle.Lifecycle
    ) : androidx.savedstate.SavedStateRegistryOwner {
        private val controller = androidx.savedstate.SavedStateRegistryController.create(this)
        init {
            controller.performAttach()
            controller.performRestore(null)
        }
        override val savedStateRegistry: androidx.savedstate.SavedStateRegistry
            get() = controller.savedStateRegistry
        override val lifecycle: androidx.lifecycle.Lifecycle get() = parentLifecycle
    }

    /** Liberar recursos cuando el servicio se destruye. */
    override fun onDestroy() {
        recordingCallback?.let { cb ->
            runCatching {
                (getSystemService(android.content.Context.AUDIO_SERVICE)
                    as android.media.AudioManager)
                    .unregisterAudioRecordingCallback(cb)
            }
        }
        recordingCallback = null
        fadeWatchJob?.cancel()
        rampJob?.cancel()
        tempoRecoveryJob?.cancel()
        analysisJob?.cancel()
        fadeWatchJob = null
        rampJob = null
        tempoRecoveryJob = null
        analysisJob = null
        fadeEqListener?.let { fadePlayer?.removeListener(it) }
        fadeEqListener = null
        runCatching { fadePlayer?.release() }
        fadePlayer = null
        serviceScope.cancel()
        eqSessionListener?.let { mediaSession?.player?.removeListener(it) }
        eqSessionListener = null
        EqualizerManager.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        runCatching { streamCache?.release() }
        streamCache = null
        super.onDestroy()
    }

    // La notificación en primer plano la genera Media3 automáticamente
    // a partir de los metadatos actuales del reproductor.
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            // Si no estaba sonando, detener el servicio al cerrar la app
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }
}

/**
 * Solo las pistas online resueltas pasan por la caché de streaming;
 * lo local sigue directo por el DataSource por defecto.
 */
private class OnlineAwareDataSourceFactory(
    private val cacheFactory: DataSource.Factory,
    private val defaultFactory: DataSource.Factory
) : DataSource.Factory {
    override fun createDataSource(): DataSource =
        OnlineAwareDataSource(cacheFactory, defaultFactory)
}

private class OnlineAwareDataSource(
    private val cacheFactory: DataSource.Factory,
    private val defaultFactory: DataSource.Factory
) : DataSource {
    private var delegate: DataSource? = null
    private val listeners = mutableListOf<TransferListener>()

    override fun addTransferListener(transferListener: TransferListener) {
        listeners += transferListener
        delegate?.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val useCache = dataSpec.key?.startsWith("yt:") == true ||
            dataSpec.uri.host?.contains("googlevideo.com") == true
        val created = if (useCache) cacheFactory.createDataSource()
        else defaultFactory.createDataSource()
        listeners.forEach { created.addTransferListener(it) }
        delegate = created
        return created.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        delegate?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT

    override fun getUri(): android.net.Uri? = delegate?.uri

    override fun close() {
        delegate?.close()
        delegate = null
    }
}

/**
 * Lee googlevideo en rangos acotados de 256 KB fijos: las
 * peticiones abiertas largas reciben 403 a mitad de canción.
 * El rango actual suena en streaming para el arranque de
 * 1.8 s y los siguientes se bajan en paralelo hacia la
 * caché por delante del playhead. Con VPN googlevideo puede
 * limitar cada conexión: varias conexiones HTTP/1.1 en
 * paralelo suman velocidad. La ventana base es de 3 rangos
 * y crece hasta 5 si el throughput por rango sale bajo.
 */
/** Foto del estado de arranque que lee ColdStartLoadControl. */
private data class ColdGateState(
    val online: Boolean,
    val started: Boolean,
    val durationMs: Long,
    val slowNetwork: Boolean,
    val playingWindowIndex: Int = -1
)

/**
 * Colchón de arranque adaptativo: en red sana manda el
 * DefaultLoadControl (1,8 s). Si el medidor sabe que la red
 * es lenta (o hubo rebuffer reciente) y la pista online aún
 * no ha empezado a sonar, exige ~9 s de colchón antes del
 * primer sonido: unos segundos más de espera inicial a
 * cambio de no trabarse en los primeros 30 s. Una canción
 * más corta que el colchón no se bloquea. Solo sobrescribe
 * shouldStartPlayback; el resto del LoadControl es el de
 * siempre (y respeta playWhenReady: pausar sigue pausando).
 */
private class ColdStartLoadControl(
    private val delegate: DefaultLoadControl,
    private val gateState: () -> ColdGateState,
    private val preloadCapActive: () -> Boolean = { false }
) : LoadControl by delegate {

    override fun shouldStartPlayback(parameters: LoadControl.Parameters): Boolean {
        val state = gateState()
        if (state.online && !state.started && state.slowNetwork) {
            val bufferedMs = parameters.bufferedDurationUs / 1_000L
            val durationMs = state.durationMs
            val shortSongReady = durationMs in 1..9_500L &&
                bufferedMs >= durationMs - 500L
            if (bufferedMs < 9_000L && !shortSongReady) return false
        }
        return delegate.shouldStartPlayback(parameters)
    }

    // `by delegate` no reenvía los métodos default de la interfaz
    // Java, y DefaultLoadControl solo implementa las sobrecargas
    // con PlayerId (las deprecadas sin PlayerId lanzan). Se delega
    // explícitamente todo lo que DefaultLoadControl implementa.
    override fun getAllocator(playerId: PlayerId): Allocator =
        delegate.getAllocator(playerId)

    override fun getBackBufferDurationUs(playerId: PlayerId): Long =
        delegate.getBackBufferDurationUs(playerId)

    override fun retainBackBufferFromKeyframe(playerId: PlayerId): Boolean =
        delegate.retainBackBufferFromKeyframe(playerId)

    override fun onPrepared(playerId: PlayerId) {
        delegate.onPrepared(playerId)
    }

    override fun onStopped(playerId: PlayerId) {
        delegate.onStopped(playerId)
    }

    override fun onReleased(playerId: PlayerId) {
        delegate.onReleased(playerId)
    }

    override fun onTracksSelected(
        parameters: LoadControl.Parameters,
        trackGroups: TrackGroupArray,
        trackSelections: Array<ExoTrackSelection?>
    ) {
        delegate.onTracksSelected(parameters, trackGroups, trackSelections)
    }

    override fun shouldContinueLoading(parameters: LoadControl.Parameters): Boolean {
        // Con el ahorro activo, un periodo POSTERIOR al que
        // suena se carga solo hasta ~30 s: la siguiente entra
        // como periodo de carga cuando la actual ya cargó
        // entera, y sin este corte se llevaba el colchón
        // completo de 180 s (medido: 2:51 sin red). La que
        // suena conserva su colchón intacto.
        if (preloadCapActive()) {
            val playing = gateState().playingWindowIndex
            val loadingPeriod = parameters.timeline
                .getIndexOfPeriod(parameters.mediaPeriodId.periodUid)
            if (playing >= 0 && loadingPeriod > playing &&
                parameters.bufferedDurationUs >= 30_000_000L
            ) {
                return false
            }
        }
        return delegate.shouldContinueLoading(parameters)
    }

    override fun shouldContinuePreloading(
        playerId: PlayerId,
        timeline: Timeline,
        mediaPeriodId: MediaSource.MediaPeriodId,
        bufferedDurationUs: Long
    ): Boolean {
        // Con el ahorro de datos activo, la siguiente se
        // precarga solo hasta ~30 s: el cambio sigue
        // instantáneo y lo perdido si nunca suena es mínimo.
        // La canción actual conserva su colchón completo.
        if (preloadCapActive() && bufferedDurationUs >= 30_000_000L) {
            return false
        }
        return delegate.shouldContinuePreloading(
            playerId,
            timeline,
            mediaPeriodId,
            bufferedDurationUs
        )
    }

    // Sobrecargas deprecadas sin PlayerId: nunca deben caer en el
    // default que lanza IllegalStateException.
    override fun getBackBufferDurationUs(): Long =
        delegate.getBackBufferDurationUs(PlayerId.UNSET)

    override fun retainBackBufferFromKeyframe(): Boolean =
        delegate.retainBackBufferFromKeyframe(PlayerId.UNSET)
}

/**
 * Fábrica de la fuente de red de streaming con cancelación
 * segura entre hilos. Cada fuente captura su propia Call de
 * OkHttp: cerrar desde el watchdog, la gemela perdedora o
 * el descarte de ventana cancela la Call (la vía que OkHttp
 * diseña para esto: cierra el socket y la lectura falla con
 * IOException) en vez de cerrar el body en concurrencia con
 * la lectura, que es lo que disparaba el AssertionError de
 * AsyncTimeout. Identidad HTTP intacta: mismo cliente,
 * mismas cabeceras por defecto y mismo OkHttpDataSource de
 * Media3 debajo.
 */
private class CancellableStreamingDataSourceFactory(
    private val context: android.content.Context,
    private val client: okhttp3.OkHttpClient,
    private val defaultRequestProperties: Map<String, String>
) : DataSource.Factory {
    override fun createDataSource(): DataSource {
        val callRef =
            java.util.concurrent.atomic.AtomicReference<okhttp3.Call?>(null)
        val capturingFactory = okhttp3.Call.Factory { request ->
            client.newCall(request).also { callRef.set(it) }
        }
        val httpFactory = OkHttpDataSource.Factory(capturingFactory)
            .setDefaultRequestProperties(defaultRequestProperties)
        val delegate = DefaultDataSource.Factory(context, httpFactory)
            .createDataSource()
        return CancellableStreamingDataSource(delegate, callRef)
    }
}

private class CancellableStreamingDataSource(
    private val delegate: DataSource,
    private val callRef:
        java.util.concurrent.atomic.AtomicReference<okhttp3.Call?>
) : DataSource {

    private val lock = Any()
    private var closeRequested = false
    private var delegateClosed = false
    private var activeOps = 0

    override fun addTransferListener(transferListener: TransferListener) {
        delegate.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        if (!beginOp()) throw IOException("Fuente de streaming cancelada")
        try {
            val length = try {
                delegate.open(dataSpec)
            } catch (e: AssertionError) {
                throw recoverableNetworkError(e)
            } catch (e: LinkageError) {
                throw recoverableNetworkError(e)
            }
            if (isCloseRequested()) {
                throw IOException("Fuente de streaming cancelada")
            }
            return length
        } finally {
            endOp()
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (!beginOp()) throw IOException("Fuente de streaming cancelada")
        try {
            val read = try {
                delegate.read(buffer, offset, length)
            } catch (e: AssertionError) {
                throw recoverableNetworkError(e)
            } catch (e: LinkageError) {
                throw recoverableNetworkError(e)
            }
            // Cancelada mientras leía (watchdog/gemela/descarte):
            // los bytes que llegaron tarde no se entregan; el
            // llamador reanuda o descarta por su vía normal.
            if (isCloseRequested()) {
                throw IOException("Fuente de streaming cancelada")
            }
            return read
        } finally {
            endOp()
        }
    }

    override fun getUri(): android.net.Uri? = delegate.uri

    override fun getResponseHeaders(): Map<String, List<String>> =
        delegate.responseHeaders

    override fun close() {
        val closeDelegateNow = synchronized(lock) {
            if (closeRequested) {
                false
            } else {
                closeRequested = true
                if (activeOps == 0 && !delegateClosed) {
                    delegateClosed = true
                    true
                } else {
                    false
                }
            }
        }
        // Cancelar la Call es seguro desde cualquier hilo y
        // despierta la lectura con IOException. El close()
        // del delegado, si hay lectura en vuelo, lo hace el
        // propio hilo lector al salir (endOp), nunca en
        // concurrencia con el body.
        try {
            callRef.get()?.cancel()
        } catch (_: Exception) {
        }
        if (closeDelegateNow) closeDelegateQuietly()
    }

    private fun beginOp(): Boolean = synchronized(lock) {
        if (closeRequested) {
            false
        } else {
            activeOps++
            true
        }
    }

    private fun isCloseRequested(): Boolean =
        synchronized(lock) { closeRequested }

    private fun endOp() {
        val closeDelegateNow = synchronized(lock) {
            activeOps--
            if (closeRequested && activeOps == 0 && !delegateClosed) {
                delegateClosed = true
                true
            } else {
                false
            }
        }
        if (closeDelegateNow) closeDelegateQuietly()
    }

    private fun closeDelegateQuietly() {
        try {
            delegate.close()
        } catch (_: Exception) {
        } catch (_: AssertionError) {
        } catch (_: LinkageError) {
        }
    }

    /**
     * Un AssertionError/LinkageError salido de la pila de
     * red (Okio/OkHttp/Media3) en esta fuente es un fallo de
     * petición recuperable, no un motivo para tumbar la
     * app: se convierte en IOException y lo comen la
     * reanudación de rango y el refresco de URL de siempre.
     * No se traga nada fuera de esta frontera de red.
     */
    private fun recoverableNetworkError(e: Error): IOException {
        android.util.Log.e(
            "AuralStreaming",
            "Error de red recuperable convertido a fallo de rango: $e",
            e
        )
        return IOException("Error de red recuperable: ${e.javaClass.simpleName}", e)
    }
}

private class ChunkedRangeDataSourceFactory(
    private val upstreamFactory: DataSource.Factory,
    private val urlRefresher: (DataSpec) -> DataSpec?
) : DataSource.Factory {
    override fun createDataSource(): DataSource =
        ChunkedRangeDataSource(upstreamFactory, urlRefresher)
}

private class ChunkedRangeDataSource(
    private val upstreamFactory: DataSource.Factory,
    private val urlRefresher: (DataSpec) -> DataSpec?
) : DataSource {

    private data class OpenChunk(val dataSource: DataSource, val length: Long)

    /** Rango bajado en paralelo: bytes completos del rango
     *  y cuánto tardó la descarga (para crecer la ventana
     *  si el throughput por rango sale bajo). */
    private data class ChunkFetch(val bytes: ByteArray, val durationMs: Long)

    private data class BufferedChunk(
        val start: Long,
        val expectedLength: Long,
        val future: java.util.concurrent.Future<ChunkFetch>,
        /** La petición gemela de este rango ya nació: la
         *  frontera espera un poco más antes de cancelar. */
        val twinLaunched: java.util.concurrent.atomic.AtomicBoolean =
            java.util.concurrent.atomic.AtomicBoolean(false)
    )

    private val listeners = mutableListOf<TransferListener>()
    private val activeFetchSources = java.util.Collections.newSetFromMap(
        java.util.concurrent.ConcurrentHashMap<DataSource, Boolean>()
    )

    private var spec: DataSpec? = null
    private var chunked = false
    /** Respaldo progresivo: la URL solo acepta la lectura
     *  secuencial abierta tipo descarga; se lee en una sola
     *  conexión abierta y la caché se llena mientras suena. */
    private var progressive = false
    private var position = 0L
    private var remaining = C.LENGTH_UNSET.toLong()
    private var endPosition = C.LENGTH_UNSET.toLong()
    private var chunkBytesRead = 0L
    private var chunkSize = CHUNK_BYTES
    private var current: DataSource? = null
    /** Rango servido desde memoria (ya bajado en paralelo). */
    private var servingBuffer: ByteArray? = null
    private var servingOffset = 0
    private var generation = 0
    private var specGeneration = 0
    /** La primera frontera de la canción no paga gracia: si
     *  el rango de cabecera no está listo, la vía secuencial
     *  entra de inmediato. */
    private var firstAdvanceDone = false
    private var refreshAttempts = 0

    /** Pool de rangos paralelos: se crea en open() y se
     *  apaga en close() (una instancia por carga). */
    private var parallelPool: java.util.concurrent.ExecutorService? = null
    /** Ventana paralela vigente: 3 rangos futuros en red
     *  sana; crece hasta 5 cuando el throughput por rango
     *  indica límite por conexión. Guardada con
     *  synchronized(this). */
    private var parallelWindow = BASE_PARALLEL_WINDOW
    /** Rangos futuros programados, en orden de posición.
     *  Guardada con synchronized(this). */
    private val window = java.util.ArrayDeque<BufferedChunk>()
    /** Próxima posición a programar en la ventana. */
    private var nextFetchPosition = C.LENGTH_UNSET.toLong()

    /** Paralelismo según el tipo de tope: al crecer la
     *  ventana se guarda la línea base del throughput total
     *  y tras 3 rangos se decide si el tope es agregado
     *  (ventana a 2, sin volver a crecer en esta carga) o
     *  por conexión (ventana a 5). Guardado con
     *  synchronized(this). */
    private var capBaselineKbps: Int? = null
    private var capCheckRangesLeft: Int = 0
    private var aggregateCapDecided: Boolean = false

    /** Medición de internet durante la lectura: bytes de red
     *  por ventana (~1 s o >=256 KB) para el indicador del
     *  Now Playing, sin esperar a que una carga «complete».
     *  Se anota también desde los hilos paralelos: candado
     *  propio. */
    private val connectionLock = Any()
    @Volatile
    private var connectionVideoId: String? = null
    private var connectionWindowBytes = 0L
    private var connectionWindowStartNs = 0L

    override fun addTransferListener(transferListener: TransferListener) {
        listeners += transferListener
        current?.addTransferListener(transferListener)
        activeFetchSources.forEach { it.addTransferListener(transferListener) }
    }

    override fun open(dataSpec: DataSpec): Long {
        closeCurrent()
        generation++
        specGeneration++
        spec = dataSpec
        chunked = dataSpec.uri.host?.contains("googlevideo.com") == true
        progressive = chunked && dataSpec.key?.endsWith(":prog") == true
        position = dataSpec.position
        remaining = dataSpec.length
        endPosition = if (remaining != C.LENGTH_UNSET.toLong()) {
            position + remaining
        } else {
            C.LENGTH_UNSET.toLong()
        }
        chunkBytesRead = 0L
        sequentialResumes = 0
        firstAdvanceDone = false
        refreshAttempts = 0
        // Ventana caliente: si el medidor ya sabe que la red
        // es lenta, la fase fría arranca con 5 rangos en vez
        // de esperar al primer rango lento para crecer.
        parallelWindow =
            if (YouTubeStreamResolver.networkSlowHint()) MAX_PARALLEL_WINDOW
            else BASE_PARALLEL_WINDOW
        capBaselineKbps = null
        capCheckRangesLeft = 0
        aggregateCapDecided = false
        nextFetchPosition = C.LENGTH_UNSET.toLong()
        connectionVideoId = videoIdFromKey(dataSpec.key)
        synchronized(connectionLock) {
            connectionWindowBytes = 0L
            connectionWindowStartNs = 0L
        }
        ensureParallelPool()
        val opened = openChunkWithRefresh(position, remaining)
        current = opened.dataSource
        if (remaining == C.LENGTH_UNSET.toLong() && opened.length != C.LENGTH_UNSET.toLong()) {
            remaining = opened.length
            endPosition = position + remaining
        }
        chunkSize = chunkSizeFor(remaining)
        armSequentialWatchdog(firstRange = true)
        resetNextFetchPosition()
        scheduleParallelRanges()
        return if (remaining != C.LENGTH_UNSET.toLong()) remaining else opened.length
    }

    private fun chunkSizeFor(remainingAtChunk: Long): Long =
        if (progressive) {
            Long.MAX_VALUE
        } else if (chunked && remainingAtChunk != C.LENGTH_UNSET.toLong()) {
            minOf(CHUNK_BYTES, remainingAtChunk)
        } else {
            CHUNK_BYTES
        }

    private fun videoIdFromKey(key: String?): String? {
        val parts = key?.split(":") ?: return null
        return if (parts.size >= 2 && parts[0] == "yt") parts[1] else null
    }

    /** Anota bytes leídos de red y reporta la ventana al
     *  medidor cuando llega a ~1 s o a 256 KB. */
    private fun noteNetworkBytes(read: Int) {
        if (!chunked || read <= 0) return
        val videoId = connectionVideoId ?: return
        var reportBytes = 0L
        var reportMs = 0L
        synchronized(connectionLock) {
            val now = System.nanoTime()
            if (connectionWindowStartNs == 0L) connectionWindowStartNs = now
            connectionWindowBytes += read
            val elapsedMs = (now - connectionWindowStartNs) / 1_000_000L
            if (connectionWindowBytes >= 256L * 1024L || elapsedMs >= 1_000L) {
                reportBytes = connectionWindowBytes
                reportMs = elapsedMs.coerceAtLeast(50L)
                connectionWindowBytes = 0L
                connectionWindowStartNs = now
            }
        }
        if (reportBytes > 0L) {
            YouTubeStreamResolver.noteConnectionWindow(videoId, reportBytes, reportMs)
        }
    }

    private fun flushConnectionWindow() {
        val videoId = connectionVideoId ?: return
        var reportBytes = 0L
        var reportMs = 0L
        synchronized(connectionLock) {
            if (connectionWindowBytes < 16L * 1024L || connectionWindowStartNs == 0L) return
            reportBytes = connectionWindowBytes
            reportMs = ((System.nanoTime() - connectionWindowStartNs) / 1_000_000L)
                .coerceAtLeast(50L)
            connectionWindowBytes = 0L
            connectionWindowStartNs = 0L
        }
        YouTubeStreamResolver.noteConnectionWindow(videoId, reportBytes, reportMs)
    }

    private fun openChunkAt(chunkPosition: Long, remainingAtChunk: Long): OpenChunk {
        val base = spec ?: throw IOException("DataSource sin abrir")
        // En progresivo se pide abierto (bytes=posición-), como
        // la descarga; en directo, rangos acotados de 256 KB
        // exactos (rangos mayores se sirven un rato y luego se
        // rechazan en clientes sin token).
        val chunkLength = if (chunked && !progressive && remainingAtChunk != C.LENGTH_UNSET.toLong()) {
            minOf(CHUNK_BYTES, remainingAtChunk)
        } else {
            remainingAtChunk
        }
        val chunkSpec = base.buildUpon()
            .setPosition(chunkPosition)
            .setLength(chunkLength)
            .build()
        val dataSource = upstreamFactory.createDataSource()
        listeners.forEach { dataSource.addTransferListener(it) }
        val length = dataSource.open(chunkSpec)
        return OpenChunk(dataSource, length)
    }

    private fun isRefreshable(e: IOException): Boolean =
        e is HttpDataSource.InvalidResponseCodeException &&
            (e.responseCode == 403 || e.responseCode == 410) ||
            e is HttpDataSource.HttpDataSourceException

    /** Sustituye la URL de googlevideo por una fresca (StreamInfo
     *  nuevo, sin la que falló). Máximo 2 refrescos por rango:
     *  el presupuesto se reinicia tras cada avance exitoso. */
    private fun refreshSpec(): Boolean {
        if (!chunked || refreshAttempts >= 2) return false
        val base = spec ?: return false
        val refreshed = try {
            urlRefresher(base)
        } catch (_: Exception) {
            null
        } ?: return false
        refreshAttempts++
        // La ventana sobrevive al refresco si el formato no
        // cambia: con el mismo formato:bitrate los rangos ya
        // bajados son los mismos bytes, venga la URL de donde
        // venga; tirarlos era la fuga mayor de datos.
        val sameFormat = !progressive &&
            refreshed.key?.endsWith(":prog") != true &&
            formatBitrateOf(base.key) != null &&
            formatBitrateOf(base.key) == formatBitrateOf(refreshed.key)
        spec = refreshed
        specGeneration++
        connectionVideoId = videoIdFromKey(refreshed.key) ?: connectionVideoId
        progressive = refreshed.key?.endsWith(":prog") == true
        chunkSize = chunkSizeFor(remaining)
        if (sameFormat) {
            trimParallelWindowAfterRefresh()
        } else {
            // Otro formato: los bytes ya no coinciden.
            discardParallelWindow()
        }
        return true
    }

    /** Formato:bitrate de una clave de caché
     *  (yt:video:modo:formato:bitrate:direct). */
    private fun formatBitrateOf(key: String?): String? {
        val parts = key?.split(":") ?: return null
        return if (parts.size >= 5) parts[3] + ":" + parts[4] else null
    }

    /** Tras un refresco con el mismo formato: conserva el
     *  prefijo contiguo de rangos completos y alineados de
     *  la ventana y cancela solo los que están en vuelo (y
     *  todo lo que sigue al primer hueco). Los rangos
     *  futuros se piden con la URL nueva. */
    private fun trimParallelWindowAfterRefresh() {
        synchronized(this) {
            var expected = position + (chunkSize - chunkBytesRead)
            val kept = java.util.ArrayDeque<BufferedChunk>()
            var keeping = true
            for (chunk in window) {
                val doneOk = keeping &&
                    chunk.start == expected &&
                    chunk.future.isDone &&
                    !chunk.future.isCancelled &&
                    runCatching { chunk.future.get() }.isSuccess
                if (doneOk) {
                    kept.addLast(chunk)
                    expected += chunk.expectedLength
                } else {
                    keeping = false
                    chunk.future.cancel(true)
                }
            }
            window.clear()
            window.addAll(kept)
            nextFetchPosition =
                if (endPosition != C.LENGTH_UNSET.toLong() && expected < endPosition) {
                    expected
                } else {
                    C.LENGTH_UNSET.toLong()
                }
        }
        closeActiveFetchSources()
    }

    private fun openChunkWithRefresh(
        chunkPosition: Long,
        remainingAtChunk: Long
    ): OpenChunk {
        while (true) {
            try {
                return openChunkAt(chunkPosition, remainingAtChunk)
            } catch (e: IOException) {
                if (!isRefreshable(e) || !refreshSpec()) throw e
                // Espera corta entre reintentos: un corte de red
                // momentáneo no debe martillar el servidor.
                try {
                    Thread.sleep(if (refreshAttempts <= 1) 500L else 1_000L)
                } catch (interrupted: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw e
                }
            }
        }
    }

    /** Watchdog de rangos: nace junto al pool paralelo y se
     *  apaga en closeCurrent. Cierra la fuente de un rango
     *  que pasa ~10 s sin recibir bytes para que su future
     *  falle y advanceChunk caiga a la vía secuencial. */
    private var watchdog: java.util.concurrent.ScheduledExecutorService? = null

    /** Vigilancia del rango secuencial vigente: si no entrega
     *  su primer byte en ~1,5 s (primer rango) o ~2 s, o pasa
     *  ~3 s sin progreso en cualquier punto, se cierra y
     *  read() reabre en la misma posición con una conexión
     *  nueva. El gatillo de ~3 s se reaplica a cada
     *  reanudación: ninguna cadena suma esperas de 10 s. */
    @Volatile
    private var sequentialZombieClosed = false
    @Volatile
    private var sequentialProgressNs: Long = 0L
    private var sequentialWatch:
        java.util.concurrent.ScheduledFuture<*>? = null
    /** Reanudaciones secuenciales del rango vigente (máx. 2). */
    private var sequentialResumes = 0

    private fun armSequentialWatchdog(firstRange: Boolean) {
        sequentialWatch?.cancel(false)
        val source = current ?: return
        val gen = generation
        sequentialProgressNs = System.nanoTime()
        val triggerNs = if (firstRange) 1_500_000_000L else 2_000_000_000L
        val openedNs = System.nanoTime()
        sequentialWatch = watchdog?.scheduleAtFixedRate(
            {
                if (gen != generation || current !== source) return@scheduleAtFixedRate
                val now = System.nanoTime()
                val noFirstByte = chunkBytesRead == 0L &&
                    now - openedNs > triggerNs
                val noProgress =
                    now - sequentialProgressNs > 3_000_000_000L
                if (noFirstByte || noProgress) {
                    sequentialZombieClosed = true
                    try {
                        source.close()
                    } catch (_: Exception) {
                    }
                }
            },
            250L, 250L, java.util.concurrent.TimeUnit.MILLISECONDS
        )
    }

    /** Reabre el rango secuencial en la posición exacta ya
     *  recibida (reanudación), conservando la frontera del
     *  rango para no deslinear la ventana. */
    private fun reopenSequentialAtPosition(): Boolean {
        val remainingInChunk = chunkSize - chunkBytesRead
        current?.close()
        current = null
        val opened = try {
            openChunkWithRefresh(position, remaining)
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            if (e.responseCode == 416) return false
            throw e
        }
        current = opened.dataSource
        if (remaining == C.LENGTH_UNSET.toLong() &&
            opened.length != C.LENGTH_UNSET.toLong()
        ) {
            remaining = opened.length
            endPosition = position + remaining
        }
        chunkBytesRead = 0L
        chunkSize = remainingInChunk
        armSequentialWatchdog(firstRange = false)
        scheduleParallelRanges()
        return true
    }

    private fun ensureParallelPool() {
        if (!chunked || progressive || parallelPool != null) return
        parallelPool = java.util.concurrent.Executors.newFixedThreadPool(
            MAX_PARALLEL_WINDOW
        ) { runnable ->
            Thread(runnable, "aural-range-parallel").apply { isDaemon = true }
        }
        watchdog = java.util.concurrent.Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(runnable, "aural-range-watchdog").apply { isDaemon = true }
        }
    }

    /** Tras abrir el rango actual, el siguiente rango a
     *  programar es el que sigue a este. Si la ventana
     *  conservó rangos tras un refresco, sale del último
     *  conservado para no re-pedirlos. */
    private fun resetNextFetchPosition() {
        nextFetchPosition = if (
            chunked && !progressive && endPosition != C.LENGTH_UNSET.toLong()
        ) {
            val lastKept = synchronized(this) { window.peekLast() }
            val next = if (lastKept != null) {
                lastKept.start + lastKept.expectedLength
            } else {
                position + chunkSize
            }
            if (next < endPosition) next else C.LENGTH_UNSET.toLong()
        } else {
            C.LENGTH_UNSET.toLong()
        }
    }

    /** Programa rangos futuros de 256 KB fijos hasta llenar
     *  la ventana vigente. Con el colchón bajo (lo urgente
     *  manda) programa como máximo el siguiente rango. */
    private fun scheduleParallelRanges() {
        if (!chunked || progressive) return
        val baseSpec = spec ?: return
        if (endPosition == C.LENGTH_UNSET.toLong()) return
        if (nextFetchPosition == C.LENGTH_UNSET.toLong()) return
        ensureParallelPool()
        val pool = parallelPool ?: return
        val gen = generation
        val specGen = specGeneration
        val effectiveWindow =
            if (YouTubeStreamResolver.speculativePaused()) {
                minOf(parallelWindow, 1)
            } else {
                parallelWindow
            }
        synchronized(this) {
            while (
                window.size < effectiveWindow &&
                nextFetchPosition != C.LENGTH_UNSET.toLong() &&
                nextFetchPosition < endPosition
            ) {
                val start = nextFetchPosition
                val expected = minOf(CHUNK_BYTES, endPosition - start)
                if (expected <= 0L) {
                    nextFetchPosition = C.LENGTH_UNSET.toLong()
                    break
                }
                nextFetchPosition = if (start + expected < endPosition) {
                    start + expected
                } else {
                    C.LENGTH_UNSET.toLong()
                }
                val twinLaunched =
                    java.util.concurrent.atomic.AtomicBoolean(false)
                val future = pool.submit(object : java.util.concurrent.Callable<ChunkFetch> {
                    override fun call(): ChunkFetch =
                        fetchChunk(start, expected, gen, specGen, baseSpec, twinLaunched)
                })
                window.addLast(BufferedChunk(start, expected, future, twinLaunched))
            }
        }
    }

    /** Baja un rango completo de 256 KB a memoria. Un rango
     *  incompleto se trata como fallo: al avanzar, la vía
     *  secuencial con refresco abre esa posición. */
    private fun fetchChunk(
        start: Long,
        expectedLength: Long,
        gen: Int,
        specGen: Int,
        baseSpec: DataSpec,
        twinLaunched: java.util.concurrent.atomic.AtomicBoolean
    ): ChunkFetch {
        val startedNs = System.nanoTime()
        // Solo el rango frontera (la cabeza de la ventana, el
        // que el playhead espera) merece petición gemela; el
        // prellenado de fondo sigue el camino normal.
        val frontier = synchronized(this) {
            window.peekFirst()?.start == start
        }
        val firstByteClaimed =
            java.util.concurrent.atomic.AtomicBoolean(false)
        val primarySource =
            java.util.concurrent.atomic.AtomicReference<DataSource?>(null)
        val twinSource =
            java.util.concurrent.atomic.AtomicReference<DataSource?>(null)
        val twinResult =
            java.util.concurrent.CompletableFuture<ChunkFetch>()

        class TwinLostException : IOException("Gemela ganadora")

        fun attemptFetch(isTwin: Boolean): ChunkFetch {
            val output = java.io.ByteArrayOutputStream(expectedLength.toInt())
            val buffer = ByteArray(32 * 1024)
            var total = 0L
            var resumes = 0
            while (true) {
                val dataSource = upstreamFactory.createDataSource()
                listeners.forEach { dataSource.addTransferListener(it) }
                activeFetchSources.add(dataSource)
                if (isTwin) twinSource.set(dataSource)
                else primarySource.set(dataSource)
                // Silencio mortal: en el rango frontera, ~3 s
                // sin bytes en cualquier punto (también tras el
                // primer byte) cierra la fuente y la reanudación
                // sigue desde el byte ya recibido; el gatillo
                // se reaplica a cada reanudación. En rangos de
                // fondo queda el watchdog de ~10 s como respaldo.
                val silenceLimitNs =
                    if (frontier) 3_000_000_000L else 10_000_000_000L
                val lastByteNs =
                    java.util.concurrent.atomic.AtomicLong(System.nanoTime())
                val watch = watchdog?.scheduleAtFixedRate(
                    {
                        if (System.nanoTime() - lastByteNs.get() >
                            silenceLimitNs
                        ) {
                            try {
                                dataSource.close()
                            } catch (_: Exception) {
                            }
                        }
                    },
                    250L, 250L, java.util.concurrent.TimeUnit.MILLISECONDS
                )
                try {
                    // Reapertura con reanudación: tras una muerte
                    // a mitad se pide desde el byte ya recibido.
                    val chunkSpec = baseSpec.buildUpon()
                        .setPosition(start + total)
                        .setLength(expectedLength - total)
                        .build()
                    dataSource.open(chunkSpec)
                    lastByteNs.set(System.nanoTime())
                    while (total < expectedLength) {
                        val read = dataSource.read(
                            buffer,
                            0,
                            minOf(buffer.size, (expectedLength - total).toInt())
                        )
                        if (read == C.RESULT_END_OF_INPUT) break
                        if (read > 0) {
                            if (total == 0L) {
                                if (!firstByteClaimed.compareAndSet(false, true)) {
                                    throw TwinLostException()
                                }
                                // Gané el primer byte: la otra se
                                // cancela en este instante, no sigue
                                // bajando (optimización; el resultado
                                // lo decide quién complete el rango).
                                try {
                                    (if (isTwin) primarySource.get()
                                    else twinSource.get())?.close()
                                } catch (_: Exception) {
                                }
                            }
                            output.write(buffer, 0, read)
                            total += read
                            lastByteNs.set(System.nanoTime())
                            noteNetworkBytes(read)
                        }
                    }
                    if (total >= expectedLength) break
                    // Fin prematuro: reanudar desde el byte
                    // recibido (acotado), no desde el principio.
                    if (total > 0L && resumes < 2) {
                        resumes++
                        continue
                    }
                    throw IOException("Rango de streaming incompleto")
                } catch (e: IOException) {
                    if (e is TwinLostException) throw e
                    if (total > 0L && resumes < 2 &&
                        firstByteClaimed.get()
                    ) {
                        resumes++
                        continue
                    }
                    throw e
                } finally {
                    watch?.cancel(false)
                    activeFetchSources.remove(dataSource)
                    try {
                        dataSource.close()
                    } catch (_: Exception) {
                    }
                }
            }
            val durationMs = ((System.nanoTime() - startedNs) / 1_000_000L)
                .coerceAtLeast(1L)
            return ChunkFetch(output.toByteArray(), durationMs)
        }

        // Gatillo de la gemela: si el rango frontera no entregó
        // su primer byte en ~2 s, nace la segunda petición del
        // mismo rango por una conexión nueva (máximo una).
        val twinWatch = if (frontier) {
            watchdog?.scheduleAtFixedRate(
                {
                    if (!firstByteClaimed.get() &&
                        System.nanoTime() - startedNs > 2_000_000_000L &&
                        twinLaunched.compareAndSet(false, true)
                    ) {
                        Thread({
                            try {
                                twinResult.complete(attemptFetch(isTwin = true))
                            } catch (e: Exception) {
                                twinResult.completeExceptionally(e)
                            } catch (e: AssertionError) {
                                // Un hilo de rango nunca tumba la
                                // app por un error de red: entra
                                // como fallo de rango y la otra
                                // petición o la reanudación siguen.
                                twinResult.completeExceptionally(
                                    IOException("Error de red recuperable", e)
                                )
                            } catch (e: LinkageError) {
                                twinResult.completeExceptionally(
                                    IOException("Error de red recuperable", e)
                                )
                            }
                        }, "aural-range-twin").apply { isDaemon = true }.start()
                    }
                },
                250L, 250L, java.util.concurrent.TimeUnit.MILLISECONDS
            )
        } else {
            null
        }
        // Carrera de verdad: el resultado sale de la primera
        // petición que COMPLETE el rango (bytes de una sola
        // petición, sin mezclar parciales); en ese instante la
        // perdedora se cancela. El retorno nunca espera al
        // fracaso de la original.
        val primaryResult =
            java.util.concurrent.CompletableFuture<ChunkFetch>()
        Thread({
            try {
                primaryResult.complete(attemptFetch(isTwin = false))
            } catch (e: Exception) {
                primaryResult.completeExceptionally(e)
            } catch (e: AssertionError) {
                primaryResult.completeExceptionally(
                    IOException("Error de red recuperable", e)
                )
            } catch (e: LinkageError) {
                primaryResult.completeExceptionally(
                    IOException("Error de red recuperable", e)
                )
            }
        }, "aural-range-primary").apply { isDaemon = true }.start()

        fun successOf(
            future: java.util.concurrent.CompletableFuture<ChunkFetch>
        ): ChunkFetch? =
            if (!future.isDone || future.isCompletedExceptionally ||
                future.isCancelled
            ) {
                null
            } else {
                try {
                    future.get()
                } catch (_: Exception) {
                    null
                }
            }

        fun failureOf(
            future: java.util.concurrent.CompletableFuture<ChunkFetch>
        ): Throwable? =
            if (!future.isCompletedExceptionally) {
                null
            } else {
                try {
                    future.get()
                    null
                } catch (e: java.util.concurrent.ExecutionException) {
                    e.cause ?: e
                } catch (e: Exception) {
                    e
                }
            }

        fun closeSource(source: DataSource?) {
            try {
                source?.close()
            } catch (_: Exception) {
            }
        }

        try {
            while (true) {
                successOf(primaryResult)?.let { fetch ->
                    closeSource(twinSource.get())
                    onRangeFetched(fetch, gen, specGen)
                    return fetch
                }
                if (twinLaunched.get()) {
                    successOf(twinResult)?.let { fetch ->
                        closeSource(primarySource.get())
                        onRangeFetched(fetch, gen, specGen)
                        return fetch
                    }
                }
                val primaryFailure = failureOf(primaryResult)
                if (primaryFailure != null) {
                    if (!twinLaunched.get()) throw primaryFailure
                    if (failureOf(twinResult) != null) {
                        throw primaryFailure
                    }
                }
                Thread.sleep(50L)
            }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            closeSource(primarySource.get())
            closeSource(twinSource.get())
            throw IOException("Rango de streaming cancelado")
        } finally {
            twinWatch?.cancel(false)
            if (!primaryResult.isDone) closeSource(primarySource.get())
            if (twinLaunched.get() && !twinResult.isDone) {
                closeSource(twinSource.get())
            }
        }
    }

    /** Si el rango vino lento, la ventana crece hasta 5
     *  para sumar más conexiones. Al crecer se guarda la
     *  línea base del throughput total: tras 3 rangos, si
     *  el total no creció, el tope es agregado (caso VPN)
     *  y la ventana baja a 2 sin volver a crecer en esta
     *  carga; si creció, el tope es por conexión y la
     *  ventana se queda en 5. Sin muestra del medidor no
     *  se decide todavía. */
    private fun onRangeFetched(fetch: ChunkFetch, gen: Int, specGen: Int) {
        if (gen != generation || specGen != specGeneration) return
        val kbps = fetch.bytes.size.toLong() * 8L / fetch.durationMs
        synchronized(this) {
            if (!aggregateCapDecided) {
                val previousWindow = parallelWindow
                parallelWindow = when {
                    kbps < 150L -> MAX_PARALLEL_WINDOW
                    kbps < 400L -> minOf(MAX_PARALLEL_WINDOW, parallelWindow + 1)
                    else -> parallelWindow
                }
                if (parallelWindow > previousWindow && capCheckRangesLeft == 0) {
                    val base = connectionVideoId?.let {
                        YouTubeStreamResolver.connectionKbps(it)
                    }
                    if (base != null) {
                        capBaselineKbps = base
                        capCheckRangesLeft = 3
                    }
                } else if (capCheckRangesLeft > 0) {
                    capCheckRangesLeft--
                    if (capCheckRangesLeft == 0) {
                        val base = capBaselineKbps
                        val now = connectionVideoId?.let {
                            YouTubeStreamResolver.connectionKbps(it)
                        }
                        if (base != null && now != null) {
                            if (now <= base * 1.15) {
                                parallelWindow = 2
                                aggregateCapDecided = true
                            } else {
                                parallelWindow = MAX_PARALLEL_WINDOW
                            }
                            capBaselineKbps = null
                        } else {
                            // Sin muestra: se decide en el
                            // próximo rango.
                            capCheckRangesLeft = 1
                        }
                    }
                }
            }
        }
        scheduleParallelRanges()
    }

    private fun discardParallelWindow() {
        synchronized(this) {
            window.forEach { it.future.cancel(true) }
            window.clear()
            nextFetchPosition = C.LENGTH_UNSET.toLong()
        }
        closeActiveFetchSources()
    }

    private fun closeActiveFetchSources() {
        activeFetchSources.forEach {
            try {
                it.close()
            } catch (_: Exception) {
            }
        }
    }

    /** Avanza al siguiente rango. Devuelve false SOLO al fin
     *  real del archivo (o 416 pasado el último byte); un fallo
     *  de red/403 se lanza como error para que el reproductor
     *  reintente la misma canción en vez de darla por terminada
     *  y saltar a la siguiente. */
    private fun advanceChunk(): Boolean {
        if (remaining != C.LENGTH_UNSET.toLong() && remaining <= 0L) return false
        current?.close()
        current = null
        servingBuffer = null
        servingOffset = 0
        val buffered = synchronized(this) { window.peekFirst() }
        val firstBoundary = !firstAdvanceDone
        firstAdvanceDone = true
        if (buffered != null && buffered.start == position) {
            var boundaryTimeout = false
            val fetch = try {
                if (firstBoundary && !buffered.future.isDone) {
                    // Primer rango de la canción: sin gracia. Si
                    // la cabecera no está lista, la vía
                    // secuencial entra ya y la ventana sirve
                    // desde el rango siguiente.
                    buffered.future.cancel(true)
                    boundaryTimeout = true
                    null
                } else {
                // Gracia corta en la frontera: si el rango de
                // cabecera no está listo en ~1,5 s al llegar a
                // él, la vía secuencial toma el relevo en esta
                // posición de inmediato, sin esperar al watchdog
                // de 10 s. El desperdicio queda acotado a un
                // rango (256 KB).
                buffered.future.get(1_500L, java.util.concurrent.TimeUnit.MILLISECONDS)
                }
            } catch (e: java.util.concurrent.TimeoutException) {
                // Con la gemela en vuelo se espera un poco más:
                // está a punto de entregar el rango.
                val twinFetch = if (buffered.twinLaunched.get()) {
                    try {
                        buffered.future.get(
                            2_500L, java.util.concurrent.TimeUnit.MILLISECONDS
                        )
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
                if (twinFetch == null) {
                    buffered.future.cancel(true)
                    boundaryTimeout = true
                }
                twinFetch
            } catch (e: Exception) {
                if (e is InterruptedException) {
                    Thread.currentThread().interrupt()
                }
                null
            }
            synchronized(this) {
                if (window.peekFirst() === buffered) window.pollFirst()
            }
            val expected = if (remaining != C.LENGTH_UNSET.toLong()) {
                minOf(CHUNK_BYTES, remaining)
            } else {
                CHUNK_BYTES
            }
            if (fetch != null && fetch.bytes.size.toLong() == expected) {
                servingBuffer = fetch.bytes
                servingOffset = 0
                chunkBytesRead = 0L
                sequentialResumes = 0
                chunkSize = fetch.bytes.size.toLong()
                // Rango nuevo: el presupuesto de refresco
                // vuelve a 2 para este rango.
                refreshAttempts = 0
                scheduleParallelRanges()
                return true
            }
            // El rango paralelo falló o vino incompleto: fuera
            // la ventana y se abre secuencial con el refresco
            // de siempre en la misma posición. En la gracia de
            // frontera (timeout) los rangos posteriores se
            // conservan: siguen alineados tras el rango que
            // abrirá la vía secuencial y se servirán por el
            // camino buffered normal.
            if (!boundaryTimeout) discardParallelWindow()
        } else if (buffered != null) {
            // Ventana desalineada: no se usa ningún rango suyo.
            discardParallelWindow()
        }
        if (spec == null) throw IOException("DataSource cerrado")
        val opened = try {
            openChunkWithRefresh(position, remaining)
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            if (e.responseCode == 416) return false
            throw e
        }
        current = opened.dataSource
        if (remaining == C.LENGTH_UNSET.toLong() && opened.length != C.LENGTH_UNSET.toLong()) {
            remaining = opened.length
            endPosition = position + remaining
        }
        chunkBytesRead = 0L
        sequentialResumes = 0
        chunkSize = chunkSizeFor(remaining)
        // Rango nuevo abierto: el presupuesto de refresco
        // vuelve a 2 para este rango.
        refreshAttempts = 0
        armSequentialWatchdog(firstRange = false)
        resetNextFetchPosition()
        scheduleParallelRanges()
        return true
    }

    /** Reabre en la misma posición con URL fresca tras un
     *  corte sin error HTTP (END_OF_INPUT prematuro). False
     *  solo ante el fin real (416); sin refresco disponible
     *  lanza error para que el reproductor reintente. */
    private fun reopenAfterRefresh(): Boolean {
        if (!refreshSpec()) {
            throw IOException("Corte de streaming sin refresco disponible")
        }
        current?.close()
        current = null
        servingBuffer = null
        servingOffset = 0
        val opened = try {
            openChunkWithRefresh(position, remaining)
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            if (e.responseCode == 416) return false
            throw e
        }
        current = opened.dataSource
        if (remaining == C.LENGTH_UNSET.toLong() && opened.length != C.LENGTH_UNSET.toLong()) {
            remaining = opened.length
            endPosition = position + remaining
        }
        chunkBytesRead = 0L
        sequentialResumes = 0
        chunkSize = chunkSizeFor(remaining)
        armSequentialWatchdog(firstRange = false)
        resetNextFetchPosition()
        scheduleParallelRanges()
        return true
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (remaining == 0L) return C.RESULT_END_OF_INPUT
        if (!chunked) {
            val active = current ?: return C.RESULT_END_OF_INPUT
            val read = active.read(buffer, offset, length)
            if (read > 0) {
                position += read
                if (remaining != C.LENGTH_UNSET.toLong()) remaining -= read
            }
            return read
        }
        if (progressive) {
            val active = current ?: return C.RESULT_END_OF_INPUT
            val read = try {
                active.read(buffer, offset, length)
            } catch (e: IOException) {
                if (isRefreshable(e) && refreshSpec() && advanceChunk()) {
                    return read(buffer, offset, length)
                }
                throw e
            }
            if (read == C.RESULT_END_OF_INPUT) {
                if (remaining != C.LENGTH_UNSET.toLong() && remaining <= 0L) {
                    return C.RESULT_END_OF_INPUT
                }
                // Corte de la conexión abierta: URL fresca y
                // reabrir en la misma posición (acotado por los
                // refrescos, para no girar en vacío).
                if (refreshSpec() && advanceChunk()) return read(buffer, offset, length)
                throw IOException("Corte de streaming sin refresco disponible")
            }
            if (read > 0) {
                position += read
                chunkBytesRead += read
                if (remaining != C.LENGTH_UNSET.toLong()) remaining -= read
                noteNetworkBytes(read)
            }
            return read
        }
        if (chunkBytesRead >= chunkSize) {
            if (!advanceChunk()) return C.RESULT_END_OF_INPUT
            return read(buffer, offset, length)
        }
        scheduleParallelRanges()
        val serving = servingBuffer
        if (serving != null) {
            val bufferLeft = serving.size - servingOffset
            if (bufferLeft <= 0) {
                if (!advanceChunk()) return C.RESULT_END_OF_INPUT
                return read(buffer, offset, length)
            }
            val toRead = minOf(
                length,
                bufferLeft,
                (chunkSize - chunkBytesRead).toInt()
            )
            System.arraycopy(serving, servingOffset, buffer, offset, toRead)
            servingOffset += toRead
            position += toRead
            chunkBytesRead += toRead
            if (remaining != C.LENGTH_UNSET.toLong()) remaining -= toRead
            scheduleParallelRanges()
            return toRead
        }
        val active = current ?: return C.RESULT_END_OF_INPUT
        val chunkLeft = (chunkSize - chunkBytesRead).toInt()
        val read = try {
            active.read(buffer, offset, minOf(length, chunkLeft))
        } catch (e: IOException) {
            // Rango zombi cerrado por la vigilancia: reabrir
            // en la posición exacta con conexión nueva.
            if (sequentialZombieClosed) {
                sequentialZombieClosed = false
                if (sequentialResumes < 2) {
                    sequentialResumes++
                    if (reopenSequentialAtPosition()) {
                        return read(buffer, offset, length)
                    }
                    return C.RESULT_END_OF_INPUT
                }
                throw e
            }
            // Corte a mitad de rango: URL fresca y seguir en la
            // misma posición; si no se puede, error (nunca fin
            // fingido: eso hacía saltar la canción a mitad).
            if (isRefreshable(e) && refreshSpec() && advanceChunk()) {
                return read(buffer, offset, length)
            }
            throw e
        }
        if (read == C.RESULT_END_OF_INPUT) {
            if (remaining != C.LENGTH_UNSET.toLong() && remaining <= 0L) {
                return C.RESULT_END_OF_INPUT
            }
            if (remaining == C.LENGTH_UNSET.toLong()) {
                return C.RESULT_END_OF_INPUT
            }
            // Corte sin error HTTP con audio por leer: URL
            // fresca y reabrir en la misma posición.
            return if (reopenAfterRefresh()) read(buffer, offset, length)
            else C.RESULT_END_OF_INPUT
        }
        if (read > 0) {
            position += read
            chunkBytesRead += read
            sequentialProgressNs = System.nanoTime()
            if (remaining != C.LENGTH_UNSET.toLong()) remaining -= read
            noteNetworkBytes(read)
            scheduleParallelRanges()
        }
        return read
    }

    override fun getUri(): android.net.Uri? = current?.uri ?: spec?.uri

    override fun close() {
        flushConnectionWindow()
        generation++
        closeCurrent()
        spec = null
    }

    private fun closeCurrent() {
        sequentialWatch?.cancel(false)
        sequentialWatch = null
        current?.close()
        current = null
        servingBuffer = null
        servingOffset = 0
        discardParallelWindow()
        parallelPool?.shutdownNow()
        parallelPool = null
        watchdog?.shutdownNow()
        watchdog = null
    }

    private companion object {
        const val CHUNK_BYTES = 256L * 1024L
        const val BASE_PARALLEL_WINDOW = 3
        const val MAX_PARALLEL_WINDOW = 5
    }
}
