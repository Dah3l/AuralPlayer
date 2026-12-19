// Menú ⋮ del artista local: renombrar en cascada igual
// que el álbum, buscar metadata en YouTube solo al tocar
// y quitar foto/info guardadas. Online/afiliado no pasan
// por aquí: no se les ofrece edición local falsa.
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
import com.aural.player.data.FollowedArtistMeta
import com.aural.player.data.LocalArtistMeta
import com.aural.player.data.Song
import com.aural.player.data.normalizedArtistName
import com.aural.player.youtube.OnlineCollectionResult
import kotlinx.coroutines.launch

@Composable
fun LocalArtistDetailMenu(
    viewModel: AuralViewModel,
    meta: FollowedArtistMeta,
    songs: List<Song>,
    shareText: String,
    iconTint: Color,
    onStartParty: (() -> Unit)?,
    onRenamed: (String) -> Unit,
    searchMetadata: (suspend (String) ->
        List<OnlineCollectionResult>)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localMeta by viewModel.localArtistMeta
        .collectAsStateWithLifecycle()
    val currentMeta = localMeta[normalizedArtistName(meta.name)]
    var showRename by remember { mutableStateOf(false) }
    var showMetadata by remember { mutableStateOf(false) }
    var progress by remember {
        mutableStateOf<Pair<Int, Int>?>(null)
    }
    var pendingNewName by remember { mutableStateOf("") }

    fun finish(outcome: AuralViewModel.AlbumRenameOutcome) {
        progress = null
        val parts = mutableListOf<String>()
        if (outcome.written > 0) {
            parts += "${outcome.written} " +
                if (outcome.written == 1) {
                    "canción actualizada en su archivo"
                } else {
                    "canciones actualizadas en su archivo"
                }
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
                "Metadata guardada"
            } else {
                parts.joinToString(" · ")
            },
            Toast.LENGTH_LONG
        ).show()
        if (outcome.written + outcome.inAppOnly > 0 &&
            pendingNewName.isNotBlank()
        ) {
            onRenamed(pendingNewName)
        }
    }

    lateinit var permissionLauncher:
        androidx.activity.compose.ManagedActivityResultLauncher<
            IntentSenderRequest,
            androidx.activity.result.ActivityResult>

    fun handleOutcome(
        outcome: AuralViewModel.AlbumRenameOutcome
    ) {
        val intent = outcome.permissionIntent
        if (intent != null) {
            permissionLauncher.launch(
                IntentSenderRequest.Builder(intent.intentSender)
                    .build()
            )
        } else {
            finish(outcome)
        }
    }

    permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        scope.launch {
            if (result.resultCode ==
                android.app.Activity.RESULT_OK
            ) {
                viewModel.confirmTagCascade { done, total ->
                    progress = done to total
                }?.let { handleOutcome(it) }
                    ?: run { progress = null }
            } else {
                viewModel.cancelTagCascade()
                    ?.let { finish(it) }
                    ?: run { progress = null }
            }
        }
    }

    fun applyMetadata(
        candidate: OnlineCollectionResult,
        fields: Set<String>
    ) {
        val newName = candidate.title.trim()
            .takeIf {
                "nombre" in fields &&
                    !it.equals(meta.name, ignoreCase = true)
            }
        val finalName = newName ?: meta.name
        if ("foto" in fields || "info" in fields) {
            val merged = LocalArtistMeta(
                photoUrl = if ("foto" in fields) {
                    candidate.thumbnailLargeUrl
                        ?: candidate.thumbnailUrl
                } else {
                    currentMeta?.photoUrl
                },
                info = if ("info" in fields) {
                    candidate.description
                } else {
                    currentMeta?.info.orEmpty()
                },
                verified = if ("info" in fields) {
                    candidate.verified
                } else {
                    currentMeta?.verified == true
                },
                subscriberCount = if ("info" in fields) {
                    candidate.subscriberCount
                } else {
                    currentMeta?.subscriberCount ?: 0L
                }
            )
            viewModel.setLocalArtistMeta(finalName, merged)
        }
        if (newName == null) {
            Toast.makeText(
                context, "Metadata guardada", Toast.LENGTH_SHORT
            ).show()
            return
        }
        pendingNewName = newName
        progress = 0 to songs.size
        scope.launch {
            handleOutcome(
                viewModel.renameArtist(
                    songs, meta.name, newName
                ) { done, total -> progress = done to total }
            )
        }
    }

    ArtistOptionsMenu(
        viewModel = viewModel,
        meta = meta,
        shareText = shareText,
        iconTint = iconTint,
        onStartParty = onStartParty,
        extraOptions = buildList {
            if (songs.isNotEmpty()) {
                add(
                    DetailMenuOption(
                        label = "Renombrar artista",
                        icon = Icons.Rounded.Edit
                    ) { showRename = true }
                )
            }
            if (searchMetadata != null) {
                add(
                    DetailMenuOption(
                        label = "Buscar metadata en YouTube",
                        icon = Icons.Rounded.Search
                    ) { showMetadata = true }
                )
            }
            if (currentMeta != null &&
                (!currentMeta.photoUrl.isNullOrBlank() ||
                    currentMeta.info.isNotBlank())
            ) {
                add(
                    DetailMenuOption(
                        label = "Quitar foto e información",
                        icon = Icons.Rounded.Close
                    ) {
                        viewModel.setLocalArtistMeta(
                            meta.name, null
                        )
                    }
                )
            }
        }
    )

    if (showRename) {
        var name by remember(meta.name) {
            mutableStateOf(meta.name)
        }
        val trimmed = name.trim()
        val valid = trimmed.isNotBlank() &&
            !trimmed.equals(meta.name, ignoreCase = true)
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Renombrar artista") },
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
                        "Se guarda en el archivo de cada canción " +
                            "con este artista exacto, para que " +
                            "lo vean todos los reproductores. " +
                            "La escucha, la foto y el seguido " +
                            "se conservan sin duplicar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant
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
                                viewModel.renameArtist(
                                    songs, meta.name, trimmed
                                ) { done, total ->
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

    if (showMetadata && searchMetadata != null) {
        MetadataSearchDialog(
            kind = MetadataKind.ARTIST,
            initialQuery = meta.name,
            search = searchMetadata,
            onDismiss = { showMetadata = false },
            onApply = { candidate, fields, _ ->
                showMetadata = false
                applyMetadata(candidate, fields)
            }
        )
    }

    progress?.let { (done, total) ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Actualizando canciones") },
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
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant
                    )
                }
            },
            confirmButton = {}
        )
    }
}
