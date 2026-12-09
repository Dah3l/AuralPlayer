// Letras con sincronía por palabra/sílaba (fase 1: datos).
// Proveedores sin clave en archivos propios (BetterLyrics,
// BiniLyrics, LyricsPlus, Unison); aquí vive lo común: HTTP simple
// con timeout, parser TTML, saneado y serialización a enhanced LRC
// para guardar en el mismo .lrc por canción de siempre.
// Código propio: de LastWave solo se tomó la idea, nada de código.
package com.aural.player.data

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Resultado de una búsqueda de letra lista para guardar. */
data class LyricsResult(
    val content: String,
    val source: String,
    val wordSync: Boolean
)

/** Letra word-sync ya parseada, antes de serializar. */
data class WordLyricsData(
    val lines: List<LrcLine>,
    val source: String
)

internal object WordLyricsHttp {
    private const val TIMEOUT_MS = 4000
    private const val MAX_BYTES = 2_000_000

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    /** GET con timeout corto; null ante cualquier fallo (nunca bloquea). */
    fun get(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(urlStr).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", "AuralPlayer/1.0")
            conn.setRequestProperty("Accept", "application/json, text/xml, */*")
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.instanceFollowRedirects = true
            if (conn.responseCode != 200) return null
            val bytes = conn.inputStream.readBytes()
            if (bytes.size > MAX_BYTES) return null
            String(bytes, Charsets.UTF_8)
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}

internal object WordLyricsSanitize {
    // Créditos y basura típica que algunos proveedores cuelan como
    // líneas de letra. Anclado al inicio para no borrar versos.
    private val junkPatterns = listOf(
        Regex("""^\s*(lyrics?|letra)\s+(by|por)\s*[:\-]""", RegexOption.IGNORE_CASE),
        Regex("""^\s*(written|composed|produced|arranged|performed)\s+by\s*[:\-]""", RegexOption.IGNORE_CASE),
        Regex("""^\s*(songwriters?|composers?|producers?|credits?|créditos)\s*[:\-]""", RegexOption.IGNORE_CASE),
        Regex("""^\s*(source|fuente|synced\s+by|sincronizado\s+por)\s*[:\-]""", RegexOption.IGNORE_CASE),
        Regex("""^\s*(©|\(c\)|copyright)\b""", RegexOption.IGNORE_CASE),
        Regex("""all rights reserved""", RegexOption.IGNORE_CASE),
        Regex("""^\s*(betterlyrics|binilyrics|lyricsplus|unison|lrclib|musixmatch|genius)\s*$""", RegexOption.IGNORE_CASE)
    )

    fun isJunk(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty() || t.equals("null", ignoreCase = true)) return true
        return junkPatterns.any { it.containsMatchIn(t) }
    }

    /** Quita líneas de créditos/basura y ordena por tiempo. */
    fun clean(lines: List<LrcLine>): List<LrcLine> =
        lines.filter { !isJunk(it.text) }.sortedBy { it.timeMs }

    /** Saneado de un .lrc ya serializado (LRCLIB/plana). */
    fun cleanLrc(content: String): String =
        content.lines().filter { raw ->
            val text = raw.replace(Regex("""^\s*(\[[^\]]*])+\s*"""), "")
            text.isBlank() || !isJunk(text)
        }.joinToString("\n")
}

internal object WordLyricsValidate {
    /**
     * ¿La letra parseada es word-sync de verdad y cuadra con la
     * duración? Sin esto, un match equivocado o line-sync disfrazado
     * ganaría la carrera y taparía a LRCLIB.
     */
    fun isUsable(lines: List<LrcLine>, durationSec: Int?): Boolean {
        if (lines.size < 3) return false
        if (lines.count { it.hasSyllables } < 3) return false
        if (lines.sumOf { it.units.size } < 10) return false
        val distinct = lines.map { it.timeMs }.toSet().size
        if (distinct < 3) return false
        if (durationSec != null && durationSec > 0) {
            val lastMs = lines.maxOf { it.timeMs }
            // La última línea no puede caer muy pasado el final.
            if (lastMs > durationSec * 1000L + 45_000L) return false
        }
        return true
    }
}

internal object EnhancedLrcWriter {
    private fun stamp(ms: Long): String {
        val safe = ms.coerceAtLeast(0)
        val min = safe / 60_000
        val sec = (safe % 60_000) / 1_000
        val milli = safe % 1_000
        return "%02d:%02d.%03d".format(java.util.Locale.US, min, sec, milli)
    }

    /**
     * Serializa a enhanced LRC con la fuente en cabecera: el mismo
     * archivo .lrc por canción de siempre guarda también la fuente
     * ganadora y los tiempos por unidad.
     */
    fun write(lines: List<LrcLine>, source: String): String {
        val sb = StringBuilder()
        sb.append("[source:").append(source.replace("]", "")).append("]\n")
        for (line in lines) {
            sb.append('[').append(stamp(line.timeMs)).append(']')
            if (line.units.isEmpty()) {
                sb.append(line.text)
            } else {
                for (u in line.units) {
                    sb.append('<').append(stamp(u.startMs))
                    if (u.endMs != null && u.endMs > u.startMs) {
                        sb.append('-').append(stamp(u.endMs))
                    }
                    sb.append('>').append(u.text)
                    if (u.spaceAfter) sb.append(' ')
                }
            }
            sb.append('\n')
        }
        return sb.toString().trimEnd()
    }
}

/**
 * Parser TTML propio (Apple Music / BetterLyrics / BiniLyrics /
 * Unison): líneas <p begin end> con unidades <span begin end>.
 * Sin librerías: tokenizador simple sobre el cuerpo del documento.
 * Las traducciones de la cabecera se ignoran; los coros de fondo
 * (ttm:role="x-bg") se incluyen como unidades de la línea.
 */
internal object TtmlParser {

    private val P_REGEX = Regex(
        """<(?:\w+:)?p\b([^>]*)>(.*?)</(?:\w+:)?p>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    private val TOKEN_REGEX = Regex(
        """<(/?)(?:\w+:)?span\b([^>]*)>|([^<]+)""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    private val TAG_REGEX = Regex("""<[^>]+>""")

    fun parse(ttml: String): List<LrcLine> {
        val bodyStart = ttml.indexOf("<body", ignoreCase = true)
        val doc = if (bodyStart >= 0) ttml.substring(bodyStart) else ttml
        val lines = mutableListOf<LrcLine>()
        for (p in P_REGEX.findAll(doc)) {
            val pAttrs = p.groupValues[1]
            if (attr(pAttrs, "role")?.contains("translation", true) == true) continue
            val inner = p.groupValues[2]
            val units = mutableListOf<LrcUnit>()
            val plain = StringBuilder()
            // Pila de spans abiertos: (inicio, fin, esTraducción)
            val stack = mutableListOf<Triple<Long?, Long?, Boolean>>()
            for (tok in TOKEN_REGEX.findAll(inner)) {
                val textNode = tok.groupValues[3]
                if (textNode.isNotEmpty()) {
                    val decoded = decodeEntities(textNode)
                    if (stack.any { it.third }) continue
                    plain.append(decoded)
                    val timed = stack.lastOrNull { it.first != null }
                    if (timed != null && decoded.isNotBlank()) {
                        units.add(
                            LrcUnit(
                                text = decoded.trim(),
                                startMs = timed.first!!,
                                endMs = timed.second,
                                spaceAfter = decoded.endsWith(" ") ||
                                    decoded.endsWith("\t") ||
                                    decoded.endsWith("\n")
                            )
                        )
                    } else if (decoded.isBlank() && units.isNotEmpty()) {
                        // Espacio entre spans: separa la unidad anterior.
                        val last = units.last()
                        if (!last.spaceAfter) {
                            units[units.lastIndex] = last.copy(spaceAfter = true)
                        }
                    }
                    continue
                }
                val closing = tok.groupValues[1] == "/"
                if (closing) {
                    if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
                } else {
                    val attrs = tok.groupValues[2]
                    val role = attr(attrs, "role") ?: ""
                    stack.add(
                        Triple(
                            parseTime(attr(attrs, "begin")),
                            parseTime(attr(attrs, "end")),
                            role.contains("translation", true) ||
                                role.contains("romanization", true)
                        )
                    )
                }
            }
            val text = plain.toString().replace(Regex("""\s+"""), " ").trim()
            if (text.isEmpty()) continue
            val lineStart = parseTime(attr(pAttrs, "begin"))
                ?: units.firstOrNull()?.startMs ?: continue
            val lineEnd = parseTime(attr(pAttrs, "end"))
                ?: units.lastOrNull()?.endMs
            // Unidades sin fin: heredan el inicio de la siguiente.
            val fixedUnits = units.mapIndexed { i, u ->
                if (u.endMs != null) u
                else u.copy(
                    endMs = units.getOrNull(i + 1)?.startMs ?: lineEnd
                )
            }
            lines.add(LrcLine(lineStart, text, fixedUnits, lineEnd))
        }
        return lines.sortedBy { it.timeMs }
    }

    private fun attr(attrs: String, name: String): String? {
        val m = Regex(
            """(?:\w+:)?$name\s*=\s*"([^"]*)"""",
            RegexOption.IGNORE_CASE
        ).find(attrs) ?: Regex(
            """(?:\w+:)?$name\s*=\s*'([^']*)'""",
            RegexOption.IGNORE_CASE
        ).find(attrs)
        return m?.groupValues?.get(1)
    }

    /** "1:02:03.456", "0:12.345", "12.345s", "12345ms" → ms. */
    fun parseTime(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val v = raw.trim()
        return try {
            when {
                v.endsWith("ms") -> v.dropLast(2).toDouble().toLong()
                v.endsWith("s") -> (v.dropLast(1).toDouble() * 1000).toLong()
                v.contains(":") -> {
                    val parts = v.split(":")
                    var total = 0.0
                    for (part in parts) total = total * 60 + part.toDouble()
                    (total * 1000).toLong()
                }
                else -> (v.toDouble() * 1000).toLong()
            }
        } catch (e: Exception) {
            null
        }
    }

    fun decodeEntities(s: String): String = s
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&#39;", "'")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")

    /** Quita etiquetas residuales de un fragmento. */
    fun stripTags(s: String): String =
        decodeEntities(TAG_REGEX.replace(s, ""))
}
