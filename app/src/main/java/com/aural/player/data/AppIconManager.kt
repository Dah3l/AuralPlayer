// Color del icono de la app por temas clásicos de Aural.
//
// Proceso (estructura tipo LastWave, código propio): un
// <activity-alias> por variante en el manifiesto, solo uno
// habilitado; al cambiar se habilita primero el nuevo y
// después se deshabilitan los demás (nunca cero iconos ni
// dos), y la tarea se relanza con el alias nuevo como raíz
// para que el launcher refresque el icono y el sistema no
// deje un componente deshabilitado como baseIntent (eso es
// lo que hace que algunos launchers abran «Info de la app»
// en vez de la app). LastWave cierra al cambiar; nosotros
// además reabrimos automáticamente con CLEAR_TASK.
//
// El alias clásico se llama .MainActivity a propósito: es el
// componente que los accesos directos existentes ya tienen
// fijado, así no se rompen. La actividad real es
// AuralMainActivity y queda siempre habilitada; los alias
// solo son la puerta del launcher.
package com.aural.player.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.compose.ui.graphics.Color
import com.aural.player.R

/** Una variante de icono: tema clásico, alias y recursos. */
enum class AuralAppIcon(
    val id: String,
    val label: String,
    /** Nombre del alias en el manifiesto (sin paquete). */
    val alias: String,
    val iconRes: Int,
    val foregroundRes: Int,
    val background: Color
) {
    CLASSIC(
        "classic", "Aural Classic", ".MainActivity",
        R.mipmap.ic_launcher, R.drawable.ic_launcher_foreground,
        Color(0xFF0E0F13)
    ),
    OCEANO(
        "oceano", "Abyssal Indigo", ".MainActivityOceano",
        R.mipmap.ic_launcher_oceano,
        R.drawable.ic_launcher_foreground_oceano,
        Color(0xFF0D1117)
    ),
    ATARDECER(
        "atardecer", "Solar Amber", ".MainActivityAtardecer",
        R.mipmap.ic_launcher_atardecer,
        R.drawable.ic_launcher_foreground_atardecer,
        Color(0xFF12100E)
    ),
    CLARO(
        "claro", "Prism", ".MainActivityClaro",
        R.mipmap.ic_launcher_claro,
        R.drawable.ic_launcher_foreground_claro,
        Color(0xFFF8FAFC)
    ),
    NEON(
        "neon", "Neon Prime", ".MainActivityNeon",
        R.mipmap.ic_launcher_neon,
        R.drawable.ic_launcher_foreground_neon,
        Color(0xFF0A0A12)
    ),
    PERLA(
        "perla", "Lunar Pearl", ".MainActivityPerla",
        R.mipmap.ic_launcher_perla,
        R.drawable.ic_launcher_foreground_perla,
        Color(0xFFF5F5F7)
    ),
    ROSA(
        "rosa", "Sakura", ".MainActivityRosa",
        R.mipmap.ic_launcher_rosa,
        R.drawable.ic_launcher_foreground_rosa,
        Color(0xFFFFF5F7)
    ),
    MEDIANOCHE(
        "medianoche", "Midnight X", ".MainActivityMedianoche",
        R.mipmap.ic_launcher_medianoche,
        R.drawable.ic_launcher_foreground_medianoche,
        Color(0xFF121216)
    );

    companion object {
        fun fromId(id: String?): AuralAppIcon =
            entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

object AppIconManager {
    private const val TAG = "AppIconManager"
    private val lock = Any()

    // OJO: la clase del alias vive en el namespace
    // (com.aural.player), no en el applicationId: en debug
    // el paquete lleva sufijo .debug y construir la clase
    // con context.packageName apuntaba a una clase
    // inexistente (com.aural.player.debug.MainActivity),
    // el cambio fallaba y el botón no hacía nada.
    private fun component(context: Context, icon: AuralAppIcon) =
        ComponentName(context.packageName, "com.aural.player" + icon.alias)

    /** Habilitado de verdad: estado explícito o, si es el
     *  estado por defecto, el que el manifiesto trae activo
     *  (el clásico). */
    private fun isEnabled(
        pm: PackageManager,
        context: Context,
        icon: AuralAppIcon
    ): Boolean = when (
        pm.getComponentEnabledSetting(component(context, icon))
    ) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT ->
            icon == AuralAppIcon.CLASSIC
        else -> false
    }

    /** Icono que el launcher está enseñando ahora. */
    fun current(context: Context): AuralAppIcon = try {
        val pm = context.packageManager
        AuralAppIcon.entries.firstOrNull { isEnabled(pm, context, it) }
            ?: AuralAppIcon.CLASSIC
    } catch (e: Exception) {
        AuralAppIcon.CLASSIC
    }

    /**
     * Deja [icon] como único alias habilitado.
     * @return true si hubo que cambiar algún estado.
     */
    private fun enforceSingle(context: Context, icon: AuralAppIcon): Boolean {
        val pm = context.packageManager
        val enabledNow = AuralAppIcon.entries.filter {
            runCatching { isEnabled(pm, context, it) }
                .getOrDefault(false)
        }
        if (enabledNow == listOf(icon)) return false
        // 1. Habilitar el nuevo primero: nunca cero iconos.
        try {
            pm.setComponentEnabledSetting(
                component(context, icon),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo habilitar ${icon.alias}: ${e.message}")
            return false
        }
        // 2. Deshabilitar el resto, incluido el clásico del
        // manifiesto si no es el elegido.
        AuralAppIcon.entries.filter { it != icon }.forEach { other ->
            try {
                if (pm.getComponentEnabledSetting(
                        component(context, other)
                    ) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                ) {
                    pm.setComponentEnabledSetting(
                        component(context, other),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo deshabilitar ${other.alias}")
            }
        }
        return true
    }

    /**
     * Autocuración al arrancar: si una actualización dejó
     * cero o dos alias activos, deja solo el guardado (o el
     * clásico). Sin relanzar nada.
     */
    fun reconcile(context: Context, savedId: String?) {
        synchronized(lock) {
            runCatching {
                if (enforceSingle(context, AuralAppIcon.fromId(savedId))) {
                    Log.d(TAG, "Alias del icono reconciliados")
                }
            }
        }
    }

    /**
     * Aplica el icono y reabre la app sola: cambia el alias
     * y relanza la tarea con el alias nuevo como raíz
     * (NEW_TASK + CLEAR_TASK), que es lo que refresca el
     * icono en el launcher. La música del servicio sigue
     * sonando; solo se recrea la pantalla.
     */
    /** true si el alias quedó aplicado (o ya lo estaba). */
    fun apply(context: Context, icon: AuralAppIcon): Boolean =
        synchronized(lock) {
            enforceSingle(context, icon) ||
                current(context) == icon
        }

    fun applyAndReopen(context: Context, icon: AuralAppIcon): Boolean {
        synchronized(lock) {
            if (!enforceSingle(context, icon) &&
                current(context) != icon
            ) {
                return false
            }
            try {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = component(context, icon)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                context.startActivity(intent)
                return true
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo reabrir tras cambiar icono", e)
                return false
            }
        }
    }
}
