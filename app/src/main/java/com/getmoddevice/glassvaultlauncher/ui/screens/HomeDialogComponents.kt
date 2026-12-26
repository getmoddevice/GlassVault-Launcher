package com.getmoddevice.glassvaultlauncher.ui.screens

import android.content.pm.ShortcutInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.domain.model.AppFolder
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.DisguisePreset
import com.getmoddevice.glassvaultlauncher.domain.model.DockSlot
import com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.service.InstalledAppsLoader
import com.getmoddevice.glassvaultlauncher.service.LoadedAppRecord
import com.getmoddevice.glassvaultlauncher.ui.components.GlassAppIcon

@Composable
internal fun DockPickerDialog(
    role: String,
    apps: List<LoadedAppRecord>,
    onDismiss: () -> Unit,
    onPick: (String?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    R.string.choose_dock_app,
                    role.replaceFirstChar {
                        it.uppercase()
                    }
                ),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(apps.take(80), key = { "${it.info.packageName}:${it.isWorkProfile}" }) { rec ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onPick(rec.info.packageName) }.padding(4.dp)
                    ) {
                        GlassAppIcon(
                            packageName = rec.info.packageName,
                            drawable = rec.drawable,
                            dominantHue = rec.dominantHue,
                            packStyle = IconPackStyle.VIVID_GLASS,
                            override = null,
                            parallaxEnabled = false,
                            sensorPitch = 0f,
                            sensorRoll = 0f,
                            size = 44.dp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            rec.info.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(null) }) { Text(stringResource(R.string.reset_override)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
internal fun AppActionsAndOverrideDialog(
    app: LoadedAppRecord,
    existing: AppOverride?,
    folders: List<AppFolder>,
    dockSlots: List<DockSlot>,
    isOnHome: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (AppOverride) -> Unit,
    onReset: () -> Unit,
    onAddToHome: () -> Unit,
    onRemoveFromHome: () -> Unit,
    onHideInVault: () -> Unit,
    onPinToDockSlot: (String) -> Unit,
    onToggleFolder: (String) -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val context = LocalContext.current
    var customLabel by remember { mutableStateOf(existing?.customLabel.orEmpty()) }
    var customHue by remember { mutableFloatStateOf(existing?.customHue ?: app.dominantHue) }
    var disguise by remember { mutableStateOf(existing?.disguisePreset ?: DisguisePreset.NONE) }
    var showCustomize by remember { mutableStateOf(false) }
    var showDockSlotPicker by remember { mutableStateOf(false) }
    val shortcuts = remember(app.info.packageName) {
        InstalledAppsLoader.queryAppShortcuts(context, app.info.packageName, app.userHandle)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.info.label, fontWeight = FontWeight.Bold) },
        text = {
            AppActionsDialogBody(
                app = app,
                folders = folders,
                dockSlots = dockSlots,
                shortcuts = shortcuts,
                isOnHome = isOnHome,
                showDockSlotPicker = showDockSlotPicker,
                showCustomize = showCustomize,
                customLabel = customLabel,
                customHue = customHue,
                disguise = disguise,
                accentColor = accentColor,
                onDismiss = onDismiss,
                onAddToHome = onAddToHome,
                onRemoveFromHome = onRemoveFromHome,
                onToggleDockSlotPicker = { showDockSlotPicker = !showDockSlotPicker },
                onPinToDockSlot = onPinToDockSlot,
                onToggleFolder = onToggleFolder,
                onToggleCustomize = { showCustomize = !showCustomize },
                onLabelChange = { customLabel = it },
                onHueChange = { customHue = it },
                onDisguiseChange = { disguise = it },
                onHideInVault = onHideInVault,
                onAppInfo = onAppInfo,
                onUninstall = onUninstall
            )
        },
        confirmButton = {
            if (showCustomize) {
                Button(
                    onClick = {
                        onSave(
                            AppOverride(
                                packageName = app.info.packageName,
                                customLabel = customLabel.trim(),
                                customHue = customHue,
                                disguisePreset = disguise,
                                overridePack = existing?.overridePack
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                ) { Text(stringResource(R.string.save_override)) }
            }
        },
        dismissButton = {
            Row {
                if (showCustomize) {
                    TextButton(onClick = onReset) { Text(stringResource(R.string.reset_override)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        }
    )
}

@Composable
private fun AppActionsDialogBody(
    app: LoadedAppRecord,
    folders: List<AppFolder>,
    dockSlots: List<DockSlot>,
    shortcuts: List<ShortcutInfo>,
    isOnHome: Boolean,
    showDockSlotPicker: Boolean,
    showCustomize: Boolean,
    customLabel: String,
    customHue: Float,
    disguise: DisguisePreset,
    accentColor: Color,
    onDismiss: () -> Unit,
    onAddToHome: () -> Unit,
    onRemoveFromHome: () -> Unit,
    onToggleDockSlotPicker: () -> Unit,
    onPinToDockSlot: (String) -> Unit,
    onToggleFolder: (String) -> Unit,
    onToggleCustomize: () -> Unit,
    onLabelChange: (String) -> Unit,
    onHueChange: (Float) -> Unit,
    onDisguiseChange: (DisguisePreset) -> Unit,
    onHideInVault: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isOnHome) {
            OutlinedButton(onClick = onRemoveFromHome, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_remove_from_home))
            }
        } else {
            Button(
                onClick = onAddToHome,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.action_add_to_home)) }
        }
        ShortcutActions(shortcuts, onDismiss)
        AppSystemActions(app.info.isSystemApp, onAppInfo, onToggleDockSlotPicker, onUninstall)
        if (showDockSlotPicker) {
            DockSlotInlinePicker(app.info.packageName, dockSlots, onPinToDockSlot)
        }
        FolderActions(app.info.packageName, folders, onToggleFolder)
        OutlinedButton(onClick = onToggleCustomize, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_customize_app))
        }
        if (showCustomize) {
            AppCustomizeFields(customLabel, customHue, disguise, onLabelChange, onHueChange, onDisguiseChange)
        }
        OutlinedButton(onClick = onHideInVault, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.hide_in_vault))
        }
    }
}

@Composable
private fun DockSlotInlinePicker(packageName: String, dockSlots: List<DockSlot>, onPinToDockSlot: (String) -> Unit) {
    Text(
        stringResource(R.string.dock_choose_slot, dockSlots.size),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        dockSlots.forEachIndexed { idx, slot ->
            FilterChip(
                selected = slot.packageName == packageName,
                onClick = { onPinToDockSlot(slot.role) },
                label = { Text(stringResource(R.string.dock_slot_label, idx + 1)) }
            )
        }
    }
}

@Composable
private fun AppCustomizeFields(
    customLabel: String,
    customHue: Float,
    disguise: DisguisePreset,
    onLabelChange: (String) -> Unit,
    onHueChange: (Float) -> Unit,
    onDisguiseChange: (DisguisePreset) -> Unit
) {
    OutlinedTextField(
        value = customLabel,
        onValueChange = onLabelChange,
        label = { Text(stringResource(R.string.custom_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    DisguisePicker(disguise, onSelect = onDisguiseChange)
    Text("Hue: ${customHue.toInt()}°", color = MaterialTheme.colorScheme.onSurfaceVariant)
    Slider(value = customHue, onValueChange = onHueChange, valueRange = 0f..360f)
}

@Composable
private fun AppSystemActions(
    isSystemApp: Boolean,
    onAppInfo: () -> Unit,
    onPinToDock: () -> Unit,
    onUninstall: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        SmallActionButton(R.string.action_app_info, onAppInfo)
        SmallActionButton(R.string.action_pin_dock, onPinToDock)
        if (!isSystemApp) SmallActionButton(R.string.action_uninstall, onUninstall)
    }
}

@Composable
private fun RowScope.SmallActionButton(label: Int, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) {
        Text(stringResource(label), maxLines = 1, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ShortcutActions(shortcuts: List<ShortcutInfo>, onDismiss: () -> Unit) {
    if (shortcuts.isEmpty()) return
    val context = LocalContext.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        shortcuts.forEach { shortcut ->
            FilterChip(
                selected = false,
                onClick = {
                    InstalledAppsLoader.startShortcut(context, shortcut)
                    onDismiss()
                },
                label = { Text(shortcut.shortLabel?.toString().orEmpty(), maxLines = 1) }
            )
        }
    }
}

@Composable
private fun FolderActions(packageName: String, folders: List<AppFolder>, onToggleFolder: (String) -> Unit) {
    if (folders.isEmpty()) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        folders.forEach { folder ->
            FilterChip(
                selected = packageName in folder.packageNames,
                onClick = { onToggleFolder(folder.id) },
                label = { Text(folder.name, maxLines = 1) }
            )
        }
    }
}

@Composable
private fun DisguisePicker(selected: DisguisePreset, onSelect: (DisguisePreset) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        DisguisePreset.entries.forEach { preset ->
            FilterChip(selected = selected == preset, onClick = {
                onSelect(preset)
            }, label = { Text(disguiseLabel(preset), maxLines = 1) })
        }
    }
}

@Composable
private fun disguiseLabel(preset: DisguisePreset): String = when (preset) {
    DisguisePreset.NONE -> stringResource(R.string.disguise_none)
    DisguisePreset.NOTES -> stringResource(R.string.disguise_notes)
    DisguisePreset.CALCULATOR -> stringResource(R.string.disguise_calc)
    DisguisePreset.CLOCK -> stringResource(R.string.disguise_clock)
}

@Composable
internal fun CreateFolderDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.folder_create)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.folder_name_hint)) },
                singleLine = true
            )
        },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = { onCreate(name) }) {
                Text(stringResource(R.string.save_override))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
internal fun FolderContentsDialog(
    folder: AppFolder,
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    unreadBadges: Map<String, Int>,
    accentColor: Color,
    onDismiss: () -> Unit,
    onAppClick: (LoadedAppRecord) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit
) {
    var renameText by remember(folder.id) { mutableStateOf(folder.name) }
    val folderApps = remember(folder.packageNames, apps) {
        folder.packageNames.mapNotNull { pkg -> apps.firstOrNull { it.info.packageName == pkg } }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            OutlinedTextField(
                value = renameText,
                onValueChange = { renameText = it },
                label = { Text(stringResource(R.string.folder_rename)) },
                singleLine = true
            )
        },
        text = {
            if (folderApps.isEmpty()) {
                Text(stringResource(R.string.no_apps_found))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(folderApps, key = { it.info.packageName }) { rec ->
                        AppGridItem(
                            rec = rec,
                            unreadCount = unreadBadges[rec.info.packageName] ?: 0,
                            preferences = preferences,
                            sensorPitch = 0f,
                            sensorRoll = 0f,
                            onAppClick = onAppClick,
                            onAppLongPress = {}
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                onClick = {
                    onRename(renameText)
                    onDismiss()
                }
            ) { Text(stringResource(R.string.save_override)) }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = onDelete
                ) { Text(stringResource(R.string.folder_delete), color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
            }
        }
    )
}
