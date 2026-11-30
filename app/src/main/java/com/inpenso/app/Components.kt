@file:OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.inpenso.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// region Basic containers

@Composable
fun InCard(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    color: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .background(color ?: p.card)
            .padding(16.dp),
        content = content
    )
}

/** Port of the iOS CardView: card with a headline title. */
@Composable
fun TitledCard(
    title: String,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.card)
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            title,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        if (showDivider) {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = p.separator)
        }
        content()
    }
}

@Composable
fun LargeTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        trailing()
    }
}

@Composable
fun SecondaryText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: Int = 12,
    textAlign: TextAlign? = null
) {
    val p = LocalPalette.current
    Text(text, modifier = modifier, color = p.secondary, fontSize = fontSize.sp, textAlign = textAlign)
}

@Composable
fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Text(
        text,
        color = p.secondary,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        textAlign = TextAlign.Center
    )
}

@Composable
fun CategoryBadge(category: FinanceCategory, size: Dp, corner: Dp = 8.dp, circle: Boolean = false) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(if (circle) CircleShape else RoundedCornerShape(corner))
            .background(category.color),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = iconFor(category.iconName),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

fun budgetColor(p: Palette, progress: Double): Color = when {
    progress < 0.75 -> p.blue
    progress < 0.9 -> p.orange
    else -> p.red
}

@Composable
fun SimpleProgress(progress: Float, color: Color, height: Dp, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(p.track)
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(height / 2))
                .background(color)
        )
    }
}

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(p.track.copy(alpha = 0.6f))
            .padding(2.dp)
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (sel) (if (p.dark) p.field else Color.White) else Color.Transparent
                    )
                    .clickable { onSelect(i) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun FilledActionButton(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) color else p.secondary.copy(alpha = 0.5f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
            Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
    }
}

@Composable
fun AlertOk(title: String, message: String? = null, onDismiss: () -> Unit) {
    val body: (@Composable () -> Unit)? = if (message != null) ({ Text(message) }) else null
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
        title = { Text(title) },
        text = body
    )
}

// endregion

// region Form fields

@Composable
fun FormTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val p = LocalPalette.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = p.secondary, fontSize = 15.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(p.field)
                .padding(vertical = 12.dp, horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, null, tint = p.secondary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = p.text, fontSize = 17.sp),
                cursorBrush = SolidColor(p.blue),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text(placeholder, color = p.secondary, fontSize = 17.sp)
                        }
                        inner()
                    }
                }
            )
        }
    }
}

/** Port of formatCurrencyInput: comma -> dot, one dot, max two decimals. */
fun formatCurrencyInput(input: String): String {
    var s = input.replace(',', '.').filter { it.isDigit() || it == '.' }
    val parts = s.split('.')
    if (parts.size > 2) s = parts[0] + "." + parts[1]
    val dot = s.indexOf('.')
    if (dot >= 0) {
        val maxLength = dot + 3
        if (s.length > maxLength) s = s.substring(0, maxLength)
    }
    return s
}

@Composable
fun CurrencyFormField(
    label: String,
    amount: String,
    onAmountChange: (String) -> Unit,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val p = LocalPalette.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = p.secondary, fontSize = 15.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(p.field)
                .padding(vertical = 10.dp, horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(currencySymbol, color = p.secondary, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = amount,
                onValueChange = { onAmountChange(formatCurrencyInput(it)) },
                singleLine = true,
                textStyle = TextStyle(color = p.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
                cursorBrush = SolidColor(p.blue),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (amount.isEmpty()) {
                            Text("0.00", color = p.secondary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                        inner()
                    }
                }
            )
            if (amount.isNotEmpty()) {
                Icon(
                    Icons.Filled.Cancel,
                    contentDescription = "Clear",
                    tint = p.secondary,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable { onAmountChange("") }
                )
            }
        }
    }
}

@Composable
fun NotesField(value: String, onValueChange: (String) -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .height(100.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(p.field)
            .padding(12.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(color = p.text, fontSize = 17.sp),
            cursorBrush = SolidColor(p.blue),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// endregion

// region Date picker card

@Composable
fun DatePickerCard(title: String, selected: LocalDate, onDateChange: (LocalDate) -> Unit) {
    val p = LocalPalette.current
    var expanded by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now() }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selected.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val d = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                return !d.isAfter(today)
            }

            override fun isSelectableYear(year: Int): Boolean = year <= today.year
        }
    )
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(state.selectedDateMillis) {
        val ms = state.selectedDateMillis
        if (ms != null) {
            val d = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
            if (d != selected) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDateChange(d)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.card)
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            title,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(p.field)
                .clickable { expanded = !expanded }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.CalendarToday, null, tint = p.blue, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(Fmt.mediumDate(selected), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Icon(
                Icons.Filled.KeyboardArrowDown,
                null,
                tint = p.secondary,
                modifier = Modifier.scale(if (expanded) -1f else 1f)
            )
        }
        AnimatedVisibility(visible = expanded) {
            DatePicker(
                state = state,
                showModeToggle = false,
                colors = DatePickerDefaults.colors(containerColor = p.card)
            )
        }
    }
}

// endregion

// region Category grid

@Composable
fun CategoryButton(category: FinanceCategory, isSelected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val scale by animateFloatAsState(if (isSelected) 1.05f else 1f, label = "catScale")
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .width(80.dp)
            .scale(scale)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .then(
                    if (isSelected) Modifier.shadow(6.dp, CircleShape, ambientColor = category.color, spotColor = category.color)
                    else Modifier
                )
                .clip(CircleShape)
                .background(category.color)
                .then(
                    if (isSelected) Modifier.border(3.dp, Color.White, CircleShape) else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(iconFor(category.iconName), null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Box(Modifier.height(32.dp), contentAlignment = Alignment.TopCenter) {
            Text(
                category.displayName,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) p.text else p.secondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CategoryGrid(
    selectedID: String,
    categories: List<FinanceCategory>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        categories.chunked(3).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { c ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        CategoryButton(c, isSelected = selectedID == c.id, onClick = { onSelect(c.id) })
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// endregion

// region Dropdown row (Settings pickers)

data class PickerOption<T>(val label: String, val value: T, val dot: Color? = null)

@Composable
fun <T> PickerRow(
    label: String,
    options: List<PickerOption<T>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val p = LocalPalette.current
    var expanded by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.value == selected }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 17.sp, modifier = Modifier.weight(1f))
            if (current?.dot != null) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(current.dot))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                current?.label ?: "",
                color = p.secondary,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1.2f, fill = false)
            )
            Icon(Icons.Filled.KeyboardArrowDown, null, tint = p.secondary)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (opt.dot != null) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(opt.dot))
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(opt.label)
                        }
                    },
                    onClick = {
                        onSelect(opt.value)
                        expanded = false
                    }
                )
            }
        }
    }
}

// endregion

// region Month / year picker (swipeable, like the iOS paged picker)

@Composable
fun MonthYearPicker(
    selectedMonth: Int,
    selectedYear: Int,
    monthsToShow: Int,
    onChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    val list = remember(monthsToShow) {
        val today = LocalDate.now()
        (0 until monthsToShow).reversed().map { i ->
            val d = today.minusMonths(i.toLong())
            d.monthValue to d.year
        }
    }
    val initial = remember {
        val idx = list.indexOfFirst { it.first == selectedMonth && it.second == selectedYear }
        if (idx < 0) list.lastIndex else idx
    }
    val pager = rememberPagerState(initialPage = initial) { list.size }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pager.currentPage) {
        val (m, y) = list[pager.currentPage]
        if (m != selectedMonth || y != selectedYear) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onChange(m, y)
        }
    }
    LaunchedEffect(selectedMonth, selectedYear) {
        val idx = list.indexOfFirst { it.first == selectedMonth && it.second == selectedYear }
        if (idx >= 0 && idx != pager.currentPage) pager.scrollToPage(idx)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .alpha(if (pager.currentPage > 0) 1f else 0f)
                .clickable(enabled = pager.currentPage > 0) {
                    scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.ChevronLeft, "Previous month", modifier = Modifier.size(28.dp))
        }

        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().height(50.dp)) { page ->
                val (m, y) = list[page]
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(Fmt.monthName(m), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Text(y.toString(), fontSize = 20.sp, color = p.secondary)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                for (month in 1..12) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (month == selectedMonth) p.blue else p.secondary.copy(alpha = 0.3f))
                    )
                }
            }
        }

        val canGoNext = pager.currentPage < list.size - 1
        Box(
            modifier = Modifier
                .size(40.dp)
                .alpha(if (canGoNext) 1f else 0f)
                .clickable(enabled = canGoNext) {
                    scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.ChevronRight, "Next month", modifier = Modifier.size(28.dp))
        }
    }
}

// endregion
