// Puente Android de Radio Aural + Jam: el track del servidor
// (videoId) se registra como canción online y suena con el
// streaming que Aural ya tiene. La pantalla es la compartida
// (shared); aquí solo van reproductor, búsqueda, compartir y
// el nombre del perfil.
package com.aural.player.radio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.AuralLink
import com.aural.player.AuralViewModel
import com.aural.player.shared.JamPlaybackBridge
import com.aural.player.shared.JamTrack
import com.aural.player.shared.RadioJamScreen
import com.aural.player.youtube.YTResult
import com.aural.player.youtube.YouTubeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reproductor Jam en Android. Sin puerta de streaming: entrar a
 * una estación o sala ya es la acción explícita de escuchar en
 * línea, y un diálogo en medio rompería la sincronía.
 */
class AndroidJamBridge(
    private val viewModel: AuralViewModel
) : JamPlaybackBridge {

    override suspend fun playTracks(
        tracks: List<JamTrack>,
        startIndex: Int,
        positionMs: Long,
        playing: Boolean
    ) {
        if (tracks.isEmpty()) return
        val songs = tracks.map { track ->
            viewModel.registerOnlineSong(track.toYTResult())
        }
        withContext(Dispatchers.Main) {
            viewModel.playback.jamPlayQueue(
                songs = songs,
                startIndex = startIndex,
                startPositionMs = positionMs,
                playing = playing
            )
        }
    }

    override suspend fun replaceUpcoming(tracks: List<JamTrack>) {
        val songs = tracks.map { track ->
            viewModel.registerOnlineSong(track.toYTResult())
        }
        withContext(Dispatchers.Main) {
            viewModel.playback.replaceUpcomingSongs(songs)
        }
    }

    // El controlador Jam corre en Dispatchers.Default y el
    // reproductor pide hilo principal: play/pausa y seek se
    // publican en Main, como ya hacen playTracks/replaceUpcoming.
    override fun setPlaying(playing: Boolean) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            viewModel.playback.setPlaying(playing)
        }
    }

    override fun seekTo(positionMs: Long) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            viewModel.playback.seekTo(positionMs)
        }
    }

    override fun currentVideoId(): String? =
        viewModel.playerState.value.currentSong?.onlineVideoId

    override fun currentPositionMs(): Long =
        viewModel.playback.currentPositionMs()

    override fun isPlaying(): Boolean =
        viewModel.playerState.value.isPlaying

    override fun isBuffering(): Boolean =
        viewModel.playerState.value.isBuffering

    override fun failedVideoId(): String? =
        viewModel.playback.jamFailedVideoId.value

    override fun setJamActive(active: Boolean) {
        viewModel.playback.setJamSilentSkip(active)
    }

    /** UUID privado persistente de este teléfono (nunca se muestra). */
    override fun clientId(): String {
        val context = viewModel.getApplication<android.app.Application>()
        val prefs = context.getSharedPreferences(
            "radio_jam", Context.MODE_PRIVATE
        )
        prefs.getString("client_id", null)?.let { return it }
        val generated = com.aural.player.shared.newJamClientId()
        prefs.edit().putString("client_id", generated).apply()
        return generated
    }
}

private fun JamTrack.toYTResult(): YTResult = YTResult(
    videoId = id,
    title = title,
    artist = artist,
    durationSec = durationMs / 1000L,
    thumbnailUrl = coverUrl,
    thumbnailLargeUrl = coverUrl,
    album = album.ifBlank { null }
)

/** Pantalla Radio/Jam en Android con la UI compartida. */
@Composable
fun RadioJamAndroidScreen(
    viewModel: AuralViewModel,
    youTubeManager: YouTubeManager?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val birthday by viewModel.birthday.collectAsStateWithLifecycle()
    val pendingCode by viewModel.pendingJamCode.collectAsState()

    RadioJamScreen(
        controller = viewModel.radioJam,
        initialName = userName ?: "",
        onNameConfirmed = { name ->
            if (name.isNotBlank() && name != userName) {
                viewModel.saveUserProfile(name, birthday)
            }
        },
        onBack = onBack,
        searchTracks = { query ->
            // Búsqueda online existente de Aural (catálogo primero,
            // metadatos reales): la misma de las sugerencias.
            val results = youTubeManager
                ?.searchSuggestions(listOf(query))
                ?.songs
                ?: emptyList()
            results.map { result ->
                JamTrack(
                    id = result.videoId,
                    title = result.title,
                    artist = result.artist,
                    album = result.album ?: "",
                    coverUrl = result.thumbnailLargeUrl
                        ?: result.thumbnailUrl,
                    durationMs = result.durationSec * 1000L,
                    source = "youtube"
                )
            }
        },
        onShareInvite = { code ->
            val text = AuralLink.jamShareText(
                code,
                com.aural.player.shared.radioJamHttpBase()
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(
                Intent.createChooser(intent, "Invitar a la sala Jam")
            )
        },
        onCopy = { text ->
            val clipboard = context.getSystemService(
                Context.CLIPBOARD_SERVICE
            ) as? ClipboardManager
            clipboard?.setPrimaryClip(
                ClipData.newPlainText("Aural Jam", text)
            )
        },
        playbackSupported = true,
        showStations = false,
        pendingJoinCode = pendingCode,
        onConsumePendingJoin = { viewModel.clearPendingJamCode() }
    )
}
