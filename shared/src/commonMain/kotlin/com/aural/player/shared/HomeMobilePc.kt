// Inicio PC igualado a móvil: mood con selector y creación,
// Porque, Sesión DJ, afiliados dinámicos con perfil interno,
// Descubre online, Radio, Emisoras, Podcasts, Tendencias
// públicas y Carta estacional. Ahorro: Inicio carga portadas/
// metadatos ligeros; las canciones se buscan solo al tocar.
package com.aural.player.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import kotlin.time.TimeSource
import kotlin.time.Duration.Companion.minutes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf

data class MoodPc(val key: String, val label: String, val description: String, val query: String, val iconKey: String = key, val customId: String? = null)
val PredefinedMoodsPc = listOf(
    MoodPc("automatic", "Automático", "Según lo que escuchaste hace poco", ""),
    MoodPc("happy", "Feliz", "Energía luminosa para subir el ánimo", "happy upbeat feel good canciones alegres"),
    MoodPc("chill", "Chill", "Suave, para bajar las revoluciones", "chill relax calm canciones relajantes"),
    MoodPc("focus", "Enfocado", "Concentración sin distraerte", "focus concentration instrumental enfoque"),
    MoodPc("workout", "Entrenamiento", "Ritmo para moverte y entrenar", "workout gym energy entrenamiento"),
    MoodPc("sad", "Triste", "Canciones para acompañarte", "sad emotional canciones tristes"),
    MoodPc("romantic", "Romántico", "Amor, cercanía y dedicatorias", "romantic love canciones romanticas"),
    MoodPc("party", "Fiesta", "Para subir la noche y bailar", "party dance fiesta bailable")
)
fun parseCustomMoodsPc(encoded: String): List<MoodPc> = encoded.lines().mapNotNull { line ->
    val p = line.split("|"); if (p.size < 4 || p[1].isBlank()) null
    else MoodPc("custom:${p[0]}", p[1], p[2], p[2], p[3], p[0])
}
fun encodeCustomMoodsPc(moods: List<MoodPc>): String = moods.filter { it.customId != null }
    .joinToString("\n") { listOf(it.customId, it.label, it.description, it.iconKey).joinToString("|") { s -> s.orEmpty().replace("|", " ").replace("\n", " ") } }
fun resolveMoodPc(key: String, customs: List<MoodPc>): MoodPc =
    (PredefinedMoodsPc + customs).firstOrNull { it.key == key } ?: PredefinedMoodsPc[0]
fun parseFollowedPc(encoded: String): List<String> = encoded.lines().filter { it.isNotBlank() }
fun encodeFollowedPc(list: List<String>): String = list.distinctBy { it.lowercase() }.joinToString("\n")

@Composable
private fun HomeCardPc(title: String, subtitle: String? = null, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(scheme.surfaceContainerLow)
        .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp)).padding(16.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = scheme.onSurface)
        if (subtitle != null) Text(subtitle, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(10.dp)); content()
    }
}

@Composable
fun MoodSelectorPc(state: PlaybackState, actions: PlayerActions, compact: Boolean = false) {
    val customs = remember(state.customMoodsEncoded) { parseCustomMoodsPc(state.customMoodsEncoded) }
    val selected = resolveMoodPc(state.moodKey, customs)
    var open by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MoodPc?>(null) }
    var creating by remember { mutableStateOf(false) }
    fun save(key: String, list: List<MoodPc>) =
        actions.setMoodState(key, encodeCustomMoodsPc(list), state.followedArtistsEncoded)
    OutlinedButton(onClick = { open = true }) {
        AuralIcon(LucideIcons.AudioLines, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp)); Text(if (compact) selected.label else "Tu mood: ${selected.label}")
        Spacer(Modifier.width(4.dp)); AuralIcon(LucideIcons.ChevronDown, contentDescription = "Elegir mood", modifier = Modifier.size(18.dp))
    }
    if (open) AlertDialog(onDismissRequest = { open = false }, title = { Text("Tu mood") },
        text = { LazyColumn(Modifier.heightIn(max = 460.dp)) {
            items(PredefinedMoodsPc + customs, key = { it.key }) { mood ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(if (mood.key == selected.key) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .clickable { save(mood.key, customs); open = false }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(mood.label, fontWeight = FontWeight.Bold)
                        Text(mood.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (mood.customId != null) {
                        TextButton(onClick = { editing = mood }) { Text("Editar") }
                        TextButton(onClick = { save(if (selected.key == mood.key) "automatic" else selected.key, customs.filter { it.key != mood.key }) }) { Text("Eliminar") }
                    }
                }
            }
            item { TextButton(onClick = { creating = true }) { Text("＋ Crear mood nuevo") } }
        } }, confirmButton = { TextButton(onClick = { open = false }) { Text("Cerrar") } })
    if (creating || editing != null) {
        val initial = editing
        var name by remember(initial) { mutableStateOf(initial?.label ?: "") }
        var desc by remember(initial) { mutableStateOf(initial?.description ?: "") }
        var icon by remember(initial) { mutableStateOf(initial?.iconKey ?: "happy") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(onDismissRequest = { creating = false; editing = null },
            title = { Text(if (initial == null) "Crear mood" else "Editar mood") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it.take(32) }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(desc, { desc = it.take(120) }, label = { Text("Descripción (se usa para buscar)") })
                Text("Icono", fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PredefinedMoodsPc.drop(1), key = { it.key }) { m ->
                        FilterChip(selected = icon == m.key, onClick = { icon = m.key }, label = { Text(m.label) })
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            } },
            confirmButton = { Button(onClick = {
                val n = name.trim().replace(Regex("\\s+"), " "); val d = desc.trim().replace(Regex("\\s+"), " ")
                when {
                    n.isBlank() || d.isBlank() -> error = "Pon nombre y descripción."
                    (PredefinedMoodsPc + customs).any { it.key != initial?.key && it.label.equals(n, true) } -> error = "Ya existe un mood con ese nombre."
                    customs.size >= 24 && initial == null -> error = "Máximo 24 moods personalizados."
                    else -> {
                        val id = initial?.customId ?: "m${SystemDates.nowEpochMillis()}"
                        val mood = MoodPc("custom:$id", n, d, d, icon, id)
                        val list = if (initial == null) customs + mood else customs.map { if (it.key == initial.key) mood else it }
                        save(mood.key, list); creating = false; editing = null; open = false
                    }
                }
            }) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { creating = false; editing = null }) { Text("Cancelar") } })
    }
}

@Composable
fun MoodPorquePc(state: PlaybackState, actions: PlayerActions, stats: HomeStats?, songs: List<Song>, modifier: Modifier = Modifier, onOpenDetail: (PcDetail) -> Unit = {}) {
    val customs = parseCustomMoodsPc(state.customMoodsEncoded)
    val mood = resolveMoodPc(state.moodKey, customs)
    val seedArtist = stats?.topArtists?.firstOrNull()?.name
    val recentSeed = stats?.recentSongs?.firstOrNull()?.let { r -> songs.firstOrNull { it.id == r.songId } }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        HomeCardPc("Tu mood · ${mood.label}", mood.description, Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {
                    val seed = when {
                        recentSeed != null -> "${recentSeed.artist} ${recentSeed.title} similar"
                        seedArtist != null -> "$seedArtist similar"
                        else -> "canciones populares"
                    }
                    onOpenDetail(PcDetail(
                        title = "Tu mood · ${mood.label}", subtitle = mood.description,
                        query = mood.query.ifBlank { seed },
                        moodSelector = true, moodSeedQuery = seed
                    ))
                }) { Text("Escuchar") }
                MoodSelectorPc(state, actions, compact = true)
            }
        }
        if (seedArtist != null) HomeCardPc("Porque escuchas a $seedArtist", "Canciones parecidas, solo al tocar", Modifier.weight(1f)) {
            Button(onClick = {
                onOpenDetail(PcDetail(
                    title = "Porque escuchas a $seedArtist",
                    subtitle = "Canciones parecidas a lo que escuchas",
                    query = "$seedArtist similar canciones"
                ))
            }) { Text("Escuchar") }
        }
    }
}

@Composable
fun DjSessionPc(songs: List<Song>, onPlayShuffled: () -> Unit, onStop: () -> Unit, isPlaying: Boolean) {
    var active by remember { mutableStateOf(false) }
    HomeCardPc("Sesión DJ", "Toda tu biblioteca mezclada, sin parar") {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { if (songs.isNotEmpty()) { active = true; onPlayShuffled() } }, enabled = songs.isNotEmpty()) {
                Text(if (active && isPlaying) "Sesión DJ sonando" else "Empezar Sesión DJ")
            }
            if (active) OutlinedButton(onClick = { active = false; onStop() }) { Text("Detener") }
        }
        if (songs.isEmpty()) Text("Añade música local para empezar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private data class AffiliatePc(val id: String, val name: String, val genre: String, val bio: String, val photo: String?, val place: String, val songs: List<Triple<String, String, String?>>)
private val jsonHomePc = Json { ignoreUnknownKeys = true }
/**
 * Memoria de las secciones de Inicio PC. Las secciones se pintan con lo
 * último cargado (aunque la pestaña se haya cambiado) y, si está viejo,
 * se refresca en segundo plano: un refresco nunca vacía lo que se ve y
 * un fallo de red no reemplaza datos buenos.
 */
private object HomeMemoryPc {
    private val ttl = 15.minutes
    var affiliates: List<AffiliatePc> by mutableStateOf(emptyList())
    var affiliatesAt: TimeSource.Monotonic.ValueTimeMark? = null
    var stations: List<Triple<String, String, String>> by mutableStateOf(emptyList())
    var stationsAt: TimeSource.Monotonic.ValueTimeMark? = null
    var pods: List<Triple<String, String, String?>> by mutableStateOf(emptyList())
    var podsAt: TimeSource.Monotonic.ValueTimeMark? = null
    var descubre: List<YoutubeResult> by mutableStateOf(emptyList())
    var descubreKey: String = ""
    var descubreAt: TimeSource.Monotonic.ValueTimeMark? = null
    var tendencias: AnonymousStatsSummary? by mutableStateOf(null)
    var tendenciasAt: TimeSource.Monotonic.ValueTimeMark? = null

    fun stale(at: TimeSource.Monotonic.ValueTimeMark?): Boolean =
        at == null || at.elapsedNow() > ttl
}

private fun JsonObject.s(k: String): String = (this[k] as? JsonPrimitive)?.contentOrNull.orEmpty()

@Composable
fun AfiliadosDinamicosPc(state: PlaybackState, actions: PlayerActions, onOpenDetail: (PcDetail) -> Unit = {}) {
    val artists = HomeMemoryPc.affiliates
    LaunchedEffect(Unit) {
        if (!HomeMemoryPc.stale(HomeMemoryPc.affiliatesAt)) return@LaunchedEffect
        val fresh = withContext(ioDispatcher) {
            for (base in listOf("https://auralplayer.onrender.com/artistas", "https://aural-radio-server.feisbucfalzo.workers.dev/artistas")) {
                val found = runCatching {
                    val root = jsonHomePc.parseToJsonElement(createHttpClient().get(base).bodyAsText()) as? JsonObject
                    ((root?.get("artistas") as? JsonArray).orEmpty()).mapNotNull { el ->
                        val o = el as? JsonObject ?: return@mapNotNull null
                        if (o.s("nombre").isBlank()) null else AffiliatePc(
                            o.s("id"), o.s("nombre"), o.s("genero"),
                            o.s("bio_corta").ifBlank { o.s("bio") },
                            o.s("foto_url").ifBlank { null },
                            listOf(o.s("ciudad"), o.s("pais")).filter { it.isNotBlank() }.joinToString(", "),
                            ((o["canciones"] as? JsonArray).orEmpty()).mapNotNull { se ->
                                val so = se as? JsonObject ?: return@mapNotNull null
                                if (so.s("youtube_id").isBlank()) null else Triple(so.s("titulo"), so.s("youtube_id"), so.s("portada_url").ifBlank { null })
                            })
                    }
                }.getOrNull()
                if (!found.isNullOrEmpty()) return@withContext found
            }
            emptyList()
        }
        if (fresh.isNotEmpty()) {
            HomeMemoryPc.affiliates = fresh
            HomeMemoryPc.affiliatesAt = TimeSource.Monotonic.markNow()
        }
    }
    if (artists.isEmpty()) return
    HomeCardPc("Artistas afiliados", "Artista afiliado a Aural") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(artists, key = { it.id.ifBlank { it.name } }) { a ->
                Column(Modifier.width(170.dp).clickable {
                        onOpenDetail(PcDetail(
                            title = a.name,
                            subtitle = listOf(a.genre, a.place).filter { it.isNotBlank() }.joinToString(" · "),
                            coverUrl = a.photo, info = a.bio,
                            badge = "Artista afiliado a Aural",
                            kind = PcDetailKind.AFFILIATE,
                            tracks = a.songs.map { OnlineTrack(it.second, it.first, a.name, it.third) },
                            followName = a.name
                        ))
                    }) {
                    CoverArt(bitmap = rememberUrlImage(a.photo), modifier = Modifier.size(170.dp), cornerRadius = 16.dp, showBorder = false)
                    Spacer(Modifier.height(8.dp)); Text(a.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(listOf(a.genre, a.place).filter { it.isNotBlank() }.joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun DescubreOnlinePc(state: PlaybackState, actions: PlayerActions, stats: HomeStats?, onOpenDetail: (PcDetail) -> Unit = {}) {
    val seeds = (parseFollowedPc(state.followedArtistsEncoded) + stats?.topArtists.orEmpty().map { it.name }).distinct().take(3)
    val artists = HomeMemoryPc.descubre
    val seedsKey = seeds.joinToString("|")
    LaunchedEffect(seedsKey) {
        if (seeds.isEmpty()) return@LaunchedEffect
        if (HomeMemoryPc.descubreKey == seedsKey && !HomeMemoryPc.stale(HomeMemoryPc.descubreAt)) {
            return@LaunchedEffect
        }
        // Solo metadatos/portadas de resultados; canciones al tocar artista.
        val fresh = withContext(ioDispatcher) {
            seeds.flatMap { seed -> runCatching { actions.searchYouTube("$seed artistas similares") }.getOrNull().orEmpty() }
                .distinctBy { it.uploader.lowercase() }.filter { a -> seeds.none { it.equals(a.uploader, true) } }.take(12)
        }
        if (fresh.isNotEmpty()) {
            HomeMemoryPc.descubre = fresh
            HomeMemoryPc.descubreKey = seedsKey
            HomeMemoryPc.descubreAt = TimeSource.Monotonic.markNow()
        }
    }
    if (artists.isEmpty()) return
    HomeCardPc("Descubre artistas", if (seeds.isNotEmpty()) "Porque sigues/escuchas a ${seeds.first()}" else null) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(artists, key = { it.videoId }) { a ->
                Column(Modifier.width(130.dp).clickable {
                        onOpenDetail(PcDetail(
                            title = a.uploader, subtitle = "Artista",
                            coverUrl = a.thumbnailUrl, kind = PcDetailKind.ARTIST,
                            query = "${a.uploader} canciones", followName = a.uploader
                        ))
                    }, horizontalAlignment = Alignment.CenterHorizontally) {
                    CoverArt(bitmap = rememberUrlImage(a.thumbnailUrl), modifier = Modifier.size(110.dp).clip(CircleShape), cornerRadius = 55.dp, showBorder = false)
                    Spacer(Modifier.height(8.dp)); Text(a.uploader, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun RadioHomePc(onOpenRadio: () -> Unit) {
    HomeCardPc("Radio Aural", "En vivo, con chat") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onOpenRadio, modifier = Modifier.weight(1f)) { Text("CUBA") }
            OutlinedButton(onClick = onOpenRadio, modifier = Modifier.weight(1f)) { Text("INTERNACIONAL") }
        }
    }
}

@Composable
fun EmisorasHomePc(actions: PlayerActions, onSeeAll: () -> Unit, onOpenDetail: (PcDetail) -> Unit = {}) {
    val stations = HomeMemoryPc.stations
    LaunchedEffect(Unit) {
        if (!HomeMemoryPc.stale(HomeMemoryPc.stationsAt)) return@LaunchedEffect
        val fresh = withContext(ioDispatcher) { runCatching {
            val text = createHttpClient().get("https://de1.api.radio-browser.info/json/stations/search?limit=10&hidebroken=true&order=clickcount&reverse=true&countrycode=CU").bodyAsText()
            ((jsonHomePc.parseToJsonElement(text) as? JsonArray).orEmpty()).mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                val url = o.s("url_resolved").ifBlank { o.s("url") }
                if (url.isBlank() || o.s("name").isBlank()) null else Triple(o.s("name"), url, o.s("favicon").ifBlank { "" })
            }
        }.getOrNull().orEmpty() }
        if (fresh.isNotEmpty()) {
            HomeMemoryPc.stations = fresh
            HomeMemoryPc.stationsAt = TimeSource.Monotonic.markNow()
        }
    }
    if (stations.isEmpty()) return
    HomeCardPc("Emisoras para ti") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(stations, key = { it.second }) { st ->
                Column(Modifier.width(140.dp).clickable {
                    onOpenDetail(PcDetail(
                        title = st.first, subtitle = "Emisora",
                        coverUrl = st.third.ifBlank { null },
                        kind = PcDetailKind.STATION, streamUrl = st.second
                    ))
                }) {
                    CoverArt(bitmap = rememberUrlImage(st.third.ifBlank { null }), modifier = Modifier.size(110.dp), cornerRadius = 16.dp, showBorder = false)
                    Spacer(Modifier.height(6.dp)); Text(st.first, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                    Text("EN VIVO", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        TextButton(onClick = onSeeAll) { Text("Ver todas") }
    }
}

@Composable
fun PodcastsHomePc(actions: PlayerActions, onSeeAll: () -> Unit, onNotice: (String) -> Unit, onOpenDetail: (PcDetail) -> Unit = {}) {
    val pods = HomeMemoryPc.pods
    LaunchedEffect(Unit) {
        if (!HomeMemoryPc.stale(HomeMemoryPc.podsAt)) return@LaunchedEffect
        val fresh = withContext(ioDispatcher) { runCatching {
            val text = createHttpClient().get("https://itunes.apple.com/search?media=podcast&limit=10&term=podcast").bodyAsText()
            val root = jsonHomePc.parseToJsonElement(text) as? JsonObject
            ((root?.get("results") as? JsonArray).orEmpty()).mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                if (o.s("feedUrl").isBlank()) null else Triple(o.s("collectionName"), o.s("feedUrl"), o.s("artworkUrl100").ifBlank { null })
            }
        }.getOrNull().orEmpty() }
        if (fresh.isNotEmpty()) {
            HomeMemoryPc.pods = fresh
            HomeMemoryPc.podsAt = TimeSource.Monotonic.markNow()
        }
    }
    if (pods.isEmpty()) return
    HomeCardPc("Podcasts", "Episodio más reciente al tocar") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(pods, key = { it.second }) { pod ->
                Column(Modifier.width(140.dp).clickable {
                    onOpenDetail(PcDetail(
                        title = pod.first, subtitle = "Podcast",
                        coverUrl = pod.third, kind = PcDetailKind.PODCAST,
                        feedUrl = pod.second
                    ))
                }) {
                    CoverArt(bitmap = rememberUrlImage(pod.third), modifier = Modifier.size(110.dp), cornerRadius = 16.dp, showBorder = false)
                    Spacer(Modifier.height(6.dp)); Text(pod.first, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        TextButton(onClick = onSeeAll) { Text("Ver todos") }
    }
}

@Composable
fun TendenciasPublicasPc(actions: PlayerActions, onOpenDetail: (PcDetail) -> Unit = {}, fallback: @Composable () -> Unit) {
    val summary = HomeMemoryPc.tendencias
    val loaded = HomeMemoryPc.tendenciasAt != null
    LaunchedEffect(Unit) {
        if (!HomeMemoryPc.stale(HomeMemoryPc.tendenciasAt)) return@LaunchedEffect
        val fresh = withContext(ioDispatcher) { runCatching {
            loadAnonymousStatsSummaryCached(loadCache = { null }, saveCache = { _, _ -> })
        }.getOrNull() }
        if (fresh != null && !fresh.isEmpty) HomeMemoryPc.tendencias = fresh
        HomeMemoryPc.tendenciasAt = TimeSource.Monotonic.markNow()
    }
    if (!loaded) return
    if (summary == null || summary!!.isEmpty) { fallback(); return }
    HomeCardPc("Tendencias en AuralPlayer", "Lo más escuchado por la comunidad") {
        summary!!.topArtists.take(5).forEachIndexed { i, a ->
            Row(Modifier.fillMaxWidth().clickable {
                onOpenDetail(PcDetail(title = a.name, subtitle = "Artista · Tendencias en AuralPlayer",
                    kind = PcDetailKind.ARTIST, query = "${a.name} canciones", followName = a.name))
            }.padding(vertical = 7.dp)) {
                Text("${i + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(32.dp))
                Text(a.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${a.votes}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        summary!!.topSongs.take(5).forEach { s ->
            Row(Modifier.fillMaxWidth().clickable {
                onOpenDetail(PcDetail(title = s.title, subtitle = s.artist,
                    query = "${s.artist} ${s.title}"))
            }.padding(vertical = 7.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(s.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("${s.votes}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun CartaAuriPc() {
    val today = remember { SystemDates.today() }
    if (!(today.month == 12 && today.day in 20..26)) return
    var open by remember { mutableStateOf(false) }
    HomeCardPc("💌 Auri Noel te envió una carta", "Ábrela para ver qué te ha traído") {
        Button(onClick = { open = true }) { Text("Abrir carta") }
    }
    if (open) AlertDialog(onDismissRequest = { open = false }, title = { Text("Querido(a): Amigo(a)") },
        text = { Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AurelioPc(Modifier.size(180.dp), AuriPosePc.NAVIDAD)
            Spacer(Modifier.height(12.dp))
            Text("Gracias por escuchar conmigo este año. Mi regalo para ti: que nunca te falte una canción para cada momento. 🎧")
            Spacer(Modifier.height(8.dp)); Text("Te quiere: Auri", fontWeight = FontWeight.Bold)
        } }, confirmButton = { TextButton(onClick = { open = false }) { Text("Cerrar") } })
}
