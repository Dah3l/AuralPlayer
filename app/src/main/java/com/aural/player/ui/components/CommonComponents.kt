// Componentes reutilizables de la interfaz de Aural
package com.aural.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import com.aural.player.ui.theme.HalloweenFontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.layout.positionInParent
import kotlin.math.ceil
import kotlin.math.floor
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.State
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import com.aural.player.shared.LucideIcons
import com.aural.player.shared.AuralIcon

/** Formatea milisegundos como "m:ss" o "h:mm:ss". */
fun formatDuration(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%d:%02d", m, s)
}


/** Spring único del press-scale de Aural: encoge al tocar y
 *  vuelve con un pelín de vida, sin rebotar de más. */
fun auralPressSpring() = spring<Float>(
    dampingRatio = 0.55f,
    stiffness = Spring.StiffnessMediumLow
)

/**
 * Botón que se encoge al tocar y vuelve con spring. La
 * escala se lee en la capa gráfica, no en composición:
 * animar no recompone la pantalla y el layout no se mueve.
 * Interrumpible por estado, como todo en Aural.
 */
@Composable
fun Modifier.auralPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = auralPressSpring(),
        label = "aural_press"
    )
    return this.graphicsLayer {
        val value = scale.value
        scaleX = value
        scaleY = value
    }
}

/**
 * Pills agrupadas con highlight que se desliza: posición
 * y ancho se animan juntos hacia la pill pulsada, y si la
 * posición viene de un pager, el highlight sigue el dedo
 * al deslizar. Las etiquetas quedan quietas; solo viaja
 * el fondo. La posición se lee SOLO en la fase de layout
 * del highlight (ver [AuralSlidingPillsImpl]): animarla
 * no recompone la fila por fotograma, y el color y la
 * negrita cambian discretos por índice elegido, no por
 * la fracción que va viajando. Es el molde único de
 * filas de pills de la app: Biblioteca, Tendencias,
 * Locales/Online, Descargas, podcasts, ecualizador y
 * alarma lo comparten con su mismo aspecto de siempre.
 *
 * Esta variante recibe la posición fraccional ya leída
 * (0 = primera pill; negativo = ninguna seleccionada,
 * sin highlight) y el índice discreto se deriva de ella.
 * Quien tenga la posición en un estado (pager) debe
 * usar la variante con [State] para no recomponer al
 * deslizar.
 */
@Composable
fun AuralSlidingPills(
    labels: List<String>,
    position: Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector?> = emptyList(),
    showLabels: Boolean = true,
    equalWeight: Boolean = false,
    spacing: Dp = 8.dp,
    trackColor: Color? = null,
    highlightColor: Color? = null,
    selectedContentColor: Color? = null,
    unselectedContentColor: Color? = null,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 6.dp,
    minHeight: Dp = 0.dp,
    textStyle: TextStyle? = null,
    boldSelectedOnly: Boolean = false,
    shape: Shape = RoundedCornerShape(50),
    scrollState: ScrollState? = null,
    autoScrollTo: Int? = null,
    autoScrollViewportWidthPx: Int? = null
) {
    if (labels.isEmpty()) return
    val positionState = rememberUpdatedState(position)
    AuralSlidingPillsImpl(
        labels = labels,
        positionState = positionState,
        selectedIndex = if (position < 0f) {
            -1
        } else {
            position.roundToInt()
                .coerceIn(0, labels.lastIndex)
        },
        onSelect = onSelect,
        modifier = modifier,
        icons = icons,
        showLabels = showLabels,
        equalWeight = equalWeight,
        spacing = spacing,
        trackColor = trackColor,
        highlightColor = highlightColor,
        selectedContentColor = selectedContentColor,
        unselectedContentColor = unselectedContentColor,
        horizontalPadding = horizontalPadding,
        verticalPadding = verticalPadding,
        minHeight = minHeight,
        textStyle = textStyle,
        boldSelectedOnly = boldSelectedOnly,
        shape = shape,
        scrollState = scrollState,
        autoScrollTo = autoScrollTo,
        autoScrollViewportWidthPx =
            autoScrollViewportWidthPx
    )
}

/**
 * La misma fila con la posición fraccional en un
 * [State] (p. ej. derivada del pager): nadie la lee en
 * composición, así que deslizar páginas solo remide el
 * highlight en layout y la fila no se recompone por
 * fotograma. [selectedIndex] manda discreto el color y
 * la negrita (-1 = ninguna).
 */
@Composable
fun AuralSlidingPills(
    labels: List<String>,
    positionState: State<Float>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector?> = emptyList(),
    showLabels: Boolean = true,
    equalWeight: Boolean = false,
    spacing: Dp = 8.dp,
    trackColor: Color? = null,
    highlightColor: Color? = null,
    selectedContentColor: Color? = null,
    unselectedContentColor: Color? = null,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 6.dp,
    minHeight: Dp = 0.dp,
    textStyle: TextStyle? = null,
    boldSelectedOnly: Boolean = false,
    shape: Shape = RoundedCornerShape(50),
    scrollState: ScrollState? = null,
    autoScrollTo: Int? = null,
    autoScrollViewportWidthPx: Int? = null
) {
    AuralSlidingPillsImpl(
        labels = labels,
        positionState = positionState,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
        icons = icons,
        showLabels = showLabels,
        equalWeight = equalWeight,
        spacing = spacing,
        trackColor = trackColor,
        highlightColor = highlightColor,
        selectedContentColor = selectedContentColor,
        unselectedContentColor = unselectedContentColor,
        horizontalPadding = horizontalPadding,
        verticalPadding = verticalPadding,
        minHeight = minHeight,
        textStyle = textStyle,
        boldSelectedOnly = boldSelectedOnly,
        shape = shape,
        scrollState = scrollState,
        autoScrollTo = autoScrollTo,
        autoScrollViewportWidthPx =
            autoScrollViewportWidthPx
    )
}

/**
 * La misma fila cuando la selección es un índice: la
 * posición viaja con spring suave, rápida pero visible
 * (~250 ms), interrumpible por estado. El spring se
 * pasa como estado sin leerlo aquí: solo lo lee el
 * layout del highlight.
 */
@Composable
fun AuralSlidingPills(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector?> = emptyList(),
    showLabels: Boolean = true,
    equalWeight: Boolean = false,
    spacing: Dp = 8.dp,
    trackColor: Color? = null,
    highlightColor: Color? = null,
    selectedContentColor: Color? = null,
    unselectedContentColor: Color? = null,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 6.dp,
    minHeight: Dp = 0.dp,
    textStyle: TextStyle? = null,
    boldSelectedOnly: Boolean = false,
    shape: Shape = RoundedCornerShape(50),
    scrollState: ScrollState? = null,
    autoScrollTo: Int? = null,
    autoScrollViewportWidthPx: Int? = null
) {
    val positionState = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = 700f
        ),
        label = "aural_pills"
    )
    AuralSlidingPillsImpl(
        labels = labels,
        positionState = positionState,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
        icons = icons,
        showLabels = showLabels,
        equalWeight = equalWeight,
        spacing = spacing,
        trackColor = trackColor,
        highlightColor = highlightColor,
        selectedContentColor = selectedContentColor,
        unselectedContentColor = unselectedContentColor,
        horizontalPadding = horizontalPadding,
        verticalPadding = verticalPadding,
        minHeight = minHeight,
        textStyle = textStyle,
        boldSelectedOnly = boldSelectedOnly,
        shape = shape,
        scrollState = scrollState,
        autoScrollTo = autoScrollTo,
        autoScrollViewportWidthPx =
            autoScrollViewportWidthPx
    )
}

@Composable
private fun AuralSlidingPillsImpl(
    labels: List<String>,
    positionState: State<Float>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector?> = emptyList(),
    showLabels: Boolean = true,
    equalWeight: Boolean = false,
    spacing: Dp = 8.dp,
    trackColor: Color? = null,
    highlightColor: Color? = null,
    selectedContentColor: Color? = null,
    unselectedContentColor: Color? = null,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 6.dp,
    minHeight: Dp = 0.dp,
    textStyle: TextStyle? = null,
    boldSelectedOnly: Boolean = false,
    shape: Shape = RoundedCornerShape(50),
    scrollState: ScrollState? = null,
    autoScrollTo: Int? = null,
    // Ancho real del viewport que desplaza la fila, si el
    // llamador lo mide: con él el auto-scroll es exacto.
    // Sin él se estima desde el contenido y el recorrido
    // máximo del scroll (se queda corto por el relleno
    // que siga a la fila, y desplaza un pelín de más).
    autoScrollViewportWidthPx: Int? = null
) {
    if (labels.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val track = trackColor ?: scheme.surfaceVariant
    val highlight = highlightColor ?: scheme.primary
    val selectedColor = selectedContentColor ?: scheme.onPrimary
    val unselectedColor =
        unselectedContentColor ?: scheme.onSurfaceVariant
    val style = textStyle ?: MaterialTheme.typography.labelLarge
    // x, ancho y alto medidos de cada etiqueta (px).
    var bounds by remember {
        mutableStateOf<List<Triple<Float, Float, Float>>>(
            emptyList()
        )
    }
    // Dónde empieza esta fila dentro del contenido que
    // se desplaza (el relleno del contenedor): las x de
    // bounds son de la fila, el scroll cuenta desde el
    // contenido entero.
    var contentOffsetX by remember { mutableStateOf(0f) }
    var previousAutoScrollTarget by remember {
        mutableStateOf<Int?>(null)
    }
    // Margen de respiro al revelar: la pill elegida nunca
    // queda pegada al borde (la última, Carpetas, se
    // veía cortada contra el radio del contenedor).
    val revealMarginPx = with(LocalDensity.current) {
        14.dp.toPx()
    }
    var autoScrollDirection by remember { mutableStateOf(0) }
    // En filas que se desplazan de lado, la pill elegida
    // se trae a la vista con su vecina de margen: la fila
    // se mueve antes de que la elegida llegue al borde,
    // dejando siempre una pill más por delante (y por
    // detrás si caben las tres), con el desplazamiento
    // mínimo, sin centrar. En la primera y la última no
    // hay vecina de ese lado y basta con que se vean.
    LaunchedEffect(
        autoScrollTo, bounds, scrollState,
        contentOffsetX, autoScrollViewportWidthPx
    ) {
        val target = autoScrollTo ?: return@LaunchedEffect
        val state = scrollState ?: return@LaunchedEffect
        if (target !in labels.indices) return@LaunchedEffect
        if (bounds.size < labels.size) return@LaunchedEffect
        val entry = bounds[target]
        if (entry.second <= 0f) return@LaunchedEffect
        val previousTarget = previousAutoScrollTarget
        if (previousTarget != null &&
            target != previousTarget
        ) {
            autoScrollDirection =
                if (target > previousTarget) 1 else -1
        }
        previousAutoScrollTarget = target
        if (state.maxValue <= 0) return@LaunchedEffect
        val contentWidth = bounds.take(labels.size)
            .maxOf { it.first + it.second }
        val viewport = autoScrollViewportWidthPx
            ?.toFloat()?.takeIf { it > 0f }
            ?: (contentOffsetX + contentWidth -
                state.maxValue)
        if (viewport <= 0f) return@LaunchedEffect
        val prevEntry = bounds.getOrNull(target - 1)
            ?.takeIf { it.second > 0f }
        val nextEntry = bounds.getOrNull(target + 1)
            ?.takeIf { it.second > 0f }
        val fullStart = contentOffsetX +
            (prevEntry?.first ?: entry.first)
        val fullEnd = contentOffsetX +
            (nextEntry?.let { it.first + it.second }
                ?: (entry.first + entry.second))
        // Si no caben elegida y ambas vecinas, manda la
        // vecina del lado hacia el que se va; sin
        // dirección (primera vez) basta la elegida.
        val reveal = when {
            fullEnd - fullStart <= viewport ->
                fullStart to fullEnd
            autoScrollDirection > 0 ->
                (contentOffsetX + entry.first) to fullEnd
            autoScrollDirection < 0 ->
                fullStart to
                    (contentOffsetX + entry.first +
                        entry.second)
            else ->
                (contentOffsetX + entry.first) to
                    (contentOffsetX + entry.first +
                        entry.second)
        }
        val visibleStart = state.value.toFloat()
        val visibleEnd = visibleStart + viewport
        val desired = when {
            reveal.first - revealMarginPx < visibleStart ->
                reveal.first - revealMarginPx
            reveal.second + revealMarginPx > visibleEnd ->
                reveal.second + revealMarginPx - viewport
            else -> visibleStart
        }.roundToInt().coerceIn(0, state.maxValue)
        if (abs(desired - state.value) > 1) {
            state.animateScrollTo(desired)
        }
    }
    @Composable
    fun PillContent(index: Int, label: String, color: Color) {
        val icon = icons.getOrNull(index)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                AuralIcon(
                    icon,
                    contentDescription = if (showLabels) {
                        null
                    } else {
                        label
                    },
                    tint = color,
                    modifier = Modifier.size(
                        if (showLabels) 18.dp else 22.dp
                    )
                )
                if (showLabels) Spacer(Modifier.width(6.dp))
            }
            if (showLabels) {
                Text(
                    label,
                    style = style,
                    fontWeight = if (!boldSelectedOnly ||
                        index == selectedIndex
                    ) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Normal
                    },
                    color = color,
                    maxLines = 2,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
    Box(
        (if (equalWeight) {
            modifier.fillMaxWidth()
        } else {
            modifier
        }).onGloballyPositioned { coords ->
            val offsetX = coords.positionInParent().x
            if (contentOffsetX != offsetX) {
                contentOffsetX = offsetX
            }
        }
    ) {
        // Carril: las pills sin seleccionar, quietas.
        if (track != Color.Transparent) {
            Row(
                horizontalArrangement =
                    Arrangement.spacedBy(spacing),
                modifier = if (equalWeight) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                }
            ) {
                labels.forEachIndexed { index, label ->
                    Box(
                        Modifier
                            .then(
                                if (equalWeight) {
                                    Modifier.weight(1f)
                                } else {
                                    Modifier
                                }
                            )
                            .heightIn(min = minHeight)
                            .clip(shape)
                            .background(track)
                            .padding(
                                horizontal = horizontalPadding,
                                vertical = verticalPadding
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        PillContent(
                            index, label, Color.Transparent
                        )
                    }
                }
            }
        }
        // Highlight viajero sobre el carril, bajo las
        // etiquetas. La posición se lee solo aquí, en
        // layout: cada fotograma remide y recoloca este
        // fondo sin recomponer la fila ni las etiquetas.
        Box(
            Modifier
                .layout { measurable, _ ->
                    val pos = positionState.value
                    val measured = bounds
                    if (measured.size < labels.size ||
                        pos < 0f
                    ) {
                        val placeable = measurable.measure(
                            Constraints.fixed(0, 0)
                        )
                        layout(0, 0) {
                            placeable.place(0, 0)
                        }
                    } else {
                        val clamped = pos.coerceIn(
                            0f, labels.lastIndex.toFloat()
                        )
                        val lo = floor(clamped).toInt()
                        val hi = ceil(clamped).toInt()
                        val frac = clamped - lo
                        fun lerp(a: Float, b: Float) =
                            a + (b - a) * frac
                        val xPx = lerp(
                            measured[lo].first,
                            measured[hi].first
                        )
                        val wPx = lerp(
                            measured[lo].second,
                            measured[hi].second
                        )
                        val hPx = lerp(
                            measured[lo].third,
                            measured[hi].third
                        )
                        if (wPx <= 0f || hPx <= 0f) {
                            val placeable =
                                measurable.measure(
                                    Constraints.fixed(0, 0)
                                )
                            layout(0, 0) {
                                placeable.place(0, 0)
                            }
                        } else {
                            val placeable =
                                measurable.measure(
                                    Constraints.fixed(
                                        wPx.roundToInt()
                                            .coerceAtLeast(1),
                                        hPx.roundToInt()
                                            .coerceAtLeast(1)
                                    )
                                )
                            layout(
                                placeable.width,
                                placeable.height
                            ) {
                                placeable.place(
                                    xPx.roundToInt(), 0
                                )
                            }
                        }
                    }
                }
                .clip(shape)
                .background(highlight)
        )
        // Etiquetas quietas y tocables, con press-scale.
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing),
            modifier = if (equalWeight) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
            }
        ) {
            labels.forEachIndexed { index, label ->
                val interactionSource = remember {
                    MutableInteractionSource()
                }
                val textColor by animateColorAsState(
                    targetValue = if (
                        index == selectedIndex
                    ) {
                        selectedColor
                    } else {
                        unselectedColor
                    },
                    animationSpec = tween(160),
                    label = "pill_text"
                )
                Box(
                    Modifier
                        .then(
                            if (equalWeight) {
                                Modifier.weight(1f)
                            } else {
                                Modifier
                            }
                        )
                        .onGloballyPositioned { coords ->
                            val entry = Triple(
                                coords.positionInParent().x,
                                coords.size.width.toFloat(),
                                coords.size.height.toFloat()
                            )
                            val current = bounds.toMutableList()
                            while (current.size < labels.size) {
                                current.add(Triple(0f, 0f, 0f))
                            }
                            if (current[index] != entry) {
                                current[index] = entry
                                bounds = current
                            }
                        }
                        .auralPressScale(interactionSource, 0.94f)
                        .heightIn(min = minHeight)
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current
                        ) { onSelect(index) }
                        .padding(
                            horizontal = horizontalPadding,
                            vertical = verticalPadding
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    PillContent(index, label, textColor)
                }
            }
        }
    }
}


/**
 * Registro de entidades cuya imagen en ALTA ya se pidió
 * (detalle/Now Playing): la lista reutiliza esa copia única
 * decodificándola reducida, sin bajar la pequeña otra vez.
 */
private object HighCoverRegistry {
    private val lock = Any()
    private var loaded = false
    private val keys = mutableSetOf<String>()

    private fun ensureLoaded(context: android.content.Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val file = File(context.filesDir, "high_cover_keys.txt")
            if (file.exists()) {
                keys += file.readLines().filter { it.isNotBlank() }
            }
        }
    }

    fun contains(context: android.content.Context, key: String): Boolean =
        synchronized(lock) {
            ensureLoaded(context)
            key in keys
        }

    fun mark(context: android.content.Context, key: String) {
        synchronized(lock) {
            ensureLoaded(context)
            if (keys.add(key)) {
                runCatching {
                    File(context.filesDir, "high_cover_keys.txt")
                        .appendText(key + "\n")
                }
            }
        }
    }
}

/**
 * URI de carátula según la superficie: en detalle/Now Playing
 * ([preferLarge]) va la variante grande y queda registrada;
 * en listas va la pequeña, salvo que la grande ya esté en
 * caché para esa entidad (se decodifica reducida, gratis).
 * Nunca se agranda la miniatura de lista en el detalle.
 */
/**
 * Variante de la portada en alta limitada a ~640 px para el
 * ahorro de datos: reescribe las tallas conocidas de las
 * URLs de YouTube/Google sin tocar el resto.
 */
private fun cappedCoverUrl(url: String): String {
    var result = url.replace("maxresdefault", "sddefault")
    result = Regex("=w(\\d+)-h(\\d+)").replace(result) { match ->
        val w = match.groupValues[1].toIntOrNull() ?: 640
        val h = match.groupValues[2].toIntOrNull() ?: 640
        "=w${minOf(w, 640)}-h${minOf(h, 640)}"
    }
    result = Regex("=s(\\d+)").replace(result) { match ->
        val s = match.groupValues[1].toIntOrNull() ?: 640
        "=s${minOf(s, 640)}"
    }
    return result
}

@Composable
fun rememberCoverUri(
    uri: String?,
    largeUri: String?,
    entityKey: String?,
    preferLarge: Boolean
): String? {
    val context = LocalContext.current
    // Con el ahorro de datos activo en conexión medida, la
    // portada en alta solo se pide en detalle/Now Playing y
    // limitada a ~640 px; las listas y la notificación van
    // con la miniatura.
    val saverActive =
        com.aural.player.data.DataSaverGate.active(context)
    // Paradigma de toda la app: listas siempre con la
    // miniatura; la grande (512) solo en detalle y
    // Now Playing (preferLarge).
    val selected = when {
        preferLarge && !largeUri.isNullOrBlank() ->
            if (saverActive) cappedCoverUrl(largeUri) else largeUri
        // Miniatura siempre a ~240, venga de donde venga
        // el registro (cachés y guardados viejos incluidos).
        else -> uri?.let {
            if (it.startsWith("http")) {
                com.aural.player.data.smallCoverUrl(it)
            } else {
                it
            }
        }
    }
    LaunchedEffect(preferLarge, entityKey, largeUri) {
        if (preferLarge && !entityKey.isNullOrBlank() &&
            !largeUri.isNullOrBlank()
        ) {
            withContext(Dispatchers.IO) {
                HighCoverRegistry.mark(context, entityKey)
            }
        }
    }
    return selected
}

/**
 * Miniatura de carátula con degradado sutil; muestra un icono de nota
 * musical cuando no hay imagen disponible. La decodificación de
 * Coil se limita al tamaño mostrado: una fila de 48 dp no paga
 * el decode de la imagen grande.
 */
@Composable
fun CoverArt(
    uri: String?,
    size: Dp,
    cornerRadius: Dp = size / 6,
    modifier: Modifier = Modifier,
    showBorder: Boolean = true,
    showPlaceholderBackground: Boolean = true,
    largeUri: String? = null,
    entityKey: String? = null,
    preferLarge: Boolean = false,
    sharedCoverKey: String? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val targetPx = with(density) { size.roundToPx() }.coerceAtLeast(1)
    val selectedUri = rememberCoverUri(uri, largeUri, entityKey, preferLarge)
    // Miniatura de respaldo: al pasar a la grande (preferLarge) el
    // request cambia y, mientras la grande decodifica, se vería el
    // placeholder unos ms (flash al centrarse en el carrusel o al
    // abrir el detalle). La miniatura ya está en memoria (vecina o
    // lista) y se pinta debajo hasta que la grande llega.
    val thumbUri = rememberCoverUri(uri, largeUri, entityKey, false)
    var largeLoaded by remember(selectedUri) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(size)
            .sharedCover(sharedCoverKey)
            .clip(RoundedCornerShape(cornerRadius))
            .then(
                // Placeholder suave: degradado vertical sin borde duro (el
                // radial sin radio se veía plano y recortado = el "cuadro"
                // feo). La tarjeta se ve como elemento diseñado, no vacío.
                if (showPlaceholderBackground) Modifier.background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surface
                        )
                    )
                ) else Modifier
            )
            .then(
                if (showBorder) Modifier.border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(cornerRadius)
                ) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        // Icono siempre de fondo: si la imagen falla, no queda el cuadro vacío
        AuralIcon(
            imageVector = LucideIcons.Music,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            modifier = Modifier.size(size / 2.5f)
        )
        if (preferLarge && !largeLoaded &&
            !thumbUri.isNullOrBlank() && thumbUri != selectedUri
        ) {
            AsyncImage(
                model = remember(thumbUri, targetPx) {
                    ImageRequest.Builder(context)
                        .data(android.net.Uri.parse(thumbUri))
                        .size(targetPx)
                        .diskCacheKey(thumbUri)
                        .build()
                },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (!selectedUri.isNullOrBlank()) {
            AsyncImage(
                model = remember(selectedUri, targetPx) {
                    // Clave de memoria explícita + placeholder con la
                    // misma clave: al cambiar el modelo en el slot
                    // central del carrusel, Coil pinta síncronamente
                    // el bitmap ya decodificado como vecina en vez de
                    // un frame vacío con el placeholder (flash
                    // también en canciones offline).
                    val key = "$selectedUri@$targetPx"
                    ImageRequest.Builder(context)
                        .data(android.net.Uri.parse(selectedUri))
                        .size(targetPx)
                        .diskCacheKey(selectedUri)
                        .memoryCacheKey(key)
                        .placeholderMemoryCacheKey(coil.memory.MemoryCache.Key(key))
                        .build()
                },
                contentDescription = "Carátula del álbum",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { largeLoaded = true }
            )
        }
    }
}

/** Fila de canción para listas de la biblioteca. v1.0.7: soporta modo
 *  selección múltiple (checkbox + long-press para entrar al modo). */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SongRow(
    title: String,
    subtitle: String,
    coverUri: String?,
    durationMs: Long,
    isPlaying: Boolean,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    showCheckbox: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onlineBadge: Boolean = false,
    coverLargeUri: String? = null,
    coverEntityKey: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = auralPressSpring(),
        label = "song_press"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else Color.Transparent
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showCheckbox) {
            androidx.compose.material3.Checkbox(
                checked = selected,
                onCheckedChange = null,
                modifier = Modifier.padding(end = 4.dp)
            )
        }
        CoverArt(
            uri = coverUri,
            size = 48.dp,
            largeUri = coverLargeUri,
            entityKey = coverEntityKey
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isPlaying) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (onlineBadge) {
                Spacer(Modifier.height(3.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "En línea",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = formatDuration(durationMs),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (trailing != null) {
            Spacer(Modifier.width(2.dp))
            trailing()
        }
    }
}

/**
 * Estado vacío minimalista con mensaje centrado. Con
 * [auriPose], Auri acompaña el vacío; sin pose (defecto)
 * queda el texto solo, para no llenar la app de mascota.
 */
@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    auriPose: AuriPose? = null
) {
    if (auriPose != null) {
        AuriEmptyContent(
            pose = auriPose,
            bubble = message,
            modifier = modifier
        )
        return
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 220.dp)
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style
                .TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

/**
 * Vacío con Auri protagonista SIN scroll: el tamaño de
 * Auri se calcula desde el alto real disponible (ya
 * descontado el header de la pestaña, porque las
 * constraints son las del hueco que le dejan), la fuente
 * del teléfono y el ancho. Se reserva primero lo que
 * ocupan título, globo (tope 4 líneas) y botón; Auri
 * crece hasta 148 dp si sobra sitio y encoge solo lo
 * necesario para que todo quepa completo de una vez,
 * también con fuente grande. Solo si ni con Auri al
 * mínimo (64 dp) cupiera —fuente máxima en pantalla muy
 * pequeña— se permite scroll, con Auri completo primero.
 */
@Composable
fun AuriEmptyContent(
    pose: AuriPose,
    bubble: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    button: (@Composable () -> Unit)? = null
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale
        val bounded = constraints.hasBoundedHeight
        // Sin alto acotado (item de lista): se estima el
        // hueco útil de la pantalla tras header, pills y
        // miniplayer, para no pasarse del viewport.
        val available = if (bounded) {
            maxHeight
        } else {
            (LocalConfiguration.current.screenHeightDp - 340)
                .coerceAtLeast(280).dp
        }
        val widthDp = maxWidth.value
        fun estLines(text: String, charDp: Float): Int {
            val perLine = ((widthDp - 96f) /
                (charDp * fontScale)).coerceAtLeast(10f)
            return ceil(text.length / perLine).toInt()
                .coerceAtLeast(1)
        }
        val titleH = if (title == null) 0f else
            estLines(title, 12f).coerceAtMost(2) *
                30f * fontScale + 10f
        val bubbleH = estLines(bubble, 7.5f)
            .coerceAtMost(4) * 22f * fontScale + 24f
        val buttonH = if (button == null) 0f else
            52f + 16f
        // Padding vertical 12+12 y hueco tras Auri 12.
        val reserved = 36f + titleH + bubbleH + buttonH
        val auriSize = (available.value - reserved)
            .coerceIn(64f, 148f)
            .coerceAtMost(widthDp * 0.5f).dp
        val needsScroll = bounded &&
            reserved + 64f > available.value
        Column(
            modifier = (if (bounded) {
                Modifier.height(maxHeight)
            } else {
                Modifier
            }).fillMaxWidth()
                .then(
                    if (needsScroll) {
                        Modifier.verticalScroll(
                            rememberScrollState()
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 32.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AuriImage(
                pose = pose,
                modifier = Modifier.size(auriSize)
            )
            Spacer(Modifier.height(12.dp))
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style
                        .TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
            }
            AuriSpeechBubble(bubble)
            if (button != null) {
                Spacer(Modifier.height(16.dp))
                button()
            }
        }
    }
}

/**
 * Globo de texto de Auri: su frase en una burbuja de la
 * casa, que crece con la fuente del teléfono sin cortar
 * nada. Lo usan los estados vacíos donde Auri es
 * protagonista.
 */
@Composable
fun AuriSpeechBubble(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style
                .TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Cuadrícula de tarjetas de álbum/artista con portada cuadrada. */
@Composable
fun MediaGridCard(
    coverUri: String?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedCoverKey: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = auralPressSpring(),
        label = "card_press"
    )
    Column(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(6.dp)
    ) {
        // Portada cuadrada que ocupa todo el ancho de la celda
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .sharedCover(sharedCoverKey)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            // Icono siempre de fondo: si la imagen falla, no queda vacío
            AuralIcon(
                imageVector = LucideIcons.Music,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(40.dp)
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
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Encabezado de sección al estilo de las listas de Aural web. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Estado de la entrada/salida de la barra A-Z (1.5.2).
 * [progress] va de 0 (fuera) a 1 (puesta) y lo mueve un
 * Animatable a ritmo de pantalla; quien lo lee en layout
 * o en dibujo no recompone nada por fotograma. Nace ya en
 * su sitio (1 si la sección abre con barra, 0 si no), así
 * entrar a una sección con el orden A-Z guardado no hace
 * ningún baile: solo se anima cuando [rememberAlphabetBarState]
 * ve cambiar la visibilidad. [mounted] dice si la barra debe
 * estar compuesta: se monta antes de entrar y se desmonta
 * al terminar de salir.
 */
class AlphabetBarState internal constructor(initiallyVisible: Boolean) {
    private val animatable = Animatable(if (initiallyVisible) 1f else 0f)
    private val mountedState = mutableStateOf(initiallyVisible)

    /** Progreso 0..1; leerlo en layout/dibujo, no en composición. */
    val progress: State<Float> = animatable.asState()

    /** ¿La barra va compuesta ahora mismo? (lectura de estado). */
    val mounted: Boolean get() = mountedState.value

    internal suspend fun syncTo(visible: Boolean) {
        // Al entrar se monta primero, ya fuera de sitio y
        // transparente, y desde ahí se anima: nunca aparece
        // de golpe a mitad de camino.
        if (visible) mountedState.value = true
        val target = if (visible) 1f else 0f
        val distance = abs(target - animatable.value)
        if (distance > 0.001f) {
            // Unos 300 ms el recorrido entero, y si el cambio
            // llega a mitad de la animación contraria, el
            // tiempo se acorta en proporción a lo que queda:
            // se da la vuelta desde donde está, sin saltos ni
            // de repente a cámara lenta.
            animatable.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = (300f * distance)
                        .roundToInt()
                        .coerceIn(80, 300),
                    easing = FastOutSlowInEasing
                )
            )
        } else if (animatable.value != target) {
            animatable.snapTo(target)
        }
        // Solo se desmonta si la salida llegó al final: si el
        // efecto se cancela a mitad (volvió a pedirse barra),
        // esta línea no se alcanza y la barra sigue puesta.
        if (!visible) mountedState.value = false
    }
}

/** Estado de la barra A-Z atado a [visible]; ver [AlphabetBarState]. */
@Composable
fun rememberAlphabetBarState(visible: Boolean): AlphabetBarState {
    // El estado nace con la visibilidad de la primera
    // composición, sin animar; el efecto solo mueve algo
    // cuando visible cambia de verdad.
    val state = remember { AlphabetBarState(visible) }
    LaunchedEffect(visible) { state.syncTo(visible) }
    return state
}

/**
 * Reserva a la derecha el sitio de la barra A-Z en proporción
 * a [progress] (0 = nada, 1 = [maxInset] entero), para que la
 * lista se corra suave mientras la barra entra o sale. El
 * progreso se lee SOLO en layout: cada fotograma se remide lo
 * visible con el ancho nuevo, sin recomponer ni una fila.
 * Al hijo se le quita la reserva de su mínimo y de su máximo
 * (viene de fillMaxSize, mínimo = máximo, y si solo se bajara
 * el máximo el mínimo lo seguiría forzando al ancho entero)
 * y hacia fuera se reporta el ancho completo, así el
 * contenedor no se entera de nada.
 */
fun Modifier.animatedAlphabetEndInset(
    progress: State<Float>,
    maxInset: Dp = 32.dp
): Modifier = layout { measurable, constraints ->
    if (constraints.maxWidth == Constraints.Infinity) {
        // Sin ancho acotado no hay sitio que reservar.
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) {
            placeable.placeRelative(0, 0)
        }
    } else {
        val insetPx = (maxInset.toPx() * progress.value.coerceIn(0f, 1f))
            .roundToInt()
            .coerceIn(0, constraints.maxWidth)
        val childMaxWidth = constraints.maxWidth - insetPx
        val childConstraints = constraints.copy(
            minWidth = (constraints.minWidth - insetPx)
                .coerceIn(0, childMaxWidth),
            maxWidth = childMaxWidth
        )
        val placeable = measurable.measure(childConstraints)
        val reportedWidth = (placeable.width + insetPx)
            .coerceIn(constraints.minWidth, constraints.maxWidth)
        layout(reportedWidth, placeable.height) {
            placeable.placeRelative(0, 0)
        }
    }
}

/**
 * Barra lateral A-Z para salto rápido alfabético: aprovecha
 * todo el alto útil del contenedor, desde arriba hasta
 * [bottomInset] por abajo (el sitio del MiniPlayer).
 * Muestra un indicador grande con la letra actual mientras se arrastra.
 * [keys] son las claves de ordenamiento (una por elemento de la lista).
 * [onJumpToIndex] recibe el índice del primer elemento con la letra elegida.
 */
@Composable
fun AlphabetFastScroller(
    keys: List<String>,
    onJumpToIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    // Lista en orden alfabético invertido (1.5.2): la barra
    // se dibuja Z-A para que arrastrar hacia abajo siga la
    // lista; el salto ya era el primer índice de cada letra
    // en el orden visible, así que acierta en ambos sentidos.
    reversed: Boolean = false,
    // Alto que la barra deja libre abajo: con MiniPlayer, su
    // sitio entero para que la Z no quede tapada debajo; sin
    // MiniPlayer el llamador pasa unos 8 dp y la barra estira
    // hasta casi el fondo.
    bottomInset: Dp = 100.dp,
    // Progreso de entrada/salida de AlphabetBarState, si la
    // sección anima la barra; null = barra puesta y quieta,
    // como en las llamadas de siempre.
    progress: State<Float>? = null
) {
    val letterMap = remember(keys) {
        val map = mutableMapOf<Char, Int>()
        keys.forEachIndexed { index, key ->
            val first = key.trim().firstOrNull()?.uppercaseChar() ?: return@forEachIndexed
            val letter = if (first in 'A'..'Z') first else '#'
            if (letter !in map) map[letter] = index
        }
        map
    }
    if (letterMap.isEmpty()) return

    var barHeightPx by remember { mutableStateOf(0) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    // Símbolos primero (#), luego A-Z — 27 elementos en total;
    // invertida, Z-A con los símbolos al final, como la lista.
    val letters = if (reversed) {
        ('Z' downTo 'A').toList() + listOf('#')
    } else {
        listOf('#') + ('A'..'Z').toList()
    }

    fun letterAtY(y: Float): Char? {
        if (barHeightPx <= 0) return null
        val index = ((y / barHeightPx) * letters.size).toInt().coerceIn(0, letters.size - 1)
        return letters[index]
    }

    fun jumpTo(letter: Char) {
        val idx = letterMap[letter] ?: return
        activeLetter = letter
        onJumpToIndex(idx)
    }

    // Tamaño de letra según el alto real que quedó para la
    // barra: en pantalla pequeña la celda por letra se achica
    // y la letra también, en proporción, en vez de quedarse
    // en 11sp fija y solaparse con sus vecinas. Se lee una
    // sola vez al medir, no por fotograma. Nunca baja de 7sp
    // (legible y tocable, porque la celda entera es el toque)
    // ni sube de 11sp, el tamaño de siempre.
    val density = LocalDensity.current
    val letterFontSize = if (barHeightPx > 0) {
        val cellPx = barHeightPx / letters.size.toFloat()
        // TextUnit no es Comparable: se acota el valor en sp (Float)
        // y luego se vuelve a TextUnit, mismo 7..11sp de antes.
        (with(density) { (cellPx * 0.68f).toSp() }.value.coerceIn(7f, 11f)).sp
    } else {
        11.sp
    }

    // El hueco de arriba y de abajo vive en el Box exterior:
    // si quedara en la columna, su altura medida incluiría
    // ese hueco y el arrastre (Y / alto) caería en la letra
    // equivocada, sobre todo abajo con el MiniPlayer.
    Box(
        modifier = modifier.padding(
            top = 8.dp, bottom = bottomInset, end = 2.dp
        )
    ) {
        // ---- Barra de letras (derecha, todo el alto útil) ----
        // Antes era el 78% centrado: arriba sobraba aire y la
        // Z caía bajo el MiniPlayer. Ahora va de arriba del
        // contenedor (margen pequeño) a justo encima del
        // MiniPlayer, con las 27 letras a peso igual: ninguna
        // tapada ni recortada aunque la pantalla sea baja,
        // solo se juntan más. Ancho fijo de 28 dp más 2 de
        // margen, dentro de los 32 que reserva la lista.
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxHeight()
                .width(28.dp)
                .then(
                    // Entrada/salida ligera pero que se nota: se
                    // desliza desde la derecha a la vez que
                    // aparece, al mismo ritmo con que la lista le
                    // hace sitio. El progreso se lee aquí, en la
                    // capa gráfica, así que ningún fotograma
                    // recompone la barra ni sus letras; el toque
                    // sigue a la barra porque la capa también
                    // mueve su zona táctil.
                    progress?.let { barProgress ->
                        Modifier.graphicsLayer {
                            val fraction = barProgress.value.coerceIn(0f, 1f)
                            alpha = fraction
                            translationX = (1f - fraction) * 24.dp.toPx()
                        }
                    } ?: Modifier
                )
                .onGloballyPositioned { barHeightPx = it.size.height }
                // reversed también es clave: si no, al invertir el
                // orden el gesto se quedaba con las letras viejas
                // en la closure y arrastraba al revés de lo visto.
                .pointerInput(letterMap, reversed) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            letterAtY(offset.y)?.let { jumpTo(it) }
                        },
                        onDragEnd = {
                            isDragging = false
                            activeLetter = null
                        },
                        onDragCancel = {
                            isDragging = false
                            activeLetter = null
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            letterAtY(change.position.y)?.let { jumpTo(it) }
                        }
                    )
                }
                .background(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    RoundedCornerShape(16.dp)
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sin relleno vertical dentro de la columna y con
            // cada letra pesando lo mismo, el área de letras es
            // exactamente la barra medida: la Y del arrastre
            // entre 27 cae en la letra que se ve bajo el dedo,
            // en A-Z y en Z-A, sin desfase en los extremos.
            letters.forEach { letter ->
                val enabled = letter in letterMap
                val isActive = letter == activeLetter
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clickable(enabled = enabled) { jumpTo(letter) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (letter == '#') "•" else letter.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = letterFontSize,
                            lineHeight = letterFontSize * 1.2f
                        ),
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        color = when {
                            isActive -> MaterialTheme.colorScheme.primary
                            enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                        },
                        maxLines = 1
                    )
                }
            }
        }

        // ---- Indicador grande de la letra actual ----
        if (isDragging && activeLetter != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(110.dp)
                    .background(
                        androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.75f),
                        androidx.compose.foundation.shape.CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (activeLetter == '#') "•" else activeLetter.toString(),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/**
 * Pantalla de bienvenida: logo de la app con animación de entrada.
 * Con el tema Halloween, el "Aural" usa la fuente de terror en naranja.
 * Con el tema Navidad, el "Aural" va en rojo navideño con un copo ❄.
 */
@Composable
fun SplashScreen(isHalloween: Boolean = false, isChristmas: Boolean = false) {
    var visible by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(50)
        visible = true
    }
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 1f else 0.7f,
        animationSpec = androidx.compose.animation.core.tween(350),
        label = "splash_scale"
    )
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(350),
        label = "splash_alpha"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Bloquea toques durante el splash para que no lleguen a
            // la biblioteca detrás
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (isChristmas) {
            ChristmasHomeAmbient(Modifier.fillMaxSize())
        }
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(
                id = com.aural.player.R.drawable.ic_launcher_foreground
            ),
            contentDescription = "Aural",
            modifier = Modifier
                .size(160.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                },
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                MaterialTheme.colorScheme.primary
            )
        )
    }
}


