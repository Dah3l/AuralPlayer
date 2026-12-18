// Escaneo de la biblioteca de audio local mediante MediaStore
package com.aural.player.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repositorio que lee todas las pistas de audio del dispositivo
 * usando MediaStore (sin copiar archivos, solo metadatos).
 */
class MusicRepository(private val context: Context) {

    /**
     * Escanea MediaStore y devuelve las canciones ordenadas por título.
     * Se ejecuta en un hilo de fondo para no bloquear la interfaz.
     */
    suspend fun scanSongs(): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        // Columnas necesarias: id, título, artista, álbum, duración, pista.
        // RELATIVE_PATH solo existe en API 29+; pedirla en Android 8/9 hace
        // fallar la consulta entera. En API < 29 se pide DATA y la carpeta
        // se deriva de la ruta absoluta.
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.IS_MUSIC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                add(MediaStore.Audio.Media.DATA)
            }
            add(MediaStore.Audio.Media.DATE_ADDED)
            // YEAR: año del álbum/pista si el tag lo trae;
            // puede venir nulo o 0 (no consta).
            add(MediaStore.Audio.Media.YEAR)
        }.toTypedArray()

        // Solo pistas musicales reales, con duración mínima razonable
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        context.contentResolver.query(collection, projection, selection, null, sortOrder)
            ?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                // RELATIVE_PATH solo existe en API 29+; en versiones anteriores
                // la carpeta se deriva de DATA (ruta absoluta).
                val relPathCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                // DATE_ADDED (segundos): alimenta "Agregadas recientemente". v1.0.9.
                val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                // YEAR defensivo: si un proveedor no lo devuelve,
                // el año queda en 0 (no consta) sin tumbar el escaneo.
                val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val duration = cursor.getLong(durationCol)
                    // Descartar clips muy cortos (tonos de notificación, etc.)
                    if (duration < 5_000) continue

                    val uri = ContentUris.withAppendedId(collection, id)
                    // Solo años reales (> 0); nulo/0/negativo = no consta.
                    val year = if (yearCol >= 0 && !cursor.isNull(yearCol)) {
                        cursor.getInt(yearCol).takeIf { it > 0 } ?: 0
                    } else 0
                    songs += Song(
                        id = id,
                        title = cursor.getString(titleCol) ?: "Artista misterioso",
                        artist = cleanMediaMetadata(cursor.getString(artistCol)),
                        album = cleanMediaMetadata(cursor.getString(albumCol)),
                        albumId = cursor.getLong(albumIdCol),
                        durationMs = duration,
                        uri = uri.toString(),
                        albumArtUri = albumArtUriFor(cursor.getLong(albumIdCol)),
                        trackNumber = cursor.getInt(trackCol),
                        folderPath = if (relPathCol >= 0)
                            cursor.getString(relPathCol) ?: ""
                        else folderPathFromData(
                            if (dataCol >= 0) cursor.getString(dataCol) else null
                        ),
                        dateAddedSec = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol) else 0,
                        year = year
                    )
                }
            }

        songs
    }


    /**
     * Deriva la carpeta (formato RELATIVE_PATH, p. ej. "Music/Aural/")
     * desde la ruta absoluta de DATA, para Android 8/9.
     */
    private fun folderPathFromData(dataPath: String?): String {
        if (dataPath.isNullOrBlank()) return ""
        val parent = java.io.File(dataPath).parent ?: return ""
        val root = Environment.getExternalStorageDirectory().absolutePath
        val rel = when {
            parent == root -> ""
            parent.startsWith("$root/") -> parent.removePrefix("$root/")
            else -> parent
        }
        return if (rel.isEmpty()) "" else "$rel/"
    }

    /**
     * Construye la URI de la carátula del álbum a partir del ALBUM_ID.
     * Truco estándar: el art es el álbum + 16334 en el contenido de álbunes.
     */
    private fun albumArtUriFor(albumId: Long): String? = try {
        ContentUris.withAppendedId(
            android.net.Uri.parse("content://media/external/audio/albumart"),
            albumId
        ).toString()
    } catch (e: Exception) {
        null
    }

    /**
     * Limpia los marcadores "<unknown>" que inserta MediaStore.
     */
    private fun cleanMediaMetadata(value: String?): String {
        if (value.isNullOrBlank() || value.equals("<unknown artist>", true)
            || value.equals("<unknown>", true)
        ) return "Artista misterioso"
        return value
    }

    /** Agrupa las canciones por artista, ordenado alfabéticamente. */
    fun groupByArtist(songs: List<Song>): List<Artist> =
        songs.groupBy { it.artist }
            .map { (name, list) -> Artist(name, list) }
            .sortedBy { it.name.lowercase() }

    /** Agrupa las canciones por carpeta del dispositivo, ordenado alfabéticamente. */
    fun groupByFolder(songs: List<Song>): List<Folder> =
        songs.groupBy { it.folderPath.ifBlank { "Desconocida" } }
            .map { (path, list) -> Folder(path, list.sortedBy { it.title.lowercase() }) }
            .sortedBy { it.displayName.lowercase() }

    /** Agrupa las canciones por álbum, ordenado alfabéticamente. */
    fun groupByAlbum(songs: List<Song>): List<Album> =
        songs.groupBy { it.albumId to it.album }
            .map { (key, list) ->
                Album(
                    // ID único por grupo: el mismo albumId puede venir con
                    // distinto nombre en archivos mal etiquetados
                    id = (key.first to key.second).hashCode().toLong(),
                    title = key.second,
                    artist = list.first().artist,
                    // Orden del álbum: número de pista; sin pista
                    // (descargas viejas), el orden en que se agregaron.
                    songs = list.sortedWith(
                        compareBy(
                            { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE },
                            { it.dateAddedSec },
                            { it.title.lowercase() }
                        )
                    )
                )
            }
            .sortedBy { it.title.lowercase() }
}
