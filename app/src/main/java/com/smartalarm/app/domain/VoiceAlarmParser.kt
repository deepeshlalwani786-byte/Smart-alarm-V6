package com.smartalarm.app.domain

import com.smartalarm.app.data.RecurrenceType
import java.time.LocalDate
import java.time.Month
import java.util.Locale

data class ParsedVoiceAlarm(
    val title: String,
    val hour: Int?,
    val minute: Int?,
    val date: LocalDate?,
    val recurrenceType: RecurrenceType?
)

object VoiceAlarmParser {

    fun parse(rawSpeech: String): ParsedVoiceAlarm {
        val text = rawSpeech.trim()
        val lower = text.lowercase(Locale.getDefault())

        val recurrence = when {
            lower.contains("2nd") || lower.contains("second") ||
                lower.contains("4th") || lower.contains("fourth") ||
                lower.contains("banking") -> RecurrenceType.BANKING_DAYS
            lower.contains("alternate") || lower.contains("every other day") -> RecurrenceType.ALTERNATE_DAY
            lower.contains("every sunday") || lower.contains("sundays") -> RecurrenceType.EVERY_SUNDAY
            lower.contains("weekend") -> RecurrenceType.EVERY_WEEKEND
            lower.contains("bi monthly") || lower.contains("bimonthly") ||
                lower.contains("every two months") || lower.contains("every 2 months") -> RecurrenceType.BI_MONTHLY
            lower.contains("quarterly") || lower.contains("qtrly") ||
                lower.contains("every 3 months") || lower.contains("every three months") -> RecurrenceType.QUARTERLY
            lower.contains("daily") || lower.contains("every day") -> RecurrenceType.DAILY
            lower.contains("weekly") || lower.contains("every week") -> RecurrenceType.WEEKLY
            lower.contains("monthly") || lower.contains("every month") -> RecurrenceType.MONTHLY
            lower.contains("yearly") || lower.contains("annually") || lower.contains("every year") -> RecurrenceType.YEARLY
            else -> null
        }

        var hour: Int? = null
        var minute: Int? = null
        val timeRegex = Regex("""\b(\d{1,2})(?:[:\s](\d{2}))?\s*(a\.?m\.?|p\.?m\.?)?\b""")
        val timeMatch = timeRegex.findAll(lower).firstOrNull { match ->
            val hasMeridiem = match.groupValues[3].isNotBlank()
            val hasMinute = match.groupValues[2].isNotBlank()
            val precedingText = lower.substring(0, match.range.first)
            val precededByAt = precedingText.trimEnd().endsWith("at")
            hasMeridiem || hasMinute || precededByAt
        }

        if (timeMatch != null) {
            var h = timeMatch.groupValues[1].toIntOrNull()
            val m = timeMatch.groupValues[2].toIntOrNull() ?: 0
            val meridiem = timeMatch.groupValues[3].replace(".", "")
            if (h != null && h in 0..23 && m in 0..59) {
                if (meridiem == "pm" && h in 1..11) h += 12
                if (meridiem == "am" && h == 12) h = 0
                hour = h
                minute = m
            }
        }

        val today = LocalDate.now()
        var parsedDate: LocalDate? = when {
            lower.contains("tomorrow") -> today.plusDays(1)
            lower.contains("today") -> today
            else -> null
        }

        if (parsedDate == null) {
            val months = Month.entries.associateBy { it.name.lowercase(Locale.US) } +
                Month.entries.associateBy { it.name.take(3).lowercase(Locale.US) }

            val dayMonthRegex = Regex("""\b(\d{1,2})(?:st|nd|rd|th)?\s+([a-z]{3,9})\b""")
            val monthDayRegex = Regex("""\b([a-z]{3,9})\s+(\d{1,2})(?:st|nd|rd|th)?\b""")

            val dm = dayMonthRegex.find(lower)
            val md = monthDayRegex.find(lower)

            val (dayNum, monthObj) = when {
                dm != null && months[dm.groupValues[2]] != null ->
                    dm.groupValues[1].toInt() to months[dm.groupValues[2]]
                md != null && months[md.groupValues[1]] != null ->
                    md.groupValues[2].toInt() to months[md.groupValues[1]]
                else -> null to null
            }

            if (dayNum != null && monthObj != null && dayNum in 1..31) {
                val candidate = runCatching { LocalDate.of(today.year, monthObj, dayNum) }.getOrNull()
                if (candidate != null) {
                    parsedDate = if (candidate.isBefore(today)) candidate.plusYears(1) else candidate
                }
            }
        }

        var cleanedTitle = text
            .replace(Regex("(?i)\\b(set alarm for|remind me to|alarm for|create alarm)\\b"), "")
            .replace(Regex("(?i)\\b(at\\s+)?\\d{1,2}(?:[:\\s]\\d{2})?\\s*(a\\.?m\\.?|p\\.?m\\.?)?\\b"), "")
            .replace(
                Regex("(?i)\\b(daily|weekly|monthly|yearly|quarterly|qtrly|bi[\\s-]?monthly|every alternate day|every sunday|every weekend|tomorrow|today|excluding.*|banking days)\\b"),
                ""
            )
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "Voice Alarm" }

        cleanedTitle = cleanedTitle.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }

        return ParsedVoiceAlarm(
            title = cleanedTitle,
            hour = hour,
            minute = minute,
            date = parsedDate,
            recurrenceType = recurrence
        )
    }
}
