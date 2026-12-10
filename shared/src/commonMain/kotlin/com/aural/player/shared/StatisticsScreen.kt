// Pantalla de Estadísticas (antes "Tu Top 10"), compartida Android/PC:
// periodo 7/30 días/Todo el tiempo, tarjetas resumen, gráfica diaria
// y tops con barra proporcional. Los agregados llegan precalculados
// de PlayHistoryStore; aquí no se recalcula nada por recomposición.
package com.aural.player.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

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
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                val since = stats?.dataSince
                Text(
                    if (since != null) "Datos desde el ${formatDateKey(since)}"
                    else "Tu escucha en Aural, sin cuentas",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
            stats.totalSeconds <= 0L && stats.totalPlays <= 0L -> Box(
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { SummaryCards(stats) }
                if (stats.daily.any { it.seconds > 0 }) {
                    item { DailyChart(stats.daily) }
                }
                item {
                    StatSection(
                        "Top canciones", stats.topSongs, cover,
                        onClick = { row -> row.songId?.let(onPlaySong) }
                    )
                }
                item {
                    StatSection(
                        "Top artistas", stats.topArtists, cover,
                        onClick = { row -> onOpenArtist(row.title) }
                    )
                }
                if (stats.topAlbums.isNotEmpty()) {
                    item {
                        StatSection(
                            "Top álbumes", stats.topAlbums, cover,
                            onClick = { row -> onOpenAlbum(row.title) }
                        )
                    }
                }
                item { StatSection("Géneros", stats.genres, cover, onClick = null) }
                item {
                    StatSection(
                        "Historial reciente", stats.recent, cover,
                        onClick = { row -> row.songId?.let(onPlaySong) }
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
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SummaryCards(stats: ListeningStats) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SummaryCard(
            Modifier.weight(1f), "Tiempo escuchado",
            formatListeningTime(stats.totalSeconds),
            "${stats.distinctSongs} canciones · ${stats.distinctArtists} artistas"
        )
        SummaryCard(
            Modifier.weight(1f), "Reproducciones",
            "${stats.totalPlays}", "plays de +30 s"
        )
        SummaryCard(
            Modifier.weight(1f), "Hora pico",
            stats.peakHour?.let { it.toString().padStart(2, '0') + ":00" } ?: "—",
            "tu ritmo"
        )
    }
}

@Composable
private fun SummaryCard(
    modifier: Modifier, label: String, value: String, context: String
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerLow)
            .padding(14.dp)
    ) {
        Text(
            label, style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant, maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            value, style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold, color = scheme.primary,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text(
            context, style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant, maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DailyChart(daily: List<DayActivity>) {
    val scheme = MaterialTheme.colorScheme
    val max = daily.maxOfOrNull { it.seconds } ?: 0L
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
        Spacer(Modifier.height(10.dp))
        Canvas(Modifier.fillMaxWidth().height(96.dp)) {
            if (daily.isEmpty() || max <= 0L) return@Canvas
            val slot = size.width / daily.size
            val barWidth = (slot * 0.62f).coerceAtLeast(1.5f)
            daily.forEachIndexed { index, day ->
                val h = size.height * (day.seconds.toFloat() / max.toFloat())
                if (h <= 0f) return@forEachIndexed
                drawRoundRect(
                    color = scheme.primary,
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

@Composable
private fun StatSection(
    title: String,
    rows: List<StatRow>,
    cover: @Composable (Long?) -> Unit,
    onClick: ((StatRow) -> Unit)?
) {
    if (rows.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val max = rows.maxOfOrNull { it.seconds } ?: 0L
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerLow)
            .padding(14.dp)
    ) {
        Text(
            title, style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        rows.forEachIndexed { index, row ->
            Row(
                Modifier.fillMaxWidth()
                    .then(
                        if (onClick != null) Modifier.clickable { onClick(row) }
                        else Modifier
                    )
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                    modifier = Modifier.width(28.dp)
                )
                cover(row.topSongId)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        row.title, maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (row.subtitle.isNotBlank()) {
                        Text(
                            row.subtitle, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    // Barra proporcional al primero de la sección.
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
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        formatListeningTime(row.seconds),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "${row.plays} plays",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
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
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return when {
        hours > 0 -> "$hours h ${minutes} min"
        minutes > 0 -> "$minutes min"
        else -> "$seconds s"
    }
}
