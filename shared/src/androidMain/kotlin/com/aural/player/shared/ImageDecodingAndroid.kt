// Decodificación de imágenes en Android: BitmapFactory del sistema.
package com.aural.player.shared

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream

actual fun decodeImageBitmap(bytes: ByteArray, maxDimension: Int): ImageBitmap? {
    return try {
        // Tope opcional: UrlImageCache pide 300 px (sus imágenes solo
        // se ven como miniaturas); las portadas de canciones pasan sin
        // tope, como antes.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        var w = bounds.outWidth
        var h = bounds.outHeight
        while (maxOf(w, h) / 2 >= maxDimension) {
            w /= 2
            h /= 2
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
    } catch (e: Exception) {
        null
    }
}

/** PNG vía Bitmap del sistema (la tarjeta compartida en PC). */
actual fun encodePng(bitmap: ImageBitmap): ByteArray? {
    return try {
        val out = ByteArrayOutputStream()
        if (bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)) {
            out.toByteArray()
        } else null
    } catch (e: Exception) {
        null
    }
}
