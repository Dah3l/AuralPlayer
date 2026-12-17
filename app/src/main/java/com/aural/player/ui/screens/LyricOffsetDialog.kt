// Diálogo «Ajuste de letra»: sincronía y destello de la letra
// de la canción que suena. El ajuste se aplica en vivo (el resaltado se
// mueve con la canción sonando) y se guarda por canción.
package com.aural.player.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun LyricOffsetDialog(
    offsetMs: Int,
    onOffsetChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    // Clave de la canción/letra: al cambiar, el estado local
    // nace del offset de ESA canción, sin mezclar el anterior.
    songKey: Any? = null,
    // Vista previa en vivo mientras se arrastra (sin disco).
    onOffsetPreview: (Int) -> Unit = {},
    lyricGlowEnabled: Boolean = true,
    onToggleLyricGlow: () -> Unit = {},
    // Destello aproximado sobre letra por línea (1.6.0,
    // encendido por defecto): el mismo interruptor que en
    // Ajustes → Letras, sin salir de la letra.
    lyricApproxGlowEnabled: Boolean = true,
    onToggleLyricApproxGlow: () -> Unit = {},
    // Nota extra bajo la explicación (p. ej. el ajuste
    // general de Ajustes: a quién aplica). Sin ella, el
    // diálogo es el de siempre, por canción.
    note: String? = null
) {
    // Estado local keyed por canción: arrastrar no escribe
    // en disco por tick. Se persiste al soltar, con los
    // botones, al cerrar, o tras 500 ms sin mover (debounce).
    var value by remember(songKey) {
        mutableFloatStateOf(offsetMs.toFloat())
    }
    var lastPersisted by remember(songKey) {
        mutableIntStateOf(offsetMs)
    }

    fun persist(ms: Int) {
        val clamped = ms.coerceIn(-10000, 10000)
        if (clamped != lastPersisted) {
            lastPersisted = clamped
            onOffsetChange(clamped)
        }
    }

    fun preview(ms: Int) {
        val clamped = ms.coerceIn(-10000, 10000)
        value = clamped.toFloat()
        onOffsetPreview(clamped)
    }

    fun apply(ms: Int) {
        preview(ms)
        persist(ms)
    }

    // Debounce: si el dedo se queda quieto sobre el
    // deslizador, el ajuste queda guardado sin esperar a
    // soltar ni a cerrar.
    LaunchedEffect(value) {
        delay(500)
        persist(value.roundToInt())
    }

    fun dismiss() {
        persist(value.roundToInt())
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = { dismiss() },
        title = { Text("Ajuste de letra") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    "+ adelanta la letra (si va atrasada), − la atrasa (si va adelantada). El audio no se toca.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (note != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    if (value.roundToInt() == 0) "0 ms (desactivado)"
                    else "%+d ms".format(value.roundToInt()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Slider(
                    value = value,
                    onValueChange = {
                        preview(it.roundToInt())
                    },
                    onValueChangeFinished = {
                        persist(value.roundToInt())
                    },
                    valueRange = -10000f..10000f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { apply(value.roundToInt() - 1000) },
                        label = { Text("−1 s") },
                        modifier = Modifier.weight(1f)
                    )
                    AssistChip(
                        onClick = { apply(value.roundToInt() - 250) },
                        label = { Text("−250 ms") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { apply(value.roundToInt() + 250) },
                        label = { Text("+250 ms") },
                        modifier = Modifier.weight(1f)
                    )
                    AssistChip(
                        onClick = { apply(value.roundToInt() + 1000) },
                        label = { Text("+1 s") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { apply(0) }) { Text("Reset") }
                }
                // El mismo interruptor que en Ajustes: destello
                // palabra por palabra, sin salir de la letra.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Destello en la letra",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "La línea brilla palabra por palabra",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = lyricGlowEnabled,
                        onCheckedChange = { onToggleLyricGlow() }
                    )
                }
                // Aproximación sobre letra por línea: estimación
                // palabra por palabra cuando no hay sincronía
                // real guardada; nunca se presenta como real.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Destello aproximado",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Estima el destello sobre la letra " +
                                "por línea si no hay palabra " +
                                "por palabra real",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = lyricApproxGlowEnabled,
                        onCheckedChange = {
                            onToggleLyricApproxGlow()
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { dismiss() }) {
                Text("Listo")
            }
        }
    )
}
