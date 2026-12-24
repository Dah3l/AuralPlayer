// Bloque 4 PC: catálogo en línea, emisoras y podcasts con
// carga perezosa (solo al abrir la sección y buscar), Aurelio
// en PC y estados honestos. Sin indicios visibles de la
// fuente: lenguaje propio de Aural (catálogo / en línea).
// El ahorro manda: portadas miniatura, nada se precarga y
// las canciones solo se resuelven al tocarlas.
package com.aural.player.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private fun fmtDur(sec: Long): String =
    if (sec <= 0) "" else "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}"

/** Catálogo en línea: buscar y tocar reproduce (un clic). */
@Composable
fun OnlineCatalogPc(
    state: PlaybackState,
    actions: PlayerActions,
    initialQuery: String,
    onNotice: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf(initialQuery) }
    var searched by remember { mutableStateOf(false) }
    fun search() {
        if (query.isBlank()) return
        searched = true
        scope.launch { runCatching { actions.searchYouTube(query.trim()) } }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text("Buscar en el catálogo") },
                singleLine = true, modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Button(onClick = { search() }) { Text("Buscar") }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (state.dataSaver) "Ahorro activo: suena ligero y nada se precarga."
            else "Calidad: mejor sonido, más datos.",
            color = scheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(10.dp))
        when {
            state.youTubeSearching -> Row(verticalAlignment = Alignment.CenterVertically) { AuralLoadingIndicator(); Spacer(Modifier.width(10.dp)); Text("Buscando en el catálogo…", color = scheme.onSurfaceVariant) }
            state.youTubeError != null -> AuriEmptyPc(
                "No se pudo buscar ahora. Revisa la conexión y reintenta."
            )
            state.youTubeResults.isEmpty() -> AuriEmptyPc(
                if (searched) "Sin resultados para eso. Prueba con artista y título."
                else "Busca una canción y toca para escucharla en línea."
            )
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(state.youTubeResults, key = { it.videoId }) { result ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(scheme.surfaceContainerHigh.copy(alpha = 0.55f))
                            .clickable {
                                val tracks = state.youTubeResults.map {
                                    OnlineTrack(it.videoId, it.title, it.uploader,
                                        it.thumbnailUrl, it.durationSec * 1000L)
                                }
                                val idx = tracks.indexOfFirst { it.id == result.videoId }
                                scope.launch {
                                    actions.playOnlineQueue(tracks, idx.coerceAtLeast(0))
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArt(
                            bitmap = rememberUrlImage(result.thumbnailUrl),
                            modifier = Modifier.size(48.dp),
                            cornerRadius = 10.dp, showBorder = false
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(result.title, fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            Text(result.uploader, color = scheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(fmtDur(result.durationSec), color = scheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { actions.downloadYouTube(result) }) {
                            Text("Descargar")
                        }
                    }
                }
            }
        }
    }
}

private data class StationPc(val name: String, val url: String, val detail: String)
private data class PodcastPc(val name: String, val artist: String, val feed: String, val cover: String?)

private val jsonPc = Json { ignoreUnknownKeys = true }
private fun JsonObject.str(k: String): String =
    (this[k] as? JsonPrimitive)?.contentOrNull.orEmpty()

/** Emisoras: Radio Aural arriba (sala) + emisoras en línea al buscar. */
@Composable
fun StationsPc(actions: PlayerActions, onOpenRadioAural: () -> Unit, onNotice: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var stations by remember { mutableStateOf<List<StationPc>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    fun load(q: String) {
        loading = true; error = null
        scope.launch {
            val found = withContext(Dispatchers.IO) {
                runCatching {
                    val enc = q.trim().replace(" ", "%20")
                    val url = "https://de1.api.radio-browser.info/json/stations/search" +
                        "?limit=30&hidebroken=true&order=clickcount&reverse=true" +
                        if (enc.isEmpty()) "&countrycode=CU" else "&name=$enc"
                    val text = createHttpClient().get(url).bodyAsText()
                    (jsonPc.parseToJsonElement(text) as? JsonArray).orEmpty()
                        .mapNotNull { el ->
                            val o = el as? JsonObject ?: return@mapNotNull null
                            val stream = o.str("url_resolved").ifBlank { o.str("url") }
                            if (stream.isBlank() || o.str("name").isBlank()) null
                            else StationPc(o.str("name"), stream,
                                listOf(o.str("country"), o.str("tags").substringBefore(","))
                                    .filter { it.isNotBlank() }.joinToString(" · "))
                        }
                }.getOrNull()
            }
            loading = false
            if (found == null) error = "No se pudieron cargar las emisoras."
            else stations = found
        }
    }
    LaunchedEffect(Unit) { load("") }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(scheme.primary.copy(alpha = 0.14f))
                .clickable { onOpenRadioAural() }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Radio Aural", fontWeight = FontWeight.Bold, color = scheme.onSurface)
                Text("CUBA e INTERNACIONAL en vivo, con chat.",
                    color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Text("Entrar", color = scheme.primary, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(query, { query = it }, label = { Text("Buscar emisora") },
                singleLine = true, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Button(onClick = { load(query) }) { Text("Buscar") }
        }
        Spacer(Modifier.height(10.dp))
        when {
            loading -> Row(verticalAlignment = Alignment.CenterVertically) { AuralLoadingIndicator(); Spacer(Modifier.width(10.dp)); Text("Cargando emisoras…", color = scheme.onSurfaceVariant) }
            error != null -> AuriEmptyPc(error!!)
            stations.isEmpty() -> AuriEmptyPc("Sin emisoras para eso todavía.")
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(stations, key = { it.url }) { st ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .clickable {
                                scope.launch {
                                    actions.playOnlineQueue(
                                        listOf(OnlineTrack(st.url, st.name, st.detail,
                                            streamUrl = st.url)), 0)
                                }
                            }.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(st.name, fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            if (st.detail.isNotBlank()) Text(st.detail,
                                color = scheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("EN VIVO", color = scheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** Podcasts: buscar solo al pedirlo; tocar carga el episodio más reciente. */
@Composable
fun PodcastsPc(actions: PlayerActions, onNotice: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var podcasts by remember { mutableStateOf<List<PodcastPc>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    fun search() {
        if (query.isBlank()) return
        loading = true; searched = true
        scope.launch {
            val found = withContext(Dispatchers.IO) {
                runCatching {
                    val enc = query.trim().replace(" ", "+")
                    val text = createHttpClient()
                        .get("https://itunes.apple.com/search?media=podcast&limit=25&term=$enc")
                        .bodyAsText()
                    val root = jsonPc.parseToJsonElement(text) as? JsonObject
                    (root?.get("results") as? JsonArray).orEmpty().mapNotNull { el ->
                        val o = el as? JsonObject ?: return@mapNotNull null
                        if (o.str("feedUrl").isBlank()) null else PodcastPc(
                            o.str("collectionName"), o.str("artistName"),
                            o.str("feedUrl"), o.str("artworkUrl100").ifBlank { null })
                    }
                }.getOrNull()
            }
            loading = false
            if (found == null) onNotice("No se pudo buscar podcasts ahora.")
            else podcasts = found
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(query, { query = it }, label = { Text("Buscar podcast") },
                singleLine = true, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Button(onClick = { search() }) { Text("Buscar") }
        }
        Spacer(Modifier.height(10.dp))
        when {
            loading -> Row(verticalAlignment = Alignment.CenterVertically) { AuralLoadingIndicator(); Spacer(Modifier.width(10.dp)); Text("Buscando podcasts…", color = scheme.onSurfaceVariant) }
            podcasts.isEmpty() -> AuriEmptyPc(
                if (searched) "Sin podcasts para eso todavía."
                else "Busca un podcast y escucha su episodio más reciente.")
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(podcasts, key = { it.feed }) { pod ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .clickable {
                                scope.launch {
                                    val ep = withContext(Dispatchers.IO) {
                                        runCatching {
                                            val rss = createHttpClient().get(pod.feed).bodyAsText()
                                            val enc = Regex("""<enclosure[^>]+url="([^"]+)"""")
                                                .find(rss)?.groupValues?.get(1)
                                            val title = Regex("""<item>.*?<title>(?:<!\[CDATA\[)?(.*?)(?:\]\]>)?</title>""",
                                                RegexOption.DOT_MATCHES_ALL)
                                                .find(rss)?.groupValues?.get(1)?.trim()
                                            if (enc.isNullOrBlank()) null
                                            else OnlineTrack(enc, title ?: pod.name, pod.name,
                                                pod.cover, streamUrl = enc)
                                        }.getOrNull()
                                    }
                                    if (ep == null) onNotice("Ese podcast no dejó cargar su episodio.")
                                    else actions.playOnlineQueue(listOf(ep), 0)
                                }
                            }.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArt(bitmap = rememberUrlImage(pod.cover),
                            modifier = Modifier.size(48.dp), cornerRadius = 10.dp,
                            showBorder = false)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(pod.name, fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            Text(pod.artist, color = scheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Aurelio en PC: mismo diseño canónico (cubo teal no muy
 * redondo, pantalla oscura, ojos ecualizador menta, antena
 * ámbar, auriculares) dibujado en vector para escritorio;
 * las poses imagen siguen en el teléfono. Fijo, sin bounce,
 * sombra pegada a la base.
 */
@Composable
fun AurelioPc(modifier: Modifier = Modifier.size(120.dp)) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val teal = Color(0xFF14B8A6); val darkTeal = Color(0xFF0F766E)
        val screen = Color(0xFF0B1F2A); val mint = Color(0xFF6EE7B7)
        val amber = Color(0xFFF59E0B)
        // Sombra en la base real
        drawOval(Color.Black.copy(alpha = 0.22f),
            topLeft = Offset(w * 0.24f, h * 0.92f), size = Size(w * 0.52f, h * 0.05f))
        // Antena + esfera ámbar
        drawLine(darkTeal, Offset(w * 0.5f, h * 0.16f), Offset(w * 0.5f, h * 0.05f), w * 0.025f)
        drawCircle(amber, w * 0.045f, Offset(w * 0.5f, h * 0.045f))
        // Auriculares
        drawRoundRect(darkTeal, Offset(w * 0.08f, h * 0.34f),
            Size(w * 0.12f, h * 0.30f), CornerRadius(w * 0.05f))
        drawRoundRect(darkTeal, Offset(w * 0.80f, h * 0.34f),
            Size(w * 0.12f, h * 0.30f), CornerRadius(w * 0.05f))
        drawCircle(amber, w * 0.035f, Offset(w * 0.14f, h * 0.49f))
        drawCircle(amber, w * 0.035f, Offset(w * 0.86f, h * 0.49f))
        // Cubo (esquinas poco redondeadas: es un cubo)
        drawRoundRect(teal, Offset(w * 0.18f, h * 0.14f),
            Size(w * 0.64f, h * 0.62f), CornerRadius(w * 0.09f))
        // Pantalla
        drawRoundRect(screen, Offset(w * 0.26f, h * 0.24f),
            Size(w * 0.48f, h * 0.42f), CornerRadius(w * 0.07f))
        // Ojos ecualizador: tres barras por ojo
        val heights = listOf(0.10f, 0.16f, 0.12f)
        for ((_, cx) in listOf(0.40f, 0.60f).withIndex()) {
            heights.forEachIndexed { i, bh ->
                val x = w * (cx - 0.055f + i * 0.045f)
                drawRoundRect(mint, Offset(x, h * (0.45f - bh / 2)),
                    Size(w * 0.028f, h * bh), CornerRadius(w * 0.014f))
            }
        }
        // Boca pequeña
        drawArc(mint, 20f, 140f, false, Offset(w * 0.455f, h * 0.52f),
            Size(w * 0.09f, h * 0.07f), style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.018f))
        // Brazos y pies
        drawRoundRect(darkTeal, Offset(w * 0.10f, h * 0.68f),
            Size(w * 0.10f, h * 0.16f), CornerRadius(w * 0.04f))
        drawRoundRect(darkTeal, Offset(w * 0.80f, h * 0.68f),
            Size(w * 0.10f, h * 0.16f), CornerRadius(w * 0.04f))
        drawRoundRect(darkTeal, Offset(w * 0.30f, h * 0.78f),
            Size(w * 0.14f, h * 0.13f), CornerRadius(w * 0.04f))
        drawRoundRect(darkTeal, Offset(w * 0.56f, h * 0.78f),
            Size(w * 0.14f, h * 0.13f), CornerRadius(w * 0.04f))
    }
}

/** Vacío con Aurelio protagonista, sin duplicar título. */
@Composable
fun AuriEmptyPc(message: String) {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)) {
            AurelioPc(Modifier.size(132.dp))
            Spacer(Modifier.height(14.dp))
            Text(message, color = scheme.onSurfaceVariant)
        }
    }
}

/** Presentación de Aurelio en PC: una sola vez, como en el teléfono. */
@Composable
fun AuriOnboardingPc(onDone: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var step by remember { mutableStateOf(0) }
    val lines = listOf(
        "¡Hola! Soy Aurelio. Pero dime Auri 🤖",
        "Vivo en Aural y cuido tu música: descargas, racha, radio y fiesta.",
        "Sin culpa si un día no escuchas. Yo te guardo el punto 🌙",
        "¿Apagón? Tu música guardada sigue sonando. Aquí no se para 🕯️",
        "Y cuando cumplas racha, celebramos. ¡Nos vemos adentro! 🎧"
    )
    Box(Modifier.fillMaxSize().background(scheme.background),
        contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)) {
            AurelioPc(Modifier.size(220.dp))
            Spacer(Modifier.height(22.dp))
            Text(lines[step], style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold, color = scheme.onSurface)
            Spacer(Modifier.height(26.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                lines.indices.forEach { i ->
                    Box(Modifier.size(if (i == step) 10.dp else 7.dp)
                        .clip(CircleShape)
                        .background(if (i == step) scheme.primary
                            else scheme.onSurfaceVariant.copy(alpha = 0.4f)))
                    Spacer(Modifier.width(7.dp))
                }
            }
            Spacer(Modifier.height(26.dp))
            Row {
                TextButton(onClick = onDone) { Text("Saltar") }
                Spacer(Modifier.width(12.dp))
                Button(onClick = {
                    if (step >= lines.lastIndex) onDone() else step++
                }) { Text(if (step >= lines.lastIndex) "Entrar" else "Siguiente") }
            }
        }
    }
}
