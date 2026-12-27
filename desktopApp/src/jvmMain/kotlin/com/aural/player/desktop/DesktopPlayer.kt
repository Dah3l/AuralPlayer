package com.aural.player.desktop

import com.aural.player.shared.AppTheme
import com.aural.player.shared.CoverArtClient
import com.aural.player.shared.CrossfadeVisualState
import com.aural.player.shared.CoverStore
import com.aural.player.shared.DesktopPrefs
import com.aural.player.shared.DownloadStatus
import com.aural.player.shared.EditResult
import com.aural.player.shared.LibraryData
import com.aural.player.shared.LibraryStore
import com.aural.player.shared.LocalFiles
import com.aural.player.shared.LrcLibClient
import com.aural.player.shared.LyricsStore
import com.aural.player.shared.HomeStats
import com.aural.player.shared.PlayHistoryStore
import com.aural.player.shared.PlaybackState
import com.aural.player.shared.PlayerActions
import com.aural.player.shared.Playlist
import com.aural.player.shared.PrefsStore
import com.aural.player.shared.RepeatMode
import com.aural.player.shared.Song
import com.aural.player.shared.SongOverride
import com.aural.player.shared.StopMode
import com.aural.player.shared.ListeningStats
import com.aural.player.shared.StatsPeriod
import com.aural.player.shared.SystemDates
import com.aural.player.shared.TopSong
import com.aural.player.shared.YoutubeDownload
import com.aural.player.shared.YoutubeResult
import com.aural.player.shared.OnlineTrack
import java.awt.Desktop
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import javax.imageio.ImageIO
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import com.aural.player.shared.AuralIconStyle
import com.aural.player.shared.AuralIconStyleState

/**
 * Estado y motor de la app de escritorio: biblioteca escaneada, cola,
 * transporte, modos de reproducción, temporizador, ecualizador,
 * favoritas, portadas, letras y edición de tags. El motor es
 * [VlcPlayer]; la UI solo observa el estado y manda intenciones
 * por [PlayerActions].
 */
class DesktopPlayer(private val scope: CoroutineScope) : PlayerActions {

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val vlc = VlcPlayer(
        // El callback `finished` llega en el hilo de eventos de VLC:
        // NUNCA se llama a VLC desde ahí (avanzar a la siguiente
        // canción dentro del callback bloquea el hilo y la app se
        // queda pegada al terminar una canción). Solo se encola el
        // trabajo en la corrutina del reproductor y se vuelve al momento.
        onFinished = { scope.launch { onTrackFinished() } },
        onError = { path ->
            // Fallo asíncrono de VLC (p. ej. red/TLS): estado honesto,
            // nunca "sonando" sobre silencio ni URL cruda en pantalla.
            _state.update {
                it.copy(
                    isPlaying = false,
                    onlineLoading = false,
                    isBuffering = false,
                    error = if (path == "en línea") {
                        "No se pudo reproducir en línea. Revisa la conexión y reintenta."
                    } else {
                        "No se pudo reproducir: $path"
                    }
                )
            }
        },
        onBuffering = { cache ->
            val buffering = cache < 100f && _state.value.currentSong?.isOnline == true
            onlineBuffering = buffering || _state.value.onlineLoading
            _state.update {
                it.copy(isBuffering = buffering, bufferPercent = cache.coerceIn(0f, 100f))
            }
        }
    )
    private var ticker: Job? = null
    private var sleepJob: Job? = null

    // Fundido entre canciones en curso: trabajo de la rampa y
    // destino. Solo existe si un fundido de audio realmente corre
    // (la capa visual se alimenta de su avance).
    private var fadeJob: Job? = null
    private var fadeTargetIndex: Int = -1

    // Datos locales de la PC: historial de escucha (Top 10),
    // preferencias, biblioteca (carpetas + playlists + favoritas +
    // metadatos superpuestos), portadas y letras. Misma carpeta.
    private val dataDir = File(System.getProperty("user.home"), ".auralplayer").absolutePath
    private val history = PlayHistoryStore(dataDir)
    private val prefs = PrefsStore(dataDir)
    private val library = LibraryStore(dataDir)
    private val covers = CoverStore(dataDir)
    private val lyrics = LyricsStore(dataDir)

    // Motor del catálogo (NewPipeExtractor): se inicializa perezoso,
    // en el primer uso, para no tocar la red al abrir la app.
    private val youtube by lazy { YoutubeEngine() }

    // Descargas canceladas por el usuario: el bucle de descarga lo
    // consulta en cada bloque y aborta (borra el parcial).
    private val cancelledDownloads = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val pausedDownloads = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    // Metadatos superpuestos (ediciones que no se pudieron escribir
    // en el archivo): viven en memoria y en library.json.
    private var overrides: Map<String, SongOverride> = emptyMap()

    // Historial de aleatorio: para que "anterior" vuelva a la
    // canción que sonó antes y no a otra al azar.
    private val shuffleHistory = mutableListOf<Int>()

    // Último volumen distinto de cero: al quitar el silencio se
    // restaura este nivel en vez de quedarse en 0.
    private var lastVolume: Int = 100

    // Vigilancia de atasco: si una pista suena pero su posición no
    // avanza 2 s seguidos, se vuelve a lanzar la reproducción una
    // vez (a veces VLC deja la entrada nueva en "abriendo" al
    // cambiar de canción sola y no suena hasta que se busca con el
    // slider; el reintento hace lo mismo sin tocar nada).
    private var stallTicks = 0
    private var lastWatchPositionMs = -1L
    private var stallRecoveredFor: String? = null

    // Segundos escuchados pendientes de registrar: se acumulan en
    // el ticker y se guardan cada 30 s o al cambiar de canción.
    private var onlineGeneration = 0L
    @Volatile private var onlineFailedId: String? = null
    @Volatile private var onlineBuffering = false
    private var pendingSong: Song? = null
    private var pendingSeconds = 0.0
    private var pendingHour: Int? = null

    /** Escanea las carpetas de música en segundo plano e inicializa VLC. */
    fun start() {
        scope.launch(Dispatchers.IO) {
            try {
                // Primero las preferencias guardadas, para que la
                // ventana abra como quedó (tema, volumen, modo, EQ).
                try {
                    prefs.load()?.let { saved ->
                        AuralIconStyleState.current =
                            AuralIconStyle.fromId(saved.iconStyle)
                        val theme = AppTheme.entries.firstOrNull { it.name == saved.themeName }
                            ?: AppTheme.BOSQUE
                        val repeat = runCatching {
                            RepeatMode.valueOf(saved.repeatModeName)
                        }.getOrDefault(RepeatMode.OFF)
                        // Volumen guardado en 0 = estado trampa (el botón
                        // de mute no lo sacaba de ahí): se abre en 100 y
                        // sin silencio; quien quiera silencio usa el mute.
                        val healedVolume = if (saved.volume <= 0 && saved.muted) 100
                        else saved.volume.coerceIn(0, 100)
                        val healedMuted = if (saved.volume <= 0 && saved.muted) false else saved.muted
                        lastVolume = healedVolume
                        _state.update {
                            it.copy(
                                theme = theme,
                                volume = healedVolume,
                                muted = healedMuted,
                                repeatMode = repeat,
                                shuffleEnabled = saved.shuffleEnabled,
                                playbackSpeed = saved.playbackSpeed,
                                eqEnabled = saved.eqEnabled,
                                eqPreamp = saved.eqPreamp,
                                eqAmps = saved.eqAmps,
                                islandEnabled = saved.islandEnabled,
                                cometEnabled = saved.cometEnabled,
                                islandAppearance = saved.islandAppearance,
                                islandButtonColorHex = saved.islandButtonColorHex,
                                islandCometColorHex = saved.islandCometColorHex,
                                crossfadeEnabled = saved.crossfadeEnabled,
                                crossfadeSeconds = saved.crossfadeSeconds,
                                skipFadeEnabled = saved.skipFadeEnabled,
                                visualCrossfadeEnabled = saved.visualCrossfadeEnabled,
                                dataSaver = saved.dataSaver,
                                auriSeen = saved.auriSeen,
                                lyricFontScale = saved.lyricFontScale,
                                moodKey = saved.moodKey,
                                customMoodsEncoded = saved.customMoodsEncoded,
                                followedArtistsEncoded = saved.followedArtistsEncoded
                            )
                        }
                        // Si se curó un volumen en 0, se guarda la corrección.
                        if (saved.volume <= 0 && saved.muted) persistPrefs()
                    }
                } catch (t: Throwable) {
                    // Sin preferencias guardadas: se abre con los valores base
                }
                // Carpetas + playlists + favoritas + superpuestos
                // guardados (o la carpeta Música por defecto la
                // primera vez).
                val savedLibrary = try { library.load() } catch (t: Throwable) { null }
                val folders = savedLibrary?.folders
                    ?.filter { it.isNotBlank() }
                    ?.takeIf { it.isNotEmpty() }
                    ?: listOf(LibraryScanner.defaultMusicDir().absolutePath)
                overrides = savedLibrary?.overrides ?: emptyMap()
                _state.update {
                    it.copy(
                        folders = folders,
                        playlists = savedLibrary?.playlists ?: emptyList(),
                        favorites = savedLibrary?.favorites?.toSet() ?: emptySet()
                    )
                }
                // Después el escaneo (en tandas: la lista se va
                // llenando) y después VLC, para que un fallo del
                // motor nunca deje la pantalla en blanco.
                val songs = scanFolders(folders)
                val vlcOk = vlc.init()
                if (vlcOk) {
                    vlc.setVolume(_state.value.volume)
                    vlc.setMute(_state.value.muted)
                    vlc.setRate(_state.value.playbackSpeed)
                    vlc.setEqualizer(
                        _state.value.eqEnabled,
                        _state.value.eqPreamp,
                        _state.value.eqAmps
                    )
                    // Volumen: UNA sola fuente de verdad, el estado
                    // de la app (guardado en preferencias). Nunca se
                    // lee de vuelta del motor: antes de la primera
                    // pista VLC lee 0 (sin salida de audio), durante
                    // un fundido lee el nivel ya escalado por el
                    // factor y en Windows la sesión WASAPI puede
                    // traer otro nivel; reescribir eso al estado y
                    // persistirlo era la raíz de que el volumen se
                    // moviera solo y la app abriera muda. El motor
                    // solo recibe órdenes (setVolume/setMute).
                }
                _state.update {
                    it.copy(
                        songs = songs,
                        queue = songs,
                        scanning = false,
                        eqBandFrequencies = if (vlcOk) vlc.equalizerBands() else emptyList(),
                        error = when {
                            !vlcOk && vlc.initError != null ->
                                "No se pudo iniciar VLC: ${vlc.initError} (${vlc.diagnostics})"
                            !vlcOk ->
                                "No se encontraron las librerías de VLC. ${vlc.diagnostics}"
                            else -> null
                        }
                    )
                }
            } catch (t: Throwable) {
                t.printStackTrace()
                _state.update {
                    it.copy(scanning = false, error = "No se pudo leer tu música: ${t.message}")
                }
            }
        }
    }

    /** Escanea todas las carpetas, sin duplicar rutas (pueden solaparse). */
    private fun scanFolders(folders: List<String>): List<Song> {
        val found = LinkedHashMap<String, Song>()
        val artworkDir = covers.embeddedDir()
        for (folder in folders) {
            val dir = File(folder)
            if (!dir.isDirectory) continue
            LibraryScanner.scan(dir, artworkDir) { batch ->
                var changed = false
                for (song in batch) {
                    if (found.put(song.filePath, withOverride(song)) == null) changed = true
                }
                if (changed) {
                    _state.update {
                        it.copy(
                            songs = found.values.sortedBy { s -> s.title.lowercase() },
                            scanning = true
                        )
                    }
                }
            }
        }
        return found.values.sortedBy { it.title.lowercase() }
    }

    /** Aplica el metadato superpuesto si la canción tiene uno. */
    private fun withOverride(song: Song): Song {
        val override = overrides[song.filePath] ?: return song
        return song.copy(title = override.title, artist = override.artist, album = override.album)
    }

    /** Re-escanea tras añadir o quitar una carpeta, sin perder la reproducción. */
    private fun rescan(folders: List<String>) {
        scope.launch(Dispatchers.IO) {
            try {
                _state.update { it.copy(scanning = true) }
                val playingPath = _state.value.currentSong?.filePath
                val wasPlaying = _state.value.isPlaying
                val songs = scanFolders(folders)
                val index = songs.indexOfFirst { it.filePath == playingPath }
                if (playingPath != null && index < 0) vlc.stop()
                _state.update {
                    it.copy(
                        songs = songs,
                        queue = songs,
                        scanning = false,
                        currentIndex = if (playingPath != null) index else it.currentIndex,
                        isPlaying = if (playingPath != null) (index >= 0 && wasPlaying) else it.isPlaying,
                        positionMs = if (playingPath != null && index < 0) 0L else it.positionMs
                    )
                }
            } catch (t: Throwable) {
                _state.update {
                    it.copy(scanning = false, error = "No se pudo leer tu música: ${t.message}")
                }
            }
        }
    }

    /** Libera el motor y detiene el ticker. Se llama al cerrar la ventana. */
    fun dispose() {
        cancelFade()
        flushHistory()
        ticker?.cancel()
        ticker = null
        sleepJob?.cancel()
        sleepJob = null
        // Parar y liberar VLC va en un hilo aparte (daemon): dentro de
        // libvlc puede quedarse esperando, y el cierre de la ventana
        // no puede depender de eso (antes, dispose() corría en el hilo
        // de la ventana y la app no cerraba).
        Thread({
            try {
                vlc.stop()
            } catch (_: Throwable) {
            }
            try {
                vlc.release()
            } catch (_: Throwable) {
            }
        }, "aural-vlc-release").apply { isDaemon = true; start() }
    }

    // ---------------- Transporte ----------------

    /** Reproduce la canción [index] de la lista [list]: esa lista queda como cola. */
    override fun playFrom(list: List<Song>, index: Int) {
        val song = list.getOrNull(index) ?: return
        cancelFade()
        // Una lista distinta a la cola actual reinicia el historial
        // de aleatorio: lo anterior ya no aplica.
        if (list !== _state.value.queue) shuffleHistory.clear()
        flushHistory()
        if (song.isOnline) {
            playOnlineSong(list, index, 0L, true)
            return
        }
        if (!vlc.play(song.filePath)) {
            _state.update { it.copy(error = "No se pudo reproducir ${song.title}") }
            return
        }
        // La racha cuenta al comenzar a escuchar (regla del móvil).
        scope.launch(Dispatchers.IO) {
            try {
                history.markDayStarted()
            } catch (_: Throwable) {
            }
        }
        _state.update {
            it.copy(
                queue = list,
                currentIndex = index,
                isPlaying = true,
                positionMs = 0L,
                durationMs = song.durationMs,
                error = null,
                crossfadeVisual = null,
                streamLabel = null,
                onlineLoading = false,
                isBuffering = false
            )
        }
        startTicker()
    }

    /** Pista en línea: local primero si existe; si no, resuelve y suena. */
    private fun playOnlineSong(list: List<Song>, index: Int, positionMs: Long, playing: Boolean) {
        val song = list.getOrNull(index) ?: return
        val local = if (song.streamUrl.isNullOrBlank()) {
            _state.value.songs.firstOrNull { cand ->
                cand.title.equals(song.title, true) &&
                    cand.artist.equals(song.artist, true) &&
                    (song.durationMs <= 0L || kotlin.math.abs(cand.durationMs - song.durationMs) <= 3000L)
            }
        } else null
        if (local != null) {
            val mixed = list.toMutableList().also {
                it[index] = local.copy(onlineId = song.onlineId, coverUrl = song.coverUrl)
            }
            // Suena el archivo: cero datos, como en el teléfono.
            if (vlc.play(local.filePath)) {
                if (positionMs > 0L) vlc.seekMs(positionMs)
                if (!playing) vlc.setPlaying(false)
                _state.update { it.copy(queue = mixed, currentIndex = index,
                    isPlaying = playing, positionMs = positionMs,
                    durationMs = local.durationMs, error = null,
                    streamLabel = "Local", onlineLoading = false, isBuffering = false) }
                startTicker()
                return
            }
        }
        val generation = ++onlineGeneration
        onlineBuffering = true
        _state.update { it.copy(queue = list, currentIndex = index,
            isPlaying = playing, positionMs = positionMs,
            durationMs = song.durationMs, error = null,
            onlineLoading = true, isBuffering = true, bufferPercent = 0f, streamLabel = null) }
        scope.launch(Dispatchers.IO) {
            val direct = song.streamUrl
            val resolved = if (!direct.isNullOrBlank()) {
                YoutubeEngine.ResolvedStream(direct, "En vivo")
            } else {
                song.onlineId?.let { youtube.resolveStream(it, _state.value.dataSaver) }
            }
            if (generation != onlineGeneration) return@launch
            if (resolved == null || !vlc.playUrl(resolved.url, _state.value.dataSaver)) {
                onlineBuffering = false
                onlineFailedId = song.onlineId ?: song.streamUrl
                _state.update { it.copy(onlineLoading = false, isBuffering = false, isPlaying = false,
                    error = "No se pudo reproducir en línea. Revisa la conexión y reintenta.") }
                return@launch
            }
            onlineFailedId = null
            if (positionMs > 0L) {
                kotlinx.coroutines.delay(600)
                vlc.seekMs(positionMs)
            }
            if (!playing) vlc.setPlaying(false)
            scope.launch(Dispatchers.IO) {
                try { history.markDayStarted() } catch (_: Throwable) {}
            }
            _state.update { it.copy(onlineLoading = false, isPlaying = playing,
                streamLabel = resolved.label, error = null) }
            startTicker()
        }
    }

    override suspend fun playOnlineQueue(
        tracks: List<OnlineTrack>, startIndex: Int, positionMs: Long, playing: Boolean
    ) {
        if (tracks.isEmpty()) return
        cancelFade()
        val songs = tracks.map { tr ->
            Song(id = tr.id.hashCode().toLong(), title = tr.title, artist = tr.artist,
                album = "", durationMs = tr.durationMs,
                filePath = "aural-online://track/${tr.id}",
                onlineId = if (tr.streamUrl.isNullOrBlank()) tr.id else null,
                coverUrl = tr.coverUrl, streamUrl = tr.streamUrl, isPodcastEpisode = tr.isPodcastEpisode)
        }
        playOnlineSong(songs, startIndex.coerceIn(0, songs.lastIndex), positionMs, playing)
    }

    override suspend fun replaceOnlineUpcoming(tracks: List<OnlineTrack>) {
        val current = _state.value
        if (current.currentIndex < 0) return
        val upcoming = tracks.map { tr ->
            Song(id = tr.id.hashCode().toLong(), title = tr.title, artist = tr.artist,
                album = "", durationMs = tr.durationMs,
                filePath = "aural-online://track/${tr.id}",
                onlineId = if (tr.streamUrl.isNullOrBlank()) tr.id else null,
                coverUrl = tr.coverUrl, streamUrl = tr.streamUrl, isPodcastEpisode = tr.isPodcastEpisode)
        }
        _state.update {
            it.copy(queue = it.queue.take(it.currentIndex + 1) + upcoming)
        }
    }

    override fun setOnlinePlaying(playing: Boolean) {
        vlc.setPlaying(playing)
        _state.update { it.copy(isPlaying = playing) }
    }

    override fun seekOnlineMs(positionMs: Long) {
        vlc.seekMs(positionMs)
        _state.update { it.copy(positionMs = positionMs) }
    }

    override fun setSyncSpeed(speed: Float) {
        // Micro-velocidad de sala: no pisa la velocidad guardada.
        vlc.setRate(speed.coerceIn(0.9f, 1.1f))
    }

    override fun onlineCurrentId(): String? =
        _state.value.currentSong?.let { it.onlineId ?: it.streamUrl }

    override fun onlinePositionMs(): Long = vlc.positionMs
    override fun onlineIsPlaying(): Boolean = vlc.isPlaying
    override fun onlineIsBuffering(): Boolean = onlineBuffering || _state.value.onlineLoading
    override fun onlineBufferedMs(): Long =
        if (onlineBuffering) 0L else vlc.positionMs + 5_000L
    override fun onlineFailedId(): String? = onlineFailedId

    override fun setDataSaver(enabled: Boolean) {
        _state.update { it.copy(dataSaver = enabled) }
        persistPrefs()
    }

    override fun setLyricFontScale(scale: Float) {
        _state.update { it.copy(lyricFontScale = scale.coerceIn(0.85f, 1.4f)) }
        persistPrefs()
    }

    override fun setMoodState(moodKey: String, customMoodsEncoded: String, followedArtistsEncoded: String) {
        _state.update { it.copy(moodKey = moodKey, customMoodsEncoded = customMoodsEncoded, followedArtistsEncoded = followedArtistsEncoded) }
        persistPrefs()
    }

    override fun markAuriSeen() {
        _state.update { it.copy(auriSeen = true) }
        persistPrefs()
    }

    /**
     * Significado dentro de Aural citando la fuente. En PC se
     * pide la página canónica con headers de navegador; si la
     * fuente no deja (403 en el teléfono ya pasó), se dice
     * honesto en la UI y no se inventa nada.
     */
    override suspend fun loadMeaning(song: Song): String? =
        withContext(Dispatchers.IO) {
            fun slug(s: String): String = s.lowercase()
                .replace(Regex("[áàä]"), "a").replace(Regex("[éèë]"), "e")
                .replace(Regex("[íìï]"), "i").replace(Regex("[óòö]"), "o")
                .replace(Regex("[úùü]"), "u").replace("ñ", "n")
                .replace(Regex("[^a-z0-9]+"), "-").trim('-')
            val artist = slug(song.artist.substringBefore(" feat").substringBefore(","))
            val title = slug(song.title.substringBefore("(").substringBefore("["))
            if (artist.isBlank() || title.isBlank()) return@withContext null
            val urls = listOf(
                "https://www.letras.com/$artist/$title/significado.html",
                "https://www.letras.com/$artist/$title/significado/"
            )
            for (url in urls) {
                try {
                    val conn = java.net.URL(url).openConnection()
                        as java.net.HttpURLConnection
                    conn.connectTimeout = 10_000
                    conn.readTimeout = 15_000
                    conn.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    conn.setRequestProperty("Accept-Language", "es-ES,es;q=0.9")
                    if (conn.responseCode != 200) { conn.disconnect(); continue }
                    val html = conn.inputStream.bufferedReader().readText()
                    conn.disconnect()
                    val body = html.substringAfter("significado", "")
                    val text = body
                        .replace(Regex("(?is)<script.*?</script>"), " ")
                        .replace(Regex("(?is)<style.*?</style>"), " ")
                        .replace(Regex("(?i)</p>"), "\n\n")
                        .replace(Regex("<[^>]+>"), " ")
                        .replace("&nbsp;", " ").replace("&amp;", "&")
                        .replace(Regex("[ \t]+"), " ")
                        .lines().map { it.trim() }.filter { it.length > 40 }
                        .take(12).joinToString("\n\n")
                    if (text.length > 200) {
                        return@withContext text + "\n\nFuente: Letras.com"
                    }
                } catch (_: Exception) {
                }
            }
            null
        }

    override fun playShuffled(list: List<Song>) {
        if (list.isEmpty()) return
        playFrom(list.shuffled(), 0)
    }

    override fun togglePlay() {
        val current = _state.value
        if (current.currentIndex < 0) {
            if (current.queue.isNotEmpty()) playFrom(current.queue, 0)
            else if (current.songs.isNotEmpty()) playFrom(current.songs, 0)
            return
        }
        vlc.toggle()
        if (vlc.isPlaying) {
            scope.launch(Dispatchers.IO) {
                try {
                    history.markDayStarted()
                } catch (_: Throwable) {
                }
            }
        }
        _state.update { it.copy(isPlaying = vlc.isPlaying) }
    }

    override fun next() {
        if (fadeJob != null) finishFadeNow()
        val current = _state.value
        if (current.queue.isEmpty() || current.currentIndex < 0) return
        val target = nextTargetIndex(current) ?: return
        if (current.shuffleEnabled && current.queue.size > 1) {
            shuffleHistory.add(current.currentIndex)
        }
        skipTo(target)
    }

    override fun previous() {
        if (fadeJob != null) finishFadeNow()
        val current = _state.value
        if (current.currentIndex < 0) return
        // Más de 3 s: vuelve al inicio de la misma canción (corte).
        if (current.positionMs > 3000L) {
            playFrom(current.queue, current.currentIndex)
            return
        }
        // En aleatorio, "anterior" vuelve a la que sonó antes.
        if (current.shuffleEnabled && shuffleHistory.isNotEmpty()) {
            val prevIndex = shuffleHistory.removeAt(shuffleHistory.lastIndex)
            if (prevIndex in current.queue.indices) {
                skipTo(prevIndex)
            }
            return
        }
        if (current.currentIndex > 0) {
            skipTo(current.currentIndex - 1)
        }
    }

    /** Salto dentro de la cola (carrusel/cola): respeta el fundido al saltar. */
    override fun playQueueIndex(index: Int) {
        if (fadeJob != null) finishFadeNow()
        val current = _state.value
        if (index !in current.queue.indices || index == current.currentIndex) return
        skipTo(index)
    }

    /** Destino de "siguiente" según aleatorio/repetir, o null si no hay. */
    private fun nextTargetIndex(current: PlaybackState): Int? {
        if (current.queue.isEmpty() || current.currentIndex < 0) return null
        if (current.shuffleEnabled) {
            if (current.queue.size <= 1) return 0
            var nextIndex: Int
            do {
                nextIndex = Random.nextInt(current.queue.size)
            } while (nextIndex == current.currentIndex)
            return nextIndex
        }
        val nextIndex = current.currentIndex + 1
        return when {
            nextIndex < current.queue.size -> nextIndex
            current.repeatMode == RepeatMode.ALL -> 0
            else -> null
        }
    }

    /**
     * Salto manual: con fundido encendido y «Fundido al saltar»
     * encendido, funde; apagado, corte instantáneo de audio e
     * imagen (el fundido queda solo para el cambio natural).
     */
    private fun skipTo(targetIndex: Int) {
        val current = _state.value
        val online = current.currentSong?.isOnline == true ||
            current.queue.getOrNull(targetIndex)?.isOnline == true
        if (!online && current.crossfadeEnabled && current.skipFadeEnabled &&
            current.isPlaying && targetIndex != current.currentIndex
        ) {
            startFade(targetIndex, current.crossfadeSeconds * 1000L)
        } else {
            playFrom(current.queue, targetIndex)
        }
    }

    // ---------------- Fundido entre canciones ----------------

    /**
     * Arranca el fundido hacia [targetIndex]: la entrante suena en
     * el segundo reproductor y la rampa de potencia igual cruza
     * ambos volúmenes durante [durationMs], publicando el avance
     * para la capa visual (empieza desde la canción anterior).
     * En pausa la rampa se congela con el audio.
     */
    private fun startFade(targetIndex: Int, durationMs: Long) {
        val current = _state.value
        val from = current.currentSong ?: return
        val to = current.queue.getOrNull(targetIndex) ?: return
        if (targetIndex == current.currentIndex) return
        cancelFade()
        flushHistory()
        if (!vlc.playSecondary(to.filePath)) {
            playFrom(current.queue, targetIndex)
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                history.markDayStarted()
            } catch (_: Throwable) {
            }
        }
        fadeTargetIndex = targetIndex
        _state.update {
            it.copy(
                crossfadeVisual = CrossfadeVisualState(
                    fromPath = from.filePath,
                    toPath = to.filePath,
                    progress = 0f
                )
            )
        }
        val totalMs = durationMs.coerceAtLeast(300L)
        fadeJob = scope.launch {
            var elapsedMs = 0L
            while (elapsedMs < totalMs) {
                delay(50L)
                if (!_state.value.isPlaying) continue
                elapsedMs += 50L
                val progress = (elapsedMs.toFloat() / totalMs).coerceIn(0f, 1f)
                vlc.setFadeFactors(
                    cos(progress * Math.PI / 2).toFloat(),
                    sin(progress * Math.PI / 2).toFloat()
                )
                _state.update { st ->
                    val visual = st.crossfadeVisual
                    if (visual == null) st
                    else st.copy(
                        crossfadeVisual = visual.copy(progress = progress)
                    )
                }
            }
            completeFade()
        }
        startTicker()
    }

    /** Cierra el fundido: la entrante queda como principal. */
    private fun completeFade() {
        val targetIndex = fadeTargetIndex
        fadeJob = null
        fadeTargetIndex = -1
        vlc.promoteSecondary()
        val current = _state.value
        val song = current.queue.getOrNull(targetIndex)
        _state.update {
            it.copy(
                currentIndex = if (song != null) targetIndex else it.currentIndex,
                isPlaying = vlc.isPlaying,
                positionMs = vlc.positionMs,
                durationMs = song?.durationMs ?: it.durationMs,
                crossfadeVisual = null
            )
        }
    }

    /** Termina el fundido ya (otro salto encima, fin de la saliente). */
    private fun finishFadeNow() {
        val job = fadeJob ?: return
        job.cancel()
        completeFade()
    }

    /** Cancela el fundido sin cambiar de canción. */
    private fun cancelFade() {
        val job = fadeJob ?: run {
            if (_state.value.crossfadeVisual != null) {
                _state.update { it.copy(crossfadeVisual = null) }
            }
            return
        }
        job.cancel()
        fadeJob = null
        fadeTargetIndex = -1
        vlc.cancelSecondary()
        _state.update { it.copy(crossfadeVisual = null) }
    }

    /** Fin de pista: parada programada, repetir uno, aleatorio, repetir todo o parar. */
    private fun onTrackFinished() {
        // La saliente terminó en pleno fundido natural: se cierra ya.
        if (fadeJob != null) {
            finishFadeNow()
            return
        }
        val current = _state.value
        if (current.currentIndex < 0) return
        // Parada al terminar la canción: se detiene y se apaga el modo.
        if (current.stopMode == StopMode.SONG) {
            vlc.stop()
            _state.update { it.copy(isPlaying = false, positionMs = 0L, stopMode = null) }
            return
        }
        if (current.repeatMode == RepeatMode.ONE) {
            playFrom(current.queue, current.currentIndex)
            return
        }
        if (current.shuffleEnabled) {
            if (current.queue.size <= 1) {
                vlc.stop()
                _state.update { it.copy(isPlaying = false, positionMs = 0L) }
                return
            }
            shuffleHistory.add(current.currentIndex)
            var nextIndex: Int
            do {
                nextIndex = Random.nextInt(current.queue.size)
            } while (nextIndex == current.currentIndex)
            playFrom(current.queue, nextIndex)
            return
        }
        val nextIndex = current.currentIndex + 1
        if (nextIndex < current.queue.size) {
            playFrom(current.queue, nextIndex)
        } else if (current.stopMode == StopMode.QUEUE) {
            vlc.stop()
            _state.update { it.copy(isPlaying = false, positionMs = 0L, stopMode = null) }
        } else if (current.repeatMode == RepeatMode.ALL) {
            playFrom(current.queue, 0)
        } else {
            vlc.stop()
            _state.update { it.copy(isPlaying = false, positionMs = 0L) }
        }
    }

    override fun seek(fraction: Float) {
        cancelFade()
        vlc.seek(fraction)
        _state.update {
            it.copy(positionMs = (fraction * it.durationMs).toLong().coerceAtLeast(0L))
        }
    }

    override fun setVolume(value: Int) {
        val clamped = value.coerceIn(0, 100)
        if (clamped > 0) lastVolume = clamped
        // Volumen y silencio son cosas distintas y ya no se
        // mezclan: bajar a 0 no activa el mute (antes el botón
        // de bocina y el deslizador se peleaban y al quitar el
        // silencio el nivel saltaba a otro valor). Subir el
        // volumen sí quita el silencio, como en todo reproductor.
        val unmute = clamped > 0 && _state.value.muted
        vlc.setVolume(clamped)
        if (unmute) vlc.setMute(false)
        _state.update {
            it.copy(volume = clamped, muted = if (unmute) false else it.muted)
        }
        persistPrefs()
    }

    override fun toggleMute() {
        // Solo silencio: el volumen guardado no se toca, así al
        // reactivar suena exactamente al nivel de antes.
        val newMuted = !_state.value.muted
        vlc.setMute(newMuted)
        _state.update { it.copy(muted = newMuted) }
        persistPrefs()
    }

    override fun setTheme(theme: AppTheme) {
        _state.update { it.copy(theme = theme) }
        persistPrefs()
    }

    override fun setIconStyle(style: AuralIconStyle) {
        AuralIconStyleState.current = style
        persistPrefs()
    }

    // ---------------- Isla flotante ----------------

    override fun setIslandEnabled(enabled: Boolean) {
        _state.update { it.copy(islandEnabled = enabled) }
        persistPrefs()
    }

    override fun setCometEnabled(enabled: Boolean) {
        _state.update { it.copy(cometEnabled = enabled) }
        persistPrefs()
    }

    override fun setIslandAppearance(appearance: String) {
        _state.update { it.copy(islandAppearance = appearance) }
        persistPrefs()
    }

    override fun setIslandButtonColor(hex: String?) {
        _state.update { it.copy(islandButtonColorHex = hex) }
        persistPrefs()
    }

    override fun setIslandCometColor(hex: String?) {
        _state.update { it.copy(islandCometColorHex = hex) }
        persistPrefs()
    }

    // ---------------- Cola ----------------

    override fun enqueue(song: Song) {
        _state.update { st ->
            if (st.queue.isEmpty()) st.copy(queue = listOf(song))
            else st.copy(queue = st.queue + song)
        }
    }

    override fun enqueueAll(songs: List<Song>) {
        if (songs.isEmpty()) return
        _state.update { st -> st.copy(queue = st.queue + songs) }
    }

    override fun removeFromQueue(index: Int) {
        cancelFade()
        val current = _state.value
        if (index !in current.queue.indices) return
        val queue = current.queue.toMutableList()
        queue.removeAt(index)
        when {
            queue.isEmpty() -> {
                flushHistory()
                vlc.stop()
                _state.update {
                    it.copy(queue = emptyList(), currentIndex = -1, isPlaying = false, positionMs = 0L)
                }
            }
            index == current.currentIndex -> {
                // Suena la que cayó en su lugar, o la anterior si era la última.
                val newIndex = if (index < queue.size) index else queue.size - 1
                playFrom(queue, newIndex)
            }
            index < current.currentIndex -> {
                _state.update { it.copy(queue = queue, currentIndex = it.currentIndex - 1) }
            }
            else -> {
                _state.update { it.copy(queue = queue) }
            }
        }
    }

    override fun moveQueueItem(from: Int, to: Int) {
        cancelFade()
        val current = _state.value
        if (from == to || from !in current.queue.indices || to !in current.queue.indices) return
        val queue = current.queue.toMutableList()
        val item = queue.removeAt(from)
        queue.add(to, item)
        var index = current.currentIndex
        if (index == from) {
            index = to
        } else if (from < index && to >= index) {
            index -= 1
        } else if (from > index && to <= index) {
            index += 1
        }
        _state.update { it.copy(queue = queue, currentIndex = index) }
    }

    override fun restoreQueue(queue: List<Song>, currentIndex: Int) {
        if (queue.isEmpty()) return
        val current = _state.value
        val restoredIndex = currentIndex.coerceIn(0, queue.lastIndex)
        val sameCurrent = current.currentSong?.filePath == queue[restoredIndex].filePath
        if (sameCurrent) {
            _state.update { it.copy(queue = queue, currentIndex = restoredIndex) }
        } else {
            playFrom(queue, restoredIndex)
        }
    }

    override fun seekRelativeMs(deltaMs: Long) {
        val current = _state.value
        val target = (current.positionMs + deltaMs)
            .coerceIn(0L, current.durationMs.coerceAtLeast(0L))
        vlc.seekMs(target)
        _state.update { it.copy(positionMs = target) }
    }

    // ---------------- Modo, velocidad, temporizador, EQ ----------------

    /** El botón de modo cicla: sin repetir → todo → uno → aleatorio → sin repetir. */
    override fun cyclePlaybackMode() {
        val current = _state.value
        val (repeat, shuffle) = when {
            current.shuffleEnabled -> RepeatMode.OFF to false
            current.repeatMode == RepeatMode.OFF -> RepeatMode.ALL to false
            current.repeatMode == RepeatMode.ALL -> RepeatMode.ONE to false
            else -> RepeatMode.OFF to true
        }
        _state.update { it.copy(repeatMode = repeat, shuffleEnabled = shuffle) }
        persistPrefs()
    }

    /** Aleatorio suelto (MiniPlayer): no toca el modo de repetición. */
    override fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
        persistPrefs()
    }

    /** Repetir rotando apagado → todo → una (MiniPlayer). */
    override fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.update { it.copy(repeatMode = next) }
        persistPrefs()
    }

    // ---------------- Fundido: ajustes ----------------

    override fun setCrossfadeEnabled(enabled: Boolean) {
        if (!enabled) cancelFade()
        _state.update { it.copy(crossfadeEnabled = enabled) }
        persistPrefs()
    }

    override fun setCrossfadeSeconds(seconds: Int) {
        _state.update { it.copy(crossfadeSeconds = seconds.coerceIn(1, 12)) }
        persistPrefs()
    }

    override fun setSkipFadeEnabled(enabled: Boolean) {
        _state.update { it.copy(skipFadeEnabled = enabled) }
        persistPrefs()
    }

    override fun setVisualCrossfadeEnabled(enabled: Boolean) {
        _state.update { it.copy(visualCrossfadeEnabled = enabled) }
        persistPrefs()
    }

    override fun setPlaybackSpeed(speed: Float) {
        vlc.setRate(speed)
        _state.update { it.copy(playbackSpeed = speed) }
        persistPrefs()
    }

    override fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            vlc.pause()
            _state.update { it.copy(isPlaying = false, sleepMinutes = null) }
        }
        _state.update { it.copy(sleepMinutes = minutes, stopMode = null) }
    }

    override fun setStopMode(mode: StopMode) {
        sleepJob?.cancel()
        sleepJob = null
        _state.update { it.copy(stopMode = mode, sleepMinutes = null) }
    }

    override fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        _state.update { it.copy(sleepMinutes = null, stopMode = null) }
    }

    override fun applyEqualizer(enabled: Boolean, preamp: Float, amps: List<Float>) {
        _state.update { it.copy(eqEnabled = enabled, eqPreamp = preamp, eqAmps = amps) }
        vlc.setEqualizer(enabled, preamp, amps)
        persistPrefs()
    }

    // ---------------- Carpetas ----------------

    /** Abre el explorador para añadir una carpeta de música y re-escanea. */
    override fun addFolder() {
        val picked = pickFolder() ?: return
        val normalized = picked.trimEnd('/', '\\')
        val current = _state.value.folders
        if (current.any { it.trimEnd('/', '\\').equals(normalized, ignoreCase = true) }) return
        val updated = current + picked
        _state.update { it.copy(folders = updated) }
        saveLibrary()
        rescan(updated)
    }

    /** Quita una carpeta del escaneo (las canciones dejan de listarse) y re-escanea. */
    override fun removeFolder(path: String) {
        val updated = _state.value.folders - path
        if (updated.size == _state.value.folders.size) return
        _state.update { it.copy(folders = updated) }
        saveLibrary()
        rescan(updated)
    }

    // ---------------- Playlists ----------------

    override fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val playlist = Playlist(id = newPlaylistId(), name = trimmed)
        val updated = _state.value.playlists + playlist
        _state.update { it.copy(playlists = updated) }
        saveLibrary()
    }

    /** Crea la playlist y añade la canción en el mismo gesto. */
    override fun createPlaylistAndAdd(name: String, song: Song) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val playlist = Playlist(
            id = newPlaylistId(),
            name = trimmed,
            songPaths = listOf(song.filePath)
        )
        val updated = _state.value.playlists + playlist
        _state.update { it.copy(playlists = updated) }
        saveLibrary()
    }

    override fun createPlaylistAndAddAll(name: String, songs: List<Song>) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || songs.isEmpty()) return
        val playlist = Playlist(
            id = newPlaylistId(),
            name = trimmed,
            songPaths = songs.map { it.filePath }.distinct()
        )
        val updated = _state.value.playlists + playlist
        _state.update { it.copy(playlists = updated) }
        saveLibrary()
    }

    override fun renamePlaylist(id: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val updated = _state.value.playlists.map {
            if (it.id == id) it.copy(name = trimmed) else it
        }
        _state.update { it.copy(playlists = updated) }
        saveLibrary()
    }

    override fun deletePlaylist(id: String) {
        val updated = _state.value.playlists.filter { it.id != id }
        if (updated.size == _state.value.playlists.size) return
        _state.update { it.copy(playlists = updated) }
        saveLibrary()
    }

    override fun addToPlaylist(id: String, song: Song) {
        val updated = _state.value.playlists.map {
            if (it.id == id && song.filePath !in it.songPaths) {
                it.copy(songPaths = it.songPaths + song.filePath)
            } else {
                it
            }
        }
        _state.update { it.copy(playlists = updated) }
        saveLibrary()
    }

    override fun addAllToPlaylist(id: String, songs: List<Song>) {
        if (songs.isEmpty()) return
        val paths = songs.map { it.filePath }.toSet()
        val updated = _state.value.playlists.map {
            if (it.id == id) {
                it.copy(songPaths = it.songPaths + paths.filter { path -> path !in it.songPaths })
            } else {
                it
            }
        }
        _state.update { it.copy(playlists = updated) }
        saveLibrary()
    }

    override fun removeFromPlaylist(id: String, song: Song) {
        val updated = _state.value.playlists.map {
            if (it.id == id) it.copy(songPaths = it.songPaths - song.filePath) else it
        }
        _state.update { it.copy(playlists = updated) }
        saveLibrary()
    }

    private fun newPlaylistId(): String =
        System.currentTimeMillis().toString() + "-" + Random.nextInt(1000)

    // ---------------- Favoritas y borrado ----------------

    override fun toggleFavorite(song: Song) {
        _state.update { st ->
            val favorites = if (song.filePath in st.favorites) {
                st.favorites - song.filePath
            } else {
                st.favorites + song.filePath
            }
            st.copy(favorites = favorites)
        }
        saveLibrary()
    }

    override fun addFavorites(songs: List<Song>) {
        if (songs.isEmpty()) return
        _state.update { st ->
            st.copy(favorites = st.favorites + songs.map { it.filePath })
        }
        saveLibrary()
    }

    /**
     * Borra canciones DE VERDAD (los archivos se eliminan del disco),
     * las saca de la biblioteca, la cola, las playlists, las
     * favoritas y los superpuestos. Si sonaba una de ellas, se para.
     */
    override fun deleteSongs(songs: List<Song>) {
        cancelFade()
        val paths = songs.map { it.filePath }.toSet()
        if (paths.isEmpty()) return
        val current = _state.value
        val currentDeleted = current.currentSong?.filePath in paths
        if (currentDeleted) {
            flushHistory()
            vlc.stop()
        }
        scope.launch(Dispatchers.IO) {
            for (path in paths) {
                try {
                    File(path).delete()
                } catch (_: Throwable) {
                }
            }
            overrides = overrides - paths
            val playingPath = if (currentDeleted) null else current.currentSong?.filePath
            _state.update { st ->
                val newQueue = st.queue.filter { it.filePath !in paths }
                val newIndex = playingPath?.let { p ->
                    newQueue.indexOfFirst { it.filePath == p }
                } ?: -1
                st.copy(
                    songs = st.songs.filter { it.filePath !in paths },
                    queue = newQueue,
                    currentIndex = if (currentDeleted) -1 else newIndex,
                    isPlaying = if (currentDeleted) false else st.isPlaying,
                    positionMs = if (currentDeleted) 0L else st.positionMs,
                    playlists = st.playlists.map {
                        it.copy(songPaths = it.songPaths.filter { path -> path !in paths })
                    },
                    favorites = st.favorites - paths
                )
            }
            saveLibrary()
        }
    }

    // ---------------- Portadas, información y letras ----------------

    override fun loadCoverBytes(song: Song): ByteArray? {
        return try {
            covers.load(song.id)
        } catch (_: Throwable) {
            null
        }
    }

    override fun hasCustomCover(song: Song): Boolean {
        return try {
            covers.hasCustom(song.id)
        } catch (_: Throwable) {
            false
        }
    }

    /** Elige una imagen, la baja a 600px como mucho y la guarda como portada. */
    override fun pickCustomCover(song: Song): Boolean {
        return try {
            val chooser = JFileChooser().apply {
                dialogTitle = "Elige una portada"
                fileSelectionMode = JFileChooser.FILES_ONLY
                fileFilter = FileNameExtensionFilter(
                    "Imágenes",
                    "jpg", "jpeg", "png", "gif", "bmp"
                )
                isAcceptAllFileFilterUsed = false
            }
            if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return false
            val file = chooser.selectedFile ?: return false
            val img = ImageIO.read(file) ?: return false
            val longest = if (img.width >= img.height) img.width else img.height
            val scale = if (longest > 600) 600.0 / longest else 1.0
            val width = (img.width * scale).roundToInt().coerceAtLeast(1)
            val height = (img.height * scale).roundToInt().coerceAtLeast(1)
            val scaled = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
            val graphics = scaled.createGraphics()
            graphics.drawImage(img.getScaledInstance(width, height, Image.SCALE_SMOOTH), 0, 0, null)
            graphics.dispose()
            val out = ByteArrayOutputStream()
            if (!ImageIO.write(scaled, "jpg", out)) return false
            covers.saveCustom(song.id, out.toByteArray())
            true
        } catch (_: Throwable) {
            false
        }
    }

    override fun removeCustomCover(song: Song) {
        try {
            covers.removeCustom(song.id)
        } catch (_: Throwable) {
        }
    }

    /** Descarga la portada de una URL (iTunes, 600 px) y la guarda. */
    override suspend fun saveCoverFromUrl(song: Song, url: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val bytes = CoverArtClient.download(url) ?: return@withContext false
                covers.saveCustom(song.id, bytes)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    /**
     * Edita título/artista/álbum: primero en el ARCHIVO (y se
     * reincrustra la portada personalizada si la hay); si el
     * archivo no se deja escribir, los cambios quedan guardados
     * solo en AuralPlayer (superpuesto), sin perder nada.
     */
    override fun editMetadata(
        song: Song,
        title: String,
        artist: String,
        album: String
    ): EditResult {
        val file = File(song.filePath)
        if (!file.isFile) return EditResult.FAILED
        val customBytes = try {
            if (covers.hasCustom(song.id)) covers.load(song.id) else null
        } catch (_: Throwable) {
            null
        }
        val written = DesktopTagEditor.writeMetadata(file, title, artist, album, customBytes)
        return if (written) {
            // El archivo manda: se suelta el superpuesto y se
            // relee el archivo con los tags ya nuevos.
            overrides = overrides - song.filePath
            val fresh = withOverride(LibraryScanner.readSingle(file))
            if (pendingSong?.filePath == song.filePath) pendingSong = fresh
            _state.update { st ->
                st.copy(
                    songs = st.songs.map { if (it.filePath == song.filePath) fresh else it },
                    queue = st.queue.map { if (it.filePath == song.filePath) fresh else it }
                )
            }
            saveLibrary()
            EditResult.SAVED_FILE
        } else {
            overrides = overrides + (song.filePath to SongOverride(title, artist, album))
            val overlaid = withOverride(song)
            if (pendingSong?.filePath == song.filePath) pendingSong = overlaid
            _state.update { st ->
                st.copy(
                    songs = st.songs.map { if (it.filePath == song.filePath) overlaid else it },
                    queue = st.queue.map { if (it.filePath == song.filePath) overlaid else it }
                )
            }
            saveLibrary()
            EditResult.SAVED_OVERLAY
        }
    }

    /** Letra guardada, o buscada en línea y guardada para la próxima. */
    override suspend fun loadLyrics(song: Song): String? {
        return withContext(Dispatchers.IO) {
            try {
                lyrics.load(song.id)
            } catch (_: Throwable) {
                null
            } ?: try {
                val found = LrcLibClient.searchLyrics(
                    song.artist,
                    song.title,
                    (song.durationMs / 1000).toInt()
                )
                if (!found.isNullOrBlank()) {
                    try {
                        lyrics.save(song.id, found)
                    } catch (_: Throwable) {
                    }
                }
                found
            } catch (_: Throwable) {
                null
            }
        }
    }

    /** Busca la letra con el nombre que escribió el usuario y la guarda. */
    override suspend fun searchAndSaveLyrics(song: Song, track: String, artist: String): Boolean {
        return try {
            val found = LrcLibClient.searchLyrics(
                artist,
                track,
                (song.durationMs / 1000).toInt()
            )
            if (found.isNullOrBlank()) return false
            withContext(Dispatchers.IO) {
                try {
                    lyrics.save(song.id, found)
                } catch (_: Throwable) {
                }
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    /** Elige un archivo .lrc del disco y lo guarda como letra de la canción. */
    override fun pickLrcFile(song: Song): Boolean {
        return try {
            val chooser = JFileChooser().apply {
                dialogTitle = "Elige un archivo de letra (.lrc)"
                fileSelectionMode = JFileChooser.FILES_ONLY
                fileFilter = FileNameExtensionFilter("Archivos de letra", "lrc")
                isAcceptAllFileFilterUsed = false
            }
            if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return false
            val file = chooser.selectedFile ?: return false
            val content = file.readText()
            if (content.isBlank()) return false
            lyrics.save(song.id, content)
            true
        } catch (_: Throwable) {
            false
        }
    }

    override fun lyricOffsetMs(song: Song): Int {
        return try {
            lyrics.offsetMs(song.id)
        } catch (_: Throwable) {
            0
        }
    }

    override fun setLyricOffsetMs(song: Song, offsetMs: Int) {
        scope.launch(Dispatchers.IO) {
            try {
                lyrics.saveOffsetMs(song.id, offsetMs)
            } catch (_: Throwable) {
            }
        }
    }

    // ---------------- Historial ----------------

    /** Las canciones más escuchadas según el historial local. */
    override suspend fun loadTopSongs(limit: Int): List<TopSong> {
        return try {
            history.getTopSongs(limit)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /** Resumen de Inicio: semana, racha, artistas favoritos y recientes. */
    override suspend fun loadStatistics(period: StatsPeriod): ListeningStats {
        return try {
            // Metadatos actuales: renombres de fuera se reflejan
            // sin perder la estadística.
            val metadata = _state.value.songs.associate { song ->
                song.id to com.aural.player.shared.StatMetadata(
                    title = song.title,
                    artist = song.artist,
                    album = song.album
                )
            }
            history.getStatistics(period, metadata)
        } catch (_: Throwable) {
            ListeningStats(period = period)
        }
    }

    override suspend fun loadHomeStats(): HomeStats {
        return try {
            history.loadHomeStats()
        } catch (_: Throwable) {
            HomeStats()
        }
    }

    // ---------------- Descargas de YouTube ----------------

    override suspend fun searchYouTube(query: String): List<YoutubeResult> {
        if (query.isBlank()) return emptyList()
        _state.update { it.copy(youTubeSearching = true, youTubeError = null) }
        return try {
            val results = youtube.search(query)
            _state.update { it.copy(youTubeResults = results, youTubeSearching = false) }
            results
        } catch (t: Throwable) {
            _state.update {
                it.copy(
                    youTubeSearching = false,
                    youTubeError = "No se pudo buscar en el catálogo. Prueba de nuevo."
                )
            }
            emptyList()
        }
    }

    override fun downloadYouTube(result: YoutubeResult) {
        val current = _state.value.downloads
        if (current.any {
                it.videoId == result.videoId &&
                    (it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING)
            }
        ) return
        _state.update {
            it.copy(
                downloads = it.downloads.filter { d -> d.videoId != result.videoId } +
                    YoutubeDownload(
                        result.videoId, result.title, DownloadStatus.QUEUED,
                        _state.value.downloads.firstOrNull { it.videoId == result.videoId }?.progress ?: 0f,
                        uploader = result.uploader,
                        thumbnailUrl = result.thumbnailUrl,
                        durationSec = result.durationSec
                    ),
                youTubeError = null
            )
        }
        scope.launch(Dispatchers.IO) {
            _state.update {
                it.copy(
                    downloads = it.downloads.map { d ->
                        if (d.videoId == result.videoId) d.copy(status = DownloadStatus.DOWNLOADING) else d
                    }
                )
            }
            // Primera carpeta de la biblioteca (por defecto, Música).
            val folders = _state.value.folders
            val destDir = File(
                folders.firstOrNull() ?: LibraryScanner.defaultMusicDir().absolutePath
            )
            val file = youtube.download(
                videoId = result.videoId,
                title = result.title,
                uploader = result.uploader,
                destDir = destDir,
                onProgress = { pct ->
                    _state.update {
                        it.copy(
                            downloads = it.downloads.map { d ->
                                if (d.videoId == result.videoId) d.copy(progress = pct) else d
                            }
                        )
                    }
                },
                isCancelled = { result.videoId in cancelledDownloads },
                isPaused = { result.videoId in pausedDownloads }
            )
            val wasCancelled = result.videoId in cancelledDownloads
            val wasPaused = result.videoId in pausedDownloads
            cancelledDownloads.remove(result.videoId)
            pausedDownloads.remove(result.videoId)
            if (file != null) {
                _state.update {
                    it.copy(
                        downloads = it.downloads.map { d ->
                            if (d.videoId == result.videoId) {
                                d.copy(status = DownloadStatus.DONE, progress = 1f)
                            } else d
                        }
                    )
                }
                // La canción nueva aparece en la biblioteca sin perder
                // la reproducción en curso.
                rescan(_state.value.folders)
            } else if (wasPaused) {
                _state.update {
                    it.copy(downloads = it.downloads.map { d ->
                        if (d.videoId == result.videoId) d.copy(status = DownloadStatus.PAUSED) else d
                    })
                }
            } else if (wasCancelled) {
                // Cancelada por el usuario: vuelve el botón de descarga.
                _state.update {
                    it.copy(downloads = it.downloads.filter { d -> d.videoId != result.videoId })
                }
            } else {
                val reason = youtube.lastError ?: "No se pudo descargar el audio"
                _state.update {
                    it.copy(
                        downloads = it.downloads.map { d ->
                            if (d.videoId == result.videoId) {
                                d.copy(status = DownloadStatus.FAILED, error = reason)
                            } else d
                        },
                        youTubeError = "No se pudo descargar \"${result.title}\": $reason."
                    )
                }
            }
        }
    }

    override fun pauseDownload(videoId: String) {
        pausedDownloads.add(videoId)
    }

    override fun resumeDownload(videoId: String) {
        val d = _state.value.downloads.firstOrNull { it.videoId == videoId } ?: return
        downloadYouTube(YoutubeResult(d.videoId, d.title, d.uploader, d.durationSec, d.thumbnailUrl))
    }

    override fun retryDownload(videoId: String) = resumeDownload(videoId)

    override fun cancelDownload(videoId: String) {
        pausedDownloads.remove(videoId)
        cancelledDownloads.add(videoId)
        // Si estaba pausada no hay hilo que la recoja: sale ya.
        val d = _state.value.downloads.firstOrNull { it.videoId == videoId }
        if (d?.status == DownloadStatus.PAUSED || d?.status == DownloadStatus.FAILED) {
            cancelledDownloads.remove(videoId)
            _state.update { it.copy(downloads = it.downloads.filter { x -> x.videoId != videoId }) }
        }
    }

    override fun downloadDirect(song: Song) {
        val url = song.streamUrl?.takeIf { it.isNotBlank() } ?: return
        val key = url
        if (_state.value.downloads.any {
                it.videoId == key &&
                    (it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING)
            }) return
        cancelledDownloads.remove(key)
        _state.update {
            it.copy(downloads = it.downloads.filter { d -> d.videoId != key } +
                YoutubeDownload(key, song.title, DownloadStatus.DOWNLOADING, 0f,
                    uploader = song.artist, thumbnailUrl = song.coverUrl,
                    durationSec = song.durationMs / 1000L), youTubeError = null)
        }
        scope.launch(Dispatchers.IO) {
            var outFile: File? = null
            try {
                val destDir = File(_state.value.folders.firstOrNull()
                    ?: LibraryScanner.defaultMusicDir().absolutePath)
                destDir.mkdirs()
                val safe = song.title.replace(Regex("[^A-Za-z0-9 _-]"), "_").trim()
                    .ifBlank { "episodio" }
                val ext = url.substringBefore('?').substringAfterLast('.', "mp3")
                    .lowercase().takeIf { it.length in 2..5 } ?: "mp3"
                outFile = File(destDir, "$safe.$ext")
                val conn = java.net.URL(url).openConnection().apply {
                    setRequestProperty("User-Agent", "AuralPlayer")
                    connectTimeout = 15000; readTimeout = 30000
                }
                val total = conn.contentLengthLong
                var done = 0L
                conn.getInputStream().use { input ->
                    outFile.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            if (key in cancelledDownloads) throw java.io.IOException("cancelled")
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read); done += read
                            if (total > 0) _state.update {
                                it.copy(downloads = it.downloads.map { d ->
                                    if (d.videoId == key) d.copy(progress = done.toFloat() / total) else d
                                })
                            }
                        }
                    }
                }
                _state.update { it.copy(downloads = it.downloads.map { d ->
                    if (d.videoId == key) d.copy(status = DownloadStatus.DONE, progress = 1f) else d
                }) }
                rescan(_state.value.folders)
            } catch (t: Throwable) {
                outFile?.delete()
                if (key in cancelledDownloads) {
                    _state.update { it.copy(downloads = it.downloads.filter { d -> d.videoId != key }) }
                } else {
                    _state.update { it.copy(
                        downloads = it.downloads.map { d ->
                            if (d.videoId == key) d.copy(status = DownloadStatus.FAILED,
                                error = "No se pudo descargar el episodio") else d
                        },
                        youTubeError = "No se pudo descargar \"${song.title}\".") }
                }
            } finally { cancelledDownloads.remove(key) }
        }
    }

    override fun clearYouTubeError() {
        _state.update { it.copy(youTubeError = null) }
    }

    // ---------------- Sistema ----------------

    override fun copyText(text: String) {
        try {
            Toolkit.getDefaultToolkit().systemClipboard
                .setContents(StringSelection(text), null)
        } catch (_: Throwable) {
        }
    }

    /**
     * Guarda la tarjeta PNG donde elija el usuario y la copia al
     * portapapeles (imagen + texto del Aural link si viene).
     */
    override fun saveCardImage(
        pngBytes: ByteArray,
        fileName: String,
        extraText: String?
    ): Boolean {
        return try {
            val chooser = JFileChooser().apply {
                dialogTitle = "Guardar tarjeta"
                fileFilter = FileNameExtensionFilter("Imagen PNG (*.png)", "png")
                selectedFile = File(fileName)
            }
            if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) {
                return false
            }
            var out = chooser.selectedFile ?: return false
            if (!out.name.lowercase().endsWith(".png")) {
                out = File(out.parentFile, out.name + ".png")
            }
            out.writeBytes(pngBytes)
            // Copiar al portapapeles: imagen y, si viene, el texto
            // del link en el mismo envío (cada app pega lo suyo).
            try {
                val image = ImageIO.read(ByteArrayInputStream(pngBytes))
                if (image != null) {
                    val transferable = object : Transferable {
                        override fun getTransferDataFlavors(): Array<DataFlavor> =
                            if (extraText != null) {
                                arrayOf(DataFlavor.imageFlavor, DataFlavor.stringFlavor)
                            } else {
                                arrayOf(DataFlavor.imageFlavor)
                            }

                        override fun isDataFlavorSupported(flavor: DataFlavor): Boolean =
                            flavor == DataFlavor.imageFlavor ||
                                (extraText != null && flavor == DataFlavor.stringFlavor)

                        override fun getTransferData(flavor: DataFlavor): Any =
                            when (flavor) {
                                DataFlavor.imageFlavor -> image
                                DataFlavor.stringFlavor -> extraText
                                    ?: throw UnsupportedFlavorException(flavor)
                                else -> throw UnsupportedFlavorException(flavor)
                            }
                    }
                    Toolkit.getDefaultToolkit().systemClipboard
                        .setContents(transferable, null)
                }
            } catch (_: Throwable) {
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    /** Abre la carpeta del archivo en el Explorador de Windows. */
    override fun revealInExplorer(path: String) {
        try {
            val desktop = Desktop.getDesktop()
            val parent = File(path).parentFile
            if (parent != null && parent.isDirectory) {
                desktop.open(parent)
            }
        } catch (_: Throwable) {
        }
    }

    override fun openUrl(url: String) {
        try {
            Desktop.getDesktop().browse(URI(url))
        } catch (_: Throwable) {
        }
    }

    // ---------------- Respaldo ----------------

    /**
     * Exporta preferencias, biblioteca (carpetas, playlists,
     * favoritas) e historial Top 10 a un solo JSON. El usuario
     * elige dónde guardarlo con el diálogo de Windows.
     */
    override fun exportBackupToFile(): Boolean {
        return try {
            val chooser = JFileChooser().apply {
                dialogTitle = "Exportar respaldo de AuralPlayer"
                fileFilter = FileNameExtensionFilter("Respaldo de AuralPlayer (*.json)", "json")
                selectedFile = File("aural-respaldo.json")
            }
            if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) return false
            var target = chooser.selectedFile ?: return false
            if (target.extension.lowercase() != "json") {
                target = File(target.absolutePath + ".json")
            }
            val bundle = buildJsonObject {
                put("format", "aural-backup")
                put("version", 1)
                put("prefs", LocalFiles.readText("$dataDir/prefs.json") ?: "")
                put("library", LocalFiles.readText("$dataDir/library.json") ?: "")
                put("history", LocalFiles.readText("$dataDir/play_history.json") ?: "")
            }
            target.writeText(Json { }.encodeToString(JsonObject.serializer(), bundle))
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Importa un respaldo exportado antes: restaura los tres JSON y
     * vuelve a cargar todo sin reiniciar la app.
     */
    override fun importBackupFromFile(): Boolean {
        return try {
            val chooser = JFileChooser().apply {
                dialogTitle = "Importar respaldo de AuralPlayer"
                fileFilter = FileNameExtensionFilter("Respaldo de AuralPlayer (*.json)", "json")
            }
            if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return false
            val file = chooser.selectedFile ?: return false
            val obj = Json { }.parseToJsonElement(file.readText()) as? JsonObject
                ?: return false
            if ((obj["format"] as? JsonPrimitive)?.contentOrNull != "aural-backup") return false
            val prefsText = (obj["prefs"] as? JsonPrimitive)?.contentOrNull ?: return false
            val libraryText = (obj["library"] as? JsonPrimitive)?.contentOrNull ?: return false
            val historyText = (obj["history"] as? JsonPrimitive)?.contentOrNull ?: return false
            LocalFiles.writeText("$dataDir/prefs.json", prefsText)
            LocalFiles.writeText("$dataDir/library.json", libraryText)
            LocalFiles.writeText("$dataDir/play_history.json", historyText)
            reloadData()
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Borra todos los datos guardados de la app (preferencias,
     * biblioteca, historial, portadas y letras). La UI avisa que
     * hay que cerrar y volver a abrir.
     */
    override fun clearAllData(): Boolean {
        return try {
            File(dataDir).deleteRecursively()
            File(dataDir).mkdirs()
            true
        } catch (_: Throwable) {
            false
        }
    }

    // ---------------- Persistencia ----------------

    private fun saveLibrary() {
        scope.launch(Dispatchers.IO) {
            try {
                val st = _state.value
                library.save(
                    LibraryData(
                        folders = st.folders,
                        playlists = st.playlists,
                        favorites = st.favorites.toList(),
                        overrides = overrides
                    )
                )
            } catch (t: Throwable) {
                // Guardar la biblioteca nunca debe romper la app
            }
        }
    }

    /** Selector de carpetas del sistema (Swing, solo directorios). */
    private fun pickFolder(): String? {
        return try {
            val chooser = JFileChooser().apply {
                dialogTitle = "Elige una carpeta con música"
                fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                isAcceptAllFileFilterUsed = false
            }
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                chooser.selectedFile?.absolutePath
            } else {
                null
            }
        } catch (t: Throwable) {
            null
        }
    }

    private fun persistPrefs() {
        val s = _state.value
        scope.launch(Dispatchers.IO) {
            prefs.save(
                DesktopPrefs(
                    themeName = s.theme.name,
                    volume = s.volume,
                    muted = s.muted,
                    repeatModeName = s.repeatMode.name,
                    shuffleEnabled = s.shuffleEnabled,
                    playbackSpeed = s.playbackSpeed,
                    eqEnabled = s.eqEnabled,
                    eqPreamp = s.eqPreamp,
                    eqAmps = s.eqAmps,
                    islandEnabled = s.islandEnabled,
                    cometEnabled = s.cometEnabled,
                    islandAppearance = s.islandAppearance,
                    islandButtonColorHex = s.islandButtonColorHex,
                    islandCometColorHex = s.islandCometColorHex,
                    crossfadeEnabled = s.crossfadeEnabled,
                    crossfadeSeconds = s.crossfadeSeconds,
                    skipFadeEnabled = s.skipFadeEnabled,
                    visualCrossfadeEnabled = s.visualCrossfadeEnabled,
                    iconStyle = AuralIconStyleState.current.id,
                    dataSaver = s.dataSaver,
                    auriSeen = s.auriSeen,
                    lyricFontScale = s.lyricFontScale,
                    moodKey = s.moodKey,
                    customMoodsEncoded = s.customMoodsEncoded,
                    followedArtistsEncoded = s.followedArtistsEncoded
                )
            )
        }
    }

    /**
     * Vuelve a leer preferencias + biblioteca del disco y re-escanea
     * (tras importar un respaldo). No re-inicia VLC: solo el estado.
     */
    private fun reloadData() {
        scope.launch(Dispatchers.IO) {
            try {
                prefs.load()?.let { saved ->
                    val healedVolume = if (saved.volume <= 0 && saved.muted) 100
                    else saved.volume.coerceIn(0, 100)
                    val healedMuted = if (saved.volume <= 0 && saved.muted) false else saved.muted
                    lastVolume = healedVolume
                    val theme = AppTheme.entries.firstOrNull { it.name == saved.themeName }
                        ?: AppTheme.BOSQUE
                    val repeat = runCatching {
                        RepeatMode.valueOf(saved.repeatModeName)
                    }.getOrDefault(RepeatMode.OFF)
                    _state.update {
                        it.copy(
                            theme = theme,
                            volume = healedVolume,
                            muted = healedMuted,
                            repeatMode = repeat,
                            shuffleEnabled = saved.shuffleEnabled,
                            playbackSpeed = saved.playbackSpeed,
                            eqEnabled = saved.eqEnabled,
                            eqPreamp = saved.eqPreamp,
                            eqAmps = saved.eqAmps,
                            islandEnabled = saved.islandEnabled,
                            cometEnabled = saved.cometEnabled,
                            islandAppearance = saved.islandAppearance,
                            islandButtonColorHex = saved.islandButtonColorHex,
                            islandCometColorHex = saved.islandCometColorHex,
                            crossfadeEnabled = saved.crossfadeEnabled,
                            crossfadeSeconds = saved.crossfadeSeconds,
                            skipFadeEnabled = saved.skipFadeEnabled,
                            visualCrossfadeEnabled = saved.visualCrossfadeEnabled
                        )
                    }
                    vlc.setVolume(healedVolume)
                    vlc.setMute(healedMuted)
                    vlc.setRate(_state.value.playbackSpeed)
                    vlc.setEqualizer(
                        _state.value.eqEnabled,
                        _state.value.eqPreamp,
                        _state.value.eqAmps
                    )
                }
            } catch (_: Throwable) {
            }
            try {
                val savedLibrary = library.load()
                overrides = savedLibrary?.overrides ?: emptyMap()
                val folders = savedLibrary?.folders
                    ?.filter { it.isNotBlank() }
                    ?.takeIf { it.isNotEmpty() }
                    ?: listOf(LibraryScanner.defaultMusicDir().absolutePath)
                _state.update {
                    it.copy(
                        folders = folders,
                        playlists = savedLibrary?.playlists ?: emptyList(),
                        favorites = savedLibrary?.favorites?.toSet() ?: emptySet()
                    )
                }
                rescan(folders)
            } catch (_: Throwable) {
            }
        }
    }

    /** Guarda los segundos acumulados en el historial y limpia el conteo. */
    private fun flushHistory() {
        val song = pendingSong
        val whole = pendingSeconds.toLong()
        val hour = pendingHour
        pendingSong = null
        pendingSeconds = 0.0
        pendingHour = null
        if (song == null || whole <= 0) return
        scope.launch(Dispatchers.IO) {
            try {
                history.record(
                    song.id, song.title, song.artist, whole,
                    album = song.album, hour = hour
                )
            } catch (t: Throwable) {
                // El historial nunca debe romper la reproducción
            }
        }
    }

    private fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                delay(500L)
                val vlcDuration = vlc.durationMs
                _state.update {
                    it.copy(
                        isPlaying = vlc.isPlaying,
                        positionMs = vlc.positionMs,
                        durationMs = if (vlcDuration > 0) vlcDuration else it.durationMs
                    )
                }
                // Historial: solo se cuenta mientras suena.
                val st = _state.value
                val song = if (st.isPlaying) st.currentSong else null
                if (song != null) {
                    if (pendingSong?.id != song.id) {
                        flushHistory()
                        pendingSong = song
                        pendingHour = SystemDates.hour()
                    }
                    pendingSeconds += 0.5
                    if (pendingSeconds >= 30.0) flushHistory()
                } else if (pendingSong != null) {
                    flushHistory()
                }
                // Cambio natural con fundido: al entrar en la ventana
                // de crossfadeSeconds, la siguiente entra fundiendo
                // (siempre, aunque «Fundido al saltar» esté apagado).
                // Repetir una y la parada programada no funden.
                if (st.crossfadeEnabled && st.isPlaying && fadeJob == null &&
                    st.repeatMode != RepeatMode.ONE && st.stopMode == null &&
                    st.durationMs > 0 && st.currentIndex >= 0
                ) {
                    val remainingMs = st.durationMs - vlc.positionMs
                    val windowMs = st.crossfadeSeconds * 1000L
                    if (remainingMs in 800..(windowMs + 500L)) {
                        val target = nextTargetIndex(st)
                        if (target != null && target != st.currentIndex) {
                            if (st.shuffleEnabled && st.queue.size > 1) {
                                shuffleHistory.add(st.currentIndex)
                            }
                            startFade(
                                target,
                                remainingMs.coerceIn(800L, windowMs)
                            )
                        }
                    }
                }
                // Vigilancia de atasco: sonando pero sin avanzar.
                // No vale el final de la pista (los últimos 2 s la
                // posición apenas se mueve antes del evento `finished`).
                if (song != null && fadeJob == null && st.durationMs > 0 &&
                    vlc.positionMs < st.durationMs - 2000
                ) {
                    val pos = vlc.positionMs
                    if (pos == lastWatchPositionMs) {
                        stallTicks++
                        if (stallTicks >= 4 && stallRecoveredFor != song.filePath) {
                            stallRecoveredFor = song.filePath
                            stallTicks = 0
                            vlc.play(song.filePath)
                        }
                    } else {
                        stallTicks = 0
                        lastWatchPositionMs = pos
                    }
                } else {
                    stallTicks = 0
                    lastWatchPositionMs = -1L
                }
            }
        }
    }
}
