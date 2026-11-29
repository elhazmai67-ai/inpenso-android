package com.inpenso.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

const val ACTION_ADD_TRANSACTION = "com.inpenso.app.ADD_TRANSACTION"

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private var launchAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        launchAction = intent?.action
        setContent {
            InpensoTheme(vm.theme) {
                InpensoApp(
                    vm = vm,
                    launchAction = launchAction,
                    onActionConsumed = { launchAction = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchAction = intent.action
    }
}

sealed interface Overlay {
    data object Add : Overlay
    data class Edit(val id: String) : Overlay
    data object Categories : Overlay
    data class CategoryEditor(val id: String?) : Overlay
}

@Composable
fun InpensoApp(
    vm: AppViewModel,
    launchAction: String?,
    onActionConsumed: () -> Unit
) {
    val p = LocalPalette.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val overlays = remember { mutableStateListOf<Overlay>() }
    val snackbar = remember { SnackbarHostState() }

    // "Add Transaction" app shortcut / widget action
    LaunchedEffect(launchAction) {
        if (launchAction == ACTION_ADD_TRANSACTION) {
            overlays.clear()
            overlays.add(Overlay.Add)
            onActionConsumed()
        }
    }

    // Shared analytics for Home + Analytics (selected month lives in the ViewModel)
    val analytics = remember(
        vm.expenses, vm.budgets, vm.selectedMonth, vm.selectedYear, vm.catalog, vm.currency
    ) {
        computeAnalytics(
            expenses = vm.expenses,
            budgets = vm.budgets,
            month = vm.selectedMonth,
            year = vm.selectedYear,
            currencyCode = vm.currency,
            categoryName = { id -> vm.catalog.category(id).displayName }
        )
    }

    BackHandler(enabled = overlays.isNotEmpty()) {
        overlays.removeAt(overlays.lastIndex)
    }
    BackHandler(enabled = overlays.isEmpty() && tab != 0) {
        tab = 0
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = p.background,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar(containerColor = p.card) {
                    val items = listOf(
                        Triple("Home", Icons.Filled.Home, 0),
                        Triple("Analytics", Icons.Filled.PieChart, 1),
                        Triple("Transactions", Icons.AutoMirrored.Filled.List, 2),
                        Triple("Settings", Icons.Filled.Settings, 3)
                    )
                    items.forEach { (label, icon, index) ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = p.blue,
                                selectedTextColor = p.blue,
                                unselectedIconColor = p.secondary,
                                unselectedTextColor = p.secondary,
                                indicatorColor = p.blue.copy(alpha = 0.15f)
                            )
                        )
                    }
                }
            }
        ) { inner ->
            Box(Modifier.fillMaxSize().padding(inner)) {
                when (tab) {
                    0 -> HomeScreen(
                        vm = vm,
                        analytics = analytics,
                        onAdd = { overlays.add(Overlay.Add) },
                        onEdit = { overlays.add(Overlay.Edit(it)) },
                        onViewAll = { tab = 2 }
                    )
                    1 -> AnalyticsScreen(vm, analytics)
                    2 -> TransactionsScreen(
                        vm = vm,
                        snackbar = snackbar,
                        onAdd = { overlays.add(Overlay.Add) },
                        onEdit = { overlays.add(Overlay.Edit(it)) }
                    )
                    else -> SettingsScreen(
                        vm = vm,
                        onManageCategories = { overlays.add(Overlay.Categories) }
                    )
                }
            }
        }

        // Full-screen "sheets" on top of the tabs
        val top = overlays.lastOrNull()
        if (top != null) {
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxSize(),
                color = p.grouped
            ) {
                when (top) {
                    is Overlay.Add -> TransactionFormScreen(
                        vm = vm,
                        existing = null,
                        onClose = { overlays.removeAt(overlays.lastIndex) }
                    )
                    is Overlay.Edit -> {
                        val e = vm.expenses.firstOrNull { it.id == top.id }
                        if (e == null) {
                            LaunchedEffect(top) { overlays.remove(top) }
                        } else {
                            androidx.compose.runtime.key(e.id) {
                                TransactionFormScreen(
                                    vm = vm,
                                    existing = e,
                                    onClose = { overlays.removeAt(overlays.lastIndex) }
                                )
                            }
                        }
                    }
                    is Overlay.Categories -> CategoryManagementScreen(
                        vm = vm,
                        onBack = { overlays.removeAt(overlays.lastIndex) },
                        onEdit = { overlays.add(Overlay.CategoryEditor(it)) }
                    )
                    is Overlay.CategoryEditor -> CategoryEditorScreen(
                        vm = vm,
                        categoryID = top.id,
                        onClose = { overlays.removeAt(overlays.lastIndex) }
                    )
                }
            }
        }
    }
}
