// Ping diario de estadísticas anónimas (1.6.0), SOLO Android
// release. Defensa en capas para que debug nunca cuente:
// BuildConfig.DEBUG, canal STATS_CHANNEL distinto de "release"
// o paquete terminado en ".debug" = ni se programa. Sin
// WorkManager ni alarmas: una corrutina dormida en el proceso,
// retardo inicial aleatorio de 20-60 s y, si falla, reintento
// a las 6 horas o en la siguiente apertura, con tope de 3
// intentos al día. Todo silencioso: jamás avisa ni rompe el
// arranque, y en un teléfono viejo es invisible.
package com.aural.player.data

import android.content.Context
import com.aural.player.BuildConfig
import com.aural.player.shared.sendAnonymousStatsPing
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Una sola programación por proceso (una apertura). */
private val anonymousStatsPingScheduled = AtomicBoolean(false)

private const val ANONYMOUS_STATS_RETRY_MS: Long =
    6L * 60L * 60L * 1000L
private const val ANONYMOUS_STATS_MAX_ATTEMPTS_PER_DAY: Int = 3

/**
 * Programa el ping de hoy al abrir la app. En debug no existe:
 * ni se programa ni se manda, aunque el interruptor esté
 * encendido. La PC no llama a esto: no cuenta todavía.
 */
fun scheduleAnonymousStatsPing(context: Context) {
    if (BuildConfig.DEBUG) return
    if (BuildConfig.STATS_CHANNEL != "release") return
    if (context.packageName.endsWith(".debug")) return
    if (!anonymousStatsPingScheduled.compareAndSet(false, true)) {
        return
    }
    val appContext = context.applicationContext
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            // No competir con el arranque ni crear picos a la
            // misma hora en todos los teléfonos.
            delay((20_000L..60_000L).random())
            runAnonymousStatsPingLoop(appContext)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Silencioso siempre.
        }
    }
}

private suspend fun runAnonymousStatsPingLoop(context: Context) {
    val settings = SettingsStore(context)
    while (true) {
        try {
        // Guardas otra vez en cada vuelta: nada se manda si el
        // canal o el paquete dicen que esto no es release.
        if (BuildConfig.DEBUG) return
        if (BuildConfig.STATS_CHANNEL != "release") return
        if (context.packageName.endsWith(".debug")) return
        val state = settings.anonymousStatsPingState()
        // Apagado = cero peticiones y cero UUID nuevo. Si lo
        // encienden después, reanuda en la próxima apertura:
        // este bucle no se queda vigilando el interruptor.
        if (!state.enabled) return
        val todayKey = anonymousStatsDayKey(dayOffset = 0)
        if (state.sentDate == todayKey) {
            // Ya contó hoy; si el proceso vive hasta mañana,
            // la siguiente vuelta manda el ping del día nuevo.
            delay(ANONYMOUS_STATS_RETRY_MS)
            continue
        }
        val attemptsToday = if (state.attemptsDate == todayKey) {
            state.attempts
        } else {
            0
        }
        if (attemptsToday >= ANONYMOUS_STATS_MAX_ATTEMPTS_PER_DAY) {
            delay(ANONYMOUS_STATS_RETRY_MS)
            continue
        }
        // El intento cuenta antes de salir a la red: si el
        // proceso muere en mitad, no se reintenta sin tope.
        settings.recordAnonymousStatsAttempt(todayKey)
        // Recién aquí, con todo comprobado, puede nacer el UUID.
        val uuid = settings.ensureAnonymousStatsUuid()
        val yesterdayKey = anonymousStatsDayKey(dayOffset = -1)
        val vote = PlayHistoryStore(context)
            .getTopSongForDay(yesterdayKey)
        val sent = sendAnonymousStatsPing(
            uuid = uuid,
            dateKey = todayKey,
            versionCode = BuildConfig.VERSION_CODE,
            channel = BuildConfig.STATS_CHANNEL,
            vote = vote
        )
        if (sent) {
            // «Enviado hoy» solo tras respuesta 2xx.
            settings.markAnonymousStatsSent(todayKey)
        }
        // Éxito: dormir hasta la siguiente comprobación (día
        // nuevo si el proceso sigue vivo). Fallo: reintento a
        // las 6 horas o en la siguiente apertura, con el tope
        // diario de arriba. Sin avisos en ningún caso.
        delay(ANONYMOUS_STATS_RETRY_MS)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Un fallo local tampoco avisa: reintento a las
            // 6 horas, con el tope diario ya contado arriba.
            delay(ANONYMOUS_STATS_RETRY_MS)
        }
    }
}

/** Día local yyyy-MM-dd con desplazamiento (0 = hoy, -1 = ayer). */
private fun anonymousStatsDayKey(dayOffset: Int): String {
    val calendar = Calendar.getInstance()
    calendar.add(Calendar.DAY_OF_YEAR, dayOffset)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .format(calendar.time)
}
