package dev.arya.investmenttracker.core.common

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    private val indiaLocale: Locale = Locale.Builder()
        .setLanguage("en")
        .setRegion("IN")
        .build()

    private val shortFormatter = DateTimeFormatter.ofPattern("dd MMM", indiaLocale)
    private val fullFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", indiaLocale)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", indiaLocale)

    fun formatShort(date: LocalDate): String = date.format(shortFormatter)

    fun formatFull(date: LocalDate): String = date.format(fullFormatter)

    fun formatMonthYear(yearMonth: YearMonth): String = yearMonth.format(monthYearFormatter)

    fun financialYearStart(date: LocalDate, fyStartMonth: Int = 4): LocalDate {
        val year = if (date.monthValue >= fyStartMonth) date.year else date.year - 1
        return LocalDate.of(year, fyStartMonth, 1)
    }

    fun financialYearLabel(date: LocalDate, fyStartMonth: Int = 4): String {
        val start = financialYearStart(date, fyStartMonth)
        val endYearShort = (start.year + 1) % 100
        return "FY ${start.year}-${String.format(Locale.US, "%02d", endYearShort)}"
    }

    fun quarterStart(date: LocalDate): LocalDate {
        val qMonth = ((date.monthValue - 1) / 3) * 3 + 1
        return LocalDate.of(date.year, qMonth, 1)
    }
}
