// Hoja inferior con acciones para una canción concreta: el
// mismo menú renovado de Android (filas icono+etiqueta y
// playlists en subpágina), para que PC no derive. La canción
// de PC es archivo local: sin Descargar, como la local de
// Android; gana Compartir Aural link y, por contexto,
// Eliminar de la lista. En PC vive dentro de la ventana
// (velo + tarjeta inferior centrada, con entrada animada).
package com.aural.player.shared

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

@Composable
fun SongMenuSheet(
    song: Song,
    playlists: List<Playlist>,
    isFavorite: Boolean,
    fromPlaylistId: String? = null,
    onDismiss: () -> Unit,
    onEnqueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShareAuralLink: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit,
    onRemoveFromPlaylist: () -> Unit = {},
    onPlay: (() -> Unit)? = null,
    onGoArtist: (() -> Unit)? = null,
    onGoAlbum: (() -> Unit)? = null,
    onReveal: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    var showPlaylists by remember(song.id) {
        mutableStateOf(false)
    }
    var showCreateField by remember(song.id) {
        mutableStateOf(false)
    }
    var newName by remember(song.id) { mutableStateOf("") }
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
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
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(0.94f)
                    .clip(
                        RoundedCornerShape(
                            topStart = 20.dp, topEnd = 20.dp
                        )
                    )
                    .background(scheme.surface)
                    .padding(
                        start = 24.dp, end = 24.dp,
                        top = 10.dp, bottom = 24.dp
                    )
            ) {
                // Tirador
                Box(
                    Modifier.align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            scheme.outline.copy(alpha = 0.6f)
                        )
                        .padding(
                            horizontal = 18.dp, vertical = 2.dp
                        )
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(song.artist, song.album)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                AnimatedContent(
                    targetState = showPlaylists,
                    transitionSpec = {
                        // Lateral igual que Android: 260 ms
                        // por offset, sin recomponer la hoja
                        // por frame. Al volver, inverso.
                        val spec = tween<IntOffset>(
                            durationMillis = 260,
                            easing = FastOutSlowInEasing
                        )
                        if (targetState) {
                            ContentTransform(
                                targetContentEnter =
                                    slideInHorizontally(spec) {
                                        it
                                    },
                                initialContentExit =
                                    slideOutHorizontally(spec) {
                                        -it
                                    },
                                sizeTransform =
                                    SizeTransform(clip = true)
                            )
                        } else {
                            ContentTransform(
                                targetContentEnter =
                                    slideInHorizontally(spec) {
                                        -it
                                    },
                                initialContentExit =
                                    slideOutHorizontally(spec) {
                                        it
                                    },
                                sizeTransform =
                                    SizeTransform(clip = true)
                            )
                        }
                    },
                    label = "menu-cancion-pc-paginas"
                ) { playlistsPage ->
                    if (!playlistsPage) {
                        Column {
                            if (onPlay != null) {
                                SheetAction(
                                    icon = AuralIcons.Play,
                                    label = "Reproducir",
                                    bold = true
                                ) { onPlay(); onDismiss() }
                            }
                            SheetAction(
                                icon = if (isFavorite) {
                                    AuralIcons.Favorite
                                } else {
                                    AuralIcons.FavoriteBorder
                                },
                                label = if (isFavorite) {
                                    "Quitar de Favoritas"
                                } else {
                                    "Agregar a Favoritas"
                                }
                            ) {
                                onToggleFavorite(); onDismiss()
                            }
                            SheetAction(
                                icon = AuralIcons.QueueMusic,
                                label = "Añadir a la cola"
                            ) { onEnqueue(); onDismiss() }
                            if (fromPlaylistId == null) {
                                SheetAction(
                                    icon = AuralIcons.PlaylistAdd,
                                    label = "Guardar en playlist"
                                ) { showPlaylists = true }
                            } else {
                                SheetAction(
                                    icon = AuralIcons.Trash,
                                    label = "Eliminar de la lista",
                                    tint = scheme.error
                                ) {
                                    onRemoveFromPlaylist()
                                    onDismiss()
                                }
                            }
                            SheetAction(
                                icon = AuralIcons.Share,
                                label = "Compartir Aural link"
                            ) {
                                onShareAuralLink(); onDismiss()
                            }
                            if (onGoArtist != null) {
                                SheetAction(
                                    icon = LucideIcons.User,
                                    label = "Ir al artista"
                                ) { onGoArtist(); onDismiss() }
                            }
                            if (onGoAlbum != null) {
                                SheetAction(
                                    icon = LucideIcons.ListMusic,
                                    label = "Ir al álbum"
                                ) { onGoAlbum(); onDismiss() }
                            }
                            if (onReveal != null) {
                                SheetAction(
                                    icon = LucideIcons.Folder,
                                    label = "Mostrar en el explorador"
                                ) { onReveal(); onDismiss() }
                            }
                        }
                    } else {
                        Column {
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        showPlaylists = false
                                    }
                                ) {
                                    AuralIcon(
                                        AuralIcons.ArrowBack,
                                        contentDescription = "Atrás",
                                        tint = scheme.onSurface
                                    )
                                }
                                Text(
                                    "Guardar en playlist",
                                    style = MaterialTheme
                                        .typography.titleLarge,
                                    maxLines = 1,
                                    overflow =
                                        TextOverflow.Ellipsis
                                )
                            }
                            if (playlists.isEmpty()) {
                                Text(
                                    "No tienes playlists todavía",
                                    style = MaterialTheme
                                        .typography.bodySmall,
                                    color = scheme
                                        .onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(vertical = 8.dp)
                                )
                            } else {
                                playlists.forEach { playlist ->
                                    val contains = song.filePath in
                                        playlist.songPaths
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(
                                                enabled = !contains
                                            ) {
                                                onAddToPlaylist(
                                                    playlist.id
                                                )
                                                onDismiss()
                                            }
                                            .padding(
                                                vertical = 14.dp
                                            ),
                                        verticalAlignment =
                                            Alignment
                                                .CenterVertically
                                    ) {
                                        AuralIcon(
                                            AuralIcons.QueueMusic,
                                            contentDescription = null,
                                            tint = scheme
                                                .onSurfaceVariant,
                                            modifier = Modifier
                                                .size(22.dp)
                                        )
                                        Spacer(Modifier.width(16.dp))
                                        Text(
                                            text = playlist.name,
                                            color = if (contains) {
                                                scheme
                                                    .onSurfaceVariant
                                            } else {
                                                scheme.onSurface
                                            },
                                            style = MaterialTheme
                                                .typography.bodyLarge,
                                            modifier = Modifier
                                                .weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow
                                                .Ellipsis
                                        )
                                        if (contains) {
                                            AuralIcon(
                                                AuralIcons.Check,
                                                contentDescription =
                                                    "Ya está en la lista",
                                                tint = scheme.primary,
                                                modifier = Modifier
                                                    .size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (showCreateField) {
                                Spacer(Modifier.height(8.dp))
                                TextField(
                                    value = newName,
                                    onValueChange = {
                                        newName = it
                                    },
                                    label = {
                                        Text("Nueva playlist")
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                ) {
                                    Spacer(Modifier.weight(1f))
                                    TextButton(
                                        onClick = {
                                            showCreateField = false
                                            newName = ""
                                        }
                                    ) {
                                        Text("Cancelar")
                                    }
                                    TextButton(
                                        enabled = newName
                                            .isNotBlank(),
                                        onClick = {
                                            onCreateAndAdd(
                                                newName.trim()
                                            )
                                            onDismiss()
                                        }
                                    ) {
                                        Text(
                                            "Crear",
                                            color = scheme.primary
                                        )
                                    }
                                }
                            } else {
                                SheetAction(
                                    icon = AuralIcons.Plus,
                                    label = "Crear nueva lista",
                                    tint = scheme.primary,
                                    bold = true
                                ) { showCreateField = true }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Fila icono+etiqueta del menú, mismo lenguaje que Android. */
@Composable
private fun SheetAction(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    bold: Boolean = false,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AuralIcon(
            icon,
            contentDescription = null,
            tint = tint ?: scheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint ?: scheme.onSurface,
            fontWeight = if (bold) FontWeight.Bold else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
