package com.inpenso.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Fade + slide-up entrance, used to stagger the sections of a screen. */
@Composable
fun Reveal(delayMs: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val a by animateFloatAsState(
        targetValue = if (go) 1f else 0f,
        animationSpec = tween(durationMillis = 500, delayMillis = delayMs),
        label = "reveal"
    )
    Box(
        modifier = modifier.graphicsLayer {
            alpha = a
            translationY = (1f - a) * 60f
        }
    ) {
        content()
    }
}

@Composable
fun RoundIconButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(p.card)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = p.text, modifier = Modifier.size(20.dp))
    }
}

/** Small pill showing whether the cards are locked. */
@Composable
fun LockChip(unlocked: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val bg by animateColorAsState(
        if (unlocked) p.green.copy(alpha = 0.18f) else p.card,
        tween(300),
        label = "lockBg"
    )
    val fg by animateColorAsState(if (unlocked) p.green else p.text, tween(300), label = "lockFg")
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            if (unlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
            null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Text(if (unlocked) "Unlocked" else "Locked", color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Centered "check" popup (used after saving). */
@Composable
fun SuccessPopup(text: String) {
    val p = LocalPalette.current
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val scale by animateFloatAsState(
        targetValue = if (go) 1f else 0.6f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "popup"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .scale(scale)
                .clip(RoundedCornerShape(24.dp))
                .background(p.card)
                .padding(30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Icon(Icons.Filled.CheckCircle, null, tint = p.green, modifier = Modifier.size(80.dp))
            Text(text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private data class NavItem(val label: String, val icon: ImageVector)

private val navItems = listOf(
    NavItem("Home", Icons.Filled.Home),
    NavItem("Cards", Icons.Filled.CreditCard),
    NavItem("Analytics", Icons.Filled.BarChart),
    NavItem("Transactions", Icons.AutoMirrored.Filled.List),
    NavItem("Settings", Icons.Filled.Person)
)

/** Floating black pill navigation (selected tab expands into a white pill with its label). */
@Composable
fun FloatingNavBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val pill = if (p.dark) Color(0xFF1C1C1E) else Color(0xFF0B0B0C)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(34.dp))
            .background(pill)
            .padding(6.dp)
            .animateContentSize(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        navItems.forEachIndexed { index, item ->
            val isSelected = selected == index
            val bg by animateColorAsState(
                if (isSelected) Color.White else Color.Transparent,
                tween(280),
                label = "navBg"
            )
            val tint by animateColorAsState(
                if (isSelected) Color.Black else Color.White.copy(alpha = 0.75f),
                tween(280),
                label = "navTint"
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(bg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(index) }
                    .padding(horizontal = if (isSelected) 14.dp else 10.dp, vertical = 10.dp)
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(item.icon, item.label, tint = tint, modifier = Modifier.size(22.dp))
                AnimatedVisibility(visible = isSelected) {
                    Row {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            item.label,
                            color = Color.Black,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
