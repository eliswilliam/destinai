package br.com.destinai.core.common

import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object PtBrFormatters {
    val localePtBr: Locale = Locale("pt", "BR")
    private val currencyFormatBrl: NumberFormat = NumberFormat.getCurrencyInstance(localePtBr)
    private val fullDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", localePtBr)
    private val shortMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM yyyy", localePtBr)
    private val shortDayOfWeekFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE dd", localePtBr)
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", localePtBr)

    fun formatBrl(amountCents: Long): String {
        val value = BigDecimal.valueOf(amountCents, 2)
        return currencyFormatBrl.format(value)
    }

    fun formatFullDate(date: LocalDate): String = date.format(fullDateFormatter)

    fun formatDateRangePtBr(startDate: LocalDate, endDate: LocalDate): String {
        return if (startDate.month == endDate.month && startDate.year == endDate.year) {
            val monthYear = endDate.format(shortMonthFormatter).replace(".", "").lowercase(localePtBr)
            "${startDate.dayOfMonth} a ${endDate.dayOfMonth} $monthYear"
        } else {
            "${formatFullDate(startDate)} a ${formatFullDate(endDate)}"
        }
    }

    fun formatDayChipSubtitle(date: LocalDate): String {
        return date.format(shortDayOfWeekFormatter).replace(".", "").lowercase(localePtBr)
    }

    fun formatTime(time: LocalTime): String = time.format(timeFormatter)

    fun formatDurationPtBr(minutes: Int): String {
        val hours = minutes / 60
        val rem = minutes % 60
        return when {
            hours > 0 && rem > 0 -> "$hours h $rem"
            hours > 0 -> "$hours h"
            else -> "$rem min"
        }
    }

    fun daysUntil(startDate: LocalDate, today: LocalDate = LocalDate.now()): Long {
        return ChronoUnit.DAYS.between(today, startDate).coerceAtLeast(0L)
    }
}
