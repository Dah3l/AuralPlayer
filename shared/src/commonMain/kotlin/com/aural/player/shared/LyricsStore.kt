// Letras .lrc guardadas por canción: búsqueda en línea o archivo local
// elegido por el usuario. Una por canción, nombrada por su id estable.
package com.aural.player.shared

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

class LyricsStore(private val directory: String) {

    private fun pathFor(songId: Long) = "$directory/lyrics/$songId.lrc"

    fun load(songId: Long): String? =
        LocalFiles.readText(pathFor(songId))?.takeIf { it.isNotBlank() }

    fun save(songId: Long, content: String) {
        try {
            LocalFiles.mkdirs("$directory/lyrics")
            LocalFiles.writeText(pathFor(songId), content)
        } catch (e: Exception) {
            // Guardar la letra nunca debe romper la app
        }
    }

    fun has(songId: Long): Boolean = LocalFiles.exists(pathFor(songId))

    // ---- Offset de sincronía por canción (±10000 ms) ----
    // Un JSON pequeño id -> ms junto a las letras; 0 = sin ajuste
    // (la entrada se borra para no guardar ceros).

    private fun offsetsPath() = "$directory/lyrics/offsets.json"

    private fun loadOffsets(): MutableMap<String, Int> {
        val text = LocalFiles.readText(offsetsPath()) ?: return mutableMapOf()
        return try {
            val obj = Json.parseToJsonElement(text) as? JsonObject ?: return mutableMapOf()
            val map = mutableMapOf<String, Int>()
            for ((key, value) in obj) {
                (value as? JsonPrimitive)?.intOrNull?.let { map[key] = it }
            }
            map
        } catch (e: Exception) {
            mutableMapOf()
        }
    }

    fun offsetMs(songId: Long): Int =
        loadOffsets()[songId.toString()]?.coerceIn(-10000, 10000) ?: 0

    fun saveOffsetMs(songId: Long, offsetMs: Int) {
        try {
            val map = loadOffsets()
            val clamped = offsetMs.coerceIn(-10000, 10000)
            if (clamped == 0) map.remove(songId.toString())
            else map[songId.toString()] = clamped
            LocalFiles.mkdirs("$directory/lyrics")
            val obj = buildJsonObject {
                for ((key, value) in map) put(key, value)
            }
            LocalFiles.writeText(
                offsetsPath(),
                Json.encodeToString(JsonObject.serializer(), obj)
            )
        } catch (e: Exception) {
            // Guardar el offset nunca debe romper la app
        }
    }
}
