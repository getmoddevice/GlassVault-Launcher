package com.getmoddevice.glassvaultlauncher.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.DisguisePreset
import com.getmoddevice.glassvaultlauncher.domain.model.DrawerLayoutMode
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.service.LoadedAppRecord
import com.getmoddevice.glassvaultlauncher.ui.components.GlassAppIcon
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassCard
import kotlinx.coroutines.launch

@Composable
internal fun DrawerModeView(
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
    var filterTab by remember { mutableIntStateOf(0) }
    val hasWorkApps = remember(visibleApps) { visibleApps.any { it.isWorkProfile } }
    val filteredApps = remember(visibleApps, recentPackages, filterTab) {
        when (filterTab) {
            1 -> recentPackages.mapNotNull { packageName ->
                visibleApps.firstOrNull { it.info.packageName == packageName }
            }
            2 -> visibleApps.filter { it.isWorkProfile }
            else -> visibleApps
        }
    }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val letters = remember(filteredApps) {
        filteredApps.mapNotNull { it.info.label.firstOrNull()?.uppercaseChar() }.distinct().sorted()
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        DrawerSearchBar(query, onQueryChange, onClose)
        Spacer(Modifier.height(8.dp))
        DrawerFilterActions(
            filterTab,
            hasWorkApps,
            query,
            onSelectTab = { filterTab = it },
            onOpenVault,
            onOpenSettings
        )
        Spacer(Modifier.height(8.dp))
        if (filteredApps.isEmpty()) {
            EmptyDrawerState()
        } else if (preferences.drawerLayoutMode == DrawerLayoutMode.HORIZONTAL) {
            HorizontalDrawerPages(
                modifier = Modifier.weight(1f),
                apps = filteredApps,
                unreadBadges = unreadBadges,
                preferences = preferences,
                accentColor = accentColor,
                sensorPitch = sensorPitch,
                sensorRoll = sensorRoll,
                onAppClick = onAppClick,
                onAppLongPress = onAppLongPress
            )
        } else {
            VerticalDrawerGrid(
                modifier = Modifier.weight(1f),
                apps = filteredApps,
                letters = letters,
                query = query,
                gridState = gridState,
                scope = scope,
                unreadBadges = unreadBadges,
                preferences = preferences,
                accentColor = accentColor,
                sensorPitch = sensorPitch,
                sensorRoll = sensorRoll,
                onAppClick = onAppClick,
                onAppLongPress = onAppLongPress
            )
        }
    }
}

@Composable
private fun DrawerSearchBar(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    stringResource(R.string.search_apps_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            onClick = onClose,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.action_close),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@Composable
private fun DrawerFilterActions(
    selectedTab: Int,
    hasWorkApps: Boolean,
    query: String,
    onSelectTab: (Int) -> Unit,
    onOpenVault: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        FilterChip(selected = selectedTab == 0, onClick = {
            onSelectTab(0)
        }, label = { Text(stringResource(R.string.drawer_tab_all)) })
        FilterChip(selected = selectedTab == 1, onClick = {
            onSelectTab(1)
        }, label = { Text(stringResource(R.string.drawer_tab_recent)) })
        if (hasWorkApps) {
            FilterChip(selected = selectedTab == 2, onClick = {
                onSelectTab(2)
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
}

@Composable
private fun EmptyDrawerState() {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.no_apps_found), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun HorizontalDrawerPages(
    modifier: Modifier,
    apps: List<LoadedAppRecord>,
    unreadBadges: Map<String, Int>,
    preferences: LauncherPreferences,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onAppClick: (LoadedAppRecord) -> Unit,
    onAppLongPress: (LoadedAppRecord) -> Unit
) {
    val pages = apps.chunked(16).ifEmpty { listOf(emptyList()) }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    HorizontalPager(state = pagerState, modifier = modifier) { page ->
        DrawerAppsGrid(
            apps = pages[page],
            unreadBadges = unreadBadges,
            preferences = preferences,
            sensorPitch = sensorPitch,
            sensorRoll = sensorRoll,
            modifier = Modifier.fillMaxSize(),
            state = rememberLazyGridState(),
            onAppClick = onAppClick,
            onAppLongPress = onAppLongPress
        )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        repeat(pages.size) { page ->
            Box(
                modifier = Modifier.padding(4.dp).size(if (pagerState.currentPage == page) 8.dp else 6.dp)
                    .clip(CircleShape)
                    .background(
                        if (pagerState.currentPage == page) {
                            accentColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        }
                    )
            )
        }
    }
}

@Composable
private fun VerticalDrawerGrid(
    modifier: Modifier,
    apps: List<LoadedAppRecord>,
    letters: List<Char>,
    query: String,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    scope: kotlinx.coroutines.CoroutineScope,
    unreadBadges: Map<String, Int>,
    preferences: LauncherPreferences,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onAppClick: (LoadedAppRecord) -> Unit,
    onAppLongPress: (LoadedAppRecord) -> Unit
) {
    Row(modifier = modifier.fillMaxWidth()) {
        DrawerAppsGrid(
            apps = apps,
            unreadBadges = unreadBadges,
            preferences = preferences,
            sensorPitch = sensorPitch,
            sensorRoll = sensorRoll,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            state = gridState,
            onAppClick = onAppClick,
            onAppLongPress = onAppLongPress
        )
        if (letters.size > 3 && query.isBlank()) {
            AlphabetRail(letters, apps, accentColor) { index -> scope.launch { gridState.animateScrollToItem(index) } }
        }
    }
}

@Composable
private fun DrawerAppsGrid(
    apps: List<LoadedAppRecord>,
    unreadBadges: Map<String, Int>,
    preferences: LauncherPreferences,
    sensorPitch: Float,
    sensorRoll: Float,
    modifier: Modifier,
    onAppClick: (LoadedAppRecord) -> Unit,
    onAppLongPress: (LoadedAppRecord) -> Unit,
    state: androidx.compose.foundation.lazy.grid.LazyGridState
) {
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
    ) {
        items(apps, key = { "${it.info.packageName}:${it.isWorkProfile}" }) { record ->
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
}

@Composable
private fun AlphabetRail(
    letters: List<Char>,
    apps: List<LoadedAppRecord>,
    accentColor: Color,
    onSelectIndex: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxHeight().padding(start = 4.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        letters.forEach { letter ->
            Text(
                text = letter.toString(),
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable {
                    val index = apps.indexOfFirst { it.info.label.startsWith(letter, ignoreCase = true) }
                    if (index >= 0) onSelectIndex(index)
                }.padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppGridItem(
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
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

internal fun effectiveAppLabel(original: String, override: AppOverride?): String = when {
    override == null -> original
    override.customLabel.isNotBlank() -> override.customLabel
    else -> when (override.disguisePreset) {
        DisguisePreset.NOTES -> "Notes"
        DisguisePreset.CALCULATOR -> "Calculator"
        DisguisePreset.CLOCK -> "Clock"
        DisguisePreset.NONE -> original
    }
}
