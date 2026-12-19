// Modelo de datos central de Aural
package com.aural.player.data

/**
 * Canción almacenada localmente en el dispositivo.
 *
 * @param id            Identificador único (MediaStore _ID)
 * @param title         Título de la pista
 * @param artist        Nombre del artista (o "Artista misterioso")
 * @param album         Nombre del álbum (o "Artista misterioso")
 * @param albumId       Identificador del álbum en MediaStore
 * @param durationMs    Duración en milisegundos
 * @param uri           URI del archivo de audio
 * @param albumArtUri   URI de la carátula obtenida del sistema
 * @param trackNumber   Número de pista dentro del álbum
 * @param folderPath    Ruta relativa de la carpeta (MediaStore RELATIVE_PATH)
 * @param dateAddedSec  Segundos desde epoch en que el archivo se agregó a
 *                      MediaStore (DATE_ADDED); ordena "Agregadas recientemente"
 * @param year          Año de la pista según MediaStore (YEAR);
 *                      0 = no consta, nunca inventado
 */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val uri: String,
    val albumArtUri: String?,
    /** Variante grande de la carátula (detalle/Now Playing);
     *  null = se usa [albumArtUri]. Las listas usan la pequeña. */
    val albumArtLargeUri: String? = null,
    val trackNumber: Int = 0,
    val folderPath: String = "",
    val dateAddedSec: Long = 0,
    /** Video de YouTube si la pista es online; null en canciones locales. */
    val onlineVideoId: String? = null,
    /** True si la pista es un episodio de podcast. */
    val isPodcastEpisode: Boolean = false,
    /** Bitrate real o estimado del stream (kbps), si se conoce. */
    val streamBitrateKbps: Int? = null,
    /** True si la pista es una emisora en vivo. */
    val isRadioStation: Boolean = false,
    /** Feed del podcast si la pista es un episodio. */
    val podcastFeedUrl: String? = null,
    /** GUID del episodio si la pista es un episodio. */
    val podcastGuid: String? = null,
    /** URL remota del episodio (para descargar aunque suene local). */
    val podcastAudioUrl: String? = null,
    /** Año de la pista (MediaStore YEAR); 0 = no consta. */
    val year: Int = 0
) {
    /** True si la pista se reproduce en línea (streaming), no desde un archivo. */
    val isOnline: Boolean get() = onlineVideoId != null

    /** True si el audio viene de la red (YouTube, emisora o
     *  episodio aún no descargado). */
    val isOnlineStream: Boolean
        get() = isOnline || isRadioStation ||
            (isPodcastEpisode && uri.startsWith("http", ignoreCase = true))
}

/**
 * Registro persistente de una canción online. El [id] es negativo y
 * estable (los MediaStore locales son positivos), así favoritos,
 * historial y playlists pueden guardar la pista sin chocar con la
 * biblioteca local. La URL de audio NO se guarda: caduca; se resuelve
 * al reproducir desde [videoId].
 */
data class OnlineSongRecord(
    val id: Long,
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationMs: Long = 0L,
    val thumbnailUrl: String? = null,
    /** Variante grande de la miniatura para detalle/Now Playing. */
    val thumbnailLargeUrl: String? = null
) {
    fun toSong(): Song = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = 0L,
        durationMs = durationMs,
        uri = onlineUri(videoId),
        albumArtUri = thumbnailUrl?.let { smallCoverUrl(it) },
        // Registro sin grande real: se deriva al vuelo
        // ampliando el sufijo de tamaño de la pequeña, para
        // que detalle/Now Playing no enseñen la chica eternamente.
        albumArtLargeUri = thumbnailLargeUrl
            ?.takeIf { it != thumbnailUrl }
            ?: thumbnailUrl?.let { upscaleCoverUrl(it) },
        onlineVideoId = videoId
    )

    companion object {
        fun onlineUri(videoId: String): String = "aural-online://youtube/$videoId"
    }
}

/**
 * Agrupación de canciones por carpeta del dispositivo.
 */
data class Folder(
    val path: String,
    val songs: List<Song>
) {
    /** Nombre visible: última parte de la ruta. */
    val displayName: String get() = path.trimEnd('/').substringAfterLast('/').ifBlank { "Raíz" }
}

/**
 * Agrupación de canciones por artista.
 */
data class Artist(
    val name: String,
    val songs: List<Song>
) {
    /** Pista representativa para la portada del artista. */
    val representativeSong: Song get() = songs.first()
}

/**
 * Agrupación de canciones por álbum.
 */
data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val songs: List<Song>
) {
    /** Duración total del álbum en milisegundos. */
    val totalDurationMs: Long get() = songs.sumOf { it.durationMs }
}

/**
 * Identidad real de un álbum local: la misma del agrupado de la
 * biblioteca (MusicRepository.groupByAlbum agrupa por
 * albumId de MediaStore + nombre de álbum, NO por artista: las
 * pistas con feats varían de artista dentro del mismo álbum y
 * agrupar por artista lo partiría en pedazos). El nombre va
 * recortado y en minúsculas porque el detalle ya casa el álbum
 * sin importar mayúsculas. Es la clave de la foto propia del
 * álbum (1.5.2); el separador es un carácter de control que no
 * puede venir en un tag, así el albumId se puede recuperar.
 */
fun albumCoverKey(albumId: Long, album: String): String =
    "$albumId\u0001${album.trim().lowercase()}"

/** Clave de foto del álbum al que pertenece esta canción. */
fun albumCoverKey(song: Song): String =
    albumCoverKey(song.albumId, song.album)

/**
 * Playlist creada por el usuario, persistida como JSON en DataStore.
 *
 * @param songIds IDs de las canciones que contiene, en orden
 */
data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<Long>,
    /** Entradas importadas sin archivo ni fuente: por resolver. */
    val unavailable: List<UnavailableSong> = emptyList()
)

/**
 * Canción de una playlist importada que no está en el teléfono ni
 * trae fuente online: se muestra «no disponible» con su buscar.
 * [position] es su sitio en la lista original (para exportar igual).
 */
data class UnavailableSong(
    val title: String,
    val artist: String,
    val album: String = "",
    val durationMs: Long = 0L,
    val position: Int = 0,
    /** Candidato de YouTube hallado en segundo plano (sin confirmar). */
    val candidateVideoId: String? = null,
    val candidateTitle: String? = null,
    val candidateArtist: String? = null,
    val candidateDurationSec: Long = 0L,
    val candidateThumbnailUrl: String? = null
)

/** Emisora guardada por el usuario (Radio Browser). */
data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val country: String = "",
    val genre: String = "",
    val bitrateKbps: Int = 0,
    val logoUrl: String? = null,
    val codec: String = ""
) {
    /** Song reproducible con la URL directa del stream en vivo. */
    fun toSong(): Song = Song(
        id = songIdFor(id),
        title = name,
        artist = listOf(country, genre).filter { it.isNotBlank() }
            .joinToString(" · ").ifBlank { "Emisora" },
        album = "",
        albumId = 0L,
        durationMs = 0L,
        uri = streamUrl,
        albumArtUri = logoUrl,
        streamBitrateKbps = bitrateKbps.takeIf { it > 0 },
        isRadioStation = true
    )

    companion object {
        /** Id estable en un rango negativo propio, lejos de los
         *  ids online secuenciales y de los MediaStore locales. */
        fun songIdFor(stationId: String): Long =
            -2_000_000_000L - (stationId.hashCode().toLong() and 0x7fffffffL)
    }
}

/** Podcast guardado por el usuario (directorio RSS). */
data class PodcastShow(
    val id: String,
    val title: String,
    val feedUrl: String,
    val imageUrl: String? = null,
    val author: String = "",
    /** Portada del programa guardada en el teléfono (ruta local). */
    val localImagePath: String? = null
) {
    /** Portada canónica del programa: local primero, URL si falta. */
    fun coverUri(): String? = localImagePath?.let { "file://$it" } ?: imageUrl
}

/** Episodio de un feed RSS. */
data class PodcastEpisode(
    val guid: String,
    val title: String,
    val publishedMs: Long = 0L,
    val durationMs: Long = 0L,
    val audioUrl: String,
    val imageUrl: String? = null,
    /** Tamaño del enclosure en bytes (0 si el RSS no lo da). */
    val audioBytes: Long = 0L,
    /** Tipo MIME del enclosure, si el RSS lo da. */
    val audioMimeType: String = ""
) {
    /** Bitrate estimado (kbps) desde tamaño y duración del
     *  RSS; null si falta alguno de los dos datos. */
    fun estimatedBitrateKbps(): Int? {
        if (audioBytes <= 0L || durationMs <= 0L) return null
        return ((audioBytes * 8L) / durationMs).toInt().takeIf { it > 0 }
    }

    /** Song reproducible del episodio: desde [localUri] si
     *  está descargado, o con la URL directa del feed. */
    fun toSong(show: PodcastShow, localUri: String? = null): Song = Song(
        id = songIdFor(show.feedUrl, guid),
        title = title,
        artist = show.title,
        album = show.author,
        albumId = 0L,
        durationMs = durationMs,
        uri = localUri ?: audioUrl,
        // La portada del programa manda siempre (una por
        // entidad); la imagen propia del episodio no se usa.
        albumArtUri = show.coverUri(),
        albumArtLargeUri = show.coverUri(),
        isPodcastEpisode = true,
        streamBitrateKbps = estimatedBitrateKbps(),
        podcastFeedUrl = show.feedUrl,
        podcastGuid = guid,
        podcastAudioUrl = audioUrl
    )

    companion object {
        fun songIdFor(feedUrl: String, guid: String): Long =
            -3_000_000_000L - ((feedUrl + "|" + guid).hashCode().toLong() and 0x7fffffffL)

        fun progressKey(feedUrl: String, guid: String): String = "$feedUrl|$guid"
    }
}

/** Caché de un feed RSS: validadores HTTP (ETag y
 *  Last-Modified) y los episodios ya bajados, para pedir
 *  el feed con descarga condicional y no bajar el cuerpo
 *  entero si el servidor responde 304. */
data class PodcastFeedCache(
    val etag: String? = null,
    val lastModified: String? = null,
    /** True si la lista guardada es el feed completo (no
     *  quedó cortada por el límite de la petición). */
    val complete: Boolean = false,
    val episodes: List<PodcastEpisode> = emptyList()
)

/** Progreso guardado de un episodio. Guarda también los datos
 *  del programa y del episodio para que «Sigue escuchando»
 *  pueda pintar episodios de podcasts NO agregados como
 *  «míos» sin tener que volver a pedir el feed. */
data class PodcastProgress(
    val positionMs: Long = 0L,
    val listened: Boolean = false,
    /** Última vez que se escuchó (ordena «Sigue escuchando»). */
    val updatedAtMs: Long = 0L,
    val feedUrl: String = "",
    val guid: String = "",
    val showTitle: String = "",
    val showAuthor: String = "",
    val showImageUrl: String? = null,
    val episodeTitle: String = "",
    val episodeImageUrl: String? = null,
    val audioUrl: String = "",
    val durationMs: Long = 0L,
    val audioBytes: Long = 0L,
    val audioMimeType: String = "",
    val publishedMs: Long = 0L
)

/** Playlist online guardada como referencia (grupo
 *  «De YouTube» en Playlists). */
data class SavedOnlinePlaylist(
    val url: String,
    val title: String,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
    val thumbnailLargeUrl: String? = null,
    /** Portada guardada en el teléfono (ruta local). */
    val localThumbnailPath: String? = null,
    val localThumbnailLargePath: String? = null,
    /** Canciones guardadas con la playlist (detalle sin conexión). */
    val songs: List<SavedOnlineSong> = emptyList(),
    /** El usuario quitó la foto: no volver a descargarla sola. */
    val coverRemoved: Boolean = false
) {
    fun coverUri(): String? =
        localThumbnailPath?.let { "file://$it" } ?: thumbnailUrl

    fun coverLargeUri(): String? =
        localThumbnailLargePath?.let { "file://$it" }
            ?: localThumbnailPath?.let { "file://$it" }
            ?: thumbnailLargeUrl
}

/** Canción de una playlist online guardada. */
data class SavedOnlineSong(
    val videoId: String,
    val title: String,
    val artist: String,
    val durationSec: Long = 0L,
    val thumbnailUrl: String? = null,
    val thumbnailLargeUrl: String? = null,
    /** Miniatura guardada en el teléfono (ruta local). */
    val localThumbnailPath: String? = null,
    /** Álbum real de la canción cuando la fuente lo da: sin
     *  guardarlo, descargar desde la playlist guardada (sin
     *  conexión al detalle) perdía el álbum. */
    val album: String? = null
) {
    fun coverUri(): String? =
        localThumbnailPath?.let { "file://$it" } ?: thumbnailUrl
}

/** Detalles de una descarga activa: tamaño total, cuánto va
 *  y velocidad, para mostrarlos en Now Playing, Descargas y
 *  la notificación. */
data class ActiveDownload(
    val key: String,
    val title: String,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    /** Estado visible sin spam: «Reintentando · intento 3 ·
     *  próximo en 20 s», «Pausada», «Esperando acción: …». */
    val status: String = "",
    val attempt: Int = 0,
    val paused: Boolean = false,
    /** Esperando acción del usuario (fallo permanente):
     *  el reintento manual siempre busca enlace fresco. */
    val waitingAction: Boolean = false
) {
    val percent: Int
        get() = if (totalBytes > 0L) {
            ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
        } else 0
    val fraction: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
        } else 0f
}

/** Episodio descargado en el teléfono. */
data class PodcastDownload(
    val uri: String,
    val mediaId: Long = -1L,
    val fileName: String = "",
    val downloadedAtMs: Long = 0L
)

/** Episodio empezado para la vista «Sigue escuchando». */
data class PodcastContinueItem(
    val show: PodcastShow,
    val episode: PodcastEpisode,
    val progress: PodcastProgress
)

/**
 * Amplía la URL de portada de Google/ytimg reescribiendo su
 * sufijo de tamaño hacia arriba: esos CDN sirven la versión
 * mayor que tenga la fuente (si es menor, su máximo; pedir
 * más no da 404). La pequeña de listas no pasa por aquí.
 */
/**
 * Miniatura de lista: la misma foto pedida a ~240 px para
 * que las filas nunca descarguen la grande; la grande
 * (512) se pide solo en detalle y Now Playing.
 */
fun smallCoverUrl(url: String): String {
    var result = url
    result = Regex("=w\\d+-h\\d+").replace(result, "=w240-h240")
    result = Regex("=s\\d+").replace(result, "=s240")
    return result
}

/**
 * URL de portada SOLO para descargar y guardar (incrustada en
 * el archivo y como foto local): 1024x1024 en Google/iTunes y
 * maxresdefault (1280x720) en videos de YouTube, para que el
 * Now Playing no enseñe una foto blanda. El streaming NO pasa
 * por aquí: sigue con la grande de 512 de [upscaleCoverUrl] y
 * las listas con la de ~240. Con el ahorro de datos activo en
 * conexión medida se pide lo de hoy (512 / hqdefault / la de
 * iTunes tal cual), sin gastar de más. Si la fuente es menor,
 * el CDN sirve su máximo; maxresdefault puede no existir
 * (404 con placeholder 120x90): quien descarga valida el
 * tamaño real y cae a sddefault/hqdefault.
 */
fun downloadCoverUrl(url: String, dataSaverActive: Boolean): String {
    if (dataSaverActive) return upscaleCoverUrl(url)
    var result = url
    if (result.contains("googleusercontent.com") ||
        result.contains("ggpht.com")
    ) {
        result = Regex("=w\\d+-h\\d+").replace(result, "=w1024-h1024")
        result = Regex("=s\\d+").replace(result, "=s1024")
    }
    if (result.contains("mzstatic.com")) {
        // iTunes: .../600x600bb.jpg -> .../1024x1024bb.jpg
        result = Regex("/\\d+x\\d+(bb)?(\\.jpe?g)")
            .replace(result, "/1024x1024$1$2")
    }
    if (result.contains("i.ytimg.com")) {
        result = Regex(
            "/(default|mqdefault|hqdefault|sddefault)(\\.jpg)?(\\?.*)?$"
        ).replace(result, "/maxresdefault.jpg")
    }
    return result
}

fun upscaleCoverUrl(url: String): String {
    var result = url
    if (result.contains("googleusercontent.com") ||
        result.contains("ggpht.com")
    ) {
        // Calidad responsable: 720 basta para detalle y
        // Now Playing sin bajar el original pesado.
        result = Regex("=w\\d+-h\\d+").replace(result, "=w512-h512")
        result = Regex("=s\\d+").replace(result, "=s512")
    }
    if (result.contains("i.ytimg.com")) {
        val lower = result.lowercase()
        val hasBig = listOf(
            "hqdefault", "sddefault", "maxresdefault"
        ).any { lower.contains(it) }
        if (!hasBig) {
            result = Regex("/(default|mqdefault)(\\.jpg)?(\\?.*)?$")
                .replace(result, "/hqdefault.jpg")
            if (result == url) {
                result = Regex("(default|mqdefault)")
                    .replace(result, "hqdefault")
            }
        }
    }
    return result
}
