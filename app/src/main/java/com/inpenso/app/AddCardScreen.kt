@file:OptIn(ExperimentalMaterial3Api::class)

package com.inpenso.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

private fun expiryDisplay(digits: String): String =
    if (digits.length > 2) digits.take(2) + "/" + digits.drop(2) else digits

private fun expiryError(digits: String): String? {
    if (digits.length != 4) return "Enter a valid expiry date (MM/YY)."
    val month = digits.take(2).toIntOrNull() ?: return "Enter a valid expiry date (MM/YY)."
    val year = 2000 + (digits.drop(2).toIntOrNull() ?: return "Enter a valid expiry date (MM/YY).")
    if (month !in 1..12) return "Enter a valid expiry date (MM/YY)."
    val now = LocalDate.now()
    if (year < now.year || (year == now.year && month < now.monthValue)) return "This card has expired."
    return null
}

@Composable
fun AddCardScreen(vm: AppViewModel, onClose: () -> Unit) {
    val p = LocalPalette.current
    val haptic = LocalHapticFeedback.current

    var bankId by remember { mutableStateOf(bankStyles.first().id) }
    var network by remember { mutableStateOf(CardNetwork.VISA) }
    var holder by remember { mutableStateOf("") }
    var digits by remember { mutableStateOf("") }
    var expDigits by remember { mutableStateOf("") }
    var balanceText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf(false) }

    val bank = bankStyleFor(bankId)

    fun fail(msg: String) {
        message = msg
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun save() {
        if (holder.isBlank()) { fail("Enter the card holder name."); return }
        if (digits.length < 15) { fail("Enter a valid card number (15 or 16 digits)."); return }
        val err = expiryError(expDigits)
        if (err != null) { fail(err); return }

        val stored = vm.addCard(
            BankCard(
                bankId = bankId,
                holder = holder.trim().uppercase(),
                number = digits,
                expiry = expiryDisplay(expDigits),
                network = network.raw,
                balance = balanceText.toDoubleOrNull()
            )
        )
        if (stored) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            success = true
        } else {
            fail("Couldn't store the card securely on this phone.")
        }
    }

    LaunchedEffect(success) {
        if (success) {
            kotlinx.coroutines.delay(900)
            onClose()
        }
    }

    Scaffold(
        containerColor = p.grouped,
        topBar = {
            TopAppBar(
                title = { Text("Add Card", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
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
                    .padding(horizontal = 18.dp)
                    .padding(top = 6.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // live preview
                BankCardFace(
                    bank = bank,
                    holder = holder.uppercase(),
                    number = digits,
                    expiry = expiryDisplay(expDigits),
                    network = network,
                    balance = balanceText.toDoubleOrNull()?.let { Fmt.money(it, vm.currency) },
                    revealed = true
                )

                // bank picker
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose bank", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        bankStyles.forEach { b ->
                            BankChoice(b, selected = b.id == bankId) { bankId = b.id }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Card network", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    SegmentedControl(
                        options = CardNetwork.values().map { it.label },
                        selectedIndex = CardNetwork.values().indexOf(network),
                        onSelect = { network = CardNetwork.values()[it] }
                    )
                }

                TitledCard("Card details") {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        FormTextField(
                            label = "Card holder name",
                            value = holder,
                            onValueChange = { holder = it },
                            placeholder = "Name on card",
                            leadingIcon = Icons.Filled.Person
                        )
                        FormTextField(
                            label = "Card number",
                            value = groupCardNumber(digits),
                            onValueChange = { raw -> digits = raw.filter { it.isDigit() }.take(16) },
                            placeholder = "0000 0000 0000 0000",
                            leadingIcon = Icons.Filled.CreditCard,
                            keyboardType = KeyboardType.Number
                        )
                        FormTextField(
                            label = "Expiry date",
                            value = expiryDisplay(expDigits),
                            onValueChange = { raw -> expDigits = raw.filter { it.isDigit() }.take(4) },
                            placeholder = "MM/YY",
                            keyboardType = KeyboardType.Number
                        )
                        CurrencyFormField(
                            label = "Balance (optional)",
                            amount = balanceText,
                            onAmountChange = { balanceText = it },
                            currencySymbol = Fmt.symbol(vm.currency)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Lock, null, tint = p.secondary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Stored encrypted on this phone and hidden until you unlock. CVV and PIN are never saved.",
                        color = p.secondary,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }

                FilledActionButton(
                    text = "Save Card",
                    color = p.blue,
                    enabled = holder.isNotBlank() && digits.length >= 15 && expDigits.length == 4,
                    onClick = { save() }
                )
            }

            if (success) SuccessPopup("Card Added!")
        }
    }

    val msg = message
    if (msg != null) AlertOk(title = msg, onDismiss = { message = null })
}

@Composable
private fun BankChoice(bank: BankStyle, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val scale by animateFloatAsState(if (selected) 1.06f else 1f, tween(250), label = "bankScale")
    Column(
        modifier = Modifier
            .width(86.dp)
            .scale(scale)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(78.dp)
                .height(50.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(bank.start, bank.end)))
                .then(
                    if (selected) Modifier.border(2.5.dp, p.text, RoundedCornerShape(12.dp)) else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            BankMonogram(bank, 26.dp)
        }
        Text(
            bank.shortName,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) p.text else p.secondary,
            maxLines = 1
        )
    }
}
