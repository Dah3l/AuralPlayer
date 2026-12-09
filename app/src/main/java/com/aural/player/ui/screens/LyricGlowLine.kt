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
import androidx.compose.ui.unit.sp
import com.aural.player.data.LrcLine
import java.text.BreakIterator
import kotlin.math.exp

/** Glifo cacheado: caja, pivote, línea base y ventana de tiempo. */
private class GlowGlyph(
    val text: String,
    var x: Float,
    val baselineY: Float,
    val width: Float,
    val startMs: Long,
    val endMs: Long
) {
    val pivotX: Float get() = x + width / 2f
}

private class GlowLayout(
    val glyphs: List<GlowGlyph>,
    val heightPx: Float,
    val paint: Paint
)

@Composable
fun LyricGlowLine(
    line: LrcLine,
    currentPositionMs: () -> Long,
    offsetMs: Int,
    sungColor: Color,
    dimColor: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val fontSizePx = with(density) { 22.sp.toPx() }
        val layout = remember(line, maxWidthPx, fontSizePx) {
            buildGlowLayout(line, maxWidthPx, fontSizePx)
        }
        // Bucle de frames solo mientras esta línea está en pantalla:
        // al salir de composición el LaunchedEffect se cancela.
        var frameTick by remember { mutableLongStateOf(0L) }
        LaunchedEffect(line) {
            while (true) {
                withFrameNanos { frameTick = it }
            }
        }
        val heightDp = with(density) { layout.heightPx.toDp() }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp)
        ) {
            // Leer el tick en fase de dibujo: invalida solo el canvas.
            frameTick
            val posMs = currentPositionMs() + offsetMs
            val paint = layout.paint
            val sungArgb = sungColor.toArgb()
            val dimArgb = dimColor.toArgb()
            val canvas = drawContext.canvas.nativeCanvas

            // Pasada 1: base atenuada (lo que falta por cantar).
            paint.color = withAlpha(dimArgb, 0.55f)
            for (g in layout.glyphs) {
                canvas.drawText(g.text, g.x, g.baselineY, paint)
            }
            // Pasada 2: parte cantada recortada por el fill de cada
            // glifo (interpolado dentro de su palabra: continuo).
            paint.color = sungArgb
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
                paint.color = withAlpha(sungArgb, env)
                val scale = 1f + 0.035f * env
                canvas.save()
                canvas.translate(0f, -fontSizePx * 0.09f * env)
                canvas.scale(scale, scale, g.pivotX, g.baselineY)
                canvas.drawText(g.text, g.x, g.baselineY, paint)
                canvas.restore()
            }
        }
    }
}

private fun fillOf(g: GlowGlyph, posMs: Long): Float = when {
    posMs <= g.startMs -> 0f
    posMs >= g.endMs -> 1f
    else -> (posMs - g.startMs).toFloat() / (g.endMs - g.startMs)
}

private fun withAlpha(argb: Int, alpha: Float): Int {
    val a = (alpha.coerceIn(0f, 1f) * 255f).toInt()
    return (a shl 24) or (argb and 0x00FFFFFF)
}

/**
 * Mide y cachea los glifos de la línea: clusters con BreakIterator
 * (no chars sueltos), ajuste de línea por unidad y centrado por
 * fila, igual que el Text centrado de siempre.
 */
private fun buildGlowLayout(
    line: LrcLine,
    maxWidthPx: Float,
    fontSizePx: Float
): GlowLayout {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = fontSizePx
        typeface = Typeface.DEFAULT_BOLD
    }
    val metrics = paint.fontMetrics
    val rowHeight = (metrics.descent - metrics.ascent) * 1.18f
    val firstBaseline = -metrics.ascent + fontSizePx * 0.12f
    val spaceWidth = paint.measureText(" ")

    // Glifos por unidad con su tiempo interpolado por ancho.
    data class UnitGlyphs(val glyphs: List<GlowGlyph>, val width: Float)

    val units = mutableListOf<UnitGlyphs>()
    val lineUnits = line.units
    for ((i, unit) in lineUnits.withIndex()) {
        val unitEnd = unit.endMs
            ?: lineUnits.getOrNull(i + 1)?.startMs
            ?: line.endMs
            ?: (unit.startMs + 400)
        val end = maxOf(unitEnd, unit.startMs + 80)
        val clusters = clustersOf(unit.text)
        val widths = clusters.map { paint.measureText(it) }
        val totalWidth = widths.sum()
        if (totalWidth <= 0f) continue
        val glyphs = mutableListOf<GlowGlyph>()
        var acc = 0f
        for ((j, cluster) in clusters.withIndex()) {
            val w = widths[j]
            val startFrac = acc / totalWidth
            val endFrac = (acc + w) / totalWidth
            val span = (end - unit.startMs).toFloat()
            glyphs.add(
                GlowGlyph(
                    text = cluster,
                    x = acc,
                    baselineY = 0f,
                    width = w,
                    startMs = unit.startMs + (span * startFrac).toLong(),
                    endMs = maxOf(
                        unit.startMs + (span * endFrac).toLong(),
                        unit.startMs + (span * startFrac).toLong() + 1
                    )
                )
            )
            acc += w
        }
        units.add(UnitGlyphs(glyphs, totalWidth))
    }

    // Ajuste por filas: se corta entre unidades (palabra/sílaba).
    val rows = mutableListOf<MutableList<Int>>()
    var row = mutableListOf<Int>()
    var rowWidth = 0f
    for ((i, u) in units.withIndex()) {
        val extra = if (row.isEmpty()) u.width else spaceWidth + u.width
        if (row.isNotEmpty() && rowWidth + extra > maxWidthPx) {
            rows.add(row)
            row = mutableListOf()
            rowWidth = 0f
        }
        if (row.isNotEmpty()) rowWidth += spaceWidth
        rowWidth += u.width
        row.add(i)
    }
    if (row.isNotEmpty()) rows.add(row)
    if (rows.isEmpty()) rows.add(mutableListOf())

    // Posición final centrada por fila.
    val all = mutableListOf<GlowGlyph>()
    for ((r, rowUnits) in rows.withIndex()) {
        val width = rowUnits.sumOf { units[it].width.toDouble() }.toFloat() +
            spaceWidth * maxOf(0, rowUnits.size - 1)
        var x = maxOf(0f, (maxWidthPx - width) / 2f)
        val baseline = firstBaseline + r * rowHeight
        for ((k, unitIndex) in rowUnits.withIndex()) {
            if (k > 0) x += spaceWidth
            for (g in units[unitIndex].glyphs) {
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
            x += units[unitIndex].width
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
