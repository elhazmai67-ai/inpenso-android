package com.inpenso.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {

    var expenses by mutableStateOf<List<Expense>>(emptyList())
        private set
    var budgets by mutableStateOf<Map<String, Double>>(emptyMap())
        private set
    var catalog by mutableStateOf(Catalog.initial())
        private set
    var currency by mutableStateOf("USD")
        private set
    var theme by mutableStateOf(AppTheme.SYSTEM)
        private set
    var defaultCategoryID by mutableStateOf(BuiltInCategory.FOOD.categoryID)
        private set

    var cards by mutableStateOf<List<BankCard>>(emptyList())
        private set
    var cardsUnlocked by mutableStateOf(false)
        private set
    var userName by mutableStateOf("")
        private set

    // The month shown on Home + Analytics (shared, like the iOS AnalyticsViewModel)
    var selectedMonth by mutableIntStateOf(LocalDate.now().monthValue)
        private set
    var selectedYear by mutableIntStateOf(LocalDate.now().year)
        private set

    init {
        Storage.init(app)
        expenses = Storage.loadExpenses()
        budgets = Storage.loadBudgets()
        currency = Storage.loadCurrency()
        theme = Storage.loadTheme()
        defaultCategoryID = Storage.loadDefaultCategoryID()
        cards = Storage.loadCards()
        userName = Storage.loadUserName()

        val saved = Storage.loadCatalog()
        if (saved != null) {
            catalog = Catalog.normalized(saved)
        } else {
            catalog = Catalog.initial()
            Storage.saveCatalog(catalog)
        }
        normalizeDefaultCategory()
    }

    // region Transactions

    fun addExpense(e: Expense) {
        expenses = expenses + e
        Storage.saveExpenses(expenses)
    }

    fun updateExpense(e: Expense) {
        expenses = expenses.map { if (it.id == e.id) e else it }
        Storage.saveExpenses(expenses)
    }

    fun deleteExpense(id: String): Expense? {
        val found = expenses.firstOrNull { it.id == id } ?: return null
        expenses = expenses.filter { it.id != id }
        Storage.saveExpenses(expenses)
        return found
    }

    fun restoreExpense(e: Expense) {
        if (expenses.any { it.id == e.id }) return
        expenses = expenses + e
        Storage.saveExpenses(expenses)
    }

    fun exportJson(): String = Storage.exportJson(expenses)

    /** Same behaviour as iOS: an import replaces all existing transactions. */
    fun importFromJson(text: String): Boolean {
        val parsed = Storage.parseImport(text) ?: return false
        expenses = parsed
        Storage.saveExpenses(expenses)
        return true
    }

    fun resetAllData() {
        expenses = emptyList()
        budgets = emptyMap()
        Storage.saveExpenses(expenses)
        Storage.saveBudgets(budgets)
    }

    // endregion

    // region Budget / month

    fun changeMonthYear(month: Int, year: Int) {
        selectedMonth = month
        selectedYear = year
    }

    fun saveBudget(month: Int, year: Int, amount: Double) {
        budgets = budgets + (Fmt.budgetKey(month, year) to amount)
        Storage.saveBudgets(budgets)
    }

    // endregion

    // region Settings

    fun changeCurrency(code: String) {
        currency = code
        Storage.saveCurrency(code)
    }

    fun changeTheme(t: AppTheme) {
        theme = t
        Storage.saveTheme(t)
    }

    fun changeDefaultCategory(id: String) {
        defaultCategoryID = id
        Storage.saveDefaultCategoryID(id)
    }

    fun normalizeDefaultCategory() {
        val preferred = catalog.preferredID(defaultCategoryID)
        if (preferred != defaultCategoryID) changeDefaultCategory(preferred)
    }

    // endregion

    // region Cards + profile

    /** Returns false if the card could not be stored securely. */
    fun addCard(card: BankCard): Boolean {
        val updated = cards + card
        if (!Storage.saveCards(updated)) return false
        cards = updated
        return true
    }

    fun deleteCard(id: String) {
        val updated = cards.filter { it.id != id }
        Storage.saveCards(updated)
        cards = updated
    }

    fun unlockCards() {
        cardsUnlocked = true
    }

    fun lockCards() {
        cardsUnlocked = false
    }

    fun changeUserName(name: String) {
        userName = name
        Storage.saveUserName(name)
    }

    // endregion

    // region Categories

    private fun commit(state: CategoryCatalogState) {
        catalog = state
        Storage.saveCatalog(state)
        normalizeDefaultCategory()
    }

    fun addCategory(name: String, iconName: String, colorHex: String) =
        commit(catalog.withAdded(name, iconName, colorHex))

    fun updateCategory(c: FinanceCategory) = commit(catalog.withUpdated(c))
    fun hideCategory(c: FinanceCategory) = commit(catalog.withHidden(c))
    fun restoreCategory(c: FinanceCategory) = commit(catalog.withRestored(c))
    fun moveCategory(sourceID: String, destinationID: String) =
        commit(catalog.withMoved(sourceID, destinationID))

    fun resetBuiltInOverride(id: String) = commit(catalog.withoutOverride(id))

    // endregion
}
