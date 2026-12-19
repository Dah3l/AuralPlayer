// Estadísticas anónimas (1.6.0): ping diario solo desde la
// release de Android y resumen público para Tendencias.
// Sin cuentas ni datos personales: un UUID aleatorio de la
// instalación, la versión y, si la hubo, la canción más
// escuchada ayer. La PC no manda ping; solo puede leer el
// resumen público. Sin vista admin ni clave en la app.
package com.aural.player.shared

import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** Texto exacto del interruptor de Privacidad (Ajustes). */
const val ANONYMOUS_STATS_TITLE: String = "Estadísticas anónimas"

const val ANONYMOUS_STATS_PRIVACY_TEXT: String =
    "Viene encendido. Una vez al día enviamos un código aleatorio de " +
        "esta instalación, la versión de la app y tu canción más " +
        "escuchada de ayer (solo título y artista). Sin nombre, sin " +
        "cuenta, sin ubicación y sin tu historial. En el servidor el " +
        "código se guarda solo como huella, se borra a los 90 días y " +
        "solo se publican totales agregados (con menos de 5 activos " +
        "ni el número). Si lo apagas no se envía nada más y el código " +
        "de tu teléfono se borra: al encenderlo nace uno nuevo. Lo ya " +
        "enviado es anónimo y caduca solo a los 90 días."

const val ANONYMOUS_STATS_DEBUG_NOTE: String =
    "En la versión de prueba no se envía nada."

/** Plazo corto por intento (web y, si falla, directo). */
private const val ANONYMOUS_STATS_TIMEOUT_MS: Long = 6_000L

/** La caché de Tendencias vive 6 horas. */
const val ANONYMOUS_STATS_TRENDS_CACHE_MS: Long = 6L * 60L * 60L * 1000L

/** Voto de ayer: solo título y artista, recortados a 120. */
data class AnonymousStatsVote(
    val dateKey: String,
    val title: String,
    val artist: String
)

data class AnonymousStatsTrendSong(
    val title: String,
    val artist: String,
    val votes: Int
)

data class AnonymousStatsTrendArtist(
    val name: String,
    val votes: Int
)

/** Resumen público ya agregado (nunca filas ni hashes).
 *  Activos en null = menos de 5 (umbral del servidor): la
 *  pantalla enseña otra cosa sin número, nunca null ni 0. */
data class AnonymousStatsSummary(
    val activeToday: Int? = null,
    val active7d: Int? = null,
    val active30d: Int? = null,
    val topSongs: List<AnonymousStatsTrendSong> = emptyList(),
    val topArtists: List<AnonymousStatsTrendArtist> = emptyList()
) {
    val isEmpty: Boolean
        get() = (activeToday ?: 0) <= 0 &&
            (active7d ?: 0) <= 0 && (active30d ?: 0) <= 0 &&
            topSongs.isEmpty() && topArtists.isEmpty()
}

/**
 * Caché en memoria del resumen (6 h): en Android además se
 * guarda en preferencias; en PC esto evita repetir la petición
 * al entrar y salir de Estadísticas dentro de la misma sesión.
 */
object AnonymousStatsTrendsMemoryCache {
    private var summary: AnonymousStatsSummary? = null
    private var fetchedAtMs: Long = 0L

    fun fresh(nowMs: Long): AnonymousStatsSummary? {
        val cached = summary ?: return null
        val ageMs = nowMs - fetchedAtMs
        return if (ageMs in 0..ANONYMOUS_STATS_TRENDS_CACHE_MS) {
            cached
        } else {
            null
        }
    }

    /** Último resumen conocido aunque haya vencido:
     *  Tendencias pinta stale y refresca detrás. */
    fun stale(): AnonymousStatsSummary? = summary

    fun put(value: AnonymousStatsSummary, nowMs: Long) {
        summary = value
        fetchedAtMs = nowMs
    }
}

private val anonymousStatsJson = Json { ignoreUnknownKeys = true }

/**
 * Manda el ping diario: primero vía web y, si ese camino no
 * responde 2xx, directo a Cloudflare (mismas constantes que
 * Party). True solo con respuesta 2xx de algún camino; todo
 * fallo es silencioso y devuelve false.
 */
suspend fun sendAnonymousStatsPing(
    uuid: String,
    dateKey: String,
    versionCode: Int,
    channel: String,
    vote: AnonymousStatsVote?
): Boolean {
    val payload = buildJsonObject {
        put("uuid", uuid)
        put("fecha", dateKey)
        put("version_code", versionCode)
        put("canal", channel)
        if (vote != null) {
            put(
                "voto",
                buildJsonObject {
                    put("fecha", vote.dateKey)
                    put("titulo", vote.title.take(120))
                    put("artista", vote.artist.take(120))
                }
            )
        }
    }.toString()
    val bases = listOf(
        RADIO_JAM_WEB_HTTP_BASE,
        RADIO_JAM_DIRECT_HTTP_BASE
    )
    for (base in bases) {
        if (postAnonymousStatsPing(base, payload)) return true
    }
    return false
}

private suspend fun postAnonymousStatsPing(
    base: String,
    payload: String
): Boolean {
    val client = createHttpClient()
    try {
        val status = withTimeoutOrNull(ANONYMOUS_STATS_TIMEOUT_MS) {
            val response = client.post("$base/stats/ping") {
                contentType(ContentType.Application.Json)
                setBody(payload)
            }
            // Consumir el cuerpo para cerrar limpio el intento.
            response.bodyAsText()
            response.status.value
        }
        return status != null && status in 200..299
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        return false
    } finally {
        client.close()
    }
}

/**
 * Lee GET /stats/resumen vía web con respaldo directo.
 * Devuelve el resumen y su JSON crudo (para la caché de
 * preferencias), o null si ningún camino respondió 2xx con
 * un JSON válido. Un resumen vacío válido NO es null: se
 * cachea igual y la pantalla simplemente no pinta el bloque.
 */
suspend fun fetchAnonymousStatsSummary(
): Pair<AnonymousStatsSummary, String>? {
    val bases = listOf(
        RADIO_JAM_WEB_HTTP_BASE,
        RADIO_JAM_DIRECT_HTTP_BASE
    )
    for (base in bases) {
        val fetched = fetchAnonymousStatsSummaryFrom(base)
        if (fetched != null) return fetched
    }
    return null
}

private suspend fun fetchAnonymousStatsSummaryFrom(
    base: String
): Pair<AnonymousStatsSummary, String>? {
    val client = createHttpClient()
    return try {
        withTimeoutOrNull(ANONYMOUS_STATS_TIMEOUT_MS) {
            val response = client.get("$base/stats/resumen")
            if (response.status.value !in 200..299) {
                null
            } else {
                val text = response.bodyAsText()
                parseAnonymousStatsSummary(text)?.let { it to text }
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    } finally {
        client.close()
    }
}


/**
 * Resumen de Tendencias con la caché de 6 h compartida:
 * memoria, luego preferencias (Android) y por último la
 * red vía web con respaldo directo. Null si nada respondió;
 * un resumen vacío válido se cachea igual y la pantalla
 * simplemente no pinta el bloque.
 */
suspend fun loadAnonymousStatsSummaryCached(
    loadCache: suspend () -> Pair<String, Long>?,
    saveCache: suspend (String, Long) -> Unit,
    onStale: ((AnonymousStatsSummary) -> Unit)? = null,
    allowNetwork: Boolean = true
): AnonymousStatsSummary? {
    val nowMs = SystemDates.nowEpochMillis()
    AnonymousStatsTrendsMemoryCache.fresh(nowMs)?.let {
        return it
    }
    var staleSummary =
        AnonymousStatsTrendsMemoryCache.stale()
    if (staleSummary != null) {
        onStale?.invoke(staleSummary)
    }
    val stored = try {
        loadCache()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
    val storedSummary = stored?.let { (json, _) ->
        parseAnonymousStatsSummary(json)
    }
    if (stored != null && storedSummary != null) {
        val fetchedAtMs = stored.second
        val ageMs = nowMs - fetchedAtMs
        AnonymousStatsTrendsMemoryCache.put(
            storedSummary, fetchedAtMs
        )
        if (ageMs in 0..ANONYMOUS_STATS_TRENDS_CACHE_MS) {
            return storedSummary
        }
        staleSummary = storedSummary
        onStale?.invoke(storedSummary)
    }
    if (!allowNetwork) return staleSummary
    val fetched = fetchAnonymousStatsSummary()
        ?: return staleSummary
    val (summary, rawJson) = fetched
    AnonymousStatsTrendsMemoryCache.put(summary, nowMs)
    try {
        saveCache(rawJson, nowMs)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // La caché nunca rompe la pantalla.
    }
    return summary
}

/** Parsea el resumen público; null si no es un objeto válido. */
fun parseAnonymousStatsSummary(text: String): AnonymousStatsSummary? {
    val parsed = try {
        anonymousStatsJson.parseToJsonElement(text)
    } catch (_: Exception) {
        return null
    }
    val root = parsed as? JsonObject ?: return null
    val topSongs = (root["top_canciones"] as? JsonArray)
        ?.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val title = obj.stringField("titulo", "title")
                ?.trim()?.take(120).orEmpty()
            if (title.isBlank()) {
                null
            } else {
                AnonymousStatsTrendSong(
                    title = title,
                    artist = obj.stringField("artista", "artist")
                        ?.trim()?.take(120).orEmpty(),
                    votes = obj.intField("votos", "conteo", "count")
                )
            }
        }
        ?.take(10)
        ?: emptyList()
    val topArtists = (root["top_artistas"] as? JsonArray)
        ?.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val name = obj.stringField("artista", "nombre", "name")
                ?.trim()?.take(120).orEmpty()
            if (name.isBlank()) {
                null
            } else {
                AnonymousStatsTrendArtist(
                    name = name,
                    votes = obj.intField("votos", "conteo", "count")
                )
            }
        }
        ?.take(10)
        ?: emptyList()
    return AnonymousStatsSummary(
        activeToday = root.nullableIntField("activos_hoy"),
        active7d = root.nullableIntField("activos_7d"),
        active30d = root.nullableIntField("activos_30d"),
        topSongs = topSongs,
        topArtists = topArtists
    )
}

private fun JsonObject.stringField(vararg names: String): String? {
    for (name in names) {
        val value = (this[name] as? JsonPrimitive)?.contentOrNull
        if (!value.isNullOrBlank()) return value
    }
    return null
}

private fun JsonObject.intField(vararg names: String): Int {
    for (name in names) {
        val primitive = this[name] as? JsonPrimitive ?: continue
        val value = primitive.intOrNull
            ?: primitive.longOrNull?.toInt()
            ?: primitive.contentOrNull?.toIntOrNull()
        if (value != null) return value.coerceAtLeast(0)
    }
    return 0
}

/** Entero o null: ausente, JSON null o no numérico = null
 *  (el umbral de menos de 5 activos llega así, a propósito). */
private fun JsonObject.nullableIntField(name: String): Int? {
    val primitive = this[name] as? JsonPrimitive ?: return null
    if (primitive is kotlinx.serialization.json.JsonNull) {
        return null
    }
    val value = primitive.intOrNull
        ?: primitive.longOrNull?.toInt()
        ?: primitive.contentOrNull?.toIntOrNull()
    return value?.coerceAtLeast(0)
}
