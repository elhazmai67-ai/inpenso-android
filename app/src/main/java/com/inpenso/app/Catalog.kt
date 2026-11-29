package com.inpenso.app

import androidx.compose.ui.graphics.Color

data class FinanceCategory(
    val id: String,
    val name: String,
    val iconName: String,
    val colorHex: String,
    val isCustom: Boolean
) {
    val displayName: String get() = name
    val color: Color get() = parseHexColor(colorHex)
}

data class CategoryCatalogState(
    val orderedIDs: List<String> = emptyList(),
    val customCategories: List<FinanceCategory> = emptyList(),
    val builtInOverrides: Map<String, FinanceCategory> = emptyMap(),
    val hiddenIDs: Set<String> = emptySet()
)

object Catalog {
    val builtInCategories: List<FinanceCategory> = BuiltInCategory.values().map {
        FinanceCategory(it.categoryID, it.displayName, it.iconName, it.colorHex, false)
    }
    val builtInIDs: Set<String> = builtInCategories.map { it.id }.toSet()
    val fallback: FinanceCategory =
        builtInCategories.first { it.id == BuiltInCategory.OTHERS.categoryID }

    fun initial(): CategoryCatalogState = normalized(CategoryCatalogState())

    fun normalized(state: CategoryCatalogState): CategoryCatalogState {
        val seenCustom = HashSet<String>()
        val customs = ArrayList<FinanceCategory>()
        for (c in state.customCategories) {
            if (c.id in builtInIDs) continue
            if (!seenCustom.add(c.id)) continue
            customs.add(c.copy(isCustom = true))
        }

        val overrides = HashMap<String, FinanceCategory>()
        for ((key, value) in state.builtInOverrides) {
            if (key in builtInIDs) overrides[key] = value.copy(id = key, isCustom = false)
        }

        val known = builtInCategories.map { it.id } + customs.map { it.id }
        val knownSet = known.toSet()
        val ordered = ArrayList<String>()
        val seenOrdered = HashSet<String>()
        for (id in state.orderedIDs) {
            if (id in knownSet && seenOrdered.add(id)) ordered.add(id)
        }
        for (id in known) {
            if (seenOrdered.add(id)) ordered.add(id)
        }

        return CategoryCatalogState(
            orderedIDs = ordered,
            customCategories = customs,
            builtInOverrides = overrides,
            hiddenIDs = state.hiddenIDs.filter { it in knownSet }.toSet()
        )
    }
}

private fun CategoryCatalogState.byID(): Map<String, FinanceCategory> {
    val builtIns = Catalog.builtInCategories.map { builtInOverrides[it.id] ?: it }
    return (builtIns + customCategories).associateBy { it.id }
}

fun CategoryCatalogState.category(id: String): FinanceCategory = byID()[id] ?: Catalog.fallback

fun CategoryCatalogState.ordered(includeHidden: Boolean): List<FinanceCategory> {
    val map = byID()
    return orderedIDs.mapNotNull { id ->
        if (!includeHidden && id in hiddenIDs) null else map[id]
    }
}

fun CategoryCatalogState.visible(): List<FinanceCategory> = ordered(false)

fun CategoryCatalogState.hidden(): List<FinanceCategory> =
    ordered(true).filter { it.id in hiddenIDs }

fun CategoryCatalogState.isHidden(id: String): Boolean = id in hiddenIDs

fun CategoryCatalogState.hasOverride(id: String): Boolean = builtInOverrides.containsKey(id)

fun CategoryCatalogState.forPicker(including: String?): List<FinanceCategory> {
    val list = visible().toMutableList()
    if (!including.isNullOrEmpty() && list.none { it.id == including }) {
        val extra = byID()[including]
        if (extra != null) list.add(extra)
    }
    return list
}

fun CategoryCatalogState.orderedIDsFor(ids: Set<String>): List<String> {
    val ordered = orderedIDs.filter { it in ids }
    val known = ordered.toSet()
    val unordered = ids.filter { it !in known }.sortedBy { category(it).displayName.lowercase() }
    return ordered + unordered
}

fun CategoryCatalogState.forFilter(used: Set<String>): List<FinanceCategory> {
    val vis = visible()
    val visibleIDs = vis.map { it.id }.toSet()
    val extraIDs = used.filter { it !in visibleIDs }.toSet()
    val map = byID()
    val extras = orderedIDsFor(extraIDs).mapNotNull { map[it] }
    return vis + extras
}

fun CategoryCatalogState.preferredID(id: String?): String {
    if (id != null && id !in hiddenIDs && byID().containsKey(id)) return id
    return visible().firstOrNull()?.id ?: Catalog.fallback.id
}

fun CategoryCatalogState.withAdded(name: String, iconName: String, colorHex: String): CategoryCatalogState {
    val c = FinanceCategory(
        id = "custom-" + java.util.UUID.randomUUID().toString(),
        name = name.trim(),
        iconName = iconName,
        colorHex = colorHex,
        isCustom = true
    )
    return Catalog.normalized(
        copy(customCategories = customCategories + c, orderedIDs = orderedIDs + c.id)
    )
}

fun CategoryCatalogState.withUpdated(category: FinanceCategory): CategoryCatalogState {
    return if (category.isCustom) {
        val index = customCategories.indexOfFirst { it.id == category.id }
        if (index < 0) return this
        val list = customCategories.toMutableList()
        list[index] = category.copy(isCustom = true)
        Catalog.normalized(copy(customCategories = list))
    } else if (category.id in Catalog.builtInIDs) {
        Catalog.normalized(
            copy(builtInOverrides = builtInOverrides + (category.id to category.copy(isCustom = false)))
        )
    } else {
        this
    }
}

fun CategoryCatalogState.withHidden(category: FinanceCategory): CategoryCatalogState {
    if (!byID().containsKey(category.id)) return this
    if (category.id in hiddenIDs) return this
    if (visible().size <= 1) return this
    return Catalog.normalized(copy(hiddenIDs = hiddenIDs + category.id))
}

fun CategoryCatalogState.withRestored(category: FinanceCategory): CategoryCatalogState {
    if (!byID().containsKey(category.id)) return this
    val newOrdered = if (category.id in orderedIDs) orderedIDs else orderedIDs + category.id
    return Catalog.normalized(copy(hiddenIDs = hiddenIDs - category.id, orderedIDs = newOrdered))
}

fun CategoryCatalogState.withMoved(sourceID: String, destinationID: String): CategoryCatalogState {
    if (sourceID == destinationID) return this
    if (sourceID !in orderedIDs || destinationID !in orderedIDs) return this
    val list = orderedIDs.filter { it != sourceID }.toMutableList()
    val destIndex = list.indexOf(destinationID)
    if (destIndex >= 0) list.add(destIndex, sourceID) else list.add(sourceID)
    return Catalog.normalized(copy(orderedIDs = list))
}

fun CategoryCatalogState.withoutOverride(id: String): CategoryCatalogState {
    if (id !in Catalog.builtInIDs) return this
    return Catalog.normalized(copy(builtInOverrides = builtInOverrides - id))
}
