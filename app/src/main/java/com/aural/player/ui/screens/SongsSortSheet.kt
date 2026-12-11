// Orden de Canciones (1.5.2): botón discreto en la
// cabecera de la lista y hoja inferior con los criterios,
// el activo marcado y la flecha de invertir junto a él.
// Solo Canciones; identidad Aural (tema y moldes propios).
package com.aural.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aural.player.data.SongsSort
import com.aural.player.data.SongsSortCriterion

/** Cabecera de Canciones: cuántas hay y el orden activo,
 *  que al tocarlo abre la hoja. */
@Composable
internal fun SongsSortHeader(
    count: Int,
    sort: SongsSort,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (count == 1) "1 canción" else "$count canciones",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Box(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHigh
                )
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    RoundedCornerShape(12.dp)
                )
                .clickable { onClick() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Sort,
                    contentDescription = "Ordenar canciones",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    sort.criterion.label +
                        if (sort.reversed) " ↑" else " ↓",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Hoja de orden: un criterio por fila, sin duplicar
 *  opciones; la flecha del activo invierte la dirección. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun SongsSortSheet(
    sort: SongsSort,
    onSelect: (SongsSort) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Text(
            "Ordenar canciones",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(
                start = 24.dp, end = 24.dp, bottom = 12.dp
            )
        )
        SongsSortCriterion.entries.forEach { criterion ->
            val selected = criterion == sort.criterion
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
                    .clickable {
                        // Criterio nuevo nace en su dirección
                        // natural; el activo no se toca aquí,
                        // para eso está su flecha.
                        if (!selected) onSelect(SongsSort(criterion))
                    }
                    .padding(start = 24.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        criterion.label,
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
                    if (selected) {
                        Text(
                            criterion.directionLabel(sort.reversed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme
                                .colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (selected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Orden elegido",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    // Flecha de invertir, funcional: cambia la
                    // dirección y la hoja se queda abierta para
                    // que se vea qué quedó.
                    IconButton(
                        onClick = {
                            onSelect(
                                sort.copy(reversed = !sort.reversed)
                            )
                        }
                    ) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    MaterialTheme.colorScheme.primary
                                        .copy(alpha = 0.14f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (sort.reversed) "↑" else "↓",
                                style = MaterialTheme
                                    .typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme
                                    .colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}
