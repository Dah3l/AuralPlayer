// Indicador de carga de Aural: el logo (punto turquesa + tres
// barras) con las barras moviéndose como un ecualizador. Sustituye
// al spinner circular en toda la app.
package com.aural.player.shared

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

// Turquesa del logo (el mismo de la marca de afiliado).
private val AuralLoadingDot = Color(0xFF2ED3B7)

// Alturas mínima y máxima de cada barra, como fracción del lado.
private val AuralBarMinHeights = floatArrayOf(0.30f, 0.34f, 0.30f)
private val AuralBarMaxHeights = floatArrayOf(0.62f, 0.92f, 0.74f)

/**
 * Carga con el logo de Aural: punto turquesa a la izquierda y tres
 * barras redondeadas de alturas distintas que suben y bajan como un
 * ecualizador (seno desfasado por barra, onda que viaja).
 *
 * Ligero: la fase se lee solo dentro del dibujo del [Canvas], así que
 * la animación invalida el dibujo y no recompone por frame.
 *
 * Tamaño por defecto 36 dp; si el llamador fija el suyo con
 * `Modifier.size(...)` (16/20/22/24 dp en botones y filas), ese manda:
 * el `size(36.dp)` va después del modifier recibido y queda recortado
 * a las restricciones que este imponga.
 */
@Composable
fun AuralLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val transition = rememberInfiniteTransition(label = "auralLoading")
    // Estado sin leer aquí: solo se lee en la fase de dibujo.
    val phaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auralLoadingPhase"
    )
    Canvas(
        modifier
            .size(36.dp)
            .semantics { contentDescription = "Cargando" }
    ) {
        val phase = phaseState.value
        // Todo proporcional al lado menor: se lee igual a 16 que a 56 dp.
        val s = minOf(size.width, size.height)
        val originX = (size.width - s) / 2f
        val originY = (size.height - s) / 2f
        val centerY = originY + s / 2f

        // Punto turquesa, con un pulso suave al ritmo de las barras.
        val dotRadius = s * 0.10f * (1f + 0.10f * sin(phase))
        drawCircle(
            color = AuralLoadingDot,
            radius = dotRadius,
            center = Offset(originX + s * 0.16f, centerY)
        )

        // Tres barras redondeadas centradas en vertical. Cada una oscila
        // entre su mínimo y su máximo (distintos, como en el logo) con
        // el seno desfasado 120° respecto a la anterior.
        val barWidth = s * 0.14f
        val barStep = s * 0.23f
        val firstBarX = originX + s * 0.34f
        for (i in 0 until 3) {
            val wave = 0.5f + 0.5f * sin(phase - i * (2f * PI.toFloat() / 3f))
            val barHeight = s * (AuralBarMinHeights[i] + (AuralBarMaxHeights[i] - AuralBarMinHeights[i]) * wave)
            drawRoundRect(
                color = color,
                topLeft = Offset(
                    firstBarX + i * barStep,
                    centerY - barHeight / 2f
                ),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
