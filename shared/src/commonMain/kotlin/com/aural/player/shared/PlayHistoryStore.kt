// Registro de escucha para Estadísticas (antes "Tu Top 10"):
// segundos por canción y día, guardados en un JSON
// en la carpeta de datos de la plataforma. Detalle canción×día
// podado a 90 días; agregados diarios y totales históricos por
// canción se conservan siempre (pesan KB, sin historial de eventos
// infinito). Nunca lanza: si algo falla, el registro se pierde en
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

/** Periodo de la pantalla de Estadísticas. */
enum class StatsPeriod(val days: Int?) {
    WEEK(7), MONTH(30), ALL(null)
}

/** Una fila de un top de Estadísticas (canción, artista o álbum). */
data class StatRow(
    val songId: Long? = null,
    val title: String,
    val subtitle: String = "",
    val seconds: Long = 0L,
    /** Canción representativa para la portada de la fila. */
    val topSongId: Long? = null
)

/** Actividad de un día para la gráfica de Estadísticas. */
data class DayActivity(
    val dateKey: String,
    val seconds: Long = 0L
)

/** Metadatos actuales de una canción, para que Estadísticas
 *  refleje renombres hechos fuera sin perder su historial. */
data class StatMetadata(
    val title: String = "",
    val artist: String = "",
    val album: String = ""
)

/** Clave de agrupación insensible a mayúsculas y espacios. */
fun statNameKey(name: String): String =
    name.trim().lowercase().replace(Regex("\\s+"), " ")

/**
 * Marcadores de «sin artista» que existen de verdad en la app:
 * Android normaliza los de MediaStore ("<unknown>",
 * "<unknown artist>") a "Artista misterioso" al escanear y la PC
 * usa "Artista desconocido"; los crudos se quedan en la lista por
 * si un historial viejo o un tag editado fuera los trae tal cual.
 * Sin artista real no hay artista: nunca entran en una agregación
 * por artista (la canción sí cuenta en canciones y tiempo total).
 */
private val PLACEHOLDER_ARTIST_KEYS = setOf(
    "artista misterioso", "artista desconocido",
    "<unknown>", "<unknown artist>", "unknown artist"
)

/** ¿Es [name] un marcador de sin-artista y no un artista real? */
fun isPlaceholderArtist(name: String): Boolean =
    name.isBlank() || statNameKey(name) in PLACEHOLDER_ARTIST_KEYS

/**
 * Marcadores de «sin álbum» que existen de verdad: en Android
 * cleanMediaMetadata normaliza también el álbum de MediaStore
 * (vacío, "<unknown>", "<unknown artist>") a "Artista
 * misterioso", así que el álbum desconocido se llama igual que
 * el artista desconocido; en PC el álbum sin tag queda vacío y
 * solo al pintarlo en la biblioteca se dice "Álbum desconocido".
 * Los crudos ("<unknown album>", "unknown album", "sin álbum")
 * se quedan por si un historial viejo o un tag editado fuera los
 * trae tal cual. Sin álbum real no hay álbum: nunca entra en el
 * top de álbumes ni en el contador de álbumes del periodo (la
 * canción sí cuenta en canciones, artistas y tiempo total, y
 * en la biblioteca el álbum se sigue viendo para arreglarlo).
 * «Unknown» y «Varios» no están: pueden ser álbumes reales.
 */
private val PLACEHOLDER_ALBUM_KEYS = setOf(
    "artista misterioso", "álbum desconocido", "album desconocido",
    "sin álbum", "sin album",
    "<unknown>", "<unknown artist>", "<unknown album>",
    "unknown album"
)

/** ¿Es [name] un marcador de sin-álbum y no un álbum real? */
fun isPlaceholderAlbum(name: String): Boolean =
    name.isBlank() || statNameKey(name) in PLACEHOLDER_ALBUM_KEYS

/**
 * ¿Es [id] una emisora de radio o un episodio de podcast de
 * Android según su rango propio de ids? Radio:
 * -2_000_000_000 - (hash and 0x7fffffff); podcast lo mismo desde
 * -3_000_000_000. La unión es continua y no toca locales de
 * MediaStore (positivos), online secuenciales (-1, -2…) ni
 * «Abrir con» (-9_000_000_000 hacia abajo). Radio y podcasts no
 * son canciones: fuera de las estadísticas de canciones (la
 * racha sí los cuenta, porque vive de la presencia del día).
 */
fun isRadioOrPodcastHistoryId(id: Long): Boolean =
    id in -5_147_483_647L..-2_000_000_000L

/**
 * Artistas que participan en una canción según su tag: separa
 * colaboraciones (coma, &, ft./feat./featuring, ;) para que cada
 * artista cuente en su contador aunque no sea el primero, sin
 * duplicar si el tag lo repite. La comparación entre variantes
 * es insensible a mayúsculas vía [statNameKey].
 */
fun splitArtistNames(artistTag: String): List<String> {
    if (artistTag.isBlank()) return emptyList()
    val separator = Regex(
        "\\s*(?:,|;|&|\\bft\\.|\\bfeat\\.|\\bft\\b|\\bfeat\\b|\\bfeaturing\\b)\\s*",
        RegexOption.IGNORE_CASE
    )
    val seen = mutableSetOf<String>()
    return artistTag.split(separator)
        .map { it.trim().trim('(', ')').trim() }
        .filter { name ->
            // El marcador de sin-artista se salta como
            // participante: los co-artistas reales de la misma
            // canción se quedan.
            !isPlaceholderArtist(name) &&
                seen.add(statNameKey(name))
        }
}

/** Todo lo que pinta Estadísticas en un periodo, precalculado al leer. */
data class ListeningStats(
    val period: StatsPeriod = StatsPeriod.MONTH,
    val totalSeconds: Long = 0L,
    /** Hora (0-23) con más segundos escuchados; null si aún no consta. */
    val peakHour: Int? = null,
    /** Segundos reales registrados dentro de la hora pico. */
    val peakHourSeconds: Long = 0L,
    val distinctSongs: Int = 0,
    val distinctArtists: Int = 0,
    val distinctAlbums: Int = 0,
    val daily: List<DayActivity> = emptyList(),
    /** Actividad por mes ("yyyy-MM"), para la gráfica de Todo el tiempo. */
    val monthly: List<DayActivity> = emptyList(),
    val topSongs: List<StatRow> = emptyList(),
    val topArtists: List<StatRow> = emptyList(),
    val topAlbums: List<StatRow> = emptyList(),
    val recent: List<StatRow> = emptyList(),
    /** Primer día registrado ("yyyy-MM-dd"); null sin datos. */
    val dataSince: String? = null
)

/**
 * Agrega los segundos diarios por mes ("yyyy-MM"), rellenando los
 * meses sin escucha entre el primero y el último para que la
 * gráfica mensual no salte meses.
 */
fun monthlyActivity(dailySeconds: Map<String, Long>): List<DayActivity> {
    val byMonth = mutableMapOf<String, Long>()
    for ((dateKey, seconds) in dailySeconds) {
        if (dateKey.length < 7) continue
        val month = dateKey.substring(0, 7)
        byMonth[month] = (byMonth[month] ?: 0L) + seconds
    }
    if (byMonth.isEmpty()) return emptyList()
    val first = byMonth.keys.min()
    val last = byMonth.keys.max()
    var year = first.substring(0, 4).toIntOrNull() ?: return emptyList()
    var month = first.substring(5, 7).toIntOrNull() ?: return emptyList()
    val result = mutableListOf<DayActivity>()
    while (true) {
        val key = year.toString().padStart(4, '0') + "-" +
            month.toString().padStart(2, '0')
        result.add(DayActivity(key, byMonth[key] ?: 0L))
        if (key >= last) break
        month++
        if (month > 12) { month = 1; year++ }
    }
    return result
}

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

    /**
     * Radio/podcast que aquí se puede reconocer sin riesgo: los ids
     * locales de PC son el hashCode (Int) de la ruta, y su cola
     * negativa solapa el principio del rango de radio de Android.
     * Por debajo de Int.MIN_VALUE ya no puede ser una canción de PC,
     * así que solo esa parte se purga en shared; Android (su propio
     * store) purga el rango completo. La PC no tiene emisoras ni
     * podcasts: esto solo limpia un historial traído de fuera.
     */
    private fun isNonSongHistoryId(id: Long): Boolean =
        isRadioOrPodcastHistoryId(id) && id < Int.MIN_VALUE.toLong()

    /**
     * Quita radio/podcasts del historial de canciones: sus claves
     * de days[].songs y totals, y sus segundos de days[] y daily[]
     * (suelo 0, restando solo el detalle que consta; si el detalle
     * de un día ya se podó, su agregado se deja como está antes que
     * inventar una resta). El día NUNCA se borra aunque quede sin
     * canciones: la racha cuenta todo lo escuchado y vive de la
     * presencia del día. Idempotente; devuelve la raíz y si cambió.
     * Las cubetas horarias no se tocan: nacieron en v2, cuando el
     * registro ya excluía radio/podcasts.
     */
    private fun withoutNonSongs(
        root: JsonObject
    ): Pair<JsonObject, Boolean> {
        var changed = false
        val removedByDay = mutableMapOf<String, Long>()
        var out = root
        root.obj("days")?.let { days ->
            val newDays = days.mapValues { (dateKey, dayEl) ->
                val day = dayEl as? JsonObject ?: return@mapValues dayEl
                val songs = day.obj("songs") ?: return@mapValues dayEl
                val removed = songs.filterKeys { idStr ->
                    idStr.toLongOrNull()?.let { isNonSongHistoryId(it) } == true
                }
                if (removed.isEmpty()) return@mapValues dayEl
                changed = true
                val seconds = removed.values.sumOf {
                    (it as? JsonObject)?.long("seconds") ?: 0L
                }
                removedByDay[dateKey] = seconds
                JsonObject(
                    day + ("seconds" to JsonPrimitive(
                        (day.long("seconds") - seconds).coerceAtLeast(0L)
                    )) + ("songs" to JsonObject(songs - removed.keys))
                )
            }
            if (changed) {
                out = JsonObject(out + ("days" to JsonObject(newDays)))
            }
        }
        if (removedByDay.isNotEmpty()) {
            out.obj("daily")?.let { daily ->
                val newDaily = daily.mapValues { (dateKey, aggEl) ->
                    val agg = aggEl as? JsonObject
                        ?: return@mapValues aggEl
                    val seconds = removedByDay[dateKey]
                        ?: return@mapValues aggEl
                    JsonObject(
                        agg + ("seconds" to JsonPrimitive(
                            (agg.long("seconds") - seconds)
                                .coerceAtLeast(0L)
                        ))
                    )
                }
                out = JsonObject(out + ("daily" to JsonObject(newDaily)))
            }
        }
        out.obj("totals")?.let { totals ->
            val kept = totals.filterKeys { idStr ->
                idStr.toLongOrNull()?.let { !isNonSongHistoryId(it) }
                    ?: true
            }
            if (kept.size != totals.size) {
                changed = true
                out = JsonObject(out + ("totals" to JsonObject(kept)))
            }
        }
        return out to changed
    }

    private fun readRoot(): JsonObject {
        val text = LocalFiles.readText(filePath()) ?: return JsonObject(emptyMap())
        val parsed = try {
            json.parseToJsonElement(text).jsonObject
        } catch (e: Exception) {
            return JsonObject(emptyMap())
        }
        // Punto único de lectura: todo lector (estadísticas,
        // Inicio, semana, recientes, racha) ve el historial ya sin
        // radio/podcasts, y la limpieza se guarda una sola vez.
        // Antes de ensureV2, así un archivo v1 siembra daily/totals
        // ya limpios. La racha no se entera: los días se conservan.
        val (clean, changed) = withoutNonSongs(parsed)
        if (changed) {
            try {
                writeRoot(clean)
            } catch (e: Exception) {
                // Si no se pudo guardar, esta lectura ya va limpia
                // y la próxima lo reintenta.
            }
        }
        return clean
    }

    private fun writeRoot(root: JsonObject) {
        LocalFiles.mkdirs(directory)
        LocalFiles.writeText(filePath(), json.encodeToString(JsonObject.serializer(), root))
    }

    /** Borra el detalle canción×día con más de 90 días (agregados y totales quedan). */
    private fun prune(root: JsonObject): JsonObject {
        val days = root.obj("days") ?: return root
        val keep = lastDayKeys(90).toSet()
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

    // ---- Formato v2 (Estadísticas) ----
    // Raíz: days (detalle canción×día, 90 días), daily (agregado por
    // día: segundos/horas, siempre), totals (histórico por canción,
    // siempre), firstDay y v=2. La migración siembra daily y totals
    // desde los days viejos sin inventar horas: quedan a cero hasta
    // que se registren de verdad. Campos viejos de plays/género en
    // archivos anteriores se ignoran y dejan de escribirse.

    private fun hoursOf(obj: JsonObject?): LongArray {
        val out = LongArray(24)
        val arr = obj?.get("hours") as? kotlinx.serialization.json.JsonArray
            ?: return out
        for (i in 0 until minOf(24, arr.size)) {
            out[i] = (arr[i] as? JsonPrimitive)?.longOrNull ?: 0L
        }
        return out
    }

    private fun hoursJson(hours: LongArray): kotlinx.serialization.json.JsonArray =
        kotlinx.serialization.json.JsonArray(hours.map { JsonPrimitive(it) })

    /** Entrada de canción con los campos de v2 sobre la vieja. */
    private fun songEntry(
        old: JsonObject?, title: String, artist: String,
        album: String, addSeconds: Long,
        lastPlayedAt: Long
    ): JsonObject = buildJsonObject {
        put("seconds", (old?.long("seconds") ?: 0L) + addSeconds)
        put("title", title.ifBlank { old?.str("title") ?: "" })
        put("artist", artist.ifBlank { old?.str("artist") ?: "" })
        put("album", album.ifBlank { old?.str("album") ?: "" })
        put("lastPlayedAt", maxOf(old?.long("lastPlayedAt") ?: 0L, lastPlayedAt))
    }

    /** Siembra daily/totals/firstDay desde days si el archivo es v1. */
    private fun ensureV2(root: JsonObject): JsonObject {
        if (root.long("v") >= 2L) return root
        val days = root.obj("days") ?: JsonObject(emptyMap())
        val daily = mutableMapOf<String, JsonObject>()
        val totals = mutableMapOf<String, JsonObject>()
        for ((dateKey, dayEl) in days) {
            val day = dayEl as? JsonObject ?: continue
            daily[dateKey] = buildJsonObject {
                put("seconds", day.long("seconds"))
                put("hours", hoursJson(hoursOf(day)))
            }
            val songs = day.obj("songs") ?: continue
            for ((idStr, el) in songs) {
                val e = el as? JsonObject ?: continue
                totals[idStr] = songEntry(
                    totals[idStr], e.str("title"), e.str("artist"),
                    e.str("album"),
                    e.long("seconds"), e.long("lastPlayedAt")
                )
            }
        }
        var out = root + ("v" to JsonPrimitive(2)) +
            ("daily" to JsonObject(daily)) +
            ("totals" to JsonObject(totals))
        val first = days.keys.minOrNull()
        if (first != null && root.str("firstDay").isBlank()) {
            out = out + ("firstDay" to JsonPrimitive(first))
        }
        return JsonObject(out)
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
        // olvide de separar por tipo en el origen.
        if (seconds <= 0 || isNonSongHistoryId(songId)) return
        try {
            mutex.withLock {
                val root = ensureV2(readRoot())
                val today = SystemDates.keyDaysAgo(0)
                val now = SystemDates.nowEpochMillis()
                val key = songId.toString()
                // Detalle canción×día
                val days = root.obj("days") ?: JsonObject(emptyMap())
                val day = days.obj(today) ?: JsonObject(emptyMap())
                val songs = day.obj("songs") ?: JsonObject(emptyMap())
                val newSongs = JsonObject(songs + (key to songEntry(
                    songs.obj(key), title, artist, album,
                    seconds, now
                )))
                val newDay = buildJsonObject {
                    put("seconds", day.long("seconds") + seconds)
                    put("songs", newSongs)
                }
                // Agregado diario (siempre) con cubeta horaria
                val daily = root.obj("daily") ?: JsonObject(emptyMap())
                val agg = daily.obj(today) ?: JsonObject(emptyMap())
                val hours = hoursOf(agg)
                if (seconds > 0) {
                    hours[(hour ?: SystemDates.hour()).coerceIn(0, 23)] += seconds
                }
                val newAgg = buildJsonObject {
                    put("seconds", agg.long("seconds") + seconds)
                    put("hours", hoursJson(hours))
                }
                // Total histórico por canción (siempre)
                val totals = root.obj("totals") ?: JsonObject(emptyMap())
                val newTotals = JsonObject(totals + (key to songEntry(
                    totals.obj(key), title, artist, album,
                    seconds, now
                )))
                var newRoot = root +
                    ("days" to JsonObject(days + (today to newDay))) +
                    ("daily" to JsonObject(daily + (today to newAgg))) +
                    ("totals" to newTotals)
                if (root.str("firstDay").isBlank()) {
                    newRoot = newRoot + ("firstDay" to JsonPrimitive(today))
                }
                writeRoot(prune(JsonObject(newRoot)))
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
                fun merged(songs: JsonObject): JsonObject {
                    val old = songs.obj(oldKey) ?: return songs
                    val cur = songs.obj(newKey)
                    val entry = songEntry(
                        cur, old.str("title"), old.str("artist"),
                        old.str("album"),
                        old.long("seconds"),
                        old.long("lastPlayedAt")
                    )
                    return JsonObject((songs - oldKey) + (newKey to entry))
                }
                val days = root.obj("days") ?: JsonObject(emptyMap())
                val newDays = JsonObject(days.mapValues { (_, dayEl) ->
                    val day = dayEl as? JsonObject ?: return@mapValues dayEl
                    val songs = day.obj("songs") ?: return@mapValues dayEl
                    JsonObject(day + ("songs" to merged(songs)))
                })
                val totals = root.obj("totals") ?: JsonObject(emptyMap())
                writeRoot(JsonObject(root + ("days" to newDays) +
                    ("totals" to merged(totals))))
            }
        } catch (e: Exception) {
            // El registro nunca debe romper la descarga
        }
    }

    private data class StatEntry(
        val id: Long, val title: String, val artist: String,
        val album: String,
        val seconds: Long, val lastPlayedAt: Long
    )

    private fun entryOf(id: Long, e: JsonObject) = StatEntry(
        id, e.str("title"), e.str("artist"), e.str("album"),
        e.long("seconds"),
        e.long("lastPlayedAt")
    )

    /** Estadísticas del periodo, agregadas una sola vez al leer. */
    suspend fun getStatistics(
        period: StatsPeriod,
        metadata: Map<Long, StatMetadata> = emptyMap()
    ): ListeningStats {
        return try {
            mutex.withLock {
                val raw = readRoot()
                val root = ensureV2(raw)
                if (raw.long("v") < 2L) writeRoot(root)
                val daily = root.obj("daily") ?: JsonObject(emptyMap())
                val window = period.days?.let { lastDayKeys(it).toSet() }
                // Entradas del periodo: detalle por día o totales.
                val byId = mutableMapOf<Long, StatEntry>()
                if (window != null) {
                    val days = root.obj("days") ?: JsonObject(emptyMap())
                    for (dateKey in window) {
                        val songs = days.obj(dateKey)?.obj("songs") ?: continue
                        for ((idStr, el) in songs) {
                            val id = idStr.toLongOrNull() ?: continue
                            val e = el as? JsonObject ?: continue
                            val cur = entryOf(id, e)
                            val prev = byId[id]
                            byId[id] = if (prev == null) cur else cur.copy(
                                seconds = prev.seconds + cur.seconds,
                                lastPlayedAt = maxOf(prev.lastPlayedAt, cur.lastPlayedAt)
                            )
                        }
                    }
                } else {
                    val totals = root.obj("totals") ?: JsonObject(emptyMap())
                    for ((idStr, el) in totals) {
                        val id = idStr.toLongOrNull() ?: continue
                        val e = el as? JsonObject ?: continue
                        byId[id] = entryOf(id, e)
                    }
                }
                // Metadatos: manda la biblioteca actual (renombres
                // de fuera se reflejan sin perder el historial);
                // si la canción ya no está, manda el último
                // snapshot de totals, el mismo para todo periodo
                // (antes la ventana cogía el snapshot de un día
                // cualquiera y un mismo artista se partía en dos
                // contadores según el periodo).
                val totalsById = mutableMapOf<Long, StatEntry>()
                val totalsObj = root.obj("totals") ?: JsonObject(emptyMap())
                for ((idStr, el) in totalsObj) {
                    val id = idStr.toLongOrNull() ?: continue
                    val e = el as? JsonObject ?: continue
                    totalsById[id] = entryOf(id, e)
                }
                val entries = byId.values.filter { it.seconds > 0 }
                    .map { entry ->
                        val snap = totalsById[entry.id]
                        val current = metadata[entry.id]
                        entry.copy(
                            title = current?.title?.takeIf { it.isNotBlank() }
                                ?: snap?.title?.takeIf { it.isNotBlank() }
                                ?: entry.title,
                            artist = current?.artist?.takeIf { it.isNotBlank() }
                                ?: snap?.artist?.takeIf { it.isNotBlank() }
                                ?: entry.artist,
                            album = current?.album?.takeIf { it.isNotBlank() }
                                ?: snap?.album?.takeIf { it.isNotBlank() }
                                ?: entry.album
                        )
                    }
                // Artistas: cada participante del tag cuenta en su
                // contador (aunque no sea el primero), agrupando
                // insensible a mayúsculas. Álbumes igual.
                val artistGroups = mutableMapOf<String, MutableList<StatEntry>>()
                val artistDisplay = mutableMapOf<String, Pair<String, Long>>()
                for (entry in entries) {
                    for (name in splitArtistNames(entry.artist)) {
                        val key = statNameKey(name)
                        artistGroups.getOrPut(key) { mutableListOf() }
                            .add(entry)
                        val best = artistDisplay[key]
                        if (best == null || entry.seconds > best.second) {
                            artistDisplay[key] = name to entry.seconds
                        }
                    }
                }
                val albumGroups = mutableMapOf<String, MutableList<StatEntry>>()
                val albumDisplay = mutableMapOf<String, Pair<String, Long>>()
                for (entry in entries) {
                    if (isPlaceholderAlbum(entry.album)) continue
                    val key = statNameKey(entry.album)
                    albumGroups.getOrPut(key) { mutableListOf() }.add(entry)
                    val best = albumDisplay[key]
                    if (best == null || entry.seconds > best.second) {
                        albumDisplay[key] = entry.album.trim() to entry.seconds
                    }
                }
                // Gráfica y horas desde el agregado diario. En Todo
                // el tiempo la gráfica es mensual, no diaria.
                val allDailyKeys = daily.keys.sorted()
                val graphKeys = if (window != null) {
                    lastDayKeys(period.days!!).reversed()
                } else {
                    emptyList()
                }
                val graph = graphKeys.map { dateKey ->
                    val agg = daily.obj(dateKey)
                    DayActivity(dateKey, agg?.long("seconds") ?: 0L)
                }
                val monthly = monthlyActivity(
                    allDailyKeys.associateWith { dateKey ->
                        daily.obj(dateKey)?.long("seconds") ?: 0L
                    }
                )
                val hours = LongArray(24)
                for (dateKey in if (window != null) graphKeys
                    else allDailyKeys) {
                    val h = hoursOf(daily.obj(dateKey))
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
                    topSongs = entries.sortedByDescending { it.seconds }
                        .take(10).map {
                            StatRow(it.id, it.title, it.artist, it.seconds,
                                it.id)
                        },
                    topArtists = rows(artistGroups, artistDisplay) { list ->
                        if (list.size == 1) "1 canción"
                        else "${list.size} canciones"
                    },
                    topAlbums = rows(albumGroups, albumDisplay) { list ->
                        list.maxByOrNull { it.seconds }?.artist ?: ""
                    },
                    recent = entries.sortedByDescending { it.lastPlayedAt }
                        .take(10).map {
                            StatRow(it.id, it.title, it.artist, it.seconds,
                                it.id)
                        },
                    dataSince = root.str("firstDay").ifBlank { null }
                )
            }
        } catch (e: Exception) {
            ListeningStats(period = period)
        }
    }

    /** Las canciones más escuchadas de todo el historial guardado (máx. 30 días). */
    suspend fun getTopSongs(limit: Int = 10): List<TopSong> {
        return try {
            mutex.withLock {
                val root = readRoot()
                val days = root.obj("days") ?: return emptyList()
                val agg = mutableMapOf<Long, TopSong>()
                val window = lastDayKeys(30).toSet()
                for ((dateKey, day) in days) {
                    if (dateKey !in window) continue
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
                val root = ensureV2(readRoot())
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

    private fun topArtistsFrom(
        days: JsonObject?,
        totals: JsonObject?,
        limit: Int
    ): List<TopArtist> {
        if (days == null) return emptyList()
        // Primero por canción (mismo contador que Estadísticas):
        // el tag manda desde totals, el último snapshot, y cada
        // participante del tag cuenta insensible a mayúsculas.
        val secondsBySong = mutableMapOf<Long, Long>()
        val tagBySong = mutableMapOf<Long, String>()
        val window = lastDayKeys(30).toSet()
        for ((dateKey, day) in days) {
            if (dateKey !in window) continue
            val songs = (day as? JsonObject)?.obj("songs") ?: continue
            for ((idStr, element) in songs) {
                val id = idStr.toLongOrNull() ?: continue
                val e = element as? JsonObject ?: continue
                secondsBySong[id] =
                    (secondsBySong[id] ?: 0L) + e.long("seconds")
                if (e.str("artist").isNotBlank()) {
                    tagBySong[id] = e.str("artist")
                }
            }
        }
        if (totals != null) {
            for ((idStr, element) in totals) {
                val id = idStr.toLongOrNull() ?: continue
                val e = element as? JsonObject ?: continue
                if (e.str("artist").isNotBlank()) {
                    tagBySong[id] = e.str("artist")
                }
            }
        }
        val secondsByArtist = mutableMapOf<String, Long>()
        val songsByArtist = mutableMapOf<String, MutableSet<Long>>()
        val display = mutableMapOf<String, Pair<String, Long>>()
        for ((id, secs) in secondsBySong) {
            for (name in splitArtistNames(tagBySong[id] ?: "")) {
                val key = statNameKey(name)
                secondsByArtist[key] = (secondsByArtist[key] ?: 0L) + secs
                songsByArtist.getOrPut(key) { mutableSetOf() }.add(id)
                val best = display[key]
                if (best == null || secs > best.second) {
                    display[key] = name to secs
                }
            }
        }
        return secondsByArtist.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { (key, seconds) ->
                TopArtist(
                    name = display[key]?.first ?: key,
                    seconds = seconds,
                    songCount = songsByArtist[key]?.size ?: 0,
                    topSongId = songsByArtist[key]
                        ?.maxByOrNull { secondsBySong[it] ?: 0L }
                )
            }
    }

    /** Los artistas más escuchados (ventana: historial guardado, 30 días). */
    suspend fun getTopArtists(limit: Int = 5): List<TopArtist> {
        return try {
            mutex.withLock {
                val root = readRoot()
                topArtistsFrom(root.obj("days"), root.obj("totals"), limit)
            }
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
                    topArtists = topArtistsFrom(days, root.obj("totals"), 5),
                    recentSongs = recentSongsFrom(days, 10)
                )
            }
        } catch (e: Exception) {
            HomeStats()
        }
    }
}
