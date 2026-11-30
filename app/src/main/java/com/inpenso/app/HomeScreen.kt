package com.inpenso.app

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onEdit: (String) -> Unit,
    onViewAll: () -> Unit,
    onOpenCards: () -> Unit,
    onAddCard: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val p = LocalPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Reveal(0) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                HomeTopBar(vm.userName, onMenu = onOpenSettings, onBell = onOpenAnalytics, onAvatar = onOpenSettings)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        if (vm.userName.isBlank()) "Hello!" else "Hello ${vm.userName.trim()}!",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text("Let's save your money.", color = p.secondary, fontSize = 12.sp)
                }
            }
        }

        Reveal(90) { CardStack(vm, onOpenCards, onAddCard) }

        Reveal(170) {
            QuickActions(
                listOf(
                    QuickAction("Expense", Icons.Filled.ArrowUpward, 45f, onAddExpense),
                    QuickAction("Income", Icons.Filled.ArrowDownward, 45f, onAddIncome),
                    QuickAction("Budget", Icons.Filled.PieChart, 0f, onOpenBudget),
                    QuickAction("More", Icons.Filled.MoreHoriz, 0f, onOpenAnalytics)
                )
            )
        }

        Reveal(250) { ManageExpensesCard(vm, onEdit, onViewAll) }

        Reveal(330) { HeaderCard(vm, analytics, Modifier) }
        Reveal(400) { RecentSpendingCard(analytics, Modifier) }
        Reveal(470) { CategoryBreakdownCard(vm, analytics, Modifier) }

        Spacer(Modifier.height(110.dp))
    }
}

@Composable
private fun HomeTopBar(name: String, onMenu: () -> Unit, onBell: () -> Unit, onAvatar: () -> Unit) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundIconButton(Icons.Filled.Menu, "Menu", onMenu)
        Spacer(Modifier.weight(1f))
        RoundIconButton(Icons.Filled.Notifications, "Insights", onBell)
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFFA64DDB), Color(0xFF3F5EFB))))
                .clickable { onAvatar() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.trim().take(1).uppercase().ifEmpty { "I" },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        }
    }
}

@Composable
private fun CardStack(vm: AppViewModel, onOpenCards: () -> Unit, onAddCard: () -> Unit) {
    val p = LocalPalette.current
    val cards = vm.cards

    if (cards.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(p.card)
                .clickable { onAddCard() },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(p.field),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.CreditCard, null, tint = p.text, modifier = Modifier.size(26.dp))
                }
                Text("Add your first card", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text("Keep your bank cards locked & safe", color = p.secondary, fontSize = 12.sp)
            }
        }
        return
    }

    val front = cards.first()
    val peeks = (cards.size - 1).coerceIn(0, 2)
    val frontTop = if (peeks == 0) 0 else peeks * 16 + 18

    Box(modifier = Modifier.fillMaxWidth().animateContentSize()) {
        for (k in 0 until peeks) {
            val c = cards[peeks - k]
            val inset = ((peeks - 1 - k) * 10).dp
            PeekCard(
                bank = bankStyleFor(c.bankId),
                number = c.number,
                revealed = vm.cardsUnlocked,
                modifier = Modifier.padding(start = inset, top = (k * 16).dp, end = inset)
            )
        }
        Box(modifier = Modifier.padding(top = frontTop.dp)) {
            BankCardFace(
                bank = bankStyleFor(front.bankId),
                holder = front.holder,
                number = front.number,
                expiry = front.expiry,
                network = CardNetwork.from(front.network),
                balance = front.balance?.let { Fmt.money(it, vm.currency) },
                revealed = vm.cardsUnlocked,
                showNetwork = false,
                modifier = Modifier.clickable { onOpenCards() }
            )
            AddCardPill(onAddCard, Modifier.align(Alignment.BottomEnd))
        }
    }
}

private data class QuickAction(val label: String, val icon: ImageVector, val rotate: Float, val onClick: () -> Unit)

@Composable
private fun QuickActions(actions: List<QuickAction>) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(p.card)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        actions.forEach { a ->
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { a.onClick() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(p.field),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(a.icon, a.label, tint = p.text, modifier = Modifier.size(22.dp).rotate(a.rotate))
                }
                Text(a.label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun ManageExpensesCard(vm: AppViewModel, onEdit: (String) -> Unit, onViewAll: () -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(p.card)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Manage Expenses", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(
                "View All",
                color = p.secondary,
                fontSize = 11.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onViewAll() }
                    .padding(4.dp)
            )
        }
        Spacer(Modifier.height(8.dp))

        if (vm.expenses.isEmpty()) {
            EmptyNote("No transactions yet")
        } else {
            val recent = vm.expenses.sortedByDescending { it.dateMillis }.take(5)
            recent.forEach { e ->
                val cat = vm.catalog.category(e.categoryID)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onEdit(e.id) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(p.field),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(iconFor(cat.iconName), null, tint = p.text, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(e.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(Fmt.timeAndDate(e.dateMillis), color = p.secondary, fontSize = 10.sp, maxLines = 1)
                    }
                    Text(
                        Fmt.signedMoney(e, vm.currency),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (e.type == TransactionType.INCOME) p.green else p.text
                    )
                }
            }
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

