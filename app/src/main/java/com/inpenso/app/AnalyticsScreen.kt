package com.inpenso.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val analyticsTabs = listOf("Overview", "Trends", "Insights", "Budget")

@Composable
fun AnalyticsScreen(vm: AppViewModel, an: AnalyticsResult, startTab: Int = 0) {
    val p = LocalPalette.current
    var tab by remember(startTab) { mutableStateOf(startTab) }
    var showBudgetSaved by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        LargeTitle("Analytics")

        MonthYearPicker(
            selectedMonth = vm.selectedMonth,
            selectedYear = vm.selectedYear,
            monthsToShow = 36,
            onChange = { m, y -> vm.changeMonthYear(m, y) },
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        SegmentedControl(
            options = analyticsTabs,
            selectedIndex = tab,
            onSelect = { tab = it },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (tab) {
                0 -> OverviewTab(vm, an)
                1 -> TrendsTab(vm, an)
                2 -> InsightsTab(vm, an)
                else -> BudgetTab(vm, an, onSaved = { showBudgetSaved = true })
            }
            Spacer(Modifier.height(110.dp))
        }
    }

    if (showBudgetSaved) {
        AlertOk(
            title = "Budget Saved",
            message = "Your monthly budget has been saved successfully.",
            onDismiss = { showBudgetSaved = false }
        )
    }
}

// region Overview

private data class SummaryCardData(
    val title: String,
    val value: String,
    val icon: String,
    val iconColor: Color,
    val valueColor: Color? = null
)

@Composable
private fun SummaryCardView(d: SummaryCardData, modifier: Modifier) {
    val p = LocalPalette.current
    Column(
        modifier = modifier
            .height(110.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(p.card)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
            Icon(iconFor(d.icon), null, tint = d.iconColor, modifier = Modifier.size(18.dp))
            Text(d.title, color = p.secondary, fontSize = 15.sp, maxLines = 2)
        }
        Text(
            d.value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = d.valueColor ?: p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OverviewTab(vm: AppViewModel, an: AnalyticsResult) {
    val p = LocalPalette.current
    val code = vm.currency

    val budgetUsed = if (an.currentBudget > 0) min(100.0, (an.totalSpent / an.currentBudget) * 100) else 0.0
    val budgetUsedColor = if (budgetUsed >= 90) p.red else if (budgetUsed >= 75) p.orange else p.blue

    val cards = listOf(
        SummaryCardData("Total Spent", Fmt.money(an.totalSpent, code), "dollarsign.circle.fill", p.blue),
        SummaryCardData("Income", Fmt.money(an.totalIncome, code), "arrow.down.circle.fill", p.green),
        SummaryCardData("Net", Fmt.money(an.netCashflow, code), "equal.circle.fill", if (an.netCashflow >= 0) p.green else p.red),
        SummaryCardData("Daily Average", Fmt.money(an.averageDailySpend, code), "calendar.badge.clock", p.green),
        if (an.currentBudget > 0) {
            SummaryCardData(
                "Budget Used", "${budgetUsed.toInt()}%", "chart.pie.fill", budgetUsedColor,
                valueColor = if (budgetUsed >= 90) p.red else if (budgetUsed >= 75) p.orange else null
            )
        } else {
            SummaryCardData("Budget", "Not Set", "chart.pie.fill", Color.Gray, valueColor = Color.Gray)
        },
        if (an.currentBudget > 0 && an.daysRemainingInMonth > 0) {
            SummaryCardData("Per Day Left", Fmt.money(an.budgetRemainingPerDay, code), "calendar.badge.clock", p.purple)
        } else {
            SummaryCardData("Days Left", "${an.daysRemainingInMonth} days", "calendar", p.purple)
        }
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        cards.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { SummaryCardView(it, Modifier.weight(1f)) }
            }
        }
    }

    // Daily spending
    InCard(corner = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Daily Spending", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            if (an.dailySpending.isEmpty()) {
                EmptyNote("No data available")
            } else {
                BarChart(
                    values = an.dailySpending.map { it.amount },
                    labels = an.dailySpending.map { if (it.dayOfMonth % 5 == 0) it.dayOfMonth.toString() else "" },
                    yMax = null,
                    average = an.averageDailySpend,
                    height = 200.dp,
                    barColors = listOf(p.blue),
                    textColor = p.secondary,
                    gridColor = p.separator.copy(alpha = 0.5f),
                    avgColor = p.green
                )
            }
        }
    }

    // Category breakdown
    InCard(corner = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Spending by Category", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            if (an.spendingByCategory.isEmpty()) {
                EmptyNote("No data available")
            } else {
                val sorted = an.spendingByCategory.entries.sortedByDescending { it.value }
                DonutChart(
                    amounts = sorted.map { it.value },
                    colors = sorted.map { vm.catalog.category(it.key).color },
                    size = 200.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    sorted.forEach { entry ->
                        val cat = vm.catalog.category(entry.key)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(cat.color))
                            Spacer(Modifier.width(8.dp))
                            Text(cat.displayName, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            if (an.totalSpent > 0) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(Fmt.money(entry.value, code), fontSize = 15.sp)
                                    SecondaryText("${((entry.value / an.totalSpent) * 100).toInt()}%")
                                }
                            } else {
                                Text(Fmt.money(entry.value, code), fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// endregion

// region Trends

@Composable
private fun TrendsTab(vm: AppViewModel, an: AnalyticsResult) {
    val p = LocalPalette.current
    val code = vm.currency

    // Monthly spending line chart
    InCard(corner = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Monthly Spending", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            if (an.monthlyTrends.isEmpty()) {
                EmptyNote("No data available")
            } else {
                LineAreaChart(
                    values = an.monthlyTrends.map { it.amount },
                    labels = an.monthlyTrends.map { it.shortMonthName },
                    height = 190.dp,
                    lineColor = p.blue,
                    textColor = p.secondary,
                    gridColor = p.separator.copy(alpha = 0.5f)
                )
                val first = an.monthlyTrends.first()
                val last = an.monthlyTrends.last()
                if (first.amount > 0 && last.amount > 0) {
                    val change = ((last.amount - first.amount) / first.amount) * 100
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            if (change >= 0) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                            null,
                            tint = if (change >= 0) p.red else p.green,
                            modifier = Modifier.size(16.dp)
                        )
                        SecondaryText(
                            "${abs(change.toInt())}% ${if (change >= 0) "increase" else "decrease"} over ${an.monthlyTrends.size} months"
                        )
                    }
                }
            }
        }
    }

    // Category changes
    InCard(corner = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Category Changes", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            if (an.categoryTrends.isEmpty()) {
                EmptyNote("No data available for comparison")
            } else {
                val sorted = an.categoryTrends
                    .filter { it.previousAmount > 0 }
                    .sortedByDescending { abs(it.percentChange) }
                    .take(4)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    sorted.forEach { trend ->
                        val cat = vm.catalog.category(trend.categoryID)
                        val tint = if (trend.isIncreasing) p.red else p.green
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(cat.color))
                            Spacer(Modifier.width(8.dp))
                            Text(cat.displayName, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Icon(
                                if (trend.isIncreasing) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                null, tint = tint, modifier = Modifier.size(14.dp)
                            )
                            Text(
                                "${abs(trend.percentChange).toInt()}%",
                                color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(Fmt.money(trend.currentAmount, code), fontSize = 12.sp)
                                Text(Fmt.money(trend.previousAmount, code), fontSize = 11.sp, color = p.secondary)
                            }
                        }
                    }
                }
            }
        }
    }

    // Projection
    if (an.projectedMonthlySpend > 0) {
        InCard(corner = 12.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Monthly Projection", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
                    ProjectionStat("Projected", Fmt.money(an.projectedMonthlySpend, code), null, Modifier.weight(1f))
                    if (an.currentBudget > 0) {
                        ProjectionStat("Budget", Fmt.money(an.currentBudget, code), null, Modifier.weight(1f))
                        val diff = an.projectedMonthlySpend - an.currentBudget
                        ProjectionStat(
                            "Difference", Fmt.money(abs(diff), code),
                            if (diff > 0) p.red else p.green, Modifier.weight(1f)
                        )
                    }
                }
                if (an.currentBudget > 0) {
                    val over = an.projectedMonthlySpend > an.currentBudget
                    Text(
                        if (over) "You are projected to exceed your budget" else "You are projected to stay under budget",
                        color = if (over) p.red else p.green,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectionStat(title: String, value: String, color: Color?, modifier: Modifier) {
    val p = LocalPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = p.secondary, fontSize = 15.sp)
        Text(value, color = color ?: p.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// endregion

// region Insights

@Composable
private fun InsightsTab(vm: AppViewModel, an: AnalyticsResult) {
    val p = LocalPalette.current
    val code = vm.currency
    val period = findMostActiveSpendingPeriod(an.dailySpending)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Key Statistics", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)

        val biggest = an.biggestExpenseCategory
        if (biggest != null) {
            val cat = vm.catalog.category(biggest.first)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.card)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Top Spending Category", color = p.secondary, fontSize = 15.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(cat.color))
                        Text(cat.displayName, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (an.totalSpent > 0) {
                        SecondaryText("${((biggest.second / an.totalSpent) * 100).toInt()}% of total")
                    }
                    Text(Fmt.money(biggest.second, code), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (period != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.card)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Most Active Days", color = p.secondary, fontSize = 15.sp)
                    Text(period, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Icon(iconFor("calendar.badge.clock"), null, tint = p.blue, modifier = Modifier.size(26.dp))
            }
        }
    }

    // Smart insights
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Smart Insights", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        if (an.insights.isEmpty()) {
            Text(
                "No insights available yet",
                color = p.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.card)
                    .padding(16.dp)
            )
        } else {
            an.insights.forEach { insight ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.card)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(iconFor(insight.icon), null, tint = insight.tone.color(p), modifier = Modifier.size(30.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(insight.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(insight.description, color = p.secondary, fontSize = 15.sp)
                    }
                }
            }
        }
    }

    // Spending patterns
    val weekly = analyzeWeekdayVsWeekend(an.dailySpending)
    val monthly = analyzeMonthlyPattern(an.dailySpending)
    InCard(corner = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Spending Patterns", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            if (weekly == null && monthly == null) {
                EmptyNote("Not enough data")
            } else {
                if (weekly != null) PatternRow("Weekday vs Weekend", weekly)
                if (monthly != null) PatternRow("Monthly Pattern", monthly)
            }
        }
    }
}

@Composable
private fun PatternRow(heading: String, a: PatternAnalysis) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(p.field)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(heading, color = p.secondary, fontSize = 15.sp)
            Text(a.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            SecondaryText(a.description)
        }
        Icon(iconFor(a.icon), null, tint = a.tone.color(p), modifier = Modifier.size(26.dp))
    }
}

// endregion

// region Budget

@Composable
private fun BudgetTab(vm: AppViewModel, an: AnalyticsResult, onSaved: () -> Unit) {
    val p = LocalPalette.current
    val code = vm.currency

    // The text box edits a draft that updates the status cards live (like the iOS binding).
    var draft by remember(vm.selectedMonth, vm.selectedYear, an.currentBudget) {
        mutableStateOf(if (an.currentBudget > 0) Fmt.inputAmount(an.currentBudget) else "")
    }
    val liveBudget = draft.toDoubleOrNull() ?: 0.0
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    // Set Monthly Budget
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Set Monthly Budget", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(p.card)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Budget Amount", fontSize = 15.sp, modifier = Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .width(160.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(p.field)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(Fmt.symbol(code), color = p.secondary, fontSize = 16.sp)
                    Spacer(Modifier.width(4.dp))
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = formatCurrencyInput(it) },
                        singleLine = true,
                        textStyle = TextStyle(color = p.text, fontSize = 16.sp, textAlign = TextAlign.End),
                        cursorBrush = SolidColor(p.blue),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterEnd) {
                                if (draft.isEmpty()) Text("0", color = p.secondary, fontSize = 16.sp)
                                inner()
                            }
                        }
                    )
                }
            }
            FilledActionButton(
                text = "Save Budget",
                color = p.blue.copy(alpha = 0.85f),
                onClick = {
                    vm.saveBudget(vm.selectedMonth, vm.selectedYear, liveBudget)
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    onSaved()
                }
            )
        }
    }

    if (liveBudget > 0) {
        // Budget status
        val progress = min(1.0, an.totalSpent / liveBudget)
        // Days remaining / per-day figures follow the live budget value
        val remainingBudget = max(0.0, liveBudget - an.totalSpent)
        val perDay = if (an.daysRemainingInMonth > 0) remainingBudget / an.daysRemainingInMonth else 0.0

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Budget Status", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row {
                        SecondaryText("${(progress * 100).toInt()}% Used", Modifier.weight(1f), fontSize = 15)
                        SecondaryText("${((1 - progress) * 100).toInt()}% Remaining", fontSize = 15)
                    }
                    SimpleProgress(progress.toFloat(), budgetColor(p, progress), 12.dp)
                }
                Row {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SecondaryText("Spent")
                        Text(Fmt.money(an.totalSpent, code), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SecondaryText("Remaining")
                        Text(Fmt.money(remainingBudget, code), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (an.daysRemainingInMonth > 0) {
                    HorizontalDivider(color = p.separator)
                    Row {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SecondaryText("Days Remaining")
                            Text("${an.daysRemainingInMonth} days", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SecondaryText("Daily Budget Left")
                            Text(Fmt.money(perDay, code), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Recommendations
        val suggested = calculateSuggestedBudget(an)
        val biggest = an.biggestExpenseCategory
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Recommendations", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.card)
                    .padding(vertical = 16.dp, horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (biggest != null && an.totalSpent > liveBudget) {
                    val cat = vm.catalog.category(biggest.first)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Consider Reducing", fontSize = 15.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(cat.color))
                                Text(cat.displayName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text(Fmt.money(biggest.second, code), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (an.totalSpent > liveBudget && an.daysRemainingInMonth > 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("To Get Back on Track", fontSize = 15.sp)
                        SecondaryText(
                            "You need to spend ${Fmt.money(liveBudget * 0.9 - an.totalSpent, code)} less than budgeted for the rest of the month."
                        )
                    }
                }
                if (suggested > 0 && abs(suggested - liveBudget) / liveBudget > 0.1) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Suggested Next Month", fontSize = 15.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(Fmt.money(suggested, code), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            if (suggested > liveBudget) {
                                Text(
                                    "(+${((suggested - liveBudget) / liveBudget * 100).toInt()}%)",
                                    color = p.orange, fontSize = 12.sp
                                )
                            } else {
                                Text(
                                    "(-${((liveBudget - suggested) / liveBudget * 100).toInt()}%)",
                                    color = p.green, fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Budget history
    val compliance = createBudgetComplianceData(an, vm.budgets)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Budget History", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        if (compliance.isEmpty()) {
            Text(
                "Not enough budget history yet",
                color = p.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.card)
                    .padding(16.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.card)
                    .padding(16.dp)
            ) {
                val maxPercent = max(100.0, compliance.maxOf { it.percent })
                BarChart(
                    values = compliance.map { it.percent },
                    labels = compliance.map { it.monthName },
                    yMax = maxPercent * 1.05,
                    average = 0.0,
                    height = 200.dp,
                    barColors = compliance.map { it.tone.color(p) },
                    textColor = p.secondary,
                    gridColor = p.separator.copy(alpha = 0.5f),
                    avgColor = p.green,
                    yLabel = { "${it.toInt()}%" },
                    referenceLine = 100.0,
                    referenceLabel = "Budget",
                    referenceColor = Color.Gray
                )
                val onBudget = compliance.count { it.percent <= 100 }
                SecondaryText(
                    "$onBudget of ${compliance.size} months on or under budget",
                    Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

// endregion
