package com.getmoddevice.glassvaultlauncher.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Bundle
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.domain.model.AppFilterConfig
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.DisguisePreset
import com.getmoddevice.glassvaultlauncher.domain.model.DockSlot
import com.getmoddevice.glassvaultlauncher.domain.model.DrawerLayoutMode
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.service.InstalledAppsLoader
import com.getmoddevice.glassvaultlauncher.service.LoadedAppRecord
import com.getmoddevice.glassvaultlauncher.ui.components.ClockWidget
import com.getmoddevice.glassvaultlauncher.ui.components.GlassAppIcon
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassCard


import kotlin.math.roundToInt

private fun Modifier.edgeScrims(surface: Color): Modifier = drawWithContent {
    drawContent()
    val top = 36.dp.toPx()
    val bottom = 76.dp.toPx()
    drawRect(Brush.verticalGradient(listOf(surface.copy(alpha = 0.92f), Color.Transparent), 0f, top), Offset.Zero, Size(size.width, top))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, surface.copy(alpha = 0.96f)), size.height - bottom, size.height), Offset(0f, size.height - bottom), Size(size.width, bottom))
}

private data class WidgetState(val id: Int, val x: Int, val y: Int, val w: Int, val h: Int, val label: String)
private fun parseWidgets(raw: List<String>): List<WidgetState> = raw.mapIndexedNotNull { i, s ->
    val p = s.split("|")
    runCatching { WidgetState(p.getOrNull(0)?.toInt() ?: (1000+i), p.getOrNull(1)?.toInt() ?: 20, p.getOrNull(2)?.toInt() ?: (40+i*110), p.getOrNull(3)?.toInt() ?: 280, p.getOrNull(4)?.toInt() ?: 120, p.getOrNull(5) ?: "Widget ${i+1}") }.getOrNull()
}
private fun encodeWidgets(list: List<WidgetState>): List<String> = list.map { "${it.id}|${it.x}|${it.y}|${it.w}|${it.h}|${it.label}" }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeAndDrawerScreen(
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    appFilter: AppFilterConfig,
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
    onSaveOverride: (AppOverride) -> Unit,
    onClearOverride: (String) -> Unit,
    onHidePackage: (String) -> Unit,
    onUpdateDockSlot: (role: String, packageName: String?) -> Unit,
    onUpdateHomeWidgets: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<LoadedAppRecord?>(null) }
    var dockEditRole by remember { mutableStateOf<String?>(null) }

    val visibleApps = remember(apps, preferences.hiddenPackages, preferences.appOverrides, query) {
        apps.filter { rec -> !preferences.hiddenPackages.contains(rec.info.packageName) }
            .filter { rec ->
                if (query.isBlank()) true else {
                    val override = preferences.appOverrides[rec.info.packageName]
                    val effectiveLabel = effectiveAppLabel(rec.info.label, override)
                    effectiveLabel.contains(query, ignoreCase = true) || rec.info.packageName.contains(query, ignoreCase = true)
                }
            }
    }

    if (isDrawerMode) {
        DrawerModeView(
            visibleApps = visibleApps,
            query = query,
            onQueryChange = { query = it },
            preferences = preferences,
            accentColor = accentColor,
            sensorPitch = sensorPitch,
            sensorRoll = sensorRoll,
            onAppClick = { pkg -> InstalledAppsLoader.launchApp(context, pkg) },
            onAppLongPress = { editingApp = it },
            onClose = onCloseDrawer,
            modifier = modifier
        )
    } else {
        HomeModeView(
            apps = apps,
            preferences = preferences,
            accentColor = accentColor,
            sensorPitch = sensorPitch,
            sensorRoll = sensorRoll,
            onOpenDrawer = onOpenDrawer,
            onOpenSettings = onOpenSettings,
            onOpenVault = onOpenVault,
            onEditDockRole = { dockEditRole = it },
            onUpdateHomeWidgets = onUpdateHomeWidgets,
            modifier = modifier
        )
    }

    val target = editingApp
    if (target != null) {
        AppOverrideDialog(
            app = target,
            existing = preferences.appOverrides[target.info.packageName],
            accentColor = accentColor,
            onDismiss = { editingApp = null },
            onSave = { override -> onSaveOverride(override); editingApp = null },
            onReset = { onClearOverride(target.info.packageName); editingApp = null },
            onHideInVault = { onHidePackage(target.info.packageName); editingApp = null }
        )
    }
    val role = dockEditRole
    if (role != null) {
        DockPickerDialog(role = role, apps = apps, accentColor = accentColor, onDismiss = { dockEditRole = null }, onPick = { pkg -> onUpdateDockSlot(role, pkg); dockEditRole = null })
    }
}

@Composable
private fun HomeModeView(
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVault: () -> Unit,
    onEditDockRole: (String) -> Unit,
    onUpdateHomeWidgets: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val homeIsDark = when (preferences.themeMode) {
        com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode.DARK_GLASS -> true
        com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode.LIGHT -> false
        com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val homeOnSurface = if (homeIsDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val appWidgetManager = remember { AppWidgetManager.getInstance(context) }
    val appWidgetHost = remember { AppWidgetHost(context, 1107) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        var listening = false
        fun startHostListening() {
            if (!listening) {
                runCatching { appWidgetHost.startListening() }
                    .onSuccess { listening = true }
            }
        }
        fun stopHostListening() {
            if (listening) {
                runCatching { appWidgetHost.stopListening() }
                listening = false
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> startHostListening()
                Lifecycle.Event.ON_PAUSE -> stopHostListening()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            startHostListening()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopHostListening()
        }
    }
    var widgets by remember(preferences.homeWidgets) { mutableStateOf(parseWidgets(preferences.homeWidgets)) }
    var pendingWidgetId by remember { mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }

    fun addWidgetToHome(appWidgetId: Int) {
        val info = appWidgetManager.getAppWidgetInfo(appWidgetId)
        if (info == null) {
            if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                appWidgetHost.deleteAppWidgetId(pendingWidgetId)
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            }
            return
        }
        val label = info.loadLabel(context.packageManager)?.toString() ?: "Widget"
        val next = widgets + WidgetState(appWidgetId, 24, 60 + widgets.size * 110, 300, 140, label)
        widgets = next
        onUpdateHomeWidgets(encodeWidgets(next))
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    fun discardPendingWidget() {
        if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { appWidgetHost.deleteAppWidgetId(pendingWidgetId) }
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
    }

    val bindWidgetLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            discardPendingWidget()
        } else {
            val id = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
                ?: pendingWidgetId
            if (id == AppWidgetManager.INVALID_APPWIDGET_ID) discardPendingWidget()
            else addWidgetToHome(id)
        }
    }

    val pickWidgetLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            discardPendingWidget()
        } else {
            val id = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
                ?: pendingWidgetId
            if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
                discardPendingWidget()
            } else if (appWidgetManager.getAppWidgetInfo(id) == null) {
                val bind = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                bindWidgetLauncher.launch(bind)
            } else {
                addWidgetToHome(id)
            }
        }
    }

    fun requestAddWidget() {
        val id = appWidgetHost.allocateAppWidgetId()
        pendingWidgetId = id
        val pick = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        }
        pickWidgetLauncher.launch(pick)
    }

    Box(
        modifier = modifier.fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { onOpenSettings() })
            }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
            // Clean home: no clock clutter, no extra pill bars. Settings via long-press empty area.
            Spacer(Modifier.height(8.dp))
            // Free widget canvas (AppWidgetHost). Swipe on empty canvas: up=drawer, down=vault.
            Box(modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    var totalY = 0f
                    var totalX = 0f
                    detectDragGestures(
                        onDragStart = { totalY = 0f; totalX = 0f },
                        onDragEnd = {
                            if (kotlin.math.abs(totalY) > kotlin.math.abs(totalX)) {
                                if (totalY < -140f) onOpenDrawer()
                                else if (totalY > 180f) onOpenVault()
                            }
                        }
                    ) { change, drag ->
                        totalY += drag.y; totalX += drag.x
                        // don't consume until it's clearly a swipe gesture; allows widget drag handles
                        if (kotlin.math.abs(totalY) > 24f && kotlin.math.abs(totalY) > kotlin.math.abs(totalX)) {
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
                                        val hostView = appWidgetHost.createView(ctx, w.id, info)
                                        hostView.setAppWidget(w.id, info)
                                        hostView
                                    },
                                    modifier = Modifier.fillMaxSize().padding(6.dp)
                                )
                            } else {
                                Column(Modifier.padding(12.dp)) {
                                    Text(w.label, color = Color(0xFFF8FAFC), fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(6.dp))
                                    Text(stringResource(R.string.no_widgets), color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Box(
                                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(28.dp).clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.35f))
                                    .pointerInput(w.id) {
                                        detectDragGestures { change, drag -> change.consume(); offsetX += drag.x; offsetY += drag.y }
                                    },
                                contentAlignment = Alignment.Center
                            ) { Text("↕", color = Color.White, style = MaterialTheme.typography.labelSmall) }
                            Row(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(onClick = {
                                    val next = widgets.toMutableList(); next[index] = w.copy(x = offsetX.roundToInt(), y = offsetY.roundToInt()); widgets = next; onUpdateHomeWidgets(encodeWidgets(next))
                                }, color = Color.White.copy(alpha = 0.12f), shape = CircleShape) { Text("OK", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) }
                                Surface(onClick = {
                                    runCatching { appWidgetHost.deleteAppWidgetId(w.id) }
                                    val next = widgets.toMutableList().also { it.removeAt(index) }; widgets = next; onUpdateHomeWidgets(encodeWidgets(next))
                                }, color = Color(0x44FB7185), shape = CircleShape) { Text("×", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) }
                            }
                        }
                    }
                }
                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(4) { Spacer(Modifier.weight(1f)) }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Surface(onClick = { requestAddWidget() }, shape = RoundedCornerShape(14.dp), color = accentColor.copy(alpha = 0.22f)) {
                            Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Add, null, tint = accentColor, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.add_widget), color = homeOnSurface, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
            DockRow(apps = apps, dockSlots = preferences.dockSlots, accentColor = accentColor, sensorPitch = sensorPitch, sensorRoll = sensorRoll, onOpenDrawer = onOpenDrawer, onOpenVault = onOpenVault, onEditDockRole = onEditDockRole)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockRow(
    apps: List<LoadedAppRecord>,
    dockSlots: List<DockSlot>,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onOpenDrawer: () -> Unit,
    onOpenVault: () -> Unit,
    onEditDockRole: (String) -> Unit
) {
    val context = LocalContext.current
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp, accentBorder = accentColor.copy(alpha = 0.35f)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            dockSlots.take(4).forEach { slot ->
                val rec = slot.packageName?.let { pkg -> apps.firstOrNull { it.info.packageName == pkg } }
                val label = rec?.info?.label ?: slot.role.replaceFirstChar { it.uppercase() }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.combinedClickable(
                    onClick = {
                        when {
                            rec != null -> InstalledAppsLoader.launchApp(context, rec.info.packageName)
                            slot.role == "dialer" -> runCatching { context.startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            slot.role == "messages" -> runCatching { context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            slot.role == "browser" -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            slot.role == "camera" -> runCatching { context.startActivity(Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }
                    },
                    onLongClick = { onEditDockRole(slot.role) }
                )) {
                    if (rec != null) {
                        GlassAppIcon(
                            packageName = rec.info.packageName,
                            drawable = rec.drawable,
                            dominantHue = rec.dominantHue,
                            packStyle = com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle.VIVID_GLASS,
                            override = null,
                            parallaxEnabled = true,
                            sensorPitch = sensorPitch,
                            sensorRoll = sensorRoll,
                            size = 52.dp
                        )
                    } else {
                        Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(accentColor.copy(alpha = 0.20f)).border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                            Icon(imageVector = when (slot.role.lowercase()) {
                                "dialer" -> Icons.Rounded.Call
                                "messages" -> Icons.Rounded.Sms
                                "browser" -> Icons.Rounded.Language
                                "camera" -> Icons.Rounded.PhotoCamera
                                else -> Icons.Rounded.Apps
                            }, contentDescription = label, tint = Color(0xFFF8FAFC), modifier = Modifier.size(26.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(label, color = Color(0xFFF8FAFC), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            // drawer handle
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.combinedClickable(onClick = onOpenDrawer, onLongClick = onOpenVault)) {
                Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.12f)).border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Apps, contentDescription = stringResource(R.string.nav_drawer), tint = Color(0xFFF8FAFC), modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.nav_drawer), color = Color(0xFFF8FAFC), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerModeView(
    visibleApps: List<LoadedAppRecord>,
    query: String,
    onQueryChange: (String) -> Unit,
    preferences: LauncherPreferences,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onAppClick: (String) -> Unit,
    onAppLongPress: (LoadedAppRecord) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawerIsDark = when (preferences.themeMode) {
        com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode.DARK_GLASS -> true
        com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode.LIGHT -> false
        com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val drawerSurface = if (drawerIsDark) Color(0xFF05070A) else Color(0xFFF8FAFC)
    val drawerOnSurface = if (drawerIsDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val drawerOnSurfaceSecondary = if (drawerIsDark) Color(0xFFCBD5E1) else Color(0xFF334155)
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.search_apps_hint), color = drawerOnSurfaceSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Surface(onClick = onClose, shape = CircleShape, color = Color.White.copy(alpha = 0.12f)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = drawerOnSurface, modifier = Modifier.padding(10.dp))
            }
        }
        Spacer(Modifier.height(10.dp))

        if (visibleApps.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_apps_found), color = drawerOnSurface)
                }
            }
        } else if (preferences.drawerLayoutMode == DrawerLayoutMode.HORIZONTAL) {
            val pages = visibleApps.chunked(16).ifEmpty { listOf(emptyList()) }
            val pagerState = rememberPagerState(pageCount = { pages.size })
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(top = 28.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize().edgeScrims(drawerSurface)
                ) {
                    items(pages[page], key = { it.info.packageName }) { rec ->
                        AppGridItem(rec, preferences, sensorPitch, sensorRoll, accentColor, onAppClick, onAppLongPress)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(pages.size) { i ->
                    Box(modifier = Modifier.padding(4.dp).size(if (pagerState.currentPage == i) 8.dp else 6.dp).clip(CircleShape).background(if (pagerState.currentPage == i) accentColor else Color.White.copy(alpha = 0.35f)))
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(top = 28.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).edgeScrims(drawerSurface)
            ) {
                items(visibleApps, key = { it.info.packageName }) { rec ->
                    AppGridItem(rec, preferences, sensorPitch, sensorRoll, accentColor, onAppClick, onAppLongPress)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppGridItem(
    rec: LoadedAppRecord,
    preferences: LauncherPreferences,
    sensorPitch: Float,
    sensorRoll: Float,
    accentColor: Color,
    onAppClick: (String) -> Unit,
    onAppLongPress: (LoadedAppRecord) -> Unit
) {
    val override = preferences.appOverrides[rec.info.packageName]
    val displayName = effectiveAppLabel(rec.info.label, override)
    val appIsDark = when (preferences.themeMode) { com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode.DARK_GLASS -> true; com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode.LIGHT -> false; com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode.SYSTEM -> isSystemInDarkTheme() }
    val appTextColor = if (appIsDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = { onAppClick(rec.info.packageName) }, onLongClick = { onAppLongPress(rec) }).padding(vertical = 4.dp)
    ) {
        GlassAppIcon(
            packageName = rec.info.packageName,
            drawable = rec.drawable,
            dominantHue = rec.dominantHue,
            packStyle = preferences.iconPackStyle,
            override = override,
            parallaxEnabled = preferences.parallaxTiltEnabled,
            sensorPitch = sensorPitch,
            sensorRoll = sensorRoll
        )
        Spacer(Modifier.height(6.dp))
        Text(text = displayName, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, color = appTextColor)
    }
}

@OptIn(ExperimentalFoundationApi::class)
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
        title = { Text(stringResource(R.string.choose_dock_app, role.replaceFirstChar { it.uppercase() }), fontWeight = FontWeight.Bold) },
        text = {
            LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(apps.take(60), key = { it.info.packageName }) { rec ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onPick(rec.info.packageName) }.padding(4.dp)) {
                        GlassAppIcon(rec.info.packageName, rec.drawable, rec.dominantHue, com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle.VIVID_GLASS, null, false, 0f, 0f, size = 44.dp)
                        Spacer(Modifier.height(4.dp))
                        Text(rec.info.label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(null) }) { Text(stringResource(R.string.reset_override)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_action)) } }
    )
}

@Composable
private fun AppOverrideDialog(
    app: LoadedAppRecord,
    existing: AppOverride?,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (AppOverride) -> Unit,
    onReset: () -> Unit,
    onHideInVault: () -> Unit
) {
    var customLabel by remember { mutableStateOf(existing?.customLabel.orEmpty()) }
    var customHue by remember { mutableFloatStateOf(existing?.customHue ?: app.dominantHue) }
    var disguise by remember { mutableStateOf(existing?.disguisePreset ?: DisguisePreset.NONE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_override_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(app.info.label, style = MaterialTheme.typography.labelLarge, color = accentColor)
                OutlinedTextField(value = customLabel, onValueChange = { customLabel = it }, label = { Text(stringResource(R.string.custom_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("${stringResource(R.string.disguise_preset)}: ${disguise.id}", color = Color(0xFFF8FAFC))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DisguisePreset.entries.forEach { preset ->
                        FilterChip(selected = disguise == preset, onClick = { disguise = preset }, label = {
                            Text(when (preset) { DisguisePreset.NONE -> stringResource(R.string.disguise_none); DisguisePreset.NOTES -> stringResource(R.string.disguise_notes); DisguisePreset.CALCULATOR -> stringResource(R.string.disguise_calc); DisguisePreset.CLOCK -> stringResource(R.string.disguise_clock) }, maxLines = 1)
                        })
                    }
                }
                Text(stringResource(R.string.hue_value_format, customHue.toInt()), color = Color(0xFFE2E8F0))
                Slider(value = customHue, onValueChange = { customHue = it }, valueRange = 0f..360f)
                OutlinedButton(onClick = onHideInVault, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.hide_in_vault)) }
            }
        },
        confirmButton = { Button(onClick = { onSave(AppOverride(packageName = app.info.packageName, customLabel = customLabel.trim(), customHue = customHue, disguisePreset = disguise, overridePack = existing?.overridePack)) }, colors = ButtonDefaults.buttonColors(containerColor = accentColor)) { Text(stringResource(R.string.save_override)) } },
        dismissButton = { Row { TextButton(onClick = onReset) { Text(stringResource(R.string.reset_override)) }; TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_action)) } } }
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
