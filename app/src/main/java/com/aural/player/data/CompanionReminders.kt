// Recordatorios de Auri, la mascota: racha, cumpleaños,
// desaparecido y resumen del domingo. Todo local, en
// momentos estratégicos (09:00, dom. 18:00, 20:00), máximo
// dos al día de casos distintos y sin silencio automático:
// manda el interruptor de Ajustes.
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
import com.aural.player.AuralMainActivity
import com.aural.player.ui.components.AuriPose
import com.aural.player.ui.components.auriBitmap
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

    internal fun send(context: Context, text: String, pose: AuriPose) {
        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(CHANNEL_ID) == null
        ) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Recordatorios de Auri",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val intent = Intent(context, AuralMainActivity::class.java)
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
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(context.applicationInfo.icon)
            .setContentTitle("Auri")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
        auriBitmap(pose)?.let { builder.setLargeIcon(it) }
        manager.notify(NOTIFICATION_ID, builder.build())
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
        val history = PlayHistoryStore(context)
        val info = history.getStreakInfo()
        val (current, _) = settings.updateStreakAnchor(info)
        val name = settings.userName.first()?.trim().orEmpty()
        val birthday = settings.birthday.first()
        val hour = now.get(Calendar.HOUR_OF_DAY)
        val isSunday = now.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
        val week = if (isSunday && hour >= 18) {
            history.getWeekStats()
        } else {
            null
        }
        // Desaparecido: día 3, día 5 y luego semanal. Insistente
        // sin ser pesado, y sin silencio automático.
        val goneDays = info.daysSinceLastListen
        val goneDue = goneDays == 3 || goneDays == 5 ||
            (goneDays > 5 && (goneDays - 5) % 7 == 0)
        // Momentos estratégicos: cada caso en su hora. Máximo
        // dos avisos al día, de casos distintos.
        val candidates = listOfNotNull(
            if (!birthday.isNullOrBlank() && name.isNotBlank() &&
                isBirthdayToday(birthday)
            ) {
                "birthday"
            } else {
                null
            },
            if (current >= 2 && !info.listenedToday && hour >= 20) {
                "streak"
            } else {
                null
            },
            if (isSunday && hour >= 18 &&
                week != null && week.distinctSongs > 0
            ) {
                "sunday"
            } else {
                null
            },
            if (goneDue) "gone" else null
        )
        val caseDates = try {
            JSONObject(state.caseDatesJson ?: "{}")
        } catch (e: Exception) {
            JSONObject()
        }
        val sentToday = candidates.filter {
            caseDates.optString(it) == todayKey
        }.toSet()
        val sentTodayCount = caseDates.keys().asSequence().count {
            caseDates.optString(it) == todayKey
        }
        if (sentTodayCount >= 2) return
        val caseKey = candidates.firstOrNull { it !in sentToday }
            ?: return
        if (!CompanionReminders.hasPermission(context)) return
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
        CompanionReminders.send(
            context,
            text,
            when (caseKey) {
                "birthday" -> AuriPose.CELEBRATING
                "streak" -> AuriPose.SAD_CALENDAR
                "gone" -> AuriPose.CANDLE
                else -> AuriPose.NIGHT
            }
        )
        settings.setLastReminder(todayKey, System.currentTimeMillis())
        settings.setReminderCaseDate(caseKey, todayKey)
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
                "¡Feliz cumpleaños, {nombre}! 🎂 Hoy la primera canción la eliges tú",
                "Hoy se celebra, {nombre} 🎉 Que suene tu favorita, yo pongo las notas",
                "Feliz cumpleaños 🎂 Te guardé el primer play del día",
                "{nombre}, hoy manda tu gusto: pon la que quieras 🎧"
            )
            "streak" -> listOf(
                "Tu racha de {n} días sigue ahí, {nombre}. Una canción y la cerramos bonito 🎧",
                "{n} días sonando… hoy todavía hay tiempo para una más, sin prisa 🌙",
                "Aquí estoy con el calendario, {nombre}: tu racha de {n} días espera una canción 🎶",
                "Una canción cortica y tu racha de {n} días queda completa. Tú decides 😎"
            )
            "gone" -> listOf(
                "Aquí sigo, {nombre} 🕯️ Cuando quieras, suena algo",
                "Tu biblioteca está tranquila, {nombre}. Sin apuro: aquí te espero 🎧",
                "Hace días que no suena nada por aquí… tu Sesión DJ sigue lista cuando vuelvas 🎶",
                "{nombre}, guardé tu sitio. Pon un tema y seguimos donde íbamos 😏"
            )
            else -> listOf(
                "Tu semana sonó a {favorita}, {nombre}. {x} canciones, nada mal 🎧",
                "Resumen de domingo: {x} canciones y {favorita} reinando 👑",
                "{nombre}, cerraste la semana con {x} canciones. La que más sonó: {favorita} 🎶",
                "Esta semana fueron {x} canciones. Tu número uno: {favorita}. Buen oído 😎"
            )
        }
}
