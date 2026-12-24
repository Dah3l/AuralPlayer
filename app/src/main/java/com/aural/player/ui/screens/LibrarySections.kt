// Secciones de la biblioteca separadas de LibraryScreen (mismo paquete).
package com.aural.player.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import com.aural.player.shared.AuralLoadingIndicator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.AuralViewModel
import com.aural.player.ui.components.AuralFixedSheet
import com.aural.player.ui.components.AuralMenuDivider
import com.aural.player.ui.components.LiquidHeart
import com.aural.player.ui.components.cascadeIn
import com.aural.player.data.Playlist
import com.aural.player.data.PodcastContinueItem
import com.aural.player.data.PodcastDownload
import com.aural.player.data.PodcastEpisode
import com.aural.player.data.PodcastProgress
import com.aural.player.data.PodcastShow
import com.aural.player.data.RadioStation
import com.aural.player.data.AuralMoodOption
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.aural.player.data.Song
import com.aural.player.data.TopArtist
import com.aural.player.data.WeekStats
import com.aural.player.data.birthdayDisplayName
import com.aural.player.data.greetingDisplayName
import com.aural.player.data.isBirthdayToday
import com.aural.player.data.todayDateKey
import com.aural.player.ui.components.BirthdayModal
import com.aural.player.ui.components.CoverArt
import com.aural.player.ui.components.AuralSlidingPills
import androidx.compose.foundation.horizontalScroll
import com.aural.player.ui.components.AuriImage
import com.aural.player.ui.components.AuriPose
import com.aural.player.ui.components.AuriEmptyContent
import com.aural.player.ui.components.EmptyState
import com.aural.player.ui.components.FeatureDot
import com.aural.player.ui.components.FeatureKeys
import com.aural.player.ui.components.HalloweenHomeAmbient
import com.aural.player.ui.components.ChristmasGarland
import com.aural.player.ui.components.ChristmasHomeAmbient
import com.aural.player.ui.components.MediaGridCard
import com.aural.player.ui.components.MoodArtwork
import com.aural.player.ui.components.NewsModal
import com.aural.player.ui.components.ProfileFormDialog
import com.aural.player.ui.theme.HalloweenFontFamily
import com.aural.player.ui.components.SongRow
import com.aural.player.ui.components.formatDuration
import com.aural.player.ui.theme.AppTheme
import com.aural.player.ui.components.AlphabetFastScroller
import com.aural.player.ui.components.animatedAlphabetEndInset
import com.aural.player.ui.components.rememberAlphabetBarState
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.width
import com.aural.player.youtube.YouTubeManager
import androidx.compose.material3.AlertDialog
import com.aural.player.data.tabLabel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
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
import coil.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.graphics.vector.ImageVector
import com.aural.player.shared.AuralIcons
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.material3.LinearProgressIndicator
import com.aural.player.shared.LucideIcons
import com.aural.player.shared.AuralIcon


// --------------------------- Búsqueda por pills (1.3.0) ---------------------------

/**
 * Selector de fuente de la búsqueda: Locales (por defecto) u Online.
 * Las pills superiores mandan el tipo (Canciones/Artistas/Álbumes/
 * Playlists); este selector solo decide de dónde salen los resultados.
 */
@Composable
internal fun SearchSourceSelector(
    online: Boolean,
    onChange: (Boolean) -> Unit
) {
    // Highlight que se desliza entre Locales y Online,
    // etiquetas quietas; mismo aspecto suave de siempre.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp)
    ) {
        AuralSlidingPills(
            labels = listOf("Locales", "Online"),
            selectedIndex = if (online) 1 else 0,
            onSelect = { onChange(it == 1) },
            equalWeight = true,
            spacing = 4.dp,
            trackColor = Color.Transparent,
            highlightColor = MaterialTheme.colorScheme.primary
                .copy(alpha = 0.16f),
            selectedContentColor =
                MaterialTheme.colorScheme.primary,
            horizontalPadding = 16.dp,
            verticalPadding = 6.dp,
            textStyle = MaterialTheme.typography.titleSmall,
            boldSelectedOnly = true
        )
    }
}

internal const val ONLINE_EMPTY_TEXT =
    "Sin resultados. En algunas regiones YouTube limita el catálogo; sin VPN los resultados pueden no ser óptimos."

/**
 * Estado vacío online con Auri protagonista y tamaño
 * adaptativo: pose propia por estado (sin conexión /
 * sin resultados), completo sin scroll aunque la
 * pestaña tenga header fijo o la fuente sea grande.
 * El globo terráqueo viejo ya no existe en ninguna
 * pestaña.
 */
@Composable
internal fun OnlineEmptyState(
    title: String = "Sin resultados",
    note: String = "En algunas regiones el catálogo se limita; con VPN suele salir más.",
    auriPose: AuriPose = AuriPose.NO_RESULTS,
    onRetry: (() -> Unit)? = null
) {
    AuriEmptyContent(
        pose = auriPose,
        title = title,
        bubble = note,
        modifier = Modifier.fillMaxSize(),
        button = onRetry?.let { retry ->
            {
                Button(
                    onClick = retry,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        "Reintentar",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    )
}

/**
 * Vacío por error de carga (no «sin resultados»): lo dice
 * claro y ofrece reintentar la misma búsqueda, sin gastar
 * datos hasta que el usuario lo toca.
 */
@Composable
internal fun OnlineErrorState(onRetry: () -> Unit) {
    OnlineEmptyState(
        title = "No se pudo cargar",
        note = "Algo falló al buscar en línea. Tu música " +
            "guardada sigue sonando 🎧",
        auriPose = AuriPose.OFFLINE,
        onRetry = onRetry
    )
}

/**
 * Aviso único de la primera búsqueda online: el streaming de
 * YouTube puede variar por región y con VPN los resultados y
 * la reproducción suelen ser mejores. Se descarta con
 * «Entendido» y no vuelve (persistente en SettingsStore).
 */
@Composable
internal fun OnlineVpnNoticeBanner(viewModel: AuralViewModel) {
    val seen by viewModel.onlineVpnNoticeSeen.collectAsStateWithLifecycle()
    if (seen) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "El streaming de YouTube puede variar por región; con VPN los resultados y la reproducción suelen ser mejores.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = { viewModel.dismissOnlineVpnNotice() }) {
            Text("Entendido")
        }
    }
}

/**
 * Aviso de error online sobre la pestaña activa. Sin
 * conexión ya no lleva cartel arriba: Auri con su globo
 * en el vacío lo comunica y el texto sobraba.
 */
@Composable
internal fun OnlineSearchNotice(
    hasInternet: Boolean,
    onlineError: String?,
    onRetry: (() -> Unit)? = null
) {
    if (hasInternet && onlineError != null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "No se pudieron cargar resultados en línea",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                TextButton(onClick = onRetry) {
                    Text("Reintentar")
                }
            }
        }
    }
}

/**
 * Esqueletos de carga a pantalla completa con shimmer: la
 * lista llena el área de resultados con la misma fila de las
 * canciones y la rejilla hace lo propio para Álbumes y
 * Artistas. Mientras se ve esto, nunca se muestra el vacío.
 */
@Composable
internal fun OnlineSkeletonList() {
    val brush = shimmerBrush()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        items(14) { SearchSkeletonRow(brush) }
    }
}

@Composable
internal fun OnlineSkeletonGrid(minSize: androidx.compose.ui.unit.Dp) {
    val brush = shimmerBrush()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minSize),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 36.dp, top = 10.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(12) { SearchSkeletonCard(brush) }
    }
}

/** Gradiente que se desplaza en bucle sobre los esqueletos. */
@Composable
internal fun shimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "skeletonShimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "skeletonShimmerProgress"
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    val x = progress * 900f
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(x - 450f, 0f),
        end = Offset(x, 0f)
    )
}

/** Estado de las sugerencias Online sin texto. */
internal data class OnlineSuggestionsUiState(
    val suggestions: com.aural.player.youtube.OnlineSearchResults?,
    val loading: Boolean,
    val songsUi: List<Song>
)

/**
 * Sugerencias Online desde la escucha del usuario. Vive en
 * LibrarySections para que LibraryScreen siga cabiendo en
 * la subida por conector. La carga siempre termina: con
 * semillas vivas, techo de tiempo y salida del esqueleto
 * también si el efecto se cancela.
 */
@Composable
internal fun rememberOnlineSuggestions(
    viewModel: AuralViewModel,
    youTubeManager: YouTubeManager?,
    searchOnline: Boolean,
    query: String,
    tabKey: String?,
    seeds: List<String>
): OnlineSuggestionsUiState {
    // El estado vive en el ViewModel: sobrevive a cambiar de
    // pestaña, de subpestaña y a entrar/salir de detalles.
    // Aquí solo se dispara la carga una vez por sesión (y
    // solo se refresca si cambian las semillas de escucha).
    val suggestions by viewModel.musicSuggestions
        .collectAsStateWithLifecycle()
    val loading by viewModel.musicSuggestionsLoading
        .collectAsStateWithLifecycle()
    val songsUi by viewModel.musicSuggestionsSongsUi
        .collectAsStateWithLifecycle()
    // Semillas únicas con Inicio (seguido principal,
    // frecuente, reciente/relleno): entrar a Online en
    // blanco no cancela ni reconstruye lo de Inicio.
    // Cada pestaña pide solo su sección default visible.
    LaunchedEffect(searchOnline, query, tabKey, seeds) {
        if (!searchOnline || query.isNotBlank()) {
            return@LaunchedEffect
        }
        val section = when (tabKey) {
            "songs" -> com.aural.player.youtube
                .OnlineSearchSection.SONGS
            "albums" -> com.aural.player.youtube
                .OnlineSearchSection.ALBUMS
            "playlists" -> com.aural.player.youtube
                .OnlineSearchSection.PLAYLISTS
            "artists" -> com.aural.player.youtube
                .OnlineSearchSection.ARTISTS
            else -> return@LaunchedEffect
        }
        if (!viewModel.hasInternet()) return@LaunchedEffect
        viewModel.loadMusicSuggestions(
            youTubeManager, seeds,
            section = section,
            visible = true
        )
    }
    return OnlineSuggestionsUiState(suggestions, loading, songsUi)
}

/** Datos de una playlist para la sección "Para ti". */
internal data class TopPlaylist(
    val id: String,
    val name: String,
    val coverUri: String?,
    val songCount: Int
)

/** Sección "Para ti": las 2 playlists que más suenan, con "Ver todas" y título + ▶ dentro de la portada. */
@Composable
internal fun MostPlayedSection(
    topPlaylists: List<TopPlaylist>,
    onOpenPlaylist: (String) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
    christmas: Boolean = false
) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Para ti",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onSeeAll,
                colors = if (christmas) {
                    ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.tertiary
                    )
                } else {
                    ButtonDefaults.textButtonColors()
                }
            ) { Text("Ver todas") }
        }
        if (christmas) {
            ChristmasGarland(
                Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            )
        } else {
            Spacer(Modifier.height(8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            topPlaylists.forEach { tp ->
                // Tarjeta definida: fondo propio + borde 1dp + radio 16dp,
                // título y ▶ dentro de la portada (como la referencia)
                Box(
                    Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .shadow(4.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable { onOpenPlaylist(tp.id) },
                    contentAlignment = Alignment.Center
                ) {
                    // Nota musical si no hay imagen
                    AuralAuralIcon(
                        imageVector = LucideIcons.Music,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(40.dp)
                    )
                    if (!tp.coverUri.isNullOrBlank()) {
                        AsyncImage(
                            model = android.net.Uri.parse(tp.coverUri),
                            contentDescription = "Portada",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    // Degradado oscuro abajo para que el título blanco se lea siempre
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0f to Color.Transparent,
                                        0.55f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = 0.8f)
                                    )
                                )
                            )
                    )
                    // Título + ▶ dentro de la portada, abajo
                    Row(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = tp.name,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tp.songCount} ${if (tp.songCount == 1) "canción" else "canciones"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        // Separación para que el texto no se pegue al botón
                        Spacer(Modifier.width(8.dp))
                        if (tp.songCount > 0) {
                            IconButton(
                                onClick = { onPlayPlaylist(tp.id) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        MaterialTheme.colorScheme.primary,
                                        CircleShape
                                    )
                            ) {
                                AuralAuralIcon(
                                    AuralIcons.Play,
                                    "Reproducir",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                    // Borde 1dp por encima de la portada: la tarjeta no se
                    // confunde con el fondo ni cuando la foto la llena entera
                    // (un borde en la cadena de modifiers quedaría tapado
                    // por la imagen, que se dibuja encima).
                    Box(
                        Modifier
                            .fillMaxSize()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                    )
                }
            }
        }
    }
}


/** «Sigue tu episodio» del Inicio: el episodio empezado
 *  más reciente, desde la caché de «Sigue escuchando» o
 *  desde el registro de progreso. */
internal fun homeContinueItemOf(
    podcastProgress: Map<String, PodcastProgress>,
    cached: List<PodcastContinueItem>?
): PodcastContinueItem? =
    cached?.firstOrNull()
        ?: podcastProgress.values
            .filter {
                !it.listened && it.positionMs > 0L &&
                    it.audioUrl.isNotBlank() && it.episodeTitle.isNotBlank()
            }
            .maxByOrNull { it.updatedAtMs }
            ?.let { saved ->
                PodcastContinueItem(
                    show = PodcastShow(
                        id = saved.feedUrl,
                        title = saved.showTitle.ifBlank { "Podcast" },
                        feedUrl = saved.feedUrl,
                        imageUrl = saved.showImageUrl,
                        author = saved.showAuthor
                    ),
                    episode = PodcastEpisode(
                        guid = saved.guid,
                        title = saved.episodeTitle,
                        publishedMs = saved.publishedMs,
                        durationMs = saved.durationMs,
                        audioUrl = saved.audioUrl,
                        imageUrl = saved.episodeImageUrl,
                        audioBytes = saved.audioBytes,
                        audioMimeType = saved.audioMimeType
                    ),
                    progress = saved
                )
            }

/**
 * Tarjeta hero de la Sesión DJ: degradado del color del tema, pill
 * superior, título grande y botón pastilla. Cuando la sesión está
 * activa lo muestra y ofrece detenerla; el botón principal siempre
 * arranca una lista NUEVA (cada toque = lista distinta).
 */
@Composable
internal fun DjSessionCard(
    isActive: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        primary.copy(alpha = 0.32f),
                        MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
            )
            .border(1.dp, primary.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        // Decoración: círculo de color arriba a la derecha, como el mesh.
        Box(
            Modifier
                .size(140.dp)
                .align(Alignment.TopEnd)
                .offset(x = 48.dp, y = (-48).dp)
                .background(primary.copy(alpha = 0.18f), CircleShape)
        )
        Column {
            // Pill superior.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(primary.copy(alpha = 0.16f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                AuralAuralIcon(
                    LucideIcons.ListMusic,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "SESIÓN INFINITA",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = primary
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Sesión DJ",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Que la música no pare",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isActive) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(primary, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Sesión activa",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            // Solo el botón arranca o para: la tarjeta ya no es un botón
            // entero. Inactiva: "Nueva sesión". Activa: SOLO "Detener",
            // que para la música por completo (Stop).
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(primary)
                    .clickable { if (isActive) onStop() else onStart() }
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                if (isActive) {
                    // Cuadrito de stop dibujado (sin depender de un icono).
                    Box(
                        Modifier
                            .size(12.dp)
                            .background(onPrimary, RoundedCornerShape(2.dp))
                    )
                } else {
                    AuralAuralIcon(
                        AuralIcons.Play,
                        contentDescription = null,
                        tint = onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isActive) "Detener" else "Nueva sesión",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = onPrimary
                )
            }
        }
    }
}

/** Nombre en máximo 1 línea, nunca partido: si no cabe,
 *  el tamaño baja paso a paso hasta el umbral legible de
 *  14 sp; si aún no cabe, elipsis. Tarjetas Tu mood y
 *  Porque escuchas de Inicio. */
@Composable
private fun AutoFitOneLineText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    var fontSize by remember(text) {
        mutableStateOf(style.fontSize)
    }
    Text(
        text = text,
        fontWeight = FontWeight.Bold,
        style = style.copy(fontSize = fontSize),
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
        onTextLayout = { result ->
            if (result.hasVisualOverflow &&
                fontSize > 14.sp
            ) {
                fontSize = (fontSize.value - 1f)
                    .coerceAtLeast(14f).sp
            }
        }
    )
}

/** Tarjeta online del Inicio («Para ti» expandido): mismo
 *  lenguaje de tarjeta definida del Inicio (fondo propio,
 *  borde 1dp, radio 16dp, portada con título y ▶ dentro). */
@Composable
internal fun HomeOnlineCard(
    title: String,
    subtitle: String?,
    coverUri: String?,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    /** Línea fina sobre el título («Porque escuchas a»). */
    eyebrow: String? = null,
    /** Título en 1 línea autoajustado (nombre artista). */
    autoFitTitle: Boolean = false,
    /** false en Porque: sin Play, el espacio es del nombre. */
    showPlay: Boolean = true
) {
    Box(
        modifier
            .aspectRatio(1f)
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        AuralAuralIcon(
            imageVector = LucideIcons.Music,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(40.dp)
        )
        // Tarjeta hero: la grande, con el tope del ahorro
        // igual que detalle/Now Playing. La miniatura se
        // pinta debajo mientras la grande llega, para que
        // no se vea el placeholder unos ms.
        val heroCover = com.aural.player.ui.components.rememberCoverUri(
            uri = coverUri,
            largeUri = coverUri,
            entityKey = null,
            preferLarge = true
        )
        val heroThumb = com.aural.player.ui.components.rememberCoverUri(
            uri = coverUri,
            largeUri = coverUri,
            entityKey = null,
            preferLarge = false
        )
        var heroLargeLoaded by remember(heroCover) {
            mutableStateOf(false)
        }
        if (!heroCover.isNullOrBlank()) {
            if (!heroLargeLoaded &&
                !heroThumb.isNullOrBlank() && heroThumb != heroCover
            ) {
                AsyncImage(
                    model = android.net.Uri.parse(heroThumb),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            AsyncImage(
                model = android.net.Uri.parse(heroCover),
                contentDescription = "Portada",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { heroLargeLoaded = true }
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.8f)
                        )
                    )
                )
        )
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                if (!eyebrow.isNullOrBlank()) {
                    Text(
                        text = eyebrow,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography
                            .labelLarge,
                        color = Color.White
                            .copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (autoFitTitle) {
                    AutoFitOneLineText(
                        text = title,
                        style = MaterialTheme.typography
                            .titleLarge,
                        color = Color.White
                    )
                } else {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography
                            .titleMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography
                            .bodySmall,
                        color = Color.White
                            .copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (showPlay) {
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onPlay,
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            MaterialTheme.colorScheme
                                .primary,
                            CircleShape
                        )
                ) {
                    AuralAuralIcon(
                        AuralIcons.Play,
                        "Reproducir",
                        tint = MaterialTheme.colorScheme
                            .onPrimary
                    )
                }
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(16.dp)
                )
        )
    }
}

/** Tarjeta «Tu mood» de Inicio: icono PNG de Dahel del
 *  mood guardado sobre degradado, sin cargar portada ni
 *  pedir canciones (0 peticiones/0 B). Sin descripción:
 *  solo «Tu mood» + nombre, con el icono protagonista y
 *  aire; la descripción vive en el modal y la página.
 *  Sin botón Play (Playlist/Porque sí lo conservan): el
 *  espacio es para el nombre completo en una sola línea,
 *  autoajustado hacia abajo hasta 14 sp legibles y solo
 *  entonces elipsis. Al tocar abre su lista propia y
 *  recién ahí carga. */
@Composable
internal fun MoodHomeCard(
    mood: AuralMoodOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    // Ancha cuando va sola en la fila de Inicio (sin
    // «Porque escuchas»): banner, no cuadrado gigante.
    wide: Boolean = false
) {
    Box(
        modifier
            .aspectRatio(if (wide) 2.1f else 1f)
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .semantics {
                contentDescription =
                    "Tu mood: ${mood.label}. Abrir"
            }
    ) {
        MoodArtwork(
            mood = mood,
            modifier = Modifier.fillMaxSize(),
            iconSize = 72.dp,
            iconOffsetY = (-18).dp
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.66f)
                        )
                    )
                )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = 14.dp, end = 14.dp,
                    bottom = 14.dp
                )
        ) {
            Text(
                text = "Tu mood",
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AutoFitOneLineText(
                text = mood.label,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(16.dp)
                )
        )
    }
}

/** «Emisoras para ti» del Inicio: mis emisoras primero y
 *  sugerencias después, en tarjetas; el toque suena. */
@Composable
internal fun HomeRadioSection(
    stations: List<RadioStation>,
    onPlay: (RadioStation) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
    christmas: Boolean = false
) {
    if (stations.isEmpty()) return
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Emisoras para ti",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onSeeAll,
                colors = if (christmas) {
                    ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.tertiary
                    )
                } else {
                    ButtonDefaults.textButtonColors()
                }
            ) { Text("Ver todas") }
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 16.dp)
        ) {
            items(stations.distinctBy { it.id }, key = { it.id }) { station ->
                Column(
                    Modifier
                        .width(112.dp)
                        .clickable { onPlay(station) }
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        contentAlignment = Alignment.Center
                    ) {
                        AuralAuralIcon(
                            LucideIcons.Music,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(32.dp)
                        )
                        if (!station.logoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = android.net.Uri.parse(station.logoUrl),
                                contentDescription = "Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        // Sin insignia «En línea»: la lista
                        // viene del directorio y no prueba
                        // que cada emisora esté sonando ahora.
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        station.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        radioSubtitle(station),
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

/** «Podcasts» del Inicio: «Sigue tu episodio» con su
 *  progreso y el badge de episodios nuevos. */
@Composable
internal fun HomePodcastsSection(
    continueItem: PodcastContinueItem?,
    newEpisodeCount: Int,
    onPlayContinue: () -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
    christmas: Boolean = false
) {
    if (continueItem == null && newEpisodeCount <= 0) return
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Podcasts",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (newEpisodeCount > 0) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "$newEpisodeCount ${if (newEpisodeCount == 1) "nuevo" else "nuevos"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            TextButton(
                onClick = onSeeAll,
                colors = if (christmas) {
                    ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.tertiary
                    )
                } else {
                    ButtonDefaults.textButtonColors()
                }
            ) { Text("Ver todos") }
        }
        if (continueItem != null) {
            val episode = continueItem.episode
            val progress = continueItem.progress
            val fraction = if (episode.durationMs > 0L) {
                (progress.positionMs.toFloat() / episode.durationMs)
                    .coerceIn(0f, 1f)
            } else 0f
            val remainingMs = (episode.durationMs - progress.positionMs)
                .coerceAtLeast(0L)
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPlayContinue() }
                    .padding(vertical = 4.dp)
            ) {
                CoverArt(
                    uri = continueItem.show.coverUri(),
                    size = 48.dp
                )
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        "Sigue tu episodio",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        episode.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        continueItem.show.title +
                            if (remainingMs > 0L) {
                                " · quedan ${formatDuration(remainingMs)}"
                            } else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
                IconButton(onClick = onPlayContinue) {
                    AuralAuralIcon(
                        AuralIcons.Play,
                        "Reproducir",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            Spacer(Modifier.height(4.dp))
            Text(
                "Tienes episodios nuevos por escuchar",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Fila de colección online (álbum/artista/playlist):
 *  miniatura pequeña + texto, igual que Canciones. */
@Composable
internal fun OnlineSearchCollectionRow(
    collection: com.aural.player.youtube.OnlineCollectionResult,
    onOpen: (com.aural.player.youtube.OnlineCollectionResult) -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(collection) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(
            uri = collection.thumbnailUrl,
            size = 48.dp,
            largeUri = collection.thumbnailLargeUrl,
            entityKey = "collection:${collection.kind}:${collection.url}"
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(
                collection.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (collection.subtitle.isNotBlank()) {
                Text(
                    collection.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}

/** Pie «Cargar más» de las búsquedas online: solo pide la
 *  siguiente página al tocar. Carga, error con reintento y
 *  fin claro, sin texto cortado en pantallas pequeñas. */
@Composable
internal fun OnlineLoadMoreFooter(
    pageState: com.aural.player.youtube.OnlinePageState?,
    onLoadMore: () -> Unit
) {
    if (pageState == null) return
    if (!pageState.hasMore && !pageState.loading &&
        !pageState.error && !pageState.exhausted
    ) {
        return
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            pageState.loading -> {
                AuralLoadingIndicator()
                Spacer(Modifier.height(6.dp))
                Text(
                    "Cargando más…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            pageState.error -> {
                Text(
                    "No se pudo cargar la siguiente página.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onLoadMore,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reintentar", softWrap = true)
                }
            }
            pageState.hasMore -> {
                Button(
                    onClick = onLoadMore,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cargar más", softWrap = true)
                }
            }
            pageState.exhausted -> {
                Text(
                    "No hay más resultados",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Artistas de la búsqueda online en LISTA de filas (2ª tanda
 * de consumo): miniatura pequeña + texto, no tarjetas. La
 * biblioteca local conserva su cuadrícula.
 */
@Composable
internal fun OnlineArtistsTab(
    artists: List<com.aural.player.youtube.OnlineCollectionResult>,
    onOpen: (com.aural.player.youtube.OnlineCollectionResult) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    // Hueco inferior de la barra A-Z: 100 dp con MiniPlayer,
    // 8 dp sin él. Online no lleva selector de orden.
    bottomInset: Dp = 100.dp,
    pageState: com.aural.player.youtube.OnlinePageState? = null,
    onLoadMore: () -> Unit = {},
    hasInternet: Boolean = true,
    onlineError: String? = null,
    onRetry: (() -> Unit)? = null
) {
    if (artists.isEmpty()) {
        // Sin conexión no es «sin resultados» y un error de
        // carga tampoco: cada estado dice lo suyo.
        when {
            !hasInternet -> OnlineEmptyState(
                title = "Sin conexión",
                note = "Se cayó la conexión, no la música. Tu guardada sigue sonando 🎧",
                auriPose = AuriPose.OFFLINE,
                onRetry = onRetry
            )
            onlineError != null && onRetry != null ->
                OnlineErrorState(onRetry)
            else -> OnlineEmptyState(onRetry = onRetry)
        }
        return
    }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(end = 32.dp, bottom = 100.dp)
        ) {
            items(artists.distinctBy { it.url }, key = { it.url }) { artist ->
                OnlineSearchCollectionRow(
                    collection = artist.copy(
                        subtitle = artist.subtitle.ifBlank { "Artista" }
                    ),
                    onOpen = onOpen
                )
            }
            item(key = "load_more_artists") {
                OnlineLoadMoreFooter(pageState, onLoadMore)
            }
        }
        val artistNames = remember(artists) { artists.map { it.title } }
        AlphabetFastScroller(
            keys = artistNames,
            onJumpToIndex = { index -> scope.launch { listState.scrollToItem(index) } },
            modifier = Modifier.fillMaxSize(),
            bottomInset = bottomInset
        )
    }
}

/**
 * Álbumes de la búsqueda online en LISTA de filas (2ª tanda
 * de consumo): miniatura pequeña + texto, no tarjetas.
 */
@Composable
internal fun OnlineAlbumsTab(
    albums: List<com.aural.player.youtube.OnlineCollectionResult>,
    onOpen: (com.aural.player.youtube.OnlineCollectionResult) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    // Hueco inferior de la barra A-Z: 100 dp con MiniPlayer,
    // 8 dp sin él. Online no lleva selector de orden.
    bottomInset: Dp = 100.dp,
    pageState: com.aural.player.youtube.OnlinePageState? = null,
    onLoadMore: () -> Unit = {},
    hasInternet: Boolean = true,
    onlineError: String? = null,
    onRetry: (() -> Unit)? = null
) {
    if (albums.isEmpty()) {
        when {
            !hasInternet -> OnlineEmptyState(
                title = "Sin conexión",
                note = "Se cayó la conexión, no la música. Tu guardada sigue sonando 🎧",
                auriPose = AuriPose.OFFLINE,
                onRetry = onRetry
            )
            onlineError != null && onRetry != null ->
                OnlineErrorState(onRetry)
            else -> OnlineEmptyState(onRetry = onRetry)
        }
        return
    }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(end = 32.dp, bottom = 100.dp)
        ) {
            items(albums.distinctBy { it.url }, key = { it.url }) { album ->
                OnlineSearchCollectionRow(collection = album, onOpen = onOpen)
            }
            item(key = "load_more_albums") {
                OnlineLoadMoreFooter(pageState, onLoadMore)
            }
        }
        val albumTitles = remember(albums) { albums.map { it.title } }
        AlphabetFastScroller(
            keys = albumTitles,
            onJumpToIndex = { index -> scope.launch { listState.scrollToItem(index) } },
            modifier = Modifier.fillMaxSize(),
            bottomInset = bottomInset
        )
    }
}

/**
 * Playlists online con el mismo molde de fila de Playlists:
 * miniatura cuadrada, nombre, subtítulo y botón de reproducir.
 */
@Composable
internal fun OnlinePlaylistsTab(
    playlists: List<com.aural.player.youtube.OnlineCollectionResult>,
    onOpen: (com.aural.player.youtube.OnlineCollectionResult) -> Unit,
    onPlay: (com.aural.player.youtube.OnlineCollectionResult) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    savedUrls: Set<String> = emptySet(),
    onToggleSaved: (com.aural.player.youtube.OnlineCollectionResult) -> Unit = {},
    pageState: com.aural.player.youtube.OnlinePageState? = null,
    onLoadMore: () -> Unit = {},
    hasInternet: Boolean = true,
    onlineError: String? = null,
    onRetry: (() -> Unit)? = null
) {
    if (playlists.isEmpty()) {
        when {
            !hasInternet -> OnlineEmptyState(
                title = "Sin conexión",
                note = "Se cayó la conexión, no la música. Tu guardada sigue sonando 🎧",
                auriPose = AuriPose.OFFLINE,
                onRetry = onRetry
            )
            onlineError != null && onRetry != null ->
                OnlineErrorState(onRetry)
            else -> OnlineEmptyState(onRetry = onRetry)
        }
        return
    }
    val context = LocalContext.current
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        items(playlists.distinctBy { it.url }, key = { it.url }) { playlist ->
            OnlineSearchCollectionRow(
                collection = playlist,
                onOpen = onOpen,
                trailing = {
                    // En la vista online solo se guarda: quitarla de
                    // guardadas vive en Playlists, no aquí.
                    IconButton(
                        onClick = {
                            if (playlist.url !in savedUrls) {
                                onToggleSaved(playlist)
                            } else {
                                // Ya guardada: tocarla no la
                                // quita desde aquí, pero tampoco
                                // se queda muda.
                                android.widget.Toast.makeText(
                                    context,
                                    "Ya está en tus playlists " +
                                        "guardadas",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) {
                        AuralAuralIcon(
                            if (playlist.url in savedUrls) {
                                LucideIcons.BookmarkFilled
                            } else {
                                LucideIcons.Bookmark
                            },
                            if (playlist.url in savedUrls) {
                                "Guardada"
                            } else {
                                "Guardar playlist"
                            },
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { onPlay(playlist) }) {
                        AuralAuralIcon(
                            AuralIcons.Play, "Reproducir",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
        item(key = "load_more_playlists") {
            OnlineLoadMoreFooter(pageState, onLoadMore)
        }
    }
}

/** Aviso de consumo de datos del primer streaming (una sola vez). */
@Composable
internal fun StreamingNoticeDialog(viewModel: AuralViewModel) {
    val streamingNoticePending by viewModel.streamingNoticePending.collectAsStateWithLifecycle()
    val dataSaverEnabled by viewModel.dataSaverEnabled.collectAsStateWithLifecycle()
    if (streamingNoticePending) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelStreamingNotice() },
            title = { Text("Consumo de datos") },
            text = {
                Column {
                    Text("Escuchar en línea usa datos móviles. Puedes cambiar la calidad o limitarlo a Wi-Fi en Ajustes → Sonido.")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Ahorro de datos",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Recomendado: gasta menos datos al reproducir en línea; las canciones pueden tardar un poco más en empezar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = dataSaverEnabled,
                            onCheckedChange = {
                                viewModel.setDataSaverEnabled(!dataSaverEnabled)
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmStreamingNotice() }) {
                    Text("Escuchar")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelStreamingNotice() }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

/**
 * Fila de acción del menú único de canción: icono a la izquierda y
 * texto, todo el ancho tocable, mismo lenguaje que el resto
 * de menús. [tint] pinta icono y texto (primario para la
 * acción destacada); sin él, contraste automático del tema.
 */
@Composable
private fun OnlineMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color? = null,
    bold: Boolean = false,
    cascadeIndex: Int = -1,
    leading: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .cascadeIn(cascadeIndex)
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
        } else {
            AuralAuralIcon(
                icon,
                contentDescription = null,
                tint = tint
                    ?: MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(16.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint ?: MaterialTheme.colorScheme.onSurface,
            fontWeight = if (bold) FontWeight.Bold else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Capacidades del menú de canción, calculadas en UN solo
 * sitio para el menú único de biblioteca ([SongActionsSheet])
 * y el menú del Now Playing: qué opciones tienen sentido
 * según el origen (local, online, emisora en vivo) y la
 * sesión Radio/Jam. Fuera en online/Jam/radio lo propio de
 * archivo local (eliminar, editar, portada, letra,
 * compartir archivo); en sesión fuera también velocidad
 * (desincroniza) y la cola local (manda la de la sala).
 */
internal data class SongMenuCapabilities(
    val isOnline: Boolean,
    val isLocalFile: Boolean,
    val isRadioStationSong: Boolean,
    val inSession: Boolean,
    val isStationSession: Boolean,
    val canDownload: Boolean,
    val canEditLocalFile: Boolean,
    /** «Agregar letra» en Now Playing: archivo local y
     *  también canción online fuera de sesión (buscar la
     *  letra en línea es justo lo útil en ellas; la
     *  unificación del menú la había dejado solo local). */
    val canSearchLyrics: Boolean,
    val canShareFile: Boolean,
    val canChangeSpeed: Boolean,
    val showPlaylist: Boolean,
    val showFavoriteAndQueue: Boolean,
    val canAddToJamQueue: Boolean,
    /** Hay selector de destino Jam (sala actual con permiso). */
    val canChooseJamDestination: Boolean,
    /** Sale la acción Jam (nunca en radio ni emisora en vivo). */
    val showJamAction: Boolean,
    val canRemoveFromQueue: Boolean,
    /** Índice en la cola de la sala Jam, -1 si no está. */
    val roomQueueIndex: Int,
    val removeFromPlaylistId: String?
)

internal fun songMenuCapabilities(
    song: Song?,
    jamState: com.aural.player.shared.RadioJamState,
    downloadedOnlineMedia: Map<String, Long>,
    removeFromPlaylistId: String? = null
): SongMenuCapabilities {
    val isRadioStationSong = song?.isRadioStation == true
    val isOnline = song?.onlineVideoId != null
    val downloaded = song?.onlineVideoId?.let {
        it in downloadedOnlineMedia
    } == true
    val inSession = jamState.inRoom
    val isStationSession = jamState.room?.isStation == true
    val isLocalFile = song != null && !isOnline &&
        !isRadioStationSong
    // Editar/portada/letra/eliminar/compartir archivo solo
    // sobre el archivo local y fuera de sesión: en Jam, si
    // suena el archivo local emparejado, actuarían sobre el
    // archivo real en plena sesión.
    val canEditLocalFile = isLocalFile && !inSession
    val roomQueueIndex = if (inSession && !isStationSession) {
        jamState.playback.queue.indexOfFirst {
            it.id == song?.onlineVideoId
        }
    } else {
        -1
    }
    return SongMenuCapabilities(
        isOnline = isOnline,
        isLocalFile = isLocalFile,
        isRadioStationSong = isRadioStationSong,
        inSession = inSession,
        isStationSession = isStationSession,
        canDownload = isOnline && !downloaded &&
            !isRadioStationSong,
        canEditLocalFile = canEditLocalFile,
        canSearchLyrics = song != null &&
            !song.isPodcastEpisode &&
            !isRadioStationSong && !inSession &&
            (isLocalFile || isOnline),
        canShareFile = canEditLocalFile &&
            song?.uri?.startsWith(
                "http", ignoreCase = true
            ) != true,
        canChangeSpeed = !inSession && !isRadioStationSong,
        showPlaylist = !isRadioStationSong,
        showFavoriteAndQueue = !isRadioStationSong,
        // En radio esta acción no sale nunca (la lista de la
        // estación se edita desde la pestaña DJ), ni con
        // admin: canAddToQueue es true para el admin de
        // estación y antes se colaba aquí.
        // En Jam local también entra la canción del
        // dispositivo tal cual (servida por la LAN); en
        // Jam online, solo la online como siempre.
        canAddToJamQueue = inSession && !isStationSession &&
            jamState.canAddToQueue &&
            (isOnline || (jamState.isLocal && isLocalFile)),
        canChooseJamDestination = inSession &&
            !isStationSession && jamState.canAddToQueue,
        showJamAction = !isRadioStationSong &&
            !isStationSession,
        // Eliminar de la cola: fuera de sesión, la cola
        // local; en Jam, solo quien manda y solo si la
        // canción está en la cola de la sala (se quita de
        // ahí, no de la local); en radio no sale.
        canRemoveFromQueue = when {
            isRadioStationSong || isStationSession -> false
            inSession -> jamState.canControl &&
                roomQueueIndex >= 0
            else -> song != null
        },
        roomQueueIndex = roomQueueIndex,
        removeFromPlaylistId = removeFromPlaylistId
    )
}

/**
 * Menú único de canción en Android (local, online, Jam y
 * radio): el renovado con iconos y subpágina de playlists,
 * para todas. Recibe un [Song] ya normalizado (la online
 * registrada ya es Song con onlineVideoId e id estable) y
 * pinta según [songMenuCapabilities]: la local no enseña
 * Descargar y gana Compartir Aural link y, por contexto,
 * Eliminar de la lista; la online registrada abierta desde
 * una playlist ya no cae en un menú local sin Descargar ni
 * Jam. [downloadResult] conserva el resultado original
 * para descargar con su álbum heredado; sin él se reconstruye
 * desde la canción.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun SongActionsSheet(
    song: Song,
    playlists: List<Playlist>,
    viewModel: AuralViewModel,
    youTubeManager: YouTubeManager? = null,
    downloadResult: com.aural.player.youtube.YTResult? = null,
    onDownloaded: ((com.aural.player.youtube.YTResult, Long) -> Unit)? = null,
    removeFromPlaylistId: String? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onOpenJam: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val appContext = LocalContext.current
    val favorites by viewModel.favorites
        .collectAsStateWithLifecycle()
    val isFavorite = favorites.contains(song.id)
    val customMetadata by viewModel.customMetadata
        .collectAsStateWithLifecycle()
    val downloadedOnlineMedia by viewModel
        .downloadedOnlineMedia.collectAsStateWithLifecycle()
    val jamState by viewModel.radioJam.state
        .collectAsStateWithLifecycle()
    val caps = songMenuCapabilities(
        song = song,
        jamState = jamState,
        downloadedOnlineMedia = downloadedOnlineMedia,
        removeFromPlaylistId = removeFromPlaylistId
    )
    var showDownloadQuality by remember(song.id) {
        mutableStateOf(false)
    }
    var showNewPlaylist by remember(song.id) {
        mutableStateOf(false)
    }
    // Playlists en subpágina de la misma hoja: la principal
    // se va a un lado y la de playlists entra, y atrás
    // vuelve sin cerrar la hoja.
    var showPlaylists by remember(song.id) {
        mutableStateOf(false)
    }
    androidx.activity.compose.BackHandler(
        enabled = showPlaylists
    ) {
        showPlaylists = false
    }
    // Compartir completo (como en Now Playing): la misma
    // hoja con archivo, Aural link, Aural Card,
    // «escuchando ahora» y Aural Short, no solo el link.
    var showShareSheet by remember(song.id) {
        mutableStateOf(false)
    }
    var showCardSheet by remember(song.id) {
        mutableStateOf(false)
    }
    var cardLines by remember(song.id) {
        mutableStateOf<List<String>>(emptyList())
    }
    var cardLinkDefaultOn by remember(song.id) {
        mutableStateOf(false)
    }
    var showVideoSheet by remember(song.id) {
        mutableStateOf(false)
    }
    var videoLines by remember(song.id) {
        mutableStateOf<
            List<com.aural.player.data.LrcLine>
        >(emptyList())
    }
    var videoWithLink by remember(song.id) {
        mutableStateOf(false)
    }
    val lrcMap by viewModel.displayedLrcMap
        .collectAsStateWithLifecycle()
    val shareCustomCovers by viewModel.customCovers
        .collectAsStateWithLifecycle()
    val lyricOffsetMap by viewModel.lyricOffsetMap
        .collectAsStateWithLifecycle()
    val shareScope = rememberCoroutineScope()
    val themeAccent = MaterialTheme.colorScheme.primary
    val openCardSheet: (Boolean) -> Unit = { withLink ->
        shareScope.launch {
            val lines = kotlinx.coroutines.withContext(
                kotlinx.coroutines.Dispatchers.IO
            ) {
                try {
                    val path = lrcMap[song.id]
                        ?: return@withContext emptyList<String>()
                    com.aural.player.data.LrcParser
                        .parse(
                            java.io.File(path).readText()
                        )
                        .map { it.text }
                        .filter { it.isNotBlank() }
                } catch (e: Exception) {
                    emptyList<String>()
                }
            }
            if (lines.isEmpty()) {
                android.widget.Toast.makeText(
                    appContext,
                    "No se pudo leer la letra",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            } else {
                cardLines = lines
                cardLinkDefaultOn = withLink
                showCardSheet = true
            }
        }
    }
    if (showNewPlaylist) {
        NewPlaylistDialog(
            onDismiss = { showNewPlaylist = false },
            onCreate = { name ->
                showNewPlaylist = false
                onDismiss()
                viewModel.createPlaylistAndAdd(name, song.id)
            }
        )
    }
    val effectiveDownloadResult = downloadResult
        ?: song.onlineVideoId?.let { videoId ->
            com.aural.player.youtube.YTResult(
                videoId = videoId,
                title = song.title,
                artist = song.artist,
                durationSec = (song.durationMs / 1000L)
                    .coerceAtLeast(0L),
                thumbnailUrl = song.albumArtUri,
                thumbnailLargeUrl = song.albumArtLargeUri
                    ?: song.albumArtUri,
                album = song.album.takeIf { it.isNotBlank() }
            )
        }
    if (showDownloadQuality &&
        effectiveDownloadResult != null
    ) {
        val result = effectiveDownloadResult
        val generalQuality by viewModel.downloadQuality
            .collectAsStateWithLifecycle()
        val askQuality by viewModel.askDownloadQuality
            .collectAsStateWithLifecycle()
        val startDownload: (String) -> Unit = { quality ->
                showDownloadQuality = false
                onDismiss()
                youTubeManager?.download(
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
                        onDownloaded?.invoke(
                            effectiveResult, mediaId
                        )
                        viewModel.addDownloadToPlaylist(
                            fileName, mediaId, effectiveResult,
                            tagsEmbedded
                        )
                        if (!tagsEmbedded) {
                            viewModel
                                .applyYouTubeMetadataFallback(
                                    mediaId, result.title,
                                    result.artist,
                                    result.thumbnailUrl,
                                    effectiveAlbum
                                        ?: result.album ?: ""
                                )
                        }
                        android.widget.Toast.makeText(
                            appContext,
                            "Canción descargada",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
        }
        if (askQuality) {
            DownloadQualityDialog(
                title = result.title,
                durationSec = result.durationSec,
                initialQuality = generalQuality,
                metered = viewModel.isMeteredConnection(),
                onDismiss = { showDownloadQuality = false },
                onConfirm = startDownload
            )
        } else {
            // Interruptor apagado: calidad general, sin menú.
            androidx.compose.runtime.LaunchedEffect(result.videoId) {
                startDownload(generalQuality)
            }
        }
    }
    AuralFixedSheet(
        // En la subpágina de playlists, atrás (y cualquier
        // intento de cierre) vuelve a la página principal
        // de la hoja sin cerrarla; ya en la principal, cierra.
        // Cerrar también respeta la subpágina.
        onDismissRequest = {
            if (showPlaylists) {
                showPlaylists = false
            } else {
                onDismiss()
            }
        },
        heightFraction = 0.76f,
        minHeight = 440.dp,
        containerColor = MaterialTheme.colorScheme.surface,
        adaptiveHeight = true
    ) {
        AnimatedContent(
            modifier = Modifier.weight(1f, fill = false),
            targetState = showPlaylists,
            transitionSpec = {
                // Lateral como pidió Dahel: la saliente se va
                // por un lado y la entrante entra por el otro
                // (sin montar encima quieta), 260 ms a ritmo
                // de pantalla por offset, sin recomponer la
                // hoja por frame. Al volver, inverso.
                val spec = tween<IntOffset>(
                    durationMillis = 260,
                    easing = FastOutSlowInEasing
                )
                if (targetState) {
                    ContentTransform(
                        targetContentEnter =
                            slideInHorizontally(spec) { it },
                        initialContentExit =
                            slideOutHorizontally(spec) { -it },
                        sizeTransform = SizeTransform(clip = true)
                    )
                } else {
                    ContentTransform(
                        targetContentEnter =
                            slideInHorizontally(spec) { -it },
                        initialContentExit =
                            slideOutHorizontally(spec) { it },
                        sizeTransform = SizeTransform(clip = true)
                    )
                }
            },
            label = "menu-cancion-paginas"
        ) { playlistsPage ->
            if (!playlistsPage) {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography
                            .titleLarge,
                        modifier = Modifier.padding(
                            start = 24.dp, top = 8.dp,
                            end = 24.dp, bottom = 8.dp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AuralMenuDivider()
                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(
                                rememberScrollState()
                            )
                    ) {
                    if (caps.showFavoriteAndQueue) {
                        OnlineMenuRow(
                            icon = if (isFavorite) {
                                AuralIcons.Favorite
                            } else {
                                AuralIcons.FavoriteBorder
                            },
                            label = if (isFavorite) {
                                "Quitar de Favoritas"
                            } else {
                                "Agregar a Favoritas"
                            },
                            cascadeIndex = 0,
                            leading = {
                                LiquidHeart(
                                    isFavorite = isFavorite,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            onClick = {
                                // Quitar de Favoritas lleva
                                // deshacer; agregar, directo.
                                if (isFavorite) {
                                    viewModel
                                        .removeFavoriteWithUndo(song)
                                } else {
                                    viewModel.toggleFavorite(song.id)
                                }
                                onDismiss()
                            }
                        )
                    }
                    // En sesión la cola local no manda: fuera
                    // Reproducir siguiente/Añadir a la cola, la
                    // vía es la lista del Jam.
                    if (caps.showFavoriteAndQueue &&
                        !caps.inSession
                    ) {
                        OnlineMenuRow(
                            cascadeIndex = 1,
                            icon = AuralIcons.SkipNext,
                            label = "Reproducir siguiente",
                            onClick = {
                                onDismiss()
                                if (caps.isOnline) {
                                    viewModel.enqueueOnlineSong(
                                        song, next = true
                                    )
                                } else {
                                    viewModel.playback
                                        .enqueueNext(song)
                                }
                            }
                        )
                        OnlineMenuRow(
                            cascadeIndex = 2,
                            icon = AuralIcons.QueueMusic,
                            label = "Añadir a la cola",
                            onClick = {
                                onDismiss()
                                if (caps.isOnline) {
                                    viewModel.enqueueOnlineSong(
                                        song, next = false
                                    )
                                } else {
                                    viewModel.playback
                                        .enqueue(song)
                                }
                            }
                        )
                    }
                    if (caps.showJamAction) {
                        // Jam desde el menú (bloque 5): con
                        // selector si hay sala actual con
                        // permiso («Jam»), si no «Empezar
                        // Jam». En radio no sale. La
                        // resolución (local sin videoId,
                        // descargada por vínculo inverso) y
                        // el destino los decide requestJam.
                        OnlineMenuRow(
                            cascadeIndex = 3,
                            icon = AuralIcons.People,
                            label = if (
                                caps.canChooseJamDestination
                            ) {
                                "Aural Party"
                            } else {
                                "Empezar Aural Party"
                            },
                            tint = MaterialTheme.colorScheme
                                .primary,
                            bold = true,
                            onClick = {
                                onDismiss()
                                viewModel.requestJam(
                                    title = song.title,
                                    songs = listOf(song),
                                    youTubeManager =
                                        youTubeManager,
                                    onOpenJam = onOpenJam
                                )
                            }
                        )
                    }
                    if (caps.canDownload &&
                        youTubeManager != null
                    ) {
                        OnlineMenuRow(
                            cascadeIndex = 4,
                            icon = AuralIcons.Download,
                            label = "Descargar",
                            onClick = {
                                showDownloadQuality = true
                            }
                        )
                    }
                    if (caps.showPlaylist &&
                        caps.removeFromPlaylistId == null
                    ) {
                        OnlineMenuRow(
                            cascadeIndex = 5,
                            icon = AuralIcons.PlaylistAdd,
                            label = "Guardar en playlist",
                            onClick = { showPlaylists = true }
                        )
                    }
                    if (caps.removeFromPlaylistId != null) {
                        OnlineMenuRow(
                            cascadeIndex = 6,
                            icon = AuralIcons.Trash,
                            label = "Eliminar de la lista",
                            tint = MaterialTheme.colorScheme.error,
                            onClick = {
                                // Primero eliminar, después
                                // cerrar: cerrar antes borraba
                                // el id de la playlist en el
                                // padre y no se eliminaba nada.
                                if (onRemoveFromPlaylist != null) {
                                    onRemoveFromPlaylist()
                                } else {
                                    viewModel
                                        .removeFromPlaylistWithUndo(
                                            caps.removeFromPlaylistId,
                                            song
                                        )
                                }
                                onDismiss()
                            }
                        )
                    }
                    OnlineMenuRow(
                        cascadeIndex = 7,
                        icon = AuralIcons.Share,
                        label = "Compartir",
                        onClick = { showShareSheet = true }
                    )
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(
                            start = 8.dp, end = 24.dp
                        ),
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showPlaylists = false }
                        ) {
                            AuralAuralIcon(
                                AuralIcons.ArrowBack,
                                contentDescription = "Atrás",
                                tint = MaterialTheme.colorScheme
                                    .onSurface
                            )
                        }
                        Text(
                            "Guardar en playlist",
                            style = MaterialTheme.typography
                                .titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    AuralMenuDivider()
                    OnlineMenuRow(
                        icon = AuralIcons.Plus,
                        label = "Crear nueva lista",
                        tint = MaterialTheme.colorScheme.primary,
                        bold = true,
                        onClick = { showNewPlaylist = true }
                    )
                    if (playlists.isEmpty()) {
                        Text(
                            "No tienes playlists todavía",
                            style = MaterialTheme.typography
                                .bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f, fill = false)
                        ) {
                            items(
                                playlists,
                                key = { it.id }
                            ) { pl ->
                                OnlineMenuRow(
                                    icon = AuralIcons.QueueMusic,
                                    label = pl.name,
                                    onClick = {
                                        onDismiss()
                                        viewModel.addToPlaylist(
                                            pl.id, song.id
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (showShareSheet) {
        ShareSheet(
            title = song.title,
            artist = song.artist,
            coverUri = shareCustomCovers[song.id]
                ?: song.albumArtUri,
            hasLrc = lrcMap.containsKey(song.id),
            onShareFile = {
                showShareSheet = false
                val shareIntent = android.content.Intent(
                    android.content.Intent.ACTION_SEND
                ).apply {
                    type = "audio/*"
                    putExtra(
                        android.content.Intent.EXTRA_STREAM,
                        android.net.Uri.parse(song.uri)
                    )
                    addFlags(
                        android.content.Intent
                            .FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                appContext.startActivity(
                    android.content.Intent.createChooser(
                        shareIntent, "Compartir canción"
                    )
                )
            },
            onShareLink = {
                showShareSheet = false
                val shareIntent = android.content.Intent(
                    android.content.Intent.ACTION_SEND
                ).apply {
                    type = "text/plain"
                    putExtra(
                        android.content.Intent.EXTRA_TEXT,
                        com.aural.player.AuralLink
                            .shareText(
                                song,
                                customMetadata[song.id]
                            )
                    )
                }
                appContext.startActivity(
                    android.content.Intent.createChooser(
                        shareIntent, "Compartir Aural link"
                    )
                )
            },
            onShareCard = { withLink ->
                showShareSheet = false
                openCardSheet(withLink)
            },
            onShareNowPlaying = { withLink ->
                showShareSheet = false
                shareScope.launch {
                    try {
                        val cover = loadCardCoverBitmap(
                            appContext,
                            shareCustomCovers[song.id]
                                ?: song.albumArtUri
                        )
                        val bitmap = captureCard(appContext) {
                            NowPlayingCardContent(
                                title = song.title,
                                artist = song.artist,
                                coverBitmap = cover,
                                accentColor = themeAccent
                            )
                        }
                        shareCardImage(
                            context = appContext,
                            bitmap = bitmap,
                            fileName = "aural-escuchando.png",
                            chooserTitle =
                                "Compartir escuchando ahora",
                            extraText = if (withLink) {
                                com.aural.player.AuralLink
                                    .shareText(
                                        song,
                                        customMetadata[song.id]
                                    )
                            } else {
                                null
                            }
                        )
                    } catch (e: Exception) {
                        android.widget.Toast.makeText(
                            appContext,
                            "No se pudo compartir",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            onShareVideo = { withLink ->
                showShareSheet = false
                videoWithLink = withLink
                shareScope.launch {
                    val lines =
                        kotlinx.coroutines.withContext(
                            kotlinx.coroutines.Dispatchers.IO
                        ) {
                            try {
                                val path = lrcMap[song.id]
                                    ?: return@withContext emptyList<
                                        com.aural.player.data.LrcLine
                                    >()
                                com.aural.player.data
                                    .LrcParser.parse(
                                        java.io.File(path)
                                            .readText()
                                    )
                            } catch (e: Exception) {
                                emptyList<
                                    com.aural.player.data.LrcLine
                                >()
                            }
                        }
                    videoLines = lines
                    showVideoSheet = true
                }
            },
            showFile = caps.canShareFile,
            onDismiss = { showShareSheet = false }
        )
    }
    if (showCardSheet) {
        LyricCardSheet(
            title = song.title,
            artist = song.artist,
            coverUri = shareCustomCovers[song.id]
                ?: song.albumArtUri,
            lines = cardLines,
            onDismiss = { showCardSheet = false },
            linkText = com.aural.player.AuralLink
                .shareText(song, customMetadata[song.id]),
            linkDefaultOn = cardLinkDefaultOn
        )
    }
    if (showVideoSheet) {
        LyricVideoSheet(
            title = song.title,
            artist = song.artist,
            coverUri = shareCustomCovers[song.id]
                ?: song.albumArtUri,
            lines = videoLines,
            activeIndex = -1,
            audioUri = song.uri,
            isOnlineStream = song.isOnlineStream,
            durationMs = song.durationMs,
            offsetMs = lyricOffsetMap[song.id] ?: 0,
            currentPositionMs = {
                viewModel.currentPositionMs()
            },
            isPlaying = false,
            onSeek = {},
            onTogglePlay = {},
            onOpenLyricCard = {
                showVideoSheet = false
                openCardSheet(false)
            },
            onDismiss = { showVideoSheet = false },
            shareText = if (videoWithLink) {
                com.aural.player.AuralLink.shareText(
                    song, customMetadata[song.id]
                )
            } else {
                null
            }
        )
    }
}

/**
 * Menú ⋮ de una canción online (búsqueda y detalle): el
 * YTResult se convierte una vez con registerOnlineSong a
 * Song normalizada y entra en el menú único.
 */
@Composable
internal fun OnlineSongMenuSheet(
    result: com.aural.player.youtube.YTResult,
    playlists: List<Playlist>,
    viewModel: AuralViewModel,
    youTubeManager: YouTubeManager?,
    onDownloaded: ((com.aural.player.youtube.YTResult, Long) -> Unit)? = null,
    onOpenJam: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var song by remember(result.videoId) {
        mutableStateOf<Song?>(null)
    }
    LaunchedEffect(result.videoId) {
        song = viewModel.registerOnlineSong(result)
    }
    song?.let { normalized ->
        SongActionsSheet(
            song = normalized,
            playlists = playlists,
            viewModel = viewModel,
            youTubeManager = youTubeManager,
            downloadResult = result,
            onDownloaded = onDownloaded,
            onOpenJam = onOpenJam,
            onDismiss = onDismiss
        )
    }
}


@Composable
private fun SearchSkeletonRow(brush: Brush) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(brush)
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Box(
                Modifier
                    .fillMaxWidth(0.55f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(brush)
            )
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth(0.35f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
        }
    }
}

@Composable
private fun SearchSkeletonCard(brush: Brush) {
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(brush)
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth(0.7f)
                .height(13.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(brush)
        )
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth(0.45f)
                .height(11.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(brush)
        )
    }
}

@Composable
private fun OnlineCollectionRow(
    collection: com.aural.player.youtube.OnlineCollectionResult,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(
            uri = collection.thumbnailUrl,
            size = 48.dp,
            largeUri = collection.thumbnailLargeUrl,
            entityKey = "collection:${collection.kind}:${collection.url}"
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = collection.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (collection.subtitle.isNotBlank()) {
                Text(
                    text = collection.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
        AuralAuralIcon(
            AuralIcons.Play,
            contentDescription = "Reproducir",
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

// --------------------------- Pestaña: Canciones ---------------------------

@Composable
internal fun SongsTab(
    songs: List<Song>,
    favorites: Set<Long>,
    currentId: Long?,
    isPlaying: Boolean,
    onPlay: (Song) -> Unit,
    onFavorite: (Long) -> Unit,
    onMenu: (Song) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    customCovers: Map<Long, String> = emptyMap(),
    customMetadata: Map<Long, Triple<String, String, String>> = emptyMap(),
    // v1.0.7: selección múltiple.
    selectionMode: Boolean = false,
    selectedIds: Set<Long> = emptySet(),
    onToggleSelect: (Song) -> Unit = {},
    onEnterSelection: (Song) -> Unit = {},
    emptyText: String = "Sin resultados para tu búsqueda",
    /** Canciones visibles cuando el scroll se detiene
     *  (pre-resolución online con debounce, 2ª tanda). */
    onVisibleSongsIdle: (List<Song>) -> Unit = {},
    prefetchKey: String = "",
    // Orden de Canciones (1.5.2): la barra A-Z solo en
    // alfabético o artista, con la clave del criterio
    // (título o artista) y en el sentido visible. Por
    // defecto, lo de siempre (online incluido).
    showAlphabetBar: Boolean = true,
    alphabetByArtist: Boolean = false,
    alphabetReversed: Boolean = false,
    pageState: com.aural.player.youtube.OnlinePageState? = null,
    onLoadMore: () -> Unit = {}
) {
    if (songs.isEmpty()) {
        EmptyState(emptyText, auriPose = AuriPose.NO_RESULTS)
        return
    }
    val scope = rememberCoroutineScope()
    // Defensa global de claves: si la fuente trae un id
    // repetido (p. ej. el mismo video online dos veces), la
    // LazyColumn crashea con «Key was already used». Se
    // deduplica una sola vez y la lista única alimenta
    // también el scroller A–Z (mismos índices).
    val uniqueSongs = remember(songs) { songs.distinctBy { it.id } }
    // Barra A-Z animada: entra y sale deslizando, y el hueco
    // derecho de la lista crece y encoge con ella (sin hueco
    // fijo cuando el criterio no es alfabético). Online
    // conserva su barra de siempre, con el alto correcto.
    val alphabetBar = rememberAlphabetBarState(showAlphabetBar)
    // Pre-resolución solo con el scroll quieto: mientras el
    // usuario desliza no se dispara nada; al detenerse
    // (~600 ms) se avisa con las canciones visibles.
    LaunchedEffect(listState, uniqueSongs, prefetchKey) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (!scrolling) {
                    // 1,3 s quieto y resultados ya pintados:
                    // teclear/cambiar pestaña/lado cambia
                    // prefetchKey y reinicia/cancela la espera.
                    delay(1_300)
                    if (!listState.isScrollInProgress) {
                        val visible = listState.layoutInfo.visibleItemsInfo
                            .mapNotNull { uniqueSongs.getOrNull(it.index) }
                        if (visible.isNotEmpty()) {
                            onVisibleSongsIdle(visible)
                        }
                    }
                }
            }
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .animatedAlphabetEndInset(alphabetBar.progress),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            items(uniqueSongs, key = { it.id }) { song ->
                val meta = customMetadata[song.id]
                SongRow(
                    title = meta?.first?.ifBlank { song.title } ?: song.title,
                    subtitle = listOf(
                        meta?.second?.ifBlank { song.artist } ?: song.artist,
                        meta?.third?.ifBlank { song.album } ?: song.album
                    ).filter { it.isNotBlank() }.joinToString(" · "),
                    coverUri = customCovers[song.id] ?: song.albumArtUri,
                    coverLargeUri = if (customCovers[song.id] == null) {
                        song.albumArtLargeUri
                    } else {
                        null
                    },
                    coverEntityKey = song.onlineVideoId?.let { "song:$it" }
                        ?: song.podcastFeedUrl?.let { "podcast:$it" },
                    durationMs = song.durationMs,
                    isPlaying = song.id == currentId,
                    onClick = {
                        if (selectionMode) onToggleSelect(song) else onPlay(song)
                    },
                    onLongClick = { onEnterSelection(song) },
                    selected = song.id in selectedIds,
                    showCheckbox = selectionMode,
                    onlineBadge = song.isOnline,
                    trailing = {
                        if (!selectionMode) {
                            TextButton(onClick = { onMenu(song) }) {
                                Text("···", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                )
            }
            item(key = "load_more_songs") {
                OnlineLoadMoreFooter(pageState, onLoadMore)
            }
        }
        if (alphabetBar.mounted) {
            // Claves solo con la barra montada y recordadas por
            // lista y criterio: nada de recalcularlas por fotograma.
            val songKeys = remember(uniqueSongs, alphabetByArtist) {
                uniqueSongs.map {
                    if (alphabetByArtist) it.artist else it.title
                }
            }
            AlphabetFastScroller(
                keys = songKeys,
                onJumpToIndex = { index -> scope.launch { listState.scrollToItem(index) } },
                modifier = Modifier.fillMaxSize(),
                reversed = alphabetReversed,
                // Sin MiniPlayer la barra baja casi hasta el borde.
                bottomInset = if (currentId != null) 100.dp else 8.dp,
                progress = alphabetBar.progress
            )
        }
    }
}

// --------------------------- Pestaña: Artistas ---------------------------

@Composable
internal fun ArtistsTab(
    artists: List<com.aural.player.data.Artist>,
    onOpen: (String) -> Unit,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    customCovers: Map<Long, String> = emptyMap(),
    // Foto de artista buscada como metadata (YouTube): la
    // miniatura de Biblioteca la lee igual que el perfil,
    // si no el detalle cambiaba y la rejilla no.
    localArtistMeta: Map<String,
        com.aural.player.data.LocalArtistMeta> = emptyMap(),
    // Orden de Artistas (1.5.2): la barra A-Z solo con el
    // criterio por nombre, en el sentido visible. Por
    // defecto, lo de siempre.
    showAlphabetBar: Boolean = true,
    alphabetReversed: Boolean = false,
    bottomInset: Dp = 100.dp
) {
    if (artists.isEmpty()) {
        EmptyState("Busqué por todos lados y nada. Prueba con otro nombre 🔎", auriPose = AuriPose.NO_RESULTS); return
    }
    val scope = rememberCoroutineScope()
    // Una sola lista sin repetidos para la rejilla Y las
    // claves de la barra: antes la rejilla deduplicaba y las
    // claves no, así que los índices podían no casar.
    val uniqueArtists = remember(artists) {
        artists.distinctBy { it.name }
    }
    val alphabetBar = rememberAlphabetBarState(showAlphabetBar)
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = 110.dp),
            modifier = Modifier
                .fillMaxSize()
                .animatedAlphabetEndInset(alphabetBar.progress),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(uniqueArtists, key = { it.name }) { artist ->
                MediaGridCard(
                    coverUri = localArtistMeta[
                        com.aural.player.data
                            .normalizedArtistName(artist.name)
                    ]?.photoUrl?.takeIf { it.isNotBlank() }
                        ?: customCovers[
                            artist.representativeSong.id
                        ]
                        ?: artist.representativeSong.albumArtUri,
                    title = artist.name,
                    subtitle = "${artist.songs.size} ${if (artist.songs.size == 1) "canción" else "canciones"}",
                    sharedCoverKey = "artist:" +
                        com.aural.player.data
                            .normalizedArtistName(artist.name),
                    onClick = { onOpen(artist.name) }
                )
            }
        }
        if (alphabetBar.mounted) {
            val artistNames = remember(uniqueArtists) {
                uniqueArtists.map { it.name }
            }
            AlphabetFastScroller(
                keys = artistNames,
                onJumpToIndex = { index -> scope.launch { gridState.scrollToItem(index) } },
                modifier = Modifier.fillMaxSize(),
                reversed = alphabetReversed,
                bottomInset = bottomInset,
                progress = alphabetBar.progress
            )
        }
    }
}

// --------------------------- Pestaña: Álbumes ---------------------------

@Composable
internal fun AlbumsTab(
    albums: List<com.aural.player.data.Album>,
    onOpen: (String) -> Unit,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState
,
    customCovers: Map<Long, String> = emptyMap(),
    // Foto propia del álbum (1.5.2) y apertura con su identidad
    // real (albumId), para que dos álbumes homónimos no se fundan
    // en el detalle ni compartan renombre o foto.
    albumCovers: Map<String, String> = emptyMap(),
    onOpenAlbum: ((String, Long) -> Unit)? = null,
    // Orden de Álbumes (1.5.2): la barra A-Z solo en título
    // o artista, con la clave del criterio y en el sentido
    // visible. Por defecto, lo de siempre.
    showAlphabetBar: Boolean = true,
    alphabetByArtist: Boolean = false,
    alphabetReversed: Boolean = false,
    bottomInset: Dp = 100.dp
) {
    if (albums.isEmpty()) {
        EmptyState("Busqué por todos lados y nada. Prueba con otro nombre 🔎", auriPose = AuriPose.NO_RESULTS); return
    }
    val scope = rememberCoroutineScope()
    // Una sola lista sin repetidos para la rejilla Y las
    // claves de la barra, para que los índices casen siempre.
    val uniqueAlbums = remember(albums) { albums.distinctBy { it.id } }
    val alphabetBar = rememberAlphabetBarState(showAlphabetBar)
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = 150.dp),
            modifier = Modifier
                .fillMaxSize()
                .animatedAlphabetEndInset(alphabetBar.progress),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(uniqueAlbums, key = { it.id }) { album ->
                MediaGridCard(
                    // La foto del álbum manda; sin ella, lo de siempre.
                    coverUri = album.songs.firstNotNullOfOrNull {
                        albumCovers[
                            com.aural.player.data.albumCoverKey(it)
                        ]
                    } ?: album.songs.firstOrNull()?.let {
                        customCovers[it.id] ?: it.albumArtUri
                    },
                    title = album.title,
                    subtitle = album.artist,
                    sharedCoverKey = "album:" +
                        (album.songs.firstOrNull()?.albumId
                            ?.toString() ?: album.title),
                    onClick = {
                        val albumId = album.songs.firstOrNull()?.albumId
                        if (onOpenAlbum != null && albumId != null) {
                            onOpenAlbum(album.title, albumId)
                        } else {
                            onOpen(album.title)
                        }
                    }
                )
            }
        }
        if (alphabetBar.mounted) {
            val albumKeys = remember(uniqueAlbums, alphabetByArtist) {
                uniqueAlbums.map {
                    if (alphabetByArtist) it.artist else it.title
                }
            }
            AlphabetFastScroller(
                keys = albumKeys,
                onJumpToIndex = { index -> scope.launch { gridState.scrollToItem(index) } },
                modifier = Modifier.fillMaxSize(),
                reversed = alphabetReversed,
                bottomInset = bottomInset,
                progress = alphabetBar.progress
            )
        }
    }
}

// --------------------------- Pestaña: Carpetas ---------------------------

/**
 * Carpetas en lista (no cuadrícula): tocar abre la lista de canciones
 * (como álbum/playlist), el ojo oculta la carpeta con confirmación.
 */
@Composable
internal fun FoldersTab(
    folders: List<com.aural.player.data.Folder>,
    onOpen: (com.aural.player.data.Folder) -> Unit,
    onHideFolder: (com.aural.player.data.Folder) -> Unit = {},
    onHideFolders: (List<com.aural.player.data.Folder>) -> Unit = {},
    listState: androidx.compose.foundation.lazy.LazyListState =
        androidx.compose.foundation.lazy.rememberLazyListState()
) {
    if (folders.isEmpty()) {
        EmptyState("Sin carpetas por aquí. Tu música vive en otro rincón 📁", auriPose = AuriPose.EMPTY_LIBRARY); return
    }
    var selectionMode by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(false)
    }
    val selectedPaths = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateListOf<String>()
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Text(
                    "${selectedPaths.size} seleccionadas",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium
                )
                TextButton(
                    enabled = selectedPaths.isNotEmpty(),
                    onClick = {
                        val chosen = folders.filter { it.path in selectedPaths }
                        selectionMode = false
                        selectedPaths.clear()
                        onHideFolders(chosen)
                    }
                ) { Text("Ocultar") }
                TextButton(onClick = {
                    selectionMode = false
                    selectedPaths.clear()
                }) { Text("Cancelar") }
            } else {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { selectionMode = true }) {
                    Text("Seleccionar varias")
                }
            }
        }
        androidx.compose.foundation.lazy.LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(folders.distinctBy { it.path }, key = { it.path }) { folder ->
                FolderRow(
                    folder = folder,
                    selectionMode = selectionMode,
                    selected = folder.path in selectedPaths,
                    onClick = {
                        if (selectionMode) {
                            if (folder.path in selectedPaths) {
                                selectedPaths.remove(folder.path)
                            } else {
                                selectedPaths.add(folder.path)
                            }
                        } else {
                            onOpen(folder)
                        }
                    },
                    onHide = { onHideFolder(folder) }
                )
            }
        }
    }
}

/** Fila de carpeta: icono, nombre, conteo y botón para ocultarla. */
@Composable
private fun FolderRow(
    folder: com.aural.player.data.Folder,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onHide: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AuralAuralIcon(
            imageVector = LucideIcons.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = folder.displayName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${folder.songs.size} ${if (folder.songs.size == 1) "canción" else "canciones"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selectionMode) {
            androidx.compose.material3.Checkbox(
                checked = selected,
                onCheckedChange = { onClick() }
            )
        } else {
            IconButton(onClick = onHide) {
                AuralAuralIcon(
                    imageVector = LucideIcons.EyeOff,
                    contentDescription = "Ocultar carpeta",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// --------------------------- Diálogo nueva playlist ---------------------------

@Composable
internal fun RenamePlaylistDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Renombrar playlist") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                enabled = name.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
internal fun NewPlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Crear playlist") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("Nombre") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name) }, enabled = name.isNotBlank()) {
                Text("Crear", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/** Diálogo para guardar la Playlist del día como permanente (nombre editable). */
@Composable
internal fun SaveDailyPlaylistDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf("Playlist del día") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Guardar como permanente") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text("Guardar", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

// --------------------------- Pestaña: Playlists ---------------------------

/**
 * Opciones únicas de una playlist local: la tarjeta (dropdown)
 * y el detalle (sheet ícono+texto) usan esta misma definición
 * para que nunca diverjan. Solo opciones reales.
 */
internal fun localPlaylistOptions(
    hasCover: Boolean,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onRemoveCover: () -> Unit
): List<DetailMenuOption> = listOf(
    DetailMenuOption("Renombrar", LucideIcons.Pencil, onClick = onRename),
    DetailMenuOption(
        "Eliminar", LucideIcons.Trash2,
        destructive = true, onClick = onDelete
    ),
    DetailMenuOption(
        "Exportar lista", LucideIcons.HardDriveDownload, onClick = onExport
    ),
    DetailMenuOption("Compartir", LucideIcons.Share2, onClick = onShare)
) + if (hasCover) {
    listOf(
        DetailMenuOption(
            "Quitar foto", LucideIcons.X, onClick = onRemoveCover
        )
    )
} else {
    emptyList()
}

/**
 * Opciones únicas de una playlist de YouTube guardada: la
 * tarjeta y el detalle comparten definición. «Abrir enlace»
 * solo si la URL es http de verdad; quitar foto solo si hay
 * foto local guardada (agregar foto no existe para guardadas:
 * su portada local es la descargada al guardar).
 */
internal fun savedPlaylistOptions(
    saved: com.aural.player.data.SavedOnlinePlaylist,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onRemoveCover: () -> Unit,
    onOpenLink: () -> Unit
): List<DetailMenuOption> = listOf(
    DetailMenuOption("Renombrar", LucideIcons.Pencil, onClick = onRename),
    DetailMenuOption(
        "Eliminar", LucideIcons.Trash2,
        destructive = true, onClick = onDelete
    ),
    DetailMenuOption(
        "Exportar lista", LucideIcons.HardDriveDownload, onClick = onExport
    ),
    DetailMenuOption("Compartir", LucideIcons.Share2, onClick = onShare)
) + if (saved.localThumbnailPath != null) {
    listOf(
        DetailMenuOption(
            "Quitar foto", LucideIcons.X, onClick = onRemoveCover
        )
    )
} else {
    emptyList()
} + if (saved.url.startsWith("http")) {
    listOf(
        DetailMenuOption(
            "Abrir enlace", LucideIcons.SquareArrowOutUpRight, onClick = onOpenLink
        )
    )
} else {
    emptyList()
}

/** Las mismas opciones en el dropdown de la tarjeta. */
@Composable
private fun PlaylistOptionsDropdownItems(
    options: List<DetailMenuOption>,
    onDismiss: () -> Unit
) {
    options.forEach { option ->
        DropdownMenuItem(
            text = { Text(option.label) },
            leadingIcon = { AuralIcon(option.icon, null) },
            onClick = { onDismiss(); option.onClick() }
        )
    }
}

/** Menú de tarjeta de playlist local (dropdown). */
@Composable
internal fun LocalPlaylistMenuItems(
    hasCover: Boolean,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onRemoveCover: () -> Unit,
    onDismiss: () -> Unit
) {
    PlaylistOptionsDropdownItems(
        options = localPlaylistOptions(
            hasCover = hasCover,
            onRename = onRename,
            onDelete = onDelete,
            onExport = onExport,
            onShare = onShare,
            onRemoveCover = onRemoveCover
        ),
        onDismiss = onDismiss
    )
}

/** Menú de tarjeta de playlist guardada (dropdown). */
@Composable
internal fun SavedPlaylistMenuItems(
    saved: com.aural.player.data.SavedOnlinePlaylist,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onRemoveCover: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    PlaylistOptionsDropdownItems(
        options = savedPlaylistOptions(
            saved = saved,
            onRename = onRename,
            onDelete = onDelete,
            onExport = onExport,
            onShare = onShare,
            onRemoveCover = onRemoveCover,
            onOpenLink = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(saved.url)
                        )
                    )
                }.onFailure {
                    android.widget.Toast.makeText(
                        context,
                        "No se pudo abrir el enlace",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        ),
        onDismiss = onDismiss
    )
}

@Composable
internal fun PlaylistsTab(
    playlists: List<Playlist>,
    songCount: (Playlist) -> Int,
    onCreate: () -> Unit,
    onOpen: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onRename: (Playlist) -> Unit,
    onDelete: (Playlist) -> Unit,
    onExport: (Playlist) -> Unit,
    onShare: (Playlist) -> Unit = {},
    onImport: () -> Unit,
    hasFavorites: Boolean,
    onOpenFavorites: () -> Unit,
    downloadsCount: Int,
    onOpenDownloads: () -> Unit,
    dailySongCount: Int,
    dailyCoverUri: String?,
    onOpenDaily: () -> Unit,
    onPlayDaily: () -> Unit,
    onSaveDailyPermanent: () -> Unit,
    recentSongCount: Int,
    recentCoverUri: String?,
    onOpenRecent: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    playlistCovers: Map<String, String>,
    firstSongCover: (Playlist) -> String?,
    onRemoveCover: (Playlist) -> Unit,
    showFixedEntries: Boolean = true,
    savedOnlinePlaylists: List<com.aural.player.data.SavedOnlinePlaylist> = emptyList(),
    onOpenSavedOnlinePlaylist: (com.aural.player.data.SavedOnlinePlaylist) -> Unit = {},
    onPlaySavedOnlinePlaylist: (com.aural.player.data.SavedOnlinePlaylist) -> Unit = {},
    onRemoveSavedOnlinePlaylist: (com.aural.player.data.SavedOnlinePlaylist) -> Unit = {},
    onRenameSavedOnlinePlaylist: (com.aural.player.data.SavedOnlinePlaylist) -> Unit = {},
    onExportSavedOnlinePlaylist: (com.aural.player.data.SavedOnlinePlaylist) -> Unit = {},
    onShareSavedOnlinePlaylist: (com.aural.player.data.SavedOnlinePlaylist) -> Unit = {},
    onRemoveSavedOnlinePlaylistCover: (com.aural.player.data.SavedOnlinePlaylist) -> Unit = {}
) {
    LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
        item {
            Text(
                text = "Tuyas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
            )
        }
        if (showFixedEntries) {
        // Entrada fija de Favoritos
        item {
            val favInteraction = remember { MutableInteractionSource() }
            val favPressed by favInteraction.collectIsPressedAsState()
            val favScale by animateFloatAsState(
                targetValue = if (favPressed) 0.98f else 1f,
                label = "fav_press"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(favScale)
                    .clickable(
                        interactionSource = favInteraction,
                        indication = androidx.compose.foundation.LocalIndication.current
                    ) { onOpenFavorites() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(uri = null, size = 48.dp, sharedCoverKey = "playlist:" + com.aural.player.ui.screens.FAVORITES_ID)
                Spacer(Modifier.height(0.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text("Favoritas", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (hasFavorites) "Tu selección" else "Toca el ♡ en tus canciones",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpenFavorites) {
                    AuralIcon(LucideIcons.HeartFilled, "Abrir favoritas",
                        tint = MaterialTheme.colorScheme.error)
                }
            }
        }
        // Entrada fija de Descargas
        item {
            val dlInteraction = remember { MutableInteractionSource() }
            val dlPressed by dlInteraction.collectIsPressedAsState()
            val dlScale by animateFloatAsState(
                targetValue = if (dlPressed) 0.98f else 1f,
                label = "dl_press"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(dlScale)
                    .clickable(
                        interactionSource = dlInteraction,
                        indication = androidx.compose.foundation.LocalIndication.current
                    ) { onOpenDownloads() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(uri = null, size = 48.dp)
                Spacer(Modifier.height(0.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text("Descargas", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (downloadsCount > 0) "$downloadsCount ${if (downloadsCount == 1) "canción" else "canciones"}"
                        else "Tus canciones de YouTube",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpenDownloads) {
                    AuralIcon(LucideIcons.Download, "Abrir descargas",
                        tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        // Entrada fija de Agregadas recientemente (v1.0.9): va ANTES de la
        // Playlist del día; su icono de la derecha es un reloj (lista
        // basada en tiempo) que abre la lista, como el corazón de
        // Favoritas y el icono de Descargas.
        item {
            val recentInteraction = remember { MutableInteractionSource() }
            val recentPressed by recentInteraction.collectIsPressedAsState()
            val recentScale by animateFloatAsState(
                targetValue = if (recentPressed) 0.98f else 1f,
                label = "recent_press"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(recentScale)
                    .clickable(
                        interactionSource = recentInteraction,
                        indication = androidx.compose.foundation.LocalIndication.current
                    ) { onOpenRecent() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(uri = recentCoverUri, size = 48.dp, sharedCoverKey = "playlist:" + com.aural.player.ui.screens.RECENTLY_ADDED_ID)
                Spacer(Modifier.height(0.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text("Agregadas recientemente", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (recentSongCount > 0)
                            "$recentSongCount ${if (recentSongCount == 1) "canción nueva" else "canciones nuevas"}"
                        else "Todavía no hay canciones",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpenRecent) {
                    AuralIcon(LucideIcons.Clock, "Abrir",
                        tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        // Entrada fija de Playlist del día (UNA sola instancia; rota a diario)
        item {
            val dailyInteraction = remember { MutableInteractionSource() }
            val dailyPressed by dailyInteraction.collectIsPressedAsState()
            val dailyScale by animateFloatAsState(
                targetValue = if (dailyPressed) 0.98f else 1f,
                label = "daily_press"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(dailyScale)
                    .clickable(
                        interactionSource = dailyInteraction,
                        indication = androidx.compose.foundation.LocalIndication.current
                    ) { onOpenDaily() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(uri = dailyCoverUri, size = 48.dp, sharedCoverKey = "playlist:" + com.aural.player.ui.screens.DAILY_PLAYLIST_ID)
                Spacer(Modifier.height(0.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text("Playlist del día", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (dailySongCount > 0)
                            "$dailySongCount ${if (dailySongCount == 1) "canción aleatoria" else "canciones aleatorias"} · se renueva cada día"
                        else "Todavía sin canciones para hoy",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Sin canciones no hay play que valga: el
                // botón desaparece en vez de quedarse mudo.
                if (dailySongCount > 0) {
                    IconButton(onClick = onPlayDaily) {
                        AuralIcon(AuralIcons.Play, "Reproducir",
                            tint = MaterialTheme.colorScheme.primary)
                    }
                }
                var showDailyMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { showDailyMenu = true }) {
                        AuralIcon(LucideIcons.EllipsisVertical, "Opciones")
                    }
                    DropdownMenu(
                        expanded = showDailyMenu,
                        onDismissRequest = { showDailyMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Guardar como permanente") },
                            onClick = {
                                showDailyMenu = false
                                onSaveDailyPermanent()
                            }
                        )
                    }
                }
            }
        }
        // Botones crear / importar playlist
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuralAuralIcon(
                    LucideIcons.Plus,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(0.dp))
                TextButton(onClick = onCreate, modifier = Modifier.padding(start = 8.dp)) {
                    Text("Crear playlist", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onImport) {
                    Text("Importar playlist", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        }
        // Playlists online guardadas como referencia (grupo
        // «De YouTube»): viven aquí, se abren en Aural y su
        // enlace se puede abrir fuera.
        if (savedOnlinePlaylists.isNotEmpty()) {
            item {
                Text(
                    text = "De YouTube",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(
                        start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp
                    )
                )
            }
            items(
                savedOnlinePlaylists.distinctBy { it.url },
                key = { "yt-" + it.url }
            ) { saved ->
                // Mismo tratamiento que una playlist local: misma
                // fila, misma presión, mismo conteo.
                val rowInteraction = remember { MutableInteractionSource() }
                val rowPressed by rowInteraction.collectIsPressedAsState()
                val rowScale by animateFloatAsState(
                    targetValue = if (rowPressed) 0.98f else 1f,
                    label = "saved_playlist_press"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(rowScale)
                        .clickable(
                            interactionSource = rowInteraction,
                            indication = androidx.compose.foundation.LocalIndication.current
                        ) { onOpenSavedOnlinePlaylist(saved) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                                uri = saved.coverUri(),
                                size = 48.dp,
                                largeUri = saved.coverLargeUri(),
                                entityKey = "collection:PLAYLIST:${saved.url}"
                            )
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
                    ) {
                        Text(
                            saved.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${saved.songs.size} ${if (saved.songs.size == 1) "canción" else "canciones"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onPlaySavedOnlinePlaylist(saved) }) {
                        AuralAuralIcon(
                            AuralIcons.Play, "Reproducir",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    var showSavedMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { showSavedMenu = true }) {
                            AuralIcon(LucideIcons.EllipsisVertical, "Opciones")
                        }
                        DropdownMenu(
                            expanded = showSavedMenu,
                            onDismissRequest = { showSavedMenu = false }
                        ) {
                            SavedPlaylistMenuItems(
                                saved = saved,
                                onRename = { onRenameSavedOnlinePlaylist(saved) },
                                onDelete = { onRemoveSavedOnlinePlaylist(saved) },
                                onExport = { onExportSavedOnlinePlaylist(saved) },
                                onShare = { onShareSavedOnlinePlaylist(saved) },
                                onRemoveCover = { onRemoveSavedOnlinePlaylistCover(saved) },
                                onDismiss = { showSavedMenu = false }
                            )
                        }
                    }
                }
            }
        }
        // Las locales con su propio cartel: sin él quedaban
        // visualmente bajo el «De YouTube» de arriba.
        if (savedOnlinePlaylists.isNotEmpty() || playlists.isNotEmpty()) {
            item {
                Text(
                    text = "Tus playlists",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(
                        start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp
                    )
                )
            }
        }
        if (playlists.isEmpty()) {
            item {
                EmptyState(
                    "Aún no has creado playlists. La primera siempre es la buena 😎",
                    auriPose = AuriPose.EMPTY_PLAYLIST
                )
            }
        } else {
            items(playlists.filter { it.name != "Descargas" }.distinctBy { it.id }, key = { it.id }) { pl ->
                val rowInteraction = remember { MutableInteractionSource() }
                val rowPressed by rowInteraction.collectIsPressedAsState()
                val rowScale by animateFloatAsState(
                    targetValue = if (rowPressed) 0.98f else 1f,
                    label = "playlist_press"
                )
                // El conteo se calcula una sola vez por fila (no en cada Text).
                val count = songCount(pl)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(rowScale)
                        .clickable(
                            interactionSource = rowInteraction,
                            indication = androidx.compose.foundation.LocalIndication.current
                        ) { onOpen(pl) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(uri = playlistCovers[pl.id] ?: firstSongCover(pl), size = 48.dp, sharedCoverKey = "playlist:" + pl.id)
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
                    ) {
                        Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text(
                            "$count ${if (count == 1) "canción" else "canciones"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onPlayPlaylist(pl) }) {
                        AuralIcon(AuralIcons.Play, "Reproducir",
                            tint = MaterialTheme.colorScheme.primary)
                    }
                    var showMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            AuralIcon(LucideIcons.EllipsisVertical, "Opciones")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            LocalPlaylistMenuItems(
                                hasCover = playlistCovers.containsKey(pl.id),
                                onRename = { onRename(pl) },
                                onDelete = { onDelete(pl) },
                                onExport = { onExport(pl) },
                                onShare = { onShare(pl) },
                                onRemoveCover = { onRemoveCover(pl) },
                                onDismiss = { showMenu = false }
                            )
                        }
                    }
                }
            }
        }
    }
}


// --------------------------- Emisoras y Podcasts ---------------------------

/** Estado guía de una colección vacía: Auri adaptativo
 *  + globo + botón a buscar, completo sin scroll. */
@Composable
internal fun CollectionGuideEmptyState(
    text: String,
    onSearch: () -> Unit,
    auriPose: AuriPose = AuriPose.BASE
) {
    AuriEmptyContent(
        pose = auriPose,
        bubble = text,
        modifier = Modifier.fillMaxSize(),
        button = {
            Button(onClick = onSearch) {
                Text("Buscar")
            }
        }
    )
}

/** Fila del molde Playlists: miniatura cuadrada, nombre,
 *  subtítulo, ▶ y ⋮. El toque en la fila puede abrir el
 *  detalle; el ▶ siempre reproduce. */
@Composable
internal fun CollectionRow(
    title: String,
    subtitle: String,
    coverUri: String?,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    showMenu: Boolean = true,
    showPlayButton: Boolean = true,
    onClick: () -> Unit = onPlay,
    menuLabel: String = "Quitar",
    onMenuAction: () -> Unit = onRemove
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(uri = coverUri, size = 48.dp)
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showPlayButton) {
            IconButton(onClick = onPlay) {
                AuralAuralIcon(
                    AuralIcons.Play, "Reproducir",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (showMenu) Box {
            IconButton(onClick = { menuOpen = true }) {
                AuralIcon(LucideIcons.EllipsisVertical, "Opciones")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(menuLabel) },
                    onClick = {
                        menuOpen = false
                        onMenuAction()
                    }
                )
            }
        }
    }
}

/**
 * Vista general de Emisoras: las de Aural arriba al
 * entrar y moviéndose con la lista al hacer scroll
 * (primer item, como en Inicio), y debajo solo las
 * guardadas por el usuario. Sin guardadas, el estado
 * guía va debajo de las de Aural, nunca en su lugar.
 */
@Composable
internal fun RadioTab(
    stations: List<RadioStation>,
    onPlay: (RadioStation) -> Unit,
    onRemove: (RadioStation) -> Unit,
    onSearch: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpenDetail: (RadioStation) -> Unit = onPlay,
    headerContent: @Composable () -> Unit = {},
    auriRadioSeen: Boolean = true,
    onAuriRadioSeen: () -> Unit = {}
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item(key = "aural_stations") { headerContent() }
        if (!auriRadioSeen) {
            item(key = "auri_radio_hint") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            MaterialTheme.colorScheme.primaryContainer
                                .copy(alpha = 0.55f)
                        )
                        .clickable { onAuriRadioSeen() }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuriImage(
                        pose = AuriPose.EMPTY_RADIO,
                        modifier = Modifier.size(56.dp),
                        float = false
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Soy Aurelio 📻 Radio de Cuba y del " +
                            "mundo, en vivo. Toca una emisora " +
                            "y a escuchar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        if (stations.isEmpty()) {
            item(key = "radio_empty") {
                Box(Modifier.fillParentMaxHeight(0.55f)) {
                    CollectionGuideEmptyState(
                        text = "Aquí van tus emisoras. Busca una y agrégala, yo pongo la antena 📻",
                        onSearch = onSearch,
                        auriPose = AuriPose.EMPTY_RADIO
                    )
                }
            }
        } else {
            item(key = "radio_tuyas") {
                Text(
                    text = "Tuyas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                )
            }
            items(stations.distinctBy { it.id }, key = { it.id }) { station ->
                CollectionRow(
                    title = station.name,
                    subtitle = radioSubtitle(station),
                    coverUri = station.logoUrl,
                    onPlay = { onPlay(station) },
                    onRemove = { onRemove(station) },
                    onClick = { onOpenDetail(station) },
                    menuLabel = "Quitar de mis Emisoras"
                )
            }
        }
    }
}

/** Vista general de Podcasts: solo los guardados por el usuario. */
@Composable
internal fun PodcastsTab(
    shows: List<PodcastShow>,
    progress: Map<String, PodcastProgress>,
    onPlay: (PodcastShow) -> Unit,
    onRemove: (PodcastShow) -> Unit,
    onSearch: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpenDetail: (PodcastShow) -> Unit = onPlay,
    onOpenContinue: () -> Unit = {}
) {
    if (shows.isEmpty()) {
        CollectionGuideEmptyState(
            text = "Aquí van tus podcasts. Busca uno y agrégalo, yo guardo el punto 🎙️",
            onSearch = onSearch,
            auriPose = AuriPose.EMPTY_PODCAST
        )
        return
    }
    val inProgressCount = progress.values.count { !it.listened && it.positionMs > 0L }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        if (inProgressCount > 0) {
            item {
                CollectionRow(
                    title = "Sigue escuchando",
                    subtitle = "$inProgressCount ${if (inProgressCount == 1) "episodio" else "episodios"} a medias",
                    coverUri = null,
                    onPlay = onOpenContinue,
                    onRemove = {},
                    showMenu = false,
                    showPlayButton = false,
                    onClick = onOpenContinue
                )
            }
        }
        item {
            Text(
                text = "Tuyos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
            )
        }
        items(shows.distinctBy { it.feedUrl }, key = { it.feedUrl }) { show ->
            CollectionRow(
                title = show.title,
                subtitle = show.author.ifBlank { "Podcast" },
                coverUri = show.coverUri(),
                onPlay = { onPlay(show) },
                onRemove = { onRemove(show) },
                onClick = { onOpenDetail(show) },
                menuLabel = "Quitar de mis Podcasts"
            )
        }
    }
}

private fun radioSubtitle(station: RadioStation): String {
    val parts = mutableListOf<String>()
    if (station.country.isNotBlank()) parts += station.country
    if (station.genre.isNotBlank()) parts += station.genre
    if (station.bitrateKbps > 0) parts += "${station.bitrateKbps} kbps"
    return parts.joinToString(" · ").ifBlank { "En vivo" }
}

/**
 * Resultados de búsqueda de emisoras (Radio Browser),
 * con las de Aural como primer item de la misma lista:
 * arriba al entrar, fuera de pantalla al scrollear.
 * Carga, vacío y sin conexión van debajo de ellas en
 * la misma lista, sin taparlas ni perderlas.
 */
@Composable
internal fun RadioSearchTab(
    stations: List<RadioStation>,
    savedIds: Set<String>,
    searching: Boolean,
    pending: Boolean,
    hasInternet: Boolean,
    onPlay: (RadioStation) -> Unit,
    onToggleSaved: (RadioStation) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    headerContent: @Composable () -> Unit = {},
    pageState: com.aural.player.youtube.OnlinePageState? = null,
    onLoadMore: () -> Unit = {},
    searchError: Boolean = false,
    onRetry: (() -> Unit)? = null
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item(key = "aural_stations") { headerContent() }
        when {
            !hasInternet -> item(key = "radio_offline") {
                Box(Modifier.fillParentMaxHeight(0.55f)) {
                    OnlineEmptyState(
                        title = "Sin conexión",
                        note = "Se cayó la conexión, no la música. Tu guardada sigue sonando 🎧",
                        auriPose = AuriPose.OFFLINE,
                        onRetry = onRetry
                    )
                }
            }
            (searching || pending) && stations.isEmpty() ->
                item(key = "radio_skeleton") {
                    RadioSkeletonRows()
                }
            searchError && stations.isEmpty() &&
                onRetry != null -> item(key = "radio_error") {
                Box(Modifier.fillParentMaxHeight(0.55f)) {
                    OnlineErrorState(onRetry)
                }
            }
            stations.isEmpty() -> item(key = "radio_empty") {
                Box(Modifier.fillParentMaxHeight(0.55f)) {
                    OnlineEmptyState(
                        note = "Prueba con otro nombre, país o género.",
                        onRetry = onRetry
                    )
                }
            }
            else -> items(
                stations.distinctBy { it.id },
                key = { it.id }
            ) { station ->
                val saved = station.id in savedIds
                CollectionRow(
                    title = station.name,
                    subtitle = radioSubtitle(station),
                    coverUri = station.logoUrl,
                    onPlay = { onPlay(station) },
                    onRemove = { onToggleSaved(station) },
                    menuLabel = if (saved) "Quitar de mis Emisoras"
                    else "Agregar a mis Emisoras",
                    onMenuAction = { onToggleSaved(station) }
                )
            }
        }
        if (stations.isNotEmpty()) {
            item(key = "load_more_radio") {
                OnlineLoadMoreFooter(pageState, onLoadMore)
            }
        }
    }
}

/** Esqueleto de emisoras dentro de la lista (el
 *  shimmer solo corre mientras se ve). */
@Composable
private fun RadioSkeletonRows() {
    val brush = shimmerBrush()
    Column {
        repeat(8) { SearchSkeletonRow(brush) }
    }
}

/** Resultados de búsqueda de podcasts (directorio). */
@Composable
internal fun PodcastSearchTab(
    shows: List<PodcastShow>,
    savedFeedUrls: Set<String>,
    searching: Boolean,
    pending: Boolean,
    hasInternet: Boolean,
    onOpen: (PodcastShow) -> Unit,
    onPlay: (PodcastShow) -> Unit,
    onToggleSaved: (PodcastShow) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    pageState: com.aural.player.youtube.OnlinePageState? = null,
    onLoadMore: () -> Unit = {},
    searchError: Boolean = false,
    onRetry: (() -> Unit)? = null
) {
    if (!hasInternet) {
        OnlineEmptyState(
            title = "Sin conexión",
            note = "Se cayó la conexión, no la música. Tu guardada sigue sonando 🎧",
            auriPose = AuriPose.OFFLINE,
            onRetry = onRetry
        )
    } else if ((searching || pending) && shows.isEmpty()) {
        OnlineSkeletonList()
    } else if (searchError && shows.isEmpty() &&
        onRetry != null
    ) {
        OnlineErrorState(onRetry)
    } else if (shows.isEmpty()) {
        OnlineEmptyState(
            note = "Prueba con otro título o autor.",
            onRetry = onRetry
        )
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            items(shows.distinctBy { it.feedUrl }, key = { it.feedUrl }) { show ->
                val saved = show.feedUrl in savedFeedUrls
                CollectionRow(
                    title = show.title,
                    subtitle = show.author.ifBlank { "Podcast" },
                    coverUri = show.coverUri(),
                    onPlay = { onPlay(show) },
                    onRemove = { onToggleSaved(show) },
                    onClick = { onOpen(show) },
                    menuLabel = if (saved) "Quitar de mis Podcasts"
                    else "Agregar a mis Podcasts",
                    onMenuAction = { onToggleSaved(show) }
                )
            }
            item(key = "load_more_podcasts") {
                OnlineLoadMoreFooter(pageState, onLoadMore)
            }
        }
    }
}

/** Cabecera hero de las fichas de emisora y podcast. */
@Composable
private fun CollectionDetailHeader(
    coverUri: String?,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    menuLabel: String,
    onMenuAction: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val statusBarTop = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding()
    // Molde perfil, como artista/álbum/playlist: portada
    // grande que se funde en el fondo del tema, sin
    // tarjeta ni caja dura.
    Column(
        Modifier.background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            if (!coverUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(coverUri),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    AuralAuralIcon(
                        LucideIcons.Music,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        modifier = Modifier.size(96.dp)
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.45f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.background
                                    .copy(alpha = 0.55f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = statusBarTop + 4.dp, start = 8.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    AuralAuralIcon(
                        LucideIcons.ArrowLeft,
                        "Volver",
                        tint = Color.White
                    )
                }
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        AuralAuralIcon(
                            LucideIcons.EllipsisVertical,
                            "Opciones",
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(menuLabel) },
                            onClick = {
                                menuOpen = false
                                onMenuAction()
                            }
                        )
                    }
                }
            }
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayMedium
                        .copy(
                            fontSize = 44.sp,
                            lineHeight = 48.sp
                        ),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Ficha de emisora: hero sin lista, con «Sonando ahora». */
@Composable
internal fun RadioStationDetailScreen(
    station: RadioStation,
    saved: Boolean,
    nowPlaying: String?,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onToggleSaved: () -> Unit,
    versions: List<RadioStation> = emptyList(),
    onSelectVersion: (RadioStation) -> Unit = {}
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        CollectionDetailHeader(
            coverUri = station.logoUrl,
            title = station.name,
            subtitle = radioSubtitle(station),
            onBack = onBack,
            menuLabel = if (saved) "Quitar de mis Emisoras"
            else "Agregar a mis Emisoras",
            onMenuAction = onToggleSaved
        )
        // Play a la izquierda, acción a la derecha,
        // como el resto del molde perfil.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onPlay,
                modifier = Modifier
                    .size(58.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            ) {
                AuralAuralIcon(
                    AuralIcons.Play,
                    "Reproducir",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = onToggleSaved) {
                Text(if (saved) "Agregada" else "Agregar")
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "Sonando ahora",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = nowPlaying?.takeIf { it.isNotBlank() } ?: "En vivo",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (versions.size > 1) {
            Spacer(Modifier.height(24.dp))
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Versiones",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "La misma emisora en otra calidad. La elegida se guarda en tu colección.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            versions.forEach { version ->
                val selected = version.id == station.id ||
                    version.streamUrl == station.streamUrl
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectVersion(version) }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (version.bitrateKbps > 0) {
                                "${version.bitrateKbps} kbps"
                            } else {
                                "Calidad no indicada"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = listOf(version.codec, version.country, version.genre)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (selected) {
                        Text(
                            text = "Elegida",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

private fun formatPodcastDate(publishedMs: Long): String {
    if (publishedMs <= 0L) return ""
    return try {
        java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("es"))
            .format(java.util.Date(publishedMs))
    } catch (e: Exception) {
        ""
    }
}

/** Ficha de podcast: hero, acciones y lista de episodios. */
@Composable
internal fun PodcastDetailScreen(
    show: PodcastShow,
    episodes: List<PodcastEpisode>,
    loading: Boolean,
    progress: Map<String, PodcastProgress>,
    saved: Boolean,
    onBack: () -> Unit,
    onPlayShow: () -> Unit,
    onPlayEpisode: (PodcastEpisode) -> Unit,
    onToggleSaved: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    downloads: Map<String, PodcastDownload> = emptyMap(),
    downloadProgress: Map<String, Float> = emptyMap(),
    onDownloadEpisode: (PodcastEpisode) -> Unit = {},
    onDeleteDownload: (PodcastEpisode) -> Unit = {}
) {
    val subtitle = listOf(
        show.author,
        if (loading) "Cargando episodios…"
        else "${episodes.size} ${if (episodes.size == 1) "episodio" else "episodios"}"
    ).filter { it.isNotBlank() }.joinToString(" · ")
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Column {
            CollectionDetailHeader(
                coverUri = show.coverUri(),
                title = show.title,
                subtitle = subtitle,
                onBack = onBack,
                menuLabel = if (saved) "Quitar de mis Podcasts"
                else "Agregar a mis Podcasts",
                onMenuAction = onToggleSaved
            )
            // Play a la izquierda, acción a la derecha,
            // como el resto del molde perfil. Sin
            // aleatorio inventado: un podcast se oye en
            // orden y su acción real es Agregar.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onPlayShow,
                    modifier = Modifier
                        .size(58.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    AuralAuralIcon(
                        AuralIcons.Play,
                        "Reproducir",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = onToggleSaved) {
                    Text(if (saved) "Agregado" else "Agregar")
                }
            }
            }
        }
        if (loading && episodes.isEmpty()) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AuralLoadingIndicator(
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else if (episodes.isEmpty()) {
            item {
                Text(
                    text = "Sin episodios disponibles",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
        }
        items(
            episodes.distinctBy {
                PodcastEpisode.progressKey(show.feedUrl, it.guid)
            },
            key = { PodcastEpisode.progressKey(show.feedUrl, it.guid) }
        ) { episode ->
            val episodeKey = PodcastEpisode.progressKey(show.feedUrl, episode.guid)
            val savedProgress = progress[episodeKey]
            val downloaded = downloads.containsKey(episodeKey)
            val downloadingProgress = downloadProgress[episodeKey]
            val metaParts = mutableListOf<String>()
            formatPodcastDate(episode.publishedMs)
                .takeIf { it.isNotBlank() }?.let { metaParts += it }
            if (episode.durationMs > 0L) {
                metaParts += formatDuration(episode.durationMs)
            }
            when {
                savedProgress?.listened == true -> metaParts += "Escuchado"
                savedProgress != null && savedProgress.positionMs > 0L ->
                    metaParts += "Vas en ${formatDuration(savedProgress.positionMs)}"
            }
            when {
                downloadingProgress != null ->
                    metaParts += "Descargando ${(downloadingProgress * 100).toInt()}%"
                downloaded -> metaParts += "Descargado"
            }
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayEpisode(episode) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                        uri = show.coverUri(),
                        size = 48.dp
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
                    ) {
                        Text(
                            episode.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            metaParts.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onPlayEpisode(episode) }) {
                        AuralAuralIcon(
                            AuralIcons.Play,
                            "Reproducir episodio",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    var episodeMenuOpen by remember(episodeKey) {
                        mutableStateOf(false)
                    }
                    Box {
                        IconButton(onClick = { episodeMenuOpen = true }) {
                            AuralIcon(LucideIcons.EllipsisVertical, "Opciones del episodio")
                        }
                        DropdownMenu(
                            expanded = episodeMenuOpen,
                            onDismissRequest = { episodeMenuOpen = false }
                        ) {
                            when {
                                downloadingProgress != null -> DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Descargando ${(downloadingProgress * 100).toInt()}%"
                                        )
                                    },
                                    onClick = { episodeMenuOpen = false },
                                    enabled = false
                                )
                                downloaded -> DropdownMenuItem(
                                    text = { Text("Eliminar descarga") },
                                    onClick = {
                                        episodeMenuOpen = false
                                        onDeleteDownload(episode)
                                    }
                                )
                                else -> DropdownMenuItem(
                                    text = { Text("Descargar") },
                                    onClick = {
                                        episodeMenuOpen = false
                                        onDownloadEpisode(episode)
                                    }
                                )
                            }
                        }
                    }
                }
                if (savedProgress != null &&
                    !savedProgress.listened &&
                    savedProgress.positionMs > 0L &&
                    episode.durationMs > 0L
                ) {
                    LinearProgressIndicator(
                        progress = {
                            (savedProgress.positionMs.toFloat() /
                                episode.durationMs.toFloat()).coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(3.dp)
                    )
                }
            }
        }
    }
}

/** Detalle de «Sigue escuchando»: todos los episodios
 *  empezados, del más reciente al más viejo. */
@Composable
internal fun PodcastContinueScreen(
    items: List<PodcastContinueItem>,
    loading: Boolean,
    onBack: () -> Unit,
    onPlayEpisode: (PodcastShow, PodcastEpisode) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState
) {
    // Filtro por programa: Todos o un podcast concreto.
    var selectedFeedUrl by remember { mutableStateOf<String?>(null) }
    val shows = remember(items) {
        items.map { it.show }.distinctBy { it.feedUrl }
            .sortedBy { it.title.lowercase() }
    }
    val effectiveFeedUrl = selectedFeedUrl
        ?.takeIf { url -> shows.any { it.feedUrl == url } }
    val visibleItems = if (effectiveFeedUrl == null) {
        items
    } else {
        items.filter { it.show.feedUrl == effectiveFeedUrl }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 8.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    AuralIcon(LucideIcons.ArrowLeft, "Volver")
                }
                Text(
                    text = "Sigue escuchando",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (shows.size > 1) {
            item {
                // Filtro por programa con highlight que se
                // desliza a la pill pulsada.
                val filterScroll = rememberScrollState()
                val selectedFilter = shows.indexOfFirst {
                    it.feedUrl == effectiveFeedUrl
                } + 1
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(filterScroll)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    AuralSlidingPills(
                        labels = listOf("Todos") +
                            shows.map { it.title },
                        selectedIndex = selectedFilter,
                        onSelect = { index ->
                            selectedFeedUrl = if (index == 0) {
                                null
                            } else {
                                shows[index - 1].feedUrl
                            }
                        },
                        trackColor = MaterialTheme.colorScheme
                            .surfaceContainerHigh,
                        horizontalPadding = 14.dp,
                        verticalPadding = 8.dp,
                        textStyle = MaterialTheme.typography
                            .titleSmall,
                        boldSelectedOnly = true,
                        scrollState = filterScroll,
                        autoScrollTo = selectedFilter
                    )
                }
            }
        }
        if (loading && items.isEmpty()) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AuralLoadingIndicator(
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else if (visibleItems.isEmpty()) {
            item {
                Text(
                    text = "No tienes episodios a medias",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
        }
        items(
            visibleItems.distinctBy {
                PodcastEpisode.progressKey(it.show.feedUrl, it.episode.guid)
            },
            key = {
                PodcastEpisode.progressKey(it.show.feedUrl, it.episode.guid)
            }
        ) { item ->
            val episode = item.episode
            val progress = item.progress
            val remainingMs = if (episode.durationMs > 0L) {
                (episode.durationMs - progress.positionMs).coerceAtLeast(0L)
            } else {
                0L
            }
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayEpisode(item.show, episode) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                        uri = item.show.coverUri(),
                        size = 48.dp
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
                    ) {
                        Text(
                            item.show.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            episode.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (episode.durationMs > 0L) {
                                "Quedan ${formatDuration(remainingMs)}"
                            } else {
                                "Vas en ${formatDuration(progress.positionMs)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onPlayEpisode(item.show, episode) }) {
                        AuralAuralIcon(
                            AuralIcons.Play,
                            "Reanudar episodio",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (episode.durationMs > 0L) {
                    LinearProgressIndicator(
                        progress = {
                            (progress.positionMs.toFloat() /
                                episode.durationMs.toFloat()).coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(3.dp)
                    )
                }
            }
        }
    }
}
