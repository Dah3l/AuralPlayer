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
        // El video de la letra va como VIDEO, nunca como
        // documento: tipo explícito para que WhatsApp lo trate
        // como video reproducible (chat/estados).
        if (uri.path?.contains("lyric_videos") == true) {
            return "video/mp4"
        }
        return super.getType(uri)
    }
}
