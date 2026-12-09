// BiniLyrics (binimum): TTML por título/artista, sin clave según su
// página pública. La ruta exacta de su API no está documentada en
// abierto; se prueban las dos formas conocidas de su servicio y
// cualquier fallo pierde la carrera sin bloquear (Unison cubre).
package com.aural.player.data

import org.json.JSONObject

object BiniLyricsClient {

    const val SOURCE = "BiniLyrics"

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
            "https://lyrics-api.binimum.org/getLyrics?$q",
            "https://lyrics.binimum.org/api/getLyrics?$q"
        )
        for (url in urls) {
            val body = WordLyricsHttp.get(url) ?: continue
            val ttml = extractTtml(body) ?: continue
            val lines = WordLyricsSanitize.clean(TtmlParser.parse(ttml))
            if (WordLyricsValidate.isUsable(lines, durationSec)) {
                return WordLyricsData(lines, SOURCE)
            }
        }
        return null
    }

    private fun extractTtml(body: String): String? {
        if (body.contains("<tt", ignoreCase = true)) return body
        return try {
            val obj = JSONObject(body)
            listOf("ttml", "lyrics", "data").firstNotNullOfOrNull { key ->
                val v = obj.opt(key)
                when (v) {
                    is String -> v.takeIf { it.contains("<tt", true) }
                    is JSONObject -> v.optString("ttml", "")
                        .takeIf { it.isNotBlank() }
                    else -> null
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}
