// Actualizaciones delta: manifiesto en GitHub Pages, parches por
// entrada de ZIP entre APKs y reconstrucción byte a byte con
// verificación SHA-256 antes de lanzar el instalador del sistema.
// Endurecido (auditoría 1.6.0): hash SHA-256 obligatorio en
// manifiesto/APK/parche (sin hash no se instala), solo HTTPS y
// hosts permitidos también tras redirects, versionCode mayor y
// huella del certificado firmante iguales a la instalada antes
// del instalador, topes de bytes/entradas/salida según el
// manifiesto y chequeo de espacio libre antes de descargar o
// reconstruir. La guardada sigue siendo el método principal.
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
import android.os.StatFs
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

/** SHA-256 válido: 64 hex en minúscula (se normaliza). */
internal fun validSha256(value: String?): String? {
    val normalized = value?.trim()?.lowercase() ?: return null
    return normalized.takeIf {
        it.length == 64 && it.all { c ->
            c in '0'..'9' || c in 'a'..'f'
        }
    }
}

/** Hosts desde los que puede venir manifiesto/APK/parche. */
private val UPDATE_ALLOWED_HOSTS = setOf(
    "dah3l.github.io",
    "github.com",
    "api.github.com",
    "objects.githubusercontent.com",
    "release-assets.githubusercontent.com",
    "auralplayer.onrender.com"
)

/** Solo HTTPS y host permitido (también en cada redirect). */
internal fun isAllowedUpdateUrl(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    return try {
        val url = URL(raw.trim())
        val host = url.host.lowercase()
        url.protocol == "https" &&
            (host in UPDATE_ALLOWED_HOSTS ||
                host.endsWith(".githubusercontent.com"))
    } catch (_: Exception) {
        false
    }
}

// Topes sanos: una APK de Aural ronda decenas de MB; nada de
// descargas ni salidas sin límite aunque el manifiesto mienta.
private const val MAX_UPDATE_APK_BYTES = 500L * 1024 * 1024
private const val MAX_UPDATE_MANIFEST_BYTES = 256L * 1024
private const val MAX_DELTA_ENTRIES = 10_000

fun parseUpdateManifest(body: String): UpdateManifest? {
    return try {
        val json = JSONObject(body)
        val apk = json.optJSONObject("apk") ?: return null
        val apkUrl = apk.optString("url")
        // Sin hash válido, sin tamaño sano o fuera de los
        // hosts permitidos, el manifiesto no sirve: no se
        // ofrece ni se instala nada desde él.
        val apkSha256 = validSha256(apk.optString("sha256"))
            ?: return null
        val apkSize = apk.optLong("size")
        if (!isAllowedUpdateUrl(apkUrl) ||
            apkSize <= 0L || apkSize > MAX_UPDATE_APK_BYTES
        ) {
            return null
        }
        val patches = mutableListOf<ManifestPatch>()
        val arr = json.optJSONArray("patches")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val patchUrl = item.optString("url")
                val patchSha256 =
                    validSha256(item.optString("sha256"))
                val patchSize = item.optLong("size")
                val fromVersion = item.optString("fromVersion")
                // Parche sin hash/host/tamaño sanos: fuera.
                if (fromVersion.isBlank() ||
                    patchSha256 == null ||
                    !isAllowedUpdateUrl(patchUrl) ||
                    patchSize <= 0L ||
                    patchSize > MAX_UPDATE_APK_BYTES
                ) {
                    continue
                }
                patches += ManifestPatch(
                    fromVersion = fromVersion,
                    url = patchUrl,
                    sha256 = patchSha256,
                    size = patchSize
                )
            }
        }
        UpdateManifest(
            version = json.optString("version"),
            apkUrl = apkUrl,
            apkSha256 = apkSha256,
            apkSize = apkSize,
            patches = patches
        ).takeIf { it.version.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

/**
 * GET seguro: HTTPS + host permitido en la URL inicial y en
 * cada redirect (máx. 5, sin bajar a HTTP), con tope de bytes
 * leídos. Devuelve la conexión lista para leer o null.
 */
private fun openAllowedUpdateConnection(
    rawUrl: String,
    connectTimeoutMs: Int,
    readTimeoutMs: Int
): HttpURLConnection? {
    var current = rawUrl
    repeat(6) {
        if (!isAllowedUpdateUrl(current)) return null
        val connection = URL(current).openConnection()
            as HttpURLConnection
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", "AuralPlayer")
        connection.connectTimeout = connectTimeoutMs
        connection.readTimeout = readTimeoutMs
        connection.instanceFollowRedirects = false
        val code = connection.responseCode
        if (code in 300..399) {
            val location = connection
                .getHeaderField("Location")
            connection.disconnect()
            if (location.isNullOrBlank()) return null
            // Redirect relativo se resuelve contra la actual;
            // el siguiente ciclo valida HTTPS + host otra vez.
            current = URL(URL(current), location).toString()
            return@repeat
        }
        if (code != HttpURLConnection.HTTP_OK) {
            connection.disconnect()
            return null
        }
        return connection
    }
    return null
}

/** Espacio libre suficiente en el volumen de [dir]. */
private fun hasFreeSpace(dir: File, neededBytes: Long): Boolean {
    return try {
        val available = StatFs(dir.absolutePath).availableBytes
        available > neededBytes + 16L * 1024 * 1024
    } catch (_: Exception) {
        false
    }
}

suspend fun fetchUpdateManifest(): UpdateManifest? = withContext(Dispatchers.IO) {
    try {
        val connection = openAllowedUpdateConnection(
            UPDATE_MANIFEST_URL, 10_000, 15_000
        ) ?: return@withContext null
        try {
            val bytes = connection.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                val out = java.io.ByteArrayOutputStream()
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    if (out.size() > MAX_UPDATE_MANIFEST_BYTES) {
                        return@withContext null
                    }
                }
                out.toByteArray()
            }
            parseUpdateManifest(String(bytes, Charsets.UTF_8))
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
                if (entries.size >= MAX_DELTA_ENTRIES) return null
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
    expectedOutputBytes: Long,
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
            if (entries.length() > MAX_DELTA_ENTRIES ||
                expectedOutputBytes <= 0L ||
                expectedOutputBytes > MAX_UPDATE_APK_BYTES
            ) {
                return false
            }
            // Hash de salida obligatorio y válido en la
            // cabecera del parche: sin él no se reconstruye.
            val expectedHash = validSha256(
                header.optString("sha256")
            ) ?: return false
            val digest = MessageDigest.getInstance("SHA-256")
            RandomAccessFile(installedApk, "r").use { installed ->
                java.io.BufferedOutputStream(
                    java.io.FileOutputStream(outputFile)
                ).use { raw ->
                    val output = java.security.DigestOutputStream(raw, digest)
                    var writtenBytes = 0L
                    for (index in 0 until entries.length()) {
                        if (!shouldContinue()) return false
                        val entry = entries.optJSONObject(index) ?: return false
                        val name = entry.optString("name")
                        // Tope de salida según el manifiesto:
                        // ni una entrada de más que lo anunciado.
                        val entryLength = when (
                            entry.optString("source")
                        ) {
                            "old" -> ranges[name]?.let {
                                it.last - it.first + 1
                            } ?: return false
                            "new" -> entry.optLong("length", -1L)
                            else -> return false
                        }
                        if (entryLength < 0L ||
                            writtenBytes + entryLength >
                            expectedOutputBytes
                        ) {
                            return false
                        }
                        writtenBytes += entryLength
                        val ok = when (entry.optString("source")) {
                            "old" -> {
                                val range = ranges[name] ?: return false
                                copyRange(
                                    installed, range.first,
                                    range.last - range.first + 1, output,
                                    shouldContinue
                                )
                            }
                            "new" -> {
                                val offset = entry.optLong(
                                    "offset", -1L
                                )
                                if (offset < 0L ||
                                    payloadStart + offset +
                                    entryLength > patch.length()
                                ) {
                                    false
                                } else {
                                    copyRange(
                                        patch,
                                        payloadStart + offset,
                                        entryLength,
                                        output,
                                        shouldContinue
                                    )
                                }
                            }
                            else -> false
                        }
                        if (!ok) return false
                    }
                    val tailOffset = header.optLong(
                        "tailOffset", -1L
                    )
                    val tailLength = header.optLong(
                        "tailLength", -1L
                    )
                    if (tailOffset < 0L || tailLength < 0L ||
                        writtenBytes + tailLength !=
                        expectedOutputBytes ||
                        payloadStart + tailOffset + tailLength >
                        patch.length()
                    ) {
                        return false
                    }
                    val tailOk = copyRange(
                        patch,
                        payloadStart + tailOffset,
                        tailLength,
                        output,
                        shouldContinue
                    )
                    if (!tailOk) return false
                    output.flush()
                }
            }
            digestHex(digest) == expectedHash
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
    expectedBytes: Long,
    onProgress: (Float) -> Unit,
    shouldContinue: () -> Boolean = { true }
): String? {
    if (expectedBytes <= 0L ||
        expectedBytes > MAX_UPDATE_APK_BYTES
    ) {
        return null
    }
    // Espacio libre antes de bajar ni un byte.
    target.parentFile?.let { dir ->
        if (!hasFreeSpace(dir, expectedBytes)) return null
    }
    val connection = try {
        openAllowedUpdateConnection(url, 15_000, 30_000)
    } catch (_: Exception) {
        null
    } ?: return null
    try {
        val total = connection.contentLengthLong
        if (total > expectedBytes) return null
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
                    downloaded += read
                    // Ni un byte más que lo anunciado en el
                    // manifiesto.
                    if (downloaded > expectedBytes) return null
                    output.write(buffer, 0, read)
                    onProgress(
                        downloaded.toFloat() / expectedBytes
                    )
                }
                output.flush()
            }
        }
        // Tamaño exacto: truncada o de más no vale.
        if (target.length() != expectedBytes) return null
        return digestHex(digest)
    } catch (_: Exception) {
        return null
    } finally {
        connection.disconnect()
    }
}

/**
 * Actualización ya descargada y guardada en almacenamiento
 * local (filesDir, no caché: el sistema no la borra): se
 * puede instalar más tarde sin volver a descargar. Solo hay
 * UNA guardada; al preparar una versión más nueva, la
 * anterior se reemplaza al quedar la nueva verificada.
 */
data class SavedUpdate(
    val version: String,
    val apkSha256: String,
    val savedAtMs: Long,
    val file: File
)

private fun savedUpdateDir(context: Context): File =
    File(context.filesDir, "updates").apply { mkdirs() }

private fun savedUpdateMetaFile(context: Context): File =
    File(savedUpdateDir(context), "saved-update.json")

private fun savedApkFile(context: Context, version: String): File =
    File(savedUpdateDir(context), "auralplayer-$version.apk")

/** Borra la guardada (archivo + metadatos). */
fun clearSavedUpdate(context: Context) {
    runCatching {
        val dir = savedUpdateDir(context)
        dir.listFiles()?.forEach { file ->
            if (file.name.startsWith("auralplayer-") ||
                file.name == "saved-update.json"
            ) {
                file.delete()
            }
        }
    }
}

/**
 * La actualización guardada, si sigue siendo más nueva que
 * la instalada. Si ya se instaló (o el archivo desapareció)
 * se limpia sola y devuelve null.
 */
fun savedUpdate(context: Context): SavedUpdate? {
    return try {
        val metaFile = savedUpdateMetaFile(context)
        if (!metaFile.exists()) return null
        val json = JSONObject(metaFile.readText())
        val version = json.optString("version")
        val sha256 = validSha256(json.optString("sha256"))
        if (version.isBlank() || sha256 == null) {
            clearSavedUpdate(context)
            return null
        }
        if (!isNewerVersion(version, installedVersionName(context))) {
            clearSavedUpdate(context)
            return null
        }
        val file = savedApkFile(context, version)
        if (!file.exists() || file.length() <= 0L) {
            clearSavedUpdate(context)
            return null
        }
        SavedUpdate(
            version = version,
            apkSha256 = sha256,
            savedAtMs = json.optLong("savedAtMs", 0L),
            file = file
        )
    } catch (_: Exception) {
        null
    }
}

private fun sha256File(file: File): String? {
    return try {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        digestHex(digest)
    } catch (_: Exception) {
        null
    }
}

/**
 * Verifica la guardada ANTES de instalar: SHA-256 completo
 * contra el guardado (y contra el del manifiesto si viene)
 * y que el paquete archivado sea Aural en esa versión. Si
 * algo no cuadra devuelve false y quien llama la borra: una
 * guardada corrupta nunca llega al instalador.
 */
/** Huellas SHA-256 de los certificados firmantes. */
private fun signingFingerprints(
    info: android.content.pm.PackageInfo
): Set<String> {
    val signatures = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
    ) {
        info.signingInfo?.apkContentsSigners?.toList()
            .orEmpty()
    } else {
        @Suppress("DEPRECATION")
        info.signatures?.toList().orEmpty()
    }
    return signatures.map { signature ->
        MessageDigest.getInstance("SHA-256")
            .digest(signature.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }.toSet()
}

private fun verifySavedApk(
    context: Context,
    saved: SavedUpdate,
    expectedSha256: String?
): Boolean {
    // Hash obligatorio: sin hash del manifiesto/guardada no
    // se instala, aunque el archivo parezca bueno.
    val expected = validSha256(expectedSha256) ?: return false
    if (validSha256(saved.apkSha256) == null) return false
    val hash = sha256File(saved.file) ?: return false
    if (hash != saved.apkSha256 || hash != expected) {
        return false
    }
    return try {
        val pm = context.packageManager
        val flags = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        ) {
            android.content.pm.PackageManager
                .GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            android.content.pm.PackageManager.GET_SIGNATURES
        }
        val archive = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            pm.getPackageArchiveInfo(
                saved.file.absolutePath,
                android.content.pm.PackageManager
                    .PackageInfoFlags.of(flags.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(
                saved.file.absolutePath, flags
            )
        } ?: return false
        val installed = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            pm.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager
                    .PackageInfoFlags.of(flags.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, flags)
        }
        val archiveCode = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        ) {
            archive.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        val installedCode = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        ) {
            installed.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            installed.versionCode.toLong()
        }
        val archiveSigners = signingFingerprints(archive)
        val installedSigners = signingFingerprints(installed)
        archive.packageName == context.packageName &&
            archive.versionName == saved.version &&
            archiveCode > installedCode &&
            archiveSigners.isNotEmpty() &&
            archiveSigners == installedSigners
    } catch (_: Exception) {
        false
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

        // Ya descargada antes y guardada en local: verificar
        // (SHA-256 + paquete/versión) e instalar sin volver
        // a descargar ni un byte. Si la verificación falla,
        // la guardada se borra y se descarga de nuevo.
        // Sin hash de APK válido no hay instalación en la
        // app (la guardada lo trae de su manifiesto; el
        // enlace externo de GitHub/Apklis es otra vía).
        val expectedApkSha256 = validSha256(info.apkSha256)
            ?: return@withContext null
        val saved = savedUpdate(context)
        if (saved != null && saved.version == info.version) {
            if (verifySavedApk(
                    context, saved, expectedApkSha256
                )
            ) {
                onProgress(1f)
                return@withContext saved.file
            }
            clearSavedUpdate(context)
            if (info.patchUrl.isNullOrBlank() &&
                info.apkUrl.isNullOrBlank()
            ) {
                return@withContext null
            }
        }

        // Descarga a temporal en filesDir (almacenamiento
        // local persistente, no caché): solo al quedar
        // verificada se convierte en la guardada, reemplazando
        // cualquier versión anterior guardada. Si la descarga
        // de la nueva falla, la anterior sigue intacta.
        val dir = savedUpdateDir(context)
        val tempFile = File(
            dir, "auralplayer-${info.version}.apk.part"
        )
        fun fullApk(): Boolean {
            if (!active() || info.apkUrl.isNullOrBlank()) {
                return false
            }
            val hash = downloadToFile(
                info.apkUrl, tempFile, info.apkSizeBytes,
                onProgress
            ) { active() } ?: return false
            return hash == expectedApkSha256
        }
        fun patchedApk(): Boolean {
            if (!active() || info.patchUrl.isNullOrBlank()) {
                return false
            }
            // Parche sin hash válido: ni se descarga.
            val expectedPatchSha256 =
                validSha256(info.patchSha256) ?: return false
            if (info.apkSizeBytes <= 0L) return false
            // Espacio para parche + APK reconstruida antes
            // de descargar.
            if (!hasFreeSpace(
                    dir, info.patchSize + info.apkSizeBytes
                )
            ) {
                return false
            }
            val patchFile = File(
                dir, "auralplayer-${info.version}.adl1.part"
            )
            val patchHash = downloadToFile(
                info.patchUrl, patchFile, info.patchSize,
                onProgress
            ) { active() }
            if (patchHash == null ||
                patchHash != expectedPatchSha256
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
                installed, patchFile, tempFile,
                info.apkSizeBytes
            ) { active() }
            patchFile.delete()
            return ok
        }
        // Si la vía del parche falla (descarga corrupta, hash que
        // no cuadra, reconstrucción rota), se reintenta con la
        // APK completa del manifiesto antes de rendirse. Si el
        // usuario canceló, no se reintenta nada.
        val prepared = patchedApk() ||
            (active() && fullApk())
        if (!prepared || !active()) {
            tempFile.delete()
            return@withContext null
        }
        // Verificación final y guardado: hash completo contra
        // el manifiesto si lo trae, paquete/versión del
        // archivo, y solo entonces reemplaza a la anterior.
        val hash = sha256File(tempFile)
        if (hash == null || hash != expectedApkSha256) {
            tempFile.delete()
            return@withContext null
        }
        val finalFile = savedApkFile(context, info.version)
        if (finalFile.exists()) finalFile.delete()
        if (!tempFile.renameTo(finalFile)) {
            tempFile.delete()
            return@withContext null
        }
        val candidate = SavedUpdate(
            version = info.version,
            apkSha256 = hash,
            savedAtMs = System.currentTimeMillis(),
            file = finalFile
        )
        if (!verifySavedApk(
                context, candidate, expectedApkSha256
            )
        ) {
            finalFile.delete()
            return@withContext null
        }
        savedUpdateMetaFile(context).writeText(
            JSONObject()
                .put("version", info.version)
                .put("sha256", hash)
                .put("savedAtMs", candidate.savedAtMs)
                .toString()
        )
        // Una sola guardada: fuera versiones anteriores y
        // temporales de descargas viejas.
        dir.listFiles()?.forEach { file ->
            if (file != finalFile &&
                file.name != "saved-update.json" &&
                file.name.startsWith("auralplayer-")
            ) {
                file.delete()
            }
        }
        onProgress(1f)
        finalFile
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
