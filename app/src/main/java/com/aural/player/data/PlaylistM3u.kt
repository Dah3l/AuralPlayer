// Importación y exportación de playlists en formato .m3u
package com.aural.player.data

/**
 * Construye el .m3u extendido de una playlist local: #EXTINF estándar
 * (cualquier reproductor lo lee) + líneas #AURAL-* con los metadatos
 * completos y la fuente en línea cuando la canción la tiene,
 * en formato propio aural-online://track/<id>.
 * [sourceBySongId] = mediaId -> fuente en línea de las descargadas.
 * Las entradas por resolver viajan en su posición original.
 */
fun buildM3u(
    songs: List<Song>,
    playlistName: String = "",
    unavailable: List<UnavailableSong> = emptyList(),
    sourceBySongId: Map<Long, String> = emptyMap(),
    coverUrl: String? = null,
    coverLargeUrl: String? = null
): String = buildString {
    appendLine("#EXTM3U")
    if (playlistName.isNotBlank()) appendLine("#PLAYLIST:$playlistName")
    // La foto de la playlist viaja en la cabecera (si es un
    // enlace): quien importa baja la imagen de la playlist,
    // no la miniatura de una canción.
    coverUrl?.takeIf { it.isNotBlank() && !isSourceCdn(it) }?.let {
        appendLine("#AURAL-COVER:$it")
    }
    coverLargeUrl?.takeIf { it.isNotBlank() && !isSourceCdn(it) }?.let {
        appendLine("#AURAL-COVER-LARGE:$it")
    }
    val unavailableByPos = unavailable.associateBy { it.position }
    val total = songs.size + unavailable.size
    var songIndex = 0
    for (position in 0 until total) {
        val pending = unavailableByPos[position]
        if (pending != null) {
            appendLine(
                "#EXTINF:${(pending.durationMs / 1000).coerceAtLeast(0)}," +
                    "${pending.artist} - ${pending.title}"
            )
            appendLine("#AURAL-TITLE:${pending.title}")
            appendLine("#AURAL-ARTIST:${pending.artist}")
            if (pending.album.isNotBlank()) {
                appendLine("#AURAL-ALBUM:${pending.album}")
            }
            appendLine("#AURAL-DURATION-MS:${pending.durationMs}")
            appendLine("#AURAL-UNAVAILABLE:1")
        } else if (songIndex < songs.size) {
            val song = songs[songIndex]
            songIndex++
            val seconds = (song.durationMs / 1000).coerceAtLeast(0)
            appendLine("#EXTINF:$seconds,${song.artist} - ${song.title}")
            appendLine("#AURAL-TITLE:${song.title}")
            appendLine("#AURAL-ARTIST:${song.artist}")
            if (song.album.isNotBlank()) {
                appendLine("#AURAL-ALBUM:${song.album}")
            }
            appendLine("#AURAL-DURATION-MS:${song.durationMs}")
            val source = sourceBySongId[song.id]
                ?: song.onlineVideoId?.let {
                    "aural-online://track/$it"
                }
            if (source != null) appendLine("#AURAL-SOURCE:$source")
            appendLine(source ?: song.uri)
        }
    }
}

/**
 * .m3u de una playlist online guardada: la fuente en línea
 * de cada canción para que otro Aural pueda resolverlas,
 * en formato propio, más las líneas
 * #AURAL-* con la fuente y las fotos (otros reproductores
 * las ignoran como comentarios).
 */
fun buildSavedOnlineM3u(playlist: SavedOnlinePlaylist): String = buildString {
    appendLine("#EXTM3U")
    appendLine("#PLAYLIST:${playlist.title}")
    onlinePlaylistRef(playlist.url)?.let {
        appendLine("#AURAL-PLAYLIST-URL:$it")
    }
    playlist.thumbnailUrl
        ?.takeIf { !isSourceCdn(it) }
        ?.let { appendLine("#AURAL-COVER:$it") }
    // La grande se pide en alta aunque lo guardado traiga la
    // pequeña: la imagen de la playlist, no la de una canción.
    (playlist.thumbnailLargeUrl ?: playlist.thumbnailUrl)
        ?.takeIf { !isSourceCdn(it) }
        ?.let {
            appendLine("#AURAL-COVER-LARGE:${upscaleCoverUrl(it)}")
        }
    for (song in playlist.songs) {
        appendLine("#EXTINF:${song.durationSec.coerceAtLeast(0)},${song.artist} - ${song.title}")
        appendLine("#AURAL-TITLE:${song.title}")
        appendLine("#AURAL-ARTIST:${song.artist}")
        appendLine("#AURAL-DURATION-MS:${song.durationSec.coerceAtLeast(0) * 1000}")
        appendLine("#AURAL-SOURCE:aural-online://track/${song.videoId}")
        appendLine("aural-online://track/${song.videoId}")
        song.thumbnailUrl
            ?.takeIf { !isSourceCdn(it) }
            ?.let { appendLine("#AURAL-THUMB:$it") }
    }
}

/** Entrada extraída de un archivo .m3u. */
data class M3uEntry(
    val artist: String,
    val title: String,
    val durationSec: Long = 0L,
    /** Línea de origen: ruta local o fuente en línea. */
    val source: String = "",
    val thumbnailUrl: String? = null,
    val album: String = "",
    val durationMs: Long = 0L
)

/** Archivo .m3u completo: cabecera Aural (si la trae) + entradas. */
data class M3uFile(
    val title: String? = null,
    val playlistUrl: String? = null,
    val coverUrl: String? = null,
    val coverLargeUrl: String? = null,
    val entries: List<M3uEntry> = emptyList()
)

/** Portada servida por el CDN de la fuente: no viaja en
 *  archivos exportados/compartidos. */
private fun isSourceCdn(url: String): Boolean =
    url.contains("ytimg", ignoreCase = true)

/** Referencia propia de una playlist en línea guardada, sin
 *  la dirección de la fuente: aural-online://playlist/<id>. */
private fun onlinePlaylistRef(url: String): String? {
    val id = Regex("[?&]list=([A-Za-z0-9_-]{6,})")
        .find(url)?.groupValues?.get(1)
        ?: Regex("aural-online://playlist/([A-Za-z0-9_-]{6,})")
            .find(url)?.groupValues?.get(1)
    return id?.let { "aural-online://playlist/$it" }
}

/** Id en línea de una fuente exportada (formato propio
 *  actual o enlace viejo), o null si no lo es. */
fun youtubeVideoId(source: String): String? =
    Regex("aural-online://track/([A-Za-z0-9_-]{6,})")
        .find(source)?.groupValues?.get(1)
        ?: Regex("(?:v=|youtu\\.be/|shorts/|embed/)([A-Za-z0-9_-]{6,})")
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

    fun flushPending() {
        val base = pending ?: return
        if (base.title.isNotBlank()) entries += base
        pending = null
    }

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
            line.startsWith("#AURAL-TITLE:") -> {
                val value = line.removePrefix("#AURAL-TITLE:").trim()
                if (value.isNotBlank()) {
                    pending = (pending ?: M3uEntry(artist = "", title = ""))
                        .copy(title = value)
                }
            }
            line.startsWith("#AURAL-ARTIST:") -> {
                val value = line.removePrefix("#AURAL-ARTIST:").trim()
                pending = (pending ?: M3uEntry(artist = "", title = ""))
                    .copy(artist = value)
            }
            line.startsWith("#AURAL-ALBUM:") -> {
                val value = line.removePrefix("#AURAL-ALBUM:").trim()
                pending = (pending ?: M3uEntry(artist = "", title = ""))
                    .copy(album = value)
            }
            line.startsWith("#AURAL-DURATION-MS:") -> {
                val value = line.removePrefix("#AURAL-DURATION-MS:")
                    .trim().toLongOrNull()
                if (value != null && value >= 0) {
                    pending = (pending ?: M3uEntry(artist = "", title = ""))
                        .copy(durationMs = value)
                }
            }
            line.startsWith("#AURAL-SOURCE:") -> {
                val value = line.removePrefix("#AURAL-SOURCE:").trim()
                if (value.isNotBlank()) {
                    pending = (pending ?: M3uEntry(artist = "", title = ""))
                        .copy(source = value)
                }
            }
            line.startsWith("#AURAL-UNAVAILABLE:") -> flushPending()
            line.startsWith("#EXTINF:") -> {
                flushPending()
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
                    entries += base.copy(
                        source = base.source.ifBlank { line }
                    )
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
    flushPending()
    return M3uFile(
        title = title,
        playlistUrl = playlistUrl,
        coverUrl = coverUrl,
        coverLargeUrl = coverLargeUrl,
        entries = entries
    )
}
