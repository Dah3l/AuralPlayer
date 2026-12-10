// Registro de escucha para Estadísticas (antes "Tu Top 10"):
// segundos y reproducciones por canción y día, guardados en un JSON
// en filesDir. Detalle canción×día podado a 90 días; agregados
// diarios y totales históricos por canción se conservan siempre
// (pesan KB, sin historial de eventos infinito). Nunca lanza: si
// algo falla, el registro se pierde en silencio, jamás rompe la
// reproducción. El formato es IDÉNTICO al de shared/PC.
package com.aural.player.data

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import com.aural.player.shared.DayActivity
import com.aural.player.shared.ListeningStats
import com.aural.player.shared.StatRow
import com.aural.player.shared.StatsPeriod

/** Una canción dentro del resumen semanal, ordenada por tiempo escuchado. */
data class WeekSongStat(
    val songId: Long,
    val title: String,
    val artist: String,
    val seconds: Long
)

/** Una canción del Top 10, ordenada por tiempo total escuchado. */
data class TopSong(
    val songId: Long,
    val title: String,
    val artist: String,
    val seconds: Long
)

/** Un artista entre los más escuchados (para "Tus artistas favoritos" del Inicio). */
data class TopArtist(
    val name: String,
    /** Segundos escuchados en total (ventana: últimos 30 días). */
    val seconds: Long,
    /** Canciones distintas de ese artista que sonaron. */
    val songCount: Int,
    /** La canción más escuchada de ese artista (para enseñar su portada). */
    val topSongId: Long? = null,
    /** Su escucha manda en línea: tocarlo abre su sección online. */
    val online: Boolean = false
)

/** Una canción escuchada hace poco (para "Escuchadas recientemente" del Inicio). */
data class RecentSong(
    val songId: Long,
    val title: String,
    val artist: String
)

/** Resumen de los últimos 7 días (incluido hoy). */
data class WeekStats(
    val totalSeconds: Long = 0L,
    val distinctSongs: Int = 0,
    val topSongs: List<WeekSongStat> = emptyList()
)

/** Racha de escucha derivada del historial de días. */
data class StreakInfo(
    val currentStreak: Int = 0,
    val listenedToday: Boolean = false,
    val daysSinceLastListen: Int = -1,
    val todayKey: String = "",
    val yesterdayKey: String = "",
    /** Últimos 7 días (del más viejo a hoy): ¿escuchó ese día? */
    val last7Days: List<Boolean> = emptyList()
)

class PlayHistoryStore(private val context: Context) {

    private val mutex = Mutex()

    private fun file(): File = File(context.filesDir, "play_history.json")

    private fun dayKey(date: Date): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    private fun lastDayKeys(count: Int): List<String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        return (0 until count).map {
            val key = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, -1)
            key
        }
    }

    private fun readRoot(): JSONObject {
        val f = file()
        if (!f.exists()) return JSONObject()
        return try {
            JSONObject(f.readText())
        } catch (e: Exception) {
            JSONObject()
        }
    }

    /** Borra el detalle canción×día con más de 90 días (agregados y totales quedan). */
    private fun prune(root: JSONObject) {
        val days = root.optJSONObject("days") ?: return
        val keep = lastDayKeys(90).toSet()
        val keys = mutableListOf<String>()
        days.keys().forEach { keys.add(it) }
        keys.filter { it !in keep }.forEach { days.remove(it) }
    }

    /** Lee el JSON crudo del historial (para incluirlo en el respaldo). "" si no existe. */
    suspend fun readRawJson(): String {
        return try {
            mutex.withLock {
                val f = file()
                if (f.exists()) f.readText() else ""
            }
        } catch (e: Exception) {
            ""
        }
    }

    /** Escribe el JSON crudo del historial (al importar un respaldo remapeado). */
    suspend fun writeRawJson(json: String) {
        try {
            mutex.withLock { file().writeText(json) }
        } catch (e: Exception) {
            // El historial nunca debe romper la importación
        }
    }

    // ---- Formato v2 (Estadísticas), idéntico al de shared/PC ----
    // Raíz: days (detalle canción×día, 90 días), daily (agregado por
    // día: segundos/plays/horas, siempre), totals (histórico por
    // canción, siempre), firstDay y v=2. La migración siembra daily y
    // totals desde los days viejos sin inventar plays ni horas.

    private fun hoursOf(obj: JSONObject?): LongArray {
        val out = LongArray(24)
        val arr = obj?.optJSONArray("hours") ?: return out
        for (i in 0 until minOf(24, arr.length())) out[i] = arr.optLong(i)
        return out
    }

    private fun hoursJson(hours: LongArray): JSONArray =
        JSONArray().also { arr -> hours.forEach { arr.put(it) } }

    private fun JSONObject.child(key: String): JSONObject =
        optJSONObject(key) ?: JSONObject().also { put(key, it) }

    private fun updateEntry(
        entry: JSONObject, title: String, artist: String,
        album: String, genre: String, addSeconds: Long, addPlays: Long,
        lastPlayedAt: Long
    ) {
        entry.put("seconds", entry.optLong("seconds") + addSeconds)
        entry.put("plays", entry.optLong("plays") + addPlays)
        if (title.isNotBlank()) entry.put("title", title)
        if (artist.isNotBlank()) entry.put("artist", artist)
        if (album.isNotBlank()) entry.put("album", album)
        if (genre.isNotBlank()) entry.put("genre", genre)
        entry.put(
            "lastPlayedAt",
            maxOf(entry.optLong("lastPlayedAt"), lastPlayedAt)
        )
    }

    /** Siembra daily/totals/firstDay desde days si el archivo es v1. */
    private fun ensureV2(root: JSONObject): JSONObject {
        if (root.optLong("v") >= 2L) return root
        val days = root.optJSONObject("days")
        val daily = JSONObject()
        val totals = JSONObject()
        var first: String? = null
        if (days != null) {
            val dayKeys = days.keys()
            while (dayKeys.hasNext()) {
                val dateKey = dayKeys.next()
                if (first == null || dateKey < first) first = dateKey
                val day = days.optJSONObject(dateKey) ?: continue
                daily.put(dateKey, JSONObject()
                    .put("seconds", day.optLong("seconds"))
                    .put("plays", day.optLong("plays"))
                    .put("hours", hoursJson(hoursOf(day))))
                val songs = day.optJSONObject("songs") ?: continue
                val songKeys = songs.keys()
                while (songKeys.hasNext()) {
                    val idStr = songKeys.next()
                    val e = songs.optJSONObject(idStr) ?: continue
                    updateEntry(
                        totals.child(idStr), e.optString("title"),
                        e.optString("artist"), e.optString("album"),
                        e.optString("genre"), e.optLong("seconds"),
                        e.optLong("plays"), e.optLong("lastPlayedAt")
                    )
                }
            }
        }
        root.put("v", 2)
        root.put("daily", daily)
        root.put("totals", totals)
        if (first != null && root.optString("firstDay").isBlank()) {
            root.put("firstDay", first)
        }
        return root
    }

    /**
     * Suma una escucha al día actual: segundos, plays (1 al superar
     * ~30 s de una reproducción, lo decide quien reproduce), álbum,
     * género y cubeta horaria de los segundos.
     */
    suspend fun record(
        songId: Long, title: String, artist: String, seconds: Long,
        album: String = "", genre: String = "", plays: Long = 0L,
        hour: Int? = null
    ) {
        if (seconds <= 0 && plays <= 0) return
        try {
            mutex.withLock {
                val root = ensureV2(readRoot())
                val today = dayKey(Date())
                val now = System.currentTimeMillis()
                val key = songId.toString()
                val day = root.child("days").child(today)
                day.put("seconds", day.optLong("seconds") + seconds)
                day.put("plays", day.optLong("plays") + plays)
                updateEntry(
                    day.child("songs").child(key), title, artist,
                    album, genre, seconds, plays, now
                )
                val agg = root.child("daily").child(today)
                agg.put("seconds", agg.optLong("seconds") + seconds)
                agg.put("plays", agg.optLong("plays") + plays)
                val hours = hoursOf(agg)
                if (seconds > 0) {
                    val h = hour ?: Calendar.getInstance()
                        .get(Calendar.HOUR_OF_DAY)
                    hours[h.coerceIn(0, 23)] += seconds
                }
                agg.put("hours", hoursJson(hours))
                updateEntry(
                    root.child("totals").child(key), title, artist,
                    album, genre, seconds, plays, now
                )
                if (root.optString("firstDay").isBlank()) {
                    root.put("firstDay", today)
                }
                prune(root)
                file().writeText(root.toString())
            }
        } catch (e: Exception) {
            // El registro nunca debe romper la reproducción
        }
    }

    /**
     * Fusiona el historial de [oldId] en [newId] (online descargada:
     * una sola identidad, sin duplicar) en detalle y totales.
     */
    suspend fun migrateIdentity(oldId: Long, newId: Long) {
        if (oldId == newId) return
        try {
            mutex.withLock {
                val root = ensureV2(readRoot())
                val oldKey = oldId.toString()
                val newKey = newId.toString()
                fun merged(songs: JSONObject) {
                    val old = songs.optJSONObject(oldKey) ?: return
                    updateEntry(
                        songs.child(newKey), old.optString("title"),
                        old.optString("artist"), old.optString("album"),
                        old.optString("genre"), old.optLong("seconds"),
                        old.optLong("plays"), old.optLong("lastPlayedAt")
                    )
                    songs.remove(oldKey)
                }
                root.optJSONObject("days")?.let { days ->
                    val keys = days.keys()
                    while (keys.hasNext()) {
                        days.optJSONObject(keys.next())
                            ?.optJSONObject("songs")?.let { merged(it) }
                    }
                }
                root.optJSONObject("totals")?.let { merged(it) }
                file().writeText(root.toString())
            }
        } catch (e: Exception) {
            // El registro nunca debe romper la descarga
        }
    }

    private data class StatEntry(
        val id: Long, val title: String, val artist: String,
        val album: String, val genre: String,
        val seconds: Long, val plays: Long, val lastPlayedAt: Long
    )

    private fun entryOf(id: Long, e: JSONObject) = StatEntry(
        id, e.optString("title"), e.optString("artist"),
        e.optString("album"), e.optString("genre"),
        e.optLong("seconds"), e.optLong("plays"),
        e.optLong("lastPlayedAt")
    )

    /** Estadísticas del periodo, agregadas una sola vez al leer. */
    suspend fun getStatistics(period: StatsPeriod): ListeningStats {
        return withContext(Dispatchers.IO) {
            try {
                mutex.withLock {
                    val raw = readRoot()
                    val root = ensureV2(raw)
                    if (raw.optLong("v") < 2L) {
                        file().writeText(root.toString())
                    }
                    val daily = root.optJSONObject("daily") ?: JSONObject()
                    val window = period.days?.let { lastDayKeys(it).toSet() }
                    val byId = mutableMapOf<Long, StatEntry>()
                    if (window != null) {
                        val days = root.optJSONObject("days") ?: JSONObject()
                        for (dateKey in window) {
                            val songs = days.optJSONObject(dateKey)
                                ?.optJSONObject("songs") ?: continue
                            val keys = songs.keys()
                            while (keys.hasNext()) {
                                val idStr = keys.next()
                                val id = idStr.toLongOrNull() ?: continue
                                val e = songs.optJSONObject(idStr) ?: continue
                                val cur = entryOf(id, e)
                                val prev = byId[id]
                                byId[id] = if (prev == null) cur else cur.copy(
                                    seconds = prev.seconds + cur.seconds,
                                    plays = prev.plays + cur.plays,
                                    lastPlayedAt = maxOf(
                                        prev.lastPlayedAt, cur.lastPlayedAt
                                    )
                                )
                            }
                        }
                    } else {
                        val totals = root.optJSONObject("totals") ?: JSONObject()
                        val keys = totals.keys()
                        while (keys.hasNext()) {
                            val idStr = keys.next()
                            val id = idStr.toLongOrNull() ?: continue
                            val e = totals.optJSONObject(idStr) ?: continue
                            byId[id] = entryOf(id, e)
                        }
                    }
                    val entries = byId.values
                        .filter { it.seconds > 0 || it.plays > 0 }
                    val graphKeys = if (window != null) {
                        lastDayKeys(period.days!!).reversed()
                    } else {
                        val keys = mutableListOf<String>()
                        val itKeys = daily.keys()
                        while (itKeys.hasNext()) keys.add(itKeys.next())
                        keys.sorted()
                    }
                    val graph = graphKeys.map { dateKey ->
                        val agg = daily.optJSONObject(dateKey)
                        DayActivity(
                            dateKey, agg?.optLong("seconds") ?: 0L,
                            agg?.optLong("plays") ?: 0L
                        )
                    }
                    val hours = LongArray(24)
                    for (dateKey in graphKeys) {
                        val h = hoursOf(daily.optJSONObject(dateKey))
                        for (i in 0..23) hours[i] += h[i]
                    }
                    val peak = hours.indices.maxByOrNull { hours[it] }
                        ?.takeIf { hours[it] > 0 }
                    fun rows(
                        grouped: Map<String, List<StatEntry>>,
                        subtitle: (List<StatEntry>) -> String
                    ): List<StatRow> = grouped.entries.map { (name, list) ->
                        StatRow(
                            title = name,
                            subtitle = subtitle(list),
                            seconds = list.sumOf { it.seconds },
                            plays = list.sumOf { it.plays },
                            topSongId = list.maxByOrNull { it.seconds }?.id
                        )
                    }.sortedWith(
                        compareByDescending<StatRow> { it.seconds }
                            .thenByDescending { it.plays }
                    ).take(10)
                    ListeningStats(
                        period = period,
                        totalSeconds = entries.sumOf { it.seconds },
                        totalPlays = entries.sumOf { it.plays },
                        peakHour = peak,
                        distinctSongs = entries.size,
                        distinctArtists = entries.map { it.artist }
                            .filter {
                                it.isNotBlank() && it != "Artista misterioso"
                            }
                            .distinct().size,
                        daily = graph,
                        topSongs = entries.sortedWith(
                            compareByDescending<StatEntry> { it.seconds }
                                .thenByDescending { it.plays }
                        ).take(10).map {
                            StatRow(it.id, it.title, it.artist, it.seconds,
                                it.plays, it.id)
                        },
                        topArtists = rows(
                            entries.filter {
                                it.artist.isNotBlank() &&
                                    it.artist != "Artista misterioso"
                            }.groupBy { it.artist }
                        ) { list -> "${list.size} canciones" },
                        topAlbums = rows(
                            entries.filter { it.album.isNotBlank() }
                                .groupBy { it.album }
                        ) { list ->
                            list.maxByOrNull { it.seconds }?.artist ?: ""
                        },
                        genres = rows(
                            entries.groupBy {
                                it.genre.ifBlank { "Sin género" }
                            }
                        ) { list -> "${list.size} canciones" },
                        recent = entries
                            .sortedByDescending { it.lastPlayedAt }
                            .take(10).map {
                                StatRow(it.id, it.title, it.artist,
                                    it.seconds, it.plays, it.id)
                            },
                        dataSince = root.optString("firstDay")
                            .ifBlank { null }
                    )
                }
            } catch (e: Exception) {
                ListeningStats(period = period)
            }
        }
    }

    /** Marca hoy como día escuchado al comenzar a sonar. */
    suspend fun markDayStarted() {
        try {
            mutex.withLock {
                val root = ensureV2(readRoot())
                val days = root.optJSONObject("days")
                    ?: JSONObject().also { root.put("days", it) }
                val today = dayKey(Date())
                if (days.optJSONObject(today) == null) {
                    days.put(today, JSONObject().put("seconds", 0L))
                    prune(root)
                    file().writeText(root.toString())
                }
            }
        } catch (e: Exception) {
            // El registro nunca debe romper la reproducción
        }
    }

    /** Último instante de escucha registrado (0 si nunca). */
    suspend fun lastListenMs(): Long {
        return withContext(Dispatchers.IO) {
            try {
                mutex.withLock {
                    val days = readRoot().optJSONObject("days")
                        ?: return@withContext 0L
                    var last = 0L
                    val dayKeys = days.keys()
                    while (dayKeys.hasNext()) {
                        val songs = days.optJSONObject(dayKeys.next())
                            ?.optJSONObject("songs") ?: continue
                        val songKeys = songs.keys()
                        while (songKeys.hasNext()) {
                            val played = songs
                                .optJSONObject(songKeys.next())
                                ?.optLong("lastPlayedAt") ?: 0L
                            if (played > last) last = played
                        }
                    }
                    last
                }
            } catch (e: Exception) {
                0L
            }
        }
    }

    /** Racha: días consecutivos con escucha hasta hoy (o ayer). */
    suspend fun getStreakInfo(): StreakInfo {
        return withContext(Dispatchers.IO) {
            try {
                mutex.withLock {
                    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val cal = Calendar.getInstance()
                    val todayKey = fmt.format(cal.time)
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                    val yesterdayKey = fmt.format(cal.time)
                    val days = readRoot().optJSONObject("days")
                    val listened = mutableSetOf<String>()
                    if (days != null) {
                        val keys = days.keys()
                        while (keys.hasNext()) listened += keys.next()
                    }
                    val listenedToday = todayKey in listened
                    var streak = 0
                    val cursor = Calendar.getInstance()
                    if (!listenedToday) {
                        cursor.add(Calendar.DAY_OF_YEAR, -1)
                    }
                    while (fmt.format(cursor.time) in listened) {
                        streak++
                        cursor.add(Calendar.DAY_OF_YEAR, -1)
                    }
                    val lastDay = listened.filter { it <= todayKey }
                        .maxOrNull()
                    val daysSince = if (lastDay == null) {
                        -1
                    } else {
                        val last = fmt.parse(lastDay)
                        val today = fmt.parse(todayKey)
                        if (last == null || today == null) {
                            -1
                        } else {
                            ((today.time - last.time) /
                                86_400_000L).toInt()
                        }
                    }
                    val weekCursor = Calendar.getInstance()
                    weekCursor.add(Calendar.DAY_OF_YEAR, -6)
                    val last7 = (0 until 7).map {
                        val heard = fmt.format(weekCursor.time) in listened
                        weekCursor.add(Calendar.DAY_OF_YEAR, 1)
                        heard
                    }
                    StreakInfo(
                        currentStreak = streak,
                        listenedToday = listenedToday,
                        daysSinceLastListen = daysSince,
                        todayKey = todayKey,
                        yesterdayKey = yesterdayKey,
                        last7Days = last7
                    )
                }
            } catch (e: Exception) {
                StreakInfo()
            }
        }
    }

    /** Las canciones más escuchadas de todo el historial guardado (máx. 30 días). */
    suspend fun getTopSongs(limit: Int = 10): List<TopSong> {
        // Lectura + parseo en IO: antes corría en el hilo principal al
        // abrir "Tu Top 10".
        return withContext(Dispatchers.IO) {
            try {
                mutex.withLock {
                    val root = readRoot()
                    val days = root.optJSONObject("days")
                        ?: return@withContext emptyList()
                val agg = mutableMapOf<Long, TopSong>()
                val window = lastDayKeys(30).toSet()
                days.keys().forEach { dayKey ->
                    if (dayKey !in window) return@forEach
                    val day = days.optJSONObject(dayKey) ?: return@forEach
                    val songs = day.optJSONObject("songs") ?: return@forEach
                    songs.keys().forEach { idStr ->
                        val id = idStr.toLongOrNull() ?: return@forEach
                        val e = songs.optJSONObject(idStr) ?: return@forEach
                        val prev = agg[id]
                        agg[id] = TopSong(
                            songId = id,
                            title = e.optString("title"),
                            artist = e.optString("artist"),
                            seconds = (prev?.seconds ?: 0L) + e.optLong("seconds")
                        )
                    }
                }
                agg.values.sortedByDescending { it.seconds }.take(limit)
            }
        } catch (e: Exception) {
            emptyList()
        }
        }
    }

    /** Los artistas más escuchados: mismo historial que el Top 10, agrupado por artista. */
    suspend fun getTopArtists(limit: Int = 5): List<TopArtist> {
        return withContext(Dispatchers.IO) {
            try {
                mutex.withLock {
                    val root = readRoot()
                    val days = root.optJSONObject("days")
                        ?: return@withContext emptyList()
                    val secondsByArtist = mutableMapOf<String, Long>()
                    val songsByArtist = mutableMapOf<String, MutableSet<Long>>()
                    val secondsBySong = mutableMapOf<Long, Long>()
                    val window = lastDayKeys(30).toSet()
                    days.keys().forEach { dayKey ->
                        if (dayKey !in window) return@forEach
                        val day = days.optJSONObject(dayKey) ?: return@forEach
                        val songs = day.optJSONObject("songs") ?: return@forEach
                        songs.keys().forEach { idStr ->
                            val id = idStr.toLongOrNull() ?: return@forEach
                            val e = songs.optJSONObject(idStr) ?: return@forEach
                            // Sin artista real no hay artista favorito.
                            val artist = e.optString("artist")
                            if (artist.isBlank() || artist == "Artista misterioso") return@forEach
                            val secs = e.optLong("seconds")
                            secondsByArtist[artist] =
                                (secondsByArtist[artist] ?: 0L) + secs
                            secondsBySong[id] = (secondsBySong[id] ?: 0L) + secs
                            songsByArtist.getOrPut(artist) { mutableSetOf() }.add(id)
                        }
                    }
                    secondsByArtist.entries
                        .sortedByDescending { it.value }
                        .take(limit)
                        .map { (name, seconds) ->
                            TopArtist(
                                name = name,
                                seconds = seconds,
                                songCount = songsByArtist[name]?.size ?: 0,
                                topSongId = songsByArtist[name]
                                    ?.maxByOrNull { secondsBySong[it] ?: 0L },
                                online = (songsByArtist[name]
                                    ?.maxByOrNull { secondsBySong[it] ?: 0L }
                                    ?: 0L) < 0L
                            )
                        }
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    /**
     * Las últimas canciones que sonaron, en orden de recencia. Cada
     * canción guarda su última reproducción (lastPlayedAt); las que aún
     * no lo tienen (historial viejo) quedan al final.
     */
    suspend fun getRecentSongs(limit: Int = 10): List<RecentSong> {
        return withContext(Dispatchers.IO) {
            try {
                mutex.withLock {
                    val root = readRoot()
                    val days = root.optJSONObject("days")
                        ?: return@withContext emptyList()
                    val latest = mutableMapOf<Long, RecentSong>()
                    val playedAt = mutableMapOf<Long, Long>()
                    days.keys().forEach { dayKey ->
                        val day = days.optJSONObject(dayKey) ?: return@forEach
                        val songs = day.optJSONObject("songs") ?: return@forEach
                        songs.keys().forEach { idStr ->
                            val id = idStr.toLongOrNull() ?: return@forEach
                            val e = songs.optJSONObject(idStr) ?: return@forEach
                            val at = e.optLong("lastPlayedAt", 0L)
                            if (at > (playedAt[id] ?: 0L)) {
                                playedAt[id] = at
                                latest[id] = RecentSong(
                                    songId = id,
                                    title = e.optString("title"),
                                    artist = e.optString("artist")
                                )
                            }
                        }
                    }
                    latest.values
                        .sortedByDescending { playedAt[it.songId] ?: 0L }
                        .take(limit)
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    /** Estadísticas de los últimos 7 días (incluido hoy). */
    suspend fun getWeekStats(): WeekStats {
        return withContext(Dispatchers.IO) {
            try {
                mutex.withLock {
                    val root = readRoot()
                    val days = root.optJSONObject("days")
                        ?: return@withContext WeekStats()
                var total = 0L
                val agg = mutableMapOf<Long, WeekSongStat>()
                for (key in lastDayKeys(7)) {
                    val day = days.optJSONObject(key) ?: continue
                    total += day.optLong("seconds")
                    val songs = day.optJSONObject("songs") ?: continue
                    songs.keys().forEach { idStr ->
                        val id = idStr.toLongOrNull() ?: return@forEach
                        val e = songs.optJSONObject(idStr) ?: return@forEach
                        val prev = agg[id]
                        agg[id] = WeekSongStat(
                            songId = id,
                            title = e.optString("title"),
                            artist = e.optString("artist"),
                            seconds = (prev?.seconds ?: 0L) + e.optLong("seconds")
                        )
                    }
                }
                WeekStats(
                    totalSeconds = total,
                    distinctSongs = agg.size,
                    topSongs = agg.values.sortedByDescending { it.seconds }.take(10)
                )
            }
        } catch (e: Exception) {
            WeekStats()
        }
        }
    }
}
