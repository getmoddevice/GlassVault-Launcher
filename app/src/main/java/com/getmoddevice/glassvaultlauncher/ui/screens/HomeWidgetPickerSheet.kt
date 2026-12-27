package com.getmoddevice.glassvaultlauncher.ui.screens

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassCard

private data class GroupedWidgetApp(
    val key: String,
    val appLabel: String,
    val packageName: String,
    val providers: List<AppWidgetProviderInfo>
)

@Composable
internal fun HomeWidgetPickerSheet(
    accentColor: Color,
    onDismiss: () -> Unit,
    onPickProvider: (AppWidgetProviderInfo) -> Unit,
    onOpenAppsTab: () -> Unit
) {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    var search by remember { mutableStateOf("") }
    var expandedKey by remember { mutableStateOf<String?>(null) }

    val grouped = remember(manager, search) {
        val pm = context.packageManager
        val q = search.trim().lowercase()
        runCatching { manager.installedProviders }.getOrDefault(emptyList())
            .groupBy { "${it.provider.packageName}:${it.profile}" }
            .map { (key, providers) ->
                val pkg = providers.first().provider.packageName
                val appLabel = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg)
                GroupedWidgetApp(key, appLabel, pkg, providers)
            }
            .filter { group ->
                q.isEmpty() ||
                    group.appLabel.lowercase().contains(q) ||
                    group.providers.any { it.loadLabel(pm).orEmpty().lowercase().contains(q) }
            }
            .sortedBy { it.appLabel.lowercase() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.88f))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WidgetPickerHeader(onDismiss = onDismiss, onOpenAppsTab = onOpenAppsTab)
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(stringResource(R.string.widget_picker_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (search.isBlank() && grouped.isNotEmpty()) {
                    item(key = "featured") {
                        FeaturedWidgetGrid(grouped.take(4), accentColor) { group ->
                            if (group.providers.size == 1) {
                                onPickProvider(group.providers.first())
                            } else {
                                expandedKey = if (expandedKey == group.key) null else group.key
                            }
                        }
                    }
                }
                items(grouped, key = { it.key }) { group ->
                    GroupedWidgetRow(
                        group = group,
                        expanded = expandedKey == group.key,
                        accentColor = accentColor,
                        onToggleExpand = {
                            expandedKey = if (expandedKey == group.key) null else group.key
                        },
                        onPickProvider = onPickProvider
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetPickerHeader(onDismiss: () -> Unit, onOpenAppsTab: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = false,
                onClick = {
                    onDismiss()
                    onOpenAppsTab()
                },
                label = { Text(stringResource(R.string.widget_picker_apps)) }
            )
            FilterChip(
                selected = true,
                onClick = {},
                label = { Text(stringResource(R.string.widget_picker_widgets)) }
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
        }
    }
}

@Composable
private fun FeaturedWidgetGrid(
    groups: List<GroupedWidgetApp>,
    accentColor: Color,
    onSelect: (GroupedWidgetApp) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        groups.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { group ->
                    GlassCard(
                        modifier = Modifier.weight(1f).clickable { onSelect(group) },
                        cornerRadius = 18.dp,
                        accentBorder = accentColor.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                group.appLabel,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "×${group.providers.size}",
                                color = accentColor,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GroupedWidgetRow(
    group: GroupedWidgetApp,
    expanded: Boolean,
    accentColor: Color,
    onToggleExpand: () -> Unit,
    onPickProvider: (AppWidgetProviderInfo) -> Unit
) {
    val context = LocalContext.current
    val pm = context.packageManager
    val appIcon = remember(group.packageName) {
        runCatching { pm.getApplicationIcon(group.packageName).toBitmap(64, 64).asImageBitmap() }.getOrNull()
    }
    GlassCard(cornerRadius = 18.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            GroupedWidgetHeader(group, appIcon, expanded, accentColor, onToggleExpand)
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.providers.forEach { info ->
                        val sizeText = widgetCellLabel(info)
                        val title = info.loadLabel(pm)?.toString().orEmpty().ifBlank { group.appLabel }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .clickable { onPickProvider(info) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                title,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                sizeText,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupedWidgetHeader(
    group: GroupedWidgetApp,
    appIcon: androidx.compose.ui.graphics.ImageBitmap?,
    expanded: Boolean,
    accentColor: Color,
    onToggleExpand: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onToggleExpand() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (appIcon != null) {
            Image(
                bitmap = appIcon,
                contentDescription = group.appLabel,
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Text(group.appLabel.take(1), color = MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            group.appLabel,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = accentColor.copy(alpha = 0.18f)
        ) {
            Text(
                "${group.providers.size}",
                color = accentColor,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Icon(
            if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun widgetCellLabel(info: AppWidgetProviderInfo): String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    val w = info.targetCellWidth.coerceAtLeast(1)
    val h = info.targetCellHeight.coerceAtLeast(1)
    "$w×$h"
} else {
    val w = ((info.minWidth + 30) / 70).coerceAtLeast(1)
    val h = ((info.minHeight + 30) / 70).coerceAtLeast(1)
    "$w×$h"
}

@Composable
internal fun HomeEditModeHint(isEditMode: Boolean, modifier: Modifier = Modifier) {
    if (!isEditMode) return
    Text(
        text = stringResource(R.string.edit_mode_hint),
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier.padding(bottom = 8.dp)
    )
}

@Composable
internal fun GestureManualDialog(onDismiss: () -> Unit) {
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
