package com.getmoddevice.glassvaultlauncher.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.getmoddevice.glassvaultlauncher.domain.model.AppFilterConfig
import com.getmoddevice.glassvaultlauncher.domain.model.AppFolder
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.service.InstalledAppsLoader
import com.getmoddevice.glassvaultlauncher.service.LoadedAppRecord

internal fun fuzzyMatches(target: String, query: String): Boolean {
    val normalizedQuery = query.trim().lowercase()
    if (normalizedQuery.isEmpty()) return true
    val normalizedTarget = target.lowercase()
    return normalizedTarget.contains(normalizedQuery) || isSubsequence(normalizedTarget, normalizedQuery)
}

private fun isSubsequence(target: String, query: String): Boolean {
    var targetIndex = 0
    var queryIndex = 0
    while (targetIndex < target.length && queryIndex < query.length) {
        if (target[targetIndex] == query[queryIndex]) queryIndex++
        targetIndex++
    }
    return queryIndex == query.length
}

@Composable
fun HomeAndDrawerScreen(
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    appFilter: AppFilterConfig,
    unreadBadges: Map<String, Int>,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    isDrawerMode: Boolean,
    onOpenDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStudio: () -> Unit,
    onMarkHomeTipsSeen: () -> Unit,
    onTriggerLock: () -> Unit,
    onRecordAppLaunch: (String) -> Unit,
    onSaveOverride: (AppOverride) -> Unit,
    onClearOverride: (String) -> Unit,
    onHidePackage: (String) -> Unit,
    onAddToHome: (String, String) -> Unit,
    onRemoveFromHome: (String, String) -> Unit,
    onUpdateDockSlot: (role: String, packageName: String?) -> Unit,
    onMoveDockSlot: (fromIndex: Int, toIndex: Int) -> Unit,
    onUpdateHomeWidgets: (List<String>) -> Unit,
    onCreateFolder: (name: String, initialPkg: String?) -> Unit,
    onRenameFolder: (id: String, name: String) -> Unit,
    onDeleteFolder: (id: String) -> Unit,
    onToggleAppInFolder: (folderId: String, pkg: String) -> Unit,
    onWidgetError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<LoadedAppRecord?>(null) }
    var dockEditRole by remember { mutableStateOf<String?>(null) }
    var openFolder by remember { mutableStateOf<AppFolder?>(null) }
    var showCreateFolder by remember { mutableStateOf(false) }

    val launchRecord: (LoadedAppRecord) -> Unit = { record ->
        launchAppRecord(context, record, onRecordAppLaunch)
    }

    val unhiddenApps = remember(apps, preferences.hiddenPackages) {
        apps.filterNot { it.info.packageName in preferences.hiddenPackages }
    }
    val visibleApps = remember(unhiddenApps, preferences.appOverrides, query) {
        filterLauncherApps(unhiddenApps, preferences, query)
    }

    HomeOrDrawerMode(
        isDrawerMode = isDrawerMode,
        unhiddenApps = unhiddenApps,
        visibleApps = visibleApps,
        query = query,
        onQueryChange = { query = it },
        preferences = preferences,
        unreadBadges = unreadBadges,
        accentColor = accentColor,
        sensorPitch = sensorPitch,
        sensorRoll = sensorRoll,
        launchRecord = launchRecord,
        onAppLongPress = { editingApp = it },
        onOpenDrawer = onOpenDrawer,
        onCloseDrawer = onCloseDrawer,
        onOpenControlCenter = onOpenControlCenter,
        onOpenVault = onOpenVault,
        onOpenSettings = onOpenSettings,
        onOpenStudio = onOpenStudio,
        onMarkHomeTipsSeen = onMarkHomeTipsSeen,
        onTriggerLock = onTriggerLock,
        onEditDockRole = { dockEditRole = it },
        onMoveDockSlot = onMoveDockSlot,
        onUpdateHomeWidgets = onUpdateHomeWidgets,
        onOpenFolder = { openFolder = it },
        onCreateFolderClick = { showCreateFolder = true },
        onWidgetError = onWidgetError,
        modifier = modifier
    )

    HomeAndDrawerDialogs(
        editingApp = editingApp,
        dockEditRole = dockEditRole,
        openFolder = openFolder,
        showCreateFolder = showCreateFolder,
        apps = unhiddenApps,
        preferences = preferences,
        unreadBadges = unreadBadges,
        accentColor = accentColor,
        launchRecord = launchRecord,
        onEditingAppChange = { editingApp = it },
        onDockEditRoleChange = { dockEditRole = it },
        onOpenFolderChange = { openFolder = it },
        onCreateFolderChange = { showCreateFolder = it },
        onSaveOverride = onSaveOverride,
        onClearOverride = onClearOverride,
        onHidePackage = onHidePackage,
        onAddToHome = onAddToHome,
        onRemoveFromHome = onRemoveFromHome,
        onUpdateDockSlot = onUpdateDockSlot,
        onCreateFolder = onCreateFolder,
        onRenameFolder = onRenameFolder,
        onDeleteFolder = onDeleteFolder,
        onToggleAppInFolder = onToggleAppInFolder
    )
}

@Composable
private fun HomeOrDrawerMode(
    isDrawerMode: Boolean,
    unhiddenApps: List<LoadedAppRecord>,
    visibleApps: List<LoadedAppRecord>,
    query: String,
    onQueryChange: (String) -> Unit,
    preferences: LauncherPreferences,
    unreadBadges: Map<String, Int>,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    launchRecord: (LoadedAppRecord) -> Unit,
    onAppLongPress: (LoadedAppRecord) -> Unit,
    onOpenDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStudio: () -> Unit,
    onMarkHomeTipsSeen: () -> Unit,
    onTriggerLock: () -> Unit,
    onEditDockRole: (String) -> Unit,
    onMoveDockSlot: (Int, Int) -> Unit,
    onUpdateHomeWidgets: (List<String>) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onCreateFolderClick: () -> Unit,
    onWidgetError: () -> Unit,
    modifier: Modifier
) {
    if (isDrawerMode) {
        DrawerModeView(
            visibleApps = visibleApps,
            recentPackages = preferences.recentPackages,
            unreadBadges = unreadBadges,
            query = query,
            onQueryChange = onQueryChange,
            preferences = preferences,
            accentColor = accentColor,
            sensorPitch = sensorPitch,
            sensorRoll = sensorRoll,
            onAppClick = launchRecord,
            onAppLongPress = onAppLongPress,
            onOpenVault = onOpenVault,
            onOpenSettings = onOpenSettings,
            onClose = onCloseDrawer,
            modifier = modifier
        )
    } else {
        HomeModeView(
            apps = unhiddenApps,
            preferences = preferences,
            unreadBadges = unreadBadges,
            accentColor = accentColor,
            sensorPitch = sensorPitch,
            sensorRoll = sensorRoll,
            onAppClick = launchRecord,
            onAppLongPress = onAppLongPress,
            onOpenDrawer = onOpenDrawer,
            onOpenControlCenter = onOpenControlCenter,
            onOpenSettings = onOpenSettings,
            onOpenStudio = onOpenStudio,
            onOpenVault = onOpenVault,
            onMarkHomeTipsSeen = onMarkHomeTipsSeen,
            onTriggerLock = onTriggerLock,
            onEditDockRole = onEditDockRole,
            onMoveDockSlot = onMoveDockSlot,
            onUpdateHomeWidgets = onUpdateHomeWidgets,
            onOpenFolder = onOpenFolder,
            onCreateFolderClick = onCreateFolderClick,
            onWidgetError = onWidgetError,
            modifier = modifier
        )
    }
}

internal fun filterLauncherApps(
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    query: String
): List<LoadedAppRecord> = apps.filter { record ->
    val isVisible = record.info.packageName !in preferences.hiddenPackages
    isVisible && (query.isBlank() || matchesAppQuery(record, preferences, query))
}

private fun matchesAppQuery(record: LoadedAppRecord, preferences: LauncherPreferences, query: String): Boolean {
    val override = preferences.appOverrides[record.info.packageName]
    val effectiveLabel = effectiveAppLabel(record.info.label, override)
    return fuzzyMatches(effectiveLabel, query) || fuzzyMatches(record.info.packageName, query)
}

private fun launchAppRecord(
    context: android.content.Context,
    record: LoadedAppRecord,
    onRecordAppLaunch: (String) -> Unit
) {
    onRecordAppLaunch(record.info.packageName)
    InstalledAppsLoader.launchApp(context, record.info.packageName, record.userHandle, record.info.className)
}

@Composable
private fun HomeAndDrawerDialogs(
    editingApp: LoadedAppRecord?,
    dockEditRole: String?,
    openFolder: AppFolder?,
    showCreateFolder: Boolean,
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    unreadBadges: Map<String, Int>,
    accentColor: Color,
    launchRecord: (LoadedAppRecord) -> Unit,
    onEditingAppChange: (LoadedAppRecord?) -> Unit,
    onDockEditRoleChange: (String?) -> Unit,
    onOpenFolderChange: (AppFolder?) -> Unit,
    onCreateFolderChange: (Boolean) -> Unit,
    onSaveOverride: (AppOverride) -> Unit,
    onClearOverride: (String) -> Unit,
    onHidePackage: (String) -> Unit,
    onAddToHome: (String, String) -> Unit,
    onRemoveFromHome: (String, String) -> Unit,
    onUpdateDockSlot: (String, String?) -> Unit,
    onCreateFolder: (String, String?) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onToggleAppInFolder: (String, String) -> Unit
) {
    val context = LocalContext.current
    AppOverrideDialogIfNeeded(
        app = editingApp,
        preferences = preferences,
        accentColor = accentColor,
        onDismiss = { onEditingAppChange(null) },
        onSave = { override ->
            onSaveOverride(override)
            onEditingAppChange(null)
        },
        onReset = { app ->
            onClearOverride(app.info.packageName)
            onEditingAppChange(null)
        },
        onHide = { app ->
            onHidePackage(app.info.packageName)
            onEditingAppChange(null)
        },
        onAddToHome = { app ->
            onAddToHome(app.info.packageName, app.info.label)
            onEditingAppChange(null)
        },
        onRemoveFromHome = { app ->
            onRemoveFromHome(app.info.packageName, app.info.label)
            onEditingAppChange(null)
        },
        onPinToDockSlot = { app, role ->
            onUpdateDockSlot(role, app.info.packageName)
            onEditingAppChange(null)
        },
        onToggleFolder = { app, folderId -> onToggleAppInFolder(folderId, app.info.packageName) },
        onAppInfo = { app ->
            InstalledAppsLoader.openAppInfo(context, app.info.packageName)
            onEditingAppChange(null)
        },
        onUninstall = { app ->
            InstalledAppsLoader.requestUninstall(context, app.info.packageName)
            onEditingAppChange(null)
        }
    )
    DockPickerDialogIfNeeded(dockEditRole, apps, onDismiss = { onDockEditRoleChange(null) }) { role, packageName ->
        onUpdateDockSlot(role, packageName)
        onDockEditRoleChange(null)
    }
    CreateFolderDialogIfNeeded(showCreateFolder, onDismiss = { onCreateFolderChange(false) }) { name ->
        onCreateFolder(name, null)
        onCreateFolderChange(false)
    }
    FolderContentsDialogIfNeeded(
        folder = openFolder,
        apps = apps,
        preferences = preferences,
        unreadBadges = unreadBadges,
        accentColor = accentColor,
        onDismiss = { onOpenFolderChange(null) },
        onAppClick = { record ->
            onOpenFolderChange(null)
            launchRecord(record)
        },
        onRename = onRenameFolder,
        onDelete = { folderId ->
            onDeleteFolder(folderId)
            onOpenFolderChange(null)
        }
    )
}

@Composable
internal fun AppOverrideDialogIfNeeded(
    app: LoadedAppRecord?,
    preferences: LauncherPreferences,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (AppOverride) -> Unit,
    onReset: (LoadedAppRecord) -> Unit,
    onHide: (LoadedAppRecord) -> Unit,
    onAddToHome: (LoadedAppRecord) -> Unit,
    onRemoveFromHome: (LoadedAppRecord) -> Unit,
    onPinToDockSlot: (LoadedAppRecord, String) -> Unit,
    onToggleFolder: (LoadedAppRecord, String) -> Unit,
    onAppInfo: (LoadedAppRecord) -> Unit,
    onUninstall: (LoadedAppRecord) -> Unit
) {
    if (app == null) return
    AppActionsAndOverrideDialog(
        app = app,
        existing = preferences.appOverrides[app.info.packageName],
        folders = preferences.folders,
        dockSlots = preferences.dockSlots,
        isOnHome = app.info.packageName in preferences.homeApps,
        accentColor = accentColor,
        onDismiss = onDismiss,
        onSave = onSave,
        onReset = { onReset(app) },
        onAddToHome = { onAddToHome(app) },
        onRemoveFromHome = { onRemoveFromHome(app) },
        onHideInVault = { onHide(app) },
        onPinToDockSlot = { role -> onPinToDockSlot(app, role) },
        onToggleFolder = { onToggleFolder(app, it) },
        onAppInfo = { onAppInfo(app) },
        onUninstall = { onUninstall(app) }
    )
}

@Composable
internal fun DockPickerDialogIfNeeded(
    role: String?,
    apps: List<LoadedAppRecord>,
    onDismiss: () -> Unit,
    onPick: (String, String?) -> Unit
) {
    if (role == null) return
    DockPickerDialog(role, apps, onDismiss) { packageName -> onPick(role, packageName) }
}

@Composable
internal fun CreateFolderDialogIfNeeded(show: Boolean, onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    if (show) CreateFolderDialog(onDismiss = onDismiss, onCreate = onCreate)
}

@Composable
internal fun FolderContentsDialogIfNeeded(
    folder: AppFolder?,
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    unreadBadges: Map<String, Int>,
    accentColor: Color,
    onDismiss: () -> Unit,
    onAppClick: (LoadedAppRecord) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    val currentFolder = folder?.let { selected -> preferences.folders.firstOrNull { it.id == selected.id } }
        ?: return
    FolderContentsDialog(
        folder = currentFolder,
        apps = apps,
        preferences = preferences,
        unreadBadges = unreadBadges,
        accentColor = accentColor,
        onDismiss = onDismiss,
        onAppClick = onAppClick,
        onRename = { onRename(currentFolder.id, it) },
        onDelete = { onDelete(currentFolder.id) }
    )
}
