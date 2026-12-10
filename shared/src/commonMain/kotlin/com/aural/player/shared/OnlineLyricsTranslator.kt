// Traducción de letras en línea (sin clave), en shared para
// que Android y PC usen el mismo traductor. Técnica
// reimplementada con código propio: lotes de líneas unidas
// con marcadores numerados para que la traducción vuelva
// alineada línea a línea. Cada canción se traduce una sola
// vez: caché en memoria de la sesión + caché en disco
// (JSON comprimido con tope y poda por antigüedad), así
// después funciona sin internet. Si el endpoint falla o
// cambia, solo deja de traducir: nunca bloquea la letra
// ni la reproducción.
package com.aural.player.shared

import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.parameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlin.collections.getOrNull

/** Traducción alineada con las líneas originales. */
data class LyricsTranslation(
    val lines: List<String>,
    /** Idioma detectado por el endpoint ("en", "pt"...), si vino. */
    val detectedLanguage: String?
)

enum class LyricsTranslationError {
    /** Sin internet (o timeout) y sin caché. */
    NO_CONNECTION,

    /** El endpoint falló, cambió o devolvió algo no alineable. */
    FAILED
}

sealed interface LyricsTranslationResult {
    data class Success(val translation: LyricsTranslation) :
        LyricsTranslationResult

    data class Failure(val error: LyricsTranslationError) :
        LyricsTranslationResult
}

object OnlineLyricsTranslator {

    private const val ENDPOINT =
        "https://translate.googleapis.com/translate_a/single"
    private const val MAX_BATCH_CHARS = 3500
    private const val MAX_PARALLEL_BATCHES = 2
    private const val MAX_CACHE_BYTES = 2 * 1024 * 1024
    private const val CACHE_FILE = "cache.json.gz"

    private val json = Json { ignoreUnknownKeys = true }
    private val client: HttpClient by lazy { createHttpClient() }

    // Caché de la sesión + acceso a la de disco, serializados:
    // dos traducciones a la vez no deben pisarse el archivo.
    private val cacheMutex = Mutex()
    private val memoryCache = mutableMapOf<String, LyricsTranslation>()

    /**
     * Traducción ya guardada (memoria o disco), sin tocar la
     * red. Null si esta canción nunca se tradujo. Sirve para
     * saber de entrada si ya está en el idioma destino y
     * para mostrarla sin conexión.
     */
    suspend fun cached(
        songKey: String,
        lines: List<String>,
        cacheDirectory: String? = null,
        targetLanguage: String = "es"
    ): LyricsTranslation? = withContext(Dispatchers.IO) {
        val key = cacheKey(songKey, lines, targetLanguage)
        cacheMutex.withLock {
            memoryCache[key]?.let { return@withLock it }
            val fromDisk = readDiskCache(cacheDirectory)
                .firstOrNull { it.key == key }
                ?.translation
                ?.takeIf { it.lines.size == lines.size }
            if (fromDisk != null) memoryCache[key] = fromDisk
            fromDisk
        }
    }

    /**
     * Traduce [lines] a [targetLanguage] (la UI solo ofrece
     * español; el destino queda como parámetro). Primero la
     * caché; si no está, lotes en línea de máximo
     * [MAX_BATCH_CHARS] caracteres y [MAX_PARALLEL_BATCHES]
     * peticiones en paralelo. Si un lote no vuelve alineado
     * o con alguna línea vacía, falla todo: nunca se muestra
     * una traducción a medias.
     */
    suspend fun translate(
        songKey: String,
        lines: List<String>,
        cacheDirectory: String? = null,
        targetLanguage: String = "es"
    ): LyricsTranslationResult {
        cached(songKey, lines, cacheDirectory, targetLanguage)
            ?.let { return LyricsTranslationResult.Success(it) }
        if (lines.all { it.isBlank() }) {
            return LyricsTranslationResult.Success(
                LyricsTranslation(lines, null)
            )
        }
        return try {
            val batches = makeBatches(lines)
            val results = mutableListOf<BatchResult>()
            // En grupos de 2: máximo 2 peticiones en paralelo.
            for (group in batches.chunked(MAX_PARALLEL_BATCHES)) {
                results += coroutineScope {
                    group.map { batch ->
                        async(Dispatchers.IO) {
                            translateBatch(batch, targetLanguage)
                        }
                    }.awaitAll()
                }
            }
            val detected = results.firstNotNullOfOrNull {
                it.detectedLanguage
            }
            val out = lines.toMutableList()
            for (result in results) {
                for ((index, text) in result.lines) {
                    out[index] = text
                }
            }
            val translation = LyricsTranslation(out, detected)
            val key = cacheKey(songKey, lines, targetLanguage)
            cacheMutex.withLock {
                memoryCache[key] = translation
                writeDiskCache(cacheDirectory, key, translation)
            }
            LyricsTranslationResult.Success(translation)
        } catch (e: CancellationException) {
            throw e
        } catch (e: TranslationException) {
            LyricsTranslationResult.Failure(e.error)
        } catch (e: Exception) {
            LyricsTranslationResult.Failure(classify(e))
        }
    }

    // ---------- Lotes con marcadores ----------

    private class TranslationException(
        val error: LyricsTranslationError
    ) : Exception()

    /** Índices (en la letra) de las líneas no vacías del lote. */
    private data class Batch(val indices: List<Int>, val text: String)

    private data class BatchResult(
        val lines: Map<Int, String>,
        val detectedLanguage: String?
    )

    private fun marker(n: Int): String =
        "[#" + n.toString().padStart(4, '0') + "#]"

    private fun makeBatches(lines: List<String>): List<Batch> {
        val batches = mutableListOf<Batch>()
        var indices = mutableListOf<Int>()
        var text = StringBuilder()
        fun flush() {
            if (indices.isNotEmpty()) {
                batches += Batch(indices.toList(), text.toString())
                indices = mutableListOf()
                text = StringBuilder()
            }
        }
        for ((index, line) in lines.withIndex()) {
            if (line.isBlank()) continue
            val piece = marker(indices.size + 1) + "\n" + line + "\n"
            // Una línea sola más larga que el tope va sola en
            // su lote: partirla rompería la alineación.
            if (indices.isNotEmpty() &&
                text.length + piece.length > MAX_BATCH_CHARS
            ) {
                flush()
            }
            val own = marker(indices.size + 1) + "\n" + line + "\n"
            indices += index
            text.append(own)
        }
        flush()
        return batches
    }

    private suspend fun translateBatch(
        batch: Batch,
        targetLanguage: String
    ): BatchResult {
        val response = try {
            client.submitForm(
                url = ENDPOINT,
                formParameters = parameters {
                    append("client", "dict-chrome-ex")
                    append("sl", "auto")
                    append("tl", targetLanguage)
                    append("dt", "t")
                    append("q", batch.text)
                }
            ) {
                timeout {
                    connectTimeoutMillis = 5000
                    requestTimeoutMillis = 12000
                    socketTimeoutMillis = 12000
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw TranslationException(classify(e))
        }
        if (response.status != HttpStatusCode.OK) {
            throw TranslationException(LyricsTranslationError.FAILED)
        }
        val body = try {
            response.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw TranslationException(classify(e))
        }
        return parseBatch(body, batch)
            ?: throw TranslationException(
                LyricsTranslationError.FAILED
            )
    }

    /**
     * Respuesta del endpoint: [[["traducido","original",...],
     * ...], null, "en", ...]. Se concatenan los trozos
     * traducidos y se parte por los marcadores (tolerante a
     * espacios que el traductor meta dentro del marcador).
     * El conteo debe coincidir y ninguna línea puede venir
     * vacía; si no, el lote no sirve.
     */
    private fun parseBatch(body: String, batch: Batch): BatchResult? {
        return try {
            val root = json.parseToJsonElement(body) as? JsonArray
                ?: return null
            val segments = root.getOrNull(0) as? JsonArray
                ?: return null
            val translated = StringBuilder()
            for (segment in segments) {
                val parts = segment as? JsonArray ?: continue
                val chunk = (parts.getOrNull(0) as? JsonPrimitive)
                    ?.contentOrNull ?: continue
                translated.append(chunk)
            }
            val detected = (root.getOrNull(2) as? JsonPrimitive)
                ?.contentOrNull?.takeIf { it.isNotBlank() }
            val pieces = splitByMarkers(
                translated.toString(), batch.indices.size
            ) ?: return null
            val out = mutableMapOf<Int, String>()
            for ((position, index) in batch.indices.withIndex()) {
                val text = pieces[position].trim()
                if (text.isEmpty()) return null
                out[index] = text
            }
            BatchResult(out, detected)
        } catch (e: Exception) {
            null
        }
    }

    private val markerRegex = Regex("""\[\s*#\s*0*(\d+)\s*#\s*\]""")

    /** Texto tras cada marcador 1..count, en orden, o null. */
    private fun splitByMarkers(
        text: String,
        count: Int
    ): List<String>? {
        val matches = markerRegex.findAll(text).toList()
        if (matches.size != count) return null
        val pieces = mutableListOf<String>()
        for ((i, match) in matches.withIndex()) {
            val number = match.groupValues[1].toIntOrNull()
                ?: return null
            if (number != i + 1) return null
            val start = match.range.last + 1
            val end = matches.getOrNull(i + 1)?.range?.first
                ?: text.length
            pieces += text.substring(start, end)
        }
        return pieces
    }

    /** Sin red / timeout frente a fallo del endpoint. */
    private fun classify(e: Exception): LyricsTranslationError {
        val name = e::class.simpleName.orEmpty()
        val message = e.message.orEmpty()
        val haystack = "$name $message"
        val noConnection = listOf(
            "UnknownHost", "UnresolvedAddress", "ConnectTimeout",
            "SocketTimeout", "HttpRequestTimeout", "ConnectException",
            "NoRouteToHost", "Network", "Unable to resolve host",
            "Failed to connect", "timed out", "timeout"
        ).any { haystack.contains(it, ignoreCase = true) }
        return if (noConnection) {
            LyricsTranslationError.NO_CONNECTION
        } else {
            LyricsTranslationError.FAILED
        }
    }

    // ---------- Caché en disco ----------
    // Un solo archivo JSON comprimido con todas las entradas
    // (clave, idioma detectado, fecha y líneas). Al guardar
    // se podan las más viejas hasta quedar bajo el tope.

    private data class CacheEntry(
        val key: String,
        val savedAtMs: Long,
        val translation: LyricsTranslation
    )

    /**
     * Clave por canción + idioma destino + hash SHA-256 del
     * texto de las líneas: si la letra cambia, no se sirve
     * la traducción vieja.
     */
    private fun cacheKey(
        songKey: String,
        lines: List<String>,
        targetLanguage: String
    ): String {
        val hash = TranslationPlatform.sha256Hex(
            lines.joinToString("\n")
        )
        return "$songKey|$targetLanguage|$hash"
    }

    private fun cachePath(cacheDirectory: String?): String? =
        cacheDirectory?.takeIf { it.isNotBlank() }
            ?.let { "$it/$CACHE_FILE" }

    private fun readDiskCache(
        cacheDirectory: String?
    ): List<CacheEntry> {
        val path = cachePath(cacheDirectory) ?: return emptyList()
        return try {
            val bytes = LocalFiles.readBytes(path)
                ?: return emptyList()
            val text = TranslationPlatform.gzipDecompress(bytes)
                ?.decodeToString() ?: return emptyList()
            val root = json.parseToJsonElement(text) as? JsonObject
                ?: return emptyList()
            val entries = root["entries"] as? JsonArray
                ?: return emptyList()
            entries.mapNotNull { element ->
                val obj = element as? JsonObject
                    ?: return@mapNotNull null
                val key = (obj["key"] as? JsonPrimitive)
                    ?.contentOrNull ?: return@mapNotNull null
                val savedAt = (obj["savedAtMs"] as? JsonPrimitive)
                    ?.longOrNull ?: 0L
                val detected = (obj["detected"] as? JsonPrimitive)
                    ?.contentOrNull
                val lines = (obj["lines"] as? JsonArray)
                    ?.map {
                        (it as? JsonPrimitive)?.contentOrNull
                            ?: return@mapNotNull null
                    } ?: return@mapNotNull null
                CacheEntry(
                    key, savedAt,
                    LyricsTranslation(lines, detected)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun writeDiskCache(
        cacheDirectory: String?,
        key: String,
        translation: LyricsTranslation
    ) {
        val directory = cacheDirectory
            ?.takeIf { it.isNotBlank() } ?: return
        val path = "$directory/$CACHE_FILE"
        try {
            var entries = readDiskCache(cacheDirectory)
                .filter { it.key != key } +
                CacheEntry(
                    key, SystemDates.nowEpochMillis(), translation
                )
            // Poda por antigüedad hasta quedar bajo el tope;
            // una sola entrada que ya lo supera no se guarda.
            var compressed = compressEntries(entries)
            while (compressed.size > MAX_CACHE_BYTES &&
                entries.size > 1
            ) {
                val drop = maxOf(1, entries.size / 10)
                entries = entries
                    .sortedBy { it.savedAtMs }
                    .drop(drop)
                compressed = compressEntries(entries)
            }
            if (compressed.size > MAX_CACHE_BYTES) return
            LocalFiles.mkdirs(directory)
            LocalFiles.writeBytes(path, compressed)
        } catch (e: Exception) {
            // Guardar la traducción nunca debe romper la app.
        }
    }

    private fun compressEntries(entries: List<CacheEntry>): ByteArray {
        val obj = buildJsonObject {
            put("entries", buildJsonArray {
                for (entry in entries) {
                    add(buildJsonObject {
                        put("key", entry.key)
                        put("savedAtMs", entry.savedAtMs)
                        entry.translation.detectedLanguage
                            ?.let { put("detected", it) }
                        put("lines", buildJsonArray {
                            for (line in entry.translation.lines) {
                                add(JsonPrimitive(line))
                            }
                        })
                    })
                }
            })
        }
        val text = Json.encodeToString(JsonObject.serializer(), obj)
        return TranslationPlatform.gzipCompress(
            text.encodeToByteArray()
        )
    }
}
