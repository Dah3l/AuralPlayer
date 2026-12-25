// Pantalla de Descargas — búsqueda y descarga de audio de YouTube
// directo a la biblioteca. Puerto de la pantalla del móvil
// (DownloadsScreen.kt), con el estado en PlaybackState y las acciones
// en PlayerActions; el motor vive en DesktopPlayer (NewPipeExtractor).
package com.aural.player.shared

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// Sin rojo YouTube hardcodeado (pasada 2 Unslop): primary/onPrimary.


@Composable
fun DownloadsScreen(
    state: PlaybackState,
    actions: PlayerActions,
    query: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    // Subpestañas como Android: Búsqueda / Descargando / Completadas.
    var downloadsTab by remember { mutableStateOf(0) }

    androidx.compose.runtime.LaunchedEffect(query) {
        if (query.isNotBlank()) {
            kotlinx.coroutines.delay(600)
            actions.searchYouTube(query.trim())
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        // Cabecera
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(scheme.primary),
                contentAlignment = Alignment.Center
            ) {
                AuralIcon(
                    AuralIcons.Play,
                    contentDescription = null,
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    "Descargas",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Música en línea, directo a tu biblioteca",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "Escribe arriba en la búsqueda global (Ctrl+K) y descarga en audio.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        // Subpestañas móviles: Search / Download / CircleCheck.
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(scheme.surfaceContainerHigh).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple("Búsqueda", LucideIcons.Search, 0),
                Triple("Descargando", LucideIcons.Download, 1),
                Triple("Completadas", LucideIcons.CircleCheck, 2)
            ).forEach { (label, icon, index) ->
                val selected = downloadsTab == index
                Row(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .background(if (selected) scheme.primary else Color.Transparent)
                        .clickable { downloadsTab = index }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuralIcon(icon, null,
                        tint = if (selected) scheme.onPrimary else scheme.onSurface,
                        modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(label, fontWeight = FontWeight.Bold,
                        color = if (selected) scheme.onPrimary else scheme.onSurface)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (downloadsTab == 0 && state.youTubeSearching) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                AuralLoadingIndicator(modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text("Buscando música…", color = scheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))

        // Error
        state.youTubeError?.let { msg ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = scheme.errorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { actions.clearYouTubeError() }) {
                        AuralIcon(LucideIcons.X, contentDescription = "Cerrar")
                    }
                }
            }
        }

        // Estado vacío
        if (state.youTubeResults.isEmpty() && !state.youTubeSearching &&
            state.youTubeError == null
        ) {
            Text(
                "Busca una canción o un artista y descárgala en audio: " +
                    "llega a tu biblioteca y suena como cualquier otra canción.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }

        // Resultados en tarjetas
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(end = 24.dp, top = 8.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val active = state.downloads.filter { it.status != DownloadStatus.DONE }
                val completed = state.downloads.filter { it.status == DownloadStatus.DONE }
                if (downloadsTab == 1 && active.isNotEmpty()) {
                    item(key = "dl_active_title") {
                        Text("Descargando", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold)
                    }
                    items(active, key = { "dl_" + it.videoId }) { d ->
                        Card(shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = scheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(d.title, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(when (d.status) {
                                    DownloadStatus.QUEUED -> "En cola"
                                    DownloadStatus.DOWNLOADING -> "Descargando ${(d.progress * 100).toInt()}%"
                                    DownloadStatus.PAUSED -> "Pausada ${(d.progress * 100).toInt()}%"
                                    DownloadStatus.FAILED -> d.error ?: "Falló, reintenta"
                                    DownloadStatus.DONE -> "Completada"
                                }, style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant)
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(progress = { d.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(), color = scheme.primary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (d.status == DownloadStatus.DOWNLOADING || d.status == DownloadStatus.QUEUED) {
                                        TextButton(onClick = { actions.pauseDownload(d.videoId) }) {
                                            AuralIcon(AuralIcons.Pause, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp)); Text("Pausar")
                                        }
                                    }
                                    if (d.status == DownloadStatus.PAUSED) {
                                        TextButton(onClick = { actions.resumeDownload(d.videoId) }) {
                                            AuralIcon(AuralIcons.Play, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp)); Text("Reanudar")
                                        }
                                    }
                                    if (d.status == DownloadStatus.FAILED) {
                                        TextButton(onClick = { actions.retryDownload(d.videoId) }) {
                                            AuralIcon(LucideIcons.Download, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp)); Text("Reintentar")
                                        }
                                    }
                                    TextButton(onClick = { actions.cancelDownload(d.videoId) }) {
                                        AuralIcon(LucideIcons.X, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp)); Text("Cancelar")
                                    }
                                }
                            }
                        }
                    }
                }
                if (downloadsTab == 2 && completed.isNotEmpty()) {
                    item(key = "dl_done_title") {
                        Text("Completadas", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold)
                    }
                    items(completed, key = { "done_" + it.videoId }) { d ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            AuralIcon(LucideIcons.CircleCheck, null, tint = scheme.primary,
                                modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(d.title, Modifier.weight(1f), maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (downloadsTab == 1 && active.isEmpty()) {
                    item(key = "dl_active_empty") {
                        Text("Nada descargando ahora. Busca en la primera pestaña y descarga en audio.",
                            color = scheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                    }
                }
                if (downloadsTab == 2 && completed.isEmpty()) {
                    item(key = "dl_done_empty") {
                        Text("Aún no hay descargas completadas.",
                            color = scheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                    }
                }
                if (downloadsTab == 0 && state.youTubeResults.isNotEmpty()) {
                    item(key = "dl_results_title") {
                        Text("Resultados", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold)
                    }
                }
                items(if (downloadsTab == 0) state.youTubeResults else emptyList(), key = { it.videoId }) { result ->
                    val download = state.downloads.firstOrNull { it.videoId == result.videoId }
                    val isDownloading = download != null &&
                        (download.status == DownloadStatus.QUEUED ||
                            download.status == DownloadStatus.DOWNLOADING)
                    val isDone = download?.status == DownloadStatus.DONE
                    val pct = download?.progress ?: 0f
                    val thumbnail = rememberUrlImage(result.thumbnailUrl)

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = scheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Miniatura
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(scheme.surfaceVariant)
                            ) {
                                if (thumbnail != null) {
                                    Image(
                                        bitmap = thumbnail,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    AuralIcon(
                                        LucideIcons.Music,
                                        contentDescription = null,
                                        modifier = Modifier.align(Alignment.Center),
                                        tint = scheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            // Información
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    result.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${result.uploader} · ${formatDuration(result.durationSec)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Descarga / progreso / éxito
                            if (isDone) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.width(64.dp)
                                ) {
                                    AuralIcon(
                                        LucideIcons.CircleCheck,
                                        contentDescription = "Descargada",
                                        tint = Color(0xFF4CAF50),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            } else if (isDownloading) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(64.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = { pct },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = scheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${(pct * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    IconButton(
                                        onClick = { actions.cancelDownload(result.videoId) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        AuralIcon(
                                            LucideIcons.X,
                                            contentDescription = "Cancelar",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            } else if (download?.status == DownloadStatus.PAUSED) {
                                TextButton(onClick = { actions.resumeDownload(result.videoId) }) {
                                    Text("Reanudar")
                                }
                            } else if (download?.status == DownloadStatus.FAILED) {
                                TextButton(onClick = { actions.retryDownload(result.videoId) }) {
                                    Text("Reintentar")
                                }
                            } else {
                                IconButton(
                                    onClick = { actions.downloadYouTube(result) }
                                ) {
                                    AuralIcon(
                                        LucideIcons.Download,
                                        contentDescription = "Descargar",
                                        tint = scheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            LazyListScrollbar(listState, Modifier.align(Alignment.CenterEnd))
        }
    }
}

private fun formatDuration(seconds: Long): String {
    val m = seconds / 60
    val s = seconds % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
