// Micro-interacciones elegantes de Aural (paquete
// 2026-12-21, efectos del reel «20 UI effects» que Dahel
// aprobó): corazón líquido, botón de descarga que se
// vuelve progreso, mantener para confirmar, anillo de
// cuenta atrás del Deshacer y cascada en listas cortas.
// Todo ligero: animación local a ritmo de pantalla,
// recomposición estrecha (el valor animado solo se lee en
// la fase de dibujo o en el composable pequeño que lo
// pinta) y respeto a las animaciones apagadas del
// sistema. Cero red, cero datos.
package com.aural.player.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import com.aural.player.shared.LucideIcons
import com.aural.player.shared.AuralIcon
import com.aural.player.shared.AuralIconStyle
import com.aural.player.shared.AuralIconStyleState

/** Animaciones del sistema encendidas (misma lectura que
 *  AuriImage): si el usuario las apagó, los efectos van
 *  directos a su estado final. */
@Composable
internal fun auralAnimationsOn(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        } catch (e: Exception) {
            true
        }
    }
}

/**
 * Corazón líquido: al marcar Favorita se llena de líquido
 * con una ola que se agita y se asienta; al quitar, se
 * vacía con la misma elegancia. El nivel y la ola se leen
 * solo en Canvas (fase de dibujo).
 */
@Composable
internal fun LiquidHeart(
    isFavorite: Boolean,
    modifier: Modifier = Modifier,
    filledColor: Color = MaterialTheme.colorScheme.primary,
    outlineColor: Color =
        MaterialTheme.colorScheme.onSurfaceVariant
) {
    val animationsOn = auralAnimationsOn()
    val level = remember {
        Animatable(if (isFavorite) 1f else 0f)
    }
    val slosh = remember { Animatable(0f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(isFavorite) {
        if (first) {
            first = false
            level.snapTo(if (isFavorite) 1f else 0f)
            return@LaunchedEffect
        }
        if (!animationsOn) {
            level.snapTo(if (isFavorite) 1f else 0f)
            slosh.snapTo(0f)
            return@LaunchedEffect
        }
        launch {
            slosh.snapTo(1f)
            slosh.animateTo(
                0f,
                tween(durationMillis = 750, easing = FastOutSlowInEasing)
            )
        }
        level.animateTo(
            if (isFavorite) 1f else 0f,
            tween(durationMillis = 620, easing = FastOutSlowInEasing)
        )
    }
    val pop by animateFloatAsState(
        targetValue = if (isFavorite) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        label = "corazon-liquido-pop"
    )
    // El favorito sigue el pack de iconos en todos los
    // temas: el corazon liquido propio es solo de Lucide;
    // Pixelart, Solar y Sticker pintan su corazon (orden
    // de Dahel, 2026-12-24; antes solo cambiaba en
    // Doomsday/Avengers, que usa estrella del pack).
    if (AuralIconStyleState.current != AuralIconStyle.LUCIDE) {
        AuralIcon(
            imageVector = if (isFavorite) {
                LucideIcons.HeartFilled
            } else {
                LucideIcons.Heart
            },
            contentDescription = "Favorito",
            tint = if (isFavorite) filledColor else outlineColor,
            modifier = modifier.graphicsLayer {
                val s = if (animationsOn) pop else 1f
                scaleX = s
                scaleY = s
            }
        )
        return
    }
    Canvas(
        modifier
            .graphicsLayer {
                val s = if (animationsOn) pop else 1f
                scaleX = s
                scaleY = s
            }
            .semantics {
                contentDescription = "Favorito"
            }
    ) {
        val w = size.width
        val h = size.height
        // Corazón en coordenadas unidad, escalado al lienzo.
        fun px(x: Float) = x * w
        fun py(y: Float) = y * h
        val heart = Path().apply {
            moveTo(px(0.50f), py(0.88f))
            cubicTo(
                px(0.08f), py(0.58f), px(0.04f), py(0.38f),
                px(0.10f), py(0.24f)
            )
            cubicTo(
                px(0.17f), py(0.09f), px(0.36f), py(0.05f),
                px(0.50f), py(0.20f)
            )
            cubicTo(
                px(0.64f), py(0.05f), px(0.83f), py(0.09f),
                px(0.90f), py(0.24f)
            )
            cubicTo(
                px(0.96f), py(0.38f), px(0.92f), py(0.58f),
                px(0.50f), py(0.88f)
            )
            close()
        }
        val fill = level.value.coerceIn(0f, 1f)
        if (fill > 0.001f) {
            clipPath(heart) {
                val surfaceY = h * (1f - fill)
                val amp = h * 0.055f * slosh.value
                val phase = slosh.value * 6.5f
                val liquid = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, surfaceY)
                    val steps = 24
                    for (i in 0..steps) {
                        val x = w * i / steps
                        val y = surfaceY +
                            amp * sin(
                                (x / w) * 2f * PI.toFloat() +
                                    phase
                            )
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(liquid, filledColor)
            }
        }
        drawPath(
            heart,
            color = if (fill > 0.97f) filledColor else outlineColor,
            style = Stroke(
                width = w * 0.075f,
                cap = StrokeCap.Round
            )
        )
    }
}

/**
 * Mantener para confirmar: el relleno avanza mientras se
 * mantiene pulsado; soltar antes lo drena y no pasa nada.
 * Al completarse confirma una sola vez. Accesibilidad:
 * la acción de pulsación larga de TalkBack confirma de
 * forma deliberada (quien no puede mantener tiene esa
 * vía), y el diálogo que lo contiene sigue trayendo su
 * Cancelar.
 *
 * La acción se resalta dentro del texto del diálogo
 * (HoldDeleteDialog), sin pill encima (corrección de
 * Dahel). Etiqueta «Mantén pulsado para …», pulso
 * inicial del relleno al aparecer y el rojo llenando el
 * botón COMPLETO de izquierda a derecha.
 */
@Composable
internal fun HoldToConfirmButton(
    label: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    holdMillis: Int = 900
) {
    val animationsOn = auralAnimationsOn()
    val fill = remember { Animatable(0f) }
    val pulse = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var confirmed by remember { mutableStateOf(false) }
    var touched by remember { mutableStateOf(false) }
    val error = MaterialTheme.colorScheme.error
    val onError = MaterialTheme.colorScheme.onError
    // Pulso inicial: dos amagos de relleno al aparecer el
    // diálogo, para que se entienda el gesto sin leer.
    // Se corta en cuanto el dedo toca el botón.
    LaunchedEffect(Unit) {
        if (!animationsOn) return@LaunchedEffect
        repeat(2) {
            if (touched || confirmed) return@LaunchedEffect
            pulse.animateTo(
                0.22f,
                tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
            pulse.animateTo(
                0f,
                tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
    }
    Column(modifier = modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(999.dp))
                .border(
                    1.5.dp, error.copy(alpha = 0.8f),
                    RoundedCornerShape(999.dp)
                )
                .semantics {
                    role = Role.Button
                    contentDescription =
                        "$label. Mantén pulsado para confirmar"
                    onLongClick(label = "Confirmar $label") {
                        if (!confirmed) {
                            confirmed = true
                            onConfirm()
                        }
                        true
                    }
                }
                .pointerInput(holdMillis, animationsOn) {
                    detectTapGestures(
                        onPress = {
                            if (confirmed) return@detectTapGestures
                            touched = true
                            scope.launch { pulse.snapTo(0f) }
                            val job = scope.launch {
                                if (animationsOn) {
                                    fill.animateTo(
                                        1f,
                                        tween(
                                            durationMillis = holdMillis,
                                            easing = LinearEasing
                                        )
                                    )
                                } else {
                                    fill.snapTo(1f)
                                }
                                if (!confirmed) {
                                    confirmed = true
                                    onConfirm()
                                }
                            }
                            tryAwaitRelease()
                            job.cancel()
                            if (!confirmed) {
                                scope.launch {
                                    fill.animateTo(
                                        0f,
                                        tween(
                                            durationMillis = 240,
                                            easing = FastOutSlowInEasing
                                        )
                                    )
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Relleno del botón COMPLETO: el Canvas cubre
            // todo el Box (el padding va en el texto, no
            // en el contenedor) y se lee en dibujo.
            Canvas(Modifier.matchParentSize()) {
                val f = maxOf(fill.value, pulse.value)
                    .coerceIn(0f, 1f)
                if (f > 0f) {
                    drawRect(
                        color = error,
                        size = Size(size.width * f, size.height)
                    )
                }
            }
            val filledEnough by remember {
                derivedStateOf { fill.value > 0.45f }
            }
            Text(
                text = "Mantén pulsado para " +
                    label.replaceFirstChar { it.lowercase() },
                color = if (filledEnough) onError else error,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                textAlign = androidx.compose.ui.text.style
                    .TextAlign.Center,
                modifier = Modifier.padding(
                    horizontal = 18.dp, vertical = 10.dp
                )
            )
        }
    }
}

/**
 * Diálogo destructivo con mantener para confirmar.
 * Corrección de Dahel (captura 2026-12-21): la acción se
 * resalta DENTRO del texto («Mantén pulsado Eliminar» en
 * negrita y color de error), sin pill encima; tamaño
 * mínimo con crecimiento automático según contenido y
 * fuente (nada fijo que recorte ni sobre); botones a
 * ancho completo y separados, Cancelar sin pegarse.
 */
@Composable
internal fun HoldDeleteDialog(
    title: String,
    body: String,
    confirmLabel: String = "Eliminar",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val error = MaterialTheme.colorScheme.error
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 420.dp)
                .heightIn(min = 200.dp)
        ) {
            Column(
                Modifier
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = buildAnnotatedString {
                        append(body)
                        append(" ")
                        withStyle(
                            SpanStyle(
                                color = error,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append(
                                "Mantén pulsado " + confirmLabel
                            )
                        }
                        append(" para confirmar.")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))
                HoldToConfirmButton(
                    label = confirmLabel,
                    onConfirm = onConfirm,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Cancelar") }
            }
        }
    }
}

/**
 * Botón de descarga que se vuelve progreso: el círculo
 * con la flecha se aplasta a una barra fina que se llena;
 * al terminar, check y vuelve a su forma. Cancelar sigue
 * disponible durante la descarga.
 */
@Composable
internal fun MorphDownloadButton(
    downloading: Boolean,
    progress: Float,
    done: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val animationsOn = auralAnimationsOn()
    val barHeight by animateDpAsState(
        targetValue = if (downloading) 10.dp else 48.dp,
        animationSpec = tween(
            durationMillis = if (animationsOn) 320 else 0,
            easing = FastOutSlowInEasing
        ),
        label = "descarga-morph-alto"
    )
    val shownProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = if (animationsOn) 240 else 0,
            easing = LinearEasing
        ),
        label = "descarga-morph-progreso"
    )
    val downloadInteraction = remember {
        MutableInteractionSource()
    }
    Column(
        modifier.width(64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .width(56.dp)
                .height(barHeight)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (downloading) {
                        color.copy(alpha = 0.18f)
                    } else {
                        Color.Transparent
                    }
                )
                .then(
                    if (!downloading && !done) {
                        Modifier.clickable(
                            interactionSource = downloadInteraction,
                            indication = null
                        ) { onDownload() }
                    } else {
                        Modifier
                    }
                )
                .semantics {
                    contentDescription = when {
                        done -> "Descargada"
                        downloading ->
                            "Descargando ${(progress * 100).toInt()}%"
                        else -> "Descargar"
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (downloading) {
                Canvas(Modifier.matchParentSize()) {
                    drawRect(
                        color = color,
                        size = Size(
                            size.width * shownProgress,
                            size.height
                        )
                    )
                }
            } else if (done) {
                AuralIcon(
                    LucideIcons.Check,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(28.dp)
                )
            } else {
                AuralIcon(
                    LucideIcons.Download,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        if (downloading) {
            Spacer(Modifier.height(4.dp))
            Text(
                "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall
            )
            IconButton(
                onClick = onCancel,
                modifier = Modifier.size(32.dp)
            ) {
                AuralIcon(
                    LucideIcons.X,
                    contentDescription = "Cancelar descarga",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Barra «Deshacer» con anillo radial de cuenta atrás: el
 * anillo muestra cuánto queda de la ventana de 6 s. Vive
 * como composable suelto para poder dibujarse también
 * dentro de una hoja modal (la cola), porque la hoja es
 * otra ventana y la barra de la ventana principal queda
 * detrás de su velo.
 */
@Composable
internal fun UndoBar(
    noticeId: Long,
    text: String,
    shownAtMs: Long,
    durationMs: Long,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animationsOn = auralAnimationsOn()
    val remaining = remember(noticeId) {
        val elapsed = System.currentTimeMillis() - shownAtMs
        val left = (durationMs - elapsed).coerceAtLeast(0L)
        Animatable(
            if (durationMs > 0) {
                left.toFloat() / durationMs.toFloat()
            } else {
                0f
            }
        )
    }
    LaunchedEffect(noticeId) {
        val elapsed = System.currentTimeMillis() - shownAtMs
        val left = (durationMs - elapsed).coerceAtLeast(0L)
        if (animationsOn && left > 0) {
            remaining.animateTo(
                0f,
                tween(
                    durationMillis = left.toInt(),
                    easing = LinearEasing
                )
            )
        } else {
            remaining.snapTo(0f)
        }
    }
    val ringColor = MaterialTheme.colorScheme.inversePrimary
    val trackColor =
        MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.25f)
    Row(
        modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.inverseSurface)
            .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(22.dp)) {
            val stroke = 2.5.dp.toPx()
            val inset = stroke / 2f
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(
                    size.width - stroke,
                    size.height - stroke
                ),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * remaining.value.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(
                    size.width - stroke,
                    size.height - stroke
                ),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(Modifier.width(4.dp))
        TextButton(onClick = onUndo) {
            Text(
                "Deshacer",
                color = MaterialTheme.colorScheme.inversePrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/**
 * Cascada en listas cortas: cada fila entra con 50 ms de
 * retardo sobre la anterior (tope 8 filas), solo en su
 * primera aparición. No usar en listas grandes ni en
 * LazyColumn con scroll: ahí la fila que entra al
 * deslizar repetiría la entrada.
 */
@Composable
internal fun Modifier.cascadeIn(index: Int): Modifier {
    if (index < 0 || index >= 8) return this
    val animationsOn = auralAnimationsOn()
    val progress = remember {
        Animatable(if (animationsOn) 0f else 1f)
    }
    LaunchedEffect(Unit) {
        if (animationsOn) {
            delay(index * 50L)
            progress.animateTo(
                1f,
                tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
        }
    }
    val density = LocalDensity.current
    val risePx = with(density) { 14.dp.toPx() }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * risePx
    }
}

/** Separador fino cabecera→contenido en menús, estilo
 *  captura de Dahel: línea completa, sin hueco muerto. */
@Composable
internal fun AuralMenuDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .height(1.dp)
            .background(
                MaterialTheme.colorScheme.outlineVariant
                    .copy(alpha = 0.65f)
            )
    )
}
