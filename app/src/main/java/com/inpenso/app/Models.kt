package com.inpenso.app

import androidx.compose.ui.graphics.Color
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

enum class TransactionType(val raw: String, val displayName: String) {
    EXPENSE("expense", "Expense"),
    INCOME("income", "Income");

    companion object {
        fun from(raw: String?): TransactionType = values().firstOrNull { it.raw == raw } ?: EXPENSE
    }
}

enum class AppTheme(val raw: String, val displayName: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    SYSTEM("system", "System");

    companion object {
        fun from(raw: String?): AppTheme = values().firstOrNull { it.raw == raw } ?: SYSTEM
    }
}

/** The 11 built-in categories (same list, order, icons and colors as the iOS app). */
enum class BuiltInCategory(
    val raw: String,
    val displayName: String,
    val iconName: String,
    val colorHex: String
) {
    FOOD("food", "Food", "cart.fill", "#34C759"),
    EATING_OUT("eatingOut", "Eating Out", "fork.knife", "#00C7BE"),
    RENT("rent", "Rent", "house.fill", "#AF52DE"),
    SHOPPING("shopping", "Shopping", "bag.fill", "#FF9500"),
    ENTERTAINMENT("entertainment", "Entertainment", "tv.fill", "#FF2D55"),
    TRANSPORTATION("transportation", "Transportation", "car.fill", "#007AFF"),
    UTILITIES("utilities", "Utilities", "bolt.fill", "#FFCC00"),
    SUBSCRIPTIONS("subscriptions", "Subscriptions", "repeat", "#30B0C7"),
    HEALTHCARE("healthcare", "Healthcare", "heart.fill", "#FF3B30"),
    EDUCATION("education", "Education", "book.fill", "#5856D6"),
    OTHERS("others", "Others", "ellipsis", "#8E8E93");

    val categoryID: String get() = "builtin-$raw"

    companion object {
        fun fromID(id: String): BuiltInCategory? {
            if (!id.startsWith("builtin-")) return null
            val raw = id.removePrefix("builtin-")
            return values().firstOrNull { it.raw == raw }
        }

        fun fromRaw(raw: String?): BuiltInCategory? = values().firstOrNull { it.raw == raw }
    }
}

data class Expense(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val price: Double,
    val dateMillis: Long,
    val categoryID: String,
    val type: TransactionType = TransactionType.EXPENSE,
    val notes: String? = null
) {
    val localDate: LocalDate
        get() = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
}

data class CurrencyInfo(val code: String, val symbol: String, val name: String)

val availableCurrencies: List<CurrencyInfo> = listOf(
    CurrencyInfo("USD", "$", "US Dollar"),
    CurrencyInfo("EUR", "€", "Euro"),
    CurrencyInfo("MDL", "L", "Moldovan Leu"),
    CurrencyInfo("GBP", "£", "British Pound"),
    CurrencyInfo("JPY", "¥", "Japanese Yen"),
    CurrencyInfo("CAD", "$", "Canadian Dollar"),
    CurrencyInfo("AUD", "$", "Australian Dollar"),
    CurrencyInfo("CHF", "Fr", "Swiss Franc"),
    CurrencyInfo("CNY", "¥", "Chinese Yuan"),
    CurrencyInfo("INR", "₹", "Indian Rupee"),
    CurrencyInfo("RUB", "₽", "Russian Ruble")
)

fun parseHexColor(hex: String): Color {
    val s = hex.trim().removePrefix("#")
    if (s.length != 6) return Color(0xFF8E8E93)
    val v = s.toLongOrNull(16) ?: return Color(0xFF8E8E93)
    return Color(0xFF000000 or v)
}
