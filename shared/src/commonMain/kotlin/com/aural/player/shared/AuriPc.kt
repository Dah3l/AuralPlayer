// Aurelio en PC con las fotitos canónicas del teléfono (poses
// imagen, pares claro/oscuro por luminancia del tema), una pose
// propia por momento. Nada de vector: Dahel pidió el de las
// fotitos. Fijo, sin bounce, sombra pegada a la base.
package com.aural.player.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

enum class AuriPosePc {
    SALUDANDO, CELEBRANDO, TRISTE, VELA, DORMIDO, SIN_CONEXION,
    CAJA, PLAYLIST, RADIO, PODCAST, DESCARGAS, FAVORITAS, LUPA,
    DJ, BALON, NOCTURNO, NAVIDAD, ANO_NUEVO
}

/** Bytes WebP de la pose; en PC salen de los assets canónicos. */
expect fun auriPoseBytesPc(pose: AuriPosePc, dark: Boolean): ByteArray?

@Composable
fun AurelioPc(
    modifier: Modifier = Modifier.size(120.dp),
    pose: AuriPosePc = AuriPosePc.SALUDANDO
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bitmap = remember(pose, dark) {
        auriPoseBytesPc(pose, dark)?.let { decodeImageBitmap(it) }
    }
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            drawOval(
                Color.Black.copy(alpha = if (dark) 0.38f else 0.22f),
                topLeft = Offset(size.width * 0.22f, size.height * 0.93f),
                size = Size(size.width * 0.56f, size.height * 0.05f)
            )
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Aurelio",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
