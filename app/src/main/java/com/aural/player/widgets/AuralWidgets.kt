// Widgets de Aural para la pantalla de inicio (aprobados
// por Dahel el 2026-12-21; rediseño con sus referencias
// esa noche): reproductor calcado de la Dynamic Aural en
// 4x2, Aurelio tipo Duolingo buena onda y Radio en vivo.
// Rectangulares con bordes ligeramente redondeados, nada
// de cápsula/tamal. RemoteViews
// clásico, cero dependencias nuevas: Glance pediría una
// librería entera para tres tarjetas y HyperOS trata el
// RemoteViews de siempre sin sorpresas.
//
// Actualización sin drenar batería: el sistema refresca
// cada 30 min (updatePeriodMillis) y la app empuja el
// cambio al momento solo cuando cambia la canción, el
// play/pausa, la favorita o el tema (MusicService y
// AuralApp). Los oyentes de radio se piden solo al
// refrescar el widget o al tocar su botón de refresco,
// nunca en un bucle.
package com.aural.player.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.aural.player.AuralApp
import com.aural.player.AuralMainActivity
import com.aural.player.R
import com.aural.player.AudioSearchTileService
import com.aural.player.data.PlayHistoryStore
import com.aural.player.playback.RepeatMode
import com.aural.player.shared.RADIO_JAM_DIRECT_HTTP_BASE
import com.aural.player.shared.RADIO_JAM_WEB_HTTP_BASE
import com.aural.player.ui.components.AuriPose
import com.aural.player.ui.components.auriPoseBitmap
import com.aural.player.ui.components.auriSeasonalGreeting
import com.aural.player.ui.theme.AppTheme
import com.aural.player.ui.theme.colorScheme
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Colores del tema actual para pintar un widget. */
private data class WidgetColors(
    val background: Int,
    val onBackground: Int,
    val muted: Int,
    val primary: Int,
    val onPrimary: Int,
    val surfaceVariant: Int,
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
        onPrimary = scheme.onPrimary.toArgb(),
        surfaceVariant = scheme.surfaceVariant.toArgb(),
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
    val width = 880
    val height = 440
    val bitmap = Bitmap.createBitmap(
        width, height, Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    val rect = RectF(3f, 3f, width - 3f, height - 3f)
    val radius = 64f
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
    canvas.drawCircle(width - 70f, 40f, 190f, glow)
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = withAlpha(colors.primary, 90)
    }
    canvas.drawRoundRect(rect, radius, radius, border)
    return bitmap
}

/** Círculo para controles: primario lleno o suave. */
private fun circleBackground(color: Int): Bitmap {
    val size = 160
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

/** Panel interior redondeado (filas de radio, píldora racha). */
private fun panelBackground(color: Int): Bitmap {
    val width = 880
    val height = 220
    val bitmap = Bitmap.createBitmap(
        width, height, Bitmap.Config.ARGB_8888
    )
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
    }
    Canvas(bitmap).drawRoundRect(
        RectF(2f, 2f, width - 2f, height - 2f),
        44f, 44f, paint
    )
    return bitmap
}

/** Píldora «Abrir Aural» de la Dynamic Aural. */
private fun pillBackground(color: Int): Bitmap {
    val width = 640
    val height = 160
    val bitmap = Bitmap.createBitmap(
        width, height, Bitmap.Config.ARGB_8888
    )
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
    }
    Canvas(bitmap).drawRoundRect(
        RectF(2f, 2f, width - 2f, height - 2f),
        height / 2f, height / 2f, paint
    )
    return bitmap
}

/** Onda de colores de la Dynamic Aural, en reposo o viva. */
private fun waveBitmap(colors: WidgetColors, playing: Boolean): Bitmap {
    val width = 320
    val height = 150
    val bitmap = Bitmap.createBitmap(
        width, height, Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    val waves = listOf(
        android.graphics.Color.rgb(46, 211, 183) to 0f,
        android.graphics.Color.rgb(139, 92, 246) to 2.1f,
        android.graphics.Color.rgb(255, 122, 26) to 4.2f
    )
    val amp = if (playing) height * 0.38f else height * 0.14f
    waves.forEach { (color, offset) ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = withAlpha(color, 220)
            style = Paint.Style.STROKE
            strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND
        }
        val path = Path()
        for (step in 0..48) {
            val x = width * step / 48f
            val y = height / 2f +
                kotlin.math.sin(offset + x / width * 6.28f) * amp
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, paint)
    }
    return bitmap
}

/** Barra de progreso con pulgar, como la isla expandida. */
private fun progressBitmap(
    colors: WidgetColors,
    fraction: Float
): Bitmap {
    val width = 880
    val height = 72
    val bitmap = Bitmap.createBitmap(
        width, height, Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    val midY = height / 2f
    val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(colors.muted, 90)
        strokeWidth = 10f
        strokeCap = Paint.Cap.ROUND
    }
    canvas.drawLine(24f, midY, width - 24f, midY, track)
    val fillX = 24f + (width - 48f) * fraction.coerceIn(0f, 1f)
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.primary
        strokeWidth = 10f
        strokeCap = Paint.Cap.ROUND
    }
    canvas.drawLine(24f, midY, fillX, midY, fill)
    val thumb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.primary
    }
    canvas.drawCircle(fillX, midY, 20f, thumb)
    return bitmap
}

private fun formatWidgetMs(ms: Long): String {
    val totalSec = (ms / 1000).toInt().coerceAtLeast(0)
    return "${totalSec / 60}:" +
        (totalSec % 60).toString().padStart(2, '0')
}

/** Portada con esquinas redondeadas y borde fino. */
private fun roundedCover(source: Bitmap, border: Int): Bitmap {
    val size = 256
    val bitmap = Bitmap.createBitmap(
        size, size, Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    val path = Path().apply {
        addRoundRect(
            RectF(0f, 0f, size.toFloat(), size.toFloat()),
            52f, 52f, Path.Direction.CW
        )
    }
    canvas.clipPath(path)
    val side = minOf(source.width, source.height)
    val left = (source.width - side) / 2
    val top = (source.height - side) / 2
    canvas.drawBitmap(
        source,
        Rect(left, top, left + side, top + side),
        Rect(0, 0, size, size),
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    )
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = withAlpha(border, 110)
    }
    canvas.drawRoundRect(
        RectF(2f, 2f, size - 2f, size - 2f), 50f, 50f, stroke
    )
    return bitmap
}

/**
 * Sin portada: degradado del tema con el logo Aural
 * (punto + tres barras). Nunca un cuadrado vacío.
 */
private fun coverPlaceholder(colors: WidgetColors): Bitmap {
    val size = 256
    val bitmap = Bitmap.createBitmap(
        size, size, Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    val path = Path().apply {
        addRoundRect(
            RectF(0f, 0f, size.toFloat(), size.toFloat()),
            52f, 52f, Path.Direction.CW
        )
    }
    canvas.clipPath(path)
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            blend(colors.primaryContainer, colors.primary, 0.35f),
            colors.primaryContainer,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), fill)
    val logo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.onPrimary
    }
    canvas.drawCircle(62f, 128f, 17f, logo)
    val bars = listOf(58f, 96f, 74f)
    bars.forEachIndexed { index, barHeight ->
        val x = 102f + index * 40f
        canvas.drawRoundRect(
            RectF(x, 128f - barHeight / 2, x + 24f, 128f + barHeight / 2),
            12f, 12f, logo
        )
    }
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

/** Abrir la app en una pantalla (buscar / reconocer). */
private fun openAppIntent(
    context: Context,
    extra: String,
    requestCode: Int
): PendingIntent {
    val intent = Intent(context, AuralMainActivity::class.java)
        .putExtra(extra, true)
        .addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        )
    return PendingIntent.getActivity(
        context, requestCode, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or
            PendingIntent.FLAG_IMMUTABLE
    )
}

private fun actionIntent(
    context: Context,
    provider: Class<*>,
    action: String,
    requestCode: Int
): PendingIntent {
    val intent = Intent(context, provider).setAction(action)
    return PendingIntent.getBroadcast(
        context, requestCode, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or
            PendingIntent.FLAG_IMMUTABLE
    )
}

private var cachedCoverUri: String? = null
private var cachedCover: Bitmap? = null

/** Portada chica para el widget, local u online. */
private fun loadCover(context: Context, uriText: String?): Bitmap? {
    if (uriText.isNullOrBlank()) return null
    if (uriText == cachedCoverUri) return cachedCover
    val loaded = runCatching {
        val bytes = when {
            uriText.startsWith("http://") ||
                uriText.startsWith("https://") -> {
                val connection = URL(uriText)
                    .openConnection() as HttpURLConnection
                connection.connectTimeout = 4_000
                connection.readTimeout = 4_000
                connection.instanceFollowRedirects = true
                connection.setRequestProperty(
                    "User-Agent", "AuralPlayer/1.7.0 (Android)"
                )
                if (connection.responseCode !in 200..299) {
                    return@runCatching null
                }
                connection.inputStream.use { it.readBytes() }
            }
            uriText.startsWith("file://") -> {
                val path = Uri.parse(uriText).path
                    ?: return@runCatching null
                FileInputStream(File(path)).use { it.readBytes() }
            }
            uriText.startsWith("/") ->
                FileInputStream(File(uriText)).use { it.readBytes() }
            else -> context.contentResolver
                .openInputStream(Uri.parse(uriText))
                ?.use { it.readBytes() }
        } ?: return@runCatching null
        if (bytes.size < 100) return@runCatching null
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth < 8 || bounds.outHeight < 8) {
            return@runCatching null
        }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 256 &&
            bounds.outHeight / (sample * 2) >= 256
        ) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }.getOrNull()
    if (loaded != null) {
        cachedCoverUri = uriText
        cachedCover = loaded
    }
    return loaded
}

object AuralWidgets {

    const val ACTION_TOGGLE_PLAY =
        "com.aural.player.widget.TOGGLE_PLAY"
    const val ACTION_NEXT = "com.aural.player.widget.NEXT"
    const val ACTION_PREVIOUS =
        "com.aural.player.widget.PREVIOUS"
    const val ACTION_FAVORITE =
        "com.aural.player.widget.FAVORITE"
    const val ACTION_REFRESH_RADIO =
        "com.aural.player.widget.REFRESH_RADIO"
    const val ACTION_REPEAT = "com.aural.player.widget.REPEAT"

    private val scope = CoroutineScope(Dispatchers.IO)

    // MediaController solo acepta llamadas en el hilo
    // principal (crash 2026-12-21 en el widget): toda
    // acción del reproductor va por aquí, nunca por IO.
    private val mainScope =
        CoroutineScope(Dispatchers.Main.immediate)

    /** Refresca los tres widgets (tema, arranque, sistema). */
    fun updateAll(context: Context) {
        updatePlayer(context)
        updateAuri(context)
        updateRadio(context)
    }

    // Progreso del reproductor: refresco ligero cada 15 s
    // solo mientras suena y hay widget; en pausa o sin
    // widget no corre nada. Sin polling agresivo.
    private var progressJob: Job? = null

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

    fun updatePlayer(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, PlayerWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return
        // La posición se lee en el hilo principal: tocar el
        // MediaController desde IO fue el crash del widget.
        mainScope.launch {
            val app = context.applicationContext as? AuralApp
            val positionMs = runCatching {
                app?.playback?.currentPositionMs() ?: 0L
            }.getOrDefault(0L)
            val playing =
                app?.playback?.state?.value?.isPlaying == true
            scope.launch {
                val fullIds = ids.filter { isFullSize(manager, it, 140) }
                val compactIds = ids.filter { it !in fullIds }
                if (fullIds.isNotEmpty()) {
                    val views =
                        buildPlayerViews(context, true, positionMs)
                    fullIds.forEach { manager.updateAppWidget(it, views) }
                }
                if (compactIds.isNotEmpty()) {
                    val views =
                        buildPlayerViews(context, false, positionMs)
                    compactIds.forEach {
                        manager.updateAppWidget(it, views)
                    }
                }
            }
            progressJob?.cancel()
            if (playing) {
                progressJob = scope.launch {
                    delay(15_000L)
                    updatePlayer(context)
                }
            }
        }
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
                val views = buildAuriViews(context, true)
                fullIds.forEach { manager.updateAppWidget(it, views) }
            }
            if (compactIds.isNotEmpty()) {
                val views = buildAuriViews(context, false)
                compactIds.forEach { manager.updateAppWidget(it, views) }
            }
        }
    }

    fun updateRadio(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, RadioWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return
        scope.launch {
            val views = buildRadioViews(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }

    private suspend fun buildPlayerViews(
        context: Context,
        full: Boolean,
        positionMs: Long
    ): RemoteViews {
        val colors = widgetColors(context)
        val app = context.applicationContext as? AuralApp
        val state = app?.playback?.state?.value
        val song = state?.currentSong
        val isPlaying = state?.isPlaying == true
        val isFavorite = song != null && runCatching {
            app?.settings?.favorites?.first()
                ?.contains(song.id) == true
        }.getOrDefault(false)

        val views = RemoteViews(
            context.packageName,
            if (full) R.layout.widget_player
            else R.layout.widget_player_compact
        )
        views.setImageViewBitmap(
            R.id.widget_bg, rectangularBackground(colors)
        )
        views.setOnClickPendingIntent(
            R.id.widget_root, openAppIntent(context)
        )
        views.setTextViewText(
            R.id.widget_title,
            song?.title ?: "Aural"
        )
        views.setTextColor(R.id.widget_title, colors.onBackground)
        views.setTextViewText(
            R.id.widget_artist,
            song?.artist ?: "Toca para poner tu música"
        )
        views.setTextColor(R.id.widget_artist, colors.muted)

        if (full) {
            views.setImageViewBitmap(
                R.id.widget_wave, waveBitmap(colors, isPlaying)
            )
            val durationMs = state?.durationMs ?: 0L
            val fraction = if (durationMs > 0) {
                positionMs.toFloat() / durationMs
            } else {
                0f
            }
            views.setImageViewBitmap(
                R.id.widget_progress,
                progressBitmap(colors, fraction)
            )
            views.setTextViewText(
                R.id.widget_elapsed, formatWidgetMs(positionMs)
            )
            views.setTextColor(R.id.widget_elapsed, colors.muted)
            views.setTextViewText(
                R.id.widget_total, formatWidgetMs(durationMs)
            )
            views.setTextColor(R.id.widget_total, colors.muted)
            // Modo de reproducción de la isla: repetir todo,
            // repetir uno, aleatorio, sin repetir.
            val shuffle = state?.shuffleEnabled == true
            val repeatMode = state?.repeatMode ?: RepeatMode.OFF
            views.setImageViewResource(
                R.id.widget_repeat,
                when {
                    shuffle -> R.drawable.ic_notif_shuffle
                    repeatMode == RepeatMode.ONE ->
                        R.drawable.ic_notif_repeat_one
                    repeatMode == RepeatMode.ALL ->
                        R.drawable.ic_notif_repeat
                    else -> R.drawable.ic_notif_repeat_off
                }
            )
            views.setInt(
                R.id.widget_repeat, "setColorFilter",
                if (shuffle || repeatMode != RepeatMode.OFF) {
                    colors.primary
                } else {
                    colors.muted
                }
            )
            views.setImageViewBitmap(
                R.id.widget_search_bg,
                circleBackground(
                    withAlpha(colors.surfaceVariant, 190)
                )
            )
            views.setImageViewBitmap(
                R.id.widget_mic_bg,
                circleBackground(
                    withAlpha(colors.surfaceVariant, 190)
                )
            )
            views.setImageViewBitmap(
                R.id.widget_open_bg,
                pillBackground(
                    withAlpha(colors.surfaceVariant, 220)
                )
            )
            views.setInt(
                R.id.widget_search, "setColorFilter",
                colors.onBackground
            )
            views.setInt(
                R.id.widget_mic, "setColorFilter",
                colors.onBackground
            )
            views.setInt(
                R.id.widget_open_icon, "setColorFilter",
                colors.onBackground
            )
            views.setTextColor(
                R.id.widget_open_text, colors.onBackground
            )
            // Buscar y micrófono: los mismos intents que la
            // Dynamic Aural (Descargas/búsqueda y reconocer).
            views.setOnClickPendingIntent(
                R.id.widget_search,
                openAppIntent(
                    context,
                    AuralMainActivity.EXTRA_OPEN_YOUTUBE_TAB, 905
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_mic,
                openAppIntent(
                    context,
                    AudioSearchTileService.EXTRA_OPEN_AUDIO_SEARCH,
                    906
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_open, openAppIntent(context)
            )
            views.setOnClickPendingIntent(
                R.id.widget_repeat,
                actionIntent(
                    context, PlayerWidgetProvider::class.java,
                    ACTION_REPEAT, 907
                )
            )
        } else {
            views.setTextViewText(
                R.id.widget_status,
                when {
                    song == null -> "● AURAL"
                    isPlaying -> "● SONANDO"
                    else -> "● PAUSADO"
                }
            )
            views.setTextColor(R.id.widget_status, colors.primary)
        }

        // Grande primero y pequeña de respaldo: si la
        // grande falla (red, URL caduca) no se queda el
        // hueco; sin ninguna, placeholder con el logo.
        val cover = loadCover(context, song?.albumArtLargeUri)
            ?: loadCover(context, song?.albumArtUri)
        views.setImageViewBitmap(
            R.id.widget_cover,
            if (cover != null) {
                roundedCover(cover, colors.primary)
            } else {
                coverPlaceholder(colors)
            }
        )

        views.setImageViewBitmap(
            R.id.widget_play_bg, circleBackground(colors.primary)
        )
        views.setImageViewResource(
            R.id.widget_play,
            if (isPlaying) R.drawable.ic_widget_pause
            else R.drawable.ic_widget_play
        )
        listOf(
            R.id.widget_previous, R.id.widget_next
        ).forEach { id ->
            views.setInt(id, "setColorFilter", colors.onBackground)
        }
        views.setInt(
            R.id.widget_play, "setColorFilter", colors.onPrimary
        )
        views.setImageViewResource(
            R.id.widget_favorite,
            if (isFavorite) R.drawable.ic_notif_favorite
            else R.drawable.ic_notif_favorite_border
        )
        views.setInt(
            R.id.widget_favorite, "setColorFilter",
            if (isFavorite) colors.primary else colors.muted
        )

        val provider = PlayerWidgetProvider::class.java
        views.setOnClickPendingIntent(
            R.id.widget_play,
            actionIntent(context, provider, ACTION_TOGGLE_PLAY, 901)
        )
        views.setOnClickPendingIntent(
            R.id.widget_next,
            actionIntent(context, provider, ACTION_NEXT, 902)
        )
        views.setOnClickPendingIntent(
            R.id.widget_previous,
            actionIntent(
                context, provider, ACTION_PREVIOUS, 903
            )
        )
        views.setOnClickPendingIntent(
            R.id.widget_favorite,
            actionIntent(
                context, provider, ACTION_FAVORITE, 904
            )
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
        val userName = runCatching {
            app?.settings?.userName?.first()?.trim().orEmpty()
        }.getOrDefault("")
        val basePhrase = seasonal?.text ?: when {
            streak > 0 && listenedToday ->
                "¡Racha viva! Hoy ya sonó tu música 🎉"
            streak > 0 ->
                "Tu racha te espera, sin culpa"
            else -> phrases[
                LocalDate.now().dayOfYear % phrases.size
            ]
        }
        val phrase = if (full && userName.isNotBlank() &&
            seasonal == null
        ) {
            "$userName… $basePhrase"
        } else {
            basePhrase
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
        if (full) {
            // Semana real: últimos 7 días con escucha.
            val letters = listOf("L", "M", "X", "J", "V", "S", "D")
            val last7 = info?.last7Days ?: emptyList()
            val letterIds = listOf(
                R.id.widget_day1_letter, R.id.widget_day2_letter,
                R.id.widget_day3_letter, R.id.widget_day4_letter,
                R.id.widget_day5_letter, R.id.widget_day6_letter,
                R.id.widget_day7_letter
            )
            val bgIds = listOf(
                R.id.widget_day1_bg, R.id.widget_day2_bg,
                R.id.widget_day3_bg, R.id.widget_day4_bg,
                R.id.widget_day5_bg, R.id.widget_day6_bg,
                R.id.widget_day7_bg
            )
            val checkIds = listOf(
                R.id.widget_day1_check, R.id.widget_day2_check,
                R.id.widget_day3_check, R.id.widget_day4_check,
                R.id.widget_day5_check, R.id.widget_day6_check,
                R.id.widget_day7_check
            )
            for (index in 0 until 7) {
                val date = LocalDate.now().minusDays(6L - index)
                views.setTextViewText(
                    letterIds[index],
                    letters[date.dayOfWeek.value - 1]
                )
                views.setTextColor(
                    letterIds[index],
                    if (index == 6) colors.primary else colors.muted
                )
                val heard = last7.getOrElse(index) { false }
                views.setImageViewBitmap(
                    bgIds[index],
                    circleBackground(
                        if (heard) colors.primary
                        else withAlpha(colors.surfaceVariant, 170)
                    )
                )
                views.setViewVisibility(
                    checkIds[index],
                    if (heard) View.VISIBLE else View.INVISIBLE
                )
                views.setInt(
                    checkIds[index], "setColorFilter",
                    colors.onPrimary
                )
            }
        }
        auriPoseBitmap(pose, colors.dark)?.let { bitmap ->
            views.setImageViewBitmap(R.id.widget_auri_image, bitmap)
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

    private data class StationInfo(
        val code: String,
        val listeners: Int,
        val title: String?,
        val artist: String?
    )

    /** GET /rooms por el puente y, si falla, directo. */
    private fun fetchStations(): List<StationInfo>? {
        for (base in listOf(
            RADIO_JAM_WEB_HTTP_BASE,
            RADIO_JAM_DIRECT_HTTP_BASE
        )) {
            val parsed = runCatching {
                val connection = URL("$base/rooms")
                    .openConnection() as HttpURLConnection
                connection.connectTimeout = 5_000
                connection.readTimeout = 5_000
                val text = connection.inputStream
                    .bufferedReader().use { it.readText() }
                val rooms = JSONObject(text).optJSONArray("rooms")
                    ?: return@runCatching null
                val stations = mutableListOf<StationInfo>()
                for (i in 0 until rooms.length()) {
                    val room = rooms.optJSONObject(i) ?: continue
                    val code = room.optString("code")
                    if (code != "CUBA" && code != "INTERNACIONAL") {
                        continue
                    }
                    val track = room.optJSONObject("now_playing")
                        ?.optJSONObject("track")
                    stations += StationInfo(
                        code = code,
                        listeners = room.optInt("listeners", 0),
                        title = track?.optString("title")
                            ?.takeIf { it.isNotBlank() },
                        artist = track?.optString("artist")
                            ?.takeIf { it.isNotBlank() }
                    )
                }
                stations.takeIf { it.isNotEmpty() }
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun joinStationIntent(
        context: Context,
        code: String,
        requestCode: Int
    ): PendingIntent {
        // Camino existente de invitación: la app abre Radio
        // Aural y entra a la emisora con el nombre del
        // perfil (handleJamLinkIntent). El controlador de
        // sala vive en el ViewModel con su puente de
        // reproducción; duplicarlo en el widget rompería la
        // sincronía, así que el play entra por esa puerta.
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("aural://jam?code=$code")
        ).setPackage(context.packageName)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )
    }

    private suspend fun buildRadioViews(
        context: Context
    ): RemoteViews {
        val colors = widgetColors(context)
        val stations = fetchStations()
        val views = RemoteViews(
            context.packageName, R.layout.widget_radio
        )
        views.setImageViewBitmap(
            R.id.widget_bg, rectangularBackground(colors)
        )
        views.setOnClickPendingIntent(
            R.id.widget_root, openAppIntent(context)
        )
        views.setTextColor(R.id.widget_radio_title, colors.primary)
        listOf(
            R.id.widget_cuba_bg, R.id.widget_intl_bg
        ).forEach { id ->
            views.setImageViewBitmap(
                id,
                panelBackground(
                    withAlpha(colors.surfaceVariant, 150)
                )
            )
        }
        listOf(
            R.id.widget_cuba_play_bg, R.id.widget_intl_play_bg
        ).forEach { id ->
            views.setImageViewBitmap(
                id, circleBackground(colors.primary)
            )
        }
        views.setInt(
            R.id.widget_radio_refresh, "setColorFilter",
            colors.muted
        )
        views.setOnClickPendingIntent(
            R.id.widget_radio_refresh,
            actionIntent(
                context, RadioWidgetProvider::class.java,
                ACTION_REFRESH_RADIO, 910
            )
        )

        fun fillStation(
            code: String,
            nameId: Int,
            detailId: Int,
            playId: Int,
            requestCode: Int
        ) {
            val station = stations?.firstOrNull { it.code == code }
            views.setTextViewText(nameId, code)
            views.setTextColor(nameId, colors.onBackground)
            val detail = when {
                stations == null ->
                    "Sin conexión con la radio"
                station == null -> "En vivo"
                else -> buildString {
                    append(
                        if (station.listeners == 1) {
                            "1 oyente"
                        } else {
                            "${station.listeners} oyentes"
                        }
                    )
                    val song = listOfNotNull(
                        station.title, station.artist
                    ).joinToString(" · ")
                    if (song.isNotBlank()) append(" · $song")
                }
            }
            views.setTextViewText(detailId, detail)
            views.setTextColor(detailId, colors.muted)
            views.setInt(playId, "setColorFilter", colors.onPrimary)
            views.setOnClickPendingIntent(
                playId,
                joinStationIntent(context, code, requestCode)
            )
        }

        fillStation(
            "CUBA", R.id.widget_cuba_name,
            R.id.widget_cuba_detail, R.id.widget_cuba_play, 911
        )
        fillStation(
            "INTERNACIONAL", R.id.widget_intl_name,
            R.id.widget_intl_detail, R.id.widget_intl_play, 912
        )
        return views
    }

    /** Acciones del reproductor: camino de siempre. */
    fun handlePlayerAction(context: Context, action: String?) {
        val app = context.applicationContext as? AuralApp ?: return
        mainScope.launch {
            when (action) {
                ACTION_TOGGLE_PLAY -> {
                    if (app.playback.state.value.currentSong == null) {
                        context.startActivity(
                            Intent(
                                context,
                                AuralMainActivity::class.java
                            ).addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                            )
                        )
                    } else {
                        app.playback.togglePlayPause()
                    }
                }
                ACTION_REPEAT -> app.playback.cyclePlayMode()
                ACTION_NEXT -> app.playback.seekToNext()
                ACTION_PREVIOUS -> app.playback.seekToPrevious()
                ACTION_FAVORITE -> {
                    app.playback.state.value.currentSong?.id?.let {
                        app.settings.toggleFavorite(it)
                    }
                }
                else -> return@launch
            }
            delay(350L)
            updatePlayer(context)
        }
    }
}

class PlayerWidgetProvider : AppWidgetProvider() {
    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        AuralWidgets.updatePlayer(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        AuralWidgets.updatePlayer(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        AuralWidgets.handlePlayerAction(context, intent.action)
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

class RadioWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        AuralWidgets.updateRadio(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AuralWidgets.ACTION_REFRESH_RADIO) {
            AuralWidgets.updateRadio(context)
        }
    }
}
