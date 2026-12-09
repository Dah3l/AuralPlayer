// LyricsPlus / YouLy+ (lyricsplus.prjktla.my.id): JSON con tiempos
// por sílaba/palabra. El payload varía según el proveedor interno
// que gane su propia carrera (syllabus/words/element), así que el
// parser es tolerante: busca recursivamente el arreglo de líneas.
package com.aural.player.data

import org.json.JSONArray
import org.json.JSONObject

object LyricsPlusClient {

    const val SOURCE = "LyricsPlus"

    fun fetch(
        artist: String,
        track: String,
        album: String?,
        durationSec: Int?
    ): WordLyricsData? {
        val q = "title=${WordLyricsHttp.enc(track)}" +
            "&artist=${WordLyricsHttp.enc(artist)}" +
            "&album=${WordLyricsHttp.enc(album ?: "")}" +
            "&duration=${durationSec ?: 0}"
        val urls = listOf(
            "https://lyricsplus.prjktla.my.id/v2/lyrics/get?$q",
            "https://lyricsplus.binimum.org/v2/lyrics/get?$q"
        )
        for (url in urls) {
            val body = WordLyricsHttp.get(url) ?: continue
            val lines = parseBody(body, durationSec) ?: continue
            val clean = WordLyricsSanitize.clean(lines)
            if (WordLyricsValidate.isUsable(clean, durationSec)) {
                return WordLyricsData(clean, SOURCE)
            }
        }
        return null
    }

    private fun parseBody(body: String, durationSec: Int?): List<LrcLine>? {
        // A veces el espejo devuelve TTML directo.
        if (body.contains("<tt", ignoreCase = true)) {
            return TtmlParser.parse(body)
        }
        val root = try {
            JSONObject(body)
        } catch (e: Exception) {
            return null
        }
        // TTML incrustado en JSON.
        findString(root, listOf("ttml"))?.let { ttml ->
            if (ttml.contains("<tt", true)) return TtmlParser.parse(ttml)
        }
        val lineArray = findLineArray(root) ?: return null
        val lines = mutableListOf<LrcLine>()
        for (i in 0 until lineArray.length()) {
            val obj = lineArray.optJSONObject(i) ?: continue
            parseLine(obj, durationSec)?.let { lines.add(it) }
        }
        return lines.takeIf { it.isNotEmpty() }
    }

    private fun parseLine(obj: JSONObject, durationSec: Int?): LrcLine? {
        val unitArray = listOf("syllabus", "syllables", "words", "parts", "element", "tokens")
            .firstNotNullOfOrNull { key -> obj.optJSONArray(key) }
        val units = mutableListOf<LrcUnit>()
        if (unitArray != null) {
            for (i in 0 until unitArray.length()) {
                val u = unitArray.optJSONObject(i) ?: continue
                val text = listOf("text", "word", "syllable", "content")
                    .firstNotNullOfOrNull { key ->
                        u.optString(key, "").takeIf { it.isNotBlank() }
                    } ?: continue
                val start = timeField(u, durationSec) ?: continue
                val end = endField(u, start, durationSec)
                units.add(
                    LrcUnit(
                        text = TtmlParser.stripTags(text).trim(),
                        startMs = start,
                        endMs = end,
                        spaceAfter = text.endsWith(" ")
                    )
                )
            }
        }
        val payloadText = listOf("text", "line", "lyrics", "content")
            .firstNotNullOfOrNull { key ->
                obj.optString(key, "").takeIf { it.isNotBlank() }
            }?.let { TtmlParser.stripTags(it).trim() }
        val lineText = payloadText
            ?: units.joinToString(" ") { it.text }.trim()
        if (lineText.isBlank()) return null
        val start = timeField(obj, durationSec)
            ?: units.firstOrNull()?.startMs ?: return null
        val end = endField(obj, start, durationSec)
            ?: units.lastOrNull()?.endMs
        // Espacios entre unidades: si ninguna trae marca, se derivan
        // alineando las unidades contra el texto real de la línea
        // (las sílabas de una palabra no llevan espacio entre sí;
        // marcarlas todas partía «diamonds» en «di a monds»). Sin
        // texto real o si la alineación no cuadra, quedan sin marca
        // antes que inventar espacios.
        val fixedUnits = if (units.isNotEmpty() &&
            units.none { it.spaceAfter } &&
            payloadText != null
        ) {
            alignSpaces(units, payloadText) ?: units
        } else units
        return LrcLine(start, lineText, fixedUnits, end)
    }

    /**
     * Deriva spaceAfter alineando cada unidad, en orden, contra el
     * texto de la línea: hay espacio tras una unidad solo si el
     * carácter siguiente en el texto es un espacio. Null si alguna
     * unidad no aparece donde toca (mejor sin marcas que mal).
     */
    private fun alignSpaces(
        units: List<LrcUnit>,
        lineText: String
    ): List<LrcUnit>? {
        val result = mutableListOf<LrcUnit>()
        var pos = 0
        for (unit in units) {
            while (pos < lineText.length && lineText[pos] == ' ') pos++
            if (!lineText.startsWith(unit.text, pos, ignoreCase = true)) {
                return null
            }
            pos += unit.text.length
            result.add(
                unit.copy(
                    spaceAfter = pos < lineText.length &&
                        lineText[pos] == ' '
                )
            )
        }
        return result
    }

    /** Inicio en ms desde campos con nombres/unidades variables. */
    private fun timeField(obj: JSONObject, durationSec: Int?): Long? {
        for (key in listOf(
            "startMs", "timeMs", "startTimeMs", "timestampMs",
            "start", "time", "timestamp", "startTime", "begin"
        )) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val raw = obj.optDouble(key, Double.NaN)
            if (!raw.isNaN()) return normalizeMs(raw, durationSec, key)
            val asText = obj.optString(key, "")
            TtmlParser.parseTime(asText)?.let { return it }
        }
        return null
    }

    private fun endField(obj: JSONObject, start: Long, durationSec: Int?): Long? {
        for (key in listOf("endMs", "endTimeMs", "end", "endTime")) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val raw = obj.optDouble(key, Double.NaN)
            if (!raw.isNaN()) {
                val end = normalizeMs(raw, durationSec, key)
                if (end > start) return end
            }
        }
        for (key in listOf("durationMs", "duration")) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val raw = obj.optDouble(key, Double.NaN)
            if (!raw.isNaN() && raw > 0) {
                val durMs = if (key.endsWith("Ms") || raw > 60) raw.toLong()
                    else (raw * 1000).toLong()
                return start + durMs
            }
        }
        return null
    }

    /**
     * Los tiempos llegan en ms o en segundos según el proveedor:
     * si el valor no puede ser ms dentro de la canción, es segundos.
     */
    private fun normalizeMs(raw: Double, durationSec: Int?, key: String): Long {
        if (key.endsWith("Ms")) return raw.toLong()
        // Fraccionario = segundos (12.345); entero = ms, que es lo
        // que mandan los proveedores conocidos.
        return if (raw % 1.0 != 0.0) (raw * 1000).toLong() else raw.toLong()
    }

    /** Busca recursivamente el arreglo que parece de líneas. */
    private fun findLineArray(node: Any?, depth: Int = 0): JSONArray? {
        if (depth > 4 || node == null) return null
        when (node) {
            is JSONArray -> {
                if (node.length() >= 3) {
                    var lineLike = 0
                    for (i in 0 until minOf(node.length(), 5)) {
                        val o = node.optJSONObject(i) ?: continue
                        val hasText = listOf("text", "line", "words", "syllabus", "element")
                            .any { o.has(it) }
                        val hasTime = listOf(
                            "startMs", "timeMs", "start", "time", "timestamp", "begin"
                        ).any { o.has(it) }
                        if (hasText && hasTime) lineLike++
                    }
                    if (lineLike >= 2) return node
                }
                for (i in 0 until node.length()) {
                    findLineArray(node.opt(i), depth + 1)?.let { return it }
                }
            }
            is JSONObject -> {
                for (key in listOf(
                    "lyrics", "lines", "data", "result", "payload", "song"
                )) {
                    if (node.has(key)) {
                        findLineArray(node.opt(key), depth + 1)?.let { return it }
                    }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    findLineArray(node.opt(keys.next()), depth + 1)?.let { return it }
                }
            }
        }
        return null
    }

    private fun findString(node: Any?, keys: List<String>, depth: Int = 0): String? {
        if (depth > 4 || node == null) return null
        if (node is JSONObject) {
            for (key in keys) {
                val v = node.optString(key, "")
                if (v.isNotBlank()) return v
            }
            val it = node.keys()
            while (it.hasNext()) {
                findString(node.opt(it.next()), keys, depth + 1)?.let { return it }
            }
        } else if (node is JSONArray) {
            for (i in 0 until node.length()) {
                findString(node.opt(i), keys, depth + 1)?.let { return it }
            }
        }
        return null
    }
}
