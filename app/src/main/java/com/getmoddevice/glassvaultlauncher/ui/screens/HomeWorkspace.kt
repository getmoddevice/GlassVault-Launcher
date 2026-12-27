package com.getmoddevice.glassvaultlauncher.ui.screens

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.domain.model.AppFolder
import com.getmoddevice.glassvaultlauncher.domain.model.DockSlot
import com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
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
@Composable
internal fun HomeModeView(
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    unreadBadges: Map<String, Int>,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onAppClick: (LoadedAppRecord) -> Unit,
    onAppLongPress: (LoadedAppRecord) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenVault: () -> Unit,
    onMarkHomeTipsSeen: () -> Unit,
    onTriggerLock: () -> Unit,
    onEditDockRole: (String) -> Unit,
    onMoveDockSlot: (Int, Int) -> Unit,
    onUpdateHomeWidgets: (List<String>) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onCreateFolderClick: () -> Unit,
    onWidgetError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isEditMode by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var showGestureManual by remember { mutableStateOf(false) }
    val scale = if (isEditMode) 0.82f else 1f

    Box(
        modifier = modifier
            .fillMaxSize()
            .homeModeGestures(
                isEditMode = isEditMode,
                doubleTapLockEnabled = preferences.doubleTapLockEnabled,
                onExitEditMode = { isEditMode = false },
                onEnterEditMode = { isEditMode = true },
                onOpenStudio = onOpenStudio,
                onTriggerLock = onTriggerLock
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            if (isEditMode) {
                Text(
                    text = stringResource(R.string.edit_mode_hint),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp)
                )
            }
            HomeFolderStrip(preferences.folders, accentColor, onOpenFolder)
            HomePinnedAppsGrid(
                apps = apps,
                preferences = preferences,
                unreadBadges = unreadBadges,
                sensorPitch = sensorPitch,
                sensorRoll = sensorRoll,
                onAppClick = onAppClick,
                onAppLongPress = onAppLongPress
            )
            HomeWidgetWorkspace(
                modifier = Modifier.weight(1f),
                widgetStates = preferences.homeWidgets,
                accentColor = accentColor,
                showTipsPopup = !preferences.hasSeenHomeTipsPopup && !isEditMode,
                showWidgetPicker = showWidgetPicker,
                onOpenWidgetPicker = { showWidgetPicker = true },
                onDismissWidgetPicker = { showWidgetPicker = false },
                onOpenGestureManual = { showGestureManual = true },
                onDismissTipsPopup = onMarkHomeTipsSeen,
                onOpenDrawer = onOpenDrawer,
                onOpenControlCenter = onOpenControlCenter,
                onOpenVault = onOpenVault,
                onCreateFolder = onCreateFolderClick,
                onWidgetStatesChanged = onUpdateHomeWidgets,
                onWidgetError = onWidgetError
            )
            HomeBottomBar(
                isEditMode = isEditMode,
                apps = apps,
                preferences = preferences,
                unreadBadges = unreadBadges,
                accentColor = accentColor,
                sensorPitch = sensorPitch,
                sensorRoll = sensorRoll,
                onExitEditMode = { isEditMode = false },
                onOpenStudio = onOpenStudio,
                onOpenSettings = onOpenSettings,
                onOpenWidgets = { showWidgetPicker = true },
                onAppClick = onAppClick,
                onOpenDrawer = onOpenDrawer,
                onOpenVault = onOpenVault,
                onEditDockRole = onEditDockRole,
                onMoveDockSlot = onMoveDockSlot
            )
        }
        if (showGestureManual) GestureManualDialog(onDismiss = { showGestureManual = false })
    }
}

@Composable
private fun HomeBottomBar(
    isEditMode: Boolean,
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    unreadBadges: Map<String, Int>,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onExitEditMode: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWidgets: () -> Unit,
    onAppClick: (LoadedAppRecord) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenVault: () -> Unit,
    onEditDockRole: (String) -> Unit,
    onMoveDockSlot: (Int, Int) -> Unit
) {
    if (isEditMode) {
        HomeEditModeDock(
            accentColor = accentColor,
            onWallpapers = {
                onExitEditMode()
                onOpenStudio()
            },
            onSystemStyle = {
                onExitEditMode()
                onOpenSettings()
            },
            onWidgets = {
                onExitEditMode()
                onOpenWidgets()
            },
            onSettings = {
                onExitEditMode()
                onOpenSettings()
            }
        )
    } else {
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
            onEditDockRole = onEditDockRole,
            onMoveDockSlot = onMoveDockSlot
        )
    }
}

private fun Modifier.homeModeGestures(
    isEditMode: Boolean,
    doubleTapLockEnabled: Boolean,
    onExitEditMode: () -> Unit,
    onEnterEditMode: () -> Unit,
    onOpenStudio: () -> Unit,
    onTriggerLock: () -> Unit
): Modifier = pointerInput(Unit) {
    detectTransformGestures { _, _, zoom, _ ->
        if (abs(zoom - 1f) > 0.14f) {
            onExitEditMode()
            onOpenStudio()
        }
    }
}.pointerInput(isEditMode, doubleTapLockEnabled) {
    detectTapGestures(
        onTap = { if (isEditMode) onExitEditMode() },
        onLongPress = { onEnterEditMode() },
        onDoubleTap = { if (!isEditMode && doubleTapLockEnabled) onTriggerLock() }
    )
}

@Composable
private fun HomeEditModeDock(
    accentColor: Color,
    onWallpapers: () -> Unit,
    onSystemStyle: () -> Unit,
    onWidgets: () -> Unit,
    onSettings: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        accentBorder = accentColor.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            EditDockButton(stringResource(R.string.edit_wallpapers), onWallpapers)
            EditDockButton(stringResource(R.string.edit_system_style), onSystemStyle)
            EditDockButton(stringResource(R.string.edit_widgets), onWidgets)
            EditDockButton(stringResource(R.string.edit_settings), onSettings)
        }
    }
}

@Composable
private fun EditDockButton(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    ) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun GestureManualDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gestures_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.gesture_swipe_up), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.gesture_swipe_down), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.gesture_swipe_down_cc), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.gesture_pinch_studio), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.gesture_double_tap), style = MaterialTheme.typography.bodySmall)
                Text(
                    stringResource(R.string.gesture_double_tap_wake_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(stringResource(R.string.home_tips_got_it)) }
        }
    )
}

@Composable
private fun HomePinnedAppsGrid(
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    unreadBadges: Map<String, Int>,
    sensorPitch: Float,
    sensorRoll: Float,
    onAppClick: (LoadedAppRecord) -> Unit,
    onAppLongPress: (LoadedAppRecord) -> Unit
) {
    val homeRecords = remember(apps, preferences.homeApps) {
        preferences.homeApps.mapNotNull { pkg -> apps.firstOrNull { it.info.packageName == pkg } }
    }
    if (homeRecords.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        homeRecords.chunked(4).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { record ->
                    Box(modifier = Modifier.weight(1f)) {
                        AppGridItem(
                            rec = record,
                            unreadCount = unreadBadges[record.info.packageName] ?: 0,
                            preferences = preferences,
                            sensorPitch = sensorPitch,
                            sensorRoll = sensorRoll,
                            onAppClick = onAppClick,
                            onAppLongPress = onAppLongPress
                        )
                    }
                }
                repeat((4 - rowItems.size).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HomeFolderStrip(folders: List<AppFolder>, accentColor: Color, onOpenFolder: (AppFolder) -> Unit) {
    if (folders.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        folders.forEach { folder ->
            Surface(
                onClick = { onOpenFolder(folder) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        folder.name,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        folder.packageNames.size.toString(),
                        color = accentColor,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeWidgetWorkspace(
    modifier: Modifier,
    widgetStates: List<String>,
    accentColor: Color,
    showTipsPopup: Boolean,
    showWidgetPicker: Boolean,
    onOpenWidgetPicker: () -> Unit,
    onDismissWidgetPicker: () -> Unit,
    onOpenGestureManual: () -> Unit,
    onDismissTipsPopup: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenVault: () -> Unit,
    onCreateFolder: () -> Unit,
    onWidgetStatesChanged: (List<String>) -> Unit,
    onWidgetError: () -> Unit
) {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    val host = remember { AppWidgetHost(context, 1107) }
    var widgets by remember(widgetStates) { mutableStateOf(parseWidgets(widgetStates)) }
    fun saveWidgets(updated: List<WidgetState>) {
        widgets = updated
        onWidgetStatesChanged(encodeWidgets(updated))
    }

    DisposableEffect(host) {
        runCatching { host.startListening() }
        onDispose { runCatching { host.stopListening() } }
    }

    val bindProvider = rememberWidgetBindAction(context, manager, host, onWidgetError) { appWidgetId, label ->
        val next = widgets + WidgetState(appWidgetId, 24, 60 + widgets.size * 110, 300, 140, label)
        widgets = next
        onWidgetStatesChanged(encodeWidgets(next))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .homeVerticalGestures(onOpenDrawer, onOpenControlCenter, onOpenVault)
    ) {
        if (showTipsPopup) {
            HomeTipsPopup(
                accentColor = accentColor,
                onOpenGestureManual = onOpenGestureManual,
                onDismissTipsPopup = onDismissTipsPopup,
                modifier = Modifier.align(Alignment.TopStart).padding(top = 12.dp, end = 24.dp)
            )
        }
        widgets.forEachIndexed { index, widget ->
            HomeWidgetCard(
                widget = widget,
                manager = manager,
                host = host,
                accentColor = accentColor,
                onDecreaseHeight = {
                    updateWidgetAt(index, widgets, ::saveWidgets) { it.copy(h = (it.h - 28).coerceAtLeast(80)) }
                },
                onIncreaseHeight = {
                    updateWidgetAt(index, widgets, ::saveWidgets) { it.copy(h = (it.h + 28).coerceAtMost(360)) }
                },
                onSavePosition = { x, y ->
                    updateWidgetAt(index, widgets, ::saveWidgets) { it.copy(x = x, y = y) }
                },
                onRemove = {
                    runCatching { host.deleteAppWidgetId(widget.id) }
                    val next = widgets.toMutableList().also { it.removeAt(index) }
                    widgets = next
                    onWidgetStatesChanged(encodeWidgets(next))
                }
            )
        }
        WorkspaceActions(accentColor, onCreateFolder, onOpenWidgetPicker, Modifier.align(Alignment.BottomEnd))
        if (showWidgetPicker) {
            HomeWidgetPickerSheet(
                accentColor = accentColor,
                onDismiss = onDismissWidgetPicker,
                onPickProvider = { info ->
                    onDismissWidgetPicker()
                    bindProvider(info)
                },
                onOpenAppsTab = onOpenDrawer
            )
        }
    }
}

private fun Modifier.homeVerticalGestures(
    onOpenDrawer: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenVault: () -> Unit
): Modifier = pointerInput(Unit) {
    var totalY = 0f
    var totalX = 0f
    var startX = 0f
    detectDragGestures(
        onDragStart = { offset ->
            totalY = 0f
            totalX = 0f
            startX = offset.x
        },
        onDragEnd = {
            if (abs(totalY) > abs(totalX)) {
                when {
                    totalY < -140f -> onOpenDrawer()
                    totalY > 180f && startX > size.width * 0.65f -> onOpenControlCenter()
                    totalY > 180f -> onOpenVault()
                }
            }
        }
    ) { change, drag ->
        totalY += drag.y
        totalX += drag.x
        if (abs(totalY) > 24f && abs(totalY) > abs(totalX)) change.consume()
    }
}

@Composable
private fun HomeTipsPopup(
    accentColor: Color,
    onOpenGestureManual: () -> Unit,
    onDismissTipsPopup: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
        ) {
            Text(
                text = stringResource(R.string.home_tips_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onOpenGestureManual) {
                Icon(
                    Icons.Rounded.Info,
                    contentDescription = stringResource(R.string.gestures_title),
                    tint = accentColor
                )
            }
            TextButton(onClick = onDismissTipsPopup) {
                Text(stringResource(R.string.home_tips_got_it))
            }
        }
    }
}

private fun updateWidgetAt(
    index: Int,
    widgets: List<WidgetState>,
    onChanged: (List<WidgetState>) -> Unit,
    change: (WidgetState) -> WidgetState
) {
    val next = widgets.toMutableList()
    next[index] = change(next[index])
    onChanged(next)
}

@Composable
private fun rememberWidgetBindAction(
    context: android.content.Context,
    manager: AppWidgetManager,
    host: AppWidgetHost,
    onWidgetError: () -> Unit,
    onWidgetAdded: (Int, String) -> Unit
): (AppWidgetProviderInfo) -> Unit {
    var pendingWidgetId by remember { mutableIntStateOf(-1) }
    fun finalizeWidget(appWidgetId: Int) {
        val info = manager.getAppWidgetInfo(appWidgetId)
        if (info == null) {
            runCatching { host.deleteAppWidgetId(appWidgetId) }
            onWidgetError()
        } else {
            val label = info.loadLabel(context.packageManager)?.toString() ?: "Widget"
            onWidgetAdded(appWidgetId, label)
        }
    }

    val bindWidgetLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val appWidgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
                ?: pendingWidgetId
            pendingWidgetId = -1
            if (appWidgetId != -1) {
                if (result.resultCode == Activity.RESULT_OK) {
                    finalizeWidget(appWidgetId)
                } else {
                    runCatching { host.deleteAppWidgetId(appWidgetId) }
                }
            }
        }

    return { info ->
        runCatching {
            val id = host.allocateAppWidgetId()
            pendingWidgetId = id
            val allowed = manager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)
            if (allowed) {
                pendingWidgetId = -1
                finalizeWidget(id)
            } else {
                val bind = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
                }
                bindWidgetLauncher.launch(bind)
            }
        }.onFailure {
            pendingWidgetId = -1
            onWidgetError()
        }
    }
}

@Composable
private fun HomeWidgetCard(
    widget: WidgetState,
    manager: AppWidgetManager,
    host: AppWidgetHost,
    accentColor: Color,
    onDecreaseHeight: () -> Unit,
    onIncreaseHeight: () -> Unit,
    onSavePosition: (Int, Int) -> Unit,
    onRemove: () -> Unit
) {
    var offsetX by remember(widget.id) { mutableStateOf(widget.x.toFloat()) }
    var offsetY by remember(widget.id) { mutableStateOf(widget.y.toFloat()) }
    GlassCard(
        modifier = Modifier.offset {
            IntOffset(
                offsetX.roundToInt(),
                offsetY.roundToInt()
            )
        }.size(widget.w.dp, widget.h.dp),
        accentBorder = accentColor.copy(alpha = 0.35f)
    ) {
        Box(Modifier.fillMaxSize()) {
            val info = manager.getAppWidgetInfo(widget.id)
            if (info != null) {
                AndroidView(
                    factory = { viewContext ->
                        runCatching {
                            host.createView(
                                viewContext,
                                widget.id,
                                info
                            ).apply { setAppWidget(widget.id, info) }
                        }
                            .getOrElse { android.widget.TextView(viewContext).apply { text = widget.label } }
                    },
                    modifier = Modifier.fillMaxSize().padding(6.dp)
                )
            } else {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        widget.label,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.no_widgets),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            WidgetResizeHandle(accentColor, onDrag = { dx, dy ->
                offsetX += dx
                offsetY += dy
            })
            WidgetControls(
                onDecreaseHeight = onDecreaseHeight,
                onIncreaseHeight = onIncreaseHeight,
                onSavePosition = { onSavePosition(offsetX.roundToInt(), offsetY.roundToInt()) },
                onRemove = onRemove
            )
        }
    }
}

@Composable
private fun BoxScope.WidgetResizeHandle(accentColor: Color, onDrag: (Float, Float) -> Unit) {
    Box(
        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(28.dp).clip(CircleShape)
            .background(accentColor.copy(alpha = 0.35f))
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    onDrag(drag.x, drag.y)
                }
            },
        contentAlignment = Alignment.Center
    ) { Text("↕", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall) }
}

@Composable
private fun BoxScope.WidgetControls(
    onDecreaseHeight: () -> Unit,
    onIncreaseHeight: () -> Unit,
    onSavePosition: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        WidgetControlButton("−", onDecreaseHeight)
        WidgetControlButton("+", onIncreaseHeight)
        WidgetControlButton("OK", onSavePosition)
        WidgetControlButton("×", onRemove, Color(0x44FB7185))
    }
}

@Composable
private fun WidgetControlButton(
    label: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f)
) {
    Surface(
        onClick = onClick,
        color = color,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = CircleShape
    ) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun WorkspaceActions(
    accentColor: Color,
    onCreateFolder: () -> Unit,
    onAddWidget: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = onCreateFolder,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Text(
                stringResource(R.string.folder_create),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        Surface(
            onClick = onAddWidget,
            shape = RoundedCornerShape(14.dp),
            color = accentColor.copy(alpha = 0.25f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Add, null, tint = accentColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.add_widget),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelMedium
                )
            }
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
    onEditDockRole: (String) -> Unit,
    onMoveDockSlot: (Int, Int) -> Unit
) {
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragAccumX by remember { mutableStateOf(0f) }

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
            dockSlots.take(4).forEachIndexed { index, slot ->
                Box(
                    modifier = Modifier.pointerInput(index, dockSlots.size) {
                        detectDragGestures(
                            onDragStart = {
                                draggingIndex = index
                                dragAccumX = 0f
                            },
                            onDragEnd = {
                                val from = draggingIndex
                                if (from != null) {
                                    val deltaSlots = (dragAccumX / 150f).roundToInt()
                                    val target = (from + deltaSlots).coerceIn(0, (dockSlots.size - 1).coerceAtLeast(0))
                                    if (target != from) onMoveDockSlot(from, target)
                                }
                                draggingIndex = null
                                dragAccumX = 0f
                            },
                            onDragCancel = {
                                draggingIndex = null
                                dragAccumX = 0f
                            },
                            onDrag = { change, dragAmount ->
                                if (abs(dragAmount.x) > abs(dragAmount.y)) {
                                    change.consume()
                                    dragAccumX += dragAmount.x
                                }
                            }
                        )
                    }
                ) {
                    DockSlotItem(
                        slot = slot,
                        record = slot.packageName?.let { packageName ->
                            apps.firstOrNull { it.info.packageName == packageName }
                        },
                        unreadBadges = unreadBadges,
                        accentColor = accentColor,
                        sensorPitch = sensorPitch,
                        sensorRoll = sensorRoll,
                        onAppClick = onAppClick,
                        onEditDockRole = onEditDockRole
                    )
                }
            }
            DrawerDockItem(onOpenDrawer, onOpenVault)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockSlotItem(
    slot: DockSlot,
    record: LoadedAppRecord?,
    unreadBadges: Map<String, Int>,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onAppClick: (LoadedAppRecord) -> Unit,
    onEditDockRole: (String) -> Unit
) {
    val context = LocalContext.current
    val label = record?.info?.label ?: slot.role.replaceFirstChar { it.uppercase() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics { contentDescription = label }
            .combinedClickable(
                onClick = {
                    runCatching {
                        when {
                            record != null -> onAppClick(record)
                            slot.packageName == null -> launchDockRole(context, slot.role)
                        }
                    }
                },
                onLongClick = { onEditDockRole(slot.role) }
            )
    ) {
        DockSlotIcon(record, label, accentColor, sensorPitch, sensorRoll, unreadBadges)
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DockSlotIcon(
    record: LoadedAppRecord?,
    label: String,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    unreadBadges: Map<String, Int>
) {
    if (record != null) {
        GlassAppIcon(
            packageName = record.info.packageName,
            drawable = record.drawable,
            dominantHue = record.dominantHue,
            packStyle = IconPackStyle.VIVID_GLASS,
            override = null,
            parallaxEnabled = true,
            sensorPitch = sensorPitch,
            sensorRoll = sensorRoll,
            size = 52.dp,
            unreadCount = unreadBadges[record.info.packageName] ?: 0
        )
    } else {
        Box(
            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                .background(accentColor.copy(alpha = 0.20f))
                .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) { Text(label.take(1), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) }
    }
}

private fun launchDockRole(context: android.content.Context, role: String) {
    when (role) {
        "dialer" -> context.startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        "messages" -> context.startActivity(
            Intent(
                Intent.ACTION_MAIN
            ).addCategory(Intent.CATEGORY_APP_MESSAGING).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        "browser" -> context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        "camera" -> context.startActivity(
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerDockItem(onOpenDrawer: () -> Unit, onOpenVault: () -> Unit) {
    val drawerLabel = stringResource(R.string.nav_drawer)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics { contentDescription = drawerLabel }
            .combinedClickable(onClick = onOpenDrawer, onLongClick = onOpenVault)
    ) {
        Box(
            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) { Text("▦", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(4.dp))
        Text(drawerLabel, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall)
    }
}
