// ViewModel principal: biblioteca, búsqueda, playlists, favoritos y reproducción
package com.aural.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aural.player.data.Album
import com.aural.player.data.AuralMood
import com.aural.player.data.AuralMoodOption
import com.aural.player.data.CustomAuralMood
import com.aural.player.data.AlbumsSort
import com.aural.player.data.albumCoverKey
import com.aural.player.data.Artist
import com.aural.player.data.ArtistsSort
import com.aural.player.data.Folder
import com.aural.player.data.FollowedArtistMeta
import com.aural.player.data.LocalArtistMeta
import com.aural.player.data.PlayHistoryStore
import com.aural.player.data.Playlist
import com.aural.player.data.PodcastClient
import com.aural.player.data.PodcastContinueItem
import com.aural.player.data.PodcastDownload
import com.aural.player.data.PodcastDownloadManager
import com.aural.player.data.PodcastEpisode
import com.aural.player.data.PodcastProgress
import com.aural.player.data.PodcastShow
import com.aural.player.data.RadioBrowserClient
import com.aural.player.data.RadioStation
import com.aural.player.data.Song
import com.aural.player.data.SettingsStore
import com.aural.player.data.DataSaverGate
import com.aural.player.data.SongCoverStore
import com.aural.player.data.downloadCoverUrl
import com.aural.player.data.TagEditor
import com.aural.player.data.TagWriteResult
import com.aural.player.data.TopArtist
import com.aural.player.data.TopSong
import com.aural.player.data.WeekStats
import com.aural.player.data.buildM3u
import com.aural.player.data.parseM3uFile
import com.aural.player.data.sortAlbums
import com.aural.player.data.sortArtists
import com.aural.player.data.youtubeVideoId
import android.app.PendingIntent
import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.aural.player.alarm.AlarmConfig
import com.aural.player.alarm.AlarmScheduler
import com.aural.player.playback.AudioFileInfo
import com.aural.player.playback.BpmAnalysis
import com.aural.player.playback.JamRoomControl
import com.aural.player.playback.PlayerUiState
import com.aural.player.playback.StopMode
import com.aural.player.youtube.YTResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File

/** Estado de la interfaz de la biblioteca. */
data class LibraryUiState(
    val songs: List<Song> = emptyList(),
    val isLoading: Boolean = true,
    val permissionGranted: Boolean = false,
    // El usuario negó el permiso y marcó "no volver a preguntar": el
    // diálogo del sistema ya no sale y hay que ir a Ajustes a mano.
    val permissionPermanentlyDenied: Boolean = false,
    val query: String = ""
) {
    /** Canciones que coinciden con la búsqueda actual. */
    val filteredSongs: List<Song>
        get() = if (query.isBlank()) songs
        else songs.filter {
            it.title.contains(query, true) ||
                it.artist.contains(query, true) ||
                it.album.contains(query, true)
        }
}

/** Estado de la letra de UNA fuente concreta para una
 *  canción. Cada fuente guarda su archivo en disco (1.5.3):
 *  elegir otra nunca pisa ni borra lo guardado, y lo que se
 *  muestra es siempre la mejor letra del teléfono. */
data class LyricSourceState(
    val sourceId: String,
    val status: Status,
    /** Archivo propio de esa fuente, si ya hay letra. */
    val path: String? = null,
    /** Qué trajo de verdad: "palabra", "linea" o "plana". */
    val kind: String? = null
) {
    enum class Status { LOADING, READY, EMPTY, OFFLINE }
}

/**
 * ViewModel único de la aplicación. Combina el repositorio MediaStore,
 * el almacén DataStore y el gestor de reproducción.
 */
class AuralViewModel(app: Application) : AndroidViewModel(app) {

    private val auralApp = app as AuralApp
    private val repository = auralApp.repository
    private val settings = auralApp.settings

    val playback = auralApp.playback

    /** Estado reactivo del reproductor para toda la UI. */
    val playerState: StateFlow<PlayerUiState> = playback.state

    /** Id de la canción actual: cambia solo al cambiar de pista. La
     *  biblioteca lo colecciona en vez de playerState entero para no
     *  recomponer cada 500 ms con el ticker de posición. */
    val currentSongId: StateFlow<Long?> = playerState
        .map { it.currentSong?.id }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Si suena ahora mismo: cambia solo al pausar/reanudar. */
    val isPlaying: StateFlow<Boolean> = playerState
        .map { it.isPlaying }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Presupuesto de fondo al abrir: máximo 2 trabajos
     *  de red no visibles a la vez (Descubre, defaults
     *  detrás, episodios). Lo interactivo no pasa por
     *  aquí y manda sobre el prefetch. */
    private val feedBackgroundBudget = Semaphore(2)

    private suspend fun <T> withFeedBackgroundBudget(
        block: suspend () -> T
    ): T {
        // Lo no visible (Descubre, Tendencias, afiliados,
        // emisoras/episodios de Inicio) no compite con las
        // canciones que el usuario está mirando: espera
        // acotada a que el carril interactivo se vacíe.
        val waitDeadline =
            android.os.SystemClock.elapsedRealtime() +
                12_000L
        while (com.aural.player.youtube.NewPipeHttpGate
                .interactiveInFlightCount() > 0 &&
            android.os.SystemClock.elapsedRealtime() <
            waitDeadline
        ) {
            kotlinx.coroutines.delay(150L)
        }
        return feedBackgroundBudget.withPermit { block() }
    }

    /** Presupuesto de fondo compartido con Inicio
     *  (afiliados/Tendencias): máximo 2 redes no
     *  visibles a la vez al abrir. */
    suspend fun <T> runFeedBackground(
        block: suspend () -> T
    ): T = withFeedBackgroundBudget(block)

    private fun noteFeedInteractiveIntent(
        newGeneration: Boolean = false
    ): Long {
        com.aural.player.youtube.FeedDiagnostic
            .noteSpeculativeCancelled(
                com.aural.player.youtube
                    .YouTubeStreamResolver
                    .cancelSpeculativeForInteractive()
            )
        return if (newGeneration) {
            com.aural.player.youtube.NewPipeHttpGate
                .beginInteractiveIntent()
        } else {
            com.aural.player.youtube.NewPipeHttpGate
                .noteInteractiveIntent()
            com.aural.player.youtube.NewPipeHttpGate
                .currentInteractiveGeneration()
        }
    }

    private val _library = MutableStateFlow(LibraryUiState())
    val library: StateFlow<LibraryUiState> = _library.asStateFlow()

    /** Playlists persistidas. */
    val playlists: StateFlow<List<Playlist>> = settings.playlists.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    /** Aviso con «Deshacer» (quitar de lista/favoritas/cola). */
    data class UndoNotice(
        val id: Long,
        val text: String,
        val undo: () -> Unit,
        // Para el anillo de cuenta atrás de la barra.
        val shownAtMs: Long = System.currentTimeMillis(),
        val durationMs: Long = 6_000L
    )

    private val _undoNotice = MutableStateFlow<UndoNotice?>(null)
    val undoNotice: StateFlow<UndoNotice?> = _undoNotice.asStateFlow()
    private var undoNoticeSeq = 0L

    fun showUndoNotice(text: String, undo: () -> Unit) {
        val id = ++undoNoticeSeq
        val notice = UndoNotice(id, text, undo)
        _undoNotice.value = notice
        viewModelScope.launch {
            kotlinx.coroutines.delay(notice.durationMs)
            if (_undoNotice.value?.id == id) {
                _undoNotice.value = null
            }
        }
    }

    fun performUndo() {
        val notice = _undoNotice.value ?: return
        _undoNotice.value = null
        notice.undo()
    }

    fun dismissUndoNotice() {
        _undoNotice.value = null
    }

    /** Emisoras guardadas por el usuario. */
    val radioStations: StateFlow<List<RadioStation>> = settings.radioStations.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )

    /** Podcasts guardados por el usuario. */
    val podcastShows: StateFlow<List<PodcastShow>> = settings.podcastShows.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )

    /** Progreso por episodio (feedUrl|guid -> progreso). */
    val podcastProgress: StateFlow<Map<String, PodcastProgress>> =
        settings.podcastProgress.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptyMap()
        )

    /** Descargas de episodios: registro y progreso en curso. */
    private val podcastDownloadManager = PodcastDownloadManager(app)
    val podcastDownloads: StateFlow<Map<String, PodcastDownload>> =
        settings.podcastDownloads.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptyMap()
        )
    val podcastDownloadProgress: StateFlow<Map<String, Float>> =
        podcastDownloadManager.progress
    val podcastDownloadingKeys: StateFlow<Set<String>> =
        podcastDownloadManager.downloadingKeys
    val podcastDownloadDetails:
        StateFlow<Map<String, com.aural.player.data.ActiveDownload>> =
        podcastDownloadManager.details

    /** Playlists online guardadas como referencia. */
    val savedOnlinePlaylists:
        StateFlow<List<com.aural.player.data.SavedOnlinePlaylist>> =
        settings.savedOnlinePlaylists.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptyList()
        )

    fun toggleSavedOnlinePlaylist(
        playlist: com.aural.player.youtube.OnlineCollectionResult
    ) {
        viewModelScope.launch {
            if (savedOnlinePlaylists.value.any { it.url == playlist.url }) {
                settings.removeSavedOnlinePlaylist(playlist.url)
            } else {
                settings.addSavedOnlinePlaylist(
                    com.aural.player.data.SavedOnlinePlaylist(
                        url = playlist.url,
                        title = playlist.title,
                        subtitle = playlist.subtitle,
                        thumbnailUrl = playlist.thumbnailUrl,
                        thumbnailLargeUrl = playlist.thumbnailLargeUrl
                    )
                )
                // Al guardarla, su portada y miniaturas bajan ya:
                // se ve sin conexión aunque no se descargue
                // ni una canción.
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    var espera = 0
                    while (
                        savedOnlinePlaylists.value.none { it.url == playlist.url } &&
                        espera < 10
                    ) {
                        kotlinx.coroutines.delay(200)
                        espera++
                    }
                    val fetched = runCatching {
                        com.aural.player.youtube.YouTubeManager(
                            getApplication<Application>()
                        ).fetchCollectionSongs(playlist)
                    }.getOrDefault(emptyList())
                    if (fetched.isNotEmpty()) {
                        saveSavedPlaylistSnapshot(playlist, fetched)
                    } else {
                        // Sin lista (sin conexión): al menos la portada.
                        val dir = playlistArtDir(playlist.url)
                        val coverOk = downloadArtTo(
                            java.io.File(dir, "cover.jpg"), playlist.thumbnailUrl
                        )
                        val largeOk = downloadArtTo(
                            java.io.File(dir, "cover_large.jpg"),
                            playlist.thumbnailLargeUrl ?: playlist.thumbnailUrl
                        )
                        savedOnlinePlaylists.value
                            .firstOrNull { it.url == playlist.url }
                            ?.let { saved ->
                                settings.updateSavedOnlinePlaylist(
                                    saved.copy(
                                        localThumbnailPath = if (coverOk) {
                                            java.io.File(dir, "cover.jpg").absolutePath
                                        } else saved.localThumbnailPath,
                                        localThumbnailLargePath = if (largeOk) {
                                            java.io.File(dir, "cover_large.jpg").absolutePath
                                        } else saved.localThumbnailLargePath
                                    )
                                )
                            }
                    }
                }
            }
        }
    }

    fun removeSavedOnlinePlaylist(url: String) {
        viewModelScope.launch {
            settings.removeSavedOnlinePlaylist(url)
            settings.clearPlaylistDownloads(url)
            // Sin huérfanos: se borran las imágenes guardadas.
            // Las canciones descargadas son del usuario y quedan.
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                playlistArtDir(url).deleteRecursively()
            }
        }
    }

    /** Renombra la copia guardada (nada cambia en YouTube). */
    fun renameSavedOnlinePlaylist(url: String, newName: String) {
        val name = newName.trim()
        if (name.isBlank()) return
        val saved = savedOnlinePlaylists.value.firstOrNull { it.url == url }
            ?: return
        viewModelScope.launch {
            settings.updateSavedOnlinePlaylist(saved.copy(title = name))
        }
    }

    /** Quita la foto local de la playlist guardada. */
    fun removeSavedOnlinePlaylistCover(url: String) {
        val saved = savedOnlinePlaylists.value.firstOrNull { it.url == url }
            ?: return
        viewModelScope.launch {
            settings.updateSavedOnlinePlaylist(
                saved.copy(
                    localThumbnailPath = null,
                    localThumbnailLargePath = null,
                    coverRemoved = true
                )
            )
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val dir = playlistArtDir(url)
                java.io.File(dir, "cover.jpg").delete()
                java.io.File(dir, "cover_large.jpg").delete()
            }
        }
    }

    /** Descargas hechas desde cada playlist guardada. */
    val playlistDownloads: StateFlow<Map<String, Map<String, Long>>> =
        settings.playlistDownloads.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptyMap()
        )

    /**
     * Canciones online ya descargadas (videoId -> mediaId local), solo
     * las cuyo archivo sigue en la biblioteca. Sirve para no ofrecer
     * «Descargar» otra vez y para borrar el archivo correcto.
     */
    val downloadedOnlineMedia: StateFlow<Map<String, Long>> =
        combine(playlistDownloads, _library) { registries, lib ->
            val localIds = lib.songs.map { it.id }.toSet()
            registries.values
                .flatMap { it.entries }
                .filter { it.value in localIds }
                .associate { it.key to it.value }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun recordPlaylistDownload(playlistUrl: String, videoId: String, mediaId: Long) {
        if (mediaId <= 0L) return
        viewModelScope.launch {
            settings.recordPlaylistDownload(playlistUrl, videoId, mediaId)
            migrateDownloadedIdentity(videoId, mediaId)
        }
    }

    /**
     * Al completarse una descarga, la favorita y las
     * playlists pasan del id online al local: la canción
     * queda con una sola identidad. Las letras guardadas
     * (Auto y cada fuente), su ajuste y el estado de
     * búsqueda viajan con ella (1.5.3): la descargada no
     * vuelve a buscar lo que ya tenía.
     */
    private suspend fun migrateDownloadedIdentity(
        videoId: String,
        mediaId: Long,
        result: YTResult? = null
    ) {
        val onlineId = result?.let { registerOnlineSong(it).id }
            ?: onlineSongs.value.values
                .firstOrNull { it.videoId == videoId }?.id
            ?: return
        migrateLyricFiles(onlineId, mediaId)
        settings.migrateSongIdentity(onlineId, mediaId)
        // Si la asociación migrada apuntaba al archivo del id
        // online y ya existe el del id local, se reapunta.
        val migratedPath = settings.lrcMap.first()[mediaId]
        val localAuto = autoLyricFile(mediaId)
        if (migratedPath == autoLyricFile(onlineId).absolutePath &&
            localAuto.isFile && localAuto.length() > 0
        ) {
            settings.setLrcForSong(mediaId, localAuto.absolutePath)
        }
        _bestLocalLyrics.value = _bestLocalLyrics.value - onlineId
        _lyricSourceStates.value =
            _lyricSourceStates.value - onlineId
        scanLocalLyrics(mediaId, settings.lyricSource.first())
        bumpLyricVersion(mediaId)
        // El historial de escucha también pasa a la identidad local:
        // la canción descargada no duplica sus estadísticas.
        playHistory.migrateIdentity(onlineId, mediaId)
    }

    /**
     * Copia los archivos de letra del id online al local
     * (Auto y cada fuente). Si el local ya tiene el suyo,
     * solo se pisa cuando el online es mejor sincronía:
     * nunca se degrada una palabra por palabra guardada.
     * Los archivos del id online se quedan donde están.
     */
    private suspend fun migrateLyricFiles(fromId: Long, toId: Long) {
        if (fromId == toId) return
        withContext(Dispatchers.IO) {
            fun copyIfBetter(from: File, to: File) {
                try {
                    if (!from.isFile || from.length() == 0L) return
                    val fromContent = from.readText()
                    if (fromContent.isBlank()) return
                    val toKind = if (to.isFile && to.length() > 0) {
                        lyricKindOf(to.readText())
                    } else {
                        null
                    }
                    if (lyricKindRank(lyricKindOf(fromContent)) >=
                        lyricKindRank(toKind)
                    ) {
                        to.parentFile?.mkdirs()
                        to.writeText(fromContent)
                    }
                } catch (e: Exception) {
                    // Sin copia: la asociación migrada sigue
                    // apuntando al archivo online, que existe.
                }
            }
            copyIfBetter(autoLyricFile(fromId), autoLyricFile(toId))
            for (option in
                com.aural.player.data.LyricsSearch.sourceOptions) {
                copyIfBetter(
                    sourceLyricFile(fromId, option.id),
                    sourceLyricFile(toId, option.id)
                )
            }
        }
    }

    private fun artKey(value: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    private fun playlistArtDir(url: String): java.io.File =
        java.io.File(getApplication<Application>().filesDir, "playlist_art/${artKey(url)}")

    private fun podcastArtDir(feedUrl: String): java.io.File =
        java.io.File(getApplication<Application>().filesDir, "podcast_art/${artKey(feedUrl)}")

    /** Descarga una imagen a un archivo local (tope 2 MB). */
    private fun downloadArtTo(file: java.io.File, url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        if (file.exists() && file.length() > 0L) return true
        return try {
            val connection = java.net.URL(url).openConnection()
            connection.connectTimeout = 15_000
            connection.readTimeout = 20_000
            connection.getInputStream().use { input ->
                file.parentFile?.mkdirs()
                val tmp = java.io.File(file.parentFile, file.name + ".tmp")
                tmp.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > 2L * 1024L * 1024L) {
                            tmp.delete()
                            return false
                        }
                        output.write(buffer, 0, read)
                    }
                }
                if (tmp.length() > 0L) tmp.renameTo(file) else false
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Guarda la foto de una playlist online ya abierta: sus
     * canciones y sus imágenes quedan en el teléfono para
     * verlas sin conexión. Corre en segundo plano al abrir
     * el detalle (migración perezosa: lo que no se toca, no
     * gasta datos).
     */
    fun saveSavedPlaylistSnapshot(
        collection: com.aural.player.youtube.OnlineCollectionResult,
        results: List<YTResult>
    ) {
        val saved = savedOnlinePlaylists.value.firstOrNull { it.url == collection.url }
            ?: return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val dir = playlistArtDir(collection.url)
            val coverFile = java.io.File(dir, "cover.jpg")
            val coverLargeFile = java.io.File(dir, "cover_large.jpg")
            // Si el usuario quitó la foto, el refresco no la trae
            // de vuelta.
            val coverOk = !saved.coverRemoved &&
                downloadArtTo(coverFile, collection.thumbnailUrl)
            val largeOk = !saved.coverRemoved && downloadArtTo(
                coverLargeFile,
                collection.thumbnailLargeUrl ?: collection.thumbnailUrl
            )
            val songs = results.map { result ->
                val thumbFile = java.io.File(
                    dir, result.videoId.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".jpg"
                )
                val ok = downloadArtTo(thumbFile, result.thumbnailUrl)
                com.aural.player.data.SavedOnlineSong(
                    videoId = result.videoId,
                    title = result.title,
                    artist = result.artist,
                    durationSec = result.durationSec,
                    thumbnailUrl = result.thumbnailUrl,
                    thumbnailLargeUrl = result.thumbnailLargeUrl,
                    localThumbnailPath = if (ok) thumbFile.absolutePath else null,
                    album = result.album?.takeIf { it.isNotBlank() }
                )
            }
            settings.updateSavedOnlinePlaylist(
                saved.copy(
                    // El nombre guardado manda: un renombre del
                    // usuario sobrevive al refresco.
                    title = saved.title,
                    subtitle = collection.subtitle,
                    thumbnailUrl = collection.thumbnailUrl,
                    thumbnailLargeUrl = collection.thumbnailLargeUrl,
                    localThumbnailPath = if (coverOk) coverFile.absolutePath else saved.localThumbnailPath,
                    localThumbnailLargePath = if (largeOk) coverLargeFile.absolutePath else saved.localThumbnailLargePath,
                    songs = songs
                )
            )
        }
    }

    /** Guarda la portada del programa en el teléfono (una por podcast). */
    fun ensurePodcastArt(show: PodcastShow) {
        if (!show.localImagePath.isNullOrBlank() &&
            java.io.File(show.localImagePath).exists()
        ) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val file = java.io.File(podcastArtDir(show.feedUrl), "cover.jpg")
            if (downloadArtTo(file, show.imageUrl)) {
                settings.updatePodcastShow(
                    show.copy(localImagePath = file.absolutePath)
                )
            }
        }
    }

    /** Cancela la descarga de un episodio en curso. */
    fun cancelPodcastDownload(key: String) {
        podcastDownloadManager.cancel(key)
    }

    fun cancelPodcastDownloadForSong(song: Song) {
        val feedUrl = song.podcastFeedUrl ?: return
        val guid = song.podcastGuid ?: return
        podcastDownloadManager.cancel(
            PodcastEpisode.progressKey(feedUrl, guid)
        )
    }

    /** Descubrimiento en búsqueda: resultados y estado por
     *  chip, con la consulta que los produjo para no mostrar
     *  un vacío adelantado mientras la búsqueda corre. */
    private val _radioSearchResults = MutableStateFlow<List<RadioStation>>(emptyList())
    val radioSearchResults: StateFlow<List<RadioStation>> =
        _radioSearchResults.asStateFlow()
    private val _radioSearching = MutableStateFlow(false)
    val radioSearching: StateFlow<Boolean> = _radioSearching.asStateFlow()
    private val _radioSearchQuery = MutableStateFlow("")
    val radioSearchQuery: StateFlow<String> = _radioSearchQuery.asStateFlow()
    // Error de la búsqueda con texto: sin esto un fallo del
    // directorio se pintaba como «sin resultados».
    private val _radioSearchError = MutableStateFlow(false)
    val radioSearchError: StateFlow<Boolean> =
        _radioSearchError.asStateFlow()
    private var radioSearchJob: Job? = null
    private var radioSearchGeneration = 0

    private val _podcastSearchResults = MutableStateFlow<List<PodcastShow>>(emptyList())
    val podcastSearchResults: StateFlow<List<PodcastShow>> =
        _podcastSearchResults.asStateFlow()
    private val _podcastSearching = MutableStateFlow(false)
    val podcastSearching: StateFlow<Boolean> = _podcastSearching.asStateFlow()
    private val _podcastSearchQuery = MutableStateFlow("")
    val podcastSearchQuery: StateFlow<String> = _podcastSearchQuery.asStateFlow()
    private val _podcastSearchError = MutableStateFlow(false)
    val podcastSearchError: StateFlow<Boolean> =
        _podcastSearchError.asStateFlow()
    private var podcastSearchJob: Job? = null
    private var podcastSearchGeneration = 0

    /** Caché de navegación de Emisoras/Podcasts: resultados
     *  y página por consulta en memoria de sesión. Cambiar
     *  de pestaña no vuelve a buscar; «Cargar más» solo al
     *  tocar y añade sin duplicados. */
    private data class RadioSearchCacheEntry(
        val results: List<RadioStation>,
        val nextOffset: Int,
        val exhausted: Boolean
    )

    private data class PodcastSearchCacheEntry(
        val results: List<PodcastShow>,
        val nextLimit: Int,
        val exhausted: Boolean
    )

    private val radioSearchCache =
        mutableMapOf<String, RadioSearchCacheEntry>()
    private val podcastSearchCache =
        mutableMapOf<String, PodcastSearchCacheEntry>()

    private val _radioPageState = MutableStateFlow(
        com.aural.player.youtube.OnlinePageState()
    )
    val radioPageState:
        StateFlow<com.aural.player.youtube.OnlinePageState> =
        _radioPageState.asStateFlow()

    private val _podcastPageState = MutableStateFlow(
        com.aural.player.youtube.OnlinePageState()
    )
    val podcastPageState:
        StateFlow<com.aural.player.youtube.OnlinePageState> =
        _podcastPageState.asStateFlow()

    private fun radioPageStateFor(
        entry: RadioSearchCacheEntry?
    ): com.aural.player.youtube.OnlinePageState = when {
        entry == null ->
            com.aural.player.youtube.OnlinePageState()
        entry.exhausted ->
            com.aural.player.youtube.OnlinePageState(
                exhausted = true
            )
        else -> com.aural.player.youtube.OnlinePageState(
            hasMore = true
        )
    }

    private fun podcastPageStateFor(
        entry: PodcastSearchCacheEntry?
    ): com.aural.player.youtube.OnlinePageState = when {
        entry == null ->
            com.aural.player.youtube.OnlinePageState()
        entry.exhausted ->
            com.aural.player.youtube.OnlinePageState(
                exhausted = true
            )
        else -> com.aural.player.youtube.OnlinePageState(
            hasMore = true
        )
    }

    fun searchRadio(query: String) {
        val term = query.trim()
        if (term.isBlank()) {
            _radioSearchQuery.value = ""
            _radioSearching.value = false
            _radioSearchError.value = false
            _radioPageState.value =
                com.aural.player.youtube.OnlinePageState()
            return
        }
        val key = term.lowercase()
        noteFeedInteractiveIntent(newGeneration = true)
        val generation = ++radioSearchGeneration
        radioSearchCache[key]?.let { cached ->
            radioSearchJob?.cancel()
            _radioSearchResults.value = cached.results
            _radioSearchQuery.value = term
            _radioSearching.value = false
            _radioSearchError.value = false
            _radioPageState.value = radioPageStateFor(cached)
            return
        }
        if (_radioSearching.value &&
            _radioSearchQuery.value == term
        ) {
            return
        }
        radioSearchJob?.cancel()
        _radioSearching.value = true
        _radioSearchError.value = false
        _radioPageState.value =
            com.aural.player.youtube.OnlinePageState(
                loading = true
            )
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        radioSearchJob = viewModelScope.launch {
            val outcome = RadioBrowserClient
                .searchResult(term, 50, 0)
            val results = outcome.getOrDefault(emptyList())
                .distinctBy { it.id }
            if (generation != radioSearchGeneration) {
                return@launch
            }
            val entry = RadioSearchCacheEntry(
                results = results,
                nextOffset = 50,
                exhausted = results.size < 50
            )
            if (results.isNotEmpty()) {
                radioSearchCache[key] = entry
            }
            _radioSearchResults.value = results
            _radioSearchQuery.value = term
            _radioSearching.value = false
            _radioSearchError.value = outcome.isFailure
            _radioPageState.value = radioPageStateFor(entry)
            com.aural.player.youtube.FeedDiagnostic.record(
                com.aural.player.youtube.FeedDiagnostic.Event(
                    surface = "emisoras",
                    section = "texto",
                    cache = "sin caché",
                    source = "radio-browser",
                    requests = 1,
                    fallback = 0,
                    permitWaitMs = 0L,
                    speculativeCancelled =
                        com.aural.player.youtube.FeedDiagnostic
                            .consumeSpeculativeCancelled(),
                    items = results.size,
                    bufferItems = 0,
                    firstPaintMs =
                        android.os.SystemClock.elapsedRealtime() -
                            startedElapsedMs
                )
            )
        }
    }

    fun loadMoreRadioSearch() {
        val term = _radioSearchQuery.value
        if (term.isBlank() || _radioPageState.value.loading ||
            !_radioPageState.value.hasMore
        ) {
            return
        }
        val key = term.lowercase()
        val cached = radioSearchCache[key] ?: return
        if (cached.exhausted) return
        noteFeedInteractiveIntent()
        _radioPageState.value =
            com.aural.player.youtube.OnlinePageState(
                hasMore = true,
                loading = true
            )
        radioSearchJob = viewModelScope.launch {
            try {
                val page = RadioBrowserClient.search(
                    term, 50, cached.nextOffset
                ).distinctBy { it.id }
                val merged = (cached.results + page)
                    .distinctBy { it.id }
                val entry = RadioSearchCacheEntry(
                    results = merged,
                    nextOffset = cached.nextOffset + 50,
                    exhausted = page.isEmpty() ||
                        merged.size == cached.results.size
                )
                radioSearchCache[key] = entry
                if (_radioSearchQuery.value == term) {
                    _radioSearchResults.value = merged
                    _radioPageState.value =
                        radioPageStateFor(entry)
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) {
                    throw e
                }
                if (_radioSearchQuery.value == term) {
                    _radioPageState.value =
                        com.aural.player.youtube.OnlinePageState(
                            hasMore = true,
                            error = true
                        )
                }
            }
        }
    }

    fun searchPodcasts(query: String) {
        val term = query.trim()
        if (term.isBlank()) {
            _podcastSearchQuery.value = ""
            _podcastSearching.value = false
            _podcastSearchError.value = false
            _podcastPageState.value =
                com.aural.player.youtube.OnlinePageState()
            return
        }
        val key = term.lowercase()
        noteFeedInteractiveIntent(newGeneration = true)
        val generation = ++podcastSearchGeneration
        podcastSearchCache[key]?.let { cached ->
            podcastSearchJob?.cancel()
            _podcastSearchResults.value = cached.results
            _podcastSearchQuery.value = term
            _podcastSearching.value = false
            _podcastSearchError.value = false
            _podcastPageState.value = podcastPageStateFor(cached)
            return
        }
        if (_podcastSearching.value &&
            _podcastSearchQuery.value == term
        ) {
            return
        }
        podcastSearchJob?.cancel()
        _podcastSearching.value = true
        _podcastSearchError.value = false
        _podcastPageState.value =
            com.aural.player.youtube.OnlinePageState(
                loading = true
            )
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        podcastSearchJob = viewModelScope.launch {
            val outcome = PodcastClient
                .searchPodcastsResult(term, 30)
            val results = outcome.getOrDefault(emptyList())
                .distinctBy { it.feedUrl }
            if (generation != podcastSearchGeneration) {
                return@launch
            }
            val entry = PodcastSearchCacheEntry(
                results = results,
                nextLimit = 50,
                exhausted = results.size < 30
            )
            if (results.isNotEmpty()) {
                podcastSearchCache[key] = entry
            }
            _podcastSearchResults.value = results
            _podcastSearchQuery.value = term
            _podcastSearching.value = false
            _podcastSearchError.value = outcome.isFailure
            _podcastPageState.value = podcastPageStateFor(entry)
            com.aural.player.youtube.FeedDiagnostic.record(
                com.aural.player.youtube.FeedDiagnostic.Event(
                    surface = "podcasts",
                    section = "texto",
                    cache = "sin caché",
                    source = "directorio",
                    requests = 1,
                    fallback = 0,
                    permitWaitMs = 0L,
                    speculativeCancelled =
                        com.aural.player.youtube.FeedDiagnostic
                            .consumeSpeculativeCancelled(),
                    items = results.size,
                    bufferItems = 0,
                    firstPaintMs =
                        android.os.SystemClock.elapsedRealtime() -
                            startedElapsedMs
                )
            )
        }
    }

    /** El directorio de podcasts no pagina por cursor en
     *  esta vía: se pide el tope de 50 una sola vez al
     *  tocar, se añade sin duplicados y ahí termina. */
    fun loadMorePodcastSearch() {
        val term = _podcastSearchQuery.value
        if (term.isBlank() || _podcastPageState.value.loading ||
            !_podcastPageState.value.hasMore
        ) {
            return
        }
        val key = term.lowercase()
        val cached = podcastSearchCache[key] ?: return
        if (cached.exhausted) return
        noteFeedInteractiveIntent()
        _podcastPageState.value =
            com.aural.player.youtube.OnlinePageState(
                hasMore = true,
                loading = true
            )
        podcastSearchJob = viewModelScope.launch {
            try {
                val page = PodcastClient.searchPodcasts(
                    term, cached.nextLimit
                ).distinctBy { it.feedUrl }
                val merged = (cached.results + page)
                    .distinctBy { it.feedUrl }
                val entry = PodcastSearchCacheEntry(
                    results = merged,
                    nextLimit = cached.nextLimit,
                    exhausted = true
                )
                podcastSearchCache[key] = entry
                if (_podcastSearchQuery.value == term) {
                    _podcastSearchResults.value = merged
                    _podcastPageState.value =
                        podcastPageStateFor(entry)
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) {
                    throw e
                }
                if (_podcastSearchQuery.value == term) {
                    _podcastPageState.value =
                        com.aural.player.youtube.OnlinePageState(
                            hasMore = true,
                            error = true
                        )
                }
            }
        }
    }

    fun clearCollectionSearch() {
        // Ya no borra resultados: salir de Emisoras/Podcasts
        // o pasar a Locales no obliga a buscar de nuevo al
        // volver. Solo se limpia la consulta activa.
        _radioSearchQuery.value = ""
        _podcastSearchQuery.value = ""
        _radioSearching.value = false
        _podcastSearching.value = false
    }

    /** Sugerencias online sin texto: emisoras cubanas y de los
     *  géneros de la colección; podcasts relacionados con lo
     *  guardado y categorías en español. */
    private val _radioSuggestions = MutableStateFlow<List<RadioStation>>(emptyList())
    val radioSuggestions: StateFlow<List<RadioStation>> =
        _radioSuggestions.asStateFlow()
    private val _radioSuggestionsLoading = MutableStateFlow(false)
    val radioSuggestionsLoading: StateFlow<Boolean> =
        _radioSuggestionsLoading.asStateFlow()
    private var radioSuggestionsJob: Job? = null

    private val _podcastSuggestions = MutableStateFlow<List<PodcastShow>>(emptyList())
    val podcastSuggestions: StateFlow<List<PodcastShow>> =
        _podcastSuggestions.asStateFlow()
    private val _podcastSuggestionsLoading = MutableStateFlow(false)
    val podcastSuggestionsLoading: StateFlow<Boolean> =
        _podcastSuggestionsLoading.asStateFlow()
    private var podcastSuggestionsJob: Job? = null

    /** Defaults Emisoras/Podcasts en disco 24 h stale-first:
     *  tras reiniciar el proceso pintan sin red; vencidos
     *  se sirven igual y refrescan detrás. Un fallo deja
     *  cooldown corto, no envenena la sesión. */
    private var radioSuggestionsRetryAfterMs = 0L
    private var radioSuggestionsFullLoaded = false
    private var podcastSuggestionsRetryAfterMs = 0L

    private fun feedDefaultsCacheFile(): File = File(
        getApplication<Application>().filesDir,
        "feed_defaults_cache.json"
    )

    private fun readFeedDefaultsCache(): org.json.JSONObject =
        try {
            val file = feedDefaultsCacheFile()
            if (file.exists()) {
                org.json.JSONObject(file.readText())
            } else {
                org.json.JSONObject()
            }
        } catch (_: Exception) {
            org.json.JSONObject()
        }

    private fun writeFeedDefaultsCache(
        key: String,
        items: org.json.JSONArray
    ) {
        try {
            val root = readFeedDefaultsCache()
            root.put(
                key,
                org.json.JSONObject()
                    .put("savedAtMs", System.currentTimeMillis())
                    .put("items", items)
            )
            feedDefaultsCacheFile().writeText(root.toString())
        } catch (_: Exception) {
            // Caché oportunista.
        }
    }

    private fun cachedRadioSuggestions():
        Pair<List<RadioStation>, Long>? {
        val entry = readFeedDefaultsCache()
            .optJSONObject("radio") ?: return null
        val arr = entry.optJSONArray("items") ?: return null
        val list = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val url = obj.optString("streamUrl")
                if (id.isBlank() || url.isBlank()) continue
                add(
                    RadioStation(
                        id = id,
                        name = obj.optString("name"),
                        streamUrl = url,
                        country = obj.optString("country"),
                        genre = obj.optString("genre"),
                        bitrateKbps = obj.optInt(
                            "bitrateKbps", 0
                        ),
                        logoUrl = obj.optString("logoUrl")
                            .ifBlank { null },
                        codec = obj.optString("codec")
                    )
                )
            }
        }
        return if (list.isEmpty()) {
            null
        } else {
            list to entry.optLong("savedAtMs", 0L)
        }
    }

    private fun cacheRadioSuggestions(
        list: List<RadioStation>
    ) {
        if (list.isEmpty()) return
        writeFeedDefaultsCache(
            "radio",
            org.json.JSONArray().apply {
                list.forEach { station ->
                    put(org.json.JSONObject().apply {
                        put("id", station.id)
                        put("name", station.name)
                        put("streamUrl", station.streamUrl)
                        put("country", station.country)
                        put("genre", station.genre)
                        put("bitrateKbps", station.bitrateKbps)
                        put("codec", station.codec)
                        station.logoUrl?.let { put("logoUrl", it) }
                    })
                }
            }
        )
    }

    private fun cachedPodcastSuggestions():
        Pair<List<PodcastShow>, Long>? {
        val entry = readFeedDefaultsCache()
            .optJSONObject("podcast") ?: return null
        val arr = entry.optJSONArray("items") ?: return null
        val list = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val feedUrl = obj.optString("feedUrl")
                if (feedUrl.isBlank()) continue
                add(
                    PodcastShow(
                        id = obj.optString("id")
                            .ifBlank { feedUrl },
                        title = obj.optString("title"),
                        feedUrl = feedUrl,
                        imageUrl = obj.optString("imageUrl")
                            .ifBlank { null },
                        author = obj.optString("author")
                    )
                )
            }
        }
        return if (list.isEmpty()) {
            null
        } else {
            list to entry.optLong("savedAtMs", 0L)
        }
    }

    private fun cachePodcastSuggestions(
        list: List<PodcastShow>
    ) {
        if (list.isEmpty()) return
        writeFeedDefaultsCache(
            "podcast",
            org.json.JSONArray().apply {
                list.forEach { show ->
                    put(org.json.JSONObject().apply {
                        put("id", show.id)
                        put("title", show.title)
                        put("feedUrl", show.feedUrl)
                        show.imageUrl?.let { put("imageUrl", it) }
                        put("author", show.author)
                    })
                }
            }
        )
    }

    /** [previewOnly]: vista previa de Inicio (solo Cuba,
     *  sin géneros ni pisar la caché completa). Los
     *  defaults completos de Emisoras siguen lazy: red
     *  completa solo al acceder a la sección. */
    fun loadRadioSuggestions(
        visible: Boolean = false,
        previewOnly: Boolean = false
    ) {
        if (radioSuggestionsJob?.isActive == true) return
        if (previewOnly && radioSuggestionsFullLoaded) return
        val nowMs = System.currentTimeMillis()
        if (nowMs < radioSuggestionsRetryAfterMs &&
            _radioSuggestions.value.isNotEmpty()
        ) {
            return
        }
        if (visible) noteFeedInteractiveIntent()
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        radioSuggestionsJob = viewModelScope.launch {
            try {
                var firstPaintMs: Long? = null
                val cached = withContext(Dispatchers.IO) {
                    cachedRadioSuggestions()
                }
                if (cached != null) {
                    _radioSuggestions.value = cached.first
                    _radioSuggestionsLoading.value = false
                    firstPaintMs =
                        android.os.SystemClock
                            .elapsedRealtime() -
                            startedElapsedMs
                    if (System.currentTimeMillis() -
                        cached.second < 24L * 60L * 60L * 1000L &&
                        (previewOnly ||
                            radioSuggestionsFullLoaded)
                    ) {
                        return@launch
                    }
                } else {
                    _radioSuggestionsLoading.value = true
                }
                // Fondo con ahorro en datos móviles: solo
                // caché; al entrar visible sí se pide.
                if (!visible &&
                    DataSaverGate.active(
                        getApplication<Application>()
                    )
                ) {
                    return@launch
                }
                val genres = if (previewOnly) {
                    emptyList()
                } else {
                    radioStations.value
                        .flatMap { it.genre.split(",") }
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .take(2)
                }
                val load: suspend () -> List<RadioStation> = {
                    val merged =
                        LinkedHashMap<String, RadioStation>()
                    fun publish() {
                        if (merged.isNotEmpty()) {
                            _radioSuggestions.value =
                                merged.values.take(50)
                            _radioSuggestionsLoading.value =
                                false
                            if (firstPaintMs == null) {
                                firstPaintMs =
                                    android.os.SystemClock
                                        .elapsedRealtime() -
                                        startedElapsedMs
                            }
                        }
                    }
                    // Cuba primero y a pintar; géneros
                    // después en paralelo, sin bloquear el
                    // primer pintado ni sumarse en serie.
                    withTimeoutOrNull(10_000L) {
                        RadioBrowserClient.searchByCountry(
                            "Cuba",
                            limit = if (previewOnly) 15 else 30
                        )
                    }?.forEach { merged[it.id] = it }
                    publish()
                    if (genres.isNotEmpty()) {
                        coroutineScope {
                            genres.map { genre ->
                                async {
                                    withTimeoutOrNull(
                                        8_000L
                                    ) {
                                        RadioBrowserClient
                                            .searchByTag(
                                                genre,
                                                limit = 20
                                            )
                                    }.orEmpty()
                                }
                            }.awaitAll().forEach { found ->
                                found.forEach {
                                    merged.putIfAbsent(
                                        it.id, it
                                    )
                                }
                            }
                        }
                        publish()
                    }
                    merged.values.take(50)
                }
                val results = if (visible) {
                    load()
                } else {
                    withFeedBackgroundBudget { load() }
                }
                if (results.isNotEmpty()) {
                    _radioSuggestions.value = results
                    if (!previewOnly) {
                        radioSuggestionsFullLoaded = true
                        withContext(Dispatchers.IO) {
                            cacheRadioSuggestions(results)
                        }
                    }
                    radioSuggestionsRetryAfterMs = 0L
                } else {
                    // Fallo/vacío: cooldown, no sesión muerta.
                    radioSuggestionsRetryAfterMs =
                        System.currentTimeMillis() + 5 * 60_000L
                }
                com.aural.player.youtube.FeedDiagnostic.record(
                    com.aural.player.youtube.FeedDiagnostic
                        .Event(
                            surface = "emisoras",
                            section = "defaults",
                            cache = when {
                                cached == null -> "sin caché"
                                System.currentTimeMillis() -
                                    cached.second <
                                    24L * 60L * 60L * 1000L ->
                                    "disco vigente"
                                else -> "disco stale+red"
                            },
                            source = if (previewOnly) {
                                "radio-browser-inicio-preview"
                            } else if (visible) {
                                "radio-browser-acceso"
                            } else {
                                "radio-browser-fondo"
                            },
                            requests = 1 + genres.size,
                            fallback = 0,
                            permitWaitMs = 0L,
                            speculativeCancelled =
                        com.aural.player.youtube.FeedDiagnostic
                            .consumeSpeculativeCancelled(),
                            items = _radioSuggestions.value.size,
                            bufferItems = 0,
                            firstPaintMs = firstPaintMs
                                ?: (android.os.SystemClock
                                    .elapsedRealtime() -
                                    startedElapsedMs),
                            finalPaintMs =
                                android.os.SystemClock
                                    .elapsedRealtime() -
                                    startedElapsedMs
                        )
                )
            } finally {
                _radioSuggestionsLoading.value = false
            }
        }
    }

    fun loadPodcastSuggestions(visible: Boolean = false) {
        if (podcastSuggestionsJob?.isActive == true) return
        val nowMs = System.currentTimeMillis()
        if (nowMs < podcastSuggestionsRetryAfterMs &&
            _podcastSuggestions.value.isNotEmpty()
        ) {
            return
        }
        if (visible) noteFeedInteractiveIntent()
        val startedElapsedMs =
            android.os.SystemClock.elapsedRealtime()
        podcastSuggestionsJob = viewModelScope.launch {
            try {
                var firstPaintMs: Long? = null
                val cached = withContext(Dispatchers.IO) {
                    cachedPodcastSuggestions()
                }
                if (cached != null) {
                    _podcastSuggestions.value = cached.first
                    _podcastSuggestionsLoading.value = false
                    firstPaintMs =
                        android.os.SystemClock
                            .elapsedRealtime() -
                            startedElapsedMs
                    if (System.currentTimeMillis() -
                        cached.second < 24L * 60L * 60L * 1000L
                    ) {
                        return@launch
                    }
                } else {
                    _podcastSuggestionsLoading.value = true
                }
                if (!visible &&
                    DataSaverGate.active(
                        getApplication<Application>()
                    )
                ) {
                    return@launch
                }
                val savedTerms = podcastShows.value
                    .map { it.title }
                    .filter { it.isNotBlank() }
                    .take(2)
                val terms = (
                    savedTerms +
                        listOf("noticias", "comedia", "deporte")
                    ).distinct().take(4)
                val load: suspend () -> List<PodcastShow> = {
                    val merged =
                        LinkedHashMap<String, PodcastShow>()
                    val termBudget = Semaphore(2)
                    coroutineScope {
                        terms.map { term ->
                            async {
                                val found =
                                    termBudget.withPermit {
                                        withTimeoutOrNull(
                                            15_000L
                                        ) {
                                            PodcastClient
                                                .searchPodcasts(
                                                    term, limit = 15
                                                )
                                        }.orEmpty()
                                    }
                                synchronized(merged) {
                                    found.forEach {
                                        merged.putIfAbsent(
                                            it.feedUrl, it
                                        )
                                    }
                                    if (merged.isNotEmpty()) {
                                        _podcastSuggestions.value =
                                            merged.values.take(40)
                                        _podcastSuggestionsLoading
                                            .value = false
                                        if (firstPaintMs ==
                                            null
                                        ) {
                                            firstPaintMs =
                                                android.os
                                                    .SystemClock
                                                    .elapsedRealtime() -
                                                    startedElapsedMs
                                        }
                                    }
                                }
                            }
                        }.awaitAll()
                    }
                    synchronized(merged) {
                        merged.values.take(40)
                    }
                }
                val results = if (visible) {
                    load()
                } else {
                    withFeedBackgroundBudget { load() }
                }
                if (results.isNotEmpty()) {
                    _podcastSuggestions.value = results
                    withContext(Dispatchers.IO) {
                        cachePodcastSuggestions(results)
                    }
                    podcastSuggestionsRetryAfterMs = 0L
                } else {
                    podcastSuggestionsRetryAfterMs =
                        System.currentTimeMillis() + 5 * 60_000L
                }
                com.aural.player.youtube.FeedDiagnostic.record(
                    com.aural.player.youtube.FeedDiagnostic
                        .Event(
                            surface = "podcasts",
                            section = "defaults",
                            cache = when {
                                cached == null -> "sin caché"
                                System.currentTimeMillis() -
                                    cached.second <
                                    24L * 60L * 60L * 1000L ->
                                    "disco vigente"
                                else -> "disco stale+red"
                            },
                            source = if (visible) {
                                "directorio-acceso"
                            } else {
                                "directorio-fondo"
                            },
                            requests = terms.size,
                            fallback = 0,
                            permitWaitMs = 0L,
                            speculativeCancelled =
                        com.aural.player.youtube.FeedDiagnostic
                            .consumeSpeculativeCancelled(),
                            items =
                                _podcastSuggestions.value.size,
                            bufferItems = 0,
                            firstPaintMs = firstPaintMs
                                ?: (android.os.SystemClock
                                    .elapsedRealtime() -
                                    startedElapsedMs),
                            finalPaintMs =
                                android.os.SystemClock
                                    .elapsedRealtime() -
                                    startedElapsedMs
                        )
                )
            } finally {
                _podcastSuggestionsLoading.value = false
            }
        }
    }

    /** Sugerencias musicales Online (Canciones/Artistas/
     *  Álbumes/Playlists y tarjetas del Inicio): viven en el
     *  ViewModel para sobrevivir a la navegación. Se cargan
     *  una vez por sesión y solo se refrescan si cambian las
     *  semillas de escucha (Top/recientes/favoritos). */
    private val _musicSuggestions =
        MutableStateFlow<com.aural.player.youtube.OnlineSearchResults?>(null)
    val musicSuggestions: StateFlow<com.aural.player.youtube.OnlineSearchResults?> =
        _musicSuggestions.asStateFlow()
    private val _musicSuggestionsSongsUi = MutableStateFlow<List<Song>>(emptyList())
    val musicSuggestionsSongsUi: StateFlow<List<Song>> =
        _musicSuggestionsSongsUi.asStateFlow()
    private val _musicSuggestionsLoading = MutableStateFlow(false)
    val musicSuggestionsLoading: StateFlow<Boolean> =
        _musicSuggestionsLoading.asStateFlow()
    private var musicSuggestionsJob: Job? = null
    private var musicSuggestionsSeedKey: String? = null
    private var musicSuggestionsGeneration = 0
    private var musicSuggestionsCompleted:
        Set<com.aural.player.youtube.OnlineSearchSection> =
        emptySet()
    private var musicSuggestionsRequested:
        Set<com.aural.player.youtube.OnlineSearchSection> =
        emptySet()
    private var musicSuggestionsRetryAfterMs = 0L
    private var musicSuggestionsFailedKey: String? = null
    private var musicSuggestionsVisibleSection:
        com.aural.player.youtube.OnlineSearchSection? = null

    private fun musicSuggestionsHasContent(
        results: com.aural.player.youtube.OnlineSearchResults?
    ): Boolean = results != null &&
        (results.songs.isNotEmpty() ||
            results.albums.isNotEmpty() ||
            results.playlists.isNotEmpty() ||
            results.artists.isNotEmpty())

    private fun mergeMusicSuggestions(
        previous: com.aural.player.youtube.OnlineSearchResults?,
        loaded: com.aural.player.youtube.OnlineSearchResults,
        requested:
            Set<com.aural.player.youtube.OnlineSearchSection>
    ): com.aural.player.youtube.OnlineSearchResults {
        val base = previous
            ?: com.aural.player.youtube.OnlineSearchResults()
        fun <T> pick(
            section: com.aural.player.youtube.OnlineSearchSection,
            new: List<T>,
            old: List<T>
        ): List<T> = if (section in requested &&
            new.isNotEmpty()
        ) {
            new
        } else {
            old
        }
        // Caps reales también en el merge de UI: lo
        // acumulado de secciones anteriores no crece
        // sin tope al registrar/componer.
        return com.aural.player.youtube.OnlineSearchResults(
            query = "",
            songs = pick(
                com.aural.player.youtube.OnlineSearchSection
                    .SONGS,
                loaded.songs, base.songs
            ).distinctBy { it.videoId }.take(40),
            albums = pick(
                com.aural.player.youtube.OnlineSearchSection
                    .ALBUMS,
                loaded.albums, base.albums
            ).distinctBy { it.url }.take(30),
            playlists = pick(
                com.aural.player.youtube.OnlineSearchSection
                    .PLAYLISTS,
                loaded.playlists, base.playlists
            ).distinctBy { it.url }.take(30),
            artists = pick(
                com.aural.player.youtube.OnlineSearchSection
                    .ARTISTS,
                loaded.artists, base.artists
            ).distinctBy { it.url }.take(30)
        )
    }

    private var musicSuggestionsPreviewKey: String? = null

    /** Preview de Inicio («Tu mood»/«Porque escuchas»):
     *  solo portada desde caché en disco, cero red y
     *  cero construcción de sugerencias. No marca
     *  secciones completadas: al abrir la sección, el
     *  acceso interactivo carga las canciones. */
    fun loadMusicSuggestionsPreview(
        youTubeManager: com.aural.player.youtube.YouTubeManager?,
        seeds: List<String>
    ) {
        if (youTubeManager == null) return
        val seedKey = seeds.map { it.trim().lowercase() }
            .filter { it.isNotBlank() }.sorted()
            .joinToString("|")
        if (seedKey.isBlank() ||
            musicSuggestionsPreviewKey == seedKey
        ) {
            return
        }
        musicSuggestionsPreviewKey = seedKey
        viewModelScope.launch {
            val cached = youTubeManager
                .peekSuggestionsCache(seeds)
            if (musicSuggestionsHasContent(cached) &&
                !musicSuggestionsHasContent(
                    _musicSuggestions.value
                )
            ) {
                val merged = mergeMusicSuggestions(
                    _musicSuggestions.value, cached,
                    com.aural.player.youtube
                        .OnlineSearchSection.values().toSet()
                )
                _musicSuggestions.value = merged
                _musicSuggestionsSongsUi.value =
                    registerOnlineSongs(merged.songs)
            }
        }
    }

    /** Defaults musicales con semillas únicas Inicio/Online.
     *  Canciones primero; Álbumes/Playlists/Artistas solo
     *  al entrar a su pestaña ([section]). Si cambian las
     *  semillas y ya hay datos, se pinta lo anterior y se
     *  refresca detrás: solo reemplaza secciones no vacías.
     *  Reordenar/cambiar mayúsculas no cancela nada. */
    fun loadMusicSuggestions(
        youTubeManager: com.aural.player.youtube.YouTubeManager?,
        seeds: List<String>,
        section: com.aural.player.youtube.OnlineSearchSection =
            com.aural.player.youtube.OnlineSearchSection.SONGS,
        visible: Boolean = false,
        origin: String = "acceso"
    ) {
        val cleanSeeds = seeds.map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(3)
        val seedKey = cleanSeeds
            .map { it.lowercase() }
            .sorted()
            .joinToString("|")
        val sameSeeds = musicSuggestionsSeedKey == seedKey
        if (sameSeeds &&
            section in musicSuggestionsCompleted &&
            musicSuggestionsHasContent(
                _musicSuggestions.value
            )
        ) {
            return
        }
        if (musicSuggestionsJob?.isActive == true &&
            sameSeeds &&
            section in musicSuggestionsRequested
        ) {
            return
        }
        if (musicSuggestionsFailedKey == seedKey &&
            System.currentTimeMillis() <
            musicSuggestionsRetryAfterMs &&
            musicSuggestionsHasContent(
                _musicSuggestions.value
            )
        ) {
            return
        }
        if (cleanSeeds.isEmpty() || youTubeManager == null) {
            if (!musicSuggestionsHasContent(
                    _musicSuggestions.value
                )
            ) {
                _musicSuggestions.value =
                    com.aural.player.youtube
                        .OnlineSearchResults()
                _musicSuggestionsSongsUi.value = emptyList()
            }
            _musicSuggestionsLoading.value = false
            return
        }
        // Sección visible nueva (o semillas nuevas): la
        // generación interactiva avanza y las operaciones
        // de la sección anterior dejan de ocupar el
        // carril delante de la actual. Misma sección y
        // semillas no cancela nada útil.
        val feedGeneration = if (visible) {
            val changed =
                musicSuggestionsVisibleSection != section ||
                    !sameSeeds
            musicSuggestionsVisibleSection = section
            noteFeedInteractiveIntent(
                newGeneration = changed
            )
        } else {
            0L
        }
        // Nueva semilla o nueva sección: la construcción
        // anterior ya no manda, pero lo pintado se queda.
        musicSuggestionsJob?.cancel()
        val generation = ++musicSuggestionsGeneration
        val previousSeedKey = musicSuggestionsSeedKey
        musicSuggestionsSeedKey = seedKey
        if (!sameSeeds) {
            musicSuggestionsCompleted = emptySet()
        }
        musicSuggestionsRequested =
            musicSuggestionsRequested + section
        if (!musicSuggestionsHasContent(
                _musicSuggestions.value
            )
        ) {
            _musicSuggestionsLoading.value = true
        }
        val requested = setOf(section)
        val priority = if (visible) {
            com.aural.player.youtube.NewPipeRequestPriority
                .INTERACTIVE
        } else {
            com.aural.player.youtube.NewPipeRequestPriority
                .BACKGROUND
        }
        musicSuggestionsJob = viewModelScope.launch {
            try {
                val load: suspend () ->
                    com.aural.player.youtube
                        .OnlineSearchResults = {
                    withTimeoutOrNull(30_000L) {
                        youTubeManager.searchSuggestions(
                            seeds = cleanSeeds,
                            sections = requested,
                            priority = priority,
                            generation = feedGeneration,
                            origin = origin,
                            onPartial = { partial, completed ->
                                if (generation ==
                                    musicSuggestionsGeneration
                                ) {
                                    val merged =
                                        mergeMusicSuggestions(
                                            _musicSuggestions.value,
                                            partial,
                                            requested
                                        )
                                    if (musicSuggestionsHasContent(
                                            merged
                                        )
                                    ) {
                                        _musicSuggestions.value =
                                            merged
                                        _musicSuggestionsSongsUi
                                            .value =
                                            registerOnlineSongs(
                                                merged.songs
                                            )
                                        _musicSuggestionsLoading
                                            .value = false
                                    }
                                    musicSuggestionsCompleted =
                                        musicSuggestionsCompleted +
                                            completed
                                }
                            }
                        )
                    } ?: com.aural.player.youtube
                        .OnlineSearchResults()
                }
                val loaded = if (visible) {
                    load()
                } else {
                    withFeedBackgroundBudget { load() }
                }
                if (generation != musicSuggestionsGeneration) {
                    return@launch
                }
                val merged = mergeMusicSuggestions(
                    _musicSuggestions.value, loaded, requested
                )
                if (musicSuggestionsHasContent(merged)) {
                    _musicSuggestions.value = merged
                    _musicSuggestionsSongsUi.value =
                        registerOnlineSongs(merged.songs)
                    musicSuggestionsCompleted =
                        musicSuggestionsCompleted + requested
                    musicSuggestionsFailedKey = null
                } else {
                    // Vacío no consume la sesión ni pisa lo
                    // anterior: cooldown y reintento al
                    // reentrar.
                    musicSuggestionsFailedKey = seedKey
                    musicSuggestionsRetryAfterMs =
                        System.currentTimeMillis() + 60_000L
                    if (previousSeedKey != null &&
                        previousSeedKey != seedKey &&
                        musicSuggestionsHasContent(
                            _musicSuggestions.value
                        )
                    ) {
                        musicSuggestionsSeedKey =
                            previousSeedKey
                    }
                }
            } finally {
                if (generation == musicSuggestionsGeneration) {
                    _musicSuggestionsLoading.value = false
                    musicSuggestionsRequested =
                        musicSuggestionsRequested - section
                }
            }
        }
    }

    /** Detalle propio de «Tu mood» / «Porque escuchas»:
     *  desde Inicio no se precarga la lista; carga
     *  interactiva SOLO al abrir el detalle, con caché
     *  stale primero si existe. Estado propio para no
     *  pisar los defaults de Online.
     *
     *  «Tu mood» nace de lo reproducido recientemente
     *  (últimas canciones, no el top histórico): varias
     *  semillas recientes distintas, búsqueda con el
     *  mood elegido, intercalado y tope por artista para
     *  que no dominen uno o dos. Sin recientes bastantes,
     *  rellenan seguidos/favoritos/local; las semillas de
     *  Inicio solo entran como último respaldo. */
    private val _moodDetailSongsUi =
        MutableStateFlow<List<Song>>(emptyList())
    val moodDetailSongsUi: StateFlow<List<Song>> =
        _moodDetailSongsUi.asStateFlow()
    private val _moodDetailLoading = MutableStateFlow(false)
    val moodDetailLoading: StateFlow<Boolean> =
        _moodDetailLoading.asStateFlow()
    private var moodDetailJob: Job? = null
    private var moodDetailKey: String? = null
    private var moodDetailCompletedKey: String? = null

    /** Artista principal para semilla/tope: primera
     *  firma antes de colaboración («A, B», «A & B»,
     *  «A feat. B»). Sin inventar: si no consta, vacío. */
    private fun moodPrimaryArtist(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank() ||
            clean.equals("Artista misterioso", true)
        ) {
            return ""
        }
        return clean
            .split(
                Regex(
                    "(?i)\\s*(,|&|\\bfeat\\.?\\b|\\bft\\.?\\b|" +
                        "\\bcon\\b|\\bx\\b)\\s*"
                )
            )
            .firstOrNull()?.trim().orEmpty()
    }

    private fun moodSongKey(title: String, artist: String): String =
        title.trim().lowercase() + "|" +
            moodPrimaryArtist(artist).lowercase()

    /**
     * Variedad real tras el merge: deduplica por id y
     * por título+artista (online descargada y local son
     * la misma), intercala por artista y aplica tope
     * por artista. Las recién reproducidas quedan fuera
     * si hay alternativas; solo rellenan si la lista
     * quedaría corta.
     */
    private fun diversifyMoodSongs(
        songs: List<Song>,
        recentKeys: Set<String>
    ): List<Song> {
        val unique = songs
            .distinctBy { it.id }
            .distinctBy { moodSongKey(it.title, it.artist) }
        fun capped(
            source: List<Song>,
            perArtist: Int
        ): List<Song> {
            val counts = mutableMapOf<String, Int>()
            val groups = linkedMapOf<String, MutableList<Song>>()
            source.forEach { song ->
                val artist = moodPrimaryArtist(song.artist)
                    .lowercase().ifBlank { "sin-artista" }
                val count = counts[artist] ?: 0
                if (count < perArtist) {
                    counts[artist] = count + 1
                    groups.getOrPut(artist) { mutableListOf() }
                        .add(song)
                }
            }
            val out = mutableListOf<Song>()
            var round = 0
            while (out.size < 40) {
                var added = false
                groups.values.forEach { group ->
                    group.getOrNull(round)?.let {
                        out += it
                        added = true
                    }
                }
                if (!added) break
                round++
            }
            return out.take(40)
        }
        val fresh = unique.filter {
            moodSongKey(it.title, it.artist) !in recentKeys
        }
        var result = capped(fresh, perArtist = 3)
        if (result.size < 18) {
            val seen = result.map { it.id }.toSet()
            result = result + capped(
                unique.filter { it.id !in seen },
                perArtist = 5
            ).filter { it.id !in seen }
        }
        if (result.size < 12) {
            val seen = result.map { it.id }.toSet()
            result = result + unique.filter { it.id !in seen }
        }
        return result.distinctBy { it.id }.take(40)
    }

    /** Respaldo local honesto sin red/caché: favoritos y
     *  biblioteca, variados por artista. No se marca
     *  completado: reabrir reintenta online. */
    private fun moodLocalFallback(
        recentKeys: Set<String>
    ): List<Song> {
        val pool = (favoriteSongs() + visibleSongs())
            .distinctBy { it.id }
        return diversifyMoodSongs(pool, recentKeys)
    }

    fun loadMoodDetail(
        youTubeManager: com.aural.player.youtube.YouTubeManager?,
        detailKey: String,
        seeds: List<String>,
        mood: AuralMoodOption = AuralMoodOption.AUTOMATIC,
        forceRefresh: Boolean = false
    ) {
        val isMood = detailKey == "mood"
        val cleanSeeds = seeds.map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(3)
        // La clave incluye el mood: cambiarlo en la
        // página recarga; el mismo mood no repite.
        val key = detailKey + "|" +
            (if (isMood) {
                mood.key + ":" +
                    mood.queryTerms.hashCode().toString()
            } else {
                "because"
            }) + "|" +
            cleanSeeds.map { it.lowercase() }.sorted()
                .joinToString("|")
        // «Porque» no repite si ya cargó. «Tu mood» sí
        // revisa al reabrir: lo reproducido hace poco
        // pudo cambiar; la caché fresca evita gasto.
        if (!forceRefresh && !isMood &&
            moodDetailCompletedKey == key &&
            _moodDetailSongsUi.value.isNotEmpty()
        ) {
            return
        }
        if (moodDetailJob?.isActive == true &&
            moodDetailKey == key
        ) {
            return
        }
        moodDetailJob?.cancel()
        moodDetailKey = key
        if (youTubeManager == null ||
            (!isMood && cleanSeeds.isEmpty())
        ) {
            _moodDetailSongsUi.value = emptyList()
            _moodDetailLoading.value = false
            return
        }
        // Al cambiar de mood no se enseña la lista del
        // anterior como si fuera la nueva: skeleton hasta
        // que pinte caché/parcial del mood elegido.
        if (isMood) _moodDetailSongsUi.value = emptyList()
        _moodDetailLoading.value =
            _moodDetailSongsUi.value.isEmpty()
        val feedGeneration = noteFeedInteractiveIntent(
            newGeneration = true
        )
        moodDetailJob = viewModelScope.launch {
            try {
                var recentKeys = emptySet<String>()
                var queries = cleanSeeds
                var cacheSuffix = ""
                if (isMood) {
                    val recent = playHistory
                        .getRecentSongs(limit = 30)
                    recentKeys = recent.map {
                        moodSongKey(it.title, it.artist)
                    }.toSet()
                    val seedArtists = mutableListOf<String>()
                    fun addArtist(raw: String?) {
                        val artist = moodPrimaryArtist(
                            raw.orEmpty()
                        )
                        if (artist.isNotBlank() &&
                            seedArtists.none {
                                it.equals(artist, true)
                            }
                        ) {
                            seedArtists += artist
                        }
                    }
                    // Recientes primero, en orden de
                    // recencia y con artistas distintos.
                    recent.forEach { addArtist(it.artist) }
                    if (seedArtists.size < 3) {
                        followedArtistMeta.value.values
                            .forEach { addArtist(it.name) }
                    }
                    if (seedArtists.size < 3) {
                        favoriteSongs().forEach {
                            addArtist(it.artist)
                        }
                    }
                    if (seedArtists.size < 3) {
                        visibleSongs().forEach {
                            addArtist(it.artist)
                        }
                    }
                    if (seedArtists.size < 3) {
                        cleanSeeds.forEach { addArtist(it) }
                    }
                    val chosen = seedArtists.take(3)
                    queries = chosen.map { artist ->
                        if (mood.queryTerms.isBlank()) {
                            artist
                        } else {
                            "$artist ${mood.queryTerms}"
                        }
                    }
                    // Caché por mood + firma de recientes:
                    // si cambia lo escuchado hace poco, la
                    // lista no queda clavada a la vieja.
                    val signature = recent.take(12)
                        .joinToString("|") {
                            moodSongKey(it.title, it.artist)
                        }
                    if (queries.isEmpty() &&
                        mood.queryTerms.isNotBlank()
                    ) {
                        // Personalizado sin semillas
                        // recientes: busca por su
                        // descripción, sin inventar gusto.
                        queries = listOf(mood.queryTerms)
                    }
                    cacheSuffix = "|mood:${mood.key}:" +
                        mood.queryTerms.hashCode().toString() +
                        ":" + signature.hashCode().toString()
                    if (queries.isEmpty()) {
                        _moodDetailSongsUi.value =
                            moodLocalFallback(recentKeys)
                        moodDetailCompletedKey = null
                        return@launch
                    }
                }
                suspend fun publish(
                    results: List<com.aural.player.youtube.YTResult>
                ) {
                    if (moodDetailKey != key ||
                        results.isEmpty()
                    ) {
                        return
                    }
                    val registered = registerOnlineSongs(
                        results.distinctBy { it.videoId }
                            .take(60)
                    )
                    _moodDetailSongsUi.value =
                        if (isMood) {
                            diversifyMoodSongs(
                                registered, recentKeys
                            )
                        } else {
                            registered.distinctBy { it.id }
                                .take(40)
                        }
                    if (_moodDetailSongsUi.value.isNotEmpty()) {
                        _moodDetailLoading.value = false
                    }
                }
                // Caché stale primero: pintar ya, refrescar
                // detrás sin skeleton si hay lista.
                val cached = youTubeManager
                    .peekSuggestionsCache(queries, cacheSuffix)
                publish(cached.songs)
                val loaded = withTimeoutOrNull(30_000L) {
                    youTubeManager.searchSuggestions(
                        seeds = queries,
                        sections = setOf(
                            com.aural.player.youtube
                                .OnlineSearchSection.SONGS
                        ),
                        priority = com.aural.player.youtube
                            .NewPipeRequestPriority.INTERACTIVE,
                        generation = feedGeneration,
                        origin = if (isMood) {
                            "acceso-mood"
                        } else {
                            "acceso"
                        },
                        cacheKeySuffix = cacheSuffix,
                        forceRefresh = forceRefresh,
                        onPartial = { partial, _ ->
                            publish(partial.songs)
                        }
                    )
                }
                if (moodDetailKey != key) return@launch
                if (loaded != null &&
                    loaded.songs.isNotEmpty()
                ) {
                    publish(loaded.songs)
                    moodDetailCompletedKey = key
                } else if (_moodDetailSongsUi.value.isEmpty()) {
                    if (isMood) {
                        // Sin red y sin caché: respaldo
                        // local variado, sin marcar
                        // completado para reintentar
                        // online al reabrir.
                        _moodDetailSongsUi.value =
                            moodLocalFallback(recentKeys)
                    }
                    moodDetailCompletedKey = null
                } else {
                    moodDetailCompletedKey = key
                }
            } finally {
                if (moodDetailKey == key) {
                    _moodDetailLoading.value = false
                }
            }
        }
    }

    /** Descubrimiento de Inicio: artistas similares a
     *  los seguidos o, si no hay, a los escuchados
     *  frecuentes/recientes, con estado propio para no
     *  pisar las sugerencias. Inicio pinta el carrusel
     *  con metadatos/fotos de artistas también con
     *  ahorro activo; no precarga canciones ni perfiles.
     *  Caché
     *  de 7 días en YouTubeManager; un vacío por fallo
     *  deja diagnóstico y reintento, no consume. */
    private val _similarArtists = MutableStateFlow<
        List<com.aural.player.youtube.SimilarArtist>
    >(emptyList())
    val similarArtists: StateFlow<
        List<com.aural.player.youtube.SimilarArtist>
    > = _similarArtists.asStateFlow()
    private var similarArtistsJob: Job? = null
    private var similarArtistsSeedKey: String? = null
    private var similarArtistsHomeSeedKey: String? = null
    private var similarArtistsHomeAttemptMs = 0L
    private var similarArtistsLoadGeneration = 0L
    private val _similarArtistsLoading = MutableStateFlow(false)
    val similarArtistsLoading: StateFlow<Boolean> =
        _similarArtistsLoading.asStateFlow()
    private val _similarArtistsDiagnostic =
        MutableStateFlow<String?>(null)
    val similarArtistsDiagnostic: StateFlow<String?> =
        _similarArtistsDiagnostic.asStateFlow()

    /** [previewOnly]: carrusel de Inicio. Carga solo
     *  metadatos/fotos de artistas, también con ahorro
     *  activo, con caché de 7 días y sin precargar
     *  canciones ni perfiles; tocar una tarjeta abre
     *  el perfil y ahí sí cargan sus canciones. Sin
     *  preview es la lista propia por encabezado.
     *  [force] es Reintentar. */
    fun loadSimilarArtists(
        youTubeManager: com.aural.player.youtube.YouTubeManager?,
        seeds: List<com.aural.player.youtube.SimilarSeed>,
        excludeNames: Set<String>,
        previewOnly: Boolean = false,
        force: Boolean = false
    ) {
        val cleanSeeds = seeds
            .map {
                it.copy(
                    name = it.name.trim(),
                    url = it.url.trim()
                )
            }
            .filter { it.name.isNotBlank() }
            .distinctBy { it.name.lowercase() }
            .take(3)
        val seedKey = cleanSeeds
            .joinToString("|") {
                it.name.lowercase() + ":" + it.reason.name
            } +
            "#" + excludeNames.sorted().joinToString("|")
        if (!force && !previewOnly &&
            similarArtistsSeedKey == seedKey &&
            _similarArtists.value.isNotEmpty()
        ) return
        if (!force && previewOnly &&
            similarArtistsHomeSeedKey == seedKey &&
            ((_similarArtists.value.isNotEmpty() &&
                System.currentTimeMillis() -
                    similarArtistsHomeAttemptMs <
                    6L * 60L * 60L * 1000L) ||
                (_similarArtists.value.isEmpty() &&
                    System.currentTimeMillis() -
                        similarArtistsHomeAttemptMs <
                        10L * 60L * 1000L))
        ) return
        if (!force &&
            similarArtistsJob?.isActive == true &&
            similarArtistsSeedKey == seedKey
        ) return
        similarArtistsJob?.cancel()
        val loadGeneration = ++similarArtistsLoadGeneration
        if (previewOnly) {
            similarArtistsHomeSeedKey = seedKey
            similarArtistsHomeAttemptMs =
                System.currentTimeMillis()
        } else {
            similarArtistsSeedKey = seedKey
        }
        if (cleanSeeds.isEmpty() || youTubeManager == null) {
            _similarArtists.value = emptyList()
            _similarArtistsDiagnostic.value =
                "Sin artistas semilla: sigue a un " +
                    "artista o escucha música para que " +
                    "Aural pueda descubrir similares."
            _similarArtistsLoading.value = false
            return
        }
        // Descubre en Inicio y en su lista carga los
        // metadatos/fotos de artistas también con ahorro
        // activo, como antes: el ahorro frena precargar
        // canciones/perfiles, no el carrusel visible.
        // Tope 3 semillas y caché de 7 días; las
        // canciones de cada artista cargan al tocarlo.
        val allowNetwork = hasInternet()
        _similarArtistsDiagnostic.value = null
        if (_similarArtists.value.isEmpty()) {
            _similarArtistsLoading.value = true
        }
        similarArtistsJob = viewModelScope.launch {
            try {
                val load: suspend () ->
                    com.aural.player.youtube
                        .SimilarArtistsResult = {
                    withTimeoutOrNull(35_000L) {
                        youTubeManager.fetchSimilarArtists(
                            cleanSeeds, excludeNames,
                            allowNetwork,
                            origin = if (previewOnly) {
                                "inicio-carrusel"
                            } else {
                                "acceso"
                            }
                        )
                    } ?: com.aural.player.youtube
                        .SimilarArtistsResult(
                            artists = emptyList(),
                            diagnostic = "La fuente tardó " +
                                "demasiado en responder.",
                            failed = true
                        )
                }
                val result = if (previewOnly) {
                    load()
                } else {
                    // Apertura de la sección: interactivo,
                    // sin esperar presupuesto de fondo.
                    noteFeedInteractiveIntent()
                    load()
                }
                if (loadGeneration !=
                    similarArtistsLoadGeneration
                ) {
                    return@launch
                }
                if (result.artists.isNotEmpty() ||
                    _similarArtists.value.isEmpty()
                ) {
                    _similarArtists.value = result.artists
                }
                _similarArtistsDiagnostic.value =
                    if (result.artists.isEmpty() &&
                        !allowNetwork
                    ) {
                        "Sin conexión para pedir " +
                            "artistas similares."
                    } else {
                        result.diagnostic
                    }
                if (result.artists.isEmpty() &&
                    !previewOnly
                ) {
                    // Vacío no consume: reintento al
                    // reentrar o con Reintentar.
                    similarArtistsSeedKey = null
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines
                        .CancellationException
                ) throw e
                if (_similarArtists.value.isEmpty()) {
                    _similarArtistsDiagnostic.value =
                        "Falló la carga de artistas " +
                            "similares (${e.javaClass.simpleName})."
                }
                similarArtistsSeedKey = null
            } finally {
                if (loadGeneration ==
                    similarArtistsLoadGeneration
                ) {
                    _similarArtistsLoading.value = false
                }
            }
        }
    }

    /** Caché de detalles de podcast/emisora: una vez cargados
     *  quedan en memoria; salir y volver no los recarga. El
     *  progreso y las descargas se leen de sus flujos, así
     *  que la ficha sigue al día sin recargar la lista. */
    private val podcastEpisodesCache =
        mutableMapOf<String, List<PodcastEpisode>>()
    private val radioVersionsCache =
        mutableMapOf<String, List<RadioStation>>()

    fun cachedPodcastEpisodes(show: PodcastShow): List<PodcastEpisode>? =
        podcastEpisodesCache[show.feedUrl]

    fun cachedRadioStationVersions(station: RadioStation): List<RadioStation>? =
        radioVersionsCache[station.id]

    /** Episodios nuevos en los podcasts guardados (para el
     *  badge del Inicio): episodios publicados después del
     *  más reciente con progreso de ese programa y aún no
     *  escuchados; sin progreso, cuenta el último episodio. */
    private val _podcastNewEpisodeCount = MutableStateFlow(0)
    val podcastNewEpisodeCount: StateFlow<Int> =
        _podcastNewEpisodeCount.asStateFlow()
    private var podcastNewCountJob: Job? = null
    private var podcastNewCountSignature: String? = null

    /** El refresco automático de podcasts corre una vez por
     *  apertura de la app: entrar y salir de pantallas no
     *  vuelve a despertar la red. */
    private var podcastRefreshDoneThisSession = false

    fun refreshPodcastNewEpisodes() {
        if (podcastRefreshDoneThisSession) return
        if (DataSaverGate.active(
                getApplication<Application>()
            )
        ) {
            return
        }
        podcastRefreshDoneThisSession = true
        val shows = podcastShows.value
        val progress = podcastProgress.value
        val signature = shows.map { it.feedUrl }.sorted().joinToString("|") +
            "#" + progress.values.maxOfOrNull { it.updatedAtMs }
        if (podcastNewCountSignature == signature) return
        if (podcastNewCountJob?.isActive == true) return
        podcastNewCountSignature = signature
        podcastNewCountJob = viewModelScope.launch {
            withFeedBackgroundBudget {
            var total = 0
            for (show in shows) {
                val episodes = podcastEpisodes(show)
                if (episodes.isEmpty()) continue
                val threshold = progress.values
                    .filter { it.feedUrl == show.feedUrl }
                    .maxOfOrNull { it.publishedMs } ?: 0L
                total += if (threshold <= 0L) {
                    1
                } else {
                    episodes.count { episode ->
                        episode.publishedMs > threshold &&
                            progress[PodcastEpisode.progressKey(
                                show.feedUrl, episode.guid
                            )]?.listened != true
                    }
                }
            }
            _podcastNewEpisodeCount.value = total
            }
        }
    }

    /** Episodios de un podcast para su ficha (cacheados). */
    suspend fun podcastEpisodes(show: PodcastShow): List<PodcastEpisode> {
        podcastEpisodesCache[show.feedUrl]?.let { return it }
        val episodes = PodcastClient.fetchEpisodes(
            show.feedUrl, limit = 100, settings = settings
        )
            .distinctBy { PodcastEpisode.progressKey(show.feedUrl, it.guid) }
        if (episodes.isNotEmpty()) {
            podcastEpisodesCache[show.feedUrl] = episodes
        }
        return episodes
    }

    /** «Sonando ahora» (ICY) de una emisora, si lo ofrece. */
    suspend fun radioNowPlaying(station: RadioStation): String? =
        RadioBrowserClient.fetchNowPlaying(station.streamUrl)

    /** Versiones de la misma emisora en Radio Browser (mismo
     *  nombre normalizado), de mayor a menor bitrate. */
    suspend fun radioStationVersions(station: RadioStation): List<RadioStation> {
        radioVersionsCache[station.id]?.let { return it }
        val versions = radioStationVersionsFresh(station)
        if (versions.isNotEmpty()) {
            radioVersionsCache[station.id] = versions
        }
        return versions
    }

    private suspend fun radioStationVersionsFresh(station: RadioStation): List<RadioStation> {
        fun normalized(name: String): String = name.lowercase()
            .replace(Regex("[^a-z0-9áéíóúñ ]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        val targetName = normalized(station.name)
        val versions = RadioBrowserClient.searchByName(station.name, limit = 100)
            .filter { candidate ->
                normalized(candidate.name) == targetName &&
                    (station.country.isBlank() || candidate.country.isBlank() ||
                        candidate.country.equals(station.country, ignoreCase = true))
            }
        return (versions + station)
            .distinctBy { it.streamUrl }
            .sortedByDescending { it.bitrateKbps }
    }

    /** Escoge una versión de emisora: queda guardada en la
     *  colección sustituyendo a la anterior. */
    fun selectRadioStationVersion(old: RadioStation, version: RadioStation) {
        viewModelScope.launch { settings.replaceRadioStation(old.id, version) }
    }

    /** Episodios empezados para «Sigue escuchando»: TODOS los
     *  que tengan progreso guardado, pertenezcan o no a
     *  podcasts agregados como «míos». Los datos salen del
     *  propio registro de progreso; los registros viejos sin
     *  metadatos se resuelven contra los podcasts guardados. */
    private var continueCache: List<PodcastContinueItem>? = null
    private var continueCacheSignature: String? = null

    private fun continueSignature(): String =
        podcastProgress.value.entries
            .sortedBy { it.key }
            .joinToString("|") {
                "${it.key}:${it.value.updatedAtMs}:${it.value.positionMs}:${it.value.listened}"
            } + "#" + podcastShows.value.map { it.feedUrl }.sorted().joinToString("|")

    /** «Sigue escuchando» ya calculado, si el progreso no
     *  cambió desde la última vez (sin recargar al volver). */
    fun cachedContinueListening(): List<PodcastContinueItem>? =
        if (continueCacheSignature == continueSignature()) continueCache else null

    suspend fun continueListeningEpisodes(): List<PodcastContinueItem> {
        cachedContinueListening()?.let { return it }
        val signature = continueSignature()
        val items = continueListeningFresh()
        continueCache = items
        continueCacheSignature = signature
        return items
    }

    private suspend fun continueListeningFresh(): List<PodcastContinueItem> =
        coroutineScope {
            val progress = podcastProgress.value
            val started = progress.filterValues {
                !it.listened && it.positionMs > 0L
            }
            val fromRegistry = started.mapNotNull { (key, saved) ->
                if (saved.audioUrl.isBlank() || saved.episodeTitle.isBlank()) {
                    return@mapNotNull null
                }
                val feedUrl = saved.feedUrl.ifBlank {
                    key.substringBeforeLast("|")
                }
                val guid = saved.guid.ifBlank {
                    key.substringAfterLast("|")
                }
                val show = PodcastShow(
                    id = feedUrl,
                    title = saved.showTitle.ifBlank { "Podcast" },
                    feedUrl = feedUrl,
                    imageUrl = saved.showImageUrl,
                    author = saved.showAuthor
                )
                val episode = PodcastEpisode(
                    guid = guid,
                    title = saved.episodeTitle,
                    publishedMs = saved.publishedMs,
                    durationMs = saved.durationMs,
                    audioUrl = saved.audioUrl,
                    imageUrl = saved.episodeImageUrl,
                    audioBytes = saved.audioBytes,
                    audioMimeType = saved.audioMimeType
                )
                PodcastContinueItem(show, episode, saved)
            }
            val coveredKeys = fromRegistry.map {
                PodcastEpisode.progressKey(it.show.feedUrl, it.episode.guid)
            }.toSet()
            val legacy = podcastShows.value.map { show ->
                async {
                    PodcastClient.fetchEpisodes(
                        show.feedUrl, limit = 100, settings = settings
                    )
                        .distinctBy { PodcastEpisode.progressKey(show.feedUrl, it.guid) }
                        .mapNotNull { episode ->
                            val key = PodcastEpisode.progressKey(
                                show.feedUrl, episode.guid
                            )
                            val saved = started[key]
                            if (saved == null || key in coveredKeys) {
                                null
                            } else {
                                PodcastContinueItem(show, episode, saved)
                            }
                        }
                }
            }.awaitAll().flatten()
            (fromRegistry + legacy)
                .distinctBy {
                    PodcastEpisode.progressKey(it.show.feedUrl, it.episode.guid)
                }
                .sortedWith(
                    compareByDescending<PodcastContinueItem> {
                        it.progress.updatedAtMs
                    }.thenByDescending { it.episode.publishedMs }
                )
        }

    fun downloadPodcastEpisode(show: PodcastShow, episode: PodcastEpisode) {
        podcastDownloadManager.download(show, episode)
    }

    fun deletePodcastDownload(show: PodcastShow, episode: PodcastEpisode) {
        val key = PodcastEpisode.progressKey(show.feedUrl, episode.guid)
        deletePodcastDownloadByKey(key)
    }

    /** Descarga el episodio que suena (desde el Now Playing). */
    fun downloadPodcastForSong(song: Song) {
        val (show, episode) = podcastShowEpisodeForSong(song) ?: return
        podcastDownloadManager.download(show, episode)
    }

    /** Elimina la descarga del episodio que suena. */
    fun deletePodcastDownloadForSong(song: Song) {
        val feedUrl = song.podcastFeedUrl ?: return
        val guid = song.podcastGuid ?: return
        deletePodcastDownloadByKey(PodcastEpisode.progressKey(feedUrl, guid))
    }

    private fun deletePodcastDownloadByKey(key: String) {
        viewModelScope.launch {
            podcastDownloads.value[key]?.let { download ->
                podcastDownloadManager.deleteDownload(download)
            }
            settings.removePodcastDownload(key)
            playback.showMessage("Descarga eliminada")
        }
    }

    private fun podcastShowEpisodeForSong(
        song: Song
    ): Pair<PodcastShow, PodcastEpisode>? {
        val feedUrl = song.podcastFeedUrl ?: return null
        val guid = song.podcastGuid ?: return null
        val audioUrl = song.podcastAudioUrl ?: song.uri
        val show = podcastShows.value.firstOrNull { it.feedUrl == feedUrl }
            ?: PodcastShow(
                id = feedUrl,
                title = song.artist,
                feedUrl = feedUrl,
                imageUrl = song.albumArtUri,
                author = song.album
            )
        val episode = PodcastEpisode(
            guid = guid,
            title = song.title,
            durationMs = song.durationMs,
            audioUrl = audioUrl,
            imageUrl = song.albumArtUri
        )
        return show to episode
    }

    /** Episodio en reproducción (songId -> feedUrl|guid) para
     *  guardar su progreso al pausar y cada pocos segundos. */
    private val podcastEpisodeKeys = mutableMapOf<Long, Pair<String, String>>()
    private val podcastProgressSavedAt = mutableMapOf<Long, Long>()

    /** Despertador configurado (null = sin alarma). */
    val alarm: StateFlow<AlarmConfig?> = settings.alarm.stateIn(
        viewModelScope, SharingStarted.Eagerly, null
    )

    /** Nombre del usuario (null = no dado). */
    val userName: StateFlow<String?> = settings.userName.stateIn(
        viewModelScope, SharingStarted.Eagerly, null
    )

    /** Cumpleaños "MM-dd" (null = no dado). */
    val birthday: StateFlow<String?> = settings.birthday.stateIn(
        viewModelScope, SharingStarted.Eagerly, null
    )

    /** Foto de perfil: URI del recorte local (null = sin foto). */
    val profilePhoto: StateFlow<String?> = settings.profilePhoto.stateIn(
        viewModelScope, SharingStarted.Eagerly, null
    )

    /** Mood guardado: misma fuente en Inicio, página
     *  «Tu mood» y Perfil. Automático por defecto. */
    val auralMood: StateFlow<AuralMoodOption> =
        settings.auralMood.stateIn(
            viewModelScope, SharingStarted.Eagerly,
            AuralMoodOption.AUTOMATIC
        )

    /** Personalizados guardados, para el modal. */
    val customMoods: StateFlow<List<CustomAuralMood>> =
        settings.customMoods.stateIn(
            viewModelScope, SharingStarted.Eagerly,
            emptyList()
        )

    /** Guarda el mood; no busca nada por sí solo. La
     *  página mood abierta recarga por su efecto y
     *  Perfil/Inicio solo repintan el icono. */
    fun setAuralMood(mood: AuralMoodOption) {
        if (auralMood.value == mood) return
        viewModelScope.launch { settings.setAuralMood(mood) }
    }

    /**
     * Crea un personalizado. [select] true solo desde la
     * página Tu mood (queda elegido y su efecto carga);
     * desde Perfil se crea sin seleccionar ni gastar.
     */
    fun createCustomMood(
        name: String,
        description: String,
        icon: AuralMood,
        select: Boolean,
        onResult: (SettingsStore.CustomMoodResult) -> Unit
    ) {
        viewModelScope.launch {
            val (result, _) = settings.createCustomMood(
                name, description, icon, select
            )
            onResult(result)
        }
    }

    /** Edita un personalizado; si era el elegido, la
     *  página abierta recarga una vez por su efecto. */
    fun updateCustomMood(
        id: String,
        name: String,
        description: String,
        icon: AuralMood,
        onResult: (SettingsStore.CustomMoodResult) -> Unit
    ) {
        viewModelScope.launch {
            onResult(
                settings.updateCustomMood(
                    id, name, description, icon
                )
            )
        }
    }

    /** Borra un personalizado; si era el elegido cae
     *  en Automático en la misma escritura. */
    fun deleteCustomMood(id: String) {
        viewModelScope.launch {
            settings.deleteCustomMood(id)
        }
    }

    /**
     * Cliente Radio Aural + Jam: vive en el ViewModel para que la
     * radio siga en directo (y deshaga pausa/salto) aunque salgas
     * de la pantalla al MiniPlayer o al Now Playing.
     */
    val radioJam: com.aural.player.shared.RadioJamController by lazy {
        com.aural.player.shared.RadioJamController(
            com.aural.player.radio.AndroidJamBridge(this)
        ).also { controller ->
            // Mando de la sala para los controles de fuera
            // (MiniPlayer, Now Playing, notificación,
            // auriculares): en sesión resuelven aquí según
            // el rol, nunca contra el reproductor crudo.
            playback.jamRoomControl = object : JamRoomControl {
                override val controlsRoom: Boolean
                    get() = controller.state.value.canControl

                override fun togglePlayPause(): Boolean =
                    controller.externalTogglePlayPause()

                override fun playPause(
                    playing: Boolean
                ): Boolean =
                    controller.externalPlayPause(playing)

                override fun skipNext(): Boolean =
                    controller.externalSkipNext()

                override fun skipPrevious(
                    direct: Boolean
                ): Boolean =
                    controller.externalSkipPrevious(direct)

                override fun seek(
                    positionMs: Long
                ): Boolean =
                    controller.externalSeek(positionMs)

                override fun seekRelative(
                    deltaMs: Long
                ): Boolean =
                    controller.externalSeekRelative(deltaMs)

                override fun playTrack(
                    videoId: String?
                ): Boolean =
                    controller.externalPlayTrack(videoId)
            }
        }
    }

    /** Código Jam que llegó por enlace aural://jam?code=XXXX. */
    private val _pendingJamCode = MutableStateFlow<String?>(null)
    val pendingJamCode: StateFlow<String?> = _pendingJamCode.asStateFlow()

    fun requestJamJoin(code: String) {
        _pendingJamCode.value = code.trim().uppercase()
    }

    fun clearPendingJamCode() {
        _pendingJamCode.value = null
    }

    /**
     * Slug de artista afiliado que llegó por enlace
     * https://auralplayer.onrender.com/artista/<slug>:
     * mismo patrón que el código Party, sin tocarlo.
     */
    private val _pendingAffiliateSlug =
        MutableStateFlow<String?>(null)
    val pendingAffiliateSlug: StateFlow<String?> =
        _pendingAffiliateSlug.asStateFlow()

    fun requestAffiliateArtist(slug: String) {
        _pendingAffiliateSlug.value =
            slug.trim().lowercase().ifBlank { null }
    }

    fun clearPendingAffiliateSlug() {
        _pendingAffiliateSlug.value = null
    }

    /**
     * Invitación Jam local que llegó por QR/enlace
     * aural://jamlocal (escaneado con la cámara del sistema):
     * la pantalla entra a la sala del anfitrión con el nombre
     * del perfil, igual que el código de internet.
     */
    private val _pendingLocalJam = MutableStateFlow<String?>(null)
    val pendingLocalJam: StateFlow<String?> =
        _pendingLocalJam.asStateFlow()

    fun requestLocalJamJoin(invite: String) {
        _pendingLocalJam.value = invite.trim()
    }

    fun clearPendingLocalJam() {
        _pendingLocalJam.value = null
    }

    // ------------------------------------------------------
    // Jam desde la biblioteca (parte 4 + puntos-2 bloque 5)
    //
    // La colección se resuelve a pistas de sala ANTES de
    // crear nada: las que ya tienen videoId (online o
    // descargadas de Aural) entran directo; las locales sin
    // videoId se buscan por título+artista con la búsqueda
    // existente y solo se acepta coincidencia de título y
    // artista normalizados con duración ±3 s (el criterio
    // de localMatchFor, a la inversa, sin inventar: sin
    // match, fuera y al resumen). En su teléfono esa pista
    // sonará local por el bloque 8. Recién con las pistas
    // listas se crea la sala (pendientes en el controlador
    // hasta que el sync confirme anfitrión) y se abre la
    // vista Jam. Si ya está en una sala/estación se pide
    // confirmación antes: salir de la actual nunca es en
    // silencio, y hasta crear la nueva la actual sigue viva
    // (si la resolución no encuentra nada, no se sale).
    // ------------------------------------------------------

    /** Estado visible de Jam (diálogos en MainActivity). */
    data class JamStartUiState(
        /** Nombre de la sala/estación actual si hay que confirmar salir. */
        val confirmLeaveFrom: String? = null,
        /** Selector de destino: sala actual con permiso. */
        val chooseRoomName: String? = null,
        val chooseQueueCount: Int = 0,
        val chooseTitle: String? = null,
        val chooseSongCount: Int = 0,
        /** Variantes en sala activa según permiso: reproducir
         *  directamente solo quien manda; añadir a la cola
         *  según permiso de añadir. */
        val chooseCanPlayDirect: Boolean = false,
        val chooseCanAddQueue: Boolean = false,
        /** Selector online/local al crear sala nueva. */
        val chooseCreateMode: Boolean = false,
        /** Título mientras se resuelve, o null. */
        val preparingTitle: String? = null,
        val preparingDone: Int = 0,
        val preparingTotal: Int = 0,
        /** Aviso final cuando no se creó/no entró (nunca silencio). */
        val message: String? = null
    )

    private val _jamStartUi = MutableStateFlow<JamStartUiState?>(null)
    val jamStartUi: StateFlow<JamStartUiState?> =
        _jamStartUi.asStateFlow()

    /** Una candidata a pista de sala: directa o local por buscar. */
    private sealed interface JamStartItem {
        data class Direct(
            val track: com.aural.player.shared.JamTrack,
            /** Canción del dispositivo si la hay: en Jam
             *  local entra tal cual, sin equivalente online. */
            val song: Song? = null
        ) : JamStartItem

        data class Local(val song: Song) : JamStartItem
    }

    /** Destino de la petición Jam (bloque 5). */
    private enum class JamDestination {
        NEW_ROOM, NEW_LOCAL, CURRENT_QUEUE, CURRENT_PLAY
    }

    private class JamStartRequest(
        val title: String,
        /** Canciones antes del recorte a 100. */
        val totalSongs: Int,
        val items: List<JamStartItem>,
        val youTubeManager:
            com.aural.player.youtube.YouTubeManager?,
        val onOpenJam: () -> Unit,
        var destination: JamDestination? = null,
        /** Código de sala capturado al elegir destino actual. */
        var roomCode: String? = null
    )

    private var pendingJamStartRequest: JamStartRequest? = null
    private var jamStartJob: Job? = null

    /** Tope de la cola del servidor: 1 sonando + 99 en cola. */
    private val jamStartMaxTracks = 100

    private fun jamCoverUrl(videoId: String, cover: String?): String =
        // Portada solo https: http arbitrario no viaja a
        // la sala ni se carga desde ella.
        com.aural.player.shared.validJamCoverUrl(
            cover, allowLanHttp = false
        ) ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    private fun jamTrackOf(song: Song, videoId: String) =
        com.aural.player.shared.JamTrack(
            id = videoId,
            title = song.title,
            artist = song.artist,
            album = song.album,
            // Una portada local (content://, archivo) no viaja
            // a los demás teléfonos: sin URL http se manda la
            // miniatura pública del video, como al compartir.
            coverUrl = jamCoverUrl(
                videoId,
                song.albumArtLargeUri ?: song.albumArtUri
            ),
            durationMs = song.durationMs,
            source = "youtube"
        )

    private fun jamTrackOf(result: YTResult) =
        com.aural.player.shared.JamTrack(
            id = result.videoId,
            title = result.title,
            artist = result.artist,
            album = result.album ?: "",
            coverUrl = jamCoverUrl(
                result.videoId,
                result.thumbnailLargeUrl ?: result.thumbnailUrl
            ),
            durationMs = result.durationSec * 1000L,
            source = "youtube"
        )

    /**
     * Canciones locales propias servidas en Jam local:
     * trackId -> Song, para que en este teléfono suene el
     * archivo directo y no su propia URL de LAN. Se limpia
     * al salir de la sesión (con el servidor de audio).
     */
    private val localJamSongs =
        java.util.Collections.synchronizedMap(
            mutableMapOf<String, Song>()
        )

    fun localJamSong(trackId: String): Song? =
        localJamSongs[trackId]

    fun clearLocalJamSongs() {
        localJamSongs.clear()
    }

    /**
     * Pista Jam local de una canción del dispositivo: se
     * registra para servirla por la LAN con token y entra
     * tal cual (título, artista, álbum y duración de la
     * biblioteca), sin buscar equivalente en internet.
     * Null si no hay red local o no es archivo local.
     */
    private fun jamTrackOfLocal(
        song: Song
    ): com.aural.player.shared.JamTrack? {
        val url = com.aural.player.radio.LocalJamAudio
            .register(
                getApplication<Application>(),
                song
            ) ?: return null
        // El id visible ya NO lleva el token de audio:
        // es aleatorio sin relacion con la URL, asi que
        // rotar tokens no cambia la identidad en cola y
        // nadie saca acceso del id difundido.
        val existingId = synchronized(localJamSongs) {
            localJamSongs.entries.firstOrNull {
                it.value.id == song.id &&
                    it.value.uri == song.uri
            }?.key
        }
        val trackId = existingId ?: run {
            val bytes = ByteArray(16)
            java.security.SecureRandom().nextBytes(bytes)
            "local-" + bytes.joinToString("") {
                "%02x".format(it)
            }
        }
        localJamSongs[trackId] = song
        return com.aural.player.shared.JamTrack(
            id = trackId,
            title = song.title,
            artist = song.artist,
            album = song.album,
            // La portada local (content://) no viaja; si ya
            // es http se manda, si no la sala enseña su
            // marcador sin inventar miniatura de internet.
            coverUrl = listOf(
                song.albumArtLargeUri, song.albumArtUri
            ).firstNotNullOfOrNull {
                com.aural.player.shared.validJamCoverUrl(
                    it, allowLanHttp = false
                )
            },
            durationMs = song.durationMs,
            source = "local",
            streamUrl = url
        )
    }

    private fun Song.isDeviceFile(): Boolean =
        !isRadioStation && !isPodcastEpisode &&
            uri.isNotBlank() &&
            !uri.startsWith("http", ignoreCase = true) &&
            !uri.startsWith("aural-online://")

    /**
     * Petición Jam única (bloque 5): colección, canción
     * suelta o multiselección entran por aquí. El destino
     * se decide ANTES de resolver según el estado: sin
     * sesión, sala nueva directa; en sala no-estación con
     * permiso de añadir, selector entre añadir a la actual
     * o empezar Jam nuevo; sin permiso o en estación, solo
     * sala nueva con confirmación de salir. En estación la
     * lista DJ es otra lista y nunca se mezcla aquí.
     */
    fun requestJam(
        title: String,
        songs: List<Song>,
        youTubeManager: com.aural.player.youtube.YouTubeManager?,
        onOpenJam: () -> Unit
    ) {
        // Una descargada de Aural normalmente no trae
        // onlineVideoId en su Song: el vínculo vive en
        // downloadedOnlineMedia (videoId -> mediaId) y se
        // consulta al revés antes de buscar, exacto y sin
        // gastar búsqueda.
        val downloadedByMediaId =
            downloadedOnlineMedia.value.entries
                .associate { (videoId, mediaId) ->
                    mediaId to videoId
                }
        val items = songs.take(jamStartMaxTracks).map { song ->
            val videoId = song.onlineVideoId
                ?.takeIf { it.isNotBlank() }
                ?: downloadedByMediaId[song.id]
            if (!videoId.isNullOrBlank()) {
                JamStartItem.Direct(
                    jamTrackOf(song, videoId), song
                )
            } else {
                JamStartItem.Local(song)
            }
        }
        beginJamRequest(
            JamStartRequest(
                title = title,
                totalSongs = songs.size,
                items = items,
                youTubeManager = youTubeManager,
                onOpenJam = onOpenJam
            )
        )
    }

    /**
     * Petición Jam con una colección online (álbum o
     * playlist): los resultados ya traen videoId, entran
     * directos sin buscar nada (también las descargadas:
     * en este teléfono sonarán locales).
     */
    fun requestJamFromOnlineResults(
        title: String,
        results: List<YTResult>,
        youTubeManager: com.aural.player.youtube.YouTubeManager?,
        onOpenJam: () -> Unit
    ) {
        beginJamRequest(
            JamStartRequest(
                title = title,
                totalSongs = results.size,
                items = results.take(jamStartMaxTracks).map {
                    JamStartItem.Direct(jamTrackOf(it))
                },
                youTubeManager = youTubeManager,
                onOpenJam = onOpenJam
            )
        )
    }

    private fun beginJamRequest(request: JamStartRequest) {
        if (jamStartJob?.isActive == true ||
            pendingJamStartRequest != null
        ) {
            return
        }
        // Sin servidor configurado solo se bloquea el
        // camino online al elegirlo: el local no lo
        // necesita y el selector va antes de resolver.
        if (request.items.isEmpty()) {
            _jamStartUi.value = JamStartUiState(
                message = "«${request.title}» no tiene " +
                    "canciones para el Aural Party."
            )
            return
        }
        val jamState = radioJam.state.value
        val room = jamState.room
        if (room != null && !room.isStation &&
            (jamState.canControl || jamState.canAddToQueue)
        ) {
            // Selector en sala activa antes de resolver:
            // reproducir directamente (solo quien manda),
            // añadir a la cola (permiso de añadir) o Jam
            // nuevo. Sin ningún permiso no hay variantes:
            // cae a confirmar salir y empezar nuevo.
            pendingJamStartRequest = request
            _jamStartUi.value = JamStartUiState(
                chooseRoomName = room.name
                    .ifBlank { "tu sala Aural Party" },
                chooseQueueCount =
                    jamState.playback.queue.size,
                chooseTitle = request.title,
                chooseSongCount = request.totalSongs,
                chooseCanPlayDirect = jamState.canControl,
                chooseCanAddQueue = jamState.canAddToQueue
            )
            return
        }
        val inSession = jamState.inRoom ||
            jamState.connection ==
                com.aural.player.shared.JamConnection.CONNECTING ||
            jamState.connection ==
                com.aural.player.shared.JamConnection.RECONNECTING
        if (inSession) {
            // Salir de la actual se confirma ANTES de buscar
            // nada; la sala actual sigue viva hasta que la
            // nueva se cree de verdad.
            request.destination = JamDestination.NEW_ROOM
            pendingJamStartRequest = request
            val currentName = room?.name
                ?.takeIf { it.isNotBlank() }
                ?: if (room?.isStation == true) {
                    "la radio"
                } else {
                    "tu sala actual"
                }
            _jamStartUi.value = JamStartUiState(
                confirmLeaveFrom = currentName
            )
            return
        }
        // Sin sala activa: elegir online o local antes
        // de resolver nada (antes nacía online solo y
        // buscaba equivalentes sin preguntar).
        pendingJamStartRequest = request
        _jamStartUi.value = JamStartUiState(
            chooseCreateMode = true,
            chooseTitle = request.title,
            chooseSongCount = request.totalSongs
        )
    }

    /** Selector: añadir a la sala actual (sin cortar lo que suena). */
    fun chooseJamDestinationCurrent() {
        val request = pendingJamStartRequest ?: return
        pendingJamStartRequest = null
        _jamStartUi.value = null
        request.destination = JamDestination.CURRENT_QUEUE
        // Código capturado al elegir: al despachar se
        // revalida que sigue siendo la misma sala.
        request.roomCode = radioJam.state.value.room?.code
        resolveJamRequest(request)
    }

    /** Selector: reproducir directamente en la sala actual. */
    fun chooseJamDestinationPlayDirect() {
        val request = pendingJamStartRequest ?: return
        pendingJamStartRequest = null
        _jamStartUi.value = null
        request.destination = JamDestination.CURRENT_PLAY
        request.roomCode = radioJam.state.value.room?.code
        resolveJamRequest(request)
    }

    /** Selector: empezar Aural Party nuevo (salir ya se
     *  eligió aquí); falta online o local. */
    fun chooseJamDestinationNew() {
        val request = pendingJamStartRequest ?: return
        request.roomCode = null
        _jamStartUi.value = JamStartUiState(
            chooseCreateMode = true,
            chooseTitle = request.title,
            chooseSongCount = request.totalSongs
        )
    }

    /** Confirmó salir de la sala/estación actual: a
     *  elegir online o local. */
    fun confirmJamStartLeave() {
        val request = pendingJamStartRequest ?: return
        _jamStartUi.value = JamStartUiState(
            chooseCreateMode = true,
            chooseTitle = request.title,
            chooseSongCount = request.totalSongs
        )
    }

    /** Crear la sala nueva online, como siempre. */
    fun chooseCreateJamOnline() {
        val request = pendingJamStartRequest ?: return
        if (!com.aural.player.shared.radioJamConfigured()) {
            pendingJamStartRequest = null
            _jamStartUi.value = JamStartUiState(
                message = "El servidor de Radio Aural aún no " +
                    "está configurado en esta versión."
            )
            return
        }
        pendingJamStartRequest = null
        _jamStartUi.value = null
        request.destination = JamDestination.NEW_ROOM
        resolveJamRequest(request)
    }

    /** Crear la sala nueva local: las canciones del
     *  dispositivo entran tal cual por la LAN. */
    fun chooseCreateJamLocal() {
        val request = pendingJamStartRequest ?: return
        pendingJamStartRequest = null
        _jamStartUi.value = null
        request.destination = JamDestination.NEW_LOCAL
        resolveJamRequest(request)
    }

    /** Cancela la petición Jam (selector, confirmación o preparación). */
    fun cancelJamStart() {
        pendingJamStartRequest = null
        jamStartJob?.cancel()
        jamStartJob = null
        _jamStartUi.value = null
    }

    fun clearJamStartMessage() {
        if (_jamStartUi.value?.message != null) {
            _jamStartUi.value = null
        }
    }

    /**
     * Equivalente online de una canción local, o null:
     * primero el vínculo exacto de descargada
     * (downloadedOnlineMedia al revés); si no, se busca
     * «artista título» con la búsqueda existente y solo
     * vale título y artista normalizados iguales con
     * duración ±3 s, ambas conocidas. Sin match no se
     * inventa nada: fuera y al resumen.
     */
    private suspend fun onlineEquivalentFor(
        song: Song,
        youTubeManager: com.aural.player.youtube.YouTubeManager?
    ): com.aural.player.shared.JamTrack? {
        val downloadedVideoId = downloadedOnlineMedia.value
            .entries.firstOrNull { it.value == song.id }?.key
        if (!downloadedVideoId.isNullOrBlank()) {
            return jamTrackOf(song, downloadedVideoId)
        }
        if (youTubeManager == null || song.durationMs <= 0L) {
            return null
        }
        val query = listOf(song.artist, song.title)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (query.isBlank()) return null
        val results = withTimeoutOrNull(20_000L) {
            runCatching {
                youTubeManager.searchSuggestions(
                    seeds = listOf(query),
                    sections = setOf(
                        com.aural.player.youtube
                            .OnlineSearchSection.SONGS
                    ),
                    priority = com.aural.player.youtube
                        .NewPipeRequestPriority.INTERACTIVE
                ).songs
            }.getOrDefault(emptyList())
        } ?: emptyList()
        val title = normalizeForMatch(song.title)
        val artist = normalizeForMatch(song.artist)
        val match = results
            .filter { result ->
                result.durationSec > 0L &&
                    kotlin.math.abs(
                        result.durationSec * 1000L - song.durationMs
                    ) <= 3_000L &&
                    normalizeForMatch(result.title) == title &&
                    (artist.isBlank() ||
                        normalizeForMatch(result.artist) == artist)
            }
            .minByOrNull { result ->
                kotlin.math.abs(
                    result.durationSec * 1000L - song.durationMs
                )
            }
            ?: return null
        // La pista lleva los datos locales (título, artista,
        // álbum, duración) con el videoId encontrado: la
        // sala enseña la canción de siempre y en este
        // teléfono suena el archivo local.
        return jamTrackOf(song, match.videoId).copy(
            coverUrl = jamCoverUrl(
                match.videoId,
                match.thumbnailLargeUrl ?: match.thumbnailUrl
            )
        )
    }

    /**
     * Resuelve las candidatas a pistas de sala, compartido
     * entre destinos y entre colección, canción y
     * multiselección: directas + onlineEquivalentFor con
     * progreso y cancelación. Devuelve pistas y no
     * encontradas.
     */
    private suspend fun resolveJamTracks(
        request: JamStartRequest
    ): Pair<List<com.aural.player.shared.JamTrack>, Int> {
        val tracks = mutableListOf<
            com.aural.player.shared.JamTrack
        >()
        var notFound = 0
        // Sala actual Jam local: las canciones del
        // dispositivo entran tal cual, servidas por la LAN
        // desde este teléfono, sin buscar en internet. En
        // Jam online (o sala nueva) se conserva la regla de
        // equivalente online de siempre.
        val toLocalRoom = request.destination ==
            JamDestination.NEW_LOCAL ||
            ((request.destination ==
                JamDestination.CURRENT_QUEUE ||
                request.destination ==
                JamDestination.CURRENT_PLAY) &&
                radioJam.state.value.isLocal &&
                radioJam.state.value.room?.isStation != true)
        val needsSearch = !toLocalRoom && request.items.any {
            it is JamStartItem.Local
        }
        request.items.forEachIndexed { index, item ->
            if (needsSearch) {
                _jamStartUi.value = JamStartUiState(
                    preparingTitle = request.title,
                    preparingDone = index,
                    preparingTotal = request.items.size
                )
            }
            when (item) {
                is JamStartItem.Direct -> {
                    val song = item.song
                    if (toLocalRoom && song != null &&
                        song.isDeviceFile()
                    ) {
                        val track = jamTrackOfLocal(song)
                        if (track != null) {
                            tracks += track
                        } else {
                            notFound++
                        }
                    } else {
                        tracks += item.track
                    }
                }
                is JamStartItem.Local -> {
                    val track = if (toLocalRoom) {
                        jamTrackOfLocal(item.song)
                    } else {
                        onlineEquivalentFor(
                            item.song, request.youTubeManager
                        )
                    }
                    if (track != null) {
                        tracks += track
                    } else {
                        notFound++
                    }
                }
            }
            if (needsSearch) {
                _jamStartUi.value = JamStartUiState(
                    preparingTitle = request.title,
                    preparingDone = index + 1,
                    preparingTotal = request.items.size
                )
            }
        }
        return tracks to notFound
    }

    private fun resolveJamRequest(request: JamStartRequest) {
        jamStartJob = viewModelScope.launch {
            val (tracks, notFound) = try {
                resolveJamTracks(request)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _jamStartUi.value = JamStartUiState(
                    message = "No se pudo preparar el Aural Party de " +
                        "«${request.title}»: " +
                        (e.message ?: "error inesperado")
                )
                return@launch
            }
            _jamStartUi.value = null
            val toCurrent = request.destination ==
                JamDestination.CURRENT_QUEUE ||
                request.destination ==
                JamDestination.CURRENT_PLAY
            if (tracks.isEmpty()) {
                // Sin crear sala, sin salir de la actual y
                // sin añadir nada: aviso claro.
                _jamStartUi.value = JamStartUiState(
                    message = if (toCurrent &&
                        radioJam.state.value.isLocal
                    ) {
                        "Ninguna canción de " +
                            "«${request.title}» se pudo " +
                            "servir desde tu teléfono en " +
                            "la red local, así que no entró " +
                            "nada a la sala. Revisa la WiFi " +
                            "o el punto de acceso."
                    } else if (toCurrent) {
                        "Ninguna canción de " +
                            "«${request.title}» se encontró " +
                            "en línea, así que no entró nada " +
                            "a la sala."
                    } else if (request.destination ==
                        JamDestination.NEW_LOCAL
                    ) {
                        "Ninguna canción de " +
                            "«${request.title}» se pudo " +
                            "servir desde tu teléfono en " +
                            "la red local, así que no se " +
                            "creó la sala. Revisa la WiFi " +
                            "o el punto de acceso."
                    } else {
                        "Ninguna canción de " +
                            "«${request.title}» se encontró " +
                            "en línea, así que no se creó " +
                            "la sala."
                    }
                )
                return@launch
            }
            if (request.destination ==
                JamDestination.CURRENT_PLAY
            ) {
                dispatchJamPlayDirect(
                    request, tracks, notFound
                )
                return@launch
            }
            if (toCurrent) {
                dispatchJamToCurrentQueue(
                    request, tracks, notFound
                )
                return@launch
            }
            val truncated =
                request.totalSongs - request.items.size
            val summary = when {
                notFound > 0 && truncated > 0 ->
                    "${tracks.size} de ${request.totalSongs} " +
                        "entraron; $notFound no se " +
                        "encontraron en línea y la sala " +
                        "admite $jamStartMaxTracks canciones."
                notFound > 0 ->
                    "${tracks.size} de ${request.totalSongs} " +
                        "entraron; $notFound " +
                        if (request.destination ==
                            JamDestination.NEW_LOCAL
                        ) {
                            "no se pudieron servir desde " +
                                "tu teléfono en la red local."
                        } else {
                            "no se encontraron en línea."
                        }
                truncated > 0 ->
                    "Entraron las primeras ${tracks.size} " +
                        "de ${request.totalSongs}: la sala " +
                        "admite $jamStartMaxTracks canciones."
                else -> null
            }
            if (request.destination ==
                JamDestination.NEW_LOCAL
            ) {
                // Sala local nueva: este teléfono de
                // anfitrión en proceso y las pistas como
                // pendientes del controlador, que se
                // disparan al confirmarse la sala (ya lo
                // está en el mismo gesto). Si no hay red
                // local, el aviso queda en la vista y no
                // se crea nada online en silencio.
                com.aural.player.radio.LocalJamHost.create(
                    getApplication<Application>(),
                    radioJam,
                    request.title,
                    "collaborative",
                    userName.value ?: ""
                )
                val localState = radioJam.state.value
                if (localState.isLocal &&
                    localState.room != null &&
                    localState.isHost
                ) {
                    radioJam.queuePendingJamStart(
                        tracks, summary
                    )
                }
                request.onOpenJam()
                return@launch
            }
            // Modo por defecto de crear sala hoy
            // (colaborativa; no hay último modo guardado) y
            // nombre del perfil, como en la vista Party.
            radioJam.createRoomWithQueue(
                roomName = request.title,
                mode = "collaborative",
                name = userName.value ?: "",
                tracks = tracks,
                summary = summary
            )
            request.onOpenJam()
        }
    }

    /**
     * Reproducir directamente en la sala actual: revalidar
     * al despachar (misma sala, no estación, sigue mandando
     * quien eligió), primera pista ahora con change_track
     * por la puerta y el resto a la cola hasta el hueco
     * real. Si el permiso cayó, aborta con aviso: nunca
     * crear sala ni salir en silencio como «fallback».
     */
    private fun dispatchJamPlayDirect(
        request: JamStartRequest,
        tracks: List<com.aural.player.shared.JamTrack>,
        notFound: Int
    ) {
        val jamState = radioJam.state.value
        val room = jamState.room
        if (room == null || room.isStation ||
            room.code != request.roomCode ||
            !jamState.canControl ||
            (tracks.any { it.isLocalFile } && !jamState.isLocal)
        ) {
            _jamStartUi.value = JamStartUiState(
                message = "La sala cambió mientras se " +
                    "preparaba «${request.title}», así que " +
                    "no sonó nada ni se creó una sala nueva."
            )
            return
        }
        val roomName = room.name.ifBlank { "tu sala Aural Party" }
        if (!radioJam.playTrackNow(tracks.first())) {
            _jamStartUi.value = JamStartUiState(
                message = "Ya no mandas en «$roomName», " +
                    "así que no sonó nada de " +
                    "«${request.title}»."
            )
            return
        }
        val space = (jamStartMaxTracks - 1 -
            jamState.playback.queue.size).coerceAtLeast(0)
        val rest = tracks.drop(1).take(space)
        var queued = 0
        for (track in rest) {
            if (!radioJam.addToQueue(track)) break
            queued++
        }
        val truncated = tracks.size - 1 - queued
        val parts = mutableListOf<String>()
        parts += "Sonando en «$roomName»."
        if (queued > 0) {
            parts += if (queued == 1) {
                "1 canción más entró a la cola."
            } else {
                "$queued canciones más entraron a la cola."
            }
        }
        if (notFound > 0) {
            parts += if (jamState.isLocal) {
                "$notFound no se pudieron servir desde " +
                    "tu teléfono en la red local."
            } else {
                "$notFound no se encontraron en línea."
            }
        }
        if (truncated > 0) {
            parts += "$truncated quedaron fuera: la " +
                "cola admite $jamStartMaxTracks canciones " +
                "contando la que suena."
        }
        if (tracks.size == 1 && notFound == 0 &&
            request.totalSongs == 1
        ) {
            playback.showMessage("Sonando en el Aural Party")
        } else {
            _jamStartUi.value = JamStartUiState(
                message = parts.joinToString(" ")
            )
        }
        request.onOpenJam()
    }

    /**
     * Destino sala actual: revalidar al despachar (la
     * resolución puede tardar), recortar al hueco real de
     * la cola y despachar addToQueue por pista en orden
     * por la puerta, sin change_track: no se interrumpe
     * lo que suena. Si la sala cambió o se perdió el
     * permiso, aborta con aviso: nunca crear sala ni
     * salir en silencio como «fallback».
     */
    private fun dispatchJamToCurrentQueue(
        request: JamStartRequest,
        tracks: List<com.aural.player.shared.JamTrack>,
        notFound: Int
    ) {
        val jamState = radioJam.state.value
        val room = jamState.room
        if (room == null || room.isStation ||
            room.code != request.roomCode ||
            !jamState.canAddToQueue ||
            (tracks.any { it.isLocalFile } && !jamState.isLocal)
        ) {
            _jamStartUi.value = JamStartUiState(
                message = "La sala cambió mientras se " +
                    "preparaba «${request.title}», así que " +
                    "no se añadió nada ni se creó una sala " +
                    "nueva."
            )
            return
        }
        val roomName = room.name.ifBlank { "tu sala Aural Party" }
        val space = (jamStartMaxTracks - 1 -
            jamState.playback.queue.size).coerceAtLeast(0)
        if (space == 0) {
            _jamStartUi.value = JamStartUiState(
                message = "La cola de «$roomName» está " +
                    "llena ($jamStartMaxTracks canciones), " +
                    "así que no entró nada de " +
                    "«${request.title}»."
            )
            return
        }
        val toDispatch = tracks.take(space)
        val queueTruncated = tracks.size - toDispatch.size
        var dispatched = 0
        for (track in toDispatch) {
            // Guarda del controlador: si el permiso cayó
            // entre pista y pista, se para y se avisa.
            if (!radioJam.addToQueue(track)) break
            dispatched++
        }
        if (dispatched == 0) {
            _jamStartUi.value = JamStartUiState(
                message = "Ya no puedes añadir a «$roomName», " +
                    "así que no entró nada de " +
                    "«${request.title}»."
            )
            return
        }
        val parts = mutableListOf<String>()
        parts += if (dispatched == 1) {
            "1 canción entró a la cola de «$roomName»."
        } else {
            "$dispatched canciones entraron a la cola " +
                "de «$roomName»."
        }
        if (notFound > 0) {
            parts += if (jamState.isLocal) {
                "$notFound no se pudieron servir desde " +
                    "tu teléfono en la red local."
            } else {
                "$notFound no se encontraron en línea."
            }
        }
        if (queueTruncated > 0) {
            parts += "$queueTruncated quedaron fuera: la " +
                "cola admite $jamStartMaxTracks canciones " +
                "contando la que suena."
        }
        if (dispatched < toDispatch.size) {
            parts += "El resto no entró porque cambió " +
                "tu permiso en la sala."
        }
        val summary = parts.joinToString(" ")
        if (dispatched == 1 && notFound == 0 &&
            queueTruncated == 0 &&
            request.totalSongs == 1
        ) {
            playback.showMessage(
                "Añadida a la lista del Aural Party"
            )
        } else {
            _jamStartUi.value = JamStartUiState(
                message = summary
            )
        }
        request.onOpenJam()
    }

    /** Si ya se mostró la tarjeta de bienvenida del perfil. */
    val profileAsked: StateFlow<Boolean> = settings.profileAsked.stateIn(
        viewModelScope, SharingStarted.Eagerly, false
    )

    /** Fecha en que se mostró el modal de cumpleaños por última vez. */
    val birthdayShownDate: StateFlow<String?> = settings.birthdayShownDate.stateIn(
        viewModelScope, SharingStarted.Eagerly, null
    )

    /** Funciones nuevas ya vistas (sin puntito). */
    val seenFeatures: StateFlow<Set<String>> = settings.seenFeatures.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptySet()
    )

    /** Última versión con novedades mostradas. */
    /** Fuente Locales/Online: vive aquí para sobrevivir a
     *  entrar y salir de un detalle. */
    private val _searchOnline = MutableStateFlow(false)
    val searchOnline: StateFlow<Boolean> = _searchOnline.asStateFlow()

    fun setSearchOnline(online: Boolean) {
        _searchOnline.value = online
    }

    val lastNewsVersion: StateFlow<String?> = settings.lastNewsVersion.stateIn(
        viewModelScope, SharingStarted.Eagerly, null
    )

    /** Parada programada activa (null = ninguna). */
    val stopMode: StateFlow<StopMode?> = playback.stopMode

    /** Registro de escucha y Top 10. */
    private val playHistory = PlayHistoryStore(auralApp)
    private val _topSongs = MutableStateFlow<List<TopSong>>(emptyList())
    val topSongs: StateFlow<List<TopSong>> = _topSongs.asStateFlow()

    /** Los 5 artistas más escuchados (para "Tus artistas favoritos" del Inicio). */
    private val _topArtists = MutableStateFlow<List<TopArtist>>(emptyList())
    val topArtists: StateFlow<List<TopArtist>> = _topArtists.asStateFlow()

    /** Playlist del día: UNA sola instancia { fecha, ids } que rota a diario. */
    val dailyPlaylist: StateFlow<SettingsStore.DailyPlaylist?> = settings.dailyPlaylist.stateIn(
        viewModelScope, SharingStarted.Eagerly, null
    )

    val lrcMap: StateFlow<Map<Long, String>> = settings.lrcMap.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyMap()
    )

    /**
     * Versión de la letra por canción: sube en cada guardado.
     * Reescribir el mismo lyrics_<id>.lrc no cambia la ruta y
     * lrcMap ni emite; la UI usa (ruta, versión) como clave
     * para refrescar en vivo sin cerrar el Now Playing.
     */
    private val _lyricVersions =
        MutableStateFlow<Map<Long, Int>>(emptyMap())
    val lyricVersions: StateFlow<Map<Long, Int>> =
        _lyricVersions.asStateFlow()

    private fun bumpLyricVersion(songId: Long) {
        _lyricVersions.value = _lyricVersions.value +
            (songId to ((_lyricVersions.value[songId] ?: 0) + 1))
    }

    /** Búsquedas de letra en curso: una canción no se busca
     *  dos veces a la vez al reabrir el Now Playing. */
    private val lyricSearchInFlight = mutableSetOf<Long>()

    // ---- Letras guardadas por fuente (1.5.3) ----
    // Regla de Dahel: cada letra descargada se guarda en
    // disco bajo su fuente (lyrics-sources/lyrics_<id>_<fuente>.lrc)
    // además de la de Auto (lyrics_<id>.lrc + lrcMap), y
    // ninguna se pierde al cambiar la fuente. La fuente
    // elegida manda qué letra se muestra (si elige LRCLIB,
    // ve la normal guardada aunque haya destello guardado);
    // Auto prioriza la palabra por palabra que ya esté en el
    // teléfono, de la fuente que sea, sin buscar online, y
    // sin letra local busca destello primero y solo cae a
    // LRCLIB si no hay destello.
    val lyricSourcePref: StateFlow<String> = settings.lyricSource
        .stateIn(viewModelScope, SharingStarted.Eagerly, "auto")

    private val _lyricSourceStates =
        MutableStateFlow<Map<Long, LyricSourceState>>(emptyMap())
    val lyricSourceStates: StateFlow<Map<Long, LyricSourceState>> =
        _lyricSourceStates.asStateFlow()

    /** La mejor letra local conocida por canción (palabra por
     *  palabra manda; a igualdad, la fuente preferida y luego
     *  la de Auto). Se descubre escaneando el disco al abrir
     *  la canción: lo guardado de cualquier fuente se muestra
     *  sin conexión y sin re-buscar. */
    private val _bestLocalLyrics =
        MutableStateFlow<Map<Long, LyricSourceState>>(emptyMap())

    /**
     * La letra que se MUESTRA: la de la fuente elegida si
     * está guardada, aunque sea normal y haya una palabra
     * por palabra de otra fuente en el teléfono (Dahel:
     * poder cambiar entre las guardadas, también sin
     * conexión). En Auto, la mejor guardada. Si la elegida
     * no tiene esta canción, se muestra la mejor guardada
     * con su aviso honesto: cambiar la fuente nunca deja
     * sin letra teniendo una guardada ni borra las demás.
     * La línea del Now Playing, la vista integrada, el
     * micrófono, la tarjeta y Aural Shorts leen de aquí.
     */
    val displayedLrcMap: StateFlow<Map<Long, String>> = combine(
        lrcMap, lyricSourcePref, _lyricSourceStates, _bestLocalLyrics
    ) { auto, pref, states, bestLocal ->
        val shown = auto.toMutableMap()
        for ((id, best) in bestLocal) {
            if (best.status == LyricSourceState.Status.READY) {
                best.path?.let { shown[id] = it }
            }
        }
        // La fuente elegida, si ya está guardada, es la que
        // se enseña aunque su sincronía sea menor que la de
        // otra guardada: elegir LRCLIB enseña la normal sin
        // destello forzado. Solo si no está guardada queda
        // la mejor local de arriba como respaldo. En Auto
        // NO hay sobrescritura: manda la mejor guardada
        // (palabra por palabra si está), haya entrado antes
        // o después que la normal que ocupa lyrics_<id>.lrc.
        for ((id, state) in states) {
            if (pref !=
                com.aural.player.data.LyricsSearch.SOURCE_AUTO &&
                state.sourceId == pref &&
                state.status == LyricSourceState.Status.READY
            ) {
                state.path?.let { shown[id] = it }
            }
        }
        shown
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private fun setLyricSourceState(songId: Long, state: LyricSourceState) {
        _lyricSourceStates.value =
            _lyricSourceStates.value + (songId to state)
    }

    /** Rango de sincronía: palabra por palabra > línea > plana. */
    private fun lyricKindRank(kind: String?): Int = when (kind) {
        "palabra" -> 2
        "linea" -> 1
        "plana" -> 0
        else -> -1
    }

    private fun lyricKindOf(content: String): String {
        val lines = com.aural.player.data.LrcParser.parse(content)
        return when {
            com.aural.player.data.LrcParser.isWordSynced(lines) -> "palabra"
            com.aural.player.data.LrcParser.isSynced(lines) -> "linea"
            else -> "plana"
        }
    }

    private fun autoLyricFile(songId: Long): File = File(
        getApplication<Application>().filesDir,
        "lyrics_$songId.lrc"
    )

    private fun sourceLyricFile(songId: Long, sourceId: String): File =
        File(
            File(getApplication<Application>().filesDir, "lyrics-sources"),
            "lyrics_${songId}_$sourceId.lrc"
        )

    /** Una letra guardada en disco, con su fuente y sincronía. */
    private data class LocalLyric(
        val sourceId: String,
        val file: File,
        val kind: String
    )

    /**
     * Escanea las letras guardadas de una canción (Auto y
     * cada fuente) y publica la mejor local y el estado de
     * la fuente preferida. Un .lrc local elegido por el
     * usuario manda él: no se escanea por encima ni se
     * busca nada. Devuelve la mejor local, o null si no hay
     * ninguna guardada (o si manda el .lrc del usuario).
     */
    private suspend fun scanLocalLyrics(
        songId: Long,
        pref: String
    ): LocalLyric? {
        // La lectura real de disco, no el valor inicial del
        // StateFlow: en frío lrcMap arranca vacío y decidir
        // con eso hacía creer que no había letra guardada.
        val autoPath = settings.lrcMap.first()[songId]
        val autoFile = autoLyricFile(songId)
        if (autoPath != null && autoPath != autoFile.absolutePath) {
            _bestLocalLyrics.value = _bestLocalLyrics.value - songId
            return null
        }
        val locals = withContext(Dispatchers.IO) {
            val found = mutableListOf<LocalLyric>()
            fun add(sourceId: String, file: File) {
                try {
                    if (file.isFile && file.length() > 0) {
                        val content = file.readText()
                        if (content.isNotBlank()) {
                            found += LocalLyric(
                                sourceId, file, lyricKindOf(content)
                            )
                        }
                    }
                } catch (e: Exception) {
                    // Archivo ilegible: como si no estuviera
                }
            }
            add(
                com.aural.player.data.LyricsSearch.SOURCE_AUTO,
                autoFile
            )
            for (option in
                com.aural.player.data.LyricsSearch.sourceOptions) {
                add(option.id, sourceLyricFile(songId, option.id))
            }
            found
        }
        if (locals.isEmpty()) {
            _bestLocalLyrics.value = _bestLocalLyrics.value - songId
            return null
        }
        // Mejor sincronía; a igualdad, la preferida, luego
        // Auto, luego el orden de la carrera.
        val order = com.aural.player.data.LyricsSearch.sourceOptions
            .map { it.id }
        val best = locals.maxWithOrNull(
            compareBy<LocalLyric> { lyricKindRank(it.kind) }
                .thenBy { if (it.sourceId == pref) 1 else 0 }
                .thenBy {
                    if (it.sourceId ==
                        com.aural.player.data.LyricsSearch.SOURCE_AUTO
                    ) 1 else 0
                }
                .thenBy { -order.indexOf(it.sourceId) }
        ) ?: return null
        _bestLocalLyrics.value = _bestLocalLyrics.value + (songId to
            LyricSourceState(
                best.sourceId, LyricSourceState.Status.READY,
                best.file.absolutePath, best.kind
            ))
        // Si la preferida ya está guardada, su estado es
        // READY sin tocar la red (funciona sin conexión).
        // En Auto no se publica ese estado: el archivo de
        // Auto es un candidato más para la mejor local, no
        // la fuente elegida (si no, una normal que entró
        // primero tapaba el destello guardado después).
        val prefLocalFile = if (pref ==
            com.aural.player.data.LyricsSearch.SOURCE_AUTO
        ) {
            null
        } else {
            locals.firstOrNull { it.sourceId == pref }
        }
        if (prefLocalFile != null) {
            setLyricSourceState(
                songId,
                LyricSourceState(
                    pref, LyricSourceState.Status.READY,
                    prefLocalFile.file.absolutePath, prefLocalFile.kind
                )
            )
        } else if (_lyricSourceStates.value[songId]?.let {
                it.sourceId == pref &&
                    it.status == LyricSourceState.Status.READY
            } == true
        ) {
            // Estado READY viejo sin archivo detrás: fuera,
            // para que no tape la mejor local con una ruta muerta.
            _lyricSourceStates.value =
                _lyricSourceStates.value - songId
        }
        return best
    }

    /**
     * Guarda una letra obtenida en el archivo de su fuente
     * (todas las fuentes quedan en disco) y la promueve a la
     * de Auto solo si no degrada la que ya había: una palabra
     * por palabra guardada nunca se pisa con una por línea
     * o plana, venga de donde venga. Un .lrc del usuario no
     * se toca. Devuelve true si quedó guardada en algún sitio.
     */
    private suspend fun saveFetchedLyric(
        songId: Long,
        result: com.aural.player.data.LyricsResult,
        promoteToAuto: Boolean = true
    ): Boolean {
        val content = result.content.takeIf { it.isNotBlank() }
            ?: return false
        // Un destello aceptado es palabra por palabra aunque
        // la clasificación estricta del contenido no lo dé:
        // así promueve siempre sobre una normal guardada y
        // nunca queda por debajo de una por línea en Auto.
        val kind = if (result.wordSync) {
            "palabra"
        } else {
            lyricKindOf(content)
        }
        var saved = false
        val sourceId =
            com.aural.player.data.LyricsSearch
                .sourceIdForLabel(result.source)
        if (sourceId != null) {
            val file = sourceLyricFile(songId, sourceId)
            saved = withContext(Dispatchers.IO) {
                try {
                    file.parentFile?.mkdirs()
                    file.writeText(content)
                    true
                } catch (e: Exception) {
                    false
                }
            } || saved
            if (saved) {
                settings.clearLyricSearchMiss(songId, sourceId)
                if (lyricSourcePref.value == sourceId) {
                    setLyricSourceState(
                        songId,
                        LyricSourceState(
                            sourceId, LyricSourceState.Status.READY,
                            file.absolutePath, kind
                        )
                    )
                }
            }
        }
        if (promoteToAuto) {
            val autoPath = settings.lrcMap.first()[songId]
            val autoFile = autoLyricFile(songId)
            val userLocal = autoPath != null &&
                autoPath != autoFile.absolutePath
            if (!userLocal) {
                val existingKind = withContext(Dispatchers.IO) {
                    try {
                        if (autoFile.isFile && autoFile.length() > 0) {
                            lyricKindOf(autoFile.readText())
                        } else {
                            null
                        }
                    } catch (e: Exception) {
                        null
                    }
                }
                if (lyricKindRank(kind) >=
                    lyricKindRank(existingKind)
                ) {
                    val written = withContext(Dispatchers.IO) {
                        try {
                            autoFile.writeText(content)
                            true
                        } catch (e: Exception) {
                            false
                        }
                    }
                    if (written) {
                        settings.setLrcForSong(
                            songId, autoFile.absolutePath
                        )
                        saved = true
                    }
                }
            }
        }
        if (saved) {
            if (result.wordSync) {
                settings.clearLyricSearchMiss(songId, "word")
            }
            settings.clearLyricSearchMiss(songId, "auto")
            scanLocalLyrics(songId, lyricSourcePref.value)
            bumpLyricVersion(songId)
        }
        return saved
    }

    /**
     * Elige la fuente de letra (global, guardada). Manda qué
     * letra se muestra entre las guardadas; lo de las demás
     * sigue en disco intacto. Elegirla es una búsqueda
     * manual para la canción que suena, también desde
     * Ajustes ([applyToCurrent]): si esa fuente no tiene la
     * canción guardada, se busca solo en ella y se guarda.
     */
    fun setLyricSource(
        sourceId: String,
        current: Song?,
        applyToCurrent: Boolean = false
    ) {
        viewModelScope.launch {
            settings.setLyricSource(sourceId)
            val song = current ?: if (applyToCurrent) {
                playerState.value.currentSong
            } else {
                null
            } ?: return@launch
            ensureLyricsInternal(song, manual = true)
        }
    }

    /** Reintenta a mano la búsqueda de esta canción. */
    fun retryLyricSource(song: Song) {
        viewModelScope.launch {
            ensureLyricsInternal(song, manual = true)
        }
    }

    /**
     * Letra automática al abrir el Now Playing. Primero lo
     * local: la de la fuente elegida si está guardada, y en
     * Auto la palabra por palabra guardada, de la fuente
     * que sea, sin buscar online. Solo si falta la elegida
     * se busca en ella, y en Auto sin letra se busca
     * destello con LRCLIB solo de fallback. Si las fuentes
     * ya dieron vacío o timeout,
     * ese estado está guardado en disco y no se re-busca
     * solo: únicamente una búsqueda manual ([manual]:
     * micrófono, Ajustes, Reintentar) lo reintenta. Sin
     * conexión no se gasta dato ni se marca ningún intento.
     */
    fun ensureLyrics(song: Song) {
        viewModelScope.launch {
            ensureLyricsInternal(song, manual = false)
        }
    }

    private suspend fun ensureLyricsInternal(
        song: Song,
        manual: Boolean
    ) {
        if (!hasSearchableMetadata(song.title, song.artist)) return
        if (!lyricSearchInFlight.add(song.id)) return
        try {
            // Preferencia y mapa reales de disco, no los
            // valores iniciales: en frío una fuente guardada
            // o una letra guardada no deben pasar por ausentes.
            val pref = settings.lyricSource.first()
            val prefOption =
                com.aural.player.data.LyricsSearch.sourceOption(pref)
            val autoPath = settings.lrcMap.first()[song.id]
            if (autoPath != null &&
                autoPath != autoLyricFile(song.id).absolutePath
            ) {
                // .lrc elegido por el usuario: intocable.
                return
            }
            val best = scanLocalLyrics(song.id, pref)
            val bestRank = lyricKindRank(best?.kind)
            val prefLocal = prefOption != null &&
                _lyricSourceStates.value[song.id]?.let {
                    it.sourceId == pref &&
                        it.status == LyricSourceState.Status.READY
                } == true
            val durationSec = song.durationMs.takeIf { it > 0 }
                ?.let { (it / 1000).toInt() }
            if (prefOption != null) {
                // Fuente concreta elegida: manda la suya. Si
                // ya está guardada se muestra tal cual, sin
                // red, aunque otra guardada tenga destello.
                if (prefLocal) return
                // No está guardada: se busca SOLO en esa
                // fuente y, si encuentra, queda guardada
                // para cambiar a ella sin conexión. Mientras
                // tanto (y si no encuentra) se sigue mostrando
                // la mejor guardada, con el aviso honesto de
                // su estado. El vacío/timeout ya guardado no
                // se re-busca solo: solo a mano.
                val misses = settings.lyricSearchStates
                    .first()[song.id].orEmpty()
                if (!manual && pref in misses) {
                    setLyricSourceState(
                        song.id,
                        LyricSourceState(
                            pref, LyricSourceState.Status.EMPTY
                        )
                    )
                    return
                }
                if (!hasInternet()) {
                    setLyricSourceState(
                        song.id,
                        LyricSourceState(
                            pref, LyricSourceState.Status.OFFLINE
                        )
                    )
                    return
                }
                setLyricSourceState(
                    song.id,
                    LyricSourceState(
                        pref, LyricSourceState.Status.LOADING
                    )
                )
                val found = com.aural.player.data.LyricsSearch
                    .searchSource(
                        pref, song.artist, song.title,
                        song.album, durationSec
                    )
                if (found == null) {
                    if (hasInternet()) {
                        settings.markLyricSearchMiss(song.id, pref)
                    }
                    setLyricSourceState(
                        song.id,
                        LyricSourceState(
                            pref,
                            if (hasInternet()) {
                                LyricSourceState.Status.EMPTY
                            } else {
                                LyricSourceState.Status.OFFLINE
                            }
                        )
                    )
                } else {
                    saveFetchedLyric(song.id, found)
                    scanLocalLyrics(song.id, pref)
                    bumpLyricVersion(song.id)
                }
                return
            }
            // Auto: palabra por palabra ya en el teléfono se
            // muestra sin buscar online, de la fuente que sea.
            if (bestRank >= 2) return
            if (!hasInternet()) return
            val misses = settings.lyricSearchStates.first()[song.id]
                .orEmpty()
            if (!manual) {
                // Timeout/vacío ya guardado: no re-buscar solo.
                if (best == null && "auto" in misses) return
                if (best != null && "word" in misses) return
            }
            // Sin letra local: destello primero y LRCLIB solo
            // como fallback si no hay destello; si se
            // encuentra destello, LRCLIB no se descarga (solo
            // baja si el usuario manda a buscar en LRCLIB).
            // Con letra local por línea/plana solo falta la
            // palabra por palabra. Cada letra obtenida queda
            // guardada en el archivo de su fuente.
            val result = if (best == null || bestRank < 1) {
                com.aural.player.data.LyricsSearch.search(
                    song.artist, song.title, song.album, durationSec,
                    preferredSourceId = null,
                    allowNormalFallback = bestRank < 1,
                    onFound = { saveFetchedLyric(song.id, it) }
                )
            } else {
                com.aural.player.data.LyricsSearch.searchWordSync(
                    song.artist, song.title, song.album, durationSec,
                    preferredSourceId = null,
                    onFound = { saveFetchedLyric(song.id, it) }
                )
            }
            if (result == null) {
                // Vacío o timeout con conexión: se guarda el
                // estado y no se vuelve a buscar solo.
                if (best == null) {
                    settings.markLyricSearchMiss(song.id, "auto")
                }
                settings.markLyricSearchMiss(song.id, "word")
            } else {
                scanLocalLyrics(song.id, pref)
                bumpLyricVersion(song.id)
            }
        } finally {
            lyricSearchInFlight.remove(song.id)
        }
    }

    init {
        // La puerta del ahorro de datos sigue al ajuste.
        viewModelScope.launch {
            settings.dataSaverEnabled.collect {
                com.aural.player.data.DataSaverGate.enabled = it
            }
        }
        // La racha se refresca al empezar a sonar: el día
        // cuenta en el acto y la tarjeta de Inicio lo refleja
        // sin cambiar de pestaña (el odómetro anima el salto).
        viewModelScope.launch {
            var wasPlaying = false
            playerState.collect { state ->
                if (state.isPlaying && !wasPlaying) refreshStreak()
                wasPlaying = state.isPlaying
            }
        }
        // Progreso de podcast: se guarda al pausar y cada 5 s
        // de avance mientras el episodio suena.
        viewModelScope.launch {
            playerState.collect { state ->
                val song = state.currentSong ?: return@collect
                val (feedUrl, guid) = podcastEpisodeKeys[song.id] ?: return@collect
                val position = state.positionMs
                val lastSaved = podcastProgressSavedAt[song.id] ?: -1L
                val shouldSave = !state.isPlaying ||
                    lastSaved < 0L ||
                    kotlin.math.abs(position - lastSaved) >= 5_000L
                if (shouldSave && position > 0L) {
                    podcastProgressSavedAt[song.id] = position
                    val listened = state.durationMs > 0L &&
                        position >= state.durationMs - 10_000L
                    val showEpisode = podcastShowEpisodeForSong(song)
                    val show = showEpisode?.first
                    val episode = showEpisode?.second
                    settings.setPodcastProgress(
                        feedUrl = feedUrl,
                        guid = guid,
                        positionMs = position,
                        listened = listened,
                        showTitle = show?.title ?: song.artist,
                        showAuthor = show?.author ?: song.album,
                        showImageUrl = show?.imageUrl ?: song.albumArtUri,
                        episodeTitle = episode?.title ?: song.title,
                        episodeImageUrl = episode?.imageUrl ?: song.albumArtUri,
                        audioUrl = episode?.audioUrl
                            ?: song.podcastAudioUrl ?: "",
                        durationMs = episode?.durationMs
                            ?.takeIf { it > 0L } ?: song.durationMs,
                        audioBytes = episode?.audioBytes ?: 0L,
                        audioMimeType = episode?.audioMimeType ?: "",
                        publishedMs = episode?.publishedMs ?: 0L
                    )
                }
            }
        }
        // Podcast descargado = offline automático: si el
        // episodio que suena termina de descargarse, la
        // reproducción pasa al archivo local en la misma
        // posición.
        viewModelScope.launch {
            var previousKeys = emptySet<String>()
            podcastDownloads.collect { downloads ->
                val newKeys = downloads.keys - previousKeys
                previousKeys = downloads.keys
                if (newKeys.isEmpty()) return@collect
                val current = playerState.value.currentSong
                    ?: return@collect
                if (!current.isPodcastEpisode) return@collect
                val feedUrl = current.podcastFeedUrl ?: return@collect
                val guid = current.podcastGuid ?: return@collect
                val key = PodcastEpisode.progressKey(feedUrl, guid)
                if (key !in newKeys) return@collect
                val localUri = downloads[key]?.uri ?: return@collect
                if (current.uri == localUri) return@collect
                val (show, episode) = podcastShowEpisodeForSong(current)
                    ?: return@collect
                playback.replaceCurrentSongSource(
                    episode.toSong(show, localUri)
                )
                playback.showMessage("Episodio descargado: suena sin conexión")
            }
        }
        // Crear la playlist "Descargas" si no existe (como Favoritas, desde la instalación)
        viewModelScope.launch {
            kotlinx.coroutines.delay(1000) // esperar a que cargue settings
            if (playlists.value.none { it.name == "Descargas" }) {
                settings.createPlaylist("Descargas")
            }
        }
        // Migración de portadas a archivo local (ver migrateRemoteCovers).
        viewModelScope.launch { migrateRemoteCovers() }
        // Rotación de la Playlist del día: si la guardada no es de hoy,
        // se REGENERA con 30 aleatorias distintas (o las que haya si la
        // biblioteca tiene menos; vacía si no hay canciones) y la anterior
        // DESAPARECE (sin historial). Se chequea cada vez que la
        // biblioteca emite, así cubre el arranque y cambios de día.
        viewModelScope.launch {
            _library.collect { lib ->
                // Desde las visibles: lo oculto no entra en la del día.
                // Se lee de settings y no de hiddenFolders: este
                // collector corre en el init, antes de que esa
                // propiedad se inicialice (crash al abrir la app).
                val hidden = settings.hiddenFolders.first()
                val included = settings.includedFolders.first()
                val songs = lib.songs.filter {
                    isFolderVisible(it.folderPath, hidden, included)
                }
                if (songs.isEmpty()) return@collect
                val today = java.time.LocalDate.now().toString()
                if (dailyPlaylist.value?.date != today) {
                    val ids = songs.shuffled().take(30).map { it.id }
                    settings.setDailyPlaylist(today, ids)
                }
            }
        }
    }

    /**
     * Migración de portadas (1.3.0): las portadas personalizadas que
     * quedaron guardadas como enlace (http/https, de antes de la
     * 1.2.0 o de una copia local que falló) o como referencia de
     * galería (content://) se descargan/copian al almacenamiento
     * local y el mapa pasa a guardar la ruta local (file://).
     * Sin esto, esas portadas solo se veían con internet: la app las
     * cargaba del enlace en cada visita. Corre en cada arranque pero
     * solo procesa las entradas que aún no son locales; la que falla
     * (sin conexión, enlace muerto) queda como está y se reintenta
     * en el próximo arranque — se cura solo.
     */
    private suspend fun migrateRemoteCovers() {
        withContext(Dispatchers.IO) {
            val covers = settings.customCovers.first()
            if (covers.isEmpty()) return@withContext
            val app = getApplication<Application>()
            for ((songId, value) in covers) {
                val local = when {
                    value.startsWith("http://") || value.startsWith("https://") ->
                        SongCoverStore.saveFromUrl(app, songId, value)
                    value.startsWith("content://") ->
                        SongCoverStore.saveFromContentUri(app, songId, Uri.parse(value))
                    else -> null // file:// o ruta: ya es local
                }
                // Directo a SettingsStore (no al wrapper de esta clase,
                // que trataría la ruta como un enlace más a descargar).
                if (local != null) settings.setCustomCover(songId, local)
            }
        }
    }

    /**
     * IDs de canciones favoritas, con AMBAS caras de cada
     * canción (id online negativo e id local de su descarga):
     * el corazón se ve igual desde cualquier pestaña. El set
     * guardado guarda una sola cara; aquí solo se expande
     * para pintar.
     */
    val favorites: StateFlow<Set<Long>> = combine(
        settings.favorites, settings.onlineSongs, playlistDownloads
    ) { favs, online, registries ->
        expandFavoriteFaces(favs, online, registries)
    }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet()
    )
    /** Tema seleccionado de la app. */
    val appTheme: StateFlow<String> = settings.appTheme.stateIn(
        viewModelScope, SharingStarted.Eagerly, "BOSQUE"
    )

    fun setAppTheme(themeName: String) {
        viewModelScope.launch {
            settings.setAppTheme(themeName)
        }
    }

    /** Portadas personalizadas: songId -> URL o ruta local (file://). */
    val customCovers: StateFlow<Map<Long, String>> = settings.customCovers.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyMap()
    )

    fun setCustomCover(songId: Long, coverUrl: String) {
        if (coverUrl.isBlank()) {
            // Quitar: borra la entrada y el archivo local (lo hace SettingsStore).
            viewModelScope.launch { settings.setCustomCover(songId, "") }
            return
        }
        // v1.2.0: la portada se descarga y se guarda en el teléfono; si la
        // descarga falla, se guarda el enlace como antes (sin perderla).
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            // En alta para guardar (1024; con ahorro activo, hoy).
            val local = SongCoverStore.saveFromUrl(
                app, songId,
                downloadCoverUrl(coverUrl, DataSaverGate.active(app))
            )
            settings.setCustomCover(songId, local ?: coverUrl)
        }
    }

    /** Portada elegida desde la galería: se copia a la carpeta local de la app. */
    fun setCustomCoverFromGallery(songId: Long, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val local = SongCoverStore.saveFromContentUri(app, songId, uri)
            settings.setCustomCover(songId, local ?: uri.toString())
        }
    }

    /** Portada de galería recortada (1080 cuadrado, JPEG 95). */
    fun setCustomCoverFromBitmap(songId: Long, bitmap: android.graphics.Bitmap) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val local = SongCoverStore.saveCroppedBitmap(app, songId, bitmap)
            if (local != null) settings.setCustomCover(songId, local)
        }
    }

    // ---------------- Foto y renombre de álbum (1.5.2) ----------------

    /**
     * Foto propia de cada álbum: albumCoverKey (albumId + nombre,
     * la identidad del agrupado de la biblioteca) -> ruta local o
     * enlace. Decisión de Dahel: es SOLO la portada del álbum, a
     * nivel app; no se incrusta en los archivos ni se pone a sus
     * canciones, y el Now Playing no cambia.
     */
    val albumCovers: StateFlow<Map<String, String>> =
        settings.albumCovers.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptyMap()
        )

    /** Foto del álbum buscada en internet: se descarga y se guarda
     *  en el teléfono (si la descarga falla, queda el enlace,
     *  como la portada de canción). El archivo lleva sufijo único,
     *  así la URI cambia y ninguna caché sirve la foto vieja. */
    fun setAlbumCover(keys: Collection<String>, coverUrl: String) {
        viewModelScope.launch(Dispatchers.IO) {
            saveAlbumCover(keys, coverUrl)
        }
    }

    /**
     * Guarda la foto del álbum esperando a que quede escrita:
     * aplicar metadata con renombre lo necesita, porque la
     * migración de clave vieja a nueva corre al terminar la
     * cascada y, si la foto aún se estaba descargando, la
     * migración no encontraba nada y la foto quedaba bajo la
     * clave vieja: el detalle la veía y Biblioteca no.
     */
    private suspend fun saveAlbumCover(
        keys: Collection<String>, coverUrl: String
    ) {
        val first = keys.firstOrNull() ?: return
        if (coverUrl.isBlank()) {
            settings.setAlbumCover(keys, "")
            return
        }
        val app = getApplication<Application>()
        val local = SongCoverStore.saveAlbumFromUrl(
            app, first,
            downloadCoverUrl(coverUrl, DataSaverGate.active(app))
        )
        settings.setAlbumCover(keys, local ?: coverUrl)
    }

    /** Foto del álbum elegida en la galería: se copia a la carpeta local. */
    fun setAlbumCoverFromGallery(keys: Collection<String>, uri: Uri) {
        val first = keys.firstOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val local =
                SongCoverStore.saveAlbumFromContentUri(app, first, uri)
            settings.setAlbumCover(keys, local ?: uri.toString())
        }
    }

    /** Foto de álbum de galería recortada (1080, JPEG 95). */
    fun setAlbumCoverFromBitmap(
        keys: Collection<String>,
        bitmap: android.graphics.Bitmap
    ) {
        val first = keys.firstOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val local = SongCoverStore.saveAlbumCroppedBitmap(
                app, first, bitmap
            )
            if (local != null) settings.setAlbumCover(keys, local)
        }
    }

    /**
     * Resultado honesto de renombrar un álbum: cuántas canciones
     * quedaron escritas en su archivo, cuántas solo en Aural
     * (formato que no se puede editar, mismo respaldo que la
     * edición de una canción) y cuántas sin cambiar (permiso
     * denegado). [permissionIntent] no nulo = falta el diálogo del
     * sistema y el renombre sigue pendiente.
     */
    data class AlbumRenameOutcome(
        val written: Int,
        val inAppOnly: Int,
        val notChanged: Int,
        val total: Int,
        val permissionIntent: PendingIntent? = null
    )

    private class PendingAlbumRename(
        var remaining: List<Song>,
        val newName: String,
        val oldKeys: Set<String>,
        val total: Int,
        var written: Int = 0,
        var inAppOnly: Int = 0,
        var notChanged: Int = 0,
        val writtenSongs: MutableList<Song> = mutableListOf(),
        val changedIds: MutableList<Long> = mutableListOf()
    )

    private var pendingAlbumRename: PendingAlbumRename? = null

    /**
     * Renombra el álbum escribiendo el tag de álbum en el archivo
     * de cada canción mostrada, con la maquinaria de siempre
     * (TagEditor: remux sin pérdida para MP4 fragmentado,
     * temporales con la extensión real, verificación releyendo).
     * En serie a propósito: TagEditor usa temporales de nombre
     * fijo y dos escrituras a la vez se pisarían. Sin portada en
     * la escritura: cada archivo conserva su arte tal cual y la
     * foto del álbum jamás se incrusta. Título y artista se
     * escriben como están (los efectivos que muestra la app).
     * Solo canciones locales: el detalle de álbum local sale de la
     * biblioteca de MediaStore, ahí no hay canciones en línea sin
     * descargar. [onProgress] recibe (intentadas, total).
     */
    suspend fun renameAlbum(
        songs: List<Song>,
        newName: String,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): AlbumRenameOutcome {
        val local = songs.filter { !it.isOnline }
        val state = PendingAlbumRename(
            remaining = local,
            newName = newName.trim(),
            oldKeys = local.map { albumCoverKey(it) }.toSet(),
            total = local.size,
            notChanged = songs.size - local.size
        )
        return runAlbumRename(state, onProgress)
    }

    /** Tras conceder el permiso, sigue con las que faltaban. En
     *  Android 10 el sistema pide permiso por archivo: cada vuelta
     *  puede devolver el diálogo de la siguiente. */
    suspend fun confirmAlbumRename(
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): AlbumRenameOutcome? {
        val state = pendingAlbumRename ?: return null
        pendingAlbumRename = null
        return runAlbumRename(state, onProgress)
    }

    /** Permiso denegado: las que faltaban quedan sin cambiar (no se
     *  disfraza de éxito) y se cierra con lo ya hecho. */
    suspend fun cancelAlbumRename(): AlbumRenameOutcome? {
        val state = pendingAlbumRename ?: return null
        pendingAlbumRename = null
        state.notChanged += state.remaining.size
        state.remaining = emptyList()
        finishAlbumRename(state)
        return state.outcome()
    }

    private fun PendingAlbumRename.outcome(
        intent: PendingIntent? = null
    ) = AlbumRenameOutcome(
        written, inAppOnly, notChanged, total, intent
    )

    private suspend fun runAlbumRename(
        state: PendingAlbumRename,
        onProgress: (Int, Int) -> Unit
    ): AlbumRenameOutcome {
        val needsPermission = mutableListOf<Pair<Song, PendingIntent?>>()
        var attempted = state.total - state.remaining.size
        for (song in state.remaining) {
            val result = TagEditor.writeTags(
                getApplication(), song.uri,
                song.title, song.artist, state.newName
            )
            when (result) {
                TagWriteResult.Success -> {
                    // El archivo lleva la verdad: fuera el overlay y
                    // parche en memoria para verse al instante.
                    settings.setCustomMetadata(song.id, "", "", "")
                    refreshLibrarySong(
                        song, song.id, song.title, song.artist,
                        state.newName
                    )
                    state.written++
                    state.writtenSongs += song
                    state.changedIds += song.id
                }
                is TagWriteResult.NeedsPermission ->
                    needsPermission += song to result.recoverableIntent
                TagWriteResult.Failed -> {
                    // Formato no editable: solo en Aural, como la
                    // edición de una canción, y se avisa al final.
                    settings.setCustomMetadata(
                        song.id, song.title, song.artist, state.newName
                    )
                    state.inAppOnly++
                    state.changedIds += song.id
                }
            }
            attempted++
            onProgress(attempted, state.total)
        }
        state.remaining = needsPermission.map { it.first }
        if (needsPermission.isNotEmpty()) {
            // Android 11+: UN diálogo para todos los archivos que
            // faltan. Android 10: el diálogo recuperable de la
            // primera; al aceptarlo se reintenta y sale el de la
            // siguiente, sin fallar en silencio.
            val intent =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    try {
                        MediaStore.createWriteRequest(
                            getApplication<Application>().contentResolver,
                            needsPermission.map { Uri.parse(it.first.uri) }
                        )
                    } catch (e: Exception) {
                        null
                    }
                } else {
                    needsPermission.firstNotNullOfOrNull { it.second }
                }
            if (intent != null) {
                pendingAlbumRename = state
                return state.outcome(intent)
            }
            // Sin diálogo posible: esas quedan solo en Aural.
            for (song in state.remaining) {
                settings.setCustomMetadata(
                    song.id, song.title, song.artist, state.newName
                )
                state.inAppOnly++
                state.changedIds += song.id
            }
            state.remaining = emptyList()
        }
        finishAlbumRename(state)
        return state.outcome()
    }

    /**
     * Cierre del renombre: el historial conserva la escucha con el
     * nombre nuevo (snapshot incluido, sin tocar segundos ni
     * racha), la biblioteca se re-escanea y la foto del álbum
     * migra a las claves que el álbum tenga DESPUÉS del escaneo
     * (MediaStore puede dar otro albumId al re-indexar; las que
     * solo quedaron en la app conservan el suyo con el nombre
     * nuevo, así la foto se pone en todos los grupos resultantes).
     */
    private suspend fun finishAlbumRename(state: PendingAlbumRename) {
        if (state.changedIds.isEmpty()) return
        playHistory.renameAlbumInSnapshots(
            state.changedIds, state.newName
        )
        rescan {
            // Si MediaStore devolvió la fila vieja de alguna escrita
            // (re-indexando), se parchea desde la fila escaneada
            // para no revertir su albumId nuevo.
            for (song in state.writtenSongs) {
                val scanned =
                    _library.value.songs.find { it.id == song.id }
                if (scanned == null || scanned.album != state.newName) {
                    refreshLibrarySong(
                        scanned ?: song, song.id, song.title,
                        song.artist, state.newName
                    )
                }
            }
            val newKeys = _library.value.songs
                .filter { it.id in state.changedIds }
                .map { albumCoverKey(it.albumId, state.newName) }
                .toSet()
                .ifEmpty {
                    state.oldKeys.map { key ->
                        albumCoverKey(
                            key.substringBefore('\u0001')
                                .toLongOrNull() ?: 0L,
                            state.newName
                        )
                    }.toSet()
                }
            viewModelScope.launch {
                settings.migrateAlbumCover(state.oldKeys, newKeys)
            }
        }
    }

    // ---- Cascada de tags: artista y metadata YouTube ----

    /** Destino de tags por canción en una cascada. */
    data class TagTarget(
        val title: String,
        val artist: String,
        val album: String,
        val year: Int = 0
    )

    private class PendingTagCascade(
        var remaining: List<Pair<Song, TagTarget>>,
        val total: Int,
        var written: Int = 0,
        var inAppOnly: Int = 0,
        var notChanged: Int = 0,
        val writtenPairs:
            MutableList<Pair<Song, TagTarget>> =
            mutableListOf(),
        val changedIds: MutableList<Long> = mutableListOf(),
        val onFinish: suspend (List<Long>) -> Unit
    )

    private var pendingTagCascade: PendingTagCascade? = null

    private fun PendingTagCascade.outcome(
        intent: PendingIntent? = null
    ) = AlbumRenameOutcome(
        written, inAppOnly, notChanged, total, intent
    )

    /**
     * Misma maquinaria que renombrar álbum, destino por
     * canción: serie, permiso único (Android 11+) o por
     * archivo (10), overlay solo-en-Aural si el formato no
     * se puede editar y aviso honesto al final.
     */
    suspend fun runTagCascade(
        targets: List<Pair<Song, TagTarget>>,
        notChanged: Int = 0,
        onFinish: suspend (List<Long>) -> Unit = {},
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): AlbumRenameOutcome {
        val local = targets.filter { !it.first.isOnline }
        val state = PendingTagCascade(
            remaining = local,
            total = targets.size,
            notChanged = notChanged +
                (targets.size - local.size),
            onFinish = onFinish
        )
        return runTagCascade(state, onProgress)
    }

    suspend fun confirmTagCascade(
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): AlbumRenameOutcome? {
        val state = pendingTagCascade ?: return null
        pendingTagCascade = null
        return runTagCascade(state, onProgress)
    }

    suspend fun cancelTagCascade(): AlbumRenameOutcome? {
        val state = pendingTagCascade ?: return null
        pendingTagCascade = null
        state.notChanged += state.remaining.size
        state.remaining = emptyList()
        finishTagCascade(state)
        return state.outcome()
    }

    private suspend fun runTagCascade(
        state: PendingTagCascade,
        onProgress: (Int, Int) -> Unit
    ): AlbumRenameOutcome {
        val needsPermission =
            mutableListOf<Pair<Pair<Song, TagTarget>, PendingIntent?>>()
        var attempted = state.total - state.remaining.size -
            state.notChanged.coerceAtMost(state.total)
        if (attempted < 0) attempted = 0
        for ((song, target) in state.remaining) {
            val result = TagEditor.writeTags(
                getApplication(), song.uri,
                target.title, target.artist, target.album,
                year = target.year
            )
            when (result) {
                TagWriteResult.Success -> {
                    settings.setCustomMetadata(song.id, "", "", "")
                    refreshLibrarySong(
                        song, song.id, target.title,
                        target.artist, target.album, target.year
                    )
                    state.written++
                    state.writtenPairs += song to target
                    state.changedIds += song.id
                }
                is TagWriteResult.NeedsPermission ->
                    needsPermission += (song to target) to
                        result.recoverableIntent
                TagWriteResult.Failed -> {
                    settings.setCustomMetadata(
                        song.id, target.title,
                        target.artist, target.album
                    )
                    refreshLibrarySong(
                        song, song.id, target.title,
                        target.artist, target.album, target.year
                    )
                    state.inAppOnly++
                    state.changedIds += song.id
                }
            }
            attempted++
            onProgress(
                attempted.coerceAtMost(state.total), state.total
            )
        }
        state.remaining = needsPermission.map { it.first }
        if (needsPermission.isNotEmpty()) {
            val intent =
                if (Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.R
                ) {
                    try {
                        MediaStore.createWriteRequest(
                            getApplication<Application>()
                                .contentResolver,
                            needsPermission.map {
                                Uri.parse(it.first.first.uri)
                            }
                        )
                    } catch (e: Exception) {
                        null
                    }
                } else {
                    needsPermission
                        .firstNotNullOfOrNull { it.second }
                }
            if (intent != null) {
                pendingTagCascade = state
                return state.outcome(intent)
            }
            for ((song, target) in state.remaining) {
                settings.setCustomMetadata(
                    song.id, target.title,
                    target.artist, target.album
                )
                refreshLibrarySong(
                    song, song.id, target.title,
                    target.artist, target.album, target.year
                )
                state.inAppOnly++
                state.changedIds += song.id
            }
            state.remaining = emptyList()
        }
        finishTagCascade(state)
        return state.outcome()
    }

    private suspend fun finishTagCascade(
        state: PendingTagCascade
    ) {
        if (state.changedIds.isEmpty()) return
        state.onFinish(state.changedIds.toList())
        rescan {
            for ((song, target) in state.writtenPairs) {
                val scanned =
                    _library.value.songs.find { it.id == song.id }
                if (scanned == null ||
                    scanned.title != target.title ||
                    scanned.artist != target.artist ||
                    scanned.album != target.album ||
                    (target.year > 0 &&
                        scanned.year != target.year)
                ) {
                    refreshLibrarySong(
                        scanned ?: song, song.id, target.title,
                        target.artist, target.album, target.year
                    )
                }
            }
        }
    }

    /**
     * Renombra el artista local en todas sus canciones con
     * ese tag exacto (una colaboración «A, B» no se pisa:
     * queda sin cambiar y se cuenta). Foto/info y seguido
     * migran al nombre nuevo sin duplicar; el historial
     * conserva la escucha con el nombre nuevo.
     */
    suspend fun renameArtist(
        songs: List<Song>,
        oldName: String,
        newName: String,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): AlbumRenameOutcome {
        val clean = newName.trim()
        val exact = songs.filter {
            !it.isOnline &&
                it.artist.equals(oldName, ignoreCase = true)
        }
        return runTagCascade(
            targets = exact.map { song ->
                song to TagTarget(
                    song.title, clean, song.album, song.year
                )
            },
            notChanged = songs.size - exact.size,
            onFinish = { changedIds ->
                playHistory.renameArtistInSnapshots(
                    changedIds, clean
                )
                settings.renameLocalArtistState(oldName, clean)
            },
            onProgress = onProgress
        )
    }

    /**
     * Aplica metadata de álbum elegida en YouTube solo en
     * los campos marcados. La foto es la propia del álbum
     * (regla actual: no se incrusta en los archivos).
     */
    suspend fun applyAlbumMetadata(
        songs: List<Song>,
        albumTitle: String,
        newAlbum: String?,
        newArtist: String?,
        newYear: Int?,
        photoUrl: String?,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): AlbumRenameOutcome {
        val oldKeys = songs.map { albumCoverKey(it) }.toSet()
        if (!photoUrl.isNullOrBlank()) {
            saveAlbumCover(oldKeys, photoUrl)
        }
        if (newAlbum == null && newArtist == null &&
            newYear == null
        ) {
            return AlbumRenameOutcome(0, 0, 0, songs.size)
        }
        return runTagCascade(
            targets = songs.map { song ->
                song to TagTarget(
                    title = song.title,
                    artist = newArtist ?: song.artist,
                    album = newAlbum ?: song.album,
                    year = newYear ?: song.year
                )
            },
            onFinish = { changedIds ->
                if (newAlbum != null) {
                    playHistory.renameAlbumInSnapshots(
                        changedIds, newAlbum
                    )
                }
                if (newArtist != null) {
                    playHistory.renameArtistInSnapshots(
                        changedIds, newArtist
                    )
                }
                if (newAlbum != null) {
                    val newKeys = _library.value.songs
                        .filter { it.id in changedIds }
                        .map {
                            albumCoverKey(it.albumId, newAlbum)
                        }
                        .toSet()
                        .ifEmpty {
                            oldKeys.map { key ->
                                albumCoverKey(
                                    key.substringBefore('\u0001')
                                        .toLongOrNull() ?: 0L,
                                    newAlbum
                                )
                            }.toSet()
                        }
                    settings.migrateAlbumCover(
                        oldKeys, newKeys
                    )
                }
            },
            onProgress = onProgress
        )
    }

    /** Metadata local de artistas (foto/info en el teléfono). */
    val localArtistMeta:
        StateFlow<Map<String, LocalArtistMeta>> =
        settings.localArtistMeta.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptyMap()
        )

    /**
     * Guarda foto/info de artista local: la foto se baja
     * una vez (tamaño ahorro) y queda local/offline; si la
     * descarga falla queda el enlace, como portadas.
     */
    fun setLocalArtistMeta(
        name: String, meta: LocalArtistMeta?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val photo = meta?.photoUrl
            val stored = if (meta != null &&
                !photo.isNullOrBlank() &&
                (photo.startsWith("http://") ||
                    photo.startsWith("https://"))
            ) {
                val app = getApplication<Application>()
                val local = SongCoverStore.saveAlbumFromUrl(
                    app,
                    "artist:" +
                        com.aural.player.data
                            .normalizedArtistName(name),
                    downloadCoverUrl(
                        photo, DataSaverGate.active(app)
                    )
                )
                meta.copy(photoUrl = local ?: photo)
            } else {
                meta
            }
            settings.setLocalArtistMeta(name, stored)
        }
    }

    /** Orden de favoritos elegido con drag (vacío = orden de biblioteca). */
    val favoriteOrder: StateFlow<List<Long>> = settings.favoriteOrder.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )

    fun setFavoriteOrder(songIds: List<Long>) {
        viewModelScope.launch { settings.setFavoriteOrder(songIds) }
    }

    /** Fotos de playlists creadas: playlistId -> URI. */
    val playlistCovers: StateFlow<Map<String, String>> = settings.playlistCovers.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyMap()
    )

    fun setPlaylistCover(playlistId: String, coverUri: String) {
        viewModelScope.launch {
            settings.setPlaylistCover(playlistId, coverUri)
            if (
                coverUri.startsWith("http://") ||
                coverUri.startsWith("https://")
            ) {
                settings.setPlaylistCoverUrl(playlistId, coverUri)
            }
        }
    }

    /** Dirección original de la foto de cada playlist. */
    val playlistCoverUrls: StateFlow<Map<String, String>> =
        settings.playlistCoverUrls.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptyMap()
        )

    /** Aviso de datos incompletos al compartir: una sola vez. */
    val shareWarningSeen: StateFlow<Boolean> =
        settings.shareWarningSeen.stateIn(
            viewModelScope, SharingStarted.Eagerly, false
        )

    sealed interface PendingShare {
        data class Local(val playlistId: String) : PendingShare
        data class Saved(val url: String) : PendingShare
    }

    private val _pendingShare = MutableStateFlow<PendingShare?>(null)
    val pendingShare: StateFlow<PendingShare?> = _pendingShare.asStateFlow()

    fun confirmShareWarning(context: android.content.Context) {
        val pending = _pendingShare.value ?: return
        _pendingShare.value = null
        viewModelScope.launch { settings.setShareWarningSeen() }
        when (pending) {
            is PendingShare.Local -> doSharePlaylist(context, pending.playlistId)
            is PendingShare.Saved -> doShareSavedOnlinePlaylist(context, pending.url)
        }
    }

    fun cancelShareWarning() {
        _pendingShare.value = null
    }

    /** Reproducciones por playlist: playlistId -> veces que se puso a sonar. */
    val playlistPlayCounts: StateFlow<Map<String, Long>> = settings.playlistPlayCounts.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyMap()
    )

    /** Metadatos personalizados: songId -> (título, artista, álbum). */
    val customMetadata: StateFlow<Map<Long, Triple<String, String, String>>> =
        settings.customMetadata.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptyMap()
        )

    fun setCustomMetadata(songId: Long, title: String, artist: String, album: String) {
        viewModelScope.launch { settings.setCustomMetadata(songId, title, artist, album) }
    }

    // ------------------- Edición de tags reales (v1.2.0) -------------------

    /** Resultado de guardar una edición, para avisar en la UI. */
    sealed class TagWriteOutcome {
        object FileSaved : TagWriteOutcome()
        object SavedInAppOnly : TagWriteOutcome()
    }

    private val _tagWriteEvents = MutableSharedFlow<TagWriteOutcome>(extraBufferCapacity = 1)
    val tagWriteEvents: SharedFlow<TagWriteOutcome> = _tagWriteEvents.asSharedFlow()

    /** Edición esperando el permiso de escritura de MediaStore. */
    private var pendingTagEdit: PendingTagEdit? = null

    private data class PendingTagEdit(
        val songId: Long,
        val uri: String,
        val title: String,
        val artist: String,
        val album: String
    )

    /**
     * Guarda la edición escribiendo los tags en el archivo. Si falta el
     * permiso de MediaStore, guarda la edición pendiente y devuelve el
     * PendingIntent para que la UI lance el diálogo del sistema; tras
     * concederlo, la UI llama a [confirmTagWrite]. Si el archivo no se
     * puede escribir, guarda solo en la app (comportamiento de siempre)
     * y devuelve null.
     */
    suspend fun saveMetadataToFile(
        song: Song,
        title: String,
        artist: String,
        album: String
    ): PendingIntent? {
        val coverArt = withContext(Dispatchers.IO) { resolveCoverArt(song, song.id) }
        val result = TagEditor.writeTags(getApplication(), song.uri, title, artist, album, coverArt)
        return when (result) {
            TagWriteResult.Success -> {
                // El archivo ya lleva la verdad: limpiar el overlay,
                // refrescar la biblioteca en memoria al instante y
                // re-escanear para dejar todo consistente. El parche se
                // repite tras el escaneo por si MediaStore devolvió la
                // fila vieja (re-indexando el archivo reemplazado).
                settings.setCustomMetadata(song.id, "", "", "")
                _tagWriteEvents.emit(TagWriteOutcome.FileSaved)
                refreshLibrarySong(song, song.id, title, artist, album)
                rescan { refreshLibrarySong(song, song.id, title, artist, album) }
                null
            }
            is TagWriteResult.NeedsPermission -> {
                pendingTagEdit = PendingTagEdit(song.id, song.uri, title, artist, album)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    try {
                        MediaStore.createWriteRequest(
                            getApplication<Application>().contentResolver,
                            listOf(Uri.parse(song.uri))
                        )
                    } catch (e: Exception) {
                        applyOverlayFallback(song.id, title, artist, album)
                        null
                    }
                } else if (result.recoverableIntent != null) {
                    // Android 10: el diálogo viene en la excepción
                    // recuperable; al aceptarlo, confirmTagWrite reintenta.
                    result.recoverableIntent
                } else {
                    applyOverlayFallback(song.id, title, artist, album)
                    null
                }
            }
            TagWriteResult.Failed -> {
                applyOverlayFallback(song.id, title, artist, album)
                null
            }
        }
    }

    /** Tras conceder el permiso, reintenta la escritura pendiente. */
    fun confirmTagWrite() {
        val pending = pendingTagEdit ?: return
        pendingTagEdit = null
        viewModelScope.launch {
            val song = _library.value.songs.find { it.id == pending.songId }
                ?: playback.state.value.queue.find { it.id == pending.songId }
            val coverArt = withContext(Dispatchers.IO) { resolveCoverArt(song, pending.songId) }
            when (TagEditor.writeTags(getApplication(), pending.uri, pending.title, pending.artist, pending.album, coverArt)) {
                TagWriteResult.Success -> {
                    settings.setCustomMetadata(pending.songId, "", "", "")
                    _tagWriteEvents.emit(TagWriteOutcome.FileSaved)
                    refreshLibrarySong(null, pending.songId, pending.title, pending.artist, pending.album)
                    rescan { refreshLibrarySong(null, pending.songId, pending.title, pending.artist, pending.album) }
                }
                else -> applyOverlayFallback(pending.songId, pending.title, pending.artist, pending.album)
            }
        }
    }

    /**
     * Bytes + MIME de la portada que la canción muestra en Aural, para
     * incrustarla en el archivo. Orden: portada personalizada guardada
     * en el teléfono; portada personalizada por enlace (se descarga y
     * se guarda local, como el ítem 1); arte del álbum del sistema.
     * Null si no hay ninguna portada que incrustar.
     */
    private suspend fun resolveCoverArt(song: Song?, songId: Long): Pair<ByteArray, String>? {
        val bytes = resolveCoverBytes(song, songId)
        if (bytes == null || bytes.isEmpty() || bytes.size > 2 * 1024 * 1024) return null
        val isPng = bytes.size > 8 && bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        return bytes to if (isPng) "image/png" else "image/jpeg"
    }

    private suspend fun resolveCoverBytes(song: Song?, songId: Long): ByteArray? {
        val app = getApplication<Application>()
        val value = customCovers.value[songId]
        if (!value.isNullOrBlank()) {
            val bytes = try {
                when {
                    value.startsWith("file://") ->
                        Uri.parse(value).path?.let { File(it).readBytes() }
                    value.startsWith("content://") ->
                        app.contentResolver.openInputStream(Uri.parse(value))?.use { it.readBytes() }
                    value.startsWith("http://") || value.startsWith("https://") ->
                        SongCoverStore.saveFromUrl(app, songId, value)?.let { local ->
                            Uri.parse(local).path?.let { File(it).readBytes() }
                        }
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
            if (bytes != null && bytes.isNotEmpty()) return bytes
        }
        // Sin portada personalizada: el arte del álbum del sistema.
        val albumArt = song?.albumArtUri
        if (!albumArt.isNullOrBlank()) {
            return try {
                app.contentResolver.openInputStream(Uri.parse(albumArt))?.use { it.readBytes() }
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

    /** El usuario negó el permiso: la edición queda guardada solo en la app. */
    fun discardTagWrite() {
        val pending = pendingTagEdit ?: return
        pendingTagEdit = null
        viewModelScope.launch {
            applyOverlayFallback(pending.songId, pending.title, pending.artist, pending.album)
        }
    }

    /** Fallback: guardar la edición solo en la app (overlay) y avisar. */
    private suspend fun applyOverlayFallback(songId: Long, title: String, artist: String, album: String) {
        settings.setCustomMetadata(songId, title, artist, album)
        _tagWriteEvents.emit(TagWriteOutcome.SavedInAppOnly)
    }

    /**
     * Parchea la canción en la biblioteca en memoria (reproductor y lista)
     * con los metadatos recién escritos, para que el cambio se vea al
     * instante sin depender del re-escaneo de MediaStore. Si la canción
     * no está en la lista (MediaStore la está re-indexando), se repone.
     */
    private fun refreshLibrarySong(base: Song?, songId: Long, title: String, artist: String, album: String, year: Int = 0) {
        // La edición manual manda: la canción sale de pendientes para
        // que una fusión posterior no reimponga la metadata de la descarga.
        pendingDownloadSongs.remove(songId)
        val song = base
            ?: _library.value.songs.find { it.id == songId }
            ?: playback.state.value.queue.find { it.id == songId }
            ?: return
        val updated = song.copy(
            title = title, artist = artist, album = album,
            year = if (year > 0) year else song.year
        )
        playback.refreshSongMetadata(updated)
        val songs = _library.value.songs
        _library.value = _library.value.copy(
            songs = if (songs.any { it.id == songId }) {
                songs.map { s -> if (s.id == songId) updated else s }
            } else {
                (songs + updated).sortedBy { it.title }
            }
        )
    }


    // --------------------------- Permisos y escaneo ---------------------------

    /** Indica al ViewModel que el permiso fue concedido; lanza el escaneo. */
    fun onPermissionResult(granted: Boolean, permanentlyDenied: Boolean = false) {
        _library.value = _library.value.copy(
            permissionGranted = granted,
            permissionPermanentlyDenied = permanentlyDenied
        )
        if (granted && _library.value.songs.isEmpty()) rescan()
        // Sin permiso el escaneo no corre: apagar el loader para que la
        // pantalla de permiso se vea (antes quedaba girando para siempre).
        else if (!granted) _library.value = _library.value.copy(isLoading = false)
    }

    /** Vuelve a escanear MediaStore (se llama al iniciar y al pedirlo el usuario). */
    // Descargas recientes aún sin indexar por MediaStore: se mantienen en
    // la biblioteca hasta que un escaneo las recoja (ver insertDownloadedSong).
    private val pendingDownloadSongs = mutableMapOf<Long, Pair<Song, Long>>()

    fun rescan(onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            // Actualización silenciosa: el loader de pantalla completa solo en
            // la primera carga; si ya hay canciones, se actualiza por debajo
            // sin tumbar la UI (evita flashes al descargar de YouTube).
            val firstLoad = _library.value.songs.isEmpty()
            if (firstLoad) _library.value = _library.value.copy(isLoading = true)
            try {
                val songs = mergePendingDownloads(repository.scanSongs())
                    .distinctBy { it.id }
                playback.setLibrary(songs)
                _library.value = _library.value.copy(songs = songs, isLoading = false)
                repairDownloadedAlbumCovers(songs)
                repairMissingCovers(songs)
                resolveUnavailableEntries(songs)
                tryRestoreLastPlayback(songs)
                onDone?.invoke()
            } finally {
                // Si el escaneo falla, el loader no se queda pegado.
                _library.value = _library.value.copy(isLoading = false)
            }
        }
    }

    /**
     * Mezcla las descargas pendientes con el escaneo: las que MediaStore
     * ya indexó salen de pendientes (manda la fila escaneada); las que
     * aún no aparecen se conservan para que un rescan temprano no las
     * haga desaparecer de la biblioteca. Caducan a los 15 minutos.
     */
    private fun mergePendingDownloads(scanned: List<Song>): List<Song> {
        val now = System.currentTimeMillis()
        pendingDownloadSongs.entries.removeAll { now - it.value.second > 15 * 60 * 1000 }
        if (pendingDownloadSongs.isEmpty()) return scanned
        // Una descarga pendiente MANDA sobre la fila escaneada: el escáner
        // de Android reescribe TITLE/ARTIST desde el archivo crudo sin
        // tags y la fila queda mal hasta su segunda pasada. Cuando la fila
        // ya trae el mismo título y artista que la descarga, MediaStore
        // está al día y la descarga sale de pendientes.
        val byId = scanned.associateBy { it.id }
        pendingDownloadSongs.entries.removeAll { (id, pending) ->
            byId[id]?.let {
                it.title == pending.first.title &&
                    it.artist == pending.first.artist &&
                    (pending.first.album.isBlank() ||
                        it.album == pending.first.album)
            } == true
        }
        if (pendingDownloadSongs.isEmpty()) return scanned
        // La descarga pendiente nace con albumId 0; si el escaneo ya
        // conoce el álbum real, la pendiente adopta su ID y su arte.
        // Sin esto el mismo álbum se parte en dos (ID 0 e ID real)
        // hasta reiniciar la app.
        val albumIdByName = scanned
            .filter { it.albumId > 0L && it.album.isNotBlank() }
            .associate { (it.album to it.artist) to it.albumId }
        fun adopted(pending: Song): Song {
            val scannedRow = byId[pending.id]
            val realAlbumId = scannedRow?.albumId?.takeIf { it > 0L }
                ?: albumIdByName[pending.album to pending.artist]
                ?: pending.albumId
            return pending.copy(
                albumId = realAlbumId,
                albumArtUri = scannedRow?.albumArtUri ?: pending.albumArtUri
            )
        }
        val merged = scanned.map { s ->
            pendingDownloadSongs[s.id]?.first?.let { adopted(it) } ?: s
        } + pendingDownloadSongs.values.map { adopted(it.first) }
            .filter { it.id !in byId }
        return merged.sortedBy { it.title }
    }

    /**
     * Repara portadas de álbumes descargados antes del arreglo: la
     * descarga guardaba la miniatura del video como portada propia
     * y esa mandaba sobre la portada del álbum incrustada. Si la
     * portada guardada de una canción de álbum descargado es chica
     * (<500 px), se quita y manda el arte del álbum de MediaStore.
     */
    private fun repairDownloadedAlbumCovers(songs: List<Song>) {
        viewModelScope.launch(Dispatchers.IO) {
            val downloadedIds = downloadedOnlineMedia.value.values.toSet()
            if (downloadedIds.isEmpty()) return@launch
            val covers = settings.customCovers.first()
            if (covers.isEmpty()) return@launch
            for (song in songs) {
                if (song.id !in downloadedIds || song.album.isBlank()) continue
                val value = covers[song.id] ?: continue
                val path = when {
                    value.startsWith("file://") ->
                        value.removePrefix("file://")
                    value.startsWith("/") -> value
                    else -> continue
                }
                val bounds = android.graphics.BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                android.graphics.BitmapFactory.decodeFile(path, bounds)
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                if (maxDim in 1..499) {
                    settings.setCustomCover(song.id, "")
                }
            }
        }
    }

    /**
     * Respaldo de foto: una descarga sin arte de álbum (sin álbum,
     * MediaStore no crea arte) lee su foto incrustada del archivo
     * y la guarda como foto propia. El modal de Android la veía
     * porque lee el archivo directo; Aural lee el arte de álbum.
     */
    private fun repairMissingCovers(songs: List<Song>) {
        viewModelScope.launch(Dispatchers.IO) {
            // Directo del registro guardado: el StateFlow combinado
            // puede llegar vacío justo tras el escaneo.
            val downloadedIds = settings.playlistDownloads.first().values
                .flatMap { it.values }.toSet()
            if (downloadedIds.isEmpty()) return@launch
            val covers = settings.customCovers.first()
            for (song in songs) {
                if (song.id !in downloadedIds) continue
                // Saltar solo si el arte de álbum carga de verdad:
                // un albumId asignado sin arte extraído no sirve.
                if (hasLoadableAlbumArt(song)) continue
                if (!covers[song.id].isNullOrBlank()) continue
                val bytes = try {
                    val retriever = android.media.MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(
                            getApplication<Application>(),
                            android.net.Uri.parse(song.uri)
                        )
                        retriever.embeddedPicture
                    } finally {
                        retriever.release()
                    }
                } catch (e: Exception) {
                    null
                } ?: continue
                com.aural.player.data.SongCoverStore.saveFromEmbedded(
                    getApplication<Application>(), song.id, bytes
                )?.let { local -> settings.setCustomCover(song.id, local) }
            }
        }
    }


    /** Progreso de la reparación opt-in de descargas:
     *  (hechas, total) o null si no está corriendo. */
    private val _downloadRepairProgress =
        MutableStateFlow<Pair<Int, Int>?>(null)
    val downloadRepairProgress: StateFlow<Pair<Int, Int>?> =
        _downloadRepairProgress.asStateFlow()

    /**
     * Reparación OPT-IN de lo ya descargado (solo al tocarla
     * en Descargas → Completadas; nunca sola, gasta datos):
     * por cada descarga registrada a la que le falte el álbum
     * o tenga la portada local chica/ausente, rescata el álbum
     * con la misma escalera de certeza de la descarga y vuelve
     * a bajar la portada en alta a la copia local
     * (downloadCoverUrl + SongCoverStore, tanda A). El álbum
     * queda en los datos propios de Aural y en memoria; NO se
     * re-incrusta en el archivo (reescribirlo sin permiso
     * seguro no encaja limpio: queda preparado, no forzado).
     * Sin señal fuerte, el álbum sigue vacío: no se inventa.
     */
    fun repairDownloadedSongs(
        youTubeManager: com.aural.player.youtube.YouTubeManager
    ) {
        if (_downloadRepairProgress.value != null) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val app = getApplication<Application>()
                val videoByMediaId = settings.playlistDownloads
                    .first().values.flatMap { it.entries }
                    .associate { it.value to it.key }
                if (videoByMediaId.isEmpty()) {
                    toastOnMain(app, "No hay descargas que reparar")
                    return@launch
                }
                val customMeta = settings.customMetadata.first()
                val covers = settings.customCovers.first()
                fun effectiveAlbum(song: Song): String {
                    val meta = customMeta[song.id]
                    return meta?.third?.takeIf { it.isNotBlank() }
                        ?: song.album
                }
                fun albumMissing(song: Song): Boolean {
                    val album = effectiveAlbum(song).trim()
                        .lowercase()
                    return album.isBlank() || album in setOf(
                        "artista misterioso", "álbum desconocido",
                        "album desconocido", "sin álbum",
                        "sin album", "<unknown>", "<unknown album>",
                        "unknown album"
                    )
                }
                fun coverNeedsRepair(song: Song): Boolean {
                    val custom = covers[song.id]
                    if (!custom.isNullOrBlank() &&
                        (custom.startsWith("http://") ||
                            custom.startsWith("https://"))
                    ) {
                        return true
                    }
                    val path = when {
                        custom.isNullOrBlank() ->
                            SongCoverStore.coverFile(app, song.id)
                                .absolutePath
                        custom.startsWith("file://") ->
                            custom.removePrefix("file://")
                        else -> custom
                    }
                    val file = java.io.File(path)
                    if (!file.exists() || file.length() <= 0L) {
                        return true
                    }
                    val bounds = android.graphics.BitmapFactory
                        .Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory
                        .decodeFile(path, bounds)
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    return maxDim in 1..899
                }
                val candidates = _library.value.songs
                    .filter { it.id in videoByMediaId }
                    .distinctBy { it.id }
                    .filter { albumMissing(it) || coverNeedsRepair(it) }
                if (candidates.isEmpty()) {
                    toastOnMain(
                        app,
                        "Tus descargas ya tienen álbum y portada en alta"
                    )
                    return@launch
                }
                _downloadRepairProgress.value = 0 to candidates.size
                var albumsFixed = 0
                var coversFixed = 0
                candidates.forEachIndexed { index, song ->
                    val videoId = videoByMediaId[song.id]
                        ?: return@forEachIndexed
                    val meta = customMeta[song.id]
                    val title = meta?.first?.takeIf { it.isNotBlank() }
                        ?: song.title
                    val artist = meta?.second?.takeIf { it.isNotBlank() }
                        ?: song.artist
                    val needsAlbum = albumMissing(song)
                    val needsCover = coverNeedsRepair(song)
                    val rescue = runCatching {
                        youTubeManager.rescueAlbum(
                            YTResult(
                                videoId = videoId,
                                title = title,
                                artist = artist,
                                durationSec = song.durationMs / 1000L,
                                thumbnailUrl = song.albumArtUri,
                                thumbnailLargeUrl = song.albumArtLargeUri
                            )
                        )
                    }.getOrNull()
                    if (needsAlbum && rescue != null) {
                        settings.setCustomMetadata(
                            song.id, title, artist, rescue.album
                        )
                        withContext(Dispatchers.Main) {
                            refreshLibrarySong(
                                song, song.id, title, artist,
                                rescue.album
                            )
                        }
                        albumsFixed++
                    }
                    if (needsCover) {
                        // Si el álbum ya se sabía, la portada
                        // rescatada solo vale si es de ESE álbum;
                        // si no, la foto del video en alta.
                        val rescueCover = rescue?.coverUrl?.takeIf {
                            needsAlbum ||
                                rescue.album.equals(
                                    effectiveAlbum(song),
                                    ignoreCase = true
                                )
                        }
                        val source = rescueCover
                            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                        val saved = SongCoverStore.saveFromUrl(
                            app, song.id,
                            downloadCoverUrl(
                                source, DataSaverGate.active(app)
                            ),
                            keepLargerExisting = true
                        )
                        if (saved != null) {
                            settings.setCustomCover(song.id, saved)
                            coversFixed++
                        }
                    }
                    _downloadRepairProgress.value =
                        (index + 1) to candidates.size
                }
                toastOnMain(
                    app,
                    "Reparación lista: $albumsFixed álbumes y " +
                        "$coversFixed portadas"
                )
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) {
                    throw e
                }
                toastOnMain(
                    getApplication<Application>(),
                    "No se pudo reparar: ${e.message?.take(80)}"
                )
            } finally {
                _downloadRepairProgress.value = null
            }
        }
    }

    /** ¿El arte de álbum de MediaStore carga bytes reales? */
    private fun hasLoadableAlbumArt(song: Song): Boolean {
        val uri = song.albumArtUri ?: return false
        if (song.albumId <= 0L) return false
        return try {
            getApplication<Application>().contentResolver
                .openInputStream(android.net.Uri.parse(uri))
                ?.use { it.read() >= 0 } == true
        } catch (e: Exception) {
            false
        }
    }

    /** La restauración al abrir solo se intenta una vez por proceso. */
    private var resumeAttempted = false

    /**
     * Reanudar al abrir (v1.0.6): si hay una última reproducción guardada
     * y la canción sigue en la biblioteca, carga su cola en pausa para que
     * el mini reproductor aparezca sin sonar. Si la canción ya no existe,
     * no se hace nada (sin crash).
     */
    private fun tryRestoreLastPlayback(songs: List<Song>) {
        if (resumeAttempted) return
        resumeAttempted = true
        if (playback.state.value.currentSong != null) return
        viewModelScope.launch {
            val last = try {
                settings.lastPlayback.first()
            } catch (e: Exception) {
                null
            } ?: return@launch
            // Si el usuario ya puso algo a sonar mientras se leía, no pisarlo
            if (playback.state.value.currentSong != null) return@launch
            val onlineById = try {
                settings.onlineSongs.first().values.associate { it.id to it.toSong() }
            } catch (e: Exception) {
                emptyMap()
            }
            val byId = songs.associateBy { it.id } + onlineById
            val song = byId[last.songId] ?: return@launch
            val queue = last.queueIds.mapNotNull { byId[it] }
            val index = queue.indexOf(song)
            if (index < 0) return@launch
            playback.restoreQueue(queue, index, last.positionMs)
        }
    }

    /** Actualiza el texto de búsqueda en vivo. */
    fun setQuery(q: String) {
        _library.value = _library.value.copy(query = q)
    }

    // ----------------------------- Consultas -----------------------------

    /** FUENTE ÚNICA: canciones con metadatos personalizados aplicados.
     *  Toda la UI debe usar este Flow. Se actualiza automáticamente cuando
     *  cambian la biblioteca o los metadatos personalizados. */
    /** Carpetas ocultas por el usuario. v1.0.7. */
    val hiddenFolders: StateFlow<Set<String>> = settings.hiddenFolders.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptySet()
    )

    /** Modo «solo estas carpetas»: vacío = toda la biblioteca. */
    val includedFolders: StateFlow<Set<String>> = settings.includedFolders.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptySet()
    )

    /** «No mostrar más» del diálogo de ocultar carpeta. */
    val hideFolderDialogDismissed: StateFlow<Boolean> =
        settings.hideFolderDialogDismissed.stateIn(
            viewModelScope, SharingStarted.Eagerly, false
        )

    val songsFlow: StateFlow<List<Song>> = combine(
        _library,
        customMetadata
    ) { library, custom ->
        if (custom.isEmpty()) library.songs
        else library.songs.map { song ->
            val meta = custom[song.id] ?: return@map song
            song.copy(
                title = meta.first.ifBlank { song.title },
                artist = meta.second.ifBlank { song.artist },
                album = meta.third.ifBlank { song.album }
            )
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Canciones filtradas por búsqueda (usa metadatos efectivos,
     *  sin las canciones de carpetas ocultas). */
    val filteredSongsFlow: StateFlow<List<Song>> = combine(
        songsFlow,
        _library,
        hiddenFolders,
        includedFolders
    ) { songs, library, hidden, included ->
        val visible = songs.filter {
            isFolderVisible(it.folderPath, hidden, included)
        }
        val query = library.query
        val filtered = if (query.isBlank()) visible
        else visible.filter {
            it.title.contains(query, true) ||
                it.artist.contains(query, true) ||
                it.album.contains(query, true)
        }
        filtered.sortedBy { it.title.lowercase() }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ---- Orden de Canciones (1.5.2) ----
    // Solo esta lista: filteredSongsFlow sigue en A-Z porque
    // de él cuelgan artistas, álbumes y carpetas. Ordenar
    // corre en Default y solo cuando cambia la lista, la
    // preferencia o el tiempo escuchado, nunca por
    // recomposición.
    // Reestructuración de Ajustes: el orden propio de la
    // lista manda siempre; si no hay, manda el orden por
    // defecto de Ajustes; si tampoco hay, el de siempre (A-Z).
    val songsSort: StateFlow<com.aural.player.data.SongsSort> =
        combine(settings.songsSort, settings.defaultSongsSort) { own, def ->
            com.aural.player.data.SongsSort.decode(own ?: def)
        }.stateIn(
            viewModelScope, SharingStarted.Eagerly,
            com.aural.player.data.SongsSort()
        )

    fun setSongsSort(sort: com.aural.player.data.SongsSort) {
        viewModelScope.launch { settings.setSongsSort(sort.encode()) }
    }

    /** Orden por defecto de Canciones (Ajustes → Apariencia). */
    val defaultSongsSort: StateFlow<com.aural.player.data.SongsSort> =
        settings.defaultSongsSort
            .map { com.aural.player.data.SongsSort.decode(it) }
            .stateIn(
                viewModelScope, SharingStarted.Eagerly,
                com.aural.player.data.SongsSort()
            )

    fun setDefaultSongsSort(sort: com.aural.player.data.SongsSort) {
        viewModelScope.launch { settings.setDefaultSongsSort(sort.encode()) }
    }

    /** Tiempo escuchado total por canción (v2), refrescado
     *  al entrar en Canciones: leer el historial no bloquea
     *  la UI y «Más escuchadas» no se queda con datos de
     *  cuando se abrió la app. */
    private val _listenedSeconds =
        MutableStateFlow<Map<Long, Long>>(emptyMap())

    /** Tiempo escuchado por canción, para la destacada
     *  local del perfil de artista. */
    val listenedSeconds: StateFlow<Map<Long, Long>> =
        _listenedSeconds.asStateFlow()

    fun refreshListenedSeconds() {
        viewModelScope.launch {
            _listenedSeconds.value = playHistory.getTotalSecondsBySong()
        }
    }

    /** Canciones visibles ya ordenadas (búsqueda incluida:
     *  el orden se aplica sobre lo filtrado). La cola sigue
     *  este orden, que es el que se ve. */
    val sortedSongsFlow: StateFlow<List<Song>> = combine(
        filteredSongsFlow, songsSort, _listenedSeconds
    ) { songs, sort, listened ->
        com.aural.player.data.sortSongs(songs, sort, listened)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Artistas agrupados (usa metadatos efectivos). */
    val artistsFlow: StateFlow<List<Artist>> = filteredSongsFlow
        .map { repository.groupByArtist(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Álbumes agrupados (usa metadatos efectivos). */
    val albumsFlow: StateFlow<List<Album>> = filteredSongsFlow
        .map { repository.groupByAlbum(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ---- Orden de Artistas y Álbumes (1.5.2) ----
    // Mismo patrón que Canciones: artistsFlow y albumsFlow
    // quedan en su A-Z de agrupado para los demás usos, y la
    // lista que se pinta sale de aquí. Ordenar corre en
    // Default y solo cuando cambia el agrupado (búsqueda
    // incluida), la preferencia o el tiempo escuchado, nunca
    // por recomposición. Los segundos son los mismos de
    // Canciones (_listenedSeconds, declarado arriba): quien
    // abra estas listas refresca con refreshListenedSeconds()
    // para que «Más escuchados» no lea datos de cuando se
    // abrió la app.
    val artistsSort: StateFlow<ArtistsSort> =
        combine(settings.artistsSort, settings.defaultArtistsSort) { own, def ->
            ArtistsSort.decode(own ?: def)
        }.stateIn(
            viewModelScope, SharingStarted.Eagerly,
            ArtistsSort()
        )

    fun setArtistsSort(sort: ArtistsSort) {
        viewModelScope.launch { settings.setArtistsSort(sort.encode()) }
    }

    /** Orden por defecto de Artistas (Ajustes → Apariencia). */
    val defaultArtistsSort: StateFlow<ArtistsSort> =
        settings.defaultArtistsSort
            .map { ArtistsSort.decode(it) }
            .stateIn(
                viewModelScope, SharingStarted.Eagerly,
                ArtistsSort()
            )

    fun setDefaultArtistsSort(sort: ArtistsSort) {
        viewModelScope.launch { settings.setDefaultArtistsSort(sort.encode()) }
    }

    val albumsSort: StateFlow<AlbumsSort> =
        combine(settings.albumsSort, settings.defaultAlbumsSort) { own, def ->
            AlbumsSort.decode(own ?: def)
        }.stateIn(
            viewModelScope, SharingStarted.Eagerly,
            AlbumsSort()
        )

    fun setAlbumsSort(sort: AlbumsSort) {
        viewModelScope.launch { settings.setAlbumsSort(sort.encode()) }
    }

    /** Orden por defecto de Álbumes (Ajustes → Apariencia). */
    val defaultAlbumsSort: StateFlow<AlbumsSort> =
        settings.defaultAlbumsSort
            .map { AlbumsSort.decode(it) }
            .stateIn(
                viewModelScope, SharingStarted.Eagerly,
                AlbumsSort()
            )

    fun setDefaultAlbumsSort(sort: AlbumsSort) {
        viewModelScope.launch { settings.setDefaultAlbumsSort(sort.encode()) }
    }

    /** Artistas visibles ya ordenados (el orden se aplica
     *  sobre lo filtrado por la búsqueda, como en
     *  Canciones). */
    val sortedArtistsFlow: StateFlow<List<Artist>> = combine(
        artistsFlow, artistsSort, _listenedSeconds
    ) { artists, sort, listened ->
        sortArtists(artists, sort, listened)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Álbumes visibles ya ordenados, igual que los artistas. */
    val sortedAlbumsFlow: StateFlow<List<Album>> = combine(
        albumsFlow, albumsSort, _listenedSeconds
    ) { albums, sort, listened ->
        sortAlbums(albums, sort, listened)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Carpetas agrupadas (sin las ocultas por el usuario). v1.0.7. */
    val foldersFlow: StateFlow<List<Folder>> = combine(
        filteredSongsFlow,
        hiddenFolders
    ) { songs, hidden ->
        repository.groupByFolder(songs).filterNot { it.path in hidden }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Todas las carpetas no ocultas, para elegir las incluidas. */
    val allFoldersFlow: StateFlow<List<Folder>> = combine(
        songsFlow,
        hiddenFolders
    ) { songs, hidden ->
        repository.groupByFolder(songs).filterNot { it.path in hidden }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Oculta o muestra una carpeta de la biblioteca. v1.0.7. */
    fun toggleHiddenFolder(path: String) {
        viewModelScope.launch { settings.toggleHiddenFolder(path) }
    }

    /** Oculta varias carpetas de una vez. */
    fun hideFolders(paths: Set<String>) {
        viewModelScope.launch { settings.hideFolders(paths) }
    }

    /** Guarda la lista de inclusión («solo estas carpetas»). */
    fun setIncludedFolders(paths: Set<String>) {
        viewModelScope.launch { settings.setIncludedFolders(paths) }
    }

    fun setHideFolderDialogDismissed(dismissed: Boolean) {
        viewModelScope.launch { settings.setHideFolderDialogDismissed(dismissed) }
    }

    /** Isla dinámica activada. v1.0.7. */
    val islandEnabled: StateFlow<Boolean> = settings.islandEnabled.stateIn(
        viewModelScope, SharingStarted.Eagerly, false
    )

    /** Activa o desactiva la isla dinámica. v1.0.7. */
    fun setIslandEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setIslandEnabled(enabled) }
    }

    /** Aspecto de Dynamic Aural: "auto" o "classic". */
    val islandAppearance: StateFlow<String> = settings.islandAppearance.stateIn(
        viewModelScope, SharingStarted.Eagerly, "auto"
    )

    fun setIslandAppearance(mode: String) {
        viewModelScope.launch { settings.setIslandAppearance(mode) }
    }

    /** Fundido entre canciones activado. */
    val crossfadeEnabled: StateFlow<Boolean> = settings.crossfadeEnabled.stateIn(
        viewModelScope, SharingStarted.Eagerly, false
    )

    fun setCrossfadeEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setCrossfadeEnabled(enabled) }
    }

    /** Estadísticas anónimas (Privacidad): encendido por defecto. */
    val anonymousStatsEnabled: StateFlow<Boolean> =
        settings.anonymousStatsEnabled.stateIn(
            viewModelScope, SharingStarted.Eagerly, true
        )

    fun setAnonymousStatsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settings.setAnonymousStatsEnabled(enabled)
        }
    }

    /** Duración del fundido en segundos (1..12). */
    val crossfadeSeconds: StateFlow<Int> = settings.crossfadeSeconds.stateIn(
        viewModelScope, SharingStarted.Eagerly, 5
    )

    fun setCrossfadeSeconds(seconds: Int) {
        viewModelScope.launch { settings.setCrossfadeSeconds(seconds) }
    }

    val skipFadeEnabled: StateFlow<Boolean> = settings.skipFadeEnabled.stateIn(
        viewModelScope, SharingStarted.Eagerly, true
    )

    fun setSkipFadeEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setSkipFadeEnabled(enabled) }
    }

    val visualCrossfadeEnabled: StateFlow<Boolean> =
        settings.visualCrossfadeEnabled.stateIn(
            viewModelScope, SharingStarted.Eagerly, true
        )

    fun setVisualCrossfadeEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setVisualCrossfadeEnabled(enabled) }
    }

    /** Destello palabra por palabra en la letra (encendido por
     *  defecto; el mismo ajuste vive en Ajustes y en «Ajustar
     *  sincronía»). */
    val lyricGlowEnabled: StateFlow<Boolean> =
        settings.lyricGlowEnabled.stateIn(
            viewModelScope, SharingStarted.Eagerly, true
        )

    fun setLyricGlowEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setLyricGlowEnabled(enabled) }
    }

    /** Destello aproximado sobre letra por línea (1.6.0,
     *  encendido por defecto; el mismo ajuste vive en
     *  Ajustes → Letras y en «Ajuste de letra»). Solo
     *  rellena sin palabra por palabra real guardada. */
    val lyricApproxGlowEnabled: StateFlow<Boolean> =
        settings.lyricApproxGlowEnabled.stateIn(
            viewModelScope, SharingStarted.Eagerly, true
        )

    fun setLyricApproxGlowEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settings.setLyricApproxGlowEnabled(enabled)
        }
    }

    /** Mezcla DJ activada (implica fundido; el fundido solo sigue
     *  siendo la opción sencilla). */
    val djMixEnabled: StateFlow<Boolean> = settings.djMixEnabled.stateIn(
        viewModelScope, SharingStarted.Eagerly, false
    )

    fun setDjMixEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setDjMixEnabled(enabled) }
    }

    /** Ahorro de batería en reproducción (experimental). */
    val batterySaverPlayback: StateFlow<Boolean> =
        settings.batterySaverPlayback.stateIn(
            viewModelScope, SharingStarted.Eagerly, false
        )

    fun setBatterySaverPlayback(enabled: Boolean) {
        viewModelScope.launch { settings.setBatterySaverPlayback(enabled) }
    }

    /** Calidad de descarga de YouTube ("data_saver" o "quality"). */
    val downloadQuality: StateFlow<String> = settings.downloadQuality.stateIn(
        viewModelScope, SharingStarted.Eagerly, "data_saver"
    )

    fun setDownloadQuality(quality: String) {
        viewModelScope.launch { settings.setDownloadQuality(quality) }
    }

    /** Preguntar siempre la calidad antes de descargar una
     *  canción suelta (encendido por defecto). */
    val askDownloadQuality: StateFlow<Boolean> =
        settings.askDownloadQuality.stateIn(
            viewModelScope, SharingStarted.Eagerly, true
        )

    fun setAskDownloadQuality(enabled: Boolean) {
        viewModelScope.launch {
            settings.setAskDownloadQuality(enabled)
        }
    }

    /** Calidad de streaming ("data_saver" o "quality"). */
    val streamingQuality: StateFlow<String> = settings.streamingQuality.stateIn(
        viewModelScope, SharingStarted.Eagerly, "data_saver"
    )

    fun setStreamingQuality(quality: String) {
        if (streamingQuality.value == quality) {
            // Reaplicar Ahorro también cuenta: la próxima
            // resolución redescubre M4A 48 antes que un
            // fallback OPUS cacheado, sin cambiar el ajuste.
            com.aural.player.youtube.YouTubeStreamResolver
                .onStreamingPreferenceChanged(
                    preferQuality = quality == "quality",
                    format = com.aural.player.youtube
                        .StreamingFormatPreference.fromSetting(
                            streamingFormat.value
                        )
                )
            return
        }
        viewModelScope.launch {
            settings.setStreamingQuality(quality)
            com.aural.player.youtube.YouTubeStreamResolver
                .onStreamingPreferenceChanged(
                    preferQuality = quality == "quality",
                    format = com.aural.player.youtube
                        .StreamingFormatPreference.fromSetting(
                            streamingFormat.value
                        )
                )
        }
    }

    /** Formato de streaming ("m4a" por defecto u "opus").
     *  Solo streaming: las descargas siguen en M4A. */
    val streamingFormat: StateFlow<String> =
        settings.streamingFormat.stateIn(
            viewModelScope, SharingStarted.Eagerly, "m4a"
        )

    fun setStreamingFormat(format: String) {
        if (streamingFormat.value == format) {
            // Reaplicar M4A redescubre M4A 48; OPUS solo
            // vuelve como fallback de esa canción/intento.
            com.aural.player.youtube.YouTubeStreamResolver
                .onStreamingPreferenceChanged(
                    preferQuality =
                        streamingQuality.value == "quality",
                    format = com.aural.player.youtube
                        .StreamingFormatPreference
                        .fromSetting(format)
                )
            return
        }
        viewModelScope.launch {
            settings.setStreamingFormat(format)
            com.aural.player.youtube.YouTubeStreamResolver
                .onStreamingPreferenceChanged(
                    preferQuality =
                        streamingQuality.value == "quality",
                    format = com.aural.player.youtube
                        .StreamingFormatPreference.fromSetting(format)
                )
        }
    }

    /** Diagnóstico de resolución online sin secretos. */
    fun streamingDiagnostic(): String =
        com.aural.player.youtube.YouTubeStreamResolver
            .diagnosticSummary()
            // El diagnóstico que ve y copia el usuario habla
            // del catálogo en línea, sin nombrar la fuente.
            .replace(Regex("(?i)youtube[ -]?music"), "catálogo")
            .replace(Regex("(?i)youtubei?"), "catálogo")
            .replace(Regex("(?i)newpipe"), "extractor")
            .replace(Regex("(?i)innertube"), "catálogo")
            .replace(Regex("(?i)googlevideo"), "servidor")
            .replace(Regex("(?i)ytimg"), "portadas")

    /** Streaming solo con Wi-Fi. */
    val streamingWifiOnly: StateFlow<Boolean> = settings.streamingWifiOnly.stateIn(
        viewModelScope, SharingStarted.Eagerly, false
    )

    fun setStreamingWifiOnly(enabled: Boolean) {
        viewModelScope.launch { settings.setStreamingWifiOnly(enabled) }
    }

    /** Ahorro de datos en conexión medida (activado por defecto). */
    val dataSaverEnabled: StateFlow<Boolean> = settings.dataSaverEnabled.stateIn(
        viewModelScope, SharingStarted.Eagerly, true
    )

    fun setDataSaverEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setDataSaverEnabled(enabled) }
    }

    /** Aviso VPN de la primera búsqueda online ya descartado. */
    val onlineVpnNoticeSeen: StateFlow<Boolean> = settings.onlineVpnNoticeSeen.stateIn(
        viewModelScope, SharingStarted.Eagerly, true
    )

    fun dismissOnlineVpnNotice() {
        viewModelScope.launch { settings.setOnlineVpnNoticeSeen() }
    }

    /** Aviso VPN de Aural Party ya descartado (una sola vez). */
    val partyVpnNoticeSeen: StateFlow<Boolean> = settings.partyVpnNoticeSeen.stateIn(
        viewModelScope, SharingStarted.Eagerly, true
    )

    fun dismissPartyVpnNotice() {
        viewModelScope.launch { settings.setPartyVpnNoticeSeen() }
    }

    // ---- Artistas afiliados y perfiles (1.6.1) ----

    /** Seguidos, solo en el teléfono (sin envíos). */
    val followedArtists: StateFlow<Set<String>> =
        settings.followedArtists.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptySet()
        )

    /** Metadatos de seguidos para «Artistas seguidos». */
    val followedArtistMeta:
        StateFlow<Map<String, FollowedArtistMeta>> =
        settings.followedArtistMeta.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptyMap()
        )

    fun setArtistFollowed(
        key: String,
        followed: Boolean,
        meta: FollowedArtistMeta? = null
    ) {
        viewModelScope.launch {
            if (meta != null) {
                settings.setArtistFollowedWithMeta(meta, followed)
            } else {
                settings.setArtistFollowed(key, followed)
            }
        }
    }

    /** Huella vista por afiliado para el punto de novedad. */
    val artistLastSeen: StateFlow<Map<String, String>> =
        settings.artistLastSeen.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptyMap()
        )

    fun markArtistSeen(slug: String, signature: String) {
        viewModelScope.launch {
            settings.markArtistSeen(slug, signature)
        }
    }

    /** Canciones online registradas (id negativo -> registro). */
    val onlineSongs: StateFlow<Map<Long, com.aural.player.data.OnlineSongRecord>> =
        settings.onlineSongs.stateIn(
            viewModelScope, SharingStarted.Eagerly, emptyMap()
        )

    /** Registra un resultado online y devuelve su Song estable. */
    /** Canciones online ya registradas en esta sesión: al
     *  volver a unos resultados cacheados se pintan al
     *  instante, sin pasar por DataStore ni por esqueletos. */
    private val registeredOnlineSongs = mutableMapOf<String, Song>()

    suspend fun registerOnlineSong(
        result: YTResult,
        forceLargeCover: Boolean = false
    ): Song {
        val cached = registeredOnlineSongs[result.videoId]
        if (cached != null) {
            val incomingLarge = result.thumbnailLargeUrl
            val needsLargeUpdate = incomingLarge != null &&
                incomingLarge != cached.albumArtLargeUri &&
                (forceLargeCover || cached.albumArtLargeUri == null ||
                    cached.albumArtLargeUri == cached.albumArtUri)
            // Si esta vez sí viene el álbum y la cacheada no lo
            // tenía, hay que registrar de nuevo: si no, descargar
            // desde Now Playing perdía el álbum que ya se sabía.
            val needsAlbumUpdate = !result.album.isNullOrBlank() &&
                cached.album.isBlank()
            // Una canción de afiliado nace sin duración (el
            // contrato no la trae): si luego llega la real,
            // el registro se completa.
            val needsDurationUpdate = cached.durationMs <= 0L &&
                result.durationSec > 0L
            if (!needsLargeUpdate && !needsAlbumUpdate &&
                !needsDurationUpdate
            ) {
                return cached
            }
        }
        val song = settings.registerOnlineSong(
            videoId = result.videoId,
            title = result.title,
            artist = result.artist,
            album = result.album ?: "",
            durationMs = result.durationSec * 1000L,
            thumbnailUrl = result.thumbnailUrl,
            thumbnailLargeUrl = result.thumbnailLargeUrl
        )
        registeredOnlineSongs[result.videoId] = song
        return song
    }

    suspend fun registerOnlineSongs(
        results: List<YTResult>,
        forceLargeCover: Boolean = false
    ): List<Song> =
        results.map { registerOnlineSong(it, forceLargeCover) }

    /**
     * Registra las canciones de una colección online heredando la
     * portada en ALTA de la entidad (álbum/playlist) como portada
     * de reproducción: el Now Playing muestra esa imagen —la misma
     * ya descargada para el detalle— en vez de la miniatura chica
     * de la pista. En álbumes la entidad manda (las pistas comparten
     * portada); en playlists solo hereda quien no trae grande propia.
     */
    suspend fun registerCollectionSongs(
        collection: com.aural.player.youtube.OnlineCollectionResult,
        results: List<YTResult>
    ): List<Song> {
        val entityLarge = collection.thumbnailLargeUrl
        val isAlbum = collection.kind ==
            com.aural.player.youtube.OnlineCollectionKind.ALBUM
        val inherit = (!entityLarge.isNullOrBlank() &&
            collection.kind !=
            com.aural.player.youtube.OnlineCollectionKind.ARTIST) ||
            isAlbum
        if (!inherit) return registerOnlineSongs(results)
        val effective = results.map { result ->
            val useEntity = !entityLarge.isNullOrBlank() && (
                isAlbum ||
                    result.thumbnailLargeUrl == null ||
                    result.thumbnailLargeUrl == result.thumbnailUrl
                )
            var effectiveResult = result
            if (useEntity) {
                effectiveResult = effectiveResult.copy(
                    thumbnailLargeUrl = entityLarge
                )
            }
            // Dentro de un álbum, la canción hereda su título
            // si no trae álbum propio (descarga suelta incluida).
            if (isAlbum && effectiveResult.album.isNullOrBlank() &&
                collection.title.isNotBlank()
            ) {
                effectiveResult = effectiveResult.copy(
                    album = collection.title
                )
            }
            effectiveResult
        }
        return registerOnlineSongs(effective, forceLargeCover = true)
    }

    /** Lista ya registrada de esos resultados, o null si
     *  falta alguna por registrar. */
    fun peekOnlineSongs(results: List<YTResult>): List<Song>? {
        if (results.isEmpty()) return emptyList()
        val songs = results.map { registeredOnlineSongs[it.videoId] }
        return if (songs.all { it != null }) songs.filterNotNull() else null
    }

    /** Aviso de datos del primer streaming esperando confirmación. */
    private val _streamingNoticePending = MutableStateFlow(false)
    val streamingNoticePending: StateFlow<Boolean> = _streamingNoticePending.asStateFlow()
    private var pendingStreamingAction: (() -> Unit)? = null

    fun confirmStreamingNotice() {
        val action = pendingStreamingAction
        pendingStreamingAction = null
        _streamingNoticePending.value = false
        viewModelScope.launch { settings.setStreamingDataNoticeSeen() }
        action?.invoke()
    }

    fun cancelStreamingNotice() {
        pendingStreamingAction = null
        _streamingNoticePending.value = false
    }

    /** True si hay red con internet (para la búsqueda unificada). */
    fun hasInternet(): Boolean {
        val cm = getApplication<Application>()
            .getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
            as? android.net.ConnectivityManager ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** True si la conexión actual es medida (datos móviles). */
    fun isMeteredConnection(): Boolean = !isUnmeteredNetwork()

    private fun isUnmeteredNetwork(): Boolean {
        val cm = getApplication<Application>()
            .getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
            as? android.net.ConnectivityManager ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    /**
     * Puerta del streaming: respeta "solo Wi-Fi" y muestra el aviso
     * de consumo de datos una sola vez, al primer streaming con
     * datos móviles.
     */
    private fun withStreamingGate(action: () -> Unit) {
        viewModelScope.launch {
            val wifiOnly = settings.streamingWifiOnly.first()
            val unmetered = isUnmeteredNetwork()
            if (wifiOnly && !unmetered) {
                playback.showMessage("Streaming solo con Wi-Fi")
                return@launch
            }
            val seen = settings.streamingDataNoticeSeen.first()
            if (!unmetered && !seen) {
                pendingStreamingAction = action
                _streamingNoticePending.value = true
                return@launch
            }
            action()
        }
    }

    /** Reproduce canciones online (cola mixta: la cola actual se reemplaza). */
    fun playOnlineSongs(songs: List<Song>, index: Int = 0, shuffle: Boolean? = null) {
        if (songs.isEmpty()) return
        withStreamingGate {
            playback.playQueue(songs, index.coerceIn(0, songs.size - 1), shuffle)
        }
    }

    /**
     * Tendencias: tocar una canción del top arranca una lista
     * con todo el top agrupado, empezando en la tocada. Cada
     * canción se resuelve primero en la biblioteca local
     * (título y artista normalizados) y si no está, con la
     * búsqueda online existente; la que no se encuentre queda
     * fuera sin inventar nada y el índice se ajusta a la
     * lista resultante.
     */
    fun playTrendSongs(
        top: List<com.aural.player.shared.AnonymousStatsTrendSong>,
        startIndex: Int,
        youTubeManager: com.aural.player.youtube.YouTubeManager?
    ) {
        if (top.isEmpty()) return
        viewModelScope.launch {
            val local = songsFlow.value
            val resolved = mutableListOf<Song>()
            var resolvedStart = 0
            top.forEachIndexed { index, trend ->
                val title = normalizeForMatch(trend.title)
                val artist = normalizeForMatch(trend.artist)
                var song = local.firstOrNull {
                    normalizeForMatch(it.title) == title &&
                        (artist.isBlank() ||
                            normalizeForMatch(it.artist) == artist)
                }
                if (song == null && youTubeManager != null) {
                    val query = listOf(trend.artist, trend.title)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                    val results = withTimeoutOrNull(20_000L) {
                        runCatching {
                            youTubeManager.searchSuggestions(
                                seeds = listOf(query),
                                sections = setOf(
                                    com.aural.player.youtube
                                        .OnlineSearchSection.SONGS
                                ),
                                priority =
                                    com.aural.player.youtube
                                        .NewPipeRequestPriority
                                        .INTERACTIVE
                            ).songs
                        }.getOrDefault(emptyList())
                    } ?: emptyList()
                    val match = results.firstOrNull {
                        normalizeForMatch(it.title) == title &&
                            (artist.isBlank() ||
                                normalizeForMatch(it.artist) == artist)
                    } ?: results.firstOrNull()
                    if (match != null) {
                        song = registerOnlineSong(match)
                    }
                }
                if (song != null) {
                    if (index == startIndex) {
                        resolvedStart = resolved.size
                    }
                    resolved += song
                }
            }
            if (resolved.isEmpty()) {
                playback.showMessage(
                    "No se encontró el top de tendencias"
                )
                return@launch
            }
            playOnlineSongs(
                resolved,
                resolvedStart.coerceIn(0, resolved.size - 1)
            )
        }
    }

    /** Reproduce una emisora guardada con su URL directa. */
    fun playRadioStation(station: RadioStation) {
        withStreamingGate {
            playback.playQueue(listOf(station.toSong()), 0)
        }
    }

    fun addRadioStation(station: RadioStation) {
        viewModelScope.launch { settings.addRadioStation(station) }
    }

    fun removeRadioStation(station: RadioStation) {
        viewModelScope.launch { settings.removeRadioStation(station.id) }
    }

    /**
     * Reproduce el episodio más reciente de un podcast guardado,
     * reanudando en el progreso guardado si lo hay.
     */
    fun playPodcastShow(show: PodcastShow) {
        viewModelScope.launch {
            val episodes = PodcastClient.fetchEpisodes(
                show.feedUrl, limit = 20, settings = settings
            )
            val episode = episodes.firstOrNull() ?: return@launch
            playPodcastEpisode(show, episode)
        }
    }

    /** Reproduce un episodio desde su ficha: descargado suena
     *  local sin puerta; en línea pasa la puerta de streaming
     *  (solo Wi-Fi / aviso de datos). */
    fun playPodcastEpisode(show: PodcastShow, episode: PodcastEpisode) {
        val key = PodcastEpisode.progressKey(show.feedUrl, episode.guid)
        if (podcastDownloads.value.containsKey(key)) {
            startPodcastEpisode(show, episode)
        } else {
            withStreamingGate { startPodcastEpisode(show, episode) }
        }
    }

    private fun startPodcastEpisode(show: PodcastShow, episode: PodcastEpisode) {
        val key = PodcastEpisode.progressKey(show.feedUrl, episode.guid)
        val localUri = podcastDownloads.value[key]?.uri
        val song = episode.toSong(show, localUri)
        podcastEpisodeKeys[song.id] = show.feedUrl to episode.guid
        val saved = podcastProgress.value[key]
        val resumeMs = if (saved != null && !saved.listened) saved.positionMs else 0L
        playback.playQueue(listOf(song), 0, startPositionMs = resumeMs)
    }

    fun addPodcastShow(show: PodcastShow) {
        viewModelScope.launch {
            settings.addPodcastShow(show)
            ensurePodcastArt(show)
        }
    }

    fun removePodcastShow(show: PodcastShow) {
        viewModelScope.launch {
            settings.removePodcastShow(show.feedUrl)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                podcastArtDir(show.feedUrl).deleteRecursively()
            }
        }
    }

    /** Añade una online a la cola (al final o como siguiente). */
    fun enqueueOnlineSong(song: Song, next: Boolean) {
        withStreamingGate {
            if (next) playback.enqueueNext(song) else playback.enqueue(song)
        }
    }

    /** BPM por canción (songId -> BPM real). */
    val bpmMap: StateFlow<Map<Long, Float>> = settings.bpmMap.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyMap()
    )

    /** Ajuste de sincronía de la letra por canción (songId -> ms). */
    val lyricOffsetMap: StateFlow<Map<Long, Int>> = settings.lyricOffsetMap.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyMap()
    )

    fun setLyricOffset(songId: Long, offsetMs: Int) {
        viewModelScope.launch { settings.setLyricOffset(songId, offsetMs) }
    }

    /** Traducción automática de letras (apagada por
     *  defecto): al abrir una letra, muestra la traducción
     *  guardada o traduce con conexión. */
    val autoTranslateLyrics: StateFlow<Boolean> =
        settings.autoTranslateLyrics.stateIn(
            viewModelScope, SharingStarted.Eagerly, false
        )

    fun setAutoTranslateLyrics(enabled: Boolean) {
        viewModelScope.launch { settings.setAutoTranslateLyrics(enabled) }
    }

    /** Tamaño de la letra detallada (sp, línea activa). */
    val lyricFontSizeSp: StateFlow<Int> =
        settings.lyricFontSizeSp.stateIn(
            viewModelScope, SharingStarted.Eagerly, 22
        )

    fun setLyricFontSizeSp(sizeSp: Int) {
        viewModelScope.launch { settings.setLyricFontSizeSp(sizeSp) }
    }

    /** Resolución del video de letra (ancho: 540/720/1080). */
    val lyricVideoResolutionWidth: StateFlow<Int> =
        settings.lyricVideoResolutionWidth.stateIn(
            viewModelScope, SharingStarted.Eagerly, 720
        )

    fun setLyricVideoResolutionWidth(width: Int) {
        viewModelScope.launch {
            settings.setLyricVideoResolutionWidth(width)
        }
    }

    /** Aural Light de Dynamic Aural activado. */
    val cometEnabled: StateFlow<Boolean> = settings.cometEnabled.stateIn(
        viewModelScope, SharingStarted.Eagerly, true
    )

    fun setCometEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setCometEnabled(enabled) }
    }

    /** Color de Aural Light: "auto" o un hex de otro tema. */
    val auralLightColor: StateFlow<String> = settings.auralLightColor.stateIn(
        viewModelScope, SharingStarted.Eagerly, "auto"
    )

    fun setAuralLightColor(color: String) {
        viewModelScope.launch { settings.setAuralLightColor(color) }
    }

    // ------------------------- v1.0.8 -------------------------

    /** Orden de pestañas de la biblioteca elegido por el usuario. */
    val libraryTabOrder: StateFlow<List<String>> = settings.libraryTabOrder.stateIn(
        viewModelScope, SharingStarted.Eagerly, com.aural.player.data.defaultTabOrder
    )

    fun setLibraryTabOrder(order: List<String>) {
        viewModelScope.launch { settings.setLibraryTabOrder(order) }
    }

    /**
     * Una carpeta se ve si no está oculta y, cuando hay lista
     * de inclusión, está dentro de alguna carpeta incluida.
     * Lo oculto manda: no entra aunque esté incluido.
     */
    private fun isFolderVisible(
        path: String,
        hidden: Set<String>,
        included: Set<String>
    ): Boolean {
        if (path in hidden) return false
        if (included.isEmpty()) return true
        return included.any { inc ->
            path == inc || path.startsWith(inc.trimEnd('/') + "/")
        }
    }

    /** Canciones visibles: con metadatos efectivos y sin las de carpetas ocultas.
     *  Es la base de todas las listas derivadas (recientes, favoritas, del día,
     *  playlists): lo oculto no aparece en ninguna lista. v1.0.9. */
    private fun visibleSongs(): List<Song> {
        val hidden = hiddenFolders.value
        val included = includedFolders.value
        return songsFlow.value.filter {
            isFolderVisible(it.folderPath, hidden, included)
        }
    }

    // Mapa id→canción con caché: se reconstruye solo cuando cambia la lista
    // de la biblioteca o las carpetas ocultas (evita reconstruirlo en cada
    // llamada durante la composición de las pantallas de playlist).
    // Solo incluye canciones visibles: lo oculto no se resuelve nunca.
    private var libraryByIdCache:
        Triple<List<Song>, Pair<Set<String>, Set<String>>, Map<Long, Song>>? = null
    private var libraryByIdOnlineCache: Map<Long, com.aural.player.data.OnlineSongRecord>? = null
    private var libraryByIdDownloadedCache: Map<String, Long>? = null
    private fun libraryById(): Map<Long, Song> {
        val songs = songsFlow.value
        val hidden = hiddenFolders.value
        val included = includedFolders.value
        val online = onlineSongs.value
        val downloaded = downloadedOnlineMedia.value
        val cached = libraryByIdCache
        if (cached != null && cached.first === songs &&
            cached.second.first === hidden && cached.second.second === included &&
            libraryByIdOnlineCache === online &&
            libraryByIdDownloadedCache === downloaded
        ) return cached.third
        val visible = songs.filter {
            isFolderVisible(it.folderPath, hidden, included)
        }
        val visibleById = visible.associateBy { it.id }
        // Locales visibles + online registradas: playlists y
        // favoritos resuelven ambas sin mezclar espacios de id.
        // Una online ya descargada resuelve a su archivo local,
        // con sus metadatos y foto reales.
        val merged = visibleById +
            online.values.associate { onlineSong ->
                val local = downloaded[onlineSong.videoId]
                    ?.let { visibleById[it] }
                onlineSong.id to (local ?: onlineSong.toSong())
            }
        libraryByIdOnlineCache = online
        libraryByIdDownloadedCache = downloaded
        return merged.also { libraryByIdCache = Triple(songs, hidden to included, it) }
    }

    /**
     * Favoritas por canción canónica: una online descargada
     * y su archivo local son UNA sola fila (la local). Si el
     * archivo ya no está, la favorita vuelve a su cara
     * online en vez de perderse.
     */
    fun favoriteSongs(): List<Song> {
        val byId = libraryById()
        val order = favoriteOrder.value
            .map { canonicalSongId(it) }
            .distinct()
            .withIndex().associate { it.value to it.index }
        val indexById = visibleSongs().withIndex()
            .associate { it.value.id to it.index }
        val seen = mutableSetOf<Long>()
        val result = mutableListOf<Song>()
        for (raw in favorites.value) {
            val song = byId[canonicalSongId(raw)]
                ?: byId[raw]
                ?: onlineSongForDownloadedId(raw)
            if (song != null && seen.add(song.id)) result.add(song)
        }
        return result.sortedWith(
            compareBy<Song> { order[it.id] ?: Int.MAX_VALUE }
                .thenBy { indexById[it.id] ?: Int.MAX_VALUE }
        )
    }

    /** Id canónico: el local si la online ya está descargada. */
    private fun canonicalSongId(songId: Long): Long {
        if (songId >= 0) return songId
        val record = onlineSongs.value[songId] ?: return songId
        return downloadedOnlineMedia.value[record.videoId] ?: songId
    }

    /** Id online (negativo) de una descarga registrada, o null. */
    private fun onlineIdForDownloadedId(localId: Long): Long? {
        if (localId < 0) return localId
        val videoId = playlistDownloads.value.values
            .flatMap { it.entries }
            .firstOrNull { it.value == localId }?.key ?: return null
        return onlineSongs.value.values
            .firstOrNull { it.videoId == videoId }?.id
    }

    /** Todas las caras conocidas de una canción (online y local). */
    private fun favoriteFacesOf(songId: Long): Set<Long> =
        setOfNotNull(songId, canonicalSongId(songId), onlineIdForDownloadedId(songId))

    /**
     * Cara online de una favorita cuyo archivo descargado ya
     * no está en la biblioteca (borrado): sigue viva online.
     * Si el archivo existe pero está oculto, no resucita.
     */
    private fun onlineSongForDownloadedId(localId: Long): Song? {
        if (localId < 0) return null
        if (songsFlow.value.any { it.id == localId }) return null
        val onlineId = onlineIdForDownloadedId(localId) ?: return null
        return onlineSongs.value[onlineId]?.toSong()
    }

    /** Expande cada favorita a sus dos caras para pintar corazones. */
    private fun expandFavoriteFaces(
        favs: Set<Long>,
        online: Map<Long, com.aural.player.data.OnlineSongRecord>,
        registries: Map<String, Map<String, Long>>
    ): Set<Long> {
        if (favs.isEmpty()) return favs
        val mediaByVideo = registries.values
            .flatMap { it.entries }
            .associate { it.key to it.value }
        val videoByMedia = mediaByVideo.entries
            .associate { it.value to it.key }
        val expanded = favs.toMutableSet()
        for (id in favs) {
            if (id < 0) {
                online[id]?.videoId?.let { mediaByVideo[it] }
                    ?.let { expanded.add(it) }
            } else {
                videoByMedia[id]?.let { videoId ->
                    online.values.firstOrNull { it.videoId == videoId }
                        ?.let { expanded.add(it.id) }
                }
            }
        }
        return expanded
    }

    fun songsOfPlaylist(playlist: Playlist): List<Song> {
        val byId = libraryById()
        // Una online descargada resuelve a su archivo local:
        // si la playlist guardaba ambas caras, sale una vez.
        return playlist.songIds.mapNotNull { byId[it] }
            .distinctBy { it.id }
    }

    /** Canciones de la Playlist del día (resueltas contra la biblioteca). */
    fun dailyPlaylistSongs(): List<Song> {
        val byId = libraryById()
        return (dailyPlaylist.value?.songIds ?: emptyList()).mapNotNull { byId[it] }
    }

    /**
     * Agregadas recientemente: TODAS las canciones VISIBLES ordenadas por fecha
     * de agregado a MediaStore (DATE_ADDED), de la más nueva a la más vieja.
     * El periodo (semana/mes/año/todas) se filtra en la UI. v1.0.9.
     */
    fun recentlyAddedSongs(): List<Song> =
        visibleSongs().sortedByDescending { it.dateAddedSec }

    /**
     * Guarda la Playlist del día como permanente: crea una copia ESTÁTICA
     * en las playlists normales (con el nombre indicado, único). La del
     * día sigue su rotación normal.
     */
    fun saveDailyPlaylistAsPermanent(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val ids = dailyPlaylist.value?.songIds ?: return
        viewModelScope.launch {
            val existing = playlists.value.map { it.name.lowercase() }.toSet()
            var finalName = clean
            var n = 2
            while (existing.contains(finalName.lowercase())) {
                finalName = "$clean ($n)"
                n++
            }
            val id = settings.createPlaylist(finalName)
            settings.setPlaylistSongs(id, ids)
        }
    }

    // ----------------------------- Acciones -----------------------------

    fun playSongs(
        songs: List<Song>,
        index: Int = 0,
        // null = conservar el modo del reproductor; true solo desde
        // el botón aleatorio de una lista.
        shuffle: Boolean? = null,
        fromPlaylistId: String? = null
    ) {
        // Contar la reproducción para la sección "Para ti"
        if (fromPlaylistId != null) {
            viewModelScope.launch { settings.incrementPlaylistPlayCount(fromPlaylistId) }
        }
        playback.playQueue(songs, index, shuffle)
    }

    /**
     * Alterna favorita sobre la canción canónica: si
     * cualquier cara (online o local) ya es favorita, se
     * quitan todas; si no, entra la canónica.
     */
    fun toggleFavorite(songId: Long) {
        viewModelScope.launch {
            val faces = favoriteFacesOf(songId)
            val current = settings.favorites.first()
            if (current.any { it in faces }) {
                settings.removeFavorites(faces)
            } else {
                settings.toggleFavorite(canonicalSongId(songId))
            }
        }
    }

    /**
     * Quita de Favoritas con deshacer: guarda caras y
     * posición en el orden para restaurarla tal cual.
     * Si no era favorita, no hace nada.
     */
    fun removeFavoriteWithUndo(song: Song) {
        viewModelScope.launch {
            val faces = favoriteFacesOf(song.id)
            val current = settings.favorites.first()
            val present = faces.filter { it in current }
            if (present.isEmpty()) return@launch
            val order = favoriteOrder.value
            val entries = present.map { face ->
                face to (order.indexOf(face)
                    .takeIf { it >= 0 } ?: Int.MAX_VALUE)
            }
            settings.removeFavorites(present)
            showUndoNotice("Quitada de Favoritas") {
                viewModelScope.launch {
                    settings.restoreFavorites(entries)
                }
            }
        }
    }

    /** Favorito de una canción online: se registra primero
     *  (id negativo estable) y entra en Favoritas igual que
     *  una local; favoriteSongs() la resuelve desde el
     *  registro online y suena desde ahí. */
    fun toggleFavoriteOnline(result: YTResult) {
        viewModelScope.launch {
            val song = registerOnlineSong(result)
            toggleFavorite(song.id)
        }
    }

    /**
     * Sesión DJ infinita: toda la biblioteca mezclada en una cola que no
     * se acaba nunca — el servicio la reordena sola por tempo a medida que
     * se analizan los BPM y la rellena sola cuando se va acabando. Enciende
     * la Mezcla DJ, cancela la parada programada y arranca la sesión en
     * el servicio. La sesión se detiene al poner cualquier otra cola.
     */
    /** BPM ya calculados (id -> BPM crudo); alimenta la cola inicial de la Sesión DJ. */
    private val bpmMapFlow: StateFlow<Map<Long, Float>> = settings.bpmMap.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyMap()
    )

    /**
     * Arranca la Sesión DJ infinita. La cola se arma AQUÍ — toda la
     * biblioteca, con BPM primero en cadena de tempo desde una al azar
     * (cada toque = lista nueva) y las sin BPM después, mezcladas — y se
     * pone con playDjQueue, el mismo camino que tocar una canción. El
     * servicio solo recibe el flag y arranca el motor (reorden por tempo
     * + relleno); ya no hay comando que se pueda perder en silencio.
     * Si la biblioteca está vacía no se abre el Now Playing.
     */
    fun startDjSession(): Boolean {
        // Solo visibles: lo oculto no entra ni en la cola inicial.
        val songs = visibleSongs()
        if (songs.isEmpty()) return false
        viewModelScope.launch { settings.setDjMixEnabled(true) }
        playback.setStopMode(null)
        val bpmById = bpmMapFlow.value
        val analyzedIds = songs.filter { bpmById.containsKey(it.id) }.map { it.id }
        val unanalyzed = songs.filterNot { bpmById.containsKey(it.id) }.shuffled()
        val startId = analyzedIds.randomOrNull()
        val chainedIds = if (startId != null) {
            BpmAnalysis.orderByTempo(analyzedIds, bpmById, BpmAnalysis.foldBpm(bpmById[startId] ?: 120f))
        } else {
            emptyList()
        }
        val byId = songs.associateBy { it.id }
        val orderedSongs = chainedIds.mapNotNull { byId[it] } + unanalyzed
        playback.playDjQueue(orderedSongs)
        playback.setEndlessDj(true)
        return true
    }

    /** Detiene la Sesión DJ infinita (la cola sigue como esté). */
    /**
     * Detener la Sesión DJ: para la MÚSICA por completo (Stop), no solo
     * la sesión — la tarjeta vuelve a mostrar "Nueva sesión".
     */
    fun stopDjSession() {
        playback.stop()
    }

    /** Datos de archivo de una canción (para "Información de la canción"). */
    suspend fun loadSongFileInfo(song: Song): AudioFileInfo? = withContext(Dispatchers.IO) {
        try {
            BpmAnalysis.readAudioFileInfo(getApplication(), Uri.parse(song.uri))
        } catch (_: Exception) {
            null
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { settings.createPlaylist(name) }
    }

    /** Crea una playlist nueva y le añade la canción (si el nombre ya
     *  existe, añade a esa, sin duplicar la lista). */
    fun createPlaylistAndAdd(name: String, songId: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val existing = playlists.value.firstOrNull {
                it.name.equals(name.trim(), ignoreCase = true)
            }
            val id = existing?.id ?: settings.createPlaylist(name)
            settings.addToPlaylist(id, canonicalSongId(songId))
        }
    }

    fun deletePlaylist(id: String) {
        viewModelScope.launch { settings.deletePlaylist(id) }
    }

    /**
     * Prepara la eliminación de canciones (borra los ARCHIVOS del
     * dispositivo). En API 30+ devuelve el PendingIntent del sistema: la
     * UI lo lanza y el usuario confirma en el diálogo del sistema; al
     * volver con RESULT_OK hay que llamar a [confirmDelete]. En API <30
     * borra directo y devuelve null (ya se llamó a [confirmDelete]).
     * v1.0.9.
     */
    fun buildDeleteRequest(ids: List<Long>): PendingIntent? {
        if (ids.isEmpty()) return null
        val byId = libraryById()
        val uris = ids.mapNotNull { byId[it]?.uri?.let { uri -> Uri.parse(uri) } }
        if (uris.isEmpty()) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                MediaStore.createDeleteRequest(getApplication<Application>().contentResolver, uris)
            } catch (e: Exception) {
                null
            }
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            // Android 10: borrar media ajena lanza la excepción
            // recuperable con el diálogo de permiso. Se intenta ya para
            // poder devolver ese diálogo a la UI; al aceptarlo,
            // confirmDelete reintenta y limpia.
            val (deleted, consent) = tryDeleteUris(uris)
            if (consent != null) {
                consent
            } else {
                if (deleted > 0) confirmDelete(ids)
                null
            }
        } else {
            viewModelScope.launch {
                var deleted = 0
                uris.forEach { uri ->
                    try {
                        if (getApplication<Application>().contentResolver.delete(uri, null, null) > 0) deleted++
                    } catch (_: Exception) {
                    }
                }
                if (deleted > 0) confirmDelete(ids)
            }
            null
        }
    }

    /**
     * Intenta borrar [uris] en Android 10. Devuelve el diálogo de
     * permiso de la primera excepción recuperable, o null si no hizo
     * falta ninguno (borradas o fallo sin diálogo).
     */
    private fun tryDeleteUris(uris: List<Uri>): Pair<Int, PendingIntent?> {
        val resolver = getApplication<Application>().contentResolver
        var deleted = 0
        var consent: PendingIntent? = null
        uris.forEach { uri ->
            try {
                if (resolver.delete(uri, null, null) > 0) deleted++
            } catch (e: SecurityException) {
                if (consent == null &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    e is RecoverableSecurityException
                ) {
                    consent = e.userAction.actionIntent
                }
            } catch (_: Exception) {
            }
        }
        return deleted to consent
    }

    /**
     * Tras confirmar la eliminación (diálogo del sistema o borrado
     * directo): limpia favoritos, playlists, metadatos, portadas y letras
     * de esos ids, las saca de la cola y reescanea la biblioteca. v1.0.9.
     */
    fun confirmDelete(ids: List<Long>): PendingIntent? {
        if (ids.isEmpty()) return null
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            // Tras el diálogo de Android 10: reintentar el borrado. Si
            // otra canción pide su propio permiso, se devuelve su
            // diálogo y la limpieza espera a la siguiente vuelta.
            val byId = libraryById()
            val uris = ids.mapNotNull { byId[it]?.uri?.let { uri -> Uri.parse(uri) } }
            val consent = tryDeleteUris(uris).second
            if (consent != null) return consent
        }
        val set = ids.toSet()
        playback.removeSongsFromQueue(set)
        viewModelScope.launch {
            settings.removeFavorites(set)
            settings.removeSongsFromAllPlaylists(set)
            // Un solo edit para metadata+portada+letra de todas (antes:
            // 3 rewrites de ajustes por canción).
            settings.clearSongData(ids)
            rescan()
        }
        return null
    }

    fun renamePlaylist(id: String, newName: String) {
        viewModelScope.launch { settings.renamePlaylist(id, newName) }
    }

    fun setLrcForSong(songId: Long, lrcPath: String) {
        viewModelScope.launch {
            settings.setLrcForSong(songId, lrcPath)
            // Un .lrc elegido a mano manda él: la mejor local
            // de las fuentes no lo tapa en pantalla.
            if (lrcPath != autoLyricFile(songId).absolutePath) {
                _bestLocalLyrics.value =
                    _bestLocalLyrics.value - songId
            }
            bumpLyricVersion(songId)
        }
    }

    fun removeLrcForSong(songId: Long) {
        viewModelScope.launch {
            settings.removeLrcForSong(songId)
            _bestLocalLyrics.value = _bestLocalLyrics.value - songId
            _lyricSourceStates.value =
                _lyricSourceStates.value - songId
            bumpLyricVersion(songId)
        }
    }

    /**
     * ¿Título y artista sirven para buscar la letra? MediaStore marca
     * los desconocidos con "Artista misterioso" (título y artista).
     */
    private fun hasSearchableMetadata(title: String, artist: String): Boolean {
        val badTitle = title.isBlank() || title == "Artista misterioso" || title == "Sin título"
        val badArtist = artist.isBlank() || artist == "Artista misterioso" || artist == "Artista desconocido"
        return !badTitle && !badArtist
    }

    /** Posición en vivo del reproductor (sin esperar al ticker de 500 ms). */
    fun currentPositionMs(): Long = playback.currentPositionMs()

    /**
     * Metadatos de una descarga de YouTube cuando NO se pudieron
     * incrustar en el archivo (p. ej. .webm, que jaudiotagger no
     * escribe): quedan en los datos propios de la app, que es lo
     * que se ve en pantalla, y la miniatura como portada propia.
     */
    fun applyYouTubeMetadataFallback(
        songId: Long,
        title: String,
        artist: String,
        thumbnailUrl: String?,
        album: String = ""
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            settings.setCustomMetadata(songId, title, artist, album)
            if (!thumbnailUrl.isNullOrBlank()) {
                val app = getApplication<Application>()
                // La foto buena ya quedó guardada al descargar
                // (misma bajada que la incrustada) o la está
                // guardando insertDownloadedSong: este respaldo
                // con la miniatura chica NO la pisa. Solo actúa
                // si no hay foto local ni personalizada, y aun
                // así pide la alta y nunca degrada una mayor.
                val existingFile = SongCoverStore.coverFile(app, songId)
                val hasCover = (existingFile.exists() &&
                    existingFile.length() > 0L) ||
                    !settings.customCovers.first()[songId].isNullOrBlank()
                if (!hasCover) {
                    SongCoverStore.saveFromUrl(
                        app, songId,
                        downloadCoverUrl(
                            thumbnailUrl, DataSaverGate.active(app)
                        ),
                        keepLargerExisting = true
                    )?.let { local ->
                        settings.setCustomCover(songId, local)
                    }
                }
            }
        }
    }

    /**
     * Portada local del álbum descargado como portada propia de la
     * canción: la tarjeta del álbum y la canción la muestran sin
     * conexión aunque MediaStore no la recoja del archivo.
     */
    fun applyDownloadedAlbumCover(songId: Long, file: java.io.File?) {
        if (file == null || !file.exists()) return
        viewModelScope.launch(Dispatchers.IO) {
            settings.setCustomCover(songId, file.absolutePath)
        }
    }

    /**
     * Búsqueda MANUAL de letra (selector del Now Playing):
     * reintenta aunque el vacío/timeout esté guardado, como
     * Auto (destello primero; LRCLIB solo si no hay
     * destello, sin descargarlo si el destello aparece) y
     * al terminar la vista vuelve a Auto. Cada letra
     * obtenida queda guardada en el archivo de su fuente y
     * en la de Auto solo si no degrada la que ya había: una
     * palabra por palabra guardada nunca se pisa con una
     * por línea. Devuelve true si se guardó algo.
     */
    suspend fun searchAndSaveLyrics(
        songId: Long, track: String, artist: String,
        durationMs: Long? = null, album: String? = null,
        wordSyncOnly: Boolean = false
    ): Boolean {
        return try {
            if (!hasInternet()) return false
            val durationSec = durationMs?.takeIf { it > 0 }
                ?.let { (it / 1000).toInt() }
            var savedAny = false
            val onFound: suspend (
                com.aural.player.data.LyricsResult
            ) -> Unit = { found ->
                if (saveFetchedLyric(songId, found)) {
                    savedAny = true
                }
            }
            val result = if (wordSyncOnly) {
                com.aural.player.data.LyricsSearch.searchWordSync(
                    artist, track, album, durationSec,
                    preferredSourceId = null,
                    onFound = onFound
                )
            } else {
                com.aural.player.data.LyricsSearch.search(
                    artist, track, album, durationSec,
                    preferredSourceId = null,
                    onFound = onFound
                )
            }
            if (result == null) {
                settings.markLyricSearchMiss(songId, "auto")
                settings.markLyricSearchMiss(songId, "word")
                return false
            }
            if (!result.wordSync) {
                // Las palabra por palabra se buscaron en este
                // intento y no trajeron: queda guardado.
                settings.markLyricSearchMiss(songId, "word")
            }
            savedAny
        } catch (e: Exception) {
            android.util.Log.e(
                "AuralViewModel",
                "Error guardando letra: ${e.message}"
            )
            false
        }
    }

    /**
     * Escanea el dispositivo buscando archivos .lrc.
     * Devuelve lista de (nombre, ruta).
     */
    suspend fun scanLrcFiles(): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val result = mutableListOf<Pair<String, String>>()
        try {
            val resolver = getApplication<Application>().contentResolver
            val projection = arrayOf(
                android.provider.MediaStore.Files.FileColumns.DISPLAY_NAME,
                android.provider.MediaStore.Files.FileColumns.DATA
            )
            val selection = "${android.provider.MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?"
            val args = arrayOf("%.lrc")
            resolver.query(
                android.provider.MediaStore.Files.getContentUri("external"),
                projection, selection, args, null
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow(
                    android.provider.MediaStore.Files.FileColumns.DISPLAY_NAME)
                val dataIdx = cursor.getColumnIndexOrThrow(
                    android.provider.MediaStore.Files.FileColumns.DATA)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx) ?: continue
                    val path = cursor.getString(dataIdx) ?: continue
                    result.add(name to path)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("AuralViewModel", "Error escaneando .lrc: ${e.message}")
        }
        result.sortedBy { it.first.lowercase() }
    }

    fun addToPlaylist(playlistId: String, songId: Long) {
        viewModelScope.launch {
            settings.addToPlaylist(playlistId, canonicalSongId(songId))
        }
    }

    /** Añade varias canciones a una playlist (selección múltiple). v1.0.7. */
    fun addAllToPlaylist(playlistId: String, songIds: List<Long>) {
        if (songIds.isEmpty()) return
        viewModelScope.launch {
            settings.addAllToPlaylist(
                playlistId,
                songIds.map { canonicalSongId(it) }.distinct()
            )
        }
    }

    /** Marca varias canciones como favoritas (selección múltiple). v1.0.7. */
    fun addFavorites(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        viewModelScope.launch {
            settings.addFavorites(
                songIds.map { canonicalSongId(it) }.distinct()
            )
        }
    }

    /**
     * Agrega una canción recién descargada a la playlist "Descargas", por su
     * ID exacto de MediaStore. Crea la playlist si no existe. La canción se
     * inserta en la biblioteca al instante (insertDownloadedSong): no se
     * espera a que MediaStore la indexe, porque el escaneo la descarta
     * mientras no tenga duración.
     */
    fun addDownloadToPlaylist(
        fileName: String?,
        mediaId: Long,
        result: YTResult,
        tagsEmbedded: Boolean,
        albumName: String = "",
        trackNumber: Int = 0,
        albumCoverUrl: String? = null
    ) {
        if (mediaId <= 0L) return
        viewModelScope.launch {
            var playlistId = playlists.value.firstOrNull { it.name == "Descargas" }?.id
            if (playlistId == null) {
                settings.createPlaylist("Descargas")
                // La tienda deduplica por nombre; esperar a verla en el estado
                var espera = 0
                while (playlistId == null && espera < 10) {
                    kotlinx.coroutines.delay(200)
                    playlistId = playlists.value.firstOrNull { it.name == "Descargas" }?.id
                    espera++
                }
            }
            val destino = playlistId ?: return@launch
            // La canción entra en la biblioteca AL INSTANTE (ver
            // insertDownloadedSong): no se espera al escaneo.
            insertDownloadedSong(
                mediaId, result, tagsEmbedded, albumName, trackNumber,
                albumCoverUrl
            )
            // Registro general: la canción online ya está en el
            // dispositivo (el menú no debe ofrecer descargarla otra vez).
            settings.recordPlaylistDownload(
                "aural:descargas", result.videoId, mediaId
            )
            migrateDownloadedIdentity(result.videoId, mediaId, result)
            addToPlaylist(destino, mediaId)
        }
    }

    /**
     * Inserta una descarga recién terminada en la biblioteca en memoria
     * con su metadata correcta, sin esperar a MediaStore. El insert pone
     * título y artista bien, pero el escáner de Android los reescribe
     * desde el archivo crudo sin tags (título = nombre del archivo,
     * artista desconocido) y los tags correctos solo llegan a la fila en
     * su segunda pasada. Por eso antes la biblioteca mostraba la metadata
     * mal hasta reiniciar o descargar otra. La duración sale del resultado
     * de YouTube; la portada, de la miniatura cuando los tags quedaron
     * incrustados (la miniatura solo cubre el hueco hasta que MediaStore
     * indexe el archivo y su portada). Queda en pendientes para que un
     * rescan temprano no la borre ni la devuelva con la metadata mala.
     */
    private fun insertDownloadedSong(
        mediaId: Long,
        result: YTResult,
        tagsEmbedded: Boolean,
        albumName: String = "",
        trackNumber: Int = 0,
        albumCoverUrl: String? = null
    ) {
        val song = Song(
            id = mediaId,
            title = result.title,
            artist = result.artist,
            album = albumName.ifBlank { result.album ?: "" },
            trackNumber = trackNumber,
            albumId = 0L,
            durationMs = result.durationSec.coerceAtLeast(0L) * 1000L,
            uri = ContentUris.withAppendedId(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId
            ).toString(),
            albumArtUri = null,
            folderPath = "Music/Aural/",
            dateAddedSec = System.currentTimeMillis() / 1000L
        )
        val songs = (_library.value.songs.filter { it.id != mediaId } + song)
            .sortedBy { it.title }
        _library.value = _library.value.copy(songs = songs)
        playback.refreshSongMetadata(song)
        pendingDownloadSongs[mediaId] = song to System.currentTimeMillis()
        // En un álbum manda su portada, no la miniatura del video:
        // la guardada por canción pisaba el arte bueno del álbum.
        val coverForDownload = albumCoverUrl
            ?: result.thumbnailLargeUrl ?: result.thumbnailUrl
            ?: "https://i.ytimg.com/vi/${result.videoId}/hqdefault.jpg"
        // La foto propia se guarda siempre: aunque la incrustación
        // falle, la canción no queda sin foto dentro de Aural.
        // Normalmente ya está guardada: es la misma bajada que
        // se incrustó en el archivo (en un álbum, la única
        // bajada para todas), así que aquí no se re-descarga.
        if (coverForDownload.isNotBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                val app = getApplication<Application>()
                val alreadySaved = SongCoverStore.coverFile(app, mediaId)
                val local = if (alreadySaved.exists() &&
                    alreadySaved.length() > 0L
                ) {
                    android.net.Uri.fromFile(alreadySaved).toString()
                } else {
                    SongCoverStore.saveFromUrl(
                        app, mediaId,
                        downloadCoverUrl(
                            coverForDownload, DataSaverGate.active(app)
                        ),
                        keepLargerExisting = true
                    )
                } ?: run {
                    // Respaldo: la foto incrustada en el archivo
                    // recién descargado, sin depender de la red.
                    val bytes = try {
                        val retriever =
                            android.media.MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(app, android.net.Uri.parse(song.uri))
                            retriever.embeddedPicture
                        } finally {
                            retriever.release()
                        }
                    } catch (e: Exception) {
                        null
                    }
                    bytes?.let {
                        SongCoverStore.saveFromEmbedded(app, mediaId, it)
                    }
                }
                local?.let { settings.setCustomCover(mediaId, it) }
            }
        }
    }

    fun removeFromPlaylist(playlistId: String, songId: Long) {
        viewModelScope.launch {
            // Fuera ambas caras: la playlist pudo guardar la
            // online antes de que existiera la descarga.
            for (face in favoriteFacesOf(songId)) {
                settings.removeFromPlaylist(playlistId, face)
            }
        }
    }

    /**
     * Quita de una playlist con deshacer: captura la
     * posición de cada cara antes de quitarla y la
     * reinserta ahí si Dahel deshace.
     */
    fun removeFromPlaylistWithUndo(
        playlistId: String,
        song: Song
    ) {
        val playlist = playlists.value
            .firstOrNull { it.id == playlistId }
        val positions = favoriteFacesOf(song.id).mapNotNull { face ->
            val index = playlist?.songIds?.indexOf(face) ?: -1
            if (index >= 0) face to index else null
        }
        viewModelScope.launch {
            for (face in favoriteFacesOf(song.id)) {
                settings.removeFromPlaylist(playlistId, face)
            }
            showUndoNotice("Quitada de la lista") {
                viewModelScope.launch {
                    // De menor a mayor índice: cada cara
                    // vuelve a su sitio exacto.
                    for ((face, index) in
                        positions.sortedBy { it.second }) {
                        settings.insertIntoPlaylist(
                            playlistId, face, index
                        )
                    }
                }
            }
        }
    }

    fun moveSongInPlaylist(playlistId: String, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch { settings.moveSongInPlaylist(playlistId, fromIndex, toIndex) }
    }

    /** Guarda el orden completo de una playlist (la UI reordena en local y confirma al soltar). */
    fun setPlaylistOrder(playlistId: String, songIds: List<Long>) {
        viewModelScope.launch {
            settings.setPlaylistSongs(
                playlistId,
                songIds.map { canonicalSongId(it) }.distinct()
            )
        }
    }

    // ------------------- Importar / exportar playlists (.m3u) -------------------

    private fun toastOnMain(context: android.content.Context, msg: String) {
        viewModelScope.launch(Dispatchers.Main) {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    /** Exporta una playlist a un archivo .m3u en la carpeta Descargas. */
    fun exportPlaylist(context: android.content.Context, playlistId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val playlist = playlists.value.firstOrNull { it.id == playlistId }
                ?: return@launch
            val songs = songsOfPlaylist(playlist)
            if (songs.isEmpty() && playlist.unavailable.isEmpty()) {
                toastOnMain(context, "La playlist está vacía")
                return@launch
            }
            try {
                writeM3uToDownloads(
                    context,
                    playlist.name,
                    buildM3u(
                        songs,
                        playlist.name,
                        playlist.unavailable,
                        sourceBySongId(),
                        coverUrl = shareCoverUrl(playlistId, songs),
                        coverLargeUrl = shareCoverUrl(playlistId, songs)
                            ?.let { com.aural.player.data.upscaleCoverUrl(it) }
                    )
                )
                toastOnMain(context, "Playlist exportada a Descargas")
            } catch (e: Exception) {
                android.util.Log.e("AuralViewModel", "Error exportando: ${e.message}")
                toastOnMain(context, "Error al exportar la playlist")
            }
        }
    }

    /** Exporta una playlist online guardada a .m3u en Descargas. */
    fun exportSavedOnlinePlaylist(context: android.content.Context, url: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = savedOnlinePlaylists.value.firstOrNull { it.url == url }
                ?: return@launch
            if (saved.songs.isEmpty()) {
                toastOnMain(context, "La playlist está vacía")
                return@launch
            }
            try {
                writeM3uToDownloads(
                    context, saved.title,
                    com.aural.player.data.buildSavedOnlineM3u(saved)
                )
                toastOnMain(context, "Playlist exportada a Descargas")
            } catch (e: Exception) {
                android.util.Log.e("AuralViewModel", "Error exportando: ${e.message}")
                toastOnMain(context, "Error al exportar la playlist")
            }
        }
    }

    private fun writeM3uToDownloads(
        context: android.content.Context,
        name: String,
        m3u: String
    ) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, "$name.m3u")
            put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = resolver.insert(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
        ) ?: throw IllegalStateException("Sin destino en Descargas")
        resolver.openOutputStream(uri)?.use { out ->
            out.write(m3u.toByteArray())
        }
    }

    /** Normaliza para cruzar títulos/artistas: minúsculas, sin tildes. */
    private fun normalizeForMatch(value: String): String =
        java.text.Normalizer.normalize(
            value.lowercase().trim(),
            java.text.Normalizer.Form.NFD
        ).replace(Regex("\\p{Mn}+"), "").replace(Regex("\\s+"), " ")

    /** Limpia texto importado: sin controles, acotado. */
    private fun cleanImported(value: String): String =
        value.replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
            .trim().take(300)

    /**
     * Cruce fase 1: la canción local que coincide por título + artista
     * normalizados y duración con tolerancia de ±3 s.
     */
    private fun localMatchFor(
        entry: com.aural.player.data.M3uEntry,
        songs: List<Song>
    ): Song? {
        val title = normalizeForMatch(entry.title)
        if (title.isBlank()) return null
        val artist = normalizeForMatch(entry.artist)
        val entryMs = if (entry.durationMs > 0) {
            entry.durationMs
        } else {
            entry.durationSec * 1000L
        }
        return songs
            .filter { song ->
                normalizeForMatch(song.title) == title &&
                    (artist.isBlank() ||
                        normalizeForMatch(song.artist) == artist)
            }
            .filter { song ->
                entryMs <= 0L || song.durationMs <= 0L ||
                    kotlin.math.abs(song.durationMs - entryMs) <= 3000L
            }
            .minByOrNull { song ->
                if (entryMs > 0L && song.durationMs > 0L) {
                    kotlin.math.abs(song.durationMs - entryMs)
                } else {
                    0L
                }
            }
    }

    /**
     * Canción local que puede sonar en vez del stream de una
     * pista Radio/Jam, o null si toca online. Mismo camino que
     * la importación M3U: primero la descargada de Aural
     * (videoId -> mediaId, solo si el archivo sigue en la
     * biblioteca) y, si no, la coincidencia de biblioteca de
     * [localMatchFor] (título y artista normalizados iguales,
     * duración ±3 s), sin cambiar ese criterio. Lee flows ya
     * publicados: seguro desde el hilo del controlador Jam.
     */
    fun localSongForJamTrack(
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long
    ): Song? {
        val allSongs = songsFlow.value
        return downloadedOnlineMedia.value[videoId]
            ?.let { mediaId ->
                allSongs.firstOrNull { it.id == mediaId }
            }
            ?: localMatchFor(
                com.aural.player.data.M3uEntry(
                    artist = artist,
                    title = title,
                    durationMs = durationMs
                ),
                allSongs.filter { it.id > 0L }
            )
    }

    /** Quita una entrada por resolver de una playlist. */
    fun removeUnavailableSong(
        playlistId: String,
        entry: com.aural.player.data.UnavailableSong
    ) {
        viewModelScope.launch {
            val playlist = playlists.value.firstOrNull { it.id == playlistId }
                ?: return@launch
            settings.setPlaylistUnavailable(
                playlistId,
                playlist.unavailable.filterNot {
                    it.position == entry.position &&
                        it.title == entry.title &&
                        it.artist == entry.artist
                }
            )
        }
    }

    /**
     * Tras un escaneo, las entradas por resolver que ya coincidan con
     * la biblioteca pasan a canciones de la playlist, en su sitio.
     */
    private suspend fun resolveUnavailableEntries(songs: List<Song>) {
        val visible = songs.filter { it.id > 0L }
        playlists.value
            .filter { it.unavailable.isNotEmpty() }
            .forEach { playlist ->
                val total = playlist.songIds.size + playlist.unavailable.size
                val unavailableByPos =
                    playlist.unavailable.associateBy { it.position }
                val newIds = mutableListOf<Long>()
                val stillUnavailable =
                    mutableListOf<com.aural.player.data.UnavailableSong>()
                var songIndex = 0
                var changed = false
                for (position in 0 until total) {
                    val entry = unavailableByPos[position]
                    if (entry == null) {
                        playlist.songIds.getOrNull(songIndex)
                            ?.let { newIds += it }
                        songIndex++
                    } else {
                        val match = localMatchFor(
                            com.aural.player.data.M3uEntry(
                                artist = entry.artist,
                                title = entry.title,
                                durationMs = entry.durationMs
                            ),
                            visible
                        )
                        if (match != null) {
                            newIds += match.id
                            changed = true
                        } else {
                            stillUnavailable += entry.copy(
                                position = newIds.size +
                                    stillUnavailable.size
                            )
                        }
                    }
                }
                if (changed) {
                    settings.setPlaylistEntries(
                        playlist.id, newIds, stillUnavailable
                    )
                }
            }
    }

    /**
     * Importa un .m3u como playlist local: lo que ya está en el
     * teléfono suena al instante, lo que trae fuente de YouTube entra
     * en línea y el resto queda por resolver. Nada se descarga solo.
     */
    private val _m3uImportResult = MutableStateFlow<String?>(null)
    /** Resultado visible de importar un .m3u (diálogo, no solo aviso). */
    val m3uImportResult: StateFlow<String?> = _m3uImportResult.asStateFlow()

    fun clearM3uImportResult() {
        _m3uImportResult.value = null
    }

    /** Estado de una canción de la playlist recibida tras el análisis. */
    enum class ImportEntryState { LOCAL, ONLINE, UNRESOLVED }

    data class ImportPreviewEntry(
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long,
        val state: ImportEntryState,
        val localSongId: Long? = null,
        val videoId: String? = null,
        val thumbnailUrl: String? = null
    )

    data class ImportPreview(
        val name: String,
        val coverUrl: String?,
        val entries: List<ImportPreviewEntry>
    )

    private val _m3uImportPreview = MutableStateFlow<ImportPreview?>(null)
    /** Análisis de la playlist recibida, antes de añadirla. */
    val m3uImportPreview: StateFlow<ImportPreview?> =
        _m3uImportPreview.asStateFlow()

    private val _m3uAnalyzing = MutableStateFlow(false)
    /** True mientras se analiza la playlist recibida. */
    val m3uAnalyzing: StateFlow<Boolean> = _m3uAnalyzing.asStateFlow()

    fun cancelM3uImport() {
        _m3uImportPreview.value = null
    }

    /** Aviso al tocar una canción que no está en el dispositivo. */
    sealed interface MissingSongPrompt {
        data class Online(
            val song: Song,
            val queue: List<Song>,
            val index: Int
        ) : MissingSongPrompt

        data class Unresolved(
            val playlistId: String,
            val entry: com.aural.player.data.UnavailableSong
        ) : MissingSongPrompt
    }

    private val _missingSongPrompt =
        MutableStateFlow<MissingSongPrompt?>(null)
    val missingSongPrompt: StateFlow<MissingSongPrompt?> =
        _missingSongPrompt.asStateFlow()

    fun requestOnlineMissingPrompt(
        song: Song,
        queue: List<Song>,
        index: Int
    ) {
        _missingSongPrompt.value =
            MissingSongPrompt.Online(song, queue, index)
    }

    fun requestUnavailablePrompt(
        playlistId: String,
        entry: com.aural.player.data.UnavailableSong
    ) {
        _missingSongPrompt.value =
            MissingSongPrompt.Unresolved(playlistId, entry)
    }

    fun clearMissingSongPrompt() {
        _missingSongPrompt.value = null
    }

    fun importM3u(context: android.content.Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _m3uAnalyzing.value = true
            try {
                val maxBytes = 1024 * 1024
                val bytes = context.contentResolver.openInputStream(uri)
                    ?.use { input ->
                        val buffer = java.io.ByteArrayOutputStream()
                        val chunk = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = input.read(chunk)
                            if (read < 0) break
                            total += read
                            if (total > maxBytes) return@use null
                            buffer.write(chunk, 0, read)
                        }
                        buffer.toByteArray()
                    } ?: run {
                    _m3uImportResult.value =
                        "El archivo es demasiado grande para importarlo"
                    return@launch
                }
                val content = String(bytes, Charsets.UTF_8)
                val m3uFile = parseM3uFile(content)
                val entries = m3uFile.entries
                if (entries.isEmpty()) {
                    _m3uImportResult.value =
                        "No se encontraron canciones en el archivo"
                    return@launch
                }
                if (entries.size > 2000) {
                    _m3uImportResult.value =
                        "El archivo tiene demasiadas canciones para importarlo"
                    return@launch
                }
                // Al abrir el archivo desde fuera, la app puede estar
                // arrancando: se espera a que la biblioteca cargue
                // para casar lo que ya está en el dispositivo.
                withTimeoutOrNull(20_000L) {
                    library.first { !it.isLoading }
                }
                val fileName = try {
                    context.contentResolver.query(
                        uri,
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                        null, null, null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
                } catch (e: Exception) { null }
                    ?.let {
                        when {
                            it.endsWith(".m3u.txt", ignoreCase = true) ->
                                it.dropLast(8)
                            it.endsWith(".m3u", ignoreCase = true) ||
                                it.endsWith(".m3u8", ignoreCase = true) ||
                                it.endsWith(".txt", ignoreCase = true) ->
                                it.substringBeforeLast(".")
                            else -> it
                        }
                    }
                    ?.let { cleanImported(it) }
                    ?.takeIf { it.isNotBlank() }
                // El nombre original viaja dentro del archivo;
                // WhatsApp renombra el adjunto, así que el nombre
                // del archivo solo manda si el archivo no trae título.
                val baseName = m3uFile.title?.let { cleanImported(it) }
                    ?.takeIf { it.isNotBlank() }
                    ?: fileName
                    ?: run {
                        val date = java.text.SimpleDateFormat(
                            "dd/MM", java.util.Locale.getDefault()
                        ).format(java.util.Date())
                        "Importada $date"
                    }
                var playlistName = baseName
                var suffix = 2
                val existingNames = playlists.value.map { it.name }.toSet()
                while (playlistName in existingNames) {
                    playlistName = "$baseName $suffix"
                    suffix++
                }
                val allSongs = visibleSongs()
                val downloaded = downloadedOnlineMedia.value
                val previewEntries = mutableListOf<ImportPreviewEntry>()
                entries.forEach { rawEntry ->
                    val entry = rawEntry.copy(
                        title = cleanImported(rawEntry.title),
                        artist = cleanImported(rawEntry.artist),
                        album = cleanImported(rawEntry.album)
                    )
                    if (entry.title.isBlank()) return@forEach
                    val durationMs = if (entry.durationMs > 0) {
                        entry.durationMs
                    } else {
                        entry.durationSec * 1000L
                    }
                    val videoId = youtubeVideoId(entry.source)
                    val local = videoId?.let { downloaded[it] }
                        ?.let { mediaId ->
                            allSongs.firstOrNull { it.id == mediaId }
                        } ?: localMatchFor(entry, allSongs)
                    when {
                        local != null -> previewEntries += ImportPreviewEntry(
                            title = entry.title,
                            artist = entry.artist,
                            album = entry.album,
                            durationMs = durationMs,
                            state = ImportEntryState.LOCAL,
                            localSongId = local.id
                        )
                        videoId != null -> previewEntries += ImportPreviewEntry(
                            title = entry.title,
                            artist = entry.artist,
                            album = entry.album,
                            durationMs = durationMs,
                            state = ImportEntryState.ONLINE,
                            videoId = videoId,
                            thumbnailUrl = entry.thumbnailUrl
                                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                        )
                        else -> previewEntries += ImportPreviewEntry(
                            title = entry.title,
                            artist = entry.artist,
                            album = entry.album,
                            durationMs = durationMs,
                            state = ImportEntryState.UNRESOLVED
                        )
                    }
                }
                // La imagen de la playlist en alta, no la de
                // una canción: se pide la grande aunque la
                // cabecera traiga la pequeña.
                val coverUrl = (m3uFile.coverLargeUrl ?: m3uFile.coverUrl)
                    ?.let { com.aural.player.data.upscaleCoverUrl(it) }
                _m3uImportPreview.value = ImportPreview(
                    name = playlistName,
                    coverUrl = coverUrl,
                    entries = previewEntries
                )
            } catch (e: Exception) {
                android.util.Log.e("AuralViewModel", "Error importando: ${e.message}")
                _m3uImportResult.value = "Error al importar el archivo"
            } finally {
                _m3uAnalyzing.value = false
            }
        }
    }

    /** Crea la playlist analizada cuando el usuario toca «Añadir». */
    fun confirmM3uImport(context: android.content.Context) {
        val preview = _m3uImportPreview.value ?: return
        _m3uImportPreview.value = null
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val songIds = mutableListOf<Long>()
                val unavailable =
                    mutableListOf<com.aural.player.data.UnavailableSong>()
                var localCount = 0
                var onlineCount = 0
                preview.entries.forEachIndexed { index, entry ->
                    when (entry.state) {
                        ImportEntryState.LOCAL -> {
                            entry.localSongId?.let {
                                songIds += it
                                localCount++
                            }
                        }
                        ImportEntryState.ONLINE -> {
                            val videoId = entry.videoId ?: return@forEachIndexed
                            val thumb = entry.thumbnailUrl
                                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                            val song = registerOnlineSong(
                                com.aural.player.youtube.YTResult(
                                    videoId = videoId,
                                    title = entry.title,
                                    artist = entry.artist,
                                    durationSec = entry.durationMs / 1000L,
                                    thumbnailUrl = thumb,
                                    thumbnailLargeUrl =
                                        com.aural.player.data
                                            .upscaleCoverUrl(thumb),
                                    album = entry.album
                                        .takeIf { it.isNotBlank() }
                                )
                            )
                            songIds += song.id
                            onlineCount++
                        }
                        ImportEntryState.UNRESOLVED -> unavailable +=
                            com.aural.player.data.UnavailableSong(
                                title = entry.title,
                                artist = entry.artist,
                                album = entry.album,
                                durationMs = entry.durationMs,
                                position = index
                            )
                    }
                }
                var playlistName = preview.name
                var suffix = 2
                val existingNames = playlists.value.map { it.name }.toSet()
                while (playlistName in existingNames) {
                    playlistName = "${preview.name} $suffix"
                    suffix++
                }
                val newId = settings.createPlaylist(playlistName)
                settings.setPlaylistEntries(newId, songIds, unavailable)
                // La dirección original de la foto queda guardada
                // para que la playlist la lleve al compartirla.
                preview.coverUrl?.takeIf { it.isNotBlank() }?.let {
                    settings.setPlaylistCoverUrl(newId, it)
                }
                // La foto de la playlist, si el archivo la trae, se
                // guarda como foto de la playlist local.
                val coverUrl = preview.coverUrl
                if (!coverUrl.isNullOrBlank()) {
                    val coverFile = java.io.File(
                        java.io.File(context.filesDir, "playlist_covers"),
                        "$newId.jpg"
                    )
                    if (downloadArtTo(coverFile, coverUrl)) {
                        settings.setPlaylistCover(
                            newId,
                            android.net.Uri.fromFile(coverFile).toString()
                        )
                    }
                }
                _m3uImportResult.value =
                    "Playlist «$playlistName» añadida: " +
                        "$localCount en tu dispositivo, " +
                        "$onlineCount en línea" +
                        if (unavailable.isNotEmpty()) {
                            " y ${unavailable.size} por resolver"
                        } else {
                            ""
                        }
            } catch (e: Exception) {
                android.util.Log.e("AuralViewModel", "Error añadiendo: ${e.message}")
                _m3uImportResult.value = "Error al importar el archivo"
            }
        }
    }

    private val resolvingPlaylists = mutableSetOf<String>()

    /**
     * Resuelve en segundo plano las entradas por resolver: busca el
     * enlace sin descargar nada. Si el candidato casa por título y
     * duración, la entrada pasa a canción en línea; si no, el
     * candidato queda guardado para confirmarlo al tocarla.
     */
    fun resolveUnavailableCandidates(
        youTubeManager: com.aural.player.youtube.YouTubeManager?,
        playlistId: String
    ) {
        if (youTubeManager == null) return
        if (!resolvingPlaylists.add(playlistId)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                resolveUnavailableCandidatesNow(youTubeManager, playlistId)
            } finally {
                resolvingPlaylists.remove(playlistId)
            }
        }
    }

    private suspend fun resolveUnavailableCandidatesNow(
        youTubeManager: com.aural.player.youtube.YouTubeManager,
        playlistId: String
    ) {
        val playlist = playlists.value.firstOrNull { it.id == playlistId }
            ?: return
        val pending = playlist.unavailable.filter {
            it.candidateVideoId == null
        }
        if (pending.isEmpty()) return
        // Posiciones totales: canciones y por resolver comparten orden.
        val total = playlist.songIds.size + playlist.unavailable.size
        val unavailableByPos = playlist.unavailable.associateBy { it.position }
        val newIds = mutableListOf<Long>()
        val stillUnavailable =
            mutableListOf<com.aural.player.data.UnavailableSong>()
        var songIndex = 0
        var changed = false
        for (position in 0 until total) {
            val entry = unavailableByPos[position]
            if (entry == null) {
                playlist.songIds.getOrNull(songIndex)?.let { newIds += it }
                songIndex++
                continue
            }
            if (entry.candidateVideoId != null) {
                stillUnavailable += entry.copy(
                    position = newIds.size + stillUnavailable.size
                )
                continue
            }
            val query = listOf(entry.artist, entry.title)
                .filter { it.isNotBlank() }
                .joinToString(" ")
            val results = try {
                com.aural.player.youtube.InnerTubeSearch.searchSongs(query)
            } catch (e: Exception) {
                emptyList()
            }
            val entryTitle = normalizeForMatch(entry.title)
            val confident = results.firstOrNull { result ->
                val resultTitle = normalizeForMatch(result.title)
                val titleOk = resultTitle == entryTitle ||
                    resultTitle.contains(entryTitle) ||
                    entryTitle.contains(resultTitle)
                val durationOk = entry.durationMs <= 0L ||
                    result.durationSec <= 0L ||
                    kotlin.math.abs(
                        result.durationSec * 1000L - entry.durationMs
                    ) <= 3000L
                titleOk && durationOk
            }
            if (confident != null) {
                val song = registerOnlineSong(confident)
                newIds += song.id
                changed = true
            } else {
                val candidate = results.firstOrNull()
                stillUnavailable += entry.copy(
                    position = newIds.size + stillUnavailable.size,
                    candidateVideoId = candidate?.videoId,
                    candidateTitle = candidate?.title,
                    candidateArtist = candidate?.artist,
                    candidateDurationSec = candidate?.durationSec ?: 0L,
                    candidateThumbnailUrl = candidate?.thumbnailUrl
                )
                if (candidate != null) changed = true
            }
        }
        if (changed) {
            settings.setPlaylistEntries(playlistId, newIds, stillUnavailable)
        }
    }

    /** Sustituye una entrada por resolver por su canción en línea. */
    private suspend fun replaceUnavailableWithSong(
        playlistId: String,
        entry: com.aural.player.data.UnavailableSong,
        songId: Long
    ) {
        val playlist = playlists.value.firstOrNull { it.id == playlistId }
            ?: return
        val total = playlist.songIds.size + playlist.unavailable.size
        val unavailableByPos = playlist.unavailable.associateBy { it.position }
        val newIds = mutableListOf<Long>()
        val stillUnavailable =
            mutableListOf<com.aural.player.data.UnavailableSong>()
        var songIndex = 0
        for (position in 0 until total) {
            val current = unavailableByPos[position]
            if (current == null) {
                playlist.songIds.getOrNull(songIndex)?.let { newIds += it }
                songIndex++
            } else if (
                current.position == entry.position &&
                current.title == entry.title &&
                current.artist == entry.artist
            ) {
                newIds += songId
            } else {
                stillUnavailable += current.copy(
                    position = newIds.size + stillUnavailable.size
                )
            }
        }
        settings.setPlaylistEntries(playlistId, newIds, stillUnavailable)
    }

    /** Descarga una canción en línea y la deja en la biblioteca. */
    fun downloadMissingOnlineSong(
        youTubeManager: com.aural.player.youtube.YouTubeManager?,
        result: com.aural.player.youtube.YTResult,
        quality: String? = null
    ) {
        if (youTubeManager == null) return
        youTubeManager.download(
            result, qualityOverride = quality
        ) { fileName, mediaId, tagsEmbedded, effectiveAlbum ->
            if (fileName != null) {
                val effectiveResult = if (
                    !effectiveAlbum.isNullOrBlank()
                ) {
                    result.copy(album = effectiveAlbum)
                } else {
                    result
                }
                addDownloadToPlaylist(
                    fileName, mediaId, effectiveResult, tagsEmbedded
                )
                if (!tagsEmbedded) {
                    applyYouTubeMetadataFallback(
                        mediaId, result.title, result.artist,
                        result.thumbnailUrl,
                        effectiveAlbum ?: result.album ?: ""
                    )
                }
                toastOnMain(getApplication<Application>(), "Canción descargada")
            }
        }
    }

    /**
     * Acepta el candidato de una entrada por resolver: entra como
     * canción en línea y, según la elección, se descarga o suena.
     */
    fun acceptUnavailableCandidate(
        youTubeManager: com.aural.player.youtube.YouTubeManager?,
        playlistId: String,
        entry: com.aural.player.data.UnavailableSong,
        download: Boolean,
        quality: String? = null
    ) {
        val videoId = entry.candidateVideoId ?: return
        clearMissingSongPrompt()
        viewModelScope.launch {
            val result = com.aural.player.youtube.YTResult(
                videoId = videoId,
                title = entry.candidateTitle ?: entry.title,
                artist = entry.candidateArtist ?: entry.artist,
                durationSec = entry.candidateDurationSec,
                thumbnailUrl = entry.candidateThumbnailUrl
                    ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                thumbnailLargeUrl = com.aural.player.data.upscaleCoverUrl(
                    entry.candidateThumbnailUrl
                        ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                )
            )
            val song = registerOnlineSong(result)
            replaceUnavailableWithSong(playlistId, entry, song.id)
            if (download) {
                downloadMissingOnlineSong(youTubeManager, result, quality)
            } else {
                playSongs(listOf(song), 0)
            }
        }
    }

    /** Descarga de lo que falta, esperando confirmación con tamaño. */
    data class MissingDownloadConfirm(
        val playlistId: String,
        val title: String,
        val results: List<com.aural.player.youtube.YTResult>
    )

    private val _missingDownloadConfirm =
        MutableStateFlow<MissingDownloadConfirm?>(null)
    val missingDownloadConfirm: StateFlow<MissingDownloadConfirm?> =
        _missingDownloadConfirm.asStateFlow()

    fun cancelMissingDownload() {
        _missingDownloadConfirm.value = null
    }

    /**
     * Prepara la descarga de lo que falta: resuelve enlaces y
     * pide confirmación con la cantidad y el tamaño estimado,
     * igual que en álbumes y playlists online.
     */
    fun requestMissingDownload(
        youTubeManager: com.aural.player.youtube.YouTubeManager?,
        playlistId: String
    ) {
        if (youTubeManager == null) return
        viewModelScope.launch(Dispatchers.IO) {
            resolveUnavailableCandidatesNow(youTubeManager, playlistId)
            val playlist = playlists.value.firstOrNull { it.id == playlistId }
                ?: return@launch
            val downloaded = downloadedOnlineMedia.value
            val results = songsOfPlaylist(playlist)
                .filter { song ->
                    song.isOnline &&
                        downloaded[song.onlineVideoId] == null
                }
                .mapNotNull { song ->
                    val videoId = song.onlineVideoId ?: return@mapNotNull null
                    com.aural.player.youtube.YTResult(
                        videoId = videoId,
                        title = song.title,
                        artist = song.artist,
                        durationSec = song.durationMs / 1000L,
                        thumbnailUrl = song.albumArtUri,
                        thumbnailLargeUrl = song.albumArtLargeUri,
                        album = song.album.takeIf { it.isNotBlank() }
                    )
                }
            if (results.isEmpty()) {
                toastOnMain(
                    getApplication<Application>(),
                    "No hay canciones por descargar"
                )
                return@launch
            }
            _missingDownloadConfirm.value = MissingDownloadConfirm(
                playlistId = playlistId,
                title = playlist.name,
                results = results
            )
        }
    }

    /** Descarga en cola, una detrás de otra, lo confirmado. */
    fun confirmMissingDownload(
        youTubeManager: com.aural.player.youtube.YouTubeManager?,
        quality: String? = null
    ) {
        val confirm = _missingDownloadConfirm.value ?: return
        _missingDownloadConfirm.value = null
        if (youTubeManager == null) return
        youTubeManager.downloadCollection(
            key = "local-playlist:${confirm.playlistId}",
            title = confirm.title,
            results = confirm.results,
            kind = com.aural.player.youtube.OnlineCollectionKind.PLAYLIST,
            alreadyDownloaded = downloadedOnlineMedia.value.keys,
            quality = quality,
            onCollectionComplete = { rescan() }
        ) { result, fileName, mediaId, tagsEmbedded ->
            if (fileName != null) {
                addDownloadToPlaylist(
                    fileName, mediaId, result, tagsEmbedded
                )
                if (!tagsEmbedded) {
                    applyYouTubeMetadataFallback(
                        mediaId, result.title, result.artist,
                        result.thumbnailUrl,
                        result.album ?: ""
                    )
                }
            }
        }
    }

    /**
     * Reanuda desde el centro de descargas un trabajo de colección
     * interrumpido, con el mismo guardado por canción que al
     * empezarlo (playlist Descargas, metadata, registro de la
     * colección y portada del álbum).
     */
    fun resumeCollectionDownload(
        youTubeManager: com.aural.player.youtube.YouTubeManager,
        key: String
    ) {
        val info = youTubeManager.collectionDownloads.value[key] ?: return
        val results = youTubeManager.collectionResults(key)
        youTubeManager.resumeCollection(
            key,
            onCollectionComplete = { rescan() }
        ) { result, fileName, mediaId, tagsEmbedded ->
            if (fileName != null) {
                val isAlbum = info.kind ==
                    com.aural.player.youtube.OnlineCollectionKind.ALBUM
                addDownloadToPlaylist(
                    fileName, mediaId, result, tagsEmbedded,
                    albumName = if (isAlbum) info.title else "",
                    trackNumber = if (isAlbum) {
                        results.indexOfFirst {
                            it.videoId == result.videoId
                        } + 1
                    } else 0,
                    albumCoverUrl = if (isAlbum) info.coverUrl else null
                )
                if (!tagsEmbedded) {
                    applyYouTubeMetadataFallback(
                        mediaId, result.title, result.artist,
                        if (isAlbum) null else result.thumbnailUrl,
                        if (isAlbum) info.title else result.album ?: ""
                    )
                }
                if (isAlbum) {
                    applyDownloadedAlbumCover(
                        mediaId, youTubeManager.albumArtFile(key)
                    )
                }
                if (!key.startsWith("local-playlist:")) {
                    recordPlaylistDownload(key, result.videoId, mediaId)
                }
            }
        }
    }

    /** Fuentes de YouTube por mediaId, para exportar/compartir. */
    private fun sourceBySongId(): Map<Long, String> =
        downloadedOnlineMedia.value.entries.associate { (videoId, mediaId) ->
            mediaId to "aural-online://track/$videoId"
        }

    /** Foto de la playlist si es un enlace (una local no viaja en el .m3u). */
    private fun remotePlaylistCover(playlistId: String): String? =
        playlistCovers.value[playlistId]
            ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }

    /**
     * Enlace de la foto para compartir: la dirección original
     * guardada; si no hay, la de la primera canción en línea.
     */
    private fun shareCoverUrl(playlistId: String, songs: List<Song>): String? =
        playlistCoverUrls.value[playlistId]?.takeIf { it.isNotBlank() }
            ?: remotePlaylistCover(playlistId)
            ?: songs.firstNotNullOfOrNull { song ->
                song.onlineVideoId?.let {
                    "https://i.ytimg.com/vi/$it/hqdefault.jpg"
                } ?: song.albumArtLargeUri?.takeIf {
                    it.startsWith("https://")
                } ?: song.albumArtUri?.takeIf {
                    it.startsWith("https://")
                }
            }

    /** Comparte una playlist local como archivo .m3u en el mismo gesto. */
    fun sharePlaylist(context: android.content.Context, playlistId: String) {
        val playlist = playlists.value.firstOrNull { it.id == playlistId }
            ?: return
        if (
            songsOfPlaylist(playlist).isEmpty() &&
            playlist.unavailable.isEmpty()
        ) {
            toastOnMain(context, "La playlist está vacía")
            return
        }
        if (!shareWarningSeen.value) {
            _pendingShare.value = PendingShare.Local(playlistId)
            return
        }
        doSharePlaylist(context, playlistId)
    }

    private fun doSharePlaylist(context: android.content.Context, playlistId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val playlist = playlists.value.firstOrNull { it.id == playlistId }
                ?: return@launch
            val songs = songsOfPlaylist(playlist)
            if (songs.isEmpty() && playlist.unavailable.isEmpty()) {
                toastOnMain(context, "La playlist está vacía")
                return@launch
            }
            shareM3u(
                context,
                playlist.name,
                buildM3u(
                    songs,
                    playlist.name,
                    playlist.unavailable,
                    sourceBySongId(),
                    coverUrl = shareCoverUrl(playlistId, songs),
                    coverLargeUrl = shareCoverUrl(playlistId, songs)
                        ?.let { com.aural.player.data.upscaleCoverUrl(it) }
                )
            )
        }
    }

    /** Comparte una playlist online guardada como archivo .m3u. */
    fun shareSavedOnlinePlaylist(context: android.content.Context, url: String) {
        val saved = savedOnlinePlaylists.value.firstOrNull { it.url == url }
            ?: return
        if (saved.songs.isEmpty()) {
            toastOnMain(context, "La playlist está vacía")
            return
        }
        if (!shareWarningSeen.value) {
            _pendingShare.value = PendingShare.Saved(url)
            return
        }
        doShareSavedOnlinePlaylist(context, url)
    }

    private fun doShareSavedOnlinePlaylist(context: android.content.Context, url: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = savedOnlinePlaylists.value.firstOrNull { it.url == url }
                ?: return@launch
            if (saved.songs.isEmpty()) {
                toastOnMain(context, "La playlist está vacía")
                return@launch
            }
            shareM3u(
                context,
                saved.title,
                com.aural.player.data.buildSavedOnlineM3u(saved)
            )
        }
    }

    private suspend fun shareM3u(
        context: android.content.Context,
        name: String,
        m3u: String
    ) {
        try {
            val dir = java.io.File(context.cacheDir, "shared_playlists")
            dir.mkdirs()
            val safeName = name.replace(Regex("[^A-Za-z0-9 _-]"), "_")
                .trim().ifBlank { "playlist" }
            val file = java.io.File(dir, "$safeName.m3u")
            file.writeText(m3u)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            withContext(Dispatchers.Main) {
                val intent = android.content.Intent(
                    android.content.Intent.ACTION_SEND
                ).apply {
                    // Documento, no audio; el proveedor también
                    // lo anuncia así (AuralFileProvider).
                    type = "application/octet-stream"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                context.startActivity(
                    android.content.Intent.createChooser(
                        intent, "Compartir playlist"
                    )
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("AuralViewModel", "Error compartiendo: ${e.message}")
            toastOnMain(context, "Error al compartir la playlist")
        }
    }

    // ------------------- Búsqueda por audio -------------------

    private val _showAudioSearch = MutableStateFlow(false)
    val showAudioSearch: StateFlow<Boolean> = _showAudioSearch.asStateFlow()

    fun openAudioSearch() {
        playback.pauseForOwnMic()
        _showAudioSearch.value = true
    }
    fun closeAudioSearch() {
        _showAudioSearch.value = false
        playback.resumeAfterOwnMic()
    }

    /** Punto 11: archivo de audio abierto con Aural desde otra app.
     *  Suena directo con el permiso temporal del Uri, sin copiarlo ni
     *  importarlo a la biblioteca. */
    fun playExternalAudioFile(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            var name: String? = null
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                    null, null, null
                )?.use { c ->
                    if (c.moveToFirst()) name = c.getString(0)
                }
            }
            var title: String? = null
            var artist: String? = null
            var album: String? = null
            var durationMs = 0L
            runCatching {
                val r = android.media.MediaMetadataRetriever()
                r.setDataSource(context, uri)
                title = r.extractMetadata(
                    android.media.MediaMetadataRetriever.METADATA_KEY_TITLE
                )
                artist = r.extractMetadata(
                    android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST
                )
                album = r.extractMetadata(
                    android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM
                )
                durationMs = r.extractMetadata(
                    android.media.MediaMetadataRetriever.METADATA_KEY_DURATION
                )?.toLongOrNull() ?: 0L
                r.release()
            }
            val fallbackTitle = (name ?: uri.lastPathSegment ?: "Audio")
                .substringBeforeLast('.')
            val song = Song(
                id = -9_000_000_000L - (uri.toString().hashCode().toLong() and 0xFFFFFFFL),
                title = title?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                artist = artist?.takeIf { it.isNotBlank() } ?: "",
                album = album ?: "",
                albumId = 0L,
                durationMs = durationMs,
                uri = uri.toString(),
                albumArtUri = null
            )
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                playSongs(listOf(song), 0)
            }
        }
    }

    /**
     * Solicitud pendiente de buscar en YouTube (viene del reconocimiento
     * por audio). LibraryScreen la consume y abre la pestaña Descargas.
     */
    private val _audioSearchRequest = MutableStateFlow<String?>(null)
    val audioSearchRequest: StateFlow<String?> = _audioSearchRequest.asStateFlow()

    fun requestYouTubeSearch(query: String) { _audioSearchRequest.value = query }
    fun consumeAudioSearchRequest() { _audioSearchRequest.value = null }

    // ---- Temporizador de suspensión ----
    private var sleepTimerJob: kotlinx.coroutines.Job? = null
    private val _sleepTimerMinutes = MutableStateFlow<Int?>(null)
    val sleepTimerMinutes: StateFlow<Int?> = _sleepTimerMinutes.asStateFlow()

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        playback.setStopMode(null)
        _sleepTimerMinutes.value = minutes
        sleepTimerJob = viewModelScope.launch {
            kotlinx.coroutines.delay(minutes * 60_000L)
            if (radioJam.state.value.inRoom) {
                // En sesión el temporizador pausa solo en
                // este teléfono, nunca difunde a la sala,
                // mande quien mande.
                radioJam.pauseLocallyForSleepTimer()
            } else if (playerState.value.isPlaying ||
                playback.playWhenReady()
            ) {
                playback.togglePlayPause()
            }
            _sleepTimerMinutes.value = null
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerMinutes.value = null
        playback.setStopMode(null)
    }

    /** Parada al terminar la canción o la lista (cancela el temporizador por minutos). */
    fun setStopMode(mode: StopMode?) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerMinutes.value = null
        playback.setStopMode(mode)
    }

    // ---- Despertador ----

    /** Guarda la alarma y la programa (o la cancela si quedó desactivada). */
    fun saveAlarm(config: AlarmConfig) {
        viewModelScope.launch {
            settings.setAlarm(config)
            if (config.enabled) {
                AlarmScheduler.schedule(auralApp, config)
            } else {
                AlarmScheduler.cancel(auralApp)
            }
        }
    }

    // ---- Tu Top 10 ----

    /** Estadísticas del periodo elegido (pantalla Estadísticas). */
    private val _statistics = MutableStateFlow<
        com.aural.player.shared.ListeningStats?>(null)
    val statistics: StateFlow<com.aural.player.shared.ListeningStats?> =
        _statistics.asStateFlow()
    private val _statsPeriod = MutableStateFlow(
        com.aural.player.shared.StatsPeriod.MONTH)
    val statsPeriod: StateFlow<com.aural.player.shared.StatsPeriod> =
        _statsPeriod.asStateFlow()

    fun refreshStatistics(
        period: com.aural.player.shared.StatsPeriod = _statsPeriod.value
    ) {
        _statsPeriod.value = period
        _statistics.value = null
        viewModelScope.launch {
            // Metadatos actuales de la biblioteca: renombrar una
            // canción/álbum fuera se refleja en la tabla sin
            // perder su estadística.
            val metadata = libraryById().mapValues { (_, song) ->
                com.aural.player.shared.StatMetadata(
                    title = song.title,
                    artist = song.artist,
                    album = song.album
                )
            }
            _statistics.value =
                playHistory.getStatistics(period, metadata)
        }
    }

    /** Canción de una fila de Estadísticas (local visible u online). */
    fun statSong(songId: Long?): Song? =
        songId?.let { libraryById()[it] }

    /** Tocar una canción de Estadísticas la reproduce. */
    fun playStatSong(songId: Long) {
        val song = libraryById()[songId] ?: return
        if (song.isOnline) playOnlineSongs(listOf(song), 0)
        else playSongs(listOf(song), 0)
    }

    /** ¿El artista tiene canciones locales visibles? */
    fun hasLocalArtist(name: String): Boolean =
        visibleSongs().any { song ->
            // Mismo criterio que el detalle de artista: el tag
            // exacto de la rejilla o un participante del split.
            song.artist.equals(name, ignoreCase = true) ||
                com.aural.player.shared.splitArtistNames(song.artist)
                    .any { it.equals(name, ignoreCase = true) }
        }

    /** Recarga las 10 canciones más escuchadas. */
    fun refreshTopSongs() {
        viewModelScope.launch {
            // Cruzado contra las visibles: lo oculto no se enseña.
            val visibleIds = visibleSongs().map { it.id }.toSet() +
                onlineSongs.value.keys
            _topSongs.value = playHistory.getTopSongs()
                .filter { it.songId in visibleIds }
        }
    }

    /** Recarga los 5 artistas más escuchados. */
    fun refreshTopArtists() {
        viewModelScope.launch {
            // Artistas con escucha visible: locales visibles u
            // online registrados. El origen manda al tocar: si
            // su canción más escuchada es online, abre su
            // sección online; si es local, la local.
            val visible = visibleSongs()
            val visibleArtists = visible
                .flatMap {
                    com.aural.player.shared.splitArtistNames(it.artist)
                }
                .map { it.lowercase() }.toSet()
            val localIds = visible.map { it.id }.toSet()
            val onlineIds = onlineSongs.value.keys
            _topArtists.value = playHistory.getTopArtists()
                .filter {
                    it.name.lowercase() in visibleArtists ||
                        it.topSongId in onlineIds
                }
                .map {
                    it.copy(
                        online = it.topSongId in onlineIds &&
                            it.topSongId !in localIds
                    )
                }
        }
    }

    /** Las 10 últimas canciones que sonaron (para "Escuchadas recientemente" del Inicio). */
    private val _recentSongs = MutableStateFlow<List<Song>>(emptyList())
    val recentSongs: StateFlow<List<Song>> = _recentSongs.asStateFlow()

    /** Recarga las canciones recientes: del historial a la biblioteca (las que ya no existen, fuera). */
    fun refreshRecentSongs() {
        viewModelScope.launch {
            // Sin repetidas: la fila de recientes usa el id como
            // clave y un duplicado crashearía al hacer scroll.
            val ids = playHistory.getRecentSongs().map { it.songId }.distinct()
            // Locales visibles + online registradas (lo oculto
            // sigue fuera: libraryById ya lo filtra).
            val byId = libraryById()
            // Dos ids del historial (online y local) pueden resolver
            // a la misma canción descargada: sin repetidas por id
            // resuelto, la fila de recientes crasheaba por clave
            // duplicada.
            _recentSongs.value = ids.mapNotNull { byId[it] }
                .distinctBy { it.id }
        }
    }

    /** Estadísticas de escucha de los últimos 7 días (para "Tu semana en Aural"). */
    private val _weekStats = MutableStateFlow(WeekStats())
    val weekStats: StateFlow<WeekStats> = _weekStats.asStateFlow()

    /** Racha de escucha y su récord (tarjeta de Inicio). */
    data class StreakUiState(
        val current: Int = 0,
        val record: Int = 0,
        val listenedToday: Boolean = false,
        val last7Days: List<Boolean> = emptyList()
    )

    private val _streak = MutableStateFlow(StreakUiState())
    val streak: StateFlow<StreakUiState> = _streak.asStateFlow()

    val remindersEnabled: StateFlow<Boolean> =
        settings.remindersEnabled.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            true
        )

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settings.setRemindersEnabled(enabled)
            val app = getApplication<Application>()
            if (enabled) {
                com.aural.player.data.CompanionReminders.scheduleNext(app)
            } else {
                com.aural.player.data.CompanionReminders.cancel(app)
            }
        }
    }

    /** Al abrir la app: marca apertura y reprograma recordatorios. */
    fun onAppOpened() {
        viewModelScope.launch {
            settings.markAppOpened()
            if (settings.remindersEnabled.first()) {
                com.aural.player.data.CompanionReminders
                    .scheduleNext(getApplication<Application>())
            }
        }
    }

    private fun refreshStreak() {
        viewModelScope.launch {
            val info = playHistory.getStreakInfo()
            val (current, record) = settings.updateStreakAnchor(info)
            _streak.value = StreakUiState(
                current = current,
                record = record,
                listenedToday = info.listenedToday,
                last7Days = info.last7Days
            )
        }
    }

    /** Recarga las estadísticas de la semana. */
    fun refreshWeekStats() {
        refreshStreak()
        viewModelScope.launch {
            // La más escuchada se cruza contra las visibles.
            val visibleIds = visibleSongs().map { it.id }.toSet()
            val stats = playHistory.getWeekStats()
            _weekStats.value = stats.copy(
                topSongs = stats.topSongs.filter { it.songId in visibleIds }
            )
        }
    }

    /** Reproduce toda la biblioteca mezclada. Acción explícita de
     *  aleatorio: el modo queda activado y el icono lo muestra
     *  (antes se barajaba la lista con el modo apagado). */
    fun playAllShuffled() {
        val songs = visibleSongs()
        if (songs.isEmpty()) return
        playback.playQueue(songs.shuffled(), 0, true)
    }

    // ---- Perfil (foto, nombre y cumpleaños) ----

    /** Guarda nombre y cumpleaños (birthdayMd null = sin fecha). */
    fun saveUserProfile(name: String, birthdayMd: String?) {
        viewModelScope.launch { settings.setUserProfile(name, birthdayMd) }
    }

    /** Guarda la foto de perfil ya recortada (URI local). */
    fun setProfilePhoto(photoUri: String) {
        viewModelScope.launch { settings.setProfilePhoto(photoUri) }
    }

    /** Quita la foto de perfil (y su archivo local). */
    fun clearProfilePhoto() {
        viewModelScope.launch { settings.clearProfilePhoto() }
    }

    /** Marca la tarjeta de bienvenida como vista. */
    fun setProfileAsked() {
        viewModelScope.launch { settings.setProfileAsked() }
    }

    /** Borra nombre, cumpleaños y foto del teléfono. */
    fun clearUserProfile() {
        viewModelScope.launch { settings.clearUserProfile() }
    }

    /** Marca el día en que se mostró el modal de cumpleaños. */
    fun markBirthdayShown(dateKey: String) {
        viewModelScope.launch { settings.setBirthdayShown(dateKey) }
    }

    // ---- Novedades ----

    /** Marca una función nueva como vista (su puntito desaparece). */
    fun markFeatureSeen(key: String) {
        viewModelScope.launch { settings.markFeatureSeen(key) }
    }

    /** Guarda la versión de las novedades mostradas. */
    fun setLastNewsVersion(version: String) {
        viewModelScope.launch { settings.setLastNewsVersion(version) }
    }

    // ---- Respaldo ----

    /** Biblioteca actual para el respaldo (tags originales); re-escanea si aún no cargó. */
    private suspend fun currentSongsForBackup(): List<Song> {
        val loaded = songsFlow.value
        return loaded.ifEmpty { repository.scanSongs() }
    }

    /** Exporta el respaldo como JSON v2 (lo escribe quien llama). */
    suspend fun exportBackupJson(): String {
        val history = playHistory.readRawJson().ifBlank { null }
        return settings.exportBackupJson(currentSongsForBackup(), history)
    }

    /** Importa un respaldo v1 o v2; false si el JSON no es válido. */
    suspend fun importBackupJson(json: String): Boolean {
        val result = settings.importBackupJson(json, currentSongsForBackup())
        if (result.ok) {
            result.historyJson?.let { playHistory.writeRawJson(it) }
            // Si el respaldo traía una alarma, hay que reprogramarla.
            val config = settings.alarm.first()
            if (config != null && config.enabled) {
                AlarmScheduler.schedule(auralApp, config)
            } else {
                AlarmScheduler.cancel(auralApp)
            }
        }
        return result.ok
    }
}
