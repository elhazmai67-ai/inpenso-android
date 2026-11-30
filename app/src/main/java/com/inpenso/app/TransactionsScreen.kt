@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.inpenso.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class SortOption(val label: String) {
    DATE_DESC("Newest First"),
    DATE_ASC("Oldest First"),
    AMOUNT_DESC("Highest Amount"),
    AMOUNT_ASC("Lowest Amount"),
    TITLE_ASC("Title A-Z")
}

enum class TransactionFilter(val label: String) {
    ALL("All"),
    EXPENSES("Expenses"),
    INCOMES("Incomes");

    fun matches(e: Expense): Boolean = when (this) {
        ALL -> true
        EXPENSES -> e.type == TransactionType.EXPENSE
        INCOMES -> e.type == TransactionType.INCOME
    }
}

@Composable
fun TransactionsScreen(
    vm: AppViewModel,
    snackbar: SnackbarHostState,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit
) {
    val p = LocalPalette.current
    val code = vm.currency
    val scope = rememberCoroutineScope()

    var month by remember { mutableStateOf(LocalDate.now().monthValue) }
    var year by remember { mutableStateOf(LocalDate.now().year) }
    var search by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(SortOption.DATE_DESC) }
    var typeFilter by remember { mutableStateOf(TransactionFilter.ALL) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val usedIDs = vm.expenses.map { it.categoryID }.toSet()
    val filterCategories = vm.catalog.forFilter(usedIDs)
    val filterIDs = filterCategories.map { it.id }

    var selectedIDs by remember { mutableStateOf(filterIDs.toSet()) }
    var prevIDs by remember { mutableStateOf(filterIDs) }
    LaunchedEffect(filterIDs) {
        val oldSet = prevIDs.toSet()
        val newSet = filterIDs.toSet()
        selectedIDs = (selectedIDs + (newSet - oldSet)).intersect(newSet)
        prevIDs = filterIDs
    }

    val filtered: List<Expense> = run {
        val list = vm.expenses.filter { e ->
            val d = e.localDate
            val cat = vm.catalog.category(e.categoryID)
            val matchesDate = d.monthValue == month && d.year == year
            val matchesSearch = search.isEmpty() ||
                e.title.contains(search, ignoreCase = true) ||
                cat.displayName.contains(search, ignoreCase = true) ||
                (e.notes?.contains(search, ignoreCase = true) ?: false)
            val matchesCategory = selectedIDs.isEmpty() || e.categoryID in selectedIDs
            matchesDate && matchesSearch && matchesCategory && typeFilter.matches(e)
        }
        when (sort) {
            SortOption.DATE_DESC -> list.sortedByDescending { it.dateMillis }
            SortOption.DATE_ASC -> list.sortedBy { it.dateMillis }
            SortOption.AMOUNT_DESC -> list.sortedByDescending { it.price }
            SortOption.AMOUNT_ASC -> list.sortedBy { it.price }
            SortOption.TITLE_ASC -> list.sortedBy { it.title }
        }
    }

    val totalSpent = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.price }
    val totalIncome = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.price }
    val net = totalIncome - totalSpent
    val grouped = filtered.groupBy { it.categoryID }
    val visibleCategoryIDs = vm.catalog.orderedIDsFor(grouped.keys)
    val budget = vm.budgets[Fmt.budgetKey(month, year)] ?: 0.0

    fun deleteWithUndo(id: String) {
        val removed = vm.deleteExpense(id) ?: return
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = "Transaction deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) vm.restoreExpense(removed)
        }
    }

    Column(Modifier.fillMaxSize()) {
        LargeTitle("Transactions") {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onAdd() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, "Add transaction", tint = p.blue)
            }
        }

        SearchField(search, { search = it })

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MenuPill(
                label = "Sort",
                icon = Icons.Filled.SwapVert,
                options = SortOption.values().map { it.label },
                selectedIndex = SortOption.values().indexOf(sort),
                onSelect = { sort = SortOption.values()[it] }
            )
            MenuPill(
                label = "Type: ${typeFilter.label}",
                icon = Icons.Filled.FilterList,
                options = TransactionFilter.values().map { it.label },
                selectedIndex = TransactionFilter.values().indexOf(typeFilter),
                onSelect = { typeFilter = TransactionFilter.values()[it] }
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(p.card)
                    .clickable { showFilterSheet = true }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Tune, null, tint = p.blue, modifier = Modifier.size(18.dp))
                Text("Filter", fontSize = 14.sp)
            }
        }

        MonthYearPicker(
            selectedMonth = month,
            selectedYear = year,
            monthsToShow = 61,
            onChange = { m, y -> month = m; year = y },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        if (filtered.isNotEmpty()) {
            SummaryCard(
                totalIncome = totalIncome,
                totalSpent = totalSpent,
                net = net,
                count = filtered.size,
                budget = budget,
                code = code,
                modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 8.dp)
            )
        }

        if (filtered.isEmpty()) {
            EmptyState(
                search = search,
                filterActive = selectedIDs.size < filterIDs.size,
                month = month,
                year = year,
                onResetFilters = { selectedIDs = filterIDs.toSet() },
                onAdd = onAdd
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                visibleCategoryIDs.forEach { cid ->
                    val items = grouped[cid] ?: emptyList()
                    val cat = vm.catalog.category(cid)
                    item(key = "header-$cid") {
                        val categoryTotal = items.sumOf { if (it.type == TransactionType.INCOME) it.price else -it.price }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryBadge(cat, 28.dp, circle = true)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                cat.displayName,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                Fmt.money(categoryTotal, code),
                                fontSize = 15.sp,
                                color = if (categoryTotal >= 0) p.green else p.secondary
                            )
                        }
                    }
                    itemsIndexed(items, key = { _, e -> e.id }) { index, e ->
                        ExpenseListRow(
                            expense = e,
                            category = cat,
                            code = code,
                            isFirst = index == 0,
                            isLast = index == items.lastIndex,
                            onEdit = { onEdit(e.id) },
                            onDelete = { deleteWithUndo(e.id) }
                        )
                    }
                }
                item { Spacer(Modifier.height(110.dp)) }
            }
        }
    }

    if (showFilterSheet) {
        FilterSheet(
            categories = filterCategories,
            initial = selectedIDs,
            onApply = { selectedIDs = it; showFilterSheet = false },
            onCancel = { showFilterSheet = false }
        )
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(p.card)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, null, tint = p.secondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = p.text, fontSize = 17.sp),
            cursorBrush = SolidColor(p.blue),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) Text("Search transactions", color = p.secondary, fontSize = 17.sp)
                    inner()
                }
            }
        )
        if (value.isNotEmpty()) {
            Icon(
                Icons.Filled.Cancel,
                "Clear search",
                tint = p.secondary,
                modifier = Modifier.size(20.dp).clickable { onChange("") }
            )
        }
    }
}

@Composable
private fun MenuPill(
    label: String,
    icon: ImageVector,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val p = LocalPalette.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(p.card)
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, null, tint = p.blue, modifier = Modifier.size(18.dp))
            Text(label, fontSize = 14.sp, maxLines = 1)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { i, text ->
                DropdownMenuItem(
                    text = { Text(text) },
                    leadingIcon = {
                        if (i == selectedIndex) Icon(Icons.Filled.Check, null) else Spacer(Modifier.size(24.dp))
                    },
                    onClick = { onSelect(i); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(
    totalIncome: Double,
    totalSpent: Double,
    net: Double,
    count: Int,
    budget: Double,
    code: String,
    modifier: Modifier = Modifier
) {
    val p = LocalPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.card)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SummaryMetric("Income", Fmt.money(totalIncome, code), p.green, Modifier.weight(1f))
            SummaryMetric("Spent", Fmt.money(totalSpent, code), p.text, Modifier.weight(1f))
            SummaryMetric("Net", Fmt.money(net, code), if (net >= 0) p.green else p.red, Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Items", color = p.secondary, fontSize = 13.sp)
                Text(count.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (budget > 0) {
            val progress = minOf(1.0, totalSpent / budget)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row {
                    SecondaryText("Monthly Budget", Modifier.weight(1f))
                    SecondaryText("${Fmt.money(totalSpent, code)} of ${Fmt.money(budget, code)}")
                }
                SimpleProgress(progress.toFloat(), budgetColor(p, progress), 6.dp)
            }
        }
    }
}

@Composable
private fun SummaryMetric(title: String, value: String, color: Color, modifier: Modifier) {
    val p = LocalPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = p.secondary, fontSize = 13.sp)
        Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun EmptyState(
    search: String,
    filterActive: Boolean,
    month: Int,
    year: Int,
    onResetFilters: () -> Unit,
    onAdd: () -> Unit
) {
    val p = LocalPalette.current
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.Search, null, tint = p.secondary.copy(alpha = 0.6f), modifier = Modifier.size(70.dp))
        Spacer(Modifier.height(16.dp))
        Text("No Transactions Found", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        when {
            search.isNotEmpty() -> {
                Text(
                    "Try adjusting your search or filters",
                    color = p.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
            filterActive -> {
                Text(
                    "Try selecting more categories in the filter",
                    color = p.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onResetFilters() }
                        .padding(vertical = 8.dp, horizontal = 16.dp)
                ) {
                    Text("Reset Filters", color = p.blue)
                }
            }
            else -> {
                Text(
                    "Add your first transaction for ${Fmt.monthName(month)} $year",
                    color = p.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.blue)
                        .clickable { onAdd() }
                        .padding(vertical = 10.dp, horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Add, null, tint = Color.White)
                    Text("Add Transaction", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ExpenseListRow(
    expense: Expense,
    category: FinanceCategory,
    code: String,
    isFirst: Boolean,
    isLast: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val p = LocalPalette.current
    val currentEdit by rememberUpdatedState(onEdit)
    val currentDelete by rememberUpdatedState(onDelete)
    var menuOpen by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    currentDelete()
                    true
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    currentEdit()
                    false
                }
                else -> false
            }
        }
    )

    val shape = RoundedCornerShape(
        topStart = if (isFirst) 12.dp else 0.dp,
        topEnd = if (isFirst) 12.dp else 0.dp,
        bottomStart = if (isLast) 12.dp else 0.dp,
        bottomEnd = if (isLast) 12.dp else 0.dp
    )

    Column(Modifier.clip(shape)) {
        SwipeToDismissBox(
            state = dismissState,
            backgroundContent = {
                val dir = dismissState.dismissDirection
                val color = when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> p.red
                    SwipeToDismissBoxValue.EndToStart -> p.blue
                    else -> Color.Transparent
                }
                Box(
                    modifier = Modifier.fillMaxSize().background(color).padding(horizontal = 20.dp),
                    contentAlignment = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
                ) {
                    if (dir == SwipeToDismissBoxValue.StartToEnd) {
                        Icon(Icons.Filled.Delete, "Delete", tint = Color.White)
                    } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                        Icon(Icons.Filled.Edit, "Edit", tint = Color.White)
                    }
                }
            }
        ) {
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(p.card)
                        .combinedClickable(onClick = onEdit, onLongClick = { menuOpen = true })
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(p.field)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(Fmt.dayNumber(expense.localDate), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            Fmt.monthShort(expense.localDate.monthValue).uppercase(),
                            fontSize = 10.sp,
                            color = p.secondary
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(expense.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(iconFor(category.iconName), null, tint = category.color, modifier = Modifier.size(12.dp))
                            Text(
                                "${category.displayName} • ${Fmt.rowDate(expense.localDate)}",
                                color = p.secondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        Fmt.signedMoney(expense, code),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (expense.type == TransactionType.INCOME) p.green else p.text,
                        maxLines = 1
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Filled.Edit, null) },
                        onClick = { menuOpen = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = p.red) },
                        leadingIcon = { Icon(Icons.Filled.Delete, null, tint = p.red) },
                        onClick = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
        if (!isLast) HorizontalDivider(color = p.separator)
    }
}

@Composable
private fun FilterSheet(
    categories: List<FinanceCategory>,
    initial: Set<String>,
    onApply: (Set<String>) -> Unit,
    onCancel: () -> Unit
) {
    val p = LocalPalette.current
    var temp by remember { mutableStateOf(initial) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onCancel, sheetState = sheetState, containerColor = p.background) {
        Column(Modifier.padding(bottom = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) { Text("Cancel", color = p.blue) }
                Text(
                    "Filter",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onApply(temp) }) { Text("Apply", color = p.blue) }
            }
            SecondaryText("CATEGORIES", Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.card)
            ) {
                categories.forEachIndexed { i, c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                temp = if (c.id in temp) {
                                    if (temp.size > 1) temp - c.id else temp
                                } else {
                                    temp + c.id
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryBadge(c, 28.dp, circle = true)
                        Spacer(Modifier.width(12.dp))
                        Text(c.displayName, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        if (c.id in temp) Icon(Icons.Filled.Check, null, tint = p.blue)
                    }
                    if (i != categories.lastIndex) HorizontalDivider(color = p.separator)
                }
            }
            SecondaryText("Select which categories to display", Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        }
    }
}
