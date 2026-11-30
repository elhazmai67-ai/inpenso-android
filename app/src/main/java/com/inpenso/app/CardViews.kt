package com.inpenso.app

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun numberDisplay(number: String, revealed: Boolean): String {
    if (number.isEmpty()) return "•••• •••• •••• ••••"
    return if (revealed) groupCardNumber(number) else "**** **** **** " + number.takeLast(4)
}

/** Text that cross-fades between a hidden and a revealed value. */
@Composable
private fun Sensitive(
    revealed: Boolean,
    shown: String,
    hidden: String,
    fontSize: Int,
    fontWeight: FontWeight = FontWeight.Medium,
    modifier: Modifier = Modifier
) {
    Crossfade(targetState = revealed, animationSpec = tween(350), label = "sensitive", modifier = modifier) { r ->
        Text(
            text = if (r) shown else hidden,
            color = Color.White,
            fontSize = fontSize.sp,
            fontWeight = fontWeight,
            maxLines = 1
        )
    }
}

@Composable
fun BankMonogram(bank: BankStyle, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        Text(bank.monogram, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.5f).sp)
    }
}

@Composable
fun NetworkMark(network: CardNetwork) {
    when (network) {
        CardNetwork.VISA -> Text(
            "VISA", color = Color.White, fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.ExtraBold, fontSize = 20.sp
        )
        CardNetwork.RUPAY -> Text(
            "RuPay", color = Color.White, fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Bold, fontSize = 18.sp
        )
        CardNetwork.MASTERCARD -> Box(Modifier.width(38.dp).height(24.dp)) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEB001B))
            )
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF79E1B).copy(alpha = 0.9f))
            )
        }
    }
}

/**
 * Full card. When [revealed] is false the number (except last 4 digits), balance,
 * expiry and name are hidden.
 */
@Composable
fun BankCardFace(
    bank: BankStyle,
    holder: String,
    number: String,
    expiry: String,
    network: CardNetwork,
    balance: String?,
    revealed: Boolean,
    modifier: Modifier = Modifier,
    showNetwork: Boolean = true
) {
    val start by animateColorAsState(bank.start, tween(500), label = "bankStart")
    val end by animateColorAsState(bank.end, tween(500), label = "bankEnd")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(start, end)))
            .drawBehind {
                drawCircle(
                    Color.White.copy(alpha = 0.07f),
                    radius = size.minDimension * 0.65f,
                    center = Offset(size.width * 0.95f, size.height * 0.05f)
                )
                drawCircle(
                    Color.White.copy(alpha = 0.05f),
                    radius = size.minDimension * 0.45f,
                    center = Offset(size.width * 0.15f, size.height * 1.0f)
                )
            }
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BankMonogram(bank, 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(bank.shortName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Sensitive(revealed, numberDisplay(number, true), numberDisplay(number, false), 12)
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("Balance", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    Sensitive(
                        revealed,
                        balance ?: "—",
                        "••••••",
                        26,
                        FontWeight.Medium
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Exp. Date", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    Sensitive(revealed, expiry.ifBlank { "MM/YY" }, "••/••", 13)
                }
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("Name", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    Sensitive(revealed, holder.ifBlank { "YOUR NAME" }, "••••••••", 14)
                }
                if (showNetwork) NetworkMark(network)
            }
        }
    }
}

/** Only the top strip of a card (the cards "behind" the front card on Home). */
@Composable
fun PeekCard(bank: BankStyle, number: String, revealed: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(100.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.horizontalGradient(listOf(bank.start, bank.end)))
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            BankMonogram(bank, 22.dp)
            Spacer(Modifier.weight(1f))
            Sensitive(revealed, numberDisplay(number, true), numberDisplay(number, false), 11)
        }
    }
}

/** Black "Add Card" pill that sits in a notch at the bottom-right corner of the front card. */
@Composable
fun AddCardPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 30.dp))
            .background(p.background)
            .padding(top = 7.dp, start = 7.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (p.dark) Color(0xFF1C1C1E) else Color(0xFF0B0B0C))
                .clickable { onClick() }
                .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, null, tint = Color.Black, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("Add Card", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
