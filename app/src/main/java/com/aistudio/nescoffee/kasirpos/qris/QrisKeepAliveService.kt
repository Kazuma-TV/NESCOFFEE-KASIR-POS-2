package com.aistudio.nescoffee.kasirpos.qris

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.aistudio.nescoffee.kasirpos.MainActivity
import com.aistudio.nescoffee.kasirpos.R

/**
 * Foreground service ringan opsional untuk menjaga kesiapan pendengar QRIS di HP agresif.
 */
class QrisKeepAliveService : Service() {
    companion object {
        const val CHANNEL_ID = "qris_keep_alive"
        const val NOTIFICATION_ID = 2001

        fun startSafely(context: Context): Boolean = runCatching {
            val intent = Intent(context, QrisKeepAliveService::class.java)
            ContextCompat.startForegroundService(context, intent)
            true
        }.getOrDefault(false)

        fun stopSafely(context: Context) {
            runCatching {
                context.stopService(Intent(context, QrisKeepAliveService::class.java))
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        val notification = buildNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Penjaga Pendengar QRIS",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menjaga pendengar notifikasi pembayaran QRIS tetap siaga."
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val pi = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Nescaffee Kasir • Suara QRIS Siaga")
            .setContentText("Siap memutar chime & suara lokal saat QRIS masuk.")
            .setContentIntent(pi)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
