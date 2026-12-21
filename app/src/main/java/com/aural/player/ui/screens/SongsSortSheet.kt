// Orden de la biblioteca (1.5.2): botón discreto en la
// cabecera de la lista y hoja inferior con los criterios,
// el activo marcado y la flecha de invertir junto a él.
// Una sola hoja genérica para Canciones, Artistas y
// Álbumes, con identidad Aural (tema y moldes propios).
package com.aural.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.aural.player.ui.components.AuralFixedSheet
import com.aural.player.ui.components.AuralMenuDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aural.player.data.AlbumsSort
import com.aural.player.data.AlbumsSortCriterion
import com.aural.player.data.ArtistsSort
import com.aural.player.data.ArtistsSortCriterion
import com.aural.player.data.LibrarySortCriterion
import com.aural.player.data.SongsSort
import com.aural.player.data.SongsSortCriterion

/**
 * Cabecera de una sección de la biblioteca: cuánto hay y el
 * orden activo, que al tocarlo abre la hoja. El mismo molde
 * para Canciones, Artistas y Álbumes; cada sección trae su
 * conteo ya escrito («12 canciones», «1 artista»...).
 */
@Composable
internal fun LibrarySortHeader(
    countText: String,
    criterionLabel: String,
    reversed: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            countText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    criterionLabel + if (reversed) " ↑" else " ↓",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Cabecera de Canciones, con su llamada de siempre. */
@Composable
internal fun SongsSortHeader(
    count: Int,
    sort: SongsSort,
    onClick: () -> Unit
) {
    LibrarySortHeader(
        countText = if (count == 1) "1 canción" else "$count canciones",
        criterionLabel = sort.criterion.label,
        reversed = sort.reversed,
        contentDescription = "Ordenar canciones",
        onClick = onClick
    )
}

/**
 * Hoja de orden de una sección: un criterio por fila, sin
 * duplicar opciones; la flecha del activo invierte la
 * dirección y la hoja se queda abierta para que se vea qué
 * quedó. Todas las filas miden lo mismo se elija la que se
 * elija — descripción en todas y el sitio del check y la
 * flecha reservado siempre —, así nada salta ni se mueve
 * al cambiar de criterio.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun <T : LibrarySortCriterion> LibrarySortSheet(
    title: String,
    criteria: List<T>,
    selected: T,
    reversed: Boolean,
    onSelect: (T, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AuralFixedSheet(
        onDismissRequest = onDismiss,
        heightFraction = 0.74f,
        minHeight = 460.dp,
        adaptiveHeight = true,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(
                start = 24.dp, end = 24.dp, bottom = 2.dp
            )
        )
        AuralMenuDivider(
            Modifier.padding(horizontal = 16.dp)
        )
        // Las filas van en un área con scroll y peso flexible
        // (no alto fijo de hoja): en pantalla baja la hoja
        // ocupa lo que cabe y las filas que sobran se llegan
        // deslizando, en vez de cortarse la última; en
        // pantalla grande no se estira de más. Las filas
        // mantienen su alto fijo generoso porque es alto de
        // contenido, no de pantalla, y el scroll lo sostiene.
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            criteria.forEach { criterion ->
                val isSelected = criterion == selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        // Alto fijo y generoso en todas: caben el
                        // nombre y su descripción (las largas de
                        // Artistas y Álbumes van a dos líneas)
                        // también con la fuente de accesibilidad
                        // grande, y la fila elegida no crece ni
                        // empuja a las demás.
                        .height(76.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primary
                                    .copy(alpha = 0.10f)
                            } else {
                                MaterialTheme.colorScheme
                                    .surfaceContainerLow
                            }
                        )
                        .border(
                            1.dp,
                            if (isSelected) {
                                MaterialTheme.colorScheme.primary
                                    .copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            // Criterio nuevo nace en su dirección
                            // natural, la misma que su descripción
                            // anuncia; el activo no se toca aquí,
                            // para eso está su flecha.
                            if (!isSelected) onSelect(criterion, false)
                        }
                        .padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            criterion.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isSelected) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Normal
                            },
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // Descripción en todas, honesta: la elegida
                        // dice su dirección de ahora y las demás
                        // la natural, que es como nacen al
                        // tocarlas.
                        Text(
                            criterion.directionLabel(
                                if (isSelected) reversed else false
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme
                                .colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Sitio del check y la flecha, de ancho fijo y
                    // reservado también en las filas no elegidas:
                    // el texto ocupa siempre lo mismo y no salta
                    // de ancho al cambiar la elección.
                    Row(
                        Modifier.width(78.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Orden elegido",
                                    tint = MaterialTheme
                                        .colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Box(
                            Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                // Flecha de invertir, funcional y
                                // solo en la activa: cambia la
                                // dirección sin cerrar la hoja.
                                IconButton(
                                    onClick = {
                                        onSelect(criterion, !reversed)
                                    },
                                    modifier = Modifier.semantics {
                                        contentDescription =
                                            "Invertir la dirección del orden"
                                    }
                                ) {
                                    Box(
                                        Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                MaterialTheme
                                                    .colorScheme.primary
                                                    .copy(alpha = 0.14f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            if (reversed) "↑" else "↓",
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
                }
            }
        }
    }
}

/** Hoja de orden de Canciones, con su llamada de siempre. */
@Composable
internal fun SongsSortSheet(
    sort: SongsSort,
    onSelect: (SongsSort) -> Unit,
    onDismiss: () -> Unit
) {
    LibrarySortSheet(
        title = "Ordenar canciones",
        criteria = SongsSortCriterion.entries,
        selected = sort.criterion,
        reversed = sort.reversed,
        onSelect = { criterion, reversed ->
            onSelect(SongsSort(criterion, reversed))
        },
        onDismiss = onDismiss
    )
}

/** Hoja de orden de Artistas. */
@Composable
internal fun ArtistsSortSheet(
    sort: ArtistsSort,
    onSelect: (ArtistsSort) -> Unit,
    onDismiss: () -> Unit
) {
    LibrarySortSheet(
        title = "Ordenar artistas",
        criteria = ArtistsSortCriterion.entries,
        selected = sort.criterion,
        reversed = sort.reversed,
        onSelect = { criterion, reversed ->
            onSelect(ArtistsSort(criterion, reversed))
        },
        onDismiss = onDismiss
    )
}

/** Hoja de orden de Álbumes. */
@Composable
internal fun AlbumsSortSheet(
    sort: AlbumsSort,
    onSelect: (AlbumsSort) -> Unit,
    onDismiss: () -> Unit
) {
    LibrarySortSheet(
        title = "Ordenar álbumes",
        criteria = AlbumsSortCriterion.entries,
        selected = sort.criterion,
        reversed = sort.reversed,
        onSelect = { criterion, reversed ->
            onSelect(AlbumsSort(criterion, reversed))
        },
        onDismiss = onDismiss
    )
}
