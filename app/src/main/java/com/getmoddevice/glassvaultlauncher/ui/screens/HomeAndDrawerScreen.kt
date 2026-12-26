package com.getmoddevice.glassvaultlauncher.ui.screens

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.domain.model.AppFilterConfig
import com.getmoddevice.glassvaultlauncher.domain.model.AppFolder
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.DisguisePreset
import com.getmoddevice.glassvaultlauncher.domain.model.DockSlot
import com.getmoddevice.glassvaultlauncher.domain.model.DrawerLayoutMode
import com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.service.InstalledAppsLoader
import com.getmoddevice.glassvaultlauncher.service.LoadedAppRecord
import com.getmoddevice.glassvaultlauncher.ui.components.GlassAppIcon
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassCard
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private data class WidgetState(
    val id: Int,
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
    val label: String
)

private fun parseWidgets(raw: List<String>): List<WidgetState> = raw.mapIndexedNotNull { i, s ->
    val p = s.split("|")
    runCatching {
        WidgetState(
            id = p.getOrNull(0)?.toInt() ?: (1000 + i),
            x = p.getOrNull(1)?.toInt() ?: 20,
            y = p.getOrNull(2)?.toInt() ?: (40 + i * 110),
            w = (p.getOrNull(3)?.toInt() ?: 280).coerceIn(140, 380),
            h = (p.getOrNull(4)?.toInt() ?: 120).coerceIn(72, 360),
            label = p.getOrNull(5) ?: "Widget ${i + 1}"
        )
    }.getOrNull()
}

private fun encodeWidgets(list: List<WidgetState>): List<String> =
    list.map { "${it.id}|${it.x}|${it.y}|${it.w}|${it.h}|${it.label.replace("|", " ")}" }

/**
 * Lightweight fuzzy subsequence scorer for universal app search.
 */
internal fun fuzzyMatches(target: String, query: String): Boolean {
    if (query.isBlank()) return true
    val t = target.lowercase()
    val q = query.trim().lowercase()
    if (t.contains(q)) return true
    var ti = 0
    var qi = 0
    while (ti < t.length && qi < q.length) {
        if (t[ti] == q[qi]) qi++
        ti++
    }
    return qi == q.length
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
    onTriggerLock: () -> Unit,
    onRecordAppLaunch: (String) -> Unit,
    onSaveOverride: (AppOverride) -> Unit,
    onClearOverride: (String) -> Unit,
    onHidePackage: (String) -> Unit,
    onUpdateDockSlot: (role: String, packageName: String?) -> Unit,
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

    val launchRecord: (LoadedAppRecord) -> Unit = { rec ->
        onRecordAppLaunch(rec.info.packageName)
        InstalledAppsLoader.launchApp(context, rec.info.packageName, rec.userHandle, rec.info.className)
    }

    val visibleApps = remember(apps, preferences.hiddenPackages, preferences.appOverrides, query) {
        apps.filter { rec -> !preferences.hiddenPackages.contains(rec.info.packageName) }
            .filter { rec ->
                if (query.isBlank()) {
                    true
                } else {
                    val override = preferences.appOverrides[rec.info.packageName]
                    val effectiveLabel = effectiveAppLabel(rec.info.label, override)
                    fuzzyMatches(effectiveLabel, query) || fuzzyMatches(rec.info.packageName, query)
                }
            }
    }

    if (isDrawerMode) {
        DrawerModeView(
            visibleApps = visibleApps,
            recentPackages = preferences.recentPackages,
            unreadBadges = unreadBadges,
            query = query,
            onQueryChange = { query = it },
            preferences = preferences,
            accentColor = accentColor,
            sensorPitch = sensorPitch,
            sensorRoll = sensorRoll,
            onAppClick = launchRecord,
            onAppLongPress = { editingApp = it },
            onOpenVault = onOpenVault,
            onOpenSettings = onOpenSettings,
            onClose = onCloseDrawer,
            modifier = modifier
        )
    } else {
        HomeModeView(
            apps = apps,
            preferences = preferences,
            unreadBadges = unreadBadges,
            accentColor = accentColor,
            sensorPitch = sensorPitch,
            sensorRoll = sensorRoll,
            onAppClick = launchRecord,
            onOpenDrawer = onOpenDrawer,
            onOpenSettings = onOpenSettings,
            onOpenVault = onOpenVault,
            onTriggerLock = onTriggerLock,
            onEditDockRole = { dockEditRole = it },
            onUpdateHomeWidgets = onUpdateHomeWidgets,
            onOpenFolder = { openFolder = it },
            onCreateFolderClick = { showCreateFolder = true },
            onWidgetError = onWidgetError,
            modifier = modifier
        )
    }

    val target = editingApp
    if (target != null) {
        AppActionsAndOverrideDialog(
            app = target,
            existing = preferences.appOverrides[target.info.packageName],
            folders = preferences.folders,
            accentColor = accentColor,
            onDismiss = { editingApp = null },
            onSave = { override ->
                onSaveOverride(override)
                editingApp = null
            },
            onReset = {
                onClearOverride(target.info.packageName)
                editingApp = null
            },
            onHideInVault = {
                onHidePackage(target.info.packageName)
                editingApp = null
            },
            onPinToDock = {
                onUpdateDockSlot(preferences.dockSlots.firstOrNull()?.role ?: "dialer", target.info.packageName)
                editingApp = null
            },
            onToggleFolder = { folderId -> onToggleAppInFolder(folderId, target.info.packageName) },
            onAppInfo = {
                InstalledAppsLoader.openAppInfo(context, target.info.packageName)
                editingApp = null
            },
            onUninstall = {
                InstalledAppsLoader.requestUninstall(context, target.info.packageName)
                editingApp = null
            }
        )
    }

    val role = dockEditRole
    if (role != null) {
        DockPickerDialog(
            role = role,
            apps = apps,
            accentColor = accentColor,
            onDismiss = { dockEditRole = null },
            onPick = { pkg ->
                onUpdateDockSlot(role, pkg)
                dockEditRole = null
            }
        )
    }

    if (showCreateFolder) {
        CreateFolderDialog(
            onDismiss = { showCreateFolder = false },
            onCreate = { name ->
                onCreateFolder(name, null)
                showCreateFolder = false
            }
        )
    }

    val folderToShow = openFolder?.let { f -> preferences.folders.firstOrNull { it.id == f.id } }
    if (folderToShow != null) {
        FolderContentsDialog(
            folder = folderToShow,
            apps = apps,
            preferences = preferences,
            unreadBadges = unreadBadges,
            accentColor = accentColor,
            onDismiss = { openFolder = null },
            onAppClick = { rec ->
                openFolder = null
                launchRecord(rec)
            },
            onRename = { newName -> onRenameFolder(folderToShow.id, newName) },
            onDelete = {
                onDeleteFolder(folderToShow.id)
                openFolder = null
            }
        )
    }
}

@Composable
private fun HomeModeView(
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    unreadBadges: Map<String, Int>,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onAppClick: (LoadedAppRecord) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVault: () -> Unit,
    onTriggerLock: () -> Unit,
    onEditDockRole: (String) -> Unit,
    onUpdateHomeWidgets: (List<String>) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onCreateFolderClick: () -> Unit,
    onWidgetError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appWidgetManager = remember { AppWidgetManager.getInstance(context) }
    val appWidgetHost = remember { AppWidgetHost(context, 1107) }
    var pendingWidgetId by remember { mutableIntStateOf(-1) }

    DisposableEffect(Unit) {
        runCatching { appWidgetHost.startListening() }
        onDispose { runCatching { appWidgetHost.stopListening() } }
    }

    var widgets by remember(preferences.homeWidgets) { mutableStateOf(parseWidgets(preferences.homeWidgets)) }

    fun finalizeWidget(appWidgetId: Int) {
        val info = appWidgetManager.getAppWidgetInfo(appWidgetId)
        if (info == null) {
            runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
            onWidgetError()
            return
        }
        val label = info.loadLabel(context.packageManager)?.toString() ?: "Widget"
        val next = widgets + WidgetState(appWidgetId, 24, 60 + widgets.size * 110, 300, 140, label)
        widgets = next
        onUpdateHomeWidgets(encodeWidgets(next))
    }

    val bindWidgetLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            val appWidgetId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
            pendingWidgetId = -1
            if (appWidgetId == -1) return@rememberLauncherForActivityResult
            if (result.resultCode == Activity.RESULT_OK) {
                finalizeWidget(appWidgetId)
            } else {
                runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
            }
        }

    val pickWidgetLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            val appWidgetId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
            if (appWidgetId == -1) return@rememberLauncherForActivityResult
            if (result.resultCode != Activity.RESULT_OK) {
                runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
                pendingWidgetId = -1
                return@rememberLauncherForActivityResult
            }
            val info = appWidgetManager.getAppWidgetInfo(appWidgetId)
            if (info == null) {
                val provider = data?.getParcelableExtra<android.content.ComponentName>(
                    AppWidgetManager.EXTRA_APPWIDGET_PROVIDER
                )
                if (provider != null) {
                    val bind = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
                    }
                    bindWidgetLauncher.launch(bind)
                } else {
                    runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
                    pendingWidgetId = -1
                    onWidgetError()
                }
                return@rememberLauncherForActivityResult
            }
            pendingWidgetId = -1
            finalizeWidget(appWidgetId)
        }

    fun requestAddWidget() {
        runCatching {
            val id = appWidgetHost.allocateAppWidgetId()
            pendingWidgetId = id
            val pick = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            pickWidgetLauncher.launch(pick)
        }.onFailure {
            pendingWidgetId = -1
            onWidgetError()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(preferences.doubleTapLockEnabled) {
                detectTapGestures(
                    onLongPress = { onOpenSettings() },
                    onDoubleTap = { if (preferences.doubleTapLockEnabled) onTriggerLock() }
                )
            }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
            // Compact folder strip when folders exist
            if (preferences.folders.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    preferences.folders.forEach { folder ->
                        Surface(
                            onClick = { onOpenFolder(folder) },
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    folder.name,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "${folder.packageNames.size}",
                                    color = accentColor,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var totalY = 0f
                        var totalX = 0f
                        detectDragGestures(
                            onDragStart = {
                                totalY = 0f
                                totalX = 0f
                            },
                            onDragEnd = {
                                if (abs(totalY) > abs(totalX)) {
                                    if (totalY < -140f) {
                                        onOpenDrawer()
                                    } else if (totalY > 180f) onOpenVault()
                                }
                            }
                        ) { change, drag ->
                            totalY += drag.y
                            totalX += drag.x
                            if (abs(totalY) > 24f && abs(totalY) > abs(totalX)) {
                                change.consume()
                            }
                        }
                    }
            ) {
                if (widgets.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_access_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.TopStart).padding(top = 18.dp, end = 44.dp)
                    )
                }
                widgets.forEachIndexed { index, w ->
                    var offsetX by remember(w.id) { mutableStateOf(w.x.toFloat()) }
                    var offsetY by remember(w.id) { mutableStateOf(w.y.toFloat()) }
                    GlassCard(
                        modifier = Modifier
                            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                            .size(w.w.dp, w.h.dp),
                        accentBorder = accentColor.copy(alpha = 0.35f)
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            val info = appWidgetManager.getAppWidgetInfo(w.id)
                            if (info != null) {
                                AndroidView(
                                    factory = { ctx ->
                                        runCatching {
                                            appWidgetHost.createView(ctx, w.id, info).apply {
                                                setAppWidget(w.id, info)
                                            }
                                        }.getOrElse { android.widget.TextView(ctx).apply { text = w.label } }
                                    },
                                    modifier = Modifier.fillMaxSize().padding(6.dp)
                                )
                            } else {
                                Column(Modifier.padding(12.dp)) {
                                    Text(w.label, color = Color(0xFFF8FAFC), fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        stringResource(R.string.no_widgets),
                                        color = Color(0xFFCBD5E1),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.35f))
                                    .pointerInput(w.id) {
                                        detectDragGestures { change, drag ->
                                            change.consume()
                                            offsetX += drag.x
                                            offsetY += drag.y
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) { Text("↕", color = Color.White, style = MaterialTheme.typography.labelSmall) }
                            Row(
                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        val next = widgets.toMutableList()
                                        next[index] = w.copy(h = (w.h - 28).coerceAtLeast(80))
                                        widgets = next
                                        onUpdateHomeWidgets(encodeWidgets(next))
                                    },
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        "−",
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    onClick = {
                                        val next = widgets.toMutableList()
                                        next[index] = w.copy(h = (w.h + 28).coerceAtMost(360))
                                        widgets = next
                                        onUpdateHomeWidgets(encodeWidgets(next))
                                    },
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        "+",
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    onClick = {
                                        val next = widgets.toMutableList()
                                        next[index] = w.copy(x = offsetX.roundToInt(), y = offsetY.roundToInt())
                                        widgets = next
                                        onUpdateHomeWidgets(encodeWidgets(next))
                                    },
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        "OK",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    onClick = {
                                        runCatching { appWidgetHost.deleteAppWidgetId(w.id) }
                                        val next = widgets.toMutableList().also { it.removeAt(index) }
                                        widgets = next
                                        onUpdateHomeWidgets(encodeWidgets(next))
                                    },
                                    color = Color(0x44FB7185),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        "×",
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onCreateFolderClick,
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            stringResource(R.string.folder_create),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        onClick = { requestAddWidget() },
                        shape = RoundedCornerShape(14.dp),
                        color = accentColor.copy(alpha = 0.22f)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.add_widget),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
            DockRow(
                apps = apps,
                dockSlots = preferences.dockSlots,
                unreadBadges = unreadBadges,
                accentColor = accentColor,
                sensorPitch = sensorPitch,
                sensorRoll = sensorRoll,
                onAppClick = onAppClick,
                onOpenDrawer = onOpenDrawer,
                onOpenVault = onOpenVault,
                onEditDockRole = onEditDockRole
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockRow(
    apps: List<LoadedAppRecord>,
    dockSlots: List<DockSlot>,
    unreadBadges: Map<String, Int>,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onAppClick: (LoadedAppRecord) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenVault: () -> Unit,
    onEditDockRole: (String) -> Unit
) {
    val context = LocalContext.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        accentBorder = accentColor.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            dockSlots.take(4).forEach { slot ->
                val rec = slot.packageName?.let { pkg -> apps.firstOrNull { it.info.packageName == pkg } }
                val label = rec?.info?.label ?: slot.role.replaceFirstChar { it.uppercase() }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .semantics { contentDescription = label }
                        .combinedClickable(
                            onClick = {
                                runCatching {
                                    when {
                                        rec != null -> onAppClick(rec)
                                        slot.role == "dialer" -> context.startActivity(
                                            Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                        slot.role == "messages" -> context.startActivity(
                                            Intent(
                                                Intent.ACTION_MAIN
                                            ).addCategory(
                                                Intent.CATEGORY_APP_MESSAGING
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                        slot.role == "browser" -> context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://")
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                        slot.role == "camera" -> context.startActivity(
                                            Intent(
                                                MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            },
                            onLongClick = { onEditDockRole(slot.role) }
                        )
                ) {
                    if (rec != null) {
                        GlassAppIcon(
                            packageName = rec.info.packageName,
                            drawable = rec.drawable,
                            dominantHue = rec.dominantHue,
                            packStyle = IconPackStyle.VIVID_GLASS,
                            override = null,
                            parallaxEnabled = true,
                            sensorPitch = sensorPitch,
                            sensorRoll = sensorRoll,
                            size = 52.dp,
                            unreadCount = unreadBadges[rec.info.packageName] ?: 0
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(accentColor.copy(alpha = 0.20f))
                                .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label.take(1), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        label,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val drawerLabel = stringResource(R.string.nav_drawer)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .semantics { contentDescription = drawerLabel }
                    .combinedClickable(onClick = onOpenDrawer, onLongClick = onOpenVault)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("▦", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
                Text(drawerLabel, color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun DrawerModeView(
    visibleApps: List<LoadedAppRecord>,
    recentPackages: List<String>,
    unreadBadges: Map<String, Int>,
    query: String,
    onQueryChange: (String) -> Unit,
    preferences: LauncherPreferences,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onAppClick: (LoadedAppRecord) -> Unit,
    onAppLongPress: (LoadedAppRecord) -> Unit,
    onOpenVault: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Recent, 2=Work
    val hasWorkApps = remember(visibleApps) { visibleApps.any { it.isWorkProfile } }
    val filtered = remember(visibleApps, recentPackages, filterTab) {
        when (filterTab) {
            1 -> recentPackages.mapNotNull { pkg -> visibleApps.firstOrNull { it.info.packageName == pkg } }
            2 -> visibleApps.filter { it.isWorkProfile }
            else -> visibleApps
        }
    }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val letters = remember(filtered) {
        filtered.mapNotNull { it.info.label.firstOrNull()?.uppercaseChar() }.distinct().sorted()
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.search_apps_hint), color = Color(0xFFCBD5E1)) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            val closeLabel = stringResource(R.string.action_close)
            Surface(onClick = onClose, shape = CircleShape, color = Color.White.copy(alpha = 0.12f)) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = closeLabel,
                    tint = Color.White,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        // Universal quick actions when searching or browsing
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            FilterChip(selected = filterTab == 0, onClick = {
                filterTab = 0
            }, label = { Text(stringResource(R.string.drawer_tab_all)) })
            FilterChip(selected = filterTab == 1, onClick = {
                filterTab = 1
            }, label = { Text(stringResource(R.string.drawer_tab_recent)) })
            if (hasWorkApps) {
                FilterChip(selected = filterTab == 2, onClick = {
                    filterTab = 2
                }, label = { Text(stringResource(R.string.drawer_tab_work)) })
            }
            if (query.contains("vault", ignoreCase = true) || query.contains("hide", ignoreCase = true)) {
                FilterChip(
                    selected = false,
                    onClick = onOpenVault,
                    label = { Text(stringResource(R.string.drawer_quick_vault)) }
                )
            }
            if (query.contains("set", ignoreCase = true) || query.contains("theme", ignoreCase = true)) {
                FilterChip(
                    selected = false,
                    onClick = onOpenSettings,
                    label = { Text(stringResource(R.string.drawer_quick_settings)) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_apps_found), color = Color(0xFFF8FAFC))
                }
            }
        } else if (preferences.drawerLayoutMode == DrawerLayoutMode.HORIZONTAL) {
            val pages = filtered.chunked(16).ifEmpty { listOf(emptyList()) }
            val pagerState = rememberPagerState(pageCount = { pages.size })
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(pages[page], key = { "${it.info.packageName}:${it.isWorkProfile}" }) { rec ->
                        AppGridItem(
                            rec = rec,
                            unreadCount = unreadBadges[rec.info.packageName] ?: 0,
                            preferences = preferences,
                            sensorPitch = sensorPitch,
                            sensorRoll = sensorRoll,
                            onAppClick = onAppClick,
                            onAppLongPress = onAppLongPress
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(pages.size) { i ->
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .size(if (pagerState.currentPage == i) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (pagerState.currentPage == i) accentColor else Color.White.copy(alpha = 0.35f)
                            )
                    )
                }
            }
        } else {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    items(filtered, key = { "${it.info.packageName}:${it.isWorkProfile}" }) { rec ->
                        AppGridItem(
                            rec = rec,
                            unreadCount = unreadBadges[rec.info.packageName] ?: 0,
                            preferences = preferences,
                            sensorPitch = sensorPitch,
                            sensorRoll = sensorRoll,
                            onAppClick = onAppClick,
                            onAppLongPress = onAppLongPress
                        )
                    }
                }
                if (letters.size > 3 && query.isBlank()) {
                    Column(
                        modifier = Modifier.fillMaxHeight().padding(start = 4.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        letters.forEach { ch ->
                            Text(
                                text = ch.toString(),
                                color = accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable {
                                        val idx = filtered.indexOfFirst {
                                            it.info.label.startsWith(
                                                ch,
                                                ignoreCase = true
                                            )
                                        }
                                        if (idx >= 0) scope.launch { gridState.animateScrollToItem(idx) }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppGridItem(
    rec: LoadedAppRecord,
    unreadCount: Int,
    preferences: LauncherPreferences,
    sensorPitch: Float,
    sensorRoll: Float,
    onAppClick: (LoadedAppRecord) -> Unit,
    onAppLongPress: (LoadedAppRecord) -> Unit
) {
    val override = preferences.appOverrides[rec.info.packageName]
    val displayName = effectiveAppLabel(rec.info.label, override)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = displayName }
            .combinedClickable(
                onClick = { onAppClick(rec) },
                onLongClick = { onAppLongPress(rec) }
            )
            .padding(vertical = 4.dp)
    ) {
        GlassAppIcon(
            packageName = rec.info.packageName,
            drawable = rec.drawable,
            dominantHue = rec.dominantHue,
            packStyle = preferences.iconPackStyle,
            override = override,
            parallaxEnabled = preferences.parallaxTiltEnabled,
            sensorPitch = sensorPitch,
            sensorRoll = sensorRoll,
            unreadCount = unreadCount
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = displayName,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = Color(0xFFF8FAFC)
        )
    }
}

@Composable
private fun DockPickerDialog(
    role: String,
    apps: List<LoadedAppRecord>,
    accentColor: Color,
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
private fun AppActionsAndOverrideDialog(
    app: LoadedAppRecord,
    existing: AppOverride?,
    folders: List<AppFolder>,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (AppOverride) -> Unit,
    onReset: () -> Unit,
    onHideInVault: () -> Unit,
    onPinToDock: () -> Unit,
    onToggleFolder: (String) -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val context = LocalContext.current
    var customLabel by remember { mutableStateOf(existing?.customLabel.orEmpty()) }
    var customHue by remember { mutableFloatStateOf(existing?.customHue ?: app.dominantHue) }
    var disguise by remember { mutableStateOf(existing?.disguisePreset ?: DisguisePreset.NONE) }
    val shortcuts: List<ShortcutInfo> = remember(app.info.packageName) {
        InstalledAppsLoader.queryAppShortcuts(context, app.info.packageName, app.userHandle)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_override_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(app.info.label, style = MaterialTheme.typography.labelLarge, color = accentColor)
                // Quick system actions: App info, Uninstall, Pin to Dock
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onAppInfo,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(6.dp)
                    ) {
                        Text(
                            stringResource(R.string.action_app_info),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    OutlinedButton(
                        onClick = onPinToDock,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(6.dp)
                    ) {
                        Text(
                            stringResource(R.string.action_pin_dock),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (!app.info.isSystemApp) {
                        OutlinedButton(
                            onClick = onUninstall,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(6.dp)
                        ) {
                            Text(
                                stringResource(R.string.action_uninstall),
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                if (shortcuts.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        shortcuts.forEach { sc ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    InstalledAppsLoader.startShortcut(context, sc)
                                    onDismiss()
                                },
                                label = { Text(sc.shortLabel?.toString().orEmpty(), maxLines = 1) }
                            )
                        }
                    }
                }
                if (folders.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        folders.forEach { folder ->
                            val inFolder = app.info.packageName in folder.packageNames
                            FilterChip(
                                selected = inFolder,
                                onClick = { onToggleFolder(folder.id) },
                                label = { Text(folder.name, maxLines = 1) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text(stringResource(R.string.custom_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    DisguisePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = disguise == preset,
                            onClick = { disguise = preset },
                            label = {
                                Text(
                                    when (preset) {
                                        DisguisePreset.NONE -> stringResource(R.string.disguise_none)
                                        DisguisePreset.NOTES -> stringResource(R.string.disguise_notes)
                                        DisguisePreset.CALCULATOR -> stringResource(R.string.disguise_calc)
                                        DisguisePreset.CLOCK -> stringResource(R.string.disguise_clock)
                                    },
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
                Text("Hue: ${customHue.toInt()}°", color = Color(0xFFE2E8F0))
                Slider(value = customHue, onValueChange = { customHue = it }, valueRange = 0f..360f)
                OutlinedButton(onClick = onHideInVault, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.hide_in_vault))
                }
            }
        },
        confirmButton = {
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
        },
        dismissButton = {
            Row {
                TextButton(onClick = onReset) { Text(stringResource(R.string.reset_override)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        }
    )
}

@Composable
private fun CreateFolderDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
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
private fun FolderContentsDialog(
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
                ) { Text(stringResource(R.string.folder_delete), color = Color(0xFFFB7185)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
            }
        }
    )
}

private fun effectiveAppLabel(original: String, override: AppOverride?): String {
    if (override == null) return original
    if (override.customLabel.isNotBlank()) return override.customLabel
    return when (override.disguisePreset) {
        DisguisePreset.NOTES -> "Notes"
        DisguisePreset.CALCULATOR -> "Calculator"
        DisguisePreset.CLOCK -> "Clock"
        DisguisePreset.NONE -> original
    }
}
