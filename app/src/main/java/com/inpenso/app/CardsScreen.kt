@file:OptIn(ExperimentalFoundationApi::class)

package com.inpenso.app

import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.absoluteValue

@Composable
fun CardsScreen(vm: AppViewModel, onAddCard: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val unlocked = vm.cardsUnlocked
    var noLockDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        LargeTitle("My Cards") {
            LockChip(unlocked) {
                if (unlocked) {
                    vm.lockCards()
                } else {
                    requestUnlock(context, vm, onNoLock = { noLockDialog = true })
                }
            }
            Spacer(Modifier.width(8.dp))
            RoundIconButton(Icons.Filled.Add, "Add card", onAddCard)
        }

        if (vm.cards.isEmpty()) {
            EmptyCards(onAddCard)
        } else {
            CardsContent(vm, onNoLock = { noLockDialog = true })
        }
    }

    if (noLockDialog) {
        AlertOk(
            title = "Screen lock required",
            message = "Set a PIN, pattern or fingerprint in your phone settings to view card details.",
            onDismiss = { noLockDialog = false }
        )
    }
}

@Composable
private fun EmptyCards(onAddCard: () -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(p.card),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.CreditCard, null, tint = p.secondary, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text("No cards yet", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Add your bank cards and keep them locked behind your fingerprint or PIN.",
            color = p.secondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        FilledActionButton(
            text = "Add Card",
            color = p.blue,
            icon = Icons.Filled.Add,
            onClick = onAddCard
        )
    }
}

@Composable
private fun CardsContent(vm: AppViewModel, onNoLock: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val unlocked = vm.cardsUnlocked

    val pager = rememberPagerState { vm.cards.size }
    val page = pager.currentPage.coerceIn(0, (vm.cards.size - 1).coerceAtLeast(0))
    val card = vm.cards[page]
    val bank = bankStyleFor(card.bankId)
    val network = CardNetwork.from(card.network)
    var deleteTarget by remember { mutableStateOf<BankCard?>(null) }
    val copyButton: @Composable () -> Unit = {
        Icon(
            Icons.Filled.ContentCopy,
            "Copy card number",
            tint = p.blue,
            modifier = Modifier
                .size(20.dp)
                .clickable {
                    clipboard.setText(AnnotatedString(card.number))
                    Toast.makeText(context, "Card number copied", Toast.LENGTH_SHORT).show()
                }
        )
    }
    val copyIcon: (@Composable () -> Unit)? = if (unlocked) copyButton else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Reveal(0) {
            HorizontalPager(
                state = pager,
                contentPadding = PaddingValues(horizontal = 28.dp),
                pageSpacing = 12.dp
            ) { i ->
                val c = vm.cards[i]
                val distance = ((pager.currentPage - i) + pager.currentPageOffsetFraction).absoluteValue
                    .coerceIn(0f, 1f)
                BankCardFace(
                    bank = bankStyleFor(c.bankId),
                    holder = c.holder,
                    number = c.number,
                    expiry = c.expiry,
                    network = CardNetwork.from(c.network),
                    balance = c.balance?.let { Fmt.money(it, vm.currency) },
                    revealed = unlocked,
                    modifier = Modifier.graphicsLayer {
                        val s = 1f - 0.1f * distance
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.45f * distance
                    }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // page dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in vm.cards.indices) {
                val w by animateDpAsState(if (i == page) 24.dp else 7.dp, tween(300), label = "dot")
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .height(7.dp)
                        .width(w)
                        .clip(CircleShape)
                        .background(if (i == page) p.text else p.secondary.copy(alpha = 0.35f))
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Reveal(120, Modifier.padding(horizontal = 18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(p.card)
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Text("Card details", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))

                DetailRow("Bank", bank.name, bank.name, true)
                HorizontalDivider(color = p.separator)
                DetailRow(
                    "Card number",
                    card.groupedNumber,
                    "**** **** **** " + card.last4,
                    unlocked,
                    trailing = copyIcon
                )
                HorizontalDivider(color = p.separator)
                DetailRow("Expiry", card.expiry, "••/••", unlocked)
                HorizontalDivider(color = p.separator)
                DetailRow("Card holder", card.holder, "••••••••", unlocked)
                HorizontalDivider(color = p.separator)
                DetailRow("Network", network.label, network.label, true)
                HorizontalDivider(color = p.separator)
                DetailRow(
                    "Balance",
                    card.balance?.let { Fmt.money(it, vm.currency) } ?: "—",
                    "••••••",
                    unlocked
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (unlocked) {
                FilledActionButton(
                    text = "Lock now",
                    color = p.text.copy(alpha = 0.9f),
                    icon = Icons.Filled.Lock,
                    onClick = { vm.lockCards() }
                )
            } else {
                FilledActionButton(
                    text = "Unlock to view details",
                    color = p.blue,
                    icon = Icons.Filled.Fingerprint,
                    onClick = { requestUnlock(context, vm, onNoLock = onNoLock) }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.red.copy(alpha = 0.12f))
                    .clickable {
                        requestUnlock(context, vm, onNoLock = onNoLock, after = { deleteTarget = card })
                    }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Delete, null, tint = p.red, modifier = Modifier.size(18.dp))
                    Text("Delete card", color = p.red, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Lock, null, tint = p.secondary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Encrypted on this phone. CVV and PIN are never saved. Auto-locks in 60 seconds.",
                    color = p.secondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(120.dp))
    }

    val target = deleteTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete this card?") },
            text = { Text("${bankStyleFor(target.bankId).shortName} •••• ${target.last4} will be removed from this phone.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteCard(target.id)
                    deleteTarget = null
                }) { Text("Delete", color = p.red) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    shown: String,
    hidden: String,
    revealed: Boolean,
    trailing: (@Composable () -> Unit)? = null
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = p.secondary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Crossfade(targetState = revealed, animationSpec = tween(300), label = "detail") { r ->
            Text(
                text = if (r) shown else hidden,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}
