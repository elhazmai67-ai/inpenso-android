package com.inpenso.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.delay

const val ACTION_ADD_TRANSACTION = "com.inpenso.app.ADD_TRANSACTION"

class MainActivity : FragmentActivity() {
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

    override fun onStop() {
        super.onStop()
        // cards are always locked again when the app leaves the screen
        vm.lockCards()
    }
}

sealed interface Overlay {
    data class Add(val income: Boolean = false) : Overlay
    data class Edit(val id: String) : Overlay
    data object Categories : Overlay
    data class CategoryEditor(val id: String?) : Overlay
    data object AddCard : Overlay
}

private const val TAB_HOME = 0
private const val TAB_CARDS = 1
private const val TAB_ANALYTICS = 2
private const val TAB_TRANSACTIONS = 3
private const val TAB_SETTINGS = 4

@Composable
fun InpensoApp(
    vm: AppViewModel,
    launchAction: String?,
    onActionConsumed: () -> Unit
) {
    val p = LocalPalette.current
    var tab by rememberSaveable { mutableIntStateOf(TAB_HOME) }
    var analyticsStart by remember { mutableIntStateOf(0) }
    val overlays = remember { mutableStateListOf<Overlay>() }
    val snackbar = remember { SnackbarHostState() }

    // "Add Transaction" app shortcut / widget action
    LaunchedEffect(launchAction) {
        if (launchAction == ACTION_ADD_TRANSACTION) {
            overlays.clear()
            overlays.add(Overlay.Add())
            onActionConsumed()
        }
    }

    // Cards re-lock by themselves after 60 seconds
    LaunchedEffect(vm.cardsUnlocked) {
        if (vm.cardsUnlocked) {
            delay(60_000)
            vm.lockCards()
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

    val top = overlays.lastOrNull()
    var lastTop by remember { mutableStateOf<Overlay?>(null) }
    LaunchedEffect(top) {
        if (top != null) lastTop = top
    }
    val displayed = top ?: lastTop

    // No screenshots / recent-apps preview while card info can be on screen
    SecureWindow(vm.cardsUnlocked || tab == TAB_CARDS || top is Overlay.AddCard)

    BackHandler(enabled = overlays.isNotEmpty()) {
        overlays.removeAt(overlays.lastIndex)
    }
    BackHandler(enabled = overlays.isEmpty() && tab != TAB_HOME) {
        tab = TAB_HOME
    }

    fun closeOverlay() {
        if (overlays.isNotEmpty()) overlays.removeAt(overlays.lastIndex)
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = p.background,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = 84.dp)) }
        ) { inner ->
            Box(Modifier.fillMaxSize().padding(inner)) {
                Crossfade(targetState = tab, animationSpec = tween(250), label = "tabs") { t ->
                    when (t) {
                        TAB_HOME -> HomeScreen(
                            vm = vm,
                            analytics = analytics,
                            onAddExpense = { overlays.add(Overlay.Add()) },
                            onAddIncome = { overlays.add(Overlay.Add(income = true)) },
                            onEdit = { overlays.add(Overlay.Edit(it)) },
                            onViewAll = { tab = TAB_TRANSACTIONS },
                            onOpenCards = { tab = TAB_CARDS },
                            onAddCard = { overlays.add(Overlay.AddCard) },
                            onOpenBudget = {
                                analyticsStart = 3
                                tab = TAB_ANALYTICS
                            },
                            onOpenAnalytics = {
                                analyticsStart = 0
                                tab = TAB_ANALYTICS
                            },
                            onOpenSettings = { tab = TAB_SETTINGS }
                        )
                        TAB_CARDS -> CardsScreen(
                            vm = vm,
                            onAddCard = { overlays.add(Overlay.AddCard) }
                        )
                        TAB_ANALYTICS -> AnalyticsScreen(vm, analytics, startTab = analyticsStart)
                        TAB_TRANSACTIONS -> TransactionsScreen(
                            vm = vm,
                            snackbar = snackbar,
                            onAdd = { overlays.add(Overlay.Add()) },
                            onEdit = { overlays.add(Overlay.Edit(it)) }
                        )
                        else -> SettingsScreen(
                            vm = vm,
                            onManageCategories = { overlays.add(Overlay.Categories) }
                        )
                    }
                }
            }
        }

        FloatingNavBar(
            selected = tab,
            onSelect = { index ->
                if (index == TAB_ANALYTICS && tab != TAB_ANALYTICS) analyticsStart = 0
                tab = index
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        )

        // Full-screen "sheets" on top of the tabs, with a smooth slide + fade
        AnimatedVisibility(
            visible = top != null,
            enter = fadeIn(tween(220)) + slideInVertically(tween(320)) { it / 8 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(260)) { it / 8 }
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = p.grouped) {
                when (displayed) {
                    null -> Unit
                    is Overlay.Add -> TransactionFormScreen(
                        vm = vm,
                        existing = null,
                        onClose = { closeOverlay() },
                        startAsIncome = displayed.income
                    )
                    is Overlay.Edit -> {
                        val e = vm.expenses.firstOrNull { it.id == displayed.id }
                        if (e != null) {
                            androidx.compose.runtime.key(e.id) {
                                TransactionFormScreen(
                                    vm = vm,
                                    existing = e,
                                    onClose = { closeOverlay() }
                                )
                            }
                        }
                    }
                    is Overlay.Categories -> CategoryManagementScreen(
                        vm = vm,
                        onBack = { closeOverlay() },
                        onEdit = { overlays.add(Overlay.CategoryEditor(it)) }
                    )
                    is Overlay.CategoryEditor -> CategoryEditorScreen(
                        vm = vm,
                        categoryID = displayed.id,
                        onClose = { closeOverlay() }
                    )
                    is Overlay.AddCard -> AddCardScreen(
                        vm = vm,
                        onClose = { closeOverlay() }
                    )
                }
            }
        }
    }
}
