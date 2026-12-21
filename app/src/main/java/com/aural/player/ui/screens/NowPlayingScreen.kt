// Pantalla "Now Playing": carátula grande, controles y cola
package com.aural.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import android.graphics.Bitmap
import android.graphics.Color as AColor
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.lerp
import com.aural.player.shared.AuralLoadingIndicator
import kotlin.math.abs
import kotlin.math.pow
import java.io.File
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import com.aural.player.data.LrcParser
import com.aural.player.data.Song
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.aural.player.ui.components.AuralFixedSheet
import com.aural.player.ui.components.AuralMenuDivider
import com.aural.player.ui.components.HoldToConfirmButton
import com.aural.player.ui.components.LiquidHeart
import com.aural.player.ui.components.UndoBar
import com.aural.player.ui.components.cascadeIn
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aural.player.playback.ConnectionLevel
import com.aural.player.playback.PlayerUiState
import com.aural.player.playback.RepeatMode
import com.aural.player.ui.components.CoverArt
import com.aural.player.ui.components.FeatureDot
import com.aural.player.ui.components.FeatureKeys
import com.aural.player.ui.components.ChristmasSnowflake
import com.aural.player.ui.components.DoomsdaySpideyThumb
import com.aural.player.ui.components.DoomsdayWebTrack
import com.aural.player.ui.components.HalloweenPumpkinThumb
import com.aural.player.ui.components.WolverineClawMarks
import com.aural.player.ui.components.HalloweenGhosts
import com.aural.player.ui.components.formatDuration
import com.aural.player.ui.components.auralPressScale
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.aural.player.ui.theme.AppTheme
import com.aural.player.ui.theme.HalloweenPumpkin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Edit
import com.aural.player.ui.components.CoverPickerDialog
import com.aural.player.ui.components.CropImageDialog
import com.aural.player.ui.components.EditMetadataDialog
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.draw.shadow
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.basicMarquee
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collect
import androidx.media3.common.C

/**
 * Pantalla completa de reproducción con degradado sutil de fondo,
 * carátula grande, barra de seek, controles, favorito y cola.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    viewModel: com.aural.player.AuralViewModel,
    state: PlayerUiState,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onOpenEqualizer: () -> Unit = {},
    youTubeManager: com.aural.player.youtube.YouTubeManager? = null,
    onOpenJam: () -> Unit = {},
) {
    var showMenu by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // Hoja de compartir: estado aquí para abrirla también desde el
    // botón junto al corazón, no solo desde el menú ⋮.
    var showShareSheet by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showSongInfo by remember { mutableStateOf(false) }
    // Vista de letra integrada: el modo (portada/letra) se
    // guarda en SettingsStore, así al salir del Now Playing
    // y volver sigue como lo dejó Dahel.
    val npContext = LocalContext.current
    val npSettingsStore = remember(npContext) {
        com.aural.player.data.SettingsStore(npContext)
    }
    val savedLyricsMode by npSettingsStore.npLyricsMode
        .collectAsStateWithLifecycle(initialValue = null)
    val npScope = rememberCoroutineScope()
    // Modo recordado en memoria del proceso: al salir del
    // Now Playing y volver, abre directamente en el modo
    // guardado, sin pintar la portada un instante y luego
    // hacer el cambio junto con la apertura (reporte de
    // Dahel). En frío manda DataStore y hasta que emite no
    // se pinta ninguna de las dos capas.
    val initialLyricsMode = remember { lastNpLyricsMode }
    var showLyrics by remember {
        mutableStateOf(initialLyricsMode ?: false)
    }
    var lyricsRestored by remember {
        mutableStateOf(initialLyricsMode != null)
    }
    var lyricsAnimating by remember { mutableStateOf(false) }
    // Significado en la zona de la letra: nace cerrado en
    // cada canción para no enseñar el anterior.
    var lyricMeaningOpen by remember(state.currentSong?.id) {
        mutableStateOf(false)
    }
    var lyricMeaningLoading by remember(state.currentSong?.id) {
        mutableStateOf(false)
    }
    // Progreso de la transición portada<->letra: se anima
    // localmente a ritmo de pantalla y solo se lee dentro
    // de graphicsLayer (sin recomponer la pantalla por
    // fotograma, lección del fundido de portada).
    val lyricsProgress = remember {
        Animatable(if (initialLyricsMode == true) 1f else 0f)
    }
    fun setShowLyrics(open: Boolean) {
        if (!open) lyricMeaningOpen = false
        if (showLyrics == open) return
        // Animando desde el primer fotograma: si se espera al
        // LaunchedEffect, la capa saliente se desmonta un
        // fotograma antes de que arranque la animación y se
        // ve el pestañeo/salto que reportó Dahel.
        lyricsAnimating = true
        showLyrics = open
        lastNpLyricsMode = open
        npScope.launch { npSettingsStore.setNpLyricsMode(open) }
    }
    LaunchedEffect(savedLyricsMode) {
        // null = DataStore aún no emitió: no restaurar con el
        // valor inicial o se perdería el modo guardado.
        val saved = savedLyricsMode
        if (saved != null && !lyricsRestored) {
            // Progreso primero y modo después: abrir directo
            // en el modo guardado, sin animación de cambio.
            lyricsProgress.snapTo(if (saved) 1f else 0f)
            showLyrics = saved
            lastNpLyricsMode = saved
            lyricsRestored = true
        }
    }
    LaunchedEffect(showLyrics, lyricsRestored) {
        if (lyricsRestored) {
            val target = if (showLyrics) 1f else 0f
            if (lyricsProgress.value == target) {
                lyricsAnimating = false
                return@LaunchedEffect
            }
            lyricsAnimating = true
            lyricsProgress.animateTo(
                target,
                tween(520, easing = FastOutSlowInEasing)
            )
            lyricsAnimating = false
        }
    }
    // Atrás desde la letra: vuelve a la portada, no sale
    // del Now Playing.
    BackHandler(enabled = showLyrics) {
        if (lyricMeaningOpen) lyricMeaningOpen = false
        else setShowLyrics(false)
    }
    // Acciones de la letra integrada (traducción/ajuste/aA):
    // los botones viven en la línea de favorito/compartir y
    // piden la acción a LyricsScreen con contadores.
    // Acciones de la letra recordadas en el proceso para la
    // canción actual: al salir del Now Playing en modo letra
    // y volver, los iconos ya están en su estado final en el
    // primer fotograma, sin repetir su aparición cuando
    // LyricsScreen vuelve a reportarlas (reporte de Dahel).
    val cachedLyricActions = remember {
        if (lastLyricActionsSongId == state.currentSong?.id) {
            lastLyricActions
        } else {
            null
        }
    }
    var lyricCanTranslate by remember {
        mutableStateOf(cachedLyricActions?.first ?: false)
    }
    var lyricTranslationOn by remember {
        mutableStateOf(cachedLyricActions?.second ?: false)
    }
    var lyricTranslating by remember { mutableStateOf(false) }
    var lyricCanTune by remember {
        mutableStateOf(cachedLyricActions?.third ?: false)
    }
    var lyricWordSynced by remember {
        mutableStateOf(lastLyricWordSyncedSongId ==
            state.currentSong?.id && lastLyricWordSynced)
    }
    // Destello aproximado en pantalla (1.6.0): lo reporta
    // LyricsScreen; la tilde junto al micrófono atenuado
    // lo señala sin presentarlo como sincronía real.
    var lyricApproxGlow by remember {
        mutableStateOf(lastLyricApproxGlowSongId ==
            state.currentSong?.id && lastLyricApproxGlow)
    }
    var translateRequest by remember { mutableIntStateOf(0) }
    var tuneRequest by remember { mutableIntStateOf(0) }
    var fontSizeRequest by remember { mutableIntStateOf(0) }
    // La letra MOSTRADA (1.5.2): en Auto es lrcMap exacto;
    // con una fuente concreta, solo la suya. Línea, vista
    // integrada e iconos leen de aquí.
    val lrcMapState by viewModel.displayedLrcMap.collectAsStateWithLifecycle()
    val lyricSourcePref by viewModel.lyricSourcePref
        .collectAsStateWithLifecycle()
    val lyricSourceStates by viewModel.lyricSourceStates
        .collectAsStateWithLifecycle()
    var showLyricSourceSheet by remember { mutableStateOf(false) }
    val lyricVersionsState by viewModel.lyricVersions
        .collectAsStateWithLifecycle()
    val lyricOffsetMapState by viewModel.lyricOffsetMap.collectAsStateWithLifecycle()
    val autoTranslateLyrics by viewModel.autoTranslateLyrics
        .collectAsStateWithLifecycle()
    val lyricGlowOn by viewModel.lyricGlowEnabled.collectAsStateWithLifecycle()
    val lyricApproxGlowOn by viewModel.lyricApproxGlowEnabled
        .collectAsStateWithLifecycle()
    val customCovers by viewModel.customCovers.collectAsStateWithLifecycle()
    // Sala Radio/Jam actual, para el chip indicador del NP.
    val jamState by viewModel.radioJam.state
        .collectAsStateWithLifecycle()
    val seenFeatures by viewModel.seenFeatures.collectAsStateWithLifecycle()
    // Cola global de globos de primera vez del Now
    // Playing (fuente de letra, significado y destello
    // aproximado): en la primera apertura no salen dos a
    // la vez. Manda el orden fuente -> significado ->
    // destello; cada uno se marca visto en preferencias
    // en cuanto aparece (una sola vez, también si el
    // usuario lo ignora y se va), y al descartarlo
    // tocándolo —o usando su botón— entra el siguiente
    // tras el mismo respiro. Quien ya vio la fuente no
    // la repite: la cola pasa directo al significado
    // cuando su botón existe (letra mostrada y no
    // podcast). El respiro de 650 ms también deja que
    // DataStore emita las funciones vistas antes de
    // decidir, sin destello a quien ya los vio, y la
    // vista de letra debe estar asentada, nunca durante
    // el fade premontado.
    val meaningHintEligible = state.currentSong?.let {
        !it.isPodcastEpisode && lrcMapState[it.id] != null
    } == true
    var activeLyricHint by remember {
        mutableStateOf<String?>(null)
    }
    LaunchedEffect(
        showLyrics, lyricsAnimating, lyricsRestored,
        seenFeatures, meaningHintEligible, lyricApproxGlow,
        activeLyricHint, lyricMeaningOpen
    ) {
        if (!showLyrics) {
            activeLyricHint = null
            return@LaunchedEffect
        }
        // Si el globo activo pierde su botón (cambio de
        // canción, podcast, destello que se apaga), se
        // retira y la cola sigue con el siguiente.
        if ((activeLyricHint == FeatureKeys.LYRIC_MEANING &&
                !meaningHintEligible) ||
            (activeLyricHint ==
                FeatureKeys.LYRIC_APPROX_GLOW &&
                !lyricApproxGlow)
        ) {
            activeLyricHint = null
            return@LaunchedEffect
        }
        if (!lyricsRestored || lyricsAnimating ||
            activeLyricHint != null || lyricMeaningOpen
        ) {
            return@LaunchedEffect
        }
        val nextHint = when {
            FeatureKeys.LYRIC_SOURCE_MIC !in seenFeatures ->
                FeatureKeys.LYRIC_SOURCE_MIC
            meaningHintEligible &&
                FeatureKeys.LYRIC_MEANING !in seenFeatures ->
                FeatureKeys.LYRIC_MEANING
            lyricApproxGlow &&
                FeatureKeys.LYRIC_APPROX_GLOW !in
                seenFeatures ->
                FeatureKeys.LYRIC_APPROX_GLOW
            else -> null
        } ?: return@LaunchedEffect
        kotlinx.coroutines.delay(650)
        activeLyricHint = nextHint
        viewModel.markFeatureSeen(nextHint)
    }
    val customMetadata by viewModel.customMetadata.collectAsStateWithLifecycle()
    val bpmMap by viewModel.bpmMap.collectAsStateWithLifecycle()
    val podcastDownloadProgress by viewModel.podcastDownloadProgress
        .collectAsStateWithLifecycle()
    val podcastDownloadDetails by viewModel.podcastDownloadDetails
        .collectAsStateWithLifecycle()
    val ytProgressFlow = remember(youTubeManager) {
        youTubeManager?.progress
            ?: kotlinx.coroutines.flow.MutableStateFlow(emptyMap<String, Float>())
    }
    val ytDownloadProgress by ytProgressFlow.collectAsStateWithLifecycle()
    val ytDetailsFlow = remember(youTubeManager) {
        youTubeManager?.details
            ?: kotlinx.coroutines.flow.MutableStateFlow(
                emptyMap<String, com.aural.player.data.ActiveDownload>()
            )
    }
    val ytDownloadDetails by ytDetailsFlow.collectAsStateWithLifecycle()
    // Decoración Halloween: solo si el tema activo es Halloween (tema real del menú).
    val themeName by viewModel.appTheme.collectAsStateWithLifecycle()
    val isHalloweenTheme = themeName == AppTheme.HALLOWEEN.name
    val isChristmasTheme = themeName == AppTheme.CHRISTMAS.name
    val isDoomsdayTheme = themeName == AppTheme.DOOMSDAY.name
    val song = state.currentSong
    val songBpm = song?.let { bpmMap[it.id] }
    val isOnlineStream = song?.isOnlineStream == true
    val podcastDownloadKey = song?.let { s ->
        val feedUrl = s.podcastFeedUrl
        val guid = s.podcastGuid
        if (feedUrl != null && guid != null) {
            com.aural.player.data.PodcastEpisode.progressKey(feedUrl, guid)
        } else {
            null
        }
    }
    val currentDownloadProgress: Float? = when {
        song?.onlineVideoId != null -> ytDownloadProgress[song.onlineVideoId]
        podcastDownloadKey != null -> podcastDownloadProgress[podcastDownloadKey]
        else -> null
    }
    val currentDownloadDetail = when {
        song?.onlineVideoId != null -> ytDownloadDetails[song.onlineVideoId]
        podcastDownloadKey != null -> podcastDownloadDetails[podcastDownloadKey]
        else -> null
    }
    // Info de archivo de la canción actual (bitrate, canales) para la
    // pill de calidad: solo se lee la cabecera, sin decodificar.
    var songFileInfo by remember {
        mutableStateOf<com.aural.player.playback.AudioFileInfo?>(null)
    }
    LaunchedEffect(song?.id) {
        songFileInfo = song?.let { viewModel.loadSongFileInfo(it) }
    }
    val qualityText = songFileInfo?.let { info ->
        val parts = ArrayList<String>()
        if (info.bitrateKbps > 0) parts += "${info.bitrateKbps} kbps"
        when (info.channels) {
            1 -> parts += "Mono"
            2 -> parts += "Estéreo"
        }
        parts.joinToString(" · ").takeIf { it.isNotEmpty() }
    }
    var showQueue by remember { mutableStateOf(false) }
    val queueListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val queueHaptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    // Espejo local de la cola: la librería de reorden exige que la lista
    // renderizada cambie en el acto dentro de onMove, y el reproductor aplica
    // el movimiento a su ritmo a través del controlador de Media3.
    var queueDisplay by remember { mutableStateOf(state.queue) }
    val queueReorderState = rememberReorderableLazyListState(
        queueListState,
        scrollThresholdPadding = PaddingValues(bottom = 24.dp)
    ) { from, to ->
        if (from.index in queueDisplay.indices && to.index in queueDisplay.indices && from.index != to.index) {
            queueDisplay = queueDisplay.toMutableList().apply { add(to.index, removeAt(from.index)) }
            onMoveQueueItem(from.index, to.index)
            queueHaptics.performHapticFeedback(
                androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
            )
        }
    }

    // Resincronizar el espejo cuando la cola cambia por fuera de un arrastre
    // (quitar un tema, saltar de pista, cola nueva…)
    androidx.compose.runtime.LaunchedEffect(state.queue) {
        if (!queueReorderState.isAnyItemDragging && state.queue != queueDisplay) {
            queueDisplay = state.queue
        }
    }

    // Llaves únicas por aparición: la misma canción puede estar dos veces en
    // la cola y la librería exige llaves estables y sin repetir. Se derivan
    // emparejando la lista anterior con la nueva por id, en orden.
    val queueKeyMemory = remember {
        object {
            var songs: List<Song> = emptyList()
            var keys: List<Long> = emptyList()
            var seed: Long = 1L
        }
    }
    // O(n): un mapa id -> cola de claves disponibles, en vez de
    // indexOfFirst por elemento (O(n²) con colas grandes). Con
    // duplicados (la misma canción dos veces en la cola) cada
    // aparición consume una clave del pool, igual que antes.
    val queueKeys: List<Long> = remember(queueDisplay) {
        val poolById = mutableMapOf<Long, ArrayDeque<Long>>()
        queueKeyMemory.songs.forEachIndexed { i, s ->
            poolById.getOrPut(s.id) { ArrayDeque() }
                .addLast(queueKeyMemory.keys.getOrElse(i) { 0L })
        }
        val newKeys = queueDisplay.map { s ->
            poolById[s.id]?.removeFirstOrNull() ?: queueKeyMemory.seed++
        }
        queueKeyMemory.songs = queueDisplay
        queueKeyMemory.keys = newKeys
        newKeys
    }

    // Orden en que se pinta la cola: con aleatorio, el orden de
    // reproducción (índices del timeline); sin él, el de la cola.
    val queueDisplayIndices: List<Int> =
        if (state.shuffleEnabled &&
            state.queueOrderIndices.size == state.queue.size
        ) {
            state.queueOrderIndices
        } else {
            queueDisplay.indices.toList()
        }
    // Al abrir la cola, posicionar en la canción actual
    androidx.compose.runtime.LaunchedEffect(showQueue) {
        if (showQueue) {
            val pos = queueDisplayIndices.indexOf(state.currentIndex)
            queueListState.scrollToItem(pos.coerceAtLeast(0))
        }
    }

    // Fondo ambiental (v1.0.8): mesh gradient con los colores de la
    // portada (o del tema si no hay), manchas con deriva lenta + velo
    // del fondo del tema para que el texto se lea + grano anti-bandas.
    // Sin blur por hardware: igual en todos los dispositivos (API 26+).
    // Los contenedores de dentro (Column, pager, letras) no pintan
    // fondo: son transparentes y no interrumpen el efecto.
    // La paleta se calcula una sola vez aquí: el mesh y el glow de la
    // portada usan los mismos colores, así el glow nunca desentona
    // con el fondo.
    val currentArtUri = song?.let { customCovers[it.id] ?: it.albumArtUri }
    val glassPalette = rememberGlassPalette(currentArtUri)
    // Énfasis de la letra: color de la paleta del mesh que
    // mejor contrasta con el fondo (no el primary del tema).
    val lyricAccent = Color(
        lyricAccentArgb(
            paletteArgb = glassPalette.map { it.toArgb() },
            backgroundArgb = MaterialTheme.colorScheme.background
                .toArgb(),
            fallbackArgb = MaterialTheme.colorScheme.onBackground
                .toArgb()
        )
    )
    Box(Modifier.fillMaxSize()) {
        NowPlayingAmbientBackground(
            palette = glassPalette,
            modifier = Modifier.fillMaxSize(),
            // Mesh congelado durante el cambio portada<->letra.
            isPlaying = state.isPlaying && !lyricsAnimating
        )
        // Scrim hermano: bloquea los toques para que no lleguen a la lista
        // detrás. Al estar DETRÁS del contenido (no ser su padre), solo ve
        // lo que nadie usó y JAMÁS compite con los gestos de los hijos
        // (carrusel, slider, botones): el contenido siempre los ve primero.
        // (El bloqueador anterior era padre del carrusel y se tragaba los
        // eventos del swipe: por eso la mayoría de los swipes morían.)
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown().consume()
                    }
                }
        )
        // Fantasmas (tema Halloween activo): al fondo, dibujo puro.
        // Navidad (diciembre): enganchar decoración navideña con theme == CHRISTMAS.
        if (isHalloweenTheme) {
            HalloweenGhosts(Modifier.fillMaxSize())
        }
        // Marcas de Wolverine (tema Doomsday): detrás del
        // contenido, repartidas sin estorbar texto.
        if (isDoomsdayTheme) {
            WolverineClawMarks(Modifier.fillMaxSize())
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            // ---- Barra superior: cerrar + indicador ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Cerrar",
                        tint = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "REPRODUCIENDO AHORA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Indicador sencillo Radio/Jam: puntito teal
                    // y texto pequeño bajo la cabecera, sin
                    // cápsula ni competir con las pills.
                    jamState.room?.let { jamRoom ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2ED3B7))
                            )
                            Text(
                                text = if (jamRoom.isStation) {
                                    "Radio Aural · " +
                                        jamRoom.name.ifBlank { jamRoom.code }
                                } else {
                                    "Aural Party · " +
                                        jamRoom.name.ifBlank { jamRoom.code }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Opciones",
                            tint = MaterialTheme.colorScheme.onSurface)
                    }
                    NowPlayingMenu(
                        expanded = showMenu,
                        onDismiss = { showMenu = false },
                        song = song,
                        viewModel = viewModel,
                        state = state,
                        onRemoveFromQueue = onRemoveFromQueue,
                        onShowLyrics = { setShowLyrics(true) },
                        onOpenEqualizer = onOpenEqualizer,
                        onShowSongInfo = { showSongInfo = true },
                        youTubeManager = youTubeManager,
                        onSeek = onSeek,
                        onTogglePlay = onTogglePlay,
                        lyricsOpen = showLyrics,
                        jamState = jamState,
                        onOpenJam = onOpenJam,
                        showShareSheet = showShareSheet,
                        onShowShareSheetChange = { showShareSheet = it }
                    )
                    if (showSongInfo && song != null) {
                        SongInfoDialog(
                            song = song,
                            viewModel = viewModel,
                            onDismiss = { showSongInfo = false }
                        )
                    }
                }
            }

            if (song == null) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Text(
                        "Nada en reproducción",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                return@Column
            }

            // ---- Carátula grande: carrusel con efecto por distancia ----
            // En REPOSO es idéntico al diseño anterior: una sola portada
            // centrada y limpia, sin franjas (la transformación por distancia
            // vale 0). En MOVIMIENTO cada portada se escala (mín 0.85) y se
            // atenúa (mín 0.4) según su distancia al centro; el glow del fondo
            // funde entre los colores dominantes; el título/artista se
            // desvanece y cambia al cruzar el 50%.
            // - Ventana [vecinoAnterior?, actual, vecinoSiguiente?] con
            //   índices SIEMPRE del timeline (un solo espacio de índices).
            //   Sin wrap: en los extremos el pager rebota.
            // - La canción cambia SOLO al asentarse el pager en una vecina
            //   (directo, sin regla de 3 s; respeta el shuffle).
            val coverWindow = remember(
                state.currentIndex, state.prevNeighborIndex,
                state.nextNeighborIndex
            ) {
                buildList {
                    val cur = state.currentIndex
                    val prev = state.prevNeighborIndex
                    if (prev != C.INDEX_UNSET && prev != cur && prev >= 0) add(prev)
                    if (cur >= 0) add(cur)
                    val next = state.nextNeighborIndex
                    if (next != C.INDEX_UNSET && next != cur && next >= 0) add(next)
                }
            }
            val coverCenterPage = coverWindow.indexOf(state.currentIndex).coerceAtLeast(0)
            val latestCoverWindow by rememberUpdatedState(coverWindow)
            val latestCenterPage by rememberUpdatedState(coverCenterPage)
            val coverPagerState = rememberPagerState(
                initialPage = coverCenterPage,
                pageCount = { latestCoverWindow.size }
            )
            // Estado fresco para el watcher de asentamiento (ninguna
            // recomposición le deja valores viejos).
            val latestCurrentIndex by rememberUpdatedState(state.currentIndex)
            val latestOnPlayQueueItem by rememberUpdatedState(onPlayQueueItem)

            // Modelo GALERÍA: sin observadores custom de release. El pager
            // sigue el dedo 1:1 con su física nativa; al soltar, si el
            // arrastre/fling lo llevó a una portada vecina, la animación se
            // completa sola (y si no, vuelve sola a su sitio). La canción
            // cambia SOLO cuando el pager SE ASIENTA quieto en la vecina:
            // el deslizamiento de salida/entrada nunca se interrumpe y
            // siempre se ve completo. NUNCA se dispara el cambio con el
            // pager en movimiento.
            LaunchedEffect(coverPagerState) {
                snapshotFlow { coverPagerState.currentPage to coverPagerState.isScrollInProgress }
                    .collect { (page, scrolling) ->
                        if (!scrolling) {
                            val center = latestCenterPage
                            if (page != center) {
                                // Página vecina: resolver su índice del
                                // timeline y cambiar la canción (directo,
                                // sin regla de 3 s; respeta el shuffle).
                                val targetIndex = latestCoverWindow.getOrNull(page)
                                if (targetIndex != null
                                    && targetIndex != C.INDEX_UNSET
                                    && targetIndex != latestCurrentIndex
                                ) {
                                    // Volver al centro ANTES de cambiar la canción:
                                    // el salto es instantáneo e invisible (la página
                                    // central de la ventana nueva muestra la misma
                                    // canción que la página asentada de la vieja).
                                    // Sin esto hay un frame con el pager en la página
                                    // vieja pero ya con la ventana nueva -> flash de
                                    // la canción vecina en título y portada.
                                    coverPagerState.scrollToPage(center)
                                    latestOnPlayQueueItem(targetIndex)
                                } else if (center < latestCoverWindow.size) {
                                    // Red de seguridad: si no hay cambio
                                    // válido, volver al centro.
                                    coverPagerState.animateScrollToPage(center)
                                }
                            }
                        }
                    }
            }

            // Reproductor -> carrusel: si la canción cambia por otra vía
            // (botones, avance automático, aleatorio), reconstruir la
            // ventana y volver a la página central.
            LaunchedEffect(coverWindow, state.currentIndex) {
                val count = latestCoverWindow.size
                if (count > 0) {
                    val target = latestCenterPage.coerceIn(0, count - 1)
                    if (!coverPagerState.isScrollInProgress && coverPagerState.currentPage != target) {
                        coverPagerState.scrollToPage(target)
                    }
                }
            }

            // Canciones de la ventana (actual + vecinas), resueltas una vez
            // por ventana: durante el arrastre la ventana es estable.
            // state.queue va en las claves: si los metadatos cambian
            // (editar información + re-escaneo), la ventana se resuelve
            // de nuevo y el título/artista se ven al instante, sin tener
            // que cambiar de canción.
            val coverItems = remember(coverWindow, customCovers, state.queue) {
                coverWindow.map { idx ->
                    viewModel.playback.songAtTimelineIndex(idx)?.let { s ->
                        CoverItem(
                            id = s.id,
                            title = s.title,
                            artist = s.artist,
                            uri = customCovers[s.id] ?: s.albumArtUri,
                            largeUri = if (customCovers[s.id] == null) {
                                s.albumArtLargeUri
                            } else {
                                null
                            },
                            entityKey = s.onlineVideoId?.let { "song:$it" }
                                ?: s.podcastFeedUrl?.let { "podcast:$it" }
                                ?: s.albumId.takeIf { it != 0L }
                                    ?.let { "album:$it" }
                        )
                    }
                }
            }

            // Fundido visual de la portada: la portada ENTRANTE se
            // revela sobre la anterior en la misma ventana del fundido
            // de audio: empieza cuando el fundido arranca —desde la
            // canción anterior— y termina justo al entrar la siguiente.
            // El servicio publica solo el arranque y la duración; la
            // capa se anima localmente a ritmo de pantalla (publicar el
            // avance cada 50 ms lo hacía ir a tirones y recomponía
            // medio Now Playing por paso). Solo existe si un fundido de
            // audio corre: con «Fundido al saltar» apagado, Prev/Next
            // es instantáneo y no hay capa (ni audio ni imagen);
            // repetir una y la parada programada tampoco arrancan
            // fundido en el servicio.
            val crossfadeOn by viewModel.crossfadeEnabled
                .collectAsStateWithLifecycle()
            val visualFadeOn by viewModel.visualCrossfadeEnabled
                .collectAsStateWithLifecycle()
            val crossfadeVisual by viewModel.playback.crossfadeVisual
                .collectAsStateWithLifecycle()
            val currentCoverItem = coverItems.getOrNull(coverCenterPage)
            val fadeState = crossfadeVisual
            val incomingCover = if (
                crossfadeOn && visualFadeOn && fadeState != null &&
                !coverPagerState.isScrollInProgress
            ) {
                val toId = fadeState.toSongId
                coverItems.firstOrNull { it?.id == toId }
                    ?: state.queue.firstOrNull { it.id == toId }?.let { s ->
                        CoverItem(
                            id = s.id,
                            title = s.title,
                            artist = s.artist,
                            uri = customCovers[s.id] ?: s.albumArtUri,
                            largeUri = if (customCovers[s.id] == null) {
                                s.albumArtLargeUri
                            } else {
                                null
                            },
                            entityKey = s.onlineVideoId?.let { "song:$it" }
                                ?: s.podcastFeedUrl?.let { "podcast:$it" }
                                ?: s.albumId.takeIf { it != 0L }
                                    ?.let { "album:$it" }
                        )
                    }
            } else {
                null
            }
            // Letra automática al abrir el Now Playing (como en PC): si
            // no hay una guardada, se busca en línea en ese momento.
            LaunchedEffect(song?.id) {
                // El micrófono es de la canción anterior hasta
                // que la letra nueva diga lo contrario; si es
                // la misma canción (reabrir el Now Playing) se
                // conserva el valor recordado, sin parpadeo.
                if (lastLyricWordSyncedSongId != song?.id) {
                    lyricWordSynced = false
                }
                if (lastLyricApproxGlowSongId != song?.id) {
                    lyricApproxGlow = false
                }
                val s = song ?: return@LaunchedEffect
                viewModel.ensureLyrics(s)
            }
            // ---- Portada <-> letra integrada ----
            // Mismo Now Playing: al pulsar la línea de letra, la
            // portada se recoge a miniatura arriba con título y
            // artista y la letra completa ocupa su espacio; al
            // tocar la miniatura vuelve con la misma animación
            // al revés. La transición se pinta solo en
            // graphicsLayer desde lyricsProgress (local, a
            // ritmo de pantalla, sin recomponer por fotograma).
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val npBoxWidth = maxWidth
                // Ambas capas viven montadas desde que abre el
                // Now Playing (pre-montaje, pedido de Dahel): la
                // oculta va debajo con alpha 0, sin semántica y
                // sin toques (bloqueador entre capas, abajo), con
                // sus bucles en pausa. Así al cambiar solo corre
                // el fade secuencial y nada se monta en ese
                // momento, que era lo que se veía laggy. El coste
                // de montar se paga una vez al abrir, no al tocar.
                if (lyricsRestored) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            // Fade secuencial en orden (Dahel:
                            // nada montado encima de nada): en
                            // la primera mitad del progreso la
                            // saliente se va del todo y en la
                            // segunda entra la otra; en ningún
                            // fotograma se ven las dos a la vez
                            // (antes la entrante ya estaba opaca
                            // debajo y la letra quedaba sobre la
                            // portada unos milisegundos). En
                            // reposo la visible va sin capa y la
                            // oculta pre-montada con alpha 0.
                            .then(
                                when {
                                    lyricsAnimating ->
                                        Modifier
                                            .zIndex(1f)
                                            .graphicsLayer {
                                                alpha = (1f - 2f *
                                                    lyricsProgress.value)
                                                    .coerceIn(0f, 1f)
                                            }
                                    showLyrics ->
                                        Modifier
                                            .zIndex(0f)
                                            .graphicsLayer {
                                                alpha = 0f
                                            }
                                            .clearAndSetSemantics {}
                                    else -> Modifier.zIndex(1f)
                                }
                            )
                    ) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val coverBoxWidth = maxWidth
                        CoverCarousel(
                            coverPagerState = coverPagerState,
                            coverItems = coverItems,
                            glowColor = glassPalette.firstOrNull()
                                ?: MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        )
                        // Capa acotada al tamaño de la portada, centrada sobre
                        // la del carrusel (el carrusel lleva 8 dp arriba: la
                        // capa se desplaza 4 dp para coincidir con su centro).
                        if (fadeState != null &&
                            (!showLyrics || lyricsAnimating)
                        ) {
                            incomingCover?.takeIf { it.id != currentCoverItem?.id }
                                ?.let { incoming ->
                                    CrossfadeCoverOverlay(
                                        incoming = incoming,
                                        fadeState = fadeState,
                                        size = coverBoxWidth - 40.dp,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .offset(y = 4.dp)
                                    )
                                }
                        }
                    }
                    // ---- Línea actual de la letra (debajo de la carátula) ----
                    var lrcLines by remember(song?.id) {
                        mutableStateOf<List<com.aural.player.data.LrcLine>>(emptyList())
                    }
                    val lrcPath = song?.let { lrcMapState[it.id] }
                    // La versión refresca en vivo cuando el
                    // .lrc se reescribe en la misma ruta
                    // (actualización a palabra por palabra o
                    // re-búsqueda manual).
                    val lrcVersion = song?.let {
                        lyricVersionsState[it.id]
                    } ?: 0
                    LaunchedEffect(song?.id, lrcPath, lrcVersion) {
                        lrcLines = if (lrcPath != null) {
                            withContext(Dispatchers.IO) {
                                try {
                                    val content = java.io.File(lrcPath).readText()
                                    com.aural.player.data.LrcParser.parse(content)
                                } catch (e: Exception) { emptyList() }
                            }
                        } else emptyList()
                    }
                    // La letra ocupa el espacio flexible y se centra verticalmente
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        // Ticker propio (200 ms) con posición en vivo: la línea
                        // no depende del ticker de 500 ms del reproductor.
                        // Solo recompone este Box, no todo el Now Playing.
                        var lyricsTick by remember { mutableIntStateOf(0) }
                        // En pausa durante el cambio
                        // portada<->letra y con la portada
                        // oculta pre-montada: nada de bucles
                        // corriendo en la vista que no se ve.
                        LaunchedEffect(lyricsAnimating, showLyrics) {
                            if (lyricsAnimating || showLyrics) {
                                return@LaunchedEffect
                            }
                            lyricsTick++
                            while (true) {
                                kotlinx.coroutines.delay(200)
                                lyricsTick++
                            }
                        }
                        if (lrcLines.isNotEmpty()) {
                            val livePositionMs = remember(lyricsTick) {
                                viewModel.currentPositionMs()
                            }
                            val synced = remember(lrcLines) {
                                com.aural.player.data.LrcParser.isSynced(lrcLines)
                            }
                            val lyricOffsetMs = song?.let { lyricOffsetMapState[it.id] } ?: 0
                            val currentIdx = if (synced) {
                                com.aural.player.data.LrcParser.currentIndexWithOffset(
                                    lrcLines, livePositionMs, lyricOffsetMs
                                )
                            } else -1
                            // Destello aproximado también en
                            // la línea de portada: sin palabra
                            // por palabra real guardada, el
                            // verso reparte su tiempo entre
                            // sus palabras (estimación).
                            val approxCoverLine =
                                lyricApproxGlowOn && lyricGlowOn &&
                                    synced &&
                                    !com.aural.player.data
                                        .LrcParser
                                        .isWordSynced(lrcLines)
                            val displayLrcLines = remember(
                                lrcLines, approxCoverLine
                            ) {
                                if (approxCoverLine) {
                                    com.aural.player.data
                                        .LrcParser
                                        .interpolatedLines(lrcLines)
                                } else {
                                    lrcLines
                                }
                            }
                            val currentLrcLine =
                                displayLrcLines.getOrNull(currentIdx)
                            val currentLine = if (synced) {
                                currentLrcLine?.text ?: ""
                            } else {
                                // Letra plana: se muestra la primera línea.
                                lrcLines.firstOrNull()?.text ?: ""
                            }
                            if (currentLine.isNotBlank()) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    // Destello palabra por palabra también en
                                    // el Now Playing (pedido de Dahel): misma
                                    // implementación de la fase 2, mismo
                                    // interruptor y offset. Solo con
                                    // word-sync; si no, el Text de siempre.
                                    if (lyricGlowOn && currentLrcLine != null &&
                                        currentLrcLine.hasSyllables
                                    ) {
                                        LyricGlowLine(
                                            line = currentLrcLine,
                                            nextLineStartMs = lrcLines
                                                .getOrNull(currentIdx + 1)?.timeMs,
                                            currentPositionMs = {
                                                viewModel.currentPositionMs()
                                            },
                                            offsetMs = lyricOffsetMs,
                                            // Contraste: cantada en
                                            // onBackground (legible sobre
                                            // el mesh), brillo en acento.
                                            sungColor = MaterialTheme
                                                .colorScheme.onBackground,
                                            dimColor = MaterialTheme
                                                .colorScheme.onBackground,
                                            // Énfasis por contraste con
                                            // el mesh (paleta de la
                                            // portada), no por tema.
                                            glowColor = lyricAccent,
                                            // Máximo 3 renglones con
                                            // puntos suspensivos; completa
                                            // en la vista de Letras.
                                            maxRows = 3,
                                            frozen = lyricsAnimating ||
                                                showLyrics,
                                            isPlaying =
                                                state.isPlaying,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 24.dp)
                                                .clickable { setShowLyrics(true) }
                                        )
                                    } else {
                                        Text(
                                            currentLine,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 24.dp)
                                                .clickable { setShowLyrics(true) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
                if (lyricsRestored) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .then(
                                when {
                                    lyricsAnimating ->
                                        Modifier
                                            .zIndex(1f)
                                            .graphicsLayer {
                                                alpha = (2f *
                                                    lyricsProgress.value -
                                                    1f).coerceIn(0f, 1f)
                                            }
                                    !showLyrics ->
                                        Modifier
                                            .zIndex(0f)
                                            .graphicsLayer {
                                                alpha = 0f
                                            }
                                            .clearAndSetSemantics {}
                                    else -> Modifier.zIndex(1f)
                                }
                            )
                    ) {
                        // Cabecera: miniatura (tocarla restaura la
                        // portada) + título/artista. Compartir y
                        // favorito NO vienen aquí: son fijos en su
                        // fila de siempre bajo este espacio. Arriba
                        // a la derecha solo quedan los tres puntitos.
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverArt(
                                uri = currentArtUri,
                                size = 56.dp,
                                cornerRadius = 12.dp,
                                modifier = Modifier
                                    .clickable { setShowLyrics(false) }
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = customMetadata[song.id]?.first
                                        ?.ifBlank { song.title }
                                        ?: song.title,
                                    style = MaterialTheme.typography
                                        .titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme
                                        .onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = customMetadata[song.id]?.second
                                        ?.ifBlank { song.artist }
                                        ?: song.artist.ifBlank {
                                            "Artista desconocido"
                                        },
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        LyricSourceKindNote(
                            pref = lyricSourcePref,
                            state = lyricSourceStates[song.id],
                            hasShownLyric =
                                lrcMapState[song.id] != null
                        )
                        val integratedLrcPath = lrcMapState[song.id]
                        if (integratedLrcPath != null) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                // Sin cuadro/velo oscuro tras la
                                // letra: va sobre el mesh y el
                                // contraste ya lo da el énfasis.
                                // key(song.id): al cambiar de
                                // canción se resetea todo el
                                // estado de la letra (offset en
                                // vista previa incluido), sin
                                // mezclar letras ni offsets.
                                androidx.compose.runtime.key(
                                    song.id
                                ) {
                                LyricsScreen(
                                    lrcPath = integratedLrcPath,
                                    lyricVersion = lyricVersionsState[song.id]
                                        ?: 0,
                                    title = customMetadata[song.id]
                                        ?.first?.ifBlank { song.title }
                                        ?: song.title,
                                    artist = customMetadata[song.id]
                                        ?.second?.ifBlank { song.artist }
                                        ?: song.artist,
                                    coverUri = currentArtUri,
                                    currentPositionMs = {
                                        viewModel.currentPositionMs()
                                    },
                                    onBack = { setShowLyrics(false) },
                                    showTranslateDot =
                                        FeatureKeys.TRANSLATE !in
                                            seenFeatures,
                                    onTranslateInteracted = {
                                        viewModel.markFeatureSeen(
                                            FeatureKeys.TRANSLATE
                                        )
                                    },
                                    lyricOffsetMs =
                                        lyricOffsetMapState[song.id]
                                            ?: 0,
                                    onLyricOffsetChange = { ms ->
                                        viewModel.setLyricOffset(
                                            song.id, ms
                                        )
                                    },
                                    lyricGlowEnabled = lyricGlowOn,
                                    onToggleLyricGlow = {
                                        viewModel.setLyricGlowEnabled(
                                            !lyricGlowOn
                                        )
                                    },
                                    lyricApproxGlowEnabled =
                                        lyricApproxGlowOn,
                                    onToggleLyricApproxGlow = {
                                        viewModel
                                            .setLyricApproxGlowEnabled(
                                                !lyricApproxGlowOn
                                            )
                                    },
                                    audioUri = song.uri,
                                    isOnlineStream = isOnlineStream,
                                    durationMs = song.durationMs,
                                    isPlaying = state.isPlaying,
                                    onSeek = onSeek,
                                    onTogglePlay = onTogglePlay,
                                    lyricAccentColor = lyricAccent,
                                    onNext = onNext,
                                    onPrevious = onPrevious,
                                    onCycleRepeat = onCycleRepeat,
                                    repeatModeKey = when {
                                        state.shuffleEnabled -> 3
                                        state.repeatMode ==
                                            RepeatMode.ONE -> 2
                                        state.repeatMode ==
                                            RepeatMode.ALL -> 1
                                        else -> 0
                                    },
                                    // La cola se abre encima y al
                                    // cerrarla se sigue en la letra.
                                    onOpenQueue = { showQueue = true },
                                    embedded = true,
                                    translateRequest = translateRequest,
                                    tuneRequest = tuneRequest,
                                    fontSizeRequest = fontSizeRequest,
                                    meaningOpen = lyricMeaningOpen,
                                    onMeaningOpenChange = {
                                        lyricMeaningOpen = it
                                    },
                                    onMeaningChanged = {
                                            open, loading ->
                                        lyricMeaningOpen = open
                                        lyricMeaningLoading = loading
                                    },
                                    autoTranslate = autoTranslateLyrics,
                                    onWordSyncedChanged = {
                                        lyricWordSynced = it
                                        lastLyricWordSyncedSongId =
                                            song.id
                                        lastLyricWordSynced = it
                                    },
                                    onApproxGlowChanged = {
                                        lyricApproxGlow = it
                                        lastLyricApproxGlowSongId =
                                            song.id
                                        lastLyricApproxGlow = it
                                    },
                                    // Oculta pre-montada: sin
                                    // ticker, auto-scroll ni
                                    // destello; solo se actualiza
                                    // al cambiar de canción.
                                    active = showLyrics,
                                    glowFrozen = lyricsAnimating ||
                                        !showLyrics,
                                    onActionsChanged = {
                                            canTranslate, translationOn,
                                            translating, canTune ->
                                        lyricCanTranslate = canTranslate
                                        lyricTranslationOn = translationOn
                                        lyricTranslating = translating
                                        lyricCanTune = canTune
                                        lastLyricActionsSongId = song.id
                                        lastLyricActions = Triple(
                                            canTranslate,
                                            translationOn,
                                            canTune
                                        )
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                }
                            }
                        } else {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                LyricSourceEmptyState(
                                    pref = lyricSourcePref,
                                    state = lyricSourceStates[song.id],
                                    onAuto = {
                                        viewModel.setLyricSource(
                                            com.aural.player.data
                                                .LyricsSearch.SOURCE_AUTO,
                                            song
                                        )
                                    },
                                    onChoose = {
                                        showLyricSourceSheet = true
                                    },
                                    onRetry = {
                                        viewModel.retryLyricSource(song)
                                    }
                                )
                            }
                        }
                    }
                }
                // Bloqueador de toques entre capas: en reposo
                // va sobre la oculta y bajo la visible, así un
                // toque en una zona sin acción de la visible no
                // llega a la oculta (versos que buscan, lista
                // que se desplaza, carrusel). Durante el fade
                // va encima de todo: nada se toca a mitad del
                // cambio. Mismo patrón que el scrim de la raíz.
                if (lyricsRestored) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .zIndex(if (lyricsAnimating) 3f else 0.5f)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown().consume()
                                }
                            }
                    )
                }
                // Sin portada viajera: la reubicación compleja
                // costaba fluidez; el cambio es un fade sencillo
                // entre portada y letra (Dahel: sencillo pero
                // fluido), con ambas vistas pre-montadas.
            }


            // ---- Título + artista + compartir/favorito ----
            // Fila FIJA en ambos modos: compartir y favorito
            // no van de un lado a otro y la fila conserva su
            // altura (sin salto de pills/progreso al cambiar).
            // En modo letra el título/artista se desvanece aquí
            // (arriba va junto a la miniatura) y solo quedan
            // compartir/favorito en su sitio de siempre.
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Título e iconos de la letra ocupan EL MISMO
                // espacio, superpuestos: el título desaparece
                // y los iconos aparecen en su lugar, sin
                // empujarlo hacia la derecha ni mover la fila
                // (reporte de Dahel). Compartir/favorito fijos
                // a la derecha. El alpha solo se aplica
                // durante el cambio; en reposo no hay capa.
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 60.dp)
                ) {
                    if (lyricsRestored &&
                        (!showLyrics || lyricsAnimating)
                    ) {
                        // Sin fillMaxSize: dentro de la fila
                        // (heightIn min 60) la Column mide esta
                        // fila con casi toda la altura disponible
                        // y el título expandía la fila a media
                        // pantalla, empujando pills/progreso/
                        // controles fuera al volver a portada
                        // (rotura reportada por Dahel, build
                        // #1917). Mismo layout en ambos modos:
                        // la caja mide lo que mide el título y
                        // el mínimo de 60 dp conserva la altura
                        // de la fila en modo letra.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .align(Alignment.CenterStart)
                                .then(
                                    if (lyricsAnimating) {
                                        Modifier.graphicsLayer {
                                            alpha = (1f - 2f *
                                                lyricsProgress.value)
                                                .coerceIn(0f, 1f)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            CarouselTitleText(
                                coverPagerState = coverPagerState,
                                coverItems = coverItems,
                                coverCenterPage = coverCenterPage,
                                customMetadata = customMetadata,
                                fallbackTitle = song.title,
                                fallbackArtist = song.artist
                                    .ifBlank {
                                        "Artista desconocido"
                                    },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (lyricsRestored &&
                        (showLyrics || lyricsAnimating)
                    ) {
                        // Sin letra también hay fila: el
                        // micrófono de fuentes sale siempre
                        // (pedido de Dahel), atenuado, para
                        // poder cambiar de fuente justo
                        // cuando la elegida no trajo nada.
                        // Traducción, ajuste y aA siguen
                        // siendo solo con letra mostrada.
                        val hasShownLyric =
                            lrcMapState[song.id] != null
                        Row(
                            Modifier
                                .align(Alignment.CenterStart)
                                .then(
                                    if (lyricsAnimating) {
                                        Modifier.graphicsLayer {
                                            alpha = (2f *
                                                lyricsProgress.value -
                                                1f).coerceIn(0f, 1f)
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {
                                if (hasShownLyric && lyricCanTranslate) {
                                    Box {
                                        IconButton(
                                            onClick = {
                                                translateRequest++
                                            }
                                        ) {
                                            if (lyricTranslating) {
                                                AuralLoadingIndicator(
                                                    modifier = Modifier
                                                        .size(24.dp),
                                                    color = MaterialTheme
                                                        .colorScheme.primary
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Rounded
                                                        .Translate,
                                                    contentDescription =
                                                        if (lyricTranslationOn) {
                                                            "Ver letra original"
                                                        } else {
                                                            "Ver en español"
                                                        },
                                                    tint = if (
                                                        lyricTranslationOn
                                                    ) {
                                                        MaterialTheme
                                                            .colorScheme
                                                            .primary
                                                    } else {
                                                        MaterialTheme
                                                            .colorScheme
                                                            .onSurfaceVariant
                                                    },
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                )
                                            }
                                        }
                                        if (FeatureKeys.TRANSLATE !in
                                            seenFeatures
                                        ) {
                                            FeatureDot(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(
                                                        top = 8.dp,
                                                        end = 8.dp
                                                    )
                                            )
                                        }
                                    }
                                }
                                if (hasShownLyric &&
                                    !song.isPodcastEpisode
                                ) {
                                    Box {
                                    IconButton(
                                        onClick = {
                                            if (activeLyricHint ==
                                                FeatureKeys
                                                    .LYRIC_MEANING
                                            ) {
                                                activeLyricHint =
                                                    null
                                            }
                                            viewModel
                                                .markFeatureSeen(
                                                    FeatureKeys
                                                        .LYRIC_MEANING
                                                )
                                            lyricMeaningOpen =
                                                !lyricMeaningOpen
                                        },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .then(
                                                if (
                                                    lyricMeaningOpen
                                                ) {
                                                    Modifier.background(
                                                        MaterialTheme
                                                            .colorScheme
                                                            .primaryContainer,
                                                        CircleShape
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        if (lyricMeaningLoading &&
                                            lyricMeaningOpen
                                        ) {
                                            AuralLoadingIndicator(
                                                modifier = Modifier
                                                    .size(24.dp),
                                                color = MaterialTheme
                                                    .colorScheme.primary
                                            )
                                        } else {
                                            Icon(
                                                Icons.Rounded
                                                    .AutoStories,
                                                contentDescription =
                                                    if (
                                                        lyricMeaningOpen
                                                    ) {
                                                        "Volver a la letra"
                                                    } else {
                                                        "Ver significado de la canción"
                                                    },
                                                tint = if (
                                                    lyricMeaningOpen
                                                ) {
                                                    MaterialTheme
                                                        .colorScheme
                                                        .onPrimaryContainer
                                                } else {
                                                    MaterialTheme
                                                        .colorScheme
                                                        .onSurfaceVariant
                                                },
                                                modifier = Modifier
                                                    .size(24.dp)
                                            )
                                        }
                                    }
                                    if (activeLyricHint ==
                                        FeatureKeys.LYRIC_MEANING &&
                                        showLyrics &&
                                        !lyricsAnimating
                                    ) {
                                        LyricSourceMicHint(
                                            onDismiss = {
                                                activeLyricHint =
                                                    null
                                            },
                                            title = "Significado " +
                                                "de la canción",
                                            body = "Toca el libro " +
                                                "para leer qué " +
                                                "cuenta la letra, " +
                                                "con fuente de " +
                                                "Letras.com. Con " +
                                                "artista y título " +
                                                "correctos, " +
                                                "mejores " +
                                                "resultados."
                                        )
                                    }
                                    }
                                }
                                if (hasShownLyric && lyricCanTune) {
                                    IconButton(
                                        onClick = { tuneRequest++ }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Tune,
                                            contentDescription =
                                                "Ajuste de letra",
                                            tint = MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                            modifier = Modifier
                                                .size(24.dp)
                                        )
                                    }
                                }
                                // El micrófono ES el selector
                                // de fuente (Dahel, tras probar
                                // el pill: fuera el pill). Sale
                                // siempre en su sitio, así la
                                // fila no se mueve al cambiar de
                                // canción o de tipo de letra:
                                // iluminado si la letra MOSTRADA
                                // es palabra por palabra (lo
                                // reporta LyricsScreen sobre las
                                // líneas parseadas de
                                // displayedLrcMap, fuente elegida
                                // incluida), atenuado si es por
                                // línea, plana o no hay letra.
                                // No manda la preferencia: una
                                // fuente palabra por palabra que
                                // no trajo esta canción deja el
                                // micrófono atenuado.
                                Box {
                                    val micLit = hasShownLyric &&
                                        lyricWordSynced
                                    IconButton(
                                        onClick = {
                                            if (activeLyricHint ==
                                                FeatureKeys
                                                    .LYRIC_SOURCE_MIC
                                            ) {
                                                activeLyricHint =
                                                    null
                                            }
                                            viewModel
                                                .markFeatureSeen(
                                                    FeatureKeys
                                                        .LYRIC_SOURCE_MIC
                                                )
                                            showLyricSourceSheet =
                                                true
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Mic,
                                            contentDescription =
                                                when {
                                                    micLit ->
                                                        "Fuente de la letra, palabra por palabra"
                                                    hasShownLyric &&
                                                        lyricApproxGlow ->
                                                        "Fuente de la letra, destello aproximado sobre letra por línea"
                                                    hasShownLyric ->
                                                        "Fuente de la letra, normal"
                                                    else ->
                                                        "Fuente de la letra, sin letra"
                                                },
                                            tint = if (micLit) {
                                                MaterialTheme
                                                    .colorScheme
                                                    .primary
                                            } else {
                                                MaterialTheme
                                                    .colorScheme
                                                    .onSurfaceVariant
                                                    .copy(alpha = 0.45f)
                                            },
                                            modifier = Modifier
                                                .size(24.dp)
                                        )
                                    }
                                    // Tilde en otro tono junto
                                    // al micrófono atenuado:
                                    // destello aproximado, no
                                    // sincronía real (1.6.0).
                                    if (hasShownLyric &&
                                        lyricApproxGlow &&
                                        !micLit
                                    ) {
                                        Text(
                                            "~",
                                            fontSize = 15.sp,
                                            fontWeight =
                                                FontWeight.Bold,
                                            // Secondary, no
                                            // tertiary: en
                                            // Doomsday tertiary
                                            // es Tom Thumb
                                            // sobre verde oscuro
                                            // y la tilde no se
                                            // veía. La señal de
                                            // aproximación debe
                                            // leerse.
                                            color = MaterialTheme
                                                .colorScheme.secondary,
                                            modifier = Modifier
                                                .align(
                                                    Alignment.TopEnd
                                                )
                                                .padding(
                                                    top = 2.dp,
                                                    end = 7.dp
                                                )
                                        )
                                    }
                                    if (activeLyricHint ==
                                        FeatureKeys
                                            .LYRIC_SOURCE_MIC &&
                                        showLyrics &&
                                        !lyricsAnimating &&
                                        !lyricMeaningOpen &&
                                        !showLyricSourceSheet
                                    ) {
                                        LyricSourceMicHint(
                                            onDismiss = {
                                                activeLyricHint =
                                                    null
                                            }
                                        )
                                    }
                                    if (activeLyricHint ==
                                        FeatureKeys
                                            .LYRIC_APPROX_GLOW &&
                                        showLyrics &&
                                        !lyricsAnimating &&
                                        lyricApproxGlow &&
                                        !lyricMeaningOpen &&
                                        !showLyricSourceSheet
                                    ) {
                                        LyricSourceMicHint(
                                            onDismiss = {
                                                activeLyricHint =
                                                    null
                                            },
                                            title = "Destello " +
                                                "aproximado",
                                            body = "Destello " +
                                                "aproximado: se " +
                                                "estima sobre la " +
                                                "letra por línea. " +
                                                "La tilde junto al " +
                                                "micrófono lo marca."
                                        )
                                    }
                                }
                                // «aA» clásico: tamaño de la letra.
                                if (hasShownLyric) {
                                TextButton(
                                    onClick = { fontSizeRequest++ }
                                ) {
                                    Text(
                                        buildAnnotatedString {
                                            withStyle(
                                                SpanStyle(fontSize = 15.sp)
                                            ) { append("a") }
                                            withStyle(
                                                SpanStyle(fontSize = 21.sp)
                                            ) { append("A") }
                                        },
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme
                                            .colorScheme.onBackground
                                    )
                                }
                                }
                        }
                    }
                }
                ShareFavoriteButtons(
                    isFavorite = isFavorite,
                    isDoomsday = isDoomsdayTheme,
                    onShare = { showShareSheet = true },
                    onToggleFavorite = onToggleFavorite
                )
            }
            // Tags de la canción: tempo (si ya tiene BPM analizado) y
            // calidad del archivo (bitrate · mono/estéreo). Dos pills
            // como mucho en la fila, mismo estilo y mismo toque (abren
            // la información de la canción). El tempo es dato de DJ y
            // la calidad es dato del archivo: van juntos pero no
            // mezclados en una sola pill.
            if (isOnlineStream || song.isPodcastEpisode ||
                songBpm != null || qualityText != null
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Fondo definido y casi sólido para las pills:
                    // el contraste deja de depender del mesh de
                    // la portada. El texto semántico se profundiza
                    // sobre fondo claro y se mantiene brillante
                    // sobre fondo oscuro.
                    val pillBackground = MaterialTheme.colorScheme
                        .surfaceContainerHigh.copy(alpha = 0.92f)
                    val pillDarkBackground = android.graphics.Color
                        .luminance(pillBackground.toArgb()) < 0.5f
                    if (isOnlineStream) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(pillBackground)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "En línea",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    // Calidad real del stream (bitrate que resolvió
                    // el motor): aparece en cuanto el stream está
                    // resuelto; mientras resuelve no se muestra.
                    // Verde cuando responde al ajuste del usuario
                    // (incluido su Ahorro 48); naranja solo cuando
                    // el ahorro temporal forzó un bitrate menor.
                    val streamKbps = state.streamBitrateKbps
                    if ((isOnlineStream || song.isPodcastEpisode) &&
                        streamKbps != null
                    ) {
                        val pillColor = if (state.streamSaverForced) {
                            Color(0xFFFF9800)
                        } else {
                            Color(0xFF4CAF50)
                        }
                        val pillTextColor = if (pillDarkBackground) {
                            pillColor
                        } else if (state.streamSaverForced) {
                            Color(0xFFE65100)
                        } else {
                            Color(0xFF2E7D32)
                        }
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(pillBackground)
                                .border(
                                    1.dp,
                                    pillColor.copy(alpha = 0.5f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                if (isOnlineStream &&
                                    state.streamFormatLabel != null
                                ) {
                                    "${state.streamFormatLabel} " +
                                        "$streamKbps kbps"
                                } else {
                                    "$streamKbps kbps"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = pillTextColor,
                                maxLines = 1
                            )
                        }
                    }
                    // Calidad de conexión real del stream: punto
                    // de color + rango (medido de la carga, sin
                    // gastar datos). Sin medición aún, no se
                    // muestra; en locales tampoco.
                    val connectionLevel = state.connectionLevel
                    if (song.isOnline && connectionLevel != null) {
                        val (connectionLabel, dotColor) = when (connectionLevel) {
                            ConnectionLevel.MUY_LENTA ->
                                "Muy lenta" to MaterialTheme.colorScheme.error
                            ConnectionLevel.LENTA ->
                                "Lenta" to if (pillDarkBackground) {
                                    Color(0xFFF59E0B)
                                } else {
                                    Color(0xFFB45309)
                                }
                            ConnectionLevel.REGULAR ->
                                "Regular" to if (pillDarkBackground) {
                                    Color(0xFFA3E635)
                                } else {
                                    Color(0xFF4D7C0F)
                                }
                            ConnectionLevel.BUENA ->
                                "Buena" to MaterialTheme.colorScheme.primary
                        }
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(pillBackground)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    connectionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    if (songBpm != null) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { showSongInfo = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "${songBpm.toInt()} BPM",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (qualityText != null &&
                        !(song.isPodcastEpisode && streamKbps != null)
                    ) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { showSongInfo = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                qualityText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            // ---- Barra de progreso ----
            val duration = state.durationMs.coerceAtLeast(1L)
            // Arrastre del slider: la posición se sigue en local
            // y el seek se hace UNA sola vez al soltar. Buscar en
            // cada tick reiniciaba el decodificador una y otra
            // vez y el audio sonaba degradado medio segundo.
            var scrubMs by remember(song?.id) {
                mutableStateOf<Long?>(null)
            }
            // Oyente de radio/Jam (parte 6): el slider sigue el
            // progreso real pero no se puede arrastrar ni tocar
            // para buscar; manda la sala. Quien manda
            // (anfitrión/co-anfitrión/DJ, canControl) conserva
            // su seek, que enruta a la sala. Fuera de sesión,
            // intacto. Pulgar y pista son custom y pintan en
            // primario del tema también deshabilitado: se ve
            // vivo, simplemente no se mueve.
            val jamListener =
                jamState.inRoom && !jamState.canControl
            // Si el rol cambia a oyente a mitad de arrastre, el
            // scrub no puede quedarse congelando la posición.
            LaunchedEffect(jamListener) {
                if (jamListener) scrubMs = null
            }
            Slider(
                value = (scrubMs ?: state.positionMs).toFloat()
                    .coerceIn(0f, duration.toFloat()),
                onValueChange = { scrubMs = it.toLong() },
                onValueChangeFinished = {
                    scrubMs?.let { onSeek(it) }
                    scrubMs = null
                },
                valueRange = 0f..duration.toFloat(),
                enabled = !jamListener,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                thumb = {
                    if (isDoomsdayTheme) {
                        // Punta con el icono Spider-Man de Dahel.
                        DoomsdaySpideyThumb()
                    } else if (isHalloweenTheme) {
                        // Punta calabaza en Halloween.
                        HalloweenPumpkinThumb()
                    } else if (isChristmasTheme) {
                        // Bolita como copo de nieve en Navidad.
                        Box(
                            modifier = Modifier.size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ChristmasSnowflake(Modifier.size(24.dp))
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                )
                                .background(
                                    MaterialTheme.colorScheme.primary,
                                    shape = androidx.compose.foundation.shape.CircleShape
                                )
                        )
                    }
                },
                track = { sliderState ->
                    val fraction = if (sliderState.valueRange.endInclusive > 0) {
                        (sliderState.value - sliderState.valueRange.start) /
                        (sliderState.valueRange.endInclusive - sliderState.valueRange.start)
                    } else 0f
                    if (isDoomsdayTheme) {
                        // Telaraña del mismo ancho que la barra
                        // normal, que crece con la canción.
                        DoomsdayWebTrack(fraction = fraction)
                    } else Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(4.dp)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .background(
                                    MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(4.dp)
                                )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            // Fila de tiempos: transcurrido a la izquierda, total
            // a la derecha y, en el centro, el estado de espera
            // online acoplado a esta misma fila (sin fila extra
            // ni cambio de altura: entra y sale con fade).
            Box(Modifier.fillMaxWidth()) {
                Text(formatDuration(scrubMs ?: state.positionMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterStart))
                if (currentDownloadProgress != null) {
                    Text(
                        text = currentDownloadDetail?.let {
                            downloadDetailLine(it)
                        } ?: "Descargando ${(currentDownloadProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (isOnlineStream) {
                    val waitingAlpha by animateFloatAsState(
                        targetValue = if (state.isBuffering) 1f else 0f,
                        animationSpec = tween(160),
                        label = "waitingAlpha"
                    )
                    Text(
                        text = if (state.positionMs <= 0L) "Cargando…" else "Esperando conexión…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .alpha(waitingAlpha)
                    )
                }
                Text(formatDuration(duration),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterEnd))
            }
            Spacer(Modifier.height(8.dp))

            // ---- Controles ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Modo: sin repetir → repetir todo → repetir uno → aleatorio
                IconButton(onClick = onCycleRepeat) {
                    val modeKey = when {
                        state.shuffleEnabled -> 3
                        state.repeatMode == RepeatMode.ONE -> 2
                        state.repeatMode == RepeatMode.ALL -> 1
                        else -> 0
                    }
                    AnimatedContent(
                        targetState = modeKey,
                        transitionSpec = {
                            (fadeIn(tween(160)) + scaleIn(initialScale = 0.7f, animationSpec = tween(160))) togetherWith
                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.7f, animationSpec = tween(120)))
                        },
                        label = "modo"
                    ) { mode ->
                        when (mode) {
                            3 -> Icon(Icons.Rounded.Shuffle, "Aleatorio",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp))
                            2 -> Icon(Icons.Rounded.RepeatOne, "Repetir una",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp))
                            1 -> Icon(Icons.Rounded.Repeat, "Repetir todas",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp))
                            else -> Icon(Icons.Rounded.Repeat, "Sin repetir",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp))
                        }
                    }
                }
                // Anterior (en podcast: −15 s, con los segundos visibles)
                IconButton(onClick = onPrevious) {
                    if (state.isPodcastEpisode) {
                        Box(Modifier.size(48.dp)) {
                            Icon(
                                Icons.Rounded.FastRewind,
                                "Retroceder 15 segundos",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .size(32.dp)
                            )
                            Text(
                                "−15",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    } else {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            "Anterior",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                // Play/Pausa (botón principal grande): se
                // encoge al tocar y vuelve con spring.
                val playInteraction = remember {
                    MutableInteractionSource()
                }
                IconButton(
                    onClick = onTogglePlay,
                    interactionSource = playInteraction,
                    modifier = Modifier
                        .auralPressScale(playInteraction, 0.92f)
                        .size(76.dp)
                        .background(
                            MaterialTheme.colorScheme.primary,
                            CircleShape
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                    // Cargando online: solo la carga, un poco
                    // más pequeña y sin el símbolo play/pausa
                    // montado debajo (sigue funcional para
                    // pausar). Al terminar vuelve el símbolo.
                    if (isOnlineStream && state.isBuffering) {
                        AuralLoadingIndicator(
                            modifier = Modifier.size(42.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else AnimatedContent(
                        targetState = state.isPlaying,
                        transitionSpec = {
                            (fadeIn(tween(160)) + scaleIn(initialScale = 0.7f, animationSpec = tween(160))) togetherWith
                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.7f, animationSpec = tween(120)))
                        },
                        label = "play_pause"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause
                            else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "Pausar" else "Reproducir",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    }
                }
                // Siguiente (en podcast: +30 s, con los segundos visibles)
                IconButton(onClick = onNext) {
                    if (state.isPodcastEpisode) {
                        Box(Modifier.size(48.dp)) {
                            Icon(
                                Icons.Rounded.FastForward,
                                "Adelantar 30 segundos",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .size(32.dp)
                            )
                            Text(
                                "+30",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    } else {
                        Icon(
                            Icons.Rounded.SkipNext,
                            "Siguiente",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                // Cola
                IconButton(onClick = { showQueue = true }) {
                    Icon(Icons.Rounded.QueueMusic, "Cola",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp))
                }
            }

            Spacer(
                Modifier
                    .height(64.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            )
        }
    }

    // ---- Selector de fuente de letra (1.5.2) ----
    // Diálogo aparte, fuera de las capas premontadas: la
    // transición portada<->letra no se toca.
    if (showLyricSourceSheet) {
        LyricSourceSheet(
            approxGlowActive = lyricApproxGlow &&
                !lyricWordSynced,
            pref = lyricSourcePref,
            onSelect = { sourceId ->
                showLyricSourceSheet = false
                viewModel.setLyricSource(sourceId, song)
            },
            onDismiss = { showLyricSourceSheet = false }
        )
    }

    // ---- Cola como hoja inferior ----
    if (showQueue) {
        AuralFixedSheet(
            onDismissRequest = { showQueue = false },
            heightFraction = 0.68f,
            minHeight = 380.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            // Cola corta sin hueco muerto; cola larga con
            // scroll dentro hasta el mismo techo de antes.
            adaptiveHeight = true,
            overlay = {
                // La hoja es otra ventana: la barra Deshacer
                // de la ventana principal queda detrás de su
                // velo, así que aquí se dibuja dentro.
                val queueUndo by viewModel.undoNotice
                    .collectAsStateWithLifecycle()
                val notice = queueUndo
                if (notice != null) {
                    UndoBar(
                        noticeId = notice.id,
                        text = notice.text,
                        shownAtMs = notice.shownAtMs,
                        durationMs = notice.durationMs,
                        onUndo = { viewModel.performUndo() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                horizontal = 16.dp,
                                vertical = 84.dp
                            )
                    )
                }
            }
        ) {
                Text(
                    "Cola de reproducción",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 24.dp, bottom = 2.dp)
                )
                AuralMenuDivider()
                LazyColumn(
                    state = queueListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                itemsIndexed(
                    queueDisplayIndices,
                    key = { _, timelineIndex ->
                        queueKeys.getOrElse(timelineIndex) {
                            -(timelineIndex + 1).toLong()
                        }
                    }
                ) { index, timelineIndex ->
                    val item = if (state.shuffleEnabled) {
                        state.queue.getOrNull(timelineIndex)
                    } else {
                        queueDisplay.getOrNull(timelineIndex)
                    } ?: return@itemsIndexed
                    ReorderableItem(
                        queueReorderState,
                        key = queueKeys.getOrElse(timelineIndex) {
                            -(timelineIndex + 1).toLong()
                        }
                    ) { isDragging ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isDragging) {
                                        Modifier.background(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            RoundedCornerShape(12.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .graphicsLayer {
                                    scaleX = if (isDragging) 1.03f else 1f
                                    scaleY = if (isDragging) 1.03f else 1f
                                }
                                .clickable { onPlayQueueItem(timelineIndex) }
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (timelineIndex == state.currentIndex)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(28.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = customMetadata[item.id]?.first?.ifBlank { item.title } ?: item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (timelineIndex == state.currentIndex)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = customMetadata[item.id]?.second?.ifBlank { item.artist } ?: item.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            // Con aleatorio no se reordena arrastrando:
                            // mover el timeline no cambia el orden
                            // aleatorio de reproducción.
                            if (!state.shuffleEnabled) {
                                Icon(
                                    Icons.Rounded.DragHandle,
                                    contentDescription = "Arrastrar para reordenar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .draggableHandle()
                                        .size(24.dp)
                                )
                            }
                            IconButton(onClick = { onRemoveFromQueue(timelineIndex) }) {
                                Icon(Icons.Rounded.Close, "Quitar de la cola",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                if (state.queue.isEmpty()) {
                    item {
                        Text(
                            "La cola está vacía",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            } // fin LazyColumn
    }
    }

}

/**
 * Menú de opciones del Now Playing: consume las mismas
 * capacidades que el menú único de biblioteca
 * ([songMenuCapabilities]) según origen y sesión Radio/Jam,
 * sin reimplementar playlist/compartir por su cuenta en lo
 * que a opciones se refiere. En online/Jam/radio fuera lo
 * de archivo local; en emisora en vivo quedan temporizador,
 * ecualizador, información y compartir.
 */
@Composable
private fun NowPlayingMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    song: com.aural.player.data.Song?,
    viewModel: com.aural.player.AuralViewModel,
    state: com.aural.player.playback.PlayerUiState,
    onRemoveFromQueue: (Int) -> Unit,
    onShowLyrics: () -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onShowSongInfo: () -> Unit = {},
    youTubeManager: com.aural.player.youtube.YouTubeManager? = null,
    onSeek: (Long) -> Unit = {},
    onTogglePlay: () -> Unit = {},
    lyricsOpen: Boolean = false,
    jamState: com.aural.player.shared.RadioJamState =
        com.aural.player.shared.RadioJamState(),
    onOpenJam: () -> Unit = {},
    showShareSheet: Boolean = false,
    onShowShareSheetChange: (Boolean) -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val sleepMinutes by viewModel.sleepTimerMinutes.collectAsStateWithLifecycle()
    val stopMode by viewModel.stopMode.collectAsStateWithLifecycle()
    val customCovers by viewModel.customCovers.collectAsStateWithLifecycle()
    val customMetadata by viewModel.customMetadata.collectAsStateWithLifecycle()
    val podcastDownloads by viewModel.podcastDownloads.collectAsStateWithLifecycle()
    val podcastDownloadProgress by viewModel.podcastDownloadProgress
        .collectAsStateWithLifecycle()
    val ytProgressFlow = remember(youTubeManager) {
        youTubeManager?.progress
            ?: kotlinx.coroutines.flow.MutableStateFlow(emptyMap<String, Float>())
    }
    val ytDownloadProgress by ytProgressFlow.collectAsStateWithLifecycle()
    val ytDownloadingFlow = remember(youTubeManager) {
        youTubeManager?.downloading
            ?: kotlinx.coroutines.flow.MutableStateFlow(emptySet<String>())
    }
    val ytDownloading by ytDownloadingFlow.collectAsStateWithLifecycle()
    val downloadedOnlineMedia by viewModel.downloadedOnlineMedia
        .collectAsStateWithLifecycle()
    val caps = songMenuCapabilities(
        song = song,
        jamState = jamState,
        downloadedOnlineMedia = downloadedOnlineMedia
    )
    val ytDetailsFlow = remember(youTubeManager) {
        youTubeManager?.details
            ?: kotlinx.coroutines.flow.MutableStateFlow(
                emptyMap<String, com.aural.player.data.ActiveDownload>()
            )
    }
    val ytDownloadDetails by ytDetailsFlow.collectAsStateWithLifecycle()
    val podcastDownloadDetails by viewModel.podcastDownloadDetails
        .collectAsStateWithLifecycle()

    // Funciones nuevas ya vistas (sin puntito).
    val seenFeatures by viewModel.seenFeatures.collectAsStateWithLifecycle()

    // Canción con metadatos personalizados aplicados
    val effectiveSong = song?.let { s ->
        val meta = customMetadata[s.id]
        if (meta != null) s.copy(
            title = meta.first.ifBlank { s.title },
            artist = meta.second.ifBlank { s.artist },
            album = meta.third.ifBlank { s.album }
        ) else s
    }

    var showPlaylists by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showNewPlaylist by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showTimer by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showSpeed by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showLyricsPicker by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showCoverPicker by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showEditMetadata by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // Galería: la foto pasa por el mismo recorte cuadrado
    // 1080 de las playlists antes de guardarse.
    var pendingCropUri by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<String?>(null)
    }
    var pendingCropSongId by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<Long?>(null)
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            pendingCropSongId = song?.id
            pendingCropUri = it.toString()
        }
        showCoverPicker = false
    }
    var isSearchingLyrics by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var lyricsSearchError by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    var lrcFiles by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var lrcLoading by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // Misma letra mostrada que el Now Playing (1.5.2):
    // tarjeta y Aural Shorts no enseñan otra fuente.
    val lrcMap by viewModel.displayedLrcMap.collectAsStateWithLifecycle()
    val hasLrc = song?.let { lrcMap.containsKey(it.id) } ?: false
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    // v1.0.9: eliminar la canción actual (borra el archivo del dispositivo).
    var showDeleteConfirm by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var pendingDeleteId by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Long?>(null) }
    // lateinit: el callback puede relanzar el propio launcher (Android 10).
    lateinit var deleteLauncher: androidx.activity.compose.ManagedActivityResultLauncher<androidx.activity.result.IntentSenderRequest, androidx.activity.result.ActivityResult>
    deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val id = pendingDeleteId
        // En Android 10 puede hacer falta otro diálogo: confirmDelete
        // devuelve el siguiente y se relanza sin soltar la canción.
        val nextConsent = if (result.resultCode == android.app.Activity.RESULT_OK && id != null) {
            viewModel.confirmDelete(listOf(id))
        } else {
            null
        }
        if (nextConsent != null) {
            deleteLauncher.launch(
                androidx.activity.result.IntentSenderRequest.Builder(nextConsent.intentSender).build()
            )
        } else {
            if (result.resultCode == android.app.Activity.RESULT_OK && id != null) {
                android.widget.Toast.makeText(context, "Canción eliminada", android.widget.Toast.LENGTH_SHORT).show()
            }
            pendingDeleteId = null
        }
    }

    // v1.2.0: permiso de escritura de MediaStore para editar los tags reales.
    val writeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.confirmTagWrite()
        } else {
            viewModel.discardTagWrite()
        }
    }

    // v1.2.0: aviso tras guardar una edición (en el archivo o solo en la app).
    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.tagWriteEvents.collect { outcome ->
            val text = when (outcome) {
                is com.aural.player.AuralViewModel.TagWriteOutcome.FileSaved -> "Guardado en el archivo"
                is com.aural.player.AuralViewModel.TagWriteOutcome.SavedInAppOnly -> "Guardado solo en AuralPlayer"
            }
            android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    // v1.0.9: hoja única de compartir + hoja de la Aural Card.
    var showCardSheet by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var cardLines by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<String>>(emptyList()) }
    var cardLinkDefaultOn by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // Video de letra desde el compartir del Now Playing.
    var showVideoSheet by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var videoLines by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<List<com.aural.player.data.LrcLine>>(emptyList())
    }
    var videoWithLink by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val lyricOffsetMap by viewModel.lyricOffsetMap.collectAsStateWithLifecycle()
    // El efecto de compartir el Aural Short tiene un solo
    // dueño (MainActivity): desde el menú, desde aquí o
    // desde Letras sale un solo chooser, nunca silencio.

    // Abre la hoja de la Aural Card: lee y parsea la letra (.lrc) de la canción.
    // `withLink` = la tarjeta acompaña al Aural link (su interruptor nace encendido).
    val openCardSheet: (Boolean) -> Unit = { withLink ->
        val s = song
        if (s == null) {
            android.widget.Toast.makeText(context, "Sin canción", android.widget.Toast.LENGTH_SHORT).show()
        } else {
            scope.launch {
                val lines = withContext(Dispatchers.IO) {
                    try {
                        val path = lrcMap[s.id] ?: return@withContext emptyList<String>()
                        LrcParser.parse(File(path).readText()).map { it.text }.filter { it.isNotBlank() }
                    } catch (e: Exception) {
                        emptyList<String>()
                    }
                }
                if (lines.isEmpty()) {
                    android.widget.Toast.makeText(context, "No se pudo leer la letra", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    cardLines = lines
                    cardLinkDefaultOn = withLink
                    showCardSheet = true
                }
            }
        }
    }

    // Color del tema activo: se lee aquí (en composición) para teñir
    // la tarjeta con el tema que el usuario está usando.
    val themeAccent = MaterialTheme.colorScheme.primary

    // Comparte la tarjeta "Escuchando ahora" (portada + canción).
    // La usan el ítem del menú y la hoja de compartir.
    // withLink: añade el Aural link como texto junto a la imagen.
    fun shareNowPlaying(withLink: Boolean) {
        val s = effectiveSong ?: song
        if (s == null) {
            android.widget.Toast.makeText(
                context, "Sin canción", android.widget.Toast.LENGTH_SHORT
            ).show()
        } else {
            scope.launch {
                try {
                    val cover = loadCardCoverBitmap(
                        context,
                        customCovers[s.id] ?: s.albumArtUri
                    )
                    val bitmap = captureCard(context) {
                        NowPlayingCardContent(
                            title = s.title,
                            artist = s.artist,
                            coverBitmap = cover,
                            accentColor = themeAccent
                        )
                    }
                    shareCardImage(
                        context = context,
                        bitmap = bitmap,
                        fileName = "aural-escuchando.png",
                        chooserTitle = "Compartir escuchando ahora",
                        extraText = if (withLink) com.aural.player.AuralLink.shareText(s, customMetadata[s.id]) else null
                    )
                } catch (e: Exception) {
                    android.widget.Toast.makeText(
                        context, "No se pudo compartir",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    var showDownloadQuality by androidx.compose.runtime.remember(song?.id) {
        androidx.compose.runtime.mutableStateOf(false)
    }
    if (showDownloadQuality && song != null && youTubeManager != null) {
        val generalQuality by viewModel.downloadQuality
            .collectAsStateWithLifecycle()
        DownloadQualityDialog(
            title = song.title,
            durationSec = (song.durationMs / 1000L).coerceAtLeast(0L),
            initialQuality = generalQuality,
            metered = viewModel.isMeteredConnection(),
            onDismiss = { showDownloadQuality = false },
            onConfirm = { quality ->
                showDownloadQuality = false
                val result = com.aural.player.youtube.YTResult(
                    videoId = song.onlineVideoId ?: return@DownloadQualityDialog,
                    title = song.title,
                    artist = song.artist,
                    durationSec = (song.durationMs / 1000L).coerceAtLeast(0L),
                    thumbnailUrl = song.albumArtUri,
                    thumbnailLargeUrl = song.albumArtLargeUri
                        ?: song.albumArtUri,
                    // El álbum que ya se sabe viaja con la
                    // descarga: antes se perdía aquí mismo.
                    album = song.album.takeIf { it.isNotBlank() }
                )
                youTubeManager.download(
                    result, qualityOverride = quality
                ) { fileName, mediaId, tagsEmbedded, effectiveAlbum ->
                    if (fileName != null) {
                        val effectiveResult = if (
                            !effectiveAlbum.isNullOrBlank()
                        ) {
                            result.copy(album = effectiveAlbum)
                        } else {
                            result
                        }
                        viewModel.addDownloadToPlaylist(
                            fileName, mediaId, effectiveResult,
                            tagsEmbedded
                        )
                        if (!tagsEmbedded) {
                            viewModel.applyYouTubeMetadataFallback(
                                mediaId, result.title, result.artist,
                                result.thumbnailLargeUrl
                                    ?: result.thumbnailUrl,
                                effectiveAlbum ?: result.album ?: ""
                            )
                        }
                        android.widget.Toast.makeText(
                            context,
                            "Canción descargada",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        if (caps.showPlaylist) {
            DropdownMenuItem(
                text = {
                    Text("Agregar a la lista de reproducción")
                },
                leadingIcon = {
                    Icon(Icons.Rounded.PlaylistAdd, null)
                },
                onClick = { onDismiss(); showPlaylists = true }
            )
        }
        // Jam desde NP (bloque 5): nunca en radio/estación;
        // con selector si hay sala actual con permiso.
        if (song != null && caps.showJamAction &&
            !song.isPodcastEpisode
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        if (caps.canChooseJamDestination) {
                            "Aural Party"
                        } else {
                            "Empezar Aural Party"
                        }
                    )
                },
                leadingIcon = {
                    Icon(
                        com.aural.player.shared
                            .AuralIcons.People,
                        null
                    )
                },
                onClick = {
                    onDismiss()
                    viewModel.requestJam(
                        title = song.title,
                        songs = listOf(song),
                        youTubeManager = youTubeManager,
                        onOpenJam = onOpenJam
                    )
                }
            )
        }
        // «Descargar» solo mientras la canción no esté en el
        // dispositivo; al completarse la descarga, desaparece.
        if (song != null && caps.canDownload &&
            youTubeManager != null
        ) {
            val videoId = song.onlineVideoId
            val downloading = videoId != null && videoId in ytDownloading
            val progress = videoId?.let { ytDownloadProgress[it] }
            val detail = videoId?.let { ytDownloadDetails[it] }
            DropdownMenuItem(
                text = {
                    Text(
                        if (downloading) {
                            "Cancelar descarga · " + (detail?.let {
                                downloadDetailLine(it)
                            } ?: "${((progress ?: 0f) * 100).toInt()}%")
                        } else {
                            "Descargar"
                        }
                    )
                },
                leadingIcon = {
                    Icon(
                        if (downloading) Icons.Rounded.Close
                        else Icons.Rounded.Download,
                        null
                    )
                },
                enabled = true,
                onClick = {
                    onDismiss()
                    if (downloading && videoId != null) {
                        youTubeManager.cancelDownload(videoId)
                        return@DropdownMenuItem
                    }
                    showDownloadQuality = true
                }
            )
        }
        if (song != null && song.isPodcastEpisode &&
            !caps.inSession && !caps.isRadioStationSong
        ) {
            val feedUrl = song.podcastFeedUrl
            val guid = song.podcastGuid
            val key = if (feedUrl != null && guid != null) {
                com.aural.player.data.PodcastEpisode.progressKey(feedUrl, guid)
            } else {
                null
            }
            val downloadingProgress = key?.let { podcastDownloadProgress[it] }
            val detail = key?.let { podcastDownloadDetails[it] }
            val downloaded = key != null && podcastDownloads.containsKey(key)
            DropdownMenuItem(
                text = {
                    Text(
                        when {
                            downloadingProgress != null ->
                                "Cancelar descarga · " + (detail?.let {
                                    downloadDetailLine(it)
                                } ?: "${(downloadingProgress * 100).toInt()}%")
                            downloaded -> "Eliminar descarga"
                            else -> "Descargar"
                        }
                    )
                },
                leadingIcon = {
                    Icon(
                        when {
                            downloadingProgress != null -> Icons.Rounded.Close
                            downloaded -> Icons.Rounded.Delete
                            else -> Icons.Rounded.Download
                        },
                        null
                    )
                },
                enabled = true,
                onClick = {
                    onDismiss()
                    when {
                        downloadingProgress != null ->
                            viewModel.cancelPodcastDownloadForSong(song)
                        downloaded ->
                            viewModel.deletePodcastDownloadForSong(song)
                        else -> viewModel.downloadPodcastForSong(song)
                    }
                }
            )
        }
        DropdownMenuItem(
            text = {
                Text(
                    when {
                        sleepMinutes != null -> "Temporizador: ${sleepMinutes} min"
                        stopMode == com.aural.player.playback.StopMode.SONG ->
                            "Temporizador: al terminar la canción"
                        stopMode == com.aural.player.playback.StopMode.QUEUE ->
                            "Temporizador: al terminar la lista"
                        else -> "Temporizador de suspensión"
                    }
                )
            },
            leadingIcon = { Icon(Icons.Rounded.Timer, null) },
            trailingIcon = if (FeatureKeys.STOP_MODE !in seenFeatures) {
                { FeatureDot() }
            } else null,
            onClick = {
                onDismiss()
                viewModel.markFeatureSeen(FeatureKeys.STOP_MODE)
                showTimer = true
            }
        )
        // Velocidad fuera en sesión: desincroniza de la sala
        // (el slider del oyente ya va bloqueado; esto también).
        if (caps.canChangeSpeed) {
            DropdownMenuItem(
                text = { Text("Velocidad de reproducción") },
                leadingIcon = { Icon(Icons.Rounded.Speed, null) },
                onClick = { onDismiss(); showSpeed = true }
            )
        }
        DropdownMenuItem(
            text = { Text("Ecualizador") },
            leadingIcon = { Icon(Icons.Rounded.Tune, null) },
            onClick = { onDismiss(); onOpenEqualizer() }
        )
        if (caps.canEditLocalFile) {
            DropdownMenuItem(
                text = { Text("Cambiar portada") },
                leadingIcon = { Icon(Icons.Rounded.Image, null) },
                onClick = { onDismiss(); showCoverPicker = true }
            )
        }
        DropdownMenuItem(
            text = { Text("Información de la canción") },
            leadingIcon = { Icon(Icons.Rounded.Info, null) },
            onClick = { onDismiss(); onShowSongInfo() }
        )
        if (caps.canEditLocalFile) {
            DropdownMenuItem(
                text = { Text("Editar información") },
                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                onClick = {
                    onDismiss(); showEditMetadata = true
                }
            )
        }
        if (caps.canSearchLyrics) {
        DropdownMenuItem(
            text = { Text("Agregar letra") },
            leadingIcon = { Icon(Icons.Rounded.MusicNote, null) },
            onClick = {
                onDismiss()
                lyricsSearchError = null
                showLyricsPicker = true
                lrcLoading = true
                scope.launch {
                    lrcFiles = viewModel.scanLrcFiles()
                    lrcLoading = false
                }
            }
        )
        }
        DropdownMenuItem(
            text = { Text("Compartir") },
            leadingIcon = { Icon(Icons.Rounded.Share, null) },
            onClick = { onDismiss(); onShowShareSheetChange(true) }
        )
        // Eliminar de la cola: en Jam quita de la cola de la
        // SALA (updateQueue) y solo quien manda; en radio no
        // sale; fuera de sesión, la cola local de siempre.
        if (caps.canRemoveFromQueue) {
            DropdownMenuItem(
                text = { Text("Eliminar de la cola") },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.RemoveCircleOutline, null
                    )
                },
                onClick = {
                    onDismiss()
                    if (caps.inSession) {
                        val roomQueue = jamState.playback.queue
                        if (caps.roomQueueIndex in
                            roomQueue.indices
                        ) {
                            viewModel.radioJam.updateQueue(
                                roomQueue.filterIndexed {
                                        index, _ ->
                                    index != caps.roomQueueIndex
                                }
                            )
                        }
                    } else {
                        song?.let { s ->
                            val idx = state.queue
                                .indexOfFirst { it.id == s.id }
                            if (idx >= 0) {
                                onRemoveFromQueue(idx)
                            }
                        }
                    }
                }
            )
        }
        // «Eliminar canción» solo sobre el archivo local y
        // fuera de sesión: en online/Jam/radio fuera, aunque
        // exista copia descargada emparejada.
        val downloadedMediaId = song?.onlineVideoId?.let {
            downloadedOnlineMedia[it]
        }
        if (song != null && caps.canEditLocalFile &&
            !song.isPodcastEpisode
        ) {
            DropdownMenuItem(
                text = { Text("Eliminar canción", color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                onClick = {
                    onDismiss()
                    pendingDeleteId = downloadedMediaId ?: song.id
                    showDeleteConfirm = true
                }
            )
        }
    }

    // v1.0.9: hoja única de compartir (archivo / Aural link / Aural Card).
    if (showShareSheet && song != null) {
        ShareSheet(
            title = effectiveSong?.title ?: song.title,
            artist = effectiveSong?.artist ?: song.artist,
            coverUri = customCovers[song.id] ?: song.albumArtUri,
            hasLrc = hasLrc,
            onShareFile = {
                onShowShareSheetChange(false)
                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "audio/*"
                    putExtra(android.content.Intent.EXTRA_STREAM, android.net.Uri.parse(song.uri))
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    android.content.Intent.createChooser(shareIntent, "Compartir canción")
                )
            },
            onShareLink = {
                onShowShareSheetChange(false)
                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, com.aural.player.AuralLink.shareText(effectiveSong ?: song, customMetadata[song.id]))
                }
                context.startActivity(
                    android.content.Intent.createChooser(shareIntent, "Compartir Aural link")
                )
            },
            onShareCard = { withLink ->
                onShowShareSheetChange(false)
                openCardSheet(withLink)
            },
            onShareNowPlaying = { withLink ->
                onShowShareSheetChange(false)
                viewModel.markFeatureSeen(FeatureKeys.SHARE_NOW_PLAYING)
                shareNowPlaying(withLink)
            },
            onShareVideo = { withLink ->
                onShowShareSheetChange(false)
                videoWithLink = withLink
                scope.launch {
                    val lines = withContext(Dispatchers.IO) {
                        try {
                            val path = lrcMap[song.id]
                                ?: return@withContext emptyList()
                            LrcParser.parse(File(path).readText())
                        } catch (e: Exception) {
                            emptyList()
                        }
                    }
                    videoLines = lines
                    showVideoSheet = true
                }
            },
            showNowPlayingDot = FeatureKeys.SHARE_NOW_PLAYING !in seenFeatures,
            showFile = caps.canShareFile,
            onDismiss = { onShowShareSheetChange(false) }
        )
    }

    // Hoja de la Aural Card (se abre desde el panel de compartir).
    if (showCardSheet && song != null) {
        LyricCardSheet(
            title = effectiveSong?.title ?: song.title,
            artist = effectiveSong?.artist ?: song.artist,
            coverUri = customCovers[song.id] ?: song.albumArtUri,
            lines = cardLines,
            onDismiss = { showCardSheet = false },
            linkText = com.aural.player.AuralLink.shareText(effectiveSong ?: song, customMetadata[song.id]),
            linkDefaultOn = cardLinkDefaultOn
        )
    }

    // Hoja del video de letra (mismo flujo que en Letras).
    if (showVideoSheet && song != null) {
        val offsetMs = lyricOffsetMap[song.id] ?: 0
        LyricVideoSheet(
            title = effectiveSong?.title ?: song.title,
            artist = effectiveSong?.artist ?: song.artist,
            coverUri = customCovers[song.id] ?: song.albumArtUri,
            lines = videoLines,
            activeIndex = if (videoLines.isNotEmpty()) {
                LrcParser.currentIndexWithOffset(
                    videoLines, viewModel.currentPositionMs(), offsetMs
                )
            } else -1,
            audioUri = song.uri,
            isOnlineStream = song.isOnlineStream,
            durationMs = song.durationMs,
            offsetMs = offsetMs,
            currentPositionMs = { viewModel.currentPositionMs() },
            isPlaying = state.isPlaying,
            onSeek = onSeek,
            onTogglePlay = onTogglePlay,
            onOpenLyricCard = {
                showVideoSheet = false
                openCardSheet(false)
            },
            onDismiss = { showVideoSheet = false },
            shareText = if (videoWithLink) {
                com.aural.player.AuralLink.shareText(
                    effectiveSong ?: song, customMetadata[song.id]
                )
            } else null
        )
    }

    // (v1.0.7: el ecualizador ahora es pantalla propia, se abre con onOpenEqualizer)

    // v1.0.9: confirmación antes de borrar el archivo de la canción.
    if (showDeleteConfirm && song != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteConfirm = false; pendingDeleteId = null },
            title = { Text("Eliminar canción") },
            text = {
                Text("¿Eliminar \"${effectiveSong?.title ?: song.title}\"? Se borrará el archivo del dispositivo. Mantén pulsado Eliminar para confirmar.")
            },
            confirmButton = {
                HoldToConfirmButton(label = "Eliminar", onConfirm = {
                    showDeleteConfirm = false
                    val id = pendingDeleteId
                    if (id != null) {
                        val request = viewModel.buildDeleteRequest(listOf(id))
                        if (request != null) {
                            deleteLauncher.launch(
                                androidx.activity.result.IntentSenderRequest.Builder(request.intentSender).build()
                            )
                        } else {
                            // API <30: el borrado directo ya se hizo en el ViewModel.
                            android.widget.Toast.makeText(context, "Canción eliminada", android.widget.Toast.LENGTH_SHORT).show()
                            pendingDeleteId = null
                        }
                    }
                })
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDeleteConfirm = false; pendingDeleteId = null }) { Text("Cancelar") }
            }
        )
    }

    // Diálogo: editar metadatos
    if (showEditMetadata && song != null) {
        val meta = customMetadata[song.id]
        EditMetadataDialog(
            initialTitle = meta?.first ?: song.title,
            initialArtist = meta?.second ?: song.artist,
            initialAlbum = meta?.third ?: song.album,
            onSave = { title, artist, album ->
                // v1.2.0: escribir los tags en el archivo; si falta el
                // permiso, el sistema pide confirmación (un toque).
                showEditMetadata = false
                scope.launch {
                    val request = viewModel.saveMetadataToFile(song, title, artist, album)
                    if (request != null) {
                        writeLauncher.launch(
                            androidx.activity.result.IntentSenderRequest.Builder(request.intentSender).build()
                        )
                    }
                }
            },
            onDismiss = { showEditMetadata = false }
        )
    }

    // Recorte de la foto de galería elegida para la canción.
    val cropUri = pendingCropUri
    val cropSongId = pendingCropSongId
    if (cropUri != null && cropSongId != null) {
        CropImageDialog(
            imageUri = cropUri,
            onDismiss = {
                pendingCropUri = null
                pendingCropSongId = null
            },
            onConfirm = { cropped ->
                pendingCropUri = null
                pendingCropSongId = null
                viewModel.setCustomCoverFromBitmap(cropSongId, cropped)
            }
        )
    }

    // Diálogo: cambiar portada
    if (showCoverPicker && effectiveSong != null) {
        CoverPickerDialog(
            artist = effectiveSong.artist,
            title = effectiveSong.title,
            hasCustomCover = customCovers.containsKey(effectiveSong.id),
            onSelect = { coverUrl ->
                viewModel.setCustomCover(effectiveSong.id, coverUrl)
                showCoverPicker = false
            },
            onPickFromGallery = {
                galleryLauncher.launch("image/*")
            },
            onRemove = {
                viewModel.setCustomCover(effectiveSong.id, "")
                showCoverPicker = false
            },
            onDismiss = { showCoverPicker = false }
        )
    }

    // Diálogo: elegir playlist. Tamaño fijo por proporciones de
    // pantalla (mitad del alto): no crece ni encoge con el contenido,
    // la lista de playlists hace scroll dentro.
    if (showPlaylists && song != null) {
        val dialogHeight =
            (LocalConfiguration.current.screenHeightDp * 0.5f).dp
        AlertDialog(
            onDismissRequest = { showPlaylists = false },
            title = { Text("Agregar a playlist") },
            text = {
                Column(Modifier.fillMaxWidth().height(dialogHeight)) {
                    TextButton(
                        onClick = { showNewPlaylist = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Rounded.PlaylistAdd, null,
                            Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Crear nueva lista",
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    HorizontalDivider()
                    LazyColumn(Modifier.weight(1f)) {
                        items(
                            playlists.distinctBy { it.id },
                            key = { it.id }
                        ) { pl ->
                            TextButton(
                                onClick = {
                                    viewModel.addToPlaylist(pl.id, song.id)
                                    showPlaylists = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    pl.name,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            HorizontalDivider()
                        }
                        if (playlists.isEmpty()) {
                            item {
                                Text(
                                    "No tienes playlists todavía. " +
                                        "Crea la primera arriba.",
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    modifier = Modifier
                                        .padding(vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPlaylists = false }) { Text("Cancelar") }
            }
        )
    }
    if (showNewPlaylist && song != null) {
        NewPlaylistDialog(
            onDismiss = { showNewPlaylist = false },
            onCreate = { name ->
                viewModel.createPlaylistAndAdd(name, song.id)
                showNewPlaylist = false
                showPlaylists = false
            }
        )
    }

    // Diálogo: temporizador
    if (showTimer) {
        AlertDialog(
            onDismissRequest = { showTimer = false },
            title = { Text("Temporizador de suspensión") },
            text = {
                NowPlayingCard {
                    listOf(15, 30, 60, 90).forEach { mins ->
                        TextButton(
                            onClick = {
                                viewModel.startSleepTimer(mins)
                                showTimer = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("$mins minutos", modifier = Modifier.fillMaxWidth())
                        }
                        HorizontalDivider()
                    }
                    // En sesión el temporizador es pausa local
                    // por minutos, nunca difundir; «al terminar
                    // la canción/lista» es de la cola local y
                    // en sala no sale.
                    if (!caps.inSession &&
                        !caps.isRadioStationSong
                    ) {
                    TextButton(
                        onClick = {
                            viewModel.setStopMode(com.aural.player.playback.StopMode.SONG)
                            showTimer = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Al terminar la canción", modifier = Modifier.fillMaxWidth())
                    }
                    HorizontalDivider()
                    TextButton(
                        onClick = {
                            viewModel.setStopMode(com.aural.player.playback.StopMode.QUEUE)
                            showTimer = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Al terminar la lista", modifier = Modifier.fillMaxWidth())
                    }
                    }
                    if (sleepMinutes != null || stopMode != null) {
                        HorizontalDivider()
                        TextButton(
                            onClick = {
                                viewModel.cancelSleepTimer()
                                showTimer = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancelar temporizador",
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTimer = false }) { Text("Cerrar") }
            }
        )
    }

    // Diálogo: velocidad
    if (showSpeed) {
        AlertDialog(
            onDismissRequest = { showSpeed = false },
            title = { Text("Velocidad de reproducción") },
            text = {
                NowPlayingCard {
                    listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
                        .forEachIndexed { index, speed ->
                            if (index > 0) HorizontalDivider()
                            TextButton(
                                onClick = {
                                    viewModel.playback.setPlaybackSpeed(speed)
                                    showSpeed = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val label = if (speed == 1f) "1x (Normal)" else "${speed}x"
                                Text(label, modifier = Modifier.fillMaxWidth())
                            }
                        }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSpeed = false }) { Text("Cerrar") }
            }
        )
    }

    // Diálogo unificado para agregar letra: en línea primero, local después.
    if (showLyricsPicker) {
        LyricsPickerDialog(
            initialTrack = effectiveSong?.title ?: "",
            initialArtist = effectiveSong?.artist ?: "",
            isSearching = isSearchingLyrics,
            errorMessage = lyricsSearchError,
            lrcFiles = lrcFiles,
            lrcLoading = lrcLoading,
            onDismiss = { showLyricsPicker = false },
            onSearch = { track, artist ->
                isSearchingLyrics = true
                lyricsSearchError = null
                scope.launch {
                    val found = song?.let {
                        viewModel.searchAndSaveLyrics(it.id, track, artist, it.durationMs)
                    } ?: false
                    isSearchingLyrics = false
                    if (found) {
                        // Búsqueda manual = la letra de Auto:
                        // si había una fuente concreta elegida
                        // (1.5.2), se vuelve a Auto para que se
                        // vea lo que se acaba de buscar.
                        viewModel.setLyricSource(
                            com.aural.player.data.LyricsSearch
                                .SOURCE_AUTO,
                            null
                        )
                        showLyricsPicker = false
                        onShowLyrics()
                    } else {
                        lyricsSearchError = "No se encontró la letra. Prueba con otro nombre."
                    }
                }
            },
            onSelectLrc = { lrcPath ->
                // .lrc local elegido a mano: manda él, así que
                // la fuente vuelve a Auto (1.5.2).
                viewModel.setLyricSource(
                    com.aural.player.data.LyricsSearch.SOURCE_AUTO,
                    null
                )
                song?.let { viewModel.setLrcForSong(it.id, lrcPath) }
                showLyricsPicker = false
            }
        )
    }
}

/**
 * Hoja única de compartir (v1.0.9): el menú del reproductor tiene una sola
 * opción "Compartir" y aquí salen las tres formas: archivo, Aural link y
 * Aural Card. El link y la card se pueden combinar: el link con su
 * interruptor abre la tarjeta (imagen + enlace en un solo envío), y la
 * tarjeta lleva su propio interruptor para añadir el link.
 */
@OptIn(ExperimentalMaterial3Api::class)
/** "Información de la canción": BPM + datos de archivo (formato,
 *  calidad, tamaño...). El BPM es el feedback visual de que la canción
 *  ya está analizada para la Mezcla DJ. */
@Composable
private fun SongInfoDialog(
    song: com.aural.player.data.Song,
    viewModel: com.aural.player.AuralViewModel,
    onDismiss: () -> Unit
) {
    val bpmMap by viewModel.bpmMap.collectAsStateWithLifecycle()
    val customMetadata by viewModel.customMetadata.collectAsStateWithLifecycle()
    val meta = customMetadata[song.id]
    val title = meta?.first?.ifBlank { song.title } ?: song.title
    val artist = meta?.second?.ifBlank { song.artist } ?: song.artist
    val album = meta?.third?.ifBlank { song.album } ?: song.album
    val bpm = bpmMap[song.id]
    var fileInfo by remember {
        mutableStateOf<com.aural.player.playback.AudioFileInfo?>(null)
    }
    var fileInfoLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(song.id) {
        fileInfo = viewModel.loadSongFileInfo(song)
        fileInfoLoaded = true
    }
    val formatText = fileInfo?.format ?: if (fileInfoLoaded) "—" else "…"
    val qualityText = fileInfo?.let { info ->
        val parts = ArrayList<String>()
        if (info.bitrateKbps > 0) parts += "${info.bitrateKbps} kbps"
        if (info.sampleRateHz > 0) parts += "${info.sampleRateHz} Hz"
        when (info.channels) {
            1 -> parts += "Mono"
            2 -> parts += "Estéreo"
            in 3..Int.MAX_VALUE -> parts += "${info.channels} canales"
        }
        parts.joinToString(" · ").ifBlank { "—" }
    } ?: if (fileInfoLoaded) "—" else "…"
    val sizeText = fileInfo?.let { formatFileSize(it.sizeBytes) }
        ?: if (fileInfoLoaded) "—" else "…"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Información de la canción") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SongInfoRow("Título", title)
                SongInfoRow("Artista", artist.ifBlank { "Artista desconocido" })
                SongInfoRow("Álbum", album.ifBlank { "—" })
                SongInfoRow("Duración", formatDuration(song.durationMs))
                // En online/radio no hay archivo: sin formato,
                // calidad, tamaño ni carpeta vacíos.
                if (!song.isOnline && !song.isRadioStation) {
                    SongInfoRow(
                        "Tempo",
                        if (bpm != null) {
                            "${bpm.toInt()} BPM"
                        } else {
                            "Sin analizar todavía"
                        }
                    )
                    SongInfoRow("Formato", formatText)
                    SongInfoRow("Calidad", qualityText)
                    SongInfoRow("Tamaño", sizeText)
                    SongInfoRow(
                        "Carpeta",
                        song.folderPath.ifBlank { "—" }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun SongInfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1.4f)
        )
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes < 0) return "—"
    if (bytes < 1024) return "$bytes B"
    if (bytes < 1024 * 1024) return "${bytes / 1024} KB"
    return "%.1f MB".format(bytes / 1_048_576.0)
}

@Composable
/** Tarjeta de la casa (patrón de Ajustes) para los sub-menús del Now Playing. */
private fun NowPlayingCard(
    cascadeIndex: Int = -1,
    content: @Composable () -> Unit
) {
    Column(
        Modifier
            .cascadeIn(cascadeIndex)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 16.dp)
    ) {
        content()
    }
}

@Composable
internal fun ShareSheet(
    title: String,
    artist: String,
    coverUri: String?,
    hasLrc: Boolean,
    onShareFile: () -> Unit,
    onShareLink: () -> Unit,
    onShareCard: (withLink: Boolean) -> Unit,
    onShareNowPlaying: (withLink: Boolean) -> Unit,
    onShareVideo: (withLink: Boolean) -> Unit = {},
    showNowPlayingDot: Boolean = false,
    showFile: Boolean = true,
    onDismiss: () -> Unit
) {
    var cardWithLink by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var nowPlayingWithLink by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var videoWithLink by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    AuralFixedSheet(
        onDismissRequest = onDismiss,
        heightFraction = 0.72f,
        minHeight = 420.dp,
        adaptiveHeight = true
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .padding(horizontal = 20.dp)
        ) {
            // Cabecera: portada + título + artista de la canción
            Row(verticalAlignment = Alignment.CenterVertically) {
                CoverArt(uri = coverUri, size = 56.dp, cornerRadius = 12.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            AuralMenuDivider(
                Modifier.padding(top = 6.dp, bottom = 2.dp)
            )
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
            // Cada acción de compartir en su propia tarjeta (la de
            // interruptor lleva su fila dentro de la misma tarjeta).
            // «Compartir archivo» solo con archivo local:
            // en online/Jam/radio quedan link, Card,
            // «escuchando ahora» y Aural Short.
            if (showFile) {
                NowPlayingCard(cascadeIndex = 0) {
                    ShareRow(
                        icon = Icons.Rounded.Audiotrack,
                        title = "Compartir archivo",
                        subtitle = "Envía el archivo de audio",
                        onClick = onShareFile
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            NowPlayingCard(cascadeIndex = 1) {
                ShareRow(
                    icon = Icons.Rounded.Link,
                    title = "Compartir Aural link",
                    subtitle = "Un enlace que abre la canción en AuralPlayer",
                    onClick = onShareLink
                )
            }
            Spacer(Modifier.height(12.dp))
            NowPlayingCard(cascadeIndex = 2) {
                ShareRow(
                    icon = Icons.Rounded.Image,
                    title = "Compartir Aural Card",
                    subtitle = if (hasLrc) "Una imagen con la letra y la marca Aural"
                    else "Añade una letra para crear la tarjeta",
                    enabled = hasLrc,
                    onClick = { onShareCard(cardWithLink) }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 40.dp, top = 2.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Con Aural link",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasLrc) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = cardWithLink,
                        onCheckedChange = { cardWithLink = it },
                        enabled = hasLrc
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            NowPlayingCard(cascadeIndex = 3) {
                ShareRow(
                    icon = Icons.Rounded.MusicNote,
                    title = "Compartir escuchando ahora",
                    subtitle = "Una imagen con la portada y la canción que suena",
                    showDot = showNowPlayingDot,
                    onClick = { onShareNowPlaying(nowPlayingWithLink) }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 40.dp, top = 2.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Con Aural link",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = nowPlayingWithLink,
                        onCheckedChange = { nowPlayingWithLink = it }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            NowPlayingCard(cascadeIndex = 4) {
                ShareRow(
                    icon = Icons.Rounded.Movie,
                    title = "Compartir Aural Short",
                    subtitle = if (hasLrc) {
                        "Un Aural Short con la letra iluminándose"
                    } else {
                        "Añade una letra para crear el Aural Short"
                    },
                    enabled = hasLrc,
                    onClick = { onShareVideo(videoWithLink) }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 40.dp, top = 2.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Con Aural link",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasLrc) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface
                                .copy(alpha = 0.4f)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = videoWithLink,
                        onCheckedChange = { videoWithLink = it },
                        enabled = hasLrc
                    )
                }
            }
            }
        }
    }
}

/** Una fila del panel de compartir: icono + título + subtítulo. */
@Composable
private fun ShareRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    showDot: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 12.dp)
            .alpha(if (enabled) 1f else 0.4f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showDot) {
            Spacer(Modifier.width(8.dp))
            FeatureDot()
        }
    }
}

/**
 * Diálogo unificado para agregar letra (v1.0.9): en el menú del reproductor
 * queda una sola opción "Agregar letra" y aquí salen las dos vías juntas:
 * primero buscar en línea y después elegir un .lrc del teléfono.
 */
@Composable
private fun LyricsPickerDialog(
    initialTrack: String,
    initialArtist: String,
    isSearching: Boolean,
    errorMessage: String?,
    lrcFiles: List<Pair<String, String>>,
    lrcLoading: Boolean,
    onDismiss: () -> Unit,
    onSearch: (track: String, artist: String) -> Unit,
    onSelectLrc: (String) -> Unit
) {
    var track by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(initialTrack) }
    var artist by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(initialArtist.takeUnless { it == "Artista misterioso" } ?: "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar letra") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
            ) {
                // 1) En línea
                Text(
                    text = "En línea",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = track,
                    onValueChange = { track = it },
                    label = { Text("Canción") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSearching
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artista") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSearching
                )
                Spacer(Modifier.height(8.dp))
                if (isSearching) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        AuralLoadingIndicator(modifier = Modifier.size(24.dp))
                    }
                } else {
                    Button(
                        onClick = { onSearch(track.trim(), artist.trim()) },
                        enabled = track.isNotBlank() && artist.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Buscar en línea")
                    }
                }
                errorMessage?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                // 2) En el teléfono
                Text(
                    text = "En el teléfono",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                if (lrcLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AuralLoadingIndicator()
                    }
                } else if (lrcFiles.isEmpty()) {
                    Text(
                        "No se encontraron archivos .lrc en el dispositivo. " +
                        "Coloca el archivo .lrc en tu carpeta de música.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        "${lrcFiles.size} archivos encontrados",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(lrcFiles) { (name, path) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectLrc(path) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSearching) { Text("Cancelar") }
        }
    )
}


/** Datos mínimos de cada página del carrusel de carátulas. */
private data class CoverItem(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: String?,
    val largeUri: String? = null,
    val entityKey: String? = null
)

/**
 * Capa del fundido visual: revela la portada entrante sobre la
 * anterior animando SOLO su alpha a ritmo de pantalla. Composable
 * pequeño y aislado: el Animatable se lee únicamente dentro de la
 * lambda de graphicsLayer, así cada frame redibuja la capa sin
 * recomponer el Now Playing. Arranca en el punto que le toca según
 * el reloj del fundido (abrir el Now Playing a mitad no reinicia) y
 * se congela/reanuda en pausa espejo de la rampa de audio.
 */
@Composable
private fun CrossfadeCoverOverlay(
    incoming: CoverItem,
    fadeState: com.aural.player.playback.CrossfadeVisualState,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val anim = remember(fadeState.fadeId) {
        val endMs = fadeState.pausedSinceElapsedMs
            ?: android.os.SystemClock.elapsedRealtime()
        val elapsedMs = (endMs - fadeState.startedAtElapsedMs -
            fadeState.pausedDurationMs).coerceAtLeast(0L)
        Animatable(
            (elapsedMs.toFloat() / fadeState.durationMs).coerceIn(0f, 1f)
        )
    }
    LaunchedEffect(fadeState.fadeId, fadeState.paused) {
        if (fadeState.paused) {
            anim.stop()
        } else {
            val remainingMs = ((1f - anim.value) * fadeState.durationMs)
                .toLong().coerceAtLeast(0L)
            if (remainingMs > 0L) {
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = remainingMs.toInt(),
                        easing = LinearEasing
                    )
                )
            }
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                // Misma curva de potencia igual que el volumen entrante.
                alpha = kotlin.math.sin(anim.value * kotlin.math.PI / 2)
                    .toFloat()
            }
    ) {
        com.aural.player.ui.components.CoverArt(
            uri = incoming.uri,
            largeUri = incoming.largeUri,
            entityKey = incoming.entityKey,
            preferLarge = true,
            size = size,
            cornerRadius = 16.dp,
            showBorder = false
        )
    }
}

/**
 * Carrusel de carátulas del Now Playing.
 *
 * En REPOSO muestra UNA portada centrada y limpia, idéntica al diseño
 * anterior (la transformación por distancia vale 0). Durante el ARRASTRE
 * cada portada se escala (mín 0.85) y atenúa (mín 0.4) según su distancia
 * al centro, y el glow del fondo funde entre el color dominante de la
 * actual y el de la portada entrante.
 *
 * Solo este composable se recompone durante el arrastre (lee el offset
 * del pager); el resto de la pantalla no se entera.
 */
// ---------------------------------------------------------------------------
// Glow de la carátula (código de Claude): halo de color difuminado hecho
// con capas concéntricas, sin blur ni shadow. Evita lo que hacía ver
// turbio al anterior: Modifier.shadow mezcla negro ambiental con el
// color; aquí todas las capas son del color del tema, sin negro.
// Va ANTES del clip: el glow se dibuja fuera de la carátula recortada y
// el centro queda tapado por la propia imagen. Extensión máxima 19dp
// (16 + 3 de offset) <= 20dp de margen de la página: el pager no lo
// puede recortar. Solo drawRoundRect: funciona desde API 26.
// ---------------------------------------------------------------------------
fun Modifier.artworkGlow(
    color: Color,
    cornerRadius: Dp = 16.dp,
    extent: Dp = 16.dp,
    yOffset: Dp = 3.dp,
    strength: Float = 0.45f, // opacidad acumulada junto al borde
    layers: Int = 14,
): Modifier = drawBehind {
    val ext = extent.toPx()
    val dy = yOffset.toPx()
    val r0 = cornerRadius.toPx()
    fun profile(x: Float) = strength * (1f - x).pow(1.5f) // caída suave hasta 0

    for (i in layers downTo 1) {
        val grow = ext * i / layers
        val alpha = (profile((i - 1f) / layers) - profile(i.toFloat() / layers)).coerceIn(0f, 1f)
        drawRoundRect(
            color = color.copy(alpha = alpha),
            topLeft = Offset(-grow, -grow + dy),
            size = Size(size.width + grow * 2f, size.height + grow * 2f),
            cornerRadius = CornerRadius(r0 + grow),
        )
    }
}

// ---------------------------------------------------------------------------
// Fondo mesh del Now Playing (adaptación del diseño de Claude): se extraen
// hasta 3 colores dominantes de la portada (sin Palette) y se dibujan como
// manchas radiales con deriva lenta. Sin blur por hardware: funciona desde
// API 26. Sin portada, o portada en blanco y negro, entran los colores
// del tema. Los colores se animan 700 ms al cambiar de canción.
// ---------------------------------------------------------------------------

/** Fuerza un color a vivo: saturación 0.55-0.95 y brillo 0.65-0.95. */
private fun vivid(rgb: Int): Color {
    val hsv = FloatArray(3).also { AColor.colorToHSV(rgb, it) }
    hsv[1] = hsv[1].coerceIn(0.55f, 0.95f)
    hsv[2] = hsv[2].coerceIn(0.65f, 0.95f)
    return Color(AColor.HSVToColor(hsv))
}

/** Hasta 3 colores dominantes con tonos distintos. Lista vacía si la portada es gris/sin color. */
private fun extractGlassColors(bitmap: Bitmap): List<Color> {
    val n = 32
    val px = IntArray(n * n)
    Bitmap.createScaledBitmap(bitmap, n, n, true).getPixels(px, 0, n, 0, 0, n, n)

    val w = FloatArray(12); val r = FloatArray(12); val g = FloatArray(12); val b = FloatArray(12)
    val hsv = FloatArray(3)
    for (p in px) {
        AColor.colorToHSV(p, hsv)
        if (hsv[1] < 0.25f || hsv[2] < 0.2f) continue // ignora grises y negros
        val k = (hsv[0] / 30f).toInt().coerceAtMost(11)
        val wt = hsv[1] * hsv[2]
        w[k] += wt; r[k] += AColor.red(p) * wt; g[k] += AColor.green(p) * wt; b[k] += AColor.blue(p) * wt
    }

    val chosen = mutableListOf<Int>()
    for (k in (0 until 12).filter { w[it] > 0.5f }.sortedByDescending { w[it] }) {
        val tooClose = chosen.any { val d = kotlin.math.abs(it - k); minOf(d, 12 - d) < 2 }
        if (!tooClose) chosen += k
        if (chosen.size == 3) break
    }
    return chosen.map { vivid(AColor.rgb((r[it] / w[it]).toInt(), (g[it] / w[it]).toInt(), (b[it] / w[it]).toInt())) }
}

/** Paleta del mesh: colores de la portada (si hay 2+) completados con el tema. */
@Composable
private fun rememberGlassPalette(artwork: Any?): List<Color> {
    val ctx = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var fromArt by remember(artwork) { mutableStateOf<List<Color>>(emptyList()) }

    LaunchedEffect(artwork) {
        fromArt = if (artwork == null) emptyList() else try {
            withContext(Dispatchers.Default) {
                val req = ImageRequest.Builder(ctx).data(artwork).size(64).allowHardware(false).build()
                val drawable = (Coil.imageLoader(ctx).execute(req) as? SuccessResult)?.drawable
                drawable?.let { d ->
                    val w = d.intrinsicWidth.takeIf { it > 0 } ?: 64
                    val h = d.intrinsicHeight.takeIf { it > 0 } ?: 64
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bmp)
                    d.setBounds(0, 0, w, h)
                    d.draw(canvas)
                    extractGlassColors(bmp)
                } ?: emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    val theme = listOf(scheme.primary, scheme.tertiary, scheme.secondary)
    val target = if (fromArt.size >= 2) (fromArt + theme).take(3) else theme

    return target.map { animateColorAsState(it, tween(700), label = "glassColor").value }
}

/**
 * Fondo ambiental del Now Playing: mesh gradient con los colores de la
 * portada (o del tema) + velo del fondo del tema + grano anti-bandas.
 * Sin blur por hardware: igual en todos los dispositivos desde API 26.
 * La paleta viene de fuera (la calcula el Now Playing): el glow de la
 * portada usa estos mismos colores.
 */
@Composable
private fun NowPlayingAmbientBackground(
    palette: List<Color>,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    // luminance() de Compose no existe en esta versión: se usa el de Android.
    val isDark = android.graphics.Color.luminance(scheme.background.toArgb()) < 0.5f
    val blobAlpha = if (isDark) 0.85f else 0.65f
    // La fase avanza en pasos de 100 ms en vez de cada frame: el mesh
    // se mueve tan lento (ciclo de 28 s) que el paso no se nota, y el
    // redibujado pasa de 60 a 10 veces por segundo (batería/GPU).
    var phase by remember { mutableStateOf(0f) }
    // En pausa el mesh se congela: la fase solo avanza
    // mientras suena (mismo ciclo de 28 s y pasos de 100 ms).
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(100)
            phase = (phase + (2 * Math.PI / 280).toFloat()) % (2 * Math.PI).toFloat()
        }
    }
    // Grano aleatorio 128x128 (semilla fija), en mosaico al 3%: más
    // suave que antes, suficiente para romper las bandas del degradado.
    val noiseBitmap = remember {
        val bmp = android.graphics.Bitmap.createBitmap(
            128, 128, android.graphics.Bitmap.Config.ARGB_8888
        )
        val rnd = kotlin.random.Random(42)
        for (y in 0 until 128) {
            for (x in 0 until 128) {
                val g = rnd.nextInt(256)
                bmp.setPixel(x, y, android.graphics.Color.argb(255, g, g, g))
            }
        }
        bmp.asImageBitmap()
    }
    val noisePaint = remember(noiseBitmap) {
        Paint().apply {
            shader = ImageShader(noiseBitmap, TileMode.Repeated, TileMode.Repeated)
            alpha = 0.03f
        }
    }
    Box(modifier) {
        // Base opaca: el fondo del tema.
        Box(
            Modifier
                .fillMaxSize()
                .background(scheme.background)
        )
        // Mesh: 4 manchas de la paleta con deriva lenta. La fase solo
        // se lee en la fase de dibujo: no hay recomposición.
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val d = size.minDimension * 0.06f
                    // (x, y, radio, índice de color, desfase)
                    val blobs = listOf(
                        floatArrayOf(0.25f, 0.20f, 0.75f, 0f, 0f),
                        floatArrayOf(0.90f, 0.45f, 0.70f, 2f, 1.7f),
                        floatArrayOf(0.20f, 0.80f, 0.70f, 1f, 3.1f),
                        floatArrayOf(0.85f, 0.95f, 0.60f, 0f, 4.4f),
                    )
                    blobs.forEach { (x, y, rad, ci, off) ->
                        val c = palette[ci.toInt()]
                        val center = Offset(
                            size.width * x + kotlin.math.sin(phase + off) * d,
                            size.height * y + kotlin.math.cos(phase + off) * d,
                        )
                        drawRect(
                            Brush.radialGradient(
                                listOf(
                                    c.copy(alpha = blobAlpha),
                                    c.copy(alpha = blobAlpha * 0.35f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.maxDimension * rad,
                            )
                        )
                    }
                }
        )
        // Velo suave del tema: protege la legibilidad del texto sin
        // apagar el mesh (más opaco arriba y abajo, ligero en el centro).
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            scheme.background.copy(alpha = 0.55f),
                            scheme.background.copy(alpha = 0.30f),
                            scheme.background.copy(alpha = 0.55f)
                        )
                    )
                )
        )
        // Grano sutil sobre el ambiente (debajo del contenido).
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawContext.canvas.drawRect(
                        0f, 0f, size.width, size.height, noisePaint
                    )
                }
        )
    }
}

@Composable
private fun CoverCarousel(
    coverPagerState: PagerState,
    coverItems: List<CoverItem?>,
    glowColor: Color,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier
            .padding(top = 8.dp)
    ) {
        val pageWidth = maxWidth
        // El fondo ambiental ya vive en la raíz del Now Playing (mesh
        // con los colores de la portada): aquí solo queda el carrusel
        // con su glow.
        // Margen lateral de la portada.
        val coverSideMargin = 20.dp
        HorizontalPager(
            state = coverPagerState,
            // Vecinas compuestas y decodificadas en reposo: sin esto la
            // vecina se compone recién al empezar el slide y al
            // asentarse se ve el placeholder unos ms (también offline).
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            // Transform por distancia al centro (patrón oficial de carrusel
            // con Pager): en reposo d=0 → escala 1 y alpha 1, idéntico al
            // diseño anterior.
            val d = abs((coverPagerState.currentPage - page) + coverPagerState.currentPageOffsetFraction)
                .coerceIn(0f, 1f)
            val item = coverItems.getOrNull(page)
            // La página ocupa todo el ancho; la portada va centrada.
            // El resplandor se dibuja A MANO detrás de la tarjeta y vive
            // DENTRO de la página: nada lo puede recortar jamás (la sombra
            // del sistema se salía de los bordes y el pager la cortaba).
            // Al estar dentro del graphicsLayer, escala y se atenúa junto
            // con la portada durante el arrastre.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pageWidth)
                    .graphicsLayer {
                        val s = 1f - 0.15f * d
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.6f * d
                    },
                contentAlignment = Alignment.Center
            ) {
                // Glow con el color dominante de la portada (el mismo
                // del mesh): nunca desentona con el fondo. Más sutil y
                // más pequeño (10dp, 0.30): se nota sin imponerse. El
                // pager no lo recorta porque cabe en el margen de 20dp.
                com.aural.player.ui.components.CoverArt(
                    uri = item?.uri,
                    largeUri = item?.largeUri,
                    entityKey = item?.entityKey,
                    // Solo la portada que suena pide la grande;
                    // las vecinas del carrusel no descargan de más.
                    preferLarge = d < 0.5f,
                    size = pageWidth - coverSideMargin * 2,
                    cornerRadius = 16.dp,
                    showBorder = false,
                    modifier = Modifier.artworkGlow(
                        color = glowColor,
                        cornerRadius = 16.dp,
                        extent = 10.dp,
                        strength = 0.30f
                    )
                )
            }
        }
    }
}

/**
 * Título + artista del Now Playing con comportamiento de carrusel: en
 * reposo muestra la canción en reproducción; durante el arrastre se
 * desvanece (alpha = 1 - progreso) y el texto cambia a la canción de la
 * página más cercana al centro (cruza al 50%).
 *
 * Solo este composable se recompone durante el arrastre. La letra
 * sincronizada sigue atada a la canción real en reproducción.
 */
@Composable
private fun CarouselTitleText(
    coverPagerState: PagerState,
    coverItems: List<CoverItem?>,
    coverCenterPage: Int,
    customMetadata: Map<Long, Triple<String, String, String>>,
    fallbackTitle: String,
    fallbackArtist: String,
    modifier: Modifier = Modifier
) {
    val offsetFraction = coverPagerState.currentPageOffsetFraction
    // Página más cercana al centro: el texto cambia al cruzar el 50%.
    var nearestPage = coverCenterPage
    var nearestD = Float.MAX_VALUE
    for (p in coverItems.indices) {
        val d = abs((coverPagerState.currentPage - p) + offsetFraction)
        if (d < nearestD) {
            nearestD = d
            nearestPage = p
        }
    }
    val item = coverItems.getOrNull(nearestPage)
    val title = item?.let { customMetadata[it.id]?.first?.ifBlank { it.title } ?: it.title }
        ?: fallbackTitle
    val artist = item?.let {
        customMetadata[it.id]?.second?.ifBlank { it.artist.ifBlank { "Artista desconocido" } }
            ?: it.artist.ifBlank { "Artista desconocido" }
    } ?: fallbackArtist
    Column(modifier.alpha(1f - abs(offsetFraction).coerceIn(0f, 1f))) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.basicMarquee(
                iterations = Int.MAX_VALUE,
                repeatDelayMillis = 2000
            )
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = artist,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Línea de particulares de una descarga activa para la
 *  fila de tiempos: tamaño y porcentaje. */
private fun downloadDetailLine(
    detail: com.aural.player.data.ActiveDownload
): String {
    fun fmt(bytes: Long): String = when {
        bytes >= 1024L * 1024L ->
            String.format(java.util.Locale.US, "%.1f MB", bytes / 1048576.0)
        bytes >= 1024L ->
            String.format(java.util.Locale.US, "%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
    return if (detail.totalBytes > 0L) {
        "${fmt(detail.downloadedBytes)}/${fmt(detail.totalBytes)} · ${detail.percent}%"
    } else {
        "Descargando ${detail.percent}%"
    }
}

/** Último modo portada/letra del Now Playing en este
 *  proceso: reabrirlo entra directo en ese modo, sin
 *  pintar la portada y cambiar junto con la apertura. */
private var lastNpLyricsMode: Boolean? = null

/** Acciones de la letra (traducción activa/disponible y
 *  ajuste) y micrófono de la última canción vista en este
 *  proceso: reabrir el Now Playing en modo letra muestra los
 *  iconos ya en su estado final, sin repetir su aparición. */
private var lastLyricActionsSongId: Long? = null
private var lastLyricActions: Triple<Boolean, Boolean, Boolean>? =
    null
private var lastLyricWordSyncedSongId: Long? = null
private var lastLyricWordSynced: Boolean = false
private var lastLyricApproxGlowSongId: Long? = null
private var lastLyricApproxGlow: Boolean = false

/** Compartir (junto al corazón) + favorito: la misma pareja
 *  en modo portada y en la cabecera del modo letra. */
@Composable
private fun ShareFavoriteButtons(
    isFavorite: Boolean,
    isDoomsday: Boolean = false,
    onShare: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    IconButton(onClick = onShare) {
        Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = "Compartir",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            // Un tilín más pequeño que el corazón para verse
            // proporcional (el área táctil no cambia).
            modifier = Modifier.size(28.dp)
        )
    }
    IconButton(onClick = onToggleFavorite) {
        AnimatedContent(
            targetState = isFavorite,
            transitionSpec = {
                (fadeIn(tween(160)) + scaleIn(
                    initialScale = 0.6f, animationSpec = tween(160)
                )) togetherWith
                    (fadeOut(tween(120)) + scaleOut(
                        targetScale = 0.6f, animationSpec = tween(120)
                    ))
            },
            label = "favorito"
        ) { fav ->
            // Solo en Doomsday: favorito es la estrella del
            // escudo con giro corto; desmarcar vuelve al
            // corazón. Otros temas intactos.
            val starSpin by animateFloatAsState(
                targetValue = if (fav && isDoomsday) 360f else 0f,
                animationSpec = tween(450),
                label = "estrellaCap"
            )
            if (isDoomsday) {
                Icon(
                    imageVector = if (fav) {
                        Icons.Rounded.Star
                    } else {
                        Icons.Rounded.FavoriteBorder
                    },
                    contentDescription = "Favorito",
                    tint = if (fav) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(30.dp)
                        .graphicsLayer { rotationZ = starSpin }
                )
            } else {
                // Corazón líquido: se llena con ola al
                // marcar y se vacía al quitar.
                LiquidHeart(
                    isFavorite = fav,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}
