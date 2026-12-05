// Actualizaciones delta: manifiesto en GitHub Pages, parches por
// entrada de ZIP entre APKs y reconstrucción byte a byte con
// verificación SHA-256 antes de lanzar el instalador del sistema.
package com.aural.player.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

// La URL sale del build type: release lee el manifiesto de
// producción y debug el de prueba (manifest-debug.json).
val UPDATE_MANIFEST_URL: String =
    com.aural.player.BuildConfig.UPDATE_MANIFEST_URL

/** Manifiesto de actualización publicado junto a cada release. */
data class UpdateManifest(
    val version: String,
    val apkUrl: String,
    val apkSha256: String,
    val apkSize: Long,
    val patches: List<ManifestPatch>
)

data class ManifestPatch(
    val fromVersion: String,
    val url: String,
    val sha256: String,
    val size: Long
)

fun parseUpdateManifest(body: String): UpdateManifest? {
    return try {
        val json = JSONObject(body)
        val apk = json.optJSONObject("apk") ?: return null
        val patches = mutableListOf<ManifestPatch>()
        val arr = json.optJSONArray("patches")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                patches += ManifestPatch(
                    fromVersion = item.optString("fromVersion"),
                    url = item.optString("url"),
                    sha256 = item.optString("sha256"),
                    size = item.optLong("size")
                )
            }
        }
        UpdateManifest(
            version = json.optString("version"),
            apkUrl = apk.optString("url"),
            apkSha256 = apk.optString("sha256"),
            apkSize = apk.optLong("size"),
            patches = patches
        ).takeIf { it.version.isNotBlank() && it.apkUrl.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

suspend fun fetchUpdateManifest(): UpdateManifest? = withContext(Dispatchers.IO) {
    try {
        val connection = URL(UPDATE_MANIFEST_URL).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", "AuralPlayer")
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext null
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parseUpdateManifest(body)
        } finally {
            connection.disconnect()
        }
    } catch (_: Exception) {
        null
    }
}

private fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it) }

private fun readIntBE(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and 0xFF) shl 24) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
        (bytes[offset + 3].toInt() and 0xFF)

private fun readShortLE(bytes: ByteArray, offset: Int): Int =
    (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)

private fun readIntLE(bytes: ByteArray, offset: Int): Int =
    (bytes[offset].toInt() and 0xFF) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 3].toInt() and 0xFF) shl 24)

/** Rangos [inicio, fin) de cada segmento (cabecera local + datos)
 *  de un APK, por nombre, leyendo solo el directorio central. */
private fun apkSegmentRanges(apk: File): Map<String, LongRange>? {
    return try {
        RandomAccessFile(apk, "r").use { raf ->
            val length = raf.length()
            if (length < 22) return null
            val tailSize = minOf(length, 64 * 1024 + 22L).toInt()
            val tail = ByteArray(tailSize)
            raf.seek(length - tailSize)
            raf.readFully(tail)
            var eocd = -1
            var i = tailSize - 22
            while (i >= 0) {
                if (tail[i] == 0x50.toByte() && tail[i + 1] == 0x4B.toByte() &&
                    tail[i + 2] == 0x05.toByte() && tail[i + 3] == 0x06.toByte()
                ) {
                    eocd = i
                    break
                }
                i--
            }
            if (eocd < 0) return null
            val cdSize = readIntLE(tail, eocd + 12).toLong() and 0xFFFFFFFFL
            val cdOffset = readIntLE(tail, eocd + 16).toLong() and 0xFFFFFFFFL
            if (cdOffset < 0 || cdOffset + cdSize > length) return null
            val entries = mutableListOf<Pair<String, Long>>()
            var pos = cdOffset
            val header = ByteArray(46)
            while (pos + 46 <= cdOffset + cdSize) {
                raf.seek(pos)
                raf.readFully(header)
                if (!(header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
                        header[2] == 0x01.toByte() && header[3] == 0x02.toByte())
                ) break
                val nameLen = readShortLE(header, 28)
                val extraLen = readShortLE(header, 30)
                val commentLen = readShortLE(header, 32)
                val localOffset = readIntLE(header, 42).toLong() and 0xFFFFFFFFL
                val nameBytes = ByteArray(nameLen)
                raf.readFully(nameBytes)
                entries += String(nameBytes, Charsets.UTF_8) to localOffset
                pos += 46L + nameLen + extraLen + commentLen
            }
            val sorted = entries.sortedBy { it.second }
            val ranges = mutableMapOf<String, LongRange>()
            for (index in sorted.indices) {
                val (name, offset) = sorted[index]
                val end = if (index + 1 < sorted.size) {
                    sorted[index + 1].second
                } else {
                    cdOffset
                }
                if (offset < 0 || end < offset || end > length) return null
                ranges[name] = offset until end
            }
            ranges
        }
    } catch (_: Exception) {
        null
    }
}

private fun copyRange(
    source: RandomAccessFile,
    start: Long,
    length: Long,
    output: java.io.OutputStream,
    shouldContinue: () -> Boolean = { true }
): Boolean {
    if (start < 0 || length < 0 || start + length > source.length()) return false
    source.seek(start)
    val buffer = ByteArray(64 * 1024)
    var remaining = length
    while (remaining > 0) {
        if (!shouldContinue()) return false
        val read = source.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
        if (read <= 0) return false
        output.write(buffer, 0, read)
        remaining -= read
    }
    return true
}

private fun digestHex(digest: MessageDigest): String =
    digest.digest().joinToString("") { "%02x".format(it) }

/** Reconstruye el APK nuevo en disco desde el instalado y el
 *  parche ADL1, sin cargar archivos completos en memoria. */
private fun applyDeltaPatchToFile(
    installedApk: File,
    patchFile: File,
    outputFile: File,
    shouldContinue: () -> Boolean = { true }
): Boolean {
    return try {
        RandomAccessFile(patchFile, "r").use { patch ->
            if (patch.length() < 8) return false
            val magic = ByteArray(8)
            patch.readFully(magic)
            if (!(magic[0] == 'A'.code.toByte() && magic[1] == 'D'.code.toByte() &&
                    magic[2] == 'L'.code.toByte() && magic[3] == '1'.code.toByte())
            ) return false
            val headerLength = readIntBE(magic, 4)
            if (headerLength <= 0 || headerLength > 16 * 1024 * 1024 ||
                8L + headerLength > patch.length()
            ) return false
            val headerBytes = ByteArray(headerLength)
            patch.readFully(headerBytes)
            val header = JSONObject(String(headerBytes, Charsets.UTF_8))
            val payloadStart = 8L + headerLength
            val ranges = apkSegmentRanges(installedApk) ?: return false
            val entries = header.optJSONArray("entries") ?: return false
            val digest = MessageDigest.getInstance("SHA-256")
            RandomAccessFile(installedApk, "r").use { installed ->
                java.io.BufferedOutputStream(
                    java.io.FileOutputStream(outputFile)
                ).use { raw ->
                    val output = java.security.DigestOutputStream(raw, digest)
                    for (index in 0 until entries.length()) {
                        if (!shouldContinue()) return false
                        val entry = entries.optJSONObject(index) ?: return false
                        val name = entry.optString("name")
                        val ok = when (entry.optString("source")) {
                            "old" -> {
                                val range = ranges[name] ?: return false
                                copyRange(
                                    installed, range.first,
                                    range.last - range.first + 1, output,
                                    shouldContinue
                                )
                            }
                            "new" -> copyRange(
                                patch,
                                payloadStart + entry.optInt("offset"),
                                entry.optInt("length").toLong(),
                                output,
                                shouldContinue
                            )
                            else -> false
                        }
                        if (!ok) return false
                    }
                    val tailOk = copyRange(
                        patch,
                        payloadStart + header.optInt("tailOffset"),
                        header.optInt("tailLength").toLong(),
                        output,
                        shouldContinue
                    )
                    if (!tailOk) return false
                    output.flush()
                }
            }
            val expected = header.optString("sha256")
            expected.isNotBlank() && digestHex(digest) == expected
        }
    } catch (_: Exception) {
        false
    }
}

/** Descarga a un archivo calculando su SHA-256 al vuelo.
 *  Devuelve el hash o null si la descarga falló. */
private fun downloadToFile(
    url: String,
    target: File,
    onProgress: (Float) -> Unit,
    shouldContinue: () -> Boolean = { true }
): String? {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", "AuralPlayer")
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
        val total = connection.contentLengthLong
        val digest = MessageDigest.getInstance("SHA-256")
        connection.inputStream.use { input ->
            java.io.BufferedOutputStream(
                java.io.FileOutputStream(target)
            ).use { raw ->
                val output = java.security.DigestOutputStream(raw, digest)
                val buffer = ByteArray(64 * 1024)
                var downloaded = 0L
                while (true) {
                    if (!shouldContinue()) return null
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    downloaded += read
                    if (total > 0L) onProgress(downloaded.toFloat() / total)
                }
                output.flush()
            }
        }
        return digestHex(digest)
    } catch (_: Exception) {
        return null
    } finally {
        connection.disconnect()
    }
}

/**
 * Descarga el parche (o la APK completa si no hay parche para
 * esta versión), reconstruye y verifica. Devuelve el archivo
 * listo para instalar, o null si algo falló.
 */
suspend fun prepareUpdateApk(
    context: Context,
    info: UpdateInfo,
    onProgress: (Float) -> Unit
): File? = withContext(Dispatchers.IO) {
    try {
        val job = kotlinx.coroutines.currentCoroutineContext()[
            kotlinx.coroutines.Job
        ]
        fun active(): Boolean = job?.isActive != false
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(dir, "auralplayer-${info.version}.apk")
        fun fullApk(): Boolean {
            if (!active() || info.apkUrl.isNullOrBlank()) return false
            val hash = downloadToFile(info.apkUrl, file, onProgress) { active() }
                ?: return false
            return info.apkSha256.isNullOrBlank() || hash == info.apkSha256
        }
        fun patchedApk(): Boolean {
            if (!active() || info.patchUrl.isNullOrBlank()) return false
            val patchFile = File(dir, "auralplayer-${info.version}.adl1")
            val patchHash = downloadToFile(
                info.patchUrl, patchFile, onProgress
            ) { active() }
            if (patchHash == null) {
                patchFile.delete()
                return false
            }
            if (!info.patchSha256.isNullOrBlank() &&
                patchHash != info.patchSha256
            ) {
                patchFile.delete()
                return false
            }
            if (!active()) {
                patchFile.delete()
                return false
            }
            val installed = File(context.applicationInfo.sourceDir)
            val ok = applyDeltaPatchToFile(
                installed, patchFile, file
            ) { active() }
            patchFile.delete()
            return ok
        }
        // Si la vía del parche falla (descarga corrupta, hash que
        // no cuadra, reconstrucción rota), se reintenta con la
        // APK completa del manifiesto antes de rendirse. Si el
        // usuario canceló, no se reintenta nada.
        val patched = patchedApk()
        if (patched) {
            file
        } else if (active() && fullApk()) {
            file
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }
}

/** ¿Puede la app pedir instalar paquetes? (Android 8+ lo regula). */
fun canInstallPackages(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
        context.packageManager.canRequestPackageInstalls()

/** Abre el ajuste para permitir instalar desde Aural. */
fun openInstallPermissionSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val intent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

/** Lanza el instalador del sistema con la APK ya verificada. */
fun launchInstaller(context: Context, apkFile: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apkFile
    )
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
