// Estado de ánimo elegido para «Tu mood». Automático es el
// valor seguro: la lista nace de lo reproducido hace poco,
// sin imponer un ánimo concreto. Los personalizados guardan
// nombre, descripción libre e icono del set existente; su
// descripción se usa tal cual como términos de búsqueda,
// sin IA ni servidor.
package com.aural.player.data

import java.text.Normalizer
import org.json.JSONArray
import org.json.JSONObject

enum class AuralMood(
    val key: String,
    val label: String,
    val description: String,
    val queryTerms: String
) {
    AUTOMATIC(
        "automatic", "Automático",
        "Según lo que escuchaste hace poco", ""
    ),
    HAPPY(
        "happy", "Feliz",
        "Energía luminosa para subir el ánimo",
        "happy upbeat feel good canciones alegres"
    ),
    CHILL(
        "chill", "Chill",
        "Suave, para bajar las revoluciones",
        "chill relax calm canciones relajantes"
    ),
    FOCUS(
        "focus", "Enfocado",
        "Concentración sin distraerte",
        "focus concentration instrumental enfoque"
    ),
    WORKOUT(
        "workout", "Entrenamiento",
        "Ritmo para moverte y entrenar",
        "workout gym energy entrenamiento"
    ),
    SAD(
        "sad", "Triste",
        "Canciones para acompañarte",
        "sad emotional canciones tristes"
    ),
    ROMANTIC(
        "romantic", "Romántico",
        "Amor, cercanía y dedicatorias",
        "romantic love canciones romanticas"
    ),
    PARTY(
        "party", "Fiesta",
        "Para subir la noche y bailar",
        "party dance fiesta bailable"
    );

    companion object {
        fun fromKey(key: String?): AuralMood =
            entries.firstOrNull { it.key == key }
                ?: AUTOMATIC
    }
}

/** Mood creado por el usuario. El id es estable y único;
 *  el icono reutiliza uno del set PNG/Automático. */
data class CustomAuralMood(
    val id: String,
    val name: String,
    val description: String,
    val icon: AuralMood
) {
    val key: String get() = "custom:$id"
}

/**
 * Opción unificada que consumen Inicio, página Tu mood y
 * Perfil: predefinida o personalizada, con la misma forma.
 * [key] es lo que se guarda como seleccionado; en un
 * personalizado lleva su id estable.
 */
data class AuralMoodOption(
    val key: String,
    val label: String,
    val description: String,
    val queryTerms: String,
    val icon: AuralMood,
    val custom: CustomAuralMood? = null
) {
    val isCustom: Boolean get() = custom != null

    companion object {
        fun predefined(mood: AuralMood): AuralMoodOption =
            AuralMoodOption(
                key = mood.key,
                label = mood.label,
                description = mood.description,
                queryTerms = mood.queryTerms,
                icon = mood
            )

        fun custom(mood: CustomAuralMood): AuralMoodOption =
            AuralMoodOption(
                key = mood.key,
                label = mood.name,
                description = mood.description,
                queryTerms = sanitizeMoodQuery(mood.description),
                icon = mood.icon,
                custom = mood
            )

        val AUTOMATIC: AuralMoodOption =
            predefined(AuralMood.AUTOMATIC)

        /** Resuelve la clave guardada; huérfana o
         *  desconocida cae en Automático. */
        fun resolve(
            key: String?,
            customs: List<CustomAuralMood>
        ): AuralMoodOption {
            if (key.isNullOrBlank()) return AUTOMATIC
            customs.firstOrNull { it.key == key }?.let {
                return custom(it)
            }
            val predefined = AuralMood.entries
                .firstOrNull { it.key == key }
            return if (predefined != null) {
                predefined(predefined)
            } else {
                AUTOMATIC
            }
        }
    }
}

const val MOOD_NAME_MAX = 32
const val MOOD_DESCRIPTION_MAX = 120
const val CUSTOM_MOODS_MAX = 24

/** Nombre limpio: sin saltos ni espacios repetidos. */
fun sanitizeMoodName(raw: String): String =
    raw.replace(Regex("\\s+"), " ").trim()
        .take(MOOD_NAME_MAX).trim()

/** Descripción limpia para guardar y mostrar. */
fun sanitizeMoodDescription(raw: String): String =
    raw.replace(Regex("\\s+"), " ").trim()
        .take(MOOD_DESCRIPTION_MAX).trim()

/**
 * Términos de búsqueda honestos desde la descripción del
 * usuario: se quitan comillas y separadores que romperían
 * la consulta, sin inventar género ni traducir nada.
 */
fun sanitizeMoodQuery(raw: String): String =
    sanitizeMoodDescription(raw)
        .replace(Regex("[\"'`|\\\\]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

/** Nombre comparable: minúsculas y sin acentos. */
fun normalizeMoodName(raw: String): String {
    val clean = sanitizeMoodName(raw).lowercase()
    return Normalizer.normalize(clean, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
}

fun encodeCustomMoods(
    moods: List<CustomAuralMood>
): String {
    val array = JSONArray()
    moods.take(CUSTOM_MOODS_MAX).forEach { mood ->
        array.put(
            JSONObject()
                .put("id", mood.id)
                .put("name", mood.name)
                .put("description", mood.description)
                .put("icon", mood.icon.key)
        )
    }
    return array.toString()
}

/**
 * Lee los personalizados guardados o de un respaldo.
 * Entradas rotas, duplicadas o fuera de límite se
 * descartan en silencio; nunca rompe el arranque.
 */
fun decodeCustomMoods(raw: String?): List<CustomAuralMood> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val array = JSONArray(raw)
        val out = mutableListOf<CustomAuralMood>()
        val seenIds = mutableSetOf<String>()
        val seenNames = mutableSetOf<String>()
        for (i in 0 until array.length()) {
            if (out.size >= CUSTOM_MOODS_MAX) break
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val name = sanitizeMoodName(obj.optString("name"))
            val description = sanitizeMoodDescription(
                obj.optString("description")
            )
            if (id.isBlank() || id.length > 64 ||
                !id.all { it.isLetterOrDigit() || it == '-' || it == '_' } ||
                name.isBlank() || description.isBlank() ||
                id in seenIds ||
                normalizeMoodName(name) in seenNames
            ) {
                continue
            }
            seenIds += id
            seenNames += normalizeMoodName(name)
            out += CustomAuralMood(
                id = id,
                name = name,
                description = description,
                icon = AuralMood.fromKey(obj.optString("icon"))
            )
        }
        out
    } catch (_: Exception) {
        emptyList()
    }
}
