// Selector de fuente de letra (1.5.2): pill discreta en la
// cabecera de la letra integrada, hoja con Auto + cada
// proveedor y su tipo, y los estados honestos cuando la
// fuente elegida no trae la letra. Nada de esto se monta
// encima de la transición portada<->letra: la pill vive en
// la cabecera que ya existe y la hoja es un diálogo aparte.
package com.aural.player.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aural.player.LyricSourceState
import com.aural.player.data.LyricsSearch

/** Pill de la cabecera de la letra: la fuente elegida,
 *  siempre visible, y al tocarla abre el selector. */
@Composable
internal fun LyricSourcePill(pref: String, onClick: () -> Unit) {
    val label = LyricsSearch.sourceOption(pref)?.label ?: "Auto"
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                MaterialTheme.colorScheme.surfaceContainerHigh
                    .copy(alpha = 0.92f)
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            "Fuente: $label ▾",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Hoja del selector: Auto primero y luego cada proveedor
 *  con su tipo visible, para saber qué esperar. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun LyricSourceSheet(
    pref: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Text(
            "Fuente de la letra",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp)
        )
        Text(
            "Para todas las canciones. Con una fuente concreta " +
                "la letra se busca solo ahí, sin respaldo de otra.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = 24.dp, end = 24.dp, top = 4.dp, bottom = 12.dp
            )
        )
        LyricSourceRow(
            label = "Auto",
            detail = "Recomendada: la mejor que responda, como siempre",
            selected = LyricsSearch.sourceOption(pref) == null,
            onClick = { onSelect(LyricsSearch.SOURCE_AUTO) }
        )
        LyricsSearch.sourceOptions.forEach { option ->
            LyricSourceRow(
                label = option.label,
                detail = if (option.wordSync) {
                    "Palabra por palabra"
                } else {
                    "Normal"
                },
                selected = pref == option.id,
                onClick = { onSelect(option.id) }
            )
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun LyricSourceRow(
    label: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (selected) {
                    Modifier.background(
                        MaterialTheme.colorScheme.primary
                            .copy(alpha = 0.10f)
                    )
                } else {
                    Modifier
                }
            )
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) {
                    FontWeight.Bold
                } else {
                    FontWeight.Normal
                },
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = "Fuente elegida",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Aviso bajo la cabecera cuando lo que trajo la fuente no es
 * lo que su tipo promete (solo por línea o sin sincronía):
 * se dice en claro, sin prometer el destello.
 */
@Composable
internal fun LyricSourceKindNote(pref: String, state: LyricSourceState?) {
    val option = LyricsSearch.sourceOption(pref) ?: return
    if (state == null || state.sourceId != pref ||
        state.status != LyricSourceState.Status.READY
    ) {
        return
    }
    val note = when {
        state.kind == "plana" ->
            "${option.label} trajo esta letra sin sincronía."
        option.wordSync && state.kind == "linea" ->
            "${option.label} solo tiene esta letra por línea, " +
                "sin destello palabra por palabra."
        else -> null
    } ?: return
    Text(
        note,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp)
    )
}

/**
 * Lo que se ve en el espacio de la letra cuando no hay letra
 * que mostrar: en Auto, el «Buscando» de siempre; con una
 * fuente concreta, su estado honesto con salida a Auto, a
 * otra fuente o a reintentar. Nunca letra de otra fuente
 * por debajo.
 */
@Composable
internal fun LyricSourceEmptyState(
    pref: String,
    state: LyricSourceState?,
    onAuto: () -> Unit,
    onChoose: () -> Unit,
    onRetry: () -> Unit
) {
    val option = LyricsSearch.sourceOption(pref)
    if (option == null) {
        Text(
            "Buscando la letra…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    val status = state?.takeIf { it.sourceId == pref }?.status
    Column(
        Modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (status == null ||
            status == LyricSourceState.Status.LOADING ||
            status == LyricSourceState.Status.READY
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "Buscando la letra en ${option.label}…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            return@Column
        }
        Text(
            if (status == LyricSourceState.Status.OFFLINE) {
                "Sin conexión para buscar la letra"
            } else {
                "Esta fuente no tiene letra para esta canción"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (status == LyricSourceState.Status.OFFLINE) {
                "La fuente elegida es ${option.label} y esta " +
                    "canción no está guardada de ahí. Con " +
                    "conexión se busca sola, o vuelve a Auto."
            } else if (option.wordSync) {
                "${option.label} no trajo la letra palabra por " +
                    "palabra de esta canción; también puede ser " +
                    "que su servidor no haya respondido."
            } else {
                "${option.label} no trajo la letra de esta " +
                    "canción; también puede ser que su servidor " +
                    "no haya respondido."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onAuto) {
                Text(
                    "Volver a Auto",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = onChoose) { Text("Otra fuente") }
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = onRetry) { Text("Reintentar") }
        }
    }
}
