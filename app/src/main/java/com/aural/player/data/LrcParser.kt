// Parser de archivos .lrc (letras sincronizadas, con tiempos por
// palabra/sílaba en formato enhanced LRC: <mm:ss.mmm>unidad).
package com.aural.player.data

import com.aural.player.shared.LyricInterpolation

/** Unidad con tiempo propio dentro de una línea (palabra o sílaba). */
data class LrcUnit(
    val text: String,
    val startMs: Long,
    val endMs: Long? = null,
    /** ¿Había un espacio tras esta unidad en la línea original? */
    val spaceAfter: Boolean = true
)

data class LrcLine(
    val timeMs: Long,
    val text: String,
    val units: List<LrcUnit> = emptyList(),
    val endMs: Long? = null
) {
    /**
     * La línea trae tiempos por palabra/sílaba utilizables.
     * Un verso de UNA sola palabra trae una sola unidad y
     * también se ilumina con el destello (antes se exigían
     * dos unidades y esos versos quedaban sin animación).
     * Que la letra entera sea palabra por palabra lo decide
     * [LrcParser.isWordSynced], con su criterio más estricto.
     */
    val hasSyllables: Boolean
        get() = units.isNotEmpty()
}

object LrcParser {
    // [mm:ss.xx] o [mm:ss.xxx]
    private val TIME_REGEX = """\[(\d{1,3}):(\d{2})(?:\.(\d{2,3}))?]""".toRegex()
    // <mm:ss.mmm> o <mm:ss.mmm-mm:ss.mmm> (inicio y fin de la unidad)
    private val UNIT_REGEX =
        """<(\d{1,3}):(\d{2})(?:\.(\d{2,3}))?(?:-(\d{1,3}):(\d{2})(?:\.(\d{2,3}))?)?>""".toRegex()
    // [offset:+123] o [offset:-500]: desplaza todos los tiempos.
    private val OFFSET_REGEX = """\[offset:\s*([+-]?\d+)]""".toRegex()
    // [source:BetterLyrics]: fuente que ganó la búsqueda (diagnóstico).
    private val SOURCE_REGEX = """\[source:\s*([^\]]+)]""".toRegex(RegexOption.IGNORE_CASE)

    /** Fuente guardada en la cabecera del .lrc, si la hay. */
    fun parseSource(content: String): String? =
        SOURCE_REGEX.find(content)?.groupValues?.get(1)?.trim()
            ?.takeIf { it.isNotBlank() }

    private fun stampMs(min: String, sec: String, frac: String): Long {
        val m = min.toLongOrNull() ?: return 0L
        val s = sec.toLongOrNull() ?: return 0L
        val ms = when (frac.length) {
            2 -> frac.toLongOrNull()?.times(10) ?: 0L
            3 -> frac.toLongOrNull() ?: 0L
            1 -> frac.toLongOrNull()?.times(100) ?: 0L
            else -> 0L
        }
        return m * 60_000 + s * 1_000 + ms
    }

    /**
     * Parsea el contenido de un .lrc y devuelve las líneas ordenadas
     * por tiempo. Las etiquetas <mm:ss.mmm> de enhanced LRC se
     * convierten en unidades con tiempo propio; el texto visible de
     * la línea se reconstruye sin etiquetas. Compatible con los
     * .lrc de siempre (sin unidades).
     */
    fun parse(content: String): List<LrcLine> {
        // Etiqueta [offset:±ms] del formato .lrc: desplaza todos los
        // tiempos (algunas letras vienen temporizadas para otra
        // versión de la canción y sin esto el desfase es fijo).
        val offsetMs = OFFSET_REGEX.find(content)
            ?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val lines = mutableListOf<LrcLine>()
        for (rawLine in content.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            // Puede tener múltiples timestamps en una línea: [00:12.00][00:15.00]Texto
            val matches = TIME_REGEX.findAll(line).toList()
            if (matches.isEmpty()) continue

            val body = TIME_REGEX.replace(line, "")
            val units = parseUnits(body, offsetMs)
            val text = if (units.isNotEmpty()) {
                buildString {
                    for (u in units) {
                        append(u.text)
                        if (u.spaceAfter) append(' ')
                    }
                }.trim()
            } else {
                UNIT_REGEX.replace(body, "").trim()
            }
            if (text.isEmpty()) continue
            // Basura de APIs que devuelven el null como texto: una línea
            // que es solo "null" no es letra (también sana archivos
            // guardados con ese contenido en versiones anteriores).
            if (text.equals("null", ignoreCase = true)) continue

            for (m in matches) {
                val timeMs = (stampMs(
                    m.groupValues[1], m.groupValues[2], m.groupValues[3]
                ) + offsetMs).coerceAtLeast(0)
                lines.add(LrcLine(timeMs, text, units))
            }
        }
        return lines.sortedBy { it.timeMs }
    }

    /** Unidades <tiempo>texto de una línea enhanced LRC. */
    private fun parseUnits(body: String, offsetMs: Long): List<LrcUnit> {
        val matches = UNIT_REGEX.findAll(body).toList()
        if (matches.isEmpty()) return emptyList()
        val units = mutableListOf<LrcUnit>()
        for ((i, m) in matches.withIndex()) {
            val segEnd = if (i + 1 < matches.size) matches[i + 1].range.first
                else body.length
            val segment = body.substring(m.range.last + 1, segEnd)
            val unitText = segment.trim()
            if (unitText.isEmpty()) continue
            val start = (stampMs(
                m.groupValues[1], m.groupValues[2], m.groupValues[3]
            ) + offsetMs).coerceAtLeast(0)
            val end = if (m.groupValues[4].isNotEmpty()) {
                (stampMs(
                    m.groupValues[4], m.groupValues[5], m.groupValues[6]
                ) + offsetMs).coerceAtLeast(start)
            } else null
            units.add(
                LrcUnit(
                    text = unitText,
                    startMs = start,
                    endMs = end,
                    spaceAfter = segment.endsWith(" ") || segment.endsWith("\t")
                )
            )
        }
        return units
    }

    /**
     * Dado el tiempo actual de reproducción, devuelve el índice de la línea activa.
     */
    fun currentIndex(lines: List<LrcLine>, positionMs: Long): Int {
        var idx = -1
        for (i in lines.indices) {
            if (lines[i].timeMs <= positionMs) idx = i
            else break
        }
        return idx.coerceAtLeast(0)
    }

    /**
     * Línea activa con el ajuste de sincronía del usuario aplicado.
     * Signo: + adelanta la letra (si va atrasada), − la atrasa (si va
     * adelantada). Es el único sitio donde se aplica el offset: Now
     * Playing, la pantalla de Letras y Karaoke lo comparten para no
     * desincronizarse entre sí. El audio nunca se toca.
     */
    fun currentIndexWithOffset(
        lines: List<LrcLine>,
        positionMs: Long,
        userOffsetMs: Int
    ): Int = currentIndex(lines, positionMs + userOffsetMs)

    /**
     * ¿La letra está sincronizada de verdad? Una letra plana (respaldo
     * de lyrics.ovh) trae todas las líneas en [00:00.00]: sin tiempos
     * distintos no hay línea activa que seguir.
     */
    fun isSynced(lines: List<LrcLine>): Boolean =
        lines.map { it.timeMs }.toSet().size >= 2

    /**
     * ¿La letra es palabra por palabra de verdad? Criterio
     * estricto para la canción entera: al menos tres versos
     * con dos o más unidades en tiempos distintos. Así una
     * letra por línea disfrazada con una unidad por verso no
     * pasa por destello, aunque un verso suelto de una
     * palabra sí se ilumine dentro de una letra que lo es.
     */
    fun isWordSynced(lines: List<LrcLine>): Boolean =
        lines.count { line ->
            line.units.size >= 2 &&
                line.units.map { it.startMs }.toSet().size >= 2
        } >= 3

    /**
     * Destello aproximado (1.6.0): reparte el tiempo de cada
     * verso por línea entre sus palabras (ver
     * [LyricInterpolation] en shared) para pintar el destello
     * cuando no hay palabra por palabra real. Es estimación,
     * nunca sincronía real: quien lo usa lo marca como
     * aproximado y solo lo aplica si [isWordSynced] es falso
     * y la letra sí está sincronizada por línea. Los versos
     * que ya traen unidades reales se quedan como están, y
     * texto y tiempos de verso no cambian (la traducción y
     * el toque para saltar siguen alineados).
     */
    fun interpolatedLines(lines: List<LrcLine>): List<LrcLine> =
        lines.mapIndexed { index, line ->
            if (line.units.isNotEmpty()) {
                line
            } else {
                val words = LyricInterpolation.words(
                    lineText = line.text,
                    lineStartMs = line.timeMs,
                    nextLineStartMs = lines
                        .getOrNull(index + 1)?.timeMs
                )
                if (words.isEmpty()) {
                    line
                } else {
                    line.copy(
                        units = words.map { word ->
                            LrcUnit(
                                text = word.text,
                                startMs = word.startMs,
                                endMs = word.endMs,
                                spaceAfter = word.spaceAfter
                            )
                        },
                        // Cierra el verso donde termina el
                        // reparto: en un hueco instrumental el
                        // destello no se estira hasta el verso
                        // siguiente.
                        endMs = words.last().endMs
                    )
                }
            }
        }
}
