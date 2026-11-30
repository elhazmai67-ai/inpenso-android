package com.inpenso.app

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: AppViewModel, onManageCategories: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current

    var showReset by remember { mutableStateOf(false) }
    var showImportOk by remember { mutableStateOf(false) }
    var showImportFail by remember { mutableStateOf(false) }
    var showExportOk by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val ok = try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportJson().toByteArray()) }
                true
            } catch (e: Exception) {
                false
            }
            if (ok) showExportOk = true
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val text = try {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            } catch (e: Exception) {
                null
            }
            if (text != null && vm.importFromJson(text)) showImportOk = true else showImportFail = true
        }
    }

    Column(Modifier.fillMaxSize()) {
        LargeTitle("Settings")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SettingsSection("Profile") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Your name", fontSize = 17.sp, modifier = Modifier.weight(1f))
                    BasicTextField(
                        value = vm.userName,
                        onValueChange = { vm.changeUserName(it.take(24)) },
                        singleLine = true,
                        textStyle = TextStyle(color = p.secondary, fontSize = 17.sp, textAlign = TextAlign.End),
                        cursorBrush = SolidColor(p.blue),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterEnd) {
                                if (vm.userName.isEmpty()) {
                                    Text("Enter name", color = p.secondary.copy(alpha = 0.6f), fontSize = 17.sp)
                                }
                                inner()
                            }
                        }
                    )
                }
            }

            SettingsSection("Appearance") {
                PickerRow(
                    label = "Theme",
                    options = AppTheme.values().map { PickerOption(it.displayName, it) },
                    selected = vm.theme,
                    onSelect = { vm.changeTheme(it) }
                )
            }

            SettingsSection("Currency") {
                PickerRow(
                    label = "Currency",
                    options = availableCurrencies.map {
                        PickerOption("${it.symbol} ${it.name} (${it.code})", it.code)
                    },
                    selected = vm.currency,
                    onSelect = { vm.changeCurrency(it) }
                )
            }

            SettingsSection("Default Settings") {
                PickerRow(
                    label = "Default Category",
                    options = vm.catalog.visible().map { PickerOption(it.displayName, it.id, it.color) },
                    selected = vm.defaultCategoryID,
                    onSelect = { vm.changeDefaultCategory(it) }
                )
            }

            SettingsSection("Categories") {
                ActionRow(Icons.Filled.GridView, "Manage Categories", trailingChevron = true, onClick = onManageCategories)
            }

            SettingsSection("Data Management") {
                ActionRow(Icons.Filled.Upload, "Export Data") {
                    exportLauncher.launch("Inpenso_export_${LocalDate.now()}.json")
                }
                HorizontalDivider(color = p.separator)
                ActionRow(Icons.Filled.Download, "Import Data") {
                    importLauncher.launch(arrayOf("*/*"))
                }
                HorizontalDivider(color = p.separator)
                ActionRow(Icons.Filled.Delete, "Reset All Data", destructive = true) { showReset = true }
            }

            SettingsSection("About") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text("Version", fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Text(appVersion(context), color = p.secondary, fontSize = 17.sp)
                }
            }
        }
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text("Data Reset") },
            text = { Text("This will delete all your expenses and budgets. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { vm.resetAllData(); showReset = false }) {
                    Text("Reset", color = p.red)
                }
            },
            dismissButton = { TextButton(onClick = { showReset = false }) { Text("Cancel") } }
        )
    }
    if (showImportOk) {
        AlertOk("Import Successful", "Your data has been imported successfully.") { showImportOk = false }
    }
    if (showImportFail) {
        AlertOk("Import Failed", "Failed to import data. Please check the file format and try again.") {
            showImportFail = false
        }
    }
    if (showExportOk) {
        AlertOk("Export Successful", "Your data has been exported successfully.") { showExportOk = false }
    }
}

private fun appVersion(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
} catch (e: Exception) {
    "1.0"
}

@Composable
private fun SettingsSection(header: String, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            header.uppercase(),
            color = p.secondary,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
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
private fun ActionRow(
    icon: ImageVector,
    label: String,
    destructive: Boolean = false,
    trailingChevron: Boolean = false,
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
        Text(label, color = if (destructive) p.red else p.text, fontSize = 17.sp, modifier = Modifier.weight(1f))
        if (trailingChevron) Icon(Icons.Filled.ChevronRight, null, tint = p.secondary)
    }
}
