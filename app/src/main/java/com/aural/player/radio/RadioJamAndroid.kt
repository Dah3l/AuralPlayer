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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.AuralLink
import com.aural.player.AuralViewModel
import com.aural.player.shared.JamPlaybackBridge
import com.aural.player.shared.JamResolutionInfo
import com.aural.player.shared.JamTrack
import com.aural.player.data.SettingsStore
import com.aural.player.shared.RadioJamScreen
import com.aural.player.youtube.YTResult
import com.aural.player.youtube.YouTubeStreamResolver
import com.aural.player.youtube.YouTubeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Reproductor Jam en Android. Sin puerta de streaming: entrar a
 * una estación o sala ya es la acción explícita de escuchar en
 * línea, y un diálogo en medio rompería la sincronía.
 */
class AndroidJamBridge(
    private val viewModel: AuralViewModel
) : JamPlaybackBridge {

    /** Canciones cuyo stream se pre-resolvió (diagnóstico). */
    private val prefetchedIds =
        java.util.Collections.synchronizedSet(mutableSetOf<String>())

    @Volatile
    private var resolutionInfo: JamResolutionInfo? = null

    /** Segundo plano propio para pre-resolver la siguiente. */
    private val bridgeScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private suspend fun preferQuality(): Boolean {
        val context = viewModel.getApplication<android.app.Application>()
        return try {
            SettingsStore(context).streamingQuality.first() == "quality"
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Prefetch de la siguiente: registra la canción y resuelve
     * su stream en segundo plano con el resolver de siempre,
     * que ya cachea la URL en memoria y disco (TTL 4 h, nunca
     * más allá de la caducidad de la propia URL). No toca el
     * reproductor ni bloquea la pista actual; si falla, el
     * cambio la resuelve al momento.
     */
    override suspend fun prefetchTrack(track: JamTrack) {
        prefetchedIds.add(track.id)
        runCatching { viewModel.registerOnlineSong(track.toYTResult()) }
        YouTubeStreamResolver.prefetch(track.id, preferQuality())
    }

    override fun lastResolutionInfo(): JamResolutionInfo? =
        resolutionInfo

    /**
     * Actual + siguiente: se registran ambas, se resuelve el
     * stream de la ACTUAL antes de preparar y la posición
     * inicial entra en la misma carga (jamPlayQueue con
     * setMediaItems+posición), sin seek posterior. La siguiente
     * entra como segundo MediaItem para que ExoPlayer la
     * prepare y bufferice mientras suena la actual, como en la
     * reproducción online, y su URL se pre-resuelve en segundo
     * plano sin bloquear el arranque.
     *
     * Si el controlador cancela este arranque (llegó un evento
     * nuevo con generación mayor), ensureActive descarta esta
     * resolución vieja antes de preparar nada.
     */
    override suspend fun playTracks(
        tracks: List<JamTrack>,
        startIndex: Int,
        positionMs: Long,
        playing: Boolean
    ) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.size - 1)
        val track = tracks[safeIndex]
        val startedAtMs = System.currentTimeMillis()
        val startSong = viewModel.registerOnlineSong(track.toYTResult())
        // La siguiente se registra ya (su MediaItem la necesita)
        // y se pre-resuelve en segundo plano: nunca bloquea.
        val upcomingSongs = tracks.drop(safeIndex + 1).map { next ->
            val song = viewModel.registerOnlineSong(next.toYTResult())
            bridgeScope.launch {
                runCatching { prefetchTrack(next) }
            }
            song
        }
        currentCoroutineContext().ensureActive()
        // Resolver antes de preparar, con la calidad de Ajustes
        // (mismo patrón que prefetchVisibleSongs). Reintento con
        // StreamInfo fresco si la primera resolución falla; si
        // aun así no hay stream, se lanza y el controlador lo
        // dice en pantalla y resuelve el salto por el servidor.
        val preferQuality = preferQuality()
        val resolveStartedAtMs = System.currentTimeMillis()
        val resolved = withContext(Dispatchers.IO) {
            YouTubeStreamResolver.resolveStream(track.id, preferQuality)
                ?: YouTubeStreamResolver.refreshStream(
                    track.id, preferQuality, null
                )
        }
        val resolveMs =
            System.currentTimeMillis() - resolveStartedAtMs
        val cacheInfo =
            YouTubeStreamResolver.lastResolutionInfo(track.id)
        resolutionInfo = JamResolutionInfo(
            videoId = track.id,
            durationMs = resolveMs,
            source = when {
                prefetchedIds.remove(track.id) &&
                    cacheInfo?.fromCache == true -> "prefetch"
                cacheInfo?.fromCache == true -> "caché"
                else -> "resolución"
            }
        )
        currentCoroutineContext().ensureActive()
        if (resolved == null) {
            throw IllegalStateException(
                "No se pudo resolver el audio de «${track.title}» " +
                    "en tu teléfono."
            )
        }
        val elapsedMs = System.currentTimeMillis() - startedAtMs
        val rawStartPositionMs = if (playing) {
            positionMs + elapsedMs
        } else {
            positionMs
        }
        // Nunca preparar pasado el final: la demora de
        // resolución sumada podía plantar la pista en su
        // último segundo, terminada sin sonar.
        val startPositionMs = if (track.durationMs > 3000L) {
            rawStartPositionMs.coerceIn(0L, track.durationMs - 3000L)
        } else {
            rawStartPositionMs.coerceAtLeast(0L)
        }
        withContext(Dispatchers.Main) {
            viewModel.playback.jamPlayQueue(
                songs = listOf(startSong) + upcomingSongs,
                startIndex = 0,
                startPositionMs = startPositionMs,
                playing = playing
            )
        }
    }

    /**
     * Sustituye el segundo item precargado cuando la cola del
     * servidor cambia, sin tocar la actual: registra y
     * pre-resuelve la nueva siguiente en segundo plano y solo
     * la mete si la actual sigue siendo la misma al llegar a
     * Main (si el reproductor ya avanzó, este reemplazo es
     * viejo y se descarta; el controlador pedirá el nuevo).
     */
    override suspend fun replaceUpcoming(tracks: List<JamTrack>) {
        val currentId = currentVideoId() ?: return
        val songs = tracks.map { next ->
            val song = viewModel.registerOnlineSong(next.toYTResult())
            bridgeScope.launch {
                runCatching { prefetchTrack(next) }
            }
            song
        }
        withContext(Dispatchers.Main) {
            if (viewModel.playback.jamSnapshot.value
                    .currentVideoId == currentId
            ) {
                viewModel.playback.replaceUpcomingSongs(songs)
            }
        }
    }

    override fun upcomingVideoId(): String? =
        viewModel.playback.jamSnapshot.value.nextVideoId

    override fun advanceToUpcoming(
        positionMs: Long,
        playing: Boolean
    ) {
        val expectedId = upcomingVideoId() ?: return
        // Diagnóstico honesto: vino precargada, no resuelta
        // al momento del cambio.
        resolutionInfo = JamResolutionInfo(
            videoId = expectedId,
            durationMs = 0L,
            source = if (prefetchedIds.remove(expectedId)) {
                "prefetch"
            } else {
                "caché"
            }
        )
        mainHandler.post {
            viewModel.playback.jamAdvanceToNext(
                expectedId, positionMs, playing
            )
        }
    }

    // El controlador Jam corre en Dispatchers.Default y el
    // MediaController exige su hilo principal: ESCRIBIR
    // (play/pausa, seek, reanudar) se publica en Main, y LEER
    // sale de la foto que PlaybackManager publica en Main
    // (jamSnapshot). Leer el controlador desde Default lanzaba
    // IllegalStateException, mataba el socket en cada conexión
    // y la sala se recargaba cada ~2 s sin sonar nunca.
    private val mainHandler =
        android.os.Handler(android.os.Looper.getMainLooper())

    override fun setPlaying(playing: Boolean) {
        mainHandler.post { viewModel.playback.setPlaying(playing) }
    }

    override fun seekTo(positionMs: Long) {
        mainHandler.post { viewModel.playback.jamSeekTo(positionMs) }
    }

    override fun currentVideoId(): String? =
        viewModel.playback.jamSnapshot.value.currentVideoId

    override fun currentPositionMs(): Long =
        viewModel.playback.jamSnapshot.value.positionMs

    override fun isPlaying(): Boolean =
        viewModel.playback.jamSnapshot.value.isPlaying

    override fun isBuffering(): Boolean =
        viewModel.playback.jamSnapshot.value.isBuffering

    override fun bufferedPositionMs(): Long =
        viewModel.playback.jamSnapshot.value.bufferedMs

    override fun resumeAt(positionMs: Long) {
        mainHandler.post { viewModel.playback.jamResumeAt(positionMs) }
    }

    override fun failedVideoId(): String? =
        viewModel.playback.jamFailedVideoId.value

    override fun clearFailedVideoId() {
        viewModel.playback.clearJamFailed()
    }

    override fun playWhenReady(): Boolean =
        viewModel.playback.jamSnapshot.value.playWhenReady

    override fun playerStateLabel(): String =
        viewModel.playback.jamSnapshot.value.stateLabel

    override fun lastPlaybackError(): String? =
        viewModel.playback.jamLastError.value

    override fun consumeUserSeekMs(): Long? =
        viewModel.playback.consumeJamUserSeek()

    override fun setJamActive(active: Boolean) {
        viewModel.playback.setJamMode(active)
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

    // Márgenes del teléfono: barra de notificaciones arriba y
    // barra de navegación abajo (botones o gestos), mismo patrón
    // statusBarsPadding de Ajustes y demás pantallas. Sin esto
    // el título quedaba pisado por la hora y los iconos.
    Box(
        Modifier.fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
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
}
