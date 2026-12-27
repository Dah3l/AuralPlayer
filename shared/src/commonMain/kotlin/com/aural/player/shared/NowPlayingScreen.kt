// Now Playing de escritorio: dos columnas siempre — carrusel de
// portadas + título + controles a la izquierda, letra sincronizada
// a la derecha (con pantalla completa y ajuste de sincronía).
// Fondo ambiental con los colores de la portada (mesh intacto),
// fundido visual como capa sobre el carrusel cuando el fundido de
// audio corre, transporte y menú ⋮. Proporciones: contenido
// centrado con ancho máximo, portada acotada en ventana ancha y
// estrecha sin estirar las columnas.
package com.aural.player.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.roundToInt

@Composable
fun NowPlayingScreen(
    state: PlaybackState,
    actions: PlayerActions,
    onDismiss: () -> Unit,
    onNotice: (String) -> Unit,
    sessionLabel: String? = null,
    onOpenParty: () -> Unit = {}
) {
    val song = state.currentSong
    // Si la canción actual desaparece (borrada o quitada de la cola), se cierra.
    LaunchedEffect(song) {
        if (song == null) onDismiss()
    }
    if (song != null) {
        NowPlayingContent(song, state, actions, onDismiss, onNotice, sessionLabel, onOpenParty)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NowPlayingContent(
    song: Song,
    state: PlaybackState,
    actions: PlayerActions,
    onDismiss: () -> Unit,
    onNotice: (String) -> Unit,
    sessionLabel: String?,
    onOpenParty: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    // Contraste de la letra: fondo oscuro → letra clara y viceversa.
    val lyricsDark = isDarkBackground(scheme.background)
    var showMenu by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showCoverPicker by remember { mutableStateOf(false) }
    var showEditMetadata by remember { mutableStateOf(false) }
    var showLyricsPicker by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }
    var showPlaylists by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showFullscreenLyrics by remember { mutableStateOf(false) }
    var showLyricCard by remember { mutableStateOf(false) }
    var cardLinkDefaultOn by remember { mutableStateOf(false) }
    var showNowPlayingCard by remember { mutableStateOf(false) }
    var nowPlayingLinkDefaultOn by remember { mutableStateOf(false) }
    var showOffsetDialog by remember { mutableStateOf(false) }
    var showSongInfo by remember { mutableStateOf(false) }
    var showLyricFont by remember { mutableStateOf(false) }
    var queueUndo by remember { mutableStateOf<Pair<List<Song>, Int>?>(null) }
    var queueUndoLabel by remember { mutableStateOf("") }
    var searchingLyrics by remember { mutableStateOf(false) }
    var lyricsError by remember { mutableStateOf<String?>(null) }
    var lyricsReload by remember { mutableStateOf(0) }
    var showTranslation by remember { mutableStateOf(false) }
    var translationLines by remember(song.filePath) { mutableStateOf<List<String>?>(null) }
    var translating by remember { mutableStateOf(false) }
    var showMeaning by remember { mutableStateOf(false) }
    var meaningText by remember(song.filePath) { mutableStateOf<String?>(null) }
    var meaningLoading by remember { mutableStateOf(false) }

    val coverBitmap = rememberCoverImage(song, actions::loadCoverBytes)
    val palette = remember(coverBitmap) { extractPalette(coverBitmap, scheme.primary) }

    // Letra: guardada o buscada en línea; se recarga al agregar una nueva.
    var lrcLines by remember(song.filePath) { mutableStateOf<List<LrcLine>>(emptyList()) }
    LaunchedEffect(song.filePath, lyricsReload) {
        lrcLines = emptyList()
        val content = runCatching { actions.loadLyrics(song) }.getOrNull()
        if (!content.isNullOrBlank()) {
            val parsed = LrcParser.parse(content)
            lrcLines = if (parsed.isNotEmpty()) parsed
            else content.lines().filter { it.isNotBlank() }.map { LrcLine(0L, it.trim()) }
        }
    }
    // Offset de sincronía guardado por canción (±10 s): solo se
    // ajusta desde la letra a pantalla completa, como en Android.
    var lyricOffsetMs by remember(song.filePath) {
        mutableStateOf(actions.lyricOffsetMs(song))
    }
    // Letra plana (sin tiempos): sin línea activa ni auto-scroll.
    val lyricsSynced = lrcLines.any { it.timeMs > 0L }
    val currentLineIndex = if (lrcLines.isEmpty() || !lyricsSynced) -1
    else LrcParser.currentIndexWithOffset(lrcLines, state.positionMs, lyricOffsetMs)
    // La letra vive en la columna derecha del Now Playing: se desplaza
    // sola a la línea actual, sin pelearle el scroll al usuario.
    val lyricsListState = rememberLazyListState()
    LaunchedEffect(currentLineIndex) {
        if (currentLineIndex < 0) return@LaunchedEffect
        val visible = lyricsListState.layoutInfo.visibleItemsInfo.map { it.index }
        if (currentLineIndex !in visible) {
            lyricsListState.animateScrollToItem(currentLineIndex.coerceAtLeast(0))
        }
    }

    val isFavorite = song.filePath in state.favorites

    // ---- Progreso (declarado arriba porque lo usa el bloque de búsqueda) ----
    val duration = state.durationMs.coerceAtLeast(1L)
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableStateOf(0f) }
    val sliderValue = if (dragging) dragValue * duration.toFloat()
    else state.positionMs.toFloat().coerceIn(0f, duration.toFloat())

    // ---- Bloques reutilizables: en ventana ancha se reordenan en 2 columnas ----
    // ---- Carrusel de portadas (ventana vecino/actual/vecino) ----
    // Como en Android: en reposo una sola portada centrada; al
    // arrastrar, cada portada se escala/atenúa por distancia y la
    // canción cambia solo cuando el pager se asienta en la vecina.
    // En PC además: rueda del ratón y flechas del teclado.
    val coverWindow = remember(state.currentIndex, state.queue) {
        buildList {
            val cur = state.currentIndex
            if (cur > 0) add(cur - 1)
            if (cur >= 0) add(cur)
            if (cur >= 0 && cur < state.queue.lastIndex) add(cur + 1)
        }
    }
    val coverCenterPage = coverWindow.indexOf(state.currentIndex).coerceAtLeast(0)
    val latestCoverWindow by rememberUpdatedState(coverWindow)
    val latestCenterPage by rememberUpdatedState(coverCenterPage)
    val latestCurrentIndex by rememberUpdatedState(state.currentIndex)
    val coverPagerState = rememberPagerState(
        initialPage = coverCenterPage,
        pageCount = { latestCoverWindow.size }
    )
    LaunchedEffect(coverPagerState) {
        snapshotFlow { coverPagerState.currentPage to coverPagerState.isScrollInProgress }
            .collect { (page, scrolling) ->
                if (!scrolling) {
                    val center = latestCenterPage
                    if (page != center) {
                        val targetIndex = latestCoverWindow.getOrNull(page)
                        if (targetIndex != null && targetIndex != latestCurrentIndex) {
                            // Volver al centro antes de cambiar: salto
                            // invisible, sin flash de la vecina.
                            coverPagerState.scrollToPage(center)
                            actions.playQueueIndex(targetIndex)
                        } else if (center < latestCoverWindow.size) {
                            coverPagerState.animateScrollToPage(center)
                        }
                    }
                }
            }
    }
    LaunchedEffect(coverWindow, state.currentIndex) {
        val count = latestCoverWindow.size
        if (count > 0) {
            val target = latestCenterPage.coerceIn(0, count - 1)
            if (!coverPagerState.isScrollInProgress && coverPagerState.currentPage != target) {
                coverPagerState.scrollToPage(target)
            }
        }
    }
    val coverFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { coverFocusRequester.requestFocus() }
    }
    val coverBlock: @Composable (Dp) -> Unit = { size ->
        Box(
            modifier = Modifier
                .size(size)
                .pointerInput(latestCoverWindow.size) {
                    // Rueda del ratón sobre la portada: página vecina.
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Scroll) {
                                val delta = event.changes.firstOrNull()
                                    ?.scrollDelta?.y ?: 0f
                                if (delta > 0.5f || delta < -0.5f) {
                                    val step = if (delta > 0f) 1 else -1
                                    val target = (coverPagerState.currentPage + step)
                                        .coerceIn(0, latestCoverWindow.lastIndex)
                                    if (target != coverPagerState.currentPage) {
                                        event.changes.forEach { it.consume() }
                                        scope.launch {
                                            coverPagerState.animateScrollToPage(target)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            HorizontalPager(
                state = coverPagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val d = abs(
                    (coverPagerState.currentPage - page) +
                        coverPagerState.currentPageOffsetFraction
                ).coerceIn(0f, 1f)
                val pageSong = latestCoverWindow.getOrNull(page)
                    ?.let { state.queue.getOrNull(it) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = 1f - 0.15f * d
                            scaleX = s
                            scaleY = s
                            alpha = 1f - 0.6f * d
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CoverArt(
                        bitmap = rememberCoverImage(pageSong, actions::loadCoverBytes),
                        modifier = Modifier.size(size).shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(16.dp),
                            spotColor = palette.firstOrNull()?.copy(alpha = 0.6f)
                                ?: scheme.primary
                        ),
                        cornerRadius = 16.dp,
                        showBorder = false
                    )
                }
            }
            // Fundido visual como capa encima del carrusel: la
            // portada entrante se revela sobre la anterior con el
            // avance real del fundido de audio, desde la canción
            // anterior y durante los segundos del crossfade. Solo
            // existe si un fundido de audio realmente corre (con
            // «Fundido al saltar» apagado no hay capa: ni audio ni
            // imagen). La portada por defecto forma parte de la
            // caja: real↔defecto funde igual.
            val fadeState = state.crossfadeVisual
            if (state.crossfadeEnabled && state.visualCrossfadeEnabled &&
                fadeState != null && !coverPagerState.isScrollInProgress
            ) {
                val incoming = state.queue.firstOrNull { it.filePath == fadeState.toPath }
                if (incoming != null && incoming.filePath != song.filePath) {
                    val incomingAlpha =
                        sin(fadeState.progress * kotlin.math.PI / 2).toFloat()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(incomingAlpha),
                        contentAlignment = Alignment.Center
                    ) {
                        CoverArt(
                            bitmap = rememberCoverImage(
                                incoming, actions::loadCoverBytes
                            ),
                            modifier = Modifier.size(size),
                            cornerRadius = 16.dp,
                            showBorder = false
                        )
                    }
                }
            }
        }
    }
    val lyricsBlock: @Composable (Modifier) -> Unit = { modifier ->
        // Letra completa en la columna derecha (la línea actual resalta).
        if (lrcLines.isEmpty()) {
            Box(
                modifier = modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Esta canción no tiene letra guardada.",
                        color = scheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Agregar letra",
                        color = scheme.primary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { lyricsError = null; showLyricsPicker = true }
                    )
                }
            }
        } else {
            LazyColumn(
                state = lyricsListState,
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                itemsIndexed(lrcLines, key = { index, line -> "$index-${line.timeMs}" }) { index, line ->
                    val isCurrent = index == currentLineIndex
                    val baseColor = when {
                        isCurrent && lyricsDark -> scheme.primary
                        isCurrent -> scheme.onBackground
                        lyricsDark -> Color.White.copy(alpha = 0.75f)
                        else -> Color.Black.copy(alpha = 0.75f)
                    }
                    val dimColor = baseColor.copy(alpha = 0.38f)
                    // Destello palabra por palabra: el real (unidades
                    // con tiempo) siempre gana; sin él, reparto
                    // aproximado marcado en la cabecera.
                    val annotated = if (isCurrent && lyricsSynced) {
                        val pos = state.positionMs + lyricOffsetMs
                        val words = if (line.hasRealWordSync) {
                            line.units.map {
                                InterpolatedLyricWord(it.text, it.startMs,
                                    it.endMs ?: (it.startMs + 400L), it.spaceAfter)
                            }
                        } else {
                            LyricInterpolation.words(line.text, line.timeMs,
                                lrcLines.getOrNull(index + 1)?.timeMs)
                        }
                        buildAnnotatedString {
                            words.forEach { w ->
                                val sung = pos >= w.startMs
                                withStyle(SpanStyle(
                                    color = if (sung) baseColor else dimColor,
                                    fontWeight = if (pos in w.startMs until w.endMs)
                                        FontWeight.ExtraBold else FontWeight.Bold
                                )) { append(w.text) }
                                if (w.spaceAfter) append(" ")
                            }
                        }
                    } else null
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = annotated ?: buildAnnotatedString { append(line.text) },
                            fontSize = (if (isCurrent) 26f else 19f).sp *
                                state.lyricFontScale,
                            lineHeight = (if (isCurrent) 34f else 27f).sp *
                                state.lyricFontScale,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = baseColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                                .padding(vertical = 7.dp, horizontal = 12.dp)
                        )
                        if (showTranslation) {
                            translationLines?.getOrNull(index)?.takeIf { it.isNotBlank() }
                                ?.let { tr ->
                                    Text(tr,
                                        fontSize = 15.sp * state.lyricFontScale,
                                        color = scheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                            .padding(bottom = 6.dp, start = 16.dp, end = 16.dp))
                                }
                        }
                    }
                }
            }
        }
    }
    val titleBlock: @Composable () -> Unit = {
        // Título + artista + corazón. Durante el arrastre del
        // carrusel el texto sigue a la página más cercana (cruza
        // al 50%) y se desvanece, como en Android.
        val offsetFraction = coverPagerState.currentPageOffsetFraction
        var nearestPage = coverCenterPage
        var nearestD = Float.MAX_VALUE
        for (page in coverWindow.indices) {
            val d = abs((coverPagerState.currentPage - page) + offsetFraction)
            if (d < nearestD) {
                nearestD = d
                nearestPage = page
            }
        }
        val displaySong = coverWindow.getOrNull(nearestPage)
            ?.let { state.queue.getOrNull(it) } ?: song
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
                    .alpha(1f - abs(offsetFraction).coerceIn(0f, 1f))
            ) {
                Text(
                    text = displaySong.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee()
                )
                Text(
                    text = displaySong.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee()
                )
            }
            // Favorito y compartir fijos como en Android.
            IconButton(onClick = { showShare = true }) {
                AuralIcon(LucideIcons.Share2, contentDescription = "Compartir",
                    tint = scheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
            }
            IconButton(onClick = { actions.toggleFavorite(song) }) {
                AuralIcon(
                    imageVector = if (isFavorite) LucideIcons.HeartFilled else LucideIcons.Heart,
                    contentDescription = "Favorito",
                    tint = if (isFavorite) scheme.primary else scheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
    val seekBlock: @Composable () -> Unit = {
        // Barra de progreso (busca solo al soltar)
        Slider(
            value = sliderValue,
            onValueChange = {
                dragValue = (it / duration).coerceIn(0f, 1f)
                dragging = true
            },
            onValueChangeFinished = { dragging = false; actions.seek(dragValue) },
            valueRange = 0f..duration.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.primary,
                inactiveTrackColor = scheme.surfaceVariant
            ),
            thumb = {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            spotColor = scheme.primary.copy(alpha = 0.5f)
                        )
                        .background(scheme.primary, shape = CircleShape)
                )
            },
            track = { sliderState ->
                val fraction = if (sliderState.valueRange.endInclusive > 0) {
                    (sliderState.value - sliderState.valueRange.start) /
                        (sliderState.valueRange.endInclusive - sliderState.valueRange.start)
                } else 0f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(scheme.surfaceVariant, shape = RoundedCornerShape(4.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction)
                            .background(scheme.primary, shape = RoundedCornerShape(4.dp))
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Box(Modifier.fillMaxWidth()) {
            Text(formatTime(sliderValue.toLong()),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterStart))
            val download = state.downloads.firstOrNull {
                it.videoId == (song.onlineId ?: song.streamUrl)
            }
            when {
                download != null && download.status == DownloadStatus.DOWNLOADING ->
                    Text("Descargando ${(download.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.primary, maxLines = 1,
                        modifier = Modifier.align(Alignment.Center))
                song.isOnline && (state.onlineLoading || state.isBuffering) ->
                    Text(if (state.positionMs <= 0L) "Cargando…" else "Esperando conexión…",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant, maxLines = 1,
                        modifier = Modifier.align(Alignment.Center))
            }
            Text(formatTime(duration),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterEnd))
        }
        Spacer(Modifier.height(8.dp))
    }
    val transportBlock: @Composable () -> Unit = {
        // Controles
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Modo: sin repetir → repetir todo → repetir uno → aleatorio
            IconButton(onClick = { actions.cyclePlaybackMode() }) {
                val (icon, tint) = when {
                    state.shuffleEnabled -> LucideIcons.Shuffle to scheme.primary
                    state.repeatMode == RepeatMode.ONE -> LucideIcons.Repeat1 to scheme.primary
                    state.repeatMode == RepeatMode.ALL -> LucideIcons.Repeat to scheme.primary
                    else -> LucideIcons.Repeat to scheme.onSurfaceVariant
                }
                AuralIcon(icon, contentDescription = "Modo de reproducción", tint = tint, modifier = Modifier.size(28.dp))
            }
            IconButton(onClick = {
                if (song.isPodcastEpisode) actions.seekRelativeMs(-15_000L)
                else actions.previous()
            }) {
                if (song.isPodcastEpisode) {
                    Box(Modifier.size(48.dp)) {
                        AuralIcon(AuralIcons.FastRewind, "Retroceder 15 segundos",
                            tint = scheme.onSurface,
                            modifier = Modifier.align(Alignment.TopCenter).size(32.dp))
                        Text("−15", style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.BottomCenter))
                    }
                } else AuralIcon(AuralIcons.SkipPrevious, "Anterior",
                    tint = scheme.onSurface, modifier = Modifier.size(36.dp))
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .shadow(8.dp, CircleShape, spotColor = scheme.primary.copy(alpha = 0.5f))
                    .clip(CircleShape)
                    .background(scheme.primary)
                    .clickable { actions.togglePlay() },
                contentAlignment = Alignment.Center
            ) {
                if (song.isOnline && (state.onlineLoading || state.isBuffering)) {
                    AuralLoadingIndicator(modifier = Modifier.size(42.dp), color = scheme.onPrimary)
                } else AuralIcon(
                    imageVector = if (state.isPlaying) AuralIcons.Pause else AuralIcons.Play,
                    contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(36.dp)
                )
            }
            IconButton(onClick = {
                if (song.isPodcastEpisode) actions.seekRelativeMs(30_000L)
                else actions.next()
            }) {
                if (song.isPodcastEpisode) {
                    Box(Modifier.size(48.dp)) {
                        AuralIcon(AuralIcons.FastForward, "Adelantar 30 segundos",
                            tint = scheme.onSurface,
                            modifier = Modifier.align(Alignment.TopCenter).size(32.dp))
                        Text("+30", style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.BottomCenter))
                    }
                } else AuralIcon(AuralIcons.SkipNext, "Siguiente",
                    tint = scheme.onSurface, modifier = Modifier.size(36.dp))
            }
            // La cola vive fija a la derecha: aquí manda aA.
            Text(
                text = "aA",
                color = scheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                modifier = Modifier.clickable { showLyricFont = true }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
    val volumeBlock: @Composable () -> Unit = {
        // Volumen
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = { actions.toggleMute() }) {
                AuralIcon(
                    imageVector = if (state.muted || state.volume == 0) LucideIcons.VolumeX else LucideIcons.Volume2,
                    contentDescription = if (state.muted) "Activar sonido" else "Silenciar",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Slider(
                value = state.volume / 100f,
                onValueChange = { actions.setVolume((it * 100).roundToInt().coerceIn(0, 100)) },
                modifier = Modifier.width(180.dp),
                colors = SliderDefaults.colors(
                    thumbColor = scheme.primary,
                    activeTrackColor = scheme.primary,
                    inactiveTrackColor = scheme.outlineVariant
                )
            )
            Text(
                text = "${state.volume}%",
                color = scheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.width(44.dp)
            )
        }
    }

    val fixedQueueListState = rememberLazyListState()
    val fixedQueueReorder = rememberReorderableLazyListState(fixedQueueListState) { from, to ->
        if (from.index in state.queue.indices && to.index in state.queue.indices) {
            queueUndo = state.queue to state.currentIndex
            queueUndoLabel = "Cola reordenada"
            actions.moveQueueItem(from.index, to.index)
        }
    }
    // Dos columnas siempre (el ancho mínimo de la ventana, 960 dp,
    // alcanza para ambas): carrusel + controles a la izquierda,
    // letra a la derecha. Proporciones: el contenido se centra con
    // ancho máximo (en ventana ancha no se estira de borde a borde)
    // y la portada se acota por alto y ancho sin aplastar la letra.
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
            .focusRequester(coverFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                // Flechas del teclado: página vecina del carrusel
                // (no con un diálogo abierto encima).
                val dialogOpen = showMenu || showQueue || showTimer ||
                    showSpeed || showEqualizer || showCoverPicker ||
                    showEditMetadata || showLyricsPicker || showShare ||
                    showPlaylists || showDeleteConfirm || showLyricCard ||
                    showNowPlayingCard || showOffsetDialog
                if (dialogOpen || event.type != KeyEventType.KeyDown) {
                    false
                } else when (event.key) {
                    Key.DirectionRight -> {
                        scope.launch {
                            val target = (coverPagerState.currentPage + 1)
                                .coerceAtMost(latestCoverWindow.lastIndex)
                            if (target != coverPagerState.currentPage) {
                                coverPagerState.animateScrollToPage(target)
                            }
                        }
                        true
                    }
                    Key.DirectionLeft -> {
                        scope.launch {
                            val target = (coverPagerState.currentPage - 1)
                                .coerceAtLeast(0)
                            if (target != coverPagerState.currentPage) {
                                coverPagerState.animateScrollToPage(target)
                            }
                        }
                        true
                    }
                    else -> false
                }
            }
    ) {
        NowPlayingAmbientBackground(palette = palette)
        // Captura explícita: dentro de Column/Row el receptor
        // implícito tapa el de BoxWithConstraints y maxWidth
        // deja de resolver (Windows #53).
        val windowWidth = maxWidth
        // Al ensanchar, la cola pasa a fija: la hoja estrecha se
        // cierra sola para no duplicarla.
        LaunchedEffect(windowWidth >= 1100.dp) {
            if (windowWidth >= 1100.dp) showQueue = false
        }
        val contentWidth = minOf(windowWidth, 1680.dp)
        val coverSize = minOf(maxHeight * 0.54f, contentWidth * 0.32f)
            .coerceIn(220.dp, 540.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 1680.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---- Barra superior: cerrar + indicador + menú ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    AuralIcon(
                        imageVector = LucideIcons.ChevronDown,
                        contentDescription = "Cerrar",
                        tint = scheme.onSurface
                    )
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when {
                            state.streamLabel != null -> "REPRODUCIENDO AHORA · ${state.streamLabel}"
                            else -> "REPRODUCIENDO AHORA"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                    sessionLabel?.let { label ->
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(scheme.primary))
                            Text(label, style = MaterialTheme.typography.labelSmall,
                                color = scheme.primary, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        AuralIcon(
                            imageVector = LucideIcons.EllipsisVertical,
                            contentDescription = "Opciones",
                            tint = scheme.onSurface
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(scheme.surfaceContainerHigh)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Agregar a la lista de reproducción") },
                            leadingIcon = { AuralIcon(LucideIcons.ListPlus, null) },
                            onClick = { showMenu = false; showPlaylists = true }
                        )
                        if (!song.isPodcastEpisode) {
                            DropdownMenuItem(
                                text = { Text(if (sessionLabel != null) "Aural Party" else "Empezar Aural Party") },
                                leadingIcon = { AuralIcon(AuralIcons.People, null) },
                                onClick = { showMenu = false; onOpenParty() }
                            )
                        }
                        if (song.isOnline) {
                            val downloadKey = song.onlineId ?: song.streamUrl
                            val download = state.downloads.firstOrNull { it.videoId == downloadKey }
                            val downloading = download?.status == DownloadStatus.DOWNLOADING ||
                                download?.status == DownloadStatus.QUEUED
                            DropdownMenuItem(
                                text = { Text(when {
                                    downloading -> "Cancelar descarga · ${((download?.progress ?: 0f) * 100).toInt()}%"
                                    download?.status == DownloadStatus.DONE -> "Descargada"
                                    else -> "Descargar"
                                }) },
                                leadingIcon = { AuralIcon(
                                    if (downloading) LucideIcons.X else LucideIcons.Download, null) },
                                enabled = download?.status != DownloadStatus.DONE,
                                onClick = {
                                    showMenu = false
                                    when {
                                        downloading && downloadKey != null -> actions.cancelDownload(downloadKey)
                                        song.onlineId != null -> actions.downloadYouTube(
                                            YoutubeResult(song.onlineId, song.title, song.artist,
                                                song.durationMs / 1000L, song.coverUrl))
                                        else -> actions.downloadDirect(song)
                                    }
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    when {
                                        state.sleepMinutes != null ->
                                            "Temporizador: ${state.sleepMinutes} min"
                                        state.stopMode == StopMode.SONG ->
                                            "Temporizador: al terminar la canción"
                                        state.stopMode == StopMode.QUEUE ->
                                            "Temporizador: al terminar la lista"
                                        else -> "Temporizador de suspensión"
                                    }
                                )
                            },
                            leadingIcon = { AuralIcon(LucideIcons.Timer, null) },
                            onClick = { showMenu = false; showTimer = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Velocidad de reproducción") },
                            leadingIcon = { AuralIcon(LucideIcons.Gauge, null) },
                            onClick = { showMenu = false; showSpeed = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Ecualizador") },
                            leadingIcon = { AuralIcon(LucideIcons.SlidersHorizontal, null) },
                            onClick = { showMenu = false; showEqualizer = true }
                        )
                        if (!song.isOnline) DropdownMenuItem(
                            text = { Text("Cambiar portada") },
                            leadingIcon = { AuralIcon(LucideIcons.Image, null) },
                            onClick = { showMenu = false; showCoverPicker = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Información de la canción") },
                            leadingIcon = { AuralIcon(LucideIcons.Info, null) },
                            onClick = { showMenu = false; showSongInfo = true }
                        )
                        if (!song.isOnline) DropdownMenuItem(
                            text = { Text("Editar información") },
                            leadingIcon = { AuralIcon(LucideIcons.Pencil, null) },
                            onClick = { showMenu = false; showEditMetadata = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Agregar letra") },
                            leadingIcon = { AuralIcon(LucideIcons.Music, null) },
                            onClick = { showMenu = false; lyricsError = null; showLyricsPicker = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Compartir") },
                            leadingIcon = { AuralIcon(LucideIcons.Share2, null) },
                            onClick = { showMenu = false; showShare = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Eliminar de la cola") },
                            leadingIcon = { AuralIcon(LucideIcons.CircleMinus, null) },
                            onClick = {
                                showMenu = false
                                if (state.currentIndex >= 0) {
                                    queueUndo = state.queue to state.currentIndex
                                    queueUndoLabel = "Quitada de la cola"
                                    actions.removeFromQueue(state.currentIndex)
                                }
                            }
                        )
                        if (!song.isOnline) DropdownMenuItem(
                            text = { Text("Eliminar canción", color = scheme.error) },
                            leadingIcon = {
                                AuralIcon(LucideIcons.Trash2, null, tint = scheme.error)
                            },
                            onClick = { showMenu = false; showDeleteConfirm = true }
                        )
                    }
                }
            }

            // Inmersivo PC: portada/controles, letra grande y cola
            // visible en ventana ancha. Esc vuelve (shell).
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(if (windowWidth >= 1100.dp) 0.36f else 0.42f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    coverBlock(coverSize)
                    Spacer(Modifier.height(16.dp))
                    titleBlock()
                    Spacer(Modifier.height(8.dp))
                    seekBlock()
                    Spacer(Modifier.height(8.dp))
                    transportBlock()
                    Spacer(Modifier.height(16.dp))
                    volumeBlock()
                }
                Spacer(Modifier.width(24.dp))
                Column(
                    modifier = Modifier.weight(if (windowWidth >= 1100.dp) 0.43f else 0.58f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Cabecera de la letra: pantalla completa (ahí vive
                    // el ajuste de sincronía, como en Android).
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Letra",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        // Ventana estrecha: la cola no cabe fija, pero
                        // sigue accesible desde aquí en su hoja.
                        if (windowWidth < 1100.dp) {
                            Text(
                                text = "Cola · ${state.queue.size}",
                                color = scheme.primary, fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { showQueue = true }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                        if (lrcLines.isNotEmpty()) {
                            val cur = lrcLines.getOrNull(currentLineIndex)
                            AuralIcon(LucideIcons.Mic, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Text(
                                text = when {
                                    cur?.hasRealWordSync == true -> "Destello real"
                                    lyricsSynced -> "Destello aproximado"
                                    else -> ""
                                },
                                color = scheme.onSurfaceVariant, fontSize = 12.sp,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                            AuralIcon(LucideIcons.Languages, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (translating) "Traduciendo…"
                                    else if (showTranslation) "Ocultar traducción"
                                    else "Traducir",
                                color = scheme.primary, fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    if (showTranslation) {
                                        showTranslation = false
                                    } else if (translationLines != null) {
                                        showTranslation = true
                                    } else if (!translating) {
                                        translating = true
                                        scope.launch {
                                            val result = OnlineLyricsTranslator.translate(
                                                song.filePath, lrcLines.map { it.text })
                                            translating = false
                                            when (result) {
                                                is LyricsTranslationResult.Success -> {
                                                    translationLines = result.translation.lines
                                                    showTranslation = true
                                                }
                                                is LyricsTranslationResult.Failure ->
                                                    onNotice("No se pudo traducir ahora.")
                                            }
                                        }
                                    }
                                }.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                            AuralIcon(LucideIcons.BookOpen, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Significado",
                                color = scheme.primary, fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    showMeaning = true
                                    if (meaningText == null && !meaningLoading) {
                                        meaningLoading = true
                                        scope.launch {
                                            meaningText = actions.loadMeaning(song)
                                            meaningLoading = false
                                        }
                                    }
                                }.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                            Text(
                                text = "Ajustar sincronía",
                                color = scheme.primary, fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { showOffsetDialog = true }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                            Text(
                                text = "Pantalla completa",
                                color = scheme.primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable { showFullscreenLyrics = true }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                    lyricsBlock(Modifier.weight(1f))
                }
                if (windowWidth >= 1100.dp) {
                    Spacer(Modifier.width(18.dp))
                    Column(
                        modifier = Modifier.weight(0.21f).fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(scheme.surface.copy(alpha = 0.72f))
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Cola", style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold, color = scheme.onSurface,
                                modifier = Modifier.weight(1f))
                            Text("${state.queue.size}", color = scheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        if (state.queue.isEmpty()) {
                            Text("Sin cola todavía.", color = scheme.onSurfaceVariant)
                        } else {
                            LazyColumn(state = fixedQueueListState, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                itemsIndexed(state.queue, key = { index, item -> "$index-${item.filePath}" }) { index, item ->
                                    ReorderableItem(fixedQueueReorder, key = "$index-${item.filePath}") { isDragging ->
                                    Row(
                                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                            .background(if (index == state.currentIndex)
                                                scheme.primary.copy(alpha = 0.16f) else Color.Transparent)
                                            .clickable { actions.playQueueIndex(index) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CoverArt(bitmap = rememberCoverImage(item, actions::loadCoverBytes),
                                            modifier = Modifier.size(40.dp), cornerRadius = 9.dp, showBorder = false)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(item.title, fontWeight = if (index == state.currentIndex)
                                                FontWeight.Bold else FontWeight.Normal,
                                                color = scheme.onSurface, maxLines = 1,
                                                overflow = TextOverflow.Ellipsis)
                                            Text(item.artist, color = scheme.onSurfaceVariant,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (index == state.currentIndex) {
                                            AuralIcon(LucideIcons.AudioLines, null, tint = scheme.primary,
                                                modifier = Modifier.size(18.dp))
                                        }
                                        AuralIcon(LucideIcons.GripHorizontal, "Arrastrar para reordenar",
                                            tint = scheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp).draggableHandle())
                                        IconButton(onClick = {
                                            queueUndo = state.queue to state.currentIndex
                                            queueUndoLabel = "Quitada de la cola"
                                            actions.removeFromQueue(index)
                                        }, modifier = Modifier.size(30.dp)) {
                                            AuralIcon(AuralIcons.Close, "Quitar de la cola",
                                                modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Text("Esc para volver · F11 inmersivo", color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall)
        }

        if (queueUndo != null && windowWidth >= 1100.dp) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(scheme.surfaceContainerHigh)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(queueUndoLabel, color = scheme.onSurface)
                Spacer(Modifier.width(12.dp))
                TextButton(onClick = {
                    queueUndo?.let { (q, idx) -> actions.restoreQueue(q, idx) }
                    queueUndo = null
                }) { Text("Deshacer") }
                TextButton(onClick = { queueUndo = null }) { Text("Cerrar") }
            }
        }
        if (showMeaning) {
            AlertDialog(
                onDismissRequest = { showMeaning = false },
                title = { Text("Significado") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            when {
                                meaningLoading -> "Buscando el significado…"
                                meaningText != null -> meaningText!!
                                else -> "No se encontró el significado de esta canción. " +
                                    "Para mejores resultados, la canción debe tener " +
                                    "artista y título correctos.\n\nFuente: Letras.com"
                            },
                            fontSize = 15.sp * state.lyricFontScale
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showMeaning = false }) { Text("Cerrar") }
                }
            )
        }

        // ---- Cola (solo ventana estrecha; en ancha vive fija) ----
        if (showQueue) {
            QueueSheet(
                queue = state.queue,
                currentIndex = state.currentIndex,
                loadCoverBytes = actions::loadCoverBytes,
                onPlay = { index -> actions.playQueueIndex(index) },
                onRemove = { index ->
                    queueUndo = state.queue to state.currentIndex
                    queueUndoLabel = "Quitada de la cola"
                    actions.removeFromQueue(index)
                },
                onMove = { from, to ->
                    queueUndo = state.queue to state.currentIndex
                    queueUndoLabel = "Cola reordenada"
                    actions.moveQueueItem(from, to)
                },
                onDismiss = { showQueue = false },
                undoLabel = if (queueUndo != null) queueUndoLabel else null,
                onUndo = {
                    queueUndo?.let { (q, idx) -> actions.restoreQueue(q, idx) }
                    queueUndo = null
                }
            )
        }

        // ---- Letra a pantalla completa ----
        // Aquí (y solo aquí) vive «Ajustar sincronía», como en
        // Android; también la entrada a la Lyric Card.
        if (showFullscreenLyrics) {
            FullscreenLyrics(
                song = song,
                lines = lrcLines,
                currentLineIndex = currentLineIndex,
                lyricsDark = lyricsDark,
                onAdjustSync = { showOffsetDialog = true },
                onShareCard = {
                    cardLinkDefaultOn = false
                    showLyricCard = true
                },
                onDismiss = { showFullscreenLyrics = false }
            )
        }
    }

    // ---- Diálogos del menú ----
    if (showPlaylists) {
        AddToPlaylistDialog(
            songs = listOf(song),
            playlists = state.playlists,
            onAdd = { id -> actions.addToPlaylist(id, song); showPlaylists = false },
            onCreateAndAdd = { name -> actions.createPlaylistAndAdd(name, song); showPlaylists = false },
            onDismiss = { showPlaylists = false }
        )
    }
    if (showTimer) {
        SleepTimerDialog(
            sleepMinutes = state.sleepMinutes,
            stopMode = state.stopMode,
            onMinutes = { actions.startSleepTimer(it) },
            onStopMode = { actions.setStopMode(it) },
            onCancelTimer = { actions.cancelSleepTimer() },
            onDismiss = { showTimer = false }
        )
    }
    if (showSpeed) {
        SpeedDialog(
            currentSpeed = state.playbackSpeed,
            onSelect = { actions.setPlaybackSpeed(it) },
            onDismiss = { showSpeed = false }
        )
    }
    if (showEqualizer) {
        EqualizerDialog(
            enabled = state.eqEnabled,
            preamp = state.eqPreamp,
            amps = state.eqAmps,
            bandFrequencies = state.eqBandFrequencies,
            onApply = { enabled, preamp, amps -> actions.applyEqualizer(enabled, preamp, amps) },
            onDismiss = { showEqualizer = false }
        )
    }
    if (showCoverPicker) {
        CoverPickerDialog(
            artist = song.artist,
            title = song.title,
            hasCustom = actions.hasCustomCover(song),
            onSelect = { url ->
                scope.launch {
                    if (actions.saveCoverFromUrl(song, url)) {
                        forgetCoverImage(song)
                        onNotice("Portada actualizada")
                    } else {
                        onNotice("No se pudo descargar la portada")
                    }
                }
            },
            onPickFromGallery = {
                if (actions.pickCustomCover(song)) {
                    forgetCoverImage(song)
                    onNotice("Portada actualizada")
                }
            },
            onRemove = {
                actions.removeCustomCover(song)
                forgetCoverImage(song)
                onNotice("Portada quitada")
            },
            onDismiss = { showCoverPicker = false }
        )
    }
    if (showEditMetadata) {
        EditMetadataDialog(
            initialTitle = song.title,
            initialArtist = song.artist,
            initialAlbum = song.album,
            onSave = { title, artist, album ->
                when (actions.editMetadata(song, title, artist, album)) {
                    EditResult.SAVED_FILE -> onNotice("Guardado en el archivo")
                    EditResult.SAVED_OVERLAY -> onNotice("Guardado solo en AuralPlayer")
                    EditResult.FAILED -> onNotice("No se pudo guardar")
                }
            },
            onDismiss = { showEditMetadata = false }
        )
    }
    if (showLyricsPicker) {
        LyricsPickerDialog(
            initialTrack = song.title,
            initialArtist = song.artist,
            isSearching = searchingLyrics,
            errorMessage = lyricsError,
            onSearch = { track, artist ->
                searchingLyrics = true
                lyricsError = null
                scope.launch {
                    val ok = runCatching {
                        actions.searchAndSaveLyrics(song, track, artist)
                    }.getOrDefault(false)
                    searchingLyrics = false
                    if (ok) {
                        showLyricsPicker = false
                        lyricsReload++
                    } else {
                        lyricsError = "No se encontró la letra. Prueba con otro nombre."
                    }
                }
            },
            onPickFile = {
                if (actions.pickLrcFile(song)) {
                    showLyricsPicker = false
                    lyricsReload++
                }
            },
            onDismiss = { showLyricsPicker = false }
        )
    }
    if (showShare) {
        ShareDialog(
            song = song,
            hasLyrics = lrcLines.isNotEmpty(),
            onCopyLink = {
                actions.copyText(AuralLink.shareText(song.title, song.artist))
                onNotice("Enlace copiado")
            },
            onShareCard = { withLink ->
                cardLinkDefaultOn = withLink
                showLyricCard = true
            },
            onShareNowPlaying = { withLink ->
                nowPlayingLinkDefaultOn = withLink
                showNowPlayingCard = true
            },
            onShareShort = {
                onNotice("Aural Short en PC llega en un bloque siguiente; " +
                    "el exportador de video es de Android y no se finge aquí.")
            },
            onReveal = { actions.revealInExplorer(song.filePath) },
            onDismiss = { showShare = false }
        )
    }
    if (showLyricCard) {
        LyricCardSheet(
            title = song.title,
            artist = song.artist,
            coverBitmap = coverBitmap,
            autoBackground = palette.firstOrNull(),
            lines = lrcLines.map { it.text }.filter { it.isNotBlank() },
            linkText = AuralLink.shareText(song.title, song.artist),
            linkDefaultOn = cardLinkDefaultOn,
            onExport = { png, extraText ->
                actions.saveCardImage(png, "aural-letra.png", extraText)
            },
            onNotice = onNotice,
            onDismiss = { showLyricCard = false }
        )
    }
    if (showNowPlayingCard) {
        NowPlayingCardSheet(
            title = song.title,
            artist = song.artist,
            coverBitmap = coverBitmap,
            accentColor = scheme.primary,
            linkText = AuralLink.shareText(song.title, song.artist),
            linkDefaultOn = nowPlayingLinkDefaultOn,
            onExport = { png, extraText ->
                actions.saveCardImage(png, "aural-escuchando.png", extraText)
            },
            onNotice = onNotice,
            onDismiss = { showNowPlayingCard = false }
        )
    }
    if (showOffsetDialog) {
        LyricOffsetDialog(
            offsetMs = lyricOffsetMs,
            onOffsetChange = { ms ->
                lyricOffsetMs = ms
                actions.setLyricOffsetMs(song, ms)
            },
            onDismiss = { showOffsetDialog = false }
        )
    }
    if (showSongInfo) {
        SongInfoPcDialog(song, state.streamLabel) { showSongInfo = false }
    }
    if (showLyricFont) {
        LyricFontDialog(state.lyricFontScale,
            onSelect = { actions.setLyricFontScale(it) },
            onDismiss = { showLyricFont = false })
    }
    if (showDeleteConfirm) {
        DeleteSongDialog(
            song = song,
            onConfirm = { actions.deleteSongs(listOf(song)) },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

/**
 * Letra a pantalla completa: líneas grandes centradas, la actual
 * resaltada (con el offset aplicado) y auto-scroll suave. La letra
 * plana no resalta ni se desplaza sola. «Ajustar sincronía» y la
 * Lyric Card viven aquí, como en Android.
 */
@Composable
private fun FullscreenLyrics(
    song: Song,
    lines: List<LrcLine>,
    currentLineIndex: Int,
    lyricsDark: Boolean,
    onAdjustSync: () -> Unit,
    onShareCard: () -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    LaunchedEffect(currentLineIndex) {
        if (currentLineIndex < 0) return@LaunchedEffect
        val visible = listState.layoutInfo.visibleItemsInfo.map { it.index }
        if (currentLineIndex !in visible) {
            listState.animateScrollToItem(currentLineIndex.coerceAtLeast(0))
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .align(Alignment.Center)
                .padding(horizontal = 32.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    AuralIcon(
                        imageVector = LucideIcons.ChevronDown,
                        contentDescription = "Cerrar letra",
                        tint = scheme.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Ajustar sincronía",
                    color = scheme.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { onAdjustSync() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
                IconButton(onClick = onShareCard) {
                    AuralIcon(
                        imageVector = LucideIcons.Share2,
                        contentDescription = "Compartir tarjeta de letra",
                        tint = scheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                itemsIndexed(
                    lines,
                    key = { index, line -> "$index-${line.timeMs}" }
                ) { index, line ->
                    val isCurrent = index == currentLineIndex
                    Text(
                        text = line.text,
                        style = if (isCurrent) {
                            MaterialTheme.typography.headlineMedium
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = if (isCurrent) FontWeight.Bold
                        else FontWeight.Normal,
                        color = when {
                            isCurrent && lyricsDark -> scheme.primary
                            isCurrent -> scheme.onBackground
                            lyricsDark -> Color.White.copy(alpha = 0.65f)
                            else -> Color.Black.copy(alpha = 0.65f)
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 16.dp)
                    )
                }
            }
        }
    }
}
