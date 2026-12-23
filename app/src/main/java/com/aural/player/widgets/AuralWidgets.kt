// Widget de Aural para la pantalla de inicio: Aurelio
// con su racha y frase del día. Los widgets de Radio
// (2026-12-22) y reproductor (2026-12-23) se quitaron
// por orden de Dahel; Radio Aural y la reproducción en
// la app no se tocan. Rectangular con bordes ligeramente
// redondeados, nada de cápsula/tamal. RemoteViews clásico,
// cero dependencias nuevas: Glance pediría una librería
// entera y HyperOS trata el RemoteViews de siempre sin
// sorpresas.
//
// Actualización sin drenar batería: el sistema refresca
// cada 30 min (updatePeriodMillis) y la app empuja el
// cambio al momento solo cuando cambia el tema
// (AuralApp). Sin polling.
package com.aural.player.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.LinearGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.aural.player.AuralApp
import com.aural.player.AuralMainActivity
import com.aural.player.R
import com.aural.player.data.PlayHistoryStore
import com.aural.player.ui.components.AuriPose
import com.aural.player.ui.components.auriPoseBitmap
import com.aural.player.ui.components.auriSeasonalGreeting
import com.aural.player.ui.theme.AppTheme
import com.aural.player.ui.theme.colorScheme
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Colores del tema actual para pintar un widget. */
private data class WidgetColors(
    val background: Int,
    val onBackground: Int,
    val muted: Int,
    val primary: Int,
    val primaryContainer: Int,
    val dark: Boolean
)

private suspend fun widgetColors(context: Context): WidgetColors {
    val app = context.applicationContext as? AuralApp
    val themeName = runCatching {
        app?.settings?.appTheme?.first()
    }.getOrNull() ?: "BOSQUE"
    val theme = runCatching { AppTheme.valueOf(themeName) }
        .getOrDefault(AppTheme.BOSQUE)
    val scheme = theme.colorScheme()
    val background = scheme.surface.toArgb()
    return WidgetColors(
        background = background,
        onBackground = scheme.onSurface.toArgb(),
        muted = scheme.onSurfaceVariant.toArgb(),
        primary = scheme.primary.toArgb(),
        primaryContainer = scheme.primaryContainer.toArgb(),
        dark = android.graphics.Color.luminance(background) < 0.5f
    )
}

private fun blend(a: Int, b: Int, fraction: Float): Int {
    fun channel(shift: Int): Int {
        val av = (a shr shift) and 0xFF
        val bv = (b shr shift) and 0xFF
        return (av + (bv - av) * fraction).toInt()
    }
    return android.graphics.Color.rgb(
        channel(16), channel(8), channel(0)
    )
}

private fun withAlpha(color: Int, alpha: Int): Int =
    android.graphics.Color.argb(
        alpha,
        android.graphics.Color.red(color),
        android.graphics.Color.green(color),
        android.graphics.Color.blue(color)
    )

/**
 * Rectángulo estilo Dynamic Aural: bordes ligeramente
 * redondeados (nada de cápsula), degradado del tema con
 * un toque del primario, borde fino y resplandor suave
 * en la esquina. Bitmap porque RemoteViews no tiñe formas
 * con degradado; se estira al tamaño del widget.
 */
private fun rectangularBackground(colors: WidgetColors): Bitmap {
    // Ligero a propósito: el parcel de RemoteViews tiene
    // límite y un fondo 880x440 lo acercaba al borde en
    // HyperOS («no se puede cargar»). Un degradado se
    // estira sin perder nada visible.
    val width = 560
    val height = 280
    val bitmap = Bitmap.createBitmap(
        width, height, Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    val rect = RectF(3f, 3f, width - 3f, height - 3f)
    val radius = 40f
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            blend(colors.background, colors.primary, 0.16f),
            colors.background,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(rect, radius, radius, fill)
    val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(colors.primary, 46)
    }
    canvas.drawCircle(width - 45f, 25f, 120f, glow)
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = withAlpha(colors.primary, 90)
    }
    canvas.drawRoundRect(rect, radius, radius, border)
    return bitmap
}

/** Círculo suave tras Aurelio en el tamaño compacto. */
private fun circleBackground(color: Int): Bitmap {
    val size = 120
    val bitmap = Bitmap.createBitmap(
        size, size, Bitmap.Config.ARGB_8888
    )
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
    }
    Canvas(bitmap).drawCircle(
        size / 2f, size / 2f, size / 2f - 2f, paint
    )
    return bitmap
}

private fun openAppIntent(context: Context): PendingIntent {
    val intent = Intent(context, AuralMainActivity::class.java)
        .addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        )
    return PendingIntent.getActivity(
        context, 900, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or
            PendingIntent.FLAG_IMMUTABLE
    )
}

object AuralWidgets {

    private val scope = CoroutineScope(Dispatchers.IO)

    /** Refresca el widget (tema, arranque, sistema). */
    fun updateAll(context: Context) {
        updateAuri(context)
    }

    private fun isFullSize(
        manager: AppWidgetManager,
        id: Int,
        minHeightDp: Int
    ): Boolean {
        val height = manager.getAppWidgetOptions(id).getInt(
            AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0
        )
        // 0 = el launcher no lo dice: se asume 4x2.
        return height == 0 || height >= minHeightDp
    }

    fun updateAuri(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, AuriWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return
        scope.launch {
            val fullIds = ids.filter { isFullSize(manager, it, 120) }
            val compactIds = ids.filter { it !in fullIds }
            if (fullIds.isNotEmpty()) {
                val views = runCatching {
                    buildAuriViews(context, true)
                }.getOrElse { fallbackAuriViews(context, true) }
                fullIds.forEach {
                    runCatching { manager.updateAppWidget(it, views) }
                }
            }
            if (compactIds.isNotEmpty()) {
                val views = runCatching {
                    buildAuriViews(context, false)
                }.getOrElse { fallbackAuriViews(context, false) }
                compactIds.forEach {
                    runCatching { manager.updateAppWidget(it, views) }
                }
            }
        }
    }

    private fun fallbackAuriViews(
        context: Context,
        full: Boolean
    ): RemoteViews {
        val views = RemoteViews(
            context.packageName,
            if (full) R.layout.widget_auri
            else R.layout.widget_auri_compact
        )
        views.setOnClickPendingIntent(
            R.id.widget_root, openAppIntent(context)
        )
        views.setTextViewText(R.id.widget_streak, "Aurelio")
        views.setTextViewText(
            R.id.widget_phrase, "Sin culpa, a tu ritmo"
        )
        return views
    }

    private suspend fun buildAuriViews(
        context: Context,
        full: Boolean
    ): RemoteViews {
        val colors = widgetColors(context)
        val app = context.applicationContext as? AuralApp
        val info = runCatching {
            PlayHistoryStore(context).getStreakInfo()
        }.getOrNull()
        val streak = if (info != null && app != null) {
            runCatching {
                app.settings.updateStreakAnchor(info).first
            }.getOrDefault(info.currentStreak)
        } else {
            info?.currentStreak ?: 0
        }
        val listenedToday = info?.listenedToday == true
        val seasonal = auriSeasonalGreeting()
        val pose = when {
            seasonal != null -> seasonal.pose
            streak > 0 && listenedToday -> AuriPose.CELEBRATING
            LocalTime.now().hour >= 22 ||
                LocalTime.now().hour < 6 -> AuriPose.NIGHT
            else -> AuriPose.BASE
        }
        val phrases = listOf(
            "Sin ruido, solo tu música 🎧",
            "Hoy suena a buen día",
            "Tu punto está guardado, tranquilo",
            "Una canción y se arregla la noche 🌙",
            "Aquí mando tu gusto, no el algoritmo",
            "Descargas listas, apagón sin drama 🕯️",
            "Radio Cuba te espera en vivo 📻"
        )
        // Si hoy aún no sonó nada, la frase del día se
        // sustituye por un mensaje a la acción sin culpa;
        // la temporada se suma, no se pierde.
        val phrase = when {
            !listenedToday && seasonal != null ->
                (if (seasonal.pose == AuriPose.CHRISTMAS) {
                    "¡Feliz Navidad! 🎄 "
                } else {
                    "¡Feliz Año Nuevo! 🎉 "
                }) + "¿Ponemos algo? Tu racha te espera 🎧"
            !listenedToday && streak > 0 ->
                "¿Ponemos algo? Tu racha te espera 🎧"
            !listenedToday ->
                "¿Ponemos algo? Aurelio te guarda " +
                    "el punto 🎧"
            seasonal != null -> seasonal.text
            streak > 0 ->
                "¡Racha viva! Hoy ya sonó tu música 🎉"
            else -> phrases[
                LocalDate.now().dayOfYear % phrases.size
            ]
        }

        val views = RemoteViews(
            context.packageName,
            if (full) R.layout.widget_auri
            else R.layout.widget_auri_compact
        )
        views.setImageViewBitmap(
            R.id.widget_bg, rectangularBackground(colors)
        )
        views.setOnClickPendingIntent(
            R.id.widget_root, openAppIntent(context)
        )
        if (!full) {
            views.setImageViewBitmap(
                R.id.widget_auri_glow,
                circleBackground(
                    withAlpha(colors.primaryContainer, 200)
                )
            )
        }
        views.setInt(
            R.id.widget_flame, "setColorFilter",
            android.graphics.Color.rgb(255, 122, 26)
        )
        auriPoseBitmap(pose, colors.dark)?.let { bitmap ->
            // Pose a tamaño de widget: la hoja nativa pesa
            // de más en el parcel de RemoteViews.
            val maxSide = 320
            val scaled = if (maxOf(bitmap.width, bitmap.height) > maxSide) {
                val f = maxSide.toFloat() /
                    maxOf(bitmap.width, bitmap.height)
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * f).toInt().coerceAtLeast(1),
                    (bitmap.height * f).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
            views.setImageViewBitmap(R.id.widget_auri_image, scaled)
        }
        views.setTextViewText(
            R.id.widget_streak,
            when {
                full && streak == 1 -> "1 día"
                full && streak > 1 -> "$streak días"
                full -> "Aurelio"
                streak == 1 -> "Racha de 1 día"
                streak > 1 -> "Racha de $streak días"
                else -> "Aurelio te espera"
            }
        )
        views.setTextColor(R.id.widget_streak, colors.onBackground)
        views.setTextViewText(R.id.widget_phrase, phrase)
        views.setTextColor(R.id.widget_phrase, colors.muted)
        return views
    }

}

class AuriWidgetProvider : AppWidgetProvider() {
    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        AuralWidgets.updateAuri(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        AuralWidgets.updateAuri(context)
    }
}

