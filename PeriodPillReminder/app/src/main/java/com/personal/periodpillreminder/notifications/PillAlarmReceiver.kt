package com.personal.periodpillreminder.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.personal.periodpillreminder.data.CycleCalculator
import com.personal.periodpillreminder.data.CyclePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class PillAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val doseLabel = intent.getStringExtra(PillReminderForegroundService.EXTRA_DOSE_LABEL) ?: "Dose"

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = CyclePreferencesRepository(context.applicationContext)
                val anchorDate = repository.getAnchorDateOnce()
                if (anchorDate != null && CycleCalculator.isMedicationDay(anchorDate, LocalDate.now())) {
                    val serviceIntent = Intent(
                        context.applicationContext,
                        PillReminderForegroundService::class.java
                    ).apply {
                        action = PillReminderForegroundService.ACTION_START_REMINDER
                        putExtra(PillReminderForegroundService.EXTRA_DOSE_LABEL, doseLabel)
                    }
                    ContextCompat.startForegroundService(context.applicationContext, serviceIntent)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
