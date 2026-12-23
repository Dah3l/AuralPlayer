// Aplicación: instancia única de los componentes compartidos
package com.aural.player

import android.app.Activity
import android.app.Application
import android.app.Application.ActivityLifecycleCallbacks
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import com.aural.player.data.MusicRepository
import com.aural.player.data.SettingsStore
import com.aural.player.playback.PlaybackManager
import com.aural.player.widgets.AuralWidgets
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Contenedor manual de dependencias (sin librerías de DI externas):
 * repositorio, almacén de ajustes y gestor de reproducción.
 */
class AuralApp : Application() {

    lateinit var repository: MusicRepository
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var playback: PlaybackManager
        private set

    /** true mientras alguna actividad de la app está visible (para la isla dinámica). */
    private val _isForeground = MutableStateFlow(false)
    val isForeground: StateFlow<Boolean> = _isForeground.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        // Actividad real siempre habilitada; los alias del
        // icono por tema se reconcilian abajo con lo guardado.
        ensureMainActivityEnabled()
        // Guardar reporte de crashes para diagnóstico (temporal)
        setupCrashReporter()
        repository = MusicRepository(this)
        settings = SettingsStore(this)
        // Autocuración del icono: si una actualización dejó
        // cero o dos alias activos, queda solo el guardado.
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.Dispatchers.IO
        ).launch {
            runCatching {
                val saved = settings.appIcon.first()
                com.aural.player.data.AppIconManager
                    .reconcile(this@AuralApp, saved)
            }
        }
        // Caché de resolución de streaming persistente: se
        // carga a memoria al arrancar.
        com.aural.player.youtube.YouTubeStreamResolver.attachContext(this)
        // NewPipe una sola vez por proceso. Calentar solo la
        // conexión antes del primer toque, sin pedir
        // canciones; en datos móviles con ahorro, nada
        // especulativo.
        com.aural.player.youtube.YouTubeStreamResolver
            .ensureNewPipeInitialized()
        if (!com.aural.player.data.DataSaverGate.active(this)) {
            com.aural.player.youtube.YouTubeStreamResolver
                .warmUpExtractorConnection()
        }
        playback = PlaybackManager(this)
        // Conectar el MediaController con el servicio en segundo plano
        playback.connect()
        // Widget de Aurelio en el color del tema: al
        // cambiar de tema se repinta solo, sin esperar al
        // refresco del sistema. Sin widget puesto no
        // cuesta nada.
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.Dispatchers.IO
        ).launch {
            // También en la primera emisión (arranque):
            // tras una actualización que cambia layouts,
            // el host puede quedarse con el RemoteViews
            // viejo y decir «no se puede cargar» hasta
            // recibir uno fresco.
            settings.appTheme.collect {
                AuralWidgets.updateAll(this@AuralApp)
            }
        }
        // v1.0.7: rastrear si la app está en primer plano (isla dinámica
        // solo se muestra fuera de la app).
        registerActivityLifecycleCallbacks(ForegroundTracker())
    }

    /** Cuenta actividades resumed: >0 = app visible. */
    private inner class ForegroundTracker : ActivityLifecycleCallbacks {
        private var resumedCount = 0
        override fun onActivityResumed(activity: Activity) {
            resumedCount++
            _isForeground.value = true
        }
        override fun onActivityPaused(activity: Activity) {
            resumedCount = (resumedCount - 1).coerceAtLeast(0)
            if (resumedCount == 0) _isForeground.value = false
        }
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
        override fun onActivityStarted(activity: Activity) {}
        override fun onActivityStopped(activity: Activity) {}
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
        override fun onActivityDestroyed(activity: Activity) {}
    }

    /** Rehabilita MainActivity si quedó desactivada (icono único de la app). */
    private fun ensureMainActivityEnabled() {
        try {
            val component = ComponentName(this, AuralMainActivity::class.java)
            if (packageManager.getComponentEnabledSetting(component) ==
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            ) {
                packageManager.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        } catch (e: Exception) {
            Log.w("AuralApp", "No se pudo verificar el icono: ${e.message}")
        }
    }

    /** Guarda el stack trace de cualquier crash no capturado en un archivo. */
    private fun setupCrashReporter() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val report = buildString {
                    appendLine("=== CRASH ${java.util.Date()} ===")
                    appendLine(Log.getStackTraceString(throwable))
                }
                File(filesDir, "crash_report.txt").writeText(report)
            } catch (_: Exception) {
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        /** Lee el último reporte de crash, o null si no hay. */
        fun readCrashReport(app: Application): String? {
            val file = File(app.filesDir, "crash_report.txt")
            return if (file.exists()) file.readText() else null
        }

        /** Borra el reporte de crash. */
        fun clearCrashReport(app: Application) {
            File(app.filesDir, "crash_report.txt").delete()
        }
    }
}

/**
 * Al actualizar la app, el sistema despierta el proceso con este aviso:
 * con eso basta, porque AuralApp.onCreate ya garantiza el icono único.
 */
class PackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Sin trabajo propio: la autocuración vive en AuralApp.onCreate.
    }
}
