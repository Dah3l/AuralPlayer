// Secciones de detalle PC con el molde perfil del móvil
// (DetailScreen/CollectionDetailHeader de Android) adaptado a
// pantalla ancha: foto/portada grande que se funde en el fondo
// del tema, título enorme, info en texto, Play + aleatorio a la
// izquierda y acciones a la derecha. Nada de modales normales
// donde el móvil tiene su sección: mood, Porque escuchas,
// artista online/descubre, afiliado, emisora, podcast y
// tendencias abren esta página dentro del centro de PC.
package com.aural.player.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PcDetailKind { COLLECTION, ARTIST, AFFILIATE, STATION, PODCAST }

/**
 * Detalle abierto en el centro de PC. Una sola forma para todo
 * lo que en móvil es sección: canciones por búsqueda perezosa
 * (mood/Porque/artista/tendencias), canciones fijas (afiliado),
 * emisora en vivo o podcast con episodios del feed.
 */
data class PcDetail(
    val title: String,
    val subtitle: String = "",
    val coverUrl: String? = null,
    val info: String = "",
    val badge: String? = null,
    val kind: PcDetailKind = PcDetailKind.COLLECTION,
    val query: String? = null,
    val tracks: List<OnlineTrack> = emptyList(),
    val feedUrl: String? = null,
    val streamUrl: String? = null,
    val followName: String? = null,
    /** «Tu mood»: selector en la fila Play, como en móvil. */
    val moodSelector: Boolean = false,
    val moodSeedQuery: String = "canciones populares"
)

private data class EpisodePc(val title: String, val url: String, val meta: String)

private fun parseEpisodesPc(rss: String, show: String, cover: String?): List<EpisodePc> {
    val itemRegex = Regex("<item>(.*?)</item>", RegexOption.DOT_MATCHES_ALL)
    fun tag(block: String, name: String): String =
        Regex("<$name[^>]*>(?:<!\\[CDATA\\[)?(.*?)(?:\\]\\]>)?</$name>", RegexOption.DOT_MATCHES_ALL)
            .find(block)?.groupValues?.get(1)?.trim().orEmpty()
    return itemRegex.findAll(rss).mapNotNull { m ->
        val block = m.groupValues[1]
        val url = Regex("""<enclosure[^>]+url="([^"]+)"""").find(block)?.groupValues?.get(1)
        if (url.isNullOrBlank()) null else {
            val date = tag(block, "pubDate").substringBefore(" +").substringBefore(" GMT")
            val dur = tag(block, "itunes:duration")
            EpisodePc(
                title = tag(block, "title").ifBlank { show },
                url = url,
                meta = listOf(date, dur).filter { it.isNotBlank() }.joinToString(" · ")
            )
        }
    }.take(100).toList()
}

@Composable
fun PcDetailScreen(
    detail: PcDetail,
    state: PlaybackState,
    actions: PlayerActions,
    onBack: () -> Unit,
    onNotice: (String) -> Unit = {},
    headerRowAction: (@Composable RowScope.() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    // «Tu mood» vive del estado: cambiar el selector en la
    // propia página recarga su lista, como en el móvil.
    val mood = if (detail.moodSelector) {
        resolveMoodPc(state.moodKey, parseCustomMoodsPc(state.customMoodsEncoded))
    } else null
    val detail = if (mood != null) detail.copy(
        title = "Tu mood · ${mood.label}",
        subtitle = mood.description,
        query = mood.query.ifBlank { detail.moodSeedQuery }
    ) else detail
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var results by remember(detail) { mutableStateOf<List<YoutubeResult>?>(null) }
    var episodes by remember(detail) { mutableStateOf<List<EpisodePc>?>(null) }
    var error by remember(detail) { mutableStateOf(false) }
    var reload by remember(detail) { mutableStateOf(0) }

    LaunchedEffect(detail, reload) {
        error = false
        when {
            detail.query != null -> {
                results = null
                val found = withContext(ioDispatcher) {
                    runCatching { actions.searchYouTube(detail.query) }.getOrNull()
                }
                if (found == null) error = true else results = found
            }
            detail.feedUrl != null -> {
                episodes = null
                val found = withContext(ioDispatcher) {
                    runCatching {
                        parseEpisodesPc(
                            createHttpClient().get(detail.feedUrl).bodyAsText(),
                            detail.title, detail.coverUrl
                        )
                    }.getOrNull()
                }
                if (found == null) error = true else episodes = found
            }
        }
    }

    val searchTracks = results.orEmpty().map {
        OnlineTrack(it.videoId, it.title, it.uploader, it.thumbnailUrl, it.durationSec * 1000L)
    }
    val episodeTracks = episodes.orEmpty().map {
        OnlineTrack(it.url, it.title, detail.title, detail.coverUrl, streamUrl = it.url, isPodcastEpisode = true)
    }
    val playable: List<OnlineTrack> = when {
        detail.streamUrl != null -> listOf(
            OnlineTrack(detail.streamUrl, detail.title, detail.subtitle, detail.coverUrl, streamUrl = detail.streamUrl)
        )
        detail.feedUrl != null -> episodeTracks
        detail.query != null -> searchTracks
        else -> detail.tracks
    }
    val followed = parseFollowedPc(state.followedArtistsEncoded)
    val isFollowed = detail.followName != null &&
        followed.any { it.equals(detail.followName, ignoreCase = true) }

    fun playFrom(index: Int, shuffled: Boolean = false) {
        if (playable.isEmpty()) return
        val list = if (shuffled) playable.shuffled() else playable
        scope.launch { actions.playOnlineQueue(list, index.coerceIn(0, list.lastIndex)) }
    }

    Box(Modifier.fillMaxSize().background(scheme.background)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // Carril derecho libre: la scrollbar vive pegada al
            // borde y nunca tapa filas ni botones.
            contentPadding = PaddingValues(end = 28.dp, bottom = 28.dp)
        ) {
            item(key = "hero") {
                // Molde perfil móvil adaptado: portada ancha que
                // se funde en el fondo, título enorme abajo.
                Box(Modifier.fillMaxWidth().height(340.dp)) {
                    CoverArt(
                        bitmap = rememberUrlImage(detail.coverUrl),
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 0.dp, showBorder = false
                    )
                    Box(
                        Modifier.fillMaxWidth().height(96.dp).align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)
                                )
                            )
                    )
                    Box(
                        Modifier.fillMaxWidth().height(260.dp).align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        scheme.background.copy(alpha = 0.55f),
                                        scheme.background
                                    )
                                )
                            )
                    )
                    Row(
                        Modifier.fillMaxWidth().align(Alignment.TopCenter)
                            .padding(start = 8.dp, end = 8.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                            AuralIcon(LucideIcons.ArrowLeft, "Volver", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        if (detail.kind == PcDetailKind.AFFILIATE) {
                            Box(
                                Modifier.size(44.dp).clip(CircleShape)
                                    .background(scheme.primary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                AuralIcon(LucideIcons.Crown, "Artista afiliado a Aural", tint = scheme.primary, modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                    Column(
                        Modifier.align(Alignment.BottomStart)
                            .padding(horizontal = 28.dp, vertical = 18.dp)
                    ) {
                        detail.badge?.let {
                            Text(it, color = scheme.primary, fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            detail.title,
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 44.sp, lineHeight = 48.sp),
                            fontWeight = FontWeight.ExtraBold, color = scheme.onBackground,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        val line = listOf(detail.subtitle, detail.info)
                            .filter { it.isNotBlank() }.joinToString(" · ")
                        if (line.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(line, style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant, maxLines = 2,
                                overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                // Play + aleatorio a la izquierda, acciones a la
                // derecha: el mismo molde de artista/álbum/mood.
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = { playFrom(0) },
                        enabled = playable.isNotEmpty(),
                        modifier = Modifier.size(58.dp).background(scheme.primary, CircleShape)
                    ) {
                        AuralIcon(AuralIcons.Play, "Reproducir", tint = scheme.onPrimary, modifier = Modifier.size(30.dp))
                    }
                    if (detail.kind != PcDetailKind.STATION && detail.kind != PcDetailKind.PODCAST) {
                        IconButton(
                            onClick = { playFrom(0, shuffled = true) },
                            enabled = playable.isNotEmpty(),
                            modifier = Modifier.size(48.dp).background(scheme.surfaceVariant, CircleShape)
                        ) {
                            AuralIcon(LucideIcons.Shuffle, "Aleatorio", tint = scheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                        }
                    }
                    if (detail.moodSelector) {
                        MoodSelectorPc(state, actions, compact = true)
                    }
                    headerRowAction?.invoke(this)
                    Spacer(Modifier.weight(1f))
                    if (detail.followName != null) {
                        Button(onClick = {
                            val name = detail.followName
                            val list = if (isFollowed) {
                                followed.filterNot { it.equals(name, ignoreCase = true) }
                            } else followed + name
                            actions.setMoodState(
                                state.moodKey, state.customMoodsEncoded, encodeFollowedPc(list)
                            )
                        }) { Text(if (isFollowed) "Siguiendo" else "Seguir") }
                    }
                }
            }
            when {
                error -> item(key = "error") {
                    Column(Modifier.padding(horizontal = 28.dp, vertical = 20.dp)) {
                        Text("No se pudo cargar ahora. Revisa la conexión.",
                            color = scheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = { reload++ }) { Text("Reintentar") }
                    }
                }
                detail.kind == PcDetailKind.STATION -> item(key = "live") {
                    Column(Modifier.padding(horizontal = 28.dp, vertical = 8.dp)) {
                        Text("Sonando ahora", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text("EN VIVO", color = scheme.primary,
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                (detail.query != null && results == null) ||
                    (detail.feedUrl != null && episodes == null) -> item(key = "loading") {
                    Row(
                        Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AuralLoadingIndicator(color = scheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            if (detail.feedUrl != null) "Cargando episodios…" else "Buscando…",
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                playable.isEmpty() -> item(key = "empty") {
                    Text(
                        if (detail.feedUrl != null) "Sin episodios disponibles"
                        else "Sin canciones aquí todavía.",
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp)
                    )
                }
                detail.feedUrl != null -> itemsIndexed(
                    episodes.orEmpty(), key = { _, ep -> ep.url }
                ) { index, ep ->
                    PcDetailRow(
                        title = ep.title, subtitle = ep.meta, coverUrl = detail.coverUrl,
                        durationMs = 0L, onClick = { playFrom(index) }
                    )
                }
                detail.query != null -> itemsIndexed(
                    results.orEmpty(), key = { _, r -> r.videoId }
                ) { index, r ->
                    PcDetailRow(
                        title = r.title, subtitle = r.uploader, coverUrl = r.thumbnailUrl,
                        durationMs = r.durationSec * 1000L,
                        onClick = { playFrom(index) },
                        onDownload = { actions.downloadYouTube(r) }
                    )
                }
                else -> itemsIndexed(detail.tracks, key = { _, t -> t.id }) { index, t ->
                    PcDetailRow(
                        title = t.title, subtitle = t.artist, coverUrl = t.coverUrl,
                        durationMs = t.durationMs, onClick = { playFrom(index) }
                    )
                }
            }
        }
        LazyListScrollbar(
            state = listState,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
        )
    }
}

@Composable
private fun PcDetailRow(
    title: String,
    subtitle: String,
    coverUrl: String?,
    durationMs: Long,
    onClick: () -> Unit,
    onDownload: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp)).clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(bitmap = rememberUrlImage(coverUrl), modifier = Modifier.size(48.dp),
            cornerRadius = 10.dp, showBorder = false)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, color = scheme.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(
                subtitle, style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant, maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (durationMs > 0L) Text(formatTime(durationMs), color = scheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall)
        if (onDownload != null) {
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onDownload) { Text("Descargar") }
        }
    }
}
