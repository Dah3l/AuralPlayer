// Diálogos del Now Playing (mismos que la app Android, adaptados a PC):
// temporizador, velocidad, letra, portada, información, compartir,
// ecualizador, eliminar, y la hoja de la cola.
package com.aural.player.shared

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SleepTimerDialog(
    sleepMinutes: Int?,
    stopMode: StopMode?,
    onMinutes: (Int) -> Unit,
    onStopMode: (StopMode) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Temporizador de suspensión") },
        text = {
            Column {
                listOf(15, 30, 60, 90).forEach { mins ->
                    TextButton(
                        onClick = { onMinutes(mins); onDismiss() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("$mins minutos", modifier = Modifier.fillMaxWidth())
                    }
                }
                TextButton(
                    onClick = { onStopMode(StopMode.SONG); onDismiss() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Al terminar la canción", modifier = Modifier.fillMaxWidth())
                }
                TextButton(
                    onClick = { onStopMode(StopMode.QUEUE); onDismiss() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Al terminar la lista", modifier = Modifier.fillMaxWidth())
                }
                if (sleepMinutes != null || stopMode != null) {
                    TextButton(
                        onClick = { onCancelTimer(); onDismiss() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Cancelar temporizador",
                            color = scheme.error,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
fun SpeedDialog(
    currentSpeed: Float,
    onSelect: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Velocidad de reproducción") },
        text = {
            Column {
                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                    TextButton(
                        onClick = { onSelect(speed); onDismiss() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val label = if (speed == 1f) "1x (Normal)" else "${speed}x"
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(label, modifier = Modifier.weight(1f))
                            if (speed == currentSpeed) Text("✓")
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

/**
 * Diálogo unificado para agregar letra, misma estructura que en
 * Android: primero buscar en línea y después elegir un .lrc de la PC.
 */
@Composable
fun LyricsPickerDialog(
    initialTrack: String,
    initialArtist: String,
    isSearching: Boolean,
    errorMessage: String?,
    onSearch: (String, String) -> Unit,
    onPickFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var track by remember { mutableStateOf(initialTrack) }
    var artist by remember {
        mutableStateOf(initialArtist.takeUnless { it == "Artista misterioso" } ?: "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar letra") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
            ) {
                // 1) En línea
                Text(
                    text = "En línea",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = track,
                    onValueChange = { track = it },
                    label = { Text("Canción") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSearching
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artista") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSearching
                )
                Spacer(Modifier.height(8.dp))
                if (isSearching) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        AuralLoadingIndicator(modifier = Modifier.size(24.dp))
                    }
                } else {
                    Button(
                        onClick = { onSearch(track.trim(), artist.trim()) },
                        enabled = track.isNotBlank() && artist.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Buscar en línea")
                    }
                }
                errorMessage?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        it,
                        color = scheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                // 2) En la PC
                Text(
                    text = "En la PC",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onPickFile,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Elegir archivo .lrc…")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSearching) { Text("Cancelar") }
        }
    )
}

@Composable
fun EditMetadataDialog(
    initialTitle: String,
    initialArtist: String,
    initialAlbum: String,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var artist by remember { mutableStateOf(initialArtist) }
    var album by remember { mutableStateOf(initialAlbum) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar información") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artista") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text("Álbum") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onSave(title.trim(), artist.trim(), album.trim()); onDismiss() }
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/**
 * Diálogo "Cambiar portada", igual que en Android: campos de canción
 * y artista editables, búsqueda en iTunes (gratis), galería local y
 * quitar la personalizada. Al elegir un resultado se descarga la
 * portada en 600 px y se guarda en local.
 */
@Composable
fun CoverPickerDialog(
    artist: String,
    title: String,
    hasCustom: Boolean,
    onSelect: (String) -> Unit,
    onPickFromGallery: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var searchTitle by remember { mutableStateOf(title) }
    var searchArtist by remember {
        mutableStateOf(
            artist.takeUnless {
                it == "Artista desconocido" || it == "Artista misterioso"
            } ?: ""
        )
    }
    var results by remember { mutableStateOf<List<CoverArtResult>?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun doSearch() {
        scope.launch {
            isLoading = true
            error = false
            val found = CoverArtClient.search(searchArtist, searchTitle)
            results = found
            isLoading = false
            error = found.isEmpty()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cambiar portada") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                OutlinedTextField(
                    value = searchTitle,
                    onValueChange = { searchTitle = it },
                    label = { Text("Canción") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchArtist,
                    onValueChange = { searchArtist = it },
                    label = { Text("Artista") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { doSearch() },
                        modifier = Modifier.weight(1f),
                        enabled = !isLoading
                    ) { Text("Buscar") }
                    OutlinedButton(
                        onClick = { onPickFromGallery(); onDismiss() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Galería") }
                }
                if (hasCustom) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { onRemove(); onDismiss() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Quitar portada personalizada",
                            color = scheme.error,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 240.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AuralLoadingIndicator()
                            Spacer(Modifier.height(8.dp))
                            Text("Buscando portadas...")
                        }
                        error -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🌐", style = MaterialTheme.typography.displayMedium)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "No se encontraron portadas.\nPrueba usar VPN y reintenta.",
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        results != null -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(results!!) { result ->
                                    Column(
                                        modifier = Modifier.clickable {
                                            onSelect(result.artworkUrl)
                                            onDismiss()
                                        },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        val thumb = rememberUrlImage(result.thumbnailUrl)
                                        if (thumb != null) {
                                            Image(
                                                bitmap = thumb,
                                                contentDescription = result.collectionName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(100.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(100.dp)
                                                    .background(scheme.surfaceVariant),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                AuralIcon(
                                                    AuralIcons.MusicNote,
                                                    contentDescription = null,
                                                    tint = scheme.primary.copy(alpha = 0.5f),
                                                    modifier = Modifier.size(32.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = result.collectionName.ifBlank { result.trackName },
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

/**
 * Hoja única de compartir, misma estructura que en Android: archivo,
 * Aural link (con su interruptor «Con Aural Card») y Aural Card. En
 * PC el archivo se muestra en el explorador y el link se copia.
 */
@Composable
fun ShareDialog(
    song: Song,
    hasLyrics: Boolean,
    onCopyLink: () -> Unit,
    onShareCard: (withLink: Boolean) -> Unit,
    onShareNowPlaying: (withLink: Boolean) -> Unit,
    onShareShort: () -> Unit = {},
    onReveal: () -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var linkWithCard by remember { mutableStateOf(false) }
    var nowPlayingWithLink by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compartir") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp)) {
                ShareRow(
                    title = "Compartir archivo",
                    subtitle = "Muestra el archivo de audio en el explorador",
                    onClick = { onReveal(); onDismiss() }
                )
                Spacer(Modifier.height(12.dp))
                ShareRow(
                    title = "Compartir Aural link",
                    subtitle = "Un enlace que abre la canción en AuralPlayer",
                    onClick = {
                        if (linkWithCard && hasLyrics) {
                            onShareCard(true)
                        } else {
                            onCopyLink()
                        }
                        onDismiss()
                    }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 2.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Con Aural Card",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasLyrics) scheme.onSurface
                        else scheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = linkWithCard,
                        onCheckedChange = { linkWithCard = it },
                        enabled = hasLyrics
                    )
                }
                Spacer(Modifier.height(4.dp))
                ShareRow(
                    title = "Compartir Aural Card",
                    subtitle = if (hasLyrics) "Una imagen con la letra y la marca Aural"
                    else "Añade una letra para crear la tarjeta",
                    enabled = hasLyrics,
                    onClick = { onShareCard(false); onDismiss() }
                )
                Spacer(Modifier.height(12.dp))
                ShareRow(
                    title = "Compartir Aural Short",
                    subtitle = if (hasLyrics) "Un video corto con la letra iluminándose"
                    else "Añade una letra para crear el Aural Short",
                    enabled = hasLyrics,
                    onClick = { onShareShort(); onDismiss() }
                )
                Spacer(Modifier.height(12.dp))
                ShareRow(
                    title = "Compartir escuchando ahora",
                    subtitle = "Una imagen con la portada y la canción que suena",
                    onClick = { onShareNowPlaying(nowPlayingWithLink); onDismiss() }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 2.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Con Aural link",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = nowPlayingWithLink,
                        onCheckedChange = { nowPlayingWithLink = it }
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun ShareRow(
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(scheme.surfaceContainerLow)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = if (enabled) scheme.onSurface
            else scheme.onSurface.copy(alpha = 0.4f)
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
    }
}

/**
 * Diálogo «Ajustar sincronía», igual que en Android: adelanta o
 * atrasa la letra sincronizada (±10 s), aplicado en vivo y guardado
 * por canción. Solo se abre desde la letra a pantalla completa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricOffsetDialog(
    offsetMs: Int,
    onOffsetChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf(offsetMs.toFloat()) }

    fun apply(ms: Int) {
        val clamped = ms.coerceIn(-10000, 10000)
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
                    else if (value.roundToInt() > 0) "+${value.roundToInt()} ms"
                    else "${value.roundToInt()} ms",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Slider(
                    value = value,
                    onValueChange = { apply(it.roundToInt()) },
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
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Listo") }
        }
    )
}

@Composable
fun DeleteSongDialog(
    song: Song,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Eliminar canción") },
        text = {
            Text("¿Eliminar \"${song.title}\"? Se borrará el archivo de tu PC.")
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text("Eliminar", color = scheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

// ---- Ecualizador ----

/** Frecuencias de las 10 bandas de VLC (respaldo si el motor no las reporta). */
private val FALLBACK_BANDS = listOf(60f, 170f, 310f, 600f, 1000f, 3000f, 6000f, 12000f, 14000f, 16000f)

private val EQ_PRESETS: List<Pair<String, List<Float>>> = listOf(
    "Plano" to List(10) { 0f },
    "Rock" to listOf(4f, 3f, 2f, 0f, -1f, 1f, 3f, 4f, 4f, 4f),
    "Pop" to listOf(-1f, 2f, 4f, 3f, 1f, 0f, -1f, -1f, 2f, 3f),
    "Jazz" to listOf(3f, 2f, 1f, 0f, 0f, 0f, 1f, 2f, 3f, 3f),
    "Clásica" to listOf(4f, 3f, 2f, 1f, 0f, 0f, 1f, 3f, 4f, 4f),
    "Graves" to listOf(6f, 5f, 4f, 2f, 0f, 0f, 0f, 0f, 0f, 0f),
    "Vocal" to listOf(-2f, -1f, 0f, 2f, 4f, 4f, 3f, 1f, 0f, -1f),
    "Agudos" to listOf(0f, 0f, 0f, 0f, 0f, 2f, 4f, 5f, 6f, 6f)
)

private fun formatBandLabel(freqHz: Float): String =
    if (freqHz >= 1000f) "${(freqHz / 1000f).let { if (it == it.toInt().toFloat()) it.toInt().toString() else it.toString() }} kHz"
    else "${freqHz.toInt()} Hz"

@Composable
fun EqualizerDialog(
    enabled: Boolean,
    preamp: Float,
    amps: List<Float>,
    bandFrequencies: List<Float>,
    onApply: (Boolean, Float, List<Float>) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val bands = bandFrequencies.ifEmpty { FALLBACK_BANDS }
    var eqEnabled by remember { mutableStateOf(enabled) }
    var eqPreamp by remember { mutableStateOf(preamp) }
    var eqAmps by remember {
        mutableStateOf(
            List(bands.size) { index -> amps.getOrElse(index) { 0f } }
        )
    }
    fun apply() = onApply(eqEnabled, eqPreamp, eqAmps)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ecualizador") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Ecualizador",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = eqEnabled,
                        onCheckedChange = { eqEnabled = it; apply() }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Preajustes",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Column {
                    EQ_PRESETS.chunked(4).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            row.forEach { (name, preset) ->
                                TextButton(
                                    enabled = eqEnabled,
                                    onClick = {
                                        eqAmps = List(bands.size) { i -> preset.getOrElse(i) { 0f } }
                                        apply()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(name, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                EqSliderRow(
                    label = "Preamp",
                    value = eqPreamp,
                    enabled = eqEnabled,
                    onValueChange = { eqPreamp = it; apply() }
                )
                bands.forEachIndexed { index, freq ->
                    EqSliderRow(
                        label = formatBandLabel(freq),
                        value = eqAmps[index],
                        enabled = eqEnabled,
                        onValueChange = { value ->
                            eqAmps = eqAmps.toMutableList().also { it[index] = value }
                            apply()
                        }
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        enabled = eqEnabled,
                        onClick = {
                            eqPreamp = 0f
                            eqAmps = List(bands.size) { 0f }
                            apply()
                        }
                    ) { Text("Restablecer") }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun EqSliderRow(
    label: String,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.width(64.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = -12f..12f,
            steps = 23,
            enabled = enabled,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.primary,
                inactiveTrackColor = scheme.outlineVariant
            )
        )
        Text(
            text = "${if (value > 0) "+" else ""}${value.toInt()} dB",
            fontSize = 12.sp,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.width(52.dp)
        )
    }
}

// ---- Hoja de la cola ----

@Composable
fun QueueSheet(
    queue: List<Song>,
    currentIndex: Int,
    loadCoverBytes: (Song) -> ByteArray?,
    onPlay: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
    undoLabel: String? = null,
    onUndo: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val queueListState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(queueListState) { from, to ->
        if (from.index in queue.indices && to.index in queue.indices) {
            onMove(from.index, to.index)
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(onClick = onDismiss)
            )
        }
        AnimatedVisibility(
            visible = true,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(0.94f)
                    .heightIn(max = 520.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(scheme.surface)
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp)
            ) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(2.dp))
                        .background(scheme.outline.copy(alpha = 0.6f))
                        .padding(horizontal = 18.dp, vertical = 2.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Cola",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${queue.size} canciones",
                        color = scheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                    IconButton(onClick = onDismiss) {
                        AuralIcon(AuralIcons.Close, contentDescription = "Cerrar")
                    }
                }
                Spacer(Modifier.height(4.dp))
                LazyColumn(state = queueListState, modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
                    itemsIndexed(queue, key = { index, song -> "$index-${song.filePath}" }) { index, song ->
                        val isCurrent = index == currentIndex
                        ReorderableItem(reorderState, key = "$index-${song.filePath}") { isDragging ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isCurrent) scheme.primary.copy(alpha = 0.12f)
                                    else Color.Transparent
                                )
                                .clickable { onPlay(index) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverArt(
                                bitmap = rememberCoverImage(song, loadCoverBytes),
                                modifier = Modifier.size(40.dp),
                                cornerRadius = 6.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    color = if (isCurrent) scheme.primary else scheme.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.artist,
                                    color = scheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            AuralIcon(LucideIcons.GripHorizontal, "Arrastrar para reordenar",
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp).draggableHandle())
                            IconButton(
                                enabled = index > 0,
                                onClick = { onMove(index, index - 1) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                AuralIcon(AuralIcons.ArrowUp, contentDescription = "Subir", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                enabled = index < queue.lastIndex,
                                onClick = { onMove(index, index + 1) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                AuralIcon(AuralIcons.ArrowDown, contentDescription = "Bajar", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onRemove(index) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                AuralIcon(AuralIcons.Close, contentDescription = "Quitar de la cola", modifier = Modifier.size(18.dp))
                            }
                        }
                        }
                    }
                }
                if (undoLabel != null && onUndo != null) {
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(undoLabel, modifier = Modifier.weight(1f),
                            color = scheme.onSurfaceVariant)
                        TextButton(onClick = onUndo) { Text("Deshacer") }
                    }
                }
            }
        }
    }
}

@Composable
fun SongInfoPcDialog(song: Song, streamLabel: String?, onDismiss: () -> Unit) {
    val format = song.filePath.substringAfterLast('.', "").uppercase()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Información de la canción") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(song.title, fontWeight = FontWeight.Bold)
                Text("Artista: ${song.artist}")
                if (song.album.isNotBlank()) Text("Álbum: ${song.album}")
                Text("Duración: ${formatTime(song.durationMs)}")
                when {
                    song.isPodcastEpisode -> Text("Tipo: Episodio de podcast")
                    song.isOnline -> Text("Tipo: En línea" +
                        (streamLabel?.let { " · $it" } ?: ""))
                    else -> {
                        if (format.isNotBlank()) Text("Formato: $format")
                        Text("Archivo: ${song.filePath}")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
fun LyricFontDialog(current: Float, onSelect: (Float) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tamaño de la letra") },
        text = {
            Column {
                listOf(0.85f to "Pequeña", 1f to "Normal", 1.2f to "Grande", 1.4f to "Muy grande")
                    .forEach { (scale, label) ->
                        Row(Modifier.fillMaxWidth().clickable { onSelect(scale); onDismiss() }
                            .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(label, fontSize = (16f * scale).sp,
                                modifier = Modifier.weight(1f))
                            if (kotlin.math.abs(current - scale) < 0.01f) {
                                AuralIcon(LucideIcons.Check, null,
                                    tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}
