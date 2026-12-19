// Registro de escucha para Estadísticas (antes "Tu Top 10"):
// segundos por canción y día, guardados en un JSON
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
import com.aural.player.shared.StatMetadata
import com.aural.player.shared.StatRow
import com.aural.player.shared.StatsPeriod
import com.aural.player.shared.isPlaceholderAlbum
import com.aural.player.shared.isPlaceholderArtist
import com.aural.player.shared.isRadioOrPodcastHistoryId
import com.aural.player.shared.monthlyActivity
import com.aural.player.shared.splitArtistNames
import com.aural.player.shared.statNameKey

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

    /**
     * Quita radio/podcasts del historial de canciones (ids de su
     * rango propio, ver [isRadioOrPodcastHistoryId]): sus claves de
     * days[].songs y totals, y sus segundos de days[] y daily[]
     * (suelo 0, restando solo el detalle que consta; si el detalle
     * de un día ya se podó a los 90 días, su agregado se deja como
     * está antes que inventar una resta). El registro nuevo ya los
     * excluía desde la 1.5.0; esto limpia lo que entró en
     * 1.3.0-1.4.1 y la migración v2 copió. El día NUNCA se borra
     * aunque quede sin canciones: la racha cuenta todo lo
     * escuchado (un día de solo radio sigue contando) y vive de la
     * presencia del día en days. Las cubetas horarias no se tocan:
     * nacieron en v2, con el registro ya separado, así que la hora
     * pico ya era solo de canciones. Idempotente; true si cambió.
     */
    private fun removeNonSongs(root: JSONObject): Boolean {
        var changed = false
        val daily = root.optJSONObject("daily")
        root.optJSONObject("days")?.let { days ->
            val dayKeys = mutableListOf<String>()
            days.keys().forEach { dayKeys.add(it) }
            for (dateKey in dayKeys) {
                val day = days.optJSONObject(dateKey) ?: continue
                val songs = day.optJSONObject("songs") ?: continue
                val idKeys = mutableListOf<String>()
                songs.keys().forEach { idKeys.add(it) }
                var removedSeconds = 0L
                for (idStr in idKeys) {
                    val id = idStr.toLongOrNull() ?: continue
                    if (!isRadioOrPodcastHistoryId(id)) continue
                    removedSeconds += songs.optJSONObject(idStr)
                        ?.optLong("seconds") ?: 0L
                    songs.remove(idStr)
                    changed = true
                }
                if (removedSeconds != 0L) {
                    day.put(
                        "seconds",
                        (day.optLong("seconds") - removedSeconds)
                            .coerceAtLeast(0L)
                    )
                    daily?.optJSONObject(dateKey)?.let { agg ->
                        agg.put(
                            "seconds",
                            (agg.optLong("seconds") - removedSeconds)
                                .coerceAtLeast(0L)
                        )
                    }
                }
            }
        }
        root.optJSONObject("totals")?.let { totals ->
            val idKeys = mutableListOf<String>()
            totals.keys().forEach { idKeys.add(it) }
            for (idStr in idKeys) {
                val id = idStr.toLongOrNull() ?: continue
                if (isRadioOrPodcastHistoryId(id)) {
                    totals.remove(idStr)
                    changed = true
                }
            }
        }
        return changed
    }

    private fun readRoot(): JSONObject {
        val f = file()
        if (!f.exists()) return JSONObject()
        val root = try {
            JSONObject(f.readText())
        } catch (e: Exception) {
            return JSONObject()
        }
        // Punto único de lectura: todo lector (Estadísticas,
        // Inicio, Tu semana, recientes, compartir, racha) ve el
        // historial ya sin radio/podcasts, y la limpieza se guarda
        // una sola vez. Antes de ensureV2, así un archivo v1
        // siembra daily/totals ya limpios, y un respaldo viejo
        // restaurado se limpia en su primera lectura. La racha no
        // se entera: los días se conservan.
        if (removeNonSongs(root)) {
            try {
                f.writeText(root.toString())
            } catch (e: Exception) {
                // Si no se pudo guardar, esta lectura ya va limpia
                // y la próxima lo reintenta.
            }
        }
        return root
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
    // día: segundos/horas, siempre), totals (histórico por canción,
    // siempre), firstDay y v=2. La migración siembra daily y totals
    // desde los days viejos sin inventar horas. Campos viejos de
    // plays/género se ignoran y dejan de escribirse.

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
        album: String, addSeconds: Long,
        lastPlayedAt: Long
    ) {
        entry.put("seconds", entry.optLong("seconds") + addSeconds)
        entry.remove("plays")
        entry.remove("genre")
        if (title.isNotBlank()) entry.put("title", title)
        if (artist.isNotBlank()) entry.put("artist", artist)
        if (album.isNotBlank()) entry.put("album", album)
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
                    .put("hours", hoursJson(hoursOf(day))))
                val songs = day.optJSONObject("songs") ?: continue
                val songKeys = songs.keys()
                while (songKeys.hasNext()) {
                    val idStr = songKeys.next()
                    val e = songs.optJSONObject(idStr) ?: continue
                    updateEntry(
                        totals.child(idStr), e.optString("title"),
                        e.optString("artist"), e.optString("album"),
                        e.optLong("seconds"), e.optLong("lastPlayedAt")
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
     * Suma una escucha al día actual: segundos, álbum y cubeta
     * horaria de los segundos. Todo se mide por tiempo.
     */
    suspend fun record(
        songId: Long, title: String, artist: String, seconds: Long,
        album: String = "",
        hour: Int? = null
    ) {
        // Radio/podcasts nunca entran, aunque un llamador nuevo se
        // olvide de separar por tipo en el origen (el ticker ya lo
        // hace; esto es la red de seguridad). La racha se marca
        // aparte, al comenzar a sonar, y sí los cuenta.
        if (seconds <= 0 || isRadioOrPodcastHistoryId(songId)) return
        try {
            mutex.withLock {
                val root = ensureV2(readRoot())
                val today = dayKey(Date())
                val now = System.currentTimeMillis()
                val key = songId.toString()
                val day = root.child("days").child(today)
                day.put("seconds", day.optLong("seconds") + seconds)
                day.remove("plays")
                updateEntry(
                    day.child("songs").child(key), title, artist,
                    album, seconds, now
                )
                val agg = root.child("daily").child(today)
                agg.put("seconds", agg.optLong("seconds") + seconds)
                agg.remove("plays")
                val hours = hoursOf(agg)
                if (seconds > 0) {
                    val h = hour ?: Calendar.getInstance()
                        .get(Calendar.HOUR_OF_DAY)
                    hours[h.coerceIn(0, 23)] += seconds
                }
                agg.put("hours", hoursJson(hours))
                updateEntry(
                    root.child("totals").child(key), title, artist,
                    album, seconds, now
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
                        old.optLong("seconds"), old.optLong("lastPlayedAt")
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

    /**
     * Renombre de álbum (1.5.2): actualiza SOLO el nombre de álbum
     * del snapshot de esas canciones en totales y detalle por
     * día, para que una canción que después salga de la biblioteca
     * no resucite el nombre viejo en Estadísticas. No toca
     * segundos, agregados diarios, horas ni la racha. Para las
     * canciones presentes ya mandaba la biblioteca actual.
     */
    suspend fun renameAlbumInSnapshots(songIds: Collection<Long>, album: String) {
        if (songIds.isEmpty() || album.isBlank()) return
        try {
            mutex.withLock {
                val root = ensureV2(readRoot())
                val keys = songIds.map { it.toString() }
                fun patch(songs: JSONObject?) {
                    if (songs == null) return
                    for (key in keys) {
                        songs.optJSONObject(key)?.put("album", album)
                    }
                }
                patch(root.optJSONObject("totals"))
                root.optJSONObject("days")?.let { days ->
                    val dayKeys = days.keys()
                    while (dayKeys.hasNext()) {
                        patch(
                            days.optJSONObject(dayKeys.next())
                                ?.optJSONObject("songs")
                        )
                    }
                }
                file().writeText(root.toString())
            }
        } catch (e: Exception) {
            // El registro nunca debe romper un renombre
        }
    }

    /** Igual que el álbum: la escucha sigue al artista
     *  renombrado en los snapshots, sin tocar segundos. */
    suspend fun renameArtistInSnapshots(
        songIds: Collection<Long>, artist: String
    ) {
        if (songIds.isEmpty() || artist.isBlank()) return
        try {
            mutex.withLock {
                val root = ensureV2(readRoot())
                val keys = songIds.map { it.toString() }
                fun patch(songs: JSONObject?) {
                    if (songs == null) return
                    for (key in keys) {
                        songs.optJSONObject(key)
                            ?.put("artist", artist)
                    }
                }
                patch(root.optJSONObject("totals"))
                root.optJSONObject("days")?.let { days ->
                    val dayKeys = days.keys()
                    while (dayKeys.hasNext()) {
                        patch(
                            days.optJSONObject(dayKeys.next())
                                ?.optJSONObject("songs")
                        )
                    }
                }
                file().writeText(root.toString())
            }
        } catch (e: Exception) {
            // El registro nunca debe romper un renombre
        }
    }

    private data class StatEntry(
        val id: Long, val title: String, val artist: String,
        val album: String,
        val seconds: Long, val lastPlayedAt: Long
    )

    private fun entryOf(id: Long, e: JSONObject) = StatEntry(
        id, e.optString("title"), e.optString("artist"),
        e.optString("album"),
        e.optLong("seconds"),
        e.optLong("lastPlayedAt")
    )

    /**
     * Tiempo escuchado total por canción (totales v2, el
     * mismo contador de Estadísticas «Todo el tiempo»):
     * alimenta el orden «Más escuchadas» de Canciones
     * (1.5.2). Lectura en IO; quien nunca sonó no aparece
     * en el mapa y vale 0, sin desaparecer de la lista.
     */
    suspend fun getTotalSecondsBySong(): Map<Long, Long> {
        return withContext(Dispatchers.IO) {
            try {
                mutex.withLock {
                    val root = ensureV2(readRoot())
                    val totals = root.optJSONObject("totals")
                        ?: return@withLock emptyMap<Long, Long>()
                    val out = mutableMapOf<Long, Long>()
                    val keys = totals.keys()
                    while (keys.hasNext()) {
                        val idStr = keys.next()
                        val id = idStr.toLongOrNull() ?: continue
                        val e = totals.optJSONObject(idStr) ?: continue
                        val seconds = e.optLong("seconds")
                        if (seconds > 0) out[id] = seconds
                    }
                    out
                }
            } catch (e: Exception) {
                emptyMap()
            }
        }
    }

    /**
     * Canción más escuchada de un día cerrado (voto de ayer de
     * las estadísticas anónimas): detalle canción×día de ese
     * día, sin escanear biblioteca ni eventos. Fuera radio y
     * podcasts, mínimo 60 s para que un toque accidental no
     * vote, artista placeholder = sin artista y título/artista
     * recortados a 120. La misma canción con dos ids suma
     * junta (clave por nombre). Null si ese día no hubo voto.
     */
    suspend fun getTopSongForDay(
        dateKey: String
    ): com.aural.player.shared.AnonymousStatsVote? {
        return withContext(Dispatchers.IO) {
            try {
                mutex.withLock {
                    val root = ensureV2(readRoot())
                    val songs = root.optJSONObject("days")
                        ?.optJSONObject(dateKey)
                        ?.optJSONObject("songs")
                        ?: return@withLock null
                    // Clave nombre -> (título, artista, segundos,
                    // última vez) sumando ids de la misma canción.
                    val grouped = mutableMapOf<
                        String,
                        com.aural.player.shared.AnonymousStatsVote
                    >()
                    val secondsByKey = mutableMapOf<String, Long>()
                    val lastByKey = mutableMapOf<String, Long>()
                    val keys = songs.keys()
                    while (keys.hasNext()) {
                        val idStr = keys.next()
                        val id = idStr.toLongOrNull() ?: continue
                        if (isRadioOrPodcastHistoryId(id)) continue
                        val entry = songs.optJSONObject(idStr)
                            ?: continue
                        val title = entry.optString("title").trim()
                        if (title.isBlank()) continue
                        val rawArtist =
                            entry.optString("artist").trim()
                        val artist = if (
                            isPlaceholderArtist(rawArtist)
                        ) {
                            ""
                        } else {
                            rawArtist
                        }
                        val seconds = entry.optLong("seconds")
                        if (seconds <= 0L) continue
                        val key = statNameKey(title) + "|" +
                            statNameKey(artist)
                        if (key !in grouped) {
                            grouped[key] =
                                com.aural.player.shared
                                    .AnonymousStatsVote(
                                        dateKey = dateKey,
                                        title = title.take(120),
                                        artist = artist.take(120)
                                    )
                        }
                        secondsByKey[key] =
                            (secondsByKey[key] ?: 0L) + seconds
                        lastByKey[key] = maxOf(
                            lastByKey[key] ?: 0L,
                            entry.optLong("lastPlayedAt")
                        )
                    }
                    val bestKey = secondsByKey.entries
                        .filter { it.value >= 60L }
                        .maxWithOrNull(
                            compareBy<Map.Entry<String, Long>> {
                                it.value
                            }.thenBy { lastByKey[it.key] ?: 0L }
                        )
                        ?.key
                    if (bestKey == null) {
                        null
                    } else {
                        grouped[bestKey]
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    /** Estadísticas del periodo, agregadas una sola vez al leer. */
    suspend fun getStatistics(
        period: StatsPeriod,
        metadata: Map<Long, StatMetadata> = emptyMap()
    ): ListeningStats {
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
                    // Metadatos: manda la biblioteca actual
                    // (renombres de fuera se reflejan sin perder
                    // el historial); si la canción ya no está,
                    // manda el último snapshot de totals, el
                    // mismo para todo periodo (antes la ventana
                    // cogía el snapshot de un día cualquiera y
                    // un mismo artista se partía en dos
                    // contadores según el periodo).
                    val totalsById = mutableMapOf<Long, StatEntry>()
                    val totalsObj = root.optJSONObject("totals")
                    if (totalsObj != null) {
                        val tKeys = totalsObj.keys()
                        while (tKeys.hasNext()) {
                            val idStr = tKeys.next()
                            val id = idStr.toLongOrNull() ?: continue
                            val e = totalsObj.optJSONObject(idStr)
                                ?: continue
                            totalsById[id] = entryOf(id, e)
                        }
                    }
                    val entries = byId.values
                        .filter { it.seconds > 0 }
                        .map { entry ->
                            val snap = totalsById[entry.id]
                            val current = metadata[entry.id]
                            entry.copy(
                                title = current?.title
                                    ?.takeIf { it.isNotBlank() }
                                    ?: snap?.title
                                        ?.takeIf { it.isNotBlank() }
                                    ?: entry.title,
                                artist = current?.artist
                                    ?.takeIf { it.isNotBlank() }
                                    ?: snap?.artist
                                        ?.takeIf { it.isNotBlank() }
                                    ?: entry.artist,
                                album = current?.album
                                    ?.takeIf { it.isNotBlank() }
                                    ?: snap?.album
                                        ?.takeIf { it.isNotBlank() }
                                    ?: entry.album
                            )
                        }
                    // Artistas: cada participante del tag cuenta
                    // en su contador (aunque no sea el primero),
                    // agrupando insensible a mayúsculas.
                    // Álbumes igual.
                    val artistGroups =
                        mutableMapOf<String, MutableList<StatEntry>>()
                    val artistDisplay =
                        mutableMapOf<String, Pair<String, Long>>()
                    for (entry in entries) {
                        for (name in splitArtistNames(entry.artist)) {
                            val key = statNameKey(name)
                            artistGroups.getOrPut(key) { mutableListOf() }
                                .add(entry)
                            val best = artistDisplay[key]
                            if (best == null ||
                                entry.seconds > best.second
                            ) {
                                artistDisplay[key] =
                                    name to entry.seconds
                            }
                        }
                    }
                    val albumGroups =
                        mutableMapOf<String, MutableList<StatEntry>>()
                    val albumDisplay =
                        mutableMapOf<String, Pair<String, Long>>()
                    for (entry in entries) {
                        if (isPlaceholderAlbum(entry.album)) continue
                        val key = statNameKey(entry.album)
                        albumGroups.getOrPut(key) { mutableListOf() }
                            .add(entry)
                        val best = albumDisplay[key]
                        if (best == null || entry.seconds > best.second) {
                            albumDisplay[key] =
                                entry.album.trim() to entry.seconds
                        }
                    }
                    // En Todo el tiempo la gráfica es mensual.
                    val allDailyKeys = mutableListOf<String>()
                    val itKeys = daily.keys()
                    while (itKeys.hasNext()) allDailyKeys.add(itKeys.next())
                    allDailyKeys.sort()
                    val graphKeys = if (window != null) {
                        lastDayKeys(period.days!!).reversed()
                    } else {
                        emptyList()
                    }
                    val graph = graphKeys.map { dateKey ->
                        val agg = daily.optJSONObject(dateKey)
                        DayActivity(
                            dateKey, agg?.optLong("seconds") ?: 0L
                        )
                    }
                    val monthly = monthlyActivity(
                        allDailyKeys.associateWith { dateKey ->
                            daily.optJSONObject(dateKey)
                                ?.optLong("seconds") ?: 0L
                        }
                    )
                    val hours = LongArray(24)
                    for (dateKey in if (window != null) graphKeys
                        else allDailyKeys) {
                        val h = hoursOf(daily.optJSONObject(dateKey))
                        for (i in 0..23) hours[i] += h[i]
                    }
                    val peak = hours.indices.maxByOrNull { hours[it] }
                        ?.takeIf { hours[it] > 0 }
                    fun rows(
                        grouped: Map<String, List<StatEntry>>,
                        display: Map<String, Pair<String, Long>>,
                        subtitle: (List<StatEntry>) -> String
                    ): List<StatRow> = grouped.entries.map { (key, list) ->
                        StatRow(
                            title = display[key]?.first ?: key,
                            subtitle = subtitle(list),
                            seconds = list.sumOf { it.seconds },
                            topSongId = list.maxByOrNull { it.seconds }?.id
                        )
                    }.sortedByDescending { it.seconds }.take(10)
                    ListeningStats(
                        period = period,
                        totalSeconds = entries.sumOf { it.seconds },
                        peakHour = peak,
                        peakHourSeconds = peak?.let { hours[it] } ?: 0L,
                        distinctSongs = entries.size,
                        distinctArtists = artistGroups.size,
                        distinctAlbums = albumGroups.size,
                        daily = graph,
                        monthly = monthly,
                        topSongs = entries
                            .sortedByDescending { it.seconds }
                            .take(10).map {
                                StatRow(it.id, it.title, it.artist,
                                    it.seconds, it.id)
                            },
                        topArtists = rows(
                            artistGroups, artistDisplay
                        ) { list ->
                            if (list.size == 1) "1 canción"
                            else "${list.size} canciones"
                        },
                        topAlbums = rows(
                            albumGroups, albumDisplay
                        ) { list ->
                            list.maxByOrNull { it.seconds }?.artist ?: ""
                        },
                        recent = entries
                            .sortedByDescending { it.lastPlayedAt }
                            .take(10).map {
                                StatRow(it.id, it.title, it.artist,
                                    it.seconds, it.id)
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
                    // Primero por canción (mismo contador que
                    // Estadísticas): el tag manda desde totals,
                    // el último snapshot, y cada participante
                    // del tag cuenta insensible a mayúsculas.
                    val secondsBySong = mutableMapOf<Long, Long>()
                    val tagBySong = mutableMapOf<Long, String>()
                    val window = lastDayKeys(30).toSet()
                    days.keys().forEach { dayKey ->
                        if (dayKey !in window) return@forEach
                        val day = days.optJSONObject(dayKey) ?: return@forEach
                        val songs = day.optJSONObject("songs") ?: return@forEach
                        songs.keys().forEach { idStr ->
                            val id = idStr.toLongOrNull() ?: return@forEach
                            val e = songs.optJSONObject(idStr) ?: return@forEach
                            secondsBySong[id] =
                                (secondsBySong[id] ?: 0L) +
                                    e.optLong("seconds")
                            if (e.optString("artist").isNotBlank()) {
                                tagBySong[id] = e.optString("artist")
                            }
                        }
                    }
                    root.optJSONObject("totals")?.let { totals ->
                        totals.keys().forEach { idStr ->
                            val id = idStr.toLongOrNull()
                                ?: return@forEach
                            val e = totals.optJSONObject(idStr)
                                ?: return@forEach
                            if (e.optString("artist").isNotBlank()) {
                                tagBySong[id] = e.optString("artist")
                            }
                        }
                    }
                    val secondsByArtist = mutableMapOf<String, Long>()
                    val songsByArtist =
                        mutableMapOf<String, MutableSet<Long>>()
                    val display = mutableMapOf<String, Pair<String, Long>>()
                    for ((id, secs) in secondsBySong) {
                        for (name in splitArtistNames(tagBySong[id] ?: "")) {
                            val key = statNameKey(name)
                            secondsByArtist[key] =
                                (secondsByArtist[key] ?: 0L) + secs
                            songsByArtist.getOrPut(key) { mutableSetOf() }
                                .add(id)
                            val best = display[key]
                            if (best == null || secs > best.second) {
                                display[key] = name to secs
                            }
                        }
                    }
                    secondsByArtist.entries
                        .sortedByDescending { it.value }
                        .take(limit)
                        .map { (key, seconds) ->
                            TopArtist(
                                name = display[key]?.first ?: key,
                                seconds = seconds,
                                songCount = songsByArtist[key]?.size ?: 0,
                                topSongId = songsByArtist[key]
                                    ?.maxByOrNull { secondsBySong[it] ?: 0L },
                                online = (songsByArtist[key]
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
