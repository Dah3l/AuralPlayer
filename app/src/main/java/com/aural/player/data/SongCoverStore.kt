// Portadas personalizadas de canciones guardadas en el teléfono (v1.2.0).
// Antes la app guardaba solo el enlace (iTunes) o la referencia a la foto
// de la galería: lento o ausente sin internet, y frágil si la foto se
// borraba o se movía. Ahora la imagen se descarga/copia a
// filesDir/song_covers/ y el mapa de portadas guarda la ruta local:
// instantánea y sin internet. Las portadas viejas guardadas como enlace
// siguen funcionando igual, sin migración forzada.
package com.aural.player.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object SongCoverStore {

    private const val TAG = "SongCoverStore"
    private const val DIR_NAME = "song_covers"
    // Topes únicos de portada guardada (descargada, incrustada
    // y local comparten estos valores): lado mayor 1024 y
    // JPEG 90; el recorte de galería (1080 cuadrado) guarda a
    // 95. Antes eran 600/85 y la foto se veía blanda en el
    // Now Playing aunque la fuente fuera grande.
    const val MAX_DIMENSION = 1024
    const val JPEG_QUALITY = 90
    const val CROP_JPEG_QUALITY = 95
    // Un JPEG original dentro del tope se guarda tal cual, sin
    // recomprimir; por encima de este peso se recomprime.
    private const val MAX_ORIGINAL_BYTES = 2 * 1024 * 1024
    private const val TIMEOUT_MS = 15_000

    fun coverFile(context: Context, songId: Long): File =
        File(File(context.filesDir, DIR_NAME), "$songId.jpg")

    /**
     * Descarga la portada de [url] y la guarda local. Devuelve
     * la URI file:// o null si falla. Con [keepLargerExisting]
     * (guardados automáticos de una descarga) una foto menor
     * nunca pisa una mayor ya guardada: el respaldo con la
     * miniatura chica no degrada la buena. La elección manual
     * del usuario no pasa ese flag y siempre manda.
     */
    suspend fun saveFromUrl(
        context: Context,
        songId: Long,
        url: String,
        keepLargerExisting: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        try {
            if (url.startsWith("file://")) {
                val bytes = java.io.File(url.removePrefix("file://"))
                    .takeIf { it.exists() }?.readBytes()
                    ?: return@withContext null
                return@withContext saveBytesInternal(
                    context, songId, bytes, keepLargerExisting
                )
            }
            // ytimg en alta: maxresdefault puede no existir y
            // responder el placeholder 120x90; se valida el
            // tamaño real y se cae a sddefault/hqdefault, igual
            // que al incrustar en la descarga. Nunca se guarda
            // el placeholder como portada «en alta».
            val attempts = mutableListOf(url)
            if (url.contains("i.ytimg.com") &&
                url.contains("maxresdefault")
            ) {
                attempts += url.replace("maxresdefault", "sddefault")
                attempts += url.replace("maxresdefault", "hqdefault")
            } else if (url.contains("i.ytimg.com") &&
                url.contains("sddefault")
            ) {
                attempts += url.replace("sddefault", "hqdefault")
            }
            for (attempt in attempts) {
                val bytes = openCoverConnection(attempt)
                    ?.inputStream?.use { it.readBytes() }
                    ?: continue
                if (bytes.isEmpty()) continue
                val isPlaceholder = attempt.contains("i.ytimg.com") &&
                    !attempt.contains("hqdefault") &&
                    imageLongestSide(bytes) <= 120
                if (isPlaceholder) continue
                return@withContext saveBytesInternal(
                    context, songId, bytes, keepLargerExisting
                )
            }
            null
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo descargar portada: ${e.message}")
            null
        }
    }

    /**
     * Guarda unos bytes de portada ya bajados como foto local
     * de la canción, sin volver a la red: es la misma foto que
     * se incrusta en el archivo descargado (una sola bajada).
     */
    suspend fun saveBytes(
        context: Context,
        songId: Long,
        bytes: ByteArray,
        keepLargerExisting: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        try {
            saveBytesInternal(context, songId, bytes, keepLargerExisting)
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo guardar portada: ${e.message}")
            null
        }
    }

    /** Foto recortada en el editor de galería (1080 cuadrado). */
    suspend fun saveCroppedBitmap(
        context: Context,
        songId: Long,
        bitmap: Bitmap
    ): String? = withContext(Dispatchers.IO) {
        saveBitmap(context, songId, bitmap, CROP_JPEG_QUALITY)
    }

    /** Foto de álbum recortada en el editor de galería. */
    suspend fun saveAlbumCroppedBitmap(
        context: Context,
        key: String,
        bitmap: Bitmap
    ): String? = withContext(Dispatchers.IO) {
        saveAlbumBitmap(context, key, bitmap, CROP_JPEG_QUALITY)
    }

    /** Conexión GET a una portada, o null si no responde 200. */
    private fun openCoverConnection(url: String): HttpURLConnection? {
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("User-Agent", "AuralPlayer/1.0")
            }
            if (conn.responseCode != 200) null else conn
        } catch (e: Exception) {
            null
        }
    }

    /** Copia la imagen de [uri] (galería) a la carpeta local. Devuelve la URI file:// o null si falla. */
    suspend fun saveFromContentUri(context: Context, songId: Long, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val bitmap = decodeDownscaledStream {
                    context.contentResolver.openInputStream(uri)
                } ?: return@withContext null
                saveBitmap(context, songId, bitmap)
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo copiar portada: ${e.message}")
                null
            }
        }

    /** Borra el archivo local de la portada (al quitarla o borrar la canción). Sin error si no existe. */
    fun deleteCover(context: Context, songId: Long) {
        try {
            coverFile(context, songId).delete()
        } catch (e: Exception) {
            // Best-effort: un archivo huérfano no rompe nada.
        }
    }

    // ---- Foto propia del álbum (1.5.2) ----
    // Solo la portada DEL ÁLBUM, a nivel app: nunca se incrusta en
    // los archivos ni se pone a sus canciones (cada canción
    // conserva la suya). El archivo lleva un sufijo único por
    // guardado: la URI cambia y Coil no puede servir la foto vieja
    // desde su caché (invalidación sin tocar la caché global).

    private fun albumCoverPrefix(key: String): String =
        "album_" + key.hashCode().toUInt().toString(16) + "_"

    private fun saveAlbumBitmap(
        context: Context,
        key: String,
        bitmap: Bitmap,
        quality: Int = JPEG_QUALITY
    ): String? {
        return try {
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val prefix = albumCoverPrefix(key)
            val out = File(dir, prefix + System.currentTimeMillis() + ".jpg")
            FileOutputStream(out).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            }
            // Fuera las fotos anteriores de este álbum.
            dir.listFiles()?.forEach { file ->
                if (file.name.startsWith(prefix) && file != out) file.delete()
            }
            Uri.fromFile(out).toString()
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo guardar foto de álbum: ${e.message}")
            null
        } finally {
            bitmap.recycle()
        }
    }

    /** Descarga la foto del álbum desde [url] y la guarda local. */
    suspend fun saveAlbumFromUrl(
        context: Context, key: String, url: String
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bytes = openCoverConnection(url)?.inputStream?.use {
                it.readBytes()
            } ?: return@withContext null
            if (isOriginalJpegUsable(bytes)) {
                return@withContext saveAlbumBytes(context, key, bytes)
            }
            val bitmap = decodeDownscaledStream {
                java.io.ByteArrayInputStream(bytes)
            } ?: return@withContext null
            saveAlbumBitmap(context, key, bitmap)
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo descargar foto de álbum: ${e.message}")
            null
        }
    }

    /** Copia la foto del álbum elegida en la galería a la carpeta local. */
    suspend fun saveAlbumFromContentUri(
        context: Context, key: String, uri: Uri
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeDownscaledStream {
                context.contentResolver.openInputStream(uri)
            } ?: return@withContext null
            saveAlbumBitmap(context, key, bitmap)
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo copiar foto de álbum: ${e.message}")
            null
        }
    }

    /** Borra el archivo local de la foto del álbum (best-effort). */
    fun deleteAlbumCover(context: Context, key: String) {
        try {
            val prefix = albumCoverPrefix(key)
            File(context.filesDir, DIR_NAME).listFiles()?.forEach { file ->
                if (file.name.startsWith(prefix)) file.delete()
            }
        } catch (e: Exception) {
            // Un archivo huérfano no rompe nada.
        }
    }

    /** Guarda la portada incrustada en el archivo como foto propia. */
    suspend fun saveFromEmbedded(
        context: Context,
        songId: Long,
        bytes: ByteArray
    ): String? = withContext(Dispatchers.IO) {
        try {
            saveBytesInternal(context, songId, bytes, false)
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo guardar portada incrustada: ${e.message}")
            null
        }
    }

    /**
     * Bytes -> foto local: JPEG válido dentro del tope se
     * escribe original, sin recomprimir; el resto se decodifica
     * (con EXIF), se achica a [MAX_DIMENSION] y va a JPEG 90.
     */
    private fun saveBytesInternal(
        context: Context,
        songId: Long,
        bytes: ByteArray,
        keepLargerExisting: Boolean
    ): String? {
        if (bytes.isEmpty()) return null
        val newLongest = imageLongestSide(bytes)
        if (keepLargerExisting && newLongest > 0) {
            val existing = coverFile(context, songId)
            if (existing.exists() && existing.length() > 0L) {
                val existingLongest = try {
                    imageLongestSide(existing.readBytes())
                } catch (e: Exception) {
                    0
                }
                if (existingLongest > newLongest) {
                    return Uri.fromFile(existing).toString()
                }
            }
        }
        if (isOriginalJpegUsable(bytes)) {
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val out = File(dir, "$songId.jpg")
            out.writeBytes(bytes)
            return Uri.fromFile(out).toString()
        }
        val bitmap = decodeDownscaledStream {
            java.io.ByteArrayInputStream(bytes)
        } ?: return null
        return saveBitmap(context, songId, bitmap)
    }

    private fun saveAlbumBytes(
        context: Context, key: String, bytes: ByteArray
    ): String? {
        return try {
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val prefix = albumCoverPrefix(key)
            val out = File(dir, prefix + System.currentTimeMillis() + ".jpg")
            out.writeBytes(bytes)
            dir.listFiles()?.forEach { file ->
                if (file.name.startsWith(prefix) && file != out) file.delete()
            }
            Uri.fromFile(out).toString()
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo guardar foto de álbum: ${e.message}")
            null
        }
    }

    /** Lado mayor real de la imagen, o 0 si no decodifica. */
    fun imageLongestSide(bytes: ByteArray): Int {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        return maxOf(bounds.outWidth, bounds.outHeight)
    }

    /**
     * ¿Estos bytes son un JPEG válido que se puede guardar e
     * incrustar tal cual? Dentro del tope de lado y peso, y
     * sin rotación EXIF pendiente (esa se aplica al
     * recomprimir; guardada tal cual se vería girada).
     */
    fun isOriginalJpegUsable(bytes: ByteArray): Boolean {
        if (bytes.size < 3 || bytes.size > MAX_ORIGINAL_BYTES) return false
        val isJpeg = bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        if (!isJpeg) return false
        val longest = imageLongestSide(bytes)
        if (longest <= 0 || longest > MAX_DIMENSION) return false
        return exifOrientation(bytes) ==
            ExifInterface.ORIENTATION_NORMAL ||
            exifOrientation(bytes) == ExifInterface.ORIENTATION_UNDEFINED
    }

    /** Orientación EXIF de unos bytes, o normal si no hay. */
    fun exifOrientation(bytes: ByteArray): Int {
        return try {
            ExifInterface(java.io.ByteArrayInputStream(bytes))
                .getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    /** Aplica la orientación EXIF (giros y espejos) al bitmap. */
    fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL ->
                matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 ->
                matrix.postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL ->
                matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 ->
                matrix.postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 ->
                matrix.postRotate(270f)
            else -> return bitmap
        }
        return try {
            val rotated = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
            )
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        } catch (e: Exception) {
            bitmap
        }
    }

    private fun saveBitmap(
        context: Context,
        songId: Long,
        bitmap: Bitmap,
        quality: Int = JPEG_QUALITY
    ): String? {
        return try {
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val out = File(dir, "$songId.jpg")
            FileOutputStream(out).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            }
            Uri.fromFile(out).toString()
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo guardar portada: ${e.message}")
            null
        } finally {
            bitmap.recycle()
        }
    }

    /** Decodifica limitando el lado mayor a MAX_DIMENSION sin cargar el
     *  archivo entero en RAM: dos pasadas sobre el stream (medidas y
     *  decode con inSampleSize). [openStream] debe devolver un stream
     *  nuevo en cada llamada (una foto de galería de 10-20 MB ya no se
     *  carga entera como ByteArray antes de achicarla). */
    private fun decodeDownscaledStream(openStream: () -> java.io.InputStream?): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            var w = bounds.outWidth
            var h = bounds.outHeight
            while (maxOf(w, h) / 2 >= MAX_DIMENSION) {
                w /= 2
                h /= 2
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = openStream()?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null
            // Foto de galería girada por EXIF: se endereza aquí,
            // si no se guardaría de lado.
            val orientation = try {
                openStream()?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (e: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }
            val decoded = applyExifOrientation(raw, orientation)
            val longest = maxOf(decoded.width, decoded.height)
            if (longest <= MAX_DIMENSION) return decoded
            val scale = MAX_DIMENSION.toFloat() / longest
            val scaled = Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            )
            if (scaled !== decoded) decoded.recycle()
            scaled
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo decodificar portada: ${e.message}")
            null
        }
    }
}
