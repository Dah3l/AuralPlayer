// «Tu mood»: iconos PNG enviados por Dahel (Automático
// conserva ondas + destello) y selector tipo playlist
// reciente: botón con el valor actual que abre un modal
// con cada mood explicado. Inicio no carga portada.
package com.aural.player.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aural.player.data.AuralMood

/** Automático no trajo PNG: ondas de sonido + destello. */
private val automaticMoodIcon: ImageVector =
    ImageVector.Builder(
        "MoodAutomatic", 24.dp, 24.dp, 24f, 24f
    ).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.1f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 10f); lineTo(3f, 14f)
            moveTo(7f, 7f); lineTo(7f, 17f)
            moveTo(11f, 4.5f); lineTo(11f, 19.5f)
            moveTo(15f, 8f); lineTo(15f, 16f)
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(19.2f, 2.6f)
            curveTo(19.7f, 4.7f, 19.7f, 4.7f, 21.8f, 5.2f)
            curveTo(19.7f, 5.7f, 19.7f, 5.7f, 19.2f, 7.8f)
            curveTo(18.7f, 5.7f, 18.7f, 5.7f, 16.6f, 5.2f)
            curveTo(18.7f, 4.7f, 18.7f, 4.7f, 19.2f, 2.6f)
            close()
        }
    }.build()

/**
 * Icono de un mood teñido por alfa: los PNG de Dahel en
 * Feliz/Chill/Enfocado/Entrenamiento/Triste/Romántico/
 * Fiesta y el vector de ondas en Automático. Sin caja
 * blanca ni halo en claro, oscuro, Sakura o Doomsday.
 */
@Composable
fun MoodIcon(
    mood: AuralMood,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = mood.label
) {
    val bitmap = remember(mood) { auralMoodBitmap(mood) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(tint),
            filterQuality = FilterQuality.High
        )
    } else {
        Icon(
            imageVector = automaticMoodIcon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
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
 * acento mezclado con el tema + icono PNG de Dahel en
 * círculo, en tamaño moderado para que no pixele. Sin
 * imagen remota: cero datos y cero espera en Inicio.
 */
@Composable
fun MoodArtwork(
    mood: AuralMood,
    modifier: Modifier = Modifier,
    iconSize: Dp = 64.dp
) {
    val scheme = MaterialTheme.colorScheme
    val accent = auralMoodAccent(mood)
    val top = lerp(accent, scheme.primary, 0.28f)
    val bottom = lerp(accent, scheme.surface, 0.42f)
    val shownIconSize = if (iconSize > 68.dp) 68.dp else iconSize
    Box(
        modifier.background(
            Brush.linearGradient(listOf(top, bottom))
        ),
        contentAlignment = Alignment.Center
    ) {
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
            MoodIcon(
                mood = mood,
                tint = Color.White,
                modifier = Modifier.size(shownIconSize)
            )
        }
    }
}

/**
 * Selector de mood como el de playlist reciente
 * (Agregadas recientemente): botón redondo con el valor
 * actual y flecha; al pulsarlo abre el modal de moods.
 * Elegir cierra y avisa una sola vez; cancelar o tocar
 * fuera no cambia nada ni gasta datos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodSelector(
    selected: AuralMood,
    onSelect: (AuralMood) -> Unit,
    modifier: Modifier = Modifier
) {
    var showModal by remember { mutableStateOf(false) }
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        TextButton(
            onClick = { showModal = true },
            shape = CircleShape,
            modifier = Modifier
                .heightIn(min = 52.dp)
                .background(
                    MaterialTheme.colorScheme
                        .surfaceContainerHigh,
                    CircleShape
                )
                .semantics {
                    contentDescription =
                        "Tu mood: ${selected.label}. " +
                            "Tocar para cambiar"
                }
        ) {
            MoodIcon(
                mood = selected,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
                contentDescription = null
            )
            Spacer(Modifier.width(8.dp))
            Text(
                selected.label,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                Icons.Rounded.ArrowDropDown,
                contentDescription = "Elegir mood",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
    if (showModal) {
        ModalBottomSheet(
            onDismissRequest = { showModal = false }
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    "¿Cómo te sientes?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Elige un estado y Aural arma la lista " +
                        "desde lo que escuchaste hace poco.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    AuralMood.entries.forEach { mood ->
                        MoodOptionRow(
                            mood = mood,
                            isSelected = mood == selected,
                            onClick = {
                                showModal = false
                                if (mood != selected) {
                                    onSelect(mood)
                                }
                            }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = { showModal = false },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Cancelar")
                }
            }
        }
    }
}

@Composable
private fun MoodOptionRow(
    mood: AuralMood,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = auralMoodAccent(mood)
    val rowBackground = if (isSelected) {
        scheme.primaryContainer
    } else {
        scheme.surfaceContainerLow
    }
    val rowBorder = if (isSelected) {
        scheme.primary
    } else {
        scheme.outlineVariant
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(rowBackground)
            .border(1.dp, rowBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .semantics {
                role = Role.RadioButton
                selected = isSelected
                contentDescription =
                    "${mood.label}. ${mood.description}" +
                        if (isSelected) ". Seleccionado" else ""
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    lerp(accent, scheme.surface, 0.78f)
                ),
            contentAlignment = Alignment.Center
        ) {
            MoodIcon(
                mood = mood,
                tint = scheme.onSurface,
                modifier = Modifier.size(32.dp),
                contentDescription = null
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                mood.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Text(
                mood.description,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
        }
        if (isSelected) {
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(scheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = "Seleccionado",
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
