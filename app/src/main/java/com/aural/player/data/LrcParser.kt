// Parser de archivos .lrc (letras sincronizadas)
package com.aural.player.data

data class LrcLine(
    val timeMs: Long,
    val text: String
)

object LrcParser {
    // [mm:ss.xx] o [mm:ss.xxx]
    private val TIME_REGEX = """\[(\d{1,3}):(\d{2})(?:\.(\d{2,3}))?]""".toRegex()
    // [offset:+123] o [offset:-500]: desplaza todos los tiempos.
    private val OFFSET_REGEX = """\[offset:\s*([+-]?\d+)\]""".toRegex()

    /**
     * Parsea el contenido de un .lrc y devuelve las líneas ordenadas por tiempo.
     * Solo extrae el texto — los tiempos se usan internamente para sincronizar.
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

            val text = TIME_REGEX.replace(line, "").trim()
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
                val timeMs = (min * 60_000 + sec * 1_000 + ms + offsetMs).coerceAtLeast(0)
                lines.add(LrcLine(timeMs, text))
            }
        }
        return lines.sortedBy { it.timeMs }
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
}
