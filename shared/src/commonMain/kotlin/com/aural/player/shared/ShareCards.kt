// Tarjetas para compartir en PC, espejo de las de Android
// (LyricCard.kt + ShareCards.kt): mismo diseño, mismas proporciones.
// En PC compartir = guardar la imagen PNG y copiarla al portapapeles
// (lo hace PlayerActions.saveCardImage); nada de hojas de Android.
// La captura usa GraphicsLayer sobre la vista previa: lo que se ve
// es lo que se exporta.
package com.aural.player.shared

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import kotlin.math.ceil

/** Fondo de la tarjeta: automático (color de la portada) o un tema. */
sealed interface CardBackground {
    data object Auto : CardBackground
    data class Theme(val theme: AppTheme) : CardBackground
}

/** Máximo de líneas que caben en la tarjeta (como en Android). */
private const val MAX_CARD_LINES = 6

private val CardBg = Color(0xFF121212)
private val CardSurface = Color(0xFF1C1C1C)
private val CardMuted = Color(0xFF9A9A9A)

/** Mezcla un color hacia el negro (segundo tono del degradado). */
private fun darken(c: Color, factor: Float): Color = Color(
    red = c.red * factor,
    green = c.green * factor,
    blue = c.blue * factor,
    alpha = 1f
)

/** Texto negro o blanco según lo claro que sea el fondo. */
private fun textOn(bg: Color): Color {
    val lum = 0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue
    return if (lum > 0.6f) Color.Black else Color.White
}

/** Aclara un color mezclándolo con blanco (tarjeta interior). */
private fun lighten(c: Color, fraction: Float): Color = Color(
    red = c.red + (1f - c.red) * fraction,
    green = c.green + (1f - c.green) * fraction,
    blue = c.blue + (1f - c.blue) * fraction,
    alpha = 1f
)

/**
 * Elige la fuente de los versos para el ancho de exportación
 * (592 dp útiles), igual que en Android.
 */
fun selectCardFontSize(lines: List<String>): TextUnit {
    val contentW = 592f
    val maxContentH = 800f
    for (size in listOf(40f, 36f, 32f, 28f, 24f, 22f, 20f, 18f, 16f)) {
        val visual = lines.sumOf { line ->
            minOf(
                3,
                ceil(line.length * 0.58f * size / contentW)
                    .toInt().coerceAtLeast(1)
            )
        }
        val totalH = 64f + 24f + visual * size * 1.35f +
            (lines.size - 1).coerceAtLeast(0) * 8f + 48f + 70f
        if (totalH <= maxContentH) return size.sp
    }
    return 16.sp
}

/**
 * La Lyric Card en sí, espejo de Android: fondo de color, tarjeta
 * interior más clara, portada + título + artista arriba, versos en
 * negrita y marca Aural. `scale` la dibuja más pequeña en la vista
 * previa con las mismas proporciones exactas.
 */
@Composable
fun LyricCardContent(
    title: String,
    artist: String,
    coverBitmap: ImageBitmap?,
    lines: List<String>,
    background: Color,
    lineFontSize: TextUnit,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val cardColor = lighten(background, 0.22f)
    val textColor = textOn(cardColor)
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(darken(background, 0.80f), darken(background, 0.45f))
                )
            )
            .padding(horizontal = 32.dp * scale, vertical = 48.dp * scale)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp * scale))
                .background(cardColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp * scale)
            ) {
                // Marca de agua: la onda de Aural detrás del contenido.
                LogoMark(
                    color = textColor,
                    modifier = Modifier
                        .size(240.dp * scale)
                        .align(Alignment.CenterEnd)
                        .alpha(0.10f)
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (coverBitmap != null) {
                            Image(
                                bitmap = coverBitmap,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(64.dp * scale)
                                    .clip(RoundedCornerShape(14.dp * scale)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp * scale)
                                    .clip(RoundedCornerShape(14.dp * scale))
                                    .background(textColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                LogoMark(
                                    color = textColor,
                                    modifier = Modifier.size(44.dp * scale)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp * scale))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = title,
                                fontSize = 26.sp * scale,
                                fontWeight = FontWeight.ExtraBold,
                                color = textColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = artist,
                                fontSize = 20.sp * scale,
                                color = textColor.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp * scale))
                    lines.forEachIndexed { index, line ->
                        if (index > 0) Spacer(Modifier.height(8.dp * scale))
                        Text(
                            text = line,
                            fontSize = lineFontSize * scale,
                            fontWeight = FontWeight.ExtraBold,
                            color = textColor,
                            lineHeight = lineFontSize * scale * 1.35f,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(48.dp * scale))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LogoMark(
                                color = textColor,
                                modifier = Modifier.size(44.dp * scale)
                            )
                            Spacer(Modifier.width(10.dp * scale))
                            Text(
                                text = "Aural",
                                fontSize = 26.sp * scale,
                                fontWeight = FontWeight.ExtraBold,
                                color = textColor
                            )
                        }
                        Spacer(Modifier.height(6.dp * scale))
                        Text(
                            text = "El sonido, sin ruido.",
                            fontSize = 15.sp * scale,
                            color = textColor.copy(alpha = 0.8f),
                            modifier = Modifier.padding(start = 54.dp * scale)
                        )
                    }
                }
            }
        }
    }
}

/** Pie de marca de la tarjeta «Escuchando ahora», como en Android. */
@Composable
private fun CardBrandFooter(accent: Color, scale: Float = 1f) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LogoMark(color = accent, modifier = Modifier.size(44.dp * scale))
        Spacer(Modifier.width(12.dp * scale))
        Text(
            text = "Aural",
            color = Color.White,
            fontSize = 26.sp * scale,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Player",
            color = accent,
            fontSize = 26.sp * scale,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(12.dp * scale))
        Text(
            text = "· El sonido, sin ruido.",
            color = CardMuted,
            fontSize = 24.sp * scale
        )
    }
}

/** Tarjeta «Escuchando ahora»: portada + canción, como en Android. */
@Composable
fun NowPlayingCardContent(
    title: String,
    artist: String,
    coverBitmap: ImageBitmap?,
    accentColor: Color,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBg)
            .padding(48.dp * scale),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "ESCUCHANDO AHORA",
            color = accentColor,
            fontSize = 22.sp * scale,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp * scale
        )
        Spacer(Modifier.height(32.dp * scale))
        if (coverBitmap != null) {
            Image(
                bitmap = coverBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(440.dp * scale)
                    .clip(RoundedCornerShape(24.dp * scale))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(440.dp * scale)
                    .clip(RoundedCornerShape(24.dp * scale))
                    .background(CardSurface),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "♪",
                    color = Color.White,
                    fontSize = 160.sp * scale
                )
            }
        }
        Spacer(Modifier.height(32.dp * scale))
        Text(
            text = title,
            color = Color.White,
            fontSize = 40.sp * scale,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp * scale))
        Text(
            text = artist,
            color = CardMuted,
            fontSize = 28.sp * scale,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(40.dp * scale))
        CardBrandFooter(accentColor, scale)
    }
}

/**
 * Hoja de la Lyric Card en PC: elegir líneas (máx 6) → vista previa
 * con fondo Auto/temas → guardar PNG + copiar al portapapeles.
 * [linkText]: si se pasa, se ofrece añadir el Aural link junto a la
 * imagen; [linkDefaultOn] enciende ese interruptor al abrir.
 */
@Composable
fun LyricCardSheet(
    title: String,
    artist: String,
    coverBitmap: ImageBitmap?,
    autoBackground: Color?,
    lines: List<String>,
    linkText: String?,
    linkDefaultOn: Boolean,
    onExport: (pngBytes: ByteArray, extraText: String?) -> Boolean,
    onNotice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf(setOf<Int>()) }
    var bgChoice by remember { mutableStateOf<CardBackground>(CardBackground.Auto) }
    var addLink by remember { mutableStateOf(linkDefaultOn) }
    var exporting by remember { mutableStateOf(false) }
    val graphicsLayer = rememberGraphicsLayer()

    val themePrimary = scheme.primary
    val background = when (val choice = bgChoice) {
        is CardBackground.Auto -> autoBackground ?: themePrimary
        is CardBackground.Theme -> choice.theme.colorScheme().primary
    }
    val selectedLines = selected.sorted().map { lines[it] }
    val cardFont = selectCardFontSize(selectedLines)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = scheme.surface,
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
                .fillMaxHeight(0.92f)
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(
                    text = if (step == 0) "Elige las líneas" else "Tu tarjeta",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                if (step == 0) {
                    Text(
                        text = "${selected.size}/$MAX_CARD_LINES líneas",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    LazyColumn(
                        state = rememberLazyListState(),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        itemsIndexed(lines) { index, line ->
                            val isSelected = index in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) scheme.primaryContainer
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        selected = if (isSelected) {
                                            selected - index
                                        } else if (selected.size < MAX_CARD_LINES) {
                                            selected + index
                                        } else {
                                            selected
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    AuralIcon(
                                        AuralIcons.Check,
                                        contentDescription = null,
                                        tint = scheme.primary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { step = 1 },
                        enabled = selected.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Vista previa")
                    }
                } else {
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Vista previa capturable: la misma tarjeta a
                        // escala del ancho disponible (720 dp = 1:1).
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val scale = maxWidth.value / 720f
                            Box(
                                modifier = Modifier.drawWithContent {
                                    graphicsLayer.record {
                                        this@drawWithContent.drawContent()
                                    }
                                    drawLayer(graphicsLayer)
                                }
                            ) {
                                LyricCardContent(
                                    title = title,
                                    artist = artist,
                                    coverBitmap = coverBitmap,
                                    lines = selectedLines,
                                    background = background,
                                    lineFontSize = cardFont,
                                    scale = scale,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Fondo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                ThemeSwatch(
                                    color = autoBackground ?: themePrimary,
                                    label = "Auto",
                                    selected = bgChoice is CardBackground.Auto,
                                    onClick = { bgChoice = CardBackground.Auto }
                                )
                            }
                            itemsIndexed(AppTheme.entries) { _, theme ->
                                ThemeSwatch(
                                    color = theme.colorScheme().primary,
                                    label = theme.displayName,
                                    selected = bgChoice == CardBackground.Theme(theme),
                                    onClick = { bgChoice = CardBackground.Theme(theme) }
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                    if (linkText != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Añadir Aural link",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = addLink,
                                onCheckedChange = { addLink = it }
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { step = 0 },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cambiar líneas")
                        }
                        Button(
                            onClick = {
                                if (exporting) return@Button
                                exporting = true
                                scope.launch {
                                    try {
                                        val bitmap = graphicsLayer.toImageBitmap()
                                        val png = encodePng(bitmap)
                                        if (png == null) {
                                            onNotice("No se pudo crear la tarjeta")
                                        } else if (onExport(
                                                png,
                                                if (addLink) linkText else null
                                            )
                                        ) {
                                            onNotice("Tarjeta guardada y copiada")
                                            onDismiss()
                                        } else {
                                            onNotice("No se pudo guardar la tarjeta")
                                        }
                                    } catch (e: Exception) {
                                        onNotice("No se pudo crear la tarjeta")
                                    } finally {
                                        exporting = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Guardar y copiar")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hoja «Escuchando ahora» en PC: vista previa de la tarjeta y
 * guardar PNG + copiar al portapapeles, con el Aural link opcional.
 */
@Composable
fun NowPlayingCardSheet(
    title: String,
    artist: String,
    coverBitmap: ImageBitmap?,
    accentColor: Color,
    linkText: String?,
    linkDefaultOn: Boolean,
    onExport: (pngBytes: ByteArray, extraText: String?) -> Boolean,
    onNotice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var addLink by remember { mutableStateOf(linkDefaultOn) }
    var exporting by remember { mutableStateOf(false) }
    val graphicsLayer = rememberGraphicsLayer()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = scheme.surface,
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                .heightIn(max = 860.dp)
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(
                    text = "Escuchando ahora",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        // La tarjeta de Android mide 720 dp de ancho
                        // de diseño (portada 440 + rellenos).
                        val scale = maxWidth.value / 720f
                        Box(
                            modifier = Modifier.drawWithContent {
                                graphicsLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(graphicsLayer)
                            }
                        ) {
                            NowPlayingCardContent(
                                title = title,
                                artist = artist,
                                coverBitmap = coverBitmap,
                                accentColor = accentColor,
                                scale = scale,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (linkText != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Añadir Aural link",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = addLink,
                            onCheckedChange = { addLink = it }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            if (exporting) return@Button
                            exporting = true
                            scope.launch {
                                try {
                                    val bitmap = graphicsLayer.toImageBitmap()
                                    val png = encodePng(bitmap)
                                    if (png == null) {
                                        onNotice("No se pudo crear la tarjeta")
                                    } else if (onExport(
                                            png,
                                            if (addLink) linkText else null
                                        )
                                    ) {
                                        onNotice("Tarjeta guardada y copiada")
                                        onDismiss()
                                    } else {
                                        onNotice("No se pudo guardar la tarjeta")
                                    }
                                } catch (e: Exception) {
                                    onNotice("No se pudo crear la tarjeta")
                                } finally {
                                    exporting = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Guardar y copiar")
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatch(
    color: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(64.dp).clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) scheme.primary
                    else scheme.outline.copy(alpha = 0.5f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                AuralIcon(
                    AuralIcons.Check,
                    contentDescription = null,
                    tint = textOn(color),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
