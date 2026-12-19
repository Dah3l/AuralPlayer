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
        "Alegría y buena energía",
        "happy upbeat feel good canciones alegres"
    ),
    CHILL(
        "chill", "Chill",
        "Calma para bajar el ritmo",
        "chill relax calm canciones relajantes"
    ),
    FOCUS(
        "focus", "Enfocado",
        "Concentración sin distracciones",
        "focus concentration instrumental enfoque"
    ),
    WORKOUT(
        "workout", "Entrenamiento",
        "Energía para moverte",
        "workout gym energy entrenamiento"
    ),
    SAD(
        "sad", "Triste",
        "Canciones que acompañan",
        "sad emotional canciones tristes"
    ),
    ROMANTIC(
        "romantic", "Romántico",
        "Para dedicar y sentir",
        "romantic love canciones romanticas"
    ),
    PARTY(
        "party", "Fiesta",
        "Para bailar sin parar",
        "party dance fiesta bailable"
    );

    companion object {
        fun fromKey(key: String?): AuralMood =
            entries.firstOrNull { it.key == key }
                ?: AUTOMATIC
    }
}
