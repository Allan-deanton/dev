package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val keyFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val timeFormat: SimpleDateFormat
        get() = SimpleDateFormat("HH:mm", Locale.US)

    private val displayDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)

    private val shortDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.US)

    private val dayOfWeekShortFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE", Locale.US)

    private val monthYearFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMMM yyyy", Locale.US)

    fun todayKey(): String = keyFormat.format(Date())

    fun nowTimeLabel(): String = timeFormat.format(Date())

    fun addDays(dateKey: String, deltaDays: Int): String {
        val cal = calendarFromKey(dateKey)
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return keyFormat.format(cal.time)
    }

    fun calendarFromKey(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { keyFormat.parse(dateKey) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun formatDisplayDate(dateKey: String): String {
        val cal = calendarFromKey(dateKey)
        return displayDateFormat.format(cal.time)
    }

    fun formatShortDate(dateKey: String): String {
        val cal = calendarFromKey(dateKey)
        return shortDateFormat.format(cal.time)
    }

    fun formatShortDayName(dateKey: String): String {
        val cal = calendarFromKey(dateKey)
        return dayOfWeekShortFormat.format(cal.time)
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return monthYearFormat.format(cal.time)
    }

    fun lastNDaysKeys(n: Int, endingAt: String = todayKey()): List<String> {
        return (-(n - 1)..0).map { offset -> addDays(endingAt, offset) }
    }

    fun monthPrefix(year: Int, monthZeroBased: Int): String {
        return String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** 0 = Sunday .. 6 = Saturday */
    fun firstDayOfWeekInMonth(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.get(Calendar.DAY_OF_WEEK) - 1
    }

    fun dateKeyFor(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth)
    }

    fun isValidDateKey(value: String): Boolean {
        return Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(value)
    }

    fun isValidTimeLabel(value: String): Boolean {
        return Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(value)
    }

    fun daysBetween(startKey: String, endKey: String): Int {
        val start = calendarFromKey(startKey).timeInMillis
        val end = calendarFromKey(endKey).timeInMillis
        return ((end - start) / (1000L * 60L * 60L * 24L)).toInt()
    }
}
