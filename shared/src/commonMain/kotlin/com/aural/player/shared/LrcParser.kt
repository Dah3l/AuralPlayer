// Parser de archivos .lrc (letras sincronizadas)
// (Migración fase 3b: copia compartida; la app Android sigue usando su
// copia hasta el re-cableado.)
package com.aural.player.shared

/** Unidad con tiempo real (palabra/sílaba) de una letra enhanced. */
data class LrcUnit(
    val text: String,
    val startMs: Long,
    val endMs: Long? = null,
    val spaceAfter: Boolean = true
)

data class LrcLine(
    val timeMs: Long,
    val text: String,
    /** Tiempos reales por palabra; vacío = solo línea (destello aproximado). */
    val units: List<LrcUnit> = emptyList()
) {
    val hasRealWordSync: Boolean get() = units.size >= 2
}

object LrcParser {
    // [mm:ss.xx] o [mm:ss.xxx]
    private val TIME_REGEX = """\[(\d{1,3}):(\d{2})(?:\.(\d{2,3}))?]""".toRegex()
    private val UNIT_REGEX =
        """<(\d{1,3}):(\d{2})(?:\.(\d{2,3}))?(?:-(\d{1,3}):(\d{2})(?:\.(\d{2,3}))?)?>([^<]*)""".toRegex()

    private fun stampMs(min: String, sec: String, frac: String): Long {
        val ms = when (frac.length) {
            2 -> frac.toLongOrNull()?.times(10) ?: 0
            3 -> frac.toLongOrNull() ?: 0
            else -> 0
        }
        return (min.toLongOrNull() ?: 0) * 60_000 +
            (sec.toLongOrNull() ?: 0) * 1_000 + ms
    }

    /**
     * Parsea el contenido de un .lrc y devuelve las líneas ordenadas por tiempo.
     * Solo extrae el texto — los tiempos se usan internamente para sincronizar.
     */
    fun parse(content: String): List<LrcLine> {
        val lines = mutableListOf<LrcLine>()
        for (rawLine in content.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            // Puede tener múltiples timestamps en una línea: [00:12.00][00:15.00]Texto
            val matches = TIME_REGEX.findAll(line).toList()
            if (matches.isEmpty()) continue

            val body = TIME_REGEX.replace(line, "").trim()
            // Enhanced LRC: <mm:ss.xx>palabra — tiempos reales.
            val units = UNIT_REGEX.findAll(body).mapNotNull { u ->
                val word = u.groupValues[7]
                if (word.isBlank()) null else LrcUnit(
                    text = word.trim(),
                    startMs = stampMs(u.groupValues[1], u.groupValues[2], u.groupValues[3]),
                    endMs = if (u.groupValues[4].isNotEmpty())
                        stampMs(u.groupValues[4], u.groupValues[5], u.groupValues[6]) else null,
                    spaceAfter = word.endsWith(" ") || word.endsWith("\t")
                )
            }.toList()
            val text = if (units.isNotEmpty())
                units.joinToString("") { it.text + if (it.spaceAfter) " " else "" }.trim()
            else body.replace(UNIT_REGEX, "").trim()
            if (text.isEmpty()) continue
            // Basura de APIs que devuelven el null como texto: una línea
            // que es solo "null" no es letra (también sana archivos
            // guardados con ese contenido en versiones anteriores).
            if (text.equals("null", ignoreCase = true)) continue

            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: continue
                val sec = m.groupValues[2].toLongOrNull() ?: continue
                val fracStr = m.groupValues[3]
                val ms = when (fracStr.length) {
                    2 -> fracStr.toLongOrNull()?.times(10) ?: 0
                    3 -> fracStr.toLongOrNull() ?: 0
                    else -> 0
                }
                val timeMs = min * 60_000 + sec * 1_000 + ms
                lines.add(LrcLine(timeMs, text, units))
            }
        }
        return lines.sortedBy { it.timeMs }
    }

    /**
     * Dado el tiempo actual de reproducción, devuelve el índice de la línea activa.
     */
    /** Índice activo con offset de sincronía: + adelanta la letra. */
    fun currentIndexWithOffset(lines: List<LrcLine>, positionMs: Long, offsetMs: Int): Int =
        currentIndex(lines, positionMs + offsetMs)

    fun currentIndex(lines: List<LrcLine>, positionMs: Long): Int {
        var idx = -1
        for (i in lines.indices) {
            if (lines[i].timeMs <= positionMs) idx = i
            else break
        }
        return idx.coerceAtLeast(0)
    }
}
