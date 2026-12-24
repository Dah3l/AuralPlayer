// Estilo de iconos elegido por el usuario en Apariencia:
// Lucide (actual), Pixelart, Solar o Sticker. Vadivam quedo
// fuera por ser casi identico a Lucide (decision de Dahel,
// 2026-12-24). Los sitios de llamada siguen pidiendo
// LucideIcons.X; el getter devuelve el vector del estilo
// activo. AuralIcons delega igual: en Lucide conserva el
// solido propio y en los demas estilos usa el set elegido,
// transporte de Now Playing incluido. Sticker es multicolor y no se tine:
// AuralIcon lo pinta sin tinte y el activo se marca por
// fondo/escala en la navegacion y el selector.
package com.aural.player.shared

import androidx.compose.foundation.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class AuralIconStyle(val id: String, val label: String) {
    LUCIDE("lucide", "Lucide"),
    PIXELART("pixelart", "Pixelart"),
    SOLAR("solar", "Solar"),
    STICKER("sticker", "Sticker");

    companion object {
        fun fromId(id: String?): AuralIconStyle =
            entries.firstOrNull { it.id == id } ?: LUCIDE
    }
}

object AuralIconStyleState {
    var current: AuralIconStyle by mutableStateOf(AuralIconStyle.LUCIDE)
}

/**
 * Sustituye a Icon(imageVector, ...) en toda la app: delega
 * en Material3 salvo con vectores Sticker (nombre sticker:*),
 * que se pintan con Image y sus colores propios, sin tinte.
 */
@Composable
fun AuralIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    if (imageVector.name.startsWith("sticker:")) {
        Image(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = modifier
        )
    } else {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint
        )
    }
}
