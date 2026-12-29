package com.aistudio.nescoffee.kasirpos.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aistudio.nescoffee.kasirpos.MainActivity
import com.aistudio.nescoffee.kasirpos.NescaffeeApp
import com.aistudio.nescoffee.kasirpos.R
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

private const val REMINDER_CHANNEL_ID = "nescoffee_reminders"

private fun postReminderNotification(context: Context, id: Int, title: String, message: String) {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            REMINDER_CHANNEL_ID,
            "Pengingat Operasional Kedai",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        nm.createNotificationChannel(channel)
    }
    val pi = PendingIntent.getActivity(
        context,
        id,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    val notif = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(message)
        .setContentIntent(pi)
        .setAutoCancel(true)
        .build()
    runCatching { nm.notify(id, notif) }
}

class ClosingReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? NescaffeeApp ?: return Result.success()
        val settings = app.container.settingsRepository.getCurrent()
        if (settings.closingReminderEnabled) {
            postReminderNotification(
                applicationContext,
                3001,
                "Waktunya Tutup Kasir",
                "Hitung uang fisik laci & kirim rekap harian ke WhatsApp."
            )
        }
        return Result.success()
    }
}

class LowStockReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? NescaffeeApp ?: return Result.success()
        val settings = app.container.settingsRepository.getCurrent()
        if (settings.lowStockReminderEnabled) {
            val lowCount = app.container.posRepository.lowStockCount.first()
            if (lowCount > 0) {
                postReminderNotification(
                    applicationContext,
                    3002,
                    "Stok Bahan Menipis ($lowCount)",
                    "Ada $lowCount bahan baku di bawah batas minimum. Cek menu Stok."
                )
            }
        }
        return Result.success()
    }
}

class BackupReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? NescaffeeApp ?: return Result.success()
        val settings = app.container.settingsRepository.getCurrent()
        if (settings.backupReminderEnabled) {
            val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
            if ((System.currentTimeMillis() - settings.lastBackupAt) > sevenDaysMs) {
                postReminderNotification(
                    applicationContext,
                    3003,
                    "Saatnya Cadangkan Data Kasir",
                    "Simpan file backup ZIP lokal agar riwayat transaksi tetap aman."
                )
            }
        }
        return Result.success()
    }
}

object ReminderScheduler {
    private const val WORK_CLOSING = "nescoffee_closing_reminder"
    private const val WORK_LOW_STOCK = "nescoffee_low_stock_reminder"
    private const val WORK_BACKUP = "nescoffee_backup_reminder"

    fun sync(context: Context, settings: AppSettings) {
        val wm = WorkManager.getInstance(context)

        if (settings.closingReminderEnabled) {
            val delayMs = computeInitialDelayMillis(settings.closingReminderHour, settings.closingReminderMinute)
            val req = PeriodicWorkRequestBuilder<ClosingReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .build()
            wm.enqueueUniquePeriodicWork(WORK_CLOSING, ExistingPeriodicWorkPolicy.UPDATE, req)
        } else {
            wm.cancelUniqueWork(WORK_CLOSING)
        }

        if (settings.lowStockReminderEnabled) {
            val req = PeriodicWorkRequestBuilder<LowStockReminderWorker>(12, TimeUnit.HOURS).build()
            wm.enqueueUniquePeriodicWork(WORK_LOW_STOCK, ExistingPeriodicWorkPolicy.UPDATE, req)
        } else {
            wm.cancelUniqueWork(WORK_LOW_STOCK)
        }

        if (settings.backupReminderEnabled) {
            val req = PeriodicWorkRequestBuilder<BackupReminderWorker>(7, TimeUnit.DAYS).build()
            wm.enqueueUniquePeriodicWork(WORK_BACKUP, ExistingPeriodicWorkPolicy.UPDATE, req)
        } else {
            wm.cancelUniqueWork(WORK_BACKUP)
        }
    }

    private fun computeInitialDelayMillis(targetHour: Int, targetMinute: Int): Long {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, targetHour.coerceIn(0, 23))
            set(Calendar.MINUTE, targetMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (next.before(now)) {
            next.add(Calendar.DAY_OF_YEAR, 1)
        }
        return (next.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }
}
