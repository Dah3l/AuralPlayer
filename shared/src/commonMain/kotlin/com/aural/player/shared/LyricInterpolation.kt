// Destello aproximado sobre letra por línea (1.6.0, racha 1):
// las fuentes palabra por palabra apenas cubren español, así
// que una letra sincronizada por línea puede repartir el
// tiempo de cada verso entre sus palabras para que el
// destello avance palabra a palabra de forma creíble.
//
// Es una ESTIMACIÓN, nunca sincronía real: quien la usa la
// marca como aproximada (micrófono atenuado con tilde, aviso
// en la hoja de fuentes) y solo rellena cuando no hay letra
// palabra por palabra real guardada. Cálculo en el teléfono,
// sin descargar nada ni gastar datos. Lógica pura en shared
// para que Android y PC compartan el mismo reparto.
package com.aural.player.shared

/** Palabra de un verso con su ventana de tiempo estimada. */
data class InterpolatedLyricWord(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    /** ¿Había un espacio tras esta palabra en el verso? */
    val spaceAfter: Boolean = true
)

object LyricInterpolation {

    /**
     * Reparte el tiempo del verso entre sus palabras.
     *
     * [lineStartMs] es el inicio del verso y [nextLineStartMs]
     * el del siguiente (null en el último). Cada palabra pesa
     * por su longitud (letras y dígitos) con una base para que
     * las cortas no desaparezcan, y la puntuación añade la
     * pausa natural: coma y punto y coma pausan un poco, el
     * final de frase pausa más. Así el destello no avanza
     * como metrónomo sino como se canta.
     *
     * Si el hueco hasta el verso siguiente es enorme
     * (instrumental), el reparto no se estira por todo el
     * hueco: se acota a un tiempo cantable según el número
     * de palabras y la línea queda iluminada esperando.
     * Sin hueco conocido (último verso o tiempos repetidos)
     * se estima ese mismo tiempo cantable.
     */
    fun words(
        lineText: String,
        lineStartMs: Long,
        nextLineStartMs: Long?
    ): List<InterpolatedLyricWord> {
        val tokens = lineText.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()

        val singableMs = (tokens.size * 560L)
            .coerceIn(900L, 8_000L)
        val gapMs = nextLineStartMs?.minus(lineStartMs)
        val durationMs = when {
            gapMs == null || gapMs <= 0L -> singableMs
            else -> minOf(
                gapMs,
                maxOf(singableMs * 3 / 2, 1_200L)
            )
        }.coerceAtLeast(tokens.size.toLong())

        val weights = tokens.map { weightOf(it) }
        val totalWeight = weights.sum().toDouble()
        val result = mutableListOf<InterpolatedLyricWord>()
        var accWeight = 0.0
        for ((i, token) in tokens.withIndex()) {
            val start = lineStartMs +
                (durationMs * accWeight / totalWeight).toLong()
            accWeight += weights[i]
            val end = if (i == tokens.lastIndex) {
                lineStartMs + durationMs
            } else {
                lineStartMs +
                    (durationMs * accWeight / totalWeight).toLong()
            }
            result.add(
                InterpolatedLyricWord(
                    text = token,
                    startMs = start,
                    endMs = maxOf(end, start + 1),
                    spaceAfter = i != tokens.lastIndex
                )
            )
        }
        return result
    }

    /** Peso de una palabra: longitud + pausa de puntuación. */
    private fun weightOf(token: String): Double {
        val letters = token.count { it.isLetterOrDigit() }
        var weight = 2.0 + letters
        // La puntuación que cierra se mira sin comillas ni
        // paréntesis de cierre pegados («...», (bis), etc.).
        val tail = token.trimEnd('"', '\'', '»', ')', ']', '”', '’')
        weight += when {
            tail.endsWith("...") || tail.endsWith("…") -> 5.0
            tail.endsWith('.') || tail.endsWith('!') ||
                tail.endsWith('?') -> 5.0
            tail.endsWith(',') || tail.endsWith(';') ||
                tail.endsWith(':') -> 3.0
            else -> 0.0
        }
        return weight
    }
}
