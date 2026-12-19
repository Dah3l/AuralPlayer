// Estado de ánimo elegido para «Tu mood». Automático es el
// valor seguro: la lista nace de lo reproducido hace poco,
// sin imponer un ánimo concreto.
package com.aural.player.data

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
