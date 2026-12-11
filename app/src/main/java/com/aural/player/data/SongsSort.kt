// Orden de la biblioteca local (1.5.2): Canciones, Artistas
// y Álbumes, cada lista con su criterio + dirección
// guardados. Playlists, carpetas y la búsqueda online
// conservan su orden. Comparadores puros, sin Android, para
// poder razonarlos solos.
package com.aural.player.data

import com.aural.player.shared.splitArtistNames
import com.aural.player.shared.statNameKey

/**
 * Lo que la hoja de orden necesita saber de cualquier
 * criterio, sea de canciones, artistas o álbumes: id
 * guardado, etiqueta visible, si la barra A-Z tiene sentido
 * y cómo se lee la dirección activa en claro.
 */
interface LibrarySortCriterion {
    val id: String
    val label: String
    val alphabetical: Boolean
    fun directionLabel(reversed: Boolean): String
}

/** Criterios de orden de Canciones, en el orden de la hoja. */
enum class SongsSortCriterion(
    override val id: String,
    override val label: String
) : LibrarySortCriterion {
    RECENT("recent", "Más recientes"),
    PLAYED("played", "Más escuchadas"),
    TITLE("title", "A a la Z"),
    ARTIST("artist", "Artista"),
    DURATION("duration", "Duración");

    /** ¿La barra A-Z tiene sentido con este criterio? */
    override val alphabetical: Boolean
        get() = this == TITLE || this == ARTIST

    /** Qué significa la dirección activa, en claro. */
    override fun directionLabel(reversed: Boolean): String = when (this) {
        RECENT -> if (reversed) {
            "De la más vieja a la más nueva"
        } else {
            "De la más nueva a la más vieja"
        }
        PLAYED -> if (reversed) {
            "De la menos a la más escuchada"
        } else {
            "De la más a la menos escuchada"
        }
        TITLE -> if (reversed) "De la Z a la A" else "De la A a la Z"
        ARTIST -> if (reversed) {
            "Artista de la Z a la A"
        } else {
            "Artista de la A a la Z"
        }
        DURATION -> if (reversed) {
            "De la más larga a la más corta"
        } else {
            "De la más corta a la más larga"
        }
    }

    companion object {
        fun of(id: String?): SongsSortCriterion =
            entries.firstOrNull { it.id == id } ?: TITLE
    }
}

/** Preferencia guardada: criterio + dirección invertida o no. */
data class SongsSort(
    val criterion: SongsSortCriterion = SongsSortCriterion.TITLE,
    val reversed: Boolean = false
) {
    fun encode(): String =
        criterion.id + if (reversed) "|inv" else "|normal"

    companion object {
        fun decode(raw: String?): SongsSort {
            if (raw.isNullOrBlank()) return SongsSort()
            val parts = raw.split("|")
            return SongsSort(
                criterion = SongsSortCriterion.of(parts.firstOrNull()),
                reversed = parts.getOrNull(1) == "inv"
            )
        }
    }
}

/**
 * Ordena [songs] según [sort]. [listenedSeconds] es el tiempo
 * escuchado total del registro v2 (el mismo de Estadísticas);
 * una canción que nunca sonó vale 0 y no desaparece: en
 * «Más escuchadas» queda al final y al invertir queda donde
 * toca por su 0. Desempate estable siempre (título, artista
 * e id en A-Z) para que la lista no baile entre aperturas;
 * en los criterios alfabéticos invertir es el inverso real,
 * título incluido. Fecha o duración a 0 (MediaStore no la
 * trajo) ordena como 0, sin inventar nada.
 */
fun sortSongs(
    songs: List<Song>,
    sort: SongsSort,
    listenedSeconds: Map<Long, Long>
): List<Song> {
    if (songs.size < 2) return songs
    val dir = if (sort.reversed) -1 else 1
    fun tie(a: Song, b: Song): Int {
        val byTitle = a.title.lowercase()
            .compareTo(b.title.lowercase())
        if (byTitle != 0) return byTitle
        val byArtist = a.artist.lowercase()
            .compareTo(b.artist.lowercase())
        if (byArtist != 0) return byArtist
        return a.id.compareTo(b.id)
    }
    return songs.sortedWith { a, b ->
        val primary = when (sort.criterion) {
            // Natural: la más nueva primero (DATE_ADDED real).
            SongsSortCriterion.RECENT ->
                b.dateAddedSec.compareTo(a.dateAddedSec) * dir
            // Natural: la más escuchada primero.
            SongsSortCriterion.PLAYED -> {
                val sa = listenedSeconds[a.id] ?: 0L
                val sb = listenedSeconds[b.id] ?: 0L
                sb.compareTo(sa) * dir
            }
            SongsSortCriterion.TITLE -> tie(a, b) * dir
            SongsSortCriterion.ARTIST -> {
                val byArtist = a.artist.lowercase()
                    .compareTo(b.artist.lowercase())
                (if (byArtist != 0) byArtist else tie(a, b)) * dir
            }
            // Natural: de la más corta a la más larga.
            SongsSortCriterion.DURATION ->
                a.durationMs.compareTo(b.durationMs) * dir
        }
        if (primary != 0) primary else tie(a, b)
    }
}

/** Criterios de orden de Artistas, en el orden de la hoja. */
enum class ArtistsSortCriterion(
    override val id: String,
    override val label: String
) : LibrarySortCriterion {
    RECENT("recent", "Más recientes"),
    PLAYED("played", "Más escuchados"),
    NAME("name", "A a la Z"),
    COUNT("count", "Más canciones");

    /** ¿La barra A-Z tiene sentido con este criterio? */
    override val alphabetical: Boolean
        get() = this == NAME

    /** Qué significa la dirección activa, en claro. */
    override fun directionLabel(reversed: Boolean): String = when (this) {
        // Reciente no es el artista: es su canción agregada
        // más nueva, y la etiqueta lo dice tal cual.
        RECENT -> if (reversed) {
            "De la última canción agregada más vieja a la más reciente"
        } else {
            "De la última canción agregada más reciente a la más vieja"
        }
        PLAYED -> if (reversed) {
            "Del menos al más escuchado"
        } else {
            "Del más al menos escuchado"
        }
        NAME -> if (reversed) "De la Z a la A" else "De la A a la Z"
        COUNT -> if (reversed) {
            "Del que menos canciones tiene al que más"
        } else {
            "Del que más canciones tiene al que menos"
        }
    }

    companion object {
        fun of(id: String?): ArtistsSortCriterion =
            entries.firstOrNull { it.id == id } ?: NAME
    }
}

/** Preferencia guardada de Artistas: criterio + dirección. */
data class ArtistsSort(
    val criterion: ArtistsSortCriterion = ArtistsSortCriterion.NAME,
    val reversed: Boolean = false
) {
    fun encode(): String =
        criterion.id + if (reversed) "|inv" else "|normal"

    companion object {
        fun decode(raw: String?): ArtistsSort {
            if (raw.isNullOrBlank()) return ArtistsSort()
            val parts = raw.split("|")
            return ArtistsSort(
                criterion = ArtistsSortCriterion.of(parts.firstOrNull()),
                reversed = parts.getOrNull(1) == "inv"
            )
        }
    }
}

/** Criterios de orden de Álbumes, en el orden de la hoja. */
enum class AlbumsSortCriterion(
    override val id: String,
    override val label: String
) : LibrarySortCriterion {
    RECENT("recent", "Más recientes"),
    PLAYED("played", "Más escuchados"),
    TITLE("title", "A a la Z"),
    ARTIST("artist", "Artista"),
    DURATION("duration", "Duración");

    /** ¿La barra A-Z tiene sentido con este criterio? */
    override val alphabetical: Boolean
        get() = this == TITLE || this == ARTIST

    /** Qué significa la dirección activa, en claro. */
    override fun directionLabel(reversed: Boolean): String = when (this) {
        // Igual que en Artistas: manda la canción agregada
        // más nueva del álbum, no una fecha del álbum.
        RECENT -> if (reversed) {
            "De la última canción agregada más vieja a la más reciente"
        } else {
            "De la última canción agregada más reciente a la más vieja"
        }
        PLAYED -> if (reversed) {
            "Del menos al más escuchado"
        } else {
            "Del más al menos escuchado"
        }
        TITLE -> if (reversed) "De la Z a la A" else "De la A a la Z"
        ARTIST -> if (reversed) {
            "Artista de la Z a la A"
        } else {
            "Artista de la A a la Z"
        }
        DURATION -> if (reversed) {
            "Del más largo al más corto"
        } else {
            "Del más corto al más largo"
        }
    }

    companion object {
        fun of(id: String?): AlbumsSortCriterion =
            entries.firstOrNull { it.id == id } ?: TITLE
    }
}

/** Preferencia guardada de Álbumes: criterio + dirección. */
data class AlbumsSort(
    val criterion: AlbumsSortCriterion = AlbumsSortCriterion.TITLE,
    val reversed: Boolean = false
) {
    fun encode(): String =
        criterion.id + if (reversed) "|inv" else "|normal"

    companion object {
        fun decode(raw: String?): AlbumsSort {
            if (raw.isNullOrBlank()) return AlbumsSort()
            val parts = raw.split("|")
            return AlbumsSort(
                criterion = AlbumsSortCriterion.of(parts.firstOrNull()),
                reversed = parts.getOrNull(1) == "inv"
            )
        }
    }
}

/** Artista con su métrica ya calculada: el comparador nunca
 *  suma, parte tags ni pasa a minúsculas (con miles de
 *  canciones eso se repetiría en cada comparación). */
private class ArtistSortEntry(
    val artist: Artist,
    val nameKey: String,
    val metric: Long
)

/**
 * Ordena [artists] según [sort], con la misma semántica que
 * [sortSongs]: la métrica se calcula una sola vez por
 * tarjeta y solo la del criterio activo, quien vale 0 no
 * desaparece (en natural queda al final y al invertir queda
 * donde toca por su 0), desempate estable A-Z por nombre
 * que en los criterios no alfabéticos NO se invierte, y en
 * el alfabético invertir es el inverso real, desempates
 * incluidos. Fecha a 0 (MediaStore no la trajo) ordena
 * como 0. «Artista misterioso» se queda visible en su
 * letra A: aquí nadie se esconde, que esto es la
 * biblioteca y no un top.
 *
 * «Más escuchados» cuenta como Estadísticas: los segundos
 * v2 de cada canción única visible van enteros a cada
 * participante de su tag ([splitArtistNames] +
 * [statNameKey], insensible a mayúsculas), así un feat
 * suma en su artista aunque no sea el primero. La
 * biblioteca, en cambio, agrupa por el tag exacto
 * (groupByArtist), así que hay tarjetas que no son una
 * identidad única de estadísticas y se resuelven sin
 * inventar ni contar dos veces:
 * - Tarjeta cuyo nombre es un solo participante: usa el
 *   total de ese participante, feats en otros tags
 *   incluidos. Si el mismo artista viene con dos
 *   mayúsculas en dos tarjetas, ambas leen ese mismo total,
 *   que es lo que Estadísticas dice de él.
 * - Tarjeta de tag combinado («A & B», «A feat. B») o
 *   «Artista misterioso» (el marcador de sin-artista no es
 *   participante de nada): usa los segundos de sus propias
 *   canciones, sin repartirlos ni sumarle los totales de
 *   sus participantes, que eso sí sería doble invento.
 */
fun sortArtists(
    artists: List<Artist>,
    sort: ArtistsSort,
    listenedSeconds: Map<Long, Long>
): List<Artist> {
    if (artists.size < 2) return artists
    val dir = if (sort.reversed) -1 else 1

    // Participantes por tag, cacheados: partir un tag crea su
    // regex, y los tags distintos son muchos menos que las
    // canciones.
    val participantsByTag = mutableMapOf<String, List<String>>()
    fun participants(tag: String): List<String> =
        participantsByTag.getOrPut(tag) { splitArtistNames(tag) }

    // Segundos por participante, solo si el criterio los
    // pide: una pasada por las canciones únicas visibles
    // (por id, por si una tarjeta repitiera una).
    val secondsByParticipant = mutableMapOf<String, Long>()
    if (sort.criterion == ArtistsSortCriterion.PLAYED) {
        val visibleSongs = artists.flatMap { it.songs }
            .distinctBy { it.id }
        for (song in visibleSongs) {
            val seconds = listenedSeconds[song.id] ?: 0L
            if (seconds == 0L) continue
            for (name in participants(song.artist)) {
                val key = statNameKey(name)
                secondsByParticipant[key] =
                    (secondsByParticipant[key] ?: 0L) + seconds
            }
        }
    }

    fun playedSeconds(artist: Artist): Long {
        val names = participants(artist.name)
        // Un solo participante Y que sea el nombre entero de
        // la tarjeta: «Artista misterioso & X» parte en solo
        // X (el marcador se salta), pero la tarjeta no es X.
        val single = names.singleOrNull()
        if (single != null &&
            statNameKey(single) == statNameKey(artist.name)
        ) {
            return secondsByParticipant[statNameKey(single)] ?: 0L
        }
        return artist.songs.distinctBy { it.id }
            .sumOf { listenedSeconds[it.id] ?: 0L }
    }

    val entries = artists.map { artist ->
        val metric = when (sort.criterion) {
            // La canción agregada más nueva de la tarjeta.
            ArtistsSortCriterion.RECENT ->
                artist.songs.maxOfOrNull { it.dateAddedSec } ?: 0L
            ArtistsSortCriterion.PLAYED -> playedSeconds(artist)
            ArtistsSortCriterion.NAME -> 0L
            // Las que la tarjeta enseña, tal cual.
            ArtistsSortCriterion.COUNT -> artist.songs.size.toLong()
        }
        ArtistSortEntry(artist, artist.name.lowercase(), metric)
    }

    fun tie(a: ArtistSortEntry, b: ArtistSortEntry): Int {
        val byName = a.nameKey.compareTo(b.nameKey)
        if (byName != 0) return byName
        // Mismo nombre con otras mayúsculas: el nombre exacto
        // decide, para que la lista no baile entre aperturas.
        return a.artist.name.compareTo(b.artist.name)
    }
    return entries.sortedWith { a, b ->
        val primary = when (sort.criterion) {
            // Natural: la canción más nueva primero.
            ArtistsSortCriterion.RECENT ->
                b.metric.compareTo(a.metric) * dir
            // Natural: el más escuchado primero.
            ArtistsSortCriterion.PLAYED ->
                b.metric.compareTo(a.metric) * dir
            ArtistsSortCriterion.NAME -> tie(a, b) * dir
            // Natural: el de más canciones primero.
            ArtistsSortCriterion.COUNT ->
                b.metric.compareTo(a.metric) * dir
        }
        if (primary != 0) primary else tie(a, b)
    }.map { it.artist }
}

/** Álbum con su métrica ya calculada, como [ArtistSortEntry]:
 *  [Album.totalDurationMs] suma en cada acceso, así que se
 *  lee una vez por álbum y nunca dentro del comparador. */
private class AlbumSortEntry(
    val album: Album,
    val titleKey: String,
    val artistKey: String,
    val metric: Long
)

/**
 * Ordena [albums] según [sort], con la misma semántica que
 * [sortSongs] y [sortArtists]: métrica una sola vez por
 * álbum y solo la del criterio activo, quien vale 0 no
 * desaparece, desempate estable A-Z (título, artista e id)
 * que en los criterios no alfabéticos NO se invierte. En
 * los alfabéticos invertir es el inverso real de lo
 * visible, título y artista incluidos; el id es interno y
 * solo desempata homónimos idénticos a la vista, siempre
 * ascendente en las dos direcciones, para que esos álbumes
 * no salten de sitio al invertir. Fecha o duración a 0
 * ordena como 0.
 *
 * Cada álbum es el grupo real de la biblioteca (albumId de
 * MediaStore + nombre, groupByAlbum): «Más escuchados» suma
 * los segundos v2 de SUS canciones, sin fundir homónimos de
 * otro artista que se llamen igual. «Artista» ordena por el
 * artista visible de la tarjeta y luego por título, y la
 * duración natural va de corta a larga, como en Canciones.
 */
fun sortAlbums(
    albums: List<Album>,
    sort: AlbumsSort,
    listenedSeconds: Map<Long, Long>
): List<Album> {
    if (albums.size < 2) return albums
    val dir = if (sort.reversed) -1 else 1
    val entries = albums.map { album ->
        val metric = when (sort.criterion) {
            // La canción agregada más nueva del álbum.
            AlbumsSortCriterion.RECENT ->
                album.songs.maxOfOrNull { it.dateAddedSec } ?: 0L
            AlbumsSortCriterion.PLAYED -> album.songs
                .distinctBy { it.id }
                .sumOf { listenedSeconds[it.id] ?: 0L }
            AlbumsSortCriterion.TITLE -> 0L
            AlbumsSortCriterion.ARTIST -> 0L
            AlbumsSortCriterion.DURATION -> album.totalDurationMs
        }
        AlbumSortEntry(
            album,
            album.title.lowercase(),
            album.artist.lowercase(),
            metric
        )
    }

    // Lo visible, sin el id: es lo único que la dirección
    // alfabética invierte.
    fun visibleTie(a: AlbumSortEntry, b: AlbumSortEntry): Int {
        val byTitle = a.titleKey.compareTo(b.titleKey)
        if (byTitle != 0) return byTitle
        return a.artistKey.compareTo(b.artistKey)
    }
    fun tie(a: AlbumSortEntry, b: AlbumSortEntry): Int {
        val visible = visibleTie(a, b)
        if (visible != 0) return visible
        // Homónimos idénticos a la vista: el id interno
        // desempata siempre ascendente, también invertido.
        return a.album.id.compareTo(b.album.id)
    }
    return entries.sortedWith { a, b ->
        val primary = when (sort.criterion) {
            // Natural: la canción más nueva primero.
            AlbumsSortCriterion.RECENT ->
                b.metric.compareTo(a.metric) * dir
            // Natural: el más escuchado primero.
            AlbumsSortCriterion.PLAYED ->
                b.metric.compareTo(a.metric) * dir
            // Solo lo visible lleva la dirección: si título y
            // artista empatan, primary vale 0 y el desempate
            // de abajo pone el id ascendente.
            AlbumsSortCriterion.TITLE -> visibleTie(a, b) * dir
            AlbumsSortCriterion.ARTIST -> {
                val byArtist = a.artistKey.compareTo(b.artistKey)
                val visible = if (byArtist != 0) {
                    byArtist
                } else {
                    a.titleKey.compareTo(b.titleKey)
                }
                visible * dir
            }
            // Natural: del más corto al más largo.
            AlbumsSortCriterion.DURATION ->
                a.metric.compareTo(b.metric) * dir
        }
        if (primary != 0) primary else tie(a, b)
    }.map { it.album }
}
