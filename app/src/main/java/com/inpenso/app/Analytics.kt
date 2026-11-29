package com.inpenso.app

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

enum class Tone { RED, ORANGE, GREEN, BLUE, PURPLE }

data class SpendingInsight(
    val title: String,
    val description: String,
    val icon: String,
    val tone: Tone
)

data class DailySpending(val date: LocalDate, val amount: Double, val dayOfMonth: Int) {
    val weekday: String get() = Fmt.weekdayShort(date)
}

data class MonthlyTrend(val month: Int, val year: Int, val amount: Double) {
    val shortMonthName: String get() = Fmt.monthShort(month)
}

data class CategoryTrend(val categoryID: String, val previousAmount: Double, val currentAmount: Double) {
    val percentChange: Double
        get() {
            if (previousAmount <= 0) return if (currentAmount > 0) 100.0 else 0.0
            return ((currentAmount - previousAmount) / previousAmount) * 100
        }
    val isIncreasing: Boolean get() = currentAmount > previousAmount
}

data class PatternAnalysis(
    val title: String,
    val description: String,
    val icon: String,
    val tone: Tone
)

data class BudgetCompliance(
    val month: Int,
    val year: Int,
    val monthName: String,
    val percent: Double,
    val tone: Tone
)

data class AnalyticsResult(
    val totalSpent: Double = 0.0,
    val totalIncome: Double = 0.0,
    val netCashflow: Double = 0.0,
    val spendingByCategory: Map<String, Double> = emptyMap(),
    val dailySpending: List<DailySpending> = emptyList(),
    val monthlyTrends: List<MonthlyTrend> = emptyList(),
    val categoryTrends: List<CategoryTrend> = emptyList(),
    val insights: List<SpendingInsight> = emptyList(),
    val averageDailySpend: Double = 0.0,
    val projectedMonthlySpend: Double = 0.0,
    val biggestExpenseCategory: Pair<String, Double>? = null,
    val fastestGrowingCategory: Pair<String, Double>? = null,
    val currentBudget: Double = 0.0,
    val budgetRemainingPerDay: Double = 0.0,
    val daysRemainingInMonth: Int = 0
)

private fun totalsByCategory(list: List<Expense>): Map<String, Double> {
    val totals = LinkedHashMap<String, Double>()
    for (t in list) totals[t.categoryID] = (totals[t.categoryID] ?: 0.0) + t.price
    return totals
}

fun computeAnalytics(
    expenses: List<Expense>,
    budgets: Map<String, Double>,
    month: Int,
    year: Int,
    currencyCode: String,
    categoryName: (String) -> String,
    today: LocalDate = LocalDate.now()
): AnalyticsResult {
    val inMonth = expenses.filter { it.localDate.monthValue == month && it.localDate.year == year }
    val monthExpenses = inMonth.filter { it.type == TransactionType.EXPENSE }
    val monthIncomes = inMonth.filter { it.type == TransactionType.INCOME }

    val totalSpent = monthExpenses.sumOf { it.price }
    val totalIncome = monthIncomes.sumOf { it.price }
    val net = totalIncome - totalSpent

    val spendingByCategory = totalsByCategory(monthExpenses)
    val biggest = spendingByCategory.entries.maxByOrNull { it.value }?.let { it.key to it.value }

    // Daily spending for every day of the selected month
    val grouped = monthExpenses.groupBy { it.localDate }
    val ym = YearMonth.of(year, month)
    val daily = ArrayList<DailySpending>()
    for (day in 1..ym.lengthOfMonth()) {
        val d = ym.atDay(day)
        daily.add(DailySpending(d, grouped[d]?.sumOf { it.price } ?: 0.0, day))
    }
    val daysWithExpenses = daily.filter { it.amount > 0 }
    val avgDaily = if (daysWithExpenses.isNotEmpty()) daysWithExpenses.sumOf { it.amount } / daysWithExpenses.size else 0.0
    val projected = if (avgDaily > 0) avgDaily * daily.size else totalSpent

    // Last 6 months (relative to today)
    val trends = ArrayList<MonthlyTrend>()
    for (i in 0 until 6) {
        val d = today.minusMonths(i.toLong())
        val amount = expenses
            .filter { it.type == TransactionType.EXPENSE && it.localDate.monthValue == d.monthValue && it.localDate.year == d.year }
            .sumOf { it.price }
        trends.add(MonthlyTrend(d.monthValue, d.year, amount))
    }
    val monthlyTrends = trends.sortedWith(compareBy({ it.year }, { it.month }))

    // Category trends vs previous month
    val prev = ym.minusMonths(1)
    val prevExpenses = expenses.filter {
        it.type == TransactionType.EXPENSE && it.localDate.monthValue == prev.monthValue && it.localDate.year == prev.year
    }
    val currentTotals = totalsByCategory(monthExpenses)
    val previousTotals = totalsByCategory(prevExpenses)
    val ids = LinkedHashSet<String>()
    ids.addAll(currentTotals.keys)
    ids.addAll(previousTotals.keys)
    val categoryTrends = ids.mapNotNull { id ->
        val cur = currentTotals[id] ?: 0.0
        val pre = previousTotals[id] ?: 0.0
        if (cur > 0 || pre > 0) CategoryTrend(id, pre, cur) else null
    }
    val growing = categoryTrends.filter { it.previousAmount > 0 && it.currentAmount > it.previousAmount }
    val fastest = growing.maxByOrNull { it.percentChange }?.let { it.categoryID to it.percentChange }

    // Budget + days remaining
    val currentBudget = budgets[Fmt.budgetKey(month, year)] ?: 0.0
    var daysRemaining = 0
    var perDay = 0.0
    val startOfMonth = ym.atDay(1)
    val endOfMonth = ym.atEndOfMonth()
    if (endOfMonth.isBefore(today)) {
        daysRemaining = 0
        perDay = 0.0
    } else if (startOfMonth.isAfter(today)) {
        daysRemaining = endOfMonth.dayOfMonth
        perDay = currentBudget / daysRemaining
    } else {
        daysRemaining = ChronoUnit.DAYS.between(today, endOfMonth).toInt()
        val remainingBudget = max(0.0, currentBudget - totalSpent)
        perDay = if (daysRemaining > 0) remainingBudget / daysRemaining else 0.0
    }

    // Insights
    val insights = ArrayList<SpendingInsight>()
    if (currentBudget > 0) {
        val used = (totalSpent / currentBudget) * 100
        if (used >= 90) {
            insights.add(SpendingInsight("Budget Alert", "You've used ${used.toInt()}% of your monthly budget.", "exclamationmark.triangle", Tone.RED))
        } else if (used >= 75) {
            insights.add(SpendingInsight("Budget Notice", "You've used ${used.toInt()}% of your monthly budget.", "bell", Tone.ORANGE))
        } else if (daysRemaining < 7 && used < 60) {
            insights.add(SpendingInsight("Under Budget", "Great job! You're under budget this month.", "checkmark.circle", Tone.GREEN))
        }
    }
    if (fastest != null && fastest.second > 30) {
        insights.add(
            SpendingInsight(
                "Spending Increase",
                "${categoryName(fastest.first)} spending increased by ${fastest.second.toInt()}% from last month.",
                "arrow.up.right",
                Tone.RED
            )
        )
    }
    val reduced = categoryTrends.filter {
        it.previousAmount > 0 && it.currentAmount < it.previousAmount && abs(it.percentChange) > 20
    }
    val bestReduction = reduced.minByOrNull { it.percentChange }
    if (bestReduction != null) {
        insights.add(
            SpendingInsight(
                "Spending Decrease",
                "You reduced ${categoryName(bestReduction.categoryID)} spending by ${abs(bestReduction.percentChange).toInt()}%.",
                "arrow.down.right",
                Tone.GREEN
            )
        )
    }
    if (projected > currentBudget && currentBudget > 0) {
        val overage = Fmt.money(projected - currentBudget, currencyCode)
        insights.add(
            SpendingInsight(
                "Projected Overspending",
                "At this rate, you might exceed your budget by $overage.",
                "chart.line.uptrend.xyaxis",
                Tone.RED
            )
        )
    }

    return AnalyticsResult(
        totalSpent = totalSpent,
        totalIncome = totalIncome,
        netCashflow = net,
        spendingByCategory = spendingByCategory,
        dailySpending = daily,
        monthlyTrends = monthlyTrends,
        categoryTrends = categoryTrends,
        insights = insights,
        averageDailySpend = avgDaily,
        projectedMonthlySpend = projected,
        biggestExpenseCategory = biggest,
        fastestGrowingCategory = fastest,
        currentBudget = currentBudget,
        budgetRemainingPerDay = perDay,
        daysRemainingInMonth = daysRemaining
    )
}

// region Insights tab helpers (ports of the helper functions in AnalyticsView.swift)

fun findMostActiveSpendingPeriod(daily: List<DailySpending>): String? {
    val withExpenses = daily.filter { it.amount > 0 }
    if (withExpenses.isEmpty()) return null
    val groups = withExpenses.groupBy { Fmt.weekdayFull(it.date) }
    val averages = groups.mapValues { (_, days) -> days.sumOf { it.amount } / days.size }
    return averages.entries.maxByOrNull { it.value }?.key
}

fun analyzeWeekdayVsWeekend(daily: List<DailySpending>): PatternAnalysis? {
    if (daily.isEmpty()) return null
    val weekday = ArrayList<Double>()
    val weekend = ArrayList<Double>()
    for (d in daily) {
        val dow = d.date.dayOfWeek.value // 1 = Monday ... 7 = Sunday
        if (dow == 6 || dow == 7) weekend.add(d.amount) else weekday.add(d.amount)
    }
    val weekdayAvg = weekday.sum() / max(1, weekday.size)
    val weekendAvg = weekend.sum() / max(1, weekend.size)
    val ratio = if (weekdayAvg > 0) weekendAvg / weekdayAvg else 0.0
    return when {
        ratio > 1.5 -> PatternAnalysis(
            "Weekend Spender",
            "You spend ${(ratio * 100).toInt()}% more on weekends compared to weekdays",
            "party.popper", Tone.ORANGE
        )
        ratio > 1.1 -> PatternAnalysis(
            "Slightly Higher Weekend Spending",
            "Your weekend spending is moderately higher than weekdays",
            "calendar.badge.plus", Tone.BLUE
        )
        ratio < 0.7 -> PatternAnalysis(
            "Weekday Focused",
            "You spend significantly more on weekdays than weekends",
            "briefcase", Tone.PURPLE
        )
        else -> PatternAnalysis(
            "Balanced Spending",
            "Your spending is fairly consistent throughout the week",
            "equal.circle", Tone.GREEN
        )
    }
}

fun analyzeMonthlyPattern(daily: List<DailySpending>): PatternAnalysis? {
    if (daily.isEmpty()) return null
    val early = ArrayList<Double>()
    val mid = ArrayList<Double>()
    val late = ArrayList<Double>()
    for (d in daily) {
        when {
            d.dayOfMonth <= 10 -> early.add(d.amount)
            d.dayOfMonth <= 20 -> mid.add(d.amount)
            else -> late.add(d.amount)
        }
    }
    val earlyAvg = early.sum() / max(1, early.size)
    val midAvg = mid.sum() / max(1, mid.size)
    val lateAvg = late.sum() / max(1, late.size)
    val maxAvg = max(earlyAvg, max(midAvg, lateAvg))

    return if (maxAvg == earlyAvg && earlyAvg > midAvg * 1.3 && earlyAvg > lateAvg * 1.3) {
        PatternAnalysis("Early Month Spender", "You tend to spend more in the first part of the month", "calendar.badge.plus", Tone.GREEN)
    } else if (maxAvg == lateAvg && lateAvg > earlyAvg * 1.3 && lateAvg > midAvg * 1.3) {
        PatternAnalysis("End of Month Spender", "Your spending increases toward the end of the month", "calendar.badge.exclamationmark", Tone.RED)
    } else if (maxAvg == midAvg && midAvg > earlyAvg * 1.3 && midAvg > lateAvg * 1.3) {
        PatternAnalysis("Mid-Month Spike", "Your spending peaks in the middle of the month", "waveform.path.ecg", Tone.ORANGE)
    } else {
        PatternAnalysis("Consistent Throughout Month", "Your spending is fairly evenly distributed throughout the month", "equal.circle", Tone.BLUE)
    }
}

fun calculateSuggestedBudget(result: AnalyticsResult): Double {
    if (result.monthlyTrends.size >= 3) {
        val recent = result.monthlyTrends.takeLast(3)
        val avg = recent.sumOf { it.amount } / recent.size
        return ceil(avg * 1.1 / 10) * 10
    }
    if (result.projectedMonthlySpend > 0) {
        return ceil(result.projectedMonthlySpend * 1.05 / 10) * 10
    }
    return 0.0
}

fun createBudgetComplianceData(result: AnalyticsResult, budgets: Map<String, Double>): List<BudgetCompliance> {
    val out = ArrayList<BudgetCompliance>()
    for (trend in result.monthlyTrends.dropLast(1)) {
        val budget = budgets[Fmt.budgetKey(trend.month, trend.year)] ?: continue
        if (budget <= 0) continue
        val percent = (trend.amount / budget) * 100
        val tone = when {
            percent <= 90 -> Tone.GREEN
            percent <= 100 -> Tone.BLUE
            percent <= 110 -> Tone.ORANGE
            else -> Tone.RED
        }
        out.add(BudgetCompliance(trend.month, trend.year, trend.shortMonthName, percent, tone))
    }
    return out
}

fun clamp01(v: Double): Double = min(1.0, max(0.0, v))

// endregion
