// Gestor de búsqueda y descarga de YouTube vía NewPipe Extractor
package com.aural.player.youtube

import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.aural.player.data.CoverArtClient
import com.aural.player.data.DownloadNotifications
import com.aural.player.data.SettingsStore
import com.aural.player.data.SongCoverStore
import com.aural.player.data.downloadCoverUrl
import com.aural.player.data.TagEditor
import com.aural.player.data.TagWriteResult
import com.aural.player.shared.YoutubeTitleParser
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.StreamingService
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.json.JSONArray
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.net.URL

/**
 * Resultado de búsqueda de YouTube.
 */
data class YTResult(
    val videoId: String,
    val title: String,
    val artist: String,
    val durationSec: Long,
    /** Miniatura pequeña para filas (48–56 dp). */
    val thumbnailUrl: String?,
    /** Miniatura grande para detalle/Now Playing. */
    val thumbnailLargeUrl: String? = null,
    /** Álbum real de la canción cuando la fuente lo da. */
    val album: String? = null,
    /** Canal que subió el video, tal cual (señal de oficial:
     *  «- Topic» o el canal del artista). Se guarda ANTES de
     *  limpiar título/artista, que es cuando se perdía. */
    val channelName: String? = null,
    /** Título crudo del video, antes de limpiarlo (señales
     *  «official audio/video», lyrics, cover, remix...). */
    val rawTitle: String? = null,
    /** True si viene del catálogo de canciones (YouTube Music),
     *  no de un video suelto de la búsqueda general. */
    val isCatalogSong: Boolean = false
)

/** Tipo de colección online en la búsqueda unificada. */
enum class OnlineCollectionKind { ALBUM, PLAYLIST, ARTIST }

/** Álbum, playlist o artista online encontrado en la búsqueda. */
data class OnlineCollectionResult(
    val kind: OnlineCollectionKind,
    val url: String,
    val title: String,
    val subtitle: String,
    /** Miniatura pequeña para filas (48–56 dp). */
    val thumbnailUrl: String?,
    /** Miniatura grande para el detalle. */
    val thumbnailLargeUrl: String? = null,
    /** Solo artista: descripción del canal si la búsqueda
     *  de canales la trae (bio real, nunca inventada). */
    val description: String = "",
    /** Solo artista: suscriptores del canal (0 = no consta). */
    val subscriberCount: Long = 0L,
    /** Solo artista: canal verificado según la fuente. */
    val verified: Boolean = false,
    /** Año real del álbum si la fuente lo da (subtítulo tipo
     *  «Álbum · Artista · 2018», header del browse o descripción
     *  de la lista); null = no consta, nunca inventado. */
    val year: Int? = null,
    /** Tipo real del lanzamiento según la fuente:
     *  "album", "ep" o "single"; null = no consta,
     *  nunca inventado. Solo ordena la discografía:
     *  álbumes de estudio primero, singles después. */
    val releaseType: String? = null
)

/** Tipo desde la etiqueta que la fuente ya trae en el
 *  subtítulo («Album · Artista · 2018», «Single · …»):
 *  se captura en vez de tirarla al limpiar el texto. */
internal fun releaseTypeFromLabel(label: String?): String? =
    when (label?.trim()?.lowercase()) {
        "album", "álbum" -> "album"
        "ep" -> "ep"
        "single", "sencillo" -> "single"
        else -> null
    }

/** Tipo desde el sufijo real del título («- Single»,
 *  «- EP») cuando la fuente no da etiqueta; el resto
 *  queda sin tipo, nunca adivinado por conteo. */
internal fun releaseTypeFromTitle(title: String): String? {
    val clean = title.trim().lowercase()
    return when {
        clean.endsWith("- single") ||
            clean.endsWith("(single)") ||
            clean.endsWith("[single]") -> "single"
        clean.endsWith("- ep") ||
            clean.endsWith("(ep)") ||
            clean.endsWith("[ep]") -> "ep"
        else -> null
    }
}

/**
 * Discografía primero: álbumes de estudio, luego EP,
 * luego lo que no consta y al final los singles, que
 * ya no tapan la lista. Orden estable dentro de cada
 * nivel y nada se esconde: si ningún resultado trae
 * tipo, la lista sale tal cual vino.
 */
internal fun rankAlbumsByReleaseType(
    albums: List<OnlineCollectionResult>
): List<OnlineCollectionResult> {
    if (albums.size < 2) return albums
    fun tier(album: OnlineCollectionResult): Int =
        when (album.releaseType
            ?: releaseTypeFromTitle(album.title)) {
            "album" -> 0
            "ep" -> 1
            "single" -> 3
            else -> 2
        }
    return albums.withIndex()
        .sortedWith(compareBy({ tier(it.value) }, { it.index }))
        .map { it.value }
}

/** De dónde salió la semilla de Descubre artistas. */
enum class SimilarSeedReason {
    FOLLOWED,
    LISTENED
}

/** Semilla de descubrimiento: nombre, URL del canal si
 *  ya consta y procedencia honesta para la etiqueta. */
data class SimilarSeed(
    val name: String,
    val url: String = "",
    val reason: SimilarSeedReason =
        SimilarSeedReason.FOLLOWED
)

/** Artista similar real (relacionados de la fuente) y
 *  de qué semilla salió, para decirlo tal cual en
 *  Inicio: «Porque sigues a X» o «Porque escuchas a X». */
data class SimilarArtist(
    val artist: OnlineCollectionResult,
    val seedName: String,
    val seedReason: SimilarSeedReason =
        SimilarSeedReason.FOLLOWED
) {
    val seedLabel: String
        get() = when (seedReason) {
            SimilarSeedReason.FOLLOWED ->
                "Porque sigues a $seedName"
            SimilarSeedReason.LISTENED ->
                "Porque escuchas a $seedName"
        }
}

/** Resultado de Descubre con diagnóstico honesto: un
 *  vacío por fallo no se disfraza de «sin sugeridos». */
data class SimilarArtistsResult(
    val artists: List<SimilarArtist>,
    val diagnostic: String? = null,
    val failed: Boolean = false
)

/** Año suelto (19xx/20xx) como token independiente: no vale
 *  pegado a letras/dígitos ni dentro de un número más largo. */
private val standaloneYearRegex =
    Regex("(?<![\\p{L}\\p{N}_])(?:19|20)\\d{2}(?![\\p{L}\\p{N}_])")

/** Primer año suelto del texto, o null si no consta. */
private fun extractStandaloneYear(text: String?): Int? =
    text?.let { standaloneYearRegex.find(it)?.value?.toIntOrNull() }

/** Año de una descripción libre: solo si hay UN año suelto
 *  distinto en todo el texto; con varios años distintos el
 *  dato es ambiguo y no se inventa cuál es el del álbum. */
private fun extractUnambiguousYear(text: String?): Int? {
    if (text.isNullOrBlank()) return null
    val years = standaloneYearRegex.findAll(text)
        .mapNotNull { it.value.toIntOrNull() }
        .distinct()
        .toList()
    return years.singleOrNull()
}

/** Secciones de la búsqueda online con texto (abanico perezoso). */
enum class OnlineSearchSection { SONGS, ALBUMS, PLAYLISTS, ARTISTS }

/** Resultados online agrupados para la búsqueda unificada (1.3.0). */
data class OnlineSearchResults(
    val query: String = "",
    val songs: List<YTResult> = emptyList(),
    val albums: List<OnlineCollectionResult> = emptyList(),
    val playlists: List<OnlineCollectionResult> = emptyList(),
    val artists: List<OnlineCollectionResult> = emptyList()
)

/** Formato elegido para streaming. M4A es el defecto; en
 *  Ahorro, OPUS ~50 puede entrar como respaldo si no hay
 *  M4A de ahorro, para no gastar 128. Las descargas no
 *  usan esta preferencia y siguen en M4A. */
enum class StreamingFormatPreference {
    M4A,
    OPUS;

    companion object {
        fun fromSetting(value: String?): StreamingFormatPreference =
            if (value == "opus") OPUS else M4A
    }
}

/** Estado honesto del botón «Cargar más» de una sección:
 *  hay más, está cargando, falló y se puede reintentar, o
 *  la fuente ya dijo que no quedan resultados. */
data class OnlinePageState(
    val hasMore: Boolean = false,
    val loading: Boolean = false,
    val error: Boolean = false,
    val exhausted: Boolean = false
)

/** Diagnóstico copiable del feed/defaults, sin secretos:
 *  superficie, sección, caché, fuente, peticiones,
 *  fallback, espera de carril, speculative cancelado,
 *  items entregados/buffer y tiempo al primer pintado.
 *  Nunca guarda consulta, URL firmada, cookies ni
 *  visitorData. */
object FeedDiagnostic {
    data class Event(
        val surface: String,
        val section: String,
        val cache: String,
        val source: String,
        val requests: Int,
        val fallback: Int,
        val permitWaitMs: Long,
        val speculativeCancelled: Int,
        val items: Int,
        val bufferItems: Int,
        val firstPaintMs: Long,
        val finalPaintMs: Long = 0L,
        val networkBytes: Long = 0L,
        val atElapsedMs: Long =
            android.os.SystemClock.elapsedRealtime()
    )

    private val events = ArrayDeque<Event>()
    private var pendingSpeculativeCancelled = 0
    private var pendingSpeculativeAtMs = 0L

    /** Lo cancelado al entrar la intención interactiva se
     *  atribuye al siguiente evento de red del feed. */
    fun noteSpeculativeCancelled(count: Int) {
        if (count <= 0) return
        synchronized(events) {
            pendingSpeculativeCancelled += count
            pendingSpeculativeAtMs =
                android.os.SystemClock.elapsedRealtime()
        }
    }

    fun consumeSpeculativeCancelled(): Int =
        synchronized(events) {
            val fresh = android.os.SystemClock
                .elapsedRealtime() - pendingSpeculativeAtMs <
                30_000L
            val count = if (fresh) {
                pendingSpeculativeCancelled
            } else {
                0
            }
            pendingSpeculativeCancelled = 0
            count
        }

    fun record(event: Event) {
        synchronized(events) {
            events.addLast(event)
            while (events.size > 24) events.removeFirst()
        }
    }

    fun summary(): String {
        val recent = synchronized(events) { events.takeLast(10) }
        if (recent.isEmpty()) return ""
        return buildString {
            appendLine("Feed/defaults recientes:")
            recent.forEach { event ->
                appendLine(
                    "${event.surface}/${event.section} · " +
                        "caché ${event.cache} · fuente ${event.source} · " +
                        "peticiones ${event.requests} · " +
                        "red ${event.networkBytes} B · " +
                        "fallback ${event.fallback} · " +
                        "espera carril ${event.permitWaitMs} ms · " +
                        "speculative cancelado " +
                        "${event.speculativeCancelled} · " +
                        "items ${event.items}+" +
                        "${event.bufferItems} buffer · " +
                        "primer pintado ${event.firstPaintMs} ms" +
                        if (event.finalPaintMs >
                            event.firstPaintMs
                        ) {
                            " · final ${event.finalPaintMs} ms"
                        } else {
                            ""
                        }
                )
            }
        }.trim()
    }
}

/**
 * Busca y descarga audio de YouTube sin necesidad de API key.
 */
class YouTubeManager(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _results = MutableStateFlow<List<YTResult>>(emptyList())
    val results: StateFlow<List<YTResult>> = _results.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _onlineResults = MutableStateFlow(OnlineSearchResults())
    val onlineResults: StateFlow<OnlineSearchResults> = _onlineResults.asStateFlow()

    private val _onlineSearching = MutableStateFlow(false)
    val onlineSearching: StateFlow<Boolean> = _onlineSearching.asStateFlow()

    private val _onlineError = MutableStateFlow<String?>(null)
    val onlineError: StateFlow<String?> = _onlineError.asStateFlow()

    @Volatile
    private var onlineSearchGeneration = 0

    private val _onlineLoadingSections =
        MutableStateFlow<Set<OnlineSearchSection>>(emptySet())
    val onlineLoadingSections: StateFlow<Set<OnlineSearchSection>> =
        _onlineLoadingSections.asStateFlow()

    private val _onlineLoadedSections =
        MutableStateFlow<Set<OnlineSearchSection>>(emptySet())
    val onlineLoadedSections: StateFlow<Set<OnlineSearchSection>> =
        _onlineLoadedSections.asStateFlow()

    private val _onlinePageStates =
        MutableStateFlow<Map<OnlineSearchSection, OnlinePageState>>(
            emptyMap()
        )
    val onlinePageStates:
        StateFlow<Map<OnlineSearchSection, OnlinePageState>> =
        _onlinePageStates.asStateFlow()

    private val _downloadsPageState =
        MutableStateFlow(OnlinePageState())
    val downloadsPageState: StateFlow<OnlinePageState> =
        _downloadsPageState.asStateFlow()

    /** Entrada de la caché de búsqueda con texto: resultados
     *  por sección y cuándo se guardó cada sección. */
    /** Cursor de la siguiente página de una sección. La
     *  fuente queda registrada para no mezclar continuaciones
     *  InnerTube con páginas NewPipe ni con el respaldo WEB. */
    private data class SearchCursor(
        val source: String,
        val token: String? = null,
        val newPipePage: Page? = null,
        val query: String = "",
        val filter: String? = null,
        val generalAlbums: Boolean = false,
        val exhausted: Boolean = false,
        val pageNumber: Int = 1
    ) {
        val hasMore: Boolean
            get() = !exhausted &&
                (source == "bootstrap" ||
                    !token.isNullOrBlank() ||
                    Page.isValid(newPipePage))
    }

    private data class SearchPage<T>(
        val items: List<T>,
        val cursor: SearchCursor?,
        /** Excedente ya descargado de la misma página:
         *  no se registra/renderiza hasta «Cargar más»,
         *  que lo drena antes de pedir continuación. */
        val buffer: List<T> = emptyList(),
        val source: String = cursor?.source ?: "none",
        val fallbackCount: Int = 0
    )

    private data class SearchCacheEntry(
        val query: String,
        val sectionSavedAtMs: Map<OnlineSearchSection, Long>,
        val results: OnlineSearchResults,
        val cursors: Map<OnlineSearchSection, SearchCursor> =
            emptyMap(),
        val buffers: Map<
            OnlineSearchSection, OnlineSearchResults> =
            emptyMap()
    ) {
        fun bufferCount(section: OnlineSearchSection): Int =
            when (section) {
                OnlineSearchSection.SONGS ->
                    buffers[section]?.songs?.size ?: 0
                OnlineSearchSection.ALBUMS ->
                    buffers[section]?.albums?.size ?: 0
                OnlineSearchSection.PLAYLISTS ->
                    buffers[section]?.playlists?.size ?: 0
                OnlineSearchSection.ARTISTS ->
                    buffers[section]?.artists?.size ?: 0
            }

        fun hasMore(section: OnlineSearchSection): Boolean =
            bufferCount(section) > 0 ||
                cursors[section]?.hasMore == true
    }

    private val searchCacheTtlMs = 24L * 60L * 60L * 1000L
    private val searchCacheLock = Any()
    private val onlineSectionInFlight = mutableSetOf<String>()

    @Volatile
    private var currentOnlineCacheKey: String? = null

    /** Caché de navegación + disco: resultados por consulta.
     *  Cambiar de pestaña o subpestaña, o entrar y salir de un
     *  detalle, no vuelve a buscar; cerrar y reabrir la app
     *  tampoco, porque la entrada vive en disco (24 h). */
    private val onlineSearchCache =
        java.util.Collections.synchronizedMap(
            object : LinkedHashMap<String, SearchCacheEntry>(16, 0.75f, true) {
                override fun removeEldestEntry(
                    eldest: MutableMap.MutableEntry<String, SearchCacheEntry>?
                ): Boolean = size > 24
            }
        )

    private fun normalizeSearchQuery(query: String): String =
        query.trim().lowercase()

    /** True si esa consulta ya tiene canciones cacheadas en
     *  memoria (sale al instante, sin debounce). */
    fun hasCachedOnlineResults(query: String): Boolean =
        synchronized(onlineSearchCache) {
            onlineSearchCache[normalizeSearchQuery(query)]
                ?.sectionSavedAtMs?.containsKey(OnlineSearchSection.SONGS) == true
        }

    @Volatile
    private var interactiveFeedGeneration: Long = 0L

    @Volatile
    private var visiblePrefetchGeneration: Long = 0L

    /** Entró una intención que el usuario está mirando:
     *  el prefetch especulativo/queue-next cede ya. La
     *  urgente y la siguiente protegida de Radio/Party
     *  no se tocan. [newGeneration] solo cuando la
     *  consulta/superficie reemplaza a la anterior. */
    fun noteInteractiveIntent(
        newGeneration: Boolean = false
    ): Long {
        visiblePrefetchGeneration++
        FeedDiagnostic.noteSpeculativeCancelled(
            YouTubeStreamResolver
                .cancelSpeculativeForInteractive()
        )
        interactiveFeedGeneration = if (newGeneration) {
            NewPipeHttpGate.beginInteractiveIntent()
        } else {
            NewPipeHttpGate.noteInteractiveIntent()
            NewPipeHttpGate.currentInteractiveGeneration()
                .takeIf { it > 0L }
                ?: NewPipeHttpGate.beginInteractiveIntent()
        }
        return interactiveFeedGeneration
    }

    /** Escribir/cambiar pestaña/lado: no nace ni sigue
     *  prefetch visible de la vista anterior. */
    fun cancelVisiblePrefetch() {
        visiblePrefetchGeneration++
        FeedDiagnostic.noteSpeculativeCancelled(
            YouTubeStreamResolver
                .cancelSpeculativeForInteractive() +
                NewPipeHttpGate.cancelAllSpeculative()
        )
    }

    private data class FeedOpStats(
        val requests: Int = 0,
        val fallback: Int = 0,
        val permitWaitMs: Long = 0L,
        val operationId: Long = 0L,
        val firstPartialMs: Long? = null,
        val networkBytes: Long = 0L
    )

    private fun <T> withFeedOperation(
        priority: NewPipeRequestPriority,
        label: String,
        generation: Long = interactiveFeedGeneration,
        deadlineMs: Long = 0L,
        operationId: Long = NewPipeHttpGate.nextOperationId(),
        block: () -> T
    ): Pair<T, FeedOpStats> {
        val deadline = if (deadlineMs > 0L) {
            android.os.SystemClock.elapsedRealtime() + deadlineMs
        } else {
            0L
        }
        var context: NewPipeHttpGate.RequestContext? = null
        val result = NewPipeHttpGate.withPriority(
            priority = priority,
            videoId = null,
            generation = if (
                priority == NewPipeRequestPriority.INTERACTIVE
            ) {
                generation
            } else {
                0L
            },
            operationId = operationId,
            operationLabel = label,
            deadlineElapsedMs = deadline
        ) {
            context = NewPipeHttpGate.currentContext()
            block()
        }
        val captured = context
        return result to FeedOpStats(
            requests = captured?.requestCount ?: 0,
            fallback = captured?.fallbackCount ?: 0,
            permitWaitMs = captured?.permitWaitMs ?: 0L,
            operationId = operationId,
            networkBytes = captured?.networkBytes ?: 0L
        )
    }

    private fun feedPageSize(
        section: OnlineSearchSection
    ): Int = when (section) {
        OnlineSearchSection.SONGS -> 20
        OnlineSearchSection.ALBUMS -> 12
        OnlineSearchSection.PLAYLISTS -> 12
        OnlineSearchSection.ARTISTS -> 8
    }

    /** Pre-resuelve en segundo plano las primeras canciones
     *  visibles (solo la URL, sin bajar audio): al tocar una,
     *  el reproductor ya tiene la URL y suena casi al
     *  instante. Con límite para no gastar datos ni red. */
    fun prefetchVisibleSongs(songs: List<YTResult>) {
        // Con el ahorro de datos activo en conexión medida no
        // se pre-resuelve nada: cada canción paga su resolución
        // solo al tocarla.
        if (com.aural.player.data.DataSaverGate.active(context)) return
        // Mientras el usuario espera búsqueda/defaults no
        // nace prefetch visible: primero pinta lo pedido.
        if (NewPipeHttpGate.interactiveInFlightCount() > 0) return
        val ids = songs.map { it.videoId }
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)
        if (ids.isEmpty()) return
        val generation = visiblePrefetchGeneration
        scope.launch {
            val settings = SettingsStore(context)
            val preferQuality = try {
                settings.streamingQuality.first() == "quality"
            } catch (_: Exception) {
                false
            }
            val format = try {
                StreamingFormatPreference.fromSetting(
                    settings.streamingFormat.first()
                )
            } catch (_: Exception) {
                StreamingFormatPreference.M4A
            }
            // Empieza una; las siguientes solo en reposo,
            // sin interactivo pendiente y sin otra
            // extracción especulativa en curso. Escribir o
            // cambiar de vista avanza la generación y esta
            // cola muere sin tocar Radio/Party next.
            ids.forEachIndexed { index, videoId ->
                if (index > 0) {
                    var waitedMs = 0L
                    while (waitedMs < 12_000L) {
                        if (generation !=
                                visiblePrefetchGeneration ||
                            NewPipeHttpGate
                                .interactiveInFlightCount() > 0
                        ) {
                            return@launch
                        }
                        if (!YouTubeStreamResolver
                                .hasNonSessionPrefetch()
                        ) {
                            break
                        }
                        kotlinx.coroutines.delay(400L)
                        waitedMs += 400L
                    }
                    if (YouTubeStreamResolver
                            .hasNonSessionPrefetch()
                    ) {
                        return@launch
                    }
                }
                if (generation != visiblePrefetchGeneration ||
                    NewPipeHttpGate.interactiveInFlightCount() > 0
                ) {
                    return@launch
                }
                YouTubeStreamResolver.prefetch(
                    videoId, preferQuality, format
                )
            }
        }
    }

    private val _downloading = MutableStateFlow<Set<String>>(emptySet())
    val downloading: StateFlow<Set<String>> = _downloading.asStateFlow()

    // Progreso por videoId: 0.0 a 1.0
    private val _progress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val progress: StateFlow<Map<String, Float>> = _progress.asStateFlow()

    // Detalles por videoId: bytes descargados, total y velocidad.
    private val _details =
        MutableStateFlow<Map<String, com.aural.player.data.ActiveDownload>>(emptyMap())
    val details: StateFlow<Map<String, com.aural.player.data.ActiveDownload>> =
        _details.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)

    // v1.0.7: videos descargados en esta sesión (videoId -> nombre de archivo).
    // Vive en el manager (no en un remember) para que el indicador "Descargada"
    // sobreviva a que la pantalla salga de la composición durante el rescan.
    private val _downloaded = MutableStateFlow<Map<String, String>>(emptyMap())
    val downloaded: StateFlow<Map<String, String>> = _downloaded.asStateFlow()

    fun markDownloaded(videoId: String, fileName: String) {
        _downloaded.value = _downloaded.value + (videoId to fileName)
    }
    val error: StateFlow<String?> = _error.asStateFlow()

    fun clearError() { _error.value = null }

    /**
     * Cancela una descarga en curso.
     */
    /** Descargas pausadas por el usuario: el supervisor
     *  espera sin gastar red y conserva el parcial. */
    private val pausedDownloads =
        java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun pauseDownload(videoId: String) {
        if (videoId !in _downloading.value) return
        pausedDownloads += videoId
        _details.value[videoId]?.let { detail ->
            _details.value = _details.value + (videoId to detail.copy(
                status = "Pausada", paused = true, speedBytesPerSec = 0L
            ))
        }
    }

    fun resumeDownload(videoId: String) {
        pausedDownloads -= videoId
        _details.value[videoId]?.let { detail ->
            _details.value = _details.value + (videoId to detail.copy(
                status = "Reanudando…", paused = false
            ))
        }
        // Trabajo en espera de acción: reintento manual =
        // camino fresco siempre.
        retryWaitingDownload(videoId)
    }

    fun cancelDownload(videoId: String) {
        pausedDownloads -= videoId
        removePersistentDownload(videoId)
        // Al quitarlo de _downloading, el loop de descarga lo detecta y se detiene
        _downloading.value = _downloading.value - videoId
        _progress.value = _progress.value - videoId
        _details.value = _details.value - videoId
        DownloadNotifications.cancel(
            context, DownloadNotifications.idFor("youtube:$videoId")
        )
        android.util.Log.d("YouTubeManager", "Descarga cancelada: $videoId")
    }

    @Volatile
    private var downloadsSearchGeneration = 0

private data class DownloadsSearchCacheEntry(
        val results: List<YTResult>,
        val cursor: SearchCursor?,
        val buffer: List<YTResult> = emptyList()
    ) {
        val hasMore: Boolean
            get() = buffer.isNotEmpty() || cursor?.hasMore == true
    }

    private val downloadsSearchCache =
        java.util.Collections.synchronizedMap(
            object : LinkedHashMap<String, DownloadsSearchCacheEntry>(
                16, 0.75f, true
            ) {
                override fun removeEldestEntry(
                    eldest: MutableMap.MutableEntry<
                        String, DownloadsSearchCacheEntry>? 
                ): Boolean = size > 16
            }
        )

    @Volatile
    private var downloadsSearchQuery: String = ""

    @Volatile
    private var downloadsSearchCursor: SearchCursor? = null

    @Volatile
    private var downloadsSearchBuffer: List<YTResult> =
        emptyList()

    /**
     * Búsqueda de la pestaña Descargas: la MISMA híbrida de
     * Online (catálogo de YouTube Music primero, con su álbum;
     * la búsqueda general de videos solo si el catálogo viene
     * vacío). Antes era la general sin filtro y salían
     * reuploads y lyric videos primero, sin álbum nunca.
     * El orden por niveles de oficial lo pone
     * [rankDownloadResults] dentro de la híbrida.
     */
    fun search(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        val feedGeneration = noteInteractiveIntent(
            newGeneration = true
        )
        val generation = ++downloadsSearchGeneration
        downloadsSearchQuery = clean
        val cacheKey = normalizeSearchQuery(clean)
        synchronized(downloadsSearchCache) {
            downloadsSearchCache[cacheKey]
                ?.takeIf {
                    it.results.isNotEmpty() ||
                        it.buffer.isNotEmpty()
                }
        }?.let { cached ->
            downloadsSearchCursor = cached.cursor
            downloadsSearchBuffer = cached.buffer
            _results.value = cached.results
            _downloadsPageState.value = pageStateFor(
                cached.cursor, cached.buffer.isNotEmpty()
            )
            _isSearching.value = false
            FeedDiagnostic.record(
                FeedDiagnostic.Event(
                    surface = "descargas",
                    section = "canciones",
                    cache = "sesión",
                    source = cached.cursor?.source ?: "none",
                    requests = 0,
                    fallback = 0,
                    permitWaitMs = 0L,
                    speculativeCancelled = 0,
                    items = cached.results.size,
                    bufferItems = cached.buffer.size,
                    firstPaintMs =
                        android.os.SystemClock.elapsedRealtime() -
                            startedElapsedMs
                )
            )
            return
        }
        _isSearching.value = true
        _results.value = emptyList()
        downloadsSearchBuffer = emptyList()
        _downloadsPageState.value = OnlinePageState(loading = true)
        scope.launch {
            try {
                // Descargas reutiliza la caché de disco de
                // Canciones online: tras reiniciar el proceso
                // pinta stale al instante y solo refresca si
                // venció, sin borrar lo ya visto.
                val diskEntry = loadSearchCacheEntry(cacheKey)
                val diskSongs = diskEntry?.results?.songs
                    .orEmpty()
                val diskSavedAt = diskEntry?.sectionSavedAtMs
                    ?.get(OnlineSearchSection.SONGS)
                if (diskEntry != null && diskSavedAt != null &&
                    (diskSongs.isNotEmpty() ||
                        diskEntry.buffers[
                            OnlineSearchSection.SONGS
                        ]?.songs?.isNotEmpty() == true)
                ) {
                    val diskBuffer = diskEntry.buffers[
                        OnlineSearchSection.SONGS
                    ]?.songs.orEmpty()
                    synchronized(downloadsSearchCache) {
                        downloadsSearchCache[cacheKey] =
                            DownloadsSearchCacheEntry(
                                diskSongs,
                                diskEntry.cursors[
                                    OnlineSearchSection.SONGS
                                ],
                                diskBuffer
                            )
                    }
                    withContext(Dispatchers.Main) {
                        if (generation !=
                            downloadsSearchGeneration
                        ) {
                            return@withContext
                        }
                        downloadsSearchCursor = diskEntry.cursors[
                            OnlineSearchSection.SONGS
                        ]
                        downloadsSearchBuffer = diskBuffer
                        _results.value = diskSongs
                        _downloadsPageState.value = pageStateFor(
                            downloadsSearchCursor,
                            diskBuffer.isNotEmpty()
                        )
                        _isSearching.value = false
                    }
                    FeedDiagnostic.record(
                        FeedDiagnostic.Event(
                            surface = "descargas",
                            section = "canciones",
                            cache = if (
                                System.currentTimeMillis() -
                                    diskSavedAt < searchCacheTtlMs
                            ) {
                                "disco vigente"
                            } else {
                                "disco stale"
                            },
                            source = diskEntry.cursors[
                                OnlineSearchSection.SONGS
                            ]?.source ?: "none",
                            requests = 0,
                            fallback = 0,
                            permitWaitMs = 0L,
                            speculativeCancelled = 0,
                            items = diskSongs.size,
                            bufferItems = diskBuffer.size,
                            firstPaintMs =
                                android.os.SystemClock
                                    .elapsedRealtime() -
                                    startedElapsedMs
                        )
                    )
                    if (System.currentTimeMillis() - diskSavedAt <
                        searchCacheTtlMs
                    ) {
                        return@launch
                    }
                }
                val service: StreamingService =
                    NewPipe.getService("YouTube")
                val (page, stats) = try {
                    withFeedOperation(
                        priority =
                            NewPipeRequestPriority.INTERACTIVE,
                        label = "descargas/canciones",
                        generation = feedGeneration,
                        deadlineMs = 18_000L
                    ) {
                        searchSongsHybridPage(service, clean)
                    }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines
                            .CancellationException
                    ) {
                        throw e
                    }
                    null to FeedOpStats()
                }
                val allItems = (
                    page?.items.orEmpty() + page?.buffer.orEmpty()
                    ).distinctBy { it.videoId }
                val items = allItems.take(20)
                val buffer = allItems.drop(20)
                val cursor = page?.cursor
                // Un vacío/fallo transitorio no pisa la
                // caché buena ni se cachea como verdad.
                if (items.isNotEmpty()) {
                    synchronized(downloadsSearchCache) {
                        downloadsSearchCache[cacheKey] =
                            DownloadsSearchCacheEntry(
                                items, cursor, buffer
                            )
                    }
                    saveDownloadsSongsToDiskCache(
                        cacheKey, clean, items, buffer, cursor
                    )
                }
                withContext(Dispatchers.Main) {
                    if (generation != downloadsSearchGeneration) {
                        return@withContext
                    }
                    if (items.isNotEmpty() ||
                        _results.value.isEmpty()
                    ) {
                        downloadsSearchCursor = cursor
                        downloadsSearchBuffer = buffer
                        _results.value = items
                        _downloadsPageState.value =
                            if (page == null) {
                                OnlinePageState(error = true)
                            } else {
                                pageStateFor(
                                    cursor, buffer.isNotEmpty()
                                )
                            }
                    }
                    _isSearching.value = false
                }
                FeedDiagnostic.record(
                    FeedDiagnostic.Event(
                        surface = "descargas",
                        section = "canciones",
                        cache = if (diskSavedAt != null) {
                            "disco stale+red"
                        } else {
                            "sin caché"
                        },
                        source = page?.source ?: "error",
                        requests = stats.requests,
                        fallback = maxOf(
                            stats.fallback,
                            page?.fallbackCount ?: 0
                        ),
                        permitWaitMs = stats.permitWaitMs,
                        speculativeCancelled =
                            FeedDiagnostic.consumeSpeculativeCancelled(),
                        items = items.size,
                        bufferItems = buffer.size,
                        firstPaintMs =
                            android.os.SystemClock
                                .elapsedRealtime() -
                                startedElapsedMs
                    )
                )
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) {
                    throw e
                }
                android.util.Log.e(
                    "YouTubeManager",
                    "Error buscando: ${e.message}"
                )
                withContext(Dispatchers.Main) {
                    if (generation == downloadsSearchGeneration) {
                        if (_results.value.isEmpty()) {
                            _downloadsPageState.value =
                                OnlinePageState(error = true)
                        }
                        _isSearching.value = false
                    }
                }
            }
        }
    }

    /** Guarda Canciones de Descargas en la misma entrada
     *  de disco que Online, sin pisar otras secciones. */
    private fun saveDownloadsSongsToDiskCache(
        cacheKey: String,
        clean: String,
        items: List<YTResult>,
        buffer: List<YTResult>,
        cursor: SearchCursor?
    ) {
        synchronized(searchCacheLock) {
            val existing = loadSearchCacheEntry(cacheKey)
            val built = SearchCacheEntry(
                query = clean,
                sectionSavedAtMs =
                    (existing?.sectionSavedAtMs ?: emptyMap()) +
                        (OnlineSearchSection.SONGS to
                            System.currentTimeMillis()),
                results = (existing?.results
                    ?: OnlineSearchResults(query = clean))
                    .copy(query = clean, songs = items),
                cursors = (existing?.cursors ?: emptyMap()) +
                    (OnlineSearchSection.SONGS to
                        (cursor ?: SearchCursor(
                            source = "none",
                            query = clean,
                            exhausted = true
                        ))),
                buffers = (existing?.buffers ?: emptyMap()) +
                    (OnlineSearchSection.SONGS to
                        OnlineSearchResults(
                            query = clean, songs = buffer
                        ))
            )
            saveSearchCacheEntry(cacheKey, built)
        }
    }

    /** «Cargar más» de Descargas: primero drena el buffer
     *  ya descargado; solo sin buffer pide continuación.
     *  Añade sin duplicados y conserva lo visto si falla. */
    fun loadMoreDownloadsSearch() {
        val clean = downloadsSearchQuery
        val cursor = downloadsSearchCursor
        if (clean.isBlank() ||
            _downloadsPageState.value.loading ||
            (downloadsSearchBuffer.isEmpty() &&
                cursor?.hasMore != true)
        ) {
            return
        }
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        val feedGeneration = noteInteractiveIntent()
        val generation = downloadsSearchGeneration
        _downloadsPageState.value =
            _downloadsPageState.value.copy(
                loading = true,
                error = false
            )
        scope.launch {
            try {
                val current = _results.value
                val buffered = downloadsSearchBuffer
                    .filter { candidate ->
                        current.none {
                            it.videoId == candidate.videoId
                        }
                    }
                if (downloadsSearchBuffer.isNotEmpty() &&
                    buffered.isEmpty()
                ) {
                    // Buffer entero duplicado: se limpia para
                    // no reintentarlo en cada «Cargar más».
                    downloadsSearchBuffer = emptyList()
                    synchronized(downloadsSearchCache) {
                        downloadsSearchCache[
                            normalizeSearchQuery(clean)
                        ] = DownloadsSearchCacheEntry(
                            current, cursor, emptyList()
                        )
                    }
                    if (cursor?.hasMore != true) {
                        withContext(Dispatchers.Main) {
                            if (generation ==
                                downloadsSearchGeneration
                            ) {
                                _downloadsPageState.value =
                                    pageStateFor(cursor, false)
                            }
                        }
                        return@launch
                    }
                }
                if (buffered.isNotEmpty()) {
                    val chunk = buffered.take(20)
                    val remaining = buffered.drop(20)
                    val merged = (current + chunk)
                        .distinctBy { it.videoId }
                    synchronized(downloadsSearchCache) {
                        downloadsSearchCache[
                            normalizeSearchQuery(clean)
                        ] = DownloadsSearchCacheEntry(
                            merged, cursor, remaining
                        )
                    }
                    saveDownloadsSongsToDiskCache(
                        normalizeSearchQuery(clean), clean,
                        merged, remaining, cursor
                    )
                    withContext(Dispatchers.Main) {
                        if (generation !=
                                downloadsSearchGeneration ||
                            downloadsSearchQuery != clean
                        ) {
                            return@withContext
                        }
                        downloadsSearchBuffer = remaining
                        _results.value = merged
                        _downloadsPageState.value = pageStateFor(
                            cursor, remaining.isNotEmpty()
                        )
                    }
                    FeedDiagnostic.record(
                        FeedDiagnostic.Event(
                            surface = "descargas",
                            section = "cargar-mas",
                            cache = "buffer",
                            source = cursor?.source ?: "none",
                            requests = 0,
                            fallback = 0,
                            permitWaitMs = 0L,
                            speculativeCancelled = 0,
                            items = merged.size,
                            bufferItems = remaining.size,
                            firstPaintMs =
                                android.os.SystemClock
                                    .elapsedRealtime() -
                                    startedElapsedMs
                        )
                    )
                    return@launch
                }
                val service: StreamingService =
                    NewPipe.getService("YouTube")
                val (page, stats) = withFeedOperation(
                    priority = NewPipeRequestPriority.INTERACTIVE,
                    label = "descargas/cargar-mas",
                    generation = feedGeneration,
                    deadlineMs = 18_000L
                ) {
                    fetchNextSongsPage(
                        service, clean, cursor!!
                    )
                }
                val fetched = (page.items + page.buffer)
                    .distinctBy { it.videoId }
                val chunk = fetched.take(20)
                val remaining = fetched.drop(20)
                val merged = (current + chunk)
                    .distinctBy { it.videoId }
                val added = merged.size - current.size
                val nextCursor = if (added <= 0 &&
                    remaining.isEmpty()
                ) {
                    page.cursor?.copy(exhausted = true)
                        ?: cursor?.copy(exhausted = true)
                } else {
                    page.cursor
                }
                synchronized(downloadsSearchCache) {
                    downloadsSearchCache[
                        normalizeSearchQuery(clean)
                    ] = DownloadsSearchCacheEntry(
                        merged, nextCursor, remaining
                    )
                }
                saveDownloadsSongsToDiskCache(
                    normalizeSearchQuery(clean), clean,
                    merged, remaining, nextCursor
                )
                withContext(Dispatchers.Main) {
                    if (generation != downloadsSearchGeneration ||
                        downloadsSearchQuery != clean
                    ) {
                        return@withContext
                    }
                    downloadsSearchCursor = nextCursor
                    downloadsSearchBuffer = remaining
                    _results.value = merged
                    _downloadsPageState.value = pageStateFor(
                        nextCursor, remaining.isNotEmpty()
                    )
                }
                FeedDiagnostic.record(
                    FeedDiagnostic.Event(
                        surface = "descargas",
                        section = "cargar-mas",
                        cache = "red",
                        source = page.source,
                        requests = stats.requests,
                        fallback = maxOf(
                            stats.fallback, page.fallbackCount
                        ),
                        permitWaitMs = stats.permitWaitMs,
                        speculativeCancelled =
                            FeedDiagnostic.consumeSpeculativeCancelled(),
                        items = merged.size,
                        bufferItems = remaining.size,
                        firstPaintMs =
                            android.os.SystemClock
                                .elapsedRealtime() -
                                startedElapsedMs
                    )
                )
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) {
                    throw e
                }
                android.util.Log.e(
                    "YouTubeManager",
                    "Error cargando más en Descargas: ${e.message}"
                )
                withContext(Dispatchers.Main) {
                    if (generation == downloadsSearchGeneration) {
                        _downloadsPageState.value =
                            OnlinePageState(
                                hasMore = true,
                                error = true
                            )
                    }
                }
            }
        }
    }

    /**
     * Búsqueda con texto (2ª tanda de consumo): primero
     * Canciones y a mostrar. Álbumes, Playlists y Artistas NO
     * se piden de golpe: se resuelven cuando el usuario llega
     * a su sección ([ensureOnlineSection]). Cada sección
     * cacheada vigente sale de disco sin petición; la expirada
     * se sirve de disco y se refresca en segundo plano.
     */
    fun searchUnified(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) {
            _onlineSearching.value = false
            _onlineError.value = null
            return
        }
        val cacheKey = normalizeSearchQuery(clean)
        val changedQuery = currentOnlineCacheKey != cacheKey
        currentOnlineCacheKey = cacheKey
        noteInteractiveIntent(newGeneration = changedQuery)
        val generation = ++onlineSearchGeneration
        _onlineError.value = null
        scope.launch {
            val entry = loadSearchCacheEntry(cacheKey)
            if (entry != null) {
                publishSearchEntry(
                    entry.copy(
                        query = clean,
                        results = entry.results.copy(query = clean)
                    ),
                    generation
                )
            }
            val songsSavedAt =
                entry?.sectionSavedAtMs?.get(OnlineSearchSection.SONGS)
            val fresh = songsSavedAt != null &&
                System.currentTimeMillis() - songsSavedAt < searchCacheTtlMs
            if (fresh) {
                if (generation == onlineSearchGeneration) {
                    _onlineSearching.value = false
                }
                return@launch
            }
            fetchOnlineSection(
                clean, cacheKey, OnlineSearchSection.SONGS,
                generation, background = entry != null
            )
        }
    }

    /** Resuelve una sección cuando el usuario llega a ella:
     *  vigente en caché = sin petición; expirada = se sirve y
     *  se refresca en segundo plano; ausente = se pide solo
     *  esa sección (la UI muestra su skeleton). */
    fun ensureOnlineSection(query: String, section: OnlineSearchSection) {
        val clean = query.trim()
        if (clean.isBlank()) return
        val cacheKey = normalizeSearchQuery(clean)
        if (currentOnlineCacheKey != cacheKey) {
            searchUnified(clean)
            if (section == OnlineSearchSection.SONGS) return
        } else {
            noteInteractiveIntent()
        }
        val generation = onlineSearchGeneration
        scope.launch {
            val entry = loadSearchCacheEntry(cacheKey)
            if (entry != null) {
                publishSearchEntry(
                    entry.copy(
                        query = clean,
                        results = entry.results.copy(query = clean)
                    ),
                    generation
                )
            }
            val savedAt = entry?.sectionSavedAtMs?.get(section)
            val fresh = savedAt != null &&
                System.currentTimeMillis() - savedAt < searchCacheTtlMs
            if (fresh) return@launch
            fetchOnlineSection(
                clean, cacheKey, section, generation,
                background = savedAt != null
            )
        }
    }

    private fun publishSearchEntry(entry: SearchCacheEntry, generation: Int) {
        synchronized(onlineSearchCache) {
            onlineSearchCache[normalizeSearchQuery(entry.query)] = entry
        }
        if (generation != onlineSearchGeneration) return
        if (currentOnlineCacheKey != normalizeSearchQuery(entry.query)) return
        _onlineResults.value = entry.results.copy(query = entry.query)
        _onlineLoadedSections.value = entry.sectionSavedAtMs.keys
        _onlinePageStates.value = OnlineSearchSection.values()
            .associateWith { section ->
                val previous = _onlinePageStates.value[section]
                if (previous?.loading == true) {
                    previous
                } else {
                    pageStateFor(
                        entry.cursors[section],
                        entry.bufferCount(section) > 0
                    )
                }
            }
        _onlineSearching.value =
            OnlineSearchSection.SONGS !in entry.sectionSavedAtMs
        _onlineError.value = null
    }

    private fun sectionHasContent(
        results: OnlineSearchResults,
        section: OnlineSearchSection
    ): Boolean = when (section) {
        OnlineSearchSection.SONGS -> results.songs.isNotEmpty()
        OnlineSearchSection.ALBUMS -> results.albums.isNotEmpty()
        OnlineSearchSection.PLAYLISTS -> results.playlists.isNotEmpty()
        OnlineSearchSection.ARTISTS -> results.artists.isNotEmpty()
    }

    private fun mergeSearchSection(
        base: OnlineSearchResults,
        fetched: OnlineSearchResults,
        section: OnlineSearchSection
    ): OnlineSearchResults = when (section) {
        OnlineSearchSection.SONGS -> base.copy(songs = fetched.songs)
        OnlineSearchSection.ALBUMS -> base.copy(albums = fetched.albums)
        OnlineSearchSection.PLAYLISTS ->
            base.copy(playlists = fetched.playlists)
        OnlineSearchSection.ARTISTS -> base.copy(artists = fetched.artists)
    }

    private fun pageStateFor(
        cursor: SearchCursor?,
        hasBuffer: Boolean = false
    ): OnlinePageState = when {
        hasBuffer -> OnlinePageState(hasMore = true)
        cursor == null -> OnlinePageState()
        cursor.hasMore -> OnlinePageState(hasMore = true)
        cursor.exhausted -> OnlinePageState(exhausted = true)
        else -> OnlinePageState()
    }

    private fun sectionOnlyResults(
        results: OnlineSearchResults,
        section: OnlineSearchSection
    ): OnlineSearchResults = when (section) {
        OnlineSearchSection.SONGS -> OnlineSearchResults(
            query = results.query, songs = results.songs
        )
        OnlineSearchSection.ALBUMS -> OnlineSearchResults(
            query = results.query, albums = results.albums
        )
        OnlineSearchSection.PLAYLISTS -> OnlineSearchResults(
            query = results.query, playlists = results.playlists
        )
        OnlineSearchSection.ARTISTS -> OnlineSearchResults(
            query = results.query, artists = results.artists
        )
    }

    private fun splitSectionResults(
        results: OnlineSearchResults,
        section: OnlineSearchSection
    ): Pair<OnlineSearchResults, OnlineSearchResults> {
        val limit = feedPageSize(section)
        return when (section) {
            OnlineSearchSection.SONGS -> {
                val distinct = results.songs
                    .distinctBy { it.videoId }
                results.copy(songs = distinct.take(limit)) to
                    OnlineSearchResults(
                        query = results.query,
                        songs = distinct.drop(limit)
                    )
            }
            OnlineSearchSection.ALBUMS -> {
                val distinct = rankAlbumsByReleaseType(
                    results.albums.distinctBy { it.url }
                )
                results.copy(albums = distinct.take(limit)) to
                    OnlineSearchResults(
                        query = results.query,
                        albums = distinct.drop(limit)
                    )
            }
            OnlineSearchSection.PLAYLISTS -> {
                val distinct = results.playlists
                    .distinctBy { it.url }
                results.copy(
                    playlists = distinct.take(limit)
                ) to OnlineSearchResults(
                    query = results.query,
                    playlists = distinct.drop(limit)
                )
            }
            OnlineSearchSection.ARTISTS -> {
                val distinct = results.artists
                    .distinctBy { it.url }
                results.copy(artists = distinct.take(limit)) to
                    OnlineSearchResults(
                        query = results.query,
                        artists = distinct.drop(limit)
                    )
            }
        }
    }

    private fun fetchOnlineSection(
        clean: String,
        cacheKey: String,
        section: OnlineSearchSection,
        generation: Int,
        background: Boolean
    ) {
        val flightKey = "$cacheKey|${section.name}"
        synchronized(searchCacheLock) {
            if (!onlineSectionInFlight.add(flightKey)) return
        }
        if (section == OnlineSearchSection.SONGS && !background) {
            _onlineSearching.value = true
        }
        _onlineLoadingSections.value = _onlineLoadingSections.value + section
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        try {
            val service: StreamingService = NewPipe.getService("YouTube")
            var fetchedCursor: SearchCursor? = null
            var fetchedSource = "none"
            var fetchedFallback = 0
            var fetchedBuffer = OnlineSearchResults(query = clean)
            var fetchedFailed = false
            val priority = if (background) {
                NewPipeRequestPriority.BACKGROUND
            } else {
                NewPipeRequestPriority.INTERACTIVE
            }
            val (fetchedRaw, stats) = try {
                withFeedOperation(
                    priority = priority,
                    label = "online/" +
                        section.name.lowercase(),
                    generation = interactiveFeedGeneration,
                    deadlineMs = if (background) {
                        25_000L
                    } else {
                        18_000L
                    }
                ) {
                    when (section) {
                        OnlineSearchSection.SONGS -> {
                            val page =
                                searchSongsHybridPage(
                                    service, clean
                                )
                            fetchedCursor = page.cursor
                            fetchedSource = page.source
                            fetchedFallback =
                                page.fallbackCount
                            OnlineSearchResults(
                                query = clean,
                                songs = page.items + page.buffer
                            )
                        }
                        OnlineSearchSection.ALBUMS -> {
                            val page =
                                searchAlbumsHybridPage(
                                    service, clean
                                )
                            fetchedCursor = page.cursor
                            fetchedSource = page.source
                            fetchedFallback =
                                page.fallbackCount
                            OnlineSearchResults(
                                query = clean,
                                albums = page.items + page.buffer
                            )
                        }
                        OnlineSearchSection.PLAYLISTS -> {
                            val page = searchCollectionsPage(
                                service, clean,
                                "music_playlists",
                                OnlineCollectionKind.PLAYLIST,
                                null
                            )
                            fetchedCursor = page.cursor
                            fetchedSource = page.source
                            fetchedFallback =
                                page.fallbackCount
                            OnlineSearchResults(
                                query = clean,
                                playlists =
                                    page.items + page.buffer
                            )
                        }
                        OnlineSearchSection.ARTISTS -> {
                            val page =
                                searchArtistsHybridPage(
                                    service, clean
                                )
                            fetchedCursor = page.cursor
                            fetchedSource = page.source
                            fetchedFallback =
                                page.fallbackCount
                            OnlineSearchResults(
                                query = clean,
                                artists =
                                    page.items + page.buffer
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines
                        .CancellationException
                ) {
                    throw e
                }
                fetchedFailed = true
                OnlineSearchResults(query = clean) to
                    FeedOpStats()
            }
            val split = splitSectionResults(fetchedRaw, section)
            val fetched = split.first
            fetchedBuffer = split.second
            // La fusión y el guardado se serializan recargando
            // la entrada más fresca: dos secciones que terminan
            // a la vez no se pisan entre sí, y una sección ya
            // lanzada se guarda en disco aunque el usuario haya
            // salido de la búsqueda.
            val existing = synchronized(searchCacheLock) {
                loadSearchCacheEntry(cacheKey)
            }
            val existingHasContent = existing != null &&
                sectionHasContent(existing.results, section)
            if (fetchedFailed &&
                !sectionHasContent(fetched, section) &&
                !existingHasContent
            ) {
                // Vacío por fallo/deadline no se cachea como
                // verdad 24 h: se marca cargada en esta vista
                // para salir del esqueleto y se reintenta al
                // reentrar.
                existing?.let {
                    publishSearchEntry(
                        it.copy(
                            query = clean,
                            results = it.results.copy(query = clean)
                        ),
                        generation
                    )
                }
                if (generation == onlineSearchGeneration &&
                    currentOnlineCacheKey == cacheKey
                ) {
                    _onlineLoadedSections.value =
                        _onlineLoadedSections.value + section
                    _onlinePageStates.value =
                        _onlinePageStates.value + (section to
                            OnlinePageState(
                                hasMore = true,
                                error = true
                            ))
                }
            } else if (!sectionHasContent(fetched, section) &&
                existingHasContent
            ) {
                // Un refresco vacío (red caída) no pisa la
                // sección buena que ya se está sirviendo.
                existing?.let {
                    publishSearchEntry(
                        it.copy(
                            query = clean,
                            results = it.results.copy(query = clean)
                        ),
                        generation
                    )
                }
            } else {
                val entry = synchronized(searchCacheLock) {
                    val freshExisting = loadSearchCacheEntry(cacheKey)
                    val merged = mergeSearchSection(
                        freshExisting?.results
                            ?: OnlineSearchResults(query = clean),
                        fetched, section
                    ).copy(query = clean)
                    val built = SearchCacheEntry(
                        query = clean,
                        sectionSavedAtMs =
                            (freshExisting?.sectionSavedAtMs ?: emptyMap()) +
                                (section to System.currentTimeMillis()),
                        results = merged,
                        cursors =
                            (freshExisting?.cursors ?: emptyMap()) +
                                (section to (fetchedCursor
                                    ?: SearchCursor(
                                        source = "none",
                                        query = clean,
                                        exhausted = true
                                    ))),
                        buffers =
                            (freshExisting?.buffers ?: emptyMap()) +
                                (section to fetchedBuffer)
                    )
                    saveSearchCacheEntry(cacheKey, built)
                    built
                }
                publishSearchEntry(entry, generation)
            }
            FeedDiagnostic.record(
                FeedDiagnostic.Event(
                    surface = "online",
                    section = section.name.lowercase(),
                    cache = if (background) {
                        "stale+red"
                    } else {
                        "sin caché"
                    },
                    source = fetchedSource,
                    requests = stats.requests,
                    fallback = maxOf(
                        stats.fallback, fetchedFallback
                    ),
                    permitWaitMs = stats.permitWaitMs,
                    speculativeCancelled =
                        FeedDiagnostic.consumeSpeculativeCancelled(),
                    items = sectionCount(fetched, section),
                    bufferItems =
                        sectionCount(fetchedBuffer, section),
                    firstPaintMs =
                        android.os.SystemClock.elapsedRealtime() -
                            startedElapsedMs
                )
            )
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            android.util.Log.e(
                "YouTubeManager", "Error en búsqueda online: ${e.message}"
            )
            if (section == OnlineSearchSection.SONGS &&
                generation == onlineSearchGeneration &&
                loadSearchCacheEntry(cacheKey)
                    ?.sectionSavedAtMs
                    ?.containsKey(OnlineSearchSection.SONGS) != true
            ) {
                _onlineResults.value = OnlineSearchResults(query = clean)
                _onlineLoadedSections.value = emptySet()
                _onlineError.value = "online_search_failed"
            }
        } finally {
            synchronized(searchCacheLock) {
                onlineSectionInFlight.remove(flightKey)
            }
            _onlineLoadingSections.value =
                _onlineLoadingSections.value - section
            if (section == OnlineSearchSection.SONGS &&
                generation == onlineSearchGeneration
            ) {
                _onlineSearching.value = false
            }
        }
    }

    /**
     * «Cargar más» de una sección online: solo al tocar.
     * Añade la siguiente página sin duplicados, guarda
     * resultados + cursor en la caché de disco y conserva
     * lo ya visto si la página falla. Si la fuente no
     * aporta nada nuevo, se marca el fin y no se entra en
     * un bucle de peticiones.
     */
    private data class FeedPageBundle(
        val results: OnlineSearchResults,
        val cursor: SearchCursor?,
        val source: String,
        val fallbackCount: Int
    )

    fun loadMoreOnlineSection(
        query: String,
        section: OnlineSearchSection
    ) {
        val clean = query.trim()
        if (clean.isBlank()) return
        val cacheKey = normalizeSearchQuery(clean)
        if (currentOnlineCacheKey != cacheKey) return
        val generation = onlineSearchGeneration
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        val feedGeneration = noteInteractiveIntent()
        scope.launch {
            val entry = loadSearchCacheEntry(cacheKey)
                ?: return@launch
            val cursor = entry.cursors[section]
            if (!entry.hasMore(section)) return@launch
            val flightKey = "$cacheKey|${section.name}"
            synchronized(searchCacheLock) {
                if (!onlineSectionInFlight.add(flightKey)) {
                    return@launch
                }
            }
            _onlinePageStates.value =
                _onlinePageStates.value + (section to OnlinePageState(
                    hasMore = true,
                    loading = true
                ))
            try {
                val buffered = entry.buffers[section]
                if (buffered != null &&
                    sectionHasContent(buffered, section)
                ) {
                    // Drenar buffer ya descargado antes de
                    // pedir otra continuación: cero red.
                    val built = synchronized(searchCacheLock) {
                        val fresh = loadSearchCacheEntry(cacheKey)
                            ?: entry
                        val freshBuffer = fresh.buffers[section]
                            ?: buffered
                        val split = splitSectionResults(
                            freshBuffer, section
                        )
                        val merged = appendSearchPage(
                            fresh.results, split.first, section
                        ).copy(query = clean)
                        val addedFromBuffer =
                            sectionCount(merged, section) >
                                sectionCount(fresh.results, section)
                        val updated = fresh.copy(
                            query = clean,
                            sectionSavedAtMs = if (addedFromBuffer) {
                                fresh.sectionSavedAtMs +
                                    (section to
                                        System.currentTimeMillis())
                            } else {
                                fresh.sectionSavedAtMs
                            },
                            results = merged,
                            buffers = fresh.buffers +
                                (section to split.second)
                        )
                        saveSearchCacheEntry(cacheKey, updated)
                        updated
                    }
                    publishSearchEntry(built, generation)
                    if (generation == onlineSearchGeneration &&
                        currentOnlineCacheKey == cacheKey
                    ) {
                        _onlinePageStates.value =
                            _onlinePageStates.value +
                                (section to pageStateFor(
                                    built.cursors[section],
                                    built.bufferCount(section) > 0
                                ))
                    }
                    FeedDiagnostic.record(
                        FeedDiagnostic.Event(
                            surface = "online",
                            section = section.name.lowercase() +
                                "/cargar-mas",
                            cache = "buffer",
                            source = cursor?.source ?: "none",
                            requests = 0,
                            fallback = 0,
                            permitWaitMs = 0L,
                            speculativeCancelled = 0,
                            items = sectionCount(
                                built.results, section
                            ),
                            bufferItems =
                                built.bufferCount(section),
                            firstPaintMs =
                                android.os.SystemClock
                                    .elapsedRealtime() -
                                    startedElapsedMs
                        )
                    )
                    return@launch
                }
                if (cursor == null || !cursor.hasMore) {
                    return@launch
                }
                val service: StreamingService =
                    NewPipe.getService("YouTube")
                val (bundle, stats) = withFeedOperation(
                    priority = NewPipeRequestPriority.INTERACTIVE,
                    label = "online/" +
                        section.name.lowercase() + "/mas",
                    generation = feedGeneration,
                    deadlineMs = 18_000L
                ) {
                    if (cursor.source == "bootstrap") {
                        val first = fetchFirstOnlinePage(
                            service, clean, section
                        )
                        FeedPageBundle(
                            first.results, first.cursor,
                            first.source, first.fallbackCount
                        )
                    } else {
                        val next = fetchNextOnlinePage(
                            service, clean, section, cursor
                        )
                        FeedPageBundle(
                            next.results, next.cursor,
                            next.source, next.fallbackCount
                        )
                    }
                }
                val pageResults = bundle.results
                val nextCursor = bundle.cursor
                val pageSource = bundle.source
                val pageFallback = bundle.fallbackCount
                val built = synchronized(searchCacheLock) {
                    val fresh = loadSearchCacheEntry(cacheKey)
                        ?: entry
                    val split = splitSectionResults(
                        pageResults, section
                    )
                    val merged = appendSearchPage(
                        fresh.results, split.first, section
                    ).copy(query = clean)
                    val beforeCount = sectionCount(
                        fresh.results, section
                    )
                    val afterCount = sectionCount(merged, section)
                    val remainingBuffer = split.second
                    val finalCursor = if (
                        afterCount <= beforeCount &&
                        !sectionHasContent(
                            remainingBuffer, section
                        )
                    ) {
                        nextCursor?.copy(exhausted = true)
                            ?: cursor.copy(exhausted = true)
                    } else {
                        nextCursor
                    }
                    val updated = fresh.copy(
                        query = clean,
                        sectionSavedAtMs = if (
                            afterCount > beforeCount ||
                            sectionHasContent(
                                remainingBuffer, section
                            )
                        ) {
                            fresh.sectionSavedAtMs +
                                (section to
                                    System.currentTimeMillis())
                        } else {
                            fresh.sectionSavedAtMs
                        },
                        results = merged,
                        cursors = fresh.cursors +
                            (section to (finalCursor
                                ?: SearchCursor(
                                    source = "none",
                                    query = clean,
                                    exhausted = true
                                ))),
                        buffers = fresh.buffers +
                            (section to remainingBuffer)
                    )
                    saveSearchCacheEntry(cacheKey, updated)
                    updated
                }
                publishSearchEntry(built, generation)
                if (generation == onlineSearchGeneration &&
                    currentOnlineCacheKey == cacheKey
                ) {
                    _onlinePageStates.value =
                        _onlinePageStates.value + (section to
                            pageStateFor(
                                built.cursors[section],
                                built.bufferCount(section) > 0
                            ))
                }
                FeedDiagnostic.record(
                    FeedDiagnostic.Event(
                        surface = "online",
                        section = section.name.lowercase() +
                            "/cargar-mas",
                        cache = "red",
                        source = pageSource,
                        requests = stats.requests,
                        fallback = maxOf(
                            stats.fallback, pageFallback
                        ),
                        permitWaitMs = stats.permitWaitMs,
                        speculativeCancelled =
                            FeedDiagnostic.consumeSpeculativeCancelled(),
                        items = sectionCount(
                            built.results, section
                        ),
                        bufferItems = built.bufferCount(section),
                        firstPaintMs =
                            android.os.SystemClock
                                .elapsedRealtime() -
                                startedElapsedMs
                    )
                )
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) {
                    throw e
                }
                android.util.Log.e(
                    "YouTubeManager",
                    "Error cargando más ${section.name}: ${e.message}"
                )
                if (generation == onlineSearchGeneration &&
                    currentOnlineCacheKey == cacheKey
                ) {
                    _onlinePageStates.value =
                        _onlinePageStates.value + (section to
                            OnlinePageState(
                                hasMore = true,
                                error = true
                            ))
                }
            } finally {
                synchronized(searchCacheLock) {
                    onlineSectionInFlight.remove(flightKey)
                }
            }
        }
    }

    private fun sectionCount(
        results: OnlineSearchResults,
        section: OnlineSearchSection
    ): Int = when (section) {
        OnlineSearchSection.SONGS -> results.songs.size
        OnlineSearchSection.ALBUMS -> results.albums.size
        OnlineSearchSection.PLAYLISTS -> results.playlists.size
        OnlineSearchSection.ARTISTS -> results.artists.size
    }

    private fun appendSearchPage(
        base: OnlineSearchResults,
        page: OnlineSearchResults,
        section: OnlineSearchSection
    ): OnlineSearchResults = when (section) {
        OnlineSearchSection.SONGS -> base.copy(
            songs = (base.songs + page.songs)
                .distinctBy { it.videoId }
        )
        OnlineSearchSection.ALBUMS -> base.copy(
            // Estudio primero también al crecer la lista:
            // orden estable por tipo, sin esconder singles.
            albums = rankAlbumsByReleaseType(
                (base.albums + page.albums)
                    .distinctBy { it.url }
            )
        )
        OnlineSearchSection.PLAYLISTS -> base.copy(
            playlists = (base.playlists + page.playlists)
                .distinctBy { it.url }
        )
        OnlineSearchSection.ARTISTS -> base.copy(
            artists = (base.artists + page.artists)
                .distinctBy { it.url }
        )
    }

    private fun fetchFirstOnlinePage(
        service: StreamingService,
        clean: String,
        section: OnlineSearchSection
    ): FeedPageBundle = when (section) {
        OnlineSearchSection.SONGS -> {
            val page = searchSongsHybridPage(service, clean)
            FeedPageBundle(
                OnlineSearchResults(
                    query = clean,
                    songs = page.items + page.buffer
                ),
                page.cursor, page.source, page.fallbackCount
            )
        }
        OnlineSearchSection.ALBUMS -> {
            val page = searchAlbumsHybridPage(service, clean)
            FeedPageBundle(
                OnlineSearchResults(
                    query = clean,
                    albums = page.items + page.buffer
                ),
                page.cursor, page.source, page.fallbackCount
            )
        }
        OnlineSearchSection.PLAYLISTS -> {
            val page = searchCollectionsPage(
                service, clean, "music_playlists",
                OnlineCollectionKind.PLAYLIST, null
            )
            FeedPageBundle(
                OnlineSearchResults(
                    query = clean,
                    playlists = page.items + page.buffer
                ),
                page.cursor, page.source, page.fallbackCount
            )
        }
        OnlineSearchSection.ARTISTS -> {
            val page = searchArtistsHybridPage(service, clean)
            FeedPageBundle(
                OnlineSearchResults(
                    query = clean,
                    artists = page.items + page.buffer
                ),
                page.cursor, page.source, page.fallbackCount
            )
        }
    }

    private fun fetchNextOnlinePage(
        service: StreamingService,
        clean: String,
        section: OnlineSearchSection,
        cursor: SearchCursor
    ): FeedPageBundle = when (section) {
        OnlineSearchSection.SONGS -> {
            val page = fetchNextSongsPage(service, clean, cursor)
            FeedPageBundle(
                OnlineSearchResults(
                    query = clean,
                    songs = page.items + page.buffer
                ),
                page.cursor, page.source, page.fallbackCount
            )
        }
        OnlineSearchSection.ALBUMS -> {
            val page = fetchNextAlbumsPage(service, clean, cursor)
            FeedPageBundle(
                OnlineSearchResults(
                    query = clean,
                    albums = page.items + page.buffer
                ),
                page.cursor, page.source, page.fallbackCount
            )
        }
        OnlineSearchSection.PLAYLISTS -> {
            val page = fetchNextCollectionsPage(
                service, clean, cursor,
                OnlineCollectionKind.PLAYLIST
            )
            FeedPageBundle(
                OnlineSearchResults(
                    query = clean,
                    playlists = page.items + page.buffer
                ),
                page.cursor, page.source, page.fallbackCount
            )
        }
        OnlineSearchSection.ARTISTS -> {
            val page = fetchNextArtistsPage(service, clean, cursor)
            FeedPageBundle(
                OnlineSearchResults(
                    query = clean,
                    artists = page.items + page.buffer
                ),
                page.cursor, page.source, page.fallbackCount
            )
        }
    }

    // --- Caché en disco de búsquedas con texto (24 h) ---

    private fun searchCacheFile(): File =
        File(context.filesDir, "online_search_cache_v2.json")

    private fun loadSearchCacheEntry(cacheKey: String): SearchCacheEntry? {
        synchronized(onlineSearchCache) {
            onlineSearchCache[cacheKey]?.let { return it }
        }
        return synchronized(searchCacheLock) {
            try {
                val file = searchCacheFile()
                if (!file.exists()) return@synchronized null
                val obj = JSONObject(file.readText())
                    .optJSONObject(cacheKey) ?: return@synchronized null
                val entry = decodeSearchCacheEntry(obj)
                if (entry != null) {
                    synchronized(onlineSearchCache) {
                        onlineSearchCache[cacheKey] = entry
                    }
                }
                entry
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun saveSearchCacheEntry(cacheKey: String, entry: SearchCacheEntry) {
        synchronized(onlineSearchCache) {
            onlineSearchCache[cacheKey] = entry
        }
        synchronized(searchCacheLock) {
            try {
                val file = searchCacheFile()
                val root = if (file.exists()) {
                    runCatching { JSONObject(file.readText()) }
                        .getOrDefault(JSONObject())
                } else {
                    JSONObject()
                }
                root.put(cacheKey, encodeSearchCacheEntry(entry))
                // Tope de consultas guardadas: fuera las más viejas.
                val keys = mutableListOf<String>()
                val iterator = root.keys()
                while (iterator.hasNext()) keys += iterator.next()
                keys.sortedByDescending {
                    root.optJSONObject(it)?.optLong("savedAtMs", 0L) ?: 0L
                }.drop(24).forEach { root.remove(it) }
                file.writeText(root.toString())
            } catch (e: Exception) {
                // La caché es oportunista: si no se puede
                // guardar, la búsqueda igual salió.
            }
        }
    }

    private fun encodeSearchCacheEntry(entry: SearchCacheEntry): JSONObject =
        JSONObject().apply {
            put("query", entry.query)
            put(
                "savedAtMs",
                entry.sectionSavedAtMs.values.maxOrNull() ?: 0L
            )
            put("sections", JSONObject().apply {
                entry.sectionSavedAtMs.forEach { (section, savedAt) ->
                    put(section.name.lowercase(), JSONObject().apply {
                        put("savedAtMs", savedAt)
                        put(
                            "items",
                            when (section) {
                                OnlineSearchSection.SONGS ->
                                    encodeSongs(entry.results.songs)
                                OnlineSearchSection.ALBUMS ->
                                    encodeCollections(entry.results.albums)
                                OnlineSearchSection.PLAYLISTS ->
                                    encodeCollections(entry.results.playlists)
                                OnlineSearchSection.ARTISTS ->
                                    encodeCollections(entry.results.artists)
                            }
                        )
                        entry.cursors[section]?.let { cursor ->
                            put("cursor", encodeSearchCursor(cursor))
                        }
                        entry.buffers[section]?.let { buffer ->
                            val bufferItems = when (section) {
                                OnlineSearchSection.SONGS ->
                                    encodeSongs(buffer.songs)
                                OnlineSearchSection.ALBUMS ->
                                    encodeCollections(buffer.albums)
                                OnlineSearchSection.PLAYLISTS ->
                                    encodeCollections(
                                        buffer.playlists
                                    )
                                OnlineSearchSection.ARTISTS ->
                                    encodeCollections(buffer.artists)
                            }
                            if (bufferItems.length() > 0) {
                                put("bufferItems", bufferItems)
                            }
                        }
                    })
                }
            })
        }

    private fun encodeSearchCursor(cursor: SearchCursor): JSONObject =
        JSONObject().apply {
            put("source", cursor.source)
            cursor.token?.let { put("token", it) }
            put("query", cursor.query)
            cursor.filter?.let { put("filter", it) }
            if (cursor.generalAlbums) put("generalAlbums", true)
            if (cursor.exhausted) put("exhausted", true)
            put("pageNumber", cursor.pageNumber)
            cursor.newPipePage?.let { page ->
                put("newPipePage", JSONObject().apply {
                    page.url?.let { put("url", it) }
                    page.id?.let { put("id", it) }
                    page.ids?.let { ids ->
                        put("ids", JSONArray(ids))
                    }
                    page.cookies?.let { cookies ->
                        put("cookies", JSONObject(cookies))
                    }
                    page.body?.let { body ->
                        put(
                            "body",
                            android.util.Base64.encodeToString(
                                body, android.util.Base64.NO_WRAP
                            )
                        )
                    }
                })
            }
        }

    private fun decodeSearchCursor(obj: JSONObject?): SearchCursor? {
        if (obj == null) return null
        val source = obj.optString("source")
        if (source.isBlank()) return null
        val pageObj = obj.optJSONObject("newPipePage")
        val page = pageObj?.let {
            val idsArray = it.optJSONArray("ids")
            val ids = idsArray?.let { array ->
                buildList {
                    for (i in 0 until array.length()) {
                        array.optString(i)
                            .takeIf { value -> value.isNotBlank() }
                            ?.let { value -> add(value) }
                    }
                }
            }
            val cookiesObj = it.optJSONObject("cookies")
            val cookies = cookiesObj?.let { cookiesJson ->
                buildMap {
                    val keys = cookiesJson.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, cookiesJson.optString(key))
                    }
                }
            }
            val body = it.optString("body")
                .takeIf { value -> value.isNotBlank() }
                ?.let { value ->
                    runCatching {
                        android.util.Base64.decode(
                            value, android.util.Base64.NO_WRAP
                        )
                    }.getOrNull()
                }
            Page(
                it.optString("url").takeIf { value ->
                    value.isNotBlank()
                },
                it.optString("id").takeIf { value ->
                    value.isNotBlank()
                },
                ids,
                cookies,
                body
            )
        }
        return SearchCursor(
            source = source,
            token = obj.optString("token")
                .takeIf { it.isNotBlank() },
            newPipePage = page,
            query = obj.optString("query"),
            filter = obj.optString("filter")
                .takeIf { it.isNotBlank() },
            generalAlbums = obj.optBoolean("generalAlbums"),
            exhausted = obj.optBoolean("exhausted"),
            pageNumber = obj.optInt("pageNumber", 1)
        )
    }

    private fun decodeSearchCacheEntry(obj: JSONObject): SearchCacheEntry? {
        val query = obj.optString("query")
        if (query.isBlank()) return null
        val sectionsObj = obj.optJSONObject("sections") ?: return null
        val savedAt = mutableMapOf<OnlineSearchSection, Long>()
        val cursors = mutableMapOf<OnlineSearchSection, SearchCursor>()
        val bufferArrays =
            mutableMapOf<OnlineSearchSection, JSONArray>()
        fun sectionItems(section: OnlineSearchSection): JSONArray? {
            val sectionObj =
                sectionsObj.optJSONObject(section.name.lowercase())
                    ?: return null
            savedAt[section] = sectionObj.optLong("savedAtMs", 0L)
            decodeSearchCursor(sectionObj.optJSONObject("cursor"))
                ?.let { cursors[section] = it }
            sectionObj.optJSONArray("bufferItems")?.let {
                bufferArrays[section] = it
            }
            return sectionObj.optJSONArray("items")
        }
        val results = OnlineSearchResults(
            query = query,
            songs = decodeSongs(sectionItems(OnlineSearchSection.SONGS)),
            albums = decodeCollections(sectionItems(OnlineSearchSection.ALBUMS)),
            playlists = decodeCollections(
                sectionItems(OnlineSearchSection.PLAYLISTS)
            ),
            artists = decodeCollections(sectionItems(OnlineSearchSection.ARTISTS))
        )
        if (savedAt.isEmpty()) return null
        // Cachés anteriores a «Cargar más» no traen cursor:
        // con resultados se ofrece bootstrap (primera página
        // solo para obtener cursor); sin resultados, fin.
        savedAt.keys.forEach { section ->
            if (section !in cursors) {
                cursors[section] = if (
                    sectionHasContent(results, section)
                ) {
                    SearchCursor(
                        source = "bootstrap",
                        query = query
                    )
                } else {
                    SearchCursor(
                        source = "none",
                        query = query,
                        exhausted = true
                    )
                }
            }
        }
        val buffers = bufferArrays.mapValues { (section, arr) ->
            when (section) {
                OnlineSearchSection.SONGS -> OnlineSearchResults(
                    query = query, songs = decodeSongs(arr)
                )
                OnlineSearchSection.ALBUMS -> OnlineSearchResults(
                    query = query, albums = decodeCollections(arr)
                )
                OnlineSearchSection.PLAYLISTS ->
                    OnlineSearchResults(
                        query = query,
                        playlists = decodeCollections(arr)
                    )
                OnlineSearchSection.ARTISTS ->
                    OnlineSearchResults(
                        query = query,
                        artists = decodeCollections(arr)
                    )
            }
        }
        return SearchCacheEntry(
            query, savedAt, results, cursors, buffers
        )
    }

    private fun encodeSongs(songs: List<YTResult>): JSONArray =
        JSONArray().apply {
            songs.forEach { song ->
                put(JSONObject().apply {
                    put("videoId", song.videoId)
                    put("title", song.title)
                    put("artist", song.artist)
                    put("durationSec", song.durationSec)
                    song.album?.let { put("album", it) }
                    song.channelName?.let { put("channelName", it) }
                    song.rawTitle?.let { put("rawTitle", it) }
                    if (song.isCatalogSong) put("isCatalogSong", true)
                    song.thumbnailUrl?.let { put("thumbnailUrl", it) }
                    song.thumbnailLargeUrl?.let {
                        put("thumbnailLargeUrl", it)
                    }
                })
            }
        }

    /** Caps reales de defaults en todas las capas
     *  (publicación, merge y caché disco): una caché
     *  parcial vieja no debe resucitar listas sin tope
     *  que la UI registra y compone enteras. El buffer
     *  de «Cargar más» vive aparte y no se toca. */
    private fun cappedSuggestions(
        results: OnlineSearchResults
    ): OnlineSearchResults = results.copy(
        songs = results.songs
            .distinctBy { it.videoId }.take(40),
        albums = results.albums
            .distinctBy { it.url }.take(30),
        playlists = results.playlists
            .distinctBy { it.url }.take(30),
        artists = results.artists
            .distinctBy { it.url }.take(30)
    )

    private fun suggestionItemCount(
        results: OnlineSearchResults,
        sections: Set<OnlineSearchSection>
    ): Int = sections.sumOf { section ->
        when (section) {
            OnlineSearchSection.SONGS -> results.songs.size
            OnlineSearchSection.ALBUMS -> results.albums.size
            OnlineSearchSection.PLAYLISTS ->
                results.playlists.size
            OnlineSearchSection.ARTISTS -> results.artists.size
        }
    }

    /** Solo caché en disco, cero red: preview de
     *  Inicio para «Porque escuchas» y stale-first al
     *  abrir «Tu mood»/«Porque». La tarjeta mood de
     *  Inicio no pide ni portada ni canciones. */
    suspend fun peekSuggestionsCache(
        seeds: List<String>,
        cacheKeySuffix: String = ""
    ): OnlineSearchResults = withContext(Dispatchers.IO) {
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        val cleanSeeds = seeds.map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(3)
        val cached = if (cleanSeeds.isEmpty()) {
            null
        } else {
            loadSuggestionsCacheEntry(
                suggestionsSeedKey(cleanSeeds) + cacheKeySuffix
            )
        }
        val results = cappedSuggestions(
            cached?.results ?: OnlineSearchResults()
        )
        FeedDiagnostic.record(
            FeedDiagnostic.Event(
                surface = "inicio-preview-portada",
                section = "songs",
                cache = if (cached == null) {
                    "sin caché"
                } else {
                    "disco"
                },
                source = "cache-sin-red",
                requests = 0,
                fallback = 0,
                permitWaitMs = 0L,
                speculativeCancelled = 0,
                items = results.songs.size,
                bufferItems = 0,
                firstPaintMs =
                    android.os.SystemClock.elapsedRealtime() -
                        startedElapsedMs,
                networkBytes = 0L
            )
        )
        results
    }

    /**
     * Sugerencias online sin texto de búsqueda: busca por los
     * artistas semilla de la escucha del usuario (favoritos,
     * recientes, Top) y mezcla los resultados sin duplicados.
     * No toca los resultados de la búsqueda con texto.
     */
    suspend fun searchSuggestions(
        seeds: List<String>,
        sections: Set<OnlineSearchSection> =
            OnlineSearchSection.values().toSet(),
        priority: NewPipeRequestPriority =
            NewPipeRequestPriority.BACKGROUND,
        generation: Long = 0L,
        origin: String = "acceso",
        cacheKeySuffix: String = "",
        forceRefresh: Boolean = false,
        onPartial: (suspend (
            OnlineSearchResults,
            Set<OnlineSearchSection>
        ) -> Unit)? = null
    ): OnlineSearchResults = withContext(Dispatchers.IO) {
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        val cleanSeeds = seeds.map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(3)
        if (cleanSeeds.isEmpty()) {
            return@withContext OnlineSearchResults()
        }
        val feedGeneration = if (
            priority == NewPipeRequestPriority.INTERACTIVE
        ) {
            if (generation > 0L) {
                generation
            } else {
                noteInteractiveIntent()
            }
        } else {
            0L
        }
        val requested = OnlineSearchSection.values()
            .filter { it in sections }
            .toSet()
            .ifEmpty { setOf(OnlineSearchSection.SONGS) }
        val seedKey = suggestionsSeedKey(cleanSeeds) +
            cacheKeySuffix
        val cached = loadSuggestionsCacheEntry(seedKey)
        val nowMs = System.currentTimeMillis()
        val completedCached = cached?.sectionSavedAtMs
            ?.keys?.intersect(requested) ?: emptySet()
        val staleSections = if (forceRefresh) {
            requested
        } else requested.filter { section ->
            val savedAt = cached?.sectionSavedAtMs?.get(section)
            savedAt == null ||
                nowMs - savedAt >= suggestionsCacheTtlMs
        }.toSet()
        var cachedPaintMs: Long? = null
        if (cached != null && cached.results.hasContent()) {
            onPartial?.invoke(
                cappedSuggestions(cached.results),
                completedCached
            )
            cachedPaintMs =
                android.os.SystemClock.elapsedRealtime() -
                    startedElapsedMs
        }
        // Fondo con ahorro en datos móviles: solo caché.
        // Lo visible/interactivo sí puede pedir su sección.
        if (priority == NewPipeRequestPriority.BACKGROUND &&
            com.aural.player.data.DataSaverGate.active(context)
        ) {
            return@withContext cached?.results
                ?: OnlineSearchResults()
        }
        if (staleSections.isEmpty()) {
            return@withContext cached?.results
                ?: OnlineSearchResults()
        }
        val missingSections = if (forceRefresh) {
            requested
        } else {
            requested - completedCached
        }
        if (missingSections.isEmpty() &&
            cached != null && cached.results.hasContent()
        ) {
            // Stale-first: pinta ya y refresca detrás solo
            // las secciones pedidas/vencidas.
            refreshSuggestionsInBackground(
                seedKey, cleanSeeds, staleSections
            )
            FeedDiagnostic.record(
                FeedDiagnostic.Event(
                    surface = origin,
                    section = requested.joinToString("+") {
                        it.name.lowercase()
                    },
                    cache = "disco stale",
                    source = "cache",
                    requests = 0,
                    fallback = 0,
                    permitWaitMs = 0L,
                    speculativeCancelled = 0,
                    items = suggestionItemCount(
                        cappedSuggestions(cached.results),
                        requested
                    ),
                    bufferItems = 0,
                    firstPaintMs = cachedPaintMs ?: 0L,
                    finalPaintMs =
                        android.os.SystemClock.elapsedRealtime() -
                            startedElapsedMs
                )
            )
            return@withContext cappedSuggestions(cached.results)
        }
        val (builtRaw, suggestionStats) = buildSuggestions(
            cleanSeeds = cleanSeeds,
            sections = missingSections.ifEmpty { requested },
            priority = priority,
            generation = feedGeneration,
            initial = cappedSuggestions(
                cached?.results ?: OnlineSearchResults()
            ),
            initialCompleted = completedCached,
            onPartial = onPartial
        )
        val built = cappedSuggestions(builtRaw)
        if (built.hasContent()) {
            saveSuggestionsCacheEntry(
                seedKey, built,
                missingSections.ifEmpty { requested }
            )
        }
        FeedDiagnostic.record(
            FeedDiagnostic.Event(
                surface = origin,
                section = requested.joinToString("+") {
                    it.name.lowercase()
                },
                cache = if (cached == null) {
                    "sin caché"
                } else {
                    "parcial"
                },
                source = priority.name.lowercase() +
                    "-" + origin,
                requests = suggestionStats.requests,
                fallback = suggestionStats.fallback,
                permitWaitMs = suggestionStats.permitWaitMs,
                speculativeCancelled =
                    FeedDiagnostic.consumeSpeculativeCancelled(),
                items = suggestionItemCount(built, requested),
                bufferItems = 0,
                // Primer pintado = primer parcial visible
                // (caché o primera semilla), no el final.
                firstPaintMs = cachedPaintMs
                    ?: suggestionStats.firstPartialMs
                    ?: (android.os.SystemClock
                        .elapsedRealtime() - startedElapsedMs),
                finalPaintMs =
                    android.os.SystemClock.elapsedRealtime() -
                        startedElapsedMs,
                networkBytes = suggestionStats.networkBytes
            )
        )
        built
    }

    /** Construye solo las secciones pedidas, Canciones
     *  primero y publicando por semilla/sección en cuanto
     *  llega algo. Corte por semilla antes de mezclar:
     *  20/12/12/8. Timeout por sección: el esqueleto no
     *  espera a la semilla más lenta para siempre. */
    private suspend fun buildSuggestions(
        cleanSeeds: List<String>,
        sections: Set<OnlineSearchSection>,
        priority: NewPipeRequestPriority,
        generation: Long = 0L,
        initial: OnlineSearchResults = OnlineSearchResults(),
        initialCompleted: Set<OnlineSearchSection> = emptySet(),
        onPartial: (suspend (
            OnlineSearchResults,
            Set<OnlineSearchSection>
        ) -> Unit)? = null
    ): Pair<OnlineSearchResults, FeedOpStats> {
        val service: StreamingService =
            NewPipe.getService("YouTube")
        val orderedSections = listOf(
            OnlineSearchSection.SONGS,
            OnlineSearchSection.ALBUMS,
            OnlineSearchSection.PLAYLISTS,
            OnlineSearchSection.ARTISTS
        ).filter { it in sections }
        val buildStartedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        val firstPartialMs =
            java.util.concurrent.atomic.AtomicLong(-1L)
        val partials = mutableMapOf<String, OnlineSearchResults>()
        val completed = initialCompleted.toMutableSet()
        val publishMutex = Mutex()
        var merged = cappedSuggestions(initial)
        val totalRequests =
            java.util.concurrent.atomic.AtomicInteger(0)
        val totalFallback =
            java.util.concurrent.atomic.AtomicInteger(0)
        val totalPermitWaitMs =
            java.util.concurrent.atomic.AtomicLong(0L)
        val totalNetworkBytes =
            java.util.concurrent.atomic.AtomicLong(0L)
        suspend fun publish() {
            // Publicación serializada: dos semillas que
            // llegan a la vez no se pisan ni invierten el
            // orden de los parciales. Mutex y no monitor:
            // el callback registra canciones (suspend) y
            // no puede suspender dentro de synchronized.
            publishMutex.withLock {
                val seedResults = synchronized(partials) {
                    partials.values.toList()
                }
                merged = OnlineSearchResults(
                    query = "",
                    songs = if (
                        OnlineSearchSection.SONGS in sections
                    ) {
                        // Intercalado por semilla: la
                        // primera en responder no llena la
                        // lista ni domina un solo artista.
                        run {
                            val bySeed = seedResults.map {
                                it.songs
                            }
                            val mixed = mutableListOf<YTResult>()
                            var round = 0
                            while (mixed.size < 60) {
                                var added = false
                                bySeed.forEach { seedSongs ->
                                    seedSongs.getOrNull(round)
                                        ?.let {
                                            mixed += it
                                            added = true
                                        }
                                }
                                if (!added) break
                                round++
                            }
                            mixed.distinctBy { it.videoId }
                                .take(40)
                        }
                            .ifEmpty { initial.songs }
                    } else {
                        merged.songs
                    },
                    albums = if (
                        OnlineSearchSection.ALBUMS in sections
                    ) {
                        seedResults.flatMap { it.albums }
                            .distinctBy { it.url }.take(30)
                            .ifEmpty { initial.albums }
                    } else {
                        merged.albums
                    },
                    playlists = if (
                        OnlineSearchSection.PLAYLISTS in sections
                    ) {
                        seedResults.flatMap { it.playlists }
                            .distinctBy { it.url }.take(30)
                            .ifEmpty { initial.playlists }
                    } else {
                        merged.playlists
                    },
                    artists = if (
                        OnlineSearchSection.ARTISTS in sections
                    ) {
                        seedResults.flatMap { it.artists }
                            .distinctBy { it.url }.take(30)
                            .ifEmpty { initial.artists }
                    } else {
                        merged.artists
                    }
                )
                merged = cappedSuggestions(merged)
                if (firstPartialMs.get() < 0L &&
                    suggestionItemCount(merged, sections) > 0 &&
                    seedResults.isNotEmpty()
                ) {
                    firstPartialMs.compareAndSet(
                        -1L,
                        android.os.SystemClock
                            .elapsedRealtime() -
                            buildStartedElapsedMs
                    )
                }
                onPartial?.invoke(merged, completed.toSet())
            }
        }
        for (section in orderedSections) {
            val stageActive =
                java.util.concurrent.atomic.AtomicBoolean(true)
            val timeoutMs = when {
                priority == NewPipeRequestPriority.INTERACTIVE &&
                    section == OnlineSearchSection.SONGS ->
                    15_000L
                priority == NewPipeRequestPriority.INTERACTIVE ->
                    12_000L
                else -> 20_000L
            }
            val operationIds = cleanSeeds.map {
                NewPipeHttpGate.nextOperationId()
            }
            val jobs = cleanSeeds.mapIndexed { index, seed ->
                scope.async {
                    // El refresco de fondo (stale) no compite
                    // con lo que el usuario está mirando:
                    // espera acotada a que el carril
                    // interactivo se vacíe.
                    if (priority ==
                        NewPipeRequestPriority.BACKGROUND
                    ) {
                        val waitDeadline =
                            android.os.SystemClock
                                .elapsedRealtime() + 12_000L
                        while (NewPipeHttpGate
                                .interactiveInFlightCount() > 0 &&
                            android.os.SystemClock
                                .elapsedRealtime() < waitDeadline
                        ) {
                            kotlinx.coroutines.delay(150L)
                        }
                    }
                    var pageFallback = 0
                    val result = try {
                        val (built, stats) = withFeedOperation(
                            priority = priority,
                            label = "defaults/" +
                                section.name.lowercase(),
                            generation = generation,
                            deadlineMs = timeoutMs,
                            operationId = operationIds[index]
                        ) {
                            when (section) {
                                OnlineSearchSection.SONGS -> {
                                    val page =
                                        searchSongsHybridPage(
                                            service, seed
                                        )
                                    pageFallback =
                                        page.fallbackCount
                                    OnlineSearchResults(
                                        songs = page.items.take(20)
                                    )
                                }
                                OnlineSearchSection.ALBUMS -> {
                                    val page =
                                        searchAlbumsHybridPage(
                                            service, seed,
                                            allowWebAlbums = false
                                        )
                                    pageFallback =
                                        page.fallbackCount
                                    OnlineSearchResults(
                                        albums = page.items.take(12)
                                    )
                                }
                                OnlineSearchSection.PLAYLISTS -> {
                                    val page =
                                        searchCollectionsPage(
                                            service, seed,
                                            "music_playlists",
                                            OnlineCollectionKind
                                                .PLAYLIST,
                                            null
                                        )
                                    pageFallback =
                                        page.fallbackCount
                                    OnlineSearchResults(
                                        playlists =
                                            page.items.take(12)
                                    )
                                }
                                OnlineSearchSection.ARTISTS -> {
                                    val page =
                                        searchArtistsHybridPage(
                                            service, seed
                                        )
                                    pageFallback =
                                        page.fallbackCount
                                    OnlineSearchResults(
                                        artists = page.items.take(8)
                                    )
                                }
                            }
                        }
                        totalRequests.addAndGet(stats.requests)
                        totalFallback.addAndGet(
                            maxOf(stats.fallback, pageFallback)
                        )
                        totalPermitWaitMs.addAndGet(
                            stats.permitWaitMs
                        )
                        totalNetworkBytes.addAndGet(
                            stats.networkBytes
                        )
                        built
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines
                                .CancellationException
                        ) {
                            throw e
                        }
                        OnlineSearchResults()
                    }
                    if (stageActive.get()) {
                        synchronized(partials) {
                            val previous = partials[seed]
                                ?: OnlineSearchResults()
                            partials[seed] = when (section) {
                                OnlineSearchSection.SONGS ->
                                    previous.copy(
                                        songs = result.songs
                                    )
                                OnlineSearchSection.ALBUMS ->
                                    previous.copy(
                                        albums = result.albums
                                    )
                                OnlineSearchSection.PLAYLISTS ->
                                    previous.copy(
                                        playlists =
                                            result.playlists
                                    )
                                OnlineSearchSection.ARTISTS ->
                                    previous.copy(
                                        artists = result.artists
                                    )
                            }
                        }
                        publish()
                    }
                }
            }
            var finished = false
            try {
                withTimeoutOrNull(timeoutMs + 500L) {
                    jobs.awaitAll()
                }
                finished = true
            } finally {
                // Timeout o cancelación: la semilla lenta no
                // sigue gastando red detrás del esqueleto.
                stageActive.set(false)
                jobs.forEach { it.cancel() }
                operationIds.forEach { operationId ->
                    NewPipeHttpGate.cancelOperation(operationId)
                }
            }
            if (finished) {
                publishMutex.withLock {
                    completed += section
                }
                publish()
            }
        }
        val result = publishMutex.withLock { merged }
        return result to FeedOpStats(
            requests = totalRequests.get(),
            fallback = totalFallback.get(),
            permitWaitMs = totalPermitWaitMs.get(),
            firstPartialMs = firstPartialMs.get()
                .takeIf { it >= 0L },
            networkBytes = totalNetworkBytes.get()
        )
    }

    // --- Caché persistente de sugerencias (24 h) ---

    private val suggestionsCacheTtlMs = 24L * 60L * 60L * 1000L
    private val suggestionsCacheLock = Any()
    private val suggestionsRefreshInFlight = mutableSetOf<String>()

    private data class SuggestionsCacheEntry(
        val savedAtMs: Long,
        val results: OnlineSearchResults,
        val sectionSavedAtMs:
            Map<OnlineSearchSection, Long> = emptyMap()
    )

    private fun OnlineSearchResults.hasContent(): Boolean =
        songs.isNotEmpty() || albums.isNotEmpty() ||
            playlists.isNotEmpty() || artists.isNotEmpty()

    /** Clave por conjunto de semillas: el orden no importa. */
    private fun suggestionsSeedKey(cleanSeeds: List<String>): String =
        cleanSeeds.map { it.lowercase() }.sorted().joinToString("|")

    private fun suggestionsCacheFile(): File =
        File(context.filesDir, "suggestions_cache_v2.json")

    private fun loadSuggestionsCacheEntry(
        seedKey: String
    ): SuggestionsCacheEntry? = synchronized(suggestionsCacheLock) {
        try {
            val file = suggestionsCacheFile()
            if (!file.exists()) return@synchronized null
            val entry = JSONObject(file.readText())
                .optJSONObject(seedKey)
                ?: return@synchronized null
            val savedAtMs = entry.optLong("savedAtMs", 0L)
            val sectionsObj = entry.optJSONObject(
                "sectionsSavedAtMs"
            )
            val sectionSavedAt = if (sectionsObj == null) {
                // Caché vieja: se construyó completa.
                OnlineSearchSection.values()
                    .associateWith { savedAtMs }
            } else {
                OnlineSearchSection.values()
                    .mapNotNull { section ->
                        val at = sectionsObj.optLong(
                            section.name.lowercase(), 0L
                        )
                        if (at > 0L) section to at else null
                    }.toMap()
            }
            SuggestionsCacheEntry(
                savedAtMs = savedAtMs,
                results = decodeSuggestionsResults(entry),
                sectionSavedAtMs = sectionSavedAt
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun saveSuggestionsCacheEntry(
        seedKey: String,
        results: OnlineSearchResults,
        completedSections: Set<OnlineSearchSection> =
            OnlineSearchSection.values().toSet()
    ) {
        synchronized(suggestionsCacheLock) {
            try {
                val file = suggestionsCacheFile()
                val root = if (file.exists()) {
                    runCatching { JSONObject(file.readText()) }
                        .getOrDefault(JSONObject())
                } else {
                    JSONObject()
                }
                val existingObj = root.optJSONObject(seedKey)
                val existing = existingObj?.let {
                    SuggestionsCacheEntry(
                        savedAtMs = it.optLong("savedAtMs", 0L),
                        results = decodeSuggestionsResults(it),
                        sectionSavedAtMs =
                            OnlineSearchSection.values()
                                .mapNotNull { section ->
                                    val at = it.optJSONObject(
                                        "sectionsSavedAtMs"
                                    )?.optLong(
                                        section.name.lowercase(),
                                        0L
                                    ) ?: 0L
                                    if (at > 0L) {
                                        section to at
                                    } else {
                                        null
                                    }
                                }.toMap()
                    )
                }
                var merged = existing?.results
                    ?: OnlineSearchResults()
                completedSections.forEach { section ->
                    // Un refresco vacío no pisa sección buena.
                    if (sectionHasContent(results, section) ||
                        !sectionHasContent(merged, section)
                    ) {
                        merged = mergeSearchSection(
                            merged, results, section
                        )
                    }
                }
                val nowMs = System.currentTimeMillis()
                val sectionSavedAt =
                    (existing?.sectionSavedAtMs ?: emptyMap()) +
                        completedSections.associateWith { nowMs }
                root.put(
                    seedKey,
                    encodeSuggestionsResults(
                        cappedSuggestions(merged),
                        sectionSavedAt
                    )
                )
                val keys = mutableListOf<String>()
                val iterator = root.keys()
                while (iterator.hasNext()) keys += iterator.next()
                keys.sortedByDescending {
                    root.optJSONObject(it)
                        ?.optLong("savedAtMs", 0L) ?: 0L
                }.drop(12).forEach { root.remove(it) }
                file.writeText(root.toString())
            } catch (e: Exception) {
                // La caché es oportunista: si no se puede
                // guardar, las sugerencias igual salieron.
            }
        }
    }

    private fun refreshSuggestionsInBackground(
        seedKey: String,
        cleanSeeds: List<String>,
        sections: Set<OnlineSearchSection>
    ) {
        if (com.aural.player.data.DataSaverGate.active(context)) {
            return
        }
        val flightKey = seedKey + "|" + sections
            .map { it.name }.sorted().joinToString(",")
        synchronized(suggestionsCacheLock) {
            if (!suggestionsRefreshInFlight.add(flightKey)) return
        }
        scope.launch {
            try {
                val cached = loadSuggestionsCacheEntry(seedKey)
                val (built, _) = buildSuggestions(
                    cleanSeeds = cleanSeeds,
                    sections = sections,
                    priority =
                        NewPipeRequestPriority.BACKGROUND,
                    initial = cached?.results
                        ?: OnlineSearchResults(),
                    initialCompleted =
                        cached?.sectionSavedAtMs?.keys
                            ?: emptySet()
                )
                if (built.hasContent()) {
                    saveSuggestionsCacheEntry(
                        seedKey, built, sections
                    )
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) {
                    throw e
                }
            } finally {
                synchronized(suggestionsCacheLock) {
                    suggestionsRefreshInFlight.remove(flightKey)
                }
            }
        }
    }

    private fun encodeSuggestionsResults(
        results: OnlineSearchResults,
        sectionSavedAtMs: Map<OnlineSearchSection, Long> =
            emptyMap()
    ): JSONObject = JSONObject().apply {
        put("savedAtMs", System.currentTimeMillis())
        if (sectionSavedAtMs.isNotEmpty()) {
            put("sectionsSavedAtMs", JSONObject().apply {
                sectionSavedAtMs.forEach { (section, at) ->
                    put(section.name.lowercase(), at)
                }
            })
        }
        put("query", results.query)
        put("songs", JSONArray().apply {
            results.songs.forEach { song ->
                put(JSONObject().apply {
                    put("videoId", song.videoId)
                    put("title", song.title)
                    put("artist", song.artist)
                    put("durationSec", song.durationSec)
                    song.album?.let { put("album", it) }
                    song.channelName?.let { put("channelName", it) }
                    song.rawTitle?.let { put("rawTitle", it) }
                    if (song.isCatalogSong) put("isCatalogSong", true)
                    song.thumbnailUrl?.let { put("thumbnailUrl", it) }
                    song.thumbnailLargeUrl?.let {
                        put("thumbnailLargeUrl", it)
                    }
                })
            }
        })
        put("albums", encodeCollections(results.albums))
        put("playlists", encodeCollections(results.playlists))
        put("artists", encodeCollections(results.artists))
    }

    private fun encodeCollections(
        collections: List<OnlineCollectionResult>
    ): JSONArray = JSONArray().apply {
        collections.forEach { collection ->
            put(JSONObject().apply {
                put("kind", collection.kind.name)
                put("url", collection.url)
                put("title", collection.title)
                put("subtitle", collection.subtitle)
                collection.thumbnailUrl?.let { put("thumbnailUrl", it) }
                collection.thumbnailLargeUrl?.let {
                    put("thumbnailLargeUrl", it)
                }
                collection.year?.let { put("year", it) }
                collection.releaseType?.let {
                    put("releaseType", it)
                }
            })
        }
    }

    private fun decodeSuggestionsResults(
        entry: JSONObject
    ): OnlineSearchResults = cappedSuggestions(
        OnlineSearchResults(
            query = entry.optString("query"),
            songs = decodeSongs(entry.optJSONArray("songs")),
            albums = decodeCollections(
                entry.optJSONArray("albums")
            ),
            playlists = decodeCollections(
                entry.optJSONArray("playlists")
            ),
            artists = decodeCollections(
                entry.optJSONArray("artists")
            )
        )
    )

    private fun decodeSongs(arr: JSONArray?): List<YTResult> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val videoId = obj.optString("videoId")
                if (videoId.isBlank()) continue
                add(
                    YTResult(
                        videoId = videoId,
                        title = obj.optString("title"),
                        artist = obj.optString("artist"),
                        durationSec = obj.optLong("durationSec", 0L),
                        thumbnailUrl = obj.optString("thumbnailUrl")
                            .takeIf { it.isNotBlank() },
                        thumbnailLargeUrl = obj.optString("thumbnailLargeUrl")
                            .takeIf { it.isNotBlank() },
                        album = obj.optString("album")
                            .takeIf { it.isNotBlank() },
                        channelName = obj.optString("channelName")
                            .takeIf { it.isNotBlank() },
                        rawTitle = obj.optString("rawTitle")
                            .takeIf { it.isNotBlank() },
                        isCatalogSong = obj.optBoolean("isCatalogSong")
                    )
                )
            }
        }
    }

    private fun decodeCollections(
        arr: JSONArray?
    ): List<OnlineCollectionResult> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url")
                if (url.isBlank()) continue
                val kind = runCatching {
                    OnlineCollectionKind.valueOf(obj.optString("kind"))
                }.getOrNull() ?: continue
                val subtitle = obj.optString("subtitle")
                add(
                    OnlineCollectionResult(
                        kind = kind,
                        url = url,
                        title = obj.optString("title"),
                        subtitle = subtitle,
                        thumbnailUrl = obj.optString("thumbnailUrl")
                            .takeIf { it.isNotBlank() },
                        thumbnailLargeUrl = obj.optString("thumbnailLargeUrl")
                            .takeIf { it.isNotBlank() },
                        // Cachés viejas sin year: se recupera del
                        // subtítulo guardado, sin inventar nada.
                        year = obj.optInt("year", 0).takeIf { it > 0 }
                            ?: extractStandaloneYear(subtitle),
                        releaseType = obj.optString("releaseType")
                            .takeIf { it.isNotBlank() }
                    )
                )
            }
        }
    }

    fun clearOnlineResults() {
        // Ya no borra los resultados ni la caché: salir del
        // lado Online o cambiar de pestaña no debe obligar a
        // buscar de nuevo al volver. Solo detiene el estado
        // de «buscando» y descarta publicaciones viejas.
        onlineSearchGeneration++
        // No vaciar in-flight: un trabajo vivo sigue
        // ocupando su sección hasta terminar; vaciarlo
        // permitía duplicados compitiendo por la caché.
        _onlineLoadingSections.value = emptySet()
        _onlinePageStates.value = _onlinePageStates.value
            .mapValues { (_, state) ->
                state.copy(loading = false)
            }
        _onlineSearching.value = false
        _onlineError.value = null
    }

    private fun searchItems(
        service: StreamingService,
        query: String,
        filter: String?
    ): List<org.schabi.newpipe.extractor.InfoItem> =
        searchItemsPage(service, query, filter, null).items

    /** Primera página o siguiente de NewPipe, conservando
     *  el Page real del extractor para «Cargar más». */
    private fun searchItemsPage(
        service: StreamingService,
        query: String,
        filter: String?,
        page: Page?
    ): SearchPage<org.schabi.newpipe.extractor.InfoItem> {
        val handler = if (filter == null) {
            service.searchQHFactory.fromQuery(query)
        } else {
            service.searchQHFactory.fromQuery(
                query, listOf(filter), ""
            )
        }
        return if (page == null) {
            val info: SearchInfo = SearchInfo.getInfo(service, handler)
            SearchPage(
                items = info.relatedItems.orEmpty(),
                cursor = newPipeCursor(
                    query, filter, false, info.nextPage, 1
                )
            )
        } else {
            val more = SearchInfo.getMoreItems(service, handler, page)
            SearchPage(
                items = more.items.orEmpty(),
                cursor = newPipeCursor(
                    query, filter, false, more.nextPage, 2
                )
            )
        }
    }

    private fun newPipeCursor(
        query: String,
        filter: String?,
        generalAlbums: Boolean,
        page: Page?,
        pageNumber: Int
    ): SearchCursor = SearchCursor(
        source = "newpipe",
        newPipePage = page?.takeIf { Page.isValid(it) },
        query = query,
        filter = filter,
        generalAlbums = generalAlbums,
        exhausted = !Page.isValid(page),
        pageNumber = pageNumber
    )

    private fun innerTubeCursor(
        source: String,
        query: String,
        token: String?,
        pageNumber: Int = 1
    ): SearchCursor = SearchCursor(
        source = source,
        token = token?.takeIf { it.isNotBlank() },
        query = query,
        exhausted = token.isNullOrBlank(),
        pageNumber = pageNumber
    )

    /** Variantes de miniatura: pequeña para filas (la menor
     *  que basta para 48–56 dp) y grande para detalle/Now
     *  Playing. Bajar la grande para una fila era grasa pura. */
    private data class ThumbnailVariants(
        val small: String?,
        val large: String?
    )

    private fun thumbnailVariants(
        thumbnails: List<org.schabi.newpipe.extractor.Image>
    ): ThumbnailVariants {
        val candidates = thumbnails.filter { !it.url.isNullOrBlank() }
        if (candidates.isEmpty()) return ThumbnailVariants(null, null)
        val large = candidates
            .maxByOrNull { it.width.toLong() * it.height.toLong() }?.url
            ?.let { com.aural.player.data.upscaleCoverUrl(it) }
        val small = (candidates
            .sortedBy { it.width.toLong() * it.height.toLong() }
            .firstOrNull { maxOf(it.width, it.height) >= 240 }
            ?: candidates.maxByOrNull {
                it.width.toLong() * it.height.toLong()
            })?.url?.let { com.aural.player.data.smallCoverUrl(it) }
        return ThumbnailVariants(small, large)
    }

    private fun bestThumbnailUrl(
        thumbnails: List<org.schabi.newpipe.extractor.Image>
    ): String? = thumbnailVariants(thumbnails).large

    private fun mapSongItem(
        item: StreamInfoItem,
        isCatalogSong: Boolean = false
    ): YTResult? = try {
        // Señales ANTES de limpiar: canal y título crudo son
        // lo que distingue la oficial de la reupload, y el
        // parser los borra del título/artista que se enseña.
        val rawTitle = item.name ?: "Sin título"
        val channel = item.uploaderName?.takeIf { it.isNotBlank() }
        val parsed = YoutubeTitleParser.parse(
            rawTitle,
            channel ?: "Artista misterioso"
        )
        val thumbs = thumbnailVariants(item.thumbnails)
        YTResult(
            videoId = extractVideoId(item.url),
            title = parsed.title,
            artist = parsed.artist,
            durationSec = item.duration,
            thumbnailUrl = thumbs.small,
            thumbnailLargeUrl = thumbs.large,
            channelName = channel,
            rawTitle = rawTitle,
            isCatalogSong = isCatalogSong
        ).takeIf { it.videoId.isNotBlank() }
    } catch (_: Exception) { null }

    private fun <T> splitSearchPage(
        all: List<T>,
        cursor: SearchCursor?,
        limit: Int,
        source: String = cursor?.source ?: "none",
        fallbackCount: Int = 0
    ): SearchPage<T> = SearchPage(
        items = all.take(limit),
        cursor = cursor,
        buffer = all.drop(limit),
        source = source,
        fallbackCount = fallbackCount
    )

    private fun searchSongsPage(
        service: StreamingService,
        query: String,
        filter: String?,
        page: Page?
    ): SearchPage<YTResult> {
        val raw = searchItemsPage(service, query, filter, page)
        val catalog = filter == "music_songs"
        val all = raw.items
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull { mapSongItem(it, catalog) }
            .distinctBy { it.videoId }
        return splitSearchPage(all, raw.cursor, 20, "newpipe")
    }

    private fun searchSongsNewPipePage(
        service: StreamingService,
        query: String
    ): SearchPage<YTResult> {
        val music = runCatching {
            searchSongsPage(service, query, "music_songs", null)
        }.getOrNull()
        if ((music?.items?.size ?: 0) >= 8) return music!!
        // Respaldo sin VPN solo si el catálogo viene vacío
        // o insuficiente; si trae suficiente, no se paga
        // otra búsqueda general.
        val general = runCatching {
            searchSongsPage(service, query, null, null)
        }.getOrNull()
        val chosen = when {
            general == null -> music
            music == null -> general
            general.items.size > music.items.size -> general
            else -> music
        }
        return chosen?.copy(
            fallbackCount = chosen.fallbackCount + 1
        ) ?: SearchPage(
            emptyList(),
            SearchCursor(
                source = "none", query = query,
                exhausted = true
            ),
            source = "none",
            fallbackCount = 1
        )
    }

    private fun searchSongs(service: StreamingService, query: String): List<YTResult> =
        searchSongsNewPipePage(service, query).items

    private fun mapCollectionItem(
        item: PlaylistInfoItem,
        kind: OnlineCollectionKind
    ): OnlineCollectionResult? {
        val url = item.url ?: return null
        val count = runCatching { item.streamCount }.getOrDefault(0L)
        val subtitle = listOfNotNull(
            item.uploaderName?.takeIf { it.isNotBlank() },
            if (count > 0L) "$count canciones" else null
        ).joinToString(" · ")
        val thumbs = thumbnailVariants(item.thumbnails)
        return OnlineCollectionResult(
            kind = kind,
            url = url,
            title = item.name ?: "Sin título",
            subtitle = subtitle,
            thumbnailUrl = thumbs.small,
            thumbnailLargeUrl = thumbs.large,
            year = extractStandaloneYear(subtitle),
            releaseType = releaseTypeFromTitle(item.name ?: "")
        )
    }

    private fun searchCollectionsPage(
        service: StreamingService,
        query: String,
        filter: String?,
        kind: OnlineCollectionKind,
        page: Page?,
        generalAlbums: Boolean = false
    ): SearchPage<OnlineCollectionResult> {
        val raw = searchItemsPage(service, query, filter, page)
        val all = raw.items
            .filterIsInstance<PlaylistInfoItem>()
            .filter { item ->
                !generalAlbums ||
                    (item.url ?: "").contains("OLAK")
            }
            .mapNotNull { mapCollectionItem(it, kind) }
            .distinctBy { it.url }
        return splitSearchPage(
            all,
            raw.cursor?.copy(generalAlbums = generalAlbums),
            12,
            "newpipe"
        )
    }

    private fun searchCollections(
        service: StreamingService,
        query: String,
        filter: String,
        kind: OnlineCollectionKind
    ): List<OnlineCollectionResult> =
        searchCollectionsPage(
            service, query, filter, kind, null
        ).items

    /** Álbumes con cadena de respaldo (adaptación LastWave): sin
     *  VPN el filtro music_albums puede volver vacío aunque el
     *  artista tenga álbumes. Directo → búsqueda general (solo
     *  playlists de álbum OLAK) → misma búsqueda con "album".
     *  El cursor guarda qué rama respondió para paginar esa,
     *  no otra distinta. */
    private fun searchAlbumsNewPipePage(
        service: StreamingService,
        query: String
    ): SearchPage<OnlineCollectionResult> {
        val direct = runCatching {
            searchCollectionsPage(
                service, query, "music_albums",
                OnlineCollectionKind.ALBUM, null
            )
        }.getOrNull()
        if ((direct?.items?.size ?: 0) >= 6) return direct!!
        fun generalAlbums(q: String): SearchPage<OnlineCollectionResult>? =
            runCatching {
                searchCollectionsPage(
                    service, q, null,
                    OnlineCollectionKind.ALBUM, null,
                    generalAlbums = true
                )
            }.getOrNull()
        val general = generalAlbums(query)
        val bestSoFar = listOfNotNull(direct, general)
            .maxByOrNull { it.items.size + it.buffer.size }
        if ((bestSoFar?.items?.size ?: 0) >= 6) {
            return bestSoFar!!.copy(
                fallbackCount = bestSoFar.fallbackCount + 1
            )
        }
        if (!query.lowercase().contains("album")) {
            val withAlbum = runCatching {
                searchCollectionsPage(
                    service, "$query album", "music_albums",
                    OnlineCollectionKind.ALBUM, null
                )
            }.getOrNull()
            if ((withAlbum?.items?.size ?: 0) >= 6) {
                return withAlbum!!.copy(
                    fallbackCount = withAlbum.fallbackCount + 2
                )
            }
            val generalWithAlbum =
                generalAlbums("$query album")
            val chosen = listOfNotNull(
                bestSoFar, withAlbum, generalWithAlbum
            ).maxByOrNull { it.items.size + it.buffer.size }
            if (chosen != null && chosen.items.isNotEmpty()) {
                return chosen.copy(
                    fallbackCount = chosen.fallbackCount + 3
                )
            }
        }
        if (bestSoFar != null && bestSoFar.items.isNotEmpty()) {
            return bestSoFar.copy(
                fallbackCount = bestSoFar.fallbackCount + 1
            )
        }
        return SearchPage(
            emptyList(),
            SearchCursor(
                source = "none", query = query, exhausted = true
            ),
            source = "none",
            fallbackCount = 2
        )
    }

    private fun searchAlbums(
        service: StreamingService,
        query: String
    ): List<OnlineCollectionResult> =
        searchAlbumsNewPipePage(service, query).items

    /** Busca el artista online por nombre (para abrir su
     *  sección desde el Inicio). */
    suspend fun findOnlineArtist(
        name: String
    ): OnlineCollectionResult? =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                noteInteractiveIntent()
                val service: StreamingService =
                    NewPipe.getService("YouTube")
                val artists = withFeedOperation(
                    priority = NewPipeRequestPriority.INTERACTIVE,
                    label = "artista/buscar",
                    generation = interactiveFeedGeneration,
                    deadlineMs = 15_000L
                ) {
                    searchArtistsHybrid(service, name)
                }.first
                artists.firstOrNull {
                    it.title.equals(name, ignoreCase = true)
                } ?: artists.firstOrNull()
            } catch (e: Exception) {
                android.util.Log.w(
                    "YouTubeManager",
                    "No se pudo buscar el artista: ${e.message}"
                )
                null
            }
        }

    private fun mapArtistItem(
        item: ChannelInfoItem
    ): OnlineCollectionResult? {
        val url = item.url ?: return null
        val thumbs = thumbnailVariants(item.thumbnails)
        return OnlineCollectionResult(
            kind = OnlineCollectionKind.ARTIST,
            url = url,
            title = item.name ?: "Artista misterioso",
            subtitle = "Artista",
            thumbnailUrl = thumbs.small,
            thumbnailLargeUrl = thumbs.large,
            // Lo que el canal ya da en la búsqueda, sin claves
            // nuevas: descripción, suscriptores y verificado
            // para el perfil.
            description = item.description.orEmpty(),
            subscriberCount = item.subscriberCount.coerceAtLeast(0L),
            verified = item.isVerified
        )
    }

    private fun searchArtistsPage(
        service: StreamingService,
        query: String,
        page: Page?
    ): SearchPage<OnlineCollectionResult> {
        val raw = searchItemsPage(service, query, "channels", page)
        val all = raw.items
            .filterIsInstance<ChannelInfoItem>()
            .mapNotNull { mapArtistItem(it) }
            .distinctBy { it.url }
        return splitSearchPage(all, raw.cursor, 8, "newpipe")
    }

    private fun searchArtists(
        service: StreamingService,
        query: String
    ): List<OnlineCollectionResult> =
        runCatching {
            searchArtistsPage(service, query, null).items
        }.getOrDefault(emptyList())

    /** Etapa 1 sin VPN: InnerTube WEB_REMIX es la fuente principal
     *  de canciones/álbumes/artistas (ahí viven las oficiales y los
     *  álbumes OLAK que NewPipe no devuelve sin VPN); NewPipe queda
     *  de respaldo donde ya funciona. La UI no cambia. */
    private fun searchSongsHybridPage(
        service: StreamingService,
        query: String
    ): SearchPage<YTResult> {
        val inner = runCatching {
            InnerTubeSearch.searchSongsPage(query)
        }.getOrNull()
        if ((inner?.items?.size ?: 0) >= 8) {
            val ranked = rankDownloadResults(
                inner!!.items.distinctBy { it.videoId }, query
            )
            return splitSearchPage(
                ranked,
                innerTubeCursor("innertube", query, inner.token),
                20,
                "innertube",
                inner.fallbackCount
            )
        }
        val fallback = searchSongsNewPipePage(service, query)
        val fallbackAll = rankDownloadResults(
            (fallback.items + fallback.buffer)
                .distinctBy { it.videoId },
            query
        )
        if (inner != null && inner.items.isNotEmpty() &&
            fallbackAll.size <= inner.items.size
        ) {
            val ranked = rankDownloadResults(
                inner.items.distinctBy { it.videoId }, query
            )
            return splitSearchPage(
                ranked,
                innerTubeCursor("innertube", query, inner.token),
                20,
                "innertube",
                inner.fallbackCount + 1
            )
        }
        return splitSearchPage(
            fallbackAll,
            fallback.cursor,
            20,
            fallback.source,
            fallback.fallbackCount + 1
        )
    }

    private fun searchSongsHybrid(service: StreamingService, query: String): List<YTResult> =
        searchSongsHybridPage(service, query).items

    /** Normaliza para comparar señales: minúsculas, sin tildes. */
    private fun normalizeSignal(value: String): String =
        java.text.Normalizer.normalize(
            value.lowercase().trim(),
            java.text.Normalizer.Form.NFD
        ).replace(Regex("\\p{Mn}+"), "").replace(Regex("\\s+"), " ")

    /**
     * Orden por niveles de oficial, sin esconder nada (orden
     * estable dentro de cada nivel):
     * 1) canción de catálogo con álbum (descarga completa);
     * 2) canal «- Topic», canal del propio artista o canción
     *    de catálogo aún sin álbum (sigue siendo la oficial);
     * 3) título con official audio/video (u oficial);
     * 4) el resto tal cual vino.
     * Lyrics/cover/remix/slowed y familia bajan un nivel, salvo
     * que la búsqueda pida eso mismo. Nunca se borra un
     * resultado: si todo es remix, todo sigue saliendo.
     */
    private fun rankDownloadResults(
        results: List<YTResult>,
        query: String
    ): List<YTResult> {
        if (results.size < 2) return results
        val cleanQuery = normalizeSignal(query)
        val demoteWords = listOf(
            "lyrics", "lyric video", "letra", "cover", "remix",
            "slowed", "sped up", "nightcore", "karaoke",
            "instrumental"
        ).filter { word -> !cleanQuery.contains(word) }
        fun tierOf(result: YTResult): Int {
            val channel = normalizeSignal(result.channelName ?: "")
            val artist = normalizeSignal(result.artist)
            val artistCompact = artist.replace(" ", "")
            val channelCompact = channel.replace(" ", "")
                .removeSuffix("-topic")
            val isArtistChannel = channel.isNotBlank() && (
                channel.endsWith("- topic") ||
                    channel == artist ||
                    channelCompact == artistCompact ||
                    channelCompact == artistCompact + "vevo" ||
                    channelCompact == artistCompact + "official"
                )
            val raw = normalizeSignal(
                result.rawTitle ?: result.title
            )
            val isOfficialTitle = listOf(
                "official audio", "official video",
                "official music video", "audio oficial",
                "video oficial"
            ).any { raw.contains(it) }
            val baseTier = when {
                result.isCatalogSong &&
                    !result.album.isNullOrBlank() -> 1
                isArtistChannel || result.isCatalogSong -> 2
                isOfficialTitle -> 3
                else -> 4
            }
            // Por palabra entera: «Discover» no es un cover.
            val demoted = demoteWords.any { word ->
                Regex(
                    "(^|[^a-z0-9])" + Regex.escape(word) +
                        "([^a-z0-9]|$)"
                ).containsMatchIn(raw)
            }
            return if (demoted) minOf(5, baseTier + 1) else baseTier
        }
        return results.withIndex()
            .sortedWith(
                compareBy({ tierOf(it.value) }, { it.index })
            )
            .map { it.value }
    }

    private fun searchAlbumsHybridPage(
        service: StreamingService,
        query: String,
        allowWebAlbums: Boolean = true
    ): SearchPage<OnlineCollectionResult> {
        val inner = runCatching {
            InnerTubeSearch.searchAlbumsPage(
                query, allowWebAlbums
            )
        }.getOrNull()
        if ((inner?.items?.size ?: 0) >= 6) {
            val ranked = rankAlbumsByReleaseType(
                inner!!.items.distinctBy { it.url }
            )
            return splitSearchPage(
                ranked,
                innerTubeCursor(
                    inner.source, query, inner.token
                ),
                12,
                inner.source,
                inner.fallbackCount
            )
        }
        val fallback = searchAlbumsNewPipePage(service, query)
        val fallbackAll = rankAlbumsByReleaseType(
            (fallback.items + fallback.buffer)
                .distinctBy { it.url }
        )
        if (inner != null && inner.items.isNotEmpty() &&
            fallbackAll.size <= inner.items.size
        ) {
            val ranked = rankAlbumsByReleaseType(
                inner.items.distinctBy { it.url }
            )
            return splitSearchPage(
                ranked,
                innerTubeCursor(
                    inner.source, query, inner.token
                ),
                12,
                inner.source,
                inner.fallbackCount + 1
            )
        }
        return splitSearchPage(
            fallbackAll,
            fallback.cursor,
            12,
            fallback.source,
            fallback.fallbackCount + 1
        )
    }

    private fun searchAlbumsHybrid(
        service: StreamingService,
        query: String,
        allowWebAlbums: Boolean = true
    ): List<OnlineCollectionResult> =
        searchAlbumsHybridPage(
            service, query, allowWebAlbums
        ).items

    private fun searchArtistsHybridPage(
        service: StreamingService,
        query: String
    ): SearchPage<OnlineCollectionResult> {
        val inner = runCatching {
            InnerTubeSearch.searchArtistsPage(query)
        }.getOrNull()
        if ((inner?.items?.size ?: 0) >= 4) {
            return splitSearchPage(
                inner!!.items.distinctBy { it.url },
                innerTubeCursor(
                    "innertube", query, inner.token
                ),
                8,
                "innertube",
                inner.fallbackCount
            )
        }
        val fallback = runCatching {
            searchArtistsPage(service, query, null)
        }.getOrNull()
        val fallbackAll = (
            fallback?.items.orEmpty() +
                fallback?.buffer.orEmpty()
            ).distinctBy { it.url }
        if (inner != null && inner.items.isNotEmpty() &&
            fallbackAll.size <= inner.items.size
        ) {
            return splitSearchPage(
                inner.items.distinctBy { it.url },
                innerTubeCursor(
                    "innertube", query, inner.token
                ),
                8,
                "innertube",
                inner.fallbackCount + 1
            )
        }
        if (fallback == null) {
            return SearchPage(
                emptyList(),
                SearchCursor(
                    source = "none", query = query,
                    exhausted = true
                ),
                source = "none",
                fallbackCount = 1
            )
        }
        return splitSearchPage(
            fallbackAll,
            fallback.cursor,
            8,
            fallback.source,
            fallback.fallbackCount + 1
        )
    }

    private fun searchArtistsHybrid(
        service: StreamingService,
        query: String
    ): List<OnlineCollectionResult> =
        searchArtistsHybridPage(service, query).items

    /** Siguiente página de canciones desde el cursor que
     *  dejó la primera: misma fuente, sin mezclar. Un fallo
     *  de red lanza para que la UI enseñe reintento y no
     *  marque un fin falso. */
    private fun fetchNextSongsPage(
        service: StreamingService,
        query: String,
        cursor: SearchCursor
    ): SearchPage<YTResult> = when (cursor.source) {
        "innertube" -> {
            val token = cursor.token
                ?: throw IllegalStateException("Sin continuación")
            val page = InnerTubeSearch.continuationSongsPage(token)
                ?: throw IllegalStateException(
                    "La siguiente página no respondió"
                )
            splitSearchPage(
                rankDownloadResults(
                    page.items.distinctBy { it.videoId }, query
                ),
                innerTubeCursor(
                    "innertube", query, page.token,
                    cursor.pageNumber + 1
                ),
                20,
                "innertube",
                page.fallbackCount
            )
        }
        "newpipe" -> {
            val page = searchSongsPage(
                service,
                cursor.query.ifBlank { query },
                cursor.filter,
                cursor.newPipePage
            )
            splitSearchPage(
                rankDownloadResults(
                    (page.items + page.buffer)
                        .distinctBy { it.videoId },
                    query
                ),
                page.cursor?.copy(
                    pageNumber = cursor.pageNumber + 1
                ),
                20,
                page.source,
                page.fallbackCount
            )
        }
        else -> throw IllegalStateException("Cursor no válido")
    }

    private fun fetchNextAlbumsPage(
        service: StreamingService,
        query: String,
        cursor: SearchCursor
    ): SearchPage<OnlineCollectionResult> = when (cursor.source) {
        "innertube", "innertube_web" -> {
            val token = cursor.token
                ?: throw IllegalStateException("Sin continuación")
            val page = InnerTubeSearch.continuationAlbumsPage(
                token, web = cursor.source == "innertube_web"
            ) ?: throw IllegalStateException(
                "La siguiente página no respondió"
            )
            splitSearchPage(
                rankAlbumsByReleaseType(
                    page.items.distinctBy { it.url }
                ),
                innerTubeCursor(
                    cursor.source, query, page.token,
                    cursor.pageNumber + 1
                ),
                12,
                cursor.source,
                page.fallbackCount
            )
        }
        "newpipe" -> {
            val page = searchCollectionsPage(
                service,
                cursor.query.ifBlank { query },
                cursor.filter,
                OnlineCollectionKind.ALBUM,
                cursor.newPipePage,
                generalAlbums = cursor.generalAlbums
            )
            splitSearchPage(
                rankAlbumsByReleaseType(
                    (page.items + page.buffer)
                        .distinctBy { it.url }
                ),
                page.cursor?.copy(
                    pageNumber = cursor.pageNumber + 1
                ),
                12,
                page.source,
                page.fallbackCount
            )
        }
        else -> throw IllegalStateException("Cursor no válido")
    }

    private fun fetchNextArtistsPage(
        service: StreamingService,
        query: String,
        cursor: SearchCursor
    ): SearchPage<OnlineCollectionResult> = when (cursor.source) {
        "innertube" -> {
            val token = cursor.token
                ?: throw IllegalStateException("Sin continuación")
            val page = InnerTubeSearch.continuationArtistsPage(token)
                ?: throw IllegalStateException(
                    "La siguiente página no respondió"
                )
            splitSearchPage(
                page.items.distinctBy { it.url },
                innerTubeCursor(
                    "innertube", query, page.token,
                    cursor.pageNumber + 1
                ),
                8,
                "innertube",
                page.fallbackCount
            )
        }
        "newpipe" -> {
            val page = searchArtistsPage(
                service,
                cursor.query.ifBlank { query },
                cursor.newPipePage
            )
            splitSearchPage(
                (page.items + page.buffer)
                    .distinctBy { it.url },
                page.cursor?.copy(
                    pageNumber = cursor.pageNumber + 1
                ),
                8,
                page.source,
                page.fallbackCount
            )
        }
        else -> throw IllegalStateException("Cursor no válido")
    }

    private fun fetchNextCollectionsPage(
        service: StreamingService,
        query: String,
        cursor: SearchCursor,
        kind: OnlineCollectionKind
    ): SearchPage<OnlineCollectionResult> {
        if (cursor.source != "newpipe") {
            throw IllegalStateException("Cursor no válido")
        }
        val page = searchCollectionsPage(
            service,
            cursor.query.ifBlank { query },
            cursor.filter,
            kind,
            cursor.newPipePage,
            generalAlbums = cursor.generalAlbums
        )
        return splitSearchPage(
            (page.items + page.buffer).distinctBy { it.url },
            page.cursor?.copy(
                pageNumber = cursor.pageNumber + 1
            ),
            12,
            page.source,
            page.fallbackCount
        )
    }

    /**
     * Canciones de un álbum/playlist online (para reproducirlo desde
     * la búsqueda). El detalle completo y guardar llegan en el
     * bloque de playlists; aquí solo suena la colección.
     */
    /** Caché de detalles online: las canciones de una
     *  colección ya cargada quedan en memoria; salir y
     *  volver a entrar no vuelve a pedirlas. */
    private val collectionSongsCache =
        java.util.concurrent.ConcurrentHashMap<String, List<YTResult>>()

    private fun collectionCacheKey(result: OnlineCollectionResult): String =
        "${result.kind}|${result.url}|${result.title}"

    /** Año real ya conocido por colección (del subtítulo, del
     *  header del browse MPREb o de la descripción de la lista):
     *  el detalle lo pide sin volver a la red. */
    private val collectionYearCache =
        java.util.concurrent.ConcurrentHashMap<String, Int>()

    /** Álbumes online por artista normalizado (perfil del
     *  artista): salir y volver no repite la búsqueda. */
    private val artistAlbumsCache =
        java.util.concurrent.ConcurrentHashMap<String, List<OnlineCollectionResult>>()

    private fun rememberCollectionYear(
        result: OnlineCollectionResult,
        year: Int?
    ) {
        if (year != null && year > 0) {
            collectionYearCache[collectionCacheKey(result)] = year
        }
    }

    /**
     * Año real del álbum, o null si no consta (nunca inventado):
     * primero el que ya trae la colección o la caché; si no
     * consta y es un álbum InnerTube (/browse/MPREb), se intenta
     * el browse y se lee el año del header. Fallo = null
     * silencioso. No bloquea al llamador (IO).
     */
    suspend fun fetchAlbumYear(collection: OnlineCollectionResult): Int? {
        collection.year?.takeIf { it > 0 }?.let { year ->
            rememberCollectionYear(collection, year)
            return year
        }
        collectionYearCache[collectionCacheKey(collection)]?.let { return it }
        // Colección reconstruida (p. ej. desde una guardada) cuyo
        // subtítulo ya trae el año suelto: es el mismo dato real.
        extractStandaloneYear(collection.subtitle)?.let { year ->
            rememberCollectionYear(collection, year)
            return year
        }
        if (!collection.url.contains("/browse/MPREb")) return null
        val browseId = collection.url.substringAfterLast("/")
            .substringBefore("?").substringBefore("#")
        if (browseId.isBlank()) return null
        return withContext(Dispatchers.IO) {
            try {
                // Ya que se hace el browse, sus canciones quedan
                // cacheadas para el detalle (sin segunda petición).
                val (songs, year) = withFeedOperation(
                    priority =
                        NewPipeRequestPriority.BACKGROUND,
                    label = "album/ano",
                    deadlineMs = 15_000L
                ) {
                    InnerTubeSearch
                        .browseAlbumSongsWithYear(browseId)
                }.first
                if (songs.isNotEmpty()) {
                    collectionSongsCache.putIfAbsent(
                        collectionCacheKey(collection), songs
                    )
                }
                rememberCollectionYear(collection, year)
                year
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }

    /**
     * Álbumes online del artista (para su perfil), reutilizando
     * la búsqueda híbrida de álbumes con caché en memoria por
     * artista normalizado. Solo kind ALBUM; fallo = lista vacía
     * silenciosa. No bloquea al llamador (IO).
     */
    suspend fun fetchArtistAlbums(
        artist: String
    ): List<OnlineCollectionResult> {
        val clean = artist.trim()
        if (clean.isBlank()) return emptyList()
        val key = normalizeSignal(clean)
        artistAlbumsCache[key]?.let { return it }
        return withContext(Dispatchers.IO) {
            artistAlbumsCache[key]?.let { return@withContext it }
            try {
                noteInteractiveIntent()
                val service: StreamingService =
                    NewPipe.getService("YouTube")
                val albums = rankAlbumsByReleaseType(
                    withFeedOperation(
                        priority =
                            NewPipeRequestPriority.INTERACTIVE,
                        label = "artista/albumes",
                        generation = interactiveFeedGeneration,
                        deadlineMs = 18_000L
                    ) {
                        searchAlbumsHybrid(
                            service, clean,
                            allowWebAlbums = true
                        )
                    }.first.filter {
                        it.kind == OnlineCollectionKind.ALBUM
                    }.distinctBy { it.url }
                )
                // Solo se cachea un resultado con datos: un vacío
                // transitorio (red/VPN) no debe esconder los
                // álbumes hasta reiniciar la app.
                if (albums.isNotEmpty()) {
                    artistAlbumsCache[key] = albums
                    albums.forEach { rememberCollectionYear(it, it.year) }
                }
                albums
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        }
    }


    /**
     * Candidatos de metadata para un álbum local: SOLO al
     * tocar «Buscar metadata en YouTube» (cero precarga).
     * Misma búsqueda híbrida interactiva de Álbumes; el
     * usuario elige, nada se autoaplica (homónimos). Año y
     * tipo solo si la fuente los trae.
     */
    suspend fun searchMetadataAlbums(
        query: String
    ): List<OnlineCollectionResult> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()
        return withContext(Dispatchers.IO) {
            noteInteractiveIntent()
            val service: StreamingService =
                NewPipe.getService("YouTube")
            withFeedOperation(
                priority = NewPipeRequestPriority.INTERACTIVE,
                label = "metadata/albumes",
                generation = interactiveFeedGeneration,
                deadlineMs = 18_000L
            ) {
                searchAlbumsHybrid(
                    service, clean, allowWebAlbums = true
                )
            }.first.filter {
                it.kind == OnlineCollectionKind.ALBUM
            }.distinctBy { it.url }.take(12)
        }
    }

    /** Igual para artista local: foto/verificado/
     *  suscriptores/info solo si la fuente los expone. */
    suspend fun searchMetadataArtists(
        query: String
    ): List<OnlineCollectionResult> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()
        return withContext(Dispatchers.IO) {
            noteInteractiveIntent()
            val service: StreamingService =
                NewPipe.getService("YouTube")
            withFeedOperation(
                priority = NewPipeRequestPriority.INTERACTIVE,
                label = "metadata/artistas",
                generation = interactiveFeedGeneration,
                deadlineMs = 18_000L
            ) {
                searchArtistsHybrid(service, clean)
            }.first.filter {
                it.kind == OnlineCollectionKind.ARTIST
            }.distinctBy { it.url }.take(8)
        }
    }

    // --- Descubrimiento: similares a tus seguidos ---

    // Los similares cambian lento: caché de 7 días por
    // conjunto de semillas seguidas. Coste real: como
    // mucho 3 browse por semana y solo con seguidos.
    private val similarArtistsCacheTtlMs =
        7L * 24L * 60L * 60L * 1000L
    private val similarArtistsCacheLock = Any()
    private val similarArtistsRefreshInFlight =
        mutableSetOf<String>()

    private data class SimilarArtistsCacheEntry(
        val savedAtMs: Long,
        val artists: List<SimilarArtist>
    )

    /**
     * Artistas similares a las semillas (seguidos o,
     * si no hay, escuchados frecuentes/recientes;
     * tope 3):
     * la similitud la calcula la fuente en la página
     * del artista semilla, Aural no inventa ninguna.
     * Sin red y sin caché, o si la fuente no trae
     * relacionados, resultado vacío con diagnóstico
     * honesto y sin cachear ausencia. [excludeNames]
     * son los ya seguidos, que nunca se recomiendan.
     */
    suspend fun fetchSimilarArtists(
        seeds: List<SimilarSeed>,
        excludeNames: Set<String>,
        allowNetwork: Boolean = true,
        origin: String = "acceso"
    ): SimilarArtistsResult = withContext(Dispatchers.IO) {
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        val cleanSeeds = seeds
            .map {
                it.copy(
                    name = it.name.trim(),
                    url = it.url.trim()
                )
            }
            .filter { it.name.isNotBlank() }
            .distinctBy { normalizeSignal(it.name) }
            .take(3)
        if (cleanSeeds.isEmpty()) {
            return@withContext SimilarArtistsResult(
                artists = emptyList(),
                diagnostic = "Sin artistas semilla: sigue " +
                    "a un artista o escucha música para " +
                    "que Aural pueda descubrir similares."
            )
        }
        val seedKey = cleanSeeds
            .map {
                normalizeSignal(it.name) + ":" +
                    it.reason.name
            }
            .sorted().joinToString("|")
        val cached = loadSimilarArtistsCacheEntry(seedKey)
        if (cached != null && cached.artists.isNotEmpty()) {
            val fresh = System.currentTimeMillis() -
                cached.savedAtMs < similarArtistsCacheTtlMs
            if (!fresh && allowNetwork) {
                refreshSimilarArtistsInBackground(
                    seedKey, cleanSeeds
                )
            }
            val filtered = filterSimilarArtists(
                cached.artists, cleanSeeds, excludeNames
            )
            return@withContext SimilarArtistsResult(
                artists = filtered,
                diagnostic = if (filtered.isEmpty()) {
                    "Los relacionados guardados ya los " +
                        "sigues o son las propias semillas."
                } else {
                    null
                }
            )
        }
        if (!allowNetwork) {
            // Preview de Inicio sin caché: placeholder,
            // cero browse/search completo. En acceso, el
            // ViewModel explica ahorro/sin conexión.
            FeedDiagnostic.record(
                FeedDiagnostic.Event(
                    surface = "inicio-preview-portada",
                    section = "artistas-sugeridos",
                    cache = "sin caché",
                    source = "cache-sin-red",
                    requests = 0,
                    fallback = 0,
                    permitWaitMs = 0L,
                    speculativeCancelled = 0,
                    items = 0,
                    bufferItems = 0,
                    firstPaintMs =
                        android.os.SystemClock
                            .elapsedRealtime() -
                            startedElapsedMs,
                    networkBytes = 0L
                )
            )
            return@withContext SimilarArtistsResult(
                artists = emptyList(),
                diagnostic = if (origin == "acceso") {
                    "No se pidió la lista: revisa la " +
                        "conexión o el ahorro de datos."
                } else {
                    null
                },
                failed = origin == "acceso"
            )
        }
        val interactive = origin == "acceso"
        // La generación interactiva vigente se lee aquí:
        // el ViewModel marca la intención en la puerta,
        // pero esta clase guardaba una generación vieja y
        // la puerta cancelaba Descubre como consulta
        // reemplazada aunque hubiera conexión.
        val generation = if (interactive) {
            noteInteractiveIntent()
        } else {
            0L
        }
        val built = buildSimilarArtists(
            cleanSeeds,
            interactive = interactive,
            generation = generation
        )
        if (built.artists.isNotEmpty()) {
            saveSimilarArtistsCacheEntry(
                seedKey, built.artists
            )
        }
        val filtered = filterSimilarArtists(
            built.artists, cleanSeeds, excludeNames
        )
        SimilarArtistsResult(
            artists = filtered,
            diagnostic = when {
                filtered.isNotEmpty() -> null
                built.artists.isNotEmpty() ->
                    "La fuente devolvió relacionados, " +
                        "pero ya los sigues o son las " +
                        "propias semillas."
                else -> built.diagnostic
            },
            failed = filtered.isEmpty() && built.failed
        )
    }

    /** Fuera semillas y ya seguidos, sin duplicados
     *  entre semillas; la procedencia se conserva. */
    private fun filterSimilarArtists(
        artists: List<SimilarArtist>,
        seeds: List<SimilarSeed>,
        excludeNames: Set<String>
    ): List<SimilarArtist> {
        val excluded = (excludeNames +
            seeds.map { it.name })
            .map { normalizeSignal(it) }.toSet()
        return artists
            .filter {
                normalizeSignal(it.artist.title) !in excluded
            }
            .distinctBy { it.artist.url }
            .distinctBy { normalizeSignal(it.artist.title) }
            .take(12)
    }

    private data class SimilarBuild(
        val artists: List<SimilarArtist>,
        val diagnostic: String?,
        val failed: Boolean
    )

    private data class SimilarSeedBuild(
        val artists: List<SimilarArtist>,
        val diagnostic: String?,
        val failed: Boolean
    )

    /** Una página de artista por semilla, en paralelo
     *  y con techo de tiempo; entrelazados por semilla
     *  para que la semilla principal no tape al resto.
     *  Cada semilla deja diagnóstico: canal no resuelto,
     *  estantería ausente, radio relacionada o error,
     *  en vez de morir en silencio como lista vacía. */
    private suspend fun buildSimilarArtists(
        cleanSeeds: List<SimilarSeed>,
        interactive: Boolean = false,
        generation: Long = 0L
    ): SimilarBuild {
        val perSeed = coroutineScope {
            cleanSeeds.map { seed ->
                async {
                    val outcome = withTimeoutOrNull(
                        25_000L
                    ) {
                        runCatching {
                            withFeedOperation(
                                priority = if (interactive) {
                                    NewPipeRequestPriority
                                        .INTERACTIVE
                                } else {
                                    NewPipeRequestPriority
                                        .BACKGROUND
                                },
                                label = if (interactive) {
                                    "acceso/descubre"
                                } else {
                                    "inicio/descubre"
                                },
                                generation = generation,
                                deadlineMs = 25_000L
                            ) {
                                val channelId =
                                    channelIdFromUrl(seed.url)
                                        ?: resolveArtistChannelId(
                                            seed.name
                                        )
                                if (channelId == null) {
                                    SimilarSeedBuild(
                                        artists = emptyList(),
                                        diagnostic =
                                            "${seed.name}: " +
                                                "no se resolvió " +
                                                "su canal con " +
                                                "seguridad",
                                        failed = true
                                    )
                                } else {
                                    val related =
                                        InnerTubeSearch
                                            .browseArtistRelatedDetailed(
                                                channelId
                                            )
                                    SimilarSeedBuild(
                                        artists = related.artists
                                            .map {
                                                SimilarArtist(
                                                    artist = it,
                                                    seedName =
                                                        seed.name,
                                                    seedReason =
                                                        seed.reason
                                                )
                                            },
                                        diagnostic =
                                            if (related.artists
                                                    .isEmpty()
                                            ) {
                                                "${seed.name}: " +
                                                    related
                                                        .diagnostic
                                            } else {
                                                null
                                            },
                                        failed = related.artists
                                            .isEmpty() &&
                                            related.failed
                                    )
                                }
                            }.first
                        }.getOrElse { error ->
                            if (error is kotlinx.coroutines
                                    .CancellationException
                            ) throw error
                            SimilarSeedBuild(
                                artists = emptyList(),
                                diagnostic = "${seed.name}: " +
                                    "falló la petición (" +
                                    error.javaClass
                                        .simpleName + ")",
                                failed = true
                            )
                        }
                    }
                    outcome ?: SimilarSeedBuild(
                        artists = emptyList(),
                        diagnostic = "${seed.name}: " +
                            "la fuente tardó demasiado",
                        failed = true
                    )
                }
            }.awaitAll()
        }
        val lists = perSeed.map { it.artists }
        val interleaved = mutableListOf<SimilarArtist>()
        val longest = lists.maxOfOrNull { it.size } ?: 0
        for (index in 0 until longest) {
            lists.forEach { list ->
                list.getOrNull(index)?.let {
                    interleaved += it
                }
            }
        }
        val diagnostics = perSeed
            .mapNotNull { it.diagnostic }
            .distinct()
        return SimilarBuild(
            artists = interleaved,
            diagnostic = diagnostics
                .takeIf { it.isNotEmpty() }
                ?.joinToString(" · "),
            failed = perSeed.any { it.failed }
        )
    }

    /** UC… desde la URL conocida del canal seguido. */
    private fun channelIdFromUrl(url: String): String? =
        Regex("UC[A-Za-z0-9_-]{10,}")
            .find(url)?.value

    /** UC… de una semilla sin URL conocida: búsqueda
     *  de artistas y solo coincidencia exacta de
     *  nombre normalizado; con homónimos o duda, la
     *  semilla se salta en vez de adivinar. */
    private fun resolveArtistChannelId(
        name: String
    ): String? {
        val service: StreamingService =
            NewPipe.getService("YouTube")
        val match = searchArtistsHybrid(service, name)
            .firstOrNull {
                normalizeSignal(it.title) ==
                    normalizeSignal(name)
            } ?: return null
        return channelIdFromUrl(match.url)
    }

    private fun similarArtistsCacheFile(): File =
        File(context.filesDir, "similar_artists_cache.json")

    private fun loadSimilarArtistsCacheEntry(
        seedKey: String
    ): SimilarArtistsCacheEntry? =
        synchronized(similarArtistsCacheLock) {
            try {
                val file = similarArtistsCacheFile()
                if (!file.exists()) {
                    return@synchronized null
                }
                val entry = JSONObject(file.readText())
                    .optJSONObject(seedKey)
                    ?: return@synchronized null
                val artists = decodeCollections(
                    entry.optJSONArray("artists")
                )
                val seedNames = entry.optJSONArray("seeds")
                val seedReasons =
                    entry.optJSONArray("seedReasons")
                val similar = artists.mapIndexedNotNull {
                        index, artist ->
                    val seed = seedNames
                        ?.optString(index)
                        ?.takeIf { it.isNotBlank() }
                        ?: return@mapIndexedNotNull null
                    val reason = runCatching {
                        SimilarSeedReason.valueOf(
                            seedReasons
                                ?.optString(index)
                                .orEmpty()
                        )
                    }.getOrDefault(
                        SimilarSeedReason.FOLLOWED
                    )
                    SimilarArtist(artist, seed, reason)
                }
                SimilarArtistsCacheEntry(
                    savedAtMs = entry.optLong("savedAtMs", 0L),
                    artists = similar
                )
            } catch (e: Exception) {
                null
            }
        }

    private fun saveSimilarArtistsCacheEntry(
        seedKey: String,
        artists: List<SimilarArtist>
    ) {
        synchronized(similarArtistsCacheLock) {
            try {
                val file = similarArtistsCacheFile()
                val root = if (file.exists()) {
                    runCatching { JSONObject(file.readText()) }
                        .getOrDefault(JSONObject())
                } else {
                    JSONObject()
                }
                root.put(seedKey, JSONObject().apply {
                    put(
                        "savedAtMs",
                        System.currentTimeMillis()
                    )
                    put(
                        "artists",
                        encodeCollections(
                            artists.map { it.artist }
                        )
                    )
                    put("seeds", JSONArray().apply {
                        artists.forEach { put(it.seedName) }
                    })
                    put("seedReasons", JSONArray().apply {
                        artists.forEach {
                            put(it.seedReason.name)
                        }
                    })
                })
                val keys = mutableListOf<String>()
                val iterator = root.keys()
                while (iterator.hasNext()) keys += iterator.next()
                keys.sortedByDescending {
                    root.optJSONObject(it)
                        ?.optLong("savedAtMs", 0L) ?: 0L
                }.drop(4).forEach { root.remove(it) }
                file.writeText(root.toString())
            } catch (e: Exception) {
                // Caché oportunista: si no se guarda, los
                // similares igual salieron esta vez.
            }
        }
    }

    private fun refreshSimilarArtistsInBackground(
        seedKey: String,
        cleanSeeds: List<SimilarSeed>
    ) {
        synchronized(similarArtistsCacheLock) {
            if (!similarArtistsRefreshInFlight.add(seedKey)) {
                return
            }
        }
        scope.launch {
            try {
                val built = buildSimilarArtists(cleanSeeds)
                // Un refresco vacío no pisa la caché buena.
                if (built.artists.isNotEmpty()) {
                    saveSimilarArtistsCacheEntry(
                        seedKey, built.artists
                    )
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines
                        .CancellationException
                ) throw e
            } finally {
                synchronized(similarArtistsCacheLock) {
                    similarArtistsRefreshInFlight.remove(seedKey)
                }
            }
        }
    }

    /** Canciones ya cacheadas de esa colección, o null si
     *  aún no se cargó (para pintar el detalle sin esqueleto). */
    fun cachedCollectionSongs(result: OnlineCollectionResult): List<YTResult>? =
        collectionSongsCache[collectionCacheKey(result)]

    suspend fun fetchCollectionSongs(result: OnlineCollectionResult): List<YTResult> {
        cachedCollectionSongs(result)?.let { cached ->
            val songs = inheritCollectionAlbum(result, cached)
            prefetchFirstCollectionSong(result, songs)
            return songs
        }
        val fetched = inheritCollectionAlbum(
            result, fetchCollectionSongsFresh(result)
        )
        if (fetched.isNotEmpty()) {
            collectionSongsCache[collectionCacheKey(result)] = fetched
        }
        prefetchFirstCollectionSong(result, fetched)
        return fetched
    }

    /** Primera canción de álbum/artista pre-resuelta al
     *  abrir el detalle: es la probable al tocar Play.
     *  prefetchVisibleSongs ya corta en datos móviles con
     *  ahorro y usa el formato guardado. */
    private fun prefetchFirstCollectionSong(
        result: OnlineCollectionResult,
        songs: List<YTResult>
    ) {
        if (result.kind != OnlineCollectionKind.ALBUM &&
            result.kind != OnlineCollectionKind.ARTIST
        ) {
            return
        }
        songs.firstOrNull()?.let { first ->
            prefetchVisibleSongs(listOf(first))
        }
    }

    /**
     * Dentro de un álbum, cada canción hereda el título de ese
     * álbum si no trae el suyo: descargar una suelta desde el
     * detalle ya no la deja sin álbum. Una playlist NO hereda
     * (no es un álbum) y un artista tampoco.
     */
    private fun inheritCollectionAlbum(
        result: OnlineCollectionResult,
        songs: List<YTResult>
    ): List<YTResult> {
        if (result.kind != OnlineCollectionKind.ALBUM) return songs
        val albumTitle = result.title.trim()
        if (albumTitle.isBlank()) return songs
        return songs.map { song ->
            if (song.album.isNullOrBlank()) {
                song.copy(album = albumTitle, isCatalogSong = true)
            } else {
                song
            }
        }
    }

    private suspend fun fetchCollectionSongsFresh(result: OnlineCollectionResult): List<YTResult> =
        withContext(Dispatchers.IO) {
            try {
                noteInteractiveIntent()
                val service: StreamingService =
                    NewPipe.getService("YouTube")
                rememberCollectionYear(result, result.year)
                withFeedOperation(
                    priority =
                        NewPipeRequestPriority.INTERACTIVE,
                    label = "coleccion/canciones",
                    generation = interactiveFeedGeneration,
                    deadlineMs = 25_000L
                ) {
                if (result.kind == OnlineCollectionKind.ARTIST) {
                    searchSongsHybrid(service, result.title)
                } else if (result.url.contains("/browse/MPREb")) {
                    // Álbum InnerTube sin playlist OLAK: sus canciones
                    // salen del browse de YouTube Music, y el año real
                    // del header de ese mismo browse (sin petición extra).
                    val browseId = result.url.substringAfterLast("/")
                    val (songs, browseYear) = runCatching {
                        InnerTubeSearch.browseAlbumSongsWithYear(browseId)
                    }.getOrDefault(emptyList<YTResult>() to null)
                    rememberCollectionYear(result, browseYear)
                    songs.ifEmpty {
                        val info = PlaylistInfo.getInfo(service, result.url)
                        rememberCollectionYear(
                            result,
                            extractUnambiguousYear(info.description?.content)
                        )
                        info.relatedItems
                            .filterIsInstance<StreamInfoItem>()
                            .mapNotNull { mapSongItem(it) }
                    }
                } else {
                    val info = PlaylistInfo.getInfo(service, result.url)
                    // Año real si la descripción de la lista lo da
                    // como año suelto (y sin ambigüedad); si no, no consta.
                    rememberCollectionYear(
                        result,
                        extractUnambiguousYear(info.description?.content)
                    )
                    info.relatedItems
                        .filterIsInstance<StreamInfoItem>()
                        .mapNotNull { mapSongItem(it) }
                }
                }.first
            } catch (e: Exception) {
                android.util.Log.e("YouTubeManager", "Error cargando colección: ${e.message}")
                emptyList()
            }
            // Una playlist puede traer el mismo video dos veces:
            // al registrarse sería el mismo Song y la lista del
            // detalle crashearía por clave repetida.
        }.distinctBy { it.videoId }

    private fun extractVideoId(url: String?): String {
        if (url == null) return ""
        // Formato: https://www.youtube.com/watch?v=VIDEO_ID
        val regex = "[?&]v=([^&]+)".toRegex()
        return regex.find(url)?.groupValues?.get(1) ?: url.substringAfterLast("/")
    }

    /** Estado de una descarga por colección (álbum o playlist). */
    data class CollectionDownload(
        val key: String,
        val title: String,
        val total: Int,
        val completed: Int = 0,
        val activeVideoId: String? = null,
        /** Interrumpida (fallo, cancelación o cierre de la app):
         *  queda en el centro con Reanudar / Cancelar. */
        val interrupted: Boolean = false,
        val kind: OnlineCollectionKind = OnlineCollectionKind.PLAYLIST,
        val coverUrl: String? = null,
        /** Calidad elegida para esta descarga (null = la general). */
        val quality: String? = null,
        /** El proceso murió con la colección en curso:
         *  se reanuda sola al abrir Descargas. Una
         *  cancelación del usuario nunca auto-reanuda. */
        val autoResume: Boolean = false
    ) {
        val fraction: Float
            get() = if (total > 0) completed.toFloat() / total else 0f
    }

    private val _collectionDownloads =
        MutableStateFlow<Map<String, CollectionDownload>>(emptyMap())
    val collectionDownloads: StateFlow<Map<String, CollectionDownload>> =
        _collectionDownloads.asStateFlow()

    /**
     * Trabajo de colección guardado en disco: es la fuente de verdad
     * para reanudar tras un fallo, una cancelación o el cierre de la
     * app. [results] es la lista del trabajo y [doneIds] lo ya
     * bajado, que al reanudar no se repite.
     */
    private data class CollectionJob(
        val key: String,
        val title: String,
        val kind: OnlineCollectionKind,
        val coverUrl: String?,
        var quality: String?,
        val results: List<YTResult>,
        val doneIds: MutableSet<String> = mutableSetOf(),
        var interrupted: Boolean = false,
        var activeVideoId: String? = null,
        var autoResume: Boolean = false
    )

    private val collectionJobs = LinkedHashMap<String, CollectionJob>()
    private var collectionJobsLoaded = false
    private val collectionJobsLock = Any()

    private fun collectionJobsFile(): File =
        File(context.filesDir, "collection_downloads.json")

    private fun publishCollectionJob(job: CollectionJob) {
        _collectionDownloads.value = _collectionDownloads.value + (job.key to
            CollectionDownload(
                key = job.key,
                title = job.title,
                total = job.results.size,
                completed = job.doneIds.size,
                activeVideoId = job.activeVideoId,
                interrupted = job.interrupted,
                kind = job.kind,
                coverUrl = job.coverUrl,
                quality = job.quality,
                autoResume = job.autoResume
            ))
    }

    /** Guarda todos los trabajos en disco (escritura atómica). */
    private fun saveCollectionJobs() {
        synchronized(collectionJobsLock) {
            runCatching {
                val array = JSONArray()
                collectionJobs.values.forEach { job ->
                    val songs = JSONArray()
                    job.results.forEach { r ->
                        songs.put(JSONObject().apply {
                            put("videoId", r.videoId)
                            put("title", r.title)
                            put("artist", r.artist)
                            put("durationSec", r.durationSec)
                            put("thumbnailUrl", r.thumbnailUrl ?: JSONObject.NULL)
                            put(
                                "thumbnailLargeUrl",
                                r.thumbnailLargeUrl ?: JSONObject.NULL
                            )
                            put("album", r.album ?: JSONObject.NULL)
                            put(
                                "channelName",
                                r.channelName ?: JSONObject.NULL
                            )
                            put("rawTitle", r.rawTitle ?: JSONObject.NULL)
                            put("isCatalogSong", r.isCatalogSong)
                        })
                    }
                    array.put(JSONObject().apply {
                        put("key", job.key)
                        put("title", job.title)
                        put("kind", job.kind.name)
                        put("coverUrl", job.coverUrl ?: JSONObject.NULL)
                        put("quality", job.quality ?: JSONObject.NULL)
                        put("results", songs)
                        put("doneIds", JSONArray(job.doneIds.toList()))
                        put("interrupted", job.interrupted)
                    })
                }
                val file = collectionJobsFile()
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.writeText(array.toString())
                if (!tmp.renameTo(file)) {
                    file.writeText(array.toString())
                    tmp.delete()
                }
            }
        }
    }

    /**
     * Carga los trabajos guardados: al abrir la app reaparecen en el
     * centro de descargas como interrumpidos, listos para reanudar.
     * Se llama al crear la pantalla de Descargas (y al empezar o
     * reanudar cualquier colección); una sola vez por instancia.
     */
    fun refreshCollectionJobs() {
        synchronized(collectionJobsLock) {
            if (collectionJobsLoaded) return
            collectionJobsLoaded = true
        }
        runCatching {
            val file = collectionJobsFile()
            if (!file.exists()) return
            val array = JSONArray(file.readText())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val songsArray = obj.optJSONArray("results") ?: continue
                val results = ArrayList<YTResult>()
                for (j in 0 until songsArray.length()) {
                    val s = songsArray.optJSONObject(j) ?: continue
                    val videoId = s.optString("videoId")
                    if (videoId.isBlank()) continue
                    results += YTResult(
                        videoId = videoId,
                        title = s.optString("title"),
                        artist = s.optString("artist"),
                        durationSec = s.optLong("durationSec"),
                        thumbnailUrl = s.optString("thumbnailUrl")
                            .takeIf { it.isNotBlank() && it != "null" },
                        thumbnailLargeUrl = s.optString("thumbnailLargeUrl")
                            .takeIf { it.isNotBlank() && it != "null" },
                        album = s.optString("album")
                            .takeIf { it.isNotBlank() && it != "null" },
                        channelName = s.optString("channelName")
                            .takeIf { it.isNotBlank() && it != "null" },
                        rawTitle = s.optString("rawTitle")
                            .takeIf { it.isNotBlank() && it != "null" },
                        isCatalogSong = s.optBoolean("isCatalogSong")
                    )
                }
                if (results.isEmpty()) continue
                val done = mutableSetOf<String>()
                val doneArray = obj.optJSONArray("doneIds")
                if (doneArray != null) {
                    for (j in 0 until doneArray.length()) {
                        doneArray.optString(j).takeIf { it.isNotBlank() }
                            ?.let { done += it }
                    }
                }
                // Solo cuentan como hechas las del propio trabajo.
                done.retainAll(results.map { it.videoId }.toSet())
                if (done.size >= results.size) continue
                val job = CollectionJob(
                    key = obj.optString("key"),
                    title = obj.optString("title"),
                    kind = runCatching {
                        OnlineCollectionKind.valueOf(obj.optString("kind"))
                    }.getOrDefault(OnlineCollectionKind.PLAYLIST),
                    coverUrl = obj.optString("coverUrl")
                        .takeIf { it.isNotBlank() && it != "null" },
                    quality = obj.optString("quality")
                        .takeIf { it.isNotBlank() && it != "null" },
                    results = results,
                    doneIds = done,
                    interrupted = true,
                    // En disco no constaba interrumpida: el
                    // proceso murió en curso y se reanuda
                    // sola. Si Dahel la canceló, consta y
                    // espera su Reanudar manual.
                    autoResume = !obj.optBoolean(
                        "interrupted", false
                    )
                )
                if (job.key.isBlank()) continue
                synchronized(collectionJobsLock) {
                    if (!collectionJobs.containsKey(job.key)) {
                        collectionJobs[job.key] = job
                    }
                }
                collectionJobs[job.key]?.let { publishCollectionJob(it) }
            }
        }
    }

    /** Canciones del trabajo (para numerar pistas al reanudar). */
    fun collectionResults(key: String): List<YTResult> {
        refreshCollectionJobs()
        return synchronized(collectionJobsLock) {
            collectionJobs[key]?.results ?: emptyList()
        }
    }

    /**
     * Descarga una colección completa en orden, una canción
     * tras otra, reusando la descarga individual (progreso,
     * notificación y cancelación por canción ya existen).
     * El trabajo se guarda en disco al empezar: si falla, se
     * cancela o la app se cierra, queda interrumpido en el
     * centro de descargas para reanudarlo.
     */
    fun downloadCollection(
        key: String,
        title: String,
        results: List<YTResult>,
        kind: OnlineCollectionKind = OnlineCollectionKind.PLAYLIST,
        coverUrl: String? = null,
        alreadyDownloaded: Set<String> = emptySet(),
        quality: String? = null,
        onCollectionComplete: () -> Unit = {},
        onSongComplete: (YTResult, String?, Long, Boolean) -> Unit
    ) {
        refreshCollectionJobs()
        val existing = synchronized(collectionJobsLock) { collectionJobs[key] }
        if (existing != null) {
            // Ya hay un trabajo de esta colección: si está en curso no
            // se duplica; si quedó interrumpido, esto lo reanuda (con
            // la calidad recién elegida si la hay).
            if (!existing.interrupted || existing.activeVideoId != null) return
            if (quality != null) existing.quality = quality
            resumeCollection(key, onCollectionComplete, onSongComplete)
            return
        }
        val pending = results.filter {
            it.videoId !in _downloaded.value &&
                it.videoId !in alreadyDownloaded
        }
        if (pending.isEmpty()) return
        val job = CollectionJob(
            key = key,
            title = title,
            kind = kind,
            coverUrl = coverUrl,
            quality = quality,
            results = pending
        )
        synchronized(collectionJobsLock) { collectionJobs[key] = job }
        saveCollectionJobs()
        publishCollectionJob(job)
        runCollection(job, results, onCollectionComplete, onSongComplete)
    }

    /** Reanuda un trabajo interrumpido: sigue con lo que falta. */
    fun resumeCollection(
        key: String,
        onCollectionComplete: () -> Unit = {},
        onSongComplete: (YTResult, String?, Long, Boolean) -> Unit
    ) {
        refreshCollectionJobs()
        val job = synchronized(collectionJobsLock) { collectionJobs[key] }
            ?: return
        if (!job.interrupted || job.activeVideoId != null) return
        job.interrupted = false
        job.autoResume = false
        saveCollectionJobs()
        publishCollectionJob(job)
        runCollection(job, job.results, onCollectionComplete, onSongComplete)
    }

    /**
     * Cancela la colección en curso: la canción activa se para y el
     * trabajo queda interrumpido en el centro, no desaparece.
     */
    fun cancelCollection(key: String) {
        refreshCollectionJobs()
        val job = synchronized(collectionJobsLock) { collectionJobs[key] }
            ?: return
        job.interrupted = true
        job.autoResume = false
        saveCollectionJobs()
        publishCollectionJob(job)
        job.activeVideoId?.let { cancelDownload(it) }
    }

    /** Cancelar definitivo: el trabajo sale del centro y del disco. */
    fun discardCollection(key: String) {
        refreshCollectionJobs()
        val job = synchronized(collectionJobsLock) {
            collectionJobs.remove(key)
        } ?: return
        _collectionDownloads.value = _collectionDownloads.value - key
        saveCollectionJobs()
        job.activeVideoId?.let { cancelDownload(it) }
    }

    private fun runCollection(
        job: CollectionJob,
        fullResults: List<YTResult>,
        onCollectionComplete: () -> Unit,
        onSongComplete: (YTResult, String?, Long, Boolean) -> Unit
    ) {
        // Solo un álbum da su nombre a las canciones: una playlist
        // no es un álbum (su agrupación es el registro de playlist).
        val albumName = if (job.kind == OnlineCollectionKind.ALBUM) {
            job.title
        } else null
        // La portada del álbum se baja UNA vez y se reusa en todas
        // las canciones (también queda guardada en local; al
        // reanudar se lee de ahí sin gastar red).
        var albumCoverFetched = false
        var albumCover: Pair<ByteArray, String>? = null
        val albumCoverProvider: (suspend () -> Pair<ByteArray, String>?)? =
            if (albumName != null && !job.coverUrl.isNullOrBlank()) {
                {
                    if (!albumCoverFetched) {
                        albumCoverFetched = true
                        val local = albumArtFile(job.key)
                        albumCover = if (local.exists() && local.length() > 0L) {
                            runCatching {
                                local.readBytes() to "image/jpeg"
                            }.getOrNull()
                        } else {
                            // Una sola bajada para todo el álbum, en
                            // alta (1024) salvo ahorro de datos activo.
                            downloadThumbnail(
                                downloadCoverUrl(
                                    job.coverUrl,
                                    com.aural.player.data.DataSaverGate
                                        .active(context)
                                )
                            )?.also { (bytes, _) ->
                                runCatching {
                                    local.parentFile?.mkdirs()
                                    local.writeBytes(bytes)
                                }
                            }
                        }
                    }
                    albumCover
                }
            } else null
        val downloadedIds = mutableMapOf<String, Long>()
        fun interrupt() {
            job.interrupted = true
            job.activeVideoId = null
            saveCollectionJobs()
            // Si el trabajo se descartó mientras tanto, no resucita.
            if (synchronized(collectionJobsLock) {
                    collectionJobs[job.key] === job
                }
            ) {
                publishCollectionJob(job)
            }
        }
        fun next() {
            if (synchronized(collectionJobsLock) {
                    collectionJobs[job.key] !== job
                }
            ) return
            if (job.interrupted) {
                interrupt()
                return
            }
            val result = job.results.firstOrNull { it.videoId !in job.doneIds }
            if (result == null) {
                // Completada: sale del centro y se borra el registro.
                synchronized(collectionJobsLock) {
                    if (collectionJobs[job.key] === job) {
                        collectionJobs.remove(job.key)
                    }
                }
                _collectionDownloads.value = _collectionDownloads.value - job.key
                saveCollectionJobs()
                if (albumName != null) {
                    // Renumerar todo el álbum según el orden actual
                    // de la colección: si el orden online cambió
                    // entre descargas, no quedan pistas mezcladas.
                    scope.launch {
                        renumberAlbumTracks(albumName, fullResults, downloadedIds)
                        onCollectionComplete()
                    }
                } else {
                    onCollectionComplete()
                }
                return
            }
            if (result.videoId in _downloaded.value) {
                job.doneIds += result.videoId
                saveCollectionJobs()
                publishCollectionJob(job)
                next()
                return
            }
            if (result.videoId in _downloading.value) {
                // Esa canción ya se está bajando por su cuenta: no se
                // cuenta como hecha ni se salta; el trabajo queda
                // interrumpido para reanudarlo después.
                interrupt()
                return
            }
            job.activeVideoId = result.videoId
            publishCollectionJob(job)
            // El número de pista es la posición en la colección
            // completa: el álbum queda en su orden, no alfabético.
            val trackNumber = if (job.kind == OnlineCollectionKind.ALBUM) {
                val pos = fullResults.indexOfFirst {
                    it.videoId == result.videoId
                }
                if (pos >= 0) pos + 1 else job.results.indexOf(result) + 1
            } else 0
            downloadInternal(
                result, albumName, albumCoverProvider, trackNumber,
                job.quality, deletePartialOnCancel = false
            ) { fileName, mediaId, tagsEmbedded, effectiveAlbum,
                _, _ ->
                if (synchronized(collectionJobsLock) {
                        collectionJobs[job.key] !== job
                    }
                ) return@downloadInternal
                job.activeVideoId = null
                // El álbum rescatado vuelve a la biblioteca en
                // memoria, no solo al archivo: sin esto la
                // canción entraba con álbum vacío hasta rescan.
                val effectiveResult = if (
                    !effectiveAlbum.isNullOrBlank()
                ) {
                    result.copy(album = effectiveAlbum)
                } else {
                    result
                }
                if (fileName != null && mediaId > 0L) {
                    downloadedIds[result.videoId] = mediaId
                    job.doneIds += result.videoId
                    saveCollectionJobs()
                    onSongComplete(
                        effectiveResult, fileName, mediaId, tagsEmbedded
                    )
                    publishCollectionJob(job)
                    next()
                } else {
                    // Fallo de red o cancelación: el trabajo NO
                    // desaparece ni sigue a la siguiente; queda
                    // interrumpido con Reanudar / Cancelar.
                    onSongComplete(
                        effectiveResult, fileName, mediaId, tagsEmbedded
                    )
                    interrupt()
                }
            }
        }
        next()
    }

    /** Deja los números de pista del álbum según el orden de la
     *  colección, también para las canciones bajadas antes. */
    private fun renumberAlbumTracks(
        albumName: String,
        results: List<YTResult>,
        knownIds: Map<String, Long>
    ) {
        runCatching {
            val byTitleArtist = mutableMapOf<String, Long>()
            context.contentResolver.query(
                android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(
                    android.provider.MediaStore.Audio.Media._ID,
                    android.provider.MediaStore.Audio.Media.TITLE,
                    android.provider.MediaStore.Audio.Media.ARTIST
                ),
                "${android.provider.MediaStore.Audio.Media.ALBUM} = ?",
                arrayOf(albumName),
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val key = (cursor.getString(1)?.trim()?.lowercase() ?: "") +
                        "|" + (cursor.getString(2)?.trim()?.lowercase() ?: "")
                    byTitleArtist.putIfAbsent(key, cursor.getLong(0))
                }
            }
            results.forEachIndexed { index, result ->
                val key = result.title.trim().lowercase() + "|" +
                    result.artist.trim().lowercase()
                val mediaId = knownIds[result.videoId]
                    ?: byTitleArtist[key] ?: return@forEachIndexed
                val uri = android.content.ContentUris.withAppendedId(
                    android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    mediaId
                )
                val values = android.content.ContentValues().apply {
                    put(
                        android.provider.MediaStore.Audio.Media.TRACK,
                        index + 1
                    )
                }
                runCatching { context.contentResolver.update(uri, values, null, null) }
            }
        }
    }

    /** Portada local del álbum descargado (una por colección). */
    fun albumArtFile(key: String): File {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return File(context.filesDir, "album_art/$hex/cover.jpg")
    }


    /** Álbum rescatado con certeza y su portada, si la hay. */
    data class AlbumRescue(
        val album: String,
        val coverUrl: String? = null
    )

    private fun isUsableAlbumName(album: String?): Boolean {
        val clean = album?.trim().orEmpty()
        if (clean.isBlank()) return false
        val normalized = normalizeSignal(clean)
        return normalized !in setOf(
            "artista misterioso", "album desconocido",
            "sin album", "<unknown>", "<unknown album>",
            "unknown album"
        )
    }

    /**
     * Rescate escalonado del álbum, solo con señal fuerte
     * (decisión de Dahel 2026-12-05: sin álbum conocido NO se
     * inventa; vacío honesto antes que álbum equivocado):
     * 1) el mismo video en el catálogo de canciones;
     * 2) un álbum del catálogo que contiene ese videoId
     *    (certeza alta: se comprueba pista a pista, máximo
     *    4 álbumes para no gastar datos);
     * 3) iTunes con título y artista exactos (y duración a
     *    ±4 s cuando se conoce) y una sola colección posible
     *    tras descartar single/compilado/directo si hay otra;
     *    si quedan varias, no se elige: vacío. Un single es
     *    dato real: su álbum es el single.
     * Corre en IO (búsquedas de red); quien llama ya está en
     * una corrutina de descarga o de reparación opt-in.
     */
    suspend fun rescueAlbum(result: YTResult): AlbumRescue? {
        val artist = result.artist.trim()
        val title = result.title.trim()
        if (title.isBlank()) return null
        val artistUsable = artist.isNotBlank() &&
            normalizeSignal(artist) !in setOf(
                "artista misterioso", "artista desconocido",
                "<unknown>", "<unknown artist>"
            )
        // 1) Mismo video en catálogo.
        if (artistUsable) {
            val catalogMatch = runCatching {
                InnerTubeSearch.searchSongs("$artist $title")
                    .firstOrNull { it.videoId == result.videoId }
            }.getOrNull()
            if (catalogMatch != null &&
                isUsableAlbumName(catalogMatch.album)
            ) {
                return AlbumRescue(
                    album = catalogMatch.album!!.trim(),
                    coverUrl = catalogMatch.thumbnailLargeUrl
                        ?: catalogMatch.thumbnailUrl
                )
            }
            // 2) Álbum del catálogo que contiene el video.
            val albums = runCatching {
                InnerTubeSearch.searchAlbums("$artist $title")
            }.getOrDefault(emptyList()).take(4)
            for (album in albums) {
                if (!isUsableAlbumName(album.title)) continue
                val songs = runCatching {
                    fetchCollectionSongs(album)
                }.getOrDefault(emptyList())
                if (songs.any { it.videoId == result.videoId }) {
                    return AlbumRescue(
                        album = album.title.trim(),
                        coverUrl = album.thumbnailLargeUrl
                            ?: album.thumbnailUrl
                    )
                }
            }
        }
        // 3) iTunes, mejor esfuerzo con señal fuerte.
        if (!artistUsable) return null
        val itunes = runCatching {
            CoverArtClient.search(artist, title)
        }.getOrDefault(emptyList())
        if (itunes.isEmpty()) return null
        val primaryArtist = normalizeSignal(
            artist.split(",", "&").first()
                .substringBefore(" feat").substringBefore(" ft.")
                .trim()
        )
        val exact = itunes.filter { item ->
            val titleOk = normalizeSignal(item.trackName) ==
                normalizeSignal(title)
            val itemArtist = normalizeSignal(item.artistName)
            val artistOk = itemArtist == normalizeSignal(artist) ||
                itemArtist == primaryArtist ||
                itemArtist.startsWith(primaryArtist + " ")
            val durationOk = result.durationSec <= 0L ||
                item.trackTimeMillis <= 0L ||
                kotlin.math.abs(
                    item.trackTimeMillis - result.durationSec * 1000L
                ) <= 4_000L
            titleOk && artistOk && durationOk &&
                isUsableAlbumName(item.collectionName)
        }
        if (exact.isEmpty()) return null
        val collections = exact
            .distinctBy { normalizeSignal(it.collectionName) }
        val chosen = if (collections.size == 1) {
            collections.first()
        } else {
            val filtered = collections.filter { item ->
                val name = normalizeSignal(item.collectionName)
                val isSingleOrEp = name.endsWith(" - single") ||
                    name.endsWith(" - ep") ||
                    name == normalizeSignal(title)
                val isCompilation = listOf(
                    "greatest hits", "compilation", "recopilatorio",
                    "karaoke", "tribute", "en vivo"
                ).any { name.contains(it) } ||
                    name.endsWith(" live") ||
                    name.contains(" (live")
                !isSingleOrEp && !isCompilation
            }
            if (filtered.size == 1) filtered.first() else null
        } ?: return null
        return AlbumRescue(
            album = chosen.collectionName.trim(),
            coverUrl = chosen.artworkUrl.takeIf { it.isNotBlank() }
        )
    }

    /**
     * Trabajo de descarga individual guardado en disco: la
     * intención explícita de Dahel sobrevive al cierre del
     * proceso. Un fallo transitorio nunca lo mata: el
     * supervisor reintenta con backoff; solo un fallo
     * permanente lo deja «esperando acción», y el reintento
     * manual siempre busca un enlace fresco.
     */
    private data class PersistentDownloadJob(
        val result: YTResult,
        val albumName: String?,
        val trackNumber: Int,
        val quality: String?,
        var attempt: Int = 0,
        var waitingAction: Boolean = false,
        var lastError: String = ""
    )

    private val persistentDownloads =
        LinkedHashMap<String, PersistentDownloadJob>()
    private val persistentDownloadsLock = Any()
    private var persistentDownloadsLoaded = false

    /** Descargas terminadas sin entregar a la biblioteca
     *  (reanudadas al abrir, sin pantalla que reciba el
     *  callback): Descargas las recoge al abrirse. */
    data class PendingDownloadCompletion(
        val fileName: String,
        val mediaId: Long,
        val result: YTResult,
        val tagsEmbedded: Boolean
    )

    private val pendingCompletions =
        mutableListOf<PendingDownloadCompletion>()

    private fun persistentDownloadsFile(): File =
        File(context.filesDir, "song_downloads.json")

    private fun resultToJson(r: YTResult): JSONObject =
        JSONObject().apply {
            put("videoId", r.videoId)
            put("title", r.title)
            put("artist", r.artist)
            put("durationSec", r.durationSec)
            put("thumbnailUrl", r.thumbnailUrl ?: JSONObject.NULL)
            put(
                "thumbnailLargeUrl",
                r.thumbnailLargeUrl ?: JSONObject.NULL
            )
            put("album", r.album ?: JSONObject.NULL)
            put("channelName", r.channelName ?: JSONObject.NULL)
            put("rawTitle", r.rawTitle ?: JSONObject.NULL)
            put("isCatalogSong", r.isCatalogSong)
        }

    private fun resultFromJson(s: JSONObject): YTResult? {
        val videoId = s.optString("videoId")
        if (videoId.isBlank()) return null
        fun nullable(key: String): String? =
            if (s.isNull(key)) null else s.optString(key)
                .takeIf { it.isNotBlank() }
        return YTResult(
            videoId = videoId,
            title = s.optString("title"),
            artist = s.optString("artist"),
            durationSec = s.optLong("durationSec"),
            thumbnailUrl = nullable("thumbnailUrl"),
            thumbnailLargeUrl = nullable("thumbnailLargeUrl"),
            album = nullable("album"),
            channelName = nullable("channelName"),
            rawTitle = nullable("rawTitle"),
            isCatalogSong = s.optBoolean("isCatalogSong")
        )
    }

    private fun savePersistentDownloads() {
        synchronized(persistentDownloadsLock) {
            runCatching {
                val jobs = JSONArray()
                persistentDownloads.values.forEach { job ->
                    jobs.put(JSONObject().apply {
                        put("result", resultToJson(job.result))
                        put(
                            "albumName",
                            job.albumName ?: JSONObject.NULL
                        )
                        put("trackNumber", job.trackNumber)
                        put("quality", job.quality ?: JSONObject.NULL)
                        put("attempt", job.attempt)
                        put("waitingAction", job.waitingAction)
                        put("lastError", job.lastError)
                    })
                }
                val done = JSONArray()
                pendingCompletions.forEach { c ->
                    done.put(JSONObject().apply {
                        put("fileName", c.fileName)
                        put("mediaId", c.mediaId)
                        put("result", resultToJson(c.result))
                        put("tagsEmbedded", c.tagsEmbedded)
                    })
                }
                val root = JSONObject().apply {
                    put("jobs", jobs)
                    put("pendingCompletions", done)
                }
                val file = persistentDownloadsFile()
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.writeText(root.toString())
                if (!tmp.renameTo(file)) {
                    file.writeText(root.toString())
                    tmp.delete()
                }
            }
        }
    }

    private fun loadPersistentDownloads() {
        synchronized(persistentDownloadsLock) {
            if (persistentDownloadsLoaded) return
            persistentDownloadsLoaded = true
        }
        runCatching {
            val file = persistentDownloadsFile()
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            val jobs = root.optJSONArray("jobs") ?: JSONArray()
            for (i in 0 until jobs.length()) {
                val obj = jobs.optJSONObject(i) ?: continue
                val result = obj.optJSONObject("result")
                    ?.let { resultFromJson(it) } ?: continue
                fun nullable(key: String): String? =
                    if (obj.isNull(key)) null else obj
                        .optString(key).takeIf { it.isNotBlank() }
                synchronized(persistentDownloadsLock) {
                    persistentDownloads[result.videoId] =
                        PersistentDownloadJob(
                            result = result,
                            albumName = nullable("albumName"),
                            trackNumber = obj.optInt("trackNumber"),
                            quality = nullable("quality"),
                            attempt = obj.optInt("attempt"),
                            waitingAction =
                                obj.optBoolean("waitingAction"),
                            lastError = obj.optString("lastError")
                        )
                }
            }
            val done = root.optJSONArray("pendingCompletions")
                ?: JSONArray()
            for (i in 0 until done.length()) {
                val obj = done.optJSONObject(i) ?: continue
                val result = obj.optJSONObject("result")
                    ?.let { resultFromJson(it) } ?: continue
                synchronized(persistentDownloadsLock) {
                    pendingCompletions += PendingDownloadCompletion(
                        fileName = obj.optString("fileName"),
                        mediaId = obj.optLong("mediaId"),
                        result = result,
                        tagsEmbedded =
                            obj.optBoolean("tagsEmbedded")
                    )
                }
            }
        }
    }

    private fun removePersistentDownload(videoId: String) {
        loadPersistentDownloads()
        val removed = synchronized(persistentDownloadsLock) {
            persistentDownloads.remove(videoId) != null
        }
        if (removed) savePersistentDownloads()
    }

    /** Recoge las descargas terminadas sin entregar. */
    fun drainPendingDownloadCompletions():
        List<PendingDownloadCompletion> {
        loadPersistentDownloads()
        val drained = synchronized(persistentDownloadsLock) {
            val copy = pendingCompletions.toList()
            pendingCompletions.clear()
            copy
        }
        if (drained.isNotEmpty()) savePersistentDownloads()
        return drained
    }

    /** Reanuda al abrir la app lo que quedó en curso; lo
     *  que espera acción se publica visible, sin gastar red
     *  hasta que Dahel reintente. */
    private fun resumePersistentDownloads() {
        loadPersistentDownloads()
        val jobs = synchronized(persistentDownloadsLock) {
            persistentDownloads.values.toList()
        }
        jobs.forEach { job ->
            if (job.waitingAction) {
                publishWaitingDownload(job)
            } else {
                startPersistentDownload(job, null)
            }
        }
    }

    private fun publishWaitingDownload(
        job: PersistentDownloadJob
    ) {
        val videoId = job.result.videoId
        _downloading.value = _downloading.value + videoId
        _details.value = _details.value + (videoId to
            com.aural.player.data.ActiveDownload(
                key = videoId,
                title = "${job.result.artist} - ${job.result.title}",
                status = "Esperando acción: ${job.lastError}",
                attempt = job.attempt,
                waitingAction = true
            ))
    }

    /** Reintento manual de un trabajo en espera: camino
     *  fresco (candidatas invalidadas + extracción nueva). */
    private fun retryWaitingDownload(videoId: String) {
        loadPersistentDownloads()
        val job = synchronized(persistentDownloadsLock) {
            persistentDownloads[videoId]
        } ?: return
        if (!job.waitingAction) return
        job.waitingAction = false
        job.lastError = ""
        savePersistentDownloads()
        _downloading.value = _downloading.value - videoId
        _details.value = _details.value - videoId
        startPersistentDownload(job, null)
    }

    private fun startPersistentDownload(
        job: PersistentDownloadJob,
        onComplete: ((
            fileName: String?, mediaId: Long,
            tagsEmbedded: Boolean, effectiveAlbum: String?
        ) -> Unit)?
    ) {
        downloadInternal(
            job.result, job.albumName, null, job.trackNumber,
            job.quality, startAttempt = job.attempt
        ) { fileName, mediaId, tagsEmbedded, effectiveAlbum,
            cancelled, waitingAction ->
            when {
                fileName != null && mediaId > 0L -> {
                    removePersistentDownload(job.result.videoId)
                    markDownloaded(job.result.videoId, fileName)
                    if (onComplete == null) {
                        synchronized(persistentDownloadsLock) {
                            pendingCompletions +=
                                PendingDownloadCompletion(
                                    fileName, mediaId,
                                    if (!effectiveAlbum
                                            .isNullOrBlank()
                                    ) {
                                        job.result.copy(
                                            album = effectiveAlbum
                                        )
                                    } else {
                                        job.result
                                    },
                                    tagsEmbedded
                                )
                        }
                        savePersistentDownloads()
                    }
                }
                cancelled -> {
                    // cancelDownload ya quitó el trabajo; si
                    // la cancelación vino de otro camino, el
                    // trabajo no resucita.
                    removePersistentDownload(job.result.videoId)
                }
                waitingAction -> {
                    job.waitingAction = true
                    savePersistentDownloads()
                    publishWaitingDownload(job)
                }
            }
            onComplete?.invoke(
                fileName, mediaId, tagsEmbedded, effectiveAlbum
            )
        }
    }

    /**
     * Descarga una canción. [qualityOverride] ("data_saver"/"quality")
     * vale solo para esta descarga; null = el ajuste general, que
     * nunca se modifica desde aquí.
     */
    fun download(
        result: YTResult,
        albumName: String? = null,
        albumCoverProvider: (suspend () -> Pair<ByteArray, String>?)? = null,
        trackNumber: Int = 0,
        qualityOverride: String? = null,
        onComplete: (
            fileName: String?, mediaId: Long,
            tagsEmbedded: Boolean, effectiveAlbum: String?
        ) -> Unit
    ) {
        loadPersistentDownloads()
        val existing = synchronized(persistentDownloadsLock) {
            persistentDownloads[result.videoId]
        }
        if (existing != null && !existing.waitingAction &&
            result.videoId in _downloading.value
        ) {
            // Ya se está descargando: no se duplica ni se
            // pierde la intención; el trabajo persistente
            // sigue hasta terminar.
            return
        }
        val job = PersistentDownloadJob(
            result = result,
            albumName = albumName,
            trackNumber = trackNumber,
            quality = qualityOverride,
            attempt = existing?.attempt ?: 0
        )
        synchronized(persistentDownloadsLock) {
            persistentDownloads[result.videoId] = job
        }
        savePersistentDownloads()
        if (albumCoverProvider == null) {
            startPersistentDownload(job, onComplete)
        } else {
            // Con portada de álbum en memoria (colección
            // individual): mismo supervisor, y el trabajo
            // persistente cubre el reinicio sin portada.
            downloadInternal(
                result, albumName, albumCoverProvider,
                trackNumber, qualityOverride,
                startAttempt = job.attempt
            ) { fileName, mediaId, tagsEmbedded,
                effectiveAlbum, cancelled, waitingAction ->
                when {
                    fileName != null && mediaId > 0L ->
                        removePersistentDownload(result.videoId)
                    cancelled ->
                        removePersistentDownload(result.videoId)
                    waitingAction -> {
                        job.waitingAction = true
                        savePersistentDownloads()
                        publishWaitingDownload(job)
                    }
                }
                onComplete(
                    fileName, mediaId, tagsEmbedded,
                    effectiveAlbum
                )
            }
        }
    }

    /** Fallo de descarga con fase y HTTP reales: nunca se
     *  traga como un -1 genérico que impida reintentar
     *  con otra candidata o extracción fresca. */
    private class DownloadFailure(
        message: String,
        val phase: String,
        val httpCode: Int? = null,
        val bytesDownloaded: Long = 0L,
        cause: Throwable? = null,
        /** Permanente: no se finge éxito ni se martilla;
         *  queda esperando acción, reintento manual fresco. */
        val permanent: Boolean = false,
        val retryAfterMs: Long? = null
    ) : java.io.IOException(message, cause)

    private fun hasDownloadNetwork(): Boolean = runCatching {
        val cm = context.getSystemService(
            android.content.Context.CONNECTIVITY_SERVICE
        ) as? android.net.ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network)
            ?: return false
        caps.hasCapability(
            android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
        )
    }.getOrDefault(true)

    private fun downloadInternal(
        result: YTResult,
        albumName: String? = null,
        albumCoverProvider: (suspend () -> Pair<ByteArray, String>?)? = null,
        trackNumber: Int = 0,
        qualityOverride: String? = null,
        startAttempt: Int = 0,
        deletePartialOnCancel: Boolean = true,
        onComplete: (
            fileName: String?, mediaId: Long,
            tagsEmbedded: Boolean, effectiveAlbum: String?,
            cancelled: Boolean, waitingAction: Boolean
        ) -> Unit
    ) {
        if (_downloading.value.contains(result.videoId)) {
            onComplete(null, -1L, false, null, false, false)
            return
        }
        var effectiveAlbum = albumName
            ?: result.album?.takeIf { it.isNotBlank() }
        _downloading.value = _downloading.value + result.videoId
        _progress.value = _progress.value + (result.videoId to 0f)
        val initialDetail = com.aural.player.data.ActiveDownload(
            key = result.videoId,
            title = "${result.artist} - ${result.title}"
        )
        _details.value = _details.value + (result.videoId to initialDetail)
        _error.value = null
        val notificationId = DownloadNotifications.idFor("youtube:${result.videoId}")
        val notificationTitle = "${result.artist} - ${result.title}"
        DownloadNotifications.progress(
            context, notificationId, notificationTitle,
            initialDetail, "youtube", result.videoId
        )
        scope.launch {
            var savedFileName: String? = null
            var savedMediaId = -1L
            var tagsEmbedded = false
            var errorMsg: String? = null
            var cancelled = false
            var waitingAction = false
            var finalDetail: com.aural.player.data.ActiveDownload = initialDetail
            try {
                val preferQuality = if (qualityOverride != null) {
                    qualityOverride == "quality"
                } else try {
                    SettingsStore(context).downloadQuality.first() == "quality"
                } catch (_: Exception) {
                    false
                }
                YouTubeStreamResolver
                    .cancelSpeculativeForDownload(result.videoId)
                var rescuedCoverUrl: String? = null
                if (effectiveAlbum.isNullOrBlank()) {
                    val rescue = runCatching {
                        rescueAlbum(result)
                    }.getOrNull()
                    effectiveAlbum = rescue?.album
                    rescuedCoverUrl = rescue?.coverUrl
                }
                val fileName = sanitize(
                    "${result.artist} - ${result.title}.m4a"
                )
                // Reintento real dentro de la descarga pedida:
                // candidatas cacheadas primero (ahorro), cada
                // URL fallida se invalida y, si se agotan, una
                // extracción fresca equivalente a la de
                // reproducción trae candidatas nuevas. Antes
                // se reutilizaba la misma URL cacheada en cada
                // reintento y, si nacía rechazada (403 por
                // identidad/URL muerta), no descargaba nunca
                // hasta reproducirla y que el refresco de
                // reproducción la sustituyera. Acotado: máximo
                // 4 candidatas y 2 extracciones por toque.
                val triedUrls = mutableSetOf<String>()
                val queue = ArrayDeque<
                    YouTubeStreamResolver.ResolvedStream
                >()
                var extractions = 0
                var attempt = startAttempt
                var roundCandidates = 0
                var round = 0
                var lastFailure: DownloadFailure? = null
                var noM4a = false
                var pausedRound = false
                // Supervisor persistente: un fallo
                // transitorio (resolución, 403/410, timeout,
                // corte) nunca es terminal. Cada ronda rota
                // candidatas M4A, invalida la URL fallida y
                // extrae fresco; entre rondas, backoff
                // creciente con jitter (tope 5 min, respeta
                // Retry-After de 429), pausa sin red y pausa
                // del usuario. Solo un fallo permanente deja
                // el trabajo esperando acción.
                while (savedMediaId <= 0L && !cancelled &&
                    !waitingAction
                ) {
                    round++
                    roundCandidates = 0
                    extractions = 0
                    noM4a = false
                    pausedRound = false
                    queue.clear()
                    if (round > 1 && round % 3 == 1) {
                        // Las URL rotan con el tiempo: tras
                        // varias rondas se permite redescubrir
                        // (las invalidadas siguen fuera de
                        // caché hasta una extracción nueva).
                        triedUrls.clear()
                    }
                    // Pausa del usuario / sin red: esperar sin
                    // gastar datos hasta reanudar o cancelar.
                    while (!cancelled &&
                        (result.videoId in pausedDownloads ||
                            !hasDownloadNetwork())
                    ) {
                        if (!_downloading.value
                                .contains(result.videoId)
                        ) {
                            cancelled = true
                            break
                        }
                        val status = if (result.videoId in
                            pausedDownloads
                        ) {
                            "Pausada"
                        } else {
                            "Pausada sin conexión"
                        }
                        val waitingDetail = finalDetail.copy(
                            status = status,
                            attempt = attempt,
                            paused = result.videoId in
                                pausedDownloads,
                            speedBytesPerSec = 0L
                        )
                        _details.value = _details.value +
                            (result.videoId to waitingDetail)
                        kotlinx.coroutines.delay(1_000L)
                    }
                    if (cancelled) break
                while (roundCandidates < 4 && savedMediaId <= 0L) {
                    if (!_downloading.value.contains(result.videoId)) {
                        cancelled = true
                        break
                    }
                    if (queue.isEmpty()) {
                        if (extractions >= 2) break
                        val forceFresh = extractions > 0 ||
                            triedUrls.isNotEmpty()
                        val candidates = try {
                            YouTubeStreamResolver.withVideoLock(
                                result.videoId
                            ) {
                                YouTubeStreamResolver
                                    .m4aCandidatesForDownload(
                                        result.videoId,
                                        preferQuality,
                                        forceFresh = forceFresh,
                                        excludeUrls = triedUrls
                                    )
                            }
                        } catch (e: Exception) {
                            extractions++
                            if (!_downloading.value
                                    .contains(result.videoId)
                            ) {
                                cancelled = true
                                break
                            }
                            lastFailure = DownloadFailure(
                                e.message ?: "extracción fallida",
                                phase = "extracción",
                                cause = e
                            )
                            YouTubeStreamResolver
                                .noteDownloadDiagnostic(
                                    "video ${result.videoId.take(6)}… · " +
                                        "extracción ${extractions} · " +
                                        "fallo ${e.javaClass.simpleName}: " +
                                        "${e.message?.take(80)}"
                                )
                            continue
                        } catch (e: AssertionError) {
                            extractions++
                            lastFailure = DownloadFailure(
                                "error de red recuperable",
                                phase = "extracción", cause = e
                            )
                            YouTubeStreamResolver
                                .noteDownloadDiagnostic(
                                    "video ${result.videoId.take(6)}… · " +
                                        "extracción ${extractions} · " +
                                        "fallo AssertionError"
                                )
                            continue
                        } catch (e: LinkageError) {
                            extractions++
                            lastFailure = DownloadFailure(
                                "error de red recuperable",
                                phase = "extracción", cause = e
                            )
                            YouTubeStreamResolver
                                .noteDownloadDiagnostic(
                                    "video ${result.videoId.take(6)}… · " +
                                        "extracción ${extractions} · " +
                                        "fallo LinkageError"
                                )
                            continue
                        }
                        if (candidates.any { !it.fromCache }) {
                            extractions++
                        }
                        queue.addAll(
                            candidates.filter { it.url !in triedUrls }
                        )
                        if (queue.isEmpty()) {
                            // Extracción completa sin M4A (solo
                            // OPUS u otro formato): no se entrega
                            // WebM y no se gasta otra extracción
                            // en el mismo toque si ya fue fresca.
                            // Sin candidatas tras extracción
                            // completa: no hay M4A que entregar.
                            noM4a = true
                            break
                        }
                        continue
                    }
                    val candidate = queue.removeFirst()
                    if (!triedUrls.add(candidate.url)) continue
                    attempt++
                    roundCandidates++
                    synchronized(persistentDownloadsLock) {
                        persistentDownloads[result.videoId]
                            ?.attempt = attempt
                    }
                    savePersistentDownloads()
                    var lastPercent = -1
                    var lastNotificationMs = 0L
                    try {
                        val mediaId = downloadToMusic(
                            candidate, fileName, result,
                            result.videoId, effectiveAlbum,
                            trackNumber
                        ) { detail ->
                            finalDetail = detail
                            _progress.value = _progress.value +
                                (result.videoId to detail.fraction)
                            _details.value = _details.value +
                                (result.videoId to detail)
                            val now = System.currentTimeMillis()
                            if (detail.percent < 100 &&
                                (detail.percent != lastPercent ||
                                    now - lastNotificationMs >= 1_000L)
                            ) {
                                lastPercent = detail.percent
                                lastNotificationMs = now
                                DownloadNotifications.progress(
                                    context, notificationId,
                                    notificationTitle, detail,
                                    "youtube", result.videoId
                                )
                            }
                        }
                        if (mediaId > 0L) {
                            savedFileName = fileName
                            savedMediaId = mediaId
                            YouTubeStreamResolver
                                .noteDownloadDiagnostic(
                                    "video ${result.videoId.take(6)}… · " +
                                        "intento $attempt · " +
                                        if (candidate.fromCache) {
                                            "caché"
                                        } else {
                                            "extracción"
                                        } +
                                        " · M4A${candidate.bitrateKbps} · ok"
                                )
                        } else {
                            throw DownloadFailure(
                                "MediaStore no devolvió id",
                                phase = "guardar"
                            )
                        }
                    } catch (e: DownloadFailure) {
                        if (!_downloading.value
                                .contains(result.videoId)
                        ) {
                            cancelled = true
                            break
                        }
                        if (e.phase == "pausa") {
                            // Pausa del usuario a mitad de
                            // transferencia: parcial conservado,
                            // el supervisor espera arriba.
                            pausedRound = true
                            break
                        }
                        lastFailure = e
                        // URL rechazada/muerta: fuera de caché.
                        // Fallo de red con bytes ya bajados no
                        // envenena la URL: el parcial se reanuda
                        // con la siguiente candidata del mismo
                        // bitrate o en el próximo toque.
                        if (e.httpCode in setOf(401, 403, 404, 410) ||
                            e.phase == "rango" ||
                            (e.phase == "red" &&
                                e.bytesDownloaded == 0L)
                        ) {
                            YouTubeStreamResolver
                                .invalidateDownloadUrl(
                                    result.videoId, candidate.url
                                )
                        }
                        YouTubeStreamResolver
                            .noteDownloadDiagnostic(
                                "video ${result.videoId.take(6)}… · " +
                                    "intento $attempt · " +
                                    if (candidate.fromCache) {
                                        "caché"
                                    } else {
                                        "extracción"
                                    } +
                                    " · M4A${candidate.bitrateKbps} · " +
                                    "fase ${e.phase}" +
                                    (e.httpCode?.let { " · HTTP $it" }
                                        ?: "") +
                                    " · bytes ${e.bytesDownloaded} · " +
                                    (e.cause?.javaClass?.simpleName
                                        ?: e.javaClass.simpleName)
                            )
                    }
                }
                    if (savedMediaId > 0L || cancelled) break
                    if (pausedRound) continue
                    // ¿Permanente? Sin M4A tras extracción
                    // fresca, almacenamiento/permisos, o video
                    // eliminado/privado: esperando acción, sin
                    // martillar. Todo lo demás reintenta.
                    val failureText = (
                        (lastFailure?.message ?: "") + " " +
                            (lastFailure?.cause?.message ?: "")
                        ).lowercase()
                    val permanentReason = when {
                        noM4a && lastFailure == null ->
                            "sin audio M4A disponible"
                        lastFailure?.permanent == true ->
                            lastFailure.message
                        lastFailure?.phase == "guardar" &&
                            ("no space" in failureText ||
                                "permission" in failureText ||
                                "permiso" in failureText) ->
                            "almacenamiento o permisos"
                        lastFailure?.phase == "extracción" &&
                            ("private" in failureText ||
                                "privado" in failureText ||
                                "removed" in failureText ||
                                "eliminado" in failureText ||
                                "unavailable" in failureText ||
                                "no disponible" in failureText ||
                                "deleted" in failureText) ->
                            "video no disponible"
                        else -> null
                    }
                    if (permanentReason != null) {
                        waitingAction = true
                        synchronized(persistentDownloadsLock) {
                            persistentDownloads[result.videoId]
                                ?.lastError = permanentReason
                        }
                        errorMsg = "Descarga en espera: " +
                            "$permanentReason. Reintenta cuando " +
                            "quieras: se buscará un enlace nuevo"
                        break
                    }
                    // Backoff creciente con jitter, tope
                    // razonable; 429 manda con su Retry-After.
                    val baseDelayMs = minOf(
                        5_000L shl minOf(round - 1, 6),
                        300_000L
                    )
                    val jitterMs = (baseDelayMs *
                        (0.7 + Math.random() * 0.6)).toLong()
                    var waitMs = maxOf(
                        jitterMs,
                        lastFailure?.retryAfterMs ?: 0L
                    )
                    if (lastFailure?.httpCode == 429 ||
                        "429" in failureText
                    ) {
                        waitMs = maxOf(waitMs, 60_000L)
                    }
                    YouTubeStreamResolver.noteDownloadDiagnostic(
                        "video ${result.videoId.take(6)}… · " +
                            "ronda $round · intento $attempt · " +
                            "reintento en ${waitMs / 1000} s · " +
                            (lastFailure?.phase ?: "sin candidata") +
                            (lastFailure?.httpCode?.let {
                                " · HTTP $it"
                            } ?: "")
                    )
                    var waitedMs = 0L
                    while (waitedMs < waitMs && !cancelled) {
                        if (!_downloading.value
                                .contains(result.videoId)
                        ) {
                            cancelled = true
                            break
                        }
                        if (result.videoId in pausedDownloads) {
                            break
                        }
                        val remainingSec =
                            ((waitMs - waitedMs) / 1000L)
                                .coerceAtLeast(1L)
                        val retryDetail = finalDetail.copy(
                            status = "Reintentando · intento " +
                                "$attempt · próximo en " +
                                "${remainingSec} s",
                            attempt = attempt,
                            speedBytesPerSec = 0L
                        )
                        _details.value = _details.value +
                            (result.videoId to retryDetail)
                        DownloadNotifications.progress(
                            context, notificationId,
                            notificationTitle, retryDetail,
                            "youtube", result.videoId
                        )
                        kotlinx.coroutines.delay(1_000L)
                        waitedMs += 1_000L
                    }
                }
                if (savedMediaId > 0L) {
                    tagsEmbedded = embedMetadata(
                        savedMediaId, result, effectiveAlbum,
                        albumCoverProvider?.invoke(), trackNumber,
                        rescuedCoverUrl
                    )
                } else if (!cancelled && !waitingAction) {
                    errorMsg = when {
                        noM4a && lastFailure == null ->
                            "Sin audio M4A disponible para " +
                                "descargar este video"
                        lastFailure?.httpCode != null ->
                            "No se pudo descargar " +
                                "(HTTP ${lastFailure.httpCode}). " +
                                "Reintenta: se buscará un enlace nuevo"
                        lastFailure?.phase == "guardar" ->
                            "No se pudo guardar el archivo. " +
                                "Reintenta la descarga"
                        lastFailure?.phase == "extracción" ->
                            "No se pudo obtener el enlace de " +
                                "descarga. Reintenta"
                        else ->
                            "No se pudo descargar por la red. " +
                                "Reintenta: se buscará un enlace " +
                                "nuevo y se conserva lo bajado"
                    }
                }
            } catch (e: Exception) {
                if (!_downloading.value.contains(result.videoId)) {
                    cancelled = true
                } else {
                    errorMsg = "Error: ${e.message?.take(100)}"
                    android.util.Log.e(
                        "YouTubeManager",
                        "Error descargando: ${e.message}", e
                    )
                }
            } catch (e: AssertionError) {
                if (!_downloading.value.contains(result.videoId)) {
                    cancelled = true
                } else {
                    errorMsg = "Error de red recuperable. Reintenta"
                    android.util.Log.e(
                        "YouTubeManager", "Error descargando: $e", e
                    )
                }
            } catch (e: LinkageError) {
                if (!_downloading.value.contains(result.videoId)) {
                    cancelled = true
                } else {
                    errorMsg = "Error de red recuperable. Reintenta"
                    android.util.Log.e(
                        "YouTubeManager", "Error descargando: $e", e
                    )
                }
            }
            if (cancelled && deletePartialOnCancel) {
                // Cancelación explícita individual: el
                // parcial no queda ocupando caché. En una
                // colección cancelada se conserva para
                // reanudar donde iba; un fallo también.
                deleteDownloadPartials(result.videoId)
            }
            withContext(Dispatchers.Main) {
                _downloading.value = _downloading.value - result.videoId
                _progress.value = _progress.value - result.videoId
                _details.value = _details.value - result.videoId
                _error.value = errorMsg
                if (savedFileName != null) {
                    DownloadNotifications.complete(
                        context, notificationId, notificationTitle,
                        finalDetail
                    )
                } else if (errorMsg != null) {
                    DownloadNotifications.error(
                        context, notificationId, notificationTitle
                    )
                } else {
                    DownloadNotifications.cancel(context, notificationId)
                }
                onComplete(
                    savedFileName, savedMediaId, tagsEmbedded,
                    effectiveAlbum, cancelled, waitingAction
                )
            }
        }
    }

    private fun sanitize(name: String): String {
        return name.replace("/", "_").replace("\\", "_").replace(":", "_")
            .replace("<", "_").replace(">", "_").replace("|", "_")
            .replace("?", "_").replace("*", "_").replace("\"", "_")
            .take(100)
    }

    /** Parcial reanudable de una descarga: un archivo por
     *  video+bitrate en caché. Solo se reanuda si el total
     *  conocido coincide; si la candidata nueva trae otro
     *  total (otro encode), se empieza de cero en vez de
     *  coser bytes de archivos distintos. */
    private fun downloadPartialFile(
        videoId: String,
        bitrateKbps: Int
    ): File {
        val safeId = videoId.filter {
            it.isLetterOrDigit() || it == '-' || it == '_'
        }
        return File(
            context.cacheDir,
            "download_partial/$safeId-$bitrateKbps.part"
        )
    }

    private fun deleteDownloadPartials(videoId: String) {
        runCatching {
            val safeId = videoId.filter {
                it.isLetterOrDigit() || it == '-' || it == '_'
            }
            File(context.cacheDir, "download_partial")
                .listFiles()
                ?.filter { it.name.startsWith("$safeId-") }
                ?.forEach { it.delete() }
        }
    }

    /**
     * Baja a un parcial reanudable y solo al completarlo lo
     * copia a Música/Aural, devolviendo el ID exacto de
     * MediaStore. Un fallo de red/HTTP no deja fila vacía
     * ni pierde los bytes ya bajados.
     */
    private fun downloadToMusic(
        candidate: YouTubeStreamResolver.ResolvedStream,
        fileName: String,
        result: YTResult,
        videoId: String,
        albumName: String? = null,
        trackNumber: Int = 0,
        onProgress: (com.aural.player.data.ActiveDownload) -> Unit
    ): Long {
        val partial = downloadPartialFile(
            videoId, candidate.bitrateKbps
        )
        downloadWithProgress(
            candidate, partial, videoId, onProgress
        )
        try {
            val mediaId = if (
                android.os.Build.VERSION.SDK_INT >=
                android.os.Build.VERSION_CODES.Q
            ) {
                val values = android.content.ContentValues().apply {
                    put(
                        android.provider.MediaStore.Audio.Media
                            .DISPLAY_NAME, fileName
                    )
                    put(
                        android.provider.MediaStore.Audio.Media
                            .MIME_TYPE, "audio/mp4"
                    )
                    put(
                        android.provider.MediaStore.Audio.Media
                            .RELATIVE_PATH, "Music/Aural"
                    )
                    put(
                        android.provider.MediaStore.Audio.Media
                            .TITLE, result.title
                    )
                    put(
                        android.provider.MediaStore.Audio.Media
                            .ARTIST, result.artist
                    )
                    if (!albumName.isNullOrBlank()) {
                        put(
                            android.provider.MediaStore.Audio.Media
                                .ALBUM, albumName
                        )
                    }
                    if (trackNumber > 0) {
                        put(
                            android.provider.MediaStore.Audio.Media
                                .TRACK, trackNumber
                        )
                    }
                }
                val uri = context.contentResolver.insert(
                    android.provider.MediaStore.Audio.Media
                        .EXTERNAL_CONTENT_URI, values
                ) ?: throw DownloadFailure(
                    "MediaStore rechazó la fila", phase = "guardar"
                )
                try {
                    val out = context.contentResolver
                        .openOutputStream(uri)
                        ?: throw DownloadFailure(
                            "MediaStore sin salida",
                            phase = "guardar"
                        )
                    out.use { output ->
                        partial.inputStream().use { input ->
                            input.copyTo(output, 64 * 1024)
                        }
                    }
                } catch (e: Exception) {
                    runCatching {
                        context.contentResolver.delete(uri, null, null)
                    }
                    throw e
                }
                android.content.ContentUris.parseId(uri)
            } else {
                @Suppress("DEPRECATION")
                val musicDir = android.os.Environment
                    .getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_MUSIC
                    )
                val auralDir = File(musicDir, "Aural")
                auralDir.mkdirs()
                val destFile = File(auralDir, fileName)
                try {
                    destFile.outputStream().use { output ->
                        partial.inputStream().use { input ->
                            input.copyTo(output, 64 * 1024)
                        }
                    }
                } catch (e: Exception) {
                    runCatching { destFile.delete() }
                    throw e
                }
                var scannedId = -1L
                val latch = java.util.concurrent.CountDownLatch(1)
                android.media.MediaScannerConnection.scanFile(
                    context, arrayOf(destFile.absolutePath),
                    arrayOf("audio/mp4")
                ) { _, scannedUri ->
                    if (scannedUri != null) {
                        scannedId = runCatching {
                            android.content.ContentUris
                                .parseId(scannedUri)
                        }.getOrDefault(-1L)
                    }
                    latch.countDown()
                }
                latch.await(3, java.util.concurrent.TimeUnit.SECONDS)
                if (scannedId <= 0L) {
                    context.contentResolver.query(
                        android.provider.MediaStore.Audio.Media
                            .EXTERNAL_CONTENT_URI,
                        arrayOf(
                            android.provider.MediaStore.Audio.Media._ID
                        ),
                        "${android.provider.MediaStore.Audio.Media.DATA} = ?",
                        arrayOf(destFile.absolutePath),
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            scannedId = cursor.getLong(0)
                        }
                    }
                }
                if (scannedId > 0L &&
                    (!albumName.isNullOrBlank() || trackNumber > 0)
                ) {
                    runCatching {
                        val values = android.content.ContentValues()
                            .apply {
                                if (!albumName.isNullOrBlank()) {
                                    put(
                                        android.provider.MediaStore
                                            .Audio.Media.ALBUM,
                                        albumName
                                    )
                                }
                                if (trackNumber > 0) {
                                    put(
                                        android.provider.MediaStore
                                            .Audio.Media.TRACK,
                                        trackNumber
                                    )
                                }
                            }
                        context.contentResolver.update(
                            android.content.ContentUris
                                .withAppendedId(
                                    android.provider.MediaStore
                                        .Audio.Media
                                        .EXTERNAL_CONTENT_URI,
                                    scannedId
                                ),
                            values, null, null
                        )
                    }
                }
                scannedId
            }
            if (mediaId <= 0L) {
                throw DownloadFailure(
                    "MediaStore no devolvió id", phase = "guardar"
                )
            }
            deleteDownloadPartials(videoId)
            android.util.Log.d("YouTubeManager", "Guardado: $fileName")
            return mediaId
        } catch (e: DownloadFailure) {
            throw e
        } catch (e: Exception) {
            throw DownloadFailure(
                e.message ?: "guardar falló",
                phase = "guardar",
                bytesDownloaded = partial.length(),
                cause = e
            )
        }
    }

    private var currentDownloadId: String? = null

    /** Baja la candidata con SU identidad HTTP (la del
     *  cliente que acuñó la URL, igual que reproducción),
     *  no con disfraz de navegador: pedir una URL ANDROID
     *  como Chrome es causa clásica de 403. Comprueba el
     *  código HTTP y el rango antes de escribir un byte. */
    private fun downloadWithProgress(
        candidate: YouTubeStreamResolver.ResolvedStream,
        partial: File,
        videoId: String,
        onProgress: (com.aural.player.data.ActiveDownload) -> Unit
    ) {
        currentDownloadId = videoId
        partial.parentFile?.mkdirs()
        val metaFile = File(partial.path + ".total")
        var knownTotal = runCatching {
            metaFile.readText().trim().toLong()
        }.getOrDefault(0L)
        if (knownTotal > 0L && partial.length() > knownTotal) {
            partial.delete()
            metaFile.delete()
            knownTotal = 0L
        }
        var restarted = false
        while (true) {
            val start = if (partial.exists()) partial.length() else 0L
            if (knownTotal > 0L && start == knownTotal) {
                onProgress(
                    com.aural.player.data.ActiveDownload(
                        key = videoId,
                        title = _details.value[videoId]?.title ?: "",
                        downloadedBytes = start,
                        totalBytes = knownTotal,
                        speedBytesPerSec = 0L
                    )
                )
                return
            }
            val requestBuilder = okhttp3.Request.Builder()
                .url(candidate.url)
                .header("Accept", "*/*")
                .header("Accept-Encoding", "identity")
                .header("Range", "bytes=$start-")
            candidate.requestHeaders.forEach { (name, value) ->
                requestBuilder.header(name, value)
            }
            val call = YouTubeStreamResolver.sharedHttpClient
                .newCall(requestBuilder.build())
            val response = try {
                call.execute()
            } catch (e: Exception) {
                throw DownloadFailure(
                    e.message ?: "red falló", phase = "red",
                    bytesDownloaded = start, cause = e
                )
            } catch (e: AssertionError) {
                throw DownloadFailure(
                    "error de red recuperable", phase = "red",
                    bytesDownloaded = start, cause = e
                )
            } catch (e: LinkageError) {
                throw DownloadFailure(
                    "error de red recuperable", phase = "red",
                    bytesDownloaded = start, cause = e
                )
            }
            response.use { resp ->
                if (resp.code == 416 && knownTotal > 0L &&
                    start == knownTotal
                ) {
                    return
                }
                if (resp.code !in 200..299) {
                    // 429: respetar Retry-After (segundos o
                    // fecha HTTP) antes de volver a pedir.
                    val retryAfterMs = if (resp.code == 429) {
                        val header = resp.header("Retry-After")
                        header?.toLongOrNull()?.let {
                            it * 1_000L
                        } ?: header?.let {
                            runCatching {
                                val date = java.time.ZonedDateTime
                                    .parse(
                                        it,
                                        java.time.format
                                            .DateTimeFormatter
                                            .RFC_1123_DATE_TIME
                                    )
                                (date.toInstant().toEpochMilli() -
                                    System.currentTimeMillis())
                                    .coerceAtLeast(0L)
                            }.getOrNull()
                        }
                    } else {
                        null
                    }
                    throw DownloadFailure(
                        "HTTP ${resp.code}", phase = "red",
                        httpCode = resp.code,
                        bytesDownloaded = start,
                        retryAfterMs = retryAfterMs
                    )
                }
                var append = start > 0L
                var total = knownTotal
                if (resp.code == 206) {
                    val range = resp.header("Content-Range")
                    val rangeStart = range
                        ?.substringAfter("bytes ", "")
                        ?.substringBefore("-")
                        ?.toLongOrNull()
                    val rangeTotal = range
                        ?.substringAfterLast("/")
                        ?.toLongOrNull()
                    if (rangeStart != null && rangeStart != start) {
                        throw DownloadFailure(
                            "rango inesperado $rangeStart != $start",
                            phase = "rango", httpCode = resp.code,
                            bytesDownloaded = start
                        )
                    }
                    if (rangeTotal != null && rangeTotal > 0L) {
                        total = rangeTotal
                    }
                } else if (start > 0L) {
                    // El servidor ignoró el rango: empezar de
                    // cero con esta misma respuesta, sin coser.
                    append = false
                }
                if (total <= 0L) {
                    val length = resp.body?.contentLength() ?: -1L
                    if (length > 0L) {
                        total = (if (append) start else 0L) + length
                    }
                }
                if (knownTotal > 0L && total > 0L &&
                    total != knownTotal && start > 0L && !restarted
                ) {
                    // Otro encode con el mismo bitrate: el
                    // parcial no es de este archivo. Fuera y
                    // una sola re-petición desde cero.
                    restarted = true
                    partial.delete()
                    metaFile.delete()
                    knownTotal = 0L
                    return@use
                }
                if (total > 0L) {
                    knownTotal = total
                    runCatching {
                        metaFile.writeText(total.toString())
                    }
                }
                var downloaded = if (append) start else 0L
                var windowStartMs = System.currentTimeMillis()
                var windowBytes = 0L
                var speed = 0L
                val body = resp.body ?: throw DownloadFailure(
                    "respuesta sin cuerpo", phase = "red",
                    httpCode = resp.code, bytesDownloaded = start
                )
                try {
                    java.io.FileOutputStream(partial, append)
                        .use { out ->
                            body.byteStream().use { input ->
                                val buffer = ByteArray(64 * 1024)
                                while (true) {
                                    if (!_downloading.value
                                            .contains(videoId)
                                    ) {
                                        throw DownloadFailure(
                                            "Descarga cancelada",
                                            phase = "cancelada",
                                            bytesDownloaded = downloaded
                                        )
                                    }
                                    if (videoId in pausedDownloads) {
                                        throw DownloadFailure(
                                            "Descarga pausada",
                                            phase = "pausa",
                                            bytesDownloaded = downloaded
                                        )
                                    }
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    out.write(buffer, 0, read)
                                    downloaded += read
                                    windowBytes += read
                                    val now =
                                        System.currentTimeMillis()
                                    if (now - windowStartMs >= 1_000L) {
                                        speed = windowBytes * 1000L /
                                            (now - windowStartMs)
                                        windowStartMs = now
                                        windowBytes = 0L
                                    }
                                    onProgress(
                                        com.aural.player.data
                                            .ActiveDownload(
                                                key = videoId,
                                                title = _details.value[
                                                    videoId
                                                ]?.title ?: "",
                                                downloadedBytes =
                                                    downloaded,
                                                totalBytes = total,
                                                speedBytesPerSec = speed
                                            )
                                    )
                                }
                            }
                        }
                } catch (e: DownloadFailure) {
                    throw e
                } catch (e: Exception) {
                    throw DownloadFailure(
                        e.message ?: "red falló", phase = "red",
                        bytesDownloaded = downloaded, cause = e
                    )
                } catch (e: AssertionError) {
                    throw DownloadFailure(
                        "error de red recuperable", phase = "red",
                        bytesDownloaded = downloaded, cause = e
                    )
                } catch (e: LinkageError) {
                    throw DownloadFailure(
                        "error de red recuperable", phase = "red",
                        bytesDownloaded = downloaded, cause = e
                    )
                }
                if (total > 0L && downloaded < total) {
                    throw DownloadFailure(
                        "descarga incompleta $downloaded/$total",
                        phase = "red",
                        bytesDownloaded = downloaded
                    )
                }
                onProgress(
                    com.aural.player.data.ActiveDownload(
                        key = videoId,
                        title = _details.value[videoId]?.title ?: "",
                        downloadedBytes = downloaded,
                        totalBytes = if (total > 0L) {
                            total
                        } else {
                            downloaded
                        },
                        speedBytesPerSec = speed
                    )
                )
                return
            }
            // Solo se llega aquí tras descartar un parcial de
            // otro encode: re-pedir desde cero una vez.
            if (!restarted) return
        }
    }

    /**
     * Escribe título/artista/portada DENTRO del archivo descargado
     * (TagEditor: remux sin pérdida si es MP4 fragmentado +
     * verificación releyendo). Devuelve true solo si los tags
     * quedaron en el archivo. La portada es la miniatura del video.
     */
    private suspend fun embedMetadata(
        mediaId: Long,
        result: YTResult,
        albumName: String? = null,
        albumCover: Pair<ByteArray, String>? = null,
        trackNumber: Int = 0,
        rescuedCoverUrl: String? = null
    ): Boolean {
        return try {
            val uri = android.content.ContentUris.withAppendedId(
                android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId
            ).toString()
            // En un álbum manda su portada (bajada una vez para
            // todas); fuera de álbum, la foto pedida en alta
            // solo para descargar (1024 / maxresdefault; con el
            // ahorro de datos activo, lo de hoy: 512/hqdefault),
            // con respaldo grande -> miniatura -> derivada del
            // id del video. El streaming no se toca.
            val saverActive = com.aural.player.data.DataSaverGate
                .active(context)
            val candidates = listOfNotNull(
                // Portada del álbum rescatado primero: la
                // miniatura del video puede ser un fotograma.
                rescuedCoverUrl,
                result.thumbnailLargeUrl,
                result.thumbnailUrl,
                "https://i.ytimg.com/vi/${result.videoId}/hqdefault.jpg"
            ).map { downloadCoverUrl(it, saverActive) }.distinct()
            var coverArt = albumCover
            if (coverArt == null) {
                for (candidate in candidates) {
                    coverArt = coverBytesFor(candidate)
                    if (coverArt != null) break
                }
            }
            // La misma foto bajada queda como foto local de la
            // canción, sin re-descargarla al insertarla en la
            // biblioteca; y aunque los tags fallen, la buena ya
            // está guardada (ningún respaldo chico la pisa).
            if (coverArt != null) {
                SongCoverStore.saveBytes(
                    context, mediaId, coverArt.first,
                    keepLargerExisting = true
                )
            }
            TagEditor.writeTags(
                context, uri, result.title, result.artist, albumName ?: "", coverArt,
                trackNumber
            ) == TagWriteResult.Success
        } catch (e: Exception) {
            android.util.Log.w("YouTubeManager", "No se pudo incrustar metadata: ${e.message}")
            false
        }
    }

    /**
     * Bytes de portada desde cualquier fuente: red, archivo local
     * (miniaturas ya guardadas) o contenido del sistema.
     */
    private fun coverBytesFor(url: String?): Pair<ByteArray, String>? {
        if (url.isNullOrBlank()) return null
        return try {
            when {
                url.startsWith("file://") -> {
                    val file = java.io.File(url.removePrefix("file://"))
                    if (!file.exists()) return null
                    processCoverBytes(file.readBytes(), "image/jpeg")
                }
                url.startsWith("content://") -> {
                    val uri = android.net.Uri.parse(url)
                    val bytes = context.contentResolver
                        .openInputStream(uri)?.use { it.readBytes() }
                        ?: return null
                    processCoverBytes(bytes, "image/jpeg")
                }
                else -> downloadThumbnail(url)
            }
        } catch (e: Exception) {
            android.util.Log.w(
                "YouTubeManager", "No se pudo leer la portada: ${e.message}"
            )
            null
        }
    }

    /**
     * Baja la portada (para incrustarla y guardarla local).
     * En ytimg se valida el tamaño real: maxresdefault puede
     * no existir y responder 404 con un placeholder 120x90
     * (o servirlo con 200 en videos viejos); en ese caso se
     * cae a sddefault (640x480) y luego a hqdefault (480x360),
     * lo de hoy. Nunca se guarda el placeholder.
     */
    private fun downloadThumbnail(url: String): Pair<ByteArray, String>? {
        val attempts = mutableListOf(url)
        if (url.contains("i.ytimg.com") &&
            url.contains("maxresdefault")
        ) {
            attempts += url.replace("maxresdefault", "sddefault")
            attempts += url.replace("maxresdefault", "hqdefault")
        } else if (url.contains("i.ytimg.com") &&
            url.contains("sddefault")
        ) {
            attempts += url.replace("sddefault", "hqdefault")
        }
        for (attempt in attempts) {
            val fetched = fetchCoverBytes(attempt) ?: continue
            val (bytes, contentType) = fetched
            val isPlaceholder = attempt.contains("i.ytimg.com") &&
                !attempt.contains("hqdefault") &&
                SongCoverStore.imageLongestSide(bytes) <= 120
            if (isPlaceholder) continue
            return processCoverBytes(bytes, contentType)
        }
        return null
    }

    private fun fetchCoverBytes(
        url: String
    ): Pair<ByteArray, String?>? {
        return try {
            val conn = URL(url).openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("User-Agent", "AuralPlayer/1.0")
            if (conn.responseCode != 200) return null
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) null else bytes to conn.contentType
        } catch (e: Exception) {
            android.util.Log.w("YouTubeManager", "No se pudo bajar la miniatura: ${e.message}")
            null
        }
    }

    /**
     * Tope de guardado compartido con SongCoverStore: lado
     * mayor 1024 y JPEG 90. Si la fuente ya es un JPEG válido
     * dentro del tope, se incrusta el original sin
     * recomprimir (antes todo se recomprimía a 640/85).
     */
    private fun processCoverBytes(
        bytes: ByteArray,
        contentType: String?
    ): Pair<ByteArray, String>? {
        return try {
            if (bytes.isEmpty()) return null
            if (SongCoverStore.isOriginalJpegUsable(bytes)) {
                return bytes to "image/jpeg"
            }
            val raw = android.graphics.BitmapFactory
                .decodeByteArray(bytes, 0, bytes.size)
            val bitmap = raw?.let {
                SongCoverStore.applyExifOrientation(
                    it, SongCoverStore.exifOrientation(bytes)
                )
            }
            if (bitmap != null) {
                val maxSide = SongCoverStore.MAX_DIMENSION
                val scale = minOf(
                    1f,
                    maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
                )
                val scaled = if (scale < 1f) {
                    android.graphics.Bitmap.createScaledBitmap(
                        bitmap,
                        (bitmap.width * scale).toInt().coerceAtLeast(1),
                        (bitmap.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    bitmap
                }
                val out = java.io.ByteArrayOutputStream()
                scaled.compress(
                    android.graphics.Bitmap.CompressFormat.JPEG,
                    SongCoverStore.JPEG_QUALITY, out
                )
                out.toByteArray() to "image/jpeg"
            } else {
                val mime = contentType?.substringBefore(";")?.trim()
                    ?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
                bytes to mime
            }
        } catch (e: Exception) {
            android.util.Log.w("YouTubeManager", "No se pudo procesar la portada: ${e.message}")
            null
        }
    }

    fun clearResults() {
        _results.value = emptyList()
    }

    init {
        // OJO orden de inicialización: este init va al FINAL
        // de la clase a propósito. resumePersistentDownloads
        // toca persistentDownloadsLock, persistentDownloads,
        // pendingCompletions, _downloading/_details y scope;
        // si el init corre antes de que esos campos existan
        // (estaban declarados miles de líneas más abajo),
        // synchronized sobre el lock aún null mata el
        // arranque con NPE. No mover este bloque arriba sin
        // mover antes todas sus dependencias.
        // NewPipe se inicializa una sola vez para todo el
        // proceso, con el downloader OkHttp compartido.
        YouTubeStreamResolver.ensureNewPipeInitialized()
        // Descargas explícitas que sobrevivieron al cierre
        // del proceso: se reanudan solas al abrir la app.
        resumePersistentDownloads()
    }
}


/**
 * Búsqueda InnerTube WEB_REMIX (Etapa 1 sin VPN, decisión de Dahel
 * 2026-11-26): el backend de YouTube Music con visitorData
 * bootstrapped desde la config web real de music.youtube.com
 * (apiKey/clientVersion/visitorData), reintento de contexto limpio
 * en/US ante un 400 y visitante refrescado desde responseContext.
 * Es la fuente principal de canciones/álbumes/artistas online;
 * NewPipe queda de respaldo y las descargas no se tocan. Sin
 * PoToken/BotGuard ni descifrado de firmas (fuera de alcance).
 */
object InnerTubeSearch {

    private const val MUSIC_ORIGIN = "https://music.youtube.com"
    private const val MUSIC_API = "https://music.youtube.com/youtubei/v1"
    private const val YOUTUBE_ORIGIN = "https://www.youtube.com"
    private const val YOUTUBE_API = "https://www.youtube.com/youtubei/v1"
    private const val WEB_CLIENT_VERSION = "2.20261011.05.00"
    private const val WEB_PLAYLIST_SEARCH_PARAMS = "Eg-KAQwIABAAGAAgACgB"
    private const val WEB_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"
    private const val CONSENT_COOKIE =
        "CONSENT=YES+cb.20210328-17-p0.en+FX+100; SOCS=CAISEwgDEgk0ODE3Nzk3MjQaAmVuIAEaBgiA_LyaBg"
    private const val FALLBACK_WEB_KEY = "AIzaSyC9XL3ZjWddXya6X74dJoCTL-WEYFDNX30"
    private const val FALLBACK_WEB_VERSION = "1.20260707.12.00"
    private const val SONG_SEARCH_FILTER = "EgWKAQIIAWoKEAkQBRAKEAMQBA=="
    private const val ALBUM_SEARCH_FILTER = "EgWKAQIYAWoKEAkQBRAKEAMQBA=="
    private const val ARTIST_SEARCH_FILTER = "EgWKAQIgAWoKEAkQBRAKEAMQBA=="
    private const val CONFIG_RETRY_COOLDOWN_MS = 60_000L

    private data class WebConfig(
        val apiKey: String,
        val clientVersion: String,
        val visitorData: String?
    )

    /** Página InnerTube con su continuación real: sin token
     *  no se inventa un «Cargar más». source distingue
     *  Music de WEB para pedir la siguiente a la misma. */
    data class InnerTubePage<T>(
        val items: List<T>,
        val token: String?,
        val source: String = "innertube",
        val fallbackCount: Int = 0
    )

    /** Cliente InnerTube propio con pool/keep-alive/gzip.
     *  Identidad y cabeceras exactas de siempre; sin
     *  CookieJar ni caché HTTP, y visitorData solo en
     *  memoria del proceso, nunca persistido. Las llamadas
     *  se registran en el gate del feed: carril por
     *  prioridad y cancelación real por generación. */
    private val httpClient: okhttp3.OkHttpClient =
        okhttp3.OkHttpClient.Builder()
            .dispatcher(
                okhttp3.Dispatcher().apply {
                    maxRequests = 16
                    maxRequestsPerHost = 8
                }
            )
            .connectionPool(
                okhttp3.ConnectionPool(
                    6, 5, java.util.concurrent.TimeUnit.MINUTES
                )
            )
            .connectTimeout(
                10, java.util.concurrent.TimeUnit.SECONDS
            )
            .readTimeout(
                20, java.util.concurrent.TimeUnit.SECONDS
            )
            .writeTimeout(
                20, java.util.concurrent.TimeUnit.SECONDS
            )
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

    @Volatile
    private var webConfig: WebConfig? = null
    @Volatile
    private var lastConfigAttemptMs: Long = 0L
    @Volatile
    private var youtubeConfig: WebConfig? = null
    @Volatile
    private var lastYoutubeConfigAttemptMs: Long = 0L

    private val webConfigLock = Object()
    private var webConfigFetching = false
    private val youtubeConfigLock = Object()
    private var youtubeConfigFetching = false
    private val visitorLock = Object()
    private var visitorFetching = false
    @Volatile
    private var lastVisitorAttemptMs: Long = 0L

    fun visitorData(): String? = webConfig().visitorData
        ?.takeIf { isValidVisitorData(it) }

    private fun isValidVisitorData(token: String?): Boolean {
        if (token.isNullOrBlank() || token.length < 15) {
            return false
        }
        return token.all {
            it.isLetterOrDigit() || it in "+/=-_%~"
        }
    }

    private fun contextCancelled(): Boolean =
        NewPipeHttpGate.contextCancelled(
            NewPipeHttpGate.currentContext()
        )

    /** GET/POST cancelable por el carril del feed. Null en
     *  fallo/cancelación; AssertionError/LinkageError de
     *  la pila OkHttp se contiene como fallo de red. */
    private fun executeText(
        request: okhttp3.Request
    ): Pair<Int, String>? {
        val context = NewPipeHttpGate.currentContext()
        if (NewPipeHttpGate.contextCancelled(context)) {
            return null
        }
        val laneWaitMs =
            NewPipeHttpGate.acquireLanePermit(context)
        if (laneWaitMs < 0L) return null
        val laneAcquired =
            NewPipeHttpGate.laneFor(context) != null
        val call = httpClient.newCall(request)
        NewPipeHttpGate.register(call, context)
        NewPipeHttpGate.noteContextRequest(context)
        return try {
            call.execute().use { response ->
                val text = response.body?.string().orEmpty()
                NewPipeHttpGate.noteContextBytes(
                    context,
                    response.networkResponse
                        ?.header("Content-Length")
                        ?.toLongOrNull()
                        ?: text.toByteArray(
                            Charsets.UTF_8
                        ).size.toLong()
                )
                response.code to text
            }
        } catch (_: java.io.IOException) {
            null
        } catch (_: AssertionError) {
            null
        } catch (_: LinkageError) {
            null
        } finally {
            NewPipeHttpGate.unregister(call)
            if (laneAcquired) {
                NewPipeHttpGate.releaseLanePermit(context)
            }
        }
    }

    /** Config Music single-flight sin lock durante la red:
     *  una sola portada en vuelo; los demás esperan fuera
     *  del candado de red y comparten el resultado. */
    private fun webConfig(): WebConfig {
        while (true) {
            synchronized(webConfigLock) {
                webConfig?.takeIf {
                    isValidVisitorData(it.visitorData)
                }?.let { return it }
                val now = System.currentTimeMillis()
                if (!webConfigFetching &&
                    now - lastConfigAttemptMs >=
                    CONFIG_RETRY_COOLDOWN_MS
                ) {
                    webConfigFetching = true
                    lastConfigAttemptMs = now
                } else if (webConfigFetching) {
                    try {
                        webConfigLock.wait(250L)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        return webConfig ?: WebConfig(
                            FALLBACK_WEB_KEY,
                            FALLBACK_WEB_VERSION,
                            null
                        )
                    }
                    if (contextCancelled()) {
                        return webConfig ?: WebConfig(
                            FALLBACK_WEB_KEY,
                            FALLBACK_WEB_VERSION,
                            null
                        )
                    }
                    continue
                } else {
                    return webConfig ?: WebConfig(
                        FALLBACK_WEB_KEY,
                        FALLBACK_WEB_VERSION,
                        null
                    ).also { webConfig = it }
                }
            }
            val fetched = runCatching { fetchWebConfig() }
                .getOrNull()
            synchronized(webConfigLock) {
                if (fetched != null &&
                    fetched.apiKey.isNotBlank()
                ) {
                    webConfig = fetched
                } else if (webConfig == null) {
                    webConfig = WebConfig(
                        FALLBACK_WEB_KEY,
                        FALLBACK_WEB_VERSION,
                        null
                    )
                }
                webConfigFetching = false
                webConfigLock.notifyAll()
                return webConfig!!
            }
        }
    }

    private fun fetchWebConfig(): WebConfig {
        val request = okhttp3.Request.Builder()
            .url("$MUSIC_ORIGIN/")
            .header("User-Agent", WEB_USER_AGENT)
            .header("Cookie", CONSENT_COOKIE)
            .get()
            .build()
        val html = executeText(request)?.second.orEmpty()
        return WebConfig(
            apiKey = findConfig(html, "INNERTUBE_API_KEY")
                ?: FALLBACK_WEB_KEY,
            clientVersion = findConfig(
                html, "INNERTUBE_CONTEXT_CLIENT_VERSION"
            ) ?: FALLBACK_WEB_VERSION,
            visitorData = (
                findConfig(html, "VISITOR_DATA")
                    ?: findConfig(html, "EOM_VISITOR_DATA")
                )?.takeIf { isValidVisitorData(it) }
        )
    }

    /** Config WEB propia de youtube.com, también
     *  single-flight sin lock durante la red. */
    private fun youtubeWebConfig(): WebConfig? {
        while (true) {
            synchronized(youtubeConfigLock) {
                youtubeConfig?.takeIf {
                    it.apiKey.isNotBlank()
                }?.let { return it }
                val now = System.currentTimeMillis()
                if (!youtubeConfigFetching &&
                    now - lastYoutubeConfigAttemptMs >=
                    CONFIG_RETRY_COOLDOWN_MS
                ) {
                    youtubeConfigFetching = true
                    lastYoutubeConfigAttemptMs = now
                } else if (youtubeConfigFetching) {
                    try {
                        youtubeConfigLock.wait(250L)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        return youtubeConfig
                    }
                    if (contextCancelled()) {
                        return youtubeConfig
                    }
                    continue
                } else {
                    return youtubeConfig
                }
            }
            val fetched = runCatching {
                fetchYoutubeWebConfig()
            }.getOrNull()
            synchronized(youtubeConfigLock) {
                if (fetched != null &&
                    fetched.apiKey.isNotBlank()
                ) {
                    youtubeConfig = fetched
                }
                youtubeConfigFetching = false
                youtubeConfigLock.notifyAll()
                return youtubeConfig
            }
        }
    }

    private fun fetchYoutubeWebConfig(): WebConfig {
        val request = okhttp3.Request.Builder()
            .url("$YOUTUBE_ORIGIN/")
            .header("User-Agent", WEB_USER_AGENT)
            .header("Cookie", CONSENT_COOKIE)
            .get()
            .build()
        val html = executeText(request)?.second.orEmpty()
        return WebConfig(
            apiKey = findConfig(html, "INNERTUBE_API_KEY")
                ?: "",
            clientVersion = findConfig(
                html, "INNERTUBE_CONTEXT_CLIENT_VERSION"
            ) ?: WEB_CLIENT_VERSION,
            visitorData = (
                findConfig(html, "VISITOR_DATA")
                    ?: findConfig(html, "EOM_VISITOR_DATA")
                )?.takeIf { isValidVisitorData(it) }
        )
    }

    private fun findConfig(html: String, key: String): String? {
        val patterns = listOf(
            Regex(""""$key"\s*:\s*"([^"]+)""""),
            Regex("""'$key'\s*:\s*'([^']+)'"""),
            Regex("""\\"$key\\"\s*:\s*\\"([^\\"]+)\\"""")
        )
        for (pattern in patterns) {
            pattern.find(html)?.groupValues?.getOrNull(1)
                ?.let { value ->
                    return value
                        .replace("\\u003d", "=")
                        .replace("\\x3d", "=")
                        .replace("\\/", "/")
                }
        }
        return null
    }

    /** Visitante fresco single-flight con cooldown
     *  compartido de 60 s: varias secciones vacías a la
     *  vez no martillan visitor_id ni la portada. */
    private fun fetchFreshVisitorData(): String? {
        while (true) {
            synchronized(visitorLock) {
                val now = System.currentTimeMillis()
                if (!visitorFetching &&
                    now - lastVisitorAttemptMs >=
                    CONFIG_RETRY_COOLDOWN_MS
                ) {
                    visitorFetching = true
                    lastVisitorAttemptMs = now
                } else if (visitorFetching) {
                    try {
                        visitorLock.wait(250L)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        return webConfig?.visitorData
                            ?.takeIf { isValidVisitorData(it) }
                    }
                    if (contextCancelled()) return null
                    continue
                } else {
                    return webConfig?.visitorData
                        ?.takeIf { isValidVisitorData(it) }
                }
            }
            var result: String? = null
            try {
                val config = webConfig()
                val body = org.json.JSONObject()
                    .put(
                        "context",
                        org.json.JSONObject().put(
                            "client",
                            org.json.JSONObject()
                                .put("clientName", "WEB_REMIX")
                                .put(
                                    "clientVersion",
                                    config.clientVersion
                                )
                                .put("hl", "en")
                                .put("gl", "US")
                        )
                    )
                val root = postJson(
                    "$MUSIC_API/visitor_id?key=" +
                        "${config.apiKey}&prettyPrint=false",
                    body, config
                )
                val token = root
                    ?.optJSONObject("responseContext")
                    ?.optString("visitorData")
                if (isValidVisitorData(token)) {
                    webConfig = config.copy(
                        visitorData = token
                    )
                    result = token
                } else if (
                    System.currentTimeMillis() -
                        lastConfigAttemptMs >=
                        CONFIG_RETRY_COOLDOWN_MS
                ) {
                    lastConfigAttemptMs =
                        System.currentTimeMillis()
                    val scraped = runCatching {
                        fetchWebConfig()
                    }.getOrNull()
                    if (scraped != null &&
                        isValidVisitorData(
                            scraped.visitorData
                        )
                    ) {
                        webConfig = scraped
                        result = scraped.visitorData
                    }
                }
            } finally {
                synchronized(visitorLock) {
                    visitorFetching = false
                    visitorLock.notifyAll()
                }
            }
            return result
        }
    }

    private fun clientContext(
        config: WebConfig,
        clean: Boolean
    ): org.json.JSONObject {
        val client = org.json.JSONObject()
            .put("clientName", "WEB_REMIX")
            .put("clientVersion", config.clientVersion)
            .put("hl", "en")
            .put("gl", "US")
        if (!clean && isValidVisitorData(config.visitorData)) {
            client.put("visitorData", config.visitorData)
        }
        return org.json.JSONObject().put("client", client)
    }

    /** POST InnerTube OkHttp con la identidad/cabeceras de
     *  siempre y reintento de contexto limpio ante 400. */
    private fun postJson(
        url: String,
        body: org.json.JSONObject,
        config: WebConfig
    ): org.json.JSONObject? {
        var cleanRetry = false
        while (true) {
            if (contextCancelled()) return null
            val requestBody = if (cleanRetry) {
                org.json.JSONObject(body.toString())
                    .put(
                        "context",
                        clientContext(config, clean = true)
                    )
            } else {
                body
            }
            val builder = okhttp3.Request.Builder()
                .url(url)
                .header("Content-Type", "application/json")
                .header("User-Agent", WEB_USER_AGENT)
                .header("Origin", MUSIC_ORIGIN)
                .header("X-Origin", MUSIC_ORIGIN)
                .header("Referer", "$MUSIC_ORIGIN/")
                .header("X-Goog-Api-Format-Version", "1")
                .header("X-YouTube-Client-Name", "67")
                .header(
                    "X-YouTube-Client-Version",
                    config.clientVersion
                )
                .header(
                    "Accept-Language", "en-US,en;q=0.9"
                )
                .header("Cookie", CONSENT_COOKIE)
            if (!cleanRetry &&
                isValidVisitorData(config.visitorData)
            ) {
                builder.header(
                    "X-Goog-Visitor-Id", config.visitorData!!
                )
            }
            builder.post(
                requestBody.toString().toRequestBody(
                    "application/json; charset=utf-8"
                        .toMediaTypeOrNull()
                )
            )
            val response = executeText(builder.build())
                ?: return null
            val (code, text) = response
            if (code == 400 && !cleanRetry) {
                cleanRetry = true
                NewPipeHttpGate.noteContextRequest(
                    NewPipeHttpGate.currentContext(),
                    fallback = true
                )
                continue
            }
            if (code !in 200..299) return null
            val root = runCatching {
                org.json.JSONObject(text)
            }.getOrNull() ?: return null
            val respVisitor = root
                .optJSONObject("responseContext")
                ?.optString("visitorData")
            if (isValidVisitorData(respVisitor) &&
                !isValidVisitorData(webConfig?.visitorData)
            ) {
                webConfig = config.copy(
                    visitorData = respVisitor
                )
            }
            return root
        }
    }

    private fun searchRoot(query: String, params: String?): org.json.JSONObject? {
        val config = webConfig()
        val body = org.json.JSONObject()
            .put("context", clientContext(config, clean = false))
            .put("query", query)
        if (params != null) body.put("params", params)
        return postJson("$MUSIC_API/search?key=${config.apiKey}&prettyPrint=false", body, config)
    }

    /** Token de continuación real de la respuesta, si lo trae.
     *  Se busca en continuationItemRenderer (estanterías de
     *  Music) y en nextContinuationData (WEB); sin token no
     *  hay página siguiente que prometer. */
    private fun extractContinuationToken(
        root: org.json.JSONObject
    ): String? {
        val shelfTokens = mutableListOf<String>()
        val webTokens = mutableListOf<String>()
        fun walk(node: Any?) {
            when (node) {
                is org.json.JSONObject -> {
                    node.optJSONObject("continuationItemRenderer")
                        ?.optJSONObject("continuationEndpoint")
                        ?.optJSONObject("continuationCommand")
                        ?.optString("token")
                        ?.takeIf { it.isNotBlank() }
                        ?.let { shelfTokens += it }
                    node.optJSONObject("nextContinuationData")
                        ?.optString("continuation")
                        ?.takeIf { it.isNotBlank() }
                        ?.let { webTokens += it }
                    val keys = node.keys()
                    while (keys.hasNext()) walk(node.opt(keys.next()))
                }
                is org.json.JSONArray -> {
                    for (i in 0 until node.length()) walk(node.opt(i))
                }
            }
        }
        walk(root)
        return shelfTokens.firstOrNull() ?: webTokens.firstOrNull()
    }

    /** Siguiente página Music: mismo cliente y contexto,
     *  solo cambia el cuerpo a la continuación. */
    private fun continuationRoot(
        token: String
    ): org.json.JSONObject? {
        val config = webConfig()
        val body = org.json.JSONObject()
            .put("context", clientContext(config, clean = false))
            .put("continuation", token)
        return postJson(
            "$MUSIC_API/search?key=${config.apiKey}&prettyPrint=false",
            body, config
        )
    }

    fun searchSongsPage(query: String): InnerTubePage<YTResult> {
        fun run(params: String?): InnerTubePage<YTResult> {
            val root = searchRoot(query, params)
                ?: return InnerTubePage(emptyList(), null)
            return InnerTubePage(
                items = parseSongs(root),
                token = extractContinuationToken(root)
            )
        }
        var page = run(SONG_SEARCH_FILTER)
        var fallback = 0
        if (page.items.size < 8 && !contextCancelled()) {
            val unfiltered = run(null)
            fallback++
            if (unfiltered.items.size > page.items.size) {
                page = unfiltered
            }
        }
        if (page.items.isEmpty() && !contextCancelled()) {
            // Visitante fresco solo si todo vino vacío:
            // con resultados suficientes no se paga.
            if (fetchFreshVisitorData() != null) {
                fallback++
                page = run(SONG_SEARCH_FILTER)
                if (page.items.size < 8 &&
                    !contextCancelled()
                ) {
                    val unfiltered = run(null)
                    fallback++
                    if (unfiltered.items.size >
                        page.items.size
                    ) {
                        page = unfiltered
                    }
                }
            }
        }
        page = page.copy(fallbackCount = fallback)
        // Con álbum primero: esas descargan con metadata completa.
        // Sin corte aquí: cortar perdería el resto de esta
        // página, porque la continuación ya salta a la otra.
        return page.copy(
            items = page.items.distinctBy { it.videoId }
                .sortedByDescending { !it.album.isNullOrBlank() }
        )
    }

    fun searchSongs(query: String): List<YTResult> =
        searchSongsPage(query).items.take(20)

    fun continuationSongsPage(
        token: String
    ): InnerTubePage<YTResult>? {
        val root = continuationRoot(token) ?: return null
        return InnerTubePage(
            items = parseSongs(root).distinctBy { it.videoId }
                .sortedByDescending { !it.album.isNullOrBlank() },
            token = extractContinuationToken(root)
        )
    }

    fun searchAlbumsPage(
        query: String,
        allowWebAlbums: Boolean = true
    ): InnerTubePage<OnlineCollectionResult> {
        fun run(
            q: String,
            params: String?
        ): InnerTubePage<OnlineCollectionResult> {
            val root = searchRoot(q, params)
                ?: return InnerTubePage(emptyList(), null)
            return InnerTubePage(
                items = parseAlbums(root),
                token = extractContinuationToken(root)
            )
        }
        var page = run(query, ALBUM_SEARCH_FILTER)
        var fallback = 0
        if (page.items.size < 6 && !contextCancelled()) {
            val unfiltered = run(query, null)
            fallback++
            if (unfiltered.items.size > page.items.size) {
                page = unfiltered
            }
        }
        if (allowWebAlbums && page.items.size < 6 &&
            !contextCancelled()
        ) {
            // WEB solo vacío/insuficiente y cuando la
            // superficie lo permite (usuario en Álbumes o
            // perfil; no en defaults de fondo).
            val web = webSearchAlbumsPage(query)
            fallback += 1 + web.fallbackCount
            if (web.items.size > page.items.size) {
                page = web
            }
        }
        if (page.items.size < 3 &&
            !query.lowercase().contains("album") &&
            !contextCancelled()
        ) {
            val withAlbum = run("$query album", null)
            fallback++
            if (withAlbum.items.size > page.items.size) {
                page = withAlbum
            }
            if (allowWebAlbums && page.items.size < 3 &&
                !contextCancelled()
            ) {
                val web = webSearchAlbumsPage("$query album")
                fallback += 1 + web.fallbackCount
                if (web.items.size > page.items.size) {
                    page = web
                }
            }
        }
        page = page.copy(fallbackCount = fallback)
        // Discografía primero ANTES de entregar la página: el
        // orden se conserva al anexar las siguientes. Sin corte
        // a 12 aquí o se perdería el resto de esta página.
        return page.copy(
            items = rankAlbumsByReleaseType(
                page.items.distinctBy { it.url }
            )
        )
    }

    fun searchAlbums(query: String): List<OnlineCollectionResult> =
        searchAlbumsPage(query).items.take(12)

    fun continuationAlbumsPage(
        token: String,
        web: Boolean
    ): InnerTubePage<OnlineCollectionResult>? {
        val root = if (web) {
            webContinuationRoot(token)
        } else {
            continuationRoot(token)
        } ?: return null
        val items = if (web) parseWebAlbums(root) else parseAlbums(root)
        return InnerTubePage(
            items = rankAlbumsByReleaseType(
                items.distinctBy { it.url }
            ),
            token = extractContinuationToken(root),
            source = if (web) "innertube_web" else "innertube"
        )
    }

    private fun webSearchAlbumsPage(
        query: String
    ): InnerTubePage<OnlineCollectionResult> {
        fun run(
            params: String?
        ): InnerTubePage<OnlineCollectionResult> {
            val root = webSearchRoot(query, params)
                ?: return InnerTubePage(
                    emptyList(), null, "innertube_web"
                )
            return InnerTubePage(
                items = parseWebAlbums(root),
                token = extractContinuationToken(root),
                source = "innertube_web"
            )
        }
        var page = run(WEB_PLAYLIST_SEARCH_PARAMS)
        if (page.items.size < 6 && !contextCancelled()) {
            val unfiltered = run(null)
            if (unfiltered.items.size > page.items.size) {
                page = unfiltered
            }
            return page.copy(fallbackCount = 1)
        }
        return page
    }

    /** Búsqueda en el YouTube normal con cliente WEB: mismo
     *  catálogo que Music (los álbumes viven como listas OLAK),
     *  sin la restricción regional de YouTube Music. */
    private fun webSearchRoot(
        query: String,
        params: String?
    ): org.json.JSONObject? = webRoot(query, params, null)

    private fun webContinuationRoot(
        token: String
    ): org.json.JSONObject? = webRoot(null, null, token)

    private fun webRoot(
        query: String?,
        params: String?,
        continuation: String?
    ): org.json.JSONObject? {
        val config = youtubeWebConfig() ?: return null
        val client = org.json.JSONObject()
            .put("clientName", "WEB")
            .put("clientVersion", config.clientVersion)
            .put("hl", "en")
            .put("gl", "US")
        if (isValidVisitorData(config.visitorData)) {
            client.put("visitorData", config.visitorData)
        }
        val body = org.json.JSONObject()
            .put("context", org.json.JSONObject().put("client", client))
        if (continuation != null) {
            body.put("continuation", continuation)
        } else {
            body.put("query", query)
            if (params != null) body.put("params", params)
        }
        if (contextCancelled()) return null
        val builder = okhttp3.Request.Builder()
            .url(
                "$YOUTUBE_API/search?key=${config.apiKey}" +
                    "&prettyPrint=false"
            )
            .header("Content-Type", "application/json")
            .header("User-Agent", WEB_USER_AGENT)
            .header("Origin", YOUTUBE_ORIGIN)
            .header("Referer", "$YOUTUBE_ORIGIN/")
            .header("X-Goog-Api-Format-Version", "1")
            .header("X-YouTube-Client-Name", "1")
            .header(
                "X-YouTube-Client-Version",
                config.clientVersion
            )
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Cookie", CONSENT_COOKIE)
        if (isValidVisitorData(config.visitorData)) {
            builder.header(
                "X-Goog-Visitor-Id", config.visitorData!!
            )
        }
        builder.post(
            body.toString().toRequestBody(
                "application/json; charset=utf-8"
                    .toMediaTypeOrNull()
            )
        )
        val response = executeText(builder.build())
            ?: return null
        val (code, text) = response
        if (code !in 200..299) return null
        return runCatching {
            org.json.JSONObject(text)
        }.getOrNull()
    }

    /** Álbumes desde la búsqueda WEB: listas OLAK en
     *  playlistRenderer (playlistId) y en lockupViewModel
     *  (contentId), con título en title/metadata y miniatura;
     *  mismo molde OnlineCollectionResult. */
    private fun parseWebAlbums(root: org.json.JSONObject): List<OnlineCollectionResult> {
        val found = mutableListOf<Pair<String, org.json.JSONObject>>()
        collectWebAlbums(root, found)
        return found.mapNotNull { (playlistId, item) ->
            val title = webAlbumTitle(item).trim()
                .takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val thumbs = thumbnailVariants(item)
            val subtitle = webAlbumSubtitle(item)
            OnlineCollectionResult(
                kind = OnlineCollectionKind.ALBUM,
                url = "https://music.youtube.com/playlist?list=$playlistId",
                title = title,
                subtitle = subtitle,
                thumbnailUrl = thumbs.small,
                thumbnailLargeUrl = thumbs.large,
                year = extractStandaloneYear(subtitle),
                releaseType = releaseTypeFromTitle(title)
                    ?: subtitle.split("·")
                        .firstOrNull()
                        ?.let { releaseTypeFromLabel(it) }
            )
        }.distinctBy { it.url }
    }

    private fun collectWebAlbums(
        node: Any?,
        out: MutableList<Pair<String, org.json.JSONObject>>
    ) {
        when (node) {
            is org.json.JSONObject -> {
                node.optJSONObject("playlistRenderer")?.let { renderer ->
                    renderer.optString("playlistId")
                        .takeIf { it.startsWith("OLAK") }
                        ?.let { out += it to renderer }
                }
                node.optJSONObject("lockupViewModel")?.let { lockup ->
                    lockup.optString("contentId")
                        .takeIf { it.startsWith("OLAK") }
                        ?.let { out += it to lockup }
                }
                val keys = node.keys()
                while (keys.hasNext()) collectWebAlbums(node.opt(keys.next()), out)
            }
            is org.json.JSONArray -> {
                for (i in 0 until node.length()) collectWebAlbums(node.opt(i), out)
            }
        }
    }

    private fun webAlbumTitle(item: org.json.JSONObject): String {
        val fromTitle = runsText(item.optJSONObject("title")).trim()
        if (fromTitle.isNotBlank()) return fromTitle
        val metadata = item.optJSONObject("metadata")
            ?.optJSONObject("lockupMetadataViewModel")
            ?: item.optJSONObject("lockupMetadataViewModel")
        val metaTitle = metadata?.optJSONObject("title")
        val content = metaTitle?.optString("content").orEmpty().trim()
        if (content.isNotBlank()) return content
        return runsText(metaTitle).trim()
    }

    private fun webAlbumSubtitle(item: org.json.JSONObject): String {
        val byline = runsText(item.optJSONObject("longBylineText")).trim()
            .ifBlank { runsText(item.optJSONObject("shortBylineText")).trim() }
        if (byline.isNotBlank()) return byline
        val metadata = item.optJSONObject("metadata")
            ?.optJSONObject("lockupMetadataViewModel")
            ?: item.optJSONObject("lockupMetadataViewModel")
        val rows = metadata?.optJSONObject("metadata")
            ?.optJSONArray("metadataRows")
        if (rows != null) {
            val parts = mutableListOf<String>()
            for (i in 0 until rows.length()) {
                val partsArr = rows.optJSONObject(i)?.optJSONArray("metadataParts")
                if (partsArr != null) {
                    for (j in 0 until partsArr.length()) {
                        val text = partsArr.optJSONObject(j)
                            ?.optJSONObject("text")?.optString("content").orEmpty().trim()
                        if (text.isNotBlank()) parts += text
                    }
                }
            }
            val joined = parts.joinToString(" · ")
            if (joined.isNotBlank()) return joined
        }
        return ""
    }

    fun searchArtistsPage(
        query: String
    ): InnerTubePage<OnlineCollectionResult> {
        fun run(
            params: String?
        ): InnerTubePage<OnlineCollectionResult> {
            val root = searchRoot(query, params)
                ?: return InnerTubePage(emptyList(), null)
            return InnerTubePage(
                items = parseArtists(root),
                token = extractContinuationToken(root)
            )
        }
        var page = run(ARTIST_SEARCH_FILTER)
        var fallback = 0
        if (page.items.size < 4 && !contextCancelled()) {
            val unfiltered = run(null)
            fallback++
            if (unfiltered.items.size > page.items.size) {
                page = unfiltered
            }
        }
        return page.copy(
            items = page.items.distinctBy { it.url },
            fallbackCount = fallback
        )
    }

    fun searchArtists(query: String): List<OnlineCollectionResult> =
        searchArtistsPage(query).items.take(8)

    fun continuationArtistsPage(
        token: String
    ): InnerTubePage<OnlineCollectionResult>? {
        val root = continuationRoot(token) ?: return null
        return InnerTubePage(
            items = parseArtists(root).distinctBy { it.url },
            token = extractContinuationToken(root)
        )
    }

    data class RelatedArtistsResult(
        val artists: List<OnlineCollectionResult>,
        val diagnostic: String,
        val failed: Boolean
    )

    /**
     * Artistas relacionados de la página del artista:
     * primero la estantería de relacionados («Fans might
     * also like» y equivalentes, por título normalizado o
     * por estructura de tarjetas de artista); si la
     * página no la trae, artistas de la radio relacionada
     * de su canción principal (cola `next` RDAMVM), que
     * es relación real de la fuente, no búsqueda por
     * nombre disfrazada de similitud. Solo se pide la
     * radio cuando la estantería falta o viene vacía.
     */
    fun browseArtistRelatedDetailed(
        channelId: String
    ): RelatedArtistsResult {
        if (!channelId.startsWith("UC")) {
            return RelatedArtistsResult(
                artists = emptyList(),
                diagnostic = "canal no válido",
                failed = true
            )
        }
        val config = webConfig()
        val body = org.json.JSONObject()
            .put("context", clientContext(config, clean = false))
            .put("browseId", channelId)
        val root = postJson(
            "$MUSIC_API/browse?key=${config.apiKey}" +
                "&prettyPrint=false",
            body, config
        ) ?: return RelatedArtistsResult(
            artists = emptyList(),
            diagnostic = "la página del artista no respondió",
            failed = true
        )
        val shelves = mutableListOf<org.json.JSONObject>()
        collectShelves(root, shelves)
        val titled = shelves.firstOrNull {
            normalizeShelfTitle(shelfTitle(it)) in
                relatedShelfTitles
        }
        val fromShelf = titled?.let {
            parseArtistCards(it, channelId)
        }.orEmpty()
        if (fromShelf.isNotEmpty()) {
            return RelatedArtistsResult(
                artists = fromShelf,
                diagnostic = "estantería de relacionados",
                failed = false
            )
        }
        // Título cambiado o localizado distinto: una
        // estantería cuyas tarjetas son casi todas de
        // artista y cuyo título no es canciones/álbumes/
        // vídeos es la de relacionados aunque se llame
        // de otra manera.
        val structural = shelves.firstNotNullOfOrNull { shelf ->
            val title = normalizeShelfTitle(shelfTitle(shelf))
            if (title in nonRelatedShelfTitles) {
                return@firstNotNullOfOrNull null
            }
            val cards = parseArtistCards(shelf, channelId)
            val total = renderers(shelf).size
            if (cards.size >= 2 && total > 0 &&
                cards.size * 2 >= total
            ) {
                cards
            } else {
                null
            }
        }
        if (!structural.isNullOrEmpty()) {
            return RelatedArtistsResult(
                artists = structural,
                diagnostic = "estantería de artistas " +
                    "relacionados",
                failed = false
            )
        }
        val shelfNames = shelves
            .map { shelfTitle(it).trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(6)
        val shelfNote = if (shelfNames.isEmpty()) {
            "sin estanterías en la página"
        } else {
            "secciones: " + shelfNames.joinToString(", ")
        }
        val topVideoId = parseSongs(root)
            .firstOrNull()?.videoId
            ?.takeIf { it.isNotBlank() }
            ?: return RelatedArtistsResult(
                artists = emptyList(),
                diagnostic = "sin estantería de " +
                    "relacionados ($shelfNote) y sin " +
                    "canción principal para la radio",
                failed = false
            )
        val radio = radioRelatedArtists(
            topVideoId, channelId, config
        )
        return if (radio.isNotEmpty()) {
            RelatedArtistsResult(
                artists = radio,
                diagnostic = "radio relacionada",
                failed = false
            )
        } else {
            RelatedArtistsResult(
                artists = emptyList(),
                diagnostic = "sin estantería de " +
                    "relacionados ($shelfNote) y la " +
                    "radio relacionada no devolvió artistas",
                failed = true
            )
        }
    }

    /** Artistas de la cola radio (`next` RDAMVM) de una
     *  canción: relación real de escucha de la fuente.
     *  Se cuentan apariciones y manda la frecuencia,
     *  sin inventar similitud por nombre. */
    private fun radioRelatedArtists(
        videoId: String,
        seedChannelId: String,
        config: WebConfig
    ): List<OnlineCollectionResult> {
        val body = org.json.JSONObject()
            .put("context", clientContext(config, clean = false))
            .put("enablePersistentPlaylistPanel", true)
            .put("isAudioOnly", true)
            .put(
                "tunerSettingValue",
                "AUTOMIX_SETTING_NORMAL"
            )
            .put("videoId", videoId)
            .put("playlistId", "RDAMVM$videoId")
            .put("params", "wAEB")
            .put(
                "watchEndpointMusicSupportedConfigs",
                org.json.JSONObject().put(
                    "watchEndpointMusicConfig",
                    org.json.JSONObject()
                        .put(
                            "hasPersistentPlaylistPanel",
                            true
                        )
                        .put(
                            "musicVideoType",
                            "MUSIC_VIDEO_TYPE_ATV"
                        )
                )
            )
        val root = postJson(
            "$MUSIC_API/next?key=${config.apiKey}" +
                "&prettyPrint=false",
            body, config
        ) ?: return emptyList()
        val items = mutableListOf<org.json.JSONObject>()
        collectPlaylistPanelItems(root, items)
        data class Counted(
            val artist: OnlineCollectionResult,
            var count: Int,
            val firstIndex: Int
        )
        val counted = linkedMapOf<String, Counted>()
        items.forEachIndexed { index, item ->
            val bylines = listOf(
                item.optJSONObject("longBylineText"),
                item.optJSONObject("shortBylineText")
            )
            for (byline in bylines) {
                val runs = byline?.optJSONArray("runs")
                    ?: continue
                for (i in 0 until runs.length()) {
                    val run = runs.optJSONObject(i)
                        ?: continue
                    val name = run.optString("text").trim()
                    val browseId = run
                        .optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId")
                        ?.takeIf { it.startsWith("UC") }
                        ?: continue
                    if (name.isBlank() ||
                        browseId == seedChannelId
                    ) {
                        continue
                    }
                    val existing = counted[browseId]
                    if (existing != null) {
                        existing.count++
                    } else {
                        val thumbs = thumbnailVariants(item)
                        counted[browseId] = Counted(
                            artist = OnlineCollectionResult(
                                kind =
                                    OnlineCollectionKind
                                        .ARTIST,
                                url = "https://music." +
                                    "youtube.com/channel/" +
                                    browseId,
                                title = name,
                                subtitle = "Artista",
                                thumbnailUrl = thumbs.small,
                                thumbnailLargeUrl =
                                    thumbs.large
                            ),
                            count = 1,
                            firstIndex = index
                        )
                    }
                }
                // longByline ya trae los artistas; el
                // corto repetiría los mismos.
                break
            }
        }
        return counted.values
            .sortedWith(
                compareByDescending<Counted> { it.count }
                    .thenBy { it.firstIndex }
            )
            .map { it.artist }
            .take(12)
    }

    private fun collectPlaylistPanelItems(
        node: Any?,
        out: MutableList<org.json.JSONObject>
    ) {
        when (node) {
            is org.json.JSONObject -> {
                node.optJSONObject(
                    "playlistPanelVideoRenderer"
                )?.let { out += it }
                val keys = node.keys()
                while (keys.hasNext()) {
                    collectPlaylistPanelItems(
                        node.opt(keys.next()), out
                    )
                }
            }
            is org.json.JSONArray -> {
                for (i in 0 until node.length()) {
                    collectPlaylistPanelItems(
                        node.opt(i), out
                    )
                }
            }
        }
    }

    /** Tarjetas de artista estrictas: el browseId UC
     *  tiene que ser el destino de la tarjeta o de su
     *  título, no un artista enlazado dentro de una
     *  fila de canción. */
    private fun parseArtistCards(
        shelf: org.json.JSONObject,
        seedChannelId: String
    ): List<OnlineCollectionResult> =
        renderers(shelf).mapNotNull { item ->
            fun browseOf(
                endpoint: org.json.JSONObject?
            ): String? = endpoint
                ?.optJSONObject("browseEndpoint")
                ?.optString("browseId")
                ?.takeIf { it.startsWith("UC") }
            var browseId = browseOf(
                item.optJSONObject("navigationEndpoint")
            )
            if (browseId == null) {
                val titleRuns = item
                    .optJSONObject("title")
                    ?.optJSONArray("runs")
                if (titleRuns != null) {
                    for (i in 0 until titleRuns.length()) {
                        browseId = browseOf(
                            titleRuns.optJSONObject(i)
                                ?.optJSONObject(
                                    "navigationEndpoint"
                                )
                        )
                        if (browseId != null) break
                    }
                }
            }
            if (browseId == null) {
                val columns = item
                    .optJSONArray("flexColumns")
                val firstRuns = columns
                    ?.optJSONObject(0)
                    ?.optJSONObject(
                        "musicResponsiveListItemFlexColumnRenderer"
                    )
                    ?.optJSONObject("text")
                    ?.optJSONArray("runs")
                if (firstRuns != null) {
                    for (i in 0 until firstRuns.length()) {
                        browseId = browseOf(
                            firstRuns.optJSONObject(i)
                                ?.optJSONObject(
                                    "navigationEndpoint"
                                )
                        )
                        if (browseId != null) break
                    }
                }
            }
            val id = browseId
                ?.takeIf { it != seedChannelId }
                ?: return@mapNotNull null
            val columns = flexRuns(item)
            val title = (
                columns.getOrNull(0)
                    ?.joinToString("")?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: runsText(item.optJSONObject("title"))
                        .trim()
                        .takeIf { it.isNotBlank() }
                ) ?: return@mapNotNull null
            val thumbs = thumbnailVariants(item)
            OnlineCollectionResult(
                kind = OnlineCollectionKind.ARTIST,
                url = "https://music.youtube.com/channel/$id",
                title = title,
                subtitle = "Artista",
                thumbnailUrl = thumbs.small,
                thumbnailLargeUrl = thumbs.large
            )
        }.distinctBy { it.url }

    private fun normalizeShelfTitle(raw: String): String {
        val noAccents = java.text.Normalizer.normalize(
            raw,
            java.text.Normalizer.Form.NFD
        ).replace(
            Regex("\\p{InCombiningDiacriticalMarks}+"),
            ""
        )
        return noAccents.lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private val relatedShelfTitles = setOf(
        "fans might also like",
        "fans also like",
        "similar artists",
        "related artists",
        "you might also like",
        "you may also like",
        "listeners also like",
        "a los fans tambien les gusta",
        "artistas similares",
        "artistas relacionados",
        "tambien te puede gustar",
        "relacionados"
    )

    private val nonRelatedShelfTitles = setOf(
        "top songs",
        "songs",
        "canciones",
        "albums",
        "albumes",
        "singles",
        "sencillos",
        "eps",
        "videos",
        "playlists",
        "listas",
        "about",
        "acerca de",
        "shows",
        "podcasts",
        "episodes",
        "episodios",
        "latest release",
        "ultimo lanzamiento"
    )

    private fun collectShelves(
        node: Any?,
        out: MutableList<org.json.JSONObject>
    ) {
        when (node) {
            is org.json.JSONObject -> {
                node.optJSONObject("musicCarouselShelfRenderer")
                    ?.let { out += it }
                node.optJSONObject("musicShelfRenderer")
                    ?.let { out += it }
                node.optJSONObject("musicGridRenderer")
                    ?.let { out += it }
                val keys = node.keys()
                while (keys.hasNext()) {
                    collectShelves(node.opt(keys.next()), out)
                }
            }
            is org.json.JSONArray -> {
                for (i in 0 until node.length()) {
                    collectShelves(node.opt(i), out)
                }
            }
        }
    }

    private fun shelfTitle(
        shelf: org.json.JSONObject
    ): String {
        val header = shelf.optJSONObject("header")
            ?.optJSONObject(
                "musicCarouselShelfBasicHeaderRenderer"
            )
        val fromHeader =
            runsText(header?.optJSONObject("title")).trim()
        val title = fromHeader.ifBlank {
            runsText(shelf.optJSONObject("title")).trim()
        }
        return title
    }

    fun browseAlbumSongs(browseId: String): List<YTResult> =
        browseAlbumSongsWithYear(browseId).first

    /** Canciones del browse MPREb y, si el header lo da, el año
     *  real del álbum (null = no consta). Mismo browse de
     *  siempre: ningún llamador anterior cambia. */
    fun browseAlbumSongsWithYear(
        browseId: String
    ): Pair<List<YTResult>, Int?> {
        val config = webConfig()
        val body = org.json.JSONObject()
            .put("context", clientContext(config, clean = false))
            .put("browseId", browseId)
        val root = postJson("$MUSIC_API/browse?key=${config.apiKey}&prettyPrint=false", body, config)
            ?: return emptyList<YTResult>() to null
        return parseSongs(root).distinctBy { it.videoId } to
            browseHeaderYear(root)
    }

    /** Año suelto del subtitle del header del browse
     *  (musicDetailHeaderRenderer / musicImmersiveHeaderRenderer,
     *  subtítulo tipo «Álbum · Artista · 2018»), esté donde esté
     *  en el árbol. Null si el header no lo trae. */
    private fun browseHeaderYear(node: Any?): Int? {
        when (node) {
            is org.json.JSONObject -> {
                for (key in listOf(
                    "musicDetailHeaderRenderer",
                    "musicImmersiveHeaderRenderer"
                )) {
                    val header = node.optJSONObject(key) ?: continue
                    extractStandaloneYear(
                        runsText(header.optJSONObject("subtitle"))
                    )?.let { return it }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    browseHeaderYear(node.opt(keys.next()))
                        ?.let { return it }
                }
            }
            is org.json.JSONArray -> {
                for (i in 0 until node.length()) {
                    browseHeaderYear(node.opt(i))?.let { return it }
                }
            }
        }
        return null
    }

    // ---- Parseo de renderers de YouTube Music ----

    private fun collectRenderers(node: Any?, out: MutableList<org.json.JSONObject>) {
        when (node) {
            is org.json.JSONObject -> {
                node.optJSONObject("musicResponsiveListItemRenderer")?.let { out += it }
                // La búsqueda WEB_REMIX con filtro de álbumes/artistas
                // devuelve tarjetas musicTwoRowItemRenderer (sin
                // flexColumns): sin recolectarlas, Álbumes salía vacío.
                node.optJSONObject("musicTwoRowItemRenderer")?.let { out += it }
                val keys = node.keys()
                while (keys.hasNext()) collectRenderers(node.opt(keys.next()), out)
            }
            is org.json.JSONArray -> {
                for (i in 0 until node.length()) collectRenderers(node.opt(i), out)
            }
        }
    }

    private fun renderers(root: org.json.JSONObject): List<org.json.JSONObject> {
        val out = mutableListOf<org.json.JSONObject>()
        collectRenderers(root, out)
        return out
    }

    private fun flexRuns(item: org.json.JSONObject): List<List<String>> {
        val columns = item.optJSONArray("flexColumns") ?: return emptyList()
        val result = mutableListOf<List<String>>()
        for (i in 0 until columns.length()) {
            val runs = columns.optJSONObject(i)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
                ?.optJSONArray("runs")
            val texts = mutableListOf<String>()
            if (runs != null) {
                for (j in 0 until runs.length()) {
                    runs.optJSONObject(j)?.optString("text")?.let { texts += it }
                }
            }
            result += texts
        }
        return result
    }

    /** Texto de un bloque runs de musicTwoRowItemRenderer
     *  (title.runs / subtitle.runs); las flexColumns no aplican a
     *  ese renderer. */
    private fun runsText(block: org.json.JSONObject?): String {
        if (block == null) return ""
        val runs = block.optJSONArray("runs")
        if (runs != null) {
            val sb = StringBuilder()
            for (i in 0 until runs.length()) {
                sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
            }
            return sb.toString()
        }
        return block.optString("simpleText")
    }

    private fun runsList(block: org.json.JSONObject?): List<String> {
        val runs = block?.optJSONArray("runs") ?: return emptyList()
        val texts = mutableListOf<String>()
        for (i in 0 until runs.length()) {
            runs.optJSONObject(i)?.optString("text")?.let { texts += it }
        }
        return texts
    }

    /** browseId/playlistId desde el navigationEndpoint del item
     *  (en two-row vive ahí, no en flexColumns). */
    private fun navString(item: org.json.JSONObject, key: String): String? {
        item.optJSONObject("navigationEndpoint")?.let { nav ->
            findString(nav, key)?.let { return it }
        }
        val titleRuns = item.optJSONObject("title")?.optJSONArray("runs")
        if (titleRuns != null) {
            for (i in 0 until titleRuns.length()) {
                titleRuns.optJSONObject(i)?.optJSONObject("navigationEndpoint")?.let { nav ->
                    findString(nav, key)?.let { return it }
                }
            }
        }
        return findString(item, key)
    }

    private fun findString(node: Any?, key: String): String? {
        when (node) {
            is org.json.JSONObject -> {
                val direct = node.optString(key)
                if (direct.isNotBlank()) return direct
                val keys = node.keys()
                while (keys.hasNext()) {
                    findString(node.opt(keys.next()), key)?.let { return it }
                }
            }
            is org.json.JSONArray -> {
                for (i in 0 until node.length()) {
                    findString(node.opt(i), key)?.let { return it }
                }
            }
        }
        return null
    }

    private data class ThumbVariants(val small: String?, val large: String?)

    /** Variantes de miniatura de un item InnerTube: pequeña
     *  para filas y grande para detalle/Now Playing, de todo
     *  el item (el primer arreglo puede ser un avatar chico). */
    private fun thumbnailVariants(item: org.json.JSONObject): ThumbVariants {
        val candidates = mutableListOf<Triple<String, Int, Int>>()
        fun consider(url: String?, width: Int, height: Int) {
            if (url.isNullOrBlank() || !url.startsWith("http")) return
            candidates += Triple(url, width, height)
        }
        fun walk(node: Any?) {
            when (node) {
                is org.json.JSONObject -> {
                    val thumbs = node.optJSONArray("thumbnails")
                    if (thumbs != null) {
                        for (i in 0 until thumbs.length()) {
                            val t = thumbs.optJSONObject(i) ?: continue
                            consider(
                                t.optString("url"),
                                t.optInt("width"),
                                t.optInt("height")
                            )
                        }
                    }
                    // lockupViewModel: image.sources[].url
                    val sources = node.optJSONArray("sources")
                    if (sources != null) {
                        for (i in 0 until sources.length()) {
                            val t = sources.optJSONObject(i) ?: continue
                            consider(
                                t.optString("url"),
                                t.optInt("width"),
                                t.optInt("height")
                            )
                        }
                    }
                    val keys = node.keys()
                    while (keys.hasNext()) {
                        walk(node.opt(keys.next()))
                    }
                }
                is org.json.JSONArray -> {
                    for (i in 0 until node.length()) {
                        walk(node.opt(i))
                    }
                }
            }
        }
        walk(item)
        if (candidates.isEmpty()) return ThumbVariants(null, null)
        val large = candidates
            .maxByOrNull { it.second.toLong() * it.third.toLong() }?.first
            ?.let { com.aural.player.data.upscaleCoverUrl(it) }
        val small = (candidates
            .sortedBy { it.second.toLong() * it.third.toLong() }
            .firstOrNull { maxOf(it.second, it.third) >= 240 }
            ?: candidates.maxByOrNull {
                it.second.toLong() * it.third.toLong()
            })?.first?.let { com.aural.player.data.smallCoverUrl(it) }
        return ThumbVariants(small, large)
    }

    private val typeLabels = setOf(
        "song", "video", "album", "single", "ep", "playlist", "artist",
        "canción", "álbum", "artista", "sencillo"
    )

    private fun parseDurationSec(runs: List<String>): Long {
        val pattern = Regex("""(\d+):(\d{2})(?::(\d{2}))?""")
        for (run in runs) {
            val match = pattern.find(run.trim()) ?: continue
            val first = match.groupValues[1].toLongOrNull() ?: continue
            val secondPart = match.groupValues[2].toLongOrNull() ?: continue
            val thirdPart = match.groupValues[3].toLongOrNull()
            return if (thirdPart != null) {
                first * 3600 + secondPart * 60 + thirdPart
            } else {
                first * 60 + secondPart
            }
        }
        return 0L
    }

    /** Texto del run que enlaza a un álbum (browseId MPREb),
     *  esté en la columna que esté. */
    private fun albumRunText(item: org.json.JSONObject): String? {
        fun fromRuns(runs: org.json.JSONArray?): String? {
            if (runs == null) return null
            for (j in 0 until runs.length()) {
                val run = runs.optJSONObject(j) ?: continue
                val nav = run.optJSONObject("navigationEndpoint")
                    ?: continue
                val browseId = findString(nav, "browseId")
                if (browseId?.startsWith("MPREb") == true) {
                    return run.optString("text").trim()
                        .takeIf { it.isNotBlank() }
                }
            }
            return null
        }
        val columns = item.optJSONArray("flexColumns")
        if (columns != null) {
            for (i in 0 until columns.length()) {
                val runs = columns.optJSONObject(i)
                    ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                    ?.optJSONObject("text")
                    ?.optJSONArray("runs")
                fromRuns(runs)?.let { return it }
            }
        }
        return fromRuns(
            item.optJSONObject("subtitle")?.optJSONArray("runs")
        )
    }

    private fun parseSongs(root: org.json.JSONObject): List<YTResult> =
        renderers(root).mapNotNull { item ->
            val videoId = item.optJSONObject("playlistItemData")?.optString("videoId")
                ?.takeIf { it.isNotBlank() }
                ?: findString(item, "videoId")
                ?: return@mapNotNull null
            val columns = flexRuns(item)
            val title = columns.getOrNull(0)?.joinToString("")?.trim()
                ?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val metaColumns = columns.drop(1).flatten()
            val metaRuns = metaColumns.map { it.trim() }.filter {
                it.isNotBlank() && it != "•" &&
                    it.lowercase() !in typeLabels &&
                    !Regex("^\\d+:\\d{2}(:\\d{2})?$").matches(it)
            }
            val artist = metaRuns.firstOrNull() ?: "Artista misterioso"
            // Etiqueta de tipo tal cual vino («Song»/«Video»):
            // es la señal de catálogo, y un video suelto no
            // debe inventarse un álbum con el segundo run
            // (canal, vistas...), solo vale el álbum enlazado.
            val typeLabel = metaColumns.map { it.trim().lowercase() }
                .firstOrNull { it in typeLabels }
            val isVideoItem = typeLabel == "video"
            val album = albumRunText(item)
                ?: if (isVideoItem) {
                    null
                } else {
                    metaRuns.getOrNull(1)?.takeIf { it.isNotBlank() }
                }
            val isCatalog = typeLabel == "song" ||
                typeLabel == "canción" || album != null
            val thumbs = thumbnailVariants(item)
            YTResult(
                videoId = videoId,
                title = title,
                artist = artist,
                durationSec = parseDurationSec(metaColumns),
                thumbnailUrl = thumbs.small,
                thumbnailLargeUrl = thumbs.large,
                album = album,
                rawTitle = title,
                isCatalogSong = isCatalog
            )
        }

    private fun parseAlbums(root: org.json.JSONObject): List<OnlineCollectionResult> =
        renderers(root).mapNotNull { item ->
            val browseId = navString(item, "browseId")
            val playlistId = navString(item, "playlistId")
            val isAlbum = browseId?.startsWith("MPREb") == true ||
                playlistId?.startsWith("OLAK") == true
            if (!isAlbum) return@mapNotNull null
            val columns = flexRuns(item)
            // musicTwoRowItemRenderer: título en title.runs y
            // subtítulo en subtitle.runs (sin flexColumns).
            val title = (columns.getOrNull(0)?.joinToString("")?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: runsText(item.optJSONObject("title")).trim().takeIf { it.isNotBlank() })
                ?: return@mapNotNull null
            val subtitleRuns = columns.getOrNull(1)?.takeIf { it.isNotEmpty() }
                ?: runsList(item.optJSONObject("subtitle"))
            val subtitle = subtitleRuns
                .map { it.trim() }
                .filter { it.isNotBlank() && it != "•" && it.lowercase() !in typeLabels }
                .joinToString(" · ")
            // La etiqueta de tipo («Album»/«Single»/«EP»)
            // ya venía en el subtítulo y se tiraba al
            // limpiarlo: ahora se captura para ordenar
            // la discografía sin enseñarla dos veces.
            val releaseType = subtitleRuns
                .map { it.trim().lowercase() }
                .firstOrNull { it in typeLabels }
                ?.let { releaseTypeFromLabel(it) }
                ?: releaseTypeFromTitle(title)
            val url = when {
                playlistId?.startsWith("OLAK") == true ->
                    "https://music.youtube.com/playlist?list=$playlistId"
                browseId != null -> "https://music.youtube.com/browse/$browseId"
                else -> return@mapNotNull null
            }
            val thumbs = thumbnailVariants(item)
            OnlineCollectionResult(
                kind = OnlineCollectionKind.ALBUM,
                url = url,
                title = title,
                subtitle = subtitle,
                thumbnailUrl = thumbs.small,
                thumbnailLargeUrl = thumbs.large,
                // Subtítulo tipo «Álbum · Artista · 2018»: el año
                // suelto es el año real del álbum.
                year = extractStandaloneYear(subtitle),
                releaseType = releaseType
            )
        }

    private fun parseArtists(root: org.json.JSONObject): List<OnlineCollectionResult> =
        renderers(root).mapNotNull { item ->
            val browseId = navString(item, "browseId")
                ?.takeIf { it.startsWith("UC") } ?: return@mapNotNull null
            val columns = flexRuns(item)
            val title = (columns.getOrNull(0)?.joinToString("")?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: runsText(item.optJSONObject("title")).trim().takeIf { it.isNotBlank() })
                ?: return@mapNotNull null
            val thumbs = thumbnailVariants(item)
            OnlineCollectionResult(
                kind = OnlineCollectionKind.ARTIST,
                url = "https://music.youtube.com/channel/$browseId",
                title = title,
                subtitle = "Artista",
                thumbnailUrl = thumbs.small,
                thumbnailLargeUrl = thumbs.large
            )
        }
}

/**
 * Resuelve la URL de audio de un video AL REPRODUCIR (1.3.0). La
 * cola guarda `aural-online://youtube/<videoId>` y el DataSource
 * del servicio llama aquí en el hilo de carga; la URL resuelta se
 * cachea hasta su caducidad para no resolver en cada rango.
 */
object YouTubeStreamResolver {

    data class ResolvedStream(
        val url: String,
        val cacheKey: String,
        val progressive: Boolean = false,
        /** Identidad HTTP con la que se resolvió y sondeó la URL:
         *  viaja hasta Media3 para pedir googlevideo igual que
         *  en la sonda (adaptación LastWave). */
        val requestHeaders: Map<String, String> = BROWSER_HEADERS,
        /** Bitrate/formato reales cuando la candidata viaja
         *  a una descarga: orden, parcial y diagnóstico. */
        val bitrateKbps: Int = 0,
        val formatLabel: String = "M4A",
        val fromCache: Boolean = false
    )

    private data class CachedUrl(
        val url: String,
        val expiresAtMs: Long,
        val diskKey: String,
        /** Bitrate real de la candidata elegida (KBPS, unidades
         *  de NewPipe): lo lee la pill de calidad del Now
         *  Playing. */
        val bitrateKbps: Int = 0,
        /** El stream salió del ahorro temporal (ajuste en
         *  Calidad, ahorro activo, había M4A >= 128 y se eligió
         *  menor): la pill va naranja solo por esta causa. */
        val saverForced: Boolean = false,
        val requestHeaders: Map<String, String> = BROWSER_HEADERS,
        /** Cuándo se resolvió la URL (diagnóstico Jam). */
        val resolvedAtMs: Long = 0L,
        /** Formato real de esta candidata: M4A u OPUS. */
        val formatLabel: String = "M4A",
        /** true si viene de una extracción completa guardada
         *  entera: sabemos si falta Opus o un bitrate. Las
         *  entradas viejas de un solo modo no lo saben. */
        val completeSet: Boolean = false
    )

    /** De dónde salió la última resolución de un video. */
    data class ResolutionInfo(
        val fromCache: Boolean,
        val resolvedAtMs: Long,
        val quality: String,
        val formatLabel: String = "M4A",
        val bitrateKbps: Int = 0,
        /** Toque/resolución hasta URL entregada. */
        val durationMs: Long = 0L,
        /** Resumen de peticiones del extractor sin secretos. */
        val requestSummary: String = "",
        val videoId: String = "",
        val requestedQuality: String = quality,
        val requestedFormat: String = formatLabel,
        val candidatesSummary: String = "",
        val chosenReason: String = "",
        val source: String = if (fromCache) "caché" else "extracción",
        val queueWaitMs: Long = 0L,
        val lockWaitMs: Long = 0L,
        val probeCount: Int = 0,
        val probeMs: Long = 0L,
        val priority: String = "",
        val preferenceGeneration: Long = 0L
    )

    private val lastResolutionInfos =
        java.util.concurrent.ConcurrentHashMap<String, ResolutionInfo>()

    /** Últimos intentos de descarga explícita, sin URL
     *  firmada ni cookies: fase, candidata, HTTP y clase
     *  de error para el diagnóstico copiable. */
    private val lastDownloadDiagnostics =
        java.util.concurrent.ConcurrentLinkedDeque<String>()

    fun noteDownloadDiagnostic(line: String) {
        lastDownloadDiagnostics.addFirst(line)
        while (lastDownloadDiagnostics.size > 12) {
            lastDownloadDiagnostics.pollLast()
        }
    }

    /** Última resolución de ese video, o null si nunca. */
    fun lastResolutionInfo(videoId: String): ResolutionInfo? =
        lastResolutionInfos[videoId]

    /** Estado del último prefetch de un video (diagnóstico):
     *  aceptado, descartado por colchón bajo, caché lista o
     *  falló. Sin esto un descarte silencioso parecía un
     *  prefetch bueno y la siguiente nacía en el segundo 30. */
    data class PrefetchInfo(
        val state: String,
        val atMs: Long
    )

    private val lastPrefetchInfos =
        java.util.concurrent.ConcurrentHashMap<String, PrefetchInfo>()

    fun lastPrefetchInfo(videoId: String): PrefetchInfo? =
        lastPrefetchInfos[videoId]

    /** Hasta qué ms de ese video ha cargado el reproductor
     *  (diagnóstico de la siguiente precargada: bytes reales,
     *  no solo URL resuelta). Lo alimenta MusicService desde
     *  onLoadCompleted con el fin de media de cada carga. */
    private val loadedUntilMsByVideo =
        java.util.concurrent.ConcurrentHashMap<String, Long>()

    fun noteLoadedUntil(videoId: String, mediaEndTimeMs: Long) {
        if (videoId.isBlank() || mediaEndTimeMs <= 0L) return
        loadedUntilMsByVideo.merge(videoId, mediaEndTimeMs) {
            old, incoming -> maxOf(old, incoming)
        }
    }

    fun loadedUntilMs(videoId: String): Long =
        loadedUntilMsByVideo[videoId] ?: 0L

    /** Arranque por fases y generación de intención. No se
     *  resetea por cada rango ni mezcla canciones: una
     *  intención nueva crea otra traza y las pausas antes
     *  del primer sonido se descuentan/anotan. */
    private data class StreamTiming(
        val videoId: String,
        val generation: Long,
        val origin: String,
        val intentElapsedMs: Long,
        var resolutionStartedElapsedMs: Long? = null,
        var resolutionFinishedElapsedMs: Long? = null,
        var loadStartedElapsedMs: Long? = null,
        var firstLoadCompletedElapsedMs: Long? = null,
        var firstLoadDurationMs: Long? = null,
        var cushionReadyElapsedMs: Long? = null,
        var firstSoundElapsedMs: Long? = null,
        var pausedAccumMs: Long = 0L,
        var pauseStartedElapsedMs: Long? = null,
        val pauseIntervals: MutableList<LongRange> =
            java.util.Collections.synchronizedList(mutableListOf()),
        var retries: Int = 0,
        var lastError: String? = null,
        var resolutionAttempts: Int = 0,
        var lastResolutionDurationMs: Long? = null,
        var soundWithoutIntent: Boolean = false
    )

    private val streamTimings =
        java.util.concurrent.ConcurrentHashMap<String, StreamTiming>()
    private val streamTimingGeneration =
        java.util.concurrent.atomic.AtomicLong(0L)

    private fun timingFor(videoId: String): StreamTiming? =
        streamTimings[videoId]

    fun notePlaybackIntent(videoId: String, origin: String) {
        if (videoId.isBlank()) return
        if (soundingVideoId != null &&
            soundingVideoId != videoId
        ) {
            soundingVideoId = null
        }
        val existing = streamTimings[videoId]
        // Una transición automática sobre una traza ya
        // sonada sí es intención nueva; antes de sonar,
        // otra superficie que nombra la misma intención
        // no reinicia el reloj ni borra la resolución.
        if (existing != null &&
            existing.firstSoundElapsedMs == null
        ) {
            return
        }
        if (streamTimings.size > 32) {
            streamTimings.keys.firstOrNull()
                ?.let { streamTimings.remove(it) }
        }
        streamTimings[videoId] = StreamTiming(
            videoId = videoId,
            generation = streamTimingGeneration.incrementAndGet(),
            origin = origin,
            intentElapsedMs =
                android.os.SystemClock.elapsedRealtime()
        )
    }

    internal fun noteResolutionStarted(videoId: String) {
        val timing = timingFor(videoId) ?: run {
            notePlaybackIntent(videoId, "preload")
            timingFor(videoId)
        } ?: return
        if (timing.firstSoundElapsedMs != null) return
        if (timing.resolutionStartedElapsedMs == null ||
            timing.lastError != null
        ) {
            timing.resolutionStartedElapsedMs =
                android.os.SystemClock.elapsedRealtime()
            timing.resolutionFinishedElapsedMs = null
            timing.lastError = null
        }
    }

    internal fun noteResolutionFinished(
        videoId: String,
        error: String? = null
    ) {
        val timing = timingFor(videoId) ?: return
        if (error != null) {
            timing.retries++
            timing.lastError = error
            return
        }
        if (timing.firstSoundElapsedMs != null ||
            timing.resolutionFinishedElapsedMs != null
        ) {
            return
        }
        timing.resolutionFinishedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
    }

    fun noteLoadStarted(videoId: String) {
        if (videoId.isBlank()) return
        val timing = timingFor(videoId) ?: run {
            notePlaybackIntent(videoId, "carga")
            timingFor(videoId)
        } ?: return
        if (timing.loadStartedElapsedMs == null) {
            timing.loadStartedElapsedMs =
                android.os.SystemClock.elapsedRealtime()
        }
    }

    fun noteFirstLoadCompleted(
        videoId: String,
        bytesLoaded: Long,
        loadDurationMs: Long
    ) {
        if (videoId.isBlank() || bytesLoaded <= 0L) return
        // Si la carga completa llega antes de que otra
        // superficie cree la traza, se crea aquí: antes
        // se perdía y el diagnóstico decía «no medido»
        // con la canción ya cargada.
        val timing = timingFor(videoId) ?: run {
            notePlaybackIntent(videoId, "carga")
            timingFor(videoId)
        } ?: return
        if (timing.firstLoadCompletedElapsedMs == null) {
            timing.firstLoadCompletedElapsedMs =
                android.os.SystemClock.elapsedRealtime()
            timing.firstLoadDurationMs = loadDurationMs
        }
    }

    fun noteCushionReady(videoId: String) {
        val timing = timingFor(videoId) ?: return
        if (timing.cushionReadyElapsedMs == null) {
            timing.cushionReadyElapsedMs =
                android.os.SystemClock.elapsedRealtime()
        }
    }

    fun notePlaybackPaused(videoId: String) {
        val timing = timingFor(videoId) ?: return
        if (timing.firstSoundElapsedMs == null &&
            timing.pauseStartedElapsedMs == null
        ) {
            timing.pauseStartedElapsedMs =
                android.os.SystemClock.elapsedRealtime()
        }
    }

    fun notePlaybackResumed(videoId: String) {
        val timing = timingFor(videoId) ?: return
        val pausedAt = timing.pauseStartedElapsedMs ?: return
        val now = android.os.SystemClock.elapsedRealtime()
        timing.pausedAccumMs += now - pausedAt
        timing.pauseIntervals += pausedAt..now
        timing.pauseStartedElapsedMs = null
    }

    fun notePlaybackError(videoId: String, error: String) {
        val timing = timingFor(videoId) ?: return
        timing.retries++
        timing.lastError = error
    }

    fun noteFirstSound(videoId: String) {
        if (videoId.isBlank()) return
        soundingVideoId = videoId
        val timing = timingFor(videoId) ?: run {
            notePlaybackIntent(
                videoId, "sin intención registrada"
            )
            timingFor(videoId)?.also {
                it.soundWithoutIntent = true
            }
        } ?: return
        if (timing.firstSoundElapsedMs == null) {
            notePlaybackResumed(videoId)
            timing.firstSoundElapsedMs =
                android.os.SystemClock.elapsedRealtime()
        }
    }

    private fun StreamTiming.phaseMs(
        atElapsedMs: Long?
    ): String {
        if (atElapsedMs == null) return "no medido"
        var paused = 0L
        synchronized(pauseIntervals) {
            pauseIntervals.forEach { interval ->
                val overlapStart =
                    maxOf(interval.first, intentElapsedMs)
                val overlapEnd =
                    minOf(interval.last, atElapsedMs)
                if (overlapEnd > overlapStart) {
                    paused += overlapEnd - overlapStart
                }
            }
        }
        pauseStartedElapsedMs?.let { pausedAt ->
            if (atElapsedMs > pausedAt) {
                paused += atElapsedMs - pausedAt
            }
        }
        return "${(atElapsedMs - intentElapsedMs - paused)
            .coerceAtLeast(0L)} ms"
    }

    private val BROWSER_HEADERS: Map<String, String> = mapOf(
        "User-Agent" to "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36",
        "Accept" to "*/*",
        "Accept-Language" to "en-US,en;q=0.9"
    )

    /** Cliente HTTP compartido del streaming: sondas del
     *  resolver y Media3 (OkHttpDataSource) comparten pool.
     *  HTTP/1.1 con pool y dispatcher amplios para que cada
     *  rango paralelo de 256 KB use una conexión real: con
     *  HTTP/2 todo se multiplexa en una sola conexión y el
     *  límite por conexión de googlevideo con VPN frena la
     *  canción aunque el enlace dé de sobra. */
    val sharedHttpClient: okhttp3.OkHttpClient =
        okhttp3.OkHttpClient.Builder()
            .protocols(listOf(okhttp3.Protocol.HTTP_1_1))
            .dispatcher(
                okhttp3.Dispatcher().apply {
                    maxRequests = 16
                    maxRequestsPerHost = 10
                }
            )
            .connectionPool(
                okhttp3.ConnectionPool(10, 5, java.util.concurrent.TimeUnit.MINUTES)
            )
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

    /** Cliente de los rangos de streaming: timeouts cortos
     *  (conexión ~4 s, lectura ~5 s entre bytes) para que un
     *  rango muerto aflore enseguida y lo coman la gemela y
     *  la reanudación, en vez de condenar los hilos a los
     *  15/30 s del compartido. Comparte pool y dispatcher
     *  con el compartido (HTTP/1.1, pool amplio); el
     *  resolver y las descargas se quedan en 15/30. */
    val streamingHttpClient: okhttp3.OkHttpClient =
        sharedHttpClient.newBuilder()
            .connectTimeout(4, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .build()

    /** Identidad HTTP del cliente que acuñó la URL (parámetro
     *  `c=` de googlevideo): pedir una URL del cliente
     *  ANDROID con disfraz de navegador es causa clásica de
     *  goteo, rangos zombi y 403. La versión sale del `cver=`
     *  de la propia URL, con el formato de User-Agent de los
     *  client infos del extractor. Sin `c=` reconocible, las
     *  cabeceras de navegador de siempre. */
    private fun headersForStreamUrl(url: String): Map<String, String> {
        val client = queryParam(url, "c")?.uppercase()
        val version = queryParam(url, "cver")
        return when {
            client == "ANDROID" && !version.isNullOrBlank() -> mapOf(
                "User-Agent" to
                    "com.google.android.youtube/$version (Linux; U; Android 12; US) gzip"
            )
            client == "IOS" && !version.isNullOrBlank() -> mapOf(
                "User-Agent" to
                    "com.google.ios.youtube/$version (iPhone14,5; U; CPU iOS 15_6 like Mac OS X;)"
            )
            else -> BROWSER_HEADERS
        }
    }

    private fun queryParam(url: String, name: String): String? {
        val query = url.substringAfter('?', "")
        if (query.isEmpty()) return null
        for (pair in query.split('&')) {
            val eq = pair.indexOf('=')
            if (eq <= 0) continue
            if (pair.substring(0, eq) == name) {
                return try {
                    java.net.URLDecoder.decode(
                        pair.substring(eq + 1), "UTF-8"
                    )
                } catch (_: Exception) {
                    pair.substring(eq + 1)
                }
            }
        }
        return null
    }

    private val cache = java.util.concurrent.ConcurrentHashMap<String, CachedUrl>()
    // Set completo publicado de una vez: un lector sin
    // candado nunca ve medio set marcado completo.
    private val candidateSets =
        java.util.concurrent.ConcurrentHashMap<
            String, List<StreamCandidate>>()
    /** Generación de preferencias con la que se extrajo
     *  cada set. Reaplicar/cambiar preferencia no muta el
     *  ajuste ni deja OPUS sticky: un fallback OPUS de una
     *  generación vieja obliga a redescubrir con extracción
     *  completa antes de volver a elegirlo en Ahorro+M4A. */
    private val candidateSetGenerations =
        java.util.concurrent.ConcurrentHashMap<String, Long>()

    // Caché de resolución persistente: sobrevive al proceso
    // para que reabrir la app no vuelva a pagar la extracción
    // de canciones ya resueltas hoy. TTL máximo 4 h y nunca
    // más allá de la expiración de la propia URL; si una URL
    // persistida falla, el refresco 403/410 la invalida.
    @Volatile
    private var appContext: android.content.Context? = null
    @Volatile
    private var diskCacheLoaded = false

    fun attachContext(context: android.content.Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        if (!diskCacheLoaded) {
            diskCacheLoaded = true
            loadDiskCache()
        }
        // Al cambiar de red (Wi-Fi ↔ datos) la muestra de
        // lentitud deja de valer: se limpia.
        runCatching {
            val cm = context.getSystemService(
                android.content.Context.CONNECTIVITY_SERVICE
            ) as? android.net.ConnectivityManager
            cm?.registerDefaultNetworkCallback(
                object : android.net.ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(
                        network: android.net.Network
                    ) {
                        clearConnectionSamples()
                        // Conexiones del extractor de la red
                        // anterior fuera del pool; las activas
                        // de reproducción no se tocan aquí.
                        NewPipeHttpGate.evictConnections()
                    }

                    override fun onLost(network: android.net.Network) {
                        clearConnectionSamples()
                        NewPipeHttpGate.evictConnections()
                    }
                }
            )
        }
    }

    private val newPipeInitLock = Any()

    @Volatile
    private var newPipeInitialized = false

    /** NewPipe se inicializa una sola vez por proceso, con
     *  el downloader OkHttp compartido. Repetirlo no cambia
     *  IP ni crea sesión nueva; solo tiraba el pool. Si
     *  YouTube bloquea la IP/VPN, el backoff del gate pausa
     *  lo especulativo hasta que el bloqueo pase. */
    fun ensureNewPipeInitialized() {
        if (newPipeInitialized) return
        synchronized(newPipeInitLock) {
            if (newPipeInitialized) return
            runCatching {
                NewPipe.init(NewPipeDownloaderImpl.shared)
            }
            newPipeInitialized = true
        }
    }

    /** Calienta solo DNS/TCP/TLS antes del primer toque.
     *  Quien llama decide red/ahorro: en datos móviles con
     *  ahorro no se llama, nada especulativo. */
    fun warmUpExtractorConnection() {
        ensureNewPipeInitialized()
        utilityExecutor.execute {
            NewPipeHttpGate.warmConnection()
        }
    }

    /** Diagnóstico de resolución alcanzable desde Ajustes:
     *  últimas resoluciones y peticiones, sin URL firmada,
     *  cookies ni visitorData. */
    fun diagnosticSummary(): String {
        val resolutions = lastResolutionInfos.entries
            .sortedByDescending { it.value.resolvedAtMs }
            .take(6)
        return buildString {
            val feed = FeedDiagnostic.summary()
            if (feed.isNotBlank()) {
                appendLine(feed)
                appendLine()
            }
            appendLine(NewPipeHttpGate.diagnosticSummary())
            if (resolutions.isNotEmpty()) {
                appendLine()
                appendLine("Últimas resoluciones:")
                resolutions.forEach { (videoId, info) ->
                    appendLine(
                        "video ${videoId.take(6)}… · pedido " +
                            "${info.requestedQuality}/${info.requestedFormat} · " +
                            "efectivo ${info.quality} · gen ${info.preferenceGeneration} · " +
                            "candidatas ${info.candidatesSummary.ifBlank { "no consta" }} · " +
                            "elegido ${info.formatLabel} ${info.bitrateKbps} kbps · " +
                            "${info.source} · ${info.durationMs} ms" +
                            (info.chosenReason.takeIf { it.isNotBlank() }
                                ?.let { " · $it" } ?: "") +
                            " · cola ${info.queueWaitMs} ms" +
                            " · candado ${info.lockWaitMs} ms" +
                            if (info.probeCount > 0) {
                                " · sondas ${info.probeCount}/${info.probeMs} ms"
                            } else {
                                ""
                            } +
                            (info.priority.takeIf { it.isNotBlank() }
                                ?.let { " · $it" } ?: "") +
                            if (info.requestSummary.isNotBlank()) {
                                " · ${info.requestSummary}"
                            } else {
                                ""
                            }
                    )
                }
            }
            if (lastDownloadDiagnostics.isNotEmpty()) {
                appendLine()
                appendLine("Últimas descargas:")
                lastDownloadDiagnostics.take(8).forEach {
                    appendLine(it)
                }
            }
            val timings = streamTimings.values
                .sortedByDescending { it.intentElapsedMs }
                .take(4)
            if (timings.isNotEmpty()) {
                appendLine()
                appendLine("Arranques recientes por fases:")
                timings.forEach { timing ->
                    appendLine(
                        "video ${timing.videoId.take(6)}… · " +
                            "${timing.origin} · gen ${timing.generation} · " +
                            "resolución " +
                            if (timing.resolutionStartedElapsedMs != null &&
                                timing.resolutionFinishedElapsedMs != null
                            ) {
                                val totalMs =
                                    timing.resolutionFinishedElapsedMs!! -
                                        timing.resolutionStartedElapsedMs!!
                                val lastMs =
                                    timing.lastResolutionDurationMs
                                val gapMs = if (lastMs != null) {
                                    (totalMs - lastMs)
                                        .coerceAtLeast(0L)
                                } else {
                                    0L
                                }
                                "$totalMs ms" +
                                    if (timing.resolutionAttempts > 1 ||
                                        gapMs > 250L
                                    ) {
                                        " (${timing.resolutionAttempts} intentos" +
                                            " · última ${lastMs ?: 0L} ms" +
                                            " · hueco $gapMs ms" +
                                            " antes/entre intentos)"
                                    } else {
                                        ""
                                    }
                            } else {
                                "no medido"
                            } +
                            " · primera carga " +
                            timing.phaseMs(
                                timing.firstLoadCompletedElapsedMs
                            ) +
                            " · colchón listo " +
                            timing.phaseMs(timing.cushionReadyElapsedMs) +
                            " · primer sonido " +
                            if (timing.soundWithoutIntent) {
                                "sonó sin intención registrada"
                            } else {
                                timing.phaseMs(
                                    timing.firstSoundElapsedMs
                                )
                            } +
                            " · primer byte no medido" +
                            if (timing.pausedAccumMs > 0L) {
                                " · pausa descontada ${timing.pausedAccumMs} ms"
                            } else {
                                ""
                            } +
                            if (timing.retries > 0) {
                                " · reintentos ${timing.retries}" +
                                    (timing.lastError?.let { " · $it" } ?: "")
                            } else {
                                ""
                            }
                    )
                }
            }
        }.trim()
    }

    private fun clearConnectionSamples() {
        synchronized(connectionLock) {
            connectionSamples.clear()
            lastGlobalKbps = null
            lastGlobalSampleAtMs = 0L
        }
    }

    private fun diskCacheFile(): java.io.File? =
        appContext?.let {
            java.io.File(it.filesDir, "stream_resolution_cache.json")
        }

    private fun loadDiskCache() {
        val file = diskCacheFile() ?: return
        runCatching {
            if (!file.exists()) return
            val now = System.currentTimeMillis()
            val root = org.json.JSONObject(file.readText())
            val entries = root.optJSONObject("entries") ?: return
            val keys = entries.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = entries.optJSONObject(key) ?: continue
                val expiresAtMs = obj.optLong("expiresAtMs", 0L)
                if (expiresAtMs <= now + 30_000L) continue
                val url = obj.optString("url")
                val diskKey = obj.optString("diskKey")
                if (url.isBlank() || diskKey.isBlank()) continue
                val bitrate = obj.optInt("bitrateKbps", 0)
                val saverForced = obj.optBoolean("saverForced", false)
                // Migración: las claves viejas eran por modo
                // (yt:<id>:quality|saver) y el formato/bitrate
                // vivía en diskKey. La clave nueva es por
                // candidata, para guardar TODAS las de una
                // extracción sin que se pisen entre formatos.
                val diskParts = diskKey.split(":")
                val videoId = diskParts.getOrNull(1)
                    ?.takeIf { diskParts.firstOrNull() == "yt" }
                    ?: key.removePrefix("yt:")
                        .substringBefore(":")
                if (videoId.isBlank()) continue
                val formatLabel = obj.optString("formatLabel")
                    .takeIf { it == "OPUS" || it == "M4A" }
                    ?: when (diskParts.getOrNull(3)) {
                        "WEBMA_OPUS", "OPUS" -> "OPUS"
                        else -> "M4A"
                    }
                val candidateKey = candidateCacheKey(
                    videoId, formatLabel, bitrate, url
                )
                cache[candidateKey] = CachedUrl(
                    url, expiresAtMs, diskKey, bitrate,
                    saverForced = saverForced,
                    requestHeaders = headersForStreamUrl(url),
                    resolvedAtMs = obj.optLong("resolvedAtMs", 0L),
                    formatLabel = formatLabel,
                    completeSet = obj.optBoolean("completeSet", false)
                )
            }
            // Publicar sets completos de disco de una vez.
            val byVideo = cache.entries.groupBy { entry ->
                entry.value.diskKey.split(":").getOrNull(1) ?: ""
            }
            byVideo.forEach { (videoId, entries) ->
                if (videoId.isNotBlank()) {
                    publishCandidateSet(
                        videoId,
                        cachedCandidates(
                            videoId, System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    private fun candidateCacheKey(
        videoId: String,
        formatLabel: String,
        bitrateKbps: Int,
        url: String
    ): String =
        "yt:$videoId:cand:$formatLabel:$bitrateKbps:" +
            Integer.toHexString(url.hashCode())

    private fun persistDiskCache() {
        val file = diskCacheFile() ?: return
        runCatching {
            val now = System.currentTimeMillis()
            val entries = org.json.JSONObject()
            for ((key, cached) in cache) {
                if (cached.expiresAtMs <= now + 30_000L) continue
                entries.put(
                    key,
                    org.json.JSONObject()
                        .put("url", cached.url)
                        .put("expiresAtMs", cached.expiresAtMs)
                        .put("diskKey", cached.diskKey)
                        .put("bitrateKbps", cached.bitrateKbps)
                        .put("saverForced", cached.saverForced)
                        .put("resolvedAtMs", cached.resolvedAtMs)
                        .put("formatLabel", cached.formatLabel)
                        .put("completeSet", cached.completeSet)
                )
            }
            val root = org.json.JSONObject().put("entries", entries)
            file.writeText(root.toString())
        }
    }

    private fun persistDiskCacheAsync() {
        utilityExecutor.execute { persistDiskCache() }
    }

    /** Estado publicado para la pill: solo lo escribe una
     *  resolución urgente/montada, nunca un prefetch. La
     *  generación evita enseñar como vigente una candidata
     *  resuelta con preferencias viejas; la canción que ya
     *  suena conserva su formato real hasta terminar. */
    private data class MountedStreamState(
        val bitrateKbps: Int,
        val formatLabel: String,
        val saverForced: Boolean,
        val preferenceGeneration: Long
    )

    private val mountedStreamStates =
        java.util.concurrent.ConcurrentHashMap<String, MountedStreamState>()

    @Volatile
    private var soundingVideoId: String? = null

    private val preferenceGeneration =
        java.util.concurrent.atomic.AtomicLong(0L)

    @Volatile
    private var currentPreferenceQuality: Boolean = false

    @Volatile
    private var currentPreferenceFormat:
        StreamingFormatPreference = StreamingFormatPreference.M4A

    private fun mountedStateFor(videoId: String): MountedStreamState? {
        val state = mountedStreamStates[videoId] ?: return null
        return if (state.preferenceGeneration ==
            preferenceGeneration.get() ||
            videoId == soundingVideoId
        ) {
            state
        } else {
            null
        }
    }

    fun streamBitrateKbps(videoId: String): Int? =
        mountedStateFor(videoId)?.bitrateKbps?.takeIf { it > 0 }

    fun streamSaverForced(videoId: String): Boolean =
        mountedStateFor(videoId)?.saverForced == true

    fun streamFormatLabel(videoId: String): String? =
        mountedStateFor(videoId)?.formatLabel

    /** Opus de plataforma desde Android 10 (API 29). En
     *  API 26–28 se cae a M4A sin tocar el ajuste guardado. */
    fun opusSupported(): Boolean =
        android.os.Build.VERSION.SDK_INT >= 29

    /** Videos donde el decodificador rechazó Opus en esta
     *  sesión: se resuelven en M4A sin cambiar el ajuste. */
    private val opusRejectedVideos: MutableSet<String> =
        java.util.Collections.newSetFromMap(
            java.util.concurrent.ConcurrentHashMap<String, Boolean>()
        )

    /** Cambiar calidad/formato: generación nueva, se cancela
     *  lo especulativo con preferencias viejas y la
     *  siguiente/preload se re-resuelve desde MusicService
     *  con el ajuste nuevo. Las candidatas válidas se
     *  conservan; la canción que suena no se corta. */
    fun onStreamingPreferenceChanged(
        preferQuality: Boolean = currentPreferenceQuality,
        format: StreamingFormatPreference = currentPreferenceFormat
    ) {
        currentPreferenceQuality = preferQuality
        currentPreferenceFormat = format
        preferenceGeneration.incrementAndGet()
        cancelSpeculativePrefetchTasks()
        NewPipeHttpGate.cancelAllSpeculative()
    }

    @Deprecated("Las candidatas válidas se conservan")
    fun clearAll() {
        onStreamingPreferenceChanged()
    }

    // Medición de conexión para el indicador del Now Playing:
    // throughput real de las cargas del stream (sin gastar
    // datos extra), suavizado con media móvil para que no
    // parpadee. Se reinicia al cambiar de video: sin muestra
    // del video actual, el indicador no se muestra.
    private val connectionLock = Any()

    /** Muestras suavizadas por video: la siguiente canción no
     *  borra la medición de la que está sonando. */
    private val connectionSamples =
        java.util.concurrent.ConcurrentHashMap<String, Double>()

    /** Anota una carga completada del stream de ese video.
     *  Cargas muy cortas (lecturas de caché en disco) no
     *  cuentan: no miden la red. */
    fun noteConnectionLoad(videoId: String, bytesLoaded: Long, loadDurationMs: Long) {
        if (videoId.isBlank() || bytesLoaded < 32L * 1024L || loadDurationMs < 150L) return
        noteConnectionSample(videoId, bytesLoaded, loadDurationMs)
    }

    /** Anota una ventana de lectura de red (~1 s o >=256 KB)
     *  medida durante la reproducción: la pill aparece a los
     *  pocos segundos sin esperar a que una carga complete. */
    fun noteConnectionWindow(videoId: String, bytesLoaded: Long, windowMs: Long) {
        if (videoId.isBlank() || bytesLoaded < 16L * 1024L || windowMs < 50L) return
        noteConnectionSample(videoId, bytesLoaded, windowMs)
    }

    /** Última muestra suavizada global (de cualquier video):
     *  le dice a la siguiente canción si la red viene lenta
     *  para arrancar con la ventana paralela caliente. */
    @Volatile
    private var lastGlobalKbps: Double? = null
    @Volatile
    private var lastGlobalSampleAtMs: Long = 0L
    /** Bitrate del último stream resuelto: la lentitud se
     *  mide contra él, no contra un umbral fijo. */
    @Volatile
    private var lastStreamBitrateKbps: Int = 128

    private fun slowThresholdKbps(): Double =
        2.0 * lastStreamBitrateKbps.coerceAtLeast(1)

    private fun noteConnectionSample(videoId: String, bytesLoaded: Long, durationMs: Long) {
        val sampleKbps = bytesLoaded * 8.0 / durationMs
        synchronized(connectionLock) {
            val previous = connectionSamples[videoId]
            val smoothed =
                if (previous == null) sampleKbps
                else previous * 0.7 + sampleKbps * 0.3
            connectionSamples[videoId] = smoothed
            // Un rango limpio por encima del umbral levanta la
            // señal de lentitud al momento, sin esperar a que
            // el suavizado alcance.
            lastGlobalKbps =
                if (sampleKbps >= slowThresholdKbps()) sampleKbps
                else smoothed
            lastGlobalSampleAtMs = System.currentTimeMillis()
        }
    }

    /** La red viene lenta según el medidor: ahorro temporal
     *  activo o última muestra por debajo de ~2× el bitrate
     *  del stream (googlevideo gotea los rangos a unos
     *  cientos de kbps por diseño: 300 kbps para una canción
     *  de 48 es 6× su consumo, no es lentitud). La muestra
     *  caduca a los ~90 s y se limpia al cambiar de red. */
    fun networkSlowHint(): Boolean {
        if (System.currentTimeMillis() < temporarySaverUntilMs) return true
        val sample = lastGlobalKbps ?: return false
        if (System.currentTimeMillis() - lastGlobalSampleAtMs > 90_000L) {
            return false
        }
        return sample < slowThresholdKbps()
    }

    /** Velocidad suavizada (kbps) del stream de ese video, o
     *  null si aún no hay muestra de ese video. */
    fun connectionKbps(videoId: String): Int? =
        connectionSamples[videoId]?.toInt()

    /** Candado por video: principal, fundido y precarga solo se
     *  turnan cuando resuelven la MISMA canción; canciones
     *  distintas resuelven en paralelo (el candado global
     *  anterior serializaba todo y se sentía como lag/ANR). */
    private val videoLocks = java.util.concurrent.ConcurrentHashMap<String, Any>()

    private fun lockFor(videoId: String): Any =
        videoLocks.computeIfAbsent(videoId) { Any() }
    // Pool de tareas; la extracción especulativa se
    // serializa en NewPipeHttpGate. El pool solo evita que
    // una tarea en espera bloquee persistencia/calentado.
    private val prefetchExecutor = java.util.concurrent.Executors.newFixedThreadPool(3) { runnable ->
        Thread(runnable, "aural-stream-prefetch").apply { isDaemon = true }
    }
    // La siguiente protegida no espera detrás de visibles
    // en el pool; persistencia/calentado tampoco.
    private val sessionPrefetchExecutor =
        java.util.concurrent.Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "aural-stream-session").apply {
                isDaemon = true
            }
        }
    private val utilityExecutor =
        java.util.concurrent.Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "aural-stream-utility").apply {
                isDaemon = true
            }
        }

    /** Tras un rebuffer real, la siguiente resolución baja a ahorro
     *  durante unos minutos; el ajuste del usuario sigue siendo el
     *  techo cuando la red se recupera. */
    @Volatile
    private var temporarySaverUntilMs: Long = 0L

    fun noteRebuffer() {
        temporarySaverUntilMs = System.currentTimeMillis() + 10 * 60_000L
    }

    /** Libertad condicional del ahorro temporal: se levanta
     *  antes de los 10 min cuando la red muestra salud
     *  sostenida (rama sana de la regla ABR) o una canción
     *  suena limpia de principio a fin. */
    fun clearTemporarySaver() {
        temporarySaverUntilMs = 0L
    }

    /** El ahorro temporal está activo (rebuffer real o regla
     *  ABR): la bajada a 48 dentro de la canción en curso se
     *  hace por vía de tiempo en PlaybackManager, nunca en el
     *  refresco a nivel byte. */
    fun isSaverForced(): Boolean =
        System.currentTimeMillis() < temporarySaverUntilMs

    /** Lo urgente manda: con el colchón del reproductor bajo,
     *  MusicService pausa lo especulativo (precargas y ventana
     *  paralela más allá del siguiente rango) hasta que el
     *  colchón recupere salud. La resolución normal al
     *  reproducir nunca se pausa. */
    @Volatile
    private var speculativePausedFlag: Boolean = false

    fun speculativePaused(): Boolean = speculativePausedFlag

    fun setSpeculativePaused(paused: Boolean) {
        speculativePausedFlag = paused
    }

    private data class StreamCandidate(
        val url: String,
        val formatLabel: String,
        val formatToken: String,
        val bitrateKbps: Int,
        val diskKey: String,
        val expiresAtMs: Long,
        val requestHeaders: Map<String, String>,
        val resolvedAtMs: Long,
        val completeSet: Boolean
    ) {
        val formatKey: String get() = "$formatToken:$bitrateKbps"
    }

    private data class ResolutionContext(
        val priority: NewPipeRequestPriority,
        val queueWaitMs: Long = 0L,
        val lockWaitMs: Long = 0L,
        val preferenceGeneration: Long,
        val refresh: Boolean = false
    )

    private class PrefetchTask(
        val videoId: String,
        @Volatile var priority: NewPipeRequestPriority,
        val preferenceGeneration: Long,
        val submittedElapsedMs: Long
    ) {
        @Volatile var future: java.util.concurrent.Future<*>? = null
        val cancelled = java.util.concurrent.atomic.AtomicBoolean(false)
        val protectedSession: Boolean
            get() = priority == NewPipeRequestPriority.SESSION_NEXT
    }

    private val prefetchTasks =
        java.util.concurrent.ConcurrentHashMap<String, PrefetchTask>()

    private val speculativeFailureUntilElapsedMs =
        java.util.concurrent.ConcurrentHashMap<String, Long>()

    private fun cancelSpeculativePrefetchTasks(
        exceptVideoId: String? = null
    ): Int {
        var cancelled = 0
        prefetchTasks.values.forEach { task ->
            if (task.videoId != exceptVideoId &&
                !task.protectedSession &&
                !task.cancelled.getAndSet(true)
            ) {
                cancelled++
                task.future?.cancel(false)
            }
        }
        return cancelled
    }

    private fun cancelQueuedSpeculativeExcept(videoId: String) {
        cancelSpeculativePrefetchTasks(videoId)
    }

    /** Intención interactiva del feed: fuera tareas
     *  especulativas/queue-next encoladas o en curso. La
     *  siguiente protegida de Radio/Party queda intacta. */
    fun cancelSpeculativeForInteractive(): Int =
        cancelSpeculativePrefetchTasks(null)

    fun hasNonSessionPrefetch(): Boolean =
        prefetchTasks.values.any { task ->
            !task.protectedSession &&
                !task.cancelled.get() &&
                task.future?.isDone != true
        }

    /**
     * Pre-resuelve en segundo plano, en serie para lo
     * especulativo. [sessionNext] es solo la siguiente
     * protegida de Radio/Party; [immediateNext] es la
     * siguiente de cola normal: no se descarta por colchón
     * bajo, pero cede ante la canción tocada.
     */
    fun prefetch(
        videoId: String,
        preferQuality: Boolean,
        format: StreamingFormatPreference =
            StreamingFormatPreference.M4A,
        sessionNext: Boolean = false,
        immediateNext: Boolean = false
    ): Boolean {
        if (videoId.isBlank()) return false
        val priority = when {
            sessionNext -> NewPipeRequestPriority.SESSION_NEXT
            immediateNext -> NewPipeRequestPriority.QUEUE_NEXT
            else -> NewPipeRequestPriority.SPECULATIVE
        }
        if (hasUsableCachedCandidate(
                videoId, preferQuality, format
            )
        ) {
            lastPrefetchInfos[videoId] = PrefetchInfo(
                "caché lista", System.currentTimeMillis()
            )
            return true
        }
        if (!sessionNext && !immediateNext &&
            speculativePausedFlag
        ) {
            lastPrefetchInfos[videoId] = PrefetchInfo(
                "descartado (colchón bajo)",
                System.currentTimeMillis()
            )
            return false
        }
        if (!sessionNext &&
            NewPipeHttpGate.speculativeBackoffRemainingMs() > 0L
        ) {
            lastPrefetchInfos[videoId] = PrefetchInfo(
                "descartado (backoff extractor)",
                System.currentTimeMillis()
            )
            return false
        }
        if (!sessionNext) {
            val cooldownUntil =
                speculativeFailureUntilElapsedMs[videoId] ?: 0L
            if (android.os.SystemClock.elapsedRealtime() <
                cooldownUntil
            ) {
                lastPrefetchInfos[videoId] = PrefetchInfo(
                    "descartado (cooldown fallo)",
                    System.currentTimeMillis()
                )
                return false
            }
        }
        val task = PrefetchTask(
            videoId = videoId,
            priority = priority,
            preferenceGeneration = preferenceGeneration.get(),
            submittedElapsedMs =
                android.os.SystemClock.elapsedRealtime()
        )
        while (true) {
            val existing = prefetchTasks.putIfAbsent(videoId, task)
            if (existing == null) break
            if (!existing.cancelled.get() &&
                (existing.future == null ||
                    existing.future?.isDone == false)
            ) {
                if (existing.preferenceGeneration !=
                    preferenceGeneration.get()
                ) {
                    // Protegida de la urgente, no de las
                    // preferencias viejas: se cancela y se
                    // reencola con la generación vigente.
                    existing.cancelled.set(true)
                    existing.future?.cancel(false)
                    NewPipeHttpGate.cancelContextsForVideo(videoId)
                    if (prefetchTasks.replace(
                            videoId, existing, task
                        )
                    ) {
                        break
                    }
                    continue
                }
                if (sessionNext) {
                    existing.priority =
                        NewPipeRequestPriority.SESSION_NEXT
                    NewPipeHttpGate.promoteToSessionNext(videoId)
                } else if (immediateNext &&
                    existing.priority ==
                    NewPipeRequestPriority.SPECULATIVE
                ) {
                    existing.priority =
                        NewPipeRequestPriority.QUEUE_NEXT
                }
                return true
            }
            if (prefetchTasks.replace(videoId, existing, task)) {
                break
            }
        }
        lastPrefetchInfos[videoId] = PrefetchInfo(
            "en curso", System.currentTimeMillis()
        )
        val executor = if (sessionNext) {
            sessionPrefetchExecutor
        } else {
            prefetchExecutor
        }
        task.future = executor.submit(Runnable {
            val startedElapsedMs =
                android.os.SystemClock.elapsedRealtime()
            var lockWaitMs = 0L
            val ok = try {
                if (task.cancelled.get()) {
                    false
                } else {
                    val lockStarted =
                        android.os.SystemClock.elapsedRealtime()
                    synchronized(lockFor(videoId)) {
                        lockWaitMs =
                            android.os.SystemClock.elapsedRealtime() -
                                lockStarted
                        if (task.cancelled.get()) {
                            false
                        } else {
                            resolveStreamInternal(
                                videoId, preferQuality, format,
                                forceFresh = false,
                                excludeUrl = null,
                                priority = task.priority,
                                context = ResolutionContext(
                                    priority = task.priority,
                                    queueWaitMs =
                                        startedElapsedMs -
                                            task.submittedElapsedMs,
                                    lockWaitMs = lockWaitMs,
                                    preferenceGeneration =
                                        task.preferenceGeneration
                                )
                            ) != null
                        }
                    }
                }
            } catch (_: Exception) {
                false
            } catch (_: AssertionError) {
                // Error de la pila de red en segundo plano:
                // prefetch fallido, nunca crash del proceso.
                false
            } catch (_: LinkageError) {
                false
            }
            if (prefetchTasks[videoId] === task) {
                prefetchTasks.remove(videoId)
            }
            if (!ok && !task.protectedSession &&
                !task.cancelled.get() &&
                NewPipeHttpGate
                    .speculativeBackoffRemainingMs() == 0L &&
                NewPipeHttpGate.urgentInFlightCount() == 0
            ) {
                speculativeFailureUntilElapsedMs[videoId] =
                    android.os.SystemClock.elapsedRealtime() +
                        90_000L
            }
            lastPrefetchInfos[videoId] = PrefetchInfo(
                when {
                    ok -> "caché lista"
                    task.cancelled.get() -> "cancelado"
                    else -> "falló"
                },
                System.currentTimeMillis()
            )
        })
        return true
    }

    fun resolve(
        videoId: String,
        preferQuality: Boolean,
        format: StreamingFormatPreference =
            StreamingFormatPreference.M4A
    ): String? = resolveStream(videoId, preferQuality, format)?.url

    /** Resolución urgente: la canción tocada manda. Un hit
     *  de caché válido no espera el candado de una
     *  extracción especulativa de la misma canción; si hay
     *  que extraer, promueve la misma y cancela lo
     *  especulativo de otras. */
    fun resolveStream(
        videoId: String,
        preferQuality: Boolean,
        format: StreamingFormatPreference =
            StreamingFormatPreference.M4A
    ): ResolvedStream? {
        if (videoId.isBlank()) return null
        val generation = preferenceGeneration.get()
        noteResolutionStarted(videoId)
        cancelQueuedSpeculativeExcept(videoId)
        NewPipeHttpGate.beginUrgentIntent(videoId)
        try {
        val cached = resolveStreamInternal(
            videoId, preferQuality, format,
            forceFresh = false, excludeUrl = null,
            priority = NewPipeRequestPriority.URGENT,
            cacheOnly = true,
            context = ResolutionContext(
                priority = NewPipeRequestPriority.URGENT,
                preferenceGeneration = generation
            )
        )
        if (cached != null) {
            noteResolutionFinished(videoId)
            return cached
        }
        val lockStarted = android.os.SystemClock.elapsedRealtime()
        val resolved = synchronized(lockFor(videoId)) {
            resolveStreamInternal(
                videoId, preferQuality, format,
                forceFresh = false, excludeUrl = null,
                priority = NewPipeRequestPriority.URGENT,
                context = ResolutionContext(
                    priority = NewPipeRequestPriority.URGENT,
                    lockWaitMs =
                        android.os.SystemClock.elapsedRealtime() -
                            lockStarted,
                    preferenceGeneration = generation
                )
            )
        }
        noteResolutionFinished(
            videoId,
            if (resolved == null) "resolución sin candidata" else null
        )
        return resolved
        } finally {
            NewPipeHttpGate.endUrgentIntent()
        }
    }

    /** Tras un fallo: candidatas cacheadas sondeadas con
     *  presupuesto corto; el exacto mismo formato/bitrate
     *  solo manda si satisface la preferencia actual o no
     *  hay alternativa que la satisfaga. */
    fun refreshStream(
        videoId: String,
        preferQuality: Boolean,
        format: StreamingFormatPreference,
        failedUrl: String?,
        failedKey: String? = null
    ): ResolvedStream? {
        if (videoId.isBlank()) return null
        val generation = preferenceGeneration.get()
        noteResolutionStarted(videoId)
        cancelQueuedSpeculativeExcept(videoId)
        NewPipeHttpGate.beginUrgentIntent(videoId)
        try {
        val lockStarted = android.os.SystemClock.elapsedRealtime()
        val resolved = synchronized(lockFor(videoId)) {
            if (!failedUrl.isNullOrBlank()) {
                lastFailedUrls[videoId] = failedUrl
                removeCandidateUrl(videoId, failedUrl)
                persistDiskCacheAsync()
            }
            resolveStreamInternal(
                videoId, preferQuality, format,
                forceFresh = false,
                excludeUrl = failedUrl,
                sameFormatKey = formatKeyOf(failedKey),
                priority = NewPipeRequestPriority.URGENT,
                probeCachedFirst = true,
                freshIfCacheMisses = true,
                context = ResolutionContext(
                    priority = NewPipeRequestPriority.URGENT,
                    lockWaitMs =
                        android.os.SystemClock.elapsedRealtime() -
                            lockStarted,
                    preferenceGeneration = generation,
                    refresh = true
                )
            )
        }
        noteResolutionFinished(
            videoId,
            if (resolved == null) "refresco sin candidata" else null
        )
        return resolved
        } finally {
            NewPipeHttpGate.endUrgentIntent()
        }
    }

    /** Formato/bitrate de una clave de caché: el refresco busca
     *  primero el MISMO formato para que los offsets ya
     *  bufferizados sigan válidos. */
    private fun formatKeyOf(diskKey: String?): String? {
        val parts = diskKey?.split(":") ?: return null
        return if (parts.size >= 5) parts[3] + ":" + parts[4] else null
    }

    private fun removeCandidateUrl(videoId: String, url: String) {
        val prefix = "yt:$videoId:"
        cache.entries.removeAll {
            it.key.startsWith(prefix) && it.value.url == url
        }
        candidateSets[videoId]?.let { set ->
            candidateSets[videoId] =
                set.filter { it.url != url }
        }
    }

    private fun publishCandidateSet(
        videoId: String,
        candidates: List<StreamCandidate>,
        generation: Long = preferenceGeneration.get()
    ) {
        candidateSets[videoId] = candidates.toList()
        candidateSetGenerations[videoId] = generation
    }

    private fun opusFallbackNeedsRediscovery(
        videoId: String,
        cached: List<StreamCandidate>,
        first: StreamCandidate?,
        effectiveQuality: Boolean,
        format: StreamingFormatPreference,
        context: ResolutionContext
    ): Boolean {
        if (effectiveQuality ||
            format != StreamingFormatPreference.M4A ||
            first == null ||
            first.formatLabel != "OPUS" ||
            first.bitrateKbps !in 1..70
        ) {
            return false
        }
        val hasLightM4a = cached.any {
            it.formatLabel == "M4A" &&
                it.bitrateKbps in 1..127
        }
        if (hasLightM4a) return false
        val complete = cached.any { it.completeSet }
        val setGeneration = candidateSetGenerations[videoId]
        return context.refresh ||
            !complete ||
            setGeneration == null ||
            setGeneration != context.preferenceGeneration
    }

    /** Candado por video para que la descarga comparta
     *  single-flight con la resolución de streaming. */
    fun <T> withVideoLock(videoId: String, block: () -> T): T =
        synchronized(lockFor(videoId)) { block() }

    fun cancelSpeculativeForDownload(exceptVideoId: String) {
        cancelSpeculativePrefetchTasks(exceptVideoId)
    }

    private fun cachedCandidates(
        videoId: String,
        now: Long
    ): List<StreamCandidate> {
        candidateSets[videoId]?.let { set ->
            return set.filter {
                it.expiresAtMs > now + 30_000L
            }
        }
        val prefix = "yt:$videoId:"
        return cache.entries
            .filter {
                it.key.startsWith(prefix) &&
                    it.value.expiresAtMs > now + 30_000L
            }
            .map { (_, cached) ->
                val token = cached.diskKey.split(":")
                    .getOrNull(3)
                    ?: if (cached.formatLabel == "OPUS") {
                        "WEBMA_OPUS"
                    } else {
                        "M4A"
                    }
                StreamCandidate(
                    url = cached.url,
                    formatLabel = cached.formatLabel,
                    formatToken = token,
                    bitrateKbps = cached.bitrateKbps,
                    diskKey = diskKeyWithMode(cached.diskKey, false),
                    expiresAtMs = cached.expiresAtMs,
                    requestHeaders = cached.requestHeaders,
                    resolvedAtMs = cached.resolvedAtMs,
                    completeSet = cached.completeSet
                )
            }
            .distinctBy { it.url }
    }

    /** Orden de candidatas. En Ahorro manda el gasto de
     *  datos antes que el formato: si no hay M4A 48, OPUS
     *  ~50 gana a M4A 128. En Calidad manda el formato
     *  elegido y el otro formato es respaldo honesto. */
    private fun orderCandidates(
        candidates: List<StreamCandidate>,
        effectiveQuality: Boolean,
        format: StreamingFormatPreference,
        videoId: String,
        sameFormatKey: String?
    ): List<StreamCandidate> {
        val opusAllowed = opusSupported() &&
            videoId !in opusRejectedVideos
        val eligible = candidates.filter { candidate ->
            candidate.formatLabel != "OPUS" || opusAllowed
        }.distinctBy { it.url }
        fun known(list: List<StreamCandidate>) =
            list.filter { it.bitrateKbps > 0 }
        val m4a = eligible.filter { it.formatLabel == "M4A" }
        val opus = eligible.filter { it.formatLabel == "OPUS" }
        val m4aQuality = known(m4a)
            .filter { it.bitrateKbps >= 128 }
            .sortedBy { it.bitrateKbps }
        val m4aSaver = known(m4a)
            .filter { it.bitrateKbps < 128 }
            .sortedBy { it.bitrateKbps }
        val m4aSaverDesc = m4aSaver.sortedByDescending {
            it.bitrateKbps
        }
        val opusSaver = known(opus)
            .filter { it.bitrateKbps <= 70 }
            .sortedBy { it.bitrateKbps }
        val opusMid = known(opus)
            .filter { it.bitrateKbps in 71..160 }
            .sortedBy { it.bitrateKbps }
        val opusQuality = known(opus)
            .filter { it.bitrateKbps <= 160 }
            .sortedByDescending { it.bitrateKbps }
        val opusHigh = known(opus)
            .filter { it.bitrateKbps > 160 }
            .sortedBy { it.bitrateKbps }
        val unknown = eligible
            .filter { it.bitrateKbps <= 0 }
            .sortedBy { it.formatLabel }
        val preferred = when {
            !effectiveQuality &&
                format == StreamingFormatPreference.OPUS &&
                opusAllowed ->
                opusSaver + m4aSaver + m4aQuality +
                    opusMid + opusHigh + unknown
            !effectiveQuality && opusAllowed ->
                m4aSaver + opusSaver + m4aQuality +
                    opusMid + opusHigh + unknown
            !effectiveQuality ->
                m4aSaver + m4aQuality + unknown
            format == StreamingFormatPreference.OPUS &&
                opusAllowed ->
                opusQuality + m4aQuality + m4aSaverDesc +
                    opusHigh + unknown
            opusAllowed ->
                m4aQuality + opusQuality + m4aSaverDesc +
                    opusHigh + unknown
            else ->
                m4aQuality + m4aSaverDesc + unknown
        }.distinctBy { it.url }
        if (sameFormatKey == null) return preferred
        val sameToken = sameFormatKey.substringBefore(":")
        val targetBitrate = sameFormatKey
            .substringAfter(":", "")
            .toIntOrNull()
        val exact = preferred.filter {
            it.formatKey == sameFormatKey
        }
        val sameFormat = preferred.filter {
            it.formatToken == sameToken &&
                it.formatKey != sameFormatKey
        }.sortedWith(
            compareBy<StreamCandidate> {
                if (it.bitrateKbps <= 0 || targetBitrate == null) {
                    Int.MAX_VALUE
                } else {
                    kotlin.math.abs(it.bitrateKbps - targetBitrate)
                }
            }.thenBy { preferred.indexOf(it) }
        )
        val rest = preferred.filter {
            it.formatToken != sameToken
        }
        val exactFirst = exact + sameFormat + rest
        val satisfying = preferred.filter {
            candidateSatisfiesPreference(
                it, effectiveQuality, format, videoId
            )
        }
        // Conservar offsets no puede violar Ahorro/Calidad
        // si existe una alternativa que sí cumple. Tras el
        // exacto manda la preferencia, no la cercanía de
        // formato: M4A256 no gana a OPUS50 en Ahorro.
        val exactSatisfying = exact.filter {
            candidateSatisfiesPreference(
                it, effectiveQuality, format, videoId
            )
        }
        return when {
            exactSatisfying.isNotEmpty() ->
                (exactSatisfying + satisfying + preferred)
                    .distinctBy { it.url }
            satisfying.isNotEmpty() ->
                (satisfying + exactFirst)
                    .distinctBy { it.url }
            else -> exactFirst.distinctBy { it.url }
        }
    }

    private fun candidateSatisfiesPreference(
        candidate: StreamCandidate,
        effectiveQuality: Boolean,
        format: StreamingFormatPreference,
        videoId: String
    ): Boolean {
        if (candidate.formatLabel == "OPUS" &&
            (!opusSupported() || videoId in opusRejectedVideos)
        ) {
            return false
        }
        return if (effectiveQuality) {
            when (format) {
                StreamingFormatPreference.OPUS ->
                    candidate.formatLabel == "OPUS" &&
                        candidate.bitrateKbps >= 128
                StreamingFormatPreference.M4A ->
                    candidate.formatLabel == "M4A" &&
                        candidate.bitrateKbps >= 128
            }
        } else if (format == StreamingFormatPreference.M4A) {
            // Ahorro+M4A: solo M4A ligero satisface de
            // verdad. OPUS 50/70 es fallback por canción,
            // nunca una satisfacción sticky que bloquee
            // descubrir M4A 48 en un intento nuevo.
            candidate.formatLabel == "M4A" &&
                candidate.bitrateKbps in 1..70
        } else {
            // Ahorro+OPUS: promesa de datos; M4A ligero
            // también la cumple como respaldo. Un M4A
            // parcial de 71..127 no bloquea descubrir
            // M4A 48 u OPUS 50 en extracción completa.
            candidate.bitrateKbps in 1..70
        }
    }

    private fun hasUsableCachedCandidate(
        videoId: String,
        preferQuality: Boolean,
        format: StreamingFormatPreference
    ): Boolean {
        val now = System.currentTimeMillis()
        val cached = cachedCandidates(videoId, now)
        if (cached.isEmpty()) return false
        val effectiveQuality =
            preferQuality && now >= temporarySaverUntilMs
        val ordered = orderCandidates(
            cached, effectiveQuality, format, videoId, null
        ).filter { it.url != lastFailedUrls[videoId] }
        val first = ordered.firstOrNull() ?: return false
        val rediscovery = opusFallbackNeedsRediscovery(
            videoId, cached, first, effectiveQuality, format,
            ResolutionContext(
                priority = NewPipeRequestPriority.SPECULATIVE,
                preferenceGeneration =
                    preferenceGeneration.get()
            )
        )
        return !rediscovery &&
            (cached.any { it.completeSet } ||
                candidateSatisfiesPreference(
                    first, effectiveQuality, format, videoId
                ))
    }

    private fun candidatesSummary(
        candidates: List<StreamCandidate>
    ): String = candidates
        .distinctBy { it.formatLabel to it.bitrateKbps }
        .sortedWith(
            compareBy<StreamCandidate> { it.formatLabel }
                .thenBy { it.bitrateKbps }
        )
        .joinToString(", ") {
            "${it.formatLabel}${it.bitrateKbps}"
        }
        .ifBlank { "ninguna" }

    private fun chosenReason(
        candidate: StreamCandidate,
        allCandidates: List<StreamCandidate>,
        effectiveQuality: Boolean,
        format: StreamingFormatPreference,
        fromCache: Boolean,
        context: ResolutionContext
    ): String = when {
        context.refresh &&
            candidateSatisfiesPreference(
                candidate, effectiveQuality, format,
                candidateVideoId(candidate)
            ) -> "refresh respeta preferencia"
        !effectiveQuality &&
            format == StreamingFormatPreference.M4A &&
            candidate.formatLabel == "OPUS" &&
            allCandidates.none {
                it.formatLabel == "M4A" &&
                    it.bitrateKbps in 1..127
            } -> "sin M4A48; OPUS ahorro antes que M4A128"
        !effectiveQuality && candidate.bitrateKbps >= 128 ->
            "sin candidata de ahorro"
        !opusSupported() && candidate.formatLabel == "M4A" ->
            "Android 8/9 sin OPUS"
        fromCache -> "caché completa/válida"
        else -> "extracción"
    }

    private fun candidateVideoId(
        candidate: StreamCandidate
    ): String = candidate.diskKey.split(":").getOrNull(1) ?: ""

    private fun deliverCandidate(
        videoId: String,
        candidate: StreamCandidate,
        allCandidates: List<StreamCandidate>,
        preferQuality: Boolean,
        effectiveQuality: Boolean,
        fromCache: Boolean,
        startedElapsedMs: Long,
        format: StreamingFormatPreference,
        context: ResolutionContext,
        probeCount: Int = 0,
        probeMs: Long = 0L
    ): ResolvedStream {
        val saverForced = preferQuality && !effectiveQuality &&
            candidate.bitrateKbps in 1..127 &&
            allCandidates.any {
                it.bitrateKbps >= 128 ||
                    (candidate.formatLabel == "OPUS" &&
                        it.formatLabel == "OPUS" &&
                        it.bitrateKbps > candidate.bitrateKbps)
            }
        // Prefetch no escribe la pill. Solo la resolución
        // urgente que monta/suena publica formato real.
        if (context.priority == NewPipeRequestPriority.URGENT) {
            lastFailedUrls.remove(videoId)
            speculativeFailureUntilElapsedMs.remove(videoId)
            mountedStreamStates[videoId] = MountedStreamState(
                bitrateKbps = candidate.bitrateKbps,
                formatLabel = candidate.formatLabel,
                saverForced = saverForced,
                preferenceGeneration =
                    context.preferenceGeneration
            )
            if (candidate.bitrateKbps > 0) {
                lastStreamBitrateKbps = candidate.bitrateKbps
            }
        }
        val metrics = NewPipeHttpGate.metricsFor(
            videoId, context.priority, startedElapsedMs
        )
        val info = ResolutionInfo(
            fromCache = fromCache,
            resolvedAtMs = System.currentTimeMillis(),
            quality = if (effectiveQuality) "quality" else "saver",
            formatLabel = candidate.formatLabel,
            bitrateKbps = candidate.bitrateKbps,
            durationMs = android.os.SystemClock.elapsedRealtime() -
                startedElapsedMs,
            requestSummary = if (metrics.isEmpty()) {
                "sin petición del extractor"
            } else {
                "${metrics.size} peticiones · " +
                    "${metrics.sumOf { it.durationMs }} ms · " +
                    "${metrics.sumOf { it.responseBytes }} B cuerpo"
            },
            videoId = videoId,
            requestedQuality =
                if (preferQuality) "quality" else "saver",
            requestedFormat = format.name,
            candidatesSummary = candidatesSummary(
                allCandidates.filter { candidate ->
                    candidate.formatLabel != "OPUS" ||
                        (opusSupported() &&
                            videoId !in opusRejectedVideos)
                }
            ),
            chosenReason = chosenReason(
                candidate, allCandidates, effectiveQuality,
                format, fromCache, context
            ),
            source = when {
                probeCount > 0 && fromCache -> "caché+sonda"
                probeCount > 0 -> "extracción+sonda"
                fromCache -> "caché"
                else -> "extracción"
            },
            queueWaitMs = context.queueWaitMs,
            lockWaitMs = context.lockWaitMs,
            probeCount = probeCount,
            probeMs = probeMs,
            priority = context.priority.name.lowercase(),
            preferenceGeneration = context.preferenceGeneration
        )
        if (context.priority == NewPipeRequestPriority.URGENT) {
            timingFor(videoId)?.let { timing ->
                timing.resolutionAttempts++
                timing.lastResolutionDurationMs =
                    info.durationMs
            }
        }
        if (context.priority == NewPipeRequestPriority.URGENT ||
            context.priority ==
            NewPipeRequestPriority.SESSION_NEXT
        ) {
            if (lastResolutionInfos.size > 32) {
                lastResolutionInfos.keys.firstOrNull()
                    ?.let { lastResolutionInfos.remove(it) }
            }
            lastResolutionInfos[videoId] = info
        }
        return ResolvedStream(
            candidate.url,
            candidate.diskKey,
            false,
            candidate.requestHeaders
        )
    }

    private fun deliverRediscoveryFallback(
        videoId: String,
        usable: List<StreamCandidate>,
        cached: List<StreamCandidate>,
        preferQuality: Boolean,
        effectiveQuality: Boolean,
        startedElapsedMs: Long,
        format: StreamingFormatPreference,
        context: ResolutionContext
    ): ResolvedStream? {
        var probeCount = 0
        var probeMs = 0L
        val deadline =
            android.os.SystemClock.elapsedRealtime() + 1_500L
        for (candidate in usable) {
            if (probeCount >= 2) break
            val remaining = deadline -
                android.os.SystemClock.elapsedRealtime()
            if (remaining <= 0L) break
            val probeStarted =
                android.os.SystemClock.elapsedRealtime()
            probeCount++
            val ok = probeCandidate(
                candidate.url,
                candidate.requestHeaders,
                remaining
            )
            probeMs += android.os.SystemClock.elapsedRealtime() -
                probeStarted
            if (!ok) {
                removeCandidateUrl(videoId, candidate.url)
                continue
            }
            return deliverCandidate(
                videoId, candidate, cached,
                preferQuality, effectiveQuality,
                fromCache = true,
                startedElapsedMs = startedElapsedMs,
                format = format,
                context = context,
                probeCount = probeCount,
                probeMs = probeMs
            )
        }
        return null
    }

    private fun resolveStreamInternal(
        videoId: String,
        preferQuality: Boolean,
        format: StreamingFormatPreference,
        forceFresh: Boolean,
        excludeUrl: String?,
        sameFormatKey: String? = null,
        priority: NewPipeRequestPriority =
            NewPipeRequestPriority.URGENT,
        probeCachedFirst: Boolean = false,
        freshIfCacheMisses: Boolean = true,
        cacheOnly: Boolean = false,
        context: ResolutionContext = ResolutionContext(
            priority = priority,
            preferenceGeneration = preferenceGeneration.get()
        )
    ): ResolvedStream? {
        if (videoId.isBlank()) return null
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        val now = System.currentTimeMillis()
        val effectiveQuality =
            preferQuality && now >= temporarySaverUntilMs
        val effectiveExclude = excludeUrl ?: lastFailedUrls[videoId]
        var rediscoveryFallback: List<StreamCandidate> =
            emptyList()
        var rediscoveryCached: List<StreamCandidate> =
            emptyList()
        if (!forceFresh) {
            val cached = cachedCandidates(videoId, now)
            val ordered = orderCandidates(
                cached, effectiveQuality, format,
                videoId, sameFormatKey
            ).sortedBy { it.url == effectiveExclude }
            val usable = ordered.filter {
                it.url != effectiveExclude
            }
            val first = usable.firstOrNull()
            val complete = cached.any { it.completeSet }
            // Una caché vieja de un solo candidato no debe
            // esconder el formato/calidad recién elegido: si
            // no satisface el ajuste y no sabemos si la
            // extracción traía algo mejor, se extrae fresco.
            val rediscovery = opusFallbackNeedsRediscovery(
                videoId, cached, first, effectiveQuality,
                format, context
            )
            if (rediscovery) {
                // No entregar OPUS cacheado todavía: primero
                // extracción completa; si trae M4A 48 gana.
                // Solo si la extracción falla se vuelve a
                // este fallback ya conocido.
                rediscoveryFallback = usable
                rediscoveryCached = cached
            }
            val cacheUsable = first != null && !rediscovery &&
                (complete || probeCachedFirst ||
                    candidateSatisfiesPreference(
                        first, effectiveQuality, format, videoId
                    ))
            if (cacheUsable) {
                var probeCount = 0
                var probeMs = 0L
                val probeDeadline =
                    android.os.SystemClock.elapsedRealtime() + 1_500L
                for (candidate in usable) {
                    if (probeCachedFirst) {
                        if (probeCount >= 2) break
                        val remaining = probeDeadline -
                            android.os.SystemClock.elapsedRealtime()
                        if (remaining <= 0L) break
                        val probeStarted =
                            android.os.SystemClock.elapsedRealtime()
                        probeCount++
                        val ok = probeCandidate(
                            candidate.url,
                            candidate.requestHeaders,
                            remaining
                        )
                        probeMs +=
                            android.os.SystemClock.elapsedRealtime() -
                                probeStarted
                        if (!ok) {
                            removeCandidateUrl(videoId, candidate.url)
                            continue
                        }
                    }
                    return deliverCandidate(
                        videoId, candidate, cached,
                        preferQuality, effectiveQuality,
                        fromCache = true,
                        startedElapsedMs = startedElapsedMs,
                        format = format,
                        context = context,
                        probeCount = probeCount,
                        probeMs = probeMs
                    )
                }
                persistDiskCacheAsync()
                if (!freshIfCacheMisses || cacheOnly) return null
            }
        }
        if (cacheOnly) return null
        return try {
            ensureNewPipeInitialized()
            val service: StreamingService =
                NewPipe.getService("YouTube")
            // Arranque rápido: la primera candidata se entrega
            // SIN sonda. La sonda corta queda para respaldos.
            // Sin escalera InnerTube de reproducción, sin
            // PoToken/BotGuard y sin descifrado de firmas.
            val streamInfo = NewPipeHttpGate.withPriority(
                priority, videoId
            ) {
                StreamInfo.getInfo(
                    service,
                    "https://www.youtube.com/watch?v=$videoId"
                )
            }
            val freshNow = System.currentTimeMillis()
            val allCandidates = allStreamCandidates(
                videoId, streamInfo, freshNow
            )
            if (allCandidates.isEmpty()) {
                android.util.Log.e(
                    "YouTubeStreamResolver",
                    "Sin candidatas M4A/Opus para $videoId"
                )
                return deliverRediscoveryFallback(
                    videoId, rediscoveryFallback,
                    rediscoveryCached, preferQuality,
                    effectiveQuality, startedElapsedMs,
                    format, context
                )
            }
            // Se guardan TODAS las candidatas de la extracción
            // con su expiración: cambiar formato/calidad o
            // caer a respaldo no re-resuelve. La clave de
            // bytes sigue separada por formato+bitrate.
            publishCandidateSet(
                videoId, allCandidates,
                context.preferenceGeneration
            )
            val prefix = "yt:$videoId:"
            cache.keys.removeAll { it.startsWith(prefix) }
            allCandidates.forEach { candidate ->
                cache[candidateCacheKey(
                    videoId,
                    candidate.formatLabel,
                    candidate.bitrateKbps,
                    candidate.url
                )] = CachedUrl(
                    url = candidate.url,
                    expiresAtMs = candidate.expiresAtMs,
                    diskKey = candidate.diskKey,
                    bitrateKbps = candidate.bitrateKbps,
                    requestHeaders = candidate.requestHeaders,
                    resolvedAtMs = candidate.resolvedAtMs,
                    formatLabel = candidate.formatLabel,
                    completeSet = true
                )
            }
            persistDiskCacheAsync()
            val ordered = orderCandidates(
                allCandidates, effectiveQuality, format,
                videoId, sameFormatKey
            ).sortedBy { it.url == effectiveExclude }
            val usable = ordered.filter {
                it.url != effectiveExclude
            }
            var considered = 0
            var probeCount = 0
            var probeMs = 0L
            val probeDeadline =
                android.os.SystemClock.elapsedRealtime() + 1_500L
            for (candidate in usable) {
                considered++
                if (considered > 6) break
                if (considered > 1) {
                    if (probeCount >= 2) break
                    val remaining = probeDeadline -
                        android.os.SystemClock.elapsedRealtime()
                    if (remaining <= 0L) break
                    val probeStarted =
                        android.os.SystemClock.elapsedRealtime()
                    probeCount++
                    val ok = probeCandidate(
                        candidate.url,
                        candidate.requestHeaders,
                        remaining
                    )
                    probeMs +=
                        android.os.SystemClock.elapsedRealtime() -
                            probeStarted
                    if (!ok) continue
                }
                return deliverCandidate(
                    videoId, candidate, allCandidates,
                    preferQuality, effectiveQuality,
                    fromCache = false,
                    startedElapsedMs = startedElapsedMs,
                    format = format,
                    context = context,
                    probeCount = probeCount,
                    probeMs = probeMs
                )
            }
            deliverRediscoveryFallback(
                videoId, rediscoveryFallback,
                rediscoveryCached, preferQuality,
                effectiveQuality, startedElapsedMs,
                format, context
            ) ?: run {
                android.util.Log.e(
                    "YouTubeStreamResolver",
                    "Ninguna URL respondió para $videoId"
                )
                null
            }
        } catch (e: Exception) {
            android.util.Log.e(
                "YouTubeStreamResolver",
                "No se pudo resolver $videoId: ${e.message}"
            )
            deliverRediscoveryFallback(
                videoId, rediscoveryFallback,
                rediscoveryCached, preferQuality,
                effectiveQuality, startedElapsedMs,
                format, context
            )
        } catch (e: AssertionError) {
            // AssertionError de Okio/OkHttp al resolver: sin
            // candidata y error de reproducción normal, no
            // crash en el hilo de carga.
            android.util.Log.e(
                "YouTubeStreamResolver",
                "Error de red recuperable resolviendo $videoId: $e",
                e
            )
            deliverRediscoveryFallback(
                videoId, rediscoveryFallback,
                rediscoveryCached, preferQuality,
                effectiveQuality, startedElapsedMs,
                format, context
            )
        } catch (e: LinkageError) {
            android.util.Log.e(
                "YouTubeStreamResolver",
                "Error de red recuperable resolviendo $videoId: $e",
                e
            )
            deliverRediscoveryFallback(
                videoId, rediscoveryFallback,
                rediscoveryCached, preferQuality,
                effectiveQuality, startedElapsedMs,
                format, context
            )
        }
    }

    /** Todas las candidatas de streaming de una extracción:
     *  M4A y Opus en WebM (WEBMA_OPUS exacto del extractor;
     *  nunca WEBMA genérico, que podría ser Vorbis). Las
     *  descargas usan su propia selección M4A y no se tocan:
     *  el usuario nunca recibe WebM como descarga. */
    private fun allStreamCandidates(
        videoId: String,
        streamInfo: StreamInfo,
        now: Long
    ): List<StreamCandidate> =
        streamInfo.audioStreams.mapNotNull { audioStream ->
            val url = audioStream.content
                ?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val formatLabel: String
            val formatToken: String
            when (audioStream.format) {
                MediaFormat.M4A -> {
                    formatLabel = "M4A"
                    formatToken = "M4A"
                }
                MediaFormat.WEBMA_OPUS -> {
                    formatLabel = "OPUS"
                    formatToken = "WEBMA_OPUS"
                }
                else -> return@mapNotNull null
            }
            val bitrate = audioStream.averageBitrate
            val realMode =
                if (bitrate >= 128) "quality" else "saver"
            StreamCandidate(
                url = url,
                formatLabel = formatLabel,
                formatToken = formatToken,
                bitrateKbps = bitrate,
                diskKey = diskKeyWithMode(
                    "yt:$videoId:$realMode:$formatToken:$bitrate",
                    false
                ),
                expiresAtMs = minOf(
                    expiryMs(url, now),
                    now + 4 * 3_600_000L
                ),
                requestHeaders = headersForStreamUrl(url),
                resolvedAtMs = now,
                completeSet = true
            )
        }.distinctBy { it.url }

    /** Clave de caché con modo: el motor simple solo usa
     *  directo; el sufijo se conserva para que las claves
     *  viejas con :prog no se mezclen con las directas. */
    private fun diskKeyWithMode(diskKey: String, progressive: Boolean): String {
        val base = diskKey.removeSuffix(":direct").removeSuffix(":prog")
        return base + if (progressive) ":prog" else ":direct"
    }

    /** Prueba corta de una URL de respaldo: misma identidad
     *  HTTP que reproducirá Media3 y solo los primeros bytes
     *  del rango inicial. La primera candidata ya no se
     *  sondea (arranque rápido); esto solo filtra respaldos
     *  muertos sin pagar una descarga que se bota. */
    private fun probeCandidate(
        url: String,
        headers: Map<String, String>,
        timeoutMs: Long = 1_500L
    ): Boolean = probeRange(url, 0L, headers, timeoutMs).ok

    private data class ProbeRangeResult(val ok: Boolean, val totalLength: Long?)

    /** Lee como máximo [PROBE_BYTES] del rango pedido (o
     *  hasta el fin del archivo si es menor): ok solo si
     *  llegan todos los bytes pedidos. */
    private fun probeRange(
        url: String,
        start: Long,
        headers: Map<String, String>,
        timeoutMs: Long = 1_500L
    ): ProbeRangeResult {
        val requestBuilder = okhttp3.Request.Builder()
            .url(url)
            .header("Range", "bytes=$start-${start + PROBE_BYTES - 1}")
        headers.forEach { (name, value) ->
            requestBuilder.header(name, value)
        }
        return try {
            val call = sharedHttpClient.newCall(requestBuilder.build())
            call.timeout().timeout(
                timeoutMs.coerceAtLeast(1L),
                java.util.concurrent.TimeUnit.MILLISECONDS
            )
            call.execute().use { response ->
                    if (response.code !in 200..299) {
                        ProbeRangeResult(false, null)
                    } else {
                        val total = response.header("Content-Range")
                            ?.substringAfterLast("/")
                            ?.toLongOrNull()
                        val expected = if (total != null) {
                            minOf(PROBE_BYTES, (total - start).coerceAtLeast(0L))
                        } else {
                            PROBE_BYTES
                        }
                        var readTotal = 0L
                        response.body?.byteStream()?.use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (readTotal < expected) {
                                val read = input.read(
                                    buffer, 0,
                                    minOf(
                                        buffer.size.toLong(),
                                        expected - readTotal
                                    ).toInt()
                                )
                                if (read < 0) break
                                readTotal += read
                            }
                        }
                        ProbeRangeResult(
                            readTotal >= expected && expected > 0L, total
                        )
                    }
                }
        } catch (_: Exception) {
            ProbeRangeResult(false, null)
        } catch (_: AssertionError) {
            ProbeRangeResult(false, null)
        } catch (_: LinkageError) {
            ProbeRangeResult(false, null)
        }
    }

    /** Orden M4A de descarga según la calidad pedida.
     *  Ahorro: 48 primero y nunca saltar a 128 si hay una
     *  ligera; Calidad: 128 primero. Bitrate desconocido
     *  solo como último recurso, nunca delante de una
     *  candidata conocida. */
    private fun orderM4aForDownload(
        candidates: List<StreamCandidate>,
        preferQuality: Boolean
    ): List<StreamCandidate> {
        val m4a = candidates
            .filter { it.formatLabel == "M4A" }
            .distinctBy { it.url }
        fun bucket(c: StreamCandidate): Int = when {
            c.bitrateKbps <= 0 -> 5
            preferQuality && c.bitrateKbps >= 128 -> 0
            preferQuality && c.bitrateKbps in 71..127 -> 1
            preferQuality -> 2
            c.bitrateKbps in 48..70 -> 0
            c.bitrateKbps in 1..47 -> 1
            c.bitrateKbps in 71..127 -> 2
            else -> 3
        }
        return m4a.sortedWith(
            compareBy<StreamCandidate> { bucket(it) }
                .thenBy {
                    // En los buckets de respaldo manda el más
                    // cercano por debajo; en el principal, el
                    // menor que cumple (ahorro de datos).
                    if (bucket(it) == 0) it.bitrateKbps
                    else -it.bitrateKbps
                }
        )
    }

    private fun StreamCandidate.toDownloadStream(
        fromCache: Boolean
    ): ResolvedStream = ResolvedStream(
        url, diskKey, false, requestHeaders,
        bitrateKbps = bitrateKbps,
        formatLabel = formatLabel,
        fromCache = fromCache
    )

    /** Candidatas M4A para una descarga explícita.
     *
     *  Sin [forceFresh] reutiliza la caché completa/válida
     *  que dejó la reproducción o una extracción anterior
     *  (ahorro: no pagar NewPipe otra vez). Con
     *  [forceFresh] hace una extracción nueva equivalente
     *  a la urgente de reproducción y devuelve TODAS las
     *  M4A ordenadas, excluyendo las URL ya fallidas: el
     *  reintento de descarga nunca queda atrapado
     *  reutilizando la misma URL envenenada. Nunca OPUS:
     *  el usuario no recibe WebM como descarga. */
    fun m4aCandidatesForDownload(
        videoId: String,
        preferQuality: Boolean,
        forceFresh: Boolean = false,
        excludeUrls: Set<String> = emptySet(),
        cacheOnly: Boolean = false
    ): List<ResolvedStream> {
        if (!forceFresh) {
            val now = System.currentTimeMillis()
            val cached = cachedCandidates(videoId, now)
                .filter {
                    it.url !in excludeUrls &&
                        it.url != lastFailedUrls[videoId] &&
                        it.expiresAtMs > now + 600_000L
                }
            val ordered = orderM4aForDownload(cached, preferQuality)
            val complete = cached.any { it.completeSet }
            val first = ordered.firstOrNull()
            // Caché parcial que no cumple la calidad pedida
            // no esconde una extracción completa: se extrae.
            val satisfies = first != null && if (preferQuality) {
                first.bitrateKbps >= 128
            } else {
                first.bitrateKbps in 1..70
            }
            if (first != null && (complete || satisfies)) {
                return ordered.map { it.toDownloadStream(true) }
            }
            // Solo OPUS cacheado: no sirve para descargar
            // ni bloquea descubrir M4A en extracción.
            if (cacheOnly) return emptyList()
        }
        ensureNewPipeInitialized()
        val service: StreamingService = NewPipe.getService("YouTube")
        val streamInfo = NewPipeHttpGate.withPriority(
            NewPipeRequestPriority.OTHER, videoId
        ) {
            StreamInfo.getInfo(
                service,
                "https://www.youtube.com/watch?v=$videoId"
            )
        }
        cacheExtractedStreamInfo(videoId, streamInfo, excludeUrls)
        val fresh = allStreamCandidates(
            videoId, streamInfo, System.currentTimeMillis()
        ).filter {
            it.url !in excludeUrls &&
                it.url != lastFailedUrls[videoId]
        }
        return orderM4aForDownload(fresh, preferQuality)
            .map { it.toDownloadStream(false) }
    }

    /** Descarga: reutiliza una M4A ya resuelta si cumple
     *  la calidad pedida o si el set completo prueba que
     *  no hay mejor. Nunca entrega OPUS como descarga. */
    fun cachedM4aForDownload(
        videoId: String,
        preferQuality: Boolean
    ): ResolvedStream? =
        m4aCandidatesForDownload(
            videoId, preferQuality, cacheOnly = true
        ).firstOrNull()

    /** Una URL de descarga falló (403/expirada/etc.): sale
     *  de la caché y queda excluida, para que el siguiente
     *  intento pruebe otra candidata o extracción fresca
     *  en vez de la misma URL para siempre. */
    fun invalidateDownloadUrl(videoId: String, url: String) {
        synchronized(lockFor(videoId)) {
            lastFailedUrls[videoId] = url
            removeCandidateUrl(videoId, url)
            persistDiskCacheAsync()
        }
    }

    /** Una extracción de descarga también deja el set
     *  completo en caché de streaming: tocarla después no
     *  vuelve a pagar NewPipe. Las URL excluidas (ya
     *  fallidas en esta descarga) no resucitan en caché. */
    fun cacheExtractedStreamInfo(
        videoId: String,
        streamInfo: StreamInfo,
        excludeUrls: Set<String> = emptySet()
    ) {
        val candidates = allStreamCandidates(
            videoId, streamInfo, System.currentTimeMillis()
        ).filter { it.url !in excludeUrls }
        if (candidates.isEmpty()) return
        synchronized(lockFor(videoId)) {
            publishCandidateSet(videoId, candidates)
            val prefix = "yt:$videoId:"
            cache.keys.removeAll { it.startsWith(prefix) }
            candidates.forEach { candidate ->
                cache[candidateCacheKey(
                    videoId,
                    candidate.formatLabel,
                    candidate.bitrateKbps,
                    candidate.url
                )] = CachedUrl(
                    url = candidate.url,
                    expiresAtMs = candidate.expiresAtMs,
                    diskKey = candidate.diskKey,
                    bitrateKbps = candidate.bitrateKbps,
                    requestHeaders = candidate.requestHeaders,
                    resolvedAtMs = candidate.resolvedAtMs,
                    formatLabel = candidate.formatLabel,
                    completeSet = true
                )
            }
            persistDiskCacheAsync()
        }
    }

    fun invalidate(videoId: String) {
        synchronized(lockFor(videoId)) {
            candidateSets.remove(videoId)
            candidateSetGenerations.remove(videoId)
            cache.keys.removeAll { it.startsWith("yt:$videoId:") }
            mountedStreamStates.remove(videoId)
            persistDiskCacheAsync()
        }
    }

    /** Marca fallida SOLO la URL vigente de ese video: el
     *  reintento elige la siguiente candidata ya cacheada
     *  (otro del formato y último cruzado) sin re-resolver
     *  ni tirar las demás. */
    fun markFailed(videoId: String) {
        synchronized(lockFor(videoId)) {
            val prefix = "yt:$videoId:"
            val currentFormat = mountedStreamStates[videoId]?.formatLabel
            val currentBitrate = mountedStreamStates[videoId]?.bitrateKbps
            val current = cache.entries
                .filter { it.key.startsWith(prefix) }
                .map { it.value }
                .firstOrNull {
                    it.formatLabel == currentFormat &&
                        it.bitrateKbps == currentBitrate
                }
                ?: cache.entries
                    .firstOrNull { it.key.startsWith(prefix) }
                    ?.value
            if (current != null) {
                lastFailedUrls[videoId] = current.url
                removeCandidateUrl(videoId, current.url)
                persistDiskCacheAsync()
            }
        }
    }

    /** El decodificador rechazó Opus en ese video: queda
     *  fuera para esta sesión y el reintento cae a M4A sin
     *  cambiar el ajuste guardado. Devuelve true solo si
     *  lo vigente era Opus y hay caída posible. */
    fun markOpusDecoderRejected(videoId: String): Boolean {
        synchronized(lockFor(videoId)) {
            if (mountedStreamStates[videoId]?.formatLabel != "OPUS") {
                return false
            }
            opusRejectedVideos += videoId
            return true
        }
    }

    /** La canción suena: se olvida la URL fallida de ese video. */
    fun clearFailed(videoId: String) {
        synchronized(lockFor(videoId)) {
            lastFailedUrls.remove(videoId)
        }
    }

    private val lastFailedUrls = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** Sonda corta de respaldos: 16 KB bastan para saber si
     *  googlevideo acepta la URL; la sonda de 512 KB se
     *  descargaba y se botaba en cada arranque. */
    private const val PROBE_BYTES = 16L * 1024L

    private fun expiryMs(url: String, nowMs: Long): Long {
        val expireSec = Regex("[?&]expire=(\\d+)").find(url)
            ?.groupValues?.getOrNull(1)?.toLongOrNull()
        return if (expireSec != null && expireSec > 0L) expireSec * 1000L
        else nowMs + 5 * 60_000L
    }
}
