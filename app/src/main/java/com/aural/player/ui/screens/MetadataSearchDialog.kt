// Buscar metadata en YouTube para un álbum/artista local:
// solo al tocar (cero precarga), candidatos con vista
// previa, selección explícita (homónimos nunca se
// autoaplican) y campos marcados antes de pisar nada.
package com.aural.player.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aural.player.youtube.OnlineCollectionResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class MetadataKind { ALBUM, ARTIST }

/** Artista del candidato álbum desde su subtítulo real
 *  («Álbum · Artista · 2018»): sin etiqueta ni año. */
internal fun albumArtistOf(
    candidate: OnlineCollectionResult
): String? {
    val labels = setOf(
        "album", "álbum", "ep", "single", "sencillo",
        "playlist", "artista"
    )
    return candidate.subtitle.split("·")
        .map { it.trim() }
        .firstOrNull { part ->
            part.isNotBlank() &&
                part.lowercase() !in labels &&
                part.toIntOrNull() == null
        }
}

private fun releaseTypeLabel(type: String?): String? =
    when (type) {
        "album" -> "Álbum"
        "ep" -> "EP"
        "single" -> "Single"
        else -> null
    }

private fun subscriberLabel(count: Long): String? {
    if (count <= 0L) return null
    return when {
        count >= 1_000_000L ->
            String.format(
                java.util.Locale.US, "%.1f M suscriptores",
                count / 1_000_000.0
            )
        count >= 1_000L ->
            String.format(
                java.util.Locale.US, "%.1f mil suscriptores",
                count / 1_000.0
            )
        else -> "$count suscriptores"
    }
}

/**
 * Diálogo completo: consulta editable, candidatos,
 * vista previa del elegido y checkboxes de campos.
 * [onApply] recibe candidato, campos marcados
 * ("nombre"/"foto"/"artista"/"ano"/"info") y el año
 * resuelto si consta (solo álbum).
 */
@Composable
fun MetadataSearchDialog(
    kind: MetadataKind,
    initialQuery: String,
    search: suspend (String) -> List<OnlineCollectionResult>,
    fetchYear: suspend (OnlineCollectionResult) -> Int? =
        { it.year },
    onDismiss: () -> Unit,
    onApply: (
        candidate: OnlineCollectionResult,
        fields: Set<String>,
        year: Int?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf(initialQuery) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var candidates by remember {
        mutableStateOf<List<OnlineCollectionResult>>(emptyList())
    }
    var searched by remember { mutableStateOf(false) }
    var selected by remember {
        mutableStateOf<OnlineCollectionResult?>(null)
    }
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    var yearLoading by remember { mutableStateOf(false) }
    var fields by remember { mutableStateOf<Set<String>>(emptySet()) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    fun runSearch() {
        val clean = query.trim()
        if (clean.isBlank() || loading) return
        searchJob?.cancel()
        loading = true
        error = null
        selected = null
        fields = emptySet()
        searchJob = scope.launch {
            try {
                candidates = search(clean)
                searched = true
                if (candidates.isEmpty()) {
                    error = "Sin candidatos para esa búsqueda. " +
                        "Prueba con otro nombre."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                searched = true
                candidates = emptyList()
                error = "No se pudo buscar (red o YouTube). " +
                    "Reintenta."
            } finally {
                loading = false
            }
        }
    }

    // La búsqueda nace del toque que abrió el diálogo:
    // antes de eso, cero gasto.
    LaunchedEffect(Unit) { runSearch() }

    fun select(candidate: OnlineCollectionResult) {
        selected = candidate
        selectedYear = candidate.year
        fields = buildSet {
            add("nombre")
            if (!candidate.thumbnailLargeUrl.isNullOrBlank() ||
                !candidate.thumbnailUrl.isNullOrBlank()
            ) {
                add("foto")
            }
            if (kind == MetadataKind.ALBUM) {
                if (albumArtistOf(candidate) != null) {
                    add("artista")
                }
                if (candidate.year != null) add("ano")
            } else if (candidate.description.isNotBlank() ||
                candidate.verified ||
                candidate.subscriberCount > 0L
            ) {
                add("info")
            }
        }
        if (kind == MetadataKind.ALBUM &&
            candidate.year == null
        ) {
            yearLoading = true
            scope.launch {
                try {
                    val year = fetchYear(candidate)
                    if (selected?.url == candidate.url) {
                        selectedYear = year
                        if (year != null) fields = fields + "ano"
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Sin año: no consta, no se inventa.
                } finally {
                    yearLoading = false
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            searchJob?.cancel()
            onDismiss()
        },
        title = {
            Text(
                if (kind == MetadataKind.ALBUM) {
                    "Buscar metadata del álbum"
                } else {
                    "Buscar metadata del artista"
                }
            )
        },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Buscar en YouTube") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = { runSearch() },
                        enabled = !loading &&
                            query.isNotBlank()
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Buscar")
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (loading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Buscando candidatos…",
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                error?.let { message ->
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (candidates.isNotEmpty()) {
                    Text(
                        "Elige el correcto: nada se aplica solo.",
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        items(candidates, key = { it.url }) { c ->
                            val isSelected =
                                selected?.url == c.url
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme
                                                .primary
                                                .copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme
                                                .surfaceVariant
                                                .copy(alpha = 0.5f)
                                        }
                                    )
                                    .clickable { select(c) }
                                    .padding(10.dp),
                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(52.dp)
                                        .clip(
                                            if (kind ==
                                                MetadataKind.ARTIST
                                            ) {
                                                CircleShape
                                            } else {
                                                RoundedCornerShape(10.dp)
                                            }
                                        )
                                        .background(
                                            MaterialTheme.colorScheme
                                                .surfaceVariant
                                        ),
                                    contentAlignment =
                                        Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = MaterialTheme
                                            .colorScheme.primary
                                            .copy(alpha = 0.5f)
                                    )
                                    val thumb = c.thumbnailUrl
                                        ?: c.thumbnailLargeUrl
                                    if (!thumb.isNullOrBlank()) {
                                        AsyncImage(
                                            model = remember(thumb) {
                                                ImageRequest
                                                    .Builder(context)
                                                    .data(Uri.parse(thumb))
                                                    .size(240)
                                                    .diskCacheKey(thumb)
                                                    .build()
                                            },
                                            contentDescription = null,
                                            contentScale =
                                                ContentScale.Crop,
                                            modifier =
                                                Modifier.matchParentSize()
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        c.title,
                                        style = MaterialTheme
                                            .typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme
                                            .colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow =
                                            TextOverflow.Ellipsis
                                    )
                                    val detail = if (
                                        kind == MetadataKind.ALBUM
                                    ) {
                                        listOfNotNull(
                                            albumArtistOf(c),
                                            releaseTypeLabel(
                                                c.releaseType
                                            ),
                                            c.year?.toString()
                                        ).joinToString(" · ")
                                    } else {
                                        listOfNotNull(
                                            if (c.verified) {
                                                "Verificado"
                                            } else {
                                                null
                                            },
                                            subscriberLabel(
                                                c.subscriberCount
                                            )
                                        ).joinToString(" · ")
                                    }
                                    if (detail.isNotBlank()) {
                                        Text(
                                            detail,
                                            style = MaterialTheme
                                                .typography.bodySmall,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                            maxLines = 2,
                                            overflow =
                                                TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
                selected?.let { c ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Aplicar solo lo marcado:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    @Composable
                    fun fieldRow(
                        key: String, label: String,
                        enabled: Boolean = true
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = enabled) {
                                    fields = if (key in fields) {
                                        fields - key
                                    } else {
                                        fields + key
                                    }
                                },
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = key in fields,
                                onCheckedChange = { checked ->
                                    fields = if (checked) {
                                        fields + key
                                    } else {
                                        fields - key
                                    }
                                },
                                enabled = enabled
                            )
                            Text(
                                label,
                                style = MaterialTheme
                                    .typography.bodyMedium,
                                color = if (enabled) {
                                    MaterialTheme.colorScheme
                                        .onSurface
                                } else {
                                    MaterialTheme.colorScheme
                                        .onSurfaceVariant
                                }
                            )
                        }
                    }
                    fieldRow("nombre", "Nombre: ${c.title}")
                    val hasPhoto =
                        !c.thumbnailLargeUrl.isNullOrBlank() ||
                            !c.thumbnailUrl.isNullOrBlank()
                    fieldRow(
                        "foto",
                        if (kind == MetadataKind.ALBUM) {
                            "Foto del álbum (solo en Aural)"
                        } else {
                            "Foto del artista"
                        },
                        enabled = hasPhoto
                    )
                    if (kind == MetadataKind.ALBUM) {
                        val artist = albumArtistOf(c)
                        fieldRow(
                            "artista",
                            if (artist != null) {
                                "Artista: $artist"
                            } else {
                                "Artista: no consta"
                            },
                            enabled = artist != null
                        )
                        fieldRow(
                            "ano",
                            when {
                                selectedYear != null ->
                                    "Año: $selectedYear"
                                yearLoading ->
                                    "Año: buscando…"
                                else -> "Año: no consta"
                            },
                            enabled = selectedYear != null
                        )
                    } else {
                        val infoParts = listOfNotNull(
                            if (c.verified) "Verificado" else null,
                            subscriberLabel(c.subscriberCount),
                            c.description.takeIf {
                                it.isNotBlank()
                            }
                        )
                        fieldRow(
                            "info",
                            if (infoParts.isEmpty()) {
                                "Información: no consta"
                            } else {
                                "Información del artista"
                            },
                            enabled = infoParts.isNotEmpty()
                        )
                        if (c.description.isNotBlank()) {
                            Text(
                                c.description,
                                style = MaterialTheme
                                    .typography.bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(start = 48.dp)
                            )
                        }
                    }
                }
                if (!searched && !loading && error == null) {
                    Text(
                        "Se busca solo al tocar, para ahorrar datos.",
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val candidate = selected ?: return@TextButton
                    searchJob?.cancel()
                    onApply(candidate, fields, selectedYear)
                },
                enabled = selected != null && fields.isNotEmpty()
            ) { Text("Aplicar") }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    searchJob?.cancel()
                    onDismiss()
                }
            ) { Text("Cancelar") }
        }
    )
}
