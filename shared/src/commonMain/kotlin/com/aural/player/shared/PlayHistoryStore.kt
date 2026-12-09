// Registro de escucha para "Tu Top 10": segundos escuchados por
// canción y día, guardados en un JSON en la carpeta de datos de la
// plataforma. Agregado por día (sin historial infinito) y podado a
// 30 días. Nunca lanza: si algo falla, el registro se pierde en
// silencio, jamás rompe la reproducción.
// El formato del archivo es IDÉNTICO al de Android, así que un
// historial guardado por la app se lee igual aquí y viceversa.
package com.aural.player.shared

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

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

/** Un artista entre los más escuchados (para "Tus artistas favoritos"). */
data class TopArtist(
    val name: String,
    val seconds: Long,
    val songCount: Int,
    val topSongId: Long? = null
)

/** Una canción escuchada hace poco (para "Escuchadas recientemente"). */
data class RecentSong(
    val songId: Long,
    val title: String,
    val artist: String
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

/** Todo lo que pinta la pestaña Inicio de PC, de una sola lectura. */
data class HomeStats(
    val week: WeekStats = WeekStats(),
    val streakCurrent: Int = 0,
    val streakRecord: Int = 0,
    val listenedToday: Boolean = false,
    val last7Days: List<Boolean> = emptyList(),
    val topArtists: List<TopArtist> = emptyList(),
    val recentSongs: List<RecentSong> = emptyList()
)

/** Resumen de los últimos 7 días (incluido hoy). */
data class WeekStats(
    val totalSeconds: Long = 0L,
    val distinctSongs: Int = 0,
    val topSongs: List<WeekSongStat> = emptyList()
)

class PlayHistoryStore(private val directory: String) {

    private val mutex = Mutex()
    private val json = Json {}

    private fun filePath(): String = "$directory/play_history.json"

    private fun lastDayKeys(count: Int): List<String> =
        (0 until count).map { SystemDates.keyDaysAgo(it) }

    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
    private fun JsonObject.long(key: String): Long =
        (this[key] as? JsonPrimitive)?.longOrNull ?: 0L

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull ?: ""

    private fun readRoot(): JsonObject {
        val text = LocalFiles.readText(filePath()) ?: return JsonObject(emptyMap())
        return try {
            json.parseToJsonElement(text).jsonObject
        } catch (e: Exception) {
            JsonObject(emptyMap())
        }
    }

    private fun writeRoot(root: JsonObject) {
        LocalFiles.mkdirs(directory)
        LocalFiles.writeText(filePath(), json.encodeToString(JsonObject.serializer(), root))
    }

    /** Borra los días con más de 30 días de antigüedad. */
    private fun prune(root: JsonObject): JsonObject {
        val days = root.obj("days") ?: return root
        val keep = lastDayKeys(30).toSet()
        val pruned = JsonObject(days.filterKeys { it in keep })
        return JsonObject(root + ("days" to pruned))
    }

    /** Lee el JSON crudo del historial (para incluirlo en el respaldo). "" si no existe. */
    suspend fun readRawJson(): String {
        return try {
            mutex.withLock { LocalFiles.readText(filePath()) ?: "" }
        } catch (e: Exception) {
            ""
        }
    }

    /** Escribe el JSON crudo del historial (al importar un respaldo remapeado). */
    suspend fun writeRawJson(raw: String) {
        try {
            mutex.withLock {
                LocalFiles.mkdirs(directory)
                LocalFiles.writeText(filePath(), raw)
            }
        } catch (e: Exception) {
            // El historial nunca debe romper la importación
        }
    }

    /** Suma segundos escuchados de una canción al día actual. */
    suspend fun record(songId: Long, title: String, artist: String, seconds: Long) {
        if (seconds <= 0) return
        try {
            mutex.withLock {
                val root = readRoot()
                val days = root.obj("days") ?: JsonObject(emptyMap())
                val today = SystemDates.keyDaysAgo(0)
                val day = days.obj(today) ?: JsonObject(emptyMap())
                val songs = day.obj("songs") ?: JsonObject(emptyMap())
                val key = songId.toString()
                val entry = songs.obj(key) ?: JsonObject(emptyMap())
                val newEntry = buildJsonObject {
                    put("seconds", entry.long("seconds") + seconds)
                    put("title", title)
                    put("artist", artist)
                    put("lastPlayedAt", SystemDates.nowEpochMillis())
                }
                val newSongs = JsonObject(songs + (key to newEntry))
                val newDay = JsonObject(
                    day + ("seconds" to JsonPrimitive(day.long("seconds") + seconds)) +
                            ("songs" to newSongs)
                )
                val newRoot = JsonObject(root + ("days" to JsonObject(days + (today to newDay))))
                writeRoot(prune(newRoot))
            }
        } catch (e: Exception) {
            // El registro nunca debe romper la reproducción
        }
    }

    /** Las canciones más escuchadas de todo el historial guardado (máx. 30 días). */
    suspend fun getTopSongs(limit: Int = 10): List<TopSong> {
        return try {
            mutex.withLock {
                val root = readRoot()
                val days = root.obj("days") ?: return emptyList()
                val agg = mutableMapOf<Long, TopSong>()
                for ((_, day) in days) {
                    val dayObj = day as? JsonObject ?: continue
                    val songs = dayObj.obj("songs") ?: continue
                    for ((idStr, element) in songs) {
                        val id = idStr.toLongOrNull() ?: continue
                        val e = element as? JsonObject ?: continue
                        val prev = agg[id]
                        agg[id] = TopSong(
                            songId = id,
                            title = e.str("title"),
                            artist = e.str("artist"),
                            seconds = (prev?.seconds ?: 0L) + e.long("seconds")
                        )
                    }
                }
                agg.values.sortedByDescending { it.seconds }.take(limit)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Estadísticas de los últimos 7 días (incluido hoy). */
    suspend fun getWeekStats(): WeekStats {
        return try {
            mutex.withLock {
                val root = readRoot()
                val days = root.obj("days") ?: return WeekStats()
                var total = 0L
                val agg = mutableMapOf<Long, WeekSongStat>()
                for (key in lastDayKeys(7)) {
                    val day = days.obj(key) ?: continue
                    total += day.long("seconds")
                    val songs = day.obj("songs") ?: continue
                    for ((idStr, element) in songs) {
                        val id = idStr.toLongOrNull() ?: continue
                        val e = element as? JsonObject ?: continue
                        val prev = agg[id]
                        agg[id] = WeekSongStat(
                            songId = id,
                            title = e.str("title"),
                            artist = e.str("artist"),
                            seconds = (prev?.seconds ?: 0L) + e.long("seconds")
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

    /** Marca hoy como día escuchado al comenzar a sonar (racha). */
    suspend fun markDayStarted() {
        try {
            mutex.withLock {
                val root = readRoot()
                val days = root.obj("days") ?: JsonObject(emptyMap())
                val today = SystemDates.keyDaysAgo(0)
                if (days.obj(today) == null) {
                    val newDay = buildJsonObject { put("seconds", 0L) }
                    val newRoot = JsonObject(
                        root + ("days" to JsonObject(days + (today to newDay)))
                    )
                    writeRoot(prune(newRoot))
                }
            }
        } catch (e: Exception) {
            // El registro nunca debe romper la reproducción
        }
    }

    private fun streakInfoFrom(days: JsonObject?): StreakInfo {
        val todayKey = SystemDates.keyDaysAgo(0)
        val yesterdayKey = SystemDates.keyDaysAgo(1)
        val listened = days?.keys ?: emptySet()
        val listenedToday = todayKey in listened
        var streak = 0
        var cursor = if (listenedToday) 0 else 1
        while (SystemDates.keyDaysAgo(cursor) in listened) {
            streak++
            cursor++
        }
        val lastDay = listened.filter { it <= todayKey }.maxOrNull()
        val daysSince = if (lastDay == null) {
            -1
        } else {
            (0..30).firstOrNull { SystemDates.keyDaysAgo(it) == lastDay } ?: -1
        }
        val last7 = (6 downTo 0).map { SystemDates.keyDaysAgo(it) in listened }
        return StreakInfo(
            currentStreak = streak,
            listenedToday = listenedToday,
            daysSinceLastListen = daysSince,
            todayKey = todayKey,
            yesterdayKey = yesterdayKey,
            last7Days = last7
        )
    }

    /** Racha: días consecutivos con escucha hasta hoy (o ayer). */
    suspend fun getStreakInfo(): StreakInfo {
        return try {
            mutex.withLock { streakInfoFrom(readRoot().obj("days")) }
        } catch (e: Exception) {
            StreakInfo()
        }
    }

    private fun topArtistsFrom(days: JsonObject?, limit: Int): List<TopArtist> {
        if (days == null) return emptyList()
        val secondsByArtist = mutableMapOf<String, Long>()
        val songsByArtist = mutableMapOf<String, MutableSet<Long>>()
        val secondsBySong = mutableMapOf<Long, Long>()
        for ((_, day) in days) {
            val songs = (day as? JsonObject)?.obj("songs") ?: continue
            for ((idStr, element) in songs) {
                val id = idStr.toLongOrNull() ?: continue
                val e = element as? JsonObject ?: continue
                val artist = e.str("artist")
                if (artist.isBlank() || artist == "Artista misterioso") continue
                val secs = e.long("seconds")
                secondsByArtist[artist] = (secondsByArtist[artist] ?: 0L) + secs
                secondsBySong[id] = (secondsBySong[id] ?: 0L) + secs
                songsByArtist.getOrPut(artist) { mutableSetOf() }.add(id)
            }
        }
        return secondsByArtist.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { (name, seconds) ->
                TopArtist(
                    name = name,
                    seconds = seconds,
                    songCount = songsByArtist[name]?.size ?: 0,
                    topSongId = songsByArtist[name]
                        ?.maxByOrNull { secondsBySong[it] ?: 0L }
                )
            }
    }

    /** Los artistas más escuchados (ventana: historial guardado, 30 días). */
    suspend fun getTopArtists(limit: Int = 5): List<TopArtist> {
        return try {
            mutex.withLock { topArtistsFrom(readRoot().obj("days"), limit) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun recentSongsFrom(days: JsonObject?, limit: Int): List<RecentSong> {
        if (days == null) return emptyList()
        val latest = mutableMapOf<Long, RecentSong>()
        val playedAt = mutableMapOf<Long, Long>()
        for ((_, day) in days) {
            val songs = (day as? JsonObject)?.obj("songs") ?: continue
            for ((idStr, element) in songs) {
                val id = idStr.toLongOrNull() ?: continue
                val e = element as? JsonObject ?: continue
                val at = e.long("lastPlayedAt")
                if (at > (playedAt[id] ?: 0L) || id !in latest) {
                    playedAt[id] = at
                    latest[id] = RecentSong(
                        songId = id,
                        title = e.str("title"),
                        artist = e.str("artist")
                    )
                }
            }
        }
        return latest.values
            .sortedByDescending { playedAt[it.songId] ?: 0L }
            .take(limit)
    }

    /** Las últimas canciones que sonaron, en orden de recencia. */
    suspend fun getRecentSongs(limit: Int = 10): List<RecentSong> {
        return try {
            mutex.withLock { recentSongsFrom(readRoot().obj("days"), limit) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun weekStatsFrom(days: JsonObject?): WeekStats {
        if (days == null) return WeekStats()
        var total = 0L
        val agg = mutableMapOf<Long, WeekSongStat>()
        for (key in lastDayKeys(7)) {
            val day = days.obj(key) ?: continue
            total += day.long("seconds")
            val songs = day.obj("songs") ?: continue
            for ((idStr, element) in songs) {
                val id = idStr.toLongOrNull() ?: continue
                val e = element as? JsonObject ?: continue
                val prev = agg[id]
                agg[id] = WeekSongStat(
                    songId = id,
                    title = e.str("title"),
                    artist = e.str("artist"),
                    seconds = (prev?.seconds ?: 0L) + e.long("seconds")
                )
            }
        }
        return WeekStats(
            totalSeconds = total,
            distinctSongs = agg.size,
            topSongs = agg.values.sortedByDescending { it.seconds }.take(10)
        )
    }

    /**
     * Resumen de Inicio en una lectura. La racha se cruza con el ancla
     * guardada en la raíz del mismo JSON (el historial poda a 30 días;
     * el ancla deja vivir rachas más largas y el récord persiste entre
     * sesiones), igual que el ancla de Android en su DataStore.
     */
    suspend fun loadHomeStats(): HomeStats {
        return try {
            mutex.withLock {
                val root = readRoot()
                val days = root.obj("days")
                val info = streakInfoFrom(days)
                val anchorDay = root.str("streakAnchorDay").ifBlank { null }
                val anchorValue = root.long("streakAnchorValue").toInt()
                val current = when {
                    info.listenedToday && anchorDay == info.todayKey -> anchorValue
                    info.listenedToday && anchorDay == info.yesterdayKey -> anchorValue + 1
                    info.listenedToday -> info.currentStreak
                    anchorDay == info.yesterdayKey -> anchorValue
                    else -> info.currentStreak
                }
                val record = maxOf(root.long("bestStreak").toInt(), current)
                if (info.listenedToday || record != root.long("bestStreak").toInt()) {
                    var newRoot = root + ("bestStreak" to JsonPrimitive(record))
                    if (info.listenedToday) {
                        newRoot = newRoot +
                            ("streakAnchorDay" to JsonPrimitive(info.todayKey)) +
                            ("streakAnchorValue" to JsonPrimitive(current))
                    }
                    writeRoot(JsonObject(newRoot))
                }
                HomeStats(
                    week = weekStatsFrom(days),
                    streakCurrent = current,
                    streakRecord = record,
                    listenedToday = info.listenedToday,
                    last7Days = info.last7Days,
                    topArtists = topArtistsFrom(days, 5),
                    recentSongs = recentSongsFrom(days, 10)
                )
            }
        } catch (e: Exception) {
            HomeStats()
        }
    }
}
