// Aviso de nueva versión: consulta el último release de GitHub y lo
// compara con la versión instalada. Sin backend, sin cuentas y sin
// permisos nuevos: usa la conexión que la app ya tiene.
package com.aural.player.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Release publicado en GitHub. */
data class UpdateInfo(
    val version: String,
    val url: String,
    /** Bloque «## Novedades» del cuerpo del release, si lo trae. */
    val novedades: String? = null,
    /** Tamaño de la APK formateado («~35 MB»), si el release trae asset. */
    val apkSize: String? = null,
    /** Parche delta para la versión instalada, si el manifiesto lo trae. */
    val patchUrl: String? = null,
    val patchSha256: String? = null,
    val patchSize: Long = 0L,
    /** APK completa del manifiesto (respaldo sin parche). */
    val apkUrl: String? = null,
    val apkSha256: String? = null,
    /** Tamaño en bytes de la APK completa del manifiesto. */
    val apkSizeBytes: Long = 0L,
    /** Ya está descargada y guardada en local: el botón es
     *  Instalar, sin volver a descargar. */
    val savedApk: Boolean = false
)

/** Extrae la sección «## Novedades» del cuerpo de un release. */
fun parseNovedades(body: String): String? {
    val lines = body.lines()
    val start = lines.indexOfFirst {
        it.trim().equals("## Novedades", ignoreCase = true)
    }
    if (start < 0) return null
    val block = mutableListOf<String>()
    for (i in start + 1 until lines.size) {
        val line = lines[i]
        if (line.trimStart().startsWith("## ")) break
        block.add(line)
    }
    val text = block.joinToString("\n").trim()
    return text.ifBlank { null }
}

/** Tamaño del asset .apk del release, formateado en MB. */
fun parseApkSize(json: JSONObject): String? {
    val assets = json.optJSONArray("assets") ?: return null
    for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val name = asset.optString("name", "")
        if (name.endsWith(".apk", ignoreCase = true)) {
            val bytes = asset.optLong("size", 0L)
            if (bytes <= 0L) return null
            val mb = bytes / 1_000_000.0
            val formatted = String.format(java.util.Locale.US, "%.1f", mb)
                .removeSuffix(".0")
            return "~$formatted MB"
        }
    }
    return null
}

/** Resultado de comprobar si hay una versión más nueva. */
sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(val info: UpdateInfo) : UpdateCheckResult
    data object Error : UpdateCheckResult
}

private const val RELEASES_URL =
    "https://api.github.com/repos/Dah3l/AuralPlayer/releases/latest"

/** Versión instalada (la del build, p. ej. "1.0.3"). */
fun installedVersionName(context: Context): String {
    return try {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        info.versionName ?: "0"
    } catch (e: Exception) {
        "0"
    }
}

/** true si `latest` es más nueva que `current` ("1.0.3" frente a "1.0.2"). */
fun isNewerVersion(latest: String, current: String): Boolean {
    val latestParts = latest.trim().split(".", "-")
    val currentParts = current.trim().split(".", "-")
    val size = maxOf(latestParts.size, currentParts.size)
    for (i in 0 until size) {
        val l = latestParts.getOrNull(i)?.toIntOrNull() ?: 0
        val c = currentParts.getOrNull(i)?.toIntOrNull() ?: 0
        if (l != c) return l > c
    }
    return false
}

/** Novedades, URL y tamaño del último release (null si falla). */
private fun fetchLatestRelease(): Triple<String?, String, String?>? {
    return try {
        val connection = URL(RELEASES_URL).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "AuralPlayer")
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            Triple(
                parseNovedades(json.optString("body", "")),
                json.optString("html_url", ""),
                parseApkSize(json)
            )
        } finally {
            connection.disconnect()
        }
    } catch (_: Exception) {
        null
    }
}

/**
 * Novedades del release de una versión concreta (la instalada,
 * para el modal tras actualizar). Null si no hay release, no
 * trae «## Novedades» o falla la red.
 */
suspend fun fetchReleaseNovedades(version: String): String? =
    withContext(Dispatchers.IO) {
        try {
            val tag = "v" + version.trim().removePrefix("v")
            val connection = URL(
                "https://api.github.com/repos/Dah3l/AuralPlayer" +
                    "/releases/tags/" + tag
            ).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "GET"
                connection.setRequestProperty(
                    "Accept", "application/vnd.github+json"
                )
                connection.setRequestProperty("User-Agent", "AuralPlayer")
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                if (connection.responseCode !=
                    HttpURLConnection.HTTP_OK
                ) {
                    return@withContext null
                }
                val body = connection.inputStream
                    .bufferedReader().use { it.readText() }
                parseNovedades(JSONObject(body).optString("body", ""))
            } finally {
                connection.disconnect()
            }
        } catch (_: Exception) {
            null
        }
    }

/**
 * Consulta el último release. Si no hay internet, GitHub no responde o
 * el formato cambia, devuelve Error: el llamador no debe mostrar nada
 * en el chequeo automático.
 */
suspend fun checkForUpdate(context: Context): UpdateCheckResult =
    withContext(Dispatchers.IO) {
        // Guardada en local de una descarga anterior: si el
        // manifiesto no trae nada más nuevo (o no hay red),
        // se ofrece instalarla sin descargar. Si trae una
        // más nueva, manda la nueva y al descargarla la
        // guardada se reemplaza.
        val saved = savedUpdate(context)
        fun savedResult(saved: SavedUpdate): UpdateCheckResult.Available =
            UpdateCheckResult.Available(
                UpdateInfo(
                    version = saved.version,
                    url = "",
                    apkSize = "~${String.format(java.util.Locale.US, "%.1f", saved.file.length() / 1_000_000.0).removeSuffix(".0")} MB",
                    apkSha256 = saved.apkSha256,
                    apkSizeBytes = saved.file.length(),
                    savedApk = true
                )
            )
        // Primero el manifiesto delta: si trae una versión más
        // nueva, la actualización puede bajar solo el parche.
        val manifest = fetchUpdateManifest()
        if (saved != null &&
            (manifest == null ||
                !isNewerVersion(manifest.version, saved.version))
        ) {
            // Misma versión que la guardada (o sin red): se
            // ofrece la guardada, con novedades del release
            // si se pueden traer sin bloquear la instalación.
            if (manifest != null &&
                !com.aural.player.BuildConfig.DEBUG
            ) {
                val release = fetchLatestRelease()
                return@withContext UpdateCheckResult.Available(
                    savedResult(saved).info.copy(
                        url = release?.second ?: "",
                        novedades = release?.first
                    )
                )
            }
            return@withContext savedResult(saved)
        }
        // En debug manda solo el manifiesto de prueba: nada de
        // ofrecer la release de producción a la app de prueba.
        if (com.aural.player.BuildConfig.DEBUG) {
            if (manifest == null) return@withContext UpdateCheckResult.Error
            if (!isNewerVersion(manifest.version, installedVersionName(context))) {
                return@withContext UpdateCheckResult.UpToDate
            }
            val patch = manifest.patches.firstOrNull {
                it.fromVersion == installedVersionName(context)
            }
            return@withContext UpdateCheckResult.Available(
                UpdateInfo(
                    version = manifest.version,
                    url = manifest.apkUrl,
                    novedades = null,
                    apkSize = patch?.let {
                        "~${String.format(java.util.Locale.US, "%.1f", it.size / 1_000_000.0).removeSuffix(".0")} MB"
                    },
                    patchUrl = patch?.url,
                    patchSha256 = patch?.sha256,
                    patchSize = patch?.size ?: 0L,
                    apkUrl = manifest.apkUrl,
                    apkSha256 = manifest.apkSha256,
                    apkSizeBytes = manifest.apkSize
                )
            )
        }
        if (manifest != null &&
            isNewerVersion(manifest.version, installedVersionName(context))
        ) {
            val patch = manifest.patches.firstOrNull {
                it.fromVersion == installedVersionName(context)
            }
            val release = fetchLatestRelease()
            return@withContext UpdateCheckResult.Available(
                UpdateInfo(
                    version = manifest.version,
                    url = release?.second ?: manifest.apkUrl,
                    novedades = release?.first,
                    apkSize = patch?.let {
                        "~${String.format(java.util.Locale.US, "%.1f", it.size / 1_000_000.0).removeSuffix(".0")} MB"
                    } ?: release?.third,
                    patchUrl = patch?.url,
                    patchSha256 = patch?.sha256,
                    patchSize = patch?.size ?: 0L,
                    apkUrl = manifest.apkUrl,
                    apkSha256 = manifest.apkSha256,
                    apkSizeBytes = manifest.apkSize
                )
            )
        }
        try {
            val connection = URL(RELEASES_URL).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "GET"
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("User-Agent", "AuralPlayer")
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    return@withContext UpdateCheckResult.Error
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "")
                val version = tag.removePrefix("v").removePrefix("V")
                val url = json.optString("html_url", "")
                if (version.isBlank() || url.isBlank()) {
                    return@withContext UpdateCheckResult.Error
                }
                if (isNewerVersion(version, installedVersionName(context))) {
                    UpdateCheckResult.Available(
                        UpdateInfo(
                            version = version,
                            url = url,
                            novedades = parseNovedades(json.optString("body", "")),
                            apkSize = parseApkSize(json)
                        )
                    )
                } else {
                    UpdateCheckResult.UpToDate
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error
        }
    }
