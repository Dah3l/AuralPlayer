// Vista de letras sincronizadas (.lrc)
package com.aural.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import com.aural.player.data.LyricsTranslator
// APARCADO 2026-11-13: import com.aural.player.data.MeaningClient
import com.aural.player.AuralLink
import com.aural.player.ui.components.CoverArt
import com.aural.player.ui.components.FeatureDot
import com.aural.player.ui.components.formatDuration
import com.aural.player.data.SettingsStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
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
    // (puede traducir, traducción visible, descargando
    // modelos, puede ajustar sincronía)
    onActionsChanged: (Boolean, Boolean, Boolean, Boolean) -> Unit =
        { _, _, _, _ -> },
    // Letra palabra por palabra (karaoke disponible): el Now
    // Playing pone el micrófono indicador junto a los iconos
    // de la letra. Solo indicador, sin acción.
    onWordSyncedChanged: (Boolean) -> Unit = {},
    // Destello congelado mientras dura la transición
    // portada<->letra del Now Playing (fluidez).
    glowFrozen: Boolean = false,
    // Pre-montada oculta en el Now Playing (modo portada):
    // sin ticker, auto-scroll ni atrás; el parseo y la
    // detección de idioma sí corren una vez por canción,
    // para que al entrar en la letra no se monte nada.
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    // Caché en memoria de la última letra parseada: al entrar
    // en la vista de letra no se paga leer+parsear el .lrc
    // durante la animación (montaje en frío = tirones). La
    // clave lleva fecha y tamaño: si el archivo cambia, se
    // vuelve a leer.
    val cacheKey = remember(lrcPath) {
        val f = File(lrcPath)
        "$lrcPath|${f.lastModified()}|${f.length()}"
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
    // Atrás del sistema (botón/gesto): vuelve al Now Playing,
    // igual que la flecha de la cabecera; sin esto, el atrás
    // cerraba el Now Playing entero.
    BackHandler(enabled = active) { onBack() }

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

    /* SIGNIFICADO APARCADO 2026-11-13 — para reactivar, quitar este comentario,
       el del item de la lista y el del import de MeaningClient.
    // --- Significado (se busca solo si el usuario baja hasta el final) ---
    var meaningRequested by remember(title, artist) { mutableStateOf(false) }
    var meaningText by remember(title, artist) { mutableStateOf<String?>(null) }
    var meaningDone by remember(title, artist) { mutableStateOf(false) }
    */

    // --- Traducción al español (ML Kit, en el teléfono) ---
    var detectedLang by remember(title, artist) {
        mutableStateOf(
            if (LyricsParseCache.key == cacheKey) {
                LyricsParseCache.detectedLang
            } else {
                null
            }
        )
    }
    var langDetectionDone by remember(title, artist) {
        mutableStateOf(
            LyricsParseCache.key == cacheKey &&
                LyricsParseCache.langDetectionDone
        )
    }
    var translatedLines by remember(title, artist) { mutableStateOf<List<String>?>(null) }
    var showTranslation by remember(title, artist) { mutableStateOf(false) }
    var showDownloadDialog by remember { mutableStateOf(false) }
    var translateStatus by remember(title, artist) { mutableStateOf<String?>(null) }
    var translateError by remember(title, artist) { mutableStateOf<String?>(null) }
    // El usuario pidió traducir ESTA canción y se espera a los modelos:
    // al terminar la descarga, la traducción arranca sola.
    var translatePending by remember(title, artist) { mutableStateOf(false) }
    // Estado global de las descargas (sobrevive al cambio de canción).
    val modelStates by LyricsTranslator.modelStates.collectAsStateWithLifecycle()
    val modelState = detectedLang?.let { modelStates[it] }

    // Zona del desvanecido de las líneas arriba y abajo
    // (112dp): el verso se funde en el mesh en vez de
    // cortarse contra el borde de la lista.
    val fadePx = with(LocalDensity.current) { 112.dp.toPx() }

    // Cargar y parsear el .lrc
    LaunchedEffect(lrcPath) {
        if (LyricsParseCache.key == cacheKey &&
            LyricsParseCache.lines.isNotEmpty()
        ) {
            lines = LyricsParseCache.lines
            loading = false
            return@LaunchedEffect
        }
        loading = true
        lines = withContext(Dispatchers.IO) {
            try {
                LrcParser.parse(File(lrcPath).readText())
            } catch (e: Exception) {
                emptyList<com.aural.player.data.LrcLine>()
            }
        }
        LyricsParseCache.key = cacheKey
        LyricsParseCache.lines = lines
        LyricsParseCache.detectedLang = null
        LyricsParseCache.langDetectionDone = false
        loading = false
    }

    // Detectar el idioma de la letra (modelo en el teléfono, sin internet)
    LaunchedEffect(lines) {
        if (lines.isEmpty() || langDetectionDone) return@LaunchedEffect
        detectedLang = LyricsTranslator.detectLanguage(lines.joinToString("\n") { it.text })
        langDetectionDone = true
        if (LyricsParseCache.key == cacheKey) {
            LyricsParseCache.detectedLang = detectedLang
            LyricsParseCache.langDetectionDone = true
        }
    }

    // Flujo de traducción: caché → modelos (con diálogo) → traducir → mostrar.
    // La descarga vive en LyricsTranslator (segundo plano): si el usuario
    // cambia de canción, la descarga sigue y al terminar traduce sola
    // la canción que la pidió (si sigue en pantalla).
    fun runTranslation(lang: String, originals: List<String>) {
        scope.launch {
            translateStatus = "Traduciendo…"
            val result = LyricsTranslator.translateLines(originals, lang) { done, total ->
                translateStatus = "Traduciendo… $done de $total"
            }
            translateStatus = null
            if (result != null) {
                LyricsTranslator.putCached(context, lang, originals, result)
                translatedLines = result
                showTranslation = true
            } else {
                translateError = "No se pudo traducir. Inténtalo de nuevo."
            }
        }
    }

    // La descarga terminó: traducir la canción que la pidió, o avisar el fallo.
    LaunchedEffect(modelState, detectedLang, translatePending) {
        if (!translatePending) return@LaunchedEffect
        val lang = detectedLang ?: return@LaunchedEffect
        when (modelState) {
            LyricsTranslator.ModelState.READY -> {
                if (translatedLines == null) {
                    translatePending = false
                    runTranslation(lang, lines.map { it.text })
                }
            }
            LyricsTranslator.ModelState.FAILED -> {
                translatePending = false
                translateError =
                    "No se pudieron descargar los modelos. Revisa tu conexión e inténtalo de nuevo."
            }
            else -> {}
        }
    }

    fun startTranslation() {
        val lang = detectedLang
        translateError = null
        if (lang == null) {
            translateError = "No se pudo detectar el idioma de esta letra."
            return
        }
        if (lang == LyricsTranslator.TARGET_TAG || !LyricsTranslator.isSupported(lang)) {
            translateError = "Este idioma no se puede traducir al español."
            return
        }
        val originals = lines.map { it.text }
        scope.launch {
            val cached = LyricsTranslator.getCached(context, lang, originals)
            if (cached != null) {
                translatedLines = cached
                showTranslation = true
                return@launch
            }
            when (LyricsTranslator.modelStates.value[lang]) {
                // Ya está bajando (quizás desde otra canción): esperar a que termine.
                LyricsTranslator.ModelState.DOWNLOADING -> {
                    translatePending = true
                    return@launch
                }
                LyricsTranslator.ModelState.READY -> {
                    runTranslation(lang, originals)
                    return@launch
                }
                else -> {
                    if (!LyricsTranslator.areModelsReady(lang)) {
                        showDownloadDialog = true
                        return@launch
                    }
                    LyricsTranslator.refreshState(lang)
                    runTranslation(lang, originals)
                }
            }
        }
    }

    // Actualizar la línea activa según la posición (tiempo real).
    // El ticker de 100 ms y el cálculo viven en LyricsActiveLineTracker
    // (abajo): el contador ya no es estado de toda la pantalla, así que
    // la pantalla no recompone 10 veces por segundo — solo se actualiza
    // la línea activa cuando cambia de verdad. Con el ticker de 500 ms
    // la línea iba hasta medio segundo por detrás del audio.
    var activeIndex by remember { mutableStateOf(-1) }
    LyricsActiveLineTracker(lines = lines, currentPositionMs = currentPositionMs, offsetMs = lyricOffsetMs, active = active) { index ->
        if (index != activeIndex) activeIndex = index
    }
    // Líneas que se muestran: traducidas si el usuario activó la traducción
    val displayLines = remember(lines, translatedLines, showTranslation) {
        if (showTranslation && translatedLines != null && translatedLines!!.size == lines.size) {
            lines.mapIndexed { i, line -> line.copy(text = translatedLines!![i]) }
        } else lines
    }
    val synced = remember(lines) { LrcParser.isSynced(lines) }
    fun onTranslateClick() {
        onTranslateInteracted()
        if (translatedLines != null) showTranslation = !showTranslation
        else startTranslation()
    }
    // Acciones pedidas desde el Now Playing integrado.
    val latestOnActionsChanged by rememberUpdatedState(onActionsChanged)
    val canTranslate = langDetectionDone && detectedLang != null &&
        detectedLang != LyricsTranslator.TARGET_TAG
    LaunchedEffect(
        canTranslate, showTranslation, modelState, synced, lines
    ) {
        latestOnActionsChanged(
            canTranslate,
            showTranslation,
            modelState == LyricsTranslator.ModelState.DOWNLOADING,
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
    LaunchedEffect(activeIndex, active) {
        if (!active) return@LaunchedEffect
        if (skipFirstAutoScroll) {
            skipFirstAutoScroll = false
            firstPositioned = true
            return@LaunchedEffect
        }
        if (activeIndex < 0) return@LaunchedEffect
        if (lines.isNotEmpty()) {
            try {
                if (!firstPositioned) {
                    listState.scrollToItem(
                        (activeIndex - 2).coerceAtLeast(0)
                    )
                    firstPositioned = true
                } else {
                    listState.animateScrollToItem(
                        (activeIndex - 2).coerceAtLeast(0)
                    )
                }
            } catch (e: Exception) { }
        }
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
            IconButton(onClick = onBack) {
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
            if (langDetectionDone && detectedLang != null && detectedLang != LyricsTranslator.TARGET_TAG) {
                Box {
                    IconButton(onClick = { onTranslateClick() }) {
                        if (modelState == LyricsTranslator.ModelState.DOWNLOADING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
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


        // Descarga de modelos en segundo plano: no bloquea la app y
        // sigue aunque cambies de canción.
        if (modelState == LyricsTranslator.ModelState.DOWNLOADING) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Descargando los modelos de traducción… Puedes seguir usando la app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Traduciendo (rápido, en el teléfono): texto en línea, sin diálogo.
        if (translateStatus != null) {
            Text(
                translateStatus!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
        }

        if (translateError != null) {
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
            loading -> {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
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
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            horizontal = 24.dp,
                            vertical = 32.dp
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
                                val info = listState.layoutInfo
                                    .visibleItemsInfo
                                    .firstOrNull { it.index == index }
                                // Al cuadrado: el verso ya casi
                                // invisible cuando el borde lo
                                // corta (abajo se veía el corte
                                // contra la fila de iconos,
                                // reporte de Dahel) y opaco en
                                // cuanto entra del todo.
                                val edge = if (info == null) 1f
                                else minOf(
                                    ((info.offset + info.size) /
                                        fadePx).coerceIn(0f, 1f),
                                    ((listState.layoutInfo
                                        .viewportSize.height -
                                        info.offset) /
                                        fadePx).coerceIn(0f, 1f)
                                )
                                alpha = edge * edge
                            }
                            // Destello palabra por palabra: solo la
                            // línea activa con tiempos por unidad y
                            // sin traducción encima; el resto se ve
                            // exactamente como siempre.
                            val useGlow = isActive && lyricGlowEnabled &&
                                !showTranslation && line.hasSyllables
                            if (useGlow) {
                                LyricGlowLine(
                                    line = line,
                                    nextLineStartMs = lines
                                        .getOrNull(index + 1)?.timeMs,
                                    currentPositionMs = currentPositionMs,
                                    offsetMs = lyricOffsetMs,
                                    sungColor = MaterialTheme.colorScheme.onSurface,
                                    dimColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    glowColor = lyricAccentColor
                                        ?: MaterialTheme.colorScheme.primary,
                                    fontSizeSp = lyricFontSizeSp.toFloat(),
                                    frozen = glowFrozen,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(fadeModifier)
                                        .clickable(enabled = synced) {
                                            onSeek(
                                                (line.timeMs - lyricOffsetMs)
                                                    .coerceAtLeast(0L)
                                            )
                                        }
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
                                        .then(fadeModifier)
                                        .clickable(enabled = synced) {
                                            onSeek(
                                                (line.timeMs - lyricOffsetMs)
                                                    .coerceAtLeast(0L)
                                            )
                                        }
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }
/* SIGNIFICADO APARCADO 2026-11-13 — item de la lista. Para reactivar, quitar este comentario. */
/*
                        item {
                            // Significado: se busca al llegar al final de la letra
                            LaunchedEffect(Unit) {
                                if (!meaningRequested) {
                                    meaningRequested = true
                                    meaningText = MeaningClient.getMeaning(context, artist, title)
                                    meaningDone = true
                                }
                            }
                            when {
                                !meaningDone -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "Buscando el significado…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                meaningText != null -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            "Significado",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            meaningText!!,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            "Fuente: letras.com (generado automáticamente)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                else -> {
                                    Text(
                                        "No se encontró el significado de esta canción.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                    )
                                }
                            }
                        }
                        */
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
            offsetMs = lyricOffsetMs,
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

    LyricVideoDoneEffect(enabled = true)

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
            offsetMs = lyricOffsetMs,
            onOffsetChange = onLyricOffsetChange,
            onDismiss = { showOffsetDialog = false },
            lyricGlowEnabled = lyricGlowEnabled,
            onToggleLyricGlow = onToggleLyricGlow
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

    if (showDownloadDialog) {
        val langName = detectedLang?.let { LyricsTranslator.displayName(it) } ?: ""
        AlertDialog(
            onDismissRequest = { showDownloadDialog = false },
            title = { Text("Descargar traducción") },
            text = {
                Text(
                    "Para traducir esta letra hay que descargar los modelos de $langName y español " +
                    "(unos ${LyricsTranslator.MODEL_SIZE_MB_TOTAL} MB entre los dos). Es una descarga única: " +
                    "después la traducción funciona sin internet. Se recomienda Wi-Fi. Si la descarga no avanza, prueba con VPN."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDownloadDialog = false
                    // La descarga arranca en segundo plano y la traducción
                    // de esta canción se dispara sola al terminar.
                    detectedLang?.let { LyricsTranslator.startDownload(it) }
                    translatePending = true
                }) { Text("Descargar") }
            },
            dismissButton = {
                TextButton(onClick = { showDownloadDialog = false }) { Text("Ahora no") }
            }
        )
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
 *  de letra no re-lee ni re-parsea el .lrc ni re-detecta el
 *  idioma durante la animación. */
private object LyricsParseCache {
    var key: String? = null
    var lines: List<LrcLine> = emptyList()
    var detectedLang: String? = null
    var langDetectionDone: Boolean = false
}
