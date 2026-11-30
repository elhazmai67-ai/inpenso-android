@file:OptIn(ExperimentalMaterial3Api::class)

package com.inpenso.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * One screen for both "Add Transaction" (existing == null) and "Edit Transaction".
 */
@Composable
fun TransactionFormScreen(
    vm: AppViewModel,
    existing: Expense?,
    onClose: () -> Unit,
    startAsIncome: Boolean = false
) {
    val p = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    val isEdit = existing != null

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var price by remember { mutableStateOf(if (existing != null) Fmt.inputAmount(existing.price) else "") }
    var type by remember {
        mutableStateOf(existing?.type ?: if (startAsIncome) TransactionType.INCOME else TransactionType.EXPENSE)
    }
    var categoryID by remember {
        mutableStateOf(existing?.categoryID ?: vm.catalog.preferredID(vm.defaultCategoryID))
    }
    var dateMillis by remember { mutableStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    var validationMessage by remember { mutableStateOf<String?>(null) }
    var showSuccess by remember { mutableStateOf(false) }

    val zone = ZoneId.systemDefault()
    val selectedDate: LocalDate = Instant.ofEpochMilli(dateMillis).atZone(zone).toLocalDate()

    fun onDatePicked(d: LocalDate) {
        // keep the time of day of the previous value (iOS DatePicker does the same)
        val time: LocalTime = Instant.ofEpochMilli(dateMillis).atZone(zone).toLocalTime()
        dateMillis = d.atTime(time).atZone(zone).toInstant().toEpochMilli()
    }

    val categories = if (isEdit) {
        vm.catalog.forPicker(categoryID)
    } else {
        vm.catalog.visible()
    }

    fun isFormValid(): Boolean = title.isNotEmpty() && price.isNotEmpty()

    fun showValidation(msg: String) {
        validationMessage = msg
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun saveNew() {
        if (title.isEmpty()) { showValidation("Please enter a title."); return }
        if (price.isEmpty()) { showValidation("Please enter an amount."); return }
        val value = price.replace(',', '.').toDoubleOrNull()
        if (value == null) { showValidation("Please enter a valid amount."); return }

        showSuccess = true
        val trimmed = notes.trim()
        vm.addExpense(
            Expense(
                title = title,
                price = value,
                dateMillis = dateMillis,
                categoryID = categoryID,
                type = type,
                notes = if (trimmed.isEmpty()) null else trimmed
            )
        )
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun saveChanges() {
        val value = price.replace(',', '.').toDoubleOrNull()
        if (existing != null && value != null) {
            val trimmed = notes.trim()
            vm.updateExpense(
                existing.copy(
                    title = title,
                    price = value,
                    dateMillis = dateMillis,
                    type = type,
                    categoryID = categoryID,
                    notes = if (trimmed.isEmpty()) null else trimmed
                )
            )
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onClose()
    }

    fun delete() {
        if (existing != null) vm.deleteExpense(existing.id)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onClose()
    }

    // After "Transaction Added!" is shown for one second, close (same as iOS).
    LaunchedEffect(showSuccess) {
        if (showSuccess) {
            kotlinx.coroutines.delay(1000)
            onClose()
        }
    }

    Scaffold(
        containerColor = p.grouped,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isEdit) "Edit Transaction" else "Add Transaction",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onClose) { Text("Cancel", color = p.blue, fontSize = 17.sp) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = p.grouped)
            )
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                TitledCard("Transaction Details", showDivider = true) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SegmentedControl(
                            options = TransactionType.values().map { it.displayName },
                            selectedIndex = TransactionType.values().indexOf(type),
                            onSelect = { type = TransactionType.values()[it] }
                        )
                        FormTextField(
                            label = "Title",
                            value = title,
                            onValueChange = { title = it },
                            placeholder = if (type == TransactionType.EXPENSE) "Expense title" else "Income title",
                            leadingIcon = if (isEdit) null else Icons.Filled.Edit
                        )
                        CurrencyFormField(
                            label = "Amount",
                            amount = price,
                            onAmountChange = { price = it },
                            currencySymbol = Fmt.symbol(vm.currency)
                        )
                    }
                }

                if (isEdit) {
                    DatePickerCard("Date", selectedDate) { onDatePicked(it) }
                    TitledCard("Category") {
                        CategoryGrid(categoryID, categories, { categoryID = it }, Modifier.padding(horizontal = 16.dp))
                    }
                } else {
                    TitledCard("Category") {
                        CategoryGrid(categoryID, categories, { categoryID = it }, Modifier.padding(horizontal = 16.dp))
                    }
                    DatePickerCard("Date", selectedDate) { onDatePicked(it) }
                }

                TitledCard(if (isEdit) "Notes (Optional)" else "Notes (Optional)") {
                    NotesField(notes) { notes = it }
                }

                if (isEdit) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 10.dp)) {
                        FilledActionButton(
                            text = "Save Changes",
                            color = p.blue.copy(alpha = 0.85f),
                            icon = Icons.Filled.CheckCircle,
                            onClick = { saveChanges() }
                        )
                        FilledActionButton(
                            text = "Delete Transaction",
                            color = p.red.copy(alpha = 0.85f),
                            icon = Icons.Filled.Delete,
                            onClick = { delete() }
                        )
                    }
                } else {
                    FilledActionButton(
                        text = "Save Transaction",
                        color = p.blue,
                        enabled = isFormValid(),
                        onClick = { saveNew() }
                    )
                }
            }

            if (showSuccess) SuccessOverlay()
        }
    }

    val msg = validationMessage
    if (msg != null) {
        AlertOk(title = msg, onDismiss = { validationMessage = null })
    }
}

@Composable
private fun SuccessOverlay() {
    val p = LocalPalette.current
    val scale by animateFloatAsState(1f, spring(), label = "successScale")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .scale(scale)
                .clip(RoundedCornerShape(20.dp))
                .background(p.background.copy(alpha = 0.9f))
                .padding(30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Icon(Icons.Filled.CheckCircle, null, tint = p.green, modifier = Modifier.size(80.dp))
            Text("Transaction Added!", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}
