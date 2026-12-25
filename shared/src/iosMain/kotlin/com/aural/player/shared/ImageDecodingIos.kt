// Decodificación de imágenes en iOS vía Skia (el mismo motor que
// pinta Compose Multiplatform en iOS).
package com.aural.player.shared

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

actual fun decodeImageBitmap(
    bytes: ByteArray,
    maxDimension: Int
): ImageBitmap? = try {
    // Bloque 1: se decodifica tal cual. El tope de miniatura se
    // aplicará cuando la biblioteca iOS pinte portadas en listas;
    // hoy ninguna superficie iOS pide miniaturas.
    Image.makeFromEncoded(bytes).asComposeImageBitmap()
} catch (e: Throwable) {
    null
}

actual fun encodePng(bitmap: ImageBitmap): ByteArray? = try {
    Image.makeFromBitmap(bitmap.asSkiaBitmap())
        .encodeToData(EncodedImageFormat.PNG)
        ?.bytes
} catch (e: Throwable) {
    null
}

// En iOS el scroll es táctil, como en Android: sin barra de PC.
@Composable
actual fun LazyListScrollbar(state: LazyListState, modifier: Modifier) {
}

@Composable
actual fun LazyGridScrollbar(state: LazyGridState, modifier: Modifier) {
}

// Las fotitos canónicas de Aurelio viven hoy solo en jvmMain
// (1.4 MB de WebP que no deben inflar el APK). En iOS bloque 1
// Aurelio todavía no sale: devolver null es honesto y la UI iOS
// no depende de esta pose. Cuando entre, se comparten los bytes
// desde un source set común, no se vectoriza.
actual fun auriPoseBytesPc(pose: AuriPosePc, dark: Boolean): ByteArray? =
    null
