// Diálogo del despertador: hora, canción o playlist, repetición diaria
// y permiso de alarmas exactas. La alarma suena aunque la app esté
// cerrada (AlarmManager + servicio de música).
package com.aural.player.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.AuralViewModel
import com.aural.player.alarm.AlarmConfig
import com.aural.player.alarm.AlarmScheduler
import com.aural.player.data.Playlist
import com.aural.player.data.Song

@Composable
fun AlarmDialog(
    viewModel: AuralViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val existing by viewModel.alarm.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val folders by viewModel.foldersFlow.collectAsStateWithLifecycle()
    val customMetadata by viewModel.customMetadata.collectAsStateWithLifecycle()

    // Los estados nacen de la alarma guardada (si llega un instante
    // después de abrir, `existing` cambia y se reinician con sus valores).
    var enabled by remember(existing) { mutableStateOf(existing?.enabled ?: true) }
    var hour by remember(existing) { mutableStateOf(existing?.hour ?: 7) }
    var minute by remember(existing) { mutableStateOf(existing?.minute ?: 0) }
    var repeatDaily by remember(existing) { mutableStateOf(existing?.repeatDaily ?: false) }
    var mode by remember(existing) { mutableStateOf(existing?.mode ?: "song") }
    var selectedSongId by remember(existing) {
        mutableStateOf(existing?.takeIf { it.mode == "song" }?.songIds?.firstOrNull())
    }
    var selectedPlaylistId by remember(existing) {
        mutableStateOf(existing?.takeIf { it.mode == "playlist" }?.playlistId)
    }
    var selectedFolderPath by remember(existing) {
        mutableStateOf(existing?.takeIf { it.mode == "folder" }?.folderPath)
    }
    var pickerQuery by remember { mutableStateOf("") }
    var showTimePicker by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }

    fun displayTitle(song: Song): String {
        val meta = customMetadata[song.id]
        return meta?.first?.ifBlank { song.title } ?: song.title
    }

    fun displayArtist(song: Song): String {
        val meta = customMetadata[song.id]
        return meta?.second?.ifBlank { song.artist } ?: song.artist
    }

    val selectedSong = library.songs.firstOrNull { it.id == selectedSongId }
    val selectedPlaylist = playlists.firstOrNull { it.id == selectedPlaylistId }
    val selectedFolder = folders.firstOrNull { it.path == selectedFolderPath }
    // Una playlist o carpeta vacía no es selección válida: sonaría en silencio.
    val hasSelection = when (mode) {
        "song" -> selectedSong != null
        "folder" -> selectedFolder != null && selectedFolder.songs.isNotEmpty()
        else -> selectedPlaylist != null && selectedPlaylist.songIds.isNotEmpty()
    }
    val exactOk = AlarmScheduler.canScheduleExact(context)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AuriImage(
                    pose = AuriPose.SLEEPING,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text("Despertador")
            }
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (enabled) {
                        "Te despierto a las " +
                            "%d:%02d".format(hour, minute) +
                            ". Descansa, yo vigilo 🌙"
                    } else {
                        "Sin despertador por ahora. " +
                            "A dormir sin apuro 🌙"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Despertador activado",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Hora",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    TextButton(onClick = { showTimePicker = true }) {
                        Text(
                            "%d:%02d".format(hour, minute),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "¿Con qué te despierto?",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(8.dp))
                // Modo con highlight que se desliza a la
                // pill pulsada, etiquetas quietas.
                AuralSlidingPills(
                    labels = listOf(
                        "Una canción", "Una playlist",
                        "Una carpeta"
                    ),
                    selectedIndex = when (mode) {
                        "playlist" -> 1
                        "folder" -> 2
                        else -> 0
                    },
                    onSelect = { index ->
                        mode = when (index) {
                            1 -> "playlist"
                            2 -> "folder"
                            else -> "song"
                        }
                    },
                    equalWeight = true,
                    horizontalPadding = 6.dp,
                    verticalPadding = 7.dp,
                    boldSelectedOnly = true
                )
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { pickerQuery = ""; showPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when {
                            mode == "song" && selectedSong != null ->
                                displayTitle(selectedSong)
                            mode == "playlist" && selectedPlaylist != null ->
                                selectedPlaylist.name
                            mode == "folder" && selectedFolder != null ->
                                selectedFolder.displayName
                            mode == "song" -> "Elegir canción…"
                            mode == "folder" -> "Elegir carpeta…"
                            else -> "Elegir playlist…"
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Repetir todos los días",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Switch(checked = repeatDaily, onCheckedChange = { repeatDaily = it })
                }
                if (!exactOk) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Tu teléfono no deja programar la alarma a la " +
                            "hora exacta: puede sonar unos minutos tarde. " +
                            "Activa el permiso para que suene puntual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            }
                        }
                    ) { Text("Dar permiso") }
                }
            }
        },
        confirmButton = {
            // Sin selección no se puede guardar una alarma ACTIVA, pero
            // desactivarla sí debe poder guardarse siempre (si la canción
            // o playlist guardada ya no existe, si no, no habría forma de
            // apagarla desde aquí).
            TextButton(
                enabled = hasSelection || !enabled,
                onClick = {
                    val config = if (mode == "folder") {
                        AlarmConfig(
                            hour = hour,
                            minute = minute,
                            enabled = enabled,
                            repeatDaily = repeatDaily,
                            mode = "folder",
                            songIds = selectedFolder?.songs?.map { it.id }
                                ?: emptyList(),
                            playlistId = null,
                            label = selectedFolder?.displayName ?: "",
                            folderPath = selectedFolderPath
                        )
                    } else if (mode == "song") {
                        AlarmConfig(
                            hour = hour,
                            minute = minute,
                            enabled = enabled,
                            repeatDaily = repeatDaily,
                            mode = "song",
                            songIds = listOfNotNull(selectedSongId),
                            playlistId = null,
                            label = selectedSong?.let { displayTitle(it) } ?: ""
                        )
                    } else {
                        AlarmConfig(
                            hour = hour,
                            minute = minute,
                            enabled = enabled,
                            repeatDaily = repeatDaily,
                            mode = "playlist",
                            songIds = selectedPlaylist?.songIds ?: emptyList(),
                            playlistId = selectedPlaylistId,
                            label = selectedPlaylist?.name ?: ""
                        )
                    }
                    viewModel.saveAlarm(config)
                    onDismiss()
                }
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )

    // ---- Selector de hora ----
    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = android.text.format.DateFormat.is24HourFormat(context)
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Hora del despertador") },
            text = {
                // El dial M3 es fijo y con fuente grande los
                // números se solapan: entrada de texto.
                if (LocalDensity.current.fontScale > 1.3f) {
                    TimeInput(state = timeState)
                } else {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        hour = timeState.hour
                        minute = timeState.minute
                        showTimePicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancelar") }
            }
        )
    }

    // ---- Selector de canción o playlist ----
    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = {
                Text(
                    when (mode) {
                        "song" -> "Elegir canción"
                        "folder" -> "Elegir carpeta"
                        else -> "Elegir playlist"
                    }
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Buscar…") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = "Buscar")
                        },
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                if (mode == "folder") {
                    val shownFolders = folders.filter {
                        pickerQuery.isBlank() ||
                            it.displayName.contains(pickerQuery, true) ||
                            it.path.contains(pickerQuery, true)
                    }
                    if (shownFolders.isEmpty()) {
                        Text("No hay carpetas con canciones.")
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                            items(shownFolders, key = { it.path }) { folder ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedFolderPath = folder.path
                                            showPicker = false
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = folder.path == selectedFolderPath,
                                        onClick = {
                                            selectedFolderPath = folder.path
                                            showPicker = false
                                        }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        folder.displayName,
                                        Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        "${folder.songs.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else if (mode == "song") {
                    val shownSongs = library.songs.filter {
                        pickerQuery.isBlank() ||
                            displayTitle(it).contains(pickerQuery, true) ||
                            displayArtist(it).contains(pickerQuery, true) ||
                            it.album.contains(pickerQuery, true)
                    }
                    if (shownSongs.isEmpty()) {
                        Text("No hay canciones en la biblioteca.")
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                            items(shownSongs, key = { it.id }) { song ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedSongId = song.id
                                            showPicker = false
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = song.id == selectedSongId,
                                        onClick = {
                                            selectedSongId = song.id
                                            showPicker = false
                                        }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            displayTitle(song),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            displayArtist(song),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val shownPlaylists = playlists.filter {
                        pickerQuery.isBlank() || it.name.contains(pickerQuery, true)
                    }
                    if (shownPlaylists.isEmpty()) {
                        Text("No tienes playlists todavía.")
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                            items(shownPlaylists, key = { it.id }) { pl: Playlist ->
                                // Las vacías no se pueden elegir: sonarían en silencio.
                                val plEmpty = pl.songIds.isEmpty()
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .alpha(if (plEmpty) 0.5f else 1f)
                                        .clickable(enabled = !plEmpty) {
                                            selectedPlaylistId = pl.id
                                            showPicker = false
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = pl.id == selectedPlaylistId,
                                        enabled = !plEmpty,
                                        onClick = {
                                            selectedPlaylistId = pl.id
                                            showPicker = false
                                        }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        pl.name,
                                        Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        "${pl.songIds.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cerrar") }
            }
        )
    }
}
