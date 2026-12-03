package com.personal.periodpillreminder.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class CycleStatus(
    val anchorDate: LocalDate,
    val cycleDay: Int,
    val medicationStartDate: LocalDate,
    val medicationEndDate: LocalDate,
    val isMedicationDay: Boolean,
    val isRoundFinished: Boolean
)

object CycleCalculator {
    const val FIRST_MEDICATION_DAY = 15
    const val LAST_MEDICATION_DAY = 24
    const val ROUND_FINISHED_DAY = 25

    private val displayDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM d, yyyy")

    fun calculate(anchorDate: LocalDate, today: LocalDate = LocalDate.now()): CycleStatus {
        val rawDays = ChronoUnit.DAYS.between(anchorDate, today).toInt() + 1
        val cycleDay = rawDays.coerceAtLeast(1)
        val medStartDate = anchorDate.plusDays((FIRST_MEDICATION_DAY - 1).toLong())
        val medEndDate = anchorDate.plusDays((LAST_MEDICATION_DAY - 1).toLong())

        return CycleStatus(
            anchorDate = anchorDate,
            cycleDay = cycleDay,
            medicationStartDate = medStartDate,
            medicationEndDate = medEndDate,
            isMedicationDay = cycleDay in FIRST_MEDICATION_DAY..LAST_MEDICATION_DAY,
            isRoundFinished = cycleDay >= ROUND_FINISHED_DAY
        )
    }

    fun isMedicationDay(anchorDate: LocalDate, date: LocalDate = LocalDate.now()): Boolean {
        val cycleDay = ChronoUnit.DAYS.between(anchorDate, date).toInt() + 1
        return cycleDay in FIRST_MEDICATION_DAY..LAST_MEDICATION_DAY
    }

    fun formatDate(date: LocalDate): String = date.format(displayDateFormatter)
}
