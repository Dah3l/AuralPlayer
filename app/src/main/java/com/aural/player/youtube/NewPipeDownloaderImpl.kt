// Implementación del Downloader de NewPipe usando HttpURLConnection
package com.aural.player.youtube

import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class NewPipeDownloaderImpl : Downloader() {
    override fun execute(request: Request): Response {
        val url = URL(request.url())
        var connection: HttpURLConnection? = null
        try {
            connection = url.openConnection() as HttpURLConnection
            // Timeouts como en PC (1.2.22): sin ellos, un corte de red
            // deja la búsqueda de YouTube colgada para siempre.
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.requestMethod = request.httpMethod()
            connection.instanceFollowRedirects = true
            // Cabeceras íntegras de NewPipe: cada petición sale
            // con la identidad que el extractor le puso (su
            // User-Agent por cliente incluido). Forzar un
            // User-Agent de navegador fracturaba la identidad
            // (el cuerpo declara la app Android y el UA decía
            // Chrome) y YouTube castiga ese patrón con
            // tratamiento degradado. Solo si la petición no
            // trajera User-Agent se pone uno por defecto.
            var hasUserAgent = false
            for ((key, values) in request.headers()) {
                if (key.equals("User-Agent", ignoreCase = true)) {
                    hasUserAgent = true
                }
                for (value in values) {
                    connection.addRequestProperty(key, value)
                }
            }
            if (!hasUserAgent) {
                connection.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
            }
            request.dataToSend()?.let { data ->
                connection.doOutput = true
                connection.outputStream.use { it.write(data) }
            }
            val code = connection.responseCode
            val message = connection.responseMessage ?: ""
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.readText() ?: ""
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
