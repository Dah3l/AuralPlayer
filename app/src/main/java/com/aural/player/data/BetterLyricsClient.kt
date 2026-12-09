// BetterLyrics (api.betterlyrics.org): TTML con tiempos por sílaba.
// Sin clave solo responde lo ya cacheado en su servidor; un fallo
// (401 en cache miss, timeout) simplemente pierde la carrera.
package com.aural.player.data

import org.json.JSONObject

object BetterLyricsClient {

    const val SOURCE = "BetterLyrics"

    fun fetch(
        artist: String,
        track: String,
        album: String?,
        durationSec: Int?
    ): WordLyricsData? {
        val url = "https://api.betterlyrics.org/getLyrics" +
            "?s=${WordLyricsHttp.enc(track)}" +
            "&a=${WordLyricsHttp.enc(artist)}" +
            "&al=${WordLyricsHttp.enc(album ?: "")}" +
            "&d=${durationSec ?: 0}"
        val body = WordLyricsHttp.get(url) ?: return null
        val ttml = try {
            val obj = JSONObject(body)
            obj.optString("ttml", "").takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            // Algunos espejos devuelven el TTML crudo.
            body.takeIf { it.contains("<tt", ignoreCase = true) }
        } ?: return null
        val lines = WordLyricsSanitize.clean(TtmlParser.parse(ttml))
        if (!WordLyricsValidate.isUsable(lines, durationSec)) return null
        return WordLyricsData(lines, SOURCE)
    }
}
