// Menú ⋮ del detalle de un álbum local (1.5.2): renombrar el
// álbum escribiendo el tag en el archivo de cada canción, y
// cambiar la foto propia del álbum (solo su portada a nivel app,
// nunca incrustada en los archivos ni puesta a las canciones).
package com.aural.player.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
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
 * Botón ⋮ del álbum local en la barra superior, sobre la
 * portada: molde de barra (sin fondo ni borde de fila) y
 * tinte según colapso. [songs] son las canciones que el
 * detalle está mostrando (biblioteca local de MediaStore:
 * ahí no hay canciones en línea sin descargar).
 * [onRenamed] lleva la navegación al nombre nuevo cuando
 * algo cambió. [coverOptions] se fusiona en el mismo
 * sheet si el detalle aporta entradas de portada. Un
 * solo ⋮, sheet ícono+texto como el del artista.
 */
@Composable
fun AlbumDetailMenu(
    viewModel: AuralViewModel,
    albumTitle: String,
    songs: List<Song>,
    onRenamed: (String) -> Unit,
    iconTint: Color = Color.Unspecified,
    coverOptions: List<DetailMenuOption> = emptyList(),
    searchMetadata: (suspend (String) ->
        List<com.aural.player.youtube.OnlineCollectionResult>)? = null,
    fetchYear: suspend (
        com.aural.player.youtube.OnlineCollectionResult
    ) -> Int? = { it.year }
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

    var showRename by remember { mutableStateOf(false) }
    var showMetadata by remember { mutableStateOf(false) }
    var cascadePending by remember { mutableStateOf(false) }
    var showCover by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var pendingNewName by remember { mutableStateOf("") }

    fun finishRename(outcome: AuralViewModel.AlbumRenameOutcome) {
        progress = null
        val parts = mutableListOf<String>()
        if (outcome.written > 0) {
            parts += "${outcome.written} " +
                if (outcome.written == 1) "canción actualizada en su archivo"
                else "canciones actualizadas en su archivo"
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
            if (parts.isEmpty()) {
                if (outcome.total == 0 ||
                    (outcome.written == 0 &&
                        outcome.inAppOnly == 0 &&
                        outcome.notChanged == 0)
                ) {
                    "Metadata guardada"
                } else {
                    "No se pudo actualizar el álbum"
                }
            }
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
                if (cascadePending) {
                    cascadePending = false
                    viewModel.confirmTagCascade { done, total ->
                        progress = done to total
                    }?.let { handleOutcome(it) }
                        ?: run { progress = null }
                } else {
                    viewModel.confirmAlbumRename { done, total ->
                        progress = done to total
                    }?.let { handleOutcome(it) }
                        ?: run { progress = null }
                }
            } else {
                // Permiso denegado: se cierra diciendo la verdad,
                // las que faltaban quedan como estaban.
                if (cascadePending) {
                    cascadePending = false
                    viewModel.cancelTagCascade()
                        ?.let { finishRename(it) }
                        ?: run { progress = null }
                } else {
                    viewModel.cancelAlbumRename()
                        ?.let { finishRename(it) }
                        ?: run { progress = null }
                }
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

    DetailOptionsMenu(
        title = albumTitle,
        coverUri = keys.firstNotNullOfOrNull { albumCovers[it] }
            ?: songs.firstOrNull()?.albumArtUri,
        iconTint = if (iconTint == Color.Unspecified) {
            MaterialTheme.colorScheme.onSurface
        } else {
            iconTint
        },
        options = listOf(
            DetailMenuOption(
                label = "Renombrar álbum",
                icon = Icons.Rounded.Edit
            ) { showRename = true },
            DetailMenuOption(
                label = "Cambiar foto del álbum",
                icon = Icons.Rounded.Image
            ) { showCover = true }
        ) + (if (searchMetadata != null) {
            listOf(
                DetailMenuOption(
                    label = "Buscar metadata en YouTube",
                    icon = Icons.Rounded.Search
                ) { showMetadata = true }
            )
        } else {
            emptyList()
        }) + (if (hasCustomCover) {
            listOf(
                DetailMenuOption(
                    label = "Quitar foto del álbum",
                    icon = Icons.Rounded.Close
                ) { viewModel.setAlbumCover(keys, "") }
            )
        } else {
            emptyList()
        }) + coverOptions
    )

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

    if (showMetadata && searchMetadata != null) {
        MetadataSearchDialog(
            kind = MetadataKind.ALBUM,
            initialQuery = listOf(
                songs.firstOrNull()?.artist.orEmpty(), albumTitle
            ).filter { it.isNotBlank() }.joinToString(" "),
            search = searchMetadata,
            fetchYear = fetchYear,
            onDismiss = { showMetadata = false },
            onApply = { candidate, fields, year ->
                showMetadata = false
                val newAlbum = candidate.title
                    .takeIf { "nombre" in fields }
                pendingNewName = newAlbum ?: ""
                progress = 0 to songs.size
                scope.launch {
                    val outcome = viewModel.applyAlbumMetadata(
                        songs = songs,
                        albumTitle = albumTitle,
                        newAlbum = newAlbum,
                        newArtist = albumArtistOf(candidate)
                            .takeIf { "artista" in fields },
                        newYear = year.takeIf { "ano" in fields },
                        photoUrl = (candidate.thumbnailLargeUrl
                            ?: candidate.thumbnailUrl)
                            .takeIf { "foto" in fields }
                    ) { done, total ->
                        progress = done to total
                    }
                    if (outcome.permissionIntent != null) {
                        cascadePending = true
                    }
                    handleOutcome(outcome)
                }
            }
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
