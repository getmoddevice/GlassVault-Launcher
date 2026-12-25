package com.getmoddevice.glassvaultlauncher.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current
    val flashlightPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onTileClick("flashlight")
    }
    fun handleTileClick(tileId: String) {
        if (tileId == "flashlight" &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
        ) {
            flashlightPermissionLauncher.launch(Manifest.permission.CAMERA)
        } else {
            onTileClick(tileId)
        }
    }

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
                Text(stringResource(R.string.cc_theme_label), style = MaterialTheme.typography.labelLarge, color = accentColor)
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
                                        color = Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectCustomAccent(hex) }
                            )
                        }
                    }
                }

                Text(stringResource(R.string.cc_layout_label), style = MaterialTheme.typography.labelLarge, color = accentColor)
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
            TileDef("wifi", stringResource(R.string.tile_wifi), Icons.Rounded.Wifi, tilesState.wifiEnabled),
            TileDef("bluetooth", stringResource(R.string.tile_bluetooth), Icons.Rounded.Bluetooth, tilesState.bluetoothEnabled),
            TileDef("data", stringResource(R.string.tile_mobile_data), Icons.Rounded.SignalCellularAlt, tilesState.mobileDataEnabled),
            TileDef("flashlight", stringResource(R.string.tile_flashlight), Icons.Rounded.FlashlightOn, tilesState.flashlightEnabled),
            TileDef("dnd", stringResource(R.string.tile_dnd), Icons.Rounded.DoNotDisturbOn, tilesState.dndEnabled),
            TileDef("rotation", stringResource(R.string.tile_rotation), Icons.Rounded.ScreenRotation, tilesState.autoRotateEnabled),
            TileDef("battery", stringResource(R.string.tile_battery), Icons.Rounded.BatterySaver, tilesState.batterySaverEnabled),
            TileDef("hotspot", stringResource(R.string.tile_hotspot), Icons.Rounded.WifiTethering, tilesState.hotspotEnabled)
        )

        when (preferences.controlCenterLayout) {
            ControlCenterLayout.COMPACT_GRID -> {
                ControlTilesGrid(tiles, accentColor, isCapsule = false, onTileClick = { handleTileClick(it) })
                SlidersSection(tilesState, accentColor, onBrightnessChange, onVolumeChange)
            }
            ControlCenterLayout.SLIDERS_FIRST -> {
                SlidersSection(tilesState, accentColor, onBrightnessChange, onVolumeChange)
                ControlTilesGrid(tiles, accentColor, isCapsule = false, onTileClick = { handleTileClick(it) })
            }
            ControlCenterLayout.CAPSULE_DOCK -> {
                ControlTilesGrid(tiles, accentColor, isCapsule = true, onTileClick = { handleTileClick(it) })
                SlidersSection(tilesState, accentColor, onBrightnessChange, onVolumeChange)
            }
        }
    }
}

private data class TileDef(
    val id: String,
    val label: String,
    val icon: ImageVector,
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
                        color = if (tile.active) accentColor.copy(alpha = 0.28f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (tile.active) accentColor else Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.label,
                                tint = if (tile.active) accentColor else Color(0xFFF8FAFC)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tile.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (tile.active) FontWeight.Bold else FontWeight.Medium,
                                color = Color(0xFFF8FAFC),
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
                Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = accentColor)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.slider_brightness)} (${(tilesState.brightness * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFF8FAFC)
                )
            }
            Slider(
                value = tilesState.brightness,
                onValueChange = onBrightnessChange,
                valueRange = 0.05f..1f,
                colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor, inactiveTrackColor = Color.White.copy(alpha = 0.25f))
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = accentColor)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.slider_volume)} (${(tilesState.volume * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFF8FAFC)
                )
            }
            Slider(
                value = tilesState.volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor, inactiveTrackColor = Color.White.copy(alpha = 0.25f))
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
