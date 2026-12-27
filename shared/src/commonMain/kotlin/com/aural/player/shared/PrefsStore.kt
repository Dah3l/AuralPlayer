// Preferencias de escritorio guardadas en un JSON pequeño (prefs.json)
// en la carpeta de datos de la app. Solo lo usa la versión de PC;
// Android sigue con su DataStore. Toda clave nueva lleva su valor
// por defecto: un prefs.json viejo se lee igual.
package com.aural.player.shared

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

data class DesktopPrefs(
    val themeName: String,
    val volume: Int,
    val muted: Boolean,
    val repeatModeName: String = RepeatMode.OFF.name,
    val shuffleEnabled: Boolean = false,
    val playbackSpeed: Float = 1f,
    val eqEnabled: Boolean = false,
    val eqPreamp: Float = 0f,
    val eqAmps: List<Float> = emptyList(),
    val islandEnabled: Boolean = true,
    val cometEnabled: Boolean = true,
    val islandAppearance: String = "auto",
    val islandButtonColorHex: String? = null,
    val islandCometColorHex: String? = null,
    val crossfadeEnabled: Boolean = false,
    val crossfadeSeconds: Int = 5,
    val skipFadeEnabled: Boolean = true,
    val visualCrossfadeEnabled: Boolean = true,
    val iconStyle: String = "lucide",
    val dataSaver: Boolean = true,
    val auriSeen: Boolean = false,
    val lyricFontScale: Float = 1f,
    val moodKey: String = "automatic",
    val customMoodsEncoded: String = "",
    val followedArtistsEncoded: String = ""
)

class PrefsStore(private val directory: String) {

    private val json = Json {}

    fun load(): DesktopPrefs? {
        val text = LocalFiles.readText("$directory/prefs.json") ?: return null
        return try {
            val obj = json.parseToJsonElement(text) as? JsonObject ?: return null
            DesktopPrefs(
                themeName = (obj["theme"] as? JsonPrimitive)?.contentOrNull ?: return null,
                volume = (obj["volume"] as? JsonPrimitive)?.intOrNull ?: 100,
                muted = (obj["muted"] as? JsonPrimitive)?.booleanOrNull ?: false,
                repeatModeName = (obj["repeatMode"] as? JsonPrimitive)?.contentOrNull
                    ?: RepeatMode.OFF.name,
                shuffleEnabled = (obj["shuffle"] as? JsonPrimitive)?.booleanOrNull ?: false,
                playbackSpeed = (obj["speed"] as? JsonPrimitive)?.floatOrNull ?: 1f,
                eqEnabled = (obj["eqEnabled"] as? JsonPrimitive)?.booleanOrNull ?: false,
                eqPreamp = (obj["eqPreamp"] as? JsonPrimitive)?.floatOrNull ?: 0f,
                eqAmps = (obj["eqAmps"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.floatOrNull }
                    ?: emptyList(),
                islandEnabled = (obj["islandEnabled"] as? JsonPrimitive)?.booleanOrNull ?: true,
                cometEnabled = (obj["cometEnabled"] as? JsonPrimitive)?.booleanOrNull ?: true,
                islandAppearance = (obj["islandAppearance"] as? JsonPrimitive)?.contentOrNull
                    ?: "auto",
                islandButtonColorHex = (obj["islandButtonColor"] as? JsonPrimitive)?.contentOrNull,
                islandCometColorHex = (obj["islandCometColor"] as? JsonPrimitive)?.contentOrNull,
                crossfadeEnabled = (obj["crossfadeEnabled"] as? JsonPrimitive)?.booleanOrNull ?: false,
                crossfadeSeconds = ((obj["crossfadeSeconds"] as? JsonPrimitive)?.intOrNull ?: 5)
                    .coerceIn(1, 12),
                skipFadeEnabled = (obj["skipFadeEnabled"] as? JsonPrimitive)?.booleanOrNull ?: true,
                visualCrossfadeEnabled =
                    (obj["visualCrossfadeEnabled"] as? JsonPrimitive)?.booleanOrNull ?: true,
                iconStyle = (obj["iconStyle"] as? JsonPrimitive)?.contentOrNull ?: "lucide",
                dataSaver = (obj["dataSaver"] as? JsonPrimitive)?.booleanOrNull ?: true,
                auriSeen = (obj["auriSeen"] as? JsonPrimitive)?.booleanOrNull ?: false,
                lyricFontScale = ((obj["lyricFontScale"] as? JsonPrimitive)?.floatOrNull ?: 1f)
                    .coerceIn(0.85f, 1.4f),
                moodKey = (obj["moodKey"] as? JsonPrimitive)?.contentOrNull ?: "automatic",
                customMoodsEncoded = (obj["customMoods"] as? JsonPrimitive)?.contentOrNull ?: "",
                followedArtistsEncoded = (obj["followedArtists"] as? JsonPrimitive)?.contentOrNull ?: ""
            )
        } catch (e: Exception) {
            null
        }
    }

    fun save(prefs: DesktopPrefs) {
        try {
            LocalFiles.mkdirs(directory)
            val obj = buildJsonObject {
                put("theme", prefs.themeName)
                put("volume", prefs.volume)
                put("muted", prefs.muted)
                put("repeatMode", prefs.repeatModeName)
                put("shuffle", prefs.shuffleEnabled)
                put("speed", prefs.playbackSpeed)
                put("eqEnabled", prefs.eqEnabled)
                put("eqPreamp", prefs.eqPreamp)
                put("eqAmps", buildJsonArray { prefs.eqAmps.forEach { add(JsonPrimitive(it)) } })
                put("islandEnabled", prefs.islandEnabled)
                put("cometEnabled", prefs.cometEnabled)
                put("islandAppearance", prefs.islandAppearance)
                prefs.islandButtonColorHex?.let { put("islandButtonColor", it) }
                prefs.islandCometColorHex?.let { put("islandCometColor", it) }
                put("crossfadeEnabled", prefs.crossfadeEnabled)
                put("crossfadeSeconds", prefs.crossfadeSeconds.coerceIn(1, 12))
                put("skipFadeEnabled", prefs.skipFadeEnabled)
                put("visualCrossfadeEnabled", prefs.visualCrossfadeEnabled)
                put("iconStyle", prefs.iconStyle)
                put("dataSaver", prefs.dataSaver)
                put("auriSeen", prefs.auriSeen)
                put("lyricFontScale", prefs.lyricFontScale.coerceIn(0.85f, 1.4f))
                put("moodKey", prefs.moodKey)
                put("customMoods", prefs.customMoodsEncoded)
                put("followedArtists", prefs.followedArtistsEncoded)
            }
            LocalFiles.writeText(
                "$directory/prefs.json",
                json.encodeToString(JsonObject.serializer(), obj)
            )
        } catch (e: Exception) {
            // Guardar preferencias nunca debe romper la app
        }
    }
}
