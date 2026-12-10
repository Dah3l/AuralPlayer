// Pantalla de Estadísticas (antes "Tu Top 10"), compartida Android/PC.
// Diseño de tarjeta grande con el tiempo total del periodo y tres
// tarjetas (canciones/artistas/álbumes distintos), gráfica diaria
// interactiva y una sola lista con selector desplegable. Todo se
// mide y se ordena solo por tiempo de reproducción. Los agregados
// llegan precalculados de PlayHistoryStore; aquí no se recalcula
// nada por recomposición.
package com.aural.player.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** Qué muestra la lista única de Estadísticas. */
private enum class StatsListKind(val label: String, val title: String) {
    SONGS("Canciones", "Top canciones"),
    ARTISTS("Artistas", "Top artistas"),
    ALBUMS("Álbumes", "Top álbumes"),
    RECENT("Historial reciente", "Historial reciente")
}

@Composable
fun StatisticsScreen(
    stats: ListeningStats?,
    period: StatsPeriod,
    onPeriodChange: (StatsPeriod) -> Unit,
    onBack: () -> Unit,
    onPlaySong: (Long) -> Unit = {},
    onOpenArtist: (String) -> Unit = {},
    onOpenAlbum: (String) -> Unit = {},
    cover: @Composable (Long?) -> Unit = {},
    extraContent: @Composable () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    var listKind by remember { mutableStateOf(StatsListKind.SONGS) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Tocar una tarjeta de conteo lleva a su top en la lista única.
    fun goToList(kind: StatsListKind) {
        listKind = kind
        scope.launch {
            // Items: 0 tarjeta grande, 1 conteos, 2 gráfica (si hay), 3 lista.
            val target = if (stats?.daily?.any { it.seconds > 0 } == true) 3 else 2
            listState.animateScrollToItem(target)
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(AuralIcons.ArrowBack, "Volver", tint = scheme.onBackground)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "Estadísticas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                val since = stats?.dataSince
                Text(
                    if (since != null) "Datos desde el ${formatDateKey(since)}"
                    else "Tu escucha en Aural, sin cuentas",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
        // Selector de periodo
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PeriodChip("7 días", period == StatsPeriod.WEEK, Modifier.weight(1f)) {
                onPeriodChange(StatsPeriod.WEEK)
            }
            PeriodChip("30 días", period == StatsPeriod.MONTH, Modifier.weight(1f)) {
                onPeriodChange(StatsPeriod.MONTH)
            }
            PeriodChip("Todo el tiempo", period == StatsPeriod.ALL, Modifier.weight(1f)) {
                onPeriodChange(StatsPeriod.ALL)
            }
        }
        when {
            stats == null -> Box(
                Modifier.fillMaxSize(), contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = scheme.primary) }
            stats.totalSeconds <= 0L -> Box(
                Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Escucha algo y tus estadísticas aparecen aquí",
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 20.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { TotalTimeCard(stats, period) }
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CountCard(
                            Modifier.weight(1f), "${stats.distinctSongs}",
                            "Canciones"
                        ) { goToList(StatsListKind.SONGS) }
                        CountCard(
                            Modifier.weight(1f), "${stats.distinctArtists}",
                            "Artistas"
                        ) { goToList(StatsListKind.ARTISTS) }
                        CountCard(
                            Modifier.weight(1f), "${stats.distinctAlbums}",
                            "Álbumes"
                        ) { goToList(StatsListKind.ALBUMS) }
                    }
                }
                if (stats.daily.any { it.seconds > 0 }) {
                    item { DailyChart(stats.daily) }
                }
                item {
                    val rows = when (listKind) {
                        StatsListKind.SONGS -> stats.topSongs
                        StatsListKind.ARTISTS -> stats.topArtists
                        StatsListKind.ALBUMS -> stats.topAlbums
                        StatsListKind.RECENT -> stats.recent
                    }
                    StatList(
                        kind = listKind,
                        rows = rows,
                        cover = cover,
                        onKindChange = { listKind = it },
                        onClick = { row ->
                            when (listKind) {
                                StatsListKind.SONGS,
                                StatsListKind.RECENT ->
                                    row.songId?.let(onPlaySong)
                                StatsListKind.ARTISTS -> onOpenArtist(row.title)
                                StatsListKind.ALBUMS -> onOpenAlbum(row.title)
                            }
                        }
                    )
                }
                item {
                    extraContent()
                    Spacer(Modifier.height(100.dp))
                }
            }
        }
    }
}

@Composable
private fun PeriodChip(
    label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) scheme.primary else scheme.surfaceContainerLow
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant
        )
    }
}

/**
 * Tarjeta grande con el tiempo total del periodo. Al tocarla muestra
 * el dato de la hora pico (y lo oculta al tocarla otra vez).
 */
@Composable
private fun TotalTimeCard(stats: ListeningStats, period: StatsPeriod) {
    val scheme = MaterialTheme.colorScheme
    var showDetail by remember(period) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.surfaceContainerLow)
            .clickable { showDetail = !showDetail }
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            formatListeningTime(stats.totalSeconds),
            fontSize = 44.sp,
            lineHeight = 48.sp,
            fontWeight = FontWeight.Bold,
            color = scheme.primary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            when (period) {
                StatsPeriod.WEEK -> "de escucha en los últimos 7 días"
                StatsPeriod.MONTH -> "de escucha en los últimos 30 días"
                StatsPeriod.ALL -> "de escucha en todo el tiempo"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant
        )
        if (showDetail) {
            Spacer(Modifier.height(10.dp))
            Text(
                stats.peakHour?.let {
                    "Tu hora pico: " +
                        it.toString().padStart(2, '0') + ":00"
                } ?: "Tu hora pico aún no consta",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface
            )
            stats.dataSince?.let { since ->
                Text(
                    "Datos desde el ${formatDateKey(since)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Tarjeta de conteo; al tocarla lleva a su top en la lista. */
@Composable
private fun CountCard(
    modifier: Modifier, value: String, label: String, onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = scheme.primary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
    }
}

/**
 * Gráfica de actividad diaria. Al tocar una barra muestra el día y
 * el tiempo escuchado ese día; la barra tocada queda destacada.
 */
@Composable
private fun DailyChart(daily: List<DayActivity>) {
    val scheme = MaterialTheme.colorScheme
    val max = daily.maxOfOrNull { it.seconds } ?: 0L
    var selected by remember(daily) { mutableStateOf<Int?>(null) }
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerLow)
            .padding(14.dp)
    ) {
        Text(
            "Actividad diaria",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(4.dp))
        val sel = selected?.let { daily.getOrNull(it) }
        Text(
            if (sel != null) {
                "${formatDateKey(sel.dateKey)} · " +
                    formatListeningTime(sel.seconds)
            } else {
                "Toca una barra para ver el día"
            },
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Canvas(
            Modifier.fillMaxWidth().height(96.dp)
                .pointerInput(daily) {
                    detectTapGestures { offset ->
                        if (daily.isNotEmpty() && size.width > 0) {
                            selected = (offset.x / size.width * daily.size)
                                .toInt().coerceIn(0, daily.lastIndex)
                        }
                    }
                }
        ) {
            if (daily.isEmpty() || max <= 0L) return@Canvas
            val slot = size.width / daily.size
            val barWidth = (slot * 0.62f).coerceAtLeast(1.5f)
            daily.forEachIndexed { index, day ->
                val h = size.height * (day.seconds.toFloat() / max.toFloat())
                if (h <= 0f) return@forEachIndexed
                drawRoundRect(
                    color = if (index == selected) {
                        scheme.tertiary
                    } else {
                        scheme.primary
                    },
                    topLeft = Offset(
                        index * slot + (slot - barWidth) / 2f,
                        size.height - h
                    ),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(
                formatDateKey(daily.first().dateKey),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Text(
                formatDateKey(daily.last().dateKey),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Lista única con selector desplegable (canciones, artistas, álbumes
 * o historial reciente), ordenada por tiempo de reproducción.
 */
@Composable
private fun StatList(
    kind: StatsListKind,
    rows: List<StatRow>,
    cover: @Composable (Long?) -> Unit,
    onKindChange: (StatsListKind) -> Unit,
    onClick: (StatRow) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val max = rows.maxOfOrNull { it.seconds } ?: 0L
    var menuOpen by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerLow)
            .padding(14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                kind.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Box {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(scheme.surfaceContainerHigh)
                        .clickable { menuOpen = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        kind.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        AuralIcons.ChevronDown, "Cambiar lista",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    StatsListKind.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                menuOpen = false
                                onKindChange(option)
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (rows.isEmpty()) {
            Text(
                "Nada por aquí en este periodo",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
        rows.forEachIndexed { index, row ->
            Row(
                Modifier.fillMaxWidth()
                    .clickable { onClick(row) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (kind != StatsListKind.RECENT) {
                    Text(
                        "${index + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        modifier = Modifier.width(28.dp)
                    )
                }
                cover(row.topSongId)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        row.title,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (row.subtitle.isNotBlank()) {
                        Text(
                            row.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    // Barra proporcional al primero de la lista.
                    Box(
                        Modifier.fillMaxWidth().height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(scheme.surfaceVariant)
                    ) {
                        val fraction = if (max > 0) {
                            (row.seconds.toFloat() / max.toFloat())
                                .coerceIn(0f, 1f)
                        } else 0f
                        Box(
                            Modifier.fillMaxWidth(fraction).height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(scheme.primary)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    formatListeningTime(row.seconds),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

/** "2026-12-10" -> "10/12/2026" sin librerías de fecha. */
private fun formatDateKey(key: String): String {
    val parts = key.split("-")
    return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else key
}

private fun formatListeningTime(seconds: Long): String {
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60
    return when {
        days > 0 -> "$days d $hours h $minutes min"
        hours > 0 -> "$hours h $minutes min"
        minutes > 0 -> "$minutes min"
        else -> "$seconds s"
    }
}
