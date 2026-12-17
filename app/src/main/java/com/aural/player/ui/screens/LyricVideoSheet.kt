// Hoja de «Compartir video» (fase 3): elegir el fragmento de la
// letra con destello, vista previa sonando y generar el MP4 con
// progreso y cancelación. Sin word-sync o sin audio local lo dice
// claro y ofrece la Lyric Card.
package com.aural.player.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.data.LrcLine
import com.aural.player.data.LrcParser
import com.aural.player.data.SettingsStore
import kotlinx.coroutines.launch

// 1.5.2: hasta 60 s de fragmento (+ el cierre de logo). La
// configuración de exportación NO cambia: mismas resoluciones,
// 30 fps, bitrate real por resolución (540: 1,6 Mbps, 720:
// 2,5 Mbps, 1080: 3,6 Mbps, +128 kbps de audio), MediaCodec +
// un solo MediaMuxer. El render es fotograma a fotograma con un
// solo bitmap reutilizado y el audio recortado se guarda ya
// codificado en AAC (~1 MB a 60 s): un Short largo no carga el
// video entero en RAM, solo tarda más.
private const val MAX_FRAGMENT_MS = 60_000L

/** Lo cómodo para WhatsApp como video (la cifra con la que ya se
 *  eligieron los bitrates): pasarla solo avisa, no bloquea. */
private const val WHATSAPP_COMFORT_MB = 16.0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LyricVideoSheet(
    title: String,
    artist: String,
    coverUri: String?,
    lines: List<LrcLine>,
    activeIndex: Int,
    audioUri: String?,
    isOnlineStream: Boolean,
    durationMs: Long,
    offsetMs: Int,
    currentPositionMs: () -> Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onOpenLyricCard: () -> Unit,
    onDismiss: () -> Unit,
    // Aural Link que acompaña al Aural Short (interruptor del
    // Now Playing); null = Short solo.
    shareText: String? = null,
    // Énfasis de la letra por contraste con el fondo (vista
    // previa); sin él, primary del tema.
    lyricAccentColor: Color? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val genState by LyricVideoExporter.state.collectAsStateWithLifecycle()
    val wordSynced = remember(lines) { LrcParser.isWordSynced(lines) }
    val audioAvailable = !isOnlineStream && !audioUri.isNullOrBlank() &&
        !audioUri.startsWith("http", ignoreCase = true) &&
        !audioUri.startsWith("aural-online:", ignoreCase = true)

    // Fragmento por defecto: línea actual y unas cuantas más
    // (hasta ~15 s), sin pasar del tope de 60 s.
    var startIndex by remember(lines) {
        mutableStateOf(
            when {
                activeIndex in lines.indices -> activeIndex
                else -> lines.indexOfFirst { it.hasSyllables }
                    .coerceAtLeast(0)
            }
        )
    }
    var endIndex by remember(lines) {
        mutableStateOf(
            defaultEndIndex(lines, startIndex, offsetMs, durationMs)
        )
    }
    var pickingEnd by remember { mutableStateOf(false) }
    // Resolución del video, recordada entre usos.
    val settingsStore = remember(context) { SettingsStore(context) }
    val storedResolutionWidth by settingsStore
        .lyricVideoResolutionWidth
        .collectAsStateWithLifecycle(initialValue = 720)
    var resolution by remember {
        mutableStateOf(LyricVideoResolution.HD720)
    }
    LaunchedEffect(storedResolutionWidth) {
        resolution = LyricVideoResolution.fromWidth(
            storedResolutionWidth
        )
    }
    // Tamaño de la letra del Short (% sobre el de siempre),
    // recordado entre usos; la vista previa lo enseña en el
    // acto y el video se genera con él en cualquier
    // resolución.
    val storedFontPercent by settingsStore
        .lyricVideoFontPercent
        .collectAsStateWithLifecycle(initialValue = 100)
    var fontPercent by remember { mutableStateOf(100) }
    LaunchedEffect(storedFontPercent) {
        fontPercent = storedFontPercent
    }

    val fragStartMs = fragmentStartMs(lines, startIndex, offsetMs)
    val fragEndMs = fragmentEndMs(lines, endIndex, offsetMs, durationMs)
    val fragmentMs = (fragEndMs - fragStartMs).coerceAtLeast(0L)
    val tooLong = fragmentMs > MAX_FRAGMENT_MS

    // Error de una generación anterior fuera al abrir: la hoja
    // arranca limpia para marcar un fragmento nuevo.
    LaunchedEffect(Unit) { LyricVideoExporter.clearError() }

    // Al terminar ESTA generación, la hoja se cierra y
    // LyricsScreen abre la hoja de compartir del sistema con el
    // MP4. Un Done que ya existía al abrir no la cierra: se puede
    // repetir el proceso en la misma canción.
    var sawRunning by remember {
        mutableStateOf(genState is LyricVideoState.Running)
    }
    LaunchedEffect(genState) {
        when (genState) {
            is LyricVideoState.Running -> sawRunning = true
            is LyricVideoState.Done -> if (sawRunning) onDismiss()
            else -> Unit
        }
    }

    // La hoja arranca expandida: con el estado por defecto la
    // hoja alta se quedaba en el ancla intermedia y el pie
    // quedaba fuera de la pantalla.
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        // La Column de la hoja mide a sus hijos sin peso con
        // alto infinito: sin weight, el contenido crecía por
        // encima de la pantalla y «Guardar en galería» quedaba
        // fuera. Con weight(1f, fill = false) esta Column
        // recibe el alto real disponible (la hoja ya descuenta
        // su tirador y los insets) y es la lista de líneas la
        // que cede, no los botones.
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Text(
                "Aural Short",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            when {
                !wordSynced -> {
                    Text(
                        "Esta canción no tiene la letra palabra por " +
                            "palabra, así que no se puede hacer el " +
                            "Aural Short con destello. Puedes compartir la " +
                            "tarjeta de letra de siempre.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onOpenLyricCard,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Compartir tarjeta de letra") }
                }
                !audioAvailable -> {
                    Text(
                        "Descarga la canción para crear su Aural Short: " +
                            "en línea no se puede recortar el audio " +
                            "con la sincronía exacta.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onOpenLyricCard,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Compartir tarjeta de letra") }
                }
                genState is LyricVideoState.Running -> {
                    val progress =
                        (genState as LyricVideoState.Running).progress
                    Text(
                        "Generando el Aural Short… ${(progress * 100).toInt()} %",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Puedes cerrar esta hoja y seguir usando la " +
                            "app; al terminar se comparte o se guarda en la galería.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = { LyricVideoExporter.cancel() },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Cancelar") }
                }
                else -> {
                    // Colores y lanzamiento de la generación, antes
                    // del pie fijo: los botones de abajo los usan
                    // y el contenido con scroll no puede definirlos.
                    val sungArgb = MaterialTheme.colorScheme.primary
                        .toArgb()
                    val dimArgb = MaterialTheme.colorScheme
                        .onSurfaceVariant.toArgb()
                    val backgroundArgb = MaterialTheme.colorScheme
                        .background.toArgb()
                    val paletteArgb = listOf(
                        MaterialTheme.colorScheme.primary.toArgb(),
                        MaterialTheme.colorScheme.tertiary.toArgb(),
                        MaterialTheme.colorScheme.secondary.toArgb()
                    )
                    fun startGeneration(saveToGallery: Boolean) {
                        LyricVideoExporter.clearError()
                        scope.launch {
                            val cover = loadCoverBitmap(
                                context, coverUri
                            )
                            LyricVideoExporter.start(
                                LyricVideoRequest(
                                    appContext =
                                        context.applicationContext,
                                    audioUri = audioUri!!,
                                    title = title,
                                    artist = artist,
                                    coverBitmap = cover,
                                    lines = lines,
                                    startIndex = startIndex,
                                    endIndex = endIndex,
                                    fragStartMs = fragStartMs,
                                    fragEndMs = fragEndMs,
                                    offsetMs = offsetMs,
                                    sungArgb = sungArgb,
                                    dimArgb = dimArgb,
                                    primaryArgb = sungArgb,
                                    backgroundArgb = backgroundArgb,
                                    paletteArgb = paletteArgb,
                                    resolution = resolution,
                                    lyricFontScale =
                                        fontPercent / 100f,
                                    saveToGallery = saveToGallery,
                                    shareText = shareText
                                )
                            )
                        }
                    }
                    // Guardar en galería en Android 9 y anteriores
                    // pide WRITE_EXTERNAL_STORAGE (mismo patrón
                    // que la tarjeta de letra); en API 29+
                    // MediaStore guarda sin permiso.
                    val savePermissionLauncher =
                        rememberLauncherForActivityResult(
                            ActivityResultContracts.RequestPermission()
                        ) { granted ->
                            if (granted) {
                                startGeneration(saveToGallery = true)
                            } else {
                                Toast.makeText(
                                    context,
                                    "Sin permiso no se puede guardar en la galería",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    // Pie fijo con los botones, y arriba una zona
                    // con scroll: en pantalla baja o estrecha el
                    // aviso, la resolución y el resto suben por el
                    // scroll, y «Guardar en galería» no se corta
                    // nunca. La lista de líneas no tiene un alto
                    // fijo grande: es una proporción del alto que
                    // la hoja deja ver en este teléfono (32 %, con
                    // 120 dp de suelo para marcar el fragmento y
                    // 280 dp de tope para no tragarse la hoja).
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                    ) {
                        val listMaxHeight = (maxHeight * 0.32f)
                            .coerceIn(120.dp, 280.dp)
                        Column(
                            modifier = Modifier
                                .heightIn(max = maxHeight)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .verticalScroll(
                                        rememberScrollState()
                                    )
                            ) {
                                if (genState is LyricVideoState.Error) {
                                    Text(
                                        (genState as LyricVideoState.Error).message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                Text(
                                    "Toca la línea donde empieza el fragmento y " +
                                        "luego donde termina (máximo 60 segundos).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                // Vista previa: la línea activa con su destello
                                // mientras suena el fragmento.
                                val previewIndex = activeIndex
                                    .takeIf { it in startIndex..endIndex }
                                    ?: startIndex
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 72.dp)
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant
                                                .copy(alpha = 0.5f),
                                            RoundedCornerShape(16.dp)
                                        )
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val previewLine = lines.getOrNull(previewIndex)
                                    if (previewLine != null && previewLine.hasSyllables) {
                                        LyricGlowLine(
                                            line = previewLine,
                                            nextLineStartMs = lines
                                                .getOrNull(previewIndex + 1)?.timeMs,
                                            currentPositionMs = currentPositionMs,
                                            offsetMs = offsetMs,
                                            // Mismo estilo que el Aural Short:
                                            // lo no cantado apenas visible y lo
                                            // cantado en onSurface con énfasis
                                            // de contraste con el fondo.
                                            sungColor =
                                                MaterialTheme.colorScheme.onSurface,
                                            dimColor =
                                                MaterialTheme.colorScheme.onSurfaceVariant,
                                            glowColor = lyricAccentColor
                                                ?: MaterialTheme.colorScheme.primary,
                                            // La vista previa enseña
                                            // el tamaño elegido: el
                                            // de siempre (22) por el
                                            // % del deslizador.
                                            fontSizeSp = 22f *
                                                fontPercent / 100f,
                                            isPlaying = isPlaying
                                        )
                                    } else {
                                        Text(
                                            previewLine?.text ?: "",
                                            textAlign = TextAlign.Center,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (22f *
                                                fontPercent / 100f).sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                // Tamaño de la letra, pegado a la
                                // vista previa para ver el cambio
                                // al moverlo. Va en la zona con
                                // scroll: en pantalla chica sube
                                // con el resto y el pie fijo con
                                // los botones no se corta.
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Tamaño de la letra",
                                        style = MaterialTheme
                                            .typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "$fontPercent %",
                                        style = MaterialTheme
                                            .typography.bodyMedium,
                                        color = MaterialTheme
                                            .colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Slider(
                                    value = fontPercent.toFloat(),
                                    onValueChange = {
                                        fontPercent = it.toInt()
                                    },
                                    onValueChangeFinished = {
                                        scope.launch {
                                            settingsStore
                                                .setLyricVideoFontPercent(
                                                    fontPercent
                                                )
                                        }
                                    },
                                    valueRange = 70f..140f,
                                    steps = 13,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Pequeña",
                                        style = MaterialTheme
                                            .typography.bodySmall,
                                        color = MaterialTheme
                                            .colorScheme
                                            .onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "Grande",
                                        style = MaterialTheme
                                            .typography.bodySmall,
                                        color = MaterialTheme
                                            .colorScheme
                                            .onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                val listState = rememberLazyListState(
                                    initialFirstVisibleItemIndex =
                                        (startIndex - 2).coerceAtLeast(0)
                                )
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = listMaxHeight),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    itemsIndexed(lines) { index, line ->
                                        val selected = index in startIndex..endIndex
                                        Text(
                                            line.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (selected) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            },
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme
                                                    .onSurfaceVariant
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (selected) {
                                                        MaterialTheme.colorScheme
                                                            .primaryContainer
                                                            .copy(alpha = 0.45f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surface
                                                    },
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    if (!pickingEnd ||
                                                        index < startIndex
                                                    ) {
                                                        startIndex = index
                                                        endIndex = index
                                                        pickingEnd = true
                                                    } else {
                                                        endIndex = index
                                                        pickingEnd = false
                                                    }
                                                }
                                                .padding(
                                                    horizontal = 12.dp,
                                                    vertical = 8.dp
                                                )
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    if (tooLong) {
                                        "El fragmento dura ${fragmentMs / 1000} s: " +
                                            "recórtalo a 60 s o menos."
                                    } else {
                                        "Fragmento de ${fragmentMs / 1000} s"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (tooLong) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    "Resolución",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LyricVideoResolution.entries.forEach { option ->
                                        val selectedOption = option == resolution
                                        Text(
                                            option.label,
                                            style = MaterialTheme.typography
                                                .bodyMedium,
                                            fontWeight = if (selectedOption) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            },
                                            color = if (selectedOption) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme
                                                    .onSurfaceVariant
                                            },
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(
                                                    if (selectedOption) {
                                                        MaterialTheme.colorScheme
                                                            .primaryContainer
                                                            .copy(alpha = 0.45f)
                                                    } else {
                                                        MaterialTheme.colorScheme
                                                            .surface
                                                    },
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (selectedOption) {
                                                        MaterialTheme.colorScheme
                                                            .primary
                                                    } else {
                                                        MaterialTheme.colorScheme
                                                            .outlineVariant
                                                    },
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    resolution = option
                                                    scope.launch {
                                                        settingsStore
                                                            .setLyricVideoResolutionWidth(
                                                                option.width
                                                            )
                                                    }
                                                }
                                                .padding(vertical = 10.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Tamaño estimado: ≈ " +
                                        String.format(
                                            "%.1f",
                                            resolution.estimatedMb(fragmentMs)
                                        ) +
                                        " MB, con cierre de logo incluido. " +
                                        "720 es la recomendada para WhatsApp; " +
                                        "1080, para HD.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                // A 60 s el archivo crece con el bitrate REAL de
                                // la resolución elegida (720 ≈ 20 MB, 1080 ≈
                                // 29 MB, 540 ≈ 13 MB, cierre incluido): si pasa
                                // de lo cómodo para estados/WhatsApp se avisa
                                // con la salida, sin bloquear la creación.
                                if (!tooLong &&
                                    resolution.estimatedMb(fragmentMs) >
                                    WHATSAPP_COMFORT_MB
                                ) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Ojo: con este tamaño WhatsApp puede no " +
                                            "aceptarlo como video o estado, o " +
                                            "comprimirlo fuerte. Para WhatsApp, " +
                                            "baja la resolución o acorta el " +
                                            "fragmento; como archivo va bien así.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onSeek(fragStartMs)
                                        if (!isPlaying) onTogglePlay()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Vista previa") }
                                Button(
                                    onClick = { startGeneration(false) },
                                    enabled = !tooLong && fragmentMs >= 1000L,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Crear Aural Short") }
                            }
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >=
                                        Build.VERSION_CODES.Q ||
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                                        ) == PackageManager.PERMISSION_GRANTED
                                    ) {
                                        // Genera igual que compartir, pero al
                                        // terminar guarda el MP4 en la galería
                                        // (Movies/Aural) en vez de compartirlo.
                                        startGeneration(saveToGallery = true)
                                    } else {
                                        savePermissionLauncher.launch(
                                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                                        )
                                    }
                                },
                                enabled = !tooLong && fragmentMs >= 1000L,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Guardar en galería") }
                        }
                    }
                }
            }
        }
    }
}

/** Inicio del fragmento en tiempo de audio: la línea suena cuando
 *  posición + offset = tiempo de línea, con 300 ms de aire antes. */
private fun fragmentStartMs(
    lines: List<LrcLine>,
    startIndex: Int,
    offsetMs: Int
): Long {
    val line = lines.getOrNull(startIndex) ?: return 0L
    return (line.timeMs - offsetMs - 300L).coerceAtLeast(0L)
}

/** Fin del fragmento en tiempo de audio: hasta que empieza la
 *  línea siguiente (o termina la última unidad), con aire al final. */
private fun fragmentEndMs(
    lines: List<LrcLine>,
    endIndex: Int,
    offsetMs: Int,
    durationMs: Long
): Long {
    val line = lines.getOrNull(endIndex) ?: return 0L
    val lyricEnd = lines.getOrNull(endIndex + 1)?.timeMs
        ?: line.units.maxOfOrNull { it.endMs ?: it.startMs }
        ?: (line.timeMs + 4000L)
    var end = lyricEnd - offsetMs + 700L
    if (durationMs > 0L) end = minOf(end, durationMs)
    return end.coerceAtLeast(line.timeMs - offsetMs + 1000L)
}

private fun defaultEndIndex(
    lines: List<LrcLine>,
    startIndex: Int,
    offsetMs: Int,
    durationMs: Long
): Int {
    if (lines.isEmpty()) return 0
    val start = fragmentStartMs(lines, startIndex, offsetMs)
    var end = startIndex
    while (end + 1 < lines.size &&
        fragmentEndMs(lines, end + 1, offsetMs, durationMs) - start <=
        15_000L
    ) {
        end++
    }
    return end
}
