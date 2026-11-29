package com.inpenso.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

private const val RECENT_DAYS = 7

@Composable
fun HomeScreen(
    vm: AppViewModel,
    analytics: AnalyticsResult,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onViewAll: () -> Unit
) {
    val p = LocalPalette.current
    var showRecent by remember { mutableStateOf(true) }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val a by animateFloatAsState(if (appeared) 1f else 0f, tween(500), label = "homeAppear")

    fun appear(offset: Float): Modifier = Modifier.graphicsLayer {
        alpha = a
        translationY = (1f - a) * offset
    }

    Column(Modifier.fillMaxWidth()) {
        LargeTitle("Home") {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onAdd() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Filled.Add, null, tint = p.blue)
                Text("Add", color = p.blue, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            HeaderCard(vm, analytics, appear(-150f))
            RecentSpendingCard(analytics, appear(-100f))
            CategoryBreakdownCard(vm, analytics, appear(-70f))
            RecentTransactionsCard(
                vm = vm,
                showRecent = showRecent,
                onToggle = { showRecent = !showRecent },
                onEdit = onEdit,
                onViewAll = onViewAll,
                modifier = appear(-40f)
            )
        }
    }
}

@Composable
private fun HeaderCard(vm: AppViewModel, an: AnalyticsResult, modifier: Modifier) {
    val p = LocalPalette.current
    val code = vm.currency
    val netColor = if (an.netCashflow >= 0) p.green else p.red

    InCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Monthly Cashflow", color = p.secondary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    Fmt.money(an.netCashflow, code),
                    color = netColor,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CashflowMetric("Income", an.totalIncome, p.green, code, Modifier.weight(1f))
                VerticalSep()
                CashflowMetric("Spent", an.totalSpent, p.text, code, Modifier.weight(1f))
                VerticalSep()
                CashflowMetric("Net", an.netCashflow, netColor, code, Modifier.weight(1f))
            }

            if (an.currentBudget > 0) {
                val progress = min(1.0, an.totalSpent / an.currentBudget)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleProgress(progress.toFloat(), budgetColor(p, progress), 8.dp)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        SecondaryText("${(progress * 100).toInt()}% of budget", Modifier.weight(1f))
                        SecondaryText("${an.daysRemainingInMonth} days left")
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalSep() {
    val p = LocalPalette.current
    Box(
        Modifier
            .width(1.dp)
            .height(36.dp)
            .background(p.separator)
    )
}

@Composable
private fun CashflowMetric(title: String, amount: Double, color: Color, code: String, modifier: Modifier) {
    val p = LocalPalette.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = p.secondary, fontSize = 12.sp)
        Text(Fmt.money(amount, code), color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private fun recentSpendingData(daily: List<DailySpending>): List<DailySpending> {
    val today = LocalDate.now()
    val out = ArrayList<DailySpending>()
    for (i in 0 until RECENT_DAYS) {
        val d = today.minusDays(i.toLong())
        val day = daily.firstOrNull { it.date == d }
        if (day != null) out.add(0, day)
    }
    return out
}

@Composable
private fun RecentSpendingCard(an: AnalyticsResult, modifier: Modifier) {
    val p = LocalPalette.current
    InCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Recent Spending", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)

            if (an.dailySpending.isEmpty()) {
                EmptyNote("No recent spending data")
            } else {
                val recent = recentSpendingData(an.dailySpending)
                val totalRecent = recent.sumOf { it.amount }
                if (totalRecent <= 0) {
                    EmptyNote("No spending in the last $RECENT_DAYS days")
                } else {
                    val maxValue = recent.maxOf { it.amount }
                    val domain = max(max(maxValue * 1.2, an.averageDailySpend * 1.2), 1.0)
                    BarChart(
                        values = recent.map { it.amount },
                        labels = recent.map { it.weekday },
                        yMax = domain,
                        average = an.averageDailySpend,
                        height = 180.dp,
                        barColors = listOf(p.blue),
                        textColor = p.secondary,
                        gridColor = p.separator.copy(alpha = 0.5f),
                        avgColor = p.green
                    )
                    Text(
                        "Showing spending for the last $RECENT_DAYS days",
                        color = p.secondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(vm: AppViewModel, an: AnalyticsResult, modifier: Modifier) {
    val p = LocalPalette.current
    InCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Spending by Category", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)

            if (an.spendingByCategory.isEmpty()) {
                EmptyNote("No category data available")
            } else {
                val top = an.spendingByCategory.entries.sortedByDescending { it.value }.take(5)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    top.forEachIndexed { index, entry ->
                        val cat = vm.catalog.category(entry.key)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryBadge(cat, 30.dp, 8.dp)
                                Text(cat.displayName, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(Fmt.money(entry.value, vm.currency), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                if (an.totalSpent > 0) {
                                    SecondaryText("${((entry.value / an.totalSpent) * 100).toInt()}%")
                                }
                            }
                        }
                        if (index != top.lastIndex) HorizontalDivider(color = p.separator)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentTransactionsCard(
    vm: AppViewModel,
    showRecent: Boolean,
    onToggle: () -> Unit,
    onEdit: (String) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier
) {
    val p = LocalPalette.current
    InCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Recent Transactions",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggle() }
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (showRecent) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        null,
                        tint = p.secondary
                    )
                    Text(if (showRecent) "Hide" else "Show", color = p.secondary, fontSize = 12.sp)
                }
            }

            if (showRecent) {
                if (vm.expenses.isEmpty()) {
                    EmptyNote("No transactions yet")
                } else {
                    val recent = vm.expenses.sortedByDescending { it.dateMillis }.take(5)
                    recent.forEachIndexed { index, e ->
                        val cat = vm.catalog.category(e.categoryID)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEdit(e.id) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CategoryBadge(cat, 28.dp, 6.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(e.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                SecondaryText(Fmt.mediumDate(e.localDate))
                            }
                            Text(
                                Fmt.signedMoney(e, vm.currency),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (e.type == TransactionType.INCOME) p.green else p.text
                            )
                        }
                        if (index != recent.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(start = 40.dp), color = p.separator)
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onViewAll() }
                            .background(p.blue.copy(alpha = 0.12f))
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("View All Transactions", color = p.blue, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
