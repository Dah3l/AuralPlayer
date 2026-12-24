// Pantalla principal de AuralPlayer para PC: cabecera con logo y
// saludo, búsqueda, pills de pestañas, biblioteca fiel a la app
// Android (canciones con barra A-Z, cuadrículas de artistas/álbumes,
// playlists con entradas fijas, carpetas), multiselección, hoja de
// opciones de canción, MiniPlayer compacto y Now Playing completo.
package com.aural.player.shared

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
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
 * Puente Jam de PC: la PC aún no reproduce online por videoId
 * (su motor es de archivos/descargas), así que es honesto:
 * canPlayOnline false, la sala y el chat funcionan y la pantalla
 * avisa de que el audio en vivo hoy es del teléfono.
 */
private object DesktopJamBridge : JamPlaybackBridge {
    override val canPlayOnline: Boolean = false
    override suspend fun playTracks(
        tracks: List<JamTrack>,
        startIndex: Int,
        positionMs: Long,
        playing: Boolean
    ) = Unit
    override suspend fun replaceUpcoming(tracks: List<JamTrack>) = Unit
    override fun setPlaying(playing: Boolean) = Unit
    override fun seekTo(positionMs: Long) = Unit
    override fun currentVideoId(): String? = null
    override fun currentPositionMs(): Long = 0L
    override fun isPlaying(): Boolean = false
    override fun isBuffering(): Boolean = false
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
        // Periodo del filtro de Agregadas recientemente (como en
        // Android: semana / mes / año / todas; por defecto, mes).
        var recentPeriod by remember { mutableStateOf(RecentPeriod.MONTH) }
        // Tapón de clics del Now Playing (ver el Box de abajo).
        val npClickSource = remember { MutableInteractionSource() }
        var showUpdateDialog by remember { mutableStateOf(false) }
        var notice by remember { mutableStateOf<String?>(null) }
        var selectedSongs by remember { mutableStateOf<Set<String>>(emptySet()) }
        var showSelectionPlaylists by remember { mutableStateOf(false) }
        var showDeleteSelection by remember { mutableStateOf(false) }
        var top50 by remember { mutableStateOf<List<TopSong>?>(null) }
        var homeStats by remember { mutableStateOf<HomeStats?>(null) }
        val radioJam = remember { RadioJamController(DesktopJamBridge) }

        val selectionMode = selectedSongs.isNotEmpty()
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
            selectedSongs = if (song.filePath in selectedSongs) {
                selectedSongs - song.filePath
            } else {
                selectedSongs + song.filePath
            }
        }

        fun clearSelection() {
            selectedSongs = emptySet()
        }

        fun openTab(next: LibraryTab) {
            tab = next
            drill = null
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
            clearSelection()
        }

        // La búsqueda filtra canciones, artistas y álbumes.
        val visibleSongs = remember(state.songs, query) {
            if (query.isBlank()) {
                state.songs
            } else {
                state.songs.filter { song ->
                    song.title.contains(query, ignoreCase = true) ||
                        song.artist.contains(query, ignoreCase = true) ||
                        song.album.contains(query, ignoreCase = true)
                }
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
                homeStats = runCatching { actions.loadHomeStats() }
                    .getOrDefault(HomeStats())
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
                val group = albums.firstOrNull { it.key == current.key }
                Triple(current.title, current.subtitle, group?.songs ?: emptyList())
            }
            is Drill.Artist -> {
                // El nombre puede ser un participante del tag
                // (Estadísticas/Inicio), no el tag entero.
                val list = artists.firstOrNull {
                    it.first.equals(current.name, ignoreCase = true)
                }?.second ?: state.songs.filter { song ->
                    splitArtistNames(song.artist).any {
                        it.equals(current.name, ignoreCase = true)
                    }
                }.sortedBy { it.title.lowercase() }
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
        val selectionScope: List<Song> = when {
            drillData != null -> drillData.third
            tab == LibraryTab.SONGS -> visibleSongs
            else -> emptyList()
        }
        val selectedList = remember(selectedSongs, state.songs) {
            state.songs.filter { it.filePath in selectedSongs }
        }

        // Estados de scroll (la barra A-Z salta en ellos).
        val songsListState = rememberLazyListState()
        val artistsGridState = rememberLazyGridState()
        val albumsGridState = rememberLazyGridState()

        // La fila de pills se desplaza sola para mostrar la pestaña activa.
        val pillsListState = rememberLazyListState()
        LaunchedEffect(tab) {
            val layout = pillsListState.layoutInfo
            val item = layout.visibleItemsInfo.firstOrNull { it.index == tab.ordinal }
            val fullyVisible = item != null && item.offset >= 0 &&
                item.offset + item.size <= layout.viewportEndOffset
            if (!fullyVisible) pillsListState.animateScrollToItem(tab.ordinal)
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

        Box(
            modifier = Modifier.fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        when {
                            selectionMode -> {
                                clearSelection()
                                true
                            }
                            showNowPlaying -> {
                                showNowPlaying = false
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
            Column(modifier = Modifier.fillMaxSize().background(scheme.background)) {
                // En páginas de detalle (Top 10, playlist, álbum, artista,
                // Temas, Apoyar, Contacto, Ajustes) la biblioteca se esconde:
                // la página ocupa todo, como en el móvil.
                val inDetailPage = drill != null || overlay != null
                if (!inDetailPage) {
                // ---- Cabecera fija: logo + Aural, saludo debajo, menú ⋮ ----
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 12.dp, bottom = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LogoMark(
                            color = scheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Aural",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.primary
                        )
                        if (isHalloweenWindow()) {
                            Spacer(Modifier.width(6.dp))
                            Text(text = "🎃", fontSize = 28.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        // Aural Party fijo junto al ⋮, como en el móvil.
                        IconButton(onClick = { overlay = Overlay.RADIO_JAM }) {
                            AuralIcon(
                                imageVector = LucideIcons.Users,
                                contentDescription = "Aural Party",
                                tint = scheme.onSurfaceVariant
                            )
                        }
                        Box {
                            IconButton(onClick = { showGeneralMenu = true }) {
                                AuralIcon(
                                    imageVector = AuralIcons.MoreVert,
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
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = greetingForHour(),
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurfaceVariant
                    )
                }

                // ---- Búsqueda de la biblioteca (oculta en Descargas,
                // que tiene su propio buscador) ----
                if (tab != LibraryTab.DOWNLOADS) {
                val darkBackground = isDarkBackground(scheme.background)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(
                            if (darkBackground) scheme.surfaceContainer
                            else scheme.surfaceVariant
                        )
                        .border(
                            width = if (searchFocused) 2.dp else 1.dp,
                            color = if (searchFocused) scheme.primary else scheme.outline,
                            shape = MaterialTheme.shapes.large
                        )
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Canciones, artistas o álbumes…") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        trailingIcon = {
                            if (query.isEmpty()) {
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
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    AuralIcon(
                                        AuralIcons.Close,
                                        contentDescription = "Borrar búsqueda",
                                        tint = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { searchFocused = it.isFocused }
                    )
                }
                }

                // ---- Pills de filtros ----
                LazyRow(
                    state = pillsListState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    items(LibraryTab.entries.size) { i ->
                        val entry = LibraryTab.entries[i]
                        val selected = tab == entry
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) scheme.primary
                                    else scheme.surfaceVariant
                                )
                                .clickable { openTab(entry) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = entry.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) scheme.onPrimary
                                else scheme.onSurfaceVariant
                            )
                        }
                    }
                }
                // Selector Locales/En línea fijo como en el móvil:
                // visible en Canciones, Artistas, Álbumes, Playlists,
                // Emisoras y Podcasts. En PC el lado En línea aún no
                // tiene motor: estado honesto, nunca botón mudo.
                if (tab in setOf(
                        LibraryTab.SONGS, LibraryTab.ARTISTS, LibraryTab.ALBUMS,
                        LibraryTab.PLAYLISTS, LibraryTab.RADIO, LibraryTab.PODCASTS
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(scheme.surfaceContainerHigh)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(false to "Locales", true to "En línea").forEach { (online, label) ->
                            val selected = searchOnline == online
                            Box(
                                Modifier.weight(1f)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) scheme.primary else Color.Transparent
                                    )
                                    .clickable { searchOnline = online }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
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

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                            playbackSupported = false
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
                            }
                        )
                        null -> {
                            val data = drillData
                            if (data != null) {
                                val (drillTitle, drillSubtitle, drillSongs) = data
                                val playlistId =
                                    (drill as? Drill.PlaylistDetail)?.id
                                val playlist =
                                    playlistId?.let { id -> state.playlists.firstOrNull { it.id == id } }
                                DrillView(
                                    title = drillTitle,
                                    subtitle = drillSubtitle,
                                    songs = drillSongs,
                                    coverSong = drillSongs.firstOrNull(),
                                    loadCoverBytes = actions::loadCoverBytes,
                                    onBack = { drill = null },
                                    onPlayAll = {
                                        if (drillSongs.isNotEmpty()) actions.playFrom(drillSongs, 0)
                                    },
                                    onShuffle = {
                                        if (drillSongs.isNotEmpty()) actions.playShuffled(drillSongs)
                                    },
                                    onSongClick = { song -> playOrToggle(drillSongs, song) },
                                    onSongLongPress = { song -> toggleSelect(song) },
                                    onSongMenu = { song -> openSongMenu(song, playlistId) },
                                    playingSongId = state.currentSong?.filePath,
                                    selectionMode = selectionMode,
                                    selectedSongs = selectedSongs,
                                    onAddClick = if (playlist != null) {
                                        { addSongsTarget = playlist }
                                    } else null,
                                    recentPeriod = if (drill == Drill.Recent) recentPeriod else null,
                                    onRecentPeriodChange = { recentPeriod = it },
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
                            } else if (searchOnline && tab in setOf(
                                    LibraryTab.SONGS, LibraryTab.ARTISTS, LibraryTab.ALBUMS,
                                    LibraryTab.PLAYLISTS, LibraryTab.RADIO, LibraryTab.PODCASTS
                                )
                            ) {
                                // Base espejo: la vista En línea existe con
                                // su sitio exacto; el motor llega en el
                                // bloque online. Nada de botones mudos.
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EmptyTabMessage(
                                        "En línea llega a PC en un bloque siguiente. " +
                                            "Mientras, tu música local sigue aquí en Locales."
                                    )
                                }
                            } else when (tab) {
                                LibraryTab.HOME -> {
                                    if (query.isNotBlank()) {
                                        SongList(
                                            songs = visibleSongs,
                                            listState = songsListState,
                                            playingSongId = state.currentSong?.filePath,
                                            selectionMode = selectionMode,
                                            selectedSongs = selectedSongs,
                                            onSongClick = { song ->
                                                playOrToggle(visibleSongs, song)
                                            },
                                            onSongLongPress = { song -> toggleSelect(song) },
                                            onSongMenu = { song -> openSongMenu(song) },
                                            loadCoverBytes = actions::loadCoverBytes
                                        )
                                    } else {
                                        HomeScreen(
                                            stats = homeStats,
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
                                            onOpenDownloads = { openTab(LibraryTab.DOWNLOADS) }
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
                                            SongList(
                                                songs = visibleSongs,
                                                listState = songsListState,
                                                playingSongId = state.currentSong?.filePath,
                                                selectionMode = selectionMode,
                                                selectedSongs = selectedSongs,
                                                onSongClick = { song ->
                                                    playOrToggle(visibleSongs, song)
                                                },
                                                onSongLongPress = { song -> toggleSelect(song) },
                                                onSongMenu = { song -> openSongMenu(song) },
                                                loadCoverBytes = actions::loadCoverBytes,
                                                header = if (query.isBlank()) {
                                                    {
                                                        MostPlayedSection(
                                                            cards = paraTiCards,
                                                            loadCoverBytes = actions::loadCoverBytes
                                                        )
                                                    }
                                                } else null
                                            )
                                            AlphabetFastScroller(
                                                keys = visibleSongs.map { it.title },
                                                onJumpToIndex = { index ->
                                                    scope.launch { songsListState.scrollToItem(index) }
                                                },
                                                modifier = Modifier.align(Alignment.CenterEnd)
                                                    .padding(end = 14.dp)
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
                                                columns = GridCells.Adaptive(160.dp),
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
                                                        onClick = { openDrill(Drill.Artist(name)) }
                                                    )
                                                }
                                            }
                                            AlphabetFastScroller(
                                                keys = artists.map { it.first },
                                                onJumpToIndex = { index ->
                                                    scope.launch { artistsGridState.scrollToItem(index) }
                                                },
                                                modifier = Modifier.align(Alignment.CenterEnd)
                                                    .padding(end = 14.dp)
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
                                                columns = GridCells.Adaptive(160.dp),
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
                                                    .padding(end = 14.dp)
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
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        item {
                                            PlaylistEntryRow(
                                                icon = AuralIcons.Heart,
                                                iconTint = Color(0xFFE5484D),
                                                title = "Favoritas",
                                                subtitle = if (favoriteSongs.isNotEmpty()) "Tu selección"
                                                else "Toca el ♡ en tus canciones",
                                                onClick = { openDrill(Drill.Favorites) }
                                            )
                                        }
                                        item {
                                            PlaylistEntryRow(
                                                icon = AuralIcons.Clock,
                                                iconTint = scheme.primary,
                                                title = "Agregadas recientemente",
                                                subtitle = "Últimos 30 días",
                                                onClick = { openDrill(Drill.Recent) }
                                            )
                                        }
                                        item {
                                            PlaylistEntryRow(
                                                icon = AuralIcons.MusicNote,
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
                                            items(state.playlists, key = { it.id }) { playlist ->
                                                val count = playlist.songPaths.count { songsByPath.containsKey(it) }
                                                PlaylistEntryRow(
                                                    icon = AuralIcons.MusicNote,
                                                    iconTint = scheme.onSurfaceVariant,
                                                    title = playlist.name,
                                                    subtitle = "$count canciones",
                                                    onClick = { openDrill(Drill.PlaylistDetail(playlist.id)) }
                                                )
                                            }
                                        }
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
                                            LazyColumn(modifier = Modifier.fillMaxSize()) {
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
                                        }
                                    }
                                }
                                LibraryTab.RADIO -> {
                                    // Espejo móvil: Emisoras con su pestaña y
                                    // acceso a Radio Aural/Party ya funcional.
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        AuralIcon(
                                            LucideIcons.Radio,
                                            contentDescription = "Emisoras",
                                            tint = scheme.primary,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        EmptyTabMessage(
                                            "Las emisoras llegan a PC en un bloque siguiente. " +
                                                "Radio Aural y Aural Party ya están en el icono de personas de arriba."
                                        )
                                    }
                                }
                                LibraryTab.PODCASTS -> {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        AuralIcon(
                                            LucideIcons.Mic,
                                            contentDescription = "Podcasts",
                                            tint = scheme.primary,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        EmptyTabMessage(
                                            "Los podcasts llegan a PC en un bloque siguiente."
                                        )
                                    }
                                }
                                LibraryTab.DOWNLOADS -> {
                                    DownloadsScreen(state = state, actions = actions)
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
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)
                    )
                }

                // Aviso breve (enlace copiado, guardado, etc.)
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

                state.currentSong?.let { song ->
                    MiniPlayer(
                        song = song,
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
                        isFavorite = song.filePath in state.favorites,
                        onToggleFavorite = { actions.toggleFavorite(song) },
                        onSeek = { actions.seek(it) }
                    )
                }
            }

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
                visible = selectionMode,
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
                        onNotice = { showNotice(it) }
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
                    }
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
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(scheme.surfaceContainer, scheme.surface)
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
                        imageVector = if (isFavorite) AuralIcons.Heart
                        else AuralIcons.HeartOutline,
                        contentDescription = "Favorito",
                        tint = if (isFavorite) scheme.primary
                        else scheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onToggleShuffle) {
                    AuralIcon(
                        imageVector = AuralIcons.Shuffle,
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
                    AuralIcon(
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
                            AuralIcons.RepeatOne
                        } else {
                            AuralIcons.Repeat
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
                            AuralIcons.VolumeOff
                        } else {
                            AuralIcons.VolumeUp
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
