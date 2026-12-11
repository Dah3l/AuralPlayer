// Orden de la lista de Canciones (1.5.2): criterio +
// dirección guardados. Solo Canciones: álbumes, artistas,
// playlists y la búsqueda online conservan su orden.
// Comparador puro, sin Android, para poder razonarlo solo.
package com.aural.player.data

/** Criterios de orden de Canciones, en el orden de la hoja. */
enum class SongsSortCriterion(val id: String, val label: String) {
    RECENT("recent", "Más recientes"),
    PLAYED("played", "Más escuchadas"),
    TITLE("title", "A a la Z"),
    ARTIST("artist", "Artista"),
    DURATION("duration", "Duración");

    /** ¿La barra A-Z tiene sentido con este criterio? */
    val alphabetical: Boolean
        get() = this == TITLE || this == ARTIST

    /** Qué significa la dirección activa, en claro. */
    fun directionLabel(reversed: Boolean): String = when (this) {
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
