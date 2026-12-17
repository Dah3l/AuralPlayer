// Audio de canciones locales en Jam local: el teléfono
// dueño del archivo lo sirve por HTTP en la red local, con
// token largo por canción y rangos (Range) para que el
// invitado pueda buscar y bufferizar sin descargar entero.
//
// Seguridad: solo se sirve lo registrado explícitamente al
// añadirlo a la sala, solo en la IP de la LAN (nunca datos
// móviles ni VPN, misma detección que el anfitrión), con
// token aleatorio de 144 bits que solo viaja dentro de la
// sala a los participantes que entraron con código/QR.
// Al salir de la sesión Jam se apaga y los tokens mueren:
// la biblioteca no queda expuesta fuera de la sala.
package com.aural.player.radio

import android.content.Context
import android.net.Uri
import com.aural.player.data.Song
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

object LocalJamAudio {

    private class Entry(
        val uri: String,
        val mimeType: String
    )

    private val lock = Any()
    private val entries = mutableMapOf<String, Entry>()
    /** Canción ya registrada -> token (reusar al reañadir). */
    private val tokenBySong = mutableMapOf<String, String>()
    private var serverSocket: ServerSocket? = null
    private var boundIp: String? = null
    private var boundPort: Int = 0
    private var appContext: Context? = null
    private val random = SecureRandom()
    // Topes anti-DoS: pool acotado, pendientes contadas
    // desde accept() y limite por IP. Un hilo por socket
    // sin tope dejaba agotar el telefono desde la WiFi.
    private var pendingCount = 0
    private val pendingByIp = mutableMapOf<String, Int>()
    private val pool = ThreadPoolExecutor(
        2, 16, 30L, TimeUnit.SECONDS,
        LinkedBlockingQueue(16)
    ) { runnable ->
        Thread(runnable, "jam-local-audio").apply {
            isDaemon = true
        }
    }

    private fun newToken(): String {
        val bytes = ByteArray(24)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Rota TODOS los tokens servidos: las URL viejas
     * mueren ya (expulsado/salido/refresco) y devuelve
     * URL vieja -> URL nueva para reemitir la cola.
     */
    fun rotateAll(): Map<String, String> {
        synchronized(lock) {
            val ip = boundIp ?: return emptyMap()
            if (entries.isEmpty()) return emptyMap()
            val result = mutableMapOf<String, String>()
            val newEntries = mutableMapOf<String, Entry>()
            for ((oldToken, entry) in entries) {
                var newToken = newToken()
                while (newToken in newEntries) {
                    newToken = newToken()
                }
                newEntries[newToken] = entry
                result["http://$ip:$boundPort/audio/$oldToken"] =
                    "http://$ip:$boundPort/audio/$newToken"
            }
            entries.clear()
            entries.putAll(newEntries)
            // tokenBySong apunta a los nuevos para que
            // reanadir la misma cancion no resucite el
            // token viejo.
            for ((songKey, oldToken) in
                tokenBySong.entries.toList()) {
                val newUrl = result[
                    "http://$ip:$boundPort/audio/$oldToken"
                ]
                if (newUrl != null) {
                    tokenBySong[songKey] =
                        newUrl.substringAfterLast('/')
                }
            }
            return result
        }
    }

    /**
     * Registra [song] para servirla en la sala y devuelve
     * su URL http de LAN, o null si no hay red local o la
     * canción no es un archivo del dispositivo.
     */
    fun register(context: Context, song: Song): String? {
        if (song.isRadioStation || song.isPodcastEpisode) {
            return null
        }
        val uri = song.uri
        if (uri.isBlank() ||
            uri.startsWith("http", ignoreCase = true) ||
            uri.startsWith("aural-online://")
        ) {
            return null
        }
        val app = context.applicationContext
        val ip = LocalJamHost.detectLanIpv4(app) ?: return null
        synchronized(lock) {
            appContext = app
            if (!ensureServerLocked(ip)) return null
            val songKey = song.id.toString() + "|" + uri
            if (entries.size >= 256 &&
                songKey !in tokenBySong
            ) {
                return null
            }
            val token = tokenBySong[songKey] ?: run {
                val generated = newToken()
                tokenBySong[songKey] = generated
                generated
            }
            val mime = runCatching {
                app.contentResolver.getType(Uri.parse(uri))
            }.getOrNull() ?: "audio/mpeg"
            entries[token] = Entry(uri, mime)
            return "http://$boundIp:$boundPort/audio/$token"
        }
    }

    /** Apaga el servidor y mata los tokens (fin de sesión). */
    fun stop() {
        synchronized(lock) {
            entries.clear()
            tokenBySong.clear()
            runCatching { serverSocket?.close() }
            serverSocket = null
            boundIp = null
            boundPort = 0
        }
    }

    private fun ensureServerLocked(ip: String): Boolean {
        if (serverSocket != null && boundIp == ip) return true
        // La IP cambió (otra WiFi/hotspot): socket nuevo en
        // la IP vigente; las URL viejas ya no valen y las
        // pistas nuevas salen con la dirección buena.
        runCatching { serverSocket?.close() }
        serverSocket = null
        boundIp = null
        boundPort = 0
        val socket = try {
            ServerSocket(0, 16, InetAddress.getByName(ip))
        } catch (_: IOException) {
            return false
        }
        serverSocket = socket
        boundIp = ip
        boundPort = socket.localPort
        thread(name = "jam-local-audio-accept", isDaemon = true) {
            acceptLoop(socket)
        }
        return true
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (true) {
            val client = try {
                socket.accept()
            } catch (_: IOException) {
                return // cerrado al parar o al cambiar de IP
            }
            val remoteIp = client.inetAddress
                ?.hostAddress ?: "?"
            val accepted = synchronized(lock) {
                val perIp = pendingByIp[remoteIp] ?: 0
                if (pendingCount >= 16 || perIp >= 6) {
                    false
                } else {
                    pendingCount++
                    pendingByIp[remoteIp] = perIp + 1
                    true
                }
            }
            if (!accepted) {
                runCatching { client.close() }
                continue
            }
            try {
                pool.execute {
                    try {
                        serve(client)
                    } finally {
                        synchronized(lock) {
                            pendingCount--
                            val left =
                                (pendingByIp[remoteIp]
                                    ?: 1) - 1
                            if (left <= 0) {
                                pendingByIp.remove(remoteIp)
                            } else {
                                pendingByIp[remoteIp] = left
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                synchronized(lock) {
                    pendingCount--
                    val left = (pendingByIp[remoteIp] ?: 1) - 1
                    if (left <= 0) {
                        pendingByIp.remove(remoteIp)
                    } else {
                        pendingByIp[remoteIp] = left
                    }
                }
                runCatching { client.close() }
            }
        }
    }

    private fun serve(socket: Socket) {
        try {
            socket.tcpNoDelay = true
            socket.soTimeout = 30_000
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()
            val head = readHead(input) ?: return
            val lines = head.split("\r\n")
            val first = lines.firstOrNull()?.split(' ')
                ?: return
            if (first.size < 2) return
            val method = first[0].uppercase()
            val path = first[1].substringBefore('?')
            val token = path.removePrefix("/audio/")
            val entry = synchronized(lock) { entries[token] }
            if ((method != "GET" && method != "HEAD") ||
                !path.startsWith("/audio/") || entry == null
            ) {
                writeStatus(output, 404, "Not Found")
                return
            }
            val headers = lines.drop(1).mapNotNull { line ->
                val name = line.substringBefore(':', "")
                    .trim().lowercase()
                val value = line.substringAfter(':', "").trim()
                if (name.isEmpty()) null else name to value
            }.toMap()
            serveEntry(
                entry, method == "HEAD",
                headers["range"], output
            )
        } catch (_: Exception) {
            // Invitado que se fue o red caída: sin más.
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun readHead(input: InputStream): String? {
        val buffer = ByteArrayOutputStream()
        var matched = 0
        val terminator = byteArrayOf(13, 10, 13, 10)
        while (buffer.size() < 16_384) {
            val byte = input.read()
            if (byte < 0) return null
            buffer.write(byte)
            matched = if (byte.toByte() == terminator[matched]) {
                matched + 1
            } else if (byte == 13) {
                1
            } else {
                0
            }
            if (matched == 4) break
        }
        if (matched != 4) return null
        return buffer.toString(Charsets.US_ASCII.name())
    }

    private fun serveEntry(
        entry: Entry,
        headOnly: Boolean,
        rangeHeader: String?,
        output: OutputStream
    ) {
        val context = synchronized(lock) { appContext }
            ?: run {
                writeStatus(output, 404, "Not Found")
                return
            }
        val uri = Uri.parse(entry.uri)
        val size = runCatching {
            context.contentResolver
                .openAssetFileDescriptor(uri, "r")
                ?.use { it.length }
        }.getOrNull()?.takeIf { it > 0L } ?: -1L

        var start = 0L
        var end = if (size > 0L) size - 1 else -1L
        var partial = false
        if (rangeHeader != null && size > 0L) {
            val spec = rangeHeader.removePrefix("bytes=")
                .substringBefore(',')
            val from = spec.substringBefore('-').trim()
            val to = spec.substringAfter('-', "").trim()
            when {
                from.isNotEmpty() -> {
                    start = from.toLongOrNull() ?: 0L
                    end = to.toLongOrNull()
                        ?.coerceAtMost(size - 1) ?: (size - 1)
                }
                to.isNotEmpty() -> {
                    val suffix = to.toLongOrNull() ?: 0L
                    start = maxOf(0L, size - suffix)
                    end = size - 1
                }
            }
            if (start < 0L || start >= size || end < start) {
                val response = "HTTP/1.1 416 Range Not " +
                    "Satisfiable\r\nContent-Range: " +
                    "bytes */$size\r\nConnection: close\r\n\r\n"
                output.write(
                    response.toByteArray(Charsets.US_ASCII)
                )
                output.flush()
                return
            }
            partial = true
        }
        val length = if (size > 0L) end - start + 1 else -1L
        val header = StringBuilder()
        header.append(
            if (partial) {
                "HTTP/1.1 206 Partial Content\r\n"
            } else {
                "HTTP/1.1 200 OK\r\n"
            }
        )
        header.append("Content-Type: ${entry.mimeType}\r\n")
        header.append("Accept-Ranges: bytes\r\n")
        if (length >= 0L) {
            header.append("Content-Length: $length\r\n")
        }
        if (partial) {
            header.append(
                "Content-Range: bytes $start-$end/$size\r\n"
            )
        }
        header.append("Connection: close\r\n\r\n")
        output.write(header.toString().toByteArray(Charsets.US_ASCII))
        if (headOnly) {
            output.flush()
            return
        }
        val stream = runCatching {
            context.contentResolver.openInputStream(uri)
        }.getOrNull() ?: return
        // Plazo de escritura total: un cliente que no
        // drena no retiene el hilo para siempre; al
        // vencer se corta y su reproductor reintenta.
        val writeDeadlineMs =
            System.currentTimeMillis() + 120_000L
        stream.use { source ->
            skipFully(source, start)
            var remaining = if (length >= 0L) {
                length
            } else {
                Long.MAX_VALUE
            }
            val buffer = ByteArray(64 * 1024)
            while (remaining > 0L) {
                val want = minOf(
                    buffer.size.toLong(), remaining
                ).toInt()
                val read = source.read(buffer, 0, want)
                if (read < 0) break
                if (System.currentTimeMillis() >
                    writeDeadlineMs
                ) {
                    break
                }
                output.write(buffer, 0, read)
                remaining -= read
            }
        }
        output.flush()
    }

    private fun skipFully(input: InputStream, bytes: Long) {
        var left = bytes
        val buffer = ByteArray(64 * 1024)
        while (left > 0L) {
            val skipped = input.skip(left)
            if (skipped > 0L) {
                left -= skipped
            } else {
                val read = input.read(
                    buffer, 0,
                    minOf(buffer.size.toLong(), left).toInt()
                )
                if (read < 0) return
                left -= read
            }
        }
    }

    private fun writeStatus(
        output: OutputStream,
        status: Int,
        reason: String
    ) {
        runCatching {
            output.write(
                ("HTTP/1.1 $status $reason\r\n" +
                    "Content-Length: 0\r\n" +
                    "Connection: close\r\n\r\n")
                    .toByteArray(Charsets.US_ASCII)
            )
            output.flush()
        }
    }
}
