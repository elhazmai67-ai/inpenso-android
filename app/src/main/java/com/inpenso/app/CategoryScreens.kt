@file:OptIn(ExperimentalMaterial3Api::class)

package com.inpenso.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// region Category management (grid with long-press drag to reorder)

@Composable
fun CategoryManagementScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onEdit: (String?) -> Unit
) {
    val p = LocalPalette.current
    val haptic = LocalHapticFeedback.current

    var draggedID by remember { mutableStateOf<String?>(null) }
    var targetedID by remember { mutableStateOf<String?>(null) }
    val bounds = remember { HashMap<String, Rect>() }

    val visible = vm.catalog.visible()
    val hidden = vm.catalog.hidden()

    Scaffold(
        containerColor = p.grouped,
        topBar = {
            TopAppBar(
                title = { Text("Categories", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = p.blue)
                    }
                },
                actions = {
                    IconButton(onClick = { onEdit(null) }) {
                        Icon(Icons.Filled.Add, "New category", tint = p.blue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = p.grouped)
            )
        }
    ) { inner ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Visible", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            items(visible, key = { it.id }) { c ->
                ManagementTile(
                    category = c,
                    isTargeted = draggedID != null && targetedID == c.id,
                    isHidden = false,
                    canReset = !c.isCustom && vm.catalog.hasOverride(c.id),
                    onEdit = { onEdit(c.id) },
                    onHide = { vm.hideCategory(c) },
                    onRestore = { vm.restoreCategory(c) },
                    onReset = { vm.resetBuiltInOverride(c.id) },
                    modifier = Modifier
                        .onGloballyPositioned { bounds[c.id] = it.boundsInRoot() }
                        .pointerInput(c.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggedID = c.id
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val source = draggedID
                                    val origin = bounds[c.id]?.topLeft ?: Offset.Zero
                                    val pointer = origin + change.position
                                    val target = bounds.entries.firstOrNull { (id, r) ->
                                        id != source && r.contains(pointer)
                                    }?.key
                                    if (source != null && target != null && target != source) {
                                        targetedID = target
                                        vm.moveCategory(source, target)
                                    }
                                },
                                onDragEnd = { draggedID = null; targetedID = null },
                                onDragCancel = { draggedID = null; targetedID = null }
                            )
                        }
                )
            }
            if (hidden.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "Hidden",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                items(hidden, key = { "hidden-" + it.id }) { c ->
                    ManagementTile(
                        category = c,
                        isTargeted = false,
                        isHidden = true,
                        canReset = !c.isCustom && vm.catalog.hasOverride(c.id),
                        onEdit = { onEdit(c.id) },
                        onHide = { },
                        onRestore = { vm.restoreCategory(c) },
                        onReset = { vm.resetBuiltInOverride(c.id) },
                        modifier = Modifier
                    )
                }
            }
        }
    }
}

@Composable
private fun ManagementTile(
    category: FinanceCategory,
    isTargeted: Boolean,
    isHidden: Boolean,
    canReset: Boolean,
    onEdit: () -> Unit,
    onHide: () -> Unit,
    onRestore: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier
) {
    val p = LocalPalette.current
    var menuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .scale(if (isTargeted) 1.03f else 1f)
            .alpha(if (isHidden) 0.65f else 1f)
            .clip(RoundedCornerShape(8.dp))
            .background(p.card)
            .then(
                if (isTargeted) Modifier.border(2.dp, p.blue, RoundedCornerShape(8.dp)) else Modifier
            )
            .clickable { onEdit() }
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp, end = 6.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(category.color),
                contentAlignment = Alignment.Center
            ) {
                Icon(iconFor(category.iconName), null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Box {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(p.background)
                        .clickable { menuOpen = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.MoreVert, "Options", tint = p.secondary, modifier = Modifier.size(16.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Filled.Edit, null) },
                        onClick = { menuOpen = false; onEdit() }
                    )
                    if (isHidden) {
                        DropdownMenuItem(
                            text = { Text("Restore") },
                            leadingIcon = { Icon(Icons.Filled.Visibility, null) },
                            onClick = { menuOpen = false; onRestore() }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Remove", color = p.red) },
                            leadingIcon = { Icon(Icons.Filled.VisibilityOff, null, tint = p.red) },
                            onClick = { menuOpen = false; onHide() }
                        )
                    }
                    if (canReset) {
                        DropdownMenuItem(
                            text = { Text("Reset", color = p.red) },
                            leadingIcon = { Icon(Icons.Filled.Refresh, null, tint = p.red) },
                            onClick = { menuOpen = false; onReset() }
                        )
                    }
                }
            }
        }

        Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
            Text(
                category.displayName,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isHidden) p.secondary else p.text,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isHidden) {
            Row(
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onRestore() }.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Filled.Visibility, null, tint = p.blue, modifier = Modifier.size(14.dp))
                Text("Restore", color = p.blue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Icon(Icons.Filled.DragHandle, null, tint = p.secondary, modifier = Modifier.size(16.dp))
        }
    }
}

// endregion

// region Category editor

@Composable
fun CategoryEditorScreen(
    vm: AppViewModel,
    categoryID: String?,
    onClose: () -> Unit
) {
    val p = LocalPalette.current
    val existing: FinanceCategory? = if (categoryID == null) null else vm.catalog.category(categoryID)

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var iconName by remember { mutableStateOf(existing?.iconName ?: "tag.fill") }
    var colorHex by remember { mutableStateOf(existing?.colorHex ?: "#007AFF") }
    var showValidation by remember { mutableStateOf(false) }

    fun save() {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            showValidation = true
            return
        }
        if (existing != null) {
            vm.updateCategory(existing.copy(name = trimmed, iconName = iconName, colorHex = colorHex))
        } else {
            vm.addCategory(trimmed, iconName, colorHex)
        }
        onClose()
    }

    Scaffold(
        containerColor = p.grouped,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (existing == null) "New Category" else "Edit Category",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = { TextButton(onClick = onClose) { Text("Cancel", color = p.blue, fontSize = 17.sp) } },
                actions = { TextButton(onClick = { save() }) { Text("Save", color = p.blue, fontSize = 17.sp) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = p.grouped)
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            EditorSection("Details") {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        textStyle = TextStyle(color = p.text, fontSize = 17.sp),
                        cursorBrush = SolidColor(p.blue),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner2 ->
                            Box {
                                if (name.isEmpty()) Text("Name", color = p.secondary, fontSize = 17.sp)
                                inner2()
                            }
                        }
                    )
                }
            }

            EditorSection("Icon") {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    categoryEditorIcons.chunked(5).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { icon ->
                                val sel = icon == iconName
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (sel) p.blue else p.field)
                                        .clickable { iconName = icon },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        iconFor(icon), null,
                                        tint = if (sel) Color.White else p.text,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            EditorSection("Color") {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    categoryEditorColors.chunked(6).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(hex))
                                        .clickable { colorHex = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (colorHex == hex) {
                                        Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (existing != null) {
                EditorSection("Actions") {
                    if (vm.catalog.isHidden(existing.id)) {
                        EditorAction(Icons.Filled.Visibility, "Restore Category", destructive = false) {
                            vm.restoreCategory(existing)
                            onClose()
                        }
                    } else {
                        EditorAction(Icons.Filled.VisibilityOff, "Remove from Pickers", destructive = true) {
                            vm.hideCategory(existing)
                            onClose()
                        }
                    }
                    if (!existing.isCustom && vm.catalog.hasOverride(existing.id)) {
                        EditorAction(Icons.Filled.Refresh, "Reset to Defaults", destructive = true) {
                            vm.resetBuiltInOverride(existing.id)
                            onClose()
                        }
                    }
                }
            }
        }
    }

    if (showValidation) {
        AlertOk(title = "Category name is required", onDismiss = { showValidation = false })
    }
}

@Composable
private fun EditorSection(
    header: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val p = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(header.uppercase(), color = p.secondary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(p.card),
            content = content
        )
    }
}

@Composable
private fun EditorAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    destructive: Boolean,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    val tint = if (destructive) p.red else p.blue
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint)
        Spacer(Modifier.width(12.dp))
        Text(label, color = tint, fontSize = 17.sp)
    }
}

// endregion
