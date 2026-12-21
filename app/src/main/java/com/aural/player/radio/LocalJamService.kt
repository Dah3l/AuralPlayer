// Servicio en primer plano de la Jam local del anfitrión:
// mismo patrón que MusicService (foreground media playback,
// permisos ya declarados), notificación discreta «Jam local
// activa» con acción de cerrar sala. El servidor vive en el
// proceso (LocalJamHost); este servicio solo mantiene el
// proceso despierto y enseña la salida mientras la sala vive.
package com.aural.player.radio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import com.aural.player.AuralMainActivity
import com.aural.player.R

class LocalJamService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        if (intent?.action == ACTION_CLOSE) {
            LocalJamHost.closeFromNotification(this)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (!LocalJamHost.isRunning) {
            // Reinicio sin servidor (proceso muerto): la sala
            // ya no existe, no se resucita una notificación
            // huérfana.
            stopSelf()
            return START_NOT_STICKY
        }
        val code = intent?.getStringExtra(EXTRA_ROOM_CODE)
        val notification = buildNotification(code)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(code: String?): Notification {
        val manager = getSystemService(
            NotificationManager::class.java
        )
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Aural Party local",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description =
                        "Sala Aural Party local activa en este teléfono"
                    setShowBadge(false)
                }
            )
        }
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, AuralMainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )
        val closeIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, LocalJamService::class.java).apply {
                action = ACTION_CLOSE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )
        val text = if (code.isNullOrBlank()) {
            "Escuchando juntos en el mismo lugar, sin internet"
        } else {
            "Sala $code · escuchando juntos, sin internet"
        }
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_aural)
            .setContentTitle("Aural Party local activa")
            .setContentText(text)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(
                        this, R.drawable.ic_stat_aural
                    ),
                    "Cerrar sala",
                    closeIntent
                ).build()
            )
            .build()
    }

    companion object {
        const val EXTRA_ROOM_CODE = "local_jam_room_code"
        private const val ACTION_CLOSE =
            "com.aural.player.action.CLOSE_LOCAL_JAM"
        private const val CHANNEL_ID = "jam_local"
        private const val NOTIFICATION_ID = 4711
    }
}
