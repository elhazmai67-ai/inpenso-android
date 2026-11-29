package com.inpenso.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tram
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

/** Maps the SF Symbol names used by the iOS app (and stored in categories) to Material icons. */
fun iconFor(name: String): ImageVector = when (name) {
    // categories
    "cart.fill" -> Icons.Filled.ShoppingCart
    "fork.knife" -> Icons.Filled.Restaurant
    "house.fill" -> Icons.Filled.Home
    "bag.fill" -> Icons.Filled.ShoppingBag
    "tv.fill" -> Icons.Filled.Tv
    "car.fill" -> Icons.Filled.DirectionsCar
    "bolt.fill" -> Icons.Filled.Bolt
    "repeat" -> Icons.Filled.Repeat
    "heart.fill" -> Icons.Filled.Favorite
    "book.fill" -> Icons.Filled.MenuBook
    "ellipsis" -> Icons.Filled.MoreHoriz
    // category editor icon choices
    "tag.fill" -> Icons.Filled.Label
    "briefcase.fill" -> Icons.Filled.Work
    "banknote.fill" -> Icons.Filled.Payments
    "creditcard.fill" -> Icons.Filled.CreditCard
    "gift.fill" -> Icons.Filled.CardGiftcard
    "tram.fill" -> Icons.Filled.Tram
    "airplane" -> Icons.Filled.Flight
    "cross.case.fill" -> Icons.Filled.MedicalServices
    "graduationcap.fill" -> Icons.Filled.School
    "gamecontroller.fill" -> Icons.Filled.SportsEsports
    "music.note" -> Icons.Filled.MusicNote
    "pawprint.fill" -> Icons.Filled.Pets
    "leaf.fill" -> Icons.Filled.Eco
    "hammer.fill" -> Icons.Filled.Hardware
    // insights / patterns / summary cards
    "exclamationmark.triangle" -> Icons.Filled.Warning
    "bell" -> Icons.Filled.Notifications
    "checkmark.circle" -> Icons.Filled.CheckCircle
    "arrow.up.right" -> Icons.Filled.TrendingUp
    "arrow.down.right" -> Icons.Filled.TrendingDown
    "chart.line.uptrend.xyaxis" -> Icons.Filled.TrendingUp
    "party.popper" -> Icons.Filled.Celebration
    "calendar.badge.plus" -> Icons.Filled.CalendarMonth
    "briefcase" -> Icons.Filled.Work
    "equal.circle" -> Icons.Filled.Equalizer
    "calendar.badge.exclamationmark" -> Icons.Filled.EventBusy
    "waveform.path.ecg" -> Icons.Filled.ShowChart
    "dollarsign.circle.fill" -> Icons.Filled.MonetizationOn
    "arrow.down.circle.fill" -> Icons.Filled.ArrowDownward
    "equal.circle.fill" -> Icons.Filled.AccountBalanceWallet
    "calendar.badge.clock" -> Icons.Filled.Schedule
    "chart.pie.fill" -> Icons.Filled.PieChart
    "calendar" -> Icons.Filled.CalendarToday
    else -> Icons.Filled.Label
}

/** Icons offered in the category editor (same 20 as iOS). */
val categoryEditorIcons: List<String> = listOf(
    "tag.fill", "briefcase.fill", "banknote.fill", "creditcard.fill",
    "gift.fill", "cart.fill", "fork.knife", "house.fill",
    "car.fill", "tram.fill", "airplane", "heart.fill",
    "cross.case.fill", "book.fill", "graduationcap.fill", "gamecontroller.fill",
    "music.note", "pawprint.fill", "leaf.fill", "hammer.fill"
)

/** Colors offered in the category editor (same 12 as iOS). */
val categoryEditorColors: List<String> = listOf(
    "#007AFF", "#34C759", "#FF9500", "#FF3B30",
    "#AF52DE", "#FF2D55", "#5856D6", "#00C7BE",
    "#30B0C7", "#FFCC00", "#8E8E93", "#A2845E"
)
