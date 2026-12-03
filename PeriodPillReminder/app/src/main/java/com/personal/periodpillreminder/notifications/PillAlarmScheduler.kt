package com.personal.periodpillreminder.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.personal.periodpillreminder.data.CycleCalculator
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object PillAlarmScheduler {

    private const val MORNING_HOUR = 6
    private const val EVENING_HOUR = 18
    private const val REMINDER_MINUTE = 30
    private const val BASE_REQUEST_CODE = 1500

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        return alarmManager.canScheduleExactAlarms()
    }

    fun scheduleMedicationAlarms(context: Context, anchorDate: LocalDate) {
        cancelAllAlarms(context)

        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val zoneId = ZoneId.systemDefault()
        val nowMillis = System.currentTimeMillis()
        val exactAllowed = canScheduleExactAlarms(context)

        for (cycleDay in CycleCalculator.FIRST_MEDICATION_DAY..CycleCalculator.LAST_MEDICATION_DAY) {
            val targetDate = anchorDate.plusDays((cycleDay - 1).toLong())

            scheduleSlot(
                context = context,
                alarmManager = alarmManager,
                triggerTime = ZonedDateTime.of(targetDate, LocalTime.of(MORNING_HOUR, REMINDER_MINUTE), zoneId),
                requestCode = requestCodeFor(cycleDay, isEvening = false),
                doseLabel = "6:30 AM",
                nowMillis = nowMillis,
                exactAllowed = exactAllowed
            )

            scheduleSlot(
                context = context,
                alarmManager = alarmManager,
                triggerTime = ZonedDateTime.of(targetDate, LocalTime.of(EVENING_HOUR, REMINDER_MINUTE), zoneId),
                requestCode = requestCodeFor(cycleDay, isEvening = true),
                doseLabel = "6:30 PM",
                nowMillis = nowMillis,
                exactAllowed = exactAllowed
            )
        }
    }

    private fun scheduleSlot(
        context: Context,
        alarmManager: AlarmManager,
        triggerTime: ZonedDateTime,
        requestCode: Int,
        doseLabel: String,
        nowMillis: Long,
        exactAllowed: Boolean
    ) {
        val triggerMillis = triggerTime.toInstant().toEpochMilli()
        if (triggerMillis <= nowMillis) return

        val pendingIntent = buildAlarmPendingIntent(context, requestCode, doseLabel)
        if (exactAllowed) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }
    }

    fun cancelAllAlarms(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        for (cycleDay in CycleCalculator.FIRST_MEDICATION_DAY..CycleCalculator.LAST_MEDICATION_DAY) {
            listOf(false, true).forEach { isEvening ->
                val requestCode = requestCodeFor(cycleDay, isEvening)
                val intent = Intent(context, PillAlarmReceiver::class.java)
                val existing = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (existing != null) {
                    alarmManager.cancel(existing)
                    existing.cancel()
                }
            }
        }
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        requestCode: Int,
        doseLabel: String
    ): PendingIntent {
        val intent = Intent(context, PillAlarmReceiver::class.java).apply {
            putExtra(PillReminderForegroundService.EXTRA_DOSE_LABEL, doseLabel)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCodeFor(cycleDay: Int, isEvening: Boolean): Int {
        val dayIndex = cycleDay - CycleCalculator.FIRST_MEDICATION_DAY
        return BASE_REQUEST_CODE + (dayIndex * 2) + if (isEvening) 1 else 0
    }
}
