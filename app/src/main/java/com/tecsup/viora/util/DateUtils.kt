package com.tecsup.viora.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class CalendarDay(
    val dateMillis: Long,
    val dayNumber: Int,
    val dayLetter: String,
    val isToday: Boolean,
    val isSelected: Boolean
)

object DateUtils {

    private val esLocale = Locale("es", "ES")

    fun normalizeDate(date: Long): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = date
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    fun today(): Long = normalizeDate(System.currentTimeMillis())

    fun isSameDay(a: Long, b: Long): Boolean = normalizeDate(a) == normalizeDate(b)

    fun weekStart(date: Long = today()): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = normalizeDate(date)
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        return calendar.timeInMillis
    }

    fun weekEnd(weekStart: Long): Long = addDays(weekStart, 6)

    fun addDays(date: Long, days: Int): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = normalizeDate(date)
            add(Calendar.DAY_OF_MONTH, days)
        }
        return calendar.timeInMillis
    }

    fun addMonths(date: Long, months: Int): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = normalizeDate(date)
            add(Calendar.MONTH, months)
        }
        return calendar.timeInMillis
    }

    fun daysBetween(start: Long, end: Long): Int {
        val startNorm = normalizeDate(start)
        val endNorm = normalizeDate(end)
        return ((endNorm - startNorm) / (24 * 60 * 60 * 1000)).toInt()
    }

    fun formatShortDate(date: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy", esLocale)
        return formatter.format(date)
    }

    fun getWeekDays(selectedDate: Long): List<CalendarDay> {
        val today = today()
        val calendar = Calendar.getInstance().apply {
            timeInMillis = normalizeDate(selectedDate)
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        val dayLetters = listOf("L", "M", "X", "J", "V", "S", "D")
        return (0 until 7).map { index ->
            val dayCalendar = (calendar.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, index)
            }
            val millis = dayCalendar.timeInMillis
            CalendarDay(
                dateMillis = millis,
                dayNumber = dayCalendar.get(Calendar.DAY_OF_MONTH),
                dayLetter = dayLetters[index],
                isToday = isSameDay(millis, today),
                isSelected = isSameDay(millis, selectedDate)
            )
        }
    }

    fun formatMonthYear(date: Long): String {
        val formatter = SimpleDateFormat("MMMM yyyy", esLocale)
        return formatter.format(date).replaceFirstChar { it.uppercase() }
    }

    fun formatFullDate(date: Long): String {
        val formatter = SimpleDateFormat("EEEE, dd MMMM", esLocale)
        return formatter.format(date).replaceFirstChar { it.uppercase() }
    }

    fun greeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "¡Buenos días!"
            hour < 19 -> "¡Buenas tardes!"
            else -> "¡Buenas noches!"
        }
    }

    fun currentMealType(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..10 -> "Desayuno"
            in 11..15 -> "Almuerzo"
            else -> "Cena"
        }
    }
}
