package com.aural.player.shared

/**
 * Canción de la biblioteca de escritorio. En PC la identidad es la
 * ruta del archivo (no hay MediaStore ni URIs de contenido).
 */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val filePath: String,
    /** Última modificación del archivo (ms epoch): alimenta "Agregadas recientemente". */
    val dateAddedMs: Long = 0L,
    /** Id en el catálogo en línea (null = archivo local). */
    val onlineId: String? = null,
    /** Portada remota de la pista en línea (solo se pinta). */
    val coverUrl: String? = null,
    /** URL directa ya resuelta (emisoras/podcasts/sala local). */
    val streamUrl: String? = null,
    /** Episodio de podcast: transporte −15/+30 y descarga directa. */
    val isPodcastEpisode: Boolean = false
) {
    val isOnline: Boolean get() = onlineId != null || streamUrl != null
}
