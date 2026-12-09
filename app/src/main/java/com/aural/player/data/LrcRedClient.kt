// Proveedor word-sync LRC.RED: base grande por ISRC con búsqueda
// pública sin clave y TTML con tiempos por palabra. Verificado en
// vivo el 2026-12-09 (search.json + /s/<isrc>.ttml, HTTP 200).
package com.aural.player.data

import org.json.JSONObject

internal object LrcRedClient {

    fun fetch(
        artist: String,
        track: String,
        album: String?,
        durationSec: Int?
    ): WordLyricsData? {
        val query = WordLyricsHttp.enc("$artist $track")
        val searchJson = WordLyricsHttp.get(
            "https://lrc.red/search.json?q=$query"
        ) ?: return null
        val hits = try {
            JSONObject(searchJson).optJSONArray("hits")
        } catch (e: Exception) {
            null
        } ?: return null

        var bestIsrc: String? = null
        var bestScore = Int.MIN_VALUE
        for (i in 0 until hits.length()) {
            val hit = hits.optJSONObject(i) ?: continue
            val isrc = hit.optString("isrc").takeIf { it.isNotBlank() }
                ?: continue
            val titleScore = matchScore(hit.optString("title"), track)
            if (titleScore == 0) continue
            val artistScore = matchScore(hit.optString("artist"), artist)
            val hitDuration = hit.optDouble("duration", -1.0)
            val durationOk = durationSec == null || hitDuration <= 0 ||
                kotlin.math.abs(hitDuration - durationSec) <= 4.0
            if (artistScore == 0 && !durationOk) continue
            var score = titleScore * 2 + artistScore * 2
            if (durationOk && durationSec != null) score += 2
            // byModel: tiempos generados por modelo; se prefiere la
            // versión humana si hay otra que también cuadre.
            if (hit.optBoolean("byModel", false)) score -= 3
            if (album != null &&
                matchScore(hit.optString("album"), album) > 0
            ) score += 1
            if (score > bestScore) {
                bestScore = score
                bestIsrc = isrc
            }
        }
        val isrc = bestIsrc ?: return null
        val ttml = WordLyricsHttp.get("https://lrc.red/s/$isrc.ttml")
            ?: return null
        val lines = WordLyricsSanitize.clean(TtmlParser.parse(ttml))
        if (!WordLyricsValidate.isUsable(lines, durationSec)) return null
        return WordLyricsData(lines, "LRC.RED")
    }

    /** 2 = igual, 1 = uno contiene al otro, 0 = no cuadra. */
    private fun matchScore(candidate: String, wanted: String): Int {
        val a = normalize(candidate)
        val b = normalize(wanted)
        if (a.isEmpty() || b.isEmpty()) return 0
        return when {
            a == b -> 2
            a.contains(b) || b.contains(a) -> 1
            else -> 0
        }
    }

    private fun normalize(s: String): String =
        s.lowercase().filter { it.isLetterOrDigit() }
}
