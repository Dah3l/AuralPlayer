// Puente Android de Radio Aural + Jam: si el track del
// servidor ya está en el teléfono (descargada de Aural o
// coincidencia de biblioteca) suena el archivo local; si no,
// se registra como canción online y suena con el streaming
// que Aural ya tiene. La pantalla es la compartida (shared);
// aquí solo van reproductor, búsqueda, compartir y el nombre
// del perfil.
package com.aural.player.radio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.AuralLink
import com.aural.player.AuralViewModel
import com.aural.player.data.Song
import com.aural.player.shared.JamPlaybackBridge
import com.aural.player.shared.JamResolutionInfo
import com.aural.player.shared.JamTrack
import com.aural.player.data.SettingsStore
import com.aural.player.shared.RadioJamScreen
import com.aural.player.shared.isValidLocalJamAudioUrl
import com.aural.player.shared.validJamCoverUrl
import com.aural.player.ui.components.ChristmasSnowflake
import com.aural.player.ui.components.DoomsdaySpideyThumb
import com.aural.player.ui.components.DoomsdayWebTrack
import com.aural.player.ui.components.HalloweenPumpkinThumb
import com.aural.player.ui.theme.AppTheme
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import com.aural.player.youtube.YTResult
import com.aural.player.youtube.StreamingFormatPreference
import com.aural.player.youtube.YouTubeStreamResolver
import com.aural.player.youtube.YouTubeManager
import kotlinx.coroutines.Dispatchers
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

    /** Siguientes precargadas como archivo local (diagnóstico):
     *  no se les resolvió stream porque suenan de la biblioteca. */
    private val localPrefetchedIds =
        java.util.Collections.synchronizedSet(mutableSetOf<String>())

    @Volatile
    private var resolutionInfo: JamResolutionInfo? = null

    /** Calidad + formato locales: Radio/Party usan el
     *  mismo ajuste del teléfono, sin tocar servidor ni
     *  sincronía. */
    private suspend fun streamingPrefs():
        Pair<Boolean, StreamingFormatPreference> {
        val context = viewModel.getApplication<android.app.Application>()
        return try {
            val store = SettingsStore(context)
            val quality = store.streamingQuality.first() == "quality"
            val format = StreamingFormatPreference.fromSetting(
                store.streamingFormat.first()
            )
            quality to format
        } catch (_: Exception) {
            false to StreamingFormatPreference.M4A
        }
    }

    /** Archivo local de esta pista (descargada de Aural o
     *  coincidencia de biblioteca), o null si toca online. */
    private fun localSongFor(track: JamTrack): Song? =
        viewModel.localSongForJamTrack(
            videoId = track.id,
            title = track.title,
            artist = track.artist,
            durationMs = track.durationMs
        )

    /**
     * Pista lista para montar: si está en local, el Song que
     * suena es el archivo y el online registrado queda de
     * respaldo por si el archivo falla; si no, suena el online
     * como siempre. Registrar el online también en local es lo
     * que ya se hacía con cada pista y deja el respaldo listo
     * sin resolver stream.
     */
    private data class PreparedTrack(
        val track: JamTrack,
        val song: Song,
        val fallback: Song?,
        /** Archivo local o audio servido por LAN en Jam
         *  local: no se resuelve stream de internet. */
        val localFile: Boolean = false
    ) {
        val isLocal: Boolean get() = localFile || fallback != null
    }

    private suspend fun prepareTrack(track: JamTrack): PreparedTrack {
        if (track.isLocalFile) {
            // Jam local: en el teléfono dueño suena el
            // archivo directo; en el invitado, la URL de
            // LAN con token del dueño, sin internet.
            val owner = viewModel.localJamSong(track.id)
            // Cleartext solo LAN validada: una stream_url
            // que no sea /audio/<token> en IP privada no
            // se monta nunca, venga de quien venga.
            if (owner == null &&
                !isValidLocalJamAudioUrl(track.streamUrl)
            ) {
                throw IllegalStateException(
                    "URL de audio local no valida"
                )
            }
            val song = owner ?: Song(
                id = -3_000_000_000L -
                    (track.id.hashCode().toLong() and
                        0x7fffffffL),
                title = track.title,
                artist = track.artist,
                album = track.album,
                albumId = 0L,
                durationMs = track.durationMs,
                uri = track.streamUrl ?: "",
                albumArtUri = validJamCoverUrl(
                    track.coverUrl, allowLanHttp = true
                ),
                albumArtLargeUri = validJamCoverUrl(
                    track.coverUrl, allowLanHttp = true
                )
            )
            return PreparedTrack(
                track, song, null, localFile = true
            )
        }
        val local = localSongFor(track)
        val online = viewModel.registerOnlineSong(track.toYTResult())
        return if (local != null) {
            PreparedTrack(track, local, online)
        } else {
            PreparedTrack(track, online, null)
        }
    }

    override fun prefetchDiagnostic(): String? {
        val nextId = upcomingVideoId() ?: return null
        val state = when {
            localPrefetchedIds.contains(nextId) -> "local"
            else -> YouTubeStreamResolver
                .lastPrefetchInfo(nextId)?.state ?: "sin pedir"
        }
        val loadedMs = YouTubeStreamResolver.loadedUntilMs(nextId)
        val mounted = if (upcomingVideoId() == nextId) {
            "montada"
        } else {
            "sin montar"
        }
        return "siguiente $state · $mounted · " +
            "cargado hasta $loadedMs ms"
    }

    override fun lastResolutionInfo(): JamResolutionInfo? {
        val info = resolutionInfo ?: return null
        // Si la pista montada en local cayó a online por fallo
        // del archivo, el diagnóstico no sigue diciendo «local».
        return if (info.source == "local" &&
            viewModel.playback.jamLocalFallbackVideoId.value ==
            info.videoId
        ) {
            info.copy(source = "online tras fallo local")
        } else {
            info
        }
    }

    /**
     * Actual + siguiente: si una pista ya está en el teléfono
     * (descargada de Aural o coincidencia de biblioteca) suena
     * el archivo local, sin resolver stream, y su online queda
     * de respaldo por si el archivo falla. Si no, el item
     * online se monta ya y su stream se resuelve en el hilo
     * de carga, sin bloquear la entrada ni sumar la espera
     * a la posición.
     * La posición inicial entra en la misma carga (jamPlayQueue
     * con setMediaItems+posición), sin seek posterior, también
     * en local: cuenta atrás y posición esperada se respetan
     * igual. La siguiente entra como segundo MediaItem para que
     * ExoPlayer la prepare mientras suena la actual, y su URL
     * se pre-resuelve en segundo plano solo si va online, sin
     * bloquear el arranque. La identidad que ve el controlador
     * es siempre el id de la sala (jamIds), suene local u online.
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
        val startedAtMs = android.os.SystemClock.elapsedRealtime()
        // Local primero: si la pista está descargada o en la
        // biblioteca, suena el archivo y no se resuelve stream.
        val lookupStartedAtMs = android.os.SystemClock.elapsedRealtime()
        val start = prepareTrack(track)
        val lookupMs =
            android.os.SystemClock.elapsedRealtime() - lookupStartedAtMs
        // La siguiente se monta ya como segundo item: la
        // pre-resuelve el mismo prefetch de la reproducción
        // online al cambiar la línea de tiempo, sin un
        // camino de sesión aparte compitiendo por la red.
        val upcoming = tracks.drop(safeIndex + 1).map { next ->
            val prepared = prepareTrack(next)
            if (prepared.isLocal) {
                localPrefetchedIds.add(next.id)
            } else {
                localPrefetchedIds.remove(next.id)
            }
            prepared
        }
        currentCoroutineContext().ensureActive()
        if (start.isLocal) {
            localPrefetchedIds.remove(track.id)
            resolutionInfo = JamResolutionInfo(
                videoId = track.id,
                durationMs = lookupMs,
                source = "local"
            )
        } else {
            localPrefetchedIds.remove(track.id)
            // Resolver ANTES de preparar, como en la
            // reproducción online de siempre: con la
            // siguiente montada, el prefetch online ya la
            // dejó en caché y esto es un hit; si no hay
            // caché (entrar a mitad, saltar), la espera es
            // carga visible y el controlador solo suelta
            // cuando el servidor dice que empezó
            // (starts_at), desde el segundo 1 en pista
            // nueva. Montar sin resolver dejaba el fallo
            // en el hilo de carga y canciones que antes
            // sonaban quedaban en silencio quemando
            // reintentos. Si no resuelve, se lanza y el
            // controlador avisa claro y resuelve el salto
            // por el servidor.
            val resolveStartedAtMs =
                android.os.SystemClock.elapsedRealtime()
            val prefs = streamingPrefs()
            val resolved = withContext(Dispatchers.IO) {
                YouTubeStreamResolver.resolveStream(
                    track.id, prefs.first, prefs.second
                )
            } ?: throw IllegalStateException(
                "No se pudo resolver «${track.title}» " +
                    "en tu teléfono."
            )
            currentCoroutineContext().ensureActive()
            val cacheInfo =
                YouTubeStreamResolver.lastResolutionInfo(track.id)
            resolutionInfo = JamResolutionInfo(
                videoId = track.id,
                durationMs =
                    android.os.SystemClock.elapsedRealtime() -
                        resolveStartedAtMs,
                source = if (cacheInfo?.fromCache == true) {
                    "caché"
                } else {
                    "resolución"
                }
            )
            // La URL resuelta queda en la caché del resolver:
            // el ResolvingDataSource la recoge de ahí.
            resolved.url
        }
        val elapsedMs = android.os.SystemClock.elapsedRealtime() - startedAtMs
        val rawStartPositionMs = if (playing) {
            positionMs + elapsedMs
        } else {
            positionMs
        }
        // Nunca preparar pasado el final: la demora de
        // resolución sumada podía plantar la pista en su
        // último segundo, terminada sin sonar. En local manda
        // la duración más corta de las dos: el archivo puede
        // durar unos segundos menos que la pista de la sala.
        val effectiveDurationMs = if (
            start.isLocal && start.song.durationMs > 0L &&
            track.durationMs > 0L
        ) {
            minOf(track.durationMs, start.song.durationMs)
        } else {
            track.durationMs
        }
        val startPositionMs = if (effectiveDurationMs > 3000L) {
            rawStartPositionMs.coerceIn(
                0L, effectiveDurationMs - 3000L
            )
        } else {
            rawStartPositionMs.coerceAtLeast(0L)
        }
        val prepared = listOf(start) + upcoming
        withContext(Dispatchers.Main) {
            viewModel.playback.jamPlayQueue(
                songs = prepared.map { it.song },
                startIndex = 0,
                startPositionMs = startPositionMs,
                playing = playing,
                jamIds = prepared.map { it.track.id },
                jamFallbacks = prepared.map { it.fallback }
            )
        }
    }

    /**
     * Sustituye el segundo item precargado cuando la cola del
     * servidor cambia, sin tocar la actual: la nueva siguiente
     * entra como archivo local si está en el teléfono (sin
     * resolver stream) o registrada y pre-resuelta en segundo
     * plano si va online, y solo se mete si la actual sigue
     * siendo la misma al llegar a Main (si el reproductor ya
     * avanzó, este reemplazo es viejo y se descarta; el
     * controlador pedirá el nuevo).
     */
    override suspend fun replaceUpcoming(tracks: List<JamTrack>) {
        val currentId = currentVideoId() ?: return
        val prepared = tracks.map { next ->
            val item = prepareTrack(next)
            if (item.isLocal) {
                localPrefetchedIds.add(next.id)
            } else {
                localPrefetchedIds.remove(next.id)
            }
            item
        }
        withContext(Dispatchers.Main) {
            if (viewModel.playback.jamSnapshot.value
                    .currentVideoId == currentId
            ) {
                viewModel.playback.replaceUpcomingSongs(
                    songs = prepared.map { it.song },
                    jamIds = prepared.map { it.track.id },
                    jamFallbacks = prepared.map { it.fallback }
                )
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
        // al momento del cambio; si estaba en local, suena el
        // archivo y la fuente es «local».
        val wasLocal = localPrefetchedIds.remove(expectedId)
        resolutionInfo = JamResolutionInfo(
            videoId = expectedId,
            durationMs = 0L,
            source = if (wasLocal) "local" else "caché"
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

    override fun setSyncSpeed(speed: Float) {
        mainHandler.post {
            viewModel.playback.jamSetSyncSpeed(speed)
        }
    }

    override fun currentVideoId(): String? =
        viewModel.playback.jamSnapshot.value.currentVideoId

    override fun currentPositionMs(): Long {
        val snapshot = viewModel.playback.jamSnapshot.value
        // La foto se publica cada 500 ms: si suena, la
        // posición real avanza desde su marca de tiempo.
        // Sin extrapolar, la deriva fina local mediría
        // contra una posición hasta medio segundo vieja.
        return if (snapshot.isPlaying &&
            snapshot.updatedAtMs > 0L
        ) {
            snapshot.positionMs +
                ((android.os.SystemClock.elapsedRealtime() -
                    snapshot.updatedAtMs).coerceIn(0L, 1_000L) *
                    snapshot.playbackSpeed).toLong()
        } else {
            snapshot.positionMs
        }
    }

    override fun isPlaying(): Boolean =
        viewModel.playback.jamSnapshot.value.isPlaying

    override fun isBuffering(): Boolean =
        viewModel.playback.jamSnapshot.value.isBuffering

    override fun bufferedPositionMs(): Long =
        viewModel.playback.jamSnapshot.value.bufferedMs

    /**
     * Fuente de la pista en espera Jam: archivo local si
     * suena de la biblioteca, caché si vino precargada o
     * resuelta de caché, stream si se resolvió al momento.
     */
    override fun startSource(videoId: String): String {
        if (localPrefetchedIds.contains(videoId)) {
            return "local"
        }
        val info = resolutionInfo
        if (info != null && info.videoId == videoId) {
            return when (info.source) {
                "local" -> "local"
                "caché", "prefetch" -> "cache"
                else -> "stream"
            }
        }
        return if (YouTubeStreamResolver
                .lastPrefetchInfo(videoId)?.state ==
            "caché lista"
        ) {
            "cache"
        } else {
            "stream"
        }
    }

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
        // En sesión manda el directo a velocidad normal
        // (la micro de sincronía la pone el controlador);
        // al salir, fuera cualquier micro heredada.
        mainHandler.post {
            viewModel.playback.resetPlaybackSpeed()
        }
        if (!active) {
            // Fuera de sesión no quedan marcas de precarga: una
            // pista que hoy sonó local puede ir online mañana y
            // el diagnóstico no debe heredar la fuente vieja.
            // La identidad/respaldo por índice los limpia
            // setJamMode(false) en PlaybackManager.
            localPrefetchedIds.clear()
            // Fuera de sesión mueren los tokens de audio
            // local: la biblioteca no queda servida.
            LocalJamAudio.stop()
            viewModel.clearLocalJamSongs()
        }
        viewModel.playback.setJamMode(active)
    }

    /**
     * Rota los tokens de audio local servidos y devuelve
     * URL vieja -> nueva para reemitir la cola. La
     * identidad ya no es persistente: el controlador
     * genera id efimero + secreto por sala, solo en
     * memoria, y nada de eso vive en preferencias.
     */
    override fun rotateLocalAudioTokens(): Map<String, String> =
        LocalJamAudio.rotateAll()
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

/** Copia al portapapeles; false si el sistema no lo dio. */
private fun copyToClipboard(context: Context, text: String): Boolean {
    val clipboard = context.getSystemService(
        Context.CLIPBOARD_SERVICE
    ) as? ClipboardManager ?: return false
    return runCatching {
        clipboard.setPrimaryClip(
            ClipData.newPlainText("Aural Party", text)
        )
    }.isSuccess
}

/** Pantalla Radio/Jam en Android con la UI compartida. */
@Composable
fun RadioJamAndroidScreen(
    viewModel: AuralViewModel,
    youTubeManager: YouTubeManager?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val profilePhoto by viewModel.profilePhoto
        .collectAsStateWithLifecycle()
    // Foto de perfil para Radio/Party: se reduce a un
    // JPEG chico (72 px, tope ~6 KB) fuera del hilo
    // principal y viaja solo al entrar a una sala o
    // emisora. Sin foto, inicial como siempre.
    LaunchedEffect(profilePhoto) {
        val encoded = withContext(Dispatchers.IO) {
            profilePhoto?.let {
                encodeProfileAvatar(context, it)
            }
        }
        viewModel.radioJam.setProfileAvatar(encoded)
    }
    val themeName by viewModel.appTheme.collectAsStateWithLifecycle()
    val birthday by viewModel.birthday.collectAsStateWithLifecycle()
    val pendingCode by viewModel.pendingJamCode.collectAsState()
    val pendingLocalInvite by viewModel.pendingLocalJam
        .collectAsState()
    val partyVpnNoticeSeen by viewModel.partyVpnNoticeSeen
        .collectAsStateWithLifecycle()
    // Atrás dentro del Chat vuelve a la Cola (la pantalla
    // compartida lo resuelve al crecer el contador); fuera
    // del chat este BackHandler está deshabilitado y manda
    // el de MainActivity, que cierra la vista sin abandonar
    // la sala. Registrado aquí, dentro del overlay, gana al
    // de MainActivity mientras el chat está visible.
    var chatVisible by remember { mutableStateOf(false) }
    var chatBackRequest by remember { mutableStateOf(0) }
    // Jam local «Cerca de ti»: escucha anuncios UDP solo
    // mientras el lobby está abierto (fuera de sala); al
    // entrar o salir de la pantalla se apaga y se olvida.
    val jamState by viewModel.radioJam.state.collectAsState()
    val nearbyScanner = remember {
        LocalJamNearbyScanner(context)
    }
    val nearbyRoomsRaw by nearbyScanner.rooms.collectAsState()
    // La sala que este teléfono anuncia como anfitrión
    // nunca sale en su propio «Cerca de ti».
    val nearbyRooms = nearbyRoomsRaw.filter {
        it.code != LocalJamHost.hostingCode
    }
    // Escáner QR en la app: permiso solo al tocar el botón.
    var showQrScanner by remember { mutableStateOf(false) }
    var qrScanName by remember { mutableStateOf("") }
    val cameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showQrScanner = true
        } else {
            viewModel.radioJam.setNotice(
                "Sin permiso de cámara no se puede " +
                    "escanear. Puedes entrar tocando la " +
                    "sala en «Cerca de ti» y tecleando " +
                    "el código del anfitrión."
            )
        }
    }
    LaunchedEffect(jamState.inRoom) {
        if (jamState.inRoom) {
            nearbyScanner.stop()
        } else {
            nearbyScanner.start()
        }
    }
    DisposableEffect(Unit) {
        onDispose { nearbyScanner.stop() }
    }
    androidx.activity.compose.BackHandler(
        enabled = chatVisible
    ) {
        chatBackRequest++
    }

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
            // Que se note: si no hay app que comparta (o el
            // sistema lo frena), el enlace cae al portapapeles
            // y el aviso lo dice, en vez de no pasar nada.
            val shared = runCatching {
                context.startActivity(
                    Intent.createChooser(
                        intent, "Invitar a la sala Aural Party"
                    )
                )
            }.isSuccess
            if (!shared) {
                viewModel.radioJam.setNotice(
                    if (copyToClipboard(context, text)) {
                        "Enlace copiado"
                    } else {
                        "No se pudo compartir ni copiar el enlace."
                    }
                )
            }
        },
        onCopy = { text ->
            viewModel.radioJam.setNotice(
                if (copyToClipboard(context, text)) {
                    "Código copiado"
                } else {
                    "No se pudo copiar el código."
                }
            )
        },
        playbackSupported = true,
        showStations = false,
        pendingJoinCode = pendingCode,
        onConsumePendingJoin = { viewModel.clearPendingJamCode() },
        chatBackRequest = chatBackRequest,
        onChatVisibleChange = { chatVisible = it },
        // Jam local: este teléfono de anfitrión o invitado de
        // otro en la misma WiFi/hotspot, mismo controlador.
        onCreateLocalJam = { roomName, mode, name ->
            LocalJamHost.create(
                context, viewModel.radioJam, roomName, mode, name
            )
        },
        onJoinLocalJam = { invite, name ->
            LocalJamHost.join(viewModel.radioJam, invite, name)
        },
        nearbyLocalRooms = nearbyRooms,
        onJoinNearbyLocalJam = { room, pin, name ->
            LocalJamHost.joinNearby(
                viewModel.radioJam, room, pin, name
            )
        },
        onScanLocalJamQr = { name ->
            qrScanName = name
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                showQrScanner = true
            } else {
                cameraPermission.launch(
                    Manifest.permission.CAMERA
                )
            }
        },
        pendingLocalJoin = pendingLocalInvite,
        onConsumePendingLocalJoin = {
            viewModel.clearPendingLocalJam()
        },
        // El mismo slider temático del Now Playing también
        // en la sala: Doomsday telaraña + Spider-Man, Navidad
        // copo de nieve, Halloween calabaza.
        sliderThumb = when (themeName) {
            AppTheme.DOOMSDAY.name -> {
                { DoomsdaySpideyThumb() }
            }
            AppTheme.CHRISTMAS.name -> {
                { ChristmasSnowflake(Modifier.size(24.dp)) }
            }
            AppTheme.HALLOWEEN.name -> {
                { HalloweenPumpkinThumb() }
            }
            else -> null
        },
        sliderTrack = if (themeName == AppTheme.DOOMSDAY.name) {
            { fraction -> DoomsdayWebTrack(fraction = fraction) }
        } else {
            null
        },
        partyVpnNoticeSeen = partyVpnNoticeSeen,
        onDismissPartyVpnNotice = {
            viewModel.dismissPartyVpnNotice()
        }
    )
    if (showQrScanner) {
        LocalJamQrScanner(
            onScanned = { text ->
                showQrScanner = false
                LocalJamHost.join(
                    viewModel.radioJam, text, qrScanName
                )
            },
            onClose = { showQrScanner = false }
        )
    }
    }
}

/**
 * Reduce la foto de perfil a un avatar chico para
 * Radio/Party: cuadrado 72 px, JPEG con calidad
 * decreciente hasta caber en ~6 KB (data URL con
 * tope validado en cliente y servidor). Null si la
 * foto no se puede leer: se cae a la inicial.
 */
private fun encodeProfileAvatar(
    context: Context,
    photoUri: String
): String? {
    return try {
        val uri = android.net.Uri.parse(photoUri)
        val bounds = android.graphics.BitmapFactory.Options()
            .apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(
                it, null, bounds
            )
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null
        }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 144 &&
            bounds.outHeight / (sample * 2) >= 144
        ) {
            sample *= 2
        }
        val options = android.graphics.BitmapFactory.Options()
            .apply { inSampleSize = sample }
        val decoded = context.contentResolver
            .openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(
                    it, null, options
                )
            } ?: return null
        val side = minOf(decoded.width, decoded.height)
        val cropped = android.graphics.Bitmap.createBitmap(
            decoded,
            (decoded.width - side) / 2,
            (decoded.height - side) / 2,
            side, side
        )
        val scaled = android.graphics.Bitmap
            .createScaledBitmap(cropped, 72, 72, true)
        var quality = 72
        var bytes: ByteArray
        do {
            val out = java.io.ByteArrayOutputStream()
            scaled.compress(
                android.graphics.Bitmap.CompressFormat.JPEG,
                quality, out
            )
            bytes = out.toByteArray()
            quality -= 14
        } while (bytes.size > 6000 && quality >= 30)
        if (bytes.size > 6144) {
            null
        } else {
            "data:image/jpeg;base64," +
                android.util.Base64.encodeToString(
                    bytes, android.util.Base64.NO_WRAP
                )
        }
    } catch (_: Exception) {
        null
    }
}
