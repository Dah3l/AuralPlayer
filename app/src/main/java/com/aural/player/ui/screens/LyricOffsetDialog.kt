// Diálogo «Ajustar sincronía»: adelanta o atrasa la letra sincronizada
// de la canción que suena. El ajuste se aplica en vivo (el resaltado se
// mueve con la canción sonando) y se guarda por canción.
package com.aural.player.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun LyricOffsetDialog(
    offsetMs: Int,
    onOffsetChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableFloatStateOf(offsetMs.toFloat()) }

    fun apply(ms: Int) {
        val clamped = ms.coerceIn(-5000, 5000)
        value = clamped.toFloat()
        onOffsetChange(clamped)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustar sincronía") },
        text = {
            Column {
                Text(
                    "+ adelanta la letra (si va atrasada), − la atrasa (si va adelantada). El audio no se toca.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                    onValueChange = { apply(it.roundToInt()) },
                    valueRange = -5000f..5000f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(onClick = { apply(value.roundToInt() - 1000) }, label = { Text("−1 s") })
                    AssistChip(onClick = { apply(value.roundToInt() - 250) }, label = { Text("−250 ms") })
                    AssistChip(onClick = { apply(value.roundToInt() + 250) }, label = { Text("+250 ms") })
                    AssistChip(onClick = { apply(value.roundToInt() + 1000) }, label = { Text("+1 s") })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { apply(0) }) { Text("Reset") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Listo") }
        }
    )
}
