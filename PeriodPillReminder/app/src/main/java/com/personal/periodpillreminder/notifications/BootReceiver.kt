package com.personal.periodpillreminder.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.personal.periodpillreminder.data.CyclePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        if (intent.action !in validActions) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = CyclePreferencesRepository(context.applicationContext)
                val anchorDate = repository.getAnchorDateOnce()
                if (anchorDate != null) {
                    PillAlarmScheduler.scheduleMedicationAlarms(context.applicationContext, anchorDate)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
