// Cliente de Radio Browser (radio-browser.info): directorio
// público de emisoras, sin clave. Solo lectura/búsqueda; la
// reproducción usa la URL directa de cada emisora.
package com.aural.player.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object RadioBrowserClient {

    private const val BASE_URL = "https://de1.api.radio-browser.info/json/stations/search"
    private const val USER_AGENT = "AuralPlayer/1.3.0 (Android)"

    /** Búsqueda de descubrimiento: nombre, género y país en
     *  una sola lista sin duplicados, con Cuba primero. */
    suspend fun search(
        query: String,
        limit: Int = 50,
        offset: Int = 0
    ): List<RadioStation> {
        val term = query.trim()
        if (term.isBlank()) return emptyList()
        val merged = LinkedHashMap<String, RadioStation>()
        // Nombre primero: si ya llena una página útil no
        // se pagan género y país. Solo si falta contenido
        // se sigue, en orden y sin duplicados.
        searchByName(term, limit, offset).forEach {
            merged[it.id] = it
        }
        if (merged.size < minOf(limit, 20)) {
            searchByTag(term, limit, offset).forEach {
                merged.putIfAbsent(it.id, it)
            }
        }
        if (merged.size < minOf(limit, 20)) {
            searchByCountry(term, limit, offset).forEach {
                merged.putIfAbsent(it.id, it)
            }
        }
        return merged.values
            .sortedWith(compareBy { station ->
                if (station.country.equals("Cuba", ignoreCase = true)) 0 else 1
            })
            .take(limit)
    }

    /**
     * Como [search], pero distingue «el directorio no
     * respondió» de «respondió y no hay emisoras»: si todo
     * lo pedido falló y no llegó nada, es fallo, no vacío.
     * Las sugerencias siguen usando [search] tal cual.
     */
    suspend fun searchResult(
        query: String,
        limit: Int = 50,
        offset: Int = 0
    ): Result<List<RadioStation>> {
        val term = query.trim()
        if (term.isBlank()) return Result.success(emptyList())
        val merged = LinkedHashMap<String, RadioStation>()
        var anyFailure = false
        suspend fun collect(
            params: Map<String, String>
        ) {
            val found = searchRaw(params, limit, offset)
            if (found == null) {
                anyFailure = true
            } else {
                found.forEach { merged.putIfAbsent(it.id, it) }
            }
        }
        collect(mapOf("name" to term))
        if (merged.size < minOf(limit, 20)) {
            collect(mapOf("tag" to term))
        }
        if (merged.size < minOf(limit, 20)) {
            collect(mapOf("country" to term))
        }
        if (merged.isEmpty() && anyFailure) {
            return Result.failure(
                IllegalStateException("radio_search_failed")
            )
        }
        return Result.success(
            merged.values
                .sortedWith(compareBy { station ->
                    if (station.country.equals(
                            "Cuba", ignoreCase = true
                        )
                    ) 0 else 1
                })
                .take(limit)
        )
    }

    suspend fun searchByName(
        name: String,
        limit: Int = 50,
        offset: Int = 0
    ): List<RadioStation> =
        search(mapOf("name" to name), limit, offset)

    suspend fun searchByCountry(
        country: String = "Cuba",
        limit: Int = 50,
        offset: Int = 0
    ): List<RadioStation> =
        search(mapOf("country" to country), limit, offset)

    suspend fun searchByTag(
        tag: String,
        limit: Int = 50,
        offset: Int = 0
    ): List<RadioStation> =
        search(mapOf("tag" to tag), limit, offset)

    private suspend fun search(
        params: Map<String, String>,
        limit: Int,
        offset: Int = 0
    ): List<RadioStation> =
        searchRaw(params, limit, offset) ?: emptyList()

    /** Null si el directorio no respondió o la respuesta
     *  no se pudo leer; lista (quizá vacía) si respondió. */
    private suspend fun searchRaw(
        params: Map<String, String>,
        limit: Int,
        offset: Int = 0
    ): List<RadioStation>? =
        withContext(Dispatchers.IO) {
            val query = (params + mapOf(
                "limit" to limit.coerceIn(1, 100).toString(),
                "offset" to offset.coerceAtLeast(0).toString(),
                "hidebroken" to "true",
                "order" to "votes",
                "reverse" to "true"
            )).entries.joinToString("&") { (key, value) ->
                "$key=${URLEncoder.encode(value, "UTF-8")}"
            }
            val body = get("$BASE_URL?$query")
                ?: return@withContext null
            parseStations(body)
        }

    private fun parseStations(
        body: String
    ): List<RadioStation>? = try {
        val arr = JSONArray(body)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url_resolved").ifBlank { obj.optString("url") }
                val uuid = obj.optString("stationuuid")
                if (url.isBlank() || uuid.isBlank()) continue
                add(
                    RadioStation(
                        id = uuid,
                        name = obj.optString("name").trim(),
                        streamUrl = url,
                        country = obj.optString("country"),
                        genre = obj.optString("tags")
                            .split(",")
                            .firstOrNull()
                            ?.trim()
                            .orEmpty(),
                        bitrateKbps = obj.optInt("bitrate", 0),
                        logoUrl = obj.optString("favicon").ifBlank { null },
                        codec = obj.optString("codec").trim()
                    )
                )
            }
        }.distinctBy { it.id }
    } catch (e: Exception) {
        null
    }

    /** «Sonando ahora» del stream (metadatos ICY), o null si
     *  la emisora no los ofrece. Lectura acotada y con
     *  timeouts: abre el stream, salta el primer bloque de
     *  audio y lee el bloque de metadatos. */
    suspend fun fetchNowPlaying(streamUrl: String): String? =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = URL(streamUrl).openConnection() as HttpURLConnection
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                connection.instanceFollowRedirects = true
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("Icy-MetaData", "1")
                if (connection.responseCode !in 200..299) return@withContext null
                val metaInt = connection.getHeaderField("icy-metaint")
                    ?.toIntOrNull() ?: return@withContext null
                if (metaInt <= 0 || metaInt > 1_000_000) return@withContext null
                connection.inputStream.use { input ->
                    var skipped = 0
                    val buffer = ByteArray(8192)
                    while (skipped < metaInt) {
                        val read = input.read(
                            buffer, 0, minOf(buffer.size, metaInt - skipped)
                        )
                        if (read < 0) return@withContext null
                        skipped += read
                    }
                    val lengthByte = input.read()
                    if (lengthByte <= 0) return@withContext null
                    val metadata = ByteArray(lengthByte * 16)
                    var offset = 0
                    while (offset < metadata.size) {
                        val read = input.read(metadata, offset, metadata.size - offset)
                        if (read < 0) break
                        offset += read
                    }
                    val text = String(metadata, 0, offset, Charsets.UTF_8)
                    val marker = "StreamTitle='"
                    val start = text.indexOf(marker)
                    if (start < 0) return@withContext null
                    val end = text.indexOf("';", start + marker.length)
                    if (end < 0) return@withContext null
                    text.substring(start + marker.length, end)
                        .trim()
                        .ifBlank { null }
                }
            } catch (e: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }

    private fun get(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = URL(url).openConnection() as HttpURLConnection
            // Timeouts cortos de búsqueda: un servidor
            // lento no debe retener los defaults 15/30 s;
            // la caché stale cubre el fallo.
            connection.connectTimeout = 8_000
            connection.readTimeout = 12_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode !in 200..299) {
                null
            } else {
                connection.inputStream.bufferedReader().use { it.readText() }
            }
        } catch (e: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}
