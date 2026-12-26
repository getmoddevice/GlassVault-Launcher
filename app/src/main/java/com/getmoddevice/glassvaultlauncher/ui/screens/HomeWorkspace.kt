package com.getmoddevice.glassvaultlauncher.ui.screens

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
    onOpenSettings: () -> Unit,
    onOpenVault: () -> Unit,
    onTriggerLock: () -> Unit,
    onEditDockRole: (String) -> Unit,
    onMoveDockSlot: (Int, Int) -> Unit,
    onUpdateHomeWidgets: (List<String>) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onCreateFolderClick: () -> Unit,
    onWidgetError: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize().pointerInput(preferences.doubleTapLockEnabled) {
            detectTapGestures(
                onLongPress = { onOpenSettings() },
                onDoubleTap = { if (preferences.doubleTapLockEnabled) onTriggerLock() }
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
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
                onOpenDrawer = onOpenDrawer,
                onOpenVault = onOpenVault,
                onCreateFolder = onCreateFolderClick,
                onWidgetStatesChanged = onUpdateHomeWidgets,
                onWidgetError = onWidgetError
            )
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
    onOpenDrawer: () -> Unit,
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

    val requestAddWidget = rememberWidgetAddAction(context, manager, host, onWidgetError) { appWidgetId, label ->
        val next = widgets + WidgetState(appWidgetId, 24, 60 + widgets.size * 110, 300, 140, label)
        widgets = next
        onWidgetStatesChanged(encodeWidgets(next))
    }

    Box(
        modifier = modifier.fillMaxWidth().pointerInput(Unit) {
            var totalY = 0f
            var totalX = 0f
            detectDragGestures(
                onDragStart = {
                    totalY = 0f
                    totalX = 0f
                },
                onDragEnd = {
                    if (abs(totalY) > abs(totalX)) {
                        if (totalY < -140f) onOpenDrawer() else if (totalY > 180f) onOpenVault()
                    }
                }
            ) { change, drag ->
                totalY += drag.y
                totalX += drag.x
                if (abs(totalY) > 24f && abs(totalY) > abs(totalX)) change.consume()
            }
        }
    ) {
        if (widgets.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.68f),
                modifier = Modifier.align(Alignment.TopStart).padding(top = 18.dp, end = 44.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_access_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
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
        WorkspaceActions(accentColor, onCreateFolder, requestAddWidget, Modifier.align(Alignment.BottomEnd))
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
private fun rememberWidgetAddAction(
    context: android.content.Context,
    manager: AppWidgetManager,
    host: AppWidgetHost,
    onWidgetError: () -> Unit,
    onWidgetAdded: (Int, String) -> Unit
): () -> Unit {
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
    val pickWidgetLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            val appWidgetId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
            if (appWidgetId == -1) return@rememberLauncherForActivityResult
            if (result.resultCode != Activity.RESULT_OK) {
                runCatching { host.deleteAppWidgetId(appWidgetId) }
                pendingWidgetId = -1
                return@rememberLauncherForActivityResult
            }
            val info = manager.getAppWidgetInfo(appWidgetId)
            if (info == null) {
                val provider = data?.getParcelableExtra<android.content.ComponentName>(
                    AppWidgetManager.EXTRA_APPWIDGET_PROVIDER
                )
                if (provider == null) {
                    runCatching { host.deleteAppWidgetId(appWidgetId) }
                    pendingWidgetId = -1
                    onWidgetError()
                } else {
                    val bind = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
                    }
                    bindWidgetLauncher.launch(bind)
                }
            } else {
                pendingWidgetId = -1
                finalizeWidget(appWidgetId)
            }
        }

    return {
        runCatching {
            val id = host.allocateAppWidgetId()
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
