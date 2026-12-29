package com.aistudio.nescoffee.kasirpos.qris

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aistudio.nescoffee.kasirpos.NescaffeeApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? NescaffeeApp ?: return@launch
                val settings = app.container.settingsRepository.getCurrent()
                if (settings.qrisListenerEnabled) {
                    QrisListenerBinder.tryRequestRebind(context.applicationContext, manual = false)
                    if (settings.qrisKeepAliveEnabled) {
                        QrisKeepAliveService.startSafely(context.applicationContext)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
