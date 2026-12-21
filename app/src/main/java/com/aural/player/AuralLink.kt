// Aural link — comparte una canción con un solo enlace (v1.0.9)
package com.aural.player

import android.net.Uri
import com.aural.player.data.Song

object AuralLink {
    /** Página de aterrizaje (dominio público): la abre quien no tiene la app. */
    const val WEB_BASE = "https://auralplayer.dpdns.org/l/"
    const val SCHEME = "aural"
    const val HOST = "song"

    /** Título efectivo: el editado por el usuario si existe, si no el original. */
    fun effectiveTitle(song: Song, meta: Triple<String, String, String>?): String =
        meta?.first?.ifBlank { song.title } ?: song.title

    /** Artista efectivo: el editado por el usuario si existe, si no el original. */
    fun effectiveArtist(song: Song, meta: Triple<String, String, String>?): String =
        meta?.second?.ifBlank { song.artist } ?: song.artist

    /** Enlace web para compartir: lleva título y artista en la propia URL. */
    fun buildWebLink(title: String, artist: String): String {
        val t = Uri.encode(title)
        val a = Uri.encode(displayArtist(artist))
        return "$WEB_BASE?t=$t&a=$a"
    }

    /** Enlace web para compartir: lleva título y artista en la propia URL. */
    fun buildWebLink(song: Song, meta: Triple<String, String, String>? = null): String =
        buildWebLink(effectiveTitle(song, meta), effectiveArtist(song, meta))

    /** Enlace directo a la app (lo usa la página de aterrizaje). */
    fun buildDeepLink(title: String, artist: String): String {
        val t = Uri.encode(title)
        val a = Uri.encode(displayArtist(artist))
        return "$SCHEME://$HOST?t=$t&a=$a"
    }

    /** Enlace directo a la app (lo usa la página de aterrizaje). */
    fun buildDeepLink(song: Song, meta: Triple<String, String, String>? = null): String =
        buildDeepLink(effectiveTitle(song, meta), effectiveArtist(song, meta))

    /** Artista para el link: vacío si es desconocido. */
    fun displayArtist(artist: String): String {
        val a = artist.trim()
        return if (a.isEmpty() || a == "Artista misterioso") "" else a
    }

    /** Texto para compartir por WhatsApp y demás. */
    fun shareText(title: String, artist: String): String {
        val a = displayArtist(artist)
        val who = if (a.isEmpty()) "" else " de $a"
        return "🎵 \"$title\"$who — escúchala en AuralPlayer: ${buildWebLink(title, artist)}"
    }

    /** Texto para compartir por WhatsApp y demás. */
    fun shareText(song: Song, meta: Triple<String, String, String>? = null): String =
        shareText(effectiveTitle(song, meta), effectiveArtist(song, meta))

    /** Host del enlace de invitación a una sala Jam. */
    const val JAM_HOST = "jam"

    /** Enlace directo a una sala Jam: aural://jam?code=XXXX. */
    fun buildJamDeepLink(code: String): String =
        "$SCHEME://$JAM_HOST?code=${Uri.encode(code.trim().uppercase())}"

    /**
     * Texto para invitar a una sala Party: código + enlace.
     * Con el servidor configurado va el enlace web del dominio
     * público /join/<código> (como el Aural Link, abre sin VPN): con
     * la app instalada entra directo a Party con el código
     * puesto, y sin app cae en la página de la sala con el
     * botón «Ir a Aural». Sin servidor, el enlace directo
     * aural://jam.
     */
    fun jamShareText(code: String, httpBase: String? = null): String {
        val clean = code.trim().uppercase()
        val link = if (httpBase != null) {
            "$httpBase/join/$clean"
        } else {
            buildJamDeepLink(clean)
        }
        return "🎧 Entra a mi sala Aural Party en AuralPlayer. " +
            "Código: $clean · $link"
    }

    /** Lee un enlace Party entrante y devuelve el código, o null. */
    fun parseJamCode(uri: Uri?): String? {
        if (uri == null) return null
        // https://auralplayer.dpdns.org/join/<código> (enlace
        // actual), el anterior de Render y el viejo de Cloudflare
        // https://aural-radio-server.feisbucfalzo.workers.dev
        // /join/<código>: los dos entran igual.
        if (uri.scheme == "https" && (
                uri.host == "auralplayer.onrender.com" ||
                    uri.host == "auralplayer.dpdns.org" ||
                    uri.host ==
                    "aural-radio-server.feisbucfalzo.workers.dev"
                ) &&
            (uri.path ?: "").startsWith("/join/")
        ) {
            return uri.pathSegments.getOrNull(1)
                ?.trim()
                ?.uppercase()
                ?.ifBlank { null }
        }
        // auralplayer://join/<código> (destino de GET /join/<código>)
        if (uri.scheme == "auralplayer" && uri.host == "join") {
            return uri.pathSegments.firstOrNull()
                ?.trim()
                ?.uppercase()
                ?.ifBlank { null }
        }
        if (uri.scheme != SCHEME || uri.host != JAM_HOST) return null
        return uri.getQueryParameter("code")
            ?.trim()
            ?.uppercase()
            ?.ifBlank { null }
    }

    /**
     * Lee un enlace de artista afiliado
     * https://auralplayer.dpdns.org/artista/<slug> (y el
     * anterior de Render) y
     * devuelve el slug, o null si no es ese enlace. No
     * toca el de Party ni el de canción.
     */
    fun parseAffiliateSlug(uri: Uri?): String? {
        if (uri == null) return null
        if (uri.scheme != "https" ||
            (uri.host != "auralplayer.onrender.com" &&
                uri.host != "auralplayer.dpdns.org") ||
            !(uri.path ?: "").startsWith("/artista/")
        ) {
            return null
        }
        return uri.pathSegments.getOrNull(1)
            ?.trim()
            ?.lowercase()
            ?.takeIf { slug ->
                slug.isNotBlank() && slug.all {
                    it.isLetterOrDigit() || it == '-' || it == '_'
                }
            }
    }

    /**
     * Lee un link entrante (aural:// o el https de la página) y devuelve
     * la búsqueda para YouTube ("título artista"), o null si no es un Aural link.
     */
    fun parseToQuery(uri: Uri?): String? {
        if (uri == null) return null
        val isDeep = uri.scheme == SCHEME && uri.host == HOST
        val isWeb = uri.scheme == "https" && (
            (uri.host == "auralplayer.onrender.com" && (uri.path ?: "").startsWith("/l")) ||
            (uri.host == "auralplayer.dpdns.org" && (uri.path ?: "").startsWith("/l")) ||
            (uri.host == "dah3l.github.io" && (uri.path ?: "").startsWith("/AuralPlayer/l"))
        )
        if (!isDeep && !isWeb) return null
        val title = uri.getQueryParameter("t")?.trim().orEmpty()
        val artist = uri.getQueryParameter("a")?.trim().orEmpty()
        return listOf(title, artist).filter { it.isNotEmpty() }
            .joinToString(" ").ifBlank { null }
    }
}
