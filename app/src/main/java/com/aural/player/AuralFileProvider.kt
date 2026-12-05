// FileProvider de Aural: las playlists compartidas se
// anuncian como documento para que WhatsApp las acepte.
package com.aural.player

import android.net.Uri
import androidx.core.content.FileProvider

class AuralFileProvider : FileProvider() {

    override fun getType(uri: Uri): String? {
        // WhatsApp mira el tipo del proveedor: si dice audio,
        // rechaza el .m3u como formato no compatible. Como
        // documento lo acepta y el archivo sigue siendo .m3u.
        if (uri.path?.contains("shared_playlists") == true) {
            return "application/octet-stream"
        }
        return super.getType(uri)
    }
}
