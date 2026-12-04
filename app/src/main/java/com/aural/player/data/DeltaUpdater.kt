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

/** Segmentos (cabecera local + datos) de un APK, por nombre. */
private fun apkSegments(apk: ByteArray): Map<String, ByteArray>? {
    var eocd = -1
    var i = apk.size - 22
    while (i >= 0) {
        if (apk[i] == 0x50.toByte() && apk[i + 1] == 0x4B.toByte() &&
            apk[i + 2] == 0x05.toByte() && apk[i + 3] == 0x06.toByte()
        ) {
            eocd = i
            break
        }
        i--
    }
    if (eocd < 0) return null
    val cdSize = readIntLE(apk, eocd + 12)
    val cdOffset = readIntLE(apk, eocd + 16)
    val entries = mutableListOf<Pair<String, Int>>()
    var pos = cdOffset
    while (pos < cdOffset + cdSize && pos + 46 <= apk.size) {
        if (!(apk[pos] == 0x50.toByte() && apk[pos + 1] == 0x4B.toByte() &&
                apk[pos + 2] == 0x01.toByte() && apk[pos + 3] == 0x02.toByte())
        ) break
        val nameLen = readShortLE(apk, pos + 28)
        val extraLen = readShortLE(apk, pos + 30)
        val commentLen = readShortLE(apk, pos + 32)
        val localOffset = readIntLE(apk, pos + 42)
        val name = String(apk, pos + 46, nameLen, Charsets.UTF_8)
        entries += name to localOffset
        pos += 46 + nameLen + extraLen + commentLen
    }
    val sorted = entries.sortedBy { it.second }
    val segments = mutableMapOf<String, ByteArray>()
    for (index in sorted.indices) {
        val (name, offset) = sorted[index]
        val end = if (index + 1 < sorted.size) sorted[index + 1].second else cdOffset
        if (offset < 0 || end < offset || end > apk.size) return null
        segments[name] = apk.copyOfRange(offset, end)
    }
    return segments
}

/** Reconstruye el APK nuevo desde el instalado y el parche ADL1. */
fun applyDeltaPatch(installedApk: ByteArray, patch: ByteArray): ByteArray? {
    return try {
        if (patch.size < 8) return null
        if (!(patch[0] == 'A'.code.toByte() && patch[1] == 'D'.code.toByte() &&
                patch[2] == 'L'.code.toByte() && patch[3] == '1'.code.toByte())
        ) return null
        val headerLength = readIntBE(patch, 4)
        if (headerLength <= 0 || 8 + headerLength > patch.size) return null
        val header = JSONObject(String(patch, 8, headerLength, Charsets.UTF_8))
        val payloadStart = 8 + headerLength
        val oldSegments = apkSegments(installedApk) ?: return null
        val output = java.io.ByteArrayOutputStream()
        val entries = header.optJSONArray("entries") ?: return null
        for (index in 0 until entries.length()) {
            val entry = entries.optJSONObject(index) ?: return null
            val name = entry.optString("name")
            when (entry.optString("source")) {
                "old" -> output.write(oldSegments[name] ?: return null)
                "new" -> {
                    val offset = payloadStart + entry.optInt("offset")
                    val length = entry.optInt("length")
                    if (offset < 0 || length < 0 || offset + length > patch.size) {
                        return null
                    }
                    output.write(patch, offset, length)
                }
                else -> return null
            }
        }
        val tailOffset = payloadStart + header.optInt("tailOffset")
        val tailLength = header.optInt("tailLength")
        if (tailOffset < 0 || tailLength < 0 || tailOffset + tailLength > patch.size) {
            return null
        }
        output.write(patch, tailOffset, tailLength)
        val rebuilt = output.toByteArray()
        val expected = header.optString("sha256")
        if (expected.isBlank() || sha256Hex(rebuilt) != expected) null else rebuilt
    } catch (_: Exception) {
        null
    }
}

private fun downloadBytes(
    url: String,
    onProgress: (Float) -> Unit
): ByteArray? {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", "AuralPlayer")
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
        val total = connection.contentLengthLong
        val output = java.io.ByteArrayOutputStream()
        connection.inputStream.use { input ->
            val buffer = ByteArray(64 * 1024)
            var downloaded = 0L
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                output.write(buffer, 0, read)
                downloaded += read
                if (total > 0L) onProgress(downloaded.toFloat() / total)
            }
        }
        return output.toByteArray()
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
        suspend fun fullApkBytes(): ByteArray? {
            if (info.apkUrl.isNullOrBlank()) return null
            val full = downloadBytes(info.apkUrl, onProgress) ?: return null
            if (!info.apkSha256.isNullOrBlank() &&
                sha256Hex(full) != info.apkSha256
            ) return null
            return full
        }
        suspend fun patchedApkBytes(): ByteArray? {
            if (info.patchUrl.isNullOrBlank()) return null
            val patch = downloadBytes(info.patchUrl, onProgress) ?: return null
            if (!info.patchSha256.isNullOrBlank() &&
                sha256Hex(patch) != info.patchSha256
            ) return null
            val installed = File(context.applicationInfo.sourceDir).readBytes()
            return applyDeltaPatch(installed, patch)
        }
        // Si la vía del parche falla (descarga corrupta, hash que
        // no cuadra, reconstrucción rota), se reintenta con la
        // APK completa del manifiesto antes de rendirse.
        val apkBytes: ByteArray = patchedApkBytes() ?: fullApkBytes()
            ?: return@withContext null
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(dir, "auralplayer-${info.version}.apk")
        file.writeBytes(apkBytes)
        file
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
