// Vista de letras sincronizadas (.lrc)
package com.aural.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.aural.player.data.LrcLine
import com.aural.player.data.LrcParser
import com.aural.player.shared.AuralLoadingIndicator
import com.aural.player.shared.LyricsTranslationError
import com.aural.player.shared.LyricsTranslationResult
import com.aural.player.shared.OnlineLyricsTranslator
import com.aural.player.data.MeaningClient
import com.aural.player.data.MeaningResult
import com.aural.player.data.MeaningContent
import com.aural.player.data.MeaningStage
import com.aural.player.data.MeaningWebPlan
import com.aural.player.ui.components.MeaningMetadataNote
import com.aural.player.ui.components.MeaningWebSurface
import com.aural.player.AuralLink
import com.aural.player.ui.components.CoverArt
import com.aural.player.ui.components.FeatureDot
import com.aural.player.ui.components.formatDuration
import com.aural.player.data.SettingsStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider

@Composable
fun LyricsScreen(
    lrcPath: String,
    // Versión de la letra: sube cuando el .lrc se reescribe
    // en la misma ruta; con la ruta forma la clave de
    // refresco en vivo (sin remontar la vista).
    lyricVersion: Int = 0,
    title: String,
    artist: String,
    coverUri: String?,
    currentPositionMs: () -> Long,
    onBack: () -> Unit,
    showTranslateDot: Boolean = false,
    onTranslateInteracted: () -> Unit = {},
    lyricOffsetMs: Int = 0,
    onLyricOffsetChange: (Int) -> Unit = {},
    lyricGlowEnabled: Boolean = true,
    onToggleLyricGlow: () -> Unit = {},
    // Destello aproximado sobre letra por línea (1.6.0,
    // encendido por defecto): solo rellena cuando no hay
    // palabra por palabra real guardada.
    lyricApproxGlowEnabled: Boolean = true,
    onToggleLyricApproxGlow: () -> Unit = {},
    // Para el Aural Short (fase 3): audio de la canción actual.
    audioUri: String? = null,
    isOnlineStream: Boolean = false,
    durationMs: Long = 0L,
    isPlaying: Boolean = false,
    onSeek: (Long) -> Unit = {},
    onTogglePlay: () -> Unit = {},
    // Énfasis de la letra por contraste con el mesh (lo
    // calcula el Now Playing con su paleta); sin él, primary.
    lyricAccentColor: Color? = null,
    // Controles de reproducción de abajo (como el Now Playing).
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    // 0 sin repetir, 1 repetir todo, 2 repetir una, 3 aleatorio.
    repeatModeKey: Int = 0,
    onOpenQueue: () -> Unit = {},
    // Integrada en el Now Playing: sin cabecera ni barra
    // propia (la cabecera miniatura+título y los controles
    // son los del Now Playing); traducción, ajuste y tamaño
    // se piden desde fuera con contadores que se incrementan.
    embedded: Boolean = false,
    translateRequest: Int = 0,
    tuneRequest: Int = 0,
    fontSizeRequest: Int = 0,
    // Significado (Letras.com): en el Now Playing el
    // estado lo manda fuera para que su botón viva junto
    // a traducción y atrás vuelva primero a la letra; en
    // standalone lo lleva esta pantalla.
    meaningOpen: Boolean? = null,
    onMeaningOpenChange: (Boolean) -> Unit = {},
    onMeaningChanged: (Boolean, Boolean) -> Unit =
        { _, _ -> },
    // Traducción automática (Ajustes → Letras, apagada por
    // defecto): al abrir la letra, muestra la traducción
    // guardada o traduce con conexión, sin ruido si no hay.
    autoTranslate: Boolean = false,
    // (puede traducir, traducción visible, traduciendo,
    // puede ajustar sincronía)
    onActionsChanged: (Boolean, Boolean, Boolean, Boolean) -> Unit =
        { _, _, _, _ -> },
    // Letra palabra por palabra (karaoke disponible): el Now
    // Playing pone el micrófono indicador junto a los iconos
    // de la letra. Solo indicador, sin acción.
    onWordSyncedChanged: (Boolean) -> Unit = {},
    // Destello aproximado en pantalla (1.6.0): el Now
    // Playing pone la tilde junto al micrófono atenuado y
    // la burbuja de primera vez. Nunca ilumina el
    // micrófono: no es sincronía real.
    onApproxGlowChanged: (Boolean) -> Unit = {},
    // Destello congelado mientras dura la transición
    // portada<->letra del Now Playing (fluidez).
    glowFrozen: Boolean = false,
    // Pre-montada oculta en el Now Playing (modo portada):
    // sin ticker, auto-scroll ni atrás; el parseo sí corre
    // una vez por canción, para que al entrar en la letra
    // no se monte nada.
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    // Caché en memoria de la última letra parseada: al entrar
    // en la vista de letra no se paga leer+parsear el .lrc
    // durante la animación (montaje en frío = tirones). La
    // clave lleva fecha y tamaño: si el archivo cambia, se
    // vuelve a leer.
    val cacheKey = remember(lrcPath, lyricVersion) {
        val f = File(lrcPath)
        "$lrcPath|$lyricVersion|${f.lastModified()}|${f.length()}"
    }
    var lines by remember {
        mutableStateOf(
            if (LyricsParseCache.key == cacheKey) {
                LyricsParseCache.lines
            } else {
                emptyList()
            }
        )
    }
    var loading by remember { mutableStateOf(lines.isEmpty()) }
    // Estado guardable: al cerrar y reabrir la letra, la lista vuelve a
    // la posición donde la dejó el usuario.
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    // Si había una posición restaurada, el primer auto-scroll no debe
    // pisarla (los siguientes sí siguen a la canción como siempre)
    var skipFirstAutoScroll by remember {
        mutableStateOf(listState.firstVisibleItemIndex > 0)
    }
    var internalMeaningOpen by remember(title, artist) {
        mutableStateOf(false)
    }
    val meaningVisible = meaningOpen ?: internalMeaningOpen
    fun setMeaningVisible(open: Boolean) {
        if (meaningOpen == null) internalMeaningOpen = open
        onMeaningOpenChange(open)
    }
    // Atrás del sistema (botón/gesto): si el significado
    // está abierto vuelve a la letra; si no, al Now
    // Playing, igual que la flecha de la cabecera.
    BackHandler(enabled = active) {
        if (meaningVisible) setMeaningVisible(false)
        else onBack()
    }

    // Offset en vista previa mientras se arrastra el
    // deslizador: estado local, sin escribir en disco por
    // tick. Se resetea al cambiar de letra/canción.
    var previewOffsetMs by remember(lrcPath, lyricVersion) {
        mutableStateOf<Int?>(null)
    }
    val effectiveOffsetMs = previewOffsetMs ?: lyricOffsetMs
    var showCardSheet by remember { mutableStateOf(false) }
    var showShareMenu by remember { mutableStateOf(false) }
    var showVideoSheet by remember { mutableStateOf(false) }
    var showOffsetDialog by remember { mutableStateOf(false) }
    var showFontSizeDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Tamaño de letra (botón AA), recordado entre usos.
    val settingsStore = remember(context) { SettingsStore(context) }
    val lyricFontSizeSp by settingsStore.lyricFontSizeSp
        .collectAsStateWithLifecycle(initialValue = 22)

    // --- Significado de Letras.com: solo se busca al
    // tocar su botón. Nada se precarga al abrir la letra,
    // y al cambiar de canción el estado nace vacío para
    // no enseñar el significado anterior.
    var meaningResult by remember(title, artist) {
        mutableStateOf<MeaningResult?>(null)
    }
    var meaningLoading by remember(title, artist) {
        mutableStateOf(false)
    }
    var meaningJob by remember(title, artist) {
        mutableStateOf<Job?>(null)
    }
    var meaningGeneration by remember(title, artist) {
        mutableIntStateOf(0)
    }
    var meaningWebPlan by remember(title, artist) {
        mutableStateOf<MeaningWebPlan?>(null)
    }
    fun loadMeaning(forceRefresh: Boolean = false) {
        if (meaningWebPlan != null) return
        if (meaningLoading && meaningJob != null) return
        val generation = ++meaningGeneration
        meaningLoading = true
        if (forceRefresh) meaningResult = null
        meaningJob = scope.launch {
            try {
                // Caché primero: positivo de cualquier edad
                // y negativo confirmado de 24 h no gastan
                // red ni abren la página.
                val cached = MeaningClient.getCachedMeaning(
                    context = context,
                    artist = artist,
                    track = title,
                    forceRefresh = forceRefresh
                )
                if (generation != meaningGeneration) {
                    return@launch
                }
                if (cached != null) {
                    meaningResult = cached
                    meaningWebPlan = null
                    meaningLoading = false
                } else {
                    val plan = MeaningClient.webPlan(
                        artist,
                        title
                    )
                    if (plan == null) {
                        meaningResult =
                            MeaningResult.Unavailable
                        meaningLoading = false
                    } else {
                        // Sin caché: superficie visible de
                        // Letras.com en la zona de la letra.
                        // OkHttp ya recibió 403 en el
                        // teléfono; no se repite ese gasto.
                        meaningResult = null
                        meaningWebPlan = plan
                        meaningLoading = true
                    }
                }
            } catch (e: CancellationException) {
                // Cerrar la vista o cambiar de canción
                // cancela la lectura de caché: no se pinta
                // un resultado viejo.
            } finally {
                if (generation == meaningGeneration &&
                    meaningWebPlan == null
                ) {
                    meaningJob = null
                }
            }
        }
    }
    LaunchedEffect(meaningVisible, active, title, artist) {
        if (meaningVisible && active) {
            if (meaningResult == null &&
                meaningWebPlan == null
            ) {
                loadMeaning()
            }
        } else if (!meaningVisible) {
            // Cerrar destruye el WebView (sale de
            // composición) y cancela cualquier extracción.
            meaningGeneration++
            meaningJob?.cancel()
            meaningJob = null
            meaningWebPlan = null
            meaningLoading = false
        }
    }
    val latestOnMeaningChanged by rememberUpdatedState(
        onMeaningChanged
    )
    LaunchedEffect(meaningVisible, meaningLoading) {
        latestOnMeaningChanged(meaningVisible, meaningLoading)
    }

    // --- Traducción al español en línea (shared, con caché:
    // cada canción se traduce una sola vez y después va sin
    // internet). Sin modelos que descargar.
    var detectedLang by remember(title, artist) {
        mutableStateOf<String?>(null)
    }
    var translatedLines by remember(title, artist) { mutableStateOf<List<String>?>(null) }
    // De qué letra exacta es la traducción guardada en
    // pantalla: si la letra cambia, no se sirve la vieja.
    var translatedFor by remember(title, artist) { mutableStateOf<String?>(null) }
    var showTranslation by remember(title, artist) { mutableStateOf(false) }
    var translating by remember(title, artist) { mutableStateOf(false) }
    var translateError by remember(title, artist) { mutableStateOf<String?>(null) }
    var translateInfo by remember(title, artist) { mutableStateOf<String?>(null) }
    val translationSongKey = "$lrcPath|$title|$artist"
    val translationCacheDir =
        remember(context) { context.filesDir.absolutePath + "/translations-online" }

    // Zona del desvanecido de las líneas arriba y abajo
    // (112dp): el verso se funde en el mesh en vez de
    // cortarse contra el borde de la lista.
    val fadePx = with(LocalDensity.current) { 112.dp.toPx() }

    // Cargar y parsear el .lrc (y recargar en vivo si se
    // reescribe en la misma ruta: cambia lyricVersion).
    LaunchedEffect(lrcPath, lyricVersion) {
        if (LyricsParseCache.key == cacheKey &&
            LyricsParseCache.lines.isNotEmpty()
        ) {
            lines = LyricsParseCache.lines
            loading = false
            return@LaunchedEffect
        }
        // En un refresco en vivo la letra vieja se queda
        // visible hasta que llega la nueva, sin parpadeo.
        loading = lines.isEmpty()
        lines = withContext(Dispatchers.IO) {
            try {
                LrcParser.parse(File(lrcPath).readText())
            } catch (e: Exception) {
                emptyList<com.aural.player.data.LrcLine>()
            }
        }
        LyricsParseCache.key = cacheKey
        LyricsParseCache.lines = lines
        loading = false
    }

    // Traducción ya guardada de esta canción (memoria o
    // disco, sin red): si existe, el botón solo alterna las
    // sub-líneas, también sin conexión; si ya se sabe que
    // está en español, el botón ni aparece.
    LaunchedEffect(lines) {
        if (lines.isEmpty()) return@LaunchedEffect
        val currentKey = translationSongKey + "|" +
            lines.map { it.text }.hashCode()
        if (translatedLines != null && translatedFor != currentKey) {
            translatedLines = null
            translatedFor = null
            showTranslation = false
        }
        if (translatedLines != null) return@LaunchedEffect
        val cached = OnlineLyricsTranslator.cached(
            translationSongKey, lines.map { it.text },
            translationCacheDir
        ) ?: return@LaunchedEffect
        detectedLang = cached.detectedLanguage
        if (cached.detectedLanguage != "es") {
            translatedLines = cached.lines
            translatedFor = currentKey
        }
    }

    // Traducción automática (Ajustes → Letras): con la
    // traducción ya guardada, se muestra sola al abrir la
    // letra; si no hay guardada y hay conexión, se traduce
    // una sola vez por canción, en silencio si falla o si
    // resulta estar en español. El botón manual sigue igual.
    var autoTranslateAttempted by remember(title, artist) {
        mutableStateOf(false)
    }
    LaunchedEffect(autoTranslate, translatedLines, detectedLang) {
        if (autoTranslate && translatedLines != null &&
            detectedLang != "es"
        ) {
            showTranslation = true
        }
    }

    fun startTranslation(auto: Boolean = false) {
        if (translating || lines.isEmpty()) return
        translateError = null
        translateInfo = null
        translating = true
        val originals = lines.map { it.text }
        scope.launch {
            try {
                when (val result = OnlineLyricsTranslator.translate(
                    translationSongKey, originals,
                    translationCacheDir
                )) {
                    is LyricsTranslationResult.Success -> {
                        detectedLang =
                            result.translation.detectedLanguage
                        if (result.translation.detectedLanguage == "es") {
                            // En automático no se avisa: la letra
                            // ya está en español, no hay nada que
                            // mostrar y el aviso sería ruido.
                            if (!auto) {
                                translateInfo =
                                    "La letra ya está en español."
                            }
                        } else {
                            translatedLines = result.translation.lines
                            translatedFor = translationSongKey + "|" +
                                originals.hashCode()
                            showTranslation = true
                        }
                    }
                    is LyricsTranslationResult.Failure -> {
                        // En automático el fallo es silencioso:
                        // sin conexión no hay traducción que
                        // mostrar; el botón manual sigue ahí con
                        // su aviso honesto de siempre.
                        if (!auto) {
                            translateError = when (result.error) {
                                LyricsTranslationError.NO_CONNECTION ->
                                    "Sin conexión para traducir"
                                LyricsTranslationError.FAILED ->
                                    "No se pudo traducir. Inténtalo de nuevo."
                            }
                        }
                    }
                }
            } finally {
                translating = false
            }
        }
    }

    // Si no hay traducción guardada y hay conexión, la
    // automática traduce una sola vez por canción al abrir
    // la letra (el efecto de arriba muestra la guardada).
    LaunchedEffect(autoTranslate, lines) {
        if (!autoTranslate || lines.isEmpty() || autoTranslateAttempted) {
            return@LaunchedEffect
        }
        if (translatedLines != null || detectedLang == "es") {
            return@LaunchedEffect
        }
        autoTranslateAttempted = true
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? android.net.ConnectivityManager ?: return@LaunchedEffect
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            ?: return@LaunchedEffect
        val online = caps.hasCapability(
            android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
        )
        if (online) startTranslation(auto = true)
    }

    // Actualizar la línea activa según la posición (tiempo real).
    // El ticker de 100 ms y el cálculo viven en LyricsActiveLineTracker
    // (abajo): el contador ya no es estado de toda la pantalla, así que
    // la pantalla no recompone 10 veces por segundo — solo se actualiza
    // la línea activa cuando cambia de verdad. Con el ticker de 500 ms
    // la línea iba hasta medio segundo por detrás del audio.
    var activeIndex by remember { mutableStateOf(-1) }
    LyricsActiveLineTracker(lines = lines, currentPositionMs = currentPositionMs, offsetMs = effectiveOffsetMs, active = active) { index ->
        if (index != activeIndex) activeIndex = index
    }
    // La línea que se muestra es siempre la original; la
    // traducción va como sub-línea pequeña debajo de cada
    // verso (y el destello sigue sobre la original).
    val synced = remember(lines) { LrcParser.isSynced(lines) }
    // Destello aproximado (1.6.0): con el interruptor
    // encendido, letra sincronizada por línea y sin palabra
    // por palabra real guardada, cada verso reparte su
    // tiempo entre sus palabras. Si la real existe manda
    // ella y la interpolación ni se calcula. El Aural Short
    // sigue leyendo las líneas originales (solo real).
    val realWordSynced = remember(lines) {
        LrcParser.isWordSynced(lines)
    }
    val approxGlowActive = lyricApproxGlowEnabled &&
        lyricGlowEnabled && synced && !realWordSynced &&
        lines.isNotEmpty()
    val displayLines = remember(lines, approxGlowActive) {
        if (approxGlowActive) {
            LrcParser.interpolatedLines(lines)
        } else {
            lines
        }
    }
    fun onTranslateClick() {
        if (meaningVisible) setMeaningVisible(false)
        onTranslateInteracted()
        if (translatedLines != null) showTranslation = !showTranslation
        else startTranslation()
    }
    // Acciones pedidas desde el Now Playing integrado.
    val latestOnActionsChanged by rememberUpdatedState(onActionsChanged)
    // El idioma se sabe al traducir (viene en la respuesta)
    // o desde la caché: si ya consta español, no se ofrece.
    val canTranslate = lines.isNotEmpty() && detectedLang != "es"
    LaunchedEffect(
        canTranslate, showTranslation, translating, synced, lines
    ) {
        latestOnActionsChanged(
            canTranslate,
            showTranslation,
            translating,
            lines.isNotEmpty() && synced
        )
    }
    // Contadores de acción: solo actúan cuando el valor
    // CAMBIA respecto al último visto. La vista embebida se
    // desmonta al volver a la portada y se remonta al entrar
    // en la letra; sin esto, el LaunchedEffect de la primera
    // composición re-disparaba la última acción pedida
    // (p. ej. el diálogo de tamaño de letra en cada cambio
    // portada<->letra, bug reportado por Dahel).
    var lastTranslateRequest by remember {
        mutableIntStateOf(translateRequest)
    }
    var lastTuneRequest by remember {
        mutableIntStateOf(tuneRequest)
    }
    var lastFontSizeRequest by remember {
        mutableIntStateOf(fontSizeRequest)
    }
    LaunchedEffect(translateRequest) {
        if (translateRequest != lastTranslateRequest) {
            lastTranslateRequest = translateRequest
            onTranslateClick()
        }
    }
    LaunchedEffect(tuneRequest) {
        if (tuneRequest != lastTuneRequest) {
            lastTuneRequest = tuneRequest
            if (lines.isNotEmpty() && synced) {
                showOffsetDialog = true
            }
        }
    }
    LaunchedEffect(fontSizeRequest) {
        if (fontSizeRequest != lastFontSizeRequest) {
            lastFontSizeRequest = fontSizeRequest
            showFontSizeDialog = true
        }
    }
    val latestOnWordSyncedChanged by rememberUpdatedState(
        onWordSyncedChanged
    )
    LaunchedEffect(lines) {
        latestOnWordSyncedChanged(LrcParser.isWordSynced(lines))
    }
    val latestOnApproxGlowChanged by rememberUpdatedState(
        onApproxGlowChanged
    )
    LaunchedEffect(approxGlowActive) {
        latestOnApproxGlowChanged(approxGlowActive)
    }
    // Auto-scroll cuando cambia la línea activa. El primer
    // posicionamiento al montar es instantáneo: animarlo a
    // la vez que la transición portada->letra componía
    // versos nuevos en cada fotograma (tirones).
    var firstPositioned by remember(lrcPath) { mutableStateOf(false) }
    // Al quedar oculta pre-montada, la próxima entrada
    // posiciona instantánea otra vez: animar el scroll a
    // la vez que el fade componía versos por fotograma.
    LaunchedEffect(active) {
        if (!active) firstPositioned = false
    }
    // Centra el verso activo en el espacio de la letra
    // (el viewport de la lista, no el centro de la
    // pantalla: pedido de Dahel para que la sub-línea de
    // traducción se vea al correr las letras). El bloque
    // medido es el item entero, verso + traducción cuando
    // está visible, así el conjunto queda centrado.
    suspend fun centerVerse(index: Int, animate: Boolean) {
        val layoutInfo = listState.layoutInfo
        val viewportH = layoutInfo.viewportSize.height
        if (viewportH <= 0) {
            listState.scrollToItem(index)
            return
        }
        // Ojo con las coordenadas de layoutInfo: con
        // contentPadding, viewportStartOffset es negativo
        // (-padding) y el offset de cada item va en ese
        // sistema, no en píxeles desde el borde físico.
        // El centro del espacio de la letra es el punto
        // medio entre viewportStartOffset y
        // viewportEndOffset; usar viewportH / 2 dejaba el
        // verso medio viewport más abajo (pegado a la
        // fila de iconos, reporte de Dahel en #1924).
        val centerOffset = (layoutInfo.viewportStartOffset +
            layoutInfo.viewportEndOffset) / 2
        suspend fun scrollDeltaToCenter(): Boolean {
            val info = listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.index == index } ?: return false
            val delta = (info.offset + info.size / 2 -
                centerOffset).toFloat()
            if (kotlin.math.abs(delta) > 1f) {
                if (animate) listState.animateScrollBy(delta)
                else listState.scrollBy(delta)
            }
            return true
        }
        if (scrollDeltaToCenter()) return
        // Verso aún no medido (salto lejos o primer
        // posicionamiento): se acerca primero y, ya
        // medido, se corrige hasta el centro exacto.
        if (!animate) {
            listState.scrollToItem(index)
            withFrameNanos { }
            scrollDeltaToCenter()
        } else {
            val visible = listState.layoutInfo.visibleItemsInfo
            val estimated = if (visible.isEmpty()) 0
            else visible.sumOf { it.size } / visible.size
            // scrollOffset positivo desplaza el item hacia
            // arriba: su offset final es -scrollOffset, así
            // que para que su centro caiga en centerOffset
            // toca estimated / 2 - centerOffset.
            listState.animateScrollToItem(
                index, estimated / 2 - centerOffset
            )
            withFrameNanos { }
            scrollDeltaToCenter()
        }
    }
    LaunchedEffect(activeIndex, active, meaningVisible) {
        if (!active || meaningVisible) return@LaunchedEffect
        if (skipFirstAutoScroll) {
            skipFirstAutoScroll = false
            firstPositioned = true
            return@LaunchedEffect
        }
        if (activeIndex < 0) return@LaunchedEffect
        if (lines.isNotEmpty()) {
            try {
                centerVerse(activeIndex, animate = firstPositioned)
                firstPositioned = true
            } catch (e: Exception) { }
        }
    }
    // Al mostrar/ocultar la traducción cambia el alto de
    // cada bloque: se recentra contando la sub-línea.
    LaunchedEffect(showTranslation, meaningVisible) {
        if (!active || meaningVisible || !firstPositioned) {
            return@LaunchedEffect
        }
        if (activeIndex < 0 || lines.isEmpty()) {
            return@LaunchedEffect
        }
        try {
            centerVerse(activeIndex, animate = true)
        } catch (e: Exception) { }
    }
    // Igual al cambiar el tamaño de letra (aA), instantáneo
    // para seguir el ajuste sin pelear con una animación.
    LaunchedEffect(lyricFontSizeSp, meaningVisible) {
        if (!active || meaningVisible || !firstPositioned) {
            return@LaunchedEffect
        }
        if (activeIndex < 0 || lines.isEmpty()) {
            return@LaunchedEffect
        }
        try {
            centerVerse(activeIndex, animate = false)
        } catch (e: Exception) { }
    }

    // Sin fondo propio: el mesh vive detrás (en el overlay del Now
    // Playing) y el velo de la ventana da el contraste para leer.
    Column(
        modifier = modifier
            .fillMaxSize()
    ) {
        // Cabecera (con margen de la barra de estado para
        // que no quede pegada): portada + título + artista de la canción.
        // Integrada en el Now Playing no va: allí la cabecera es
        // la miniatura + título/artista del propio Now Playing.
        if (!embedded) Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (meaningVisible) setMeaningVisible(false)
                else onBack()
            }) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Volver",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            CoverArt(uri = coverUri, size = 64.dp, cornerRadius = 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (canTranslate) {
                Box {
                    IconButton(onClick = { onTranslateClick() }) {
                        if (translating) {
                            AuralLoadingIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                Icons.Filled.Translate,
                                contentDescription = if (showTranslation) "Ver letra original" else "Ver en español",
                                tint = if (showTranslation) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    if (showTranslateDot) {
                        FeatureDot(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = {
                    setMeaningVisible(!meaningVisible)
                },
                modifier = Modifier
                    .size(44.dp)
                    .then(
                        if (meaningVisible) {
                            Modifier.background(
                                MaterialTheme.colorScheme
                                    .primaryContainer,
                                CircleShape
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                if (meaningLoading && meaningVisible) {
                    AuralLoadingIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        Icons.Filled.AutoStories,
                        contentDescription = if (meaningVisible) {
                            "Volver a la letra"
                        } else {
                            "Ver significado de la canción"
                        },
                        tint = if (meaningVisible) {
                            MaterialTheme.colorScheme
                                .onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        }
                    )
                }
            }
            if (lines.isNotEmpty() && LrcParser.isSynced(lines)) {
                IconButton(onClick = { showOffsetDialog = true }) {
                    Icon(
                        Icons.Filled.Tune,
                        contentDescription = "Ajuste de letra",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            if (lines.isNotEmpty()) {
                IconButton(onClick = { showShareMenu = true }) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "Compartir letra",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }


        // Traduciendo en línea: texto en línea, sin diálogo
        // y sin bloquear la letra ni la reproducción.
        if (translating && !meaningVisible) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                AuralLoadingIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Traduciendo…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (translateInfo != null && !meaningVisible) {
            Text(
                translateInfo!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
        }

        if (translateError != null && !meaningVisible) {
            Text(
                translateError!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
        }

        when {
            meaningVisible -> {
                MeaningPanel(
                    result = meaningResult,
                    loading = meaningLoading,
                    title = title,
                    artist = artist,
                    lyricFontSizeSp = lyricFontSizeSp,
                    translationOn = showTranslation,
                    webPlan = meaningWebPlan,
                    active = active,
                    onWebFound = { content ->
                        meaningResult =
                            MeaningResult.Found(content)
                        meaningWebPlan = null
                        meaningLoading = false
                    },
                    onWebLoadingChanged = { loadingWeb ->
                        if (meaningWebPlan != null) {
                            meaningLoading = loadingWeb
                        }
                    },
                    onRetry = { loadMeaning(forceRefresh = true) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
            loading -> {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AuralLoadingIndicator()
                }
            }
            lines.isEmpty() -> {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No se pudo leer la letra",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            else -> {
                BoxWithConstraints(
                    Modifier.weight(1f).fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        // Medio viewport arriba y abajo: así
                        // también el primer y el último verso
                        // pueden quedar centrados en el
                        // espacio de la letra.
                        contentPadding = PaddingValues(
                            horizontal = 24.dp,
                            vertical = (maxHeight / 2)
                                .coerceAtLeast(32.dp)
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(displayLines) { index, line ->
                            val isActive = index == activeIndex
                            // Difuminado arriba y abajo: el verso
                            // se funde en el mesh al acercarse a
                            // cualquiera de los dos bordes de la
                            // lista, sin banda de sombra.
                            // El alpha se calcula en la lambda de
                            // graphicsLayer (fase de dibujo): leer
                            // layoutInfo en composición recomponía
                            // los versos visibles en cada scroll.
                            val fadeModifier = Modifier.graphicsLayer {
                                val layoutInfo = listState.layoutInfo
                                val info = layoutInfo
                                    .visibleItemsInfo
                                    .firstOrNull { it.index == index }
                                // Al cuadrado: el verso ya casi
                                // invisible cuando el borde lo
                                // corta (abajo se veía el corte
                                // contra la fila de iconos,
                                // reporte de Dahel) y opaco en
                                // cuanto entra del todo.
                                // Distancias a los bordes en las
                                // coordenadas de layoutInfo (con
                                // contentPadding el inicio es
                                // negativo): sin restar
                                // viewportStartOffset el verso
                                // centrado quedaría invisible.
                                val edge = if (info == null) 1f
                                else minOf(
                                    ((info.offset + info.size -
                                        layoutInfo
                                            .viewportStartOffset) /
                                        fadePx).coerceIn(0f, 1f),
                                    ((layoutInfo
                                        .viewportEndOffset -
                                        info.offset) /
                                        fadePx).coerceIn(0f, 1f)
                                )
                                alpha = edge * edge
                            }
                            // Destello palabra por palabra sobre la
                            // línea original activa; la traducción
                            // va debajo como sub-línea pequeña y
                            // no se anima.
                            val useGlow = isActive && lyricGlowEnabled &&
                                line.hasSyllables
                            val translationLine =
                                if (showTranslation) {
                                    translatedLines?.getOrNull(index)
                                        ?.takeIf {
                                            it.isNotBlank() &&
                                                it.trim() !=
                                                line.text.trim()
                                        }
                                } else {
                                    null
                                }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(fadeModifier)
                                    .clickable(enabled = synced) {
                                        onSeek(
                                            (line.timeMs -
                                                effectiveOffsetMs)
                                                .coerceAtLeast(0L)
                                        )
                                    },
                                horizontalAlignment =
                                    Alignment.CenterHorizontally
                            ) {
                            if (useGlow) {
                                LyricGlowLine(
                                    line = line,
                                    nextLineStartMs = lines
                                        .getOrNull(index + 1)?.timeMs,
                                    currentPositionMs = currentPositionMs,
                                    offsetMs = effectiveOffsetMs,
                                    sungColor = MaterialTheme.colorScheme.onSurface,
                                    dimColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    glowColor = lyricAccentColor
                                        ?: MaterialTheme.colorScheme.primary,
                                    fontSizeSp = lyricFontSizeSp.toFloat(),
                                    frozen = glowFrozen,
                                    isPlaying = isPlaying,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                // Vecinas solo atenuadas por color,
                                // sin desenfoque (decisión de Dahel).
                                Text(
                                    line.text,
                                    fontSize = if (isActive) {
                                        lyricFontSizeSp.sp
                                    } else {
                                        (lyricFontSizeSp - 5)
                                            .coerceAtLeast(13).sp
                                    },
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isActive) lyricAccentColor
                                        ?: MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                )
                            }
                            if (translationLine != null) {
                                Text(
                                    translationLine,
                                    fontSize = (lyricFontSizeSp - 8)
                                        .coerceAtLeast(12).sp,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant
                                        .copy(alpha = 0.75f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp)
                                )
                            }
                            }
                        }
                    }
                }
            }
        }

        // Controles abajo, como la referencia de Dahel: aA para
        // el tamaño de letra, progreso con tiempos y transporte.
        // Integrada no va: mandan los controles del Now Playing
        // (que no sacan de la vista de letra).
        if (!embedded) LyricsPlaybackBar(
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            isPlaying = isPlaying,
            repeatModeKey = repeatModeKey,
            onSeek = onSeek,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onPrevious = onPrevious,
            onCycleRepeat = onCycleRepeat,
            onOpenQueue = onOpenQueue,
            onFontSizeClick = { showFontSizeDialog = true }
        )
    }

    // Menú de compartir de la sección de letras: Aural Card o Aural Short,
    // dos tiles con icono uno al lado del otro.
    if (showShareMenu) {
        AlertDialog(
            onDismissRequest = { showShareMenu = false },
            title = { Text("Compartir letra") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShareLyricTile(
                        icon = Icons.Filled.Image,
                        label = "Aural Card",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showShareMenu = false
                            showCardSheet = true
                        }
                    )
                    ShareLyricTile(
                        icon = Icons.Filled.Movie,
                        label = "Aural Short",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showShareMenu = false
                            showVideoSheet = true
                        }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showShareMenu = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Hoja de «Aural Short» con destello (fase 3)
    if (showVideoSheet) {
        LyricVideoSheet(
            title = title,
            artist = artist,
            coverUri = coverUri,
            lines = lines,
            activeIndex = activeIndex,
            audioUri = audioUri,
            isOnlineStream = isOnlineStream,
            durationMs = durationMs,
            offsetMs = effectiveOffsetMs,
            currentPositionMs = currentPositionMs,
            isPlaying = isPlaying,
            onSeek = onSeek,
            onTogglePlay = onTogglePlay,
            onOpenLyricCard = {
                showVideoSheet = false
                showCardSheet = true
            },
            lyricAccentColor = lyricAccentColor,
            onDismiss = { showVideoSheet = false }
        )
    }

    // El efecto de compartir el Aural Short tiene un solo
    // dueño (MainActivity): aquí no se monta otro.

    // Hoja para crear la tarjeta de letra con las líneas elegidas
    if (showCardSheet) {
        LyricCardSheet(
            title = title,
            artist = artist,
            coverUri = coverUri,
            lines = lines.map { it.text }.filter { it.isNotBlank() },
            onDismiss = { showCardSheet = false },
            linkText = AuralLink.shareText(title, artist)
        )
    }

    // Diálogo de confirmación antes de bajar los modelos de traducción
    if (showOffsetDialog) {
        LyricOffsetDialog(
            offsetMs = effectiveOffsetMs,
            songKey = lrcPath,
            onOffsetPreview = { previewOffsetMs = it },
            onOffsetChange = { ms ->
                previewOffsetMs = ms
                onLyricOffsetChange(ms)
            },
            onDismiss = { showOffsetDialog = false },
            lyricGlowEnabled = lyricGlowEnabled,
            onToggleLyricGlow = onToggleLyricGlow,
            lyricApproxGlowEnabled = lyricApproxGlowEnabled,
            onToggleLyricApproxGlow = onToggleLyricApproxGlow
        )
    }

    if (showFontSizeDialog) {
        var draft by remember(lyricFontSizeSp) {
            mutableStateOf(lyricFontSizeSp.toFloat())
        }
        AlertDialog(
            onDismissRequest = { showFontSizeDialog = false },
            title = { Text("Tamaño de la letra") },
            text = {
                Column {
                    Text(
                        "Así se verá el verso activo",
                        fontSize = draft.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Slider(
                        value = draft,
                        onValueChange = { draft = it },
                        valueRange = 16f..32f,
                        steps = 15
                    )
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            "Pequeña",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Grande",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showFontSizeDialog = false
                    scope.launch {
                        settingsStore.setLyricFontSizeSp(
                            draft.toInt()
                        )
                    }
                }) { Text("Listo") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showFontSizeDialog = false }
                ) { Text("Cancelar") }
            }
        )
    }

}

/**
 * Significado completo en la misma zona de la letra.
 * El tamaño sigue el ajuste aA; si la traducción de la
 * letra está visible, el cuerpo baja a la jerarquía de
 * sub-línea para no competir con el verso, pero el texto
 * sigue en español y no se traduce ni se duplica.
 */
@Composable
private fun MeaningPanel(
    result: MeaningResult?,
    loading: Boolean,
    title: String,
    artist: String,
    lyricFontSizeSp: Int,
    translationOn: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    webPlan: MeaningWebPlan? = null,
    active: Boolean = true,
    onWebFound: (MeaningContent) -> Unit = {},
    onWebLoadingChanged: (Boolean) -> Unit = {}
) {
    if (webPlan != null && result !is MeaningResult.Found) {
        if (active) {
            MeaningWebSurface(
                plan = webPlan,
                modifier = modifier,
                onFound = onWebFound,
                onLoadingChanged = onWebLoadingChanged
            )
        } else {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center
            ) {
                AuralLoadingIndicator()
            }
        }
        return
    }
    val context = LocalContext.current
    val bodySize = if (translationOn) {
        (lyricFontSizeSp - 4).coerceAtLeast(14)
    } else {
        (lyricFontSizeSp - 2).coerceAtLeast(15)
    }
    val noteSize = (lyricFontSizeSp - 8).coerceAtLeast(12)
    val scrollState = rememberScrollState()
    fun openLetras(url: String) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
            )
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "No se pudo abrir letras.com",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "SIGNIFICADO",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        when {
            loading && result !is MeaningResult.Found -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment =
                        Alignment.CenterHorizontally,
                    verticalArrangement =
                        Arrangement.spacedBy(16.dp)
                ) {
                    AuralLoadingIndicator(
                        modifier = Modifier.size(36.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Buscando el significado…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "$artist — $title",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    MeaningMetadataNote()
                }
            }
            result is MeaningResult.Found -> {
                val content = result.content
                Text(
                    text = content.meaningTitle,
                    fontSize = (lyricFontSizeSp + 3)
                        .coerceAtLeast(19).sp,
                    lineHeight = ((lyricFontSizeSp + 3)
                        .coerceAtLeast(19) * 1.25f).sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${content.artist} — " +
                        content.songTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant
                )
                Text(
                    text = "Interpretación generada " +
                        "automáticamente",
                    fontSize = noteSize.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme
                        .outlineVariant
                )
                content.paragraphs.forEach { paragraph ->
                    Text(
                        text = paragraph,
                        fontSize = bodySize.sp,
                        lineHeight = (bodySize * 1.45f).sp,
                        color = MaterialTheme.colorScheme
                            .onSurface
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme
                        .outlineVariant
                )
                Text(
                    text = "Fuente: letras.com",
                    fontSize = noteSize.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable {
                            openLetras(content.sourceUrl)
                        }
                        .padding(vertical = 8.dp)
                )
                Text(
                    text = "Toca la fuente para ver la " +
                        "página original.",
                    fontSize = noteSize.sp,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant
                )
                MeaningMetadataNote(
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
            }
            else -> {
                val message = when (result) {
                    MeaningResult.NotFound ->
                        "No se encontró un significado que " +
                            "coincida con seguridad con " +
                            "$artist — $title."
                    MeaningResult.Offline ->
                        "Sin conexión para buscar el " +
                            "significado. Si ya lo habías " +
                            "abierto antes, quedaría guardado " +
                            "en tu teléfono."
                    is MeaningResult.Blocked -> {
                        val stageText = when (result.stage) {
                            MeaningStage.DIRECT ->
                                "la página directa"
                            MeaningStage.INDEX ->
                                "el índice del artista"
                            MeaningStage.CANONICAL ->
                                "la página del significado"
                        }
                        "Letras.com rechazó la petición de " +
                            "Aural (HTTP ${result.httpCode}) " +
                            "al buscar $stageText. No " +
                            "significa que el significado no " +
                            "exista: puedes reintentarlo o " +
                            "abrirlo en letras.com."
                    }
                    is MeaningResult.Captcha -> {
                        val codeText = result.httpCode
                            ?.let { " (HTTP $it)" }
                            .orEmpty()
                        "Letras.com pidió una verificación " +
                            "humana$codeText. Aural no la " +
                            "resuelve por ti: puedes abrir " +
                            "la página en letras.com o " +
                            "reintentarlo más tarde."
                    }
                    is MeaningResult.Ambiguous ->
                        "Hay más de un significado posible " +
                            "para $artist — $title y Aural " +
                            "no va a adivinar cuál es. " +
                            "Puedes abrir el índice del " +
                            "artista en letras.com."
                    MeaningResult.Unavailable ->
                        "Falta el artista o el título de " +
                            "esta canción para buscar su " +
                            "significado con seguridad."
                    else ->
                        "No se pudo leer el significado. " +
                            "La reproducción sigue igual; " +
                            "puedes intentarlo otra vez."
                }
                val openUrl = when (result) {
                    is MeaningResult.Blocked -> result.openUrl
                    is MeaningResult.Captcha -> result.openUrl
                    is MeaningResult.Ambiguous -> result.openUrl
                    else -> null
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment =
                        Alignment.CenterHorizontally,
                    verticalArrangement =
                        Arrangement.spacedBy(18.dp)
                ) {
                    Icon(
                        Icons.Filled.AutoStories,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = message,
                        fontSize = bodySize.sp,
                        lineHeight = (bodySize * 1.4f).sp,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    MeaningMetadataNote()
                    if (result != MeaningResult.Unavailable) {
                        Column(
                            horizontalAlignment =
                                Alignment.CenterHorizontally,
                            verticalArrangement =
                                Arrangement.spacedBy(12.dp)
                        ) {
                        Button(
                            onClick = onRetry,
                            enabled = !loading,
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 12.dp),
                            colors = ButtonDefaults
                                .buttonColors(
                                    containerColor =
                                        MaterialTheme
                                            .colorScheme.primary,
                                    contentColor =
                                        MaterialTheme
                                            .colorScheme.onPrimary
                                )
                        ) {
                            Text(
                                text = if (loading) {
                                    "Buscando…"
                                } else {
                                    "Reintentar"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (openUrl != null) {
                            OutlinedButton(
                                onClick = {
                                    openLetras(openUrl)
                                },
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "Abrir en letras.com",
                                    fontWeight =
                                        FontWeight.SemiBold
                                )
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}

/** Tile del menú «Compartir letra»: icono en círculo del tema y
 *  etiqueta debajo, en tarjeta de la casa. */
@Composable
private fun ShareLyricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = androidx.compose.foundation.shape.CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(28.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Al terminar de generarse el video de letra: abre la hoja de
 * compartir del sistema (o guarda en galería) y consume el
 * resultado. Lo usan Letras y el compartir del Now Playing;
 * [enabled] evita que los dos lo disparen a la vez.
 */
@Composable
internal fun LyricVideoDoneEffect(enabled: Boolean) {
    val context = LocalContext.current
    // Video generado: abrir la hoja de compartir del sistema con
    // el MP4 y consumir el resultado, para que reabrir «Compartir
    // video» en la misma canción deje marcar otro fragmento en
    // vez de recompartir el mismo. El archivo sigue vivo hasta
    // su temporizador para que el receptor lo lea.
    val videoGenState by LyricVideoExporter.state
        .collectAsStateWithLifecycle()
    LaunchedEffect(videoGenState, enabled) {
        if (!enabled) return@LaunchedEffect
        val done = videoGenState as? LyricVideoState.Done
            ?: return@LaunchedEffect
        // Aviso si el codificador bajó la resolución pedida.
        done.notice?.let { notice ->
            Toast.makeText(context, notice, Toast.LENGTH_LONG).show()
        }
        if (done.saveToGallery) {
            // «Guardar en galería»: copia el MP4 a Movies/Aural y
            // avisa; no se abre la hoja de compartir.
            try {
                val ok = saveLyricVideoToGallery(context, done.file)
                Toast.makeText(
                    context,
                    if (ok) {
                        "Guardado en la galería (Movies/Aural)"
                    } else {
                        "No se pudo guardar en la galería"
                    },
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "No se pudo guardar en la galería",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                LyricVideoExporter.consumeDone(done.file)
            }
            return@LaunchedEffect
        }
        try {
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", done.file
            )
            // Como video, nunca como documento/archivo:
            // ACTION_SEND + video/mp4 + EXTRA_STREAM.
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                done.shareText?.let { putExtra(Intent.EXTRA_TEXT, it) }
                // ClipData con la URI: sin él, la concesión de
                // lectura no siempre llega al receptor a través
                // del chooser y WhatsApp responde «formato no
                // soportado» aunque el MP4 esté bien.
                clipData = ClipData.newUri(
                    context.contentResolver, "Compartir Aural Short", uri
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                intent, "Compartir Aural Short"
            ).apply {
                clipData = ClipData.newUri(
                    context.contentResolver, "Compartir Aural Short", uri
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            // Nunca silencio: si el chooser no abre, se dice.
            Toast.makeText(
                context,
                "No se pudo compartir el Aural Short",
                Toast.LENGTH_LONG
            ).show()
        } finally {
            LyricVideoExporter.consumeDone(done.file)
        }
    }
}

/** Ticker de 100 ms que calcula la línea activa de la letra y la reporta
 *  solo cuando cambia: el contador vive aquí dentro, así que la pantalla
 *  que lo usa no recompone 10 veces por segundo (mismo patrón que el
 *  ticker de 200 ms del Now Playing, que vive dentro del Box de la
 *  línea). La letra plana (sin tiempos) no tiene línea activa: se
 *  devuelve -1 y no hay auto-scroll. */
@Composable
private fun LyricsActiveLineTracker(
    lines: List<LrcLine>,
    currentPositionMs: () -> Long,
    offsetMs: Int = 0,
    // Oculta pre-montada: sin ticker. El índice se refresca
    // con las recomposiciones que el Now Playing ya hace
    // (cubeta de 1 s), así al entrar en la letra el verso
    // activo ya es el actual y el posicionamiento
    // instantáneo acierta a la primera.
    active: Boolean = true,
    onActiveIndex: (Int) -> Unit
) {
    var tick by remember { mutableStateOf(0L) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(100)
            tick++
        }
    }
    val synced = remember(lines) { LrcParser.isSynced(lines) }
    val positionBucket = if (active) tick else currentPositionMs() / 1000
    val index = remember(lines, positionBucket, offsetMs, active) {
        if (lines.isNotEmpty() && synced)
            LrcParser.currentIndexWithOffset(lines, currentPositionMs(), offsetMs)
        else -1
    }
    LaunchedEffect(index) { onActiveIndex(index) }
}

/** Copia el MP4 generado a la galería (Movies/Aural) para poder
 *  localizarlo y enviarlo como archivo. API 29+: MediaStore con
 *  RELATIVE_PATH e IS_PENDING mientras copia, sin permiso. API
 *  26-28: carpeta pública Movies/Aural + escaneo, con el permiso
 *  WRITE_EXTERNAL_STORAGE ya concedido (se pide en la hoja). */
private suspend fun saveLyricVideoToGallery(
    context: Context,
    file: File
): Boolean = withContext(Dispatchers.IO) {
    if (!file.exists() || file.length() == 0L) return@withContext false
    val fileName = file.name.takeIf { it.endsWith(".mp4", true) }
        ?: (file.name + ".mp4")
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(
                MediaStore.Video.Media.RELATIVE_PATH,
                Environment.DIRECTORY_MOVIES + "/Aural"
            )
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        var uri: Uri? = null
        try {
            uri = resolver.insert(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values
            ) ?: return@withContext false
            val out = resolver.openOutputStream(uri)
                ?: return@withContext false
            out.use { stream ->
                file.inputStream().use { input ->
                    input.copyTo(stream)
                }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (e: Exception) {
            uri?.let { runCatching { resolver.delete(it, null, null) } }
            false
        }
    } else {
        try {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_MOVIES
                ),
                "Aural"
            ).apply { mkdirs() }
            val outFile = File(dir, fileName)
            file.inputStream().use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(outFile.absolutePath),
                arrayOf("video/mp4"),
                null
            )
            true
        } catch (e: Exception) {
            false
        }
    }
}

/**
 * Barra inferior de la vista de Letras: botón AA (tamaño de
 * letra), progreso arrastrable con tiempos y transporte
 * (repetir/aleatorio, anterior, play/pausa, siguiente, cola),
 * con el estilo de la casa. La posición se sigue con un ticker
 * local para no recomponer toda la pantalla; al arrastrar, el
 * seek se hace una sola vez al soltar, como en el Now Playing.
 */
@Composable
private fun LyricsPlaybackBar(
    currentPositionMs: () -> Long,
    durationMs: Long,
    isPlaying: Boolean,
    repeatModeKey: Int,
    onSeek: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenQueue: () -> Unit,
    onFontSizeClick: () -> Unit
) {
    var tick by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(250)
            tick++
        }
    }
    val duration = durationMs.coerceAtLeast(1L)
    var scrubMs by remember { mutableStateOf<Long?>(null) }
    val positionMs = remember(tick, scrubMs) {
        scrubMs ?: currentPositionMs()
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp)
            .padding(bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onFontSizeClick) {
                // «aA» clásico: una letra más grande que la otra.
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontSize = 15.sp)) {
                            append("a")
                        }
                        withStyle(SpanStyle(fontSize = 21.sp)) {
                            append("A")
                        }
                    },
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        Slider(
            value = positionMs.toFloat()
                .coerceIn(0f, duration.toFloat()),
            onValueChange = { scrubMs = it.toLong() },
            onValueChangeFinished = {
                scrubMs?.let { onSeek(it) }
                scrubMs = null
            },
            valueRange = 0f..duration.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor =
                    MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth()) {
            Text(
                formatDuration(positionMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                formatDuration(duration),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCycleRepeat) {
                when (repeatModeKey) {
                    3 -> Icon(
                        Icons.Filled.Shuffle, "Aleatorio",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    2 -> Icon(
                        Icons.Filled.RepeatOne, "Repetir una",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    1 -> Icon(
                        Icons.Filled.Repeat, "Repetir todas",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    else -> Icon(
                        Icons.Filled.Repeat, "Sin repetir",
                        tint = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            IconButton(onClick = onPrevious) {
                Icon(
                    Icons.Filled.SkipPrevious, "Anterior",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(36.dp)
                )
            }
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier
                    .size(64.dp)
                    .background(
                        MaterialTheme.colorScheme.primary,
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = if (isPlaying) {
                        Icons.Filled.Pause
                    } else {
                        Icons.Filled.PlayArrow
                    },
                    contentDescription = if (isPlaying) {
                        "Pausar"
                    } else {
                        "Reproducir"
                    },
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(34.dp)
                )
            }
            IconButton(onClick = onNext) {
                Icon(
                    Icons.Filled.SkipNext, "Siguiente",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(36.dp)
                )
            }
            IconButton(onClick = onOpenQueue) {
                Icon(
                    Icons.Filled.QueueMusic, "Cola",
                    tint = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

/** Última letra parseada (una entrada): entrar en la vista
 *  de letra no re-lee ni re-parsea el .lrc durante la
 *  animación. */
private object LyricsParseCache {
    var key: String? = null
    var lines: List<LrcLine> = emptyList()
}
