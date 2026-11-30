package com.inpenso.app

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

object Fmt {
    fun money(amount: Double, code: String): String {
        val nf = NumberFormat.getCurrencyInstance(Locale.getDefault())
        try {
            nf.currency = Currency.getInstance(code)
        } catch (e: Exception) {
            // keep locale currency
        }
        return nf.format(amount)
    }

    /** "+$12.00" for income, "$12.00" for expenses (like the iOS rows). */
    fun signedMoney(expense: Expense, code: String): String {
        val s = money(expense.price, code)
        return if (expense.type == TransactionType.INCOME) "+$s" else s
    }

    fun symbol(code: String): String {
        return try {
            Currency.getInstance(code).getSymbol(Locale.getDefault())
        } catch (e: Exception) {
            availableCurrencies.firstOrNull { it.code == code }?.symbol ?: code
        }
    }

    /** Compact axis label: 1.2K, 3.4M. */
    fun compact(v: Double): String {
        val a = abs(v)
        return when {
            a >= 1_000_000 -> trim(v / 1_000_000) + "M"
            a >= 1_000 -> trim(v / 1_000) + "K"
            else -> trim(v)
        }
    }

    private fun trim(v: Double): String {
        val s = String.format(Locale.US, "%.1f", v)
        return if (s.endsWith(".0")) s.dropLast(2) else s
    }

    fun percentInt(fraction: Double): Int = (fraction * 100).toInt()

    fun monthName(month: Int): String =
        Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault())

    fun monthShort(month: Int): String =
        Month.of(month).getDisplayName(TextStyle.SHORT, Locale.getDefault())

    fun weekdayShort(date: LocalDate): String =
        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())

    fun weekdayFull(date: LocalDate): String =
        date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())

    private val rowFormatter: DateTimeFormatter
        get() = DateTimeFormatter.ofPattern("E, d MMM yyyy", Locale.getDefault())

    private val mediumFormatter: DateTimeFormatter
        get() = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

    /** "09:00 am • 12 September, 2025" (like the Home mockup). */
    fun timeAndDate(millis: Long): String {
        val z = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        val time = DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault()).format(z)
            .replace("AM", "am").replace("PM", "pm")
        val date = DateTimeFormatter.ofPattern("d MMMM, yyyy", Locale.getDefault()).format(z)
        return "$time • $date"
    }

    fun rowDate(date: LocalDate): String = rowFormatter.format(date)
    fun mediumDate(date: LocalDate): String = mediumFormatter.format(date)
    fun dayNumber(date: LocalDate): String = date.dayOfMonth.toString()

    fun budgetKey(month: Int, year: Int): String = String.format(Locale.US, "%02d-%d", month, year)

    fun inputAmount(value: Double): String = String.format(Locale.US, "%.2f", value)
}
