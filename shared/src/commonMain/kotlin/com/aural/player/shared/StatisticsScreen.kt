// Pantalla de Estadísticas (antes "Tu Top 10"), compartida Android/PC.
// Diseño de tarjeta grande con el tiempo total del periodo y tres
// tarjetas (canciones/artistas/álbumes distintos), gráfica
// interactiva (diaria en 7/30 días, mensual en Todo el tiempo;
// tocar o deslizar entre barras cambia el dato) y una sola lista
// con selector desplegable. Las tarjetas llevan el mismo molde
// que las del Inicio. Todo se
// mide y se ordena solo por tiempo de reproducción. Los agregados
// llegan precalculados de PlayHistoryStore; aquí no se recalcula
// nada por recomposición.
package com.aural.player.shared

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Qué muestra la lista única de Estadísticas. */
enum class StatsListKind(val label: String, val title: String) {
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
    /** Portada de la fila de ÁLBUMES (1.5.2): recibe la canción
     *  más reproducida del álbum en el periodo; Android pone la
     *  foto propia del álbum si la hay. Null = [cover], como en PC. */
    albumCover: (@Composable (Long?) -> Unit)? = null,
    /**
     * Contenido bajo la lista (compartir/guardar en Android): recibe
     * la tabla que se está mostrando en ese momento.
     */
    extraContent: @Composable (StatsListKind, List<StatRow>) -> Unit =
        { _, _ -> },
    // Caché de Tendencias en preferencias (Android): JSON
    // crudo + momento de lectura. En PC van los valores por
    // defecto y manda la caché en memoria de 6 h.
    loadTrendsCache: suspend () -> Pair<String, Long>? = { null },
    saveTrendsCache: suspend (String, Long) -> Unit = { _, _ -> }
) {
    val scheme = MaterialTheme.colorScheme
    var listKind by remember { mutableStateOf(StatsListKind.SONGS) }
    // Odómetro: corre una sola vez al entrar en el apartado; al
    // terminar, los valores se pintan directos (sin repetir al
    // hacer scroll ni al cambiar de periodo).
    var odometerDone by remember { mutableStateOf(false) }
    LaunchedEffect(stats != null) {
        if (stats != null && !odometerDone) {
            delay(1250)
            odometerDone = true
        }
    }
    // Tendencias en Aural (resumen público anónimo): se lee
    // solo al entrar en la pantalla, con caché de 6 h. Si la
    // red falla o aún no hay datos, el bloque no aparece y la
    // pantalla personal queda intacta.
    var trends by remember {
        mutableStateOf<AnonymousStatsSummary?>(null)
    }
    LaunchedEffect(Unit) {
        val nowMs = SystemDates.nowEpochMillis()
        val memory = AnonymousStatsTrendsMemoryCache.fresh(nowMs)
        if (memory != null) {
            trends = memory
        } else {
            val stored = try {
                loadTrendsCache()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            val storedSummary = stored?.let { (json, fetchedAtMs) ->
                val ageMs = nowMs - fetchedAtMs
                if (ageMs in 0..ANONYMOUS_STATS_TRENDS_CACHE_MS) {
                    parseAnonymousStatsSummary(json)
                } else {
                    null
                }
            }
            if (storedSummary != null) {
                AnonymousStatsTrendsMemoryCache.put(
                    storedSummary, nowMs
                )
                trends = storedSummary
            } else {
                val fetched = fetchAnonymousStatsSummary()
                if (fetched != null) {
                    val (summary, rawJson) = fetched
                    AnonymousStatsTrendsMemoryCache.put(
                        summary, nowMs
                    )
                    try {
                        saveTrendsCache(rawJson, nowMs)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // La caché nunca rompe la pantalla.
                    }
                    trends = summary
                }
            }
        }
    }
    val currentYear = remember { SystemDates.today().year }
    var selectedYear by remember { mutableStateOf(currentYear) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Tocar una tarjeta de conteo lleva a su top en la lista única.
    fun goToList(kind: StatsListKind) {
        listKind = kind
        scope.launch {
            // Items: 0 tarjeta grande, 1 conteos, 2 gráfica (si hay), 3 lista.
            val chartShown = period == StatsPeriod.ALL ||
                stats?.daily?.any { it.seconds > 0 } == true
            val target = if (chartShown) 3 else 2
            listState.animateScrollToItem(target)
        }
    }
    // Periodo que enseña la pill: al tocar, la pill se
    // mueve ya (local) y el cambio de periodo de verdad
    // se difiere ~280 ms, para que el slide corra fluido
    // y el contenido pesado cargue aparte, sin cortarlo.
    // Tocar otra pill cancela el diferido anterior (el
    // efecto se relanza) y volver a la actual lo anula
    // sin recargar. El pendiente se limpia solo cuando
    // el periodo real lo alcanza: limpiar antes haría
    // parpadear la pill de vuelta a la anterior.
    var pendingPeriod by remember {
        mutableStateOf<StatsPeriod?>(null)
    }
    val shownPeriod = pendingPeriod ?: period
    LaunchedEffect(pendingPeriod) {
        val target = pendingPeriod
            ?: return@LaunchedEffect
        delay(280)
        if (target == period) {
            pendingPeriod = null
        } else {
            onPeriodChange(target)
        }
    }
    LaunchedEffect(period) {
        if (pendingPeriod == period) {
            pendingPeriod = null
        }
    }
    // PC (Tauon/Elisa): contenido centrado con ancho máximo,
    // selector de periodo como control segmentado a la derecha
    // en ancho y a todo lo ancho en estrecho/móvil.
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val statsWide = maxWidth >= 900.dp
    Column(
        Modifier.fillMaxSize().widthIn(max = 1280.dp)
            .align(Alignment.TopCenter)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                AuralIcon(AuralIcons.ArrowBack, "Volver", tint = scheme.onBackground)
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
        // Selector de periodo con highlight que se
        // desliza a la pill pulsada, etiquetas quietas.
        // Manda el periodo local (shownPeriod): la pill
        // responde al toque y el contenido llega diferido.
        JamSlidingPills(
            labels = listOf(
                "7 días", "30 días", "Total"
            ),
            selectedIndex = when (shownPeriod) {
                StatsPeriod.WEEK -> 0
                StatsPeriod.MONTH -> 1
                StatsPeriod.ALL -> 2
            },
            onSelect = { index ->
                val target = when (index) {
                    1 -> StatsPeriod.MONTH
                    2 -> StatsPeriod.ALL
                    else -> StatsPeriod.WEEK
                }
                if (target != shownPeriod) {
                    pendingPeriod = target
                }
            },
            modifier = Modifier
                .align(if (statsWide) Alignment.End else Alignment.Start)
                .fillMaxWidth(if (statsWide) 0.42f else 1f)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            equalWeight = true,
            horizontalPadding = 6.dp,
            verticalPadding = 8.dp
        )
        when {
            stats == null -> Box(
                Modifier.fillMaxSize(), contentAlignment = Alignment.Center
            ) { AuralLoadingIndicator(color = scheme.primary) }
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
            else -> {
                val currentRows = when (listKind) {
                    StatsListKind.SONGS -> stats.topSongs
                    StatsListKind.ARTISTS -> stats.topArtists
                    StatsListKind.ALBUMS -> stats.topAlbums
                    StatsListKind.RECENT -> stats.recent
                }
                // Todo el tiempo: los 12 meses del año elegido
                // (selector en la tarjeta, del primer año con
                // registro al actual), meses sin escucha a cero.
                val firstYear = (stats.dataSince?.take(4)?.toIntOrNull()
                    ?: stats.monthly.firstOrNull()?.dateKey
                        ?.take(4)?.toIntOrNull()
                    ?: currentYear).coerceAtMost(currentYear)
                val years = (firstYear..currentYear).toList()
                val chartYear = selectedYear.coerceIn(firstYear, currentYear)
                val chartData = if (period == StatsPeriod.ALL) {
                    val byMonth = stats.monthly.associate {
                        it.dateKey to it.seconds
                    }
                    (1..12).map { month ->
                        val key = chartYear.toString() + "-" +
                            month.toString().padStart(2, '0')
                        DayActivity(key, byMonth[key] ?: 0L)
                    }
                } else {
                    stats.daily
                }
                val trendsSummary = trends
                LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 20.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { TotalTimeCard(stats, period, odometerDone) }
                item {
                    // Con fuente grande las tres tarjetas se
                    // apilan: en fila el número y la etiqueta
                    // se parten a mitad de palabra.
                    if (LocalDensity.current.fontScale > 1.3f) {
                        Column(
                            Modifier.fillMaxWidth(),
                            verticalArrangement =
                                Arrangement.spacedBy(12.dp)
                        ) {
                            CountCard(
                                Modifier.fillMaxWidth(),
                                stats.distinctSongs,
                                "Canciones", odometerDone
                            ) { goToList(StatsListKind.SONGS) }
                            CountCard(
                                Modifier.fillMaxWidth(),
                                stats.distinctArtists,
                                "Artistas", odometerDone
                            ) { goToList(StatsListKind.ARTISTS) }
                            CountCard(
                                Modifier.fillMaxWidth(),
                                stats.distinctAlbums,
                                "Álbumes", odometerDone
                            ) { goToList(StatsListKind.ALBUMS) }
                        }
                    } else {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                Arrangement.spacedBy(12.dp)
                        ) {
                            CountCard(
                                Modifier.weight(1f),
                                stats.distinctSongs,
                                "Canciones", odometerDone
                            ) { goToList(StatsListKind.SONGS) }
                            CountCard(
                                Modifier.weight(1f),
                                stats.distinctArtists,
                                "Artistas", odometerDone
                            ) { goToList(StatsListKind.ARTISTS) }
                            CountCard(
                                Modifier.weight(1f),
                                stats.distinctAlbums,
                                "Álbumes", odometerDone
                            ) { goToList(StatsListKind.ALBUMS) }
                        }
                    }
                }
                if (period == StatsPeriod.ALL ||
                    chartData.any { it.seconds > 0 }
                ) {
                    item {
                        ActivityChart(
                            data = chartData,
                            monthly = period == StatsPeriod.ALL,
                            years = if (period == StatsPeriod.ALL) {
                                years
                            } else {
                                emptyList()
                            },
                            selectedYear = chartYear,
                            onYearChange = { selectedYear = it }
                        )
                    }
                }
                item {
                    StatList(
                        kind = listKind,
                        rows = currentRows,
                        cover = if (listKind == StatsListKind.ALBUMS) {
                            albumCover ?: cover
                        } else {
                            cover
                        },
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
                    extraContent(listKind, currentRows)
                }
                if (trendsSummary != null && !trendsSummary.isEmpty) {
                    item {
                        TrendsCard(trendsSummary)
                    }
                }
                item {
                    Spacer(Modifier.height(100.dp))
                }
                }
            }
        }
    }
    }
}

/**
 * Molde de tarjeta del Inicio: mismo radio, fondo y borde en toda
 * la app (FavoriteArtistsCard/StreakCard/WeekCard de HomeScreen).
 */
@Composable
private fun Modifier.statsCard(): Modifier {
    val scheme = MaterialTheme.colorScheme
    return this
        .clip(RoundedCornerShape(20.dp))
        .background(scheme.surfaceContainerLow)
        .border(1.dp, scheme.outlineVariant, RoundedCornerShape(20.dp))
}

/**
 * Odómetro (mismo molde que el del Inicio: animateIntAsState
 * 0 -> valor, 1200 ms). Solo corre al entrar en Estadísticas;
 * cuando [done], el valor se pinta directo.
 */
@Composable
private fun OdometerValue(
    value: Int,
    done: Boolean,
    style: TextStyle,
    color: Color,
    format: (Int) -> String = { it.toString() }
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val animated by animateIntAsState(
        targetValue = if (started || done) value else 0,
        animationSpec = tween(
            durationMillis = 1200, easing = FastOutSlowInEasing
        ),
        label = "stats-odometer"
    )
    Text(
        text = format(if (done) value else animated),
        style = style,
        fontWeight = FontWeight.Bold,
        color = color
    )
}

/**
 * Tarjeta grande con el tiempo total del periodo (odómetro al
 * entrar) y la hora pico siempre visible, sin tocar nada.
 */
@Composable
private fun TotalTimeCard(
    stats: ListeningStats, period: StatsPeriod, odometerDone: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth()
            .statsCard()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OdometerValue(
            value = stats.totalSeconds
                .coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            done = odometerDone,
            style = TextStyle(fontSize = 44.sp, lineHeight = 48.sp),
            color = scheme.primary,
            format = { formatListeningTime(it.toLong()) }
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
        Spacer(Modifier.height(10.dp))
        // Hora pico siempre visible: la franja de una hora con más
        // segundos reales registrados, con su tiempo para que el
        // número se lea con su contexto.
        Text(
            stats.peakHour?.let { peak ->
                "Tu hora pico: " +
                    peak.toString().padStart(2, '0') + ":00–" +
                    ((peak + 1) % 24).toString().padStart(2, '0') +
                    ":00"
            } ?: "Tu hora pico aún no consta",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface
        )
        if (stats.peakHour != null && stats.peakHourSeconds > 0) {
            Text(
                formatListeningTime(stats.peakHourSeconds) +
                    " escuchados en esa hora",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        stats.dataSince?.let { since ->
            Text(
                "Datos desde el ${formatDateKey(since)}",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

/** Tarjeta de conteo; al tocarla lleva a su top en la lista. */
@Composable
private fun CountCard(
    modifier: Modifier, value: Int, label: String,
    odometerDone: Boolean, onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier
            .statsCard()
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OdometerValue(
            value = value,
            done = odometerDone,
            style = MaterialTheme.typography.titleLarge,
            color = scheme.primary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Gráfica de actividad: diaria en 7/30 días y mensual en Todo el
 * tiempo. Tocar una barra o deslizar de barra en barra (scrub)
 * cambia el dato mostrado; la barra elegida queda destacada.
 * Todas las barras son rectangulares, misma forma.
 */
@Composable
private fun ActivityChart(
    data: List<DayActivity>,
    monthly: Boolean,
    years: List<Int> = emptyList(),
    selectedYear: Int = 0,
    onYearChange: (Int) -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val max = data.maxOfOrNull { it.seconds } ?: 0L
    var selected by remember(data, monthly) { mutableStateOf<Int?>(null) }
    Column(
        Modifier.fillMaxWidth()
            .statsCard()
            .padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (monthly) "Actividad mensual" else "Actividad diaria",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (monthly && years.isNotEmpty()) {
                var yearMenuOpen by remember { mutableStateOf(false) }
                Box {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(scheme.surfaceContainerHigh)
                            .clickable { yearMenuOpen = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "$selectedYear",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurface
                        )
                        Spacer(Modifier.width(4.dp))
                        AuralIcon(
                            AuralIcons.ChevronDown, "Cambiar año",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = yearMenuOpen,
                        onDismissRequest = { yearMenuOpen = false }
                    ) {
                        years.reversed().forEach { year ->
                            DropdownMenuItem(
                                text = { Text("$year") },
                                onClick = {
                                    yearMenuOpen = false
                                    onYearChange(year)
                                }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        val sel = selected?.let { data.getOrNull(it) }
        Text(
            if (sel != null) {
                val label = if (monthly) {
                    formatMonthKey(sel.dateKey)
                } else {
                    formatDateKey(sel.dateKey)
                }
                "$label · " + formatListeningTime(sel.seconds)
            } else if (monthly) {
                "Toca o desliza entre barras para ver el mes"
            } else {
                "Toca o desliza entre barras para ver el día"
            },
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Canvas(
            Modifier.fillMaxWidth().height(96.dp)
                .pointerInput(data) {
                    fun selectAt(x: Float) {
                        if (data.isNotEmpty() && size.width > 0) {
                            selected = (x / size.width * data.size)
                                .toInt().coerceIn(0, data.lastIndex)
                        }
                    }
                    detectTapGestures { offset -> selectAt(offset.x) }
                }
                .pointerInput(data) {
                    fun selectAt(x: Float) {
                        if (data.isNotEmpty() && size.width > 0) {
                            selected = (x / size.width * data.size)
                                .toInt().coerceIn(0, data.lastIndex)
                        }
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> selectAt(offset.x) },
                        onHorizontalDrag = { change, _ ->
                            selectAt(change.position.x)
                            change.consume()
                        }
                    )
                }
        ) {
            if (data.isEmpty() || max <= 0L) return@Canvas
            val slot = size.width / data.size
            val barWidth = (slot * 0.62f).coerceAtLeast(1.5f)
            data.forEachIndexed { index, entry ->
                if (entry.seconds <= 0L) return@forEachIndexed
                val h = (size.height *
                    (entry.seconds.toFloat() / max.toFloat()))
                    .coerceAtLeast(2f)
                // Rectangulares todas: sin radio que dependa del
                // alto (antes las bajas salían ovaladas).
                drawRect(
                    color = if (index == selected) {
                        scheme.tertiary
                    } else {
                        scheme.primary
                    },
                    topLeft = Offset(
                        index * slot + (slot - barWidth) / 2f,
                        size.height - h
                    ),
                    size = Size(barWidth, h)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        if (monthly) {
            // Solo el mes bajo cada barra (ene, feb…): el año ya lo
            // dice el selector de la tarjeta y repetirlo apretaba
            // las etiquetas. Una celda igual por barra, la misma
            // que dibuja el Canvas, así no se cortan ni se solapan
            // en ningún año; el año queda en el detalle al tocar.
            val bigFontMonths = LocalDensity.current.fontScale > 1.3f
            Row(Modifier.fillMaxWidth()) {
                data.forEachIndexed { index, entry ->
                    Text(
                        if (bigFontMonths && index % 2 == 1) {
                            ""
                        } else {
                            formatMonthKeyShort(entry.dateKey)
                        },
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        } else {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    formatDateKey(data.first().dateKey),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Text(
                    formatDateKey(data.last().dateKey),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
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
    Column(
        Modifier.fillMaxWidth()
            .statsCard()
            .padding(16.dp)
    ) {
        Text(
            kind.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(12.dp))
        // Selector visible tipo pestañas (como los paneles de
        // Tauon/Elisa): las cuatro listas a la vista, sin
        // desplegable escondido.
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                .background(scheme.surfaceContainerHigh)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StatsListKind.entries.forEach { option ->
                val selectedTab = option == kind
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(50))
                        .background(
                            if (selectedTab) scheme.primary
                            else Color.Transparent
                        )
                        .clickable { onKindChange(option) }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        when (option) {
                            StatsListKind.RECENT -> "Historial"
                            else -> option.label
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selectedTab) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        },
                        color = if (selectedTab) scheme.onPrimary
                        else scheme.onSurfaceVariant,
                        maxLines = 1
                    )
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
                        modifier = Modifier.widthIn(min = 28.dp)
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

private val MONTH_NAMES = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio", "julio",
    "agosto", "septiembre", "octubre", "noviembre", "diciembre"
)

/** "2026-12" -> "diciembre 2026" sin librerías de fecha. */
private fun formatMonthKey(key: String): String {
    val parts = key.split("-")
    val month = parts.getOrNull(1)?.toIntOrNull()
    return if (parts.size == 2 && month in 1..12) {
        "${MONTH_NAMES[month!! - 1]} ${parts[0]}"
    } else {
        key
    }
}

/** "2026-12" -> "dic", sin año, para la etiqueta de cada barra. */
private fun formatMonthKeyShort(key: String): String {
    val parts = key.split("-")
    val month = parts.getOrNull(1)?.toIntOrNull()
    return if (parts.size == 2 && month in 1..12) {
        MONTH_NAMES[month!! - 1].take(3)
    } else {
        key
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

/**
 * «Tendencias en Aural»: lo de todos, debajo de lo tuyo.
 * Solo agregados públicos (activos y rankings con umbral del
 * servidor); sin datos o sin red, este bloque no se pinta.
 */
@Composable
private fun TrendsCard(summary: AnonymousStatsSummary) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth()
            .statsCard()
            .padding(16.dp)
    ) {
        Text(
            "Tendencias en Aural",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        // Null = menos de 5 activos (umbral): sin número.
        val active7d = summary.active7d
        if (active7d != null && active7d > 0) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Somos $active7d escuchando esta semana",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (active7d == null &&
            (summary.topSongs.isNotEmpty() ||
                summary.topArtists.isNotEmpty())
        ) {
            Spacer(Modifier.height(4.dp))
            Text(
                "La comunidad está creciendo 🎧",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (summary.topSongs.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                "Lo más escuchado en Aural",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            summary.topSongs.take(5).forEachIndexed { index, song ->
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${index + 1}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        modifier = Modifier.widthIn(min = 28.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            song.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (song.artist.isNotBlank()) {
                            Text(
                                song.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                    if (song.votes > 0) {
                        Text(
                            "${song.votes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (summary.topArtists.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                "Artistas que más suenan",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            summary.topArtists.take(5).forEachIndexed { index, artist ->
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${index + 1}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        modifier = Modifier.widthIn(min = 28.dp)
                    )
                    Text(
                        artist.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    if (artist.votes > 0) {
                        Text(
                            "${artist.votes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Datos anónimos y agregados de la app: sin cuentas " +
                "y sin nombres. Puedes apagarlo en " +
                "Ajustes → Privacidad.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
    }
}
