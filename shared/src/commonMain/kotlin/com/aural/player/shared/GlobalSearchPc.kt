// Búsqueda global PC (como Tauon/Elisa/Spotify escritorio): una
// sola barra Ctrl+K y resultados agrupados canciones, artistas,
// álbumes y playlists. Un clic reproduce o abre, sin segunda barra.
package com.aural.player.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun GlobalSearchPc(
    query: String,
    songs: List<Song>,
    playlists: List<Playlist>,
    favorites: Set<String>,
    loadCoverBytes: (Song) -> ByteArray?,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String, String, String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenFavorites: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val q = query.trim()
    val matchedSongs = remember(songs, q) {
        songs.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) ||
                it.album.contains(q, true)
        }.sortedWith(
            compareByDescending<Song> { it.title.startsWith(q, true) }
                .thenBy { it.title.lowercase() }
        )
    }
    val matchedArtists = remember(songs, q) {
        songs.groupBy { it.artist }
            .filterKeys { it.contains(q, true) && it.isNotBlank() }
            .map { (name, list) -> name to list }
            .sortedBy { it.first.lowercase() }
    }
    val matchedAlbums = remember(songs, q) {
        songs.filter { it.album.isNotBlank() }
            .groupBy { "${it.album}\u0001${it.artist}" }
            .filter { (key, _) ->
                val album = key.substringBefore('\u0001')
                val artist = key.substringAfter('\u0001')
                album.contains(q, true) || artist.contains(q, true)
            }
            .map { (key, list) ->
                Triple(key, list.first().album, list.first().artist) to list
            }
            .sortedBy { it.first.second.lowercase() }
    }
    val matchedPlaylists = remember(playlists, q) {
        playlists.filter { it.name.contains(q, true) }
    }
    val showFavorites = "favoritas".contains(q, true) && favorites.isNotEmpty()
    val empty = matchedSongs.isEmpty() && matchedArtists.isEmpty() &&
        matchedAlbums.isEmpty() && matchedPlaylists.isEmpty() && !showFavorites

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (empty) {
            AuriEmptyPc(
                "Nada coincide con «$q». Prueba con artista y título.",
                AuriPosePc.LUPA
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 1100.dp),
                contentPadding = PaddingValues(
                    start = 24.dp, end = 40.dp, top = 8.dp, bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (matchedArtists.isNotEmpty()) {
                    item { SearchSectionTitle("Artistas") }
                    items(matchedArtists, key = { "a:" + it.first }) { (name, list) ->
                        SearchRow(
                            title = name,
                            subtitle = "Artista · ${list.size} canciones",
                            coverSong = list.firstOrNull(),
                            loadCoverBytes = loadCoverBytes,
                            round = true
                        ) { onOpenArtist(name) }
                    }
                }
                if (matchedAlbums.isNotEmpty()) {
                    item { SearchSectionTitle("Álbumes") }
                    items(matchedAlbums, key = { "al:" + it.first.first }) { (info, list) ->
                        SearchRow(
                            title = info.second,
                            subtitle = "Álbum · ${info.third} · ${list.size} canciones",
                            coverSong = list.firstOrNull(),
                            loadCoverBytes = loadCoverBytes
                        ) {
                            onOpenAlbum(
                                info.first, info.second,
                                "${info.third} · ${list.size} canciones"
                            )
                        }
                    }
                }
                if (matchedPlaylists.isNotEmpty() || showFavorites) {
                    item { SearchSectionTitle("Playlists") }
                    if (showFavorites) {
                        item {
                            SearchRow(
                                title = "Favoritas",
                                subtitle = "Playlist · ${favorites.size} canciones",
                                coverSong = songs.firstOrNull {
                                    it.filePath in favorites
                                },
                                loadCoverBytes = loadCoverBytes
                            ) { onOpenFavorites() }
                        }
                    }
                    items(matchedPlaylists, key = { "p:" + it.id }) { playlist ->
                        SearchRow(
                            title = playlist.name,
                            subtitle = "Playlist · ${playlist.songPaths.size} canciones",
                            coverSong = songs.firstOrNull {
                                it.filePath in playlist.songPaths
                            },
                            loadCoverBytes = loadCoverBytes
                        ) { onOpenPlaylist(playlist.id) }
                    }
                }
                if (matchedSongs.isNotEmpty()) {
                    item { SearchSectionTitle("Canciones") }
                    items(matchedSongs, key = { "s:" + it.filePath }) { song ->
                        SearchRow(
                            title = song.title,
                            subtitle = listOf(song.artist, song.album)
                                .filter { it.isNotBlank() }.joinToString(" · "),
                            coverSong = song,
                            loadCoverBytes = loadCoverBytes
                        ) {
                            onPlaySongs(
                                matchedSongs,
                                matchedSongs.indexOf(song).coerceAtLeast(0)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
    )
}

@Composable
private fun SearchRow(
    title: String,
    subtitle: String,
    coverSong: Song?,
    loadCoverBytes: (Song) -> ByteArray?,
    round: Boolean = false,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(scheme.surfaceContainerHigh.copy(alpha = 0.45f))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(
            bitmap = rememberCoverImage(coverSong, loadCoverBytes),
            modifier = Modifier.size(48.dp),
            cornerRadius = if (round) 24.dp else 10.dp,
            showBorder = false
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title, fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface, maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle, color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
    Spacer(Modifier.height(2.dp))
}
