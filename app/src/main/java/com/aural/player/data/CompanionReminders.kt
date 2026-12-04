// Recordatorios con personalidad: racha, cumpleaños,
// desaparecido y resumen del domingo. Todo local, máximo
// una notificación al día entre 09:00 y 21:30.
package com.aural.player.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aural.player.MainActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import org.json.JSONObject

object CompanionReminders {

    private const val WORK_NAME = "aural_reminders"
    private const val CHANNEL_ID = "aural_reminders"
    private const val NOTIFICATION_ID = 7301

    /** Programa la próxima evaluación (09:00, dom. 18:00, 20:00). */
    fun scheduleNext(context: Context) {
        val now = Calendar.getInstance()
        val slots = mutableListOf<Calendar>()
        fun slot(hour: Int, minute: Int, dayOffset: Int): Calendar {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, dayOffset)
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal
        }
        slots += slot(9, 0, 0)
        if (now.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
            slots += slot(18, 0, 0)
        }
        slots += slot(20, 0, 0)
        slots += slot(9, 0, 1)
        val next = slots.firstOrNull {
            it.timeInMillis > now.timeInMillis + 60_000L
        } ?: slot(9, 0, 1)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(
                next.timeInMillis - now.timeInMillis,
                TimeUnit.MILLISECONDS
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    internal fun send(context: Context, text: String) {
        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(CHANNEL_ID) == null
        ) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Recordatorios de Aural",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        val pending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(context.applicationInfo.icon)
            .setContentTitle("Aural")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    internal fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
}

class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val settings = SettingsStore(context)
        try {
            if (!settings.remindersEnabled.first()) return Result.success()
            evaluate(context, settings)
        } catch (e: Exception) {
            // Un recordatorio jamás debe tumbar nada.
        } finally {
            if (settings.remindersEnabled.first()) {
                CompanionReminders.scheduleNext(context)
            }
        }
        return Result.success()
    }

    private suspend fun evaluate(
        context: Context,
        settings: SettingsStore
    ) {
        val now = Calendar.getInstance()
        val minutes = now.get(Calendar.HOUR_OF_DAY) * 60 +
            now.get(Calendar.MINUTE)
        if (minutes < 9 * 60 || minutes > 21 * 60 + 30) return
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayKey = fmt.format(now.time)
        val state = settings.reminderState()
        if (state.lastReminderDate == todayKey) return
        if (state.silenceUntil != null && todayKey <= state.silenceUntil) {
            return
        }
        val history = PlayHistoryStore(context)
        // ¿Ignoró el último? Sin escucha ni apertura desde el
        // aviso, cuenta como ignorado; 3 seguidos = 7 días callado.
        if (state.lastReminderDate != null &&
            state.lastReminderDate < todayKey
        ) {
            val responded = history.lastListenMs() >
                state.lastReminderSentMs ||
                state.lastAppOpenMs > state.lastReminderSentMs
            val ignored = if (responded) 0 else state.ignoredReminders + 1
            if (ignored >= 3) {
                val until = Calendar.getInstance()
                until.add(Calendar.DAY_OF_YEAR, 7)
                settings.setReminderSilenceUntil(fmt.format(until.time))
                settings.setIgnoredReminders(0)
                return
            }
            settings.setIgnoredReminders(ignored)
        }
        val info = history.getStreakInfo()
        val (current, _) = settings.updateStreakAnchor(info)
        val name = settings.userName.first()?.trim().orEmpty()
        val birthday = settings.birthday.first()
        val hour = now.get(Calendar.HOUR_OF_DAY)
        val caseKey = when {
            !birthday.isNullOrBlank() && name.isNotBlank() &&
                isBirthdayToday(birthday) -> "birthday"
            current >= 2 && !info.listenedToday && hour >= 20 -> "streak"
            info.daysSinceLastListen >= 3 -> "gone"
            now.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY &&
                hour >= 18 -> "sunday"
            else -> null
        } ?: return
        if (!CompanionReminders.hasPermission(context)) return
        val week = if (caseKey == "sunday") {
            history.getWeekStats()
        } else {
            null
        }
        if (caseKey == "sunday" &&
            (week == null || week.distinctSongs == 0)
        ) {
            return
        }
        val variants = variantsFor(caseKey)
        val lastIndex = try {
            JSONObject(state.variantsJson ?: "{}")
                .optInt(caseKey, -1)
        } catch (e: Exception) {
            -1
        }
        val index = (lastIndex + 1).mod(variants.size)
        val text = render(
            variants[index],
            name = name,
            streak = current,
            weekSongs = week?.distinctSongs ?: 0,
            favorite = week?.topSongs?.firstOrNull()?.title.orEmpty()
        )
        CompanionReminders.send(context, text)
        settings.setLastReminder(todayKey, System.currentTimeMillis())
        settings.setReminderVariant(caseKey, index)
    }

    private fun render(
        template: String,
        name: String,
        streak: Int,
        weekSongs: Int,
        favorite: String
    ): String {
        var text = template
            .replace("{n}", streak.toString())
            .replace("{x}", weekSongs.toString())
            .replace("{favorita}", favorite)
        text = if (name.isBlank()) {
            text.replace("{nombre}, ", "")
                .replace(", {nombre}", "")
                .replace("{nombre} ", "")
                .replace("{nombre}", "")
                .trim()
                .replaceFirstChar { it.uppercase() }
        } else {
            text.replace("{nombre}", name)
        }
        return text
    }

    private fun variantsFor(caseKey: String): List<String> =
        when (caseKey) {
            "birthday" -> listOf(
                "¡Feliz cumpleaños, {nombre}! 🎂 Hoy la playlist la eliges tú",
                "Hoy se celebra, {nombre} 🎉 Que suene tu canción favorita",
                "Feliz cumpleaños 🎂 Aural te guarda el primer play del día",
                "{nombre}, hoy manda tu gusto: pon la que quieras 🎧"
            )
            "streak" -> listOf(
                "{nombre}, tu racha de {n} días está mirando el reloj 🔥 Una canción y sigue viva",
                "Hoy no has sonado nada… tu racha de {n} días corre peligro 😏",
                "{n} días seguidos no se tiran así: dale play y salva tu racha 🔥",
                "Tu racha está a una canción de sobrevivir, {nombre} 🎧",
                "El silencio quiere romper tu racha de {n} días. No lo dejes 😎",
                "{nombre}, quedan horas para que tu racha se apague… una canción basta 🔥"
            )
            "gone" -> listOf(
                "Tus canciones te extrañan por aquí, {nombre} 🎶",
                "{nombre}, el silencio ya duró bastante… ¿le damos play? 😏",
                "Tu Sesión DJ lleva días esperando por ti 🎧",
                "Hace días que Aural no suena, {nombre}. Tu biblioteca pregunta por ti 👀",
                "¿Te desapareciste o estás guardando fuerzas para un temazo? 😎",
                "{nombre}, tu Top 10 se está enfriando… vuelve y caliéntalo 🔥"
            )
            else -> listOf(
                "Esta semana escuchaste {x} canciones, {nombre}. Tu favorita: {favorita} 🎧",
                "Tu semana en Aural: {x} canciones y {favorita} reinando 👑",
                "{nombre}, cerraste la semana con {x} canciones. La que más sonó: {favorita} 🔥",
                "Resumen rápido: {x} canciones esta semana. Tu número uno: {favorita} 🎶"
            )
        }
}
