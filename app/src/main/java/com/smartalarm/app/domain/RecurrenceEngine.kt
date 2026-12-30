package com.smartalarm.app.domain

import com.smartalarm.app.data.AlarmEntity
import com.smartalarm.app.data.RecurrenceType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object RecurrenceEngine {

    private fun maxDate(a: LocalDate, b: LocalDate): LocalDate = if (a.isAfter(b)) a else b

    fun isExcludedBankingDay(date: LocalDate): Boolean {
        if (date.dayOfWeek == DayOfWeek.SUNDAY) return true
        if (date.dayOfWeek == DayOfWeek.SATURDAY) {
            val weekOccurrenceInMonth = (date.dayOfMonth - 1) / 7 + 1
            return weekOccurrenceInMonth == 2 || weekOccurrenceInMonth == 4
        }
        return false
    }

    fun occursOnDate(alarm: AlarmEntity, targetDate: LocalDate): Boolean {
        if (!alarm.isEnabled) return false

        alarm.snoozeUntilMillis?.let { snoozeMs ->
            if (millisToLocalDate(snoozeMs) == targetDate) return true
        }

        val anchorDate = runCatching { LocalDate.parse(alarm.startDateIso) }
            .getOrDefault(LocalDate.now())

        if (alarm.recurrenceType != RecurrenceType.MULTIPLE_DATES && targetDate.isBefore(anchorDate)) {
            return false
        }

        return when (alarm.recurrenceType) {
            RecurrenceType.ONCE -> targetDate == anchorDate
            RecurrenceType.DAILY -> true
            RecurrenceType.ALTERNATE_DAY -> {
                val days = ChronoUnit.DAYS.between(anchorDate, targetDate)
                days >= 0 && days % 2L == 0L
            }
            RecurrenceType.WEEKLY -> {
                val allowedDays = alarm.selectedDaysOfWeek.ifEmpty {
                    listOf(anchorDate.dayOfWeek.value)
                }
                targetDate.dayOfWeek.value in allowedDays
            }
            RecurrenceType.EVERY_SUNDAY -> targetDate.dayOfWeek == DayOfWeek.SUNDAY
            RecurrenceType.EVERY_WEEKEND ->
                targetDate.dayOfWeek == DayOfWeek.SATURDAY || targetDate.dayOfWeek == DayOfWeek.SUNDAY
            RecurrenceType.BANKING_DAYS -> !isExcludedBankingDay(targetDate)
            RecurrenceType.MONTHLY -> matchesMonthStep(anchorDate, targetDate, 1L)
            RecurrenceType.BI_MONTHLY -> matchesMonthStep(anchorDate, targetDate, 2L)
            RecurrenceType.QUARTERLY -> matchesMonthStep(anchorDate, targetDate, 3L)
            RecurrenceType.YEARLY -> matchesMonthStep(anchorDate, targetDate, 12L)
            RecurrenceType.MULTIPLE_DATES -> targetDate.toString() in alarm.customDatesIso
        }
    }

    private fun matchesMonthStep(anchor: LocalDate, target: LocalDate, monthStep: Long): Boolean {
        val monthsDiff = ChronoUnit.MONTHS.between(
            anchor.withDayOfMonth(1),
            target.withDayOfMonth(1)
        )
        if (monthsDiff < 0 || monthsDiff % monthStep != 0L) return false
        return anchor.plusMonths(monthsDiff) == target
    }

    fun calculateNextTriggerMillis(
        alarm: AlarmEntity,
        afterDateTime: LocalDateTime = LocalDateTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (!alarm.isEnabled) return null

        val alarmTime = LocalTime.of(alarm.hour.coerceIn(0, 23), alarm.minute.coerceIn(0, 59))
        val anchorDate = runCatching { LocalDate.parse(alarm.startDateIso) }
            .getOrDefault(afterDateTime.toLocalDate())
        val skippedDate = alarm.skippedDateIso?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }

        fun isAcceptable(candidateDate: LocalDate): Boolean {
            if (skippedDate != null && candidateDate == skippedDate) return false
            val candidateDateTime = LocalDateTime.of(candidateDate, alarmTime)
            return candidateDateTime.isAfter(afterDateTime)
        }

        val nextDate: LocalDate? = when (alarm.recurrenceType) {
            RecurrenceType.ONCE -> if (isAcceptable(anchorDate)) anchorDate else null

            RecurrenceType.DAILY -> {
                var d = maxDate(anchorDate, afterDateTime.toLocalDate())
                while (!isAcceptable(d)) d = d.plusDays(1)
                d
            }

            RecurrenceType.ALTERNATE_DAY -> {
                var d = anchorDate
                val today = afterDateTime.toLocalDate()
                if (d.isBefore(today)) {
                    val daysBetween = ChronoUnit.DAYS.between(d, today)
                    val steps = (daysBetween / 2) * 2
                    d = d.plusDays(steps)
                }
                while (!isAcceptable(d)) d = d.plusDays(2)
                d
            }

            RecurrenceType.WEEKLY -> {
                val allowedDays = alarm.selectedDaysOfWeek.ifEmpty {
                    listOf(anchorDate.dayOfWeek.value)
                }.toSet()
                var d = maxDate(anchorDate, afterDateTime.toLocalDate())
                var guard = 0
                while (guard++ < 30 && (d.dayOfWeek.value !in allowedDays || !isAcceptable(d))) {
                    d = d.plusDays(1)
                }
                if (guard <= 30) d else null
            }

            RecurrenceType.EVERY_SUNDAY -> {
                var d = maxDate(anchorDate, afterDateTime.toLocalDate())
                while (d.dayOfWeek != DayOfWeek.SUNDAY || !isAcceptable(d)) {
                    d = d.plusDays(1)
                }
                d
            }

            RecurrenceType.EVERY_WEEKEND -> {
                var d = maxDate(anchorDate, afterDateTime.toLocalDate())
                while (
                    (d.dayOfWeek != DayOfWeek.SATURDAY && d.dayOfWeek != DayOfWeek.SUNDAY) ||
                    !isAcceptable(d)
                ) {
                    d = d.plusDays(1)
                }
                d
            }

            RecurrenceType.BANKING_DAYS -> {
                var d = maxDate(anchorDate, afterDateTime.toLocalDate())
                while (isExcludedBankingDay(d) || !isAcceptable(d)) {
                    d = d.plusDays(1)
                }
                d
            }

            RecurrenceType.MONTHLY -> stepByMonths(anchorDate, 1, ::isAcceptable)
            RecurrenceType.BI_MONTHLY -> stepByMonths(anchorDate, 2, ::isAcceptable)
            RecurrenceType.QUARTERLY -> stepByMonths(anchorDate, 3, ::isAcceptable)
            RecurrenceType.YEARLY -> stepByMonths(anchorDate, 12, ::isAcceptable)

            RecurrenceType.MULTIPLE_DATES -> {
                alarm.customDatesIso
                    .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
                    .sortedBy { it.toEpochDay() }
                    .firstOrNull { isAcceptable(it) }
            }
        }

        return nextDate?.let {
            LocalDateTime.of(it, alarmTime).atZone(zoneId).toInstant().toEpochMilli()
        }
    }

    private fun stepByMonths(
        anchor: LocalDate,
        monthStep: Long,
        isAcceptable: (LocalDate) -> Boolean
    ): LocalDate {
        var multiplier = 0L
        while (true) {
            val candidate = anchor.plusMonths(multiplier * monthStep)
            if (isAcceptable(candidate)) return candidate
            multiplier++
            if (multiplier > 1200) return candidate
        }
    }

    fun millisToLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
}
