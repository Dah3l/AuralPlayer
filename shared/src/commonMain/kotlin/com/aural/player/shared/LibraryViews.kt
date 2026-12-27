// Vistas de la biblioteca compartidas: fila de canción, tarjeta de
// cuadrícula, vista de detalle (álbum/artista/playlist), sección
// "Para ti" y helpers (formato de tiempo, carpeta, playlist del día).
// Mismo aspecto y gestos que la app Android: clic, pulsación larga
// para multiselección y clic derecho para el menú en escritorio.
package com.aural.player.shared

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/** Milisegundos → "m:ss" (o "h:mm:ss" si pasa de una hora). */
fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val ss = seconds.toString().padStart(2, '0')
    return if (minutes >= 60) {
        val mm = (minutes % 60).toString().padStart(2, '0')
        "${minutes / 60}:$mm:$ss"
    } else {
        "$minutes:$ss"
    }
}

/** ¿La canción vive dentro de esta carpeta? (tolerante a / y \, sin importar mayúsculas). */
fun isInFolder(song: Song, folderPath: String): Boolean {
    val folder = folderPath.replace('\\', '/').trimEnd('/')
    val path = song.filePath.replace('\\', '/')
    return path.startsWith("$folder/", ignoreCase = true)
}

/**
 * Playlist del día: 30 canciones al azar, sembradas por la fecha, así
 * que todo el día sale la misma lista (igual que en Android).
 */
fun dailyPlaylist(songs: List<Song>): List<Song> {
    if (songs.isEmpty()) return emptyList()
    val today = SystemDates.today()
    val seed = (today.year * 10000 + today.month * 100 + today.day).toLong()
    return songs.shuffled(Random(seed)).take(30)
}

/**
 * Fila de canción como la de Android: portada 48dp, título + artista,
 * duración y ⋯. Clic = reproducir (o marcar en multiselección),
 * pulsación larga = entrar a multiselección, clic derecho = menú.
 */
@Composable
fun SongRow(
    song: Song,
    isPlaying: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onMenu: () -> Unit,
    loadCoverBytes: (Song) -> ByteArray?,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            // El clic derecho va ANTES del combinedClickable para que el
            // menú abra sin pelear con el clic normal.
            .pointerInput(song.filePath) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press &&
                            event.buttons.isSecondaryPressed
                        ) {
                            onMenu()
                        }
                    }
                }
            }
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) scheme.primary.copy(alpha = 0.12f) else Color.Transparent
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onClick() },
                modifier = Modifier.size(40.dp)
            )
        }
        CoverArt(
            bitmap = rememberCoverImage(song, loadCoverBytes),
            modifier = Modifier.size(48.dp),
            cornerRadius = 8.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isPlaying) scheme.primary else scheme.onSurface,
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
            text = formatTime(song.durationMs),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        IconButton(onClick = onMenu, modifier = Modifier.size(40.dp)) {
            AuralIcon(
                imageVector = LucideIcons.EllipsisVertical,
                contentDescription = "Opciones de ${song.title}",
                tint = scheme.onSurfaceVariant
            )
        }
    }
}

/** Lista de canciones con estado de scroll propio (la barra A-Z salta en él). */
@Composable
fun SongList(
    songs: List<Song>,
    listState: LazyListState,
    playingSongId: String?,
    selectionMode: Boolean,
    selectedSongs: Set<String>,
    onSongClick: (Song) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onSongMenu: (Song) -> Unit,
    loadCoverBytes: (Song) -> ByteArray?,
    modifier: Modifier = Modifier,
    /** Encabezado que se desplaza con la lista (en PC: la sección "Para ti"). */
    header: (@Composable () -> Unit)? = null,
    favorites: Set<String> = emptySet(),
    sortColumn: SongSortColumn = SongSortColumn.TITLE,
    sortAscending: Boolean = true,
    onSort: (SongSortColumn) -> Unit = {},
    onSongDoubleClick: (Song, Int) -> Unit = { song, _ -> onSongClick(song) },
    onToggleFavorite: (Song) -> Unit = {},
    onDragStart: (Song, Offset) -> Unit = { _, _ -> },
    onDrag: (Offset) -> Unit = {},
    onDragEnd: (Offset) -> Unit = {},
    onToggleSelectionMode: () -> Unit = {}
) {
    // La barra de desplazamiento de escritorio va a la derecha; la
    // barra A-Z (que vive fuera) deja 14 dp libres para no taparla.
    // El contenido deja 24 dp libres a la derecha para que la barra
    // respire y no tape los botones de acción de las filas.
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(end = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (header != null) {
                item { header() }
            }
            item {
                SongTableHeader(
                    sortColumn, sortAscending, onSort,
                    selectionMode = selectionMode,
                    onToggleSelectionMode = onToggleSelectionMode
                )
            }
            items(songs.size, key = { songs[it].filePath }) { index ->
                val song = songs[index]
                SongTableRow(
                    song = song,
                    index = index,
                    isPlaying = song.filePath == playingSongId,
                    selected = song.filePath in selectedSongs,
                    selectionMode = selectionMode,
                    isFavorite = song.filePath in favorites,
                    onClick = { onSongClick(song) },
                    onLongPress = { onSongLongPress(song) },
                    onMenu = { onSongMenu(song) },
                    onToggleFavorite = { onToggleFavorite(song) },
                    loadCoverBytes = loadCoverBytes,
                    onDragStart = onDragStart,
                    onDrag = onDrag,
                    onDragEnd = onDragEnd
                )
            }
        }
        LazyListScrollbar(
            state = listState,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
        )
    }
}

/** Tarjeta cuadrada de álbum/artista: portada + título + subtítulo. */
@Composable
fun MediaGridCard(
    title: String,
    subtitle: String,
    coverSong: Song?,
    loadCoverBytes: (Song) -> ByteArray?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDoubleClick: (() -> Unit)? = null,
    onPlay: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    onBounds: ((Rect) -> Unit)? = null,
    dropHighlighted: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f)
    Column(
        modifier = modifier
            .scale(scale)
            .onGloballyPositioned { coords -> onBounds?.invoke(coords.boundsInWindow()) }
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    dropHighlighted -> scheme.primary.copy(alpha = 0.18f)
                    hovered -> scheme.surfaceContainerHigh
                    else -> Color.Transparent
                }
            )
            .pointerInput(title, onMenu) {
                if (onMenu != null) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Press &&
                                event.buttons.isSecondaryPressed
                            ) onMenu()
                        }
                    }
                }
            }
            // Sin onDoubleClick: un clic abre al momento, sin esperar
            // al segundo; reproducir es el botón play al pasar el ratón.
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(6.dp)
    ) {
        Box {
            CoverArt(
                bitmap = rememberCoverImage(coverSong, loadCoverBytes),
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                cornerRadius = 12.dp
            )
            if (onPlay != null && hovered) {
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd)
                        .padding(8.dp).size(40.dp)
                        .clip(CircleShape)
                        .background(scheme.primary)
                        .clickable { onPlay() },
                    contentAlignment = Alignment.Center
                ) {
                    AuralIcon(
                        AuralIcons.Play,
                        contentDescription = "Reproducir $title",
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Vista de detalle (álbum, artista, playlist, favoritas…): portada
 * grande con degradados, título, botones Reproducir/Aleatorio y la
 * lista de canciones debajo.
 */

/** Periodo del filtro de Agregadas recientemente (igual que en Android, v1.0.9). */
enum class RecentPeriod(val label: String, val days: Long?) {
    WEEK("Esta semana", 7),
    MONTH("Este mes", 30),
    YEAR("Este año", 365),
    ALL("Todas", null);

    /** Milisegundos epoch a partir de los cuales cuenta una canción (null = sin límite). */
    fun cutoffMs(): Long? = days?.let {
        SystemDates.nowEpochMillis() - it * 86_400_000L
    }
}

/** Selector de periodo (dropdown) para Agregadas recientemente. */
@Composable
private fun PeriodFilterDropdown(
    period: RecentPeriod,
    onChange: (RecentPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        TextButton(
            onClick = { expanded = true },
            shape = CircleShape,
            modifier = Modifier.background(scheme.surfaceVariant, CircleShape)
        ) {
            Text(period.label, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            AuralIcon(
                imageVector = LucideIcons.ChevronDown,
                contentDescription = "Periodo",
                tint = scheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            RecentPeriod.entries.forEach { p ->
                DropdownMenuItem(
                    text = { Text(p.label, color = scheme.onSurface) },
                    onClick = { onChange(p); expanded = false }
                )
            }
        }
    }
}

@Composable
fun DrillView(
    title: String,
    subtitle: String,
    songs: List<Song>,
    coverSong: Song?,
    loadCoverBytes: (Song) -> ByteArray?,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onSongMenu: (Song) -> Unit,
    playingSongId: String?,
    selectionMode: Boolean,
    selectedSongs: Set<String>,
    modifier: Modifier = Modifier,
    onAddClick: (() -> Unit)? = null,
    recentPeriod: RecentPeriod? = null,
    onRecentPeriodChange: (RecentPeriod) -> Unit = {},
    extraActions: @Composable RowScope.() -> Unit = {},
    favorites: Set<String> = emptySet(),
    sortColumn: SongSortColumn = SongSortColumn.TITLE,
    sortAscending: Boolean = true,
    onSort: (SongSortColumn) -> Unit = {},
    onSongDoubleClick: (Song, Int) -> Unit = { song, _ -> onSongClick(song) },
    onToggleFavorite: (Song) -> Unit = {},
    onDragStart: (Song, Offset) -> Unit = { _, _ -> },
    onDrag: (Offset) -> Unit = {},
    onDragEnd: (Offset) -> Unit = {},
    onToggleSelectionMode: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    // Paleta de la portada de la cabecera para el fondo mesh.
    val coverBitmap = rememberCoverImage(coverSong, loadCoverBytes)
    val palette = remember(coverBitmap) { extractPalette(coverBitmap, scheme.primary) }
    // Colapso del encabezado: al subir, la barra superior fija muestra
    // retroceder + portada + info de la sección (igual que en el móvil).
    // La altura del encabezado se lee del primer ítem visible.
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else {
                val headerPx = listState.layoutInfo.visibleItemsInfo
                    .firstOrNull { it.index == 0 }?.size ?: 1
                (listState.firstVisibleItemScrollOffset / headerPx.toFloat())
                    .coerceIn(0f, 1f)
            }
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(end = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            // La fila de retroceso va plana, sin mesh.
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(start = 8.dp, end = 20.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(40.dp)
                ) {
                    AuralIcon(
                        imageVector = LucideIcons.ArrowLeft,
                        contentDescription = "Volver",
                        tint = scheme.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            // ---- Mesh SOLO en la zona de portada + título: la lista,
            // la fila de retroceso y los botones quedan planos como
            // antes. El clipToBounds recorta las manchas a esta zona
            // (sin él, los círculos se veían detrás de la lista). ----
            Box(modifier = Modifier.fillMaxWidth().clipToBounds()) {
                NowPlayingAmbientBackground(
                    palette = palette,
                    modifier = Modifier.matchParentSize()
                )
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(
                    bitmap = coverBitmap,
                    modifier = Modifier.size(220.dp),
                    cornerRadius = 16.dp,
                    showBorder = false
                )
                Spacer(Modifier.width(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle + if (songs.isNotEmpty()) {
                            " · " + formatTime(songs.sumOf { it.durationMs })
                        } else "",

                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            }
            // ---- Botones: reproducir, aleatorio, extras ----
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.height(48.dp)
                        .clip(CircleShape)
                        .background(scheme.primary)
                        .clickable { onPlayAll() }
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuralIcon(
                        imageVector = AuralIcons.Play,
                        contentDescription = "Reproducir todo",
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Reproducir", color = scheme.onPrimary, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.height(48.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceVariant)
                        .clickable { onShuffle() }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuralIcon(
                        imageVector = LucideIcons.Shuffle,
                        contentDescription = "Aleatorio",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Aleatorio", color = scheme.onSurface, fontWeight = FontWeight.SemiBold)
                }
                if (onAddClick != null) {
                    IconButton(
                        onClick = onAddClick,
                        modifier = Modifier.size(52.dp)
                            .background(scheme.surfaceVariant, CircleShape)
                    ) {
                        AuralIcon(
                            imageVector = LucideIcons.Plus,
                            contentDescription = "Agregar canciones",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                if (recentPeriod != null) {
                    PeriodFilterDropdown(
                        period = recentPeriod,
                        onChange = onRecentPeriodChange
                    )
                }
                extraActions()
            }
        }
        if (songs.isEmpty()) {
            item {
                EmptyTabMessage(
                    message = "No hay canciones aquí todavía.",
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
                )
            }
        } else {
            item {
                SongTableHeader(
                    sortColumn, sortAscending, onSort,
                    selectionMode = selectionMode,
                    onToggleSelectionMode = onToggleSelectionMode
                )
            }
            items(songs.size, key = { songs[it].filePath }) { index ->
                val song = songs[index]
                SongTableRow(
                    song = song,
                    index = index,
                    isPlaying = song.filePath == playingSongId,
                    selected = song.filePath in selectedSongs,
                    selectionMode = selectionMode,
                    isFavorite = song.filePath in favorites,
                    onClick = { onSongClick(song) },
                    onLongPress = { onSongLongPress(song) },
                    onMenu = { onSongMenu(song) },
                    onToggleFavorite = { onToggleFavorite(song) },
                    loadCoverBytes = loadCoverBytes,
                    onDragStart = onDragStart,
                    onDrag = onDrag,
                    onDragEnd = onDragEnd
                )
            }
        }
    }
        // Barra superior fija: aparece con fundido cuando el encabezado
        // se pierde al scrollear (igual que en el móvil).
        if (collapseFraction > 0.01f) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .background(scheme.surface.copy(alpha = collapseFraction))
                    .alpha(collapseFraction)
                    .padding(start = 8.dp, end = 24.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(40.dp)
                ) {
                    AuralIcon(
                        imageVector = LucideIcons.ArrowLeft,
                        contentDescription = "Volver",
                        tint = scheme.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }
                CoverArt(
                    bitmap = rememberCoverImage(coverSong, loadCoverBytes),
                    modifier = Modifier.size(40.dp),
                    cornerRadius = 8.dp,
                    showBorder = false
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        LazyListScrollbar(
            state = listState,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
        )
    }
}

/** Una tarjeta de la sección "Para ti". */
data class MostPlayedCard(
    val title: String,
    val subtitle: String,
    val coverSong: Song?,
    val onOpen: () -> Unit,
    val onPlay: () -> Unit
)

/**
 * Sección "Para ti": tarjetas pequeñas, tipo Spotify — caben las
 * que entren en una fila; si hay menos, solo las disponibles.
 */
@Composable
fun MostPlayedSection(
    cards: List<MostPlayedCard>,
    loadCoverBytes: (Song) -> ByteArray?,
    modifier: Modifier = Modifier,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp
) {
    if (cards.isEmpty()) return
    BoxWithConstraints(modifier = modifier.fillMaxWidth().padding(horizontal = horizontalPadding)) {
        val cardSize = 148.dp
        val spacing = 12.dp
        // Cuántas caben en una fila (al menos 1).
        val count = ((maxWidth + spacing) / (cardSize + spacing)).toInt().coerceAtLeast(1)
        val shown = cards.take(count)
        Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Para ti",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally)
        ) {
            shown.forEach { card ->
                Box(
                    modifier = Modifier.size(cardSize)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { card.onOpen() }
                ) {
                    CoverArt(
                        bitmap = rememberCoverImage(card.coverSong, loadCoverBytes),
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 12.dp,
                        showBorder = false
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Black.copy(alpha = 0.8f)
                                )
                            )
                        )
                    )
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart)
                            .padding(8.dp)
                            .padding(end = 40.dp)
                    ) {
                        Text(
                            text = card.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = card.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier.align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { card.onPlay() },
                        contentAlignment = Alignment.Center
                    ) {
                        AuralIcon(
                            imageVector = AuralIcons.Play,
                            contentDescription = "Reproducir ${card.title}",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
    }
}

/** Mensaje centrado para una pestaña o lista vacía. */
@Composable
fun EmptyTabMessage(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp)
        )
    }
}


/** Columnas ordenables de la tabla PC de canciones. */
enum class SongSortColumn(val label: String) {
    TITLE("Título"),
    ARTIST("Artista"),
    ALBUM("Álbum"),
    DURATION("Duración"),
    FORMAT("Formato")
}

/** Formato real desde la extensión del archivo (MP3, FLAC, M4A…). */
fun songFormat(song: Song): String =
    song.filePath.substringAfterLast('.', "")
        .takeIf { it.isNotBlank() && it.length <= 5 }
        ?.uppercase() ?: "—"

/** Orden de la tabla PC; título como desempate estable. */
fun sortedSongs(
    songs: List<Song>,
    column: SongSortColumn,
    ascending: Boolean
): List<Song> {
    val comparator: Comparator<Song> = when (column) {
        SongSortColumn.TITLE -> compareBy({ it.title.lowercase() }, { it.artist.lowercase() })
        SongSortColumn.ARTIST -> compareBy({ it.artist.lowercase() }, { it.title.lowercase() })
        SongSortColumn.ALBUM -> compareBy({ it.album.lowercase() }, { it.title.lowercase() })
        SongSortColumn.DURATION -> compareBy({ it.durationMs }, { it.title.lowercase() })
        SongSortColumn.FORMAT -> compareBy({ songFormat(it) }, { it.title.lowercase() })
    }
    val sorted = songs.sortedWith(comparator)
    return if (ascending) sorted else sorted.reversed()
}

/** Cabecera de la tabla PC: clic ordena, clic otra vez invierte. */
@Composable
fun SongTableHeader(
    sortColumn: SongSortColumn,
    sortAscending: Boolean,
    onSort: (SongSortColumn) -> Unit,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    onToggleSelectionMode: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth()
            .padding(
                start = if (selectionMode) 92.dp else 52.dp,
                end = 12.dp, top = 8.dp, bottom = 6.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SongSortColumn.entries.forEach { column ->
            val weight = when (column) {
                SongSortColumn.TITLE -> 3f
                SongSortColumn.ARTIST, SongSortColumn.ALBUM -> 2f
                SongSortColumn.DURATION, SongSortColumn.FORMAT -> 0.8f
            }
            Row(
                modifier = Modifier.weight(weight)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSort(column) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = column.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (column == sortColumn) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (column == sortColumn) scheme.primary else scheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (column == sortColumn) {
                    Text(
                        text = if (sortAscending) " ↑" else " ↓",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.primary
                    )
                }
            }
        }
        // Botón directo de selección múltiple: entra/sale del modo
        // en el que un clic marca en vez de reproducir.
        Row(
            modifier = Modifier.clip(CircleShape)
                .background(
                    if (selectionMode) scheme.primary else scheme.surfaceVariant
                )
                .clickable { onToggleSelectionMode() }
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (selectionMode) "Listo" else "Seleccionar",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selectionMode) scheme.onPrimary
                else scheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
    Box(
        Modifier.fillMaxWidth().height(1.dp)
            .background(scheme.outlineVariant.copy(alpha = 0.6f))
    )
}

/**
 * Fila de tabla PC: un clic reproduce (en modo selección marca;
 * Ctrl suma, Shift rango, lo decide quien llama), pulsación larga
 * sin mover entra a selección, pulsación larga + arrastrar lleva
 * a playlist/cola y clic derecho abre el menú rico.
 */
@Composable
fun SongTableRow(
    song: Song,
    index: Int,
    isPlaying: Boolean,
    selected: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onMenu: () -> Unit,
    selectionMode: Boolean = false,
    onLongPress: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    loadCoverBytes: (Song) -> ByteArray?,
    modifier: Modifier = Modifier,
    onDragStart: (Song, Offset) -> Unit = { _, _ -> },
    onDrag: (Offset) -> Unit = {},
    onDragEnd: (Offset) -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var rowOrigin by remember(song.filePath) { mutableStateOf(Offset.Zero) }
    var dragCurrent by remember(song.filePath) { mutableStateOf(Offset.Zero) }
    var dragStartPos by remember(song.filePath) { mutableStateOf(Offset.Zero) }
    var dragActive by remember(song.filePath) { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth()
            .onGloballyPositioned { rowOrigin = it.positionInWindow() }
            .pointerInput(song.filePath) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press &&
                            event.buttons.isSecondaryPressed
                        ) onMenu()
                    }
                }
            }
            .pointerInput(song.filePath) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        // Aún no es arrastre: si suelta sin mover, es
                        // pulsación larga y entra a selección.
                        dragStartPos = rowOrigin + offset
                        dragCurrent = dragStartPos
                        dragActive = false
                    },
                    onDragEnd = {
                        if (dragActive) onDragEnd(dragCurrent) else onLongPress()
                        dragActive = false
                    },
                    onDragCancel = {
                        if (dragActive) onDragEnd(dragCurrent)
                        dragActive = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragCurrent += dragAmount
                        if (!dragActive &&
                            (dragCurrent - dragStartPos).getDistance() > 12.dp.toPx()
                        ) {
                            dragActive = true
                            onDragStart(song, dragCurrent)
                        }
                        if (dragActive) onDrag(dragCurrent)
                    }
                )
            }
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    selected -> scheme.primary.copy(alpha = 0.14f)
                    isPlaying -> scheme.primaryContainer.copy(alpha = 0.45f)
                    hovered -> scheme.surfaceContainerHigh
                    else -> Color.Transparent
                }
            )
            // Sin onDoubleClick: un clic actúa al momento, sin la
            // espera del doble clic.
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onClick() },
                modifier = Modifier.size(40.dp)
            )
        }
        CoverArt(
            bitmap = rememberCoverImage(song, loadCoverBytes),
            modifier = Modifier.size(40.dp),
            cornerRadius = 7.dp
        )
        Spacer(Modifier.width(10.dp))
        Row(
            modifier = Modifier.weight(3f).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isPlaying) {
                AuralIcon(
                    AuralIcons.Play,
                    contentDescription = "Sonando",
                    tint = scheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isPlaying || selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isPlaying) scheme.primary else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = song.artist.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(2f).padding(horizontal = 6.dp)
        )
        Text(
            text = song.album.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(2f).padding(horizontal = 6.dp)
        )
        Text(
            text = formatTime(song.durationMs),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.weight(0.8f).padding(horizontal = 6.dp)
        )
        Text(
            text = songFormat(song),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.weight(0.8f).padding(horizontal = 6.dp)
        )
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(40.dp)) {
            AuralIcon(
                imageVector = if (isFavorite) LucideIcons.HeartFilled else LucideIcons.Heart,
                contentDescription = if (isFavorite) "Quitar de Favoritas" else "Agregar a Favoritas",
                tint = if (isFavorite) scheme.error else scheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
        IconButton(onClick = onMenu, modifier = Modifier.size(40.dp)) {
            AuralIcon(
                imageVector = LucideIcons.EllipsisVertical,
                contentDescription = "Opciones de ${song.title}",
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/** Tabla PC completa con cabecera fija y scroll propio. */
@Composable
fun SongTable(
    songs: List<Song>,
    listState: LazyListState,
    playingSongId: String?,
    selectedSongs: Set<String>,
    favorites: Set<String>,
    sortColumn: SongSortColumn,
    sortAscending: Boolean,
    onSort: (SongSortColumn) -> Unit,
    onSongClick: (Song, Int) -> Unit,
    onSongMenu: (Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    loadCoverBytes: (Song) -> ByteArray?,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    onDragStart: (Song, Offset) -> Unit = { _, _ -> },
    onDrag: (Offset) -> Unit = {},
    onDragEnd: (Offset) -> Unit = {},
    onSongLongPress: (Song, Int) -> Unit = { _, _ -> },
    selectionMode: Boolean = false,
    onToggleSelectionMode: () -> Unit = {}
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            header?.invoke()
            SongTableHeader(
                sortColumn, sortAscending, onSort,
                selectionMode = selectionMode,
                onToggleSelectionMode = onToggleSelectionMode
            )
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(end = 24.dp, bottom = 12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(songs.size, key = { songs[it].filePath }) { index ->
                    val song = songs[index]
                    SongTableRow(
                        song = song,
                        index = index,
                        isPlaying = song.filePath == playingSongId,
                        selected = song.filePath in selectedSongs,
                        selectionMode = selectionMode,
                        isFavorite = song.filePath in favorites,
                        onClick = { onSongClick(song, index) },
                        onLongPress = { onSongLongPress(song, index) },
                        onMenu = { onSongMenu(song) },
                        onToggleFavorite = { onToggleFavorite(song) },
                        loadCoverBytes = loadCoverBytes,
                        onDragStart = onDragStart,
                        onDrag = onDrag,
                        onDragEnd = onDragEnd
                    )
                }
            }
        }
        LazyListScrollbar(
            state = listState,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
        )
    }
}
