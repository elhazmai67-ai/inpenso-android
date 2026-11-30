package com.inpenso.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.util.UUID

/**
 * Local storage. Same idea as the iOS StorageService (UserDefaults + JSON):
 * everything stays on the device.
 */
object Storage {
    private var prefs: SharedPreferences? = null
    private var cardPrefs: SharedPreferences? = null
    private var appContext: Context? = null

    private const val KEY_EXPENSES = "expenses"
    private const val KEY_BUDGETS = "budgets"
    private const val KEY_CATALOG = "categoryCatalogState"
    private const val KEY_CURRENCY = "selectedCurrency"
    private const val KEY_DEFAULT_CATEGORY = "defaultCategoryID"
    private const val KEY_THEME = "selectedTheme"

    // Swift's Date encodes as seconds since 2001-01-01 (reference date).
    private const val APPLE_REFERENCE_OFFSET_SECONDS = 978307200L

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            prefs = appContext!!.getSharedPreferences("inpenso_prefs", Context.MODE_PRIVATE)
            cardPrefs = appContext!!.getSharedPreferences("inpenso_cards", Context.MODE_PRIVATE)
        }
    }

    private fun p(): SharedPreferences = prefs ?: error("Storage.init() was not called")

    // region Expenses

    fun loadExpenses(): List<Expense> {
        return try {
            val arr = JSONArray(p().getString(KEY_EXPENSES, "[]") ?: "[]")
            val out = ArrayList<Expense>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Expense(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        title = o.optString("title", ""),
                        price = o.optDouble("price", 0.0),
                        dateMillis = o.optLong("date", System.currentTimeMillis()),
                        categoryID = o.optString("categoryID", BuiltInCategory.OTHERS.categoryID),
                        type = TransactionType.from(o.optString("type", "expense")),
                        notes = if (o.has("notes") && !o.isNull("notes")) o.getString("notes") else null
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveExpenses(expenses: List<Expense>) {
        val arr = JSONArray()
        for (e in expenses) {
            val o = JSONObject()
            o.put("id", e.id)
            o.put("title", e.title)
            o.put("price", e.price)
            o.put("date", e.dateMillis)
            o.put("categoryID", e.categoryID)
            o.put("type", e.type.raw)
            if (e.notes != null) o.put("notes", e.notes)
            arr.put(o)
        }
        p().edit().putString(KEY_EXPENSES, arr.toString()).apply()
        notifyWidget()
    }

    // endregion

    // region Budgets ("MM-yyyy" -> amount)

    fun loadBudgets(): Map<String, Double> {
        return try {
            val o = JSONObject(p().getString(KEY_BUDGETS, "{}") ?: "{}")
            val out = HashMap<String, Double>()
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out[k] = o.optDouble(k, 0.0)
            }
            out
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun saveBudgets(budgets: Map<String, Double>) {
        val o = JSONObject()
        for ((k, v) in budgets) o.put(k, v)
        p().edit().putString(KEY_BUDGETS, o.toString()).apply()
        notifyWidget()
    }

    // endregion

    // region Category catalog

    private fun categoryToJson(c: FinanceCategory): JSONObject {
        val o = JSONObject()
        o.put("id", c.id)
        o.put("name", c.name)
        o.put("iconName", c.iconName)
        o.put("colorHex", c.colorHex)
        o.put("isCustom", c.isCustom)
        return o
    }

    private fun categoryFromJson(o: JSONObject): FinanceCategory = FinanceCategory(
        id = o.getString("id"),
        name = o.getString("name"),
        iconName = o.optString("iconName", "tag.fill"),
        colorHex = o.optString("colorHex", "#007AFF"),
        isCustom = o.optBoolean("isCustom", false)
    )

    fun loadCatalog(): CategoryCatalogState? {
        val text = p().getString(KEY_CATALOG, null) ?: return null
        return try {
            val o = JSONObject(text)
            val ordered = ArrayList<String>()
            o.optJSONArray("orderedIDs")?.let { a ->
                for (i in 0 until a.length()) ordered.add(a.getString(i))
            }
            val customs = ArrayList<FinanceCategory>()
            o.optJSONArray("customCategories")?.let { a ->
                for (i in 0 until a.length()) customs.add(categoryFromJson(a.getJSONObject(i)))
            }
            val overrides = HashMap<String, FinanceCategory>()
            o.optJSONObject("builtInOverrides")?.let { ov ->
                val keys = ov.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    overrides[k] = categoryFromJson(ov.getJSONObject(k))
                }
            }
            val hidden = HashSet<String>()
            o.optJSONArray("hiddenIDs")?.let { a ->
                for (i in 0 until a.length()) hidden.add(a.getString(i))
            }
            CategoryCatalogState(ordered, customs, overrides, hidden)
        } catch (e: Exception) {
            null
        }
    }

    fun saveCatalog(state: CategoryCatalogState) {
        val o = JSONObject()
        o.put("orderedIDs", JSONArray(state.orderedIDs))
        val customs = JSONArray()
        state.customCategories.forEach { customs.put(categoryToJson(it)) }
        o.put("customCategories", customs)
        val ov = JSONObject()
        state.builtInOverrides.forEach { (k, v) -> ov.put(k, categoryToJson(v)) }
        o.put("builtInOverrides", ov)
        o.put("hiddenIDs", JSONArray(state.hiddenIDs.toList()))
        p().edit().putString(KEY_CATALOG, o.toString()).apply()
    }

    // endregion

    // region Settings

    fun loadCurrency(): String = p().getString(KEY_CURRENCY, "USD") ?: "USD"
    fun saveCurrency(code: String) { p().edit().putString(KEY_CURRENCY, code).apply(); notifyWidget() }

    fun loadDefaultCategoryID(): String =
        p().getString(KEY_DEFAULT_CATEGORY, BuiltInCategory.FOOD.categoryID) ?: BuiltInCategory.FOOD.categoryID

    fun saveDefaultCategoryID(id: String) { p().edit().putString(KEY_DEFAULT_CATEGORY, id).apply() }

    fun loadTheme(): AppTheme = AppTheme.from(p().getString(KEY_THEME, "system"))
    fun saveTheme(theme: AppTheme) { p().edit().putString(KEY_THEME, theme.raw).apply() }

    // endregion

    // region Export / Import (same JSON layout as the iOS app's export)

    fun exportJson(expenses: List<Expense>): String {
        val arr = JSONArray()
        for (e in expenses) {
            val o = JSONObject()
            o.put("id", e.id.uppercase())
            o.put("title", e.title)
            o.put("price", e.price)
            o.put("date", e.dateMillis / 1000.0 - APPLE_REFERENCE_OFFSET_SECONDS)
            val builtIn = BuiltInCategory.fromID(e.categoryID)
            o.put("category", builtIn?.raw ?: BuiltInCategory.OTHERS.raw)
            o.put("categoryID", e.categoryID)
            o.put("type", e.type.raw)
            if (e.notes != null) o.put("notes", e.notes)
            arr.put(o)
        }
        return arr.toString(2)
    }

    /** Returns null if the file is not a valid export. */
    fun parseImport(text: String): List<Expense>? {
        return try {
            val arr = JSONArray(text)
            val out = ArrayList<Expense>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (!o.has("title") || !o.has("price") || !o.has("date")) return null

                val millis: Long = when (val d = o.get("date")) {
                    is Number -> ((d.toDouble() + APPLE_REFERENCE_OFFSET_SECONDS) * 1000.0).toLong()
                    is String -> Instant.parse(d).toEpochMilli()
                    else -> return null
                }

                val legacyRaw = if (o.has("category") && !o.isNull("category")) o.getString("category") else null
                val categoryID = when {
                    o.has("categoryID") && !o.isNull("categoryID") && o.getString("categoryID").isNotEmpty() ->
                        o.getString("categoryID")
                    BuiltInCategory.fromRaw(legacyRaw) != null -> BuiltInCategory.fromRaw(legacyRaw)!!.categoryID
                    else -> BuiltInCategory.OTHERS.categoryID
                }

                out.add(
                    Expense(
                        id = if (o.has("id") && !o.isNull("id")) o.getString("id") else UUID.randomUUID().toString(),
                        title = o.getString("title"),
                        price = o.getDouble("price"),
                        dateMillis = millis,
                        categoryID = categoryID,
                        type = TransactionType.from(if (o.has("type")) o.optString("type") else "expense"),
                        notes = if (o.has("notes") && !o.isNull("notes")) o.getString("notes") else null
                    )
                )
            }
            out
        } catch (e: Exception) {
            null
        }
    }

    // endregion

    // region Cards (encrypted) + profile name

    private const val KEY_CARDS = "cards_v1"
    private const val KEY_USER_NAME = "userName"

    fun loadCards(): List<BankCard> {
        val encrypted = cardPrefs?.getString(KEY_CARDS, null) ?: return emptyList()
        val json = CardCrypto.decrypt(encrypted) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            val out = ArrayList<BankCard>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    BankCard(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        bankId = o.optString("bankId", "other"),
                        holder = o.optString("holder", ""),
                        number = o.optString("number", ""),
                        expiry = o.optString("expiry", ""),
                        network = o.optString("network", "visa"),
                        balance = if (o.has("balance") && !o.isNull("balance")) o.getDouble("balance") else null,
                        addedMillis = o.optLong("added", System.currentTimeMillis())
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Returns false if the card list could not be stored securely. */
    fun saveCards(cards: List<BankCard>): Boolean {
        return try {
            val arr = JSONArray()
            for (c in cards) {
                val o = JSONObject()
                o.put("id", c.id)
                o.put("bankId", c.bankId)
                o.put("holder", c.holder)
                o.put("number", c.number)
                o.put("expiry", c.expiry)
                o.put("network", c.network)
                if (c.balance != null) o.put("balance", c.balance)
                o.put("added", c.addedMillis)
                arr.put(o)
            }
            val encrypted = CardCrypto.encrypt(arr.toString())
            cardPrefs?.edit()?.putString(KEY_CARDS, encrypted)?.apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun loadUserName(): String = p().getString(KEY_USER_NAME, "") ?: ""
    fun saveUserName(name: String) { p().edit().putString(KEY_USER_NAME, name).apply() }

    // endregion

    private fun notifyWidget() {
        val c = appContext ?: return
        try {
            InpensoWidget.refreshAll(c)
        } catch (e: Exception) {
            // ignore: widget is optional
        }
    }
}
