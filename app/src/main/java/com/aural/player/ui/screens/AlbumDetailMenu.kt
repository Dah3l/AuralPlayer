// Menú ⋮ del detalle de un álbum local (1.5.2): renombrar el
// álbum escribiendo el tag en el archivo de cada canción, y
// cambiar la foto propia del álbum (solo su portada a nivel app,
// nunca incrustada en los archivos ni puesta a las canciones).
package com.aural.player.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.AuralViewModel
import com.aural.player.data.Song
import com.aural.player.data.albumCoverKey
import com.aural.player.ui.components.CoverPickerDialog
import com.aural.player.ui.components.CropImageDialog
import kotlinx.coroutines.launch

/**
 * Botón ⋮ de la cabecera del álbum local, con el mismo molde de
 * los demás botones del detalle. [songs] son las canciones que el
 * detalle está mostrando (biblioteca local de MediaStore: ahí no
 * hay canciones en línea sin descargar). [onRenamed] lleva la
 * navegación al nombre nuevo cuando algo cambió.
 */
@Composable
fun AlbumDetailMenu(
    viewModel: AuralViewModel,
    albumTitle: String,
    songs: List<Song>,
    onRenamed: (String) -> Unit
) {
    if (songs.isEmpty()) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val albumCovers by viewModel.albumCovers.collectAsStateWithLifecycle()
    // Claves de los grupos mostrados: normalmente una (la parrilla
    // pasa el albumId); entrando por Estadísticas el detalle casa
    // solo por nombre, como siempre, y puede traer homónimos.
    val keys = remember(songs) { songs.map { albumCoverKey(it) }.toSet() }
    val hasCustomCover = keys.any { !albumCovers[it].isNullOrBlank() }

    var menuOpen by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showCover by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var pendingNewName by remember { mutableStateOf("") }

    fun finishRename(outcome: AuralViewModel.AlbumRenameOutcome) {
        progress = null
        val parts = mutableListOf<String>()
        if (outcome.written > 0) {
            parts += "${outcome.written} " +
                if (outcome.written == 1) "canción renombrada en su archivo"
                else "canciones renombradas en su archivo"
        }
        if (outcome.inAppOnly > 0) {
            parts += "${outcome.inAppOnly} solo en Aural " +
                "(su formato no se puede editar)"
        }
        if (outcome.notChanged > 0) {
            parts += "${outcome.notChanged} sin cambiar"
        }
        Toast.makeText(
            context,
            if (parts.isEmpty()) "No se pudo renombrar el álbum"
            else parts.joinToString(" · "),
            Toast.LENGTH_LONG
        ).show()
        if (outcome.written + outcome.inAppOnly > 0 &&
            pendingNewName.isNotBlank()
        ) {
            onRenamed(pendingNewName)
        }
    }

    // lateinit: el callback puede relanzar el propio launcher
    // (Android 10 pide el permiso archivo por archivo).
    lateinit var permissionLauncher:
        androidx.activity.compose.ManagedActivityResultLauncher<
            IntentSenderRequest,
            androidx.activity.result.ActivityResult>

    fun handleOutcome(outcome: AuralViewModel.AlbumRenameOutcome) {
        val intent = outcome.permissionIntent
        if (intent != null) {
            permissionLauncher.launch(
                IntentSenderRequest.Builder(intent.intentSender).build()
            )
        } else {
            finishRename(outcome)
        }
    }

    permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        scope.launch {
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                viewModel.confirmAlbumRename { done, total ->
                    progress = done to total
                }?.let { handleOutcome(it) } ?: run { progress = null }
            } else {
                // Permiso denegado: se cierra diciendo la verdad,
                // las que faltaban quedan como estaban.
                viewModel.cancelAlbumRename()?.let { finishRename(it) }
                    ?: run { progress = null }
            }
        }
    }

    // Galería: la foto pasa por el mismo recorte cuadrado
    // 1080 de las playlists antes de guardarse.
    var pendingCropUri by remember { mutableStateOf<String?>(null) }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pendingCropUri = uri.toString()
            showCover = false
        }
    }

    Box {
        IconButton(
            onClick = { menuOpen = true },
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(16.dp)
                )
        ) {
            Icon(
                Icons.Rounded.MoreVert, "Opciones del álbum",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false }
        ) {
            DropdownMenuItem(
                text = { Text("Renombrar álbum") },
                onClick = { menuOpen = false; showRename = true }
            )
            DropdownMenuItem(
                text = { Text("Cambiar foto del álbum") },
                onClick = { menuOpen = false; showCover = true }
            )
            if (hasCustomCover) {
                DropdownMenuItem(
                    text = { Text("Quitar foto del álbum") },
                    onClick = {
                        menuOpen = false
                        viewModel.setAlbumCover(keys, "")
                    }
                )
            }
        }
    }

    if (showRename) {
        var name by remember(albumTitle) { mutableStateOf(albumTitle) }
        val trimmed = name.trim()
        val valid = trimmed.isNotBlank() && trimmed != albumTitle.trim()
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Renombrar álbum") },
            text = {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Se guarda en el archivo de cada canción del " +
                            "álbum, para que lo vean todos los " +
                            "reproductores. La escucha y la foto del " +
                            "álbum se conservan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRename = false
                        pendingNewName = trimmed
                        progress = 0 to songs.size
                        scope.launch {
                            handleOutcome(
                                viewModel.renameAlbum(songs, trimmed) {
                                        done, total ->
                                    progress = done to total
                                }
                            )
                        }
                    },
                    enabled = valid
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Progreso del renombre: escribir muchos archivos tarda y la
    // UI no se congela ni se queda sin decir qué pasa.
    progress?.let { (done, total) ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Renombrando álbum") },
            text = {
                Column {
                    LinearProgressIndicator(
                        progress = {
                            if (total == 0) 0f
                            else done.toFloat() / total
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "$done de $total canciones",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {}
        )
    }

    val cropUri = pendingCropUri
    if (cropUri != null) {
        CropImageDialog(
            imageUri = cropUri,
            onDismiss = { pendingCropUri = null },
            onConfirm = { cropped ->
                pendingCropUri = null
                viewModel.setAlbumCoverFromBitmap(keys, cropped)
            }
        )
    }

    if (showCover) {
        CoverPickerDialog(
            artist = songs.firstOrNull()?.artist ?: "",
            title = albumTitle,
            hasCustomCover = hasCustomCover,
            onSelect = { url ->
                viewModel.setAlbumCover(keys, url)
                showCover = false
            },
            onPickFromGallery = { galleryLauncher.launch("image/*") },
            onRemove = {
                viewModel.setAlbumCover(keys, "")
                showCover = false
            },
            onDismiss = { showCover = false },
            dialogTitle = "Cambiar foto del álbum",
            titleFieldLabel = "Álbum"
        )
    }
}
