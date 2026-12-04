// Importación y exportación de playlists en formato .m3u
package com.aural.player.data

/**
 * Construye el contenido .m3u de una playlist.
 * Formato estándar: cabecera #EXTM3U + líneas #EXTINF con duración y título.
 */
fun buildM3u(songs: List<Song>): String = buildString {
    appendLine("#EXTM3U")
    for (song in songs) {
        val seconds = (song.durationMs / 1000).coerceAtLeast(0)
        appendLine("#EXTINF:$seconds,${song.artist} - ${song.title}")
        appendLine(song.uri)
    }
}

/**
 * .m3u de una playlist online guardada: la URL de cada video
 * para que otro Aural pueda resolverlas, más las líneas
 * #AURAL-* con la fuente y las fotos (otros reproductores
 * las ignoran como comentarios).
 */
fun buildSavedOnlineM3u(playlist: SavedOnlinePlaylist): String = buildString {
    appendLine("#EXTM3U")
    appendLine("#PLAYLIST:${playlist.title}")
    appendLine("#AURAL-PLAYLIST-URL:${playlist.url}")
    playlist.thumbnailUrl?.let { appendLine("#AURAL-COVER:$it") }
    playlist.thumbnailLargeUrl?.let { appendLine("#AURAL-COVER-LARGE:$it") }
    for (song in playlist.songs) {
        appendLine("#EXTINF:${song.durationSec.coerceAtLeast(0)},${song.artist} - ${song.title}")
        appendLine("https://www.youtube.com/watch?v=${song.videoId}")
        song.thumbnailUrl?.let { appendLine("#AURAL-THUMB:$it") }
    }
}

/** Entrada extraída de un archivo .m3u. */
data class M3uEntry(
    val artist: String,
    val title: String,
    val durationSec: Long = 0L,
    /** Línea de origen: ruta local o URL (YouTube si es online). */
    val source: String = "",
    val thumbnailUrl: String? = null
)

/** Archivo .m3u completo: cabecera Aural (si la trae) + entradas. */
data class M3uFile(
    val title: String? = null,
    val playlistUrl: String? = null,
    val coverUrl: String? = null,
    val coverLargeUrl: String? = null,
    val entries: List<M3uEntry> = emptyList()
)

/** videoId de una URL de YouTube, o null si no lo es. */
fun youtubeVideoId(source: String): String? =
    Regex("(?:v=|youtu\\.be/|shorts/|embed/)([A-Za-z0-9_-]{6,})")
        .find(source)?.groupValues?.get(1)

/**
 * Extrae las entradas de un contenido .m3u.
 * Soporta líneas #EXTINF:segundos,Artista - Título y líneas simples con el título.
 */
fun parseM3u(content: String): List<M3uEntry> = parseM3uFile(content).entries

/** Lee el .m3u entero, incluidas las líneas #AURAL-* de cabecera. */
fun parseM3uFile(content: String): M3uFile {
    var title: String? = null
    var playlistUrl: String? = null
    var coverUrl: String? = null
    var coverLargeUrl: String? = null
    val entries = mutableListOf<M3uEntry>()
    var pending: M3uEntry? = null
    for (rawLine in content.lines()) {
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith("#EXTM3U")) continue
        when {
            line.startsWith("#PLAYLIST:") ->
                title = line.removePrefix("#PLAYLIST:").trim()
                    .takeIf { it.isNotBlank() }
            line.startsWith("#AURAL-PLAYLIST-URL:") ->
                playlistUrl = line.removePrefix("#AURAL-PLAYLIST-URL:")
                    .trim().takeIf { it.isNotBlank() }
            line.startsWith("#AURAL-COVER-LARGE:") ->
                coverLargeUrl = line.removePrefix("#AURAL-COVER-LARGE:")
                    .trim().takeIf { it.isNotBlank() }
            line.startsWith("#AURAL-COVER:") ->
                coverUrl = line.removePrefix("#AURAL-COVER:")
                    .trim().takeIf { it.isNotBlank() }
            line.startsWith("#AURAL-THUMB:") -> {
                val thumb = line.removePrefix("#AURAL-THUMB:").trim()
                if (thumb.isNotBlank() && entries.isNotEmpty()) {
                    entries[entries.lastIndex] =
                        entries.last().copy(thumbnailUrl = thumb)
                }
            }
            line.startsWith("#EXTINF:") -> {
                val info = line.substringAfter(",", "")
                if (info.isBlank()) continue
                val duration = line.removePrefix("#EXTINF:")
                    .substringBefore(",").trim().toLongOrNull() ?: 0L
                val parts = info.split(" - ", limit = 2)
                pending = if (parts.size == 2) {
                    M3uEntry(
                        artist = parts[0].trim(),
                        title = parts[1].trim(),
                        durationSec = duration
                    )
                } else {
                    M3uEntry(
                        artist = "",
                        title = info.trim(),
                        durationSec = duration
                    )
                }
            }
            line.startsWith("#") -> Unit
            else -> {
                val base = pending
                if (base != null) {
                    entries += base.copy(source = line)
                    pending = null
                } else {
                    val name = line.substringAfterLast("/")
                        .substringBeforeLast(".")
                    if (name.isNotBlank()) {
                        entries += M3uEntry(
                            artist = "",
                            title = name,
                            source = line
                        )
                    }
                }
            }
        }
    }
    return M3uFile(
        title = title,
        playlistUrl = playlistUrl,
        coverUrl = coverUrl,
        coverLargeUrl = coverLargeUrl,
        entries = entries
    )
}
