package com.example.calendartasker

import androidx.annotation.ColorRes
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val RU: Locale = Locale.forLanguageTag("ru")

private val DATE_FULL = DateTimeFormatter.ofPattern("d MMMM yyyy", RU)
private val DATE_WITH_WEEKDAY = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", RU)
private val DATE_SHORT = DateTimeFormatter.ofPattern("dd.MM", RU)
private val DATE_NUMERIC = DateTimeFormatter.ofPattern("dd.MM.yyyy", RU)
private val MONTH_TITLE = DateTimeFormatter.ofPattern("LLLL yyyy", RU)

fun todayString(): String = LocalDate.now().toString()

fun formatDateValue(date: LocalDate): String = date.toString()

fun parseDateSafe(dateStr: String?): LocalDate? {
    if (dateStr.isNullOrBlank()) return null
    return try {
        LocalDate.parse(dateStr.trim())
    } catch (_: Exception) {
        null
    }
}

fun parseTimeToMinutes(time: String?): Int? {
    if (time.isNullOrBlank()) return null
    val parts = time.trim().split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

fun minutesToTime(minutes: Int): String =
    String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60)

fun plusHour(time: String): String {
    val minutes = parseTimeToMinutes(time) ?: return "10:00"
    return minutesToTime((minutes + 60).coerceAtMost(23 * 60 + 59))
}

fun formatDuration(minutes: Int): String {
    if (minutes <= 0) return ""
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "$h ч $m мин"
        h > 0 -> "$h ч"
        else -> "$m мин"
    }
}

fun formatDateFull(dateStr: String): String =
    parseDateSafe(dateStr)?.format(DATE_FULL) ?: dateStr

fun formatDateWithWeekday(dateStr: String): String =
    parseDateSafe(dateStr)?.format(DATE_WITH_WEEKDAY) ?: dateStr

fun formatDateShort(dateStr: String): String =
    parseDateSafe(dateStr)?.format(DATE_SHORT) ?: dateStr

fun formatDateNumeric(dateStr: String): String =
    parseDateSafe(dateStr)?.format(DATE_NUMERIC) ?: dateStr

fun formatMonthTitle(yearMonth: YearMonth): String {
    val text = yearMonth.format(MONTH_TITLE)
    return text.replaceFirstChar { if (it.isLowerCase()) it.titlecase(RU) else it.toString() }
}

fun Task.hasEndTime(): Boolean = endTime.isNotBlank() && startTime.isNotBlank()

fun Task.durationMinutes(): Int {
    val start = parseTimeToMinutes(startTime) ?: return 0
    val end = parseTimeToMinutes(endTime) ?: return 0
    return (end - start).coerceAtLeast(0)
}

fun Task.timeRangeLabel(): String {
    if (startTime.isBlank()) return "Время не указано"
    return if (endTime.isNotBlank()) "$startTime–$endTime" else startTime
}

fun Task.reminderLabel(): String = when {
    remindBefore < 0 -> "Без напоминания"
    remindBefore == 0 -> "В начале задачи"
    else -> "За ${formatDuration(remindBefore)}"
}

fun priorityTitle(priority: Int): String = when (priority) {
    2 -> "Высокий"
    1 -> "Средний"
    else -> "Низкий"
}

@ColorRes
fun priorityColorRes(priority: Int): Int = when (priority) {
    2 -> R.color.priority_high
    1 -> R.color.priority_medium
    else -> R.color.priority_low
}

fun Schedule.isWorkDay(dateStr: String): Boolean {
    val date = parseDateSafe(dateStr) ?: return false
    val anchor = parseDateSafe(anchorDate) ?: return false
    val cycle = (workDays + offDays).coerceAtLeast(1)
    val diff = ChronoUnit.DAYS.between(anchor, date)
    val pos = ((diff % cycle) + cycle) % cycle
    return pos < workDays
}

fun Schedule.dayNumberInCycle(dateStr: String): Int {
    val date = parseDateSafe(dateStr) ?: return 1
    val anchor = parseDateSafe(anchorDate) ?: return 1
    val cycle = (workDays + offDays).coerceAtLeast(1)
    val diff = ChronoUnit.DAYS.between(anchor, date)
    return (((diff % cycle) + cycle) % cycle).toInt() + 1
}

fun Schedule.patternLabel(): String = "$workDays/$offDays"
