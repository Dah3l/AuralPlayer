// Búsqueda, streaming y descarga del catálogo en PC, vía
// NewPipeExtractor (misma librería y método que el móvil,
// adaptado a PC: headers de navegador Windows, gzip y
// caché de URL resuelta). El audio baja crudo
// (DASH, m4a/webm sin remux, igual que en el móvil) a la primera
// carpeta de la biblioteca; el re-escaneo lo recoge como una canción
// más. Los tags de un MP4 fragmentado no se pueden editar (ver
// DesktopTagEditor): la descarga en sí suena sin problema en VLC.
package com.aural.player.desktop

import com.aural.player.shared.YoutubeResult
import com.aural.player.shared.YoutubeTitleParser
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

/** Downloader de NewPipe por HttpURLConnection (puerto del móvil). */
class YoutubeDownloaderImpl : Downloader() {
    override fun execute(request: Request): Response {
        val url = URL(request.url())
        var connection: HttpURLConnection? = null
        try {
            connection = url.openConnection() as HttpURLConnection
            // Sin timeouts un corte de red dejaba la petición colgada
            // para siempre (descarga que nunca termina ni falla).
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.requestMethod = request.httpMethod()
            connection.instanceFollowRedirects = true
            // Headers de navegador real para evitar detección
            connection.setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            )
            connection.setRequestProperty("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
            connection.setRequestProperty("Accept-Encoding", "gzip")
            connection.setRequestProperty(
                "Accept",
                "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8"
            )
            for ((key, values) in request.headers()) {
                for (value in values) {
                    // No sobrescribir el User-Agent que ya pusimos
                    if (!key.equals("User-Agent", ignoreCase = true)) {
                        connection.setRequestProperty(key, value)
                    }
                }
            }
            request.dataToSend()?.let { data ->
                connection.doOutput = true
                connection.outputStream.use { it.write(data) }
            }
            val code = connection.responseCode
            val message = connection.responseMessage ?: ""
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.readBytes() ?: ByteArray(0)
            val body = if (connection.contentEncoding?.contains("gzip", true) == true) {
                java.util.zip.GZIPInputStream(raw.inputStream())
                    .bufferedReader().readText()
            } else String(raw, Charsets.UTF_8)
            val headers = connection.headerFields
                .filterKeys { it != null }
                .mapValues { it.value }
            return Response(code, message, headers, body, request.url())
        } catch (e: IOException) {
            throw IOException("Error en request a ${request.url()}: ${e.message}", e)
        } finally {
            connection?.disconnect()
        }
    }
}

/** Motor de búsqueda y descarga de YouTube (NewPipeExtractor). */
class YoutubeEngine {

    /** Motivo del último fallo de descarga, para enseñarlo en la UI. */
    var lastError: String? = null
        private set

    init {
        try {
            NewPipe.init(YoutubeDownloaderImpl())
        } catch (_: Exception) {
            // Ya inicializado
        }
    }

    /** Busca en YouTube y devuelve hasta 20 resultados de audio. */
    suspend fun search(query: String): List<YoutubeResult> = withContext(Dispatchers.IO) {
        val service = NewPipe.getService("YouTube")
        val searchInfo: SearchInfo = SearchInfo.getInfo(
            service,
            service.searchQHFactory.fromQuery(query)
        )
        searchInfo.relatedItems
            .filterIsInstance<StreamInfoItem>()
            .take(20)
            .mapNotNull { item ->
                try {
                    // Título y artista reales: el título del video trae
                    // canal + artista + canción mezclados.
                    val parsed = YoutubeTitleParser.parse(
                        item.name ?: "Sin título",
                        item.uploaderName ?: "Artista misterioso"
                    )
                    YoutubeResult(
                        videoId = extractVideoId(item.url),
                        title = parsed.title,
                        uploader = parsed.artist,
                        durationSec = item.duration,
                        thumbnailUrl = item.thumbnails.firstOrNull()?.url
                    )
                } catch (_: Exception) {
                    null
                }
            }
    }

    /**
     * Descarga el audio de un video a [destDir]. Devuelve el archivo
     * guardado o null si falló o se canceló. `isCancelled` se consulta
     * en cada bloque: si devuelve true, se aborta y se borra el parcial.
     * Reintenta una vez con una URL fresca: los enlaces de YouTube
     * caducan y la red en Cuba se corta a mitad de descarga.
     */
    suspend fun download(
        videoId: String,
        title: String,
        uploader: String,
        destDir: File,
        onProgress: (Float) -> Unit,
        isCancelled: () -> Boolean,
        isPaused: () -> Boolean = { false }
    ): File? = withContext(Dispatchers.IO) {
        lastError = null
        // Reintentos con URL fresca conservando el parcial .part:
        // reanudar pide Range desde lo ya bajado, como en Android.
        repeat(3) { attempt ->
            var dest: File? = null
            var stage = "info"
            try {
                val service = NewPipe.getService("YouTube")
                val streamInfo = StreamInfo.getInfo(
                    service,
                    "https://www.youtube.com/watch?v=$videoId"
                )
                stage = "media"
                // SOLO audio puro — sin fallback a video (igual que el móvil)
                val audioStream = streamInfo.audioStreams
                    .sortedWith(
                        compareBy(
                            { !it.content.contains("mime=audio/mp4") },
                            { it.averageBitrate }
                        )
                    )
                    .firstOrNull { it.averageBitrate >= 48000 }
                    // Si ninguno llega a 48 kbps, el MEJOR disponible
                    // (antes era el peor: minByOrNull).
                    ?: streamInfo.audioStreams.maxByOrNull { it.averageBitrate }
                    ?: run {
                        lastError = "El video no tiene audio descargable"
                        return@withContext null
                    }
                val ext = when {
                    audioStream.content.contains("mime=audio/mp4") -> "m4a"
                    audioStream.content.contains("mime=audio/webm") -> "webm"
                    else -> "m4a"
                }
                val fileName = sanitize("$uploader - $title.$ext")
                destDir.mkdirs()
                dest = File(destDir, fileName)
                val part = File(destDir, fileName + ".part")
                val offset = if (part.exists()) part.length() else 0L
                java.io.FileOutputStream(part, offset > 0).use { out ->
                    downloadWithProgress(
                        audioStream.content, out, offset,
                        onProgress, isCancelled, isPaused
                    )
                }
                if (dest.exists()) dest.delete()
                if (!part.renameTo(dest)) {
                    part.copyTo(dest, overwrite = true); part.delete()
                }
                return@withContext dest
            } catch (e: DownloadPausedException) {
                // Pausa: el .part se queda para reanudar con Range.
                return@withContext null
            } catch (_: Exception) {
                if (isCancelled()) {
                    dest?.let { File(it.parentFile, it.name + ".part").delete() }
                    return@withContext null
                }
                // Fallo de red: el parcial se conserva para el
                // reintento (URL fresca + Range), no se pierde.
                lastError = if (stage == "info") "El catálogo no respondió, reintenta"
                else "Se cortó la descarga, reintenta"
                if (attempt < 2) kotlinx.coroutines.delay(1_000L * (attempt + 1))
            }
        }
        null
    }

    /** URL resuelta con su etiqueta real de formato/bitrate. */
    data class ResolvedStream(val url: String, val label: String)

    private val streamCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, ResolvedStream>>()

    /**
     * Resuelve el stream de una pista (mismo orden que el
     * teléfono): con ahorro M4A ligero → OPUS ligero solo
     * como fallback de esta pista → M4A 128; sin ahorro, el
     * mejor M4A. Caché 30 min: la URL firmada caduca y no se
     * re-resuelve lo ya resuelto (ahorro). Sin indicios de
     * la fuente en la etiqueta: solo formato y bitrate.
     */
    suspend fun resolveStream(videoId: String, dataSaver: Boolean): ResolvedStream? =
        withContext(Dispatchers.IO) {
            val key = "$videoId|$dataSaver"
            streamCache[key]?.let { (at, resolved) ->
                if (System.currentTimeMillis() - at < 30 * 60_000L) {
                    return@withContext resolved
                }
            }
            repeat(2) { attempt ->
                try {
                    val service = NewPipe.getService("YouTube")
                    val info = StreamInfo.getInfo(
                        service, "https://www.youtube.com/watch?v=$videoId")
                    val streams = info.audioStreams.filter { it.content.isNotBlank() }
                    fun isM4a(s: org.schabi.newpipe.extractor.stream.AudioStream) =
                        s.content.contains("mime=audio/mp4")
                    fun isOpus(s: org.schabi.newpipe.extractor.stream.AudioStream) =
                        s.content.contains("mime=audio/webm")
                    val picked = if (dataSaver) {
                        streams.filter { isM4a(it) && it.averageBitrate in 1..64_000 }
                            .minByOrNull { it.averageBitrate }
                            ?: streams.filter { isOpus(it) && it.averageBitrate in 1..80_000 }
                                .minByOrNull { it.averageBitrate }
                            ?: streams.filter { isM4a(it) }
                                .minByOrNull { it.averageBitrate }
                            ?: streams.minByOrNull { it.averageBitrate }
                    } else {
                        streams.filter { isM4a(it) }.maxByOrNull { it.averageBitrate }
                            ?: streams.maxByOrNull { it.averageBitrate }
                    } ?: return@withContext null
                    val format = when {
                        isM4a(picked) -> "M4A"
                        isOpus(picked) -> "OPUS"
                        else -> "Audio"
                    }
                    val kbps = (picked.averageBitrate / 1000).coerceAtLeast(1)
                    val resolved = ResolvedStream(picked.content, "$format $kbps kbps")
                    streamCache[key] = System.currentTimeMillis() to resolved
                    return@withContext resolved
                } catch (_: Exception) {
                    if (attempt == 0) kotlinx.coroutines.delay(800)
                }
            }
            null
        }

    private fun sanitize(name: String): String {
        return name.replace("/", "_").replace("\\", "_").replace(":", "_")
            .replace("<", "_").replace(">", "_").replace("|", "_")
            .replace("?", "_").replace("*", "_").replace("\"", "_")
            .take(100)
    }

    private fun extractVideoId(url: String?): String {
        if (url == null) return ""
        // Formato: https://www.youtube.com/watch?v=VIDEO_ID
        val regex = "[?&]v=([^&]+)".toRegex()
        return regex.find(url)?.groupValues?.get(1) ?: url.substringAfterLast("/")
    }

    private class DownloadPausedException : IOException("Pausada")

    private fun downloadWithProgress(
        url: String,
        out: OutputStream,
        offset: Long,
        onProgress: (Float) -> Unit,
        isCancelled: () -> Boolean,
        isPaused: () -> Boolean
    ) {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty(
            "User-Agent",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        )
        connection.setRequestProperty("Accept", "*/*")
        connection.setRequestProperty("Accept-Language", "en-US,en;q=0.9")
        if (offset > 0) connection.setRequestProperty("Range", "bytes=$offset-")
        connection.connect()
        val remaining = connection.contentLengthLong
        val total = if (remaining > 0) offset + remaining else -1L
        var downloaded = offset
        val buffer = ByteArray(65536)
        try {
            connection.inputStream.use { input ->
                while (true) {
                    if (isPaused()) throw DownloadPausedException()
                    if (isCancelled()) throw IOException("Descarga cancelada")
                    val read = input.read(buffer)
                    if (read == -1) break
                    out.write(buffer, 0, read)
                    downloaded += read
                    if (total > 0) onProgress(downloaded.toFloat() / total)
                }
            }
        } finally {
            connection.disconnect()
        }
        onProgress(1f)
    }
}
