// Puentes iOS (bloque 1): motor Ktor Darwin + archivos con
// NSFileManager/NSData + fechas con NSCalendar. Sin java.*.
package com.aural.player.shared

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.posix.arc4random_buf

actual val ioDispatcher: CoroutineDispatcher = Dispatchers.Default

actual annotation class AuralSynchronized

actual fun createHttpClient(): HttpClient = HttpClient(Darwin) {
    install(HttpTimeout) {
        connectTimeoutMillis = 5000
        requestTimeoutMillis = 5000
        socketTimeoutMillis = 5000
    }
    defaultRequest { header(HttpHeaders.UserAgent, "AuralPlayer/1.0") }
}

actual fun createRadioHttpClient(): HttpClient = HttpClient(Darwin) {
    install(WebSockets)
    install(HttpTimeout) {
        connectTimeoutMillis = 10000
    }
    defaultRequest { header(HttpHeaders.UserAgent, "AuralPlayer/1.0") }
}

@OptIn(ExperimentalForeignApi::class)
actual object LocalFiles {
    actual fun exists(path: String): Boolean =
        NSFileManager.defaultManager.fileExistsAtPath(path)

    actual fun readText(path: String): String? =
        readBytes(path)?.decodeToString()

    actual fun writeText(path: String, text: String) {
        writeBytes(path, text.encodeToByteArray())
    }

    actual fun mkdirs(path: String) {
        NSFileManager.defaultManager.createDirectoryAtPath(
            path,
            withIntermediateDirectories = true,
            attributes = null,
            error = null
        )
    }

    actual fun readBytes(path: String): ByteArray? {
        val data = NSData.create(contentsOfFile = path) ?: return null
        val length = data.length.toInt()
        if (length == 0) return ByteArray(0)
        return data.bytes?.readBytes(length)
    }

    actual fun writeBytes(path: String, bytes: ByteArray) {
        val data = if (bytes.isEmpty()) {
            NSData()
        } else {
            bytes.usePinned { pinned ->
                NSData.create(bytes = pinned.addressOf(0), length = bytes.size.convert())
            }
        }
        data.writeToFile(path, atomically = true)
    }

    actual fun deleteFile(path: String): Boolean =
        NSFileManager.defaultManager.removeItemAtPath(path, error = null)
}

actual object SystemDates {
    actual fun today(): DateParts {
        val parts = NSCalendar.currentCalendar.components(
            NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
            fromDate = NSDate()
        )
        return DateParts(
            parts.year.toInt(),
            parts.month.toInt(),
            parts.day.toInt()
        )
    }

    actual fun keyDaysAgo(daysAgo: Int): String {
        val calendar = NSCalendar.currentCalendar
        val date = calendar.dateByAddingUnit(
            NSCalendarUnitDay,
            value = -daysAgo.toLong(),
            toDate = NSDate(),
            options = 0u
        ) ?: NSDate()
        val parts = calendar.components(
            NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
            fromDate = date
        )
        return "${parts.year}-" +
            parts.month.toString().padStart(2, '0') + "-" +
            parts.day.toString().padStart(2, '0')
    }

    actual fun hour(): Int = NSCalendar.currentCalendar
        .component(NSCalendarUnitHour, fromDate = NSDate()).toInt()

    actual fun nowEpochMillis(): Long =
        (NSDate().timeIntervalSince1970 * 1000.0).toLong()

    actual fun monotonicMs(): Long =
        (NSProcessInfo.processInfo.systemUptime * 1000.0).toLong()
}

@OptIn(ExperimentalForeignApi::class)
actual fun jamSecureRandomHex(byteCount: Int): String {
    val count = byteCount.coerceAtLeast(1)
    val bytes = memScoped {
        val buffer = allocArray<kotlinx.cinterop.ByteVar>(count)
        arc4random_buf(buffer, count.convert())
        buffer.readBytes(count)
    }
    return bytes.joinToString("") {
        (it.toInt() and 0xFF).toString(16).padStart(2, '0')
    }
}

actual object TranslationPlatform {
    // SHA-256 propio en Kotlin: CommonCrypto no se expone de forma
    // estable en los bindings que usamos y esto solo hashea texto
    // corto de caché. Verificado contra vectores conocidos en
    // revisión (abc -> ba7816bf...).
    actual fun sha256Hex(text: String): String =
        Sha256Ios.hash(text.encodeToByteArray())
            .joinToString("") {
                (it.toInt() and 0xFF).toString(16).padStart(2, '0')
            }

    // Bloque 1: la caché de traducciones es local al equipo, así
    // que comprimir/descomprimir en identidad mantiene el ida y
    // vuelta correcto sin traer zlib. Si algún día esa caché se
    // comparte entre plataformas, esto hay que cambiarlo por gzip
    // real antes de leer datos de otro equipo.
    actual fun gzipCompress(bytes: ByteArray): ByteArray = bytes

    actual fun gzipDecompress(bytes: ByteArray): ByteArray? = bytes
}

private object Sha256Ios {
    private val K = intArrayOf(
        0x428a2f98, 0x71374491, 0xb5c0fbcf.toInt(), 0xe9b5dba5.toInt(),
        0x3956c25b, 0x59f111f1, 0x923f82a4.toInt(), 0xab1c5ed5.toInt(),
        0xd807aa98.toInt(), 0x12835b01, 0x243185be, 0x550c7dc3,
        0x72be5d74, 0x80deb1fe.toInt(), 0x9bdc06a7.toInt(), 0xc19bf174.toInt(),
        0xe49b69c1.toInt(), 0xefbe4786.toInt(), 0x0fc19dc6, 0x240ca1cc,
        0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        0x983e5152.toInt(), 0xa831c66d.toInt(), 0xb00327c8.toInt(), 0xbf597fc7.toInt(),
        0xc6e00bf3.toInt(), 0xd5a79147.toInt(), 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13,
        0x650a7354, 0x766a0abb, 0x81c2c92e.toInt(), 0x92722c85.toInt(),
        0xa2bfe8a1.toInt(), 0xa81a664b.toInt(), 0xc24b8b70.toInt(), 0xc76c51a3.toInt(),
        0xd192e819.toInt(), 0xd6990624.toInt(), 0xf40e3585.toInt(), 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5,
        0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3.toInt(),
        0x748f82ee.toInt(), 0x78a5636f, 0x84c87814.toInt(), 0x8cc70208.toInt(),
        0x90befffa.toInt(), 0xa4506ceb.toInt(), 0xbef9a3f7.toInt(), 0xc67178f2.toInt().toInt()
    )

    fun hash(input: ByteArray): ByteArray {
        var h0 = 0x6a09e667; var h1 = 0xbb67ae85.toInt()
        var h2 = 0x3c6ef372; var h3 = 0xa54ff53a.toInt()
        var h4 = 0x510e527f; var h5 = 0x9b05688c.toInt()
        var h6 = 0x1f83d9ab; var h7 = 0x5be0cd19

        val bitLength = input.size.toLong() * 8
        val paddedSize = ((input.size + 9 + 63) / 64) * 64
        val padded = ByteArray(paddedSize)
        input.copyInto(padded)
        padded[input.size] = 0x80.toByte()
        for (i in 0 until 8) {
            padded[paddedSize - 1 - i] =
                (bitLength ushr (8 * i)).toByte()
        }

        val w = IntArray(64)
        var offset = 0
        while (offset < paddedSize) {
            for (i in 0 until 16) {
                val j = offset + i * 4
                w[i] = ((padded[j].toInt() and 0xFF) shl 24) or
                    ((padded[j + 1].toInt() and 0xFF) shl 16) or
                    ((padded[j + 2].toInt() and 0xFF) shl 8) or
                    (padded[j + 3].toInt() and 0xFF)
            }
            for (i in 16 until 64) {
                val s0 = w[i - 15].rotateRight(7) xor
                    w[i - 15].rotateRight(18) xor (w[i - 15] ushr 3)
                val s1 = w[i - 2].rotateRight(17) xor
                    w[i - 2].rotateRight(19) xor (w[i - 2] ushr 10)
                w[i] = w[i - 16] + s0 + w[i - 7] + s1
            }
            var a = h0; var b = h1; var c = h2; var d = h3
            var e = h4; var f = h5; var g = h6; var h = h7
            for (i in 0 until 64) {
                val s1 = e.rotateRight(6) xor e.rotateRight(11) xor
                    e.rotateRight(25)
                val ch = (e and f) xor (e.inv() and g)
                val temp1 = h + s1 + ch + K[i] + w[i]
                val s0 = a.rotateRight(2) xor a.rotateRight(13) xor
                    a.rotateRight(22)
                val maj = (a and b) xor (a and c) xor (b and c)
                val temp2 = s0 + maj
                h = g; g = f; f = e; e = d + temp1
                d = c; c = b; b = a; a = temp1 + temp2
            }
            h0 += a; h1 += b; h2 += c; h3 += d
            h4 += e; h5 += f; h6 += g; h7 += h
            offset += 64
        }

        val out = ByteArray(32)
        val hs = intArrayOf(h0, h1, h2, h3, h4, h5, h6, h7)
        for (i in hs.indices) {
            out[i * 4] = (hs[i] ushr 24).toByte()
            out[i * 4 + 1] = (hs[i] ushr 16).toByte()
            out[i * 4 + 2] = (hs[i] ushr 8).toByte()
            out[i * 4 + 3] = hs[i].toByte()
        }
        return out
    }
}
