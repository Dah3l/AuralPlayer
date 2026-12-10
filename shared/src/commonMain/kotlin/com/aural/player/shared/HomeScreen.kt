// Pestaña Inicio de PC (Bloque 1): espejo del Inicio del móvil en el
// módulo shared. Orden: Para ti → Tus artistas favoritos → Escuchadas
// recientemente → tarjeta de la racha → Tu semana en Aural → Accesos
// rápidos. Sin hero de Sesión DJ ni Emisoras/Podcasts (llegan con su
// contenido). Proporciones de escritorio: el contenido vive en una
// columna centrada con ancho máximo (en ventana ancha no se estira de
// borde a borde), racha y semana van lado a lado cuando caben y
// apiladas en ventana estrecha, y los accesos rápidos pasan a 2×2.
package com.aural.player.shared

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.sin

@Composable
fun HomeScreen(
    stats: HomeStats?,
    songs: List<Song>,
    paraTiCards: List<MostPlayedCard>,
    loadCoverBytes: (Song) -> ByteArray?,
    onOpenArtist: (String) -> Unit,
    onPlayRecent: (List<Song>, Int) -> Unit,
    onPlayWeekTop: (Song) -> Unit,
    onShuffleAll: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenTop10: () -> Unit,
    onOpenDownloads: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val peekMarginPx = with(density) { 48.dp.toPx() }.toInt()
    fun peeking(key: String): Boolean {
        val info = listState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == key }
        return item != null &&
            item.offset + item.size > info.viewportStartOffset &&
            item.offset + peekMarginPx <= info.viewportEndOffset
    }
    val streakPeeking by remember {
        derivedStateOf { peeking("streak") || peeking("streak_week") }
    }
    val weekPeeking by remember {
        derivedStateOf { peeking("week") || peeking("streak_week") }
    }
    // El odómetro anima una sola vez por entrada a Inicio: al asomarse
    // la tarjeta queda enganchado y no se repite al salir y volver.
    var streakLatched by remember { mutableStateOf(false) }
    var weekLatched by remember { mutableStateOf(false) }
    LaunchedEffect(streakPeeking) { if (streakPeeking) streakLatched = true }
    LaunchedEffect(weekPeeking) { if (weekPeeking) weekLatched = true }

    val songsById = remember(songs) { songs.associateBy { it.id } }
    val recent = remember(stats, songsById) {
        stats?.recentSongs.orEmpty().mapNotNull { songsById[it.songId] }
            .distinctBy { it.id }
    }
    val weekTopSong = remember(stats, songsById) {
        stats?.week?.topSongs?.firstOrNull()?.let { songsById[it.songId] }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 900.dp
        val narrow = maxWidth < 560.dp
        val sidePad = if (narrow) 16.dp else 32.dp
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxHeight().widthIn(max = 1120.dp).fillMaxWidth(),
                // Carril derecho libre para la scrollbar (no tapa contenido).
                contentPadding = PaddingValues(
                    start = sidePad, end = sidePad + 16.dp, top = 8.dp, bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (paraTiCards.isNotEmpty()) {
                    item(key = "para_ti") {
                        // Sin padding propio: alinea con el resto de secciones.
                        MostPlayedSection(
                            cards = paraTiCards,
                            loadCoverBytes = loadCoverBytes,
                            horizontalPadding = 0.dp
                        )
                    }
                }
                item(key = "artists") {
                    FavoriteArtistsCard(
                        artists = stats?.topArtists.orEmpty(),
                        songsById = songsById,
                        loadCoverBytes = loadCoverBytes,
                        onOpenArtist = onOpenArtist
                    )
                }
                item(key = "recent") {
                    RecentlyPlayedRow(
                        recent = recent,
                        cardWidth = if (narrow) 112.dp else 132.dp,
                        loadCoverBytes = loadCoverBytes,
                        onPlay = { index -> onPlayRecent(recent, index) }
                    )
                }
                if (wide) {
                    item(key = "streak_week") {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Box(Modifier.weight(1f)) {
                                StreakCard(
                                    stats = stats,
                                    visible = streakPeeking || streakLatched,
                                    onListenNow = onShuffleAll
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                WeekCard(
                                    stats = stats,
                                    topSong = weekTopSong,
                                    visible = weekPeeking || weekLatched,
                                    loadCoverBytes = loadCoverBytes,
                                    onPlayTop = { weekTopSong?.let(onPlayWeekTop) }
                                )
                            }
                        }
                    }
                } else {
                    item(key = "streak") {
                        StreakCard(
                            stats = stats,
                            visible = streakPeeking || streakLatched,
                            onListenNow = onShuffleAll
                        )
                    }
                    item(key = "week") {
                        WeekCard(
                            stats = stats,
                            topSong = weekTopSong,
                            visible = weekPeeking || weekLatched,
                            loadCoverBytes = loadCoverBytes,
                            onPlayTop = { weekTopSong?.let(onPlayWeekTop) }
                        )
                    }
                }
                item(key = "quick") {
                    QuickActions(
                        twoByTwo = narrow,
                        onShuffleAll = onShuffleAll,
                        onOpenFavorites = onOpenFavorites,
                        onOpenTop10 = onOpenTop10,
                        onOpenDownloads = onOpenDownloads
                    )
                }
            }
            LazyListScrollbar(
                state = listState,
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private fun cardModifier(): Modifier = Modifier
    .fillMaxWidth()
    .clip(RoundedCornerShape(16.dp))

@Composable
private fun FavoriteArtistsCard(
    artists: List<TopArtist>,
    songsById: Map<Long, Song>,
    loadCoverBytes: (Song) -> ByteArray?,
    onOpenArtist: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        cardModifier()
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        SectionTitle("Tus artistas favoritos")
        Spacer(Modifier.height(4.dp))
        if (artists.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            EmptyHint("Escucha tu música y aquí saldrán tus artistas más escuchados.")
        }
        artists.forEach { artist ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenArtist(artist.name) }
                    .padding(vertical = 10.dp, horizontal = 4.dp)
            ) {
                val coverSong = artist.topSongId?.let { songsById[it] }
                Box(
                    Modifier.size(44.dp).clip(CircleShape)
                        .background(scheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        AuralIcons.MusicNote,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    val bitmap = rememberCoverImage(coverSong, loadCoverBytes)
                    if (bitmap != null) {
                        CoverArt(
                            bitmap = bitmap,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 22.dp,
                            showBorder = false
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        artist.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${artist.songCount} ${if (artist.songCount == 1) "canción" else "canciones"} · ${formatListenedTime(artist.seconds)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentlyPlayedRow(
    recent: List<Song>,
    cardWidth: androidx.compose.ui.unit.Dp,
    loadCoverBytes: (Song) -> ByteArray?,
    onPlay: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        SectionTitle("Escuchadas recientemente")
        Spacer(Modifier.height(12.dp))
        if (recent.isEmpty()) {
            EmptyHint("Lo que escuches aparecerá aquí.")
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(recent, key = { _, song -> song.id }) { index, song ->
                    Column(
                        Modifier.width(cardWidth)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPlay(index) }
                            .padding(4.dp)
                    ) {
                        CoverArt(
                            bitmap = rememberCoverImage(song, loadCoverBytes),
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                            cornerRadius = 16.dp,
                            showBorder = false
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            song.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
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
                }
            }
        }
    }
}

/** Número odómetro: sube desde 0 cuando la tarjeta se asoma. */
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

@Composable
private fun StreakCard(
    stats: HomeStats?,
    visible: Boolean,
    onListenNow: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val primary = scheme.primary
    val current = stats?.streakCurrent ?: 0
    val record = stats?.streakRecord ?: 0
    val listenedToday = stats?.listenedToday == true
    val last7 = stats?.last7Days?.takeIf { it.size == 7 }
        ?: List(7) { false }
    Column(
        cardModifier()
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val flameScale by animateFloatAsState(
                targetValue = if (listenedToday) 1.08f else 1f,
                animationSpec = spring(
                    dampingRatio = 0.55f,
                    stiffness = 120f
                ),
                label = "streak_flame_pulse"
            )
            Box(
                Modifier.size(56.dp).scale(flameScale).clip(CircleShape)
                    .background(primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                AnimatedFlame(
                    alive = current > 0 && listenedToday,
                    atRisk = current > 0 && !listenedToday,
                    animate = visible,
                    modifier = Modifier.size(42.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    OdometerNumber(
                        value = current,
                        visible = visible,
                        style = MaterialTheme.typography.headlineMedium,
                        color = primary
                    )
                    Text(
                        " " + if (current == 1) "día de racha" else "días de racha",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                }
                Text(
                    text = when {
                        current == 0 -> "Escucha una canción y arranca tu racha"
                        listenedToday -> "Hoy ya cuenta ✓"
                        else -> "Escucha hoy para mantenerla"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }
            if (record > 0) {
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp))
                        .background(primary.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        "Récord $record",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val letters = remember { last7DayLetters() }
            last7.forEachIndexed { index, heard ->
                val isToday = index == last7.lastIndex
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(28.dp).clip(CircleShape)
                            .background(if (heard) primary else scheme.surfaceVariant)
                            .border(
                                width = if (isToday) 2.dp else 0.dp,
                                color = if (isToday) primary else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (heard) {
                            Icon(
                                AuralIcons.Check,
                                contentDescription = null,
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        letters.getOrElse(index) { "" },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) primary else scheme.onSurfaceVariant,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        val milestones = listOf(3, 7, 14, 30, 60, 100, 200, 365)
        val nextGoal = milestones.firstOrNull { it > current } ?: (current + 100)
        val progress = (current.toFloat() / nextGoal).coerceIn(0f, 1f)
        val animatedProgress by animateFloatAsState(
            targetValue = if (visible) progress else 0f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            label = "streak_goal"
        )
        Box(
            Modifier.fillMaxWidth().height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(scheme.surfaceVariant)
        ) {
            Box(
                Modifier.fillMaxWidth(animatedProgress).height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(primary)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Te faltan ${nextGoal - current} para $nextGoal días",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
        if (!listenedToday) {
            Spacer(Modifier.height(12.dp))
            Button(onClick = onListenNow, modifier = Modifier.fillMaxWidth()) {
                Text("Escuchar ahora")
            }
        }
    }
}

/** Letras L M X J V S D de los últimos 7 días (del más viejo a hoy). */
private fun last7DayLetters(): List<String> {
    val today = SystemDates.today()
    // Sakamoto: 0 = domingo … 6 = sábado.
    fun weekday(year: Int, month: Int, day: Int): Int {
        val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
        var y = year
        if (month < 3) y -= 1
        return (y + y / 4 - y / 100 + y / 400 + t[month - 1] + day) % 7
    }
    val letters = listOf("D", "L", "M", "X", "J", "V", "S")
    val todayDow = weekday(today.year, today.month, today.day)
    return (6 downTo 0).map { ago ->
        letters[((todayDow - ago) % 7 + 7) % 7]
    }
}

/** Llama de la racha (mismo dibujo del móvil, capas con balanceo). */
@Composable
private fun AnimatedFlame(
    alive: Boolean,
    atRisk: Boolean,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "flame")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "flame_phase"
    )
    val t = if (animate) phase else 0.25f
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val bottom = h * 0.96f
        val twoPi = (2.0 * Math.PI).toFloat()
        val intensity = when {
            alive -> 1f
            atRisk -> 0.75f
            else -> 0.5f
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF8A00).copy(alpha = 0.35f * intensity),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.62f),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(cx, h * 0.62f)
        )
        val swayOuter = sin(t * twoPi) * w * 0.07f
        val swayMid = sin(t * twoPi * 1.7f + 1.3f) * w * 0.05f
        val swayCore = sin(t * twoPi * 2.3f + 2.6f) * w * 0.03f
        val lift = sin(t * twoPi * 2f) * h * 0.03f
        val sx = w / 100f
        val sy = h / 120f
        fun silhouette(layer: Int, sway: Float): Path {
            fun px(x: Float, y: Float): Float =
                cx + (x - 50f) * sx + sway * ((116f - y) / 116f)
            fun py(y: Float): Float =
                bottom - (116f - y) * sy * intensity - lift * ((116f - y) / 116f)
            return Path().apply {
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
        val ember = !alive && !atRisk
        val outerColor = if (ember) Color(0xFF8D6E63) else Color(0xFFFF6D00)
        val midColor = if (ember) Color(0xFFA1887F) else Color(0xFFFFB300)
        val coreColor = if (ember) Color(0xFFBCAAA4) else Color(0xFFFFECB3)
        drawPath(
            silhouette(0, swayOuter),
            brush = Brush.verticalGradient(
                colors = listOf(
                    outerColor.copy(alpha = 0.95f),
                    outerColor.copy(alpha = 0.75f)
                )
            )
        )
        drawPath(silhouette(1, swayMid), color = midColor.copy(alpha = 0.95f))
        drawPath(silhouette(2, swayCore), color = coreColor)
        if (alive) {
            for (i in 0 until 5) {
                val p = (t + i * 0.21f) % 1f
                val ex = cx + sin(i * 2.3f) * w * 0.22f + sin(p * 6f + i) * w * 0.03f
                val ey = bottom - p * h * 0.92f
                drawCircle(
                    color = Color(0xFFFFB300).copy(alpha = (1f - p) * 0.85f),
                    radius = (2.6f - p * 1.4f).coerceAtLeast(0.8f),
                    center = Offset(ex, ey)
                )
            }
        }
    }
}

@Composable
private fun WeekCard(
    stats: HomeStats?,
    topSong: Song?,
    visible: Boolean,
    loadCoverBytes: (Song) -> ByteArray?,
    onPlayTop: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val primary = scheme.primary
    val week = stats?.week ?: WeekStats()
    Column(
        cardModifier()
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        SectionTitle("Tu semana en Aural")
        Spacer(Modifier.height(12.dp))
        if (week.totalSeconds <= 0L) {
            EmptyHint("Tu tiempo de escucha de la semana aparecerá aquí.")
        } else {
            val hours = (week.totalSeconds / 3600).toInt()
            val minutes = ((week.totalSeconds % 3600) / 60).toInt()
            Row(verticalAlignment = Alignment.Bottom) {
                OdometerNumber(
                    value = hours,
                    visible = visible,
                    style = MaterialTheme.typography.headlineMedium,
                    color = primary
                )
                Text(
                    " h ",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                OdometerNumber(
                    value = minutes,
                    visible = visible,
                    style = MaterialTheme.typography.headlineMedium,
                    color = primary
                )
                Text(
                    " min",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OdometerNumber(
                    value = week.distinctSongs,
                    visible = visible,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
                Text(
                    " ${if (week.distinctSongs == 1) "canción distinta" else "canciones distintas"} esta semana",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }
            val top = week.topSongs.firstOrNull()
            if (top != null && topSong != null) {
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPlayTop() }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                ) {
                    CoverArt(
                        bitmap = rememberCoverImage(topSong, loadCoverBytes),
                        modifier = Modifier.size(44.dp),
                        cornerRadius = 10.dp,
                        showBorder = false
                    )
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
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            top.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActions(
    twoByTwo: Boolean,
    onShuffleAll: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenTop10: () -> Unit,
    onOpenDownloads: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val buttons: List<Pair<String, @Composable () -> Unit>> = listOf(
        "Aleatorio" to {
            Icon(
                AuralIcons.Shuffle, contentDescription = null,
                tint = scheme.primary, modifier = Modifier.size(24.dp)
            )
        },
        "Favoritas" to {
            Icon(
                AuralIcons.Favorite, contentDescription = null,
                tint = scheme.primary, modifier = Modifier.size(24.dp)
            )
        },
        "Estadísticas" to {
            Text(
                "10",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.primary
            )
        },
        "Descargas" to {
            Icon(
                AuralIcons.Download, contentDescription = null,
                tint = scheme.primary, modifier = Modifier.size(24.dp)
            )
        }
    )
    val actions = listOf(onShuffleAll, onOpenFavorites, onOpenTop10, onOpenDownloads)
    if (twoByTwo) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (row in 0 until 2) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    for (col in 0 until 2) {
                        val i = row * 2 + col
                        QuickActionButton(
                            label = buttons[i].first,
                            onClick = actions[i],
                            modifier = Modifier.weight(1f),
                            icon = buttons[i].second
                        )
                    }
                }
            }
        }
    } else {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            buttons.forEachIndexed { i, (label, icon) ->
                QuickActionButton(
                    label = label,
                    onClick = actions[i],
                    modifier = Modifier.weight(1f),
                    icon = icon
                )
            }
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
    val scheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerLow)
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 14.dp)
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape)
                .background(scheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) { icon() }
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface
        )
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
