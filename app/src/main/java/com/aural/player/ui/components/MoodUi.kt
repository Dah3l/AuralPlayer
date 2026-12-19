// «Tu mood»: iconos vectoriales propios y selector con el
// slide de pills de Aural. La tarjeta de Inicio no carga
// ninguna portada: icono + degradado, cero red.
package com.aural.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aural.player.data.AuralMood

private fun moodVector(
    name: String,
    block: ImageVector.Builder.() -> Unit
): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .apply(block).build()

private fun ImageVector.Builder.strokePath(
    width: Float = 1.9f,
    block: androidx.compose.ui.graphics.vector
        .PathBuilder.() -> Unit
) {
    path(
        fill = SolidColor(Color.Transparent),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block
    )
}

private fun ImageVector.Builder.fillPath(
    block: androidx.compose.ui.graphics.vector
        .PathBuilder.() -> Unit
) {
    path(
        fill = SolidColor(Color.Black),
        pathBuilder = block
    )
}

private fun ImageVector.Builder.circle(
    cx: Float, cy: Float, r: Float, filled: Boolean = false
) {
    if (filled) {
        fillPath {
            moveTo(cx - r, cy)
            arcTo(r, r, 0f, false, true, cx + r, cy)
            arcTo(r, r, 0f, false, true, cx - r, cy)
            close()
        }
    } else {
        strokePath {
            moveTo(cx - r, cy)
            arcTo(r, r, 0f, false, true, cx + r, cy)
            arcTo(r, r, 0f, false, true, cx - r, cy)
            close()
        }
    }
}

private fun ImageVector.Builder.sparkle(
    cx: Float, cy: Float, r: Float
) {
    fillPath {
        moveTo(cx, cy - r)
        curveTo(
            cx + r * 0.18f, cy - r * 0.18f,
            cx + r * 0.18f, cy - r * 0.18f,
            cx + r, cy
        )
        curveTo(
            cx + r * 0.18f, cy + r * 0.18f,
            cx + r * 0.18f, cy + r * 0.18f,
            cx, cy + r
        )
        curveTo(
            cx - r * 0.18f, cy + r * 0.18f,
            cx - r * 0.18f, cy + r * 0.18f,
            cx - r, cy
        )
        curveTo(
            cx - r * 0.18f, cy - r * 0.18f,
            cx - r * 0.18f, cy - r * 0.18f,
            cx, cy - r
        )
        close()
    }
}

/** Icono vectorial de cada mood (pesa en Entrenamiento). */
fun auralMoodIcon(mood: AuralMood): ImageVector =
    when (mood) {
        AuralMood.AUTOMATIC -> moodVector("MoodAutomatic") {
            // Ondas de sonido + destello.
            strokePath(2.1f) {
                moveTo(3f, 10f); lineTo(3f, 14f)
                moveTo(7f, 7f); lineTo(7f, 17f)
                moveTo(11f, 4.5f); lineTo(11f, 19.5f)
                moveTo(15f, 8f); lineTo(15f, 16f)
            }
            sparkle(19.2f, 5.2f, 2.6f)
        }
        AuralMood.HAPPY -> moodVector("MoodHappy") {
            // Sol sonriente.
            circle(12f, 12f, 5.2f)
            strokePath(1.8f) {
                moveTo(12f, 2.5f); lineTo(12f, 4.5f)
                moveTo(12f, 19.5f); lineTo(12f, 21.5f)
                moveTo(2.5f, 12f); lineTo(4.5f, 12f)
                moveTo(19.5f, 12f); lineTo(21.5f, 12f)
                moveTo(5.2f, 5.2f); lineTo(6.6f, 6.6f)
                moveTo(17.4f, 17.4f); lineTo(18.8f, 18.8f)
                moveTo(18.8f, 5.2f); lineTo(17.4f, 6.6f)
                moveTo(6.6f, 17.4f); lineTo(5.2f, 18.8f)
                moveTo(9.2f, 13.4f)
                curveTo(10.4f, 14.8f, 13.6f, 14.8f, 14.8f, 13.4f)
            }
            circle(9.8f, 10.8f, 0.65f, filled = true)
            circle(14.2f, 10.8f, 0.65f, filled = true)
        }
        AuralMood.CHILL -> moodVector("MoodChill") {
            // Luna con nube.
            strokePath {
                moveTo(19f, 14.5f)
                curveTo(16.8f, 16.7f, 13.4f, 17.4f, 10.5f, 15.8f)
                curveTo(7.2f, 14f, 5.8f, 10.2f, 7.4f, 6.8f)
                curveTo(8.2f, 5.1f, 9.6f, 3.8f, 11.4f, 3.2f)
                curveTo(9.8f, 5.2f, 9.4f, 8f, 10.6f, 10.4f)
                curveTo(12.2f, 13.6f, 15.8f, 14.8f, 19f, 14.5f)
                close()
            }
            strokePath(1.7f) {
                moveTo(8f, 20.5f)
                lineTo(17.5f, 20.5f)
                curveTo(19.4f, 20.5f, 20.5f, 19.3f, 20.2f, 18.1f)
                curveTo(19.9f, 16.9f, 18.7f, 16.2f, 17.5f, 16.4f)
            }
        }
        AuralMood.FOCUS -> moodVector("MoodFocus") {
            // Diana.
            circle(12f, 12f, 8.5f)
            circle(12f, 12f, 4.8f)
            circle(12f, 12f, 1.5f, filled = true)
        }
        AuralMood.WORKOUT -> moodVector("MoodWorkout") {
            // Pesa (corrección expresa de Dahel, no rayo).
            fillPath {
                moveTo(2.5f, 9f); lineTo(5f, 9f)
                lineTo(5f, 15f); lineTo(2.5f, 15f); close()
                moveTo(5.8f, 6.5f); lineTo(8.4f, 6.5f)
                lineTo(8.4f, 17.5f); lineTo(5.8f, 17.5f); close()
                moveTo(15.6f, 6.5f); lineTo(18.2f, 6.5f)
                lineTo(18.2f, 17.5f); lineTo(15.6f, 17.5f); close()
                moveTo(19f, 9f); lineTo(21.5f, 9f)
                lineTo(21.5f, 15f); lineTo(19f, 15f); close()
                moveTo(8.4f, 10.8f); lineTo(15.6f, 10.8f)
                lineTo(15.6f, 13.2f); lineTo(8.4f, 13.2f); close()
            }
        }
        AuralMood.SAD -> moodVector("MoodSad") {
            // Nube con lluvia.
            strokePath {
                moveTo(7f, 16.5f)
                curveTo(4.8f, 16.5f, 3.2f, 14.9f, 3.4f, 12.9f)
                curveTo(3.6f, 11.2f, 5f, 10.1f, 6.7f, 10.2f)
                curveTo(7.7f, 7.8f, 10f, 6.3f, 12.6f, 6.6f)
                curveTo(15.4f, 6.9f, 17.4f, 9f, 17.5f, 11.6f)
                curveTo(19.3f, 11.9f, 20.6f, 13.4f, 20.4f, 15f)
                curveTo(20.2f, 15.9f, 19.4f, 16.5f, 18.4f, 16.5f)
                close()
                moveTo(7.5f, 19f); lineTo(6.8f, 21.2f)
                moveTo(12f, 19f); lineTo(11.3f, 21.2f)
                moveTo(16.5f, 19f); lineTo(15.8f, 21.2f)
            }
        }
        AuralMood.ROMANTIC -> moodVector("MoodRomantic") {
            // Corazón.
            fillPath {
                moveTo(12f, 20.5f)
                curveTo(6.2f, 16.2f, 3f, 13f, 3f, 9.7f)
                curveTo(3f, 6.8f, 5.2f, 4.8f, 7.8f, 4.8f)
                curveTo(9.5f, 4.8f, 11f, 5.8f, 12f, 7.3f)
                curveTo(13f, 5.8f, 14.5f, 4.8f, 16.2f, 4.8f)
                curveTo(18.8f, 4.8f, 21f, 6.8f, 21f, 9.7f)
                curveTo(21f, 13f, 17.8f, 16.2f, 12f, 20.5f)
                close()
            }
        }
        AuralMood.PARTY -> moodVector("MoodParty") {
            // Bola disco.
            strokePath(1.7f) {
                moveTo(12f, 2.5f); lineTo(12f, 5f)
                moveTo(5f, 12f)
                curveTo(8f, 10.2f, 16f, 10.2f, 19f, 12f)
                moveTo(5.8f, 16.8f)
                curveTo(9f, 18.2f, 15f, 18.2f, 18.2f, 16.8f)
                moveTo(12f, 5f)
                curveTo(9.8f, 9f, 9.8f, 15f, 12f, 19f)
                moveTo(12f, 5f)
                curveTo(14.2f, 9f, 14.2f, 15f, 12f, 19f)
            }
            circle(12f, 12f, 7f)
            sparkle(20f, 5f, 1.8f)
            sparkle(4f, 19.5f, 1.5f)
        }
    }

/** Acento de cada mood; se mezcla con el tema al pintar. */
fun auralMoodAccent(mood: AuralMood): Color = when (mood) {
    AuralMood.AUTOMATIC -> Color(0xFF14B8A6)
    AuralMood.HAPPY -> Color(0xFFF59E0B)
    AuralMood.CHILL -> Color(0xFF6366F1)
    AuralMood.FOCUS -> Color(0xFF0EA5E9)
    AuralMood.WORKOUT -> Color(0xFFEF4444)
    AuralMood.SAD -> Color(0xFF64748B)
    AuralMood.ROMANTIC -> Color(0xFFEC4899)
    AuralMood.PARTY -> Color(0xFFA855F7)
}

/**
 * Arte de la tarjeta/cabecera mood: degradado suave del
 * acento mezclado con el tema + icono grande en círculo.
 * Sin imagen remota ni local: cero datos y cero espera.
 */
@Composable
fun MoodArtwork(
    mood: AuralMood,
    modifier: Modifier = Modifier,
    iconSize: Dp = 64.dp
) {
    val scheme = MaterialTheme.colorScheme
    val accent = auralMoodAccent(mood)
    val icon = remember(mood) { auralMoodIcon(mood) }
    val top = lerp(accent, scheme.primary, 0.28f)
    val bottom = lerp(accent, scheme.surface, 0.42f)
    Box(
        modifier.background(
            Brush.linearGradient(listOf(top, bottom))
        ),
        contentAlignment = Alignment.Center
    ) {
        // Halo suave detrás del icono, contenido en la
        // tarjeta y sin tapar el texto de abajo.
        Box(
            Modifier
                .size(iconSize * 1.9f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
        )
        Box(
            Modifier
                .size(iconSize * 1.45f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .border(
                    1.dp,
                    Color.White.copy(alpha = 0.38f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = mood.label,
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Selector de mood con el slide de pills existente. La
 * fila se desplaza de lado en pantallas pequeñas y trae
 * la pill elegida a la vista con su margen.
 */
@Composable
fun MoodSelector(
    selected: AuralMood,
    onSelect: (AuralMood) -> Unit,
    modifier: Modifier = Modifier,
    showDescription: Boolean = true
) {
    val scrollState = rememberScrollState()
    val labels = remember {
        AuralMood.entries.map { it.label }
    }
    val icons = remember {
        AuralMood.entries.map { auralMoodIcon(it) }
    }
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 16.dp)
        ) {
            AuralSlidingPills(
                labels = labels,
                selectedIndex = selected.ordinal,
                onSelect = { index ->
                    val mood = AuralMood.entries[index]
                    if (mood != selected) onSelect(mood)
                },
                icons = icons,
                scrollState = scrollState,
                autoScrollTo = selected.ordinal,
                minHeight = 40.dp,
                horizontalPadding = 12.dp,
                verticalPadding = 8.dp
            )
        }
        if (showDescription) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = selected.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme
                    .onSurfaceVariant,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
