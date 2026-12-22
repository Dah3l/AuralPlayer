// Widgets de Aural para la pantalla de inicio (primera
// tanda, aprobada por Dahel el 2026-12-21): reproductor,
// Aurelio con racha y Radio Aural en vivo. RemoteViews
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
import android.graphics.RectF
import android.net.Uri
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.aural.player.AuralApp
import com.aural.player.AuralMainActivity
import com.aural.player.R
import com.aural.player.data.PlayHistoryStore
import com.aural.player.shared.RADIO_JAM_DIRECT_HTTP_BASE
import com.aural.player.shared.RADIO_JAM_WEB_HTTP_BASE
import com.aural.player.ui.components.AuriPose
import com.aural.player.ui.components.auriPoseBitmap
import com.aural.player.ui.components.auriSeasonalGreeting
import com.aural.player.ui.theme.AppTheme
import com.aural.player.ui.theme.colorScheme
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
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
        dark = android.graphics.Color.luminance(background) < 0.5f
    )
}

/** Fondo redondeado del color del tema, como bitmap. */
private fun roundedBackground(color: Int): Bitmap {
    val size = 240
    val bitmap = Bitmap.createBitmap(
        size, size, Bitmap.Config.ARGB_8888
    )
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
    }
    Canvas(bitmap).drawRoundRect(
        RectF(0f, 0f, size.toFloat(), size.toFloat()),
        44f, 44f, paint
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

/** Portada chica para el widget, local u online. */
private fun loadCover(context: Context, uriText: String?): Bitmap? {
    if (uriText.isNullOrBlank()) return null
    return runCatching {
        val bytes = when {
            uriText.startsWith("http://") ||
                uriText.startsWith("https://") -> {
                val connection = URL(uriText)
                    .openConnection() as HttpURLConnection
                connection.connectTimeout = 4_000
                connection.readTimeout = 4_000
                connection.inputStream.use { it.readBytes() }
            }
            else -> context.contentResolver
                .openInputStream(Uri.parse(uriText))
                ?.use { it.readBytes() }
        } ?: return null
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 192 &&
            bounds.outHeight / (sample * 2) >= 192
        ) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }.getOrNull()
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

    private val scope = CoroutineScope(Dispatchers.IO)

    /** Refresca los tres widgets (tema, arranque, sistema). */
    fun updateAll(context: Context) {
        updatePlayer(context)
        updateAuri(context)
        updateRadio(context)
    }

    fun updatePlayer(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, PlayerWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return
        scope.launch {
            val views = buildPlayerViews(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }

    fun updateAuri(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, AuriWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return
        scope.launch {
            val views = buildAuriViews(context)
            ids.forEach { manager.updateAppWidget(it, views) }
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
        context: Context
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
            context.packageName, R.layout.widget_player
        )
        views.setImageViewBitmap(
            R.id.widget_bg, roundedBackground(colors.background)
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

        val cover = loadCover(
            context, song?.albumArtLargeUri ?: song?.albumArtUri
        )
        if (cover != null) {
            views.setImageViewBitmap(R.id.widget_cover, cover)
        } else {
            views.setImageViewResource(
                R.id.widget_cover, R.drawable.ic_stat_aural
            )
            views.setInt(
                R.id.widget_cover, "setColorFilter", colors.primary
            )
        }

        views.setImageViewResource(
            R.id.widget_play,
            if (isPlaying) R.drawable.ic_widget_pause
            else R.drawable.ic_widget_play
        )
        listOf(
            R.id.widget_previous, R.id.widget_play,
            R.id.widget_next
        ).forEach { id ->
            views.setInt(id, "setColorFilter", colors.onBackground)
        }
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
        context: Context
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
        val phrase = seasonal?.text ?: when {
            streak > 0 && listenedToday ->
                "¡Racha viva! Hoy ya sonó tu música 🎉"
            streak > 0 ->
                "Tu racha te espera, sin culpa"
            else -> phrases[
                LocalDate.now().dayOfYear % phrases.size
            ]
        }

        val views = RemoteViews(
            context.packageName, R.layout.widget_auri
        )
        views.setImageViewBitmap(
            R.id.widget_bg, roundedBackground(colors.background)
        )
        views.setOnClickPendingIntent(
            R.id.widget_root, openAppIntent(context)
        )
        auriPoseBitmap(pose, colors.dark)?.let { bitmap ->
            views.setImageViewBitmap(R.id.widget_auri_image, bitmap)
        }
        views.setTextViewText(
            R.id.widget_streak,
            when {
                streak == 1 -> "Racha de 1 día 🔥"
                streak > 1 -> "Racha de $streak días 🔥"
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
            R.id.widget_bg, roundedBackground(colors.background)
        )
        views.setOnClickPendingIntent(
            R.id.widget_root, openAppIntent(context)
        )
        views.setTextColor(R.id.widget_radio_title, colors.primary)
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
            views.setInt(playId, "setColorFilter", colors.primary)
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
        scope.launch {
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
