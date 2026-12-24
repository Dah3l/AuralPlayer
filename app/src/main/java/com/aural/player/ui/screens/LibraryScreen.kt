// Biblioteca principal con pestañas: Canciones, Artistas, Álbumes y Playlists
package com.aural.player.ui.screens

import android.os.Build
import com.aural.player.shared.AuralLoadingIndicator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Canvas
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.PI
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.AuralViewModel
import com.aural.player.data.AuralMoodOption
import com.aural.player.data.Playlist
import com.aural.player.data.Song
import com.aural.player.data.TopArtist
import com.aural.player.data.WeekStats
import com.aural.player.data.affiliateFollowKey
import com.aural.player.data.birthdayDisplayName
import com.aural.player.data.greetingDisplayName
import com.aural.player.data.isBirthdayToday
import com.aural.player.data.todayDateKey
import com.aural.player.ui.components.BirthdayModal
import com.aural.player.ui.components.CoverArt
import com.aural.player.ui.components.AuriImage
import com.aural.player.ui.components.AuriPose
import com.aural.player.ui.components.auriSeasonalGreeting
import com.aural.player.ui.components.AuriNoelLetterDialog
import com.aural.player.ui.components.AuriNoelLetterEntry
import com.aural.player.ui.components.auriNoelLetterKey
import com.aural.player.ui.components.auriNoelLetterVisible
import com.aural.player.ui.components.EmptyState
import com.aural.player.ui.components.FeatureDot
import com.aural.player.ui.components.FeatureKeys
import com.aural.player.ui.components.HalloweenHomeAmbient
import com.aural.player.ui.components.ChristmasHomeAmbient
import com.aural.player.ui.components.DoomsdayWordmark
import com.aural.player.ui.components.DoomsdayFantasticFourIcon
import com.aural.player.ui.components.MediaGridCard
import com.aural.player.ui.components.AuralSlidingPills
import com.aural.player.ui.components.auralPressScale
import com.aural.player.ui.components.NewsModal
import com.aural.player.ui.components.ProfileFormDialog
import com.aural.player.ui.theme.HalloweenFontFamily
import com.aural.player.ui.components.SongRow
import com.aural.player.ui.theme.AppTheme
import com.aural.player.ui.components.AlphabetFastScroller
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.width
import com.aural.player.youtube.YouTubeManager
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import com.aural.player.data.tabLabel
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.aural.player.data.SettingsStore
import com.aural.player.data.UpdateCheckResult
import com.aural.player.data.UpdateInfo
import com.aural.player.data.checkForUpdate
import com.aural.player.data.installedVersionName
import com.aural.player.ui.components.UpdateAvailableDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import coil.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.aural.player.shared.AnonymousStatsSummary
import com.aural.player.shared.loadAnonymousStatsSummaryCached
import androidx.compose.material3.RadioButton
import com.aural.player.shared.LucideIcons
import com.aural.player.shared.AuralIcons
import com.aural.player.shared.AuralIcon

/** Pestañas de la biblioteca (el orden lo elige el usuario, v1.0.8). */

/**
 * Tira de pestañas de la Biblioteca con highlight que se
 * desliza. El highlight sigue SIEMPRE la fracción del
 * pager, también al tocar una pill: el pager recorre
 * las páginas intermedias y el highlight viaja con él,
 * sin spring de salto ni cambio de fuente a mitad de
 * camino (eso hacía parpadear la primera pill). La
 * fracción va en un estado derivado que nadie lee en
 * composición: deslizar solo remide el highlight en
 * layout. Color y negrita mandan discretos por la
 * página actual del pager (no por la destino): al
 * tocar una pill lejana el texto se enciende cuando el
 * highlight llega a ella recorriendo, no al instante
 * con el highlight aún lejos. La fila sí se desplaza
 * ya a la destino con su vecina de margen.
 */
@Composable
private fun LibraryTabPills(
    tabs: List<String>,
    selectedTab: Int,
    pagerState: androidx.compose.foundation.pager.PagerState,
    scrollState: androidx.compose.foundation.ScrollState,
    onTabSelected: (Int) -> Unit,
    onCustomize: () -> Unit
) {
    val positionState = remember(pagerState) {
        derivedStateOf {
            pagerState.currentPage +
                pagerState.currentPageOffsetFraction
        }
    }
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { viewportWidthPx = it.width }
            .horizontalScroll(scrollState)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AuralSlidingPills(
            labels = tabs,
            positionState = positionState,
            selectedIndex = pagerState.currentPage,
            onSelect = onTabSelected,
            trackColor = Color.Transparent,
            horizontalPadding = 16.dp,
            verticalPadding = 8.dp,
            textStyle = MaterialTheme.typography.titleSmall,
            boldSelectedOnly = true,
            scrollState = scrollState,
            autoScrollTo = selectedTab,
            autoScrollViewportWidthPx =
                viewportWidthPx.takeIf { it > 0 }
        )
        // v1.0.8: botón para reordenar las pestañas.
        Box(
            Modifier
                .clip(CircleShape)
                .background(Color.Transparent)
                .clickable { onCustomize() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            AuralIcon(
                LucideIcons.Pencil, "Personalizar pestañas",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Pantalla de biblioteca. Recibe callbacks para acciones globales
 * (reproducir cola, abrir detalle, menú de canción).
 */
@OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material.ExperimentalMaterialApi::class
)
@Composable
fun LibraryScreen(
    viewModel: AuralViewModel,
    onPlayList: (songs: List<Song>, index: Int, playlistId: String?) -> Unit,
    onOpenAlbum: (albumTitle: String) -> Unit,
    // Apertura con la identidad real del álbum local (1.5.2).
    onOpenAlbumById: ((String, Long) -> Unit)? = null,
    onOpenFolder: (folder: com.aural.player.data.Folder) -> Unit = {},
    onOpenArtist: (artistName: String) -> Unit,
    onOpenPlaylist: (playlistId: String) -> Unit,
    onOpenOnlineCollection: (com.aural.player.youtube.OnlineCollectionResult) -> Unit = {},
    onOpenMoodDetail: (
        detailKey: String, title: String,
        seeds: List<String>, coverUri: String?
    ) -> Unit = { _, _, _, _ -> },
    onOpenSimilarDetail: (
        seeds: List<com.aural.player.youtube.SimilarSeed>,
        excludeNames: Set<String>
    ) -> Unit = { _, _ -> },
    onOpenRadioStation: (com.aural.player.data.RadioStation) -> Unit = {},
    onOpenPodcastShow: (com.aural.player.data.PodcastShow) -> Unit = {},
    onOpenPodcastContinue: () -> Unit = {},
    onOpenThemes: () -> Unit,
    onSongMenu: (song: Song) -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onToggleIsland: () -> Unit = {},
    onOpenDonate: () -> Unit = {},
    onOpenContact: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenTop10: () -> Unit = {},
    onOpenRadioJam: () -> Unit = {},
    onOpenAffiliate: (com.aural.player.data.AffiliateArtist) -> Unit = {},
    onStartDjSession: () -> Unit = {},
    onStopDjSession: () -> Unit = {},
    // Pantalla de permisos: re-pedir el diálogo o abrir Ajustes.
    onRequestAudioPermission: () -> Unit = {},
    onOpenAppSettings: () -> Unit = {},
    songsListState: androidx.compose.foundation.lazy.LazyListState,
    albumsGridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    artistsGridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    playlistsListState: androidx.compose.foundation.lazy.LazyListState,
    foldersListState: androidx.compose.foundation.lazy.LazyListState =
        androidx.compose.foundation.lazy.rememberLazyListState(),
    pagerState: androidx.compose.foundation.pager.PagerState =
        // Respaldo coherente con el orden por defecto (9 pestañas con
        // Emisoras y Podcasts); MainActivity pasa el pager real con
        // pageCount = tamaño del orden elegido por el usuario.
        rememberPagerState(
            pageCount = { com.aural.player.data.defaultTabOrder.size }
        ),
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    youTubeManager: com.aural.player.youtube.YouTubeManager? = null,
    settingsStore: SettingsStore,
    // El ambiente Halloween solo corre cuando el Home está visible de verdad
    // (con el Now Playing abierto, el Home queda tapado debajo).
    isAmbientVisible: Boolean = true
) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    // Solo el id de la canción actual y si suena: la biblioteca NO
    // colecciona playerState entero para no recomponer cada 500 ms
    // con el ticker de posición (el MiniPlayer y el NP sí lo necesitan).
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isDjSessionActive by viewModel.playback.endlessDjActive.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val customCovers by viewModel.customCovers.collectAsStateWithLifecycle()
    val albumCovers by viewModel.albumCovers.collectAsStateWithLifecycle()
    val localArtistMeta by viewModel.localArtistMeta
        .collectAsStateWithLifecycle()
    val customMetadata by viewModel.customMetadata.collectAsStateWithLifecycle()
    val songs by viewModel.filteredSongsFlow.collectAsStateWithLifecycle()
    // Orden de Canciones (1.5.2): solo la lista local de
    // Canciones; Inicio, artistas, álbumes y online siguen
    // con su orden de siempre.
    val sortedSongs by viewModel.sortedSongsFlow.collectAsStateWithLifecycle()
    val songsSort by viewModel.songsSort.collectAsStateWithLifecycle()
    var showSongsSortSheet by remember { mutableStateOf(false) }
    // Orden de Artistas y Álbumes locales (1.5.2): la
    // ordenación ya viene hecha del ViewModel en Default,
    // aquí no se lee el historial ni se ordena nada. Online
    // conserva su orden de siempre, sin selector.
    val sortedArtists by viewModel.sortedArtistsFlow
        .collectAsStateWithLifecycle()
    val artistsSort by viewModel.artistsSort.collectAsStateWithLifecycle()
    var showArtistsSortSheet by remember { mutableStateOf(false) }
    val sortedAlbums by viewModel.sortedAlbumsFlow
        .collectAsStateWithLifecycle()
    val albumsSort by viewModel.albumsSort.collectAsStateWithLifecycle()
    var showAlbumsSortSheet by remember { mutableStateOf(false) }
    // Hueco inferior de la barra A-Z: con MiniPlayer se queda
    // por encima de él; sin música baja casi hasta el borde.
    val alphabetBottomInset = if (currentSongId != null) 100.dp else 8.dp

    // ---- Perfil: nombre y cumpleaños (saludo personalizado) ----
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val birthday by viewModel.birthday.collectAsStateWithLifecycle()
    val seenFeatures by viewModel.seenFeatures.collectAsStateWithLifecycle()

    // ---- Modales de inicio: de uno en uno, sin solaparse ----
    // Orden: cumpleaños -> bienvenida del perfil -> novedades.
    val context = LocalContext.current
    var birthdayPending by remember { mutableStateOf(false) }
    var welcomePending by remember { mutableStateOf(false) }
    var newsPending by remember { mutableStateOf(false) }
    var newsVersion by remember { mutableStateOf("") }

    // Modal de cumpleaños: una vez al día, si hoy es la fecha guardada.
    LaunchedEffect(birthday, userName) {
        val md = birthday
        val name = userName
        if (!md.isNullOrBlank() && !name.isNullOrBlank() && isBirthdayToday(md)) {
            val today = todayDateKey()
            if (viewModel.birthdayShownDate.value != today) {
                viewModel.markBirthdayShown(today)
                birthdayPending = true
            }
        }
    }

    // Bienvenida del perfil + novedades: tras un retardo que deja que
    // DataStore cargue los valores reales.
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(600)
        if (!viewModel.profileAsked.value) welcomePending = true
        // Novedades: se muestran cuando la versión guardada es distinta
        // a la actual (incluida la primera vez, que no hay nada guardado).
        // Al cerrar el modal se guarda la versión y no vuelve a salir.
        val current = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: Exception) {
            null
        }
        // Novedades solo al cambiar de versión. La
        // presentación de Aurelio es el onboarding
        // (MainActivity la muestra una vez a quien aún
        // no la vio) y aquí no se duplica.
        if (current != null &&
            viewModel.lastNewsVersion.value != current
        ) {
            newsVersion = current
            newsPending = true
        }
    }
    val folders by viewModel.foldersFlow.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val radioStations by viewModel.radioStations.collectAsStateWithLifecycle()
    val podcastShows by viewModel.podcastShows.collectAsStateWithLifecycle()
    val podcastProgress by viewModel.podcastProgress.collectAsStateWithLifecycle()
    val radioSearchResults by viewModel.radioSearchResults.collectAsStateWithLifecycle()
    val radioSearching by viewModel.radioSearching.collectAsStateWithLifecycle()
    val radioSearchQuery by viewModel.radioSearchQuery.collectAsStateWithLifecycle()
    val radioSearchError by viewModel.radioSearchError
        .collectAsStateWithLifecycle()
    val podcastSearchResults by viewModel.podcastSearchResults.collectAsStateWithLifecycle()
    val podcastSearching by viewModel.podcastSearching.collectAsStateWithLifecycle()
    val podcastSearchQuery by viewModel.podcastSearchQuery.collectAsStateWithLifecycle()
    val podcastSearchError by viewModel.podcastSearchError
        .collectAsStateWithLifecycle()
    val radioPageState by viewModel.radioPageState.collectAsStateWithLifecycle()
    val podcastPageState by viewModel.podcastPageState.collectAsStateWithLifecycle()
    val radioSuggestions by viewModel.radioSuggestions.collectAsStateWithLifecycle()
    val radioSuggestionsLoading by viewModel.radioSuggestionsLoading
        .collectAsStateWithLifecycle()
    val podcastSuggestions by viewModel.podcastSuggestions
        .collectAsStateWithLifecycle()
    val podcastSuggestionsLoading by viewModel.podcastSuggestionsLoading
        .collectAsStateWithLifecycle()
    val savedOnlinePlaylists by viewModel.savedOnlinePlaylists
        .collectAsStateWithLifecycle()
    val podcastDownloads by viewModel.podcastDownloads
        .collectAsStateWithLifecycle()
    val podcastNewEpisodeCount by viewModel.podcastNewEpisodeCount
        .collectAsStateWithLifecycle()
    val musicSuggestions by viewModel.musicSuggestions
        .collectAsStateWithLifecycle()
    val musicSuggestionsSongsUi by viewModel.musicSuggestionsSongsUi
        .collectAsStateWithLifecycle()
    val similarArtists by viewModel.similarArtists
        .collectAsStateWithLifecycle()
    val similarArtistsLoading by viewModel
        .similarArtistsLoading.collectAsStateWithLifecycle()
    val similarArtistsDiagnostic by viewModel
        .similarArtistsDiagnostic.collectAsStateWithLifecycle()
    val searchFocusRequester = remember { FocusRequester() }
    val dailyPlaylist by viewModel.dailyPlaylist.collectAsStateWithLifecycle()
    val favoriteOrder by viewModel.favoriteOrder.collectAsStateWithLifecycle()
    val playlistCovers by viewModel.playlistCovers.collectAsStateWithLifecycle()
    val playCounts by viewModel.playlistPlayCounts.collectAsStateWithLifecycle()
    val downloadsListState = rememberLazyListState()
    var downloadsRequestedTab by remember { mutableIntStateOf(-1) }
    val radioListState = rememberLazyListState()
    val podcastsListState = rememberLazyListState()
    val pillsScrollState = rememberScrollState()
    // Recorrido por toque en curso: destino del pager.
    // Solo sirve para ignorar las páginas intermedias al
    // actualizar la pestaña elegida mientras el pager las
    // recorre; el highlight sigue al pager siempre, sin
    // cambiar de fuente al empezar ni al terminar.
    var pagerJumpTarget by remember {
        mutableStateOf<Int?>(null)
    }
    // v1.0.8: orden de pestañas elegido por el usuario (claves estables).
    val tabOrder by viewModel.libraryTabOrder.collectAsStateWithLifecycle()
    val tabs = tabOrder.map { tabLabel(it) }
    // Pestaña activa acotada al rango válido: pills y pager nunca
    // reciben un índice fuera del orden actual (p. ej. tras reordenar).
    val safeSelectedTab = selectedTab.coerceIn(0, tabOrder.lastIndex.coerceAtLeast(0))
    var showTabCustomizer by remember { mutableStateOf(false) }
    // Artistas favoritos del Inicio.
    val topArtists by viewModel.topArtists.collectAsStateWithLifecycle()
    // Tendencias públicas para la tarjeta deslizable del
    // Inicio: misma caché de 6 h que Estadísticas. Sin
    // datos, la tarjeta de artistas favoritos sigue como
    // estaba, sin huecos.
    var trendsSummary by remember {
        mutableStateOf<AnonymousStatsSummary?>(null)
    }
    // Artistas afiliados del Inicio: catálogo público
    // cacheado en disco; sin datos la sección no existe.
    val affiliateArtists by com.aural.player.data
        .AffiliateArtistsRepository.artists
        .collectAsStateWithLifecycle()
    val followedArtists by viewModel.followedArtists
        .collectAsStateWithLifecycle()
    val followedArtistMeta by viewModel.followedArtistMeta
        .collectAsStateWithLifecycle()
    val artistLastSeen by viewModel.artistLastSeen
        .collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        // Afiliados: caché de disco al instante; el
        // refresco espera a que Inicio se asiente y entra
        // en el presupuesto de fondo (máx. 2).
        com.aural.player.data.AffiliateArtistsRepository
            .ensureLoaded(context, cacheOnly = true)
        kotlinx.coroutines.delay(1_800L)
        viewModel.runFeedBackground {
            com.aural.player.data.AffiliateArtistsRepository
                .ensureLoadedNow(context, background = true)
        }
    }
    // Escuchadas recientemente y estadísticas de la semana (Inicio).
    val recentSongs by viewModel.recentSongs.collectAsStateWithLifecycle()
    val auralMood by viewModel.auralMood
        .collectAsStateWithLifecycle()
    val weekStats by viewModel.weekStats.collectAsStateWithLifecycle()
    val streak by viewModel.streak.collectAsStateWithLifecycle()
    val remindersEnabled by viewModel.remindersEnabled
        .collectAsStateWithLifecycle()
    // Permiso de notificaciones en contexto: al ver la primera
    // racha, nunca en frío al arrancar.
    val notificationPermissionLauncher =
        androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts
                .RequestPermission()
        ) {}
    val streakContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(streak.current >= 1, remindersEnabled) {
        if (streak.current >= 1 && remindersEnabled &&
            android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                streakContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(
                android.Manifest.permission.POST_NOTIFICATIONS
            )
        }
    }
    // La canción más escuchada de la semana, resuelta a la biblioteca
    // completa (la lista filtrada por la búsqueda podría no tenerla).
    val weekTopSong = remember(weekStats, library) {
        weekStats.topSongs.firstOrNull()?.let { top ->
            library.songs.firstOrNull { it.id == top.songId }
        }
    }

    // Al entrar al Inicio, sus secciones se actualizan, pero
    // DESPUÉS de que el slide se asienta: esos refrescos recorren
    // la biblioteca y el historial en el hilo principal y, si
    // corrían durante la animación, Inicio entraba laggy y las
    // demás pestañas no. Los datos ya pintados se quedan mientras
    // tanto; el refresco llega un instante después.
    LaunchedEffect(pagerState.settledPage, tabOrder) {
        if (tabOrder.getOrNull(pagerState.settledPage) == "home") {
            kotlinx.coroutines.delay(320)
            viewModel.refreshTopArtists()
            viewModel.refreshRecentSongs()
            viewModel.refreshWeekStats()
            // Tendencias después de asentado Inicio: stale
            // pinta ya, refresco detrás y con presupuesto.
            kotlinx.coroutines.delay(900L)
            val loadedTrends = viewModel.runFeedBackground {
                loadAnonymousStatsSummaryCached(
                    loadCache = {
                        settingsStore.anonymousStatsTrendsCache()
                    },
                    saveCache = { json, fetchedAtMs ->
                        settingsStore.saveAnonymousStatsTrendsCache(
                            json, fetchedAtMs
                        )
                    },
                    onStale = { stale ->
                        if (trendsSummary == null) {
                            trendsSummary = stale
                        }
                    },
                    allowNetwork =
                        !com.aural.player.data.DataSaverGate
                            .active(context)
                )
            }
            if (loadedTrends != null) {
                trendsSummary = loadedTrends
            }
        }
    }

    var showNewPlaylist by remember { mutableStateOf(false) }
    var showSaveDaily by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var deleteTarget by remember { mutableStateOf<Playlist?>(null) }
    var savedRenameTarget by remember {
        mutableStateOf<com.aural.player.data.SavedOnlinePlaylist?>(null)
    }
    var savedDeleteTarget by remember {
        mutableStateOf<com.aural.player.data.SavedOnlinePlaylist?>(null)
    }

    var isRefreshing by remember { mutableStateOf(false) }
    var showGeneralMenu by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf<UpdateInfo?>(null) }
    // v1.0.7: selección múltiple en Canciones.
    var selectionMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    // Set estable: toSet() en cada recomposición creaba una instancia
    // nueva y obligaba a SongsTab a recomponer sus filas; derivedStateOf
    // solo recalcula cuando cambia la selección de verdad.
    val selectedIdsSet by remember { derivedStateOf { selectedIds.toSet() } }
    // Cambiar de pestaña cancela la selección: no debe quedar activa
    // sobre otra vista.
    LaunchedEffect(selectedTab) {
        if (selectionMode) {
            selectionMode = false
            selectedIds.clear()
        }
    }
    // v1.0.9: eliminar las canciones seleccionadas (borra los archivos).
    var showDeleteSongsConfirm by remember { mutableStateOf(false) }
    var pendingDeleteIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    // v1.0.8: crear playlist nueva desde el picker y agregarle la selección.
    var pendingIdsForNewPlaylist by remember { mutableStateOf<List<Long>?>(null) }
    var idsBeforePlaylistCreate by remember { mutableStateOf<Set<String>?>(null) }
    // v1.0.7: ocultar carpeta (long-press en Carpetas).
    var folderHideTargets by remember {
        mutableStateOf<List<com.aural.player.data.Folder>>(emptyList())
    }
    var hideFolderDontShowAgain by remember { mutableStateOf(false) }
    val hideFolderDialogDismissed by viewModel.hideFolderDialogDismissed
        .collectAsStateWithLifecycle()
    fun requestHideFolders(targets: List<com.aural.player.data.Folder>) {
        if (targets.isEmpty()) return
        if (hideFolderDialogDismissed) {
            viewModel.hideFolders(targets.map { it.path }.toSet())
        } else {
            hideFolderDontShowAgain = false
            folderHideTargets = targets
        }
    }
    var manualUpdateMessage by remember { mutableStateOf<String?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    val appContext = LocalContext.current
    // v1.0.9: confirmación del sistema para borrar archivos (API 30+).
    // Al volver con OK se confirma la eliminación en el ViewModel.
    // lateinit: el callback puede relanzar el propio launcher (Android 10).
    lateinit var deleteSongsLauncher: androidx.activity.compose.ManagedActivityResultLauncher<androidx.activity.result.IntentSenderRequest, androidx.activity.result.ActivityResult>
    deleteSongsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        // En Android 10 puede hacer falta otro diálogo por canción:
        // confirmDelete devuelve el siguiente y se relanza sin limpiar.
        val nextConsent = if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.confirmDelete(pendingDeleteIds)
        } else {
            null
        }
        if (nextConsent != null) {
            deleteSongsLauncher.launch(
                androidx.activity.result.IntentSenderRequest.Builder(nextConsent.intentSender).build()
            )
        } else {
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                android.widget.Toast.makeText(
                    appContext,
                    if (pendingDeleteIds.size == 1) "Canción eliminada"
                    else "${pendingDeleteIds.size} canciones eliminadas",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
            pendingDeleteIds = emptyList()
            selectionMode = false
            selectedIds.clear()
        }
    }
    // ---- Búsqueda unificada 1.3.0: local + online ----
    val onlineResultsFlow = remember(youTubeManager) {
        youTubeManager?.onlineResults
            ?: kotlinx.coroutines.flow.MutableStateFlow(
                com.aural.player.youtube.OnlineSearchResults()
            )
    }
    val onlineSearchingFlow = remember(youTubeManager) {
        youTubeManager?.onlineSearching
            ?: kotlinx.coroutines.flow.MutableStateFlow(false)
    }
    val onlineErrorFlow = remember(youTubeManager) {
        youTubeManager?.onlineError
            ?: kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    }
    val onlineLoadedSectionsFlow = remember(youTubeManager) {
        youTubeManager?.onlineLoadedSections
            ?: kotlinx.coroutines.flow.MutableStateFlow(
                emptySet<com.aural.player.youtube.OnlineSearchSection>()
            )
    }
    val onlineLoadingSectionsFlow = remember(youTubeManager) {
        youTubeManager?.onlineLoadingSections
            ?: kotlinx.coroutines.flow.MutableStateFlow(
                emptySet<com.aural.player.youtube.OnlineSearchSection>()
            )
    }
    val onlinePageStatesFlow = remember(youTubeManager) {
        youTubeManager?.onlinePageStates
            ?: kotlinx.coroutines.flow.MutableStateFlow(
                emptyMap<
                    com.aural.player.youtube.OnlineSearchSection,
                    com.aural.player.youtube.OnlinePageState
                    >()
            )
    }
    val onlineResults by onlineResultsFlow.collectAsStateWithLifecycle()
    val onlineSearching by onlineSearchingFlow.collectAsStateWithLifecycle()
    val onlineError by onlineErrorFlow.collectAsStateWithLifecycle()
    val onlineLoadedSections by onlineLoadedSectionsFlow
        .collectAsStateWithLifecycle()
    val onlineLoadingSections by onlineLoadingSectionsFlow
        .collectAsStateWithLifecycle()
    val onlinePageStates by onlinePageStatesFlow
        .collectAsStateWithLifecycle()
    val onlineArtistsListState = rememberLazyListState()
    val onlineAlbumsListState = rememberLazyListState()
    val streamingNoticePending by viewModel.streamingNoticePending.collectAsStateWithLifecycle()
    var onlineMenuTarget by remember {
        mutableStateOf<com.aural.player.youtube.YTResult?>(null)
    }
    var loadingCollection by remember { mutableStateOf(false) }
    // Selector de fuente de búsqueda: Locales por defecto, Online opcional.
    // La fuente vive en el ViewModel: al volver de un
    // detalle se conserva Online/Locales tal cual estaba.
    val searchOnline by viewModel.searchOnline.collectAsStateWithLifecycle()
    // Si los resultados ya estaban registrados (volver de un
    // detalle), la lista sale al instante sin esqueletos.
    var onlineSongsUi by remember {
        mutableStateOf(
            viewModel.peekOnlineSongs(onlineResults.songs) ?: emptyList()
        )
    }
    // La búsqueda online está "pendiente" hasta que los
    // resultados correspondan a la consulta actual y la
    // búsqueda haya terminado: en ese tramo se muestran
    // skeletons, nunca el estado vacío (antes el aviso de
    // "sin resultados" salía y luego aparecía el contenido).
    val onlineQuery = library.query.trim()
    // Abanico perezoso: cada sección está pendiente hasta
    // que ESA sección se resolvió para la consulta actual
    // (de disco o de red); las demás no bloquean su vista.
    fun onlineSectionLoaded(
        section: com.aural.player.youtube.OnlineSearchSection
    ): Boolean = onlineResults.query == onlineQuery &&
        section in onlineLoadedSections
    fun onlineSectionPending(
        section: com.aural.player.youtube.OnlineSearchSection
    ): Boolean = searchOnline && onlineQuery.isNotBlank() &&
        viewModel.hasInternet() && !onlineSectionLoaded(section)
    val onlineSongsPending = onlineSectionPending(
        com.aural.player.youtube.OnlineSearchSection.SONGS
    ) || (onlineResults.query == onlineQuery &&
        onlineResults.songs.isNotEmpty() && onlineSongsUi.isEmpty())
    LaunchedEffect(onlineResults.songs) {
        onlineSongsUi = viewModel.peekOnlineSongs(onlineResults.songs)
            ?: viewModel.registerOnlineSongs(onlineResults.songs)
    }
    LaunchedEffect(library.query, searchOnline) {
        val query = library.query.trim()
        // Salir del lado Online o borrar el texto NO borra los
        // resultados: al volver con el mismo texto salen de la
        // caché, sin buscar de nuevo.
        if (query.isBlank() || !searchOnline) return@LaunchedEffect
        if (!viewModel.hasInternet()) return@LaunchedEffect
        // Consulta ya cacheada: sale al instante, sin debounce.
        if (youTubeManager?.hasCachedOnlineResults(query) == true) {
            youTubeManager.searchUnified(query)
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(450)
        youTubeManager?.searchUnified(query)
    }
    // Abanico perezoso: Álbumes/Playlists/Artistas se piden
    // solo cuando el usuario llega a su pestaña (Canciones
    // ya salió con la búsqueda). Cada sección cacheada
    // vigente se sirve de disco sin petición.
    LaunchedEffect(library.query, searchOnline, safeSelectedTab, tabOrder) {
        val query = library.query.trim()
        if (query.isBlank() || !searchOnline) return@LaunchedEffect
        if (!viewModel.hasInternet()) return@LaunchedEffect
        val section = when (tabOrder.getOrNull(safeSelectedTab)) {
            "albums" -> com.aural.player.youtube.OnlineSearchSection.ALBUMS
            "playlists" ->
                com.aural.player.youtube.OnlineSearchSection.PLAYLISTS
            "artists" -> com.aural.player.youtube.OnlineSearchSection.ARTISTS
            else -> null
        } ?: return@LaunchedEffect
        youTubeManager?.ensureOnlineSection(query, section)
    }
    // Carga única de la sesión para el Inicio y las
    // subpestañas Online: sugerencias (música, emisoras,
    // podcasts) y episodios nuevos. El ViewModel guarda todo
    // y no recarga al navegar; solo refresca si cambian las
    // semillas de escucha.
    // Semillas de sugerencias: los artistas seguidos
    // mandan, ordenados por cuánto los escuchas (top) y
    // qué tan recientes son; junto a ellos, un hueco para
    // tu artista más frecuente y otro para el más
    // reciente, así las sugerencias mezclan seguidos,
    // frecuencia y recencia sin gastar más búsquedas
    // (tope de 3 semillas, como siempre).
    val followedSeedNames = remember(
        followedArtists, followedArtistMeta, affiliateArtists
    ) {
        followedArtists.mapNotNull { key ->
            followedArtistMeta[key]?.name
                ?: affiliateArtists.firstOrNull {
                    affiliateFollowKey(it.id) == key
                }?.nombre
        }.map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }
    // Seguidos por frecuencia y luego recencia; sin
    // escucha registrada, orden alfabético estable.
    // Es la semilla principal de sugerencias y la
    // única del descubrimiento de similares.
    val followedRanked = remember(
        followedSeedNames, topArtists, recentSongs
    ) {
        fun keyOf(name: String) = name.trim().lowercase()
        val topRank = topArtists.map { it.name.trim() }
            .filter { it.isNotBlank() }
            .withIndex()
            .associate { keyOf(it.value) to it.index }
        val recentRank = recentSongs.map { it.artist.trim() }
            .filter { it.isNotBlank() }
            .withIndex()
            .associate { keyOf(it.value) to it.index }
        followedSeedNames.sortedWith(
            compareBy<String> {
                topRank[keyOf(it)] ?: Int.MAX_VALUE
            }.thenBy {
                recentRank[keyOf(it)] ?: Int.MAX_VALUE
            }.thenBy { it.lowercase() }
        )
    }
    val homeSeeds = remember(
        followedRanked, topArtists, recentSongs, favorites, library.songs
    ) {
        fun keyOf(name: String) = name.trim().lowercase()
        val topNames = topArtists.map { it.name.trim() }
            .filter { it.isNotBlank() }
        val recentNames = recentSongs.map { it.artist.trim() }
            .filter { it.isNotBlank() }
        val seeds = mutableListOf<String>()
        fun addSeed(name: String?) {
            val clean = name?.trim().orEmpty()
            if (clean.isNotBlank() &&
                seeds.none { keyOf(it) == keyOf(clean) }
            ) {
                seeds += clean
            }
        }
        // 1: seguido principal. 2: más frecuente.
        // 3: más reciente. Si falta alguno, rellenan
        // seguidos, top, recientes y favoritos.
        addSeed(followedRanked.firstOrNull())
        addSeed(topNames.firstOrNull())
        addSeed(recentNames.firstOrNull())
        followedRanked.forEach { addSeed(it) }
        topNames.forEach { addSeed(it) }
        recentNames.forEach { addSeed(it) }
        viewModel.favoriteSongs().forEach { addSeed(it.artist) }
        seeds.take(3)
    }
    // Sugerencias online sin texto: se calculan desde la
    // escucha del usuario (Top, recientes y favoritos) la
    // primera vez que se entra al lado Online.
    val onlineSuggestionsState = rememberOnlineSuggestions(
        viewModel = viewModel,
        youTubeManager = youTubeManager,
        searchOnline = searchOnline,
        query = library.query,
        tabKey = tabOrder.getOrNull(safeSelectedTab),
        seeds = homeSeeds
    )
    val onlineSuggestions = onlineSuggestionsState.suggestions
    val onlineSuggestionsLoading = onlineSuggestionsState.loading
    val onlineSuggestionsSongsUi = onlineSuggestionsState.songsUi
    // Reintento honesto de las pestañas online: misma
    // búsqueda/sección que falló, solo al tocarlo (sin
    // preloads nuevos). Sin conexión lo dice, no calla.
    val retryOnlineSection:
        (com.aural.player.youtube.OnlineSearchSection) -> Unit =
        { section ->
            if (!viewModel.hasInternet()) {
                android.widget.Toast.makeText(
                    appContext,
                    "Sin conexión todavía",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            } else if (library.query.isBlank()) {
                viewModel.loadMusicSuggestions(
                    youTubeManager, homeSeeds,
                    section = section, visible = true
                )
            } else if (section ==
                com.aural.player.youtube
                    .OnlineSearchSection.SONGS
            ) {
                youTubeManager?.searchUnified(
                    library.query.trim()
                )
            } else {
                youTubeManager?.ensureOnlineSection(
                    library.query.trim(), section
                )
            }
        }
    // Pre-resolución de visibles: solo tras resultados
    // pintados y scroll quieto 1,3 s (SongsTab). Cada
    // video se manda una vez por vista; escribir o
    // cambiar pestaña/lado cancela y limpia la memoria.
    val sentVisiblePrefetchIds = remember {
        mutableSetOf<String>()
    }
    LaunchedEffect(
        library.query, safeSelectedTab, searchOnline,
        searchFocused
    ) {
        sentVisiblePrefetchIds.clear()
        youTubeManager?.cancelVisiblePrefetch()
    }
    val prefetchVisibleOnlineSongs: (List<Song>) -> Unit = { visible ->
        if (!onlineSongsPending &&
            !onlineSuggestionsLoading &&
            !onlineSearching
        ) {
            val byVideoId = (
                onlineResults.songs +
                    (onlineSuggestions?.songs ?: emptyList())
                ).associateBy { it.videoId }
            val results = visible.mapNotNull { song ->
                song.onlineVideoId
                    ?.takeIf { sentVisiblePrefetchIds.add(it) }
                    ?.let { byVideoId[it] }
            }
            if (results.isNotEmpty()) {
                youTubeManager?.prefetchVisibleSongs(results)
            }
        }
    }
    // Descubrimiento de Emisoras/Podcasts: en Online con texto
    // busca contra Radio Browser / el directorio; en Online
    // sin texto carga sugerencias; en Locales se ve la
    // colección guardada (filtrada si hay texto).
    LaunchedEffect(library.query, safeSelectedTab, tabOrder, searchOnline) {
        val query = library.query.trim()
        val tabKey = tabOrder.getOrNull(safeSelectedTab)
        // Cambiar de pestaña o de lado no borra ni recarga los
        // resultados: quedan cacheados por consulta y solo un
        // texto nuevo busca de nuevo.
        if (!searchOnline || (tabKey != "radio" && tabKey != "podcasts")) {
            return@LaunchedEffect
        }
        if (!viewModel.hasInternet()) return@LaunchedEffect
        if (query.isBlank()) {
            if (tabKey == "radio") {
                viewModel.loadRadioSuggestions(visible = true)
            } else {
                viewModel.loadPodcastSuggestions(visible = true)
            }
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(450)
        if (tabKey == "radio") viewModel.searchRadio(query)
        else viewModel.searchPodcasts(query)
    }
    LaunchedEffect(homeSeeds) {
        if (!viewModel.hasInternet()) return@LaunchedEffect
        // Inicio escalonado: canciones online primero y
        // VISIBLES (son la sección que se está mirando:
        // prioridad interactiva, nunca carril de fondo);
        // emisoras y episodios después, con presupuesto
        // de fondo en el ViewModel. Podcast defaults no
        // se piden en Inicio (no se pintan ahí).
        // Inicio íntegro visualmente con conexión, pero
        // «Tu mood»/«Porque escuchas» son preview ligero:
        // solo portada desde caché, sin pedir listas de
        // canciones ni construir sugerencias. Al abrir
        // la sección carga interactivo e incremental.
        // Defaults completos de Artistas/Álbumes/
        // Playlists/Podcasts siguen lazy solo al acceder,
        // y Emisoras en Inicio es solo vista previa.
        viewModel.loadMusicSuggestionsPreview(
            youTubeManager, homeSeeds
        )
        kotlinx.coroutines.delay(1_800L)
        viewModel.loadRadioSuggestions(previewOnly = true)
        kotlinx.coroutines.delay(1_200L)
        if (podcastShows.isNotEmpty()) {
            viewModel.refreshPodcastNewEpisodes()
        }
    }
    // Descubrimiento: seguidos como semilla (tope 3,
    // frecuencia y recencia), con la URL del canal si
    // ya consta. Si no sigue a nadie, semillas de lo
    // frecuente y luego lo reciente, etiquetadas
    // «Porque escuchas a X»: la similitud sigue
    // viniendo de la fuente, no se inventa. Inicio
    // solo preview de caché; la lista carga al abrir.
    val similarSeeds = remember(
        followedRanked, followedArtistMeta,
        topArtists, recentSongs
    ) {
        fun urlFor(name: String): String =
            followedArtistMeta.values
                .firstOrNull {
                    com.aural.player.data
                        .normalizedArtistName(it.name) ==
                        com.aural.player.data
                            .normalizedArtistName(name) &&
                        it.url.contains("/channel/")
                }?.url ?: ""
        if (followedRanked.isNotEmpty()) {
            followedRanked.take(3).map { name ->
                com.aural.player.youtube.SimilarSeed(
                    name = name,
                    url = urlFor(name),
                    reason = com.aural.player.youtube
                        .SimilarSeedReason.FOLLOWED
                )
            }
        } else {
            val listened = (
                topArtists.map { it.name.trim() } +
                    recentSongs.map { it.artist.trim() }
                )
                .filter { it.isNotBlank() }
                .distinctBy {
                    com.aural.player.data
                        .normalizedArtistName(it)
                }
                .take(3)
            listened.map { name ->
                com.aural.player.youtube.SimilarSeed(
                    name = name,
                    url = urlFor(name),
                    reason = com.aural.player.youtube
                        .SimilarSeedReason.LISTENED
                )
            }
        }
    }
    val similarExcludeNames = remember(
        followedSeedNames, followedArtistMeta
    ) {
        (followedSeedNames +
            followedArtistMeta.values.map { it.name })
            .map {
                com.aural.player.data.normalizedArtistName(it)
            }.toSet()
    }
    LaunchedEffect(similarSeeds, similarExcludeNames) {
        // Descubre tras pintar Inicio, no compitiendo con
        // las canciones online del primer momento.
        kotlinx.coroutines.delay(900L)
        viewModel.loadSimilarArtists(
            youTubeManager, similarSeeds,
            similarExcludeNames, previewOnly = true
        )
    }
    val homeContinueItem = remember(podcastProgress, podcastShows) {
        homeContinueItemOf(podcastProgress, viewModel.cachedContinueListening())
    }
    val audioSearchRequest by viewModel.audioSearchRequest.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(audioSearchRequest) {
        val query = audioSearchRequest ?: return@LaunchedEffect
        viewModel.consumeAudioSearchRequest()
        onTabSelected(tabOrder.indexOf("downloads")) // pestaña Descargas
        youTubeManager?.search(query)
    }
    val m3uPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importM3u(appContext, it) } }
    val refreshScope = rememberCoroutineScope()
    // Pull-to-refresh clásico de Material (método de Aguacero): su
    // indicador gira de verdad y desaparece al terminar el rescan.
    val pullState = androidx.compose.material.pullrefresh.rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = {
            if (!isRefreshing) {
                isRefreshing = true
                refreshScope.launch {
                    viewModel.rescan()
                    isRefreshing = false
                }
            }
        }
    )

    // Reproduce un álbum/playlist/artista online desde su pestaña.
    val playOnlineCollection: (com.aural.player.youtube.OnlineCollectionResult) -> Unit =
        { collection ->
            refreshScope.launch {
                loadingCollection = true
                val results = youTubeManager?.fetchCollectionSongs(collection)
                    ?: emptyList()
                loadingCollection = false
                if (results.isEmpty()) {
                    viewModel.playback.showMessage("No se pudo cargar")
                } else {
                    val registered = results.map {
                        viewModel.registerOnlineSong(it)
                    }
                    viewModel.playOnlineSongs(registered, 0)
                }
            }
        }

    // "Para ti": la Playlist del día VA PRIMERA (si tiene canciones);
    // después, las más sonadas. Siempre 2 tarjetas. Sin datos todavía:
    // Favoritas y Descargas.
    val downloadsPlaylist = playlists.firstOrNull { it.name == "Descargas" }
    // remember: "Para ti" se recalcula solo cuando cambia lo que la
    // alimenta, no en cada recomposición. favoriteSongs() construye dos
    // mapas de toda la biblioteca y recentlyAddedSongs() ordena todo de
    // nuevo: sin remember eso corría 2 veces por segundo con música.
    val topPlaylists: List<TopPlaylist> = remember(
        playlists, playCounts, playlistCovers, customCovers,
        favorites, favoriteOrder, dailyPlaylist, songs
    ) {
        fun entryOf(pl: Playlist): TopPlaylist {
            val songsOfPl = viewModel.songsOfPlaylist(pl)
            return TopPlaylist(
                id = pl.id,
                name = pl.name,
                coverUri = playlistCovers[pl.id] ?: songsOfPl.firstOrNull()?.let {
                    customCovers[it.id] ?: it.albumArtUri
                },
                songCount = songsOfPl.size
            )
        }
        val favSongs = viewModel.favoriteSongs()
        val favEntry = TopPlaylist(
            id = FAVORITES_ID,
            name = "Favoritas",
            coverUri = favSongs.firstOrNull()?.let { customCovers[it.id] ?: it.albumArtUri },
            songCount = favSongs.size
        )
        val dlEntry = downloadsPlaylist?.let { entryOf(it) }
        // Playlist del día primera en la lista (si tiene canciones).
        val dailySongs = viewModel.dailyPlaylistSongs()
        val dailyEntry = dailySongs.takeIf { it.isNotEmpty() }?.let { ds ->
            TopPlaylist(
                id = DAILY_PLAYLIST_ID,
                name = "Playlist del día",
                coverUri = ds.firstOrNull()?.let { customCovers[it.id] ?: it.albumArtUri },
                songCount = ds.size
            )
        }
        val rest = if (playCounts.values.none { it > 0 }) {
            listOfNotNull(favEntry, dlEntry)
        } else {
            (playlists.filter { it.name != "Descargas" }.map { entryOf(it) } +
                listOfNotNull(dlEntry) + favEntry)
                .sortedByDescending { playCounts[it.id] ?: 0L }
        }
        listOfNotNull(dailyEntry) + rest.take(if (dailyEntry != null) 1 else 2)
    }

    // Decoración Halloween: solo si el tema activo es Halloween
    // (tema real del menú, no por fecha sola).
    val themeName by viewModel.appTheme.collectAsStateWithLifecycle()
    val isHalloween = themeName == AppTheme.HALLOWEEN.name
    // v1.0.7: Navidad sigue el mismo patrón.
    val isChristmas = themeName == AppTheme.CHRISTMAS.name
    val isDoomsday = themeName == AppTheme.DOOMSDAY.name

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {

        // ---- Cabecera fija: logo + Aural, saludo debajo ----
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isDoomsday) {
                    // «Aural» entero en estilo Avengers: la A con
                    // anillo y flecha y URAL bloque inclinado, en
                    // el color del tema.
                    DoomsdayWordmark(
                        modifier = Modifier.size(width = 152.dp, height = 48.dp),
                        color = MaterialTheme.colorScheme.primary,
                        hole = MaterialTheme.colorScheme.background
                    )
                } else if (isChristmas) {
                    // La A de Aural como arbolito: verde, estrella
                    // dorada y tronco oscuro.
                    Canvas(Modifier.size(width = 30.dp, height = 36.dp)) {
                        val w = size.width
                        val h = size.height
                        val cx = w / 2f
                        // Estrella dorada de 5 puntas.
                        val starCy = h * 0.13f
                        val outer = w * 0.20f
                        val star = androidx.compose.ui.graphics.Path().apply {
                            for (k in 0 until 10) {
                                val ang = (-90f + k * 36f) * PI.toFloat() / 180f
                                val rad = if (k % 2 == 0) outer else outer * 0.45f
                                val px = cx + cos(ang) * rad
                                val py = starCy + sin(ang) * rad
                                if (k == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        drawPath(star, Color(0xFFD9B45B))
                        // Árbol de tres pisos.
                        val tree = androidx.compose.ui.graphics.Path().apply {
                            moveTo(cx, h * 0.22f)
                            lineTo(w * 0.68f, h * 0.42f)
                            lineTo(w * 0.60f, h * 0.42f)
                            lineTo(w * 0.78f, h * 0.62f)
                            lineTo(w * 0.66f, h * 0.62f)
                            lineTo(w * 0.92f, h * 0.86f)
                            lineTo(w * 0.08f, h * 0.86f)
                            lineTo(w * 0.34f, h * 0.62f)
                            lineTo(w * 0.22f, h * 0.62f)
                            lineTo(w * 0.40f, h * 0.42f)
                            lineTo(w * 0.32f, h * 0.42f)
                            close()
                        }
                        drawPath(tree, Color(0xFF2F6B4F))
                        // Tronco.
                        drawRect(
                            Color(0xFF2B2B2B),
                            Offset(w * 0.42f, h * 0.86f),
                            Size(w * 0.16f, h * 0.11f)
                        )
                    }
                    Text(
                        text = "ural",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Image(
                        painter = painterResource(id = com.aural.player.R.drawable.ic_launcher_foreground),
                        contentDescription = "Logo",
                        modifier = Modifier.size(44.dp),
                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                            MaterialTheme.colorScheme.primary
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Aural",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = if (isHalloween) HalloweenFontFamily else null,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                // Calabaza junto al título (tema Halloween activo)
                if (isHalloween) {
                    Spacer(Modifier.width(6.dp))
                    Text(text = "🎃", fontSize = 28.sp)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = greetingForHour(userName, birthday),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ---- Búsqueda siempre visible: superficie propia (surfaceContainerHigh) ----
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    width = if (searchFocused) 2.dp else 1.dp,
                    color = if (searchFocused) MaterialTheme.colorScheme.primary
                    else if (isChristmas) Color.White.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.outline,
                    shape = MaterialTheme.shapes.large
                )
        ) {
            OutlinedTextField(
                value = library.query,
                onValueChange = { value ->
                    if (value != library.query) {
                        youTubeManager?.cancelVisiblePrefetch()
                    }
                    viewModel.setQuery(value)
                },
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (library.query.isNotEmpty()) {
                            IconButton(onClick = {
                                youTubeManager
                                    ?.cancelVisiblePrefetch()
                                viewModel.setQuery("")
                            }) {
                                AuralIcon(
                                    LucideIcons.X,
                                    contentDescription = "Borrar búsqueda",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            // Rayita divisoria entre la X y el micrófono.
                            VerticalDivider(
                                modifier = Modifier
                                    .height(24.dp)
                                    .padding(horizontal = 2.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                        IconButton(onClick = { viewModel.openAudioSearch() }) {
                            AuralIcon(
                                LucideIcons.Mic,
                                contentDescription = "Identificar canción",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(searchFocusRequester)
                    .onFocusChanged {
                        if (it.isFocused && !searchFocused) {
                            youTubeManager
                                ?.cancelVisiblePrefetch()
                        }
                        searchFocused = it.isFocused
                    }
            )
        }

        // ---- Pills de filtros: tira agrupada sobre surfaceContainerHigh ----
        // Highlight que se desliza: sigue el dedo del pager
        // al deslizar y viaja a la pill pulsada; etiquetas
        // quietas, solo viaja el fondo.
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            LibraryTabPills(
                tabs = tabs,
                selectedTab = safeSelectedTab,
                pagerState = pagerState,
                scrollState = pillsScrollState,
                onTabSelected = onTabSelected,
                onCustomize = { showTabCustomizer = true }
            )
        } // Cierra la tira de pestañas agrupada

        // Selector Locales/Online fijo: siempre visible en
        // Canciones, Artistas, Álbumes, Playlists, Emisoras y
        // Podcasts, haya o no texto. Inicio, Descargas y
        // Carpetas no tienen subpestañas.
        val currentTabKey = tabOrder.getOrNull(safeSelectedTab)
        if (currentTabKey in setOf(
                "songs", "artists", "albums", "playlists", "radio", "podcasts"
            )
        ) {
            SearchSourceSelector(
                online = searchOnline,
                onChange = { online ->
                    if (online != searchOnline) {
                        youTubeManager?.cancelVisiblePrefetch()
                    }
                    viewModel.setSearchOnline(online)
                }
            )
            if (searchOnline) {
                OnlineVpnNoticeBanner(viewModel)
            }
        }

        // ---- Contenido por pestaña (con pull-to-refresh) ----
        // Lámina surfaceContainerLowest con esquinas superiores redondeadas:
        // cada lista vive sobre su propia superficie, separada de la cabecera.
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .pullRefresh(pullState)
        ) {
        // Punto 13: sin canciones locales, el cartel de biblioteca vacía
        // (y la pantalla de permiso) tapaban la búsqueda online: el pager
        // nunca se componía. Con Online activo en una pestaña que lo soporta
        // mandan los estados propios del online.
        val onlineActive = searchOnline && currentTabKey in setOf(
            "songs", "artists", "albums", "playlists", "radio", "podcasts"
        )
        // La biblioteca vacía (y el permiso) solo mandan en
        // las pestañas locales: Inicio, Descargas, Emisoras
        // y Podcasts viven aunque no haya ni una canción
        // local, y el pager sigue componiéndose para llegar
        // a ellas deslizando.
        // Playlists fuera a propósito: ahí viven también
        // las guardadas de YouTube, que no dependen de la
        // biblioteca local ni del permiso.
        val localLibraryTab = currentTabKey in setOf(
            "songs", "artists", "albums", "folders"
        )
        when {
            library.isLoading -> BoxCentered {
                AuralLoadingIndicator(color = MaterialTheme.colorScheme.primary)
            }

            !library.permissionGranted && library.songs.isEmpty() &&
                !onlineActive && localLibraryTab ->
                PermissionRequiredState(
                    permanentlyDenied =
                        library.permissionPermanentlyDenied,
                    onRequestPermission =
                        onRequestAudioPermission,
                    onOpenSettings = onOpenAppSettings
                )

            library.songs.isEmpty() && !onlineActive &&
                localLibraryTab -> EmptyState(
                "Todavía no hay música por aquí. Busca algo y empezamos 🎧",
                auriPose = AuriPose.EMPTY_LIBRARY
            )

            else -> {
                // Pager: el swipe mueve la pill página por página; el tap en la pill mueve el pager
                // recorriendo las páginas intermedias, como las demás apps. pagerJumpTarget distingue
                // el origen: si el movimiento viene de una pill, se ignoran las páginas intermedias
                // del recorrido; si viene del swipe, cada página actualiza la pill. El highlight
                // sigue la fracción del pager en ambos casos.
                // pagerReady evita la carrera al montar: al volver de un detalle, la pestaña manda
                // (p. ej. Descargas=4) y el pager se sincroniza a ella al instante, sin que el efecto
                // de la página vieja la devuelva a la pestaña anterior.
                var pagerReady by remember { mutableStateOf(false) }
                LaunchedEffect(pagerState.currentPage) {
                    if (!pagerReady) return@LaunchedEffect
                    if (pagerJumpTarget == null) {
                        if (safeSelectedTab != pagerState.currentPage) {
                            onTabSelected(pagerState.currentPage)
                        }
                    }
                }
                LaunchedEffect(safeSelectedTab) {
                    try {
                        if (pagerState.currentPage != safeSelectedTab) {
                            if (pagerReady) {
                                pagerJumpTarget = safeSelectedTab
                                try {
                                    // Recorrido completo por las
                                    // intermedias: 240 ms la
                                    // página vecina (como el
                                    // slide de navegación) y un
                                    // poco más por cada página
                                    // extra, con tope, para que
                                    // un salto largo se lea como
                                    // recorrido y no como un
                                    // borrón. Interrumpible: un
                                    // toque nuevo relanza el
                                    // efecto desde donde va.
                                    val distance = abs(
                                        safeSelectedTab -
                                            pagerState.currentPage
                                    )
                                    pagerState.animateScrollToPage(
                                        safeSelectedTab,
                                        animationSpec = tween(
                                            (240 + 70 *
                                                (distance - 1))
                                                .coerceAtMost(550),
                                            easing = FastOutSlowInEasing
                                        )
                                    )
                                } finally {
                                    // Solo limpia si sigue siendo
                                    // este recorrido: un toque
                                    // nuevo a mitad manda el suyo.
                                    if (pagerJumpTarget ==
                                        safeSelectedTab
                                    ) {
                                        pagerJumpTarget = null
                                    }
                                }
                            } else {
                                pagerState.scrollToPage(safeSelectedTab)
                            }
                        }
                    } finally {
                        pagerReady = true
                    }
                }
                HorizontalPager(
                    state = pagerState,
                    // La pestaña vecina queda compuesta antes del
                    // slide: cambiar de pestaña no paga la primera
                    // composición de la entrante en el primer frame
                    // (Inicio, con sus tarjetas y portadas, era la
                    // que más lo notaba).
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    // v1.0.8: las páginas se resuelven por clave, no por índice fijo.
                    when (tabOrder.getOrNull(page)) {
                        "home" -> HomeTab(
                            isCurrent = pagerState.currentPage == page,
                            topPlaylists = topPlaylists,
                            onOpenPlaylist = onOpenPlaylist,
                            onPlayPlaylist = { id ->
                                val toPlay = when (id) {
                                    FAVORITES_ID -> viewModel.favoriteSongs()
                                    DAILY_PLAYLIST_ID -> viewModel.dailyPlaylistSongs()
                                    RECENTLY_ADDED_ID -> viewModel.recentlyAddedSongs()
                                    else -> playlists.firstOrNull { it.id == id }?.let { viewModel.songsOfPlaylist(it) }
                                        ?: emptyList()
                                }
                                if (toPlay.isNotEmpty()) onPlayList(toPlay, 0, id)
                            },
                            onSeeAllPlaylists = { onTabSelected(tabOrder.indexOf("playlists")) },
                            onDjSession = onStartDjSession,
                            isDjSessionActive = isDjSessionActive,
                            onStopDjSession = onStopDjSession,
                            topArtists = topArtists,
                            trendsSummary = trendsSummary,
                            onOpenArtist = onOpenArtist,
                            onOpenOnlineArtistName = { name ->
                                refreshScope.launch {
                                    youTubeManager?.findOnlineArtist(name)
                                        ?.let(onOpenOnlineCollection)
                                }
                            },
                            onPlayTrendSongs = { top, index ->
                                viewModel.playTrendSongs(
                                    top, index, youTubeManager
                                )
                            },
                            onlineCoversById = run {
                                // Mapa recordado: sin esto, cada
                                // recomposición creaba un mapa nuevo
                                // y HomeTab se recomponía entero.
                                val onlineSongsMap by viewModel.onlineSongs
                                    .collectAsStateWithLifecycle()
                                remember(onlineSongsMap) {
                                    onlineSongsMap.mapValues {
                                        it.value.thumbnailUrl
                                    }
                                }
                            },
                            songs = songs,
                            customCovers = customCovers,
                            recentSongs = recentSongs,
                            onPlayRecent = { index -> onPlayList(recentSongs, index, null) },
                            weekStats = weekStats,
                            streak = streak,
                            weekTopSong = weekTopSong,
                            onPlayWeekTopSong = {
                                weekTopSong?.let { onPlayList(listOf(it), 0, null) }
                            },
                            onShuffleAll = { viewModel.playAllShuffled() },
                            onOpenFavorites = { onOpenPlaylist(FAVORITES_ID) },
                            onOpenTop10 = onOpenTop10,
                            onOpenDownloads = { onTabSelected(tabOrder.indexOf("downloads")) },
                            isChristmas = isChristmas,
                            hasInternet = viewModel.hasInternet(),
                            onlineSuggestions = musicSuggestions,
                            onlineSongsUi = musicSuggestionsSongsUi,
                            moodArtist = homeSeeds.firstOrNull(),
                            auralMood = auralMood,
                            onOpenMoodDetail = onOpenMoodDetail,
                            homeSeeds = homeSeeds,
                            onPlayOnlineSongs = { songs ->
                                viewModel.playOnlineSongs(songs, 0)
                            },
                            onOpenOnlineCollection = onOpenOnlineCollection,
                            radioStations = radioStations,
                            radioSuggestions = radioSuggestions,
                            onPlayRadioStation = { viewModel.playRadioStation(it) },
                            onOpenRadioTab = {
                                onTabSelected(tabOrder.indexOf("radio"))
                            },
                            podcastContinueItem = homeContinueItem,
                            podcastContinueDownloaded = homeContinueItem?.let { item ->
                                podcastDownloads.containsKey(
                                    com.aural.player.data.PodcastEpisode
                                        .progressKey(item.show.feedUrl, item.episode.guid)
                                )
                            } ?: false,
                            podcastNewEpisodeCount = podcastNewEpisodeCount,
                            onPlayPodcastContinue = {
                                homeContinueItem?.let { item ->
                                    viewModel.playPodcastEpisode(item.show, item.episode)
                                }
                            },
                            onOpenPodcastsTab = {
                                onTabSelected(tabOrder.indexOf("podcasts"))
                            },
                            viewModel = viewModel,
                            onOpenRadioJam = onOpenRadioJam,
                            affiliateArtists = affiliateArtists,
                            followedArtists = followedArtists,
                            followedArtistNames =
                                followedArtistMeta.values
                                    .map {
                                        com.aural.player.data
                                            .normalizedArtistName(
                                                it.name
                                            )
                                    }.toSet(),
                            artistLastSeen = artistLastSeen,
                            onOpenAffiliate = onOpenAffiliate,
                            similarArtists = similarArtists,
                            similarArtistsLoading =
                                similarArtistsLoading,
                            similarArtistsDiagnostic =
                                similarArtistsDiagnostic,
                            // Tu mood / Porque / sugeridos
                            // abren su lista propia, nunca la
                            // sección genérica de Música.
                            onOpenOnlineSongs = {
                                onOpenMoodDetail(
                                    "mood",
                                    "Tu mood · ${auralMood.label}",
                                    homeSeeds, null
                                )
                            },
                            onOpenOnlineArtists = {
                                onOpenMoodDetail(
                                    "because",
                                    "Porque escuchas a " +
                                        (homeSeeds.firstOrNull()
                                            ?: ""),
                                    listOfNotNull(
                                        homeSeeds.firstOrNull()
                                    ),
                                    null
                                )
                            },
                            hasSimilarSeeds =
                                similarSeeds.isNotEmpty(),
                            onLoadSimilarArtists = {
                                onOpenSimilarDetail(
                                    similarSeeds,
                                    similarExcludeNames
                                )
                            },
                            onRetrySimilarArtists = {
                                viewModel.loadSimilarArtists(
                                    youTubeManager,
                                    similarSeeds,
                                    similarExcludeNames,
                                    previewOnly = true,
                                    force = true
                                )
                            }
                        )

                        "songs" -> if (searchOnline) {
                            val showingSuggestions = library.query.isBlank()
                            val songsUi = if (showingSuggestions) {
                                onlineSuggestionsSongsUi
                            } else {
                                onlineSongsUi
                            }
                            val suggestionsPending = showingSuggestions &&
                                (onlineSuggestionsLoading ||
                                    (onlineSuggestions?.songs?.isNotEmpty() == true &&
                                        onlineSuggestionsSongsUi.isEmpty()))
                            Column(Modifier.fillMaxSize()) {
                                OnlineSearchNotice(
                                    hasInternet = viewModel.hasInternet(),
                                    onlineError = onlineError,
                                    onRetry = {
                                        retryOnlineSection(
                                            com.aural.player.youtube
                                                .OnlineSearchSection
                                                .SONGS
                                        )
                                    }
                                )
                                if (((onlineSongsPending || suggestionsPending) ||
                                        loadingCollection) &&
                                    songsUi.isEmpty()
                                ) {
                                    OnlineSkeletonList()
                                } else if (songsUi.isEmpty()) {
                                    // Sin conexión y error de
                                    // carga no son «sin
                                    // resultados»: cada estado
                                    // dice lo suyo y reintenta.
                                    when {
                                        !viewModel.hasInternet() ->
                                            OnlineEmptyState(
                                                title = "Sin conexión",
                                                note = "Se cayó la conexión, no la música. Tu guardada sigue sonando 🎧",
                                                auriPose = AuriPose.OFFLINE,
                                                onRetry = {
                                                    retryOnlineSection(
                                                        com.aural.player.youtube
                                                            .OnlineSearchSection
                                                            .SONGS
                                                    )
                                                }
                                            )
                                        onlineError != null ->
                                            OnlineErrorState {
                                                retryOnlineSection(
                                                    com.aural.player.youtube
                                                        .OnlineSearchSection
                                                        .SONGS
                                                )
                                            }
                                        else -> OnlineEmptyState(
                                            onRetry = {
                                                retryOnlineSection(
                                                    com.aural.player.youtube
                                                        .OnlineSearchSection
                                                        .SONGS
                                                )
                                            }
                                        )
                                    }
                                } else {
                                    SongsTab(
                                        songs = songsUi,
                                        favorites = favorites,
                                        currentId = currentSongId,
                                        isPlaying = isPlaying,
                                        onPlay = { song ->
                                            viewModel.playOnlineSongs(
                                                songsUi,
                                                songsUi.indexOfFirst {
                                                    it.id == song.id
                                                }.coerceAtLeast(0)
                                            )
                                        },
                                        onFavorite = viewModel::toggleFavorite,
                                        onMenu = { song ->
                                            onlineMenuTarget = (
                                                onlineResults.songs +
                                                    (onlineSuggestions?.songs
                                                        ?: emptyList())
                                                ).firstOrNull {
                                                    it.videoId == song.onlineVideoId
                                                }
                                        },
                                        listState = songsListState,
                                        customCovers = customCovers,
                                        customMetadata = customMetadata,
                                        emptyText = ONLINE_EMPTY_TEXT,
                                        onVisibleSongsIdle =
                                            prefetchVisibleOnlineSongs,
                                        prefetchKey =
                                            library.query + "|" +
                                                safeSelectedTab + "|" +
                                                searchOnline + "|" +
                                                onlineSongsPending,
                                        pageState = if (
                                            showingSuggestions
                                        ) {
                                            null
                                        } else {
                                            onlinePageStates[
                                                com.aural.player.youtube
                                                    .OnlineSearchSection
                                                    .SONGS
                                            ]
                                        },
                                        onLoadMore = {
                                            youTubeManager
                                                ?.loadMoreOnlineSection(
                                                    onlineQuery,
                                                    com.aural.player
                                                        .youtube
                                                        .OnlineSearchSection
                                                        .SONGS
                                                )
                                        }
                                    )
                                }
                            }
                        } else Column(Modifier.fillMaxSize()) {
                            // Tiempo escuchado fresco al entrar:
                            // «Más escuchadas» no ordena con los
                            // datos de cuando se abrió la app.
                            LaunchedEffect(Unit) {
                                viewModel.refreshListenedSeconds()
                            }
                            SongsSortHeader(
                                count = sortedSongs.size,
                                sort = songsSort,
                                onClick = {
                                    viewModel.refreshListenedSeconds()
                                    showSongsSortSheet = true
                                }
                            )
                            androidx.compose.foundation.layout.Box(
                                Modifier.weight(1f)
                            ) {
                        SongsTab(
                            songs = sortedSongs,
                            favorites = favorites,
                            currentId = currentSongId,
                            isPlaying = isPlaying,
                            onPlay = { song ->
                                // La cola sigue el orden visible.
                                val list = sortedSongs
                                onPlayList(list, list.indexOfFirst { it.id == song.id }, null)
                            },
                            onFavorite = viewModel::toggleFavorite,
                            onMenu = onSongMenu,
                            listState = songsListState,
                            customCovers = customCovers,
                            customMetadata = customMetadata,
                            selectionMode = selectionMode,
                            selectedIds = selectedIdsSet,
                            onToggleSelect = { song ->
                                if (song.id in selectedIds) selectedIds.remove(song.id)
                                else selectedIds.add(song.id)
                            },
                            onEnterSelection = { song ->
                                selectionMode = true
                                selectedIds.clear()
                                selectedIds.add(song.id)
                            },
                            showAlphabetBar =
                                songsSort.criterion.alphabetical,
                            alphabetByArtist = songsSort.criterion ==
                                com.aural.player.data
                                    .SongsSortCriterion.ARTIST,
                            alphabetReversed = songsSort.reversed
                        )
                            }
                        }

                        "artists" -> if (searchOnline) {
                            val artistsUi = if (library.query.isBlank()) {
                                onlineSuggestions?.artists ?: emptyList()
                            } else {
                                onlineResults.artists
                            }
                            Column(Modifier.fillMaxSize()) {
                                OnlineSearchNotice(
                                    hasInternet = viewModel.hasInternet(),
                                    onlineError = onlineError,
                                    onRetry = {
                                        retryOnlineSection(
                                            com.aural.player.youtube
                                                .OnlineSearchSection
                                                .ARTISTS
                                        )
                                    }
                                )
                                if (((onlineSectionPending(
                                            com.aural.player.youtube
                                                .OnlineSearchSection.ARTISTS
                                        ) || onlineSuggestionsLoading) ||
                                        loadingCollection) &&
                                    artistsUi.isEmpty()
                                ) {
                                    OnlineSkeletonList()
                                } else {
                                    OnlineArtistsTab(
                                        artists = artistsUi,
                                        hasInternet = viewModel.hasInternet(),
                                        onlineError = onlineError,
                                        onRetry = {
                                            retryOnlineSection(
                                                com.aural.player.youtube
                                                    .OnlineSearchSection
                                                    .ARTISTS
                                            )
                                        },
                                        onOpen = onOpenOnlineCollection,
                                        listState = onlineArtistsListState,
                                        bottomInset = alphabetBottomInset,
                                        pageState = if (
                                            library.query.isBlank()
                                        ) {
                                            null
                                        } else {
                                            onlinePageStates[
                                                com.aural.player.youtube
                                                    .OnlineSearchSection
                                                    .ARTISTS
                                            ]
                                        },
                                        onLoadMore = {
                                            youTubeManager
                                                ?.loadMoreOnlineSection(
                                                    onlineQuery,
                                                    com.aural.player
                                                        .youtube
                                                        .OnlineSearchSection
                                                        .ARTISTS
                                                )
                                        }
                                    )
                                }
                            }
                        } else Column(Modifier.fillMaxSize()) {
                            // Tiempo escuchado fresco al entrar,
                            // como en Canciones.
                            LaunchedEffect(Unit) {
                                viewModel.refreshListenedSeconds()
                            }
                            LibrarySortHeader(
                                countText = if (sortedArtists.size == 1) {
                                    "1 artista"
                                } else {
                                    "${sortedArtists.size} artistas"
                                },
                                criterionLabel = artistsSort.criterion.label,
                                reversed = artistsSort.reversed,
                                contentDescription = "Ordenar artistas",
                                onClick = {
                                    viewModel.refreshListenedSeconds()
                                    showArtistsSortSheet = true
                                }
                            )
                            Box(Modifier.weight(1f)) {
                                ArtistsTab(
                                    artists = sortedArtists,
                                    localArtistMeta = localArtistMeta,
                                    onOpen = { name -> onOpenArtist(name) },
                                    gridState = artistsGridState,
                                    showAlphabetBar =
                                        artistsSort.criterion.alphabetical,
                                    alphabetReversed = artistsSort.reversed,
                                    bottomInset = alphabetBottomInset
                                )
                            }
                        }

                        "albums" -> if (searchOnline) {
                            val albumsUi = if (library.query.isBlank()) {
                                onlineSuggestions?.albums ?: emptyList()
                            } else {
                                onlineResults.albums
                            }
                            Column(Modifier.fillMaxSize()) {
                                OnlineSearchNotice(
                                    hasInternet = viewModel.hasInternet(),
                                    onlineError = onlineError,
                                    onRetry = {
                                        retryOnlineSection(
                                            com.aural.player.youtube
                                                .OnlineSearchSection
                                                .ALBUMS
                                        )
                                    }
                                )
                                if (((onlineSectionPending(
                                            com.aural.player.youtube
                                                .OnlineSearchSection.ALBUMS
                                        ) || onlineSuggestionsLoading) ||
                                        loadingCollection) &&
                                    albumsUi.isEmpty()
                                ) {
                                    OnlineSkeletonList()
                                } else {
                                    OnlineAlbumsTab(
                                        albums = albumsUi,
                                        hasInternet = viewModel.hasInternet(),
                                        onlineError = onlineError,
                                        onRetry = {
                                            retryOnlineSection(
                                                com.aural.player.youtube
                                                    .OnlineSearchSection
                                                    .ALBUMS
                                            )
                                        },
                                        onOpen = onOpenOnlineCollection,
                                        listState = onlineAlbumsListState,
                                        bottomInset = alphabetBottomInset,
                                        pageState = if (
                                            library.query.isBlank()
                                        ) {
                                            null
                                        } else {
                                            onlinePageStates[
                                                com.aural.player.youtube
                                                    .OnlineSearchSection
                                                    .ALBUMS
                                            ]
                                        },
                                        onLoadMore = {
                                            youTubeManager
                                                ?.loadMoreOnlineSection(
                                                    onlineQuery,
                                                    com.aural.player
                                                        .youtube
                                                        .OnlineSearchSection
                                                        .ALBUMS
                                                )
                                        }
                                    )
                                }
                            }
                        } else Column(Modifier.fillMaxSize()) {
                            // Tiempo escuchado fresco al entrar,
                            // como en Canciones.
                            LaunchedEffect(Unit) {
                                viewModel.refreshListenedSeconds()
                            }
                            LibrarySortHeader(
                                countText = if (sortedAlbums.size == 1) {
                                    "1 álbum"
                                } else {
                                    "${sortedAlbums.size} álbumes"
                                },
                                criterionLabel = albumsSort.criterion.label,
                                reversed = albumsSort.reversed,
                                contentDescription = "Ordenar álbumes",
                                onClick = {
                                    viewModel.refreshListenedSeconds()
                                    showAlbumsSortSheet = true
                                }
                            )
                            Box(Modifier.weight(1f)) {
                                AlbumsTab(
                                    albums = sortedAlbums,
                                    onOpen = { title -> onOpenAlbum(title) },
                                    gridState = albumsGridState,
                                    customCovers = customCovers,
                                    albumCovers = albumCovers,
                                    onOpenAlbum = onOpenAlbumById,
                                    showAlphabetBar =
                                        albumsSort.criterion.alphabetical,
                                    alphabetByArtist =
                                        albumsSort.criterion ==
                                            com.aural.player.data
                                                .AlbumsSortCriterion.ARTIST,
                                    alphabetReversed = albumsSort.reversed,
                                    bottomInset = alphabetBottomInset
                                )
                            }
                        }

                        "playlists" -> if (searchOnline) {
                            val playlistsUi = if (library.query.isBlank()) {
                                onlineSuggestions?.playlists ?: emptyList()
                            } else {
                                onlineResults.playlists
                            }
                            Column(Modifier.fillMaxSize()) {
                                OnlineSearchNotice(
                                    hasInternet = viewModel.hasInternet(),
                                    onlineError = onlineError,
                                    onRetry = {
                                        retryOnlineSection(
                                            com.aural.player.youtube
                                                .OnlineSearchSection
                                                .PLAYLISTS
                                        )
                                    }
                                )
                                if (((onlineSectionPending(
                                            com.aural.player.youtube
                                                .OnlineSearchSection.PLAYLISTS
                                        ) || onlineSuggestionsLoading) ||
                                        loadingCollection) &&
                                    playlistsUi.isEmpty()
                                ) {
                                    OnlineSkeletonList()
                                } else {
                                    OnlinePlaylistsTab(
                                        playlists = playlistsUi,
                                        hasInternet = viewModel.hasInternet(),
                                        onlineError = onlineError,
                                        onRetry = {
                                            retryOnlineSection(
                                                com.aural.player.youtube
                                                    .OnlineSearchSection
                                                    .PLAYLISTS
                                            )
                                        },
                                        onOpen = onOpenOnlineCollection,
                                        onPlay = playOnlineCollection,
                                        listState = playlistsListState,
                                        savedUrls = savedOnlinePlaylists
                                            .map { it.url }.toSet(),
                                        onToggleSaved = {
                                            viewModel.toggleSavedOnlinePlaylist(it)
                                        },
                                        pageState = if (
                                            library.query.isBlank()
                                        ) {
                                            null
                                        } else {
                                            onlinePageStates[
                                                com.aural.player.youtube
                                                    .OnlineSearchSection
                                                    .PLAYLISTS
                                            ]
                                        },
                                        onLoadMore = {
                                            youTubeManager
                                                ?.loadMoreOnlineSection(
                                                    onlineQuery,
                                                    com.aural.player
                                                        .youtube
                                                        .OnlineSearchSection
                                                        .PLAYLISTS
                                                )
                                        }
                                    )
                                }
                            }
                        } else {
                            val visiblePlaylists = if (library.query.isBlank()) {
                                playlists
                            } else {
                                playlists.filter {
                                    it.name.contains(library.query, true)
                                }
                            }
                            if (library.query.isNotBlank() && visiblePlaylists.isEmpty()) {
                                EmptyState("Busqué por todos lados y nada. Prueba con otro nombre 🔎", auriPose = AuriPose.NO_RESULTS)
                            } else {
                            val downloadsPl = playlists.firstOrNull { it.name == "Descargas" }
                            val dailySongs = viewModel.dailyPlaylistSongs()
                            val recentSongs = viewModel.recentlyAddedSongs()
                            PlaylistsTab(
                                playlists = visiblePlaylists,
                                songCount = { viewModel.songsOfPlaylist(it).size },
                                onCreate = { showNewPlaylist = true },
                                onOpen = { pl -> onOpenPlaylist(pl.id) },
                                onPlayPlaylist = { pl -> onPlayList(viewModel.songsOfPlaylist(pl), 0, pl.id) },
                                onRename = { pl -> renameTarget = pl },
                                onDelete = { pl -> deleteTarget = pl },
                                onExport = { pl -> viewModel.exportPlaylist(appContext, pl.id) },
                                onShare = { pl -> viewModel.sharePlaylist(appContext, pl.id) },
                                onImport = {
                                    // El .m3u viaja como documento
                                    // (WhatsApp lo rechaza como
                                    // audio): el selector acepta
                                    // también ese tipo.
                                    m3uPicker.launch(
                                        arrayOf(
                                            "audio/x-mpegurl",
                                            "audio/mpegurl",
                                            "application/x-mpegurl",
                                            "application/vnd.apple.mpegurl",
                                            "application/octet-stream",
                                            "text/plain"
                                        )
                                    )
                                },
                                hasFavorites = favorites.isNotEmpty(),
                                onOpenFavorites = { onOpenPlaylist(FAVORITES_ID) },
                                downloadsCount = downloadsPl?.let { viewModel.songsOfPlaylist(it).size } ?: 0,
                                onOpenDownloads = { downloadsPl?.let { onOpenPlaylist(it.id) } },
                                dailySongCount = dailySongs.size,
                                dailyCoverUri = dailySongs.firstOrNull()?.let { song ->
                                    customCovers[song.id] ?: song.albumArtUri
                                },
                                onOpenDaily = { onOpenPlaylist(DAILY_PLAYLIST_ID) },
                                onPlayDaily = {
                                    if (dailySongs.isNotEmpty()) onPlayList(dailySongs, 0, DAILY_PLAYLIST_ID)
                                },
                                onSaveDailyPermanent = { showSaveDaily = true },
                                recentSongCount = recentSongs.size,
                                recentCoverUri = recentSongs.firstOrNull()?.let { song ->
                                    customCovers[song.id] ?: song.albumArtUri
                                },
                                onOpenRecent = { onOpenPlaylist(RECENTLY_ADDED_ID) },
                                listState = playlistsListState,
                                playlistCovers = playlistCovers,
                                firstSongCover = { pl ->
                                    viewModel.songsOfPlaylist(pl).firstOrNull()?.let { song ->
                                        customCovers[song.id] ?: song.albumArtUri
                                    }
                                },
                                onRemoveCover = { pl -> viewModel.setPlaylistCover(pl.id, "") },
                                showFixedEntries = library.query.isBlank(),
                                savedOnlinePlaylists = if (
                                    library.query.isBlank()
                                ) {
                                    savedOnlinePlaylists
                                } else {
                                    savedOnlinePlaylists.filter {
                                        it.title.contains(library.query, true)
                                    }
                                },
                                onOpenSavedOnlinePlaylist = { saved ->
                                    onOpenOnlineCollection(
                                        com.aural.player.youtube.OnlineCollectionResult(
                                            kind = com.aural.player.youtube
                                                .OnlineCollectionKind.PLAYLIST,
                                            url = saved.url,
                                            title = saved.title,
                                            subtitle = saved.subtitle,
                                            thumbnailUrl = saved.coverUri(),
                                            thumbnailLargeUrl = saved.coverLargeUri()
                                        )
                                    )
                                },
                                onPlaySavedOnlinePlaylist = { saved ->
                                    playOnlineCollection(
                                        com.aural.player.youtube.OnlineCollectionResult(
                                            kind = com.aural.player.youtube
                                                .OnlineCollectionKind.PLAYLIST,
                                            url = saved.url,
                                            title = saved.title,
                                            subtitle = saved.subtitle,
                                            thumbnailUrl = saved.coverUri(),
                                            thumbnailLargeUrl = saved.coverLargeUri()
                                        )
                                    )
                                },
                                onRemoveSavedOnlinePlaylist = { saved ->
                                    savedDeleteTarget = saved
                                },
                                onRenameSavedOnlinePlaylist = { saved ->
                                    savedRenameTarget = saved
                                },
                                onExportSavedOnlinePlaylist = { saved ->
                                    viewModel.exportSavedOnlinePlaylist(
                                        appContext, saved.url
                                    )
                                },
                                onRemoveSavedOnlinePlaylistCover = { saved ->
                                    viewModel.removeSavedOnlinePlaylistCover(
                                        saved.url
                                    )
                                },
                                onShareSavedOnlinePlaylist = { saved ->
                                    viewModel.shareSavedOnlinePlaylist(
                                        appContext, saved.url
                                    )
                                }
                            )
                            }
                        }
                    // CUBA e INTERNACIONAL arriba al entrar,
                    // pero dentro de la lista: al hacer
                    // scroll se mueven con ella y Radio
                    // Browser gana toda la pantalla.
                    "radio" -> if (searchOnline) {
                        val showingSuggestions = library.query.isBlank()
                        RadioSearchTab(
                            stations = if (showingSuggestions) {
                                radioSuggestions
                            } else {
                                radioSearchResults
                            },
                            savedIds = radioStations.map { it.id }.toSet(),
                            searching = if (showingSuggestions) {
                                radioSuggestionsLoading
                            } else {
                                radioSearching
                            },
                            pending = !showingSuggestions &&
                                radioSearchQuery != library.query.trim(),
                            hasInternet = viewModel.hasInternet(),
                            onPlay = { viewModel.playRadioStation(it) },
                            onToggleSaved = { station ->
                                if (radioStations.any { it.id == station.id }) {
                                    viewModel.removeRadioStation(station)
                                } else {
                                    viewModel.addRadioStation(station)
                                }
                            },
                            listState = radioListState,
                            headerContent = {
                                AuralStationsHeader(
                                    viewModel = viewModel,
                                    onOpenRadioJam = onOpenRadioJam,
                                    active = pagerState.currentPage == page
                                )
                            },
                            pageState = if (showingSuggestions) {
                                null
                            } else {
                                radioPageState
                            },
                            onLoadMore = {
                                viewModel.loadMoreRadioSearch()
                            },
                            searchError = !showingSuggestions &&
                                radioSearchError,
                            onRetry = {
                                if (!viewModel.hasInternet()) {
                                    android.widget.Toast
                                        .makeText(
                                            appContext,
                                            "Sin conexión todavía",
                                            android.widget.Toast
                                                .LENGTH_SHORT
                                        ).show()
                                } else if (showingSuggestions) {
                                    viewModel
                                        .loadRadioSuggestions(
                                            visible = true
                                        )
                                } else {
                                    viewModel.searchRadio(
                                        library.query.trim()
                                    )
                                }
                            }
                        )
                    } else RadioTab(
                        stations = if (library.query.isBlank()) {
                            radioStations
                        } else {
                            radioStations.filter {
                                it.name.contains(library.query, true) ||
                                    it.country.contains(library.query, true) ||
                                    it.genre.contains(library.query, true)
                            }
                        },
                        onPlay = { viewModel.playRadioStation(it) },
                        onRemove = { viewModel.removeRadioStation(it) },
                        onSearch = {
                            onTabSelected(tabOrder.indexOf("radio"))
                            searchFocusRequester.requestFocus()
                        },
                        listState = radioListState,
                        auriRadioSeen = FeatureKeys.AURI_RADIO in
                            seenFeatures,
                        onAuriRadioSeen = {
                            viewModel.markFeatureSeen(
                                FeatureKeys.AURI_RADIO
                            )
                        },
                        onOpenDetail = onOpenRadioStation,
                        headerContent = {
                            AuralStationsHeader(
                                viewModel = viewModel,
                                onOpenRadioJam = onOpenRadioJam,
                                active = pagerState.currentPage == page
                            )
                        }
                    )
                    "podcasts" -> if (searchOnline) {
                            val showingSuggestions = library.query.isBlank()
                            PodcastSearchTab(
                                shows = if (showingSuggestions) {
                                    podcastSuggestions
                                } else {
                                    podcastSearchResults
                                },
                                savedFeedUrls = podcastShows.map { it.feedUrl }.toSet(),
                                searching = if (showingSuggestions) {
                                    podcastSuggestionsLoading
                                } else {
                                    podcastSearching
                                },
                                pending = !showingSuggestions &&
                                    podcastSearchQuery != library.query.trim(),
                                hasInternet = viewModel.hasInternet(),
                                onOpen = onOpenPodcastShow,
                                onPlay = { viewModel.playPodcastShow(it) },
                                onToggleSaved = { show ->
                                    if (podcastShows.any { it.feedUrl == show.feedUrl }) {
                                        viewModel.removePodcastShow(show)
                                    } else {
                                        viewModel.addPodcastShow(show)
                                    }
                                },
                                listState = podcastsListState,
                                pageState = if (showingSuggestions) {
                                    null
                                } else {
                                    podcastPageState
                                },
                                onLoadMore = {
                                    viewModel.loadMorePodcastSearch()
                                },
                                searchError =
                                    !showingSuggestions &&
                                        podcastSearchError,
                                onRetry = {
                                    if (!viewModel
                                            .hasInternet()
                                    ) {
                                        android.widget.Toast
                                            .makeText(
                                                appContext,
                                                "Sin conexión todavía",
                                                android.widget
                                                    .Toast
                                                    .LENGTH_SHORT
                                            ).show()
                                    } else if (
                                        showingSuggestions
                                    ) {
                                        viewModel
                                            .loadPodcastSuggestions(
                                                visible = true
                                            )
                                    } else {
                                        viewModel.searchPodcasts(
                                            library.query.trim()
                                        )
                                    }
                                }
                            )
                        } else PodcastsTab(
                            shows = if (library.query.isBlank()) {
                                podcastShows
                            } else {
                                podcastShows.filter {
                                    it.title.contains(library.query, true) ||
                                        it.author.contains(library.query, true)
                                }
                            },
                            progress = podcastProgress,
                            onPlay = { viewModel.playPodcastShow(it) },
                            onRemove = { viewModel.removePodcastShow(it) },
                            onSearch = {
                                onTabSelected(tabOrder.indexOf("podcasts"))
                                searchFocusRequester.requestFocus()
                            },
                            listState = podcastsListState,
                            onOpenDetail = onOpenPodcastShow,
                            onOpenContinue = onOpenPodcastContinue
                        )
                    "downloads" -> {
                            val ytm = youTubeManager
                            if (ytm != null) {
                                DownloadsScreen(
                                    youTubeManager = ytm,
                                    viewModel = viewModel,
                                    listState = downloadsListState,
                                    requestedTab = downloadsRequestedTab,
                                    onDownloadComplete = { fileName, mediaId, result, tagsEmbedded ->
                                        if (fileName != null) {
                                            viewModel.addDownloadToPlaylist(
                                                fileName, mediaId, result, tagsEmbedded
                                            )
                                            // Si los tags no quedaron en el
                                            // archivo (p. ej. .webm), la
                                            // metadata queda en los datos
                                            // propios de la app.
                                            if (!tagsEmbedded) {
                                                viewModel.applyYouTubeMetadataFallback(
                                                    mediaId, result.title, result.artist,
                                                    result.thumbnailUrl,
                                                    result.album ?: ""
                                                )
                                            }
                                            android.widget.Toast.makeText(
                                                appContext,
                                                "Canción descargada",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            } else {
                                Text("Catálogo no disponible")
                            }
                        }
                        "folders" -> FoldersTab(
                            folders = folders,
                            onOpen = { folder -> onOpenFolder(folder) },
                            onHideFolder = { folder ->
                                requestHideFolders(listOf(folder))
                            },
                            onHideFolders = { chosen ->
                                requestHideFolders(chosen)
                            },
                            listState = foldersListState
                        )
                    }
                }
            }
        }
            androidx.compose.material.pullrefresh.PullRefreshIndicator(
                refreshing = isRefreshing,
                state = pullState,
                modifier = Modifier.align(Alignment.TopCenter),
                contentColor = MaterialTheme.colorScheme.primary,
                backgroundColor = MaterialTheme.colorScheme.surface
            )
        }
    }

        StreamingNoticeDialog(viewModel)

        // ---- Menú ⋮ de una canción online de la búsqueda ----
        onlineMenuTarget?.let { result ->
            OnlineSongMenuSheet(
                result = result,
                playlists = playlists,
                viewModel = viewModel,
                youTubeManager = youTubeManager,
                onOpenJam = onOpenRadioJam,
                onDismiss = { onlineMenuTarget = null }
            )
        }

        // ---- Menú general ⋮ fijo arriba a la derecha, como antes ----
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Indicador minimalista de descarga en curso:
                // icono con anillo de progreso; al tocarlo,
                // Descargas → Descargando.
                val ytDetails = youTubeManager?.details
                    ?.collectAsStateWithLifecycle()?.value ?: emptyMap()
                val podDetails by viewModel.podcastDownloadDetails
                    .collectAsStateWithLifecycle()
                val activeFractions = ytDetails.values.map { it.fraction } +
                    podDetails.values.map { it.fraction }
                if (activeFractions.isNotEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable {
                                downloadsRequestedTab = 1
                                onTabSelected(tabOrder.indexOf("downloads"))
                            }
                    ) {
                        CircularProgressIndicator(
                            progress = { activeFractions.average().toFloat() },
                            modifier = Modifier.size(34.dp),
                            strokeWidth = 3.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        AuralIcon(
                            LucideIcons.Download,
                            contentDescription = "Descargando",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            // Aural Party fijo junto a los tres puntitos, siempre
            // visible; el indicador de descargas, cuando aparece,
            // va a su izquierda sin solaparse. Sin círculo: con
            // sala Party activa el icono en sí se tiñe con el
            // color del tema (primary) y sin sala queda
            // atenuado en gris, bien visible.
            val partyState by viewModel.radioJam.state
                .collectAsStateWithLifecycle()
            val partyActive =
                partyState.room?.isStation == false
            // Con la radio sonando, el mismo botón enseña un
            // icono de radio vectorial (sin emoji): se ve de
            // un vistazo qué está en el aire. En pausa local
            // deja de contar como sonando.
            val radioActive =
                partyState.room?.isStation == true &&
                    partyState.playback.isPlaying &&
                    !partyState.localPaused
            val sessionActive = partyActive || radioActive
            // Globo de primera vez de Aural Party, como el de
            // la letra: se descarta SOLO tocándolo o entrando
            // a Party. Antes se marcaba visto en cuanto
            // aparecía y el propio cambio de estado lo apagaba
            // (parecía que un modal o diálogo lo cerraba).
            // Ahora se marca visto al descartarlo; el respiro
            // deja que DataStore emita las funciones vistas
            // sin destello a quien ya lo vio.
            val partyHintSeen =
                FeatureKeys.AURAL_PARTY in seenFeatures
            var showPartyHint by remember { mutableStateOf(false) }
            val partyHintSeenNow by
                androidx.compose.runtime.rememberUpdatedState(
                    partyHintSeen
                )
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(900)
                if (!partyHintSeenNow) showPartyHint = true
            }
            fun dismissPartyHint() {
                showPartyHint = false
                viewModel.markFeatureSeen(FeatureKeys.AURAL_PARTY)
            }
            // Icono Party con pulso suave constante cuando
            // hay sala: escala en graphicsLayer,
            // recomposición solo de este botón y a ritmo
            // de pantalla.
            val partyPulseTransition =
                androidx.compose.animation.core
                    .rememberInfiniteTransition(
                        label = "partyPulse"
                    )
            val partyPulse by partyPulseTransition
                .animateFloat(
                    initialValue = 1f,
                    targetValue = if (sessionActive) 1.08f else 1f,
                    animationSpec = androidx.compose
                        .animation.core.infiniteRepeatable(
                            animation = tween(
                                durationMillis = 900,
                                easing = FastOutSlowInEasing
                            ),
                            repeatMode = androidx.compose
                                .animation.core.RepeatMode
                                .Reverse
                        ),
                    label = "partyPulseScale"
                )
            Box {
                IconButton(
                    onClick = {
                        dismissPartyHint()
                        onOpenRadioJam()
                    },
                    modifier = if (sessionActive) {
                        Modifier.graphicsLayer {
                            scaleX = partyPulse
                            scaleY = partyPulse
                        }
                    } else {
                        Modifier
                    }
                ) {
                    if (radioActive) {
                        AuralIcon(
                            LucideIcons.Radio,
                            contentDescription = "Radio Aural",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    } else if (isDoomsday) {
                        // En Doomsday, Party es el logo de
                        // los 4 Fantásticos de Dahel en vez
                        // del icono de personas.
                        DoomsdayFantasticFourIcon(
                            alpha = if (partyActive) 1f else 0.8f
                        )
                    } else {
                        AuralIcon(
                            LucideIcons.Users,
                            contentDescription = "Aural Party",
                            tint = if (partyActive) {
                                // Sin círculo: el icono en sí
                                // se tiñe con el color del tema.
                                MaterialTheme.colorScheme.primary
                            } else {
                                // Atenuado en gris, bien
                                // visible sobre claro y oscuro;
                                // el color del tema queda para
                                // el Party activo y el globo.
                                MaterialTheme.colorScheme
                                    .onSurfaceVariant
                                    .copy(alpha = 0.8f)
                            }
                        )
                    }
                }
                if (showPartyHint) {
                    PartyHintBubble(
                        onDismiss = { dismissPartyHint() }
                    )
                }
            }
            IconButton(onClick = { showGeneralMenu = true }) {
                AuralIcon(LucideIcons.EllipsisVertical, contentDescription = "Menú")
            }
            }
            DropdownMenu(
                expanded = showGeneralMenu,
                onDismissRequest = { showGeneralMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Tema") },
                    leadingIcon = { AuralIcon(LucideIcons.Brush, null, Modifier.size(22.dp)) },
                    onClick = { showGeneralMenu = false; onOpenThemes() }
                )
                DropdownMenuItem(
                    text = { Text("Buscar actualizaciones") },
                    leadingIcon = { AuralIcon(LucideIcons.Download, null, Modifier.size(22.dp)) },
                    onClick = {
                        showGeneralMenu = false
                        if (!checkingUpdate) {
                            checkingUpdate = true
                            refreshScope.launch {
                                settingsStore.setLastUpdateCheckMs(
                                    System.currentTimeMillis()
                                )
                                when (val result = checkForUpdate(appContext)) {
                                    is UpdateCheckResult.Available ->
                                        showUpdateDialog = result.info
                                    is UpdateCheckResult.UpToDate ->
                                        manualUpdateMessage =
                                            "Ya tienes la última versión de Aural."
                                    is UpdateCheckResult.Error ->
                                        manualUpdateMessage =
                                            "No se pudo comprobar la actualización. " +
                                            "Revisa tu conexión e inténtalo de nuevo."
                                }
                                checkingUpdate = false
                            }
                        }
                    }
                )
                DropdownMenuItem(
                    text = { Text("Apoyar a Aural") },
                    leadingIcon = { AuralIcon(LucideIcons.HeartFilled, null, Modifier.size(22.dp)) },
                    onClick = { showGeneralMenu = false; onOpenDonate() }
                )
                DropdownMenuItem(
                    text = { Text("Contacto") },
                    leadingIcon = { AuralIcon(LucideIcons.Mail, null, Modifier.size(22.dp)) },
                    onClick = { showGeneralMenu = false; onOpenContact() }
                )
                DropdownMenuItem(
                    text = { Text("Estadísticas") },
                    leadingIcon = { AuralIcon(LucideIcons.ChartColumn, null, Modifier.size(22.dp)) },
                    trailingIcon = if (FeatureKeys.TOP10 !in seenFeatures) {
                        { FeatureDot() }
                    } else null,
                    onClick = {
                        showGeneralMenu = false
                        viewModel.markFeatureSeen(FeatureKeys.TOP10)
                        onOpenTop10()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Ajustes") },
                    leadingIcon = { AuralIcon(LucideIcons.Settings, null, Modifier.size(22.dp)) },
                    onClick = { showGeneralMenu = false; onOpenSettings() }
                )
            }
        }
    }

    // ---- v1.0.7: barra de selección múltiple ----
    androidx.activity.compose.BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedIds.clear()
    }
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
    androidx.compose.animation.AnimatedVisibility(
        visible = selectionMode,
        enter = androidx.compose.animation.slideInVertically { -it },
        exit = androidx.compose.animation.slideOutVertically { -it }
    ) {
        androidx.compose.material3.Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 8.dp,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(
                bottomStart = 20.dp, bottomEnd = 20.dp
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    selectionMode = false
                    selectedIds.clear()
                }) {
                    AuralIcon(LucideIcons.X, contentDescription = "Cancelar selección")
                }
                Text(
                    text = "${selectedIds.size} seleccionada${if (selectedIds.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                // v1.0.9: "Todas" vive aquí arriba, junto al conteo — la
                // barra de abajo queda con 4 acciones y no se aprieta.
                TextButton(
                    onClick = {
                        // Selecciona las canciones VISIBLES (respeta el
                        // filtro/búsqueda activo, que ya viene en `songs`).
                        selectedIds.addAll(songs.map { it.id }.filter { it !in selectedIds })
                    },
                    enabled = songs.isNotEmpty()
                ) {
                    AuralIcon(
                        LucideIcons.SquareDashed,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Todas")
                }
            }
        }
    }
    } // v1.0.7: cierra Box de la barra de selección

    // ---- v1.0.7: barra de acciones inferior (zona del pulgar) ----
    // 100dp de aire abajo para quedar sobre el mini-reproductor. La
    // barra va centrada con márgenes laterales iguales y acciones con
    // el mismo ancho: sin el hueco asimétrico de la derecha, que
    // apretaba la última acción y partía su texto.
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, bottom = 100.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
    androidx.compose.animation.AnimatedVisibility(
        visible = selectionMode,
        enter = androidx.compose.animation.slideInVertically { it },
        exit = androidx.compose.animation.slideOutVertically { it }
    ) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 8.dp,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectionActionButton(
                    modifier = Modifier.weight(1f),
                    icon = LucideIcons.ListPlus,
                    label = "Playlist",
                    enabled = selectedIds.isNotEmpty(),
                    onClick = { showPlaylistPicker = true }
                )
                SelectionActionButton(
                    modifier = Modifier.weight(1f),
                    icon = LucideIcons.ListMusic,
                    label = "A la cola",
                    enabled = selectedIds.isNotEmpty(),
                    onClick = {
                        val byId = songs.associateBy { it.id }
                        viewModel.playback.enqueueAll(selectedIds.mapNotNull { byId[it] })
                        selectionMode = false
                        selectedIds.clear()
                    }
                )
                SelectionActionButton(
                    modifier = Modifier.weight(1f),
                    icon = com.aural.player.shared.AuralIcons.People,
                    label = "Aural Party",
                    enabled = selectedIds.isNotEmpty(),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = {
                        val byId = songs.associateBy { it.id }
                        val chosen = selectedIds
                            .mapNotNull { byId[it] }
                        selectionMode = false
                        selectedIds.clear()
                        viewModel.requestJam(
                            title = "Selección",
                            songs = chosen,
                            youTubeManager = youTubeManager,
                            onOpenJam = onOpenRadioJam
                        )
                    }
                )
                SelectionActionButton(
                    modifier = Modifier.weight(1f),
                    icon = LucideIcons.HeartFilled,
                    label = "Favorita",
                    enabled = selectedIds.isNotEmpty(),
                    tint = Color(0xFFE5484D),
                    onClick = {
                        viewModel.addFavorites(selectedIds.toList())
                        selectionMode = false
                        selectedIds.clear()
                    }
                )
                SelectionActionButton(
                    modifier = Modifier.weight(1f),
                    icon = LucideIcons.Trash2,
                    label = "Eliminar",
                    enabled = selectedIds.isNotEmpty(),
                    tint = MaterialTheme.colorScheme.error,
                    onClick = {
                        pendingDeleteIds = selectedIds.toList()
                        showDeleteSongsConfirm = true
                    }
                )
            }
        }
    }
    } // v1.0.7: cierra Box de la barra de acciones inferior

    // ---- Hoja de orden de Canciones (1.5.2) ----
    // Se queda abierta al elegir o invertir, para que la
    // flecha del criterio activo se pueda tocar en el acto;
    // se cierra deslizando o tocando fuera. La lista se
    // reordena en vivo detrás y vuelve arriba, porque la
    // posición vieja ya no significa nada.
    if (showSongsSortSheet) {
        SongsSortSheet(
            sort = songsSort,
            onSelect = { chosen ->
                viewModel.setSongsSort(chosen)
                if (sortedSongs.isNotEmpty()) {
                    refreshScope.launch {
                        songsListState.scrollToItem(0)
                    }
                }
            },
            onDismiss = { showSongsSortSheet = false }
        )
    }

    // ---- Hojas de orden de Artistas y Álbumes (1.5.2) ----
    // Mismo trato que Canciones: se quedan abiertas al elegir
    // o invertir, la rejilla se reordena en vivo detrás y
    // vuelve arriba.
    if (showArtistsSortSheet) {
        ArtistsSortSheet(
            sort = artistsSort,
            onSelect = { chosen ->
                viewModel.setArtistsSort(chosen)
                if (sortedArtists.isNotEmpty()) {
                    refreshScope.launch {
                        artistsGridState.scrollToItem(0)
                    }
                }
            },
            onDismiss = { showArtistsSortSheet = false }
        )
    }
    if (showAlbumsSortSheet) {
        AlbumsSortSheet(
            sort = albumsSort,
            onSelect = { chosen ->
                viewModel.setAlbumsSort(chosen)
                if (sortedAlbums.isNotEmpty()) {
                    refreshScope.launch {
                        albumsGridState.scrollToItem(0)
                    }
                }
            },
            onDismiss = { showAlbumsSortSheet = false }
        )
    }

    // ---- Diálogo para crear playlist ----
    renameTarget?.let { pl ->        RenamePlaylistDialog(
            currentName = pl.name,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                viewModel.renamePlaylist(pl.id, newName)
                renameTarget = null
            }
        )
    }

    savedRenameTarget?.let { saved ->
        RenamePlaylistDialog(
            currentName = saved.title,
            onDismiss = { savedRenameTarget = null },
            onConfirm = { newName ->
                viewModel.renameSavedOnlinePlaylist(saved.url, newName)
                savedRenameTarget = null
            }
        )
    }

    savedDeleteTarget?.let { saved ->
        com.aural.player.ui.components.HoldDeleteDialog(
            title = "Eliminar playlist",
            body = "¿Eliminar \"${saved.title}\"?",
            confirmLabel = "Eliminar",
            onDismiss = { savedDeleteTarget = null },
            onConfirm = {
                viewModel.removeSavedOnlinePlaylist(saved.url)
                savedDeleteTarget = null
            }
        )
    }

    deleteTarget?.let { pl ->
        com.aural.player.ui.components.HoldDeleteDialog(
            title = "Eliminar playlist",
            body = "¿Eliminar \"${pl.name}\"?",
            confirmLabel = "Eliminar",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deletePlaylist(pl.id)
                deleteTarget = null
            }
        )
    }

    // v1.0.9: confirmación antes de borrar los archivos seleccionados.
    if (showDeleteSongsConfirm) {
        com.aural.player.ui.components.HoldDeleteDialog(
            title = "Eliminar canciones",
            body = "¿Eliminar ${pendingDeleteIds.size} " +
                "${if (pendingDeleteIds.size == 1) "canción" else "canciones"}? " +
                "Se borrarán los archivos del dispositivo.",
            confirmLabel = "Eliminar",
            onDismiss = {
                showDeleteSongsConfirm = false
                pendingDeleteIds = emptyList()
            },
            onConfirm = {
                    showDeleteSongsConfirm = false
                    val ids = pendingDeleteIds
                    val request = viewModel.buildDeleteRequest(ids)
                    if (request != null) {
                        deleteSongsLauncher.launch(
                            androidx.activity.result.IntentSenderRequest.Builder(request.intentSender).build()
                        )
                    } else {
                        // API <30: el borrado directo ya se hizo en el ViewModel.
                        android.widget.Toast.makeText(
                            appContext,
                            if (ids.size == 1) "Canción eliminada"
                            else "${ids.size} canciones eliminadas",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        pendingDeleteIds = emptyList()
                        selectionMode = false
                        selectedIds.clear()
                    }
            }
        )
    }

    if (showNewPlaylist) {
        NewPlaylistDialog(
            onDismiss = {
                showNewPlaylist = false
                pendingIdsForNewPlaylist = null
                idsBeforePlaylistCreate = null
            },
            onCreate = { name ->
                viewModel.createPlaylist(name)
                showNewPlaylist = false
            }
        )
    }

    // v1.0.8: al aparecer la playlist recién creada, agregarle la selección
    // pendiente y salir del modo selección.
    LaunchedEffect(playlists) {
        val before = idsBeforePlaylistCreate ?: return@LaunchedEffect
        val pending = pendingIdsForNewPlaylist ?: return@LaunchedEffect
        val newPl = playlists.firstOrNull { it.id !in before }
        if (newPl != null) {
            viewModel.addAllToPlaylist(newPl.id, pending)
            pendingIdsForNewPlaylist = null
            idsBeforePlaylistCreate = null
            selectionMode = false
            selectedIds.clear()
        }
    }

    // v1.0.8: personalizar el orden de las pestañas.
    if (showTabCustomizer) {
        TabCustomizerDialog(
            currentOrder = tabOrder,
            onDismiss = { showTabCustomizer = false },
            onConfirm = { newOrder ->
                viewModel.setLibraryTabOrder(newOrder)
                showTabCustomizer = false
            }
        )
    }

    // ---- Diálogo para guardar la Playlist del día como permanente ----
    if (showSaveDaily) {
        SaveDailyPlaylistDialog(
            onDismiss = { showSaveDaily = false },
            onConfirm = { name ->
                viewModel.saveDailyPlaylistAsPermanent(name)
                showSaveDaily = false
            }
        )
    }

    // ---- v1.0.7: elegir playlist para la selección múltiple ----
    if (showPlaylistPicker) {
        AlertDialog(
            onDismissRequest = { showPlaylistPicker = false },
            title = { Text("Añadir ${selectedIds.size} a la playlist") },
            text = {
                LazyColumn(modifier = Modifier.height(280.dp)) {
                    // v1.0.8: opción para crear una playlist nueva con la selección.
                    item {
                        TextButton(
                            onClick = {
                                pendingIdsForNewPlaylist = selectedIds.toList()
                                idsBeforePlaylistCreate = playlists.map { it.id }.toSet()
                                showPlaylistPicker = false
                                showNewPlaylist = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "＋ Crear nueva playlist",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    items(playlists.distinctBy { it.id }, key = { it.id }) { pl ->
                        TextButton(
                            onClick = {
                                viewModel.addAllToPlaylist(pl.id, selectedIds.toList())
                                showPlaylistPicker = false
                                selectionMode = false
                                selectedIds.clear()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                pl.name,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Start
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPlaylistPicker = false }) { Text("Cancelar") }
            }
        )
    }

    // ---- v1.0.7: confirmar ocultar carpeta ----
    if (folderHideTargets.isNotEmpty()) {
        val targets = folderHideTargets
        AlertDialog(
            onDismissRequest = { folderHideTargets = emptyList() },
            title = { Text("Ocultar carpeta") },
            text = {
                Column {
                    Text(
                        if (targets.size == 1) {
                            "¿Ocultar \"${targets.first().displayName}\" de la biblioteca? " +
                                "Podrás mostrarla de nuevo en Ajustes → Carpetas ocultas."
                        } else {
                            "¿Ocultar ${targets.size} carpetas de la biblioteca? " +
                                "Podrás mostrarlas de nuevo en Ajustes → Carpetas ocultas."
                        }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = hideFolderDontShowAgain,
                            onCheckedChange = { hideFolderDontShowAgain = it }
                        )
                        Text("No mostrar más")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (hideFolderDontShowAgain) {
                        viewModel.setHideFolderDialogDismissed(true)
                    }
                    viewModel.hideFolders(targets.map { it.path }.toSet())
                    folderHideTargets = emptyList()
                }) { Text("Ocultar") }
            },
            dismissButton = {
                TextButton(onClick = { folderHideTargets = emptyList() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // ---- v1.0.7: gestionar carpetas ocultas ----

    // ---- Diálogo de nueva versión (chequeo manual) ----
    var updateInstallProgress by remember { mutableStateOf<Float?>(null) }
    var updateInstallJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var updateInstallCancelled by remember { mutableStateOf(false) }
    updateInstallProgress?.let { progress ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Actualizando") },
            text = {
                Column {
                    Text("Preparando la actualización… ${(progress * 100).toInt()}%")
                    Spacer(Modifier.height(12.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    updateInstallCancelled = true
                    updateInstallJob?.cancel()
                    updateInstallJob = null
                    updateInstallProgress = null
                }) { Text("Cancelar") }
            }
        )
    }
    showUpdateDialog?.let { info ->
        UpdateAvailableDialog(
            info = info,
            installedVersion = com.aural.player.data.installedVersionName(appContext),
            onDownload = { url ->
                showUpdateDialog = null
                appContext.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                )
            },
            onInstallInApp = {
                showUpdateDialog = null
                if (!com.aural.player.data.canInstallPackages(appContext)) {
                    com.aural.player.data.openInstallPermissionSettings(appContext)
                } else {
                    updateInstallCancelled = false
                    updateInstallProgress = 0f
                    updateInstallJob = refreshScope.launch {
                        val file = com.aural.player.data.prepareUpdateApk(
                            appContext, info
                        ) {
                            if (!updateInstallCancelled) {
                                updateInstallProgress = it
                            }
                        }
                        updateInstallProgress = null
                        if (!updateInstallCancelled && file != null) {
                            viewModel.playback.savePlaybackForUpdate()
                            com.aural.player.data.launchInstaller(appContext, file)
                        } else if (!updateInstallCancelled) {
                            android.widget.Toast.makeText(
                                appContext,
                                "No se pudo preparar la actualización",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            },
            onLater = { dontShowAgain ->
                showUpdateDialog = null
                refreshScope.launch {
                    if (dontShowAgain) {
                        settingsStore.setDismissedUpdateVersion(info.version)
                    } else {
                        settingsStore.setUpdateSnoozedAtMs(
                            System.currentTimeMillis()
                        )
                    }
                }
            }
        )
    }

    // ---- Buscando… (chequeo manual en curso) ----
    if (checkingUpdate) {
        androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
            androidx.compose.material3.Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuralLoadingIndicator()
                    Spacer(Modifier.width(16.dp))
                    Text("Buscando actualizaciones…")
                }
            }
        }
    }

    // ---- Resultado del chequeo manual ----
    manualUpdateMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { manualUpdateMessage = null },
            title = { Text("Actualizaciones") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { manualUpdateMessage = null }) { Text("Cerrar") }
            }
        )
    }

    // ---- Ambiente Halloween (tema activo): dibujo puro, no consume toques ----
    // Navidad (diciembre): mismo patrón con ChristmasHomeAmbient.
    if (isHalloween && isAmbientVisible) {
        HalloweenHomeAmbient(Modifier.fillMaxSize())
    }
    if (isChristmas && isAmbientVisible) {
        ChristmasHomeAmbient(Modifier.fillMaxSize())
    }

    // ---- Modales de inicio (uno a la vez, en orden) ----
    when {
        birthdayPending -> {
            BirthdayModal(
                displayName = birthdayDisplayName(userName ?: "", birthday ?: ""),
                onDismiss = { birthdayPending = false }
            )
        }
        welcomePending -> {
            ProfileFormDialog(
                initialName = "",
                initialBirthday = null,
                title = "¿Cómo te llamas?",
                subtitle = "Para saludarte por tu nombre y felicitarte en tu cumpleaños. " +
                    "Todo queda guardado solo en tu teléfono.",
                confirmLabel = "Guardar",
                showSkip = true,
                showDelete = false,
                onSkip = { welcomePending = false; viewModel.setProfileAsked() },
                onDelete = {},
                onDismiss = { welcomePending = false; viewModel.setProfileAsked() },
                onConfirm = { name, md ->
                    welcomePending = false
                    viewModel.saveUserProfile(name, md)
                }
            )
        }
        newsPending -> {
            NewsModal(
                versionName = newsVersion,
                onDismiss = {
                    newsPending = false
                    viewModel.setLastNewsVersion(newsVersion)
                }
            )
        }
    }

}


/** ID virtual para la lista de favoritos dentro de las playlists. */
const val FAVORITES_ID = "favorites"

/** ID virtual para la Playlist del día dentro de las playlists. */
const val DAILY_PLAYLIST_ID = "daily_playlist"

/** ID virtual para Agregadas recientemente dentro de las playlists. v1.0.9. */
const val RECENTLY_ADDED_ID = "recently_added"

/** Contenedor centrado simple. */
@Composable
private fun BoxCentered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

// --------------------------- Pestaña: Inicio ---------------------------
// El inicio de Aural: lo más escuchado, la Sesión DJ y los artistas
// favoritos. Sin barra A-Z (como Descargas y Playlists): es contenido
// corto y curado, no una lista larga.

@Composable
private fun HomeTab(
    topPlaylists: List<TopPlaylist>,
    onOpenPlaylist: (String) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    onSeeAllPlaylists: () -> Unit,
    onDjSession: () -> Unit,
    isDjSessionActive: Boolean,
    onStopDjSession: () -> Unit,
    topArtists: List<TopArtist>,
    trendsSummary: AnonymousStatsSummary? = null,
    onOpenArtist: (String) -> Unit,
    songs: List<Song>,
    customCovers: Map<Long, String>,
    recentSongs: List<Song>,
    onPlayRecent: (Int) -> Unit,
    weekStats: WeekStats,
    streak: com.aural.player.AuralViewModel.StreakUiState,
    weekTopSong: Song?,
    onPlayWeekTopSong: () -> Unit,
    onShuffleAll: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenTop10: () -> Unit,
    onOpenDownloads: () -> Unit,
    hasInternet: Boolean = false,
    onlineSuggestions: com.aural.player.youtube.OnlineSearchResults? = null,
    onlineSongsUi: List<Song> = emptyList(),
    moodArtist: String? = null,
    auralMood: AuralMoodOption = AuralMoodOption.AUTOMATIC,
    onPlayOnlineSongs: (List<Song>) -> Unit = {},
    onOpenOnlineCollection: (com.aural.player.youtube.OnlineCollectionResult) -> Unit = {},
    onOpenMoodDetail: (
        detailKey: String, title: String,
        seeds: List<String>, coverUri: String?
    ) -> Unit = { _, _, _, _ -> },
    homeSeeds: List<String> = emptyList(),
    onOpenOnlineArtistName: (String) -> Unit = {},
    onPlayTrendSongs: (
        List<com.aural.player.shared.AnonymousStatsTrendSong>,
        Int
    ) -> Unit = { _, _ -> },
    onlineCoversById: Map<Long, String?> = emptyMap(),
    radioStations: List<com.aural.player.data.RadioStation> = emptyList(),
    radioSuggestions: List<com.aural.player.data.RadioStation> = emptyList(),
    onPlayRadioStation: (com.aural.player.data.RadioStation) -> Unit = {},
    onOpenRadioTab: () -> Unit = {},
    podcastContinueItem: com.aural.player.data.PodcastContinueItem? = null,
    podcastContinueDownloaded: Boolean = false,
    podcastNewEpisodeCount: Int = 0,
    onPlayPodcastContinue: () -> Unit = {},
    onOpenPodcastsTab: () -> Unit = {},
    isChristmas: Boolean = false,
    isCurrent: Boolean = true,
    viewModel: AuralViewModel? = null,
    onOpenRadioJam: () -> Unit = {},
    affiliateArtists: List<com.aural.player.data.AffiliateArtist> =
        emptyList(),
    followedArtists: Set<String> = emptySet(),
    followedArtistNames: Set<String> = emptySet(),
    artistLastSeen: Map<String, String> = emptyMap(),
    onOpenAffiliate: (com.aural.player.data.AffiliateArtist) -> Unit = {},
    similarArtists: List<com.aural.player.youtube.SimilarArtist> =
        emptyList(),
    similarArtistsLoading: Boolean = false,
    similarArtistsDiagnostic: String? = null,
    onOpenOnlineSongs: () -> Unit = {},
    onOpenOnlineArtists: () -> Unit = {},
    hasSimilarSeeds: Boolean = false,
    onLoadSimilarArtists: () -> Unit = {},
    onRetrySimilarArtists: () -> Unit = {}
) {
    val homeListState = rememberLazyListState()
    // Punto 14: el odómetro dispara apenas la tarjeta asoma por encima
    // del MiniPlayer (los 100dp de aire inferior), no cuando quepa
    // entera: antes la tarjeta se veía casi completa con el número en 0
    // quieto. El margen deja el número a la vista cuando empieza a contar.
    val density = LocalDensity.current
    val bottomClearancePx = with(density) { 100.dp.toPx() }.toInt()
    val peekMarginPx = with(density) { 48.dp.toPx() }.toInt()
    fun peeking(key: String): Boolean {
        val info = homeListState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == key }
        return item != null &&
            item.offset + item.size > info.viewportStartOffset &&
            item.offset + peekMarginPx <=
                info.viewportEndOffset - bottomClearancePx
    }
    val weekPeeking by remember { derivedStateOf { peeking("week_stats") } }
    val streakPeeking by remember { derivedStateOf { peeking("streak") } }
    var auriSeenFeatures by remember {
        mutableStateOf<Set<String>>(emptySet())
    }
    LaunchedEffect(viewModel) {
        viewModel?.seenFeatures?.collect {
            auriSeenFeatures = it
        }
    }
    // Carta de Auri Noel: entrada solo en Inicio en
    // temporada (debug siempre); al abrirla se marca vista
    // y deja de pedir atención, sin secuestrar la app.
    var showNoelLetter by remember { mutableStateOf(false) }
    val noelUserName by (viewModel?.userName
        ?: kotlinx.coroutines.flow.MutableStateFlow<String?>(null))
        .collectAsStateWithLifecycle()
    val noelBirthday by (viewModel?.birthday
        ?: kotlinx.coroutines.flow.MutableStateFlow<String?>(null))
        .collectAsStateWithLifecycle()
    if (showNoelLetter) {
        AuriNoelLetterDialog(
            userName = noelUserName,
            birthday = noelBirthday,
            onDismiss = { showNoelLetter = false }
        )
    }
    // El odómetro anima una sola vez por entrada a Inicio: al hacerse
    // visible la tarjeta queda "enganchado" y no se repite al salir y
    // volver en el scroll; solo se reinicia al salir de la pestaña.
    var streakOdometerLatched by remember { mutableStateOf(false) }
    var weekOdometerLatched by remember { mutableStateOf(false) }
    LaunchedEffect(isCurrent) {
        if (!isCurrent) {
            streakOdometerLatched = false
            weekOdometerLatched = false
        }
    }
    LaunchedEffect(streakPeeking) {
        if (streakPeeking) streakOdometerLatched = true
    }
    LaunchedEffect(weekPeeking) {
        if (weekPeeking) weekOdometerLatched = true
    }
    LazyColumn(
        state = homeListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        if (auriNoelLetterVisible()) {
            item(key = "auri_noel_letter") {
                AuriNoelLetterEntry(
                    alreadyOpened = auriNoelLetterKey() in auriSeenFeatures,
                    onOpen = {
                        viewModel?.markFeatureSeen(auriNoelLetterKey())
                        showNoelLetter = true
                    },
                    modifier = Modifier.padding(
                        start = 16.dp, top = 16.dp, bottom = 8.dp, end = 16.dp
                    )
                )
            }
        }
        if (topPlaylists.isNotEmpty()) {
            item(key = "para_ti") {
                Column(
                    Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp, end = 16.dp)
                ) {
                    MostPlayedSection(
                        topPlaylists = topPlaylists,
                        onOpenPlaylist = onOpenPlaylist,
                        onPlayPlaylist = onPlayPlaylist,
                        onSeeAll = onSeeAllPlaylists,
                        christmas = isChristmas
                    )
                }
            }
        }
        // «Tu mood» vive por su cuenta: no depende de que
        // haya playlists destacadas para aparecer, y sin
        // «Porque escuchas» ocupa la fila entera en vez de
        // dejar media fila muerta. Sigue sin cargar portada
        // ni canciones desde Inicio (ahorro intacto).
        item(key = "mood_row") {
            Column(
                Modifier.padding(
                    start = 16.dp,
                    top = if (topPlaylists.isEmpty()) 16.dp else 4.dp,
                    bottom = 8.dp,
                    end = 16.dp
                )
            ) {
                    val becauseArtist = if (
                        hasInternet && moodArtist != null
                    ) {
                        onlineSuggestions?.artists
                            ?.firstOrNull {
                                it.title.contains(
                                    moodArtist,
                                    ignoreCase = true
                                )
                            } ?: onlineSuggestions
                            ?.artists?.firstOrNull()
                    } else {
                        null
                    }
                    val becauseCover = becauseArtist
                        ?.thumbnailLargeUrl
                        ?: becauseArtist?.thumbnailUrl
                        ?: songs.firstOrNull { song ->
                            moodArtist != null &&
                                song.artist.contains(
                                    moodArtist,
                                    ignoreCase = true
                                )
                        }?.let { song ->
                            customCovers[song.id]
                                ?: song.albumArtLargeUri
                                ?: song.albumArtUri
                        }
                    Row(
                        horizontalArrangement =
                            Arrangement.spacedBy(12.dp)
                    ) {
                        MoodHomeCard(
                            mood = auralMood,
                            wide = !(hasInternet &&
                                moodArtist != null),
                            onClick = {
                                onOpenMoodDetail(
                                    "mood",
                                    "Tu mood · " +
                                        auralMood.label,
                                    homeSeeds,
                                    null
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (hasInternet &&
                            moodArtist != null
                        ) {
                            // Sin Play ni descripción:
                            // «Porque escuchas a» legible
                            // y el artista completo en
                            // 1 línea autoajustada.
                            HomeOnlineCard(
                                title = moodArtist,
                                subtitle = null,
                                eyebrow =
                                    "Porque escuchas a",
                                autoFitTitle = true,
                                showPlay = false,
                                coverUri = becauseCover,
                                onClick = {
                                    onOpenMoodDetail(
                                        "because",
                                        "Porque escuchas a " +
                                            moodArtist,
                                        listOf(moodArtist),
                                        becauseCover
                                    )
                                },
                                onPlay = {
                                    onOpenMoodDetail(
                                        "because",
                                        "Porque escuchas a " +
                                            moodArtist,
                                        listOf(moodArtist),
                                        becauseCover
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
            }
        }
        // Tarjeta Sesión DJ: va DEBAJO de "Para ti", como tarjeta hero.
        item(key = "dj") {
            DjSessionCard(
                isActive = isDjSessionActive,
                onStart = onDjSession,
                onStop = onStopDjSession,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 16.dp)
            )
        }
        // Artistas afiliados: justo después de la
        // Sesión DJ, arriba en el feed (pedido de
        // Dahel). Sin activos la sección no existe.
        if (affiliateArtists.isNotEmpty()) {
            item(key = "affiliates") {
                AffiliateArtistsSection(
                    artists = affiliateArtists,
                    followed = followedArtists,
                    lastSeen = artistLastSeen,
                    followedNames = followedArtistNames,
                    onOpenAffiliate = onOpenAffiliate,
                    modifier = Modifier.padding(
                        start = 16.dp, top = 8.dp,
                        bottom = 8.dp, end = 16.dp
                    )
                )
            }
        }
        // Descubrimiento: carrusel visible en Inicio,
        // justo debajo de los afiliados. Carga solo
        // metadatos/fotos de artistas también con ahorro
        // activo; las canciones de cada uno cargan al
        // tocar su tarjeta. El encabezado abre la lista
        // propia, pero nunca sustituye el carrusel.
        if (hasSimilarSeeds &&
            (similarArtists.isNotEmpty() ||
                similarArtistsLoading ||
                !similarArtistsDiagnostic.isNullOrBlank())
        ) {
            item(key = "similar_artists") {
                SimilarArtistsSection(
                    similar = similarArtists,
                    onOpenArtist = onOpenOnlineCollection,
                    loading = similarArtistsLoading,
                    diagnostic = similarArtistsDiagnostic,
                    onOpenDetail = onLoadSimilarArtists,
                    onRetry = onRetrySimilarArtists,
                    modifier = Modifier.padding(
                        start = 16.dp, top = 8.dp,
                        bottom = 8.dp, end = 16.dp
                    )
                )
            }
        }
        // Radio Aural en Inicio: CUBA e INTERNACIONAL con
        // su estado en vivo y entrada directa, la misma
        // tarjeta de la pestaña Emisoras.
        if (viewModel != null) {
            item(key = "aural_stations") {
                AuralStationsHeader(
                    viewModel = viewModel,
                    onOpenRadioJam = onOpenRadioJam,
                    active = isCurrent
                )
            }
        }
        // Emisoras para ti: mis emisoras + sugerencias. Sin
        // conexión no aparece (son streams en vivo).
        if (hasInternet) {
            val homeStations = (radioStations + radioSuggestions)
                .distinctBy { it.id }
                .take(12)
            if (homeStations.isNotEmpty()) {
                item(key = "radio_home") {
                    HomeRadioSection(
                        stations = homeStations,
                        onPlay = onPlayRadioStation,
                        onSeeAll = onOpenRadioTab,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
                        christmas = isChristmas
                    )
                }
            }
        }
        // Podcasts: «Sigue tu episodio» + badge de nuevos.
        // Sin conexión solo queda si el episodio está
        // descargado (suena local).
        if ((hasInternet || podcastContinueDownloaded) &&
            (podcastContinueItem != null || podcastNewEpisodeCount > 0)
        ) {
            item(key = "podcasts_home") {
                HomePodcastsSection(
                    continueItem = podcastContinueItem,
                    newEpisodeCount = if (hasInternet) podcastNewEpisodeCount else 0,
                    onPlayContinue = onPlayPodcastContinue,
                    onSeeAll = onOpenPodcastsTab,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 16.dp),
                    christmas = isChristmas
                )
            }
        }
        // La tarjeta que alojaba tus artistas favoritos
        // ahora enseña las tendencias de Aural deslizando
        // de lado (artistas y canciones). Sin datos de
        // tendencias se comporta como siempre, con tus
        // artistas favoritos y sin dejar hueco.
        val trends = trendsSummary
        if (trends != null) {
            item(key = "artists") {
                TrendsPagerSection(
                    summary = trends,
                    onOpenStatistics = onOpenTop10,
                    onOpenTrendArtist = { name ->
                        // Perfil en la app: local si el artista
                        // está en la biblioteca, online si no.
                        val local = songs.any {
                            it.artist.equals(name, ignoreCase = true) ||
                                it.artist.contains(
                                    name, ignoreCase = true
                                )
                        }
                        if (local) {
                            onOpenArtist(name)
                        } else {
                            onOpenOnlineArtistName(name)
                        }
                    },
                    onPlayTrendSong = { index ->
                        onPlayTrendSongs(trends.topSongs, index)
                    },
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 16.dp)
                )
            }
        } else if (topArtists.isNotEmpty()) {
            item(key = "artists") {
                FavoriteArtistsSection(
                    topArtists = topArtists,
                    onOpenArtist = onOpenArtist,
                    onOpenOnlineArtist = onOpenOnlineArtistName,
                    onlineCoversById = onlineCoversById,
                    songs = songs,
                    customCovers = customCovers,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 16.dp)
                )
            }
        }
        if (recentSongs.isNotEmpty()) {
            item(key = "recent") {
                RecentlyPlayedSection(
                    recentSongs = recentSongs,
                    customCovers = customCovers,
                    onPlayRecent = onPlayRecent,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp)
                )
            }
        }
        item(key = "streak") {
            StreakSection(
                streak = streak,
                visible = streakPeeking || streakOdometerLatched,
                seenFeatures = auriSeenFeatures,
                onMarkFeatureSeen = { key ->
                    viewModel?.markFeatureSeen(key)
                },
                onListenNow = onShuffleAll,
                modifier = Modifier.padding(
                    start = 16.dp, top = 8.dp, bottom = 8.dp, end = 16.dp
                )
            )
        }
        if (weekStats.totalSeconds > 0) {
            item(key = "week_stats") {
                WeekStatsSection(
                    weekStats = weekStats,
                    weekTopSong = weekTopSong,
                    customCovers = customCovers,
                    onPlayWeekTopSong = onPlayWeekTopSong,
                    odometerVisible = weekPeeking || weekOdometerLatched,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 16.dp)
                )
            }
        }
        item(key = "quick") {
            QuickActionsSection(
                onShuffleAll = onShuffleAll,
                onOpenFavorites = onOpenFavorites,
                onOpenTop10 = onOpenTop10,
                onOpenDownloads = onOpenDownloads,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 16.dp)
            )
        }
    }
}

/** "3 h 20 min" / "45 min" / "30 s" para el tiempo escuchado. */
private fun formatListenedTime(seconds: Long): String {
    val h = seconds / 3600
    val m = seconds % 3600 / 60
    return when {
        h > 0 && m > 0 -> "$h h $m min"
        h > 0 -> "$h h"
        m > 0 -> "$m min"
        else -> "$seconds s"
    }
}

@Composable
private fun FavoriteArtistsSection(
    topArtists: List<TopArtist>,
    onOpenArtist: (String) -> Unit,
    onOpenOnlineArtist: (String) -> Unit = {},
    onlineCoversById: Map<Long, String?> = emptyMap(),
    songs: List<Song>,
    customCovers: Map<Long, String>,
    modifier: Modifier = Modifier
) {
    // Portada de cada artista: la de su canción más escuchada (o la nota
    // musical solo si ese artista no tiene ninguna portada).
    val songsById = remember(songs) { songs.associateBy { it.id } }
    // Tarjeta definida: fondo propio + borde 1dp + radio 16dp.
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            "Tus artistas favoritos",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        topArtists.forEach { artist ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (artist.online) {
                            onOpenOnlineArtist(artist.name)
                        } else {
                            onOpenArtist(artist.name)
                        }
                    }
                    .padding(vertical = 10.dp)
            ) {
                val coverUri = artist.topSongId?.let { id ->
                    customCovers[id] ?: songsById[id]?.albumArtUri
                        ?: onlineCoversById[id]
                }
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    AuralIcon(
                        LucideIcons.Music,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    if (!coverUri.isNullOrBlank()) {
                        AsyncImage(
                            model = android.net.Uri.parse(coverUri),
                            contentDescription = "Portada",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        artist.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        "${artist.songCount} ${if (artist.songCount == 1) "canción" else "canciones"} · ${formatListenedTime(artist.seconds)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}


/**
 * Tendencias en la tarjeta del Inicio: deslizable de lado
 * entre artistas y canciones en tendencia (datos públicos
 * agregados, misma caché que Estadísticas). El atajo de
 * abajo lleva a Estadísticas, donde vive el bloque entero.
 */
@Composable
private fun TrendsPagerSection(
    summary: AnonymousStatsSummary,
    onOpenStatistics: () -> Unit,
    onOpenTrendArtist: (String) -> Unit = {},
    onPlayTrendSong: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pages = buildList {
        if (summary.topArtists.isNotEmpty()) add("Artistas")
        if (summary.topSongs.isNotEmpty()) add("Canciones")
    }
    if (pages.isEmpty()) {
        // Tendencias aún sin datos: Aurelio lo cuenta sin
        // culpa en vez de esconder el bloque en silencio.
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(16.dp)
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuriImage(
                pose = AuriPose.NIGHT,
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Tendencias en AuralPlayer",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Aún estamos calentando motores. " +
                        "Escucha algo y esto se llena solo 🌙",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val rows = maxOf(
        summary.topArtists.take(5).size,
        summary.topSongs.take(5).size
    ).coerceAtLeast(1)
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
    ) {
        Text(
            "Tendencias en AuralPlayer",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        // Null = menos de 5 activos (umbral): sin número.
        val active7d = summary.active7d
        if (active7d != null && active7d > 0) {
            Text(
                "Somos $active7d escuchando esta semana",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (active7d == null) {
            Text(
                "La comunidad está creciendo 🎧",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        // Pager horizontal dentro de la tarjeta: el gesto de
        // lado cambia de página y el vertical sigue siendo
        // el scroll del Inicio.
        // Alto desde la fuente real: con fuente grande la
        // fila crece y la quinta no desaparece por abajo.
        val trendsDensity = LocalDensity.current
        val trendRowH = with(trendsDensity) {
            44.sp.toDp()
        }.coerceAtLeast(56.dp)
        val trendHeadH = with(trendsDensity) { 20.sp.toDp() }
            .coerceAtLeast(24.dp)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(trendHeadH + trendRowH * rows)
        ) { page ->
            Column(Modifier.fillMaxWidth()) {
                Text(
                    if (pages[page] == "Artistas") {
                        "Artistas en tendencia"
                    } else {
                        "Canciones en tendencia"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (pages[page] == "Artistas") {
                    summary.topArtists.take(5)
                        .forEachIndexed { index, artist ->
                            TrendRow(
                                rank = index + 1,
                                title = artist.name,
                                subtitle = "Ver perfil",
                                votes = artist.votes,
                                onClick = {
                                    onOpenTrendArtist(artist.name)
                                }
                            )
                        }
                } else {
                    summary.topSongs.take(5)
                        .forEachIndexed { index, song ->
                            TrendRow(
                                rank = index + 1,
                                title = song.title,
                                subtitle = song.artist,
                                votes = song.votes,
                                onClick = { onPlayTrendSong(index) }
                            )
                        }
                }
            }
        }
        if (pages.size > 1) {
            Spacer(Modifier.height(10.dp))
            // Highlight que se desliza: sigue el dedo al
            // deslizar el pager y viaja a la tab pulsada,
            // posición y ancho juntos, etiquetas quietas.
            val trendsPositionState = remember(pagerState) {
                derivedStateOf {
                    pagerState.currentPage +
                        pagerState.currentPageOffsetFraction
                }
            }
            Box(
                Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AuralSlidingPills(
                    labels = pages,
                    positionState = trendsPositionState,
                    selectedIndex = pagerState.currentPage,
                    onSelect = { index ->
                        scope.launch {
                            pagerState.animateScrollToPage(index)
                        }
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                pages.indices.forEach { index ->
                    Box(
                        Modifier
                            .size(
                                if (pagerState.currentPage == index) {
                                    8.dp
                                } else {
                                    6.dp
                                }
                            )
                            .clip(CircleShape)
                            .background(
                                if (pagerState.currentPage == index) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme
                                        .outlineVariant
                                }
                            )
                    )
                    if (index < pages.lastIndex) {
                        Spacer(Modifier.width(6.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        TextButton(
            onClick = onOpenStatistics,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Ver Estadísticas")
        }
    }
}

@Composable
private fun TrendRow(
    rank: Int,
    title: String,
    subtitle: String,
    votes: Int,
    onClick: () -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp)
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    MaterialTheme.colorScheme.primary
                        .copy(alpha = 0.16f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$rank",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (votes > 0) {
            Text(
                if (votes == 1) "1 voto" else "$votes votos",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Globo de primera vez de Aural Party, hermano del de la
 * letra: color del tema aplicado con texto onPrimary
 * legible en claro y oscuro, flechita hacia el icono y
 * descarte al tocarlo.
 */
@Composable
private fun PartyHintBubble(onDismiss: () -> Unit) {
    val density = LocalDensity.current
    val provider = remember(density) {
        val marginPx = with(density) { 8.dp.roundToPx() }
        val overlapPx = with(density) { 4.dp.roundToPx() }
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                // Borde derecho cerca del icono, sin salirse
                // de la pantalla; la flechita de arriba queda
                // bajo el centro del botón.
                val maxX = (windowSize.width - marginPx -
                    popupContentSize.width).coerceAtLeast(marginPx)
                val x = (anchorBounds.right -
                    popupContentSize.width +
                    with(density) { 36.dp.roundToPx() })
                    .coerceIn(marginPx, maxX)
                val y = anchorBounds.bottom - overlapPx
                return IntOffset(x, y.coerceAtLeast(marginPx))
            }
        }
    }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val hintAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "partyHint"
    )
    Popup(
        popupPositionProvider = provider,
        properties = PopupProperties(focusable = false)
    ) {
        Column(
            Modifier
                .width(232.dp)
                .graphicsLayer { alpha = hintAlpha }
        ) {
            // Flechita hacia el icono: cuadrado girado metido
            // bajo la burbuja, mismo color del tema.
            Box(
                Modifier
                    .align(Alignment.End)
                    .padding(end = 29.dp)
                    .offset(y = 7.dp)
                    .size(14.dp)
                    .rotate(45f)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Box(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable { onDismiss() }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                AuriImage(
                    pose = AuriPose.DJ,
                    modifier = Modifier.size(52.dp),
                    float = false
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Nuevo: Aural Party",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Escucha en sala con tu gente, online " +
                            "o en la misma WiFi, todos " +
                            "sincronizados. Yo pongo la mesa 🎧",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun RecentlyPlayedSection(
    recentSongs: List<Song>,
    customCovers: Map<Long, String>,
    onPlayRecent: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            "Escuchadas recientemente",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 16.dp)
        ) {
            itemsIndexed(recentSongs, key = { _, song -> song.id }) { index, song ->
                // Sin clip en la columna: el recorte redondeado es solo de
                // la portada. (El clip en la columna recortaba también el
                // nombre del artista y la esquina de la portada.)
                Column(
                    Modifier
                        .width(112.dp)
                        .clickable { onPlayRecent(index) }
                ) {
                    // Portada de la canción (o nota musical solo si no hay).
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        contentAlignment = Alignment.Center
                    ) {
                        AuralIcon(
                            LucideIcons.Music,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(32.dp)
                        )
                        val cover = customCovers[song.id] ?: song.albumArtUri
                        if (!cover.isNullOrBlank()) {
                            AsyncImage(
                                model = android.net.Uri.parse(cover),
                                contentDescription = "Portada",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        song.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Número con efecto odómetro: sube rodando desde 0 hasta [value] cuando
 * [visible] es true, con una animación suave. Si no está visible, vuelve
 * a 0 para que la próxima vez se vea la animación entera.
 */
@Composable
private fun OdometerNumber(
    value: Int,
    visible: Boolean,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val animated by animateIntAsState(
        targetValue = if (visible) value else 0,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "odometer"
    )
    Text(
        text = animated.toString(),
        style = style,
        fontWeight = FontWeight.Bold,
        color = color
    )
}

/** Tarjeta de racha: llama viva, semana, meta y récord. */
@Composable
private fun StreakSection(
    streak: com.aural.player.AuralViewModel.StreakUiState,
    visible: Boolean,
    seenFeatures: Set<String>,
    onMarkFeatureSeen: (String) -> Unit,
    onListenNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val flameState = when {
        streak.current == 0 -> FlameState.EMBER
        streak.listenedToday -> FlameState.ALIVE
        else -> FlameState.AT_RISK
    }
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Al contar el día, la llama da un pequeño salto.
            val flameScale by animateFloatAsState(
                targetValue = if (streak.listenedToday) 1.08f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "streak_flame_pulse"
            )
            Box(
                Modifier
                    .size(56.dp)
                    .scale(flameScale)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                AnimatedFlame(
                    state = flameState,
                    animate = visible,
                    modifier = Modifier.size(42.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    OdometerNumber(
                        value = streak.current,
                        visible = visible,
                        style = MaterialTheme.typography.headlineMedium,
                        color = primary
                    )
                    Text(
                        " " + if (streak.current == 1) {
                            "día de racha"
                        } else {
                            "días de racha"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = when {
                        streak.current == 0 ->
                            "Escucha una canción y arranca tu racha"
                        streak.listenedToday -> "Hoy ya cuenta ✓"
                        else -> "Escucha hoy para mantenerla"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (streak.record > 0) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(primary.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        "Récord ${streak.record}",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        // Auri solo en los momentos de la racha: brasa,
        // hoy ya cuenta e hitos 7/30/100 una sola vez.
        // En riesgo no aparece: nada de culpa.
        val milestone = streak.current.takeIf {
            it in listOf(7, 30, 100)
        }
        var milestoneShown by remember(streak.current) {
            mutableStateOf(
                milestone != null &&
                    FeatureKeys.auriStreakMilestone(milestone) !in
                    seenFeatures
            )
        }
        LaunchedEffect(milestone, milestoneShown) {
            if (milestone != null && milestoneShown) {
                onMarkFeatureSeen(
                    FeatureKeys.auriStreakMilestone(milestone)
                )
            }
        }
        // Saludo de temporada (Navidad/Año Nuevo): una
        // sola vez por temporada en la racha, si no salió
        // ya en novedades. Fuera de fecha, nada.
        val seasonal = remember { auriSeasonalGreeting() }
        var seasonalShown by remember(seasonal?.key) {
            mutableStateOf(
                seasonal != null && seasonal.key !in seenFeatures
            )
        }
        LaunchedEffect(seasonal, seasonalShown) {
            if (seasonal != null && seasonalShown) {
                onMarkFeatureSeen(seasonal.key)
            }
        }
        val auriAccent: Pair<AuriPose, String>? = when {
            milestone != null && milestoneShown ->
                AuriPose.BALL to
                    "¡$milestone días! Esto ya es costumbre de la buena 🎉"
            seasonal != null && seasonalShown ->
                seasonal.pose to seasonal.text
            streak.current == 0 ->
                AuriPose.SAD_CALENDAR to
                    "Cuando quieras, arrancamos. Sin prisa 🌙"
            streak.listenedToday ->
                AuriPose.CELEBRATING to
                    "Hoy ya sonó. Auri aprueba 😎"
            else -> null
        }
        if (auriAccent != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AuriImage(
                    pose = auriAccent.first,
                    modifier = Modifier.size(72.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = auriAccent.second,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        // Últimos 7 días: marcado el día escuchado, hoy con anillo.
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val letters = remember { last7DayLetters() }
            streak.last7Days.forEachIndexed { index, heard ->
                val isToday = index == streak.last7Days.lastIndex
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(
                                if (heard) {
                                    primary
                                } else {
                                    MaterialTheme.colorScheme
                                        .surfaceVariant
                                }
                            )
                            .border(
                                width = if (isToday) 2.dp else 0.dp,
                                color = if (isToday) {
                                    primary
                                } else {
                                    androidx.compose.ui.graphics.Color
                                        .Transparent
                                },
                                shape = androidx.compose.foundation.shape
                                    .CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (heard) {
                            AuralIcon(
                                LucideIcons.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        letters.getOrElse(index) { "" },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) {
                            primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (isToday) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        // Barra hacia la próxima meta.
        val milestones = listOf(3, 7, 14, 30, 60, 100, 200, 365)
        val nextGoal = milestones.firstOrNull { it > streak.current }
            ?: (streak.current + 100)
        val progress = (streak.current.toFloat() / nextGoal)
            .coerceIn(0f, 1f)
        val animatedProgress by androidx.compose.animation.core
            .animateFloatAsState(
                targetValue = if (visible) progress else 0f,
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 900,
                    easing = androidx.compose.animation.core
                        .FastOutSlowInEasing
                ),
                label = "streak_goal"
            )
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(primary)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Te faltan ${nextGoal - streak.current} para $nextGoal días",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!streak.listenedToday) {
            Spacer(Modifier.height(12.dp))
            androidx.compose.material3.Button(
                onClick = onListenNow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Escuchar ahora")
            }
        }
    }
}

private fun last7DayLetters(): List<String> {
    val cal = java.util.Calendar.getInstance()
    cal.add(java.util.Calendar.DAY_OF_YEAR, -6)
    return (0 until 7).map {
        val letter = when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
            java.util.Calendar.MONDAY -> "L"
            java.util.Calendar.TUESDAY -> "M"
            java.util.Calendar.WEDNESDAY -> "X"
            java.util.Calendar.THURSDAY -> "J"
            java.util.Calendar.FRIDAY -> "V"
            java.util.Calendar.SATURDAY -> "S"
            else -> "D"
        }
        cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
        letter
    }
}

private enum class FlameState { ALIVE, AT_RISK, EMBER }

/**
 * Llama dibujada con curvas en Canvas: tres capas que se
 * mueven con ondas distintas y chispas que suben. Sin
 * imágenes ni librerías; solo anima con la tarjeta visible.
 */
@Composable
private fun AnimatedFlame(
    state: FlameState,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = androidx.compose.animation.core
        .rememberInfiniteTransition(label = "flame")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core
            .infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(
                    durationMillis = 1800,
                    easing = androidx.compose.animation.core
                        .LinearEasing
                ),
                repeatMode = androidx.compose.animation.core
                    .RepeatMode.Restart
            ),
        label = "flame_phase"
    )
    val t = if (animate) phase else 0.25f
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val bottom = h * 0.96f
        val twoPi = (2.0 * Math.PI).toFloat()
        val intensity = when (state) {
            FlameState.ALIVE -> 1f
            FlameState.AT_RISK -> 0.75f
            FlameState.EMBER -> 0.5f
        }
        // Brillo detrás de la llama.
        drawCircle(
            brush = androidx.compose.ui.graphics.Brush
                .radialGradient(
                    colors = listOf(
                        androidx.compose.ui.graphics.Color(0xFFFF8A00)
                            .copy(alpha = 0.35f * intensity),
                        androidx.compose.ui.graphics.Color.Transparent
                    ),
                    center = androidx.compose.ui.geometry.Offset(
                        cx, h * 0.62f
                    ),
                    radius = w * 0.62f
                ),
            radius = w * 0.62f,
            center = androidx.compose.ui.geometry.Offset(cx, h * 0.62f)
        )
        val swayOuter = kotlin.math.sin(t * twoPi) * w * 0.07f
        val swayMid = kotlin.math.sin(t * twoPi * 1.7f + 1.3f) *
            w * 0.05f
        val swayCore = kotlin.math.sin(t * twoPi * 2.3f + 2.6f) *
            w * 0.03f
        val lift = kotlin.math.sin(t * twoPi * 2f) * h * 0.03f
        // Siluetas con lengüetas laterales (espacio 100x120), deformadas
        // por el balanceo: la base queda fija y la punta se mueve.
        val sx = w / 100f
        val sy = h / 120f
        fun silhouette(layer: Int, sway: Float): androidx.compose.ui.graphics.Path {
            fun px(x: Float, y: Float): Float =
                cx + (x - 50f) * sx + sway * ((116f - y) / 116f)
            fun py(y: Float): Float =
                bottom - (116f - y) * sy * intensity -
                    lift * ((116f - y) / 116f)
            return androidx.compose.ui.graphics.Path().apply {
                when (layer) {
                    0 -> {
                        moveTo(px(50f, 116f), py(116f))
                        cubicTo(px(20f, 116f), py(116f), px(5f, 94f), py(94f), px(9f, 72f), py(72f))
                        cubicTo(px(11f, 61f), py(61f), px(16f, 55f), py(55f), px(17f, 67f), py(67f))
                        cubicTo(px(18f, 78f), py(78f), px(25f, 79f), py(79f), px(28f, 67f), py(67f))
                        cubicTo(px(30f, 45f), py(45f), px(51f, 37f), py(37f), px(45f, 4f), py(4f))
                        cubicTo(px(67f, 24f), py(24f), px(80f, 39f), py(39f), px(73f, 65f), py(65f))
                        cubicTo(px(70f, 81f), py(81f), px(77f, 87f), py(87f), px(82f, 74f), py(74f))
                        cubicTo(px(88f, 57f), py(57f), px(90f, 65f), py(65f), px(91f, 77f), py(77f))
                        cubicTo(px(96f, 101f), py(101f), px(76f, 116f), py(116f), px(50f, 116f), py(116f))
                    }
                    1 -> {
                        moveTo(px(50f, 110f), py(110f))
                        cubicTo(px(27f, 110f), py(110f), px(14f, 94f), py(94f), px(15f, 78f), py(78f))
                        cubicTo(px(25f, 94f), py(94f), px(39f, 89f), py(89f), px(41f, 70f), py(70f))
                        cubicTo(px(42f, 54f), py(54f), px(61f, 45f), py(45f), px(56f, 27f), py(27f))
                        cubicTo(px(77f, 51f), py(51f), px(69f, 72f), py(72f), px(73f, 91f), py(91f))
                        cubicTo(px(77f, 100f), py(100f), px(88f, 92f), py(92f), px(87f, 83f), py(83f))
                        cubicTo(px(91f, 103f), py(103f), px(72f, 110f), py(110f), px(50f, 110f), py(110f))
                    }
                    else -> {
                        moveTo(px(50f, 109f), py(109f))
                        cubicTo(px(33f, 109f), py(109f), px(25f, 96f), py(96f), px(30f, 82f), py(82f))
                        cubicTo(px(32f, 72f), py(72f), px(42f, 65f), py(65f), px(45f, 51f), py(51f))
                        cubicTo(px(57f, 62f), py(62f), px(60f, 73f), py(73f), px(56f, 87f), py(87f))
                        cubicTo(px(55f, 98f), py(98f), px(65f, 99f), py(99f), px(69f, 91f), py(91f))
                        cubicTo(px(69f, 103f), py(103f), px(59f, 109f), py(109f), px(50f, 109f), py(109f))
                    }
                }
                close()
            }
        }
        val outerColor = when (state) {
            FlameState.EMBER ->
                androidx.compose.ui.graphics.Color(0xFF8D6E63)
            else -> androidx.compose.ui.graphics.Color(0xFFFF6D00)
        }
        val midColor = when (state) {
            FlameState.EMBER ->
                androidx.compose.ui.graphics.Color(0xFFA1887F)
            else -> androidx.compose.ui.graphics.Color(0xFFFFB300)
        }
        val coreColor = when (state) {
            FlameState.EMBER ->
                androidx.compose.ui.graphics.Color(0xFFBCAAA4)
            else -> androidx.compose.ui.graphics.Color(0xFFFFECB3)
        }
        drawPath(
            silhouette(0, swayOuter),
            brush = androidx.compose.ui.graphics.Brush
                .verticalGradient(
                    colors = listOf(
                        outerColor.copy(alpha = 0.95f),
                        outerColor.copy(alpha = 0.75f)
                    )
                )
        )
        drawPath(
            silhouette(1, swayMid),
            color = midColor.copy(alpha = 0.95f)
        )
        drawPath(
            silhouette(2, swayCore),
            color = coreColor
        )
        // Chispas que suben y se apagan.
        if (state == FlameState.ALIVE) {
            for (i in 0 until 5) {
                val p = (t + i * 0.21f) % 1f
                val ex = cx + kotlin.math.sin(i * 2.3f) * w * 0.22f +
                    kotlin.math.sin(p * 6f + i) * w * 0.03f
                val ey = bottom - p * h * 0.92f
                drawCircle(
                    color = androidx.compose.ui.graphics.Color(0xFFFFB300)
                        .copy(alpha = (1f - p) * 0.85f),
                    radius = (2.6f - p * 1.4f).coerceAtLeast(0.8f),
                    center = androidx.compose.ui.geometry.Offset(ex, ey)
                )
            }
        }
    }
}

@Composable
private fun WeekStatsSection(
    weekStats: WeekStats,
    weekTopSong: Song?,
    customCovers: Map<Long, String>,
    onPlayWeekTopSong: () -> Unit,
    odometerVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    // Tarjeta definida: fondo propio + borde 1dp + radio 16dp.
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            "Tu semana en Aural",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(12.dp))
        // Tiempo escuchado, con odómetro (horas y minutos suben por separado).
        val hours = (weekStats.totalSeconds / 3600).toInt()
        val minutes = ((weekStats.totalSeconds % 3600) / 60).toInt()
        Row(verticalAlignment = Alignment.Bottom) {
            OdometerNumber(
                value = hours,
                visible = odometerVisible,
                style = MaterialTheme.typography.headlineMedium,
                color = primary
            )
            Text(
                " h ",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            OdometerNumber(
                value = minutes,
                visible = odometerVisible,
                style = MaterialTheme.typography.headlineMedium,
                color = primary
            )
            Text(
                " min",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OdometerNumber(
                value = weekStats.distinctSongs,
                visible = odometerVisible,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                " ${if (weekStats.distinctSongs == 1) "canción distinta" else "canciones distintas"} esta semana",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val top = weekStats.topSongs.firstOrNull()
        if (top != null && weekTopSong != null) {
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPlayWeekTopSong() }
                    .padding(vertical = 4.dp)
            ) {
                // Portada de la más escuchada (o nota si no hay).
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    AuralIcon(
                        LucideIcons.Music,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                    val cover = customCovers[weekTopSong.id] ?: weekTopSong.albumArtUri
                    if (!cover.isNullOrBlank()) {
                        AsyncImage(
                            model = android.net.Uri.parse(cover),
                            contentDescription = "Portada",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "La más escuchada",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary
                    )
                    Text(
                        top.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        top.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionsSection(
    onShuffleAll: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenTop10: () -> Unit,
    onOpenDownloads: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuickActionButton(
            label = "Aleatorio",
            onClick = onShuffleAll,
            modifier = Modifier.weight(1f)
        ) {
            AuralIcon(
                LucideIcons.Shuffle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        QuickActionButton(
            label = "Favoritas",
            onClick = onOpenFavorites,
            modifier = Modifier.weight(1f)
        ) {
            AuralIcon(
                LucideIcons.HeartFilled,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        QuickActionButton(
            label = "Estadísticas",
            onClick = onOpenTop10,
            modifier = Modifier.weight(1f)
        ) {
            AuralIcon(
                LucideIcons.ChartColumn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        QuickActionButton(
            label = "Descargas",
            onClick = onOpenDownloads,
            modifier = Modifier.weight(1f)
        ) {
            AuralIcon(
                LucideIcons.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 14.dp)
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) { icon() }
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Saludo según la hora del día, estilo cálido. Con nombre guardado,
 * saludo personalizado con el primer nombre (o "Purry" en el caso especial).
 */
private fun greetingForHour(userName: String?, birthday: String?): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val base = when (hour) {
        in 5..11 -> "Buenos días"
        in 12..17 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    val display = greetingDisplayName(userName, birthday)
    return if (display == null) base
    else "$base, $display. ¿Qué quieres escuchar hoy?"
}

/**
 * Botón de la barra de acciones de selección múltiple:
 * icono grande + etiqueta, pensado para la zona del pulgar.
 */
@Composable
private fun SelectionActionButton(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .alpha(if (enabled) 1f else 0.4f)
    ) {
        AuralIcon(
            icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Pantalla de permiso de audio: explica por qué hace falta y da el
 * camino para concederlo — el diálogo del sistema, o los Ajustes si el
 * usuario marcó "no volver a preguntar" (ahí el diálogo ya no sale).
 * Al volver de Ajustes con el permiso concedido, MainActivity.onResume
 * escanea la biblioteca sola.
 */
@Composable
private fun PermissionRequiredState(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuralIcon(
                imageVector = LucideIcons.Music,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Permiso necesario",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "AuralPlayer necesita acceso a tus archivos de audio para mostrar tus canciones. Sin ese permiso la biblioteca queda vacía.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = if (permanentlyDenied) onOpenSettings else onRequestPermission,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (permanentlyDenied) "Abrir Ajustes" else "Dar permiso")
            }
            if (permanentlyDenied) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                        "En Ajustes toca Permisos → Música y audio → Permitir, y vuelve a la app."
                    else
                        "En Ajustes toca Permisos → Archivos → Permitir, y vuelve a la app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}


/**
 * Estaciones de Radio Aural (CUBA e INTERNACIONAL): arriba
 * al entrar en Emisoras e Inicio, dentro de la lista para
 * moverse con el scroll. Tarjeta grande por estación con
 * portada de lo que suena, oyentes en vivo y modo auto/DJ.
 * Debajo sigue Radio Browser tal cual.
 */
@Composable
private fun AuralStationsHeader(
    viewModel: AuralViewModel,
    onOpenRadioJam: () -> Unit,
    active: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    val jamState by viewModel.radioJam.state.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val configured = com.aural.player.shared.radioJamConfigured()
    // Refresco periódico mientras la pestaña está visible:
    // oyentes y lo que suena no quedan viejos en la tarjeta.
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        // Toque anti-sueño a Render en segundo plano: el puente
        // despierta mientras se miran las tarjetas, sin bloquear
        // la UI ni enseñar error si falla (bloque A4).
        viewModel.radioJam.wakeWebBridge()
        while (true) {
            viewModel.radioJam.refreshStations()
            delay(20_000L)
        }
    }
    Column(
        Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Radio Aural",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Siempre abiertas",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        listOf("CUBA", "INTERNACIONAL").forEachIndexed { index, code ->
            if (index > 0) Spacer(Modifier.height(10.dp))
            val station = jamState.stations
                .firstOrNull { it.code.equals(code, ignoreCase = true) }
            val inThisStation =
                jamState.room?.code.equals(code, ignoreCase = true)
            Row(
                // Molde de tarjeta de la app: radio 16,
                // surfaceContainerLow, borde outlineVariant.
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surfaceContainerLow)
                    .border(
                        width = 1.dp,
                        color = scheme.outlineVariant,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        if (configured && !inThisStation) {
                            viewModel.radioJam.joinRoom(
                                code, userName ?: ""
                            )
                        }
                        onOpenRadioJam()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(
                    uri = station?.nowPlayingCoverUrl,
                    size = 56.dp,
                    cornerRadius = 14.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = code,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = when {
                            !configured ->
                                "Servidor no configurado todavía"
                            station == null && jamState.loadingStations ->
                                "Cargando la estación…"
                            station == null &&
                                jamState.stationsError != null ->
                                "Sin conexión con la radio ahora"
                            station == null ->
                                "Toca para escuchar en directo"
                            else ->
                                if (station.stationMode == "admin") {
                                    "DJ en vivo · " +
                                        "${station.listeners} oyendo"
                                } else {
                                    "Piloto automático · " +
                                        "${station.listeners} oyendo"
                                }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    val nowTitle = station?.nowPlayingTitle
                        ?.takeIf { it.isNotBlank() }
                    if (nowTitle != null) {
                        val nowArtist = station?.nowPlayingArtist
                            ?.takeIf { it.isNotBlank() }
                        Text(
                            text = if (nowArtist != null) {
                                "♪ $nowTitle — $nowArtist"
                            } else {
                                "♪ $nowTitle"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (station != null) {
                        Text(
                            text = "Estación abierta",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // «EN VIVO» solo con directo real: el
                    // servidor confirmó la estación y sin
                    // error vigente. Cargando, sin conexión
                    // o sin configurar no se promete nada.
                    if (station != null &&
                        jamState.stationsError == null
                    ) {
                        Box(
                            Modifier.clip(RoundedCornerShape(999.dp))
                                .background(scheme.primary)
                                .padding(
                                    horizontal = 8.dp, vertical = 3.dp
                                )
                        ) {
                            Text(
                                text = "EN VIVO",
                                style = MaterialTheme.typography
                                    .labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimary,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(999.dp))
                            .background(scheme.primary)
                            .padding(
                                horizontal = 16.dp,
                                vertical = 10.dp
                            )
                    ) {
                        Text(
                            text = if (inThisStation) {
                                "Sonando"
                            } else {
                                "Entrar"
                            },
                            style = MaterialTheme.typography
                                .labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
