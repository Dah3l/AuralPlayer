// Botón de colapsar/expandir la barra lateral de escritorio. Glifo
// propio dibujado en Canvas (no depende de los packs de iconos):
// un rectángulo con divisoria; el panel izquierdo aparece relleno
// cuando la barra está abierta.
package com.aural.player.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun SidebarToggleButton(
    expanded: Boolean,
    tint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = label }
    ) {
        Canvas(Modifier.size(22.dp)) {
            val stroke = 1.8.dp.toPx()
            val w = size.width
            val h = size.height
            val divider = w * 0.38f
            drawRoundRect(
                color = tint,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(w - stroke, h - stroke),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = stroke)
            )
            if (expanded) {
                drawRoundRect(
                    color = tint.copy(alpha = 0.3f),
                    topLeft = Offset(stroke, stroke),
                    size = Size(divider - stroke * 1.5f, h - stroke * 2f),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }
            drawLine(
                color = tint,
                start = Offset(divider, stroke),
                end = Offset(divider, h - stroke),
                strokeWidth = stroke
            )
        }
    }
}
