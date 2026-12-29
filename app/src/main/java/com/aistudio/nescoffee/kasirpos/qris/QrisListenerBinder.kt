package com.aistudio.nescoffee.kasirpos.qris

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.compose.runtime.Immutable
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class QrisListenerStatusSnapshot(
    val permissionGranted: Boolean = false,
    val serviceConnected: Boolean = false,
    val featureEnabled: Boolean = false,
    val lastRebindAtMs: Long = 0L,
    val lastReceivedSummary: String = ""
) {
    val isFullyOperational: Boolean
        get() = permissionGranted && serviceConnected && featureEnabled

    val shortHeaderLabel: String
        get() = when {
            !featureEnabled -> "Suara QRIS • Dimatikan"
            !permissionGranted -> "Suara QRIS • Butuh Izin"
            !serviceConnected -> "Suara QRIS • Menyambung"
            else -> "Suara QRIS • Aktif"
        }
}

object QrisListenerStatusPolicy {
    const val AUTO_REBIND_COOLDOWN_MS = 12_000L
    const val MANUAL_REBIND_COOLDOWN_MS = 2_000L

    fun canRequestRebind(
        permissionGranted: Boolean,
        serviceConnected: Boolean,
        nowMs: Long,
        lastRebindAtMs: Long,
        manual: Boolean
    ): Boolean {
        if (!permissionGranted || serviceConnected) return false
        val cooldown = if (manual) MANUAL_REBIND_COOLDOWN_MS else AUTO_REBIND_COOLDOWN_MS
        return (nowMs - lastRebindAtMs) >= cooldown
    }

    fun buildStatusSummary(
        permissionGranted: Boolean,
        serviceConnected: Boolean,
        featureEnabled: Boolean
    ): QrisListenerStatusSnapshot = QrisListenerStatusSnapshot(
        permissionGranted = permissionGranted,
        serviceConnected = serviceConnected,
        featureEnabled = featureEnabled
    )
}

object QrisListenerBinder {
    @Volatile
    private var lastRebindAtMs: Long = 0L

    private val _status = MutableStateFlow(QrisListenerStatusSnapshot())
    val status: StateFlow<QrisListenerStatusSnapshot> = _status.asStateFlow()

    fun isPermissionGranted(context: Context): Boolean {
        val pkg = context.packageName // WAJIB context.packageName (bukan string hardcoded)
        val compatGranted = runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(pkg)
        }.getOrDefault(false)
        if (compatGranted) return true
        val flat = runCatching {
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        }.getOrNull().orEmpty()
        return flat.split(':').any { entry ->
            ComponentName.unflattenFromString(entry)?.packageName == pkg
        }
    }

    fun setServiceConnected(connected: Boolean) {
        _status.value = _status.value.copy(serviceConnected = connected)
    }

    fun recordPaymentReceived(summary: String) {
        _status.value = _status.value.copy(lastReceivedSummary = summary)
    }

    fun refresh(
        context: Context,
        featureEnabled: Boolean,
        autoRebind: Boolean = true
    ): QrisListenerStatusSnapshot {
        val granted = isPermissionGranted(context)
        val connected = QrisNotificationListenerService.isConnected
        if (autoRebind && featureEnabled) {
            tryRequestRebind(context, manual = false)
        }
        val next = _status.value.copy(
            permissionGranted = granted,
            serviceConnected = connected,
            featureEnabled = featureEnabled,
            lastRebindAtMs = lastRebindAtMs
        )
        _status.value = next
        return next
    }

    fun tryRequestRebind(context: Context, manual: Boolean): Boolean {
        val now = System.currentTimeMillis()
        val granted = isPermissionGranted(context)
        val connected = QrisNotificationListenerService.isConnected
        if (!QrisListenerStatusPolicy.canRequestRebind(granted, connected, now, lastRebindAtMs, manual)) {
            return false
        }
        lastRebindAtMs = now
        val result = runCatching {
            NotificationListenerService.requestRebind(
                ComponentName(context, QrisNotificationListenerService::class.java)
            )
        }
        _status.value = _status.value.copy(lastRebindAtMs = lastRebindAtMs)
        return result.isSuccess
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
