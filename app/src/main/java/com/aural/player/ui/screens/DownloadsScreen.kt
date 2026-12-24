// Pantalla de Descargas — diseño premium
package com.aural.player.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import com.aural.player.ui.components.AuriImage
import com.aural.player.ui.components.MorphDownloadButton
import com.aural.player.ui.components.AuriPose
import com.aural.player.ui.components.AuriEmptyContent
import com.aural.player.shared.AuralLoadingIndicator
import kotlin.math.roundToInt
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.aural.player.youtube.YTResult
import com.aural.player.ui.components.AuralSlidingPills
import com.aural.player.youtube.YouTubeManager
import com.aural.player.shared.LucideIcons
import com.aural.player.shared.AuralIcons
import com.aural.player.shared.AuralIcon

// Sin rojo YouTube hardcodeado (pasada 2 Unslop): cabecera, botón,
// pills, progreso y vacío usan primary/onPrimary del tema.

/** Descarga terminada para la subpestaña Completadas:
 *  canciones y podcasts en una sola lista por fecha. */
private data class CompletedDownloadTile(
    val key: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val timestampMs: Long,
    val songId: Long = 0L,
    val songUri: String? = null,
    // Podcast completado: programa/episodio reconstruidos
    // de lo guardado para poder reproducirlo al tocarlo,
    // igual que una canción completada.
    val podcastShow: com.aural.player.data.PodcastShow? = null,
    val podcastEpisode: com.aural.player.data.PodcastEpisode? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    youTubeManager: YouTubeManager,
    viewModel: com.aural.player.AuralViewModel? = null,
    onDownloadComplete: (String?, Long, YTResult, Boolean) -> Unit = { _, _, _, _ -> },
    listState: androidx.compose.foundation.lazy.LazyListState =
        androidx.compose.foundation.lazy.rememberLazyListState(),
    requestedTab: Int = -1,
    modifier: Modifier = Modifier
) {
    // Trabajos de colección guardados: reaparecen como
    // interrumpidos al abrir la app.
    LaunchedEffect(youTubeManager) {
        youTubeManager.refreshCollectionJobs()
        // Descargas reanudadas al abrir la app y terminadas
        // sin pantalla: entran en la biblioteca ahora.
        youTubeManager.drainPendingDownloadCompletions()
            .forEach { done ->
                youTubeManager.markDownloaded(
                    done.result.videoId, done.fileName
                )
                onDownloadComplete(
                    done.fileName, done.mediaId, done.result,
                    done.tagsEmbedded
                )
            }
        // Colecciones que el proceso dejó en curso: se
        // reanudan solas. Las canceladas por Dahel esperan
        // su Reanudar manual.
        youTubeManager.collectionDownloads.value.values
            .filter { it.autoResume && it.interrupted }
            .forEach { collection ->
                viewModel?.resumeCollectionDownload(
                    youTubeManager, collection.key
                )
            }
    }
    var pendingDownload by remember { mutableStateOf<YTResult?>(null) }
    var showRepairConfirm by remember { mutableStateOf(false) }
    val repairProgress = viewModel?.downloadRepairProgress
        ?.collectAsStateWithLifecycle()?.value
    var query by remember { mutableStateOf("") }
    val results by youTubeManager.results.collectAsState()
    val downloadsPageState by youTubeManager.downloadsPageState
        .collectAsStateWithLifecycle()
    val isSearching by youTubeManager.isSearching.collectAsState()
    val downloading by youTubeManager.downloading.collectAsState()
    val progress by youTubeManager.progress.collectAsState()
    val error by youTubeManager.error.collectAsState()
    // v1.0.7: indicador de descarga exitosa por videoId -> nombre de archivo.
    // v1.0.7: el indicador vive en el manager para no perderse en el rescan.
    val downloadedOk by youTubeManager.downloaded.collectAsStateWithLifecycle()
    val ytDetails by youTubeManager.details.collectAsStateWithLifecycle()
    val podcastDetails = viewModel?.podcastDownloadDetails
        ?.collectAsStateWithLifecycle()?.value ?: emptyMap()
    val collectionDownloads = youTubeManager.collectionDownloads
        .collectAsStateWithLifecycle().value
    val podcastDownloads = viewModel?.podcastDownloads
        ?.collectAsStateWithLifecycle()?.value ?: emptyMap()
    val podcastProgress = viewModel?.podcastProgress
        ?.collectAsStateWithLifecycle()?.value ?: emptyMap()
    val playlists = viewModel?.playlists
        ?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val downloadedSongs = remember(playlists, downloadedOk) {
        val pl = playlists.firstOrNull { it.name == "Descargas" }
        if (pl != null && viewModel != null) {
            viewModel.songsOfPlaylist(pl)
        } else {
            emptyList()
        }
    }
    // Subpestañas de Descargas: 0 = Búsqueda, 1 = Descargando,
    // 2 = Completadas.
    var downloadsTab by remember { mutableStateOf(0) }
    LaunchedEffect(requestedTab) {
        if (requestedTab in 0..2) downloadsTab = requestedTab
    }
    // Distingue «nunca buscó» de «buscó y no hubo» en esta sesión.
    var hasSearched by remember { mutableStateOf(false) }
    // Última búsqueda: cerrar el cartel de error no
    // convierte un fallo en «sin resultados». El fallo de
    // búsqueda ya viene marcado en downloadsPageState.error
    // (vacío de verdad no lo marca); el vacío lo dice y
    // ofrece reintentar la misma búsqueda.
    var lastSearchQuery by remember { mutableStateOf("") }
    val searchFailed = hasSearched && results.isEmpty() &&
        downloadsPageState.error && !isSearching
    // Cabecera que se esconde con el scroll (estilo navegador):
    // altura medida y desplazamiento actual (0 = completa).
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var headerOffsetPx by remember { mutableFloatStateOf(0f) }
    var searchFocused by remember { mutableStateOf(false) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val headerScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (searchFocused || headerHeightPx == 0) return Offset.Zero
                val delta = available.y
                return when {
                    // Scroll hacia arriba: la cabecera vuelve primero.
                    delta > 0f && headerOffsetPx > 0f -> {
                        val consumed = minOf(delta, headerOffsetPx)
                        headerOffsetPx -= consumed
                        Offset(0f, consumed)
                    }
                    // Scroll hacia abajo: la cabecera se esconde.
                    delta < 0f && headerOffsetPx < headerHeightPx -> {
                        val consumed = minOf(-delta, headerHeightPx - headerOffsetPx)
                        headerOffsetPx += consumed
                        Offset(0f, -consumed)
                    }
                    else -> Offset.Zero
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // Arriba del todo y tirando hacia abajo: cabecera
                // completa. Solo con sobrante hacia abajo; si no,
                // este reset peleaba con el escondido y la lista
                // no scrolleaba.
                if (available.y > 0f &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
                ) {
                    headerOffsetPx = 0f
                }
                return Offset.Zero
            }
        }
    }
    val completedDownloads = remember(
        downloadedSongs, podcastDownloads, podcastProgress
    ) {
        val podcasts = podcastDownloads.entries.map { (key, download) ->
            val meta = podcastProgress[key]
            CompletedDownloadTile(
                key = "done-pod-$key",
                title = meta?.episodeTitle?.ifBlank { download.fileName }
                    ?: download.fileName,
                subtitle = listOfNotNull(
                    meta?.showTitle?.takeIf { it.isNotBlank() },
                    meta?.durationMs?.takeIf { it > 0L }
                        ?.let { formatDuration(it / 1000L) }
                        ?: meta?.audioBytes?.takeIf { it > 0L }
                            ?.let { formatBytes(it) }
                ).joinToString(" · ").ifBlank { "Podcast descargado" },
                thumbnailUrl = meta?.episodeImageUrl ?: meta?.showImageUrl,
                timestampMs = download.downloadedAtMs,
                podcastShow = run {
                    val feedUrl = meta?.feedUrl
                        ?.takeIf { it.isNotBlank() }
                        ?: key.substringBefore('|')
                    com.aural.player.data.PodcastShow(
                        id = feedUrl,
                        title = meta?.showTitle
                            ?.takeIf { it.isNotBlank() }
                            ?: "Podcast",
                        feedUrl = feedUrl,
                        imageUrl = meta?.showImageUrl,
                        author = meta?.showAuthor ?: ""
                    )
                },
                podcastEpisode = com.aural.player.data
                    .PodcastEpisode(
                        guid = meta?.guid
                            ?.takeIf { it.isNotBlank() }
                            ?: key.substringAfter('|', ""),
                        title = meta?.episodeTitle
                            ?.takeIf { it.isNotBlank() }
                            ?: download.fileName,
                        publishedMs = meta?.publishedMs ?: 0L,
                        durationMs = meta?.durationMs ?: 0L,
                        audioUrl = meta?.audioUrl
                            ?.takeIf { it.isNotBlank() }
                            ?: download.uri,
                        imageUrl = meta?.episodeImageUrl,
                        audioBytes = meta?.audioBytes ?: 0L,
                        audioMimeType =
                            meta?.audioMimeType ?: ""
                    )
            )
        }
        val songs = downloadedSongs.distinctBy { it.id }.map { song ->
            CompletedDownloadTile(
                key = "done-song-${song.id}",
                title = song.title,
                subtitle = "${song.artist} · " +
                    formatDuration(song.durationMs / 1000L),
                thumbnailUrl = song.albumArtUri,
                timestampMs = song.dateAddedSec * 1000L,
                songId = song.id,
                songUri = song.uri
            )
        }
        (podcasts + songs).sortedByDescending { it.timestampMs }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Bloque superior que se esconde con el scroll: se
        // mide SIN límite de altura (su altura real nunca
        // depende del recorte; medirlo recortado encogía la
        // altura registrada y dejaba espacio muerto) y se
        // coloca desplazado, ocupando solo lo visible.
        Column(
            Modifier
                .fillMaxWidth()
                .clipToBounds()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(
                        constraints.copy(maxHeight = Constraints.Infinity)
                    )
                    if (placeable.height != headerHeightPx) {
                        headerHeightPx = placeable.height
                    }
                    val offsetPx = headerOffsetPx.roundToInt()
                        .coerceIn(0, placeable.height)
                    layout(
                        placeable.width,
                        (placeable.height - offsetPx).coerceAtLeast(0)
                    ) {
                        placeable.placeRelative(0, -offsetPx)
                    }
                }
        ) {
        Spacer(Modifier.height(8.dp))

        // Header premium
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                AuralIcon(
                    AuralIcons.Play,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    "Descargas",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Audio de YouTube, directo a tu biblioteca",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Buscador con el botón de YouTube como icono al lado.
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.96f else 1f,
            label = "search_scale"
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    if (it != query) {
                        youTubeManager.cancelVisiblePrefetch()
                    }
                    query = it
                },
                // Una sola línea siempre: con textos largos o la
                // fuente del sistema enorme, el placeholder no
                // debe pasar a dos filas ni agrandar la barra.
                placeholder = {
                    Text(
                        "¿Qué quieres escuchar hoy?",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                leadingIcon = {
                    AuralIcon(LucideIcons.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            youTubeManager.cancelVisiblePrefetch()
                            query = ""
                        }) {
                            AuralIcon(LucideIcons.X, contentDescription = "Limpiar")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .onFocusChanged {
                        if (it.isFocused && !searchFocused) {
                            youTubeManager
                                .cancelVisiblePrefetch()
                        }
                        searchFocused = it.isFocused
                    }
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    downloadsTab = 0
                    hasSearched = true
                    lastSearchQuery = query.trim()
                    // Al buscar se suelta el foco: la cabecera
                    // vuelve a responder al scroll.
                    focusManager.clearFocus()
                    youTubeManager.search(query)
                },
                enabled = query.isNotBlank() && !isSearching,
                interactionSource = interactionSource,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(56.dp)
                    .scale(scale)
            ) {
                if (isSearching) {
                    AuralLoadingIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    AuralIcon(
                        LucideIcons.Search,
                        contentDescription = "Buscar en YouTube"
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Subpestañas: lo buscado y lo ya descargado, con
        // highlight que se desliza al icono pulsado.
        AuralSlidingPills(
            labels = listOf(
                "Búsqueda", "Descargando", "Completadas"
            ),
            selectedIndex = downloadsTab,
            onSelect = {
                if (it != downloadsTab) {
                    youTubeManager.cancelVisiblePrefetch()
                }
                downloadsTab = it
            },
            icons = listOf(
                LucideIcons.Search,
                LucideIcons.Download,
                LucideIcons.CircleCheck
            ),
            showLabels = false,
            equalWeight = true,
            trackColor = MaterialTheme.colorScheme
                .surfaceContainerHigh,
            highlightColor = MaterialTheme.colorScheme.primary,
            selectedContentColor = MaterialTheme.colorScheme.onPrimary,
            unselectedContentColor = MaterialTheme.colorScheme
                .onSurface,
            horizontalPadding = 16.dp,
            verticalPadding = 0.dp,
            minHeight = 48.dp,
            shape = RoundedCornerShape(16.dp)
        )

        Spacer(Modifier.height(8.dp))
        }

        // Error
        error?.let { msg ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (searchFailed &&
                        lastSearchQuery.isNotBlank()
                    ) {
                        TextButton(onClick = {
                            youTubeManager.clearError()
                            youTubeManager.search(
                                lastSearchQuery
                            )
                        }) { Text("Reintentar") }
                    }
                    IconButton(onClick = { youTubeManager.clearError() }) {
                        AuralIcon(LucideIcons.X, contentDescription = "Cerrar")
                    }
                }
            }
        }

        // Resultados en tarjetas
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(headerScrollConnection),
            contentPadding = PaddingValues(bottom = 100.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Descargas activas: canciones y podcasts con su
            // progreso, tamaño y cancelar aquí mismo.
            val activeDownloads = ytDetails.values.map { it to true } +
                podcastDetails.values.map { it to false }
            // Descargando: las activas viven en su subpestaña.
            if (downloadsTab == 1 && activeDownloads.isEmpty() &&
                collectionDownloads.isEmpty()) {
                item {
                    DownloadsEmptyState(
                        auriPose = AuriPose.EMPTY_DOWNLOADS,
                        title = "No hay descargas en curso",
                        subtitle = "Cuando descargues una canción o un " +
                            "episodio, su progreso aparecerá aquí.",
                        modifier = Modifier.fillParentMaxHeight()
                    )
                }
            }
            if (downloadsTab == 1 && collectionDownloads.isNotEmpty()) {
                items(
                    collectionDownloads.values.toList(),
                    key = { "collection-" + it.key }
                ) { collection ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        collection.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${collection.completed} de ${collection.total} canciones" +
                                            if (collection.interrupted) {
                                                " · Interrumpida"
                                            } else {
                                                ""
                                            },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!collection.interrupted) {
                                    IconButton(onClick = {
                                        youTubeManager.cancelCollection(collection.key)
                                    }) {
                                        AuralIcon(
                                            LucideIcons.X,
                                            contentDescription = "Cancelar colección"
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { collection.fraction },
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (collection.interrupted) {
                                Row(
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    TextButton(
                                        onClick = {
                                            youTubeManager.discardCollection(
                                                collection.key
                                            )
                                        }
                                    ) { Text("Cancelar") }
                                    TextButton(
                                        onClick = {
                                            viewModel?.resumeCollectionDownload(
                                                youTubeManager, collection.key
                                            )
                                        },
                                        enabled = collection.activeVideoId == null &&
                                            viewModel != null
                                    ) { Text("Reanudar") }
                                }
                            }
                        }
                    }
                }
            }
            if (downloadsTab == 1 && activeDownloads.isNotEmpty()) {
                items(
                    activeDownloads,
                    key = { (detail, isSong) ->
                        (if (isSong) "yt-" else "pod-") + detail.key
                    }
                ) { (detail, isSong) ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        detail.title.ifBlank { "Descarga" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        downloadDetailLine(detail),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (isSong) {
                                            youTubeManager.cancelDownload(detail.key)
                                        } else {
                                            viewModel?.cancelPodcastDownload(detail.key)
                                        }
                                    }
                                ) {
                                    AuralIcon(
                                        LucideIcons.X,
                                        contentDescription = "Cancelar descarga"
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { detail.fraction },
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (isSong) {
                                Row(
                                    horizontalArrangement =
                                        Arrangement.End,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (detail.waitingAction) {
                                        TextButton(onClick = {
                                            youTubeManager
                                                .resumeDownload(
                                                    detail.key
                                                )
                                        }) { Text("Reintentar") }
                                    } else if (detail.paused) {
                                        TextButton(onClick = {
                                            youTubeManager
                                                .resumeDownload(
                                                    detail.key
                                                )
                                        }) { Text("Reanudar") }
                                    } else {
                                        TextButton(onClick = {
                                            youTubeManager
                                                .pauseDownload(
                                                    detail.key
                                                )
                                        }) { Text("Pausar") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // Completadas: canciones y podcasts terminados,
            // de más reciente a más antigua, con el mismo
            // tile de las búsquedas.
            if (downloadsTab == 2) {
                if (completedDownloads.isNotEmpty() &&
                    viewModel != null
                ) {
                    item(key = "repair-downloads") {
                        // Reparación opt-in de descargas viejas:
                        // solo al tocarla, con aviso de datos.
                        OutlinedButton(
                            onClick = { showRepairConfirm = true },
                            enabled = repairProgress == null,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (repairProgress == null) {
                                    "Reparar álbumes y portadas de " +
                                        "descargas anteriores"
                                } else {
                                    "Reparando ${repairProgress.first} " +
                                        "de ${repairProgress.second}…"
                                }
                            )
                        }
                    }
                }
                if (completedDownloads.isEmpty() && !isSearching) {
                    item {
                        DownloadsEmptyState(
                            auriPose = AuriPose.EMPTY_DOWNLOADS,
                            title = "Todavía no hay descargas completadas",
                            subtitle = "Cuando descargues una canción o un " +
                                "episodio de podcast, aparecerá aquí.",
                            buttonLabel = "Buscar en YouTube",
                            onButton = { downloadsTab = 0 },
                            modifier = Modifier.fillParentMaxHeight()
                        )
                    }
                }
                items(
                    completedDownloads,
                    key = { it.key }
                ) { completed ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (completed.songId > 0L && viewModel != null) {
                                    Modifier.clickable {
                                        val index = downloadedSongs
                                            .indexOfFirst { it.id == completed.songId }
                                        if (index >= 0) {
                                            viewModel.playSongs(
                                                downloadedSongs,
                                                index,
                                                fromPlaylistId = playlists
                                                    .firstOrNull { it.name == "Descargas" }?.id
                                            )
                                        }
                                    }
                                } else if (
                                    completed.podcastShow != null &&
                                    completed.podcastEpisode != null &&
                                    viewModel != null
                                ) {
                                    // Podcast completado: suena
                                    // local al tocarlo, como la
                                    // canción completada.
                                    Modifier.clickable {
                                        val show =
                                            completed.podcastShow
                                        val episode =
                                            completed.podcastEpisode
                                        if (show != null &&
                                            episode != null
                                        ) {
                                            viewModel
                                                .playPodcastEpisode(
                                                    show, episode
                                                )
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                // Portada incrustada en el archivo
                                // (metadatos), leída del propio
                                // archivo; respaldo: la del sistema.
                                val coverContext =
                                    androidx.compose.ui.platform.LocalContext.current
                                val embeddedCover by produceState<ByteArray?>(
                                    null, completed.songUri
                                ) {
                                    value = completed.songUri?.let { uri ->
                                        kotlinx.coroutines.withContext(
                                            kotlinx.coroutines.Dispatchers.IO
                                        ) {
                                            embeddedPictureBytes(coverContext, uri)
                                        }
                                    }
                                }
                                val coverModel: Any? = embeddedCover
                                    ?: completed.thumbnailUrl
                                if (coverModel != null) {
                                    AsyncImage(
                                        model = coverModel,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    AuralIcon(
                                        AuralIcons.Play,
                                        contentDescription = null,
                                        modifier = Modifier.align(Alignment.Center),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    completed.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    completed.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.width(64.dp)
                            ) {
                                AuralIcon(
                                    LucideIcons.CircleCheck,
                                    contentDescription = "Descargada",
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }
            // Buscando: skeletons con la forma del resultado
            // (las descargas activas de arriba se quedan).
            if (downloadsTab == 0 && isSearching && error == null) {
                items(7, key = { "skeleton-$it" }) {
                    DownloadSkeletonCard()
                }
            }
            // Vacíos de Búsqueda: nunca junto a la carga ni
            // con descargas activas ni con error presente.
            if (downloadsTab == 0 && !isSearching && error == null &&
                results.isEmpty()
            ) {
                item {
                    when {
                        searchFailed -> DownloadsEmptyState(
                            auriPose = AuriPose.OFFLINE,
                            title = "No se pudo buscar",
                            subtitle = "Algo falló al buscar en " +
                                "YouTube. Prueba de nuevo 🎧",
                            buttonLabel = "Reintentar",
                            onButton = {
                                val retryQuery =
                                    lastSearchQuery.ifBlank {
                                        query.trim()
                                    }
                                if (retryQuery.isNotBlank()) {
                                    youTubeManager.search(
                                        retryQuery
                                    )
                                }
                            },
                            modifier = Modifier.fillParentMaxHeight()
                        )
                        !hasSearched -> DownloadsEmptyState(
                            auriPose = AuriPose.EMPTY_DOWNLOADS,
                            title = "Descarga tu música de YouTube",
                            subtitle = "Escribe arriba lo que buscas y " +
                                "descarga con el botón de cada " +
                                "resultado 🎧",
                            modifier = Modifier.fillParentMaxHeight()
                        )
                        else -> DownloadsEmptyState(
                            auriPose = AuriPose.NO_RESULTS,
                            title = "Sin resultados",
                            subtitle = "En algunas regiones el " +
                                "catálogo se limita; con VPN " +
                                "suele salir más.",
                            buttonLabel = "Reintentar",
                            onButton = {
                                val retryQuery =
                                    lastSearchQuery.ifBlank {
                                        query.trim()
                                    }
                                if (retryQuery.isNotBlank()) {
                                    youTubeManager.search(
                                        retryQuery
                                    )
                                }
                            },
                            modifier = Modifier.fillParentMaxHeight()
                        )
                    }
                }
            }
            if (downloadsTab == 0 && !isSearching) items(results.distinctBy { it.videoId }, key = { it.videoId }) { result ->
                val isDl = result.videoId in downloading
                val pct = progress[result.videoId] ?: 0f

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Miniatura
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (result.thumbnailUrl != null) {
                                AsyncImage(
                                    model = result.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AuralIcon(
                                    AuralIcons.Play,
                                    contentDescription = null,
                                    modifier = Modifier.align(Alignment.Center),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        // Info
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                result.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                listOfNotNull(
                                    result.artist,
                                    result.album?.takeIf {
                                        it.isNotBlank()
                                    },
                                    formatDuration(result.durationSec)
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Botón descarga que se vuelve
                        // progreso y al terminar check.
                        MorphDownloadButton(
                            downloading = isDl,
                            progress = pct,
                            done = downloadedOk[result.videoId] != null,
                            onDownload = { pendingDownload = result },
                            onCancel = {
                                youTubeManager
                                    .cancelDownload(result.videoId)
                            },
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (downloadsTab == 0 && results.isNotEmpty()) {
                item(key = "load_more_downloads") {
                    OnlineLoadMoreFooter(
                        pageState = downloadsPageState,
                        onLoadMore = {
                            youTubeManager.loadMoreDownloadsSearch()
                        }
                    )
                }
            }
        }
    }
    if (showRepairConfirm && viewModel != null) {
        AlertDialog(
            onDismissRequest = { showRepairConfirm = false },
            title = { Text("Reparar descargas anteriores") },
            text = {
                Text(
                    "Aural buscará el álbum que falte y volverá " +
                        "a bajar en alta las portadas chicas de " +
                        "tus descargas. Solo se toca lo que falte, " +
                        "sin reescribir los archivos, y si un " +
                        "álbum no se sabe con certeza se deja " +
                        "vacío. Consume datos: una búsqueda por " +
                        "canción a reparar y su portada en alta."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRepairConfirm = false
                    viewModel.repairDownloadedSongs(youTubeManager)
                }) { Text("Reparar") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRepairConfirm = false }
                ) { Text("Cancelar") }
            }
        )
    }
    pendingDownload?.let { result ->
        val generalQuality = viewModel?.downloadQuality
            ?.collectAsStateWithLifecycle()?.value ?: "data_saver"
        val askQuality = viewModel?.askDownloadQuality
            ?.collectAsStateWithLifecycle()?.value ?: true
        val startDownload: (String) -> Unit = { quality ->
                pendingDownload = null
                youTubeManager.download(
                    result, qualityOverride = quality
                ) { fileName, mediaId, tagsEmbedded, effectiveAlbum ->
                    if (fileName != null) {
                        youTubeManager.markDownloaded(result.videoId, fileName)
                    }
                    val effectiveResult = if (
                        !effectiveAlbum.isNullOrBlank()
                    ) {
                        result.copy(album = effectiveAlbum)
                    } else {
                        result
                    }
                    onDownloadComplete(
                        fileName, mediaId, effectiveResult, tagsEmbedded
                    )
                }
        }
        if (askQuality) {
            DownloadQualityDialog(
                title = result.title,
                durationSec = result.durationSec,
                initialQuality = generalQuality,
                metered = viewModel?.isMeteredConnection() == true,
                onDismiss = { pendingDownload = null },
                onConfirm = startDownload
            )
        } else {
            // Interruptor apagado: la descarga individual usa
            // la calidad general guardada, sin menú.
            androidx.compose.runtime.LaunchedEffect(result.videoId) {
                startDownload(generalQuality)
            }
        }
    }
}

/** Tarjeta skeleton con la forma exacta de la de resultado. */
@Composable
private fun DownloadSkeletonCard() {
    val brush = shimmerBrush()
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brush)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Box(
                    Modifier
                        .fillMaxWidth(0.7f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(brush)
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth(0.45f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.width(64.dp)
            ) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(brush)
                )
            }
        }
    }
}

/**
 * Estado vacío con Auri protagonista y tamaño
 * adaptativo al hueco real bajo el header fijo de
 * Descargas: completo sin scroll, también con la
 * fuente del teléfono grande.
 */
@Composable
private fun DownloadsEmptyState(
    auriPose: AuriPose = AuriPose.EMPTY_DOWNLOADS,
    title: String,
    subtitle: String,
    buttonLabel: String? = null,
    onButton: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    AuriEmptyContent(
        pose = auriPose,
        title = title,
        bubble = subtitle,
        modifier = modifier,
        button = if (buttonLabel != null && onButton != null) {
            {
                Button(
                    onClick = onButton,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        buttonLabel,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            null
        }
    )
}

/** Portada incrustada en los metadatos del archivo, si la hay. */
private fun embeddedPictureBytes(
    context: android.content.Context,
    uri: String
): ByteArray? {
    val retriever = android.media.MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, android.net.Uri.parse(uri))
        retriever.embeddedPicture
    } catch (_: Exception) {
        null
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L ->
        String.format(java.util.Locale.US, "%.1f MB", bytes / 1048576.0)
    bytes >= 1024L ->
        String.format(java.util.Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

private fun downloadDetailLine(
    detail: com.aural.player.data.ActiveDownload
): String {
    val parts = mutableListOf<String>()
    if (detail.status.isNotBlank()) parts += detail.status
    if (detail.totalBytes > 0L) {
        parts += "${formatBytes(detail.downloadedBytes)} de " +
            formatBytes(detail.totalBytes)
    } else if (detail.downloadedBytes > 0L) {
        parts += formatBytes(detail.downloadedBytes)
    }
    if (detail.status.isBlank()) parts += "${detail.percent}%"
    if (detail.speedBytesPerSec > 0L) {
        parts += "${formatBytes(detail.speedBytesPerSec)}/s"
    }
    return parts.joinToString(" · ")
}

private fun formatDuration(seconds: Long): String {
    val m = seconds / 60
    val s = seconds % 60
    return "$m:${s.toString().padStart(2, '0')}"
}

/** Tamaño estimado de una descarga según la calidad elegida. */
fun estimatedDownloadMb(totalDurationSec: Long, quality: String): Double {
    val kbps = if (quality == "quality") 128 else 48
    return totalDurationSec * kbps / 8.0 / 1024.0
}

/**
 * Selector de calidad de una descarga concreta: arranca en la
 * calidad del ajuste general y el tamaño estimado se recalcula
 * al cambiar. La elección no toca el ajuste general.
 */
@Composable
fun DownloadQualitySelector(
    selectedQuality: String,
    onQualityChange: (String) -> Unit,
    totalDurationSec: Long
) {
    Column {
        listOf(
            "data_saver" to "Ahorro de datos · 48 Kbps",
            "quality" to "Calidad · 128 Kbps"
        ).forEach { (quality, label) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onQualityChange(quality) }
                    .padding(vertical = 2.dp)
            ) {
                RadioButton(
                    selected = selectedQuality == quality,
                    onClick = { onQualityChange(quality) }
                )
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        Text(
            "Tamaño estimado: unos " +
                "%.1f".format(
                    estimatedDownloadMb(totalDurationSec, selectedQuality)
                ) + " MB. Solo para esta descarga.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Diálogo de descarga de una canción con selector de calidad. */
@Composable
fun DownloadQualityDialog(
    title: String,
    durationSec: Long,
    initialQuality: String,
    metered: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var quality by remember(initialQuality) { mutableStateOf(initialQuality) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Descargar") },
        text = {
            Column {
                Text(
                    "«$title»" +
                        if (metered) {
                            "\n\nEstás con datos móviles: la descarga " +
                                "consumirá ese saldo."
                        } else {
                            ""
                        }
                )
                Spacer(Modifier.height(8.dp))
                DownloadQualitySelector(
                    selectedQuality = quality,
                    onQualityChange = { quality = it },
                    totalDurationSec = if (durationSec > 0) durationSec else 210L
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(quality) }) {
                Text("Descargar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
