// Shell PC de AuralPlayer: híbrido Tauon + Elisa con identidad
// Aural. Sidebar colapsable, centro ancho, panel derecho Ahora
// suena (cola/letra/info) y transporte inferior fijo. La
// biblioteca y el Now Playing reutilizan lo compartido; Android
// no se toca.
package com.aural.player.shared

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Pestañas de la biblioteca en el orden exacto del móvil
 * (defaultTabOrder): Inicio, Canciones, Artistas, Álbumes,
 * Playlists, Emisoras, Podcasts, Descargas, Carpetas.
 * Emisoras y Podcasts existen como base espejo con estado
 * honesto hasta conectar su motor en PC (bloques siguientes).
 */
private enum class LibraryTab(val label: String) {
    HOME("Inicio"),
    SONGS("Canciones"),
    ARTISTS("Artistas"),
    ALBUMS("Álbumes"),
    PLAYLISTS("Playlists"),
    RADIO("Emisoras"),
    PODCASTS("Podcasts"),
    DOWNLOADS("Descargas"),
    FOLDERS("Carpetas")
}

/** Vista detallada dentro de una pestaña. */
private sealed interface Drill {
    data class Album(val key: String, val title: String, val subtitle: String) : Drill
    data class Artist(val name: String) : Drill
    data class PlaylistDetail(val id: String) : Drill
    data object Favorites : Drill
    data object Recent : Drill
    data object Daily : Drill
}

/** Pantalla superpuesta abierta desde el menú ⋮. */
private enum class Overlay { THEMES, TOP10, DONATE, CONTACT, SETTINGS, RADIO_JAM }

/**
 * Puente Jam de PC (bloque 4): mismo método del teléfono
 * adaptado a PC. Local primero si la pista está en la
 * biblioteca (cero datos); si no, stream resuelto con
 * headers de navegador Windows y ahorro. Sin crossfade
 * en sesión: el avance es corte seco, como en el móvil.
 */
private class DesktopJamBridge(
    private val actions: PlayerActions
) : JamPlaybackBridge {
    override val canPlayOnline: Boolean = true
    override suspend fun playTracks(
        tracks: List<JamTrack>, startIndex: Int,
        positionMs: Long, playing: Boolean
    ) {
        actions.playOnlineQueue(tracks.map {
            OnlineTrack(it.id, it.title, it.artist, it.coverUrl,
                it.durationMs, it.streamUrl)
        }, startIndex, positionMs, playing)
    }
    override suspend fun replaceUpcoming(tracks: List<JamTrack>) {
        actions.replaceOnlineUpcoming(tracks.map {
            OnlineTrack(it.id, it.title, it.artist, it.coverUrl,
                it.durationMs, it.streamUrl)
        })
    }
    override fun setPlaying(playing: Boolean) = actions.setOnlinePlaying(playing)
    override fun seekTo(positionMs: Long) = actions.seekOnlineMs(positionMs)
    override fun setSyncSpeed(speed: Float) = actions.setSyncSpeed(speed)
    override fun currentVideoId(): String? = actions.onlineCurrentId()
    override fun currentPositionMs(): Long = actions.onlinePositionMs()
    override fun isPlaying(): Boolean = actions.onlineIsPlaying()
    override fun isBuffering(): Boolean = actions.onlineIsBuffering()
    override fun bufferedPositionMs(): Long = actions.onlineBufferedMs()
    override fun failedVideoId(): String? = actions.onlineFailedId()
}

private data class AlbumGroup(
    val key: String,
    val title: String,
    val artist: String,
    val songs: List<Song>
)

@Composable
fun App(
    state: PlaybackState,
    actions: PlayerActions,
    versionName: String = "1.2.16",
    // Señal de la isla flotante: cada incremento abre la pestaña Descargas.
    openDownloadsSignal: StateFlow<Int>? = null
) {
    AuralTheme(theme = state.theme) {
        val scheme = MaterialTheme.colorScheme
        val scope = rememberCoroutineScope()
        var tab by remember { mutableStateOf(LibraryTab.HOME) }
        var drill by remember { mutableStateOf<Drill?>(null) }
        // Sección de detalle PC (mood/Porque/artista/afiliado/
        // emisora/podcast/tendencias): página, nunca modal.
        var pcDetail by remember { mutableStateOf<PcDetail?>(null) }
        var overlay by remember { mutableStateOf<Overlay?>(null) }
        var showGeneralMenu by remember { mutableStateOf(false) }
        var menuSong by remember { mutableStateOf<Song?>(null) }
        var menuFromPlaylistId by remember { mutableStateOf<String?>(null) }
        var showCreatePlaylist by remember { mutableStateOf(false) }
        var renameTarget by remember { mutableStateOf<Playlist?>(null) }
        var deleteTarget by remember { mutableStateOf<Playlist?>(null) }
        var addSongsTarget by remember { mutableStateOf<Playlist?>(null) }
        var query by remember { mutableStateOf("") }
        var searchOnline by remember { mutableStateOf(false) }
        var searchFocused by remember { mutableStateOf(false) }
        var top10Songs by remember { mutableStateOf<List<TopSong>?>(null) }
        var statsPeriod by remember { mutableStateOf(StatsPeriod.MONTH) }
        var listeningStats by remember { mutableStateOf<ListeningStats?>(null) }
        var showNowPlaying by remember { mutableStateOf(false) }
        // Shell PC (Tauon + Elisa, identidad Aural): sidebar
        // colapsable y panel derecho Ahora suena.
        var sidebarCollapsed by remember { mutableStateOf(false) }
        // Preferencia del usuario para el panel derecho. En ventana
        // estrecha (windowed) el panel se repliega solo sin perder
        // esta preferencia: al volver el ancho suficiente reaparece
        // tal como estaba. Con sidebar abierta (248) + panel (323)
        // el centro necesita >= 760 dp para que Inicio no se rompa;
        // con la sidebar colapsada (76) el umbral baja solo.
        var rightPanelOpen by remember { mutableStateOf(true) }
        var windowWidth by remember { mutableStateOf(1440.dp) }
        val rightPanelFits = windowWidth -
            (if (sidebarCollapsed) 76.dp else 248.dp) - 323.dp >= 760.dp
        val rightPanelVisible = rightPanelOpen && rightPanelFits
        var rightPanelTab by remember { mutableStateOf("Cola") }
        var rightLyrics by remember { mutableStateOf<String?>(null) }
        var rightLyricsLoading by remember { mutableStateOf(false) }
        val searchFocusRequester = remember { FocusRequester() }
        // Periodo del filtro de Agregadas recientemente (como en
        // Android: semana / mes / año / todas; por defecto, mes).
        var recentPeriod by remember { mutableStateOf(RecentPeriod.MONTH) }
        // Tapón de clics del Now Playing (ver el Box de abajo).
        val npClickSource = remember { MutableInteractionSource() }
        var showUpdateDialog by remember { mutableStateOf(false) }
        var notice by remember { mutableStateOf<String?>(null) }
        var selectedSongs by remember { mutableStateOf<Set<String>>(emptySet()) }
        // Modo selección explícito (botón «Seleccionar» de la tabla o
        // pulsación larga): mientras está activo, un clic marca en vez
        // de reproducir. Fuera de él, un clic reproduce al momento.
        var selectionModeActive by remember { mutableStateOf(false) }
        // Biblioteca PC bloque 2: tabla ordenable, rejillas de
        // tamaño ajustable, selección Ctrl/Shift y arrastrar.
        var sortColumn by remember { mutableStateOf(SongSortColumn.TITLE) }
        var sortAscending by remember { mutableStateOf(true) }
        var gridCellDp by remember { mutableStateOf(176) }
        var ctrlDown by remember { mutableStateOf(false) }
        var shiftDown by remember { mutableStateOf(false) }
        var selectionAnchor by remember { mutableStateOf<Int?>(null) }
        var draggingSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
        var dragPosition by remember { mutableStateOf<Offset?>(null) }
        val playlistDropBounds = remember { mutableStateMapOf<String, Rect>() }
        var queueDropBounds by remember { mutableStateOf<Rect?>(null) }
        var playlistActionTarget by remember { mutableStateOf<Playlist?>(null) }
        var showSelectionPlaylists by remember { mutableStateOf(false) }
        var showDeleteSelection by remember { mutableStateOf(false) }
        var top50 by remember { mutableStateOf<List<TopSong>?>(null) }
        var homeStats by remember { mutableStateOf<HomeStats?>(null) }
        val radioJam = remember { RadioJamController(DesktopJamBridge(actions)) }
        val radioJamState by radioJam.state.collectAsState()
        val sessionLabel = radioJamState.room?.let { room ->
            if (room.isStation) "Radio Aural · ${room.name.ifBlank { room.code }}"
            else "Aural Party · ${room.name.ifBlank { room.code }}"
        }

        val selectionMode = selectionModeActive || selectedSongs.isNotEmpty()
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        fun showNotice(text: String) {
            notice = text
        }
        LaunchedEffect(notice) {
            if (notice != null) {
                delay(3500)
                notice = null
            }
        }

        fun toggleSelect(song: Song) {
            if (song.filePath in selectedSongs) {
                selectedSongs = selectedSongs - song.filePath
            } else {
                selectionModeActive = true
                selectedSongs = selectedSongs + song.filePath
            }
        }

        fun clearSelection() {
            selectedSongs = emptySet()
            selectionModeActive = false
            selectionAnchor = null
        }

        fun toggleSelectionMode() {
            if (selectionMode) clearSelection() else selectionModeActive = true
        }

        fun openTab(next: LibraryTab) {
            tab = next
            drill = null
            pcDetail = null
            clearSelection()
        }

        // La isla flotante puede pedir que se abra la pestaña Descargas
        // (botón de YouTube): cada incremento de la señal abre la pestaña.
        LaunchedEffect(openDownloadsSignal) {
            openDownloadsSignal?.collect { count ->
                if (count > 0) openTab(LibraryTab.DOWNLOADS)
            }
        }

        fun openDrill(next: Drill) {
            drill = next
            pcDetail = null
            clearSelection()
        }

        fun openPcDetail(next: PcDetail) {
            pcDetail = next
            drill = null
            clearSelection()
        }

        // Búsqueda local como Android: debounce 450 ms y caché por
        // consulta; tocar un resultado reproduce/abre como siempre.
        var debouncedQuery by remember { mutableStateOf("") }
        LaunchedEffect(query) {
            if (query.isBlank()) debouncedQuery = ""
            else { delay(450); debouncedQuery = query }
        }
        val searchCache = remember { mutableMapOf<String, List<Song>>() }
        val visibleSongs = remember(state.songs, debouncedQuery) {
            if (debouncedQuery.isBlank()) {
                state.songs
            } else {
                val key = debouncedQuery.lowercase()
                searchCache[key] ?: state.songs.filter { song ->
                    song.title.contains(debouncedQuery, ignoreCase = true) ||
                        song.artist.contains(debouncedQuery, ignoreCase = true) ||
                        song.album.contains(debouncedQuery, ignoreCase = true)
                }.also { searchCache[key] = it }
            }
        }

        // Agrupaciones derivadas de la biblioteca visible.
        val albums = remember(visibleSongs) {
            visibleSongs.groupBy { "${it.album}\u0001${it.artist}" }
                .map { (key, list) ->
                    AlbumGroup(
                        key = key,
                        title = list.first().album.ifBlank { "Álbum desconocido" },
                        artist = list.first().artist,
                        songs = list.sortedBy { it.title.lowercase() }
                    )
                }
                .sortedBy { it.title.lowercase() }
        }
        val artists = remember(visibleSongs) {
            visibleSongs.groupBy { it.artist }
                .map { (name, list) -> name to list.sortedBy { it.title.lowercase() } }
                .sortedBy { it.first.lowercase() }
        }
        val songsByPath = remember(state.songs) { state.songs.associateBy { it.filePath } }
        val favoriteSongs = remember(state.songs, state.favorites) {
            state.songs.filter { it.filePath in state.favorites }
                .sortedBy { it.title.lowercase() }
        }
        val recentSongs = remember(state.songs, recentPeriod) {
            val cutoff = recentPeriod.cutoffMs()
            if (cutoff == null) {
                state.songs.sortedByDescending { it.dateAddedMs }
            } else {
                state.songs.filter { it.dateAddedMs > cutoff }
                    .sortedByDescending { it.dateAddedMs }
            }
        }
        val daily = remember(state.songs) { dailyPlaylist(state.songs) }

        // El Top 10 se carga al abrir su pantalla; el Top 50 alimenta "Para ti".
        LaunchedEffect(overlay, statsPeriod) {
            if (overlay == Overlay.TOP10) {
                listeningStats = null
                listeningStats = runCatching {
                    actions.loadStatistics(statsPeriod)
                }.getOrDefault(ListeningStats(period = statsPeriod))
            }
        }
        LaunchedEffect(state.songs.isNotEmpty()) {
            if (state.songs.isNotEmpty() && top50 == null) {
                top50 = runCatching { actions.loadTopSongs(50) }.getOrDefault(emptyList())
            }
        }
        // Inicio: se recarga al entrar y al empezar a sonar (la racha
        // cuenta al comenzar, igual que en el móvil).
        LaunchedEffect(tab, state.isPlaying) {
            if (tab == LibraryTab.HOME) {
                // Un fallo deja lo último cargado en pantalla (no vacía Inicio).
                runCatching { actions.loadHomeStats() }.getOrNull()?.let { homeStats = it }
            }
        }

        // Tarjetas de "Para ti": la playlist del día primero y luego la
        // playlist más escuchada (o la más grande, o Favoritas).
        val paraTiCards = remember(state.songs, state.playlists, state.favorites, top50, daily, recentSongs) {
            val cards = mutableListOf<MostPlayedCard>()
            if (daily.isNotEmpty()) {
                cards += MostPlayedCard(
                    title = "Playlist del día",
                    subtitle = "${daily.size} canciones",
                    coverSong = daily.firstOrNull(),
                    onOpen = { openDrill(Drill.Daily) },
                    onPlay = { actions.playFrom(daily, 0) }
                )
            }
            val secondsMap = top50.orEmpty().associate {
                "${SongKey.normalize(it.title)}\u0001${SongKey.normalize(it.artist)}" to it.seconds
            }
            fun playlistSeconds(playlist: Playlist): Long =
                playlist.songPaths.sumOf { path ->
                    val song = songsByPath[path] ?: return@sumOf 0L
                    secondsMap["${SongKey.normalize(song.title)}\u0001${SongKey.normalize(song.artist)}"] ?: 0L
                }
            val best = state.playlists.maxByOrNull { playlistSeconds(it) }
                ?.takeIf { playlistSeconds(it) > 0 }
                ?: state.playlists.maxByOrNull { it.songPaths.size }
                    ?.takeIf { it.songPaths.isNotEmpty() }
            if (best != null) {
                val list = best.songPaths.mapNotNull { songsByPath[it] }
                cards += MostPlayedCard(
                    title = best.name,
                    subtitle = "${list.size} canciones",
                    coverSong = list.firstOrNull(),
                    onOpen = { openDrill(Drill.PlaylistDetail(best.id)) },
                    onPlay = { if (list.isNotEmpty()) actions.playFrom(list, 0) }
                )
            }
            // Tu Top 10 (de lo más escuchado).
            val top10List = top50.orEmpty().take(10)
                .mapNotNull { top -> state.songs.firstOrNull { it.id == top.songId } }
            if (top10List.isNotEmpty()) {
                cards += MostPlayedCard(
                    title = "Tu Top 10",
                    subtitle = "Lo más escuchado",
                    coverSong = top10List.firstOrNull(),
                    onOpen = { overlay = Overlay.TOP10 },
                    onPlay = { actions.playFrom(top10List, 0) }
                )
            }
            // Favoritas (si hay).
            if (favoriteSongs.isNotEmpty()) {
                cards += MostPlayedCard(
                    title = "Favoritas",
                    subtitle = "Tu selección",
                    coverSong = favoriteSongs.firstOrNull(),
                    onOpen = { openDrill(Drill.Favorites) },
                    onPlay = { actions.playFrom(favoriteSongs, 0) }
                )
            }
            // Agregadas recientemente.
            if (recentSongs.isNotEmpty()) {
                val recentList = recentSongs.take(20)
                cards += MostPlayedCard(
                    title = "Agregadas recientemente",
                    subtitle = "${recentList.size} canciones",
                    coverSong = recentList.firstOrNull(),
                    onOpen = { openDrill(Drill.Recent) },
                    onPlay = { actions.playFrom(recentList, 0) }
                )
            }
            cards
        }

        // Datos de la vista de detalle actual (título, subtítulo, canciones).
        val playlistDetailMissing = drill is Drill.PlaylistDetail &&
            state.playlists.none { it.id == (drill as Drill.PlaylistDetail).id }
        LaunchedEffect(playlistDetailMissing) {
            if (playlistDetailMissing) drill = null
        }
        val drillData: Triple<String, String, List<Song>>? = when (val current = drill) {
            is Drill.Album -> {
                // Detalle completo aunque la búsqueda filtre la rejilla.
                val list = state.songs.filter {
                    "${it.album}\u0001${it.artist}" == current.key
                }.sortedBy { it.title.lowercase() }
                Triple(current.title, current.subtitle, list)
            }
            is Drill.Artist -> {
                // El nombre puede ser un participante del tag
                // (Estadísticas/Inicio), no el tag entero.
                val list = state.songs.filter {
                    it.artist.equals(current.name, ignoreCase = true)
                }.sortedBy { it.title.lowercase() }.ifEmpty {
                    state.songs.filter { song ->
                        splitArtistNames(song.artist).any {
                            it.equals(current.name, ignoreCase = true)
                        }
                    }.sortedBy { it.title.lowercase() }
                }
                Triple(current.name, "${list.size} canciones", list)
            }
            is Drill.PlaylistDetail -> {
                val playlist = state.playlists.firstOrNull { it.id == current.id }
                if (playlist == null) null else {
                    val list = playlist.songPaths.mapNotNull { songsByPath[it] }
                    Triple(playlist.name, "${list.size} canciones", list)
                }
            }
            Drill.Favorites -> Triple(
                "Favoritas",
                "${favoriteSongs.size} canciones",
                favoriteSongs
            )
            Drill.Recent -> Triple(
                "Agregadas recientemente",
                "${recentSongs.size} canciones",
                recentSongs
            )
            Drill.Daily -> Triple(
                "Playlist del día",
                "${daily.size} canciones",
                daily
            )
            null -> null
        }

        // Lista visible para "Todas" en la barra de multiselección.
        val sortedVisibleSongs = remember(visibleSongs, sortColumn, sortAscending) {
            sortedSongs(visibleSongs, sortColumn, sortAscending)
        }
        val sortedDrillSongs = remember(drillData, sortColumn, sortAscending) {
            drillData?.let { sortedSongs(it.third, sortColumn, sortAscending) }
        }
        val selectionScope: List<Song> = when {
            sortedDrillSongs != null -> sortedDrillSongs
            tab == LibraryTab.SONGS || (tab == LibraryTab.HOME && query.isNotBlank()) ->
                sortedVisibleSongs
            else -> emptyList()
        }
        val selectedList = remember(selectedSongs, state.songs) {
            state.songs.filter { it.filePath in selectedSongs }
        }

        // Estados de scroll (la barra A-Z salta en ellos).
        val songsListState = rememberLazyListState()
        val artistsGridState = rememberLazyGridState()
        val albumsGridState = rememberLazyGridState()

        LaunchedEffect(state.currentSong?.filePath, rightPanelTab) {
            val song = state.currentSong
            if (song != null && rightPanelTab == "Letra") {
                rightLyricsLoading = true
                rightLyrics = runCatching { actions.loadLyrics(song) }.getOrNull()
                rightLyricsLoading = false
            }
        }

        fun playOrToggle(list: List<Song>, song: Song) {
            if (selectionMode) {
                toggleSelect(song)
            } else {
                val index = list.indexOfFirst { it.filePath == song.filePath }.coerceAtLeast(0)
                actions.playFrom(list, index)
            }
        }

        fun openSongMenu(song: Song, fromPlaylistId: String? = null) {
            menuSong = song
            menuFromPlaylistId = fromPlaylistId
        }

        fun onSortColumn(column: SongSortColumn) {
            if (column == sortColumn) sortAscending = !sortAscending
            else {
                sortColumn = column
                sortAscending = true
            }
            selectionAnchor = null
        }

        // Clic PC: un clic reproduce al momento. En modo selección
        // (botón «Seleccionar» o pulsación larga) un clic marca;
        // Ctrl suma/quita y Shift marca el rango desde el ancla.
        fun tableClick(list: List<Song>, song: Song, index: Int) {
            val anchor = selectionAnchor
            when {
                shiftDown && anchor != null && anchor in list.indices &&
                    index in list.indices -> {
                    selectionModeActive = true
                    val range = list.subList(
                        minOf(anchor, index), maxOf(anchor, index) + 1
                    ).map { it.filePath }.toSet()
                    selectedSongs = if (ctrlDown) selectedSongs + range else range
                }
                ctrlDown -> {
                    toggleSelect(song)
                    selectionAnchor = index
                }
                selectionMode -> {
                    toggleSelect(song)
                    selectionAnchor = index
                }
                index in list.indices -> {
                    selectionAnchor = index
                    actions.playFrom(list, index)
                }
                else -> playOrToggle(list, song)
            }
        }

        // Pulsación larga sin arrastrar: entra a selección con esa
        // canción marcada (si ya lo estaba, se queda marcada).
        fun tableLongPress(song: Song, index: Int) {
            selectionModeActive = true
            selectedSongs = selectedSongs + song.filePath
            selectionAnchor = index
        }

        fun startSongDrag(song: Song, position: Offset) {
            // Arrastrar no entra a selección: si la fila estaba
            // seleccionada arrastra toda la selección; si no, solo ella.
            draggingSongs = if (song.filePath in selectedSongs && selectedList.isNotEmpty()) {
                selectedList
            } else {
                listOf(song)
            }
            dragPosition = position
            // En ventana estrecha el panel no se despliega ni
            // arrastrando: la cola no es destino hasta que quepa.
            if (rightPanelFits) {
                rightPanelOpen = true
                rightPanelTab = "Cola"
            }
        }

        fun endSongDrag(position: Offset) {
            val songs = draggingSongs
            draggingSongs = emptyList()
            dragPosition = null
            if (songs.isEmpty()) return
            val playlistId = playlistDropBounds.entries
                .firstOrNull { it.value.contains(position) }?.key
                ?.substringAfter(':')
            when {
                playlistId != null -> {
                    actions.addAllToPlaylist(playlistId, songs)
                    val name = state.playlists.firstOrNull { it.id == playlistId }?.name
                    showNotice(
                        if (songs.size == 1) "Añadida a ${name ?: "la playlist"}"
                        else "${songs.size} añadidas a ${name ?: "la playlist"}"
                    )
                }
                rightPanelVisible && queueDropBounds?.contains(position) == true -> {
                    actions.enqueueAll(songs)
                    showNotice(
                        if (songs.size == 1) "Añadida a la cola"
                        else "${songs.size} añadidas a la cola"
                    )
                }
            }
        }

        // Secciones del shell extraídas a composables locales:
        // App() superaba el límite de tamaño de método JVM
        // (Method too large) tras el bloque 2 PC. Mismo diseño
        // y comportamiento, solo cambia dónde vive el código.
        @Composable
        fun PcSidebar() {
                    // ---------- Sidebar PC colapsable ----------
                    val sidebarWidth by animateDpAsState(
                        targetValue = if (sidebarCollapsed) 76.dp else 248.dp,
                        animationSpec = tween(durationMillis = 220)
                    )
                    Column(
                        modifier = Modifier
                            .width(sidebarWidth)
                            .fillMaxHeight()
                            .background(scheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        // El botón de colapsar NO cambia de sitio: siempre
                        // arriba a la izquierda, en ambos estados.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SidebarToggleButton(
                                expanded = !sidebarCollapsed,
                                tint = scheme.onSurfaceVariant,
                                label = if (sidebarCollapsed) "Expandir barra lateral"
                                else "Colapsar barra lateral",
                                onClick = { sidebarCollapsed = !sidebarCollapsed }
                            )
                            if (!sidebarCollapsed) {
                                Spacer(Modifier.width(6.dp))
                                LogoMark(color = scheme.primary, modifier = Modifier.size(38.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Aural",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        "El sonido, sin ruido.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (sidebarCollapsed) {
                            // Colapsada: el logo debajo, centrado con el botón.
                            Spacer(Modifier.height(8.dp))
                            LogoMark(
                                color = scheme.primary,
                                modifier = Modifier.padding(start = 5.dp).size(38.dp)
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        if (!sidebarCollapsed) {
                            Text(
                                greetingForHour(),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        // Mismo orden que el móvil (Inicio … Carpetas),
                        // agrupado en secciones contiguas: nada se pierde.
                        val navIcons = mapOf(
                            LibraryTab.HOME to LucideIcons.Headphones,
                            LibraryTab.SONGS to LucideIcons.Music,
                            LibraryTab.ARTISTS to LucideIcons.User,
                            LibraryTab.ALBUMS to LucideIcons.ListMusic,
                            LibraryTab.PLAYLISTS to LucideIcons.ListPlus,
                            LibraryTab.RADIO to LucideIcons.Radio,
                            LibraryTab.PODCASTS to LucideIcons.Mic,
                            LibraryTab.DOWNLOADS to LucideIcons.Download,
                            LibraryTab.FOLDERS to LucideIcons.Folder
                        )
                        val navGroups = listOf(
                            null to listOf(LibraryTab.HOME),
                            "BIBLIOTECA" to listOf(
                                LibraryTab.SONGS, LibraryTab.ARTISTS,
                                LibraryTab.ALBUMS, LibraryTab.PLAYLISTS
                            ),
                            "EXPLORAR" to listOf(
                                LibraryTab.RADIO, LibraryTab.PODCASTS, LibraryTab.DOWNLOADS
                            ),
                            "ARCHIVOS" to listOf(LibraryTab.FOLDERS)
                        )
                        navGroups.forEach { (groupLabel, entries) ->
                            if (groupLabel != null) {
                                if (!sidebarCollapsed) {
                                    Text(
                                        groupLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(start = 10.dp, top = 12.dp, bottom = 4.dp)
                                    )
                                } else {
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                            entries.forEach { entry ->
                                val icon = navIcons.getValue(entry)
                                val selected = tab == entry && overlay == null && drill == null && pcDetail == null
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) scheme.primary.copy(alpha = 0.14f)
                                            else Color.Transparent
                                        )
                                        .clickable { overlay = null; openTab(entry) }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Marca lateral de la pestaña activa.
                                    Box(
                                        Modifier.width(3.dp).height(18.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (selected) scheme.primary else Color.Transparent)
                                    )
                                    Spacer(Modifier.width(if (sidebarCollapsed) 8.dp else 10.dp))
                                    AuralIcon(
                                        icon,
                                        contentDescription = entry.label,
                                        tint = if (selected) scheme.primary
                                        else scheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    if (!sidebarCollapsed) {
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            entry.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) scheme.primary
                                            else scheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (!sidebarCollapsed && state.playlists.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "TUS PLAYLISTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(state.playlists) { playlist ->
                                    val dropHover = draggingSongs.isNotEmpty() &&
                                        dragPosition?.let { pos ->
                                            playlistDropBounds["side:" + playlist.id]?.contains(pos)
                                        } == true
                                    Row(
                                        modifier = Modifier.fillMaxWidth()
                                            .onGloballyPositioned { coords ->
                                                playlistDropBounds["side:" + playlist.id] =
                                                    coords.boundsInWindow()
                                            }
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (dropHover) scheme.primary.copy(alpha = 0.2f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                overlay = null
                                                openDrill(Drill.PlaylistDetail(playlist.id))
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AuralIcon(
                                            LucideIcons.ListMusic, null,
                                            tint = scheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            playlist.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        // Abajo: Party, Estadísticas, Ajustes.
                        listOf(
                            Triple("Radio Aural / Party", LucideIcons.Users, Overlay.RADIO_JAM),
                            Triple("Estadísticas", LucideIcons.ChartColumn, Overlay.TOP10),
                            Triple("Ajustes", LucideIcons.Settings, Overlay.SETTINGS)
                        ).forEach { (label, icon, target) ->
                            val selected = overlay == target
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) scheme.primaryContainer
                                        else Color.Transparent
                                    )
                                    .clickable { overlay = target }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AuralIcon(
                                    icon, contentDescription = label,
                                    tint = if (selected) scheme.onPrimaryContainer
                                    else scheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                                if (!sidebarCollapsed) {
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selected) scheme.onPrimaryContainer
                                        else scheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        Modifier.width(1.dp).fillMaxHeight()
                            .background(scheme.outlineVariant)
                    )
        }

        @Composable
        fun PcCenterHeader(inDetailPage: Boolean) {
                        if (!inDetailPage) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        tab.label,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        when (tab) {
                                            LibraryTab.HOME -> "Tu música, tu racha y lo que sigue"
                                            LibraryTab.DOWNLOADS -> "Busca y guarda música en tu PC"
                                            LibraryTab.FOLDERS -> "De dónde lee Aural tu biblioteca"
                                            else -> "${state.songs.size} canciones en tu biblioteca"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                                if (true) { // una sola barra global Ctrl+K en todas las secciones
                                    val darkBackground = isDarkBackground(scheme.background)
                                    Box(
                                        Modifier.widthIn(min = 260.dp, max = 420.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (darkBackground) scheme.surfaceContainer
                                                else scheme.surfaceVariant
                                            )
                                            .border(
                                                width = if (searchFocused) 2.dp else 1.dp,
                                                color = if (searchFocused) scheme.primary
                                                else scheme.outline,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                    ) {
                                        OutlinedTextField(
                                            value = query,
                                            onValueChange = { query = it },
                                            placeholder = { Text("Canciones, artistas o álbumes…  Ctrl+K", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(lineHeight = MaterialTheme.typography.bodyMedium.fontSize * 1.25f)) },
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(lineHeight = MaterialTheme.typography.bodyMedium.fontSize * 1.25f),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = TextFieldDefaults.colors(
                                                focusedContainerColor = Color.Transparent,
                                                unfocusedContainerColor = Color.Transparent,
                                                focusedIndicatorColor = Color.Transparent,
                                                unfocusedIndicatorColor = Color.Transparent
                                            ),
                                            leadingIcon = {
                                                AuralIcon(
                                                    LucideIcons.Search,
                                                    contentDescription = "Buscar",
                                                    tint = scheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            trailingIcon = {
                                                // Como Android: X + divisoria + micrófono.
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (query.isNotEmpty()) {
                                                        IconButton(onClick = { query = "" }, modifier = Modifier.size(40.dp)) {
                                                            AuralIcon(
                                                                LucideIcons.X,
                                                                contentDescription = "Borrar búsqueda",
                                                                tint = scheme.onSurfaceVariant
                                                            )
                                                        }
                                                        Box(
                                                            Modifier.width(1.dp).height(24.dp)
                                                                .background(scheme.outlineVariant)
                                                        )
                                                    }
                                                    IconButton(onClick = {
                                                        showNotice("Identificar canción llega a PC en un bloque siguiente")
                                                    }) {
                                                        AuralIcon(
                                                            LucideIcons.Mic,
                                                            contentDescription = "Identificar canción",
                                                            tint = scheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                                .focusRequester(searchFocusRequester)
                                                .onFocusChanged { searchFocused = it.isFocused }
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                }
                                IconButton(onClick = {
                                    if (rightPanelFits) {
                                        rightPanelOpen = !rightPanelOpen
                                    } else {
                                        showNotice(
                                            "Amplía la ventana para abrir Ahora suena"
                                        )
                                    }
                                }) {
                                    AuralIcon(
                                        LucideIcons.ListMusic,
                                        contentDescription = if (rightPanelFits) {
                                            "Panel Ahora suena"
                                        } else {
                                            "Panel Ahora suena no cabe en esta ventana"
                                        },
                                        tint = when {
                                            rightPanelVisible -> scheme.primary
                                            rightPanelFits -> scheme.onSurfaceVariant
                                            else -> scheme.onSurfaceVariant
                                                .copy(alpha = 0.35f)
                                        }
                                    )
                                }
                                // Aural Party fijo junto al ⋮, como en el móvil.
                                IconButton(onClick = { overlay = Overlay.RADIO_JAM }) {
                                    AuralIcon(
                                        LucideIcons.Users,
                                        contentDescription = "Radio Aural / Party",
                                        tint = if (overlay == Overlay.RADIO_JAM) scheme.primary
                                        else scheme.onSurface
                                    )
                                }
                                Box {
                                    IconButton(onClick = { showGeneralMenu = true }) {
                                        AuralIcon(
                                            LucideIcons.EllipsisVertical,
                                            contentDescription = "Menú",
                                            tint = scheme.onSurface
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showGeneralMenu,
                                        onDismissRequest = { showGeneralMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Tema") },
                                            leadingIcon = { AuralIcon(LucideIcons.Brush, null, Modifier.size(22.dp)) },
                                            onClick = { showGeneralMenu = false; overlay = Overlay.THEMES }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Buscar actualizaciones") },
                                            leadingIcon = { AuralIcon(LucideIcons.Download, null, Modifier.size(22.dp)) },
                                            onClick = { showGeneralMenu = false; showUpdateDialog = true }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Apoyar a Aural") },
                                            leadingIcon = { AuralIcon(LucideIcons.HeartFilled, null, Modifier.size(22.dp)) },
                                            onClick = { showGeneralMenu = false; overlay = Overlay.DONATE }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Contacto") },
                                            leadingIcon = { AuralIcon(LucideIcons.Mail, null, Modifier.size(22.dp)) },
                                            onClick = { showGeneralMenu = false; overlay = Overlay.CONTACT }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Estadísticas") },
                                            leadingIcon = { AuralIcon(LucideIcons.ChartColumn, null, Modifier.size(22.dp)) },
                                            onClick = { showGeneralMenu = false; overlay = Overlay.TOP10 }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Ajustes") },
                                            leadingIcon = { AuralIcon(LucideIcons.Settings, null, Modifier.size(22.dp)) },
                                            onClick = { showGeneralMenu = false; overlay = Overlay.SETTINGS }
                                        )
                                    }
                                }
                            }
                            if (tab in setOf(
                                    LibraryTab.SONGS, LibraryTab.ARTISTS, LibraryTab.ALBUMS,
                                    LibraryTab.PLAYLISTS, LibraryTab.RADIO, LibraryTab.PODCASTS
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 20.dp, vertical = 2.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(scheme.surfaceContainerHigh)
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(false to "Locales", true to "En línea").forEach { (online, label) ->
                                        val selected = searchOnline == online
                                        Box(
                                            Modifier.width(128.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(
                                                    if (selected) scheme.primary else Color.Transparent
                                                )
                                                .clickable { searchOnline = online }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selected) scheme.onPrimary
                                                else scheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (drill == null && overlay == null && tab in setOf(
                                LibraryTab.ARTISTS, LibraryTab.ALBUMS, LibraryTab.PLAYLISTS
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Tamaño",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(8.dp))
                                listOf(144 to "S", 176 to "M", 216 to "L").forEach { (size, label) ->
                                    val selected = gridCellDp == size
                                    Box(
                                        Modifier.clip(RoundedCornerShape(9.dp))
                                            .background(
                                                if (selected) scheme.primary
                                                else scheme.surfaceContainerHigh
                                            )
                                            .clickable { gridCellDp = size }
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) scheme.onPrimary
                                            else scheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "Doble clic reproduce · clic derecho menú · arrastra a una playlist",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
        }

        @Composable
        fun PcCenterContent(modifier: Modifier) {
                Box(modifier = modifier.fillMaxWidth()) {
                    when (overlay) {
                        Overlay.THEMES -> ThemesScreen(
                            currentTheme = state.theme,
                            onSelect = { actions.setTheme(it) },
                            onBack = { overlay = null }
                        )
                        Overlay.TOP10 -> StatisticsScreen(
                            stats = listeningStats,
                            period = statsPeriod,
                            onPeriodChange = { statsPeriod = it },
                            onBack = { overlay = null },
                            onPlaySong = { id ->
                                val index = state.songs.indexOfFirst { it.id == id }
                                if (index >= 0) actions.playFrom(state.songs, index)
                            },
                            onOpenArtist = { name ->
                                overlay = null
                                openDrill(Drill.Artist(name))
                            },
                            onOpenAlbum = { title ->
                                val album = albums.firstOrNull {
                                    it.title.trim().equals(
                                        title.trim(), ignoreCase = true
                                    )
                                }
                                if (album != null) {
                                    overlay = null
                                    openDrill(
                                        Drill.Album(
                                            album.key, album.title,
                                            "${album.artist} · ${album.songs.size} canciones"
                                        )
                                    )
                                }
                            },
                            cover = { id ->
                                val song = state.songs.firstOrNull { it.id == id }
                                CoverArt(
                                    bitmap = rememberCoverImage(
                                        song, actions::loadCoverBytes
                                    ),
                                    modifier = Modifier.size(44.dp),
                                    cornerRadius = 8.dp
                                )
                            }
                        )
                        Overlay.RADIO_JAM -> RadioJamScreen(
                            controller = radioJam,
                            initialName = "",
                            onBack = { overlay = null },
                            searchTracks = { query ->
                                actions.searchYouTube(query).map { result ->
                                    JamTrack(
                                        id = result.videoId,
                                        title = result.title,
                                        artist = result.uploader,
                                        coverUrl = result.thumbnailUrl,
                                        durationMs = result.durationSec * 1000L,
                                        source = "youtube"
                                    )
                                }
                            },
                            onShareInvite = { code ->
                                actions.copyText(
                                    "Entra a mi sala Aural Party en AuralPlayer. " +
                                        "Código: $code · aural://jam?code=$code"
                                )
                                showNotice("Invitación copiada")
                            },
                            onCopy = { actions.copyText(it) },
                            playbackSupported = true
                        )
                        Overlay.DONATE -> DonateScreen(
                            onBack = { overlay = null },
                            onCopy = { actions.copyText(it) }
                        )
                        Overlay.CONTACT -> ContactScreen(
                            onBack = { overlay = null },
                            onOpenUrl = { actions.openUrl(it) }
                        )
                        Overlay.SETTINGS -> SettingsScreen(
                            onBack = { overlay = null },
                            versionName = versionName,
                            onExportBackup = { actions.exportBackupToFile() },
                            onImportBackup = { actions.importBackupFromFile() },
                            onClearData = { actions.clearAllData() },
                            onNotice = { showNotice(it) },
                            islandEnabled = state.islandEnabled,
                            cometEnabled = state.cometEnabled,
                            islandAppearance = state.islandAppearance,
                            islandButtonColorHex = state.islandButtonColorHex,
                            islandCometColorHex = state.islandCometColorHex,
                            onSetIslandEnabled = { actions.setIslandEnabled(it) },
                            onSetCometEnabled = { actions.setCometEnabled(it) },
                            onSetIslandAppearance = { actions.setIslandAppearance(it) },
                            onSetIslandButtonColor = { actions.setIslandButtonColor(it) },
                            onSetIslandCometColor = { actions.setIslandCometColor(it) },
                            crossfadeEnabled = state.crossfadeEnabled,
                            crossfadeSeconds = state.crossfadeSeconds,
                            skipFadeEnabled = state.skipFadeEnabled,
                            visualCrossfadeEnabled = state.visualCrossfadeEnabled,
                            onSetCrossfadeEnabled = { actions.setCrossfadeEnabled(it) },
                            onSetCrossfadeSeconds = { actions.setCrossfadeSeconds(it) },
                            onSetSkipFadeEnabled = { actions.setSkipFadeEnabled(it) },
                            onSetVisualCrossfadeEnabled = {
                                actions.setVisualCrossfadeEnabled(it)
                            },
                            onOpenThemes = { overlay = Overlay.THEMES },
                            onCheckUpdates = { showUpdateDialog = true },
                            onDonate = { overlay = Overlay.DONATE },
                            onContact = { overlay = Overlay.CONTACT },
                            onSetIconStyle = { actions.setIconStyle(it) },
                            dataSaver = state.dataSaver,
                            onSetDataSaver = { actions.setDataSaver(it) },
                            lyricFontScale = state.lyricFontScale,
                            onSetLyricFontScale = { actions.setLyricFontScale(it) },
                            playbackState = state,
                            playerActions = actions
                        )
                        null -> {
                            val detail = pcDetail
                            if (detail != null) {
                                PcDetailScreen(
                                    detail = detail,
                                    state = state,
                                    actions = actions,
                                    onBack = { pcDetail = null },
                                    onNotice = { showNotice(it) }
                                )
                            } else if (drillData != null) {
                                val data = drillData
                                val (drillTitle, drillSubtitle, drillSongs) = data
                                val playlistId =
                                    (drill as? Drill.PlaylistDetail)?.id
                                val playlist =
                                    playlistId?.let { id -> state.playlists.firstOrNull { it.id == id } }
                                DrillView(
                                    title = drillTitle,
                                    subtitle = drillSubtitle,
                                    songs = sortedDrillSongs ?: drillSongs,
                                    coverSong = drillSongs.firstOrNull(),
                                    loadCoverBytes = actions::loadCoverBytes,
                                    onBack = { drill = null },
                                    onPlayAll = {
                                        if (drillSongs.isNotEmpty()) actions.playFrom(drillSongs, 0)
                                    },
                                    onShuffle = {
                                        if (drillSongs.isNotEmpty()) actions.playShuffled(drillSongs)
                                    },
                                    onSongClick = { song ->
                                        val list = sortedDrillSongs ?: drillSongs
                                        tableClick(list, song, list.indexOf(song))
                                    },
                                    onSongLongPress = { song ->
                                        val list = sortedDrillSongs ?: drillSongs
                                        tableLongPress(song, list.indexOf(song))
                                    },
                                    onToggleSelectionMode = { toggleSelectionMode() },
                                    onSongMenu = { song -> openSongMenu(song, playlistId) },
                                    playingSongId = state.currentSong?.filePath,
                                    selectionMode = selectionMode,
                                    selectedSongs = selectedSongs,
                                    onAddClick = if (playlist != null) {
                                        { addSongsTarget = playlist }
                                    } else null,
                                    recentPeriod = if (drill == Drill.Recent) recentPeriod else null,
                                    onRecentPeriodChange = { recentPeriod = it },
                                    favorites = state.favorites,
                                    sortColumn = sortColumn,
                                    sortAscending = sortAscending,
                                    onSort = { onSortColumn(it) },
                                    onSongDoubleClick = { _, index ->
                                        val list = sortedDrillSongs ?: drillSongs
                                        if (list.isNotEmpty()) actions.playFrom(list, index)
                                    },
                                    onToggleFavorite = { actions.toggleFavorite(it) },
                                    onDragStart = { song, pos -> startSongDrag(song, pos) },
                                    onDrag = { dragPosition = it },
                                    onDragEnd = { endSongDrag(it) },
                                    extraActions = {
                                        if (playlist != null) {
                                            TextButton(onClick = { renameTarget = playlist }) {
                                                Text("Renombrar", color = scheme.primary, fontSize = 13.sp)
                                            }
                                            TextButton(onClick = { deleteTarget = playlist }) {
                                                Text("Eliminar", color = scheme.error, fontSize = 13.sp)
                                            }
                                        }
                                    }
                                )
                            } else if (query.isNotBlank() && !searchOnline &&
                                tab == LibraryTab.HOME
                            ) {
                                // Inicio busca agrupado como móvil; cada
                                // sección de biblioteca filtra lo suyo.
                                // Búsqueda global agrupada: canciones,
                                // artistas, álbumes y playlists.
                                GlobalSearchPc(
                                    query = query,
                                    songs = state.songs,
                                    playlists = state.playlists,
                                    favorites = state.favorites,
                                    loadCoverBytes = actions::loadCoverBytes,
                                    onPlaySongs = { list, index ->
                                        actions.playFrom(list, index)
                                    },
                                    onOpenArtist = { openDrill(Drill.Artist(it)) },
                                    onOpenAlbum = { key, title, subtitle ->
                                        openDrill(Drill.Album(key, title, subtitle))
                                    },
                                    onOpenPlaylist = {
                                        openDrill(Drill.PlaylistDetail(it))
                                    },
                                    onOpenFavorites = { openDrill(Drill.Favorites) }
                                )
                            } else if (searchOnline && tab in setOf(
                                    LibraryTab.SONGS, LibraryTab.ARTISTS, LibraryTab.ALBUMS,
                                    LibraryTab.PLAYLISTS, LibraryTab.RADIO, LibraryTab.PODCASTS
                                )
                            ) {
                                // En línea (bloque 4): catálogo perezoso,
                                // solo busca/resuelve al tocar.
                                when (tab) {
                                    LibraryTab.RADIO -> StationsPc(
                                        actions = actions, query = query,
                                        onOpenRadioAural = { overlay = Overlay.RADIO_JAM },
                                        onNotice = { showNotice(it) },
                                        onOpenDetail = { openPcDetail(it) }
                                    )
                                    LibraryTab.PODCASTS -> PodcastsPc(
                                        actions = actions, query = query,
                                        onNotice = { showNotice(it) },
                                        onOpenDetail = { openPcDetail(it) }
                                    )
                                    else -> OnlineCatalogPc(
                                        state = state, actions = actions,
                                        query = query,
                                        onNotice = { showNotice(it) }
                                    )
                                }
                            } else when (tab) {
                                LibraryTab.HOME -> {
                                    if (query.isNotBlank()) {
                                        SongTable(
                                            songs = sortedVisibleSongs,
                                            listState = songsListState,
                                            playingSongId = state.currentSong?.filePath,
                                            selectedSongs = selectedSongs,
                                            favorites = state.favorites,
                                            sortColumn = sortColumn,
                                            sortAscending = sortAscending,
                                            onSort = { onSortColumn(it) },
                                            onSongClick = { song, index ->
                                                tableClick(sortedVisibleSongs, song, index)
                                            },
                                            onSongLongPress = { song, index ->
                                                tableLongPress(song, index)
                                            },
                                            selectionMode = selectionMode,
                                            onToggleSelectionMode = {
                                                toggleSelectionMode()
                                            },
                                            onSongMenu = { song -> openSongMenu(song) },
                                            onToggleFavorite = { actions.toggleFavorite(it) },
                                            loadCoverBytes = actions::loadCoverBytes,
                                            onDragStart = { song, pos -> startSongDrag(song, pos) },
                                            onDrag = { dragPosition = it },
                                            onDragEnd = { endSongDrag(it) }
                                        )
                                    } else {
                                        HomeScreen(
                                            stats = homeStats,
                                            radioJam = radioJam,
                                            onOpenRadioJam = { overlay = Overlay.RADIO_JAM },
                                            songs = state.songs,
                                            paraTiCards = paraTiCards,
                                            loadCoverBytes = actions::loadCoverBytes,
                                            onOpenArtist = { openDrill(Drill.Artist(it)) },
                                            onPlayRecent = { list, index ->
                                                actions.playFrom(list, index)
                                            },
                                            onPlayWeekTop = { song ->
                                                val index = state.songs
                                                    .indexOfFirst { it.id == song.id }
                                                if (index >= 0) {
                                                    actions.playFrom(state.songs, index)
                                                } else {
                                                    actions.playFrom(listOf(song), 0)
                                                }
                                            },
                                            onShuffleAll = {
                                                if (state.songs.isNotEmpty()) {
                                                    actions.playShuffled(state.songs)
                                                }
                                            },
                                            onOpenFavorites = { openDrill(Drill.Favorites) },
                                            onOpenTop10 = { overlay = Overlay.TOP10 },
                                            onOpenDownloads = { openTab(LibraryTab.DOWNLOADS) },
                                            onOpenUrl = { actions.openUrl(it) },
                                            onPlaySongs = { list ->
                                                if (list.isNotEmpty()) actions.playFrom(list, 0)
                                            },
                                            state = state,
                                            actions = actions,
                                            onOpenRadio = { overlay = Overlay.RADIO_JAM },
                                            onOpenStations = { openTab(LibraryTab.RADIO) },
                                            onOpenPodcasts = { openTab(LibraryTab.PODCASTS) },
                                            onNotice = { showNotice(it) },
                                            onStopDj = { if (state.isPlaying) actions.togglePlay() },
                                            onOpenDetail = { openPcDetail(it) },
                                            isPlaying = state.isPlaying,
                                        )
                                    }
                                }
                                LibraryTab.SONGS -> when {
                                    state.scanning && state.songs.isEmpty() -> {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                AuralLoadingIndicator(
                                                    color = scheme.primary,
                                                    modifier = Modifier.size(36.dp)
                                                )
                                                Spacer(modifier = Modifier.height(16.dp))
                                                Text(
                                                    "Buscando tu música…",
                                                    color = scheme.onSurfaceVariant,
                                                    fontSize = 14.sp
                                                )
                                            }
                                        }
                                    }
                                    !state.scanning && visibleSongs.isEmpty() -> {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                if (query.isNotBlank()) "Nada coincide con tu búsqueda."
                                                else "No se encontraron canciones en tus carpetas de música.",
                                                color = scheme.onSurfaceVariant,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                    else -> {
                                        // "Para ti" va DENTRO de la lista de canciones
                                        // (como en el móvil): se desplaza con ella.
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            SongTable(
                                                songs = sortedVisibleSongs,
                                                listState = songsListState,
                                                playingSongId = state.currentSong?.filePath,
                                                selectedSongs = selectedSongs,
                                                favorites = state.favorites,
                                                sortColumn = sortColumn,
                                                sortAscending = sortAscending,
                                                onSort = { onSortColumn(it) },
                                                onSongClick = { song, index ->
                                                    tableClick(sortedVisibleSongs, song, index)
                                                },
                                                onSongLongPress = { song, index ->
                                                    tableLongPress(song, index)
                                                },
                                                selectionMode = selectionMode,
                                                onToggleSelectionMode = {
                                                    toggleSelectionMode()
                                                },
                                                onSongMenu = { song -> openSongMenu(song) },
                                                onToggleFavorite = { actions.toggleFavorite(it) },
                                                loadCoverBytes = actions::loadCoverBytes,
                                                header = if (query.isBlank()) {
                                                    {
                                                        MostPlayedSection(
                                                            cards = paraTiCards,
                                                            loadCoverBytes = actions::loadCoverBytes
                                                        )
                                                    }
                                                } else null,
                                                onDragStart = { song, pos -> startSongDrag(song, pos) },
                                                onDrag = { dragPosition = it },
                                                onDragEnd = { endSongDrag(it) }
                                            )
                                            AlphabetFastScroller(
                                                keys = sortedVisibleSongs.map { it.title },
                                                onJumpToIndex = { index ->
                                                    scope.launch { songsListState.scrollToItem(index) }
                                                },
                                                modifier = Modifier.align(Alignment.CenterEnd)
                                                    .padding(end = 30.dp)
                                            )
                                        }
                                    }
                                }
                                LibraryTab.ARTISTS -> {
                                    if (artists.isEmpty()) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            EmptyTabMessage("Aún no hay artistas. Añade carpetas con música en la pestaña Carpetas.")
                                        }
                                    } else {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            LazyVerticalGrid(
                                                columns = GridCells.Adaptive(gridCellDp.dp),
                                                state = artistsGridState,
                                                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 32.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                gridItems(artists, key = { it.first }) { (name, list) ->
                                                    MediaGridCard(
                                                        title = name,
                                                        subtitle = "${list.size} canciones",
                                                        coverSong = list.firstOrNull(),
                                                        loadCoverBytes = actions::loadCoverBytes,
                                                        onClick = { openDrill(Drill.Artist(name)) },
                                                        onDoubleClick = {
                                                            if (list.isNotEmpty()) actions.playFrom(list, 0)
                                                        },
                                                        onPlay = {
                                                            if (list.isNotEmpty()) actions.playFrom(list, 0)
                                                        },
                                                        onMenu = { openDrill(Drill.Artist(name)) }
                                                    )
                                                }
                                            }
                                            AlphabetFastScroller(
                                                keys = artists.map { it.first },
                                                onJumpToIndex = { index ->
                                                    scope.launch { artistsGridState.scrollToItem(index) }
                                                },
                                                modifier = Modifier.align(Alignment.CenterEnd)
                                                    .padding(end = 30.dp)
                                            )
                                            LazyGridScrollbar(
                                                state = artistsGridState,
                                                modifier = Modifier.align(Alignment.CenterEnd)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }
                                }
                                LibraryTab.ALBUMS -> {
                                    if (albums.isEmpty()) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            EmptyTabMessage("Aún no hay álbumes. Añade carpetas con música en la pestaña Carpetas.")
                                        }
                                    } else {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            LazyVerticalGrid(
                                                columns = GridCells.Adaptive(gridCellDp.dp),
                                                state = albumsGridState,
                                                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 32.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                gridItems(albums, key = { it.key }) { album ->
                                                    MediaGridCard(
                                                        title = album.title,
                                                        subtitle = "${album.artist} · ${album.songs.size} canciones",
                                                        coverSong = album.songs.firstOrNull(),
                                                        loadCoverBytes = actions::loadCoverBytes,
                                                        onClick = {
                                                            openDrill(
                                                                Drill.Album(
                                                                    album.key,
                                                                    album.title,
                                                                    "${album.artist} · ${album.songs.size} canciones"
                                                                )
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            if (album.songs.isNotEmpty()) {
                                                                actions.playFrom(album.songs, 0)
                                                            }
                                                        },
                                                        onPlay = {
                                                            if (album.songs.isNotEmpty()) {
                                                                actions.playFrom(album.songs, 0)
                                                            }
                                                        },
                                                        onMenu = {
                                                            openDrill(
                                                                Drill.Album(
                                                                    album.key,
                                                                    album.title,
                                                                    "${album.artist} · ${album.songs.size} canciones"
                                                                )
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                            AlphabetFastScroller(
                                                keys = albums.map { it.title },
                                                onJumpToIndex = { index ->
                                                    scope.launch { albumsGridState.scrollToItem(index) }
                                                },
                                                modifier = Modifier.align(Alignment.CenterEnd)
                                                    .padding(end = 30.dp)
                                            )
                                            LazyGridScrollbar(
                                                state = albumsGridState,
                                                modifier = Modifier.align(Alignment.CenterEnd)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }
                                }
                                LibraryTab.PLAYLISTS -> {
                                    val playlistsState = rememberLazyListState()
                                    Box(modifier = Modifier.fillMaxSize()) {
                                    LazyColumn(state = playlistsState, contentPadding = PaddingValues(end = 28.dp), modifier = Modifier.fillMaxSize()) {
                                        item {
                                            PlaylistEntryRow(
                                                icon = LucideIcons.HeartFilled,
                                                iconTint = Color(0xFFE5484D),
                                                title = "Favoritas",
                                                subtitle = if (favoriteSongs.isNotEmpty()) "Tu selección"
                                                else "Toca el ♡ en tus canciones",
                                                onClick = { openDrill(Drill.Favorites) }
                                            )
                                        }
                                        item {
                                            PlaylistEntryRow(
                                                icon = LucideIcons.History,
                                                iconTint = scheme.primary,
                                                title = "Agregadas recientemente",
                                                subtitle = "Últimos 30 días",
                                                onClick = { openDrill(Drill.Recent) }
                                            )
                                        }
                                        item {
                                            PlaylistEntryRow(
                                                icon = LucideIcons.Music,
                                                iconTint = scheme.primary,
                                                title = "Playlist del día",
                                                subtitle = "30 canciones para hoy",
                                                onClick = { openDrill(Drill.Daily) }
                                            )
                                        }
                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth()
                                                    .padding(horizontal = 24.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Tus playlists",
                                                    color = scheme.onSurface,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Spacer(modifier = Modifier.weight(1f))
                                                TextButton(onClick = { showCreatePlaylist = true }) {
                                                    Text(
                                                        "Nueva playlist",
                                                        color = scheme.primary,
                                                        fontSize = 13.sp
                                                    )
                                                }
                                            }
                                        }
                                        if (state.playlists.isEmpty()) {
                                            item {
                                                EmptyTabMessage("Aún no tienes playlists. Crea la primera con el botón de arriba.")
                                            }
                                        } else {
                                            item {
                                                LazyVerticalGrid(
                                                    columns = GridCells.Adaptive(gridCellDp.dp),
                                                    contentPadding = PaddingValues(
                                                        start = 12.dp, end = 24.dp, bottom = 16.dp
                                                    ),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                        .height(
                                                            (((state.playlists.size + 3) / 4)
                                                                .coerceAtLeast(1) * (gridCellDp + 64)).dp
                                                        )
                                                ) {
                                                    gridItems(state.playlists.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }, key = { it.id }) { playlist ->
                                                        val list = playlist.songPaths
                                                            .mapNotNull { songsByPath[it] }
                                                        val dropHover = draggingSongs.isNotEmpty() &&
                                                            dragPosition?.let { pos ->
                                                                playlistDropBounds["grid:" + playlist.id]
                                                                    ?.contains(pos)
                                                            } == true
                                                        MediaGridCard(
                                                            title = playlist.name,
                                                            subtitle = "${list.size} canciones",
                                                            coverSong = list.firstOrNull(),
                                                            loadCoverBytes = actions::loadCoverBytes,
                                                            onClick = {
                                                                openDrill(Drill.PlaylistDetail(playlist.id))
                                                            },
                                                            onDoubleClick = {
                                                                if (list.isNotEmpty()) {
                                                                    actions.playFrom(list, 0)
                                                                }
                                                            },
                                                            onPlay = {
                                                                if (list.isNotEmpty()) {
                                                                    actions.playFrom(list, 0)
                                                                }
                                                            },
                                                            onMenu = {
                                                                playlistActionTarget = playlist
                                                            },
                                                            onBounds = { rect ->
                                                                playlistDropBounds["grid:" + playlist.id] = rect
                                                            },
                                                            dropHighlighted = dropHover
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    LazyListScrollbar(state = playlistsState, modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                                    }
                                }
                                LibraryTab.FOLDERS -> {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth()
                                                .padding(horizontal = 24.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Aural busca música en estas carpetas.",
                                                color = scheme.onSurfaceVariant,
                                                fontSize = 13.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = { actions.addFolder() }) {
                                                Text(
                                                    "Añadir carpeta",
                                                    color = scheme.primary,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                        if (state.folders.isEmpty()) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                EmptyTabMessage("No hay carpetas. Añade una para buscar música.")
                                            }
                                        } else {
                                            val foldersState = rememberLazyListState()
                                            Box(modifier = Modifier.fillMaxSize()) {
                                            LazyColumn(state = foldersState, contentPadding = PaddingValues(end = 28.dp), modifier = Modifier.fillMaxSize()) {
                                                items(state.folders, key = { it }) { folder ->
                                                    val count = state.songs.count { isInFolder(it, folder) }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth()
                                                            .padding(horizontal = 24.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = folder,
                                                                color = scheme.onSurface,
                                                                fontSize = 15.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "$count canciones",
                                                                color = scheme.onSurfaceVariant,
                                                                fontSize = 13.sp
                                                            )
                                                        }
                                                        TextButton(onClick = { actions.removeFolder(folder) }) {
                                                            Text(
                                                                "Quitar",
                                                                color = scheme.error,
                                                                fontSize = 13.sp
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            LazyListScrollbar(state = foldersState, modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                                            }
                                        }
                                    }
                                }
                                LibraryTab.RADIO -> StationsPc(
                                    actions = actions, query = query,
                                    onOpenRadioAural = { overlay = Overlay.RADIO_JAM },
                                    onNotice = { showNotice(it) },
                                    onOpenDetail = { openPcDetail(it) }
                                )
                                LibraryTab.PODCASTS -> PodcastsPc(
                                    actions = actions, query = query,
                                    onNotice = { showNotice(it) },
                                    onOpenDetail = { openPcDetail(it) }
                                )
                                LibraryTab.DOWNLOADS -> {
                                    DownloadsScreen(state = state, actions = actions, query = query)
                                }
                            }
                        }
                    }
                }

                        state.error?.let { error ->
                            Text(
                                text = error,
                                color = scheme.error,
                                fontSize = 13.sp,
                                modifier = Modifier.fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 8.dp)
                            )
                        }
                        AnimatedVisibility(
                            visible = notice != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                notice?.let {
                                    Text(
                                        text = it,
                                        color = scheme.onSurface,
                                        fontSize = 13.sp,
                                        modifier = Modifier.clip(CircleShape)
                                            .background(scheme.surfaceContainerHigh)
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
        }

        @Composable
        fun PcRightPanel() {
                    // ---------- Panel derecho: Ahora suena ----------
                    if (rightPanelVisible) {
                        Box(
                            Modifier.width(1.dp).fillMaxHeight()
                                .background(scheme.outlineVariant)
                        )
                        Column(
                            modifier = Modifier.width(322.dp).fillMaxHeight()
                                .onGloballyPositioned { coords ->
                                    queueDropBounds = coords.boundsInWindow()
                                }
                                .background(
                                    if (draggingSongs.isNotEmpty() &&
                                        dragPosition?.let { pos ->
                                            queueDropBounds?.contains(pos)
                                        } == true
                                    ) scheme.primary.copy(alpha = 0.14f)
                                    else scheme.surfaceContainerLow
                                )
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "AHORA SUENA",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.4.sp,
                                    color = scheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { rightPanelOpen = false }) {
                                    AuralIcon(
                                        LucideIcons.X,
                                        contentDescription = "Cerrar panel",
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            val song = state.currentSong
                            if (song == null) {
                                Spacer(Modifier.height(28.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    LogoMark(color = scheme.primary, modifier = Modifier.size(64.dp))
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        "Elige una canción",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        "Aquí verás la cola, la letra y la info sin salir de tu biblioteca.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Spacer(Modifier.height(10.dp))
                                CoverArt(
                                    bitmap = rememberCoverImage(song, actions::loadCoverBytes),
                                    modifier = Modifier.fillMaxWidth().height(238.dp)
                                        .shadow(
                                            elevation = 16.dp,
                                            shape = RoundedCornerShape(18.dp),
                                            ambientColor = scheme.primary.copy(alpha = 0.4f),
                                            spotColor = scheme.primary.copy(alpha = 0.4f)
                                        )
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { showNowPlaying = true },
                                    cornerRadius = 18.dp
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            song.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            song.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { actions.toggleFavorite(song) }) {
                                        AuralIcon(
                                            if (song.filePath in state.favorites) LucideIcons.HeartFilled
                                            else LucideIcons.Heart,
                                            contentDescription = "Favorito",
                                            tint = if (song.filePath in state.favorites) scheme.primary
                                            else scheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(scheme.surfaceContainerHigh)
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf("Cola", "Letra", "Info").forEach { label ->
                                        val selected = rightPanelTab == label
                                        Box(
                                            Modifier.weight(1f)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(
                                                    if (selected) scheme.primary
                                                    else Color.Transparent
                                                )
                                                .clickable { rightPanelTab = label }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selected) scheme.onPrimary
                                                else scheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    when (rightPanelTab) {
                                        "Letra" -> {
                                            if (rightLyricsLoading) {
                                                Box(Modifier.fillMaxSize(), Alignment.Center) {
                                                    AuralLoadingIndicator(
                                                        color = scheme.primary,
                                                        modifier = Modifier.size(30.dp)
                                                    )
                                                }
                                            } else {
                                                val cleanLyrics = rightLyrics.orEmpty()
                                                    .lineSequence()
                                                    .map { line ->
                                                        line.replace(
                                                            Regex("^\\[[0-9:.]+\\]\\s*"), ""
                                                        )
                                                    }
                                                    .filter { it.isNotBlank() }
                                                    .joinToString("\n")
                                                Text(
                                                    if (cleanLyrics.isBlank())
                                                        "Sin letra guardada para esta canción. Ábrela en pantalla completa para buscarla."
                                                    else cleanLyrics,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = scheme.onSurface,
                                                    modifier = Modifier.fillMaxSize()
                                                        .verticalScroll(rememberScrollState())
                                                )
                                            }
                                        }
                                        "Info" -> Column(
                                            modifier = Modifier.fillMaxSize()
                                                .verticalScroll(rememberScrollState()),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            listOf(
                                                "Título" to song.title,
                                                "Artista" to song.artist,
                                                "Álbum" to song.album.ifBlank { "Álbum desconocido" },
                                                "Duración" to formatDuration(song.durationMs),
                                                "Formato" to song.filePath.substringAfterLast('.', "")
                                                    .uppercase().ifBlank { "Desconocido" },
                                                "Archivo" to song.filePath.substringAfterLast('\\')
                                                    .substringAfterLast('/')
                                            ).forEach { (label, value) ->
                                                Column {
                                                    Text(
                                                        label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = scheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        value,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = scheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                        else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                                            items(state.queue.size) { index ->
                                                val item = state.queue[index]
                                                val current = index == state.currentIndex
                                                Row(
                                                    modifier = Modifier.fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(
                                                            if (current) scheme.primaryContainer
                                                            else Color.Transparent
                                                        )
                                                        .clickable { actions.playQueueIndex(index) }
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        if (current && state.isPlaying) "▶" else "${index + 1}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (current) scheme.onPrimaryContainer
                                                        else scheme.onSurfaceVariant,
                                                        modifier = Modifier.width(26.dp)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            item.title,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (current) scheme.onPrimaryContainer
                                                            else scheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            item.artist,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = scheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        formatDuration(item.durationMs),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = scheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
        }

        @Composable
        fun PcTransport() {
                // ---------- Transporte inferior fijo ----------
                Box(
                    Modifier.fillMaxWidth().height(1.dp)
                        .background(scheme.outlineVariant)
                )
                val transportSong = state.currentSong
                if (transportSong != null) {
                    MiniPlayer(
                        song = transportSong,
                        isPlaying = state.isPlaying,
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        loadCoverBytes = actions::loadCoverBytes,
                        onOpen = { showNowPlaying = true },
                        onTogglePlay = { actions.togglePlay() },
                        muted = state.muted,
                        volume = state.volume,
                        onToggleMute = { actions.toggleMute() },
                        onPrevious = { actions.previous() },
                        onNext = { actions.next() },
                        shuffleEnabled = state.shuffleEnabled,
                        onToggleShuffle = { actions.toggleShuffle() },
                        repeatMode = state.repeatMode,
                        onCycleRepeat = { actions.cycleRepeatMode() },
                        isBuffering = transportSong.isOnline &&
                            (state.onlineLoading || state.isBuffering),
                        isFavorite = transportSong.filePath in state.favorites,
                        onToggleFavorite = { actions.toggleFavorite(transportSong) },
                        onSeek = { actions.seek(it) }
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .background(scheme.surfaceContainerLow)
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LogoMark(color = scheme.primary, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "Sin reproducción",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                            Text(
                                "Elige una canción y Aural se encarga del resto.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
        }

        @Composable
        fun androidx.compose.foundation.layout.BoxScope.PcOverlays() {
            // ---- Barras de multiselección (deslizan desde arriba/abajo) ----
            AnimatedVisibility(
                visible = selectionMode,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                SelectionTopBar(
                    count = selectedSongs.size,
                    onClear = { clearSelection() },
                    onSelectAll = {
                        selectedSongs = selectionScope.map { it.filePath }.toSet()
                    }
                )
            }
            AnimatedVisibility(
                visible = selectionMode && selectedSongs.isNotEmpty(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                SelectionBottomBar(
                    onAddToPlaylist = { showSelectionPlaylists = true },
                    onAddToQueue = {
                        actions.enqueueAll(selectedList)
                        showNotice("Añadidas a la cola")
                        clearSelection()
                    },
                    onFavorite = {
                        actions.addFavorites(selectedList)
                        showNotice("Añadidas a favoritas")
                        clearSelection()
                    },
                    onDelete = { showDeleteSelection = true }
                )
            }

            if (!state.auriSeen && !state.scanning) {
                AuriOnboardingPc(onDone = { actions.markAuriSeen() })
            }

            // ---- Now Playing completo ----
            // El Box se traga los clics en zonas vacías: sin esto caen
            // en la biblioteca de atrás (igual que pasaba en el móvil).
            if (showNowPlaying && state.currentSong != null) {
                Box(
                    modifier = Modifier.fillMaxSize().background(scheme.background)
                        .clickable(
                            indication = null,
                            interactionSource = npClickSource
                        ) {}
                ) {
                    NowPlayingScreen(
                        state = state,
                        actions = actions,
                        onDismiss = { showNowPlaying = false },
                        onNotice = { showNotice(it) },
                        sessionLabel = sessionLabel,
                        onOpenParty = {
                            showNowPlaying = false
                            overlay = Overlay.RADIO_JAM
                        }
                    )
                }
            }

            // ---- Hoja de opciones de canción ----
            menuSong?.let { song ->
                SongMenuSheet(
                    song = song,
                    playlists = state.playlists,
                    isFavorite = song.filePath in state.favorites,
                    fromPlaylistId = menuFromPlaylistId,
                    onDismiss = { menuSong = null },
                    onEnqueue = {
                        actions.enqueue(song)
                        showNotice("Añadida a la cola")
                        menuSong = null
                    },
                    onToggleFavorite = { actions.toggleFavorite(song) },
                    onShareAuralLink = {
                        actions.copyText(AuralLink.shareText(song.title, song.artist))
                        showNotice("Enlace copiado")
                        menuSong = null
                    },
                    onAddToPlaylist = { id -> actions.addToPlaylist(id, song) },
                    onCreateAndAdd = { name -> actions.createPlaylistAndAdd(name, song) },
                    onRemoveFromPlaylist = {
                        menuFromPlaylistId?.let { actions.removeFromPlaylist(it, song) }
                        menuSong = null
                    },
                    onPlay = {
                        val list = selectionScope.ifEmpty { state.songs }
                        val index = list.indexOfFirst { it.filePath == song.filePath }
                        if (index >= 0) actions.playFrom(list, index)
                        else actions.playFrom(listOf(song), 0)
                        menuSong = null
                    },
                    onGoArtist = {
                        tab = LibraryTab.ARTISTS
                        openDrill(Drill.Artist(song.artist))
                        menuSong = null
                    },
                    onGoAlbum = {
                        val album = albums.firstOrNull {
                            it.title.equals(song.album, ignoreCase = true) &&
                                it.artist.equals(song.artist, ignoreCase = true)
                        }
                        if (album != null) {
                            tab = LibraryTab.ALBUMS
                            openDrill(
                                Drill.Album(
                                    album.key, album.title,
                                    "${album.artist} · ${album.songs.size} canciones"
                                )
                            )
                        }
                        menuSong = null
                    },
                    onReveal = {
                        actions.revealInExplorer(song.filePath)
                        menuSong = null
                    }
                )
            }
        }

        // Chip que sigue al ratón al arrastrar canciones.
        val dragPos = dragPosition
        if (draggingSongs.isNotEmpty() && dragPos != null) {
            Box(
                modifier = Modifier.offset {
                    IntOffset(
                        (dragPos.x + 14f).roundToInt(),
                        (dragPos.y + 14f).roundToInt()
                    )
                }
                    .clip(RoundedCornerShape(12.dp))
                    .background(scheme.primary)
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(
                    text = if (draggingSongs.size == 1) draggingSongs.first().title
                    else "${draggingSongs.size} canciones",
                    color = scheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 260.dp)
                )
            }
        }

        // ---------- Diálogos ----------
        if (showCreatePlaylist) {
            NamePlaylistDialog(
                title = "Nueva playlist",
                confirmLabel = "Crear",
                initialName = "",
                onConfirm = { name ->
                    actions.createPlaylist(name)
                    showCreatePlaylist = false
                },
                onDismiss = { showCreatePlaylist = false }
            )
        }
        renameTarget?.let { playlist ->
            NamePlaylistDialog(
                title = "Renombrar playlist",
                confirmLabel = "Guardar",
                initialName = playlist.name,
                onConfirm = { name ->
                    actions.renamePlaylist(playlist.id, name)
                    renameTarget = null
                },
                onDismiss = { renameTarget = null }
            )
        }
        deleteTarget?.let { playlist ->
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text("Eliminar playlist") },
                text = {
                    Text("Se eliminará la lista «${playlist.name}». Las canciones no se borran, solo la lista.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            actions.deletePlaylist(playlist.id)
                            deleteTarget = null
                            drill = null
                        }
                    ) {
                        Text("Eliminar", color = scheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") }
                }
            )
        }
        playlistActionTarget?.let { playlist ->
            val list = playlist.songPaths.mapNotNull { songsByPath[it] }
            AlertDialog(
                onDismissRequest = { playlistActionTarget = null },
                title = { Text(playlist.name) },
                text = {
                    Column {
                        TextButton(onClick = {
                            playlistActionTarget = null
                            openDrill(Drill.PlaylistDetail(playlist.id))
                        }) { Text("Abrir") }
                        TextButton(
                            enabled = list.isNotEmpty(),
                            onClick = {
                                playlistActionTarget = null
                                if (list.isNotEmpty()) actions.playFrom(list, 0)
                            }
                        ) { Text("Reproducir") }
                        TextButton(onClick = {
                            playlistActionTarget = null
                            renameTarget = playlist
                        }) { Text("Renombrar") }
                        TextButton(onClick = {
                            playlistActionTarget = null
                            deleteTarget = playlist
                        }) { Text("Eliminar", color = scheme.error) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { playlistActionTarget = null }) {
                        Text("Cerrar")
                    }
                }
            )
        }
        addSongsTarget?.let { playlist ->
            AddSongsDialog(
                allSongs = state.songs,
                alreadyIn = playlist.songPaths.toSet(),
                onAdd = { songs ->
                    actions.addAllToPlaylist(playlist.id, songs)
                    addSongsTarget = null
                },
                onDismiss = { addSongsTarget = null }
            )
        }
        if (showSelectionPlaylists) {
            AddToPlaylistDialog(
                songs = selectedList,
                playlists = state.playlists,
                onAdd = { id ->
                    actions.addAllToPlaylist(id, selectedList)
                    showSelectionPlaylists = false
                    clearSelection()
                },
                onCreateAndAdd = { name ->
                    actions.createPlaylistAndAddAll(name, selectedList)
                    showSelectionPlaylists = false
                    clearSelection()
                },
                onDismiss = { showSelectionPlaylists = false }
            )
        }
        if (showDeleteSelection) {
            val count = selectedSongs.size
            AlertDialog(
                onDismissRequest = { showDeleteSelection = false },
                title = { Text("¿Eliminar ${if (count == 1) "esta canción" else "$count canciones"}?") },
                text = {
                    Text(
                        if (count == 1) "Se borrará el archivo de tu PC."
                        else "Se borrarán los archivos de tu PC."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            actions.deleteSongs(selectedList)
                            showDeleteSelection = false
                            clearSelection()
                        }
                    ) {
                        Text("Eliminar", color = scheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteSelection = false }) { Text("Cancelar") }
                }
            )
        }
        if (showUpdateDialog) {
            AlertDialog(
                onDismissRequest = { showUpdateDialog = false },
                title = { Text("Buscar actualizaciones") },
                text = {
                    Text(
                        "Versión instalada: $versionName\n\n" +
                            "Las actualizaciones de la versión Windows se publican " +
                            "en GitHub. Desde ahí descargas el instalador nuevo."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        showUpdateDialog = false
                        actions.openUrl(AURAL_GITHUB_RELEASES_URL)
                    }) { Text("Abrir GitHub") }
                },
                dismissButton = {
                    TextButton(onClick = { showUpdateDialog = false }) { Text("Cerrar") }
                }
            )
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    when (event.key) {
                        Key.CtrlLeft, Key.CtrlRight ->
                            ctrlDown = event.type == KeyEventType.KeyDown
                        Key.ShiftLeft, Key.ShiftRight ->
                            shiftDown = event.type == KeyEventType.KeyDown
                        else -> Unit
                    }
                    if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
                        when (event.key) {
                            Key.K -> { searchFocusRequester.requestFocus(); true }
                            Key.Q -> {
                                if (rightPanelFits) {
                                    rightPanelOpen = !rightPanelOpen
                                } else {
                                    showNotice(
                                        "Amplía la ventana para abrir Ahora suena"
                                    )
                                }
                                true
                            }
                            Key.L -> {
                                if (rightPanelFits) {
                                    rightPanelOpen = true
                                    rightPanelTab = "Letra"
                                } else {
                                    showNotice(
                                        "Amplía la ventana para abrir Ahora suena"
                                    )
                                }
                                true
                            }
                            Key.A -> {
                                if (!searchFocused && selectionScope.isNotEmpty()) {
                                    selectionModeActive = true
                                    selectedSongs = selectionScope.map { it.filePath }.toSet()
                                    true
                                } else false
                            }
                            Key.B -> { sidebarCollapsed = !sidebarCollapsed; true }
                            // Transporte de escritorio: Ctrl+→/← salta
                            // de pista, Ctrl+↑/↓ sube o baja el volumen.
                            Key.DirectionRight -> {
                                if (!searchFocused && state.currentSong != null) {
                                    actions.next()
                                    true
                                } else false
                            }
                            Key.DirectionLeft -> {
                                if (!searchFocused && state.currentSong != null) {
                                    actions.previous()
                                    true
                                } else false
                            }
                            Key.DirectionUp -> {
                                actions.setVolume((state.volume + 5).coerceIn(0, 100))
                                true
                            }
                            Key.DirectionDown -> {
                                actions.setVolume((state.volume - 5).coerceIn(0, 100))
                                true
                            }
                            Key.One, Key.Two, Key.Three, Key.Four, Key.Five,
                            Key.Six, Key.Seven, Key.Eight, Key.Nine -> {
                                val index = listOf(
                                    Key.One, Key.Two, Key.Three, Key.Four, Key.Five,
                                    Key.Six, Key.Seven, Key.Eight, Key.Nine
                                ).indexOf(event.key)
                                overlay = null
                                openTab(LibraryTab.entries[index])
                                true
                            }
                            else -> false
                        }
                    } else if (event.type == KeyEventType.KeyDown &&
                        event.key == Key.Delete && selectionMode
                    ) {
                        showDeleteSelection = true
                        true
                    } else if (event.type == KeyEventType.KeyDown &&
                        event.key == Key.Enter && selectionMode &&
                        selectionScope.isNotEmpty() && !searchFocused
                    ) {
                        val first = selectionScope.firstOrNull {
                            it.filePath in selectedSongs
                        }
                        if (first != null) {
                            actions.playFrom(
                                selectionScope,
                                selectionScope.indexOf(first)
                            )
                            true
                        } else false
                    } else if (event.type == KeyEventType.KeyDown &&
                        (event.key == Key.F11 ||
                            (event.isCtrlPressed && event.key == Key.Enter)) &&
                        state.currentSong != null && !searchFocused
                    ) {
                        showNowPlaying = !showNowPlaying
                        true
                    } else if (event.type == KeyEventType.KeyDown &&
                        event.key == Key.Spacebar && !searchFocused &&
                        overlay == null && menuSong == null &&
                        !showCreatePlaylist && renameTarget == null
                    ) {
                        actions.togglePlay()
                        true
                    } else if (event.type == KeyEventType.KeyDown && !searchFocused &&
                        !showNowPlaying && overlay == null && menuSong == null &&
                        !showCreatePlaylist && renameTarget == null &&
                        (event.key == Key.DirectionLeft || event.key == Key.DirectionRight ||
                            event.key == Key.M) &&
                        state.currentSong != null
                    ) {
                        // Flechas ←/→: saltar 5 s. M: silencio.
                        if (event.key == Key.M) {
                            actions.toggleMute()
                            true
                        } else {
                            val duration = state.durationMs
                            if (duration > 0L) {
                                val delta = if (event.key == Key.DirectionRight) 5_000L else -5_000L
                                val target = (state.positionMs + delta).coerceIn(0L, duration)
                                actions.seek(target.toFloat() / duration.toFloat())
                                true
                            } else false
                        }
                    } else if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        when {
                            selectionMode -> {
                                clearSelection()
                                true
                            }
                            showNowPlaying -> {
                                showNowPlaying = false
                                true
                            }
                            pcDetail != null -> {
                                pcDetail = null
                                true
                            }
                            drill != null -> {
                                drill = null
                                true
                            }
                            overlay != null -> {
                                overlay = null
                                true
                            }
                            else -> false
                        }
                    } else false
                }
        ) {
            // Ancho real de la ventana para el auto-repliegue del
            // panel derecho; SideEffect para no escribir estado
            // durante la composición.
            val measuredWidth = maxWidth
            SideEffect {
                if (windowWidth != measuredWidth) windowWidth = measuredWidth
            }
            Column(modifier = Modifier.fillMaxSize().background(scheme.background)) {
                val inDetailPage = drill != null || pcDetail != null || overlay != null
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    PcSidebar()

                    // ---------- Centro ancho ----------
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        PcCenterHeader(inDetailPage)
                        PcCenterContent(Modifier.weight(1f))
                    }

                    PcRightPanel()
                }

                PcTransport()
            }

            PcOverlays()
        }
    }
}

/** Fila de entrada fija o playlist en la pestaña Playlists. */
@Composable
private fun PlaylistEntryRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(scheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            AuralIcon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = scheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = scheme.onSurfaceVariant,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(text = "›", color = scheme.onSurfaceVariant, fontSize = 20.sp)
    }
}

/**
 * Mini-reproductor flotante como el de Android: progreso fino arriba,
 * portada, título/artista y solo play/pausa. Tocar la tarjeta abre
 * el Now Playing completo.
 */
/**
 * MiniPlayer con controles completos (pedido de Dahel): anterior/
 * siguiente, aleatorio, repetir rotando apagado → todo → una,
 * favorito y barra de progreso arrastrable, sin abrir el Now
 * Playing. Tocar portada/título sí lo abre. El estado es el mismo
 * que el del Now Playing (sale de PlaybackState).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    loadCoverBytes: (Song) -> ByteArray?,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    muted: Boolean,
    volume: Int,
    onToggleMute: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    shuffleEnabled: Boolean,
    onToggleShuffle: () -> Unit,
    repeatMode: RepeatMode,
    onCycleRepeat: () -> Unit,
    isBuffering: Boolean = false,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSeek: (Float) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var dragging by remember(song.filePath) { mutableStateOf(false) }
    var dragFraction by remember(song.filePath) { mutableStateOf(0f) }
    val progress = if (dragging) dragFraction
    else if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    else 0f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(scheme.surfaceContainerLow, scheme.surface)
                )
            )
    ) {
        Column {
            // Barra de progreso arrastrable para buscar en la canción.
            Slider(
                value = progress,
                onValueChange = {
                    dragFraction = it.coerceIn(0f, 1f)
                    dragging = true
                },
                onValueChangeFinished = {
                    dragging = false
                    onSeek(dragFraction)
                },
                modifier = Modifier.fillMaxWidth().height(18.dp)
                    .padding(horizontal = 8.dp),
                colors = SliderDefaults.colors(
                    thumbColor = scheme.primary,
                    activeTrackColor = scheme.primary,
                    inactiveTrackColor = scheme.surfaceVariant
                ),
                thumb = {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(scheme.primary)
                    )
                },
                track = { sliderState ->
                    val fraction = sliderState.value.coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(
                                scheme.surfaceVariant,
                                shape = RoundedCornerShape(2.dp)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .background(
                                    scheme.primary,
                                    shape = RoundedCornerShape(2.dp)
                                )
                        )
                    }
                }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Portada + título abren el Now Playing; los botones no.
                Row(
                    modifier = Modifier.weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpen() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                        bitmap = rememberCoverImage(song, loadCoverBytes),
                        modifier = Modifier.size(42.dp),
                        cornerRadius = 7.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.basicMarquee()
                        )
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    AuralIcon(
                        imageVector = if (isFavorite) LucideIcons.HeartFilled
                        else LucideIcons.Heart,
                        contentDescription = "Favorito",
                        tint = if (isFavorite) scheme.primary
                        else scheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onToggleShuffle) {
                    AuralIcon(
                        imageVector = LucideIcons.Shuffle,
                        contentDescription = "Aleatorio",
                        tint = if (shuffleEnabled) scheme.primary
                        else scheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onPrevious) {
                    AuralIcon(
                        imageVector = AuralIcons.SkipPrevious,
                        contentDescription = "Anterior",
                        tint = scheme.onSurface,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = onTogglePlay) {
                    if (isBuffering) {
                        AuralLoadingIndicator(modifier = Modifier.size(22.dp),
                            color = scheme.primary)
                    } else AuralIcon(
                        imageVector = if (isPlaying) AuralIcons.Pause
                        else AuralIcons.Play,
                        contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                        tint = scheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                IconButton(onClick = onNext) {
                    AuralIcon(
                        imageVector = AuralIcons.SkipNext,
                        contentDescription = "Siguiente",
                        tint = scheme.onSurface,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat) {
                    AuralIcon(
                        imageVector = if (repeatMode == RepeatMode.ONE) {
                            LucideIcons.Repeat1
                        } else {
                            LucideIcons.Repeat
                        },
                        contentDescription = "Repetir",
                        tint = if (repeatMode != RepeatMode.OFF) scheme.primary
                        else scheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
                // Bocina: suena o silenciada según el estado real
                // (misma regla que en el Now Playing).
                IconButton(onClick = onToggleMute) {
                    AuralIcon(
                        imageVector = if (muted || volume == 0) {
                            LucideIcons.VolumeX
                        } else {
                            LucideIcons.Volume2
                        },
                        contentDescription = if (muted) "Activar sonido"
                        else "Silenciar",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/** Saludo según la hora, como en Android (sin nombre guardado todavía en PC). */
private fun greetingForHour(): String = when (SystemDates.hour()) {
    in 5..11 -> "Buenos días"
    in 12..17 -> "Buenas tardes"
    else -> "Buenas noches"
}


private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val seconds = (totalSeconds % 60).toString().padStart(2, '0')
    return "${totalSeconds / 60}:$seconds"
}
