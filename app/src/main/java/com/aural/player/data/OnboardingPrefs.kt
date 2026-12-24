// Preferencias del onboarding
package com.aural.player.data

import android.content.Context

object OnboardingPrefs {
    private const val PREFS_NAME = "aural_onboarding"
    private const val KEY_SEEN = "onboarding_seen"

    fun isSeen(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SEEN, false)
    }

    fun markSeen(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SEEN, true)
            .apply()
    }
}

/**
 * Espejo síncrono de arranque (método de antes, como
 * OnboardingPrefs): tema, estilo de iconos y si Aurelio ya se
 * presentó, legibles al instante con SharedPreferences antes
 * del primer pintado. DataStore sigue siendo la fuente de
 * verdad; este espejo solo siembra los valores iniciales para
 * no pintar primero en Lucide/BOSQUE ni esperar a DataStore
 * en la caja gris de `showOnboarding == null`, y se
 * sincroniza cada vez que DataStore emite o se guarda un
 * cambio. Sin espejo (primer arranque tras actualizar) se
 * comporta como antes y el espejo queda poblado para el
 * siguiente arranque.
 */
object StartupPrefs {
    private const val PREFS_NAME = "aural_startup"
    private const val KEY_THEME = "app_theme"
    private const val KEY_ICON_STYLE = "icon_style"
    private const val KEY_AURI_SEEN = "auri_seen"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun theme(context: Context): String? =
        prefs(context).getString(KEY_THEME, null)

    fun iconStyle(context: Context): String? =
        prefs(context).getString(KEY_ICON_STYLE, null)

    /** null = espejo aún sin poblar; manda DataStore. */
    fun auriSeen(context: Context): Boolean? {
        val p = prefs(context)
        return if (p.contains(KEY_AURI_SEEN)) {
            p.getBoolean(KEY_AURI_SEEN, false)
        } else {
            null
        }
    }

    fun putTheme(context: Context, themeName: String) {
        prefs(context).edit().putString(KEY_THEME, themeName).apply()
    }

    fun putIconStyle(context: Context, styleId: String) {
        prefs(context).edit()
            .putString(KEY_ICON_STYLE, styleId).apply()
    }

    fun putAuriSeen(context: Context, seen: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_AURI_SEEN, seen).apply()
    }
}
