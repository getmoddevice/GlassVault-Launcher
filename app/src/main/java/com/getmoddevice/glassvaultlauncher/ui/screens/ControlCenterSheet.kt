package com.getmoddevice.glassvaultlauncher.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterLayout
import com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterTheme
import com.getmoddevice.glassvaultlauncher.domain.model.ControlTilesState
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassCard

@Composable
fun ControlCenterScreen(
    preferences: LauncherPreferences,
    tilesState: ControlTilesState,
    accentColor: Color,
    onSelectTheme: (ControlCenterTheme) -> Unit,
    onSelectCustomAccent: (Long) -> Unit,
    onSelectLayout: (ControlCenterLayout) -> Unit,
    onTileClick: (String) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val customPalette = listOf(0xFF38BDF8L, 0xFF10B981L, 0xFFF43F5EL, 0xFFA855F7L, 0xFFF59E0BL, 0xFFEC4899L)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.cc_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Theme & Layout controls
        GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.cc_theme_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ControlCenterTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = preferences.controlCenterTheme == theme,
                            onClick = { onSelectTheme(theme) },
                            label = { Text(controlThemeLabel(theme)) }
                        )
                    }
                }
                if (preferences.controlCenterTheme == ControlCenterTheme.CUSTOM_ACCENT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        customPalette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (preferences.customAccentHex == hex) 3.dp else 1.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectCustomAccent(hex) }
                            )
                        }
                    }
                }

                Text(
                    stringResource(R.string.cc_layout_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ControlCenterLayout.entries.forEach { layout ->
                        FilterChip(
                            selected = preferences.controlCenterLayout == layout,
                            onClick = { onSelectLayout(layout) },
                            label = {
                                Text(
                                    when (layout) {
                                        ControlCenterLayout.COMPACT_GRID -> stringResource(R.string.cc_layout_compact)
                                        ControlCenterLayout.SLIDERS_FIRST -> stringResource(R.string.cc_layout_sliders)
                                        ControlCenterLayout.CAPSULE_DOCK -> stringResource(R.string.cc_layout_capsule)
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }

        val tiles = listOf(
            TileDef("wifi", stringResource(R.string.tile_wifi), R.drawable.ic_control_wifi, tilesState.wifiEnabled),
            TileDef(
                "bluetooth",
                stringResource(R.string.tile_bluetooth),
                R.drawable.ic_control_bluetooth,
                tilesState.bluetoothEnabled
            ),
            TileDef(
                "data",
                stringResource(R.string.tile_mobile_data),
                R.drawable.ic_control_cellular,
                tilesState.mobileDataEnabled
            ),
            TileDef(
                "flashlight",
                stringResource(R.string.tile_flashlight),
                R.drawable.ic_control_flashlight,
                tilesState.flashlightEnabled
            ),
            TileDef("dnd", stringResource(R.string.tile_dnd), R.drawable.ic_control_dnd, tilesState.dndEnabled),
            TileDef(
                "rotation",
                stringResource(R.string.tile_rotation),
                R.drawable.ic_control_rotation,
                tilesState.autoRotateEnabled
            ),
            TileDef(
                "battery",
                stringResource(R.string.tile_battery),
                R.drawable.ic_control_battery,
                tilesState.batterySaverEnabled
            ),
            TileDef(
                "hotspot",
                stringResource(R.string.tile_hotspot),
                R.drawable.ic_control_hotspot,
                tilesState.hotspotEnabled
            )
        )

        when (preferences.controlCenterLayout) {
            ControlCenterLayout.COMPACT_GRID -> {
                ControlTilesGrid(tiles, accentColor, isCapsule = false, onTileClick = onTileClick)
                SlidersSection(tilesState, accentColor, onBrightnessChange, onVolumeChange)
            }
            ControlCenterLayout.SLIDERS_FIRST -> {
                SlidersSection(tilesState, accentColor, onBrightnessChange, onVolumeChange)
                ControlTilesGrid(tiles, accentColor, isCapsule = false, onTileClick = onTileClick)
            }
            ControlCenterLayout.CAPSULE_DOCK -> {
                ControlTilesGrid(tiles, accentColor, isCapsule = true, onTileClick = onTileClick)
                SlidersSection(tilesState, accentColor, onBrightnessChange, onVolumeChange)
            }
        }
    }
}

private data class TileDef(
    val id: String,
    val label: String,
    val iconResId: Int,
    val active: Boolean
)

@Composable
private fun ControlTilesGrid(
    tiles: List<TileDef>,
    accentColor: Color,
    isCapsule: Boolean,
    onTileClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { tile ->
                    val shape = if (isCapsule) RoundedCornerShape(50) else RoundedCornerShape(20.dp)
                    Surface(
                        onClick = { onTileClick(tile.id) },
                        shape = shape,
                        color = if (tile.active) {
                            accentColor.copy(alpha = 0.28f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.80f)
                        },
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(
                            1.dp,
                            if (tile.active) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(tile.iconResId),
                                contentDescription = tile.label,
                                tint = if (tile.active) accentColor else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tile.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (tile.active) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlidersSection(
    tilesState: ControlTilesState,
    accentColor: Color,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_control_brightness), contentDescription = null, tint = accentColor)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.slider_brightness)} (${(tilesState.brightness * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Slider(
                value = tilesState.brightness,
                onValueChange = onBrightnessChange,
                valueRange = 0.05f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                )
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_control_volume), contentDescription = null, tint = accentColor)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.slider_volume)} (${(tilesState.volume * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Slider(
                value = tilesState.volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                )
            )
        }
    }
}

@Composable
fun controlThemeLabel(theme: ControlCenterTheme): String = when (theme) {
    ControlCenterTheme.AURORA_CYAN -> stringResource(R.string.cc_theme_aurora)
    ControlCenterTheme.EMERALD_GLASS -> stringResource(R.string.cc_theme_emerald)
    ControlCenterTheme.SUNSET_CORAL -> stringResource(R.string.cc_theme_sunset)
    ControlCenterTheme.ROYAL_VIOLET -> stringResource(R.string.cc_theme_violet)
    ControlCenterTheme.OBSIDIAN_CLEAR -> stringResource(R.string.cc_theme_obsidian)
    ControlCenterTheme.CUSTOM_ACCENT -> stringResource(R.string.cc_theme_custom)
}
