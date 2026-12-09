// Unison (unison.betterlyrics.org): base comunitaria, lectura sin
// clave. Sustituto/cobertura cuando otro proveedor exige clave o
// no responde. La fuente visible acredita a Unison y a quien
// envió la letra, como piden sus términos.
package com.aural.player.data

import org.json.JSONObject

object UnisonClient {

    const val SOURCE = "Unison"

    fun fetch(
        artist: String,
        track: String,
        album: String?,
        durationSec: Int?
    ): WordLyricsData? {
        val url = "https://unison.betterlyrics.org/lyrics" +
            "?song=${WordLyricsHttp.enc(track)}" +
            "&artist=${WordLyricsHttp.enc(artist)}"
        val body = WordLyricsHttp.get(url) ?: return null
        return try {
            val root = JSONObject(body)
            if (!root.optBoolean("success", false)) return null
            val data = root.optJSONObject("data") ?: return null
            val format = data.optString("format", "")
            val syncType = data.optString("syncType", "")
            val lyrics = data.optString("lyrics", "")
            if (lyrics.isBlank()) return null
            val lines = when {
                format.equals("ttml", true) ->
                    WordLyricsSanitize.clean(TtmlParser.parse(lyrics))
                format.equals("lrc", true) ->
                    WordLyricsSanitize.clean(LrcParser.parse(lyrics))
                else -> return null
            }
            if (syncType.equals("plain", true)) return null
            if (!WordLyricsValidate.isUsable(lines, durationSec)) return null
            val submitter = data.optJSONObject("submitter")
                ?.optString("displayName", "")?.trim()
            val source = if (!submitter.isNullOrBlank()) {
                "$SOURCE · $submitter"
            } else SOURCE
            WordLyricsData(lines, source)
        } catch (e: Exception) {
            null
        }
    }
}
