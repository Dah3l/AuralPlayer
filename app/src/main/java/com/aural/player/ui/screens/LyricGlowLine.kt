// Destello palabra por palabra (fase 2): la línea activa de la
// letra a pantalla completa se dibuja en canvas glifo a glifo.
// Los glifos se miden y cachean una vez por línea/ancho; por frame
// solo se pinta (sin remaquetar ni asignaciones). Código propio.
package com.aural.player.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.sp
import com.aural.player.data.LrcLine
import java.text.BreakIterator
import kotlin.math.exp

/** Glifo cacheado: caja, pivote, línea base y ventana de tiempo. */
internal class GlowGlyph(
    val text: String,
    var x: Float,
    val baselineY: Float,
    val width: Float,
    val startMs: Long,
    val endMs: Long
) {
    val pivotX: Float get() = x + width / 2f
}

internal class GlowLayout(
    val glyphs: List<GlowGlyph>,
    val heightPx: Float,
    val paint: Paint
)

@Composable
fun LyricGlowLine(
    line: LrcLine,
    nextLineStartMs: Long? = null,
    currentPositionMs: () -> Long,
    offsetMs: Int,
    sungColor: Color,
    dimColor: Color,
    // Brillo de la ola en acento: lo no cantado apenas se ve
    // y lo cantado queda en sungColor (blanco/onSurface,
    // legible sobre el mesh) con énfasis permanente que
    // contrasta con el fondo (lyricAccentArgb), para que el
    // destello marque un cambio que se queda.
    glowColor: Color = sungColor,
    // Tope de renglones (Now Playing: 3 con puntos suspensivos;
    // en Letras y en el video la línea va completa).
    maxRows: Int = Int.MAX_VALUE,
    // Tamaño de la línea (vista detallada: botón AA).
    fontSizeSp: Float = 22f,
    // Congelado durante la transición portada<->letra: sin
    // bucle de frames redibujando dentro de la capa que se
    // desvanece (tirones); se pinta un fotograma fijo.
    frozen: Boolean = false,
    // En pausa no hay bucle de frames: un fotograma fijo.
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val fontSizePx = with(density) { fontSizeSp.sp.toPx() }
        val layout = remember(
            line, nextLineStartMs, maxWidthPx, fontSizePx, maxRows
        ) {
            buildGlowLayout(
                line, nextLineStartMs, maxWidthPx, fontSizePx, maxRows
            )
        }
        // Bucle de frames solo sonando y dentro del verso:
        // en pausa o fuera de la ventana de la línea no se
        // pide ni un frame (chequeo espaciado hasta entrar).
        // Al salir de composición el LaunchedEffect se cancela.
        var frameTick by remember { mutableLongStateOf(0L) }
        LaunchedEffect(line, frozen, isPlaying, offsetMs) {
            if (frozen || !isPlaying) return@LaunchedEffect
            val verseStart = line.timeMs
            val verseEnd = nextLineStartMs
                ?: line.endMs
                ?: line.units.lastOrNull()?.endMs
                ?: (line.timeMs + 10_000L)
            while (true) {
                val posMs = currentPositionMs() + offsetMs
                if (posMs in verseStart..verseEnd) {
                    withFrameNanos { frameTick = it }
                } else {
                    // Fuera del verso: sin frames; se revisa
                    // de vez en cuando por si un seek entra.
                    delay(250)
                }
            }
        }
        val heightDp = with(density) { layout.heightPx.toDp() }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp)
                // TalkBack lee el verso: el canvas solo no
                // dice nada.
                .semantics {
                    contentDescription = line.text
                }
        ) {
            // Leer el tick en fase de dibujo: invalida solo el canvas.
            frameTick
            drawGlowLine(
                canvas = drawContext.canvas.nativeCanvas,
                layout = layout,
                posMs = currentPositionMs() + offsetMs,
                fontSizePx = fontSizePx,
                sungArgb = sungColor.toArgb(),
                dimArgb = dimColor.toArgb(),
                glowArgb = glowColor.toArgb(),
                originX = 0f,
                originY = 0f
            )
        }
    }
}


/**
 * Dibuja la línea con destello en un canvas Android cualquiera:
 * la misma implementación para la pantalla (fase 2) y para los
 * fotogramas del video compartido (fase 3), sin duplicar el
 * efecto. [posMs] ya lleva el offset por canción aplicado.
 */
internal fun drawGlowLine(
    canvas: android.graphics.Canvas,
    layout: GlowLayout,
    posMs: Long,
    fontSizePx: Float,
    sungArgb: Int,
    dimArgb: Int,
    originX: Float,
    originY: Float,
    glowArgb: Int = sungArgb
) {
    val paint = layout.paint
    canvas.save()
    canvas.translate(originX, originY)
    // Pasada 1: base apenas visible (lo que falta por cantar).
    // Muy atenuada a propósito (Dahel): el contraste con lo ya
    // cantado es lo que hace notar el paso del destello.
    paint.color = withAlpha(dimArgb, 0.30f)
    for (g in layout.glyphs) {
        canvas.drawText(g.text, g.x, g.baselineY, paint)
    }
    // Pasada 2: parte cantada recortada por el fill de cada
    // glifo (interpolado dentro de su palabra: continuo).
    // Queda en sungColor con énfasis de contraste (mezcla hacia el
    // acento): tras el destello no vuelve a verse como antes.
    paint.color = blendArgb(sungArgb, glowArgb, 0.35f)
    for (g in layout.glyphs) {
        val fill = fillOf(g, posMs)
        if (fill <= 0f) continue
        if (fill >= 1f) {
            canvas.drawText(g.text, g.x, g.baselineY, paint)
        } else {
            canvas.save()
            canvas.clipRect(
                g.x, g.baselineY - fontSizePx,
                g.x + g.width * fill, g.baselineY + fontSizePx * 0.4f
            )
            canvas.drawText(g.text, g.x, g.baselineY, paint)
            canvas.restore()
        }
    }
    // Pasada 3: brillo de la ola. Cerca del centro (la palabra
    // que suena ahora) el glifo brilla, se eleva y escala
    // ~3,5 % sobre su pivote; la envolvente es gaussiana en
    // el tiempo, así el movimiento no va a saltos.
    for (g in layout.glyphs) {
        val midMs = (g.startMs + g.endMs) / 2f
        val dt = (posMs - midMs) / 190f
        if (dt < -2.5f || dt > 2.5f) continue
        val env = exp(-dt * dt)
        if (env < 0.02f) continue
        paint.color = withAlpha(glowArgb, env)
        val scale = 1f + 0.035f * env
        canvas.save()
        canvas.translate(0f, -fontSizePx * 0.09f * env)
        canvas.scale(scale, scale, g.pivotX, g.baselineY)
        canvas.drawText(g.text, g.x, g.baselineY, paint)
        canvas.restore()
    }
    canvas.restore()
}

private fun fillOf(g: GlowGlyph, posMs: Long): Float = when {
    posMs <= g.startMs -> 0f
    posMs >= g.endMs -> 1f
    else -> (posMs - g.startMs).toFloat() / (g.endMs - g.startMs)
}

private fun withAlpha(argb: Int, alpha: Float): Int {
    // Factor sobre el alfa que ya trae el color, para respetar
    // atenuaciones que ponga quien llama.
    val base = (argb ushr 24) and 0xFF
    val a = (base * alpha.coerceIn(0f, 1f)).toInt()
    return (a shl 24) or (argb and 0x00FFFFFF)
}

/** Mezcla dos ARGB (t=0 -> a, t=1 -> b), alfa de [a]. */
private fun blendArgb(a: Int, b: Int, t: Float): Int {
    fun channel(shift: Int): Int {
        val ca = (a ushr shift) and 0xFF
        val cb = (b ushr shift) and 0xFF
        return (ca + (cb - ca) * t).toInt().coerceIn(0, 255)
    }
    return (a and 0xFF000000.toInt()) or
        (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

/**
 * Énfasis de la letra por contraste con el fondo, no por tema
 * (Dahel: rojo del tema sobre mesh verde se veía mal). De la
 * paleta de la portada (la misma del mesh) y sus variantes
 * aclaradas/oscurecidas se elige el color con mejor relación de
 * contraste WCAG contra el fondo efectivo del mesh (mancha de
 * la paleta sobre el fondo del tema, con su velo). Si ninguno
 * llega a 3:1, entra [fallbackArgb] (blanco/onSurface).
 */
internal fun lyricAccentArgb(
    paletteArgb: List<Int>,
    backgroundArgb: Int,
    fallbackArgb: Int
): Int {
    if (paletteArgb.isEmpty()) return fallbackArgb
    val backgrounds = paletteArgb.map { blob ->
        blendArgb(
            blendArgb(backgroundArgb, blob, 0.6f),
            backgroundArgb, 0.4f
        )
    } + backgroundArgb
    val white = 0xFFFFFFFF.toInt()
    val black = 0xFF000000.toInt()
    val candidates = paletteArgb.flatMap { c ->
        val opaque = c or black
        listOf(
            opaque,
            blendArgb(opaque, white, 0.45f),
            blendArgb(opaque, black, 0.35f)
        )
    }
    val best = candidates.maxByOrNull { candidate ->
        backgrounds.minOf { contrastRatio(candidate, it) }
    } ?: return fallbackArgb
    val bestRatio = backgrounds.minOf { contrastRatio(best, it) }
    return if (bestRatio >= 3.0) best else fallbackArgb
}

private fun relativeLuminance(argb: Int): Double {
    fun channel(shift: Int): Double {
        val c = ((argb ushr shift) and 0xFF) / 255.0
        return if (c <= 0.03928) c / 12.92
        else Math.pow((c + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * channel(16) + 0.7152 * channel(8) +
        0.0722 * channel(0)
}

private fun contrastRatio(a: Int, b: Int): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/**
 * Mide y cachea los glifos de la línea: clusters con BreakIterator
 * (no chars sueltos), ajuste de línea por palabras y centrado por
 * fila, igual que el Text centrado de siempre.
 *
 * Los espacios van solo donde la unidad trae spaceAfter: un
 * proveedor por sílabas (LyricsPlus) parte «diamonds» en unidades
 * sin espacio entre ellas y la palabra se pinta entera. El fill es
 * monótono por posición en el texto: cada unidad termina donde
 * empieza la siguiente (sin huecos entre sílabas ni solapes de
 * coros que dejen letras sin iluminar) y la última se cierra no
 * más tarde del fin de línea / inicio de la siguiente, así la
 * línea activa siempre termina iluminada entera.
 */
internal fun buildGlowLayout(
    line: LrcLine,
    nextLineStartMs: Long?,
    maxWidthPx: Float,
    fontSizePx: Float,
    maxRows: Int = Int.MAX_VALUE
): GlowLayout {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = fontSizePx
        typeface = Typeface.DEFAULT_BOLD
    }
    val metrics = paint.fontMetrics
    val rowHeight = (metrics.descent - metrics.ascent) * 1.18f
    val firstBaseline = -metrics.ascent + fontSizePx * 0.12f
    val spaceWidth = paint.measureText(" ")

    // Ventanas de tiempo normalizadas en orden de texto.
    val lineUnits = line.units
    val bound = listOfNotNull(line.endMs, nextLineStartMs)
        .filter { it > line.timeMs }
        .minOrNull()
    val starts = LongArray(lineUnits.size)
    for (i in lineUnits.indices) {
        var start = lineUnits[i].startMs
        if (i > 0) start = maxOf(start, starts[i - 1])
        if (bound != null) start = minOf(start, bound - 1)
        starts[i] = start
    }
    val ends = LongArray(lineUnits.size)
    for (i in lineUnits.indices) {
        ends[i] = if (i + 1 < lineUnits.size) {
            // Termina donde empieza la siguiente: rellena el hueco
            // entre sílabas y recorta solapes (coros x-bg).
            maxOf(starts[i + 1], starts[i] + 1)
        } else {
            var end = lineUnits[i].endMs ?: bound ?: (starts[i] + 400)
            if (bound != null) end = minOf(end, bound)
            maxOf(end, starts[i] + 1)
        }
    }

    // Glifos por unidad con su tiempo interpolado por ancho.
    data class UnitGlyphs(
        val glyphs: List<GlowGlyph>,
        val width: Float,
        val spaceAfter: Boolean
    )

    val units = mutableListOf<UnitGlyphs>()
    for ((i, unit) in lineUnits.withIndex()) {
        val clusters = clustersOf(unit.text)
        val widths = clusters.map { paint.measureText(it) }
        val totalWidth = widths.sum()
        val glyphs = mutableListOf<GlowGlyph>()
        if (totalWidth > 0f) {
            var acc = 0f
            for ((j, cluster) in clusters.withIndex()) {
                val w = widths[j]
                val startFrac = acc / totalWidth
                val endFrac = (acc + w) / totalWidth
                val span = (ends[i] - starts[i]).toFloat()
                val glyphStart = starts[i] + (span * startFrac).toLong()
                glyphs.add(
                    GlowGlyph(
                        text = cluster,
                        x = acc,
                        baselineY = 0f,
                        width = w,
                        startMs = glyphStart,
                        endMs = maxOf(
                            minOf(
                                starts[i] + (span * endFrac).toLong(),
                                ends[i]
                            ),
                            glyphStart + 1
                        )
                    )
                )
                acc += w
            }
        }
        units.add(UnitGlyphs(glyphs, totalWidth, unit.spaceAfter))
    }

    // Segmentos para ajustar filas: palabras enteras (unidades
    // hasta el siguiente spaceAfter). Solo una palabra que no cabe
    // entera en el ancho se parte, por unidades y en último caso
    // por glifos. spaceBefore marca el espacio real entre palabras.
    data class Segment(
        val glyphs: List<GlowGlyph>,
        val width: Float,
        val spaceBefore: Boolean
    )

    fun segmentOf(
        parts: List<UnitGlyphs>,
        spaceBefore: Boolean
    ): Segment {
        val glyphs = mutableListOf<GlowGlyph>()
        var offset = 0f
        for (part in parts) {
            for (g in part.glyphs) {
                glyphs.add(
                    GlowGlyph(
                        g.text, offset + g.x, 0f, g.width,
                        g.startMs, g.endMs
                    )
                )
            }
            offset += part.width
        }
        return Segment(glyphs, offset, spaceBefore)
    }

    val segments = mutableListOf<Segment>()
    var word = mutableListOf<UnitGlyphs>()
    var wordSpaceBefore = false
    fun flushWord() {
        if (word.isEmpty()) return
        val whole = segmentOf(word, wordSpaceBefore)
        if (whole.width <= maxWidthPx || word.size == 1 &&
            whole.glyphs.size <= 1
        ) {
            segments.add(whole)
        } else {
            // No cabe entera: partir por unidades (y por glifos si
            // una unidad sola sigue sin caber).
            var first = true
            for (part in word) {
                val seg = segmentOf(
                    listOf(part), if (first) wordSpaceBefore else false
                )
                first = false
                if (seg.width <= maxWidthPx) {
                    segments.add(seg)
                } else {
                    var chunk = mutableListOf<GlowGlyph>()
                    var chunkWidth = 0f
                    var chunkSpaceBefore = seg.spaceBefore
                    for (g in seg.glyphs) {
                        if (chunk.isNotEmpty() &&
                            chunkWidth + g.width > maxWidthPx
                        ) {
                            segments.add(
                                Segment(chunk, chunkWidth, chunkSpaceBefore)
                            )
                            chunk = mutableListOf()
                            chunkWidth = 0f
                            chunkSpaceBefore = false
                        }
                        chunk.add(
                            GlowGlyph(
                                g.text, chunkWidth, 0f, g.width,
                                g.startMs, g.endMs
                            )
                        )
                        chunkWidth += g.width
                    }
                    if (chunk.isNotEmpty()) {
                        segments.add(
                            Segment(chunk, chunkWidth, chunkSpaceBefore)
                        )
                    }
                }
            }
        }
        word = mutableListOf()
    }
    for (unit in units) {
        if (word.isEmpty()) wordSpaceBefore = segments.isNotEmpty() ||
            wordSpaceBefore
        word.add(unit)
        if (unit.spaceAfter) {
            flushWord()
            wordSpaceBefore = true
        }
    }
    flushWord()

    // Ajuste por filas entre segmentos (palabras), con espacio
    // solo donde había espacio real.
    val rows = mutableListOf<MutableList<Int>>()
    var row = mutableListOf<Int>()
    var rowWidth = 0f
    for ((i, seg) in segments.withIndex()) {
        val extra = if (row.isEmpty()) seg.width
            else (if (seg.spaceBefore) spaceWidth else 0f) + seg.width
        if (row.isNotEmpty() && rowWidth + extra > maxWidthPx) {
            rows.add(row)
            row = mutableListOf()
            rowWidth = 0f
        }
        rowWidth += if (row.isEmpty()) seg.width
            else (if (seg.spaceBefore) spaceWidth else 0f) + seg.width
        row.add(i)
    }
    if (row.isNotEmpty()) rows.add(row)
    if (rows.isEmpty()) rows.add(mutableListOf())

    // Tope de renglones: si la línea pasa de maxRows, se corta
    // ahí y el último renglón cierra con puntos suspensivos
    // (recortando palabras del final hasta que quepa el «…»).
    if (rows.size > maxRows) {
        val firstOmitted = segments[rows[maxRows].first()]
        val ellipsisWidth = paint.measureText("…")
        while (rows.size > maxRows) rows.removeAt(rows.lastIndex)
        val lastRow = rows.last()
        fun rowWidthOf(indices: List<Int>): Float {
            var w = 0f
            for ((k, segIndex) in indices.withIndex()) {
                if (k > 0 && segments[segIndex].spaceBefore) {
                    w += spaceWidth
                }
                w += segments[segIndex].width
            }
            return w
        }
        while (lastRow.isNotEmpty() &&
            rowWidthOf(lastRow) + ellipsisWidth > maxWidthPx
        ) {
            lastRow.removeAt(lastRow.lastIndex)
        }
        val ellipsisTime = firstOmitted.glyphs.firstOrNull()?.startMs
            ?: 0L
        segments.add(
            Segment(
                listOf(
                    GlowGlyph(
                        "…", 0f, 0f, ellipsisWidth,
                        ellipsisTime, ellipsisTime + 1
                    )
                ),
                ellipsisWidth,
                spaceBefore = false
            )
        )
        lastRow.add(segments.lastIndex)
    }

    // Posición final centrada por fila.
    val all = mutableListOf<GlowGlyph>()
    for ((r, rowSegments) in rows.withIndex()) {
        var width = 0f
        for ((k, segIndex) in rowSegments.withIndex()) {
            if (k > 0 && segments[segIndex].spaceBefore) {
                width += spaceWidth
            }
            width += segments[segIndex].width
        }
        var x = maxOf(0f, (maxWidthPx - width) / 2f)
        val baseline = firstBaseline + r * rowHeight
        for ((k, segIndex) in rowSegments.withIndex()) {
            val seg = segments[segIndex]
            if (k > 0 && seg.spaceBefore) x += spaceWidth
            for (g in seg.glyphs) {
                all.add(
                    GlowGlyph(
                        text = g.text,
                        x = x + g.x,
                        baselineY = baseline,
                        width = g.width,
                        startMs = g.startMs,
                        endMs = g.endMs
                    )
                )
            }
            x += seg.width
        }
    }
    val height = firstBaseline + (rows.size - 1) * rowHeight +
        metrics.descent + fontSizePx * 0.12f
    return GlowLayout(all, height, paint)
}

private fun clustersOf(text: String): List<String> {
    if (text.isEmpty()) return emptyList()
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(text)
    val clusters = mutableListOf<String>()
    var start = iterator.first()
    var end = iterator.next()
    while (end != BreakIterator.DONE) {
        clusters.add(text.substring(start, end))
        start = end
        end = iterator.next()
    }
    return clusters
}
