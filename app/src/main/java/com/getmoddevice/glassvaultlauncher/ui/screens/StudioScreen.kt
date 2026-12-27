package com.getmoddevice.glassvaultlauncher.ui.screens

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.domain.model.AppFilterConfig
import com.getmoddevice.glassvaultlauncher.domain.model.ClockStyle
import com.getmoddevice.glassvaultlauncher.domain.model.GlassTintPreset
import com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.domain.model.LockAnimationStyle
import com.getmoddevice.glassvaultlauncher.domain.model.MeshPreset
import com.getmoddevice.glassvaultlauncher.service.LauncherDeviceAdminReceiver
import com.getmoddevice.glassvaultlauncher.ui.components.BuiltInWallpaper
import com.getmoddevice.glassvaultlauncher.ui.components.BuiltInWallpapers
import com.getmoddevice.glassvaultlauncher.ui.components.ClockWidget
import com.getmoddevice.glassvaultlauncher.ui.components.GlassAppIcon
import com.getmoddevice.glassvaultlauncher.ui.components.WallpaperApplyTarget
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassCard

@Composable
fun StudioScreen(
    preferences: LauncherPreferences,
    appFilter: AppFilterConfig,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onSelectIconPack: (IconPackStyle) -> Unit,
    onSelectGlassTint: (GlassTintPreset) -> Unit,
    onToggleParallax: (Boolean) -> Unit,
    onImportAppFilter: (Uri) -> Unit,
    onSelectHomeMesh: (MeshPreset) -> Unit,
    onSelectLockMesh: (MeshPreset) -> Unit,
    onSelectHomeWallpaper: (String?) -> Unit,
    onSelectLockWallpaper: (String?) -> Unit,
    onApplySystemWallpaper: (String?, WallpaperApplyTarget) -> Unit,
    onHomeBlurChange: (Float) -> Unit,
    onLockBlurChange: (Float) -> Unit,
    onSelectClockStyle: (ClockStyle) -> Unit,
    onSelectLockAnim: (LockAnimationStyle) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onPreviewLock: () -> Unit,
    isDeviceAdminActive: Boolean,
    onSelectCcTheme: (com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterTheme) -> Unit,
    onSelectCustomAccent: (Long) -> Unit,
    onSelectCcLayout: (com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterLayout) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val homePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onSelectHomeWallpaper(uri.toString())
        }
    }
    val lockPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onSelectLockWallpaper(uri.toString())
        }
    }
    val xmlPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportAppFilter(uri)
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            stringResource(R.string.studio_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        IconPackSettingsCard(
            preferences,
            appFilter,
            accentColor,
            sensorPitch,
            sensorRoll,
            onSelectIconPack,
            onSelectGlassTint,
            onToggleParallax,
            onImportAppFilter = { xmlPicker.launch(arrayOf("text/xml", "application/xml")) }
        )
        ControlCenterSettingsCard(preferences, accentColor, onSelectCcTheme, onSelectCcLayout)
        StudioWallpaperAndLockSection(
            preferences = preferences,
            accentColor = accentColor,
            isDeviceAdminActive = isDeviceAdminActive,
            onPickHomeGallery = { homePicker.launch(arrayOf("image/*")) },
            onPickLockGallery = { lockPicker.launch(arrayOf("image/*")) },
            onSelectHomeMesh = onSelectHomeMesh,
            onSelectLockMesh = onSelectLockMesh,
            onSelectHomeWallpaper = onSelectHomeWallpaper,
            onSelectLockWallpaper = onSelectLockWallpaper,
            onApplySystemWallpaper = onApplySystemWallpaper,
            onHomeBlurChange = onHomeBlurChange,
            onLockBlurChange = onLockBlurChange,
            onSelectClockStyle = onSelectClockStyle,
            onSelectLockAnim = onSelectLockAnim,
            onToggleReducedMotion = onToggleReducedMotion,
            onPreviewLock = onPreviewLock
        )
    }
}

@Composable
private fun StudioWallpaperAndLockSection(
    preferences: LauncherPreferences,
    accentColor: Color,
    isDeviceAdminActive: Boolean,
    onPickHomeGallery: () -> Unit,
    onPickLockGallery: () -> Unit,
    onSelectHomeMesh: (MeshPreset) -> Unit,
    onSelectLockMesh: (MeshPreset) -> Unit,
    onSelectHomeWallpaper: (String?) -> Unit,
    onSelectLockWallpaper: (String?) -> Unit,
    onApplySystemWallpaper: (String?, WallpaperApplyTarget) -> Unit,
    onHomeBlurChange: (Float) -> Unit,
    onLockBlurChange: (Float) -> Unit,
    onSelectClockStyle: (ClockStyle) -> Unit,
    onSelectLockAnim: (LockAnimationStyle) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onPreviewLock: () -> Unit
) {
    BuiltInWallpaperGalleryCard(
        preferences = preferences,
        accentColor = accentColor,
        onApplyInApp = { uri, target ->
            when (target) {
                WallpaperApplyTarget.HOME -> onSelectHomeWallpaper(uri)
                WallpaperApplyTarget.LOCK -> onSelectLockWallpaper(uri)
                WallpaperApplyTarget.BOTH -> {
                    onSelectHomeWallpaper(uri)
                    onSelectLockWallpaper(uri)
                }
            }
        },
        onApplySystem = onApplySystemWallpaper,
        onClearToMesh = {
            onSelectHomeWallpaper(null)
            onSelectLockWallpaper(null)
        }
    )
    WallpaperConfigCard(
        title = stringResource(R.string.wallpaper_home),
        selectedMesh = preferences.homeMeshPreset,
        blurRadius = preferences.homeBlurRadius,
        accentColor = accentColor,
        onPickGallery = onPickHomeGallery,
        onSelectMesh = onSelectHomeMesh,
        onBlurChange = onHomeBlurChange
    )
    WallpaperConfigCard(
        title = stringResource(R.string.wallpaper_lock),
        selectedMesh = preferences.lockMeshPreset,
        blurRadius = preferences.lockBlurRadius,
        accentColor = accentColor,
        onPickGallery = onPickLockGallery,
        onSelectMesh = onSelectLockMesh,
        onBlurChange = onLockBlurChange
    )
    SystemWallpaperActions(preferences, onApplySystemWallpaper)
    DeviceAdminLockCard(isDeviceAdminActive = isDeviceAdminActive, accentColor = accentColor)
    ClockAndLockSettingsCard(
        preferences,
        accentColor,
        onSelectClockStyle,
        onSelectLockAnim,
        onToggleReducedMotion,
        onPreviewLock
    )
}

@Composable
private fun IconPackSettingsCard(
    preferences: LauncherPreferences,
    appFilter: AppFilterConfig,
    accentColor: Color,
    sensorPitch: Float,
    sensorRoll: Float,
    onSelectIconPack: (IconPackStyle) -> Unit,
    onSelectGlassTint: (GlassTintPreset) -> Unit,
    onToggleParallax: (Boolean) -> Unit,
    onImportAppFilter: () -> Unit
) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.45f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.icon_pack_title),
                style = MaterialTheme.typography.titleMedium,
                color = accentColor
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                sampleIconPackages().forEach { (packageName, hue) ->
                    GlassAppIcon(
                        packageName = packageName,
                        drawable = null,
                        dominantHue = hue,
                        packStyle = preferences.iconPackStyle,
                        override = null,
                        parallaxEnabled = preferences.parallaxTiltEnabled,
                        sensorPitch = sensorPitch,
                        sensorRoll = sensorRoll,
                        size = 54.dp
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconPackStyle.entries.forEach { pack ->
                    FilterChip(
                        selected = preferences.iconPackStyle == pack,
                        onClick = { onSelectIconPack(pack) },
                        label = { Text(iconPackLabel(pack)) }
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassTintPreset.entries.forEach { tint ->
                    FilterChip(
                        selected = preferences.glassTintPreset == tint,
                        onClick = { onSelectGlassTint(tint) },
                        label = { Text(glassTintLabel(tint)) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.parallax_tilt_label), modifier = Modifier.weight(1f))
                Switch(checked = preferences.parallaxTiltEnabled, onCheckedChange = onToggleParallax)
            }
            OutlinedButton(onClick = onImportAppFilter, modifier = Modifier.fillMaxWidth()) {
                Icon(painterResource(R.drawable.ic_studio_upload), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.import_appfilter))
            }
            Text(
                stringResource(R.string.appfilter_loaded, appFilter.mappings.size),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun sampleIconPackages(): List<Pair<String, Float>> = listOf(
    "com.android.dialer" to 145f,
    "com.android.camera2" to 25f,
    "com.android.chrome" to 205f,
    "com.getmoddevice.vault" to 275f
)

@Composable
private fun ControlCenterSettingsCard(
    preferences: LauncherPreferences,
    accentColor: Color,
    onSelectTheme: (com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterTheme) -> Unit,
    onSelectLayout: (com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterLayout) -> Unit
) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.45f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.cc_theme_label),
                style = MaterialTheme.typography.titleMedium,
                color = accentColor
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = preferences.controlCenterTheme == theme,
                        onClick = { onSelectTheme(theme) },
                        label = { Text(controlThemeLabel(theme)) }
                    )
                }
            }
            Text(
                stringResource(R.string.cc_layout_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterLayout.entries.forEach { layout ->
                    FilterChip(
                        selected = preferences.controlCenterLayout == layout,
                        onClick = { onSelectLayout(layout) },
                        label = { Text(layout.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BuiltInWallpaperGalleryCard(
    preferences: LauncherPreferences,
    accentColor: Color,
    onApplyInApp: (String, WallpaperApplyTarget) -> Unit,
    onApplySystem: (String, WallpaperApplyTarget) -> Unit,
    onClearToMesh: () -> Unit
) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.45f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.builtin_wallpapers_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor
                )
                OutlinedButton(
                    onClick = onClearToMesh,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(stringResource(R.string.wallpaper_use_mesh), style = MaterialTheme.typography.labelSmall)
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BuiltInWallpapers.all.forEach { wp ->
                    BuiltInWallpaperTile(
                        wallpaper = wp,
                        isSelectedHome = preferences.homeWallpaperUri == wp.uriString,
                        isSelectedLock = preferences.lockWallpaperUri == wp.uriString,
                        accentColor = accentColor,
                        onApply = { target ->
                            onApplyInApp(wp.uriString, target)
                            onApplySystem(wp.uriString, target)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BuiltInWallpaperTile(
    wallpaper: BuiltInWallpaper,
    isSelectedHome: Boolean,
    isSelectedLock: Boolean,
    accentColor: Color,
    onApply: (WallpaperApplyTarget) -> Unit
) {
    val selected = isSelectedHome || isSelectedLock
    Column(
        modifier = Modifier.width(128.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable { onApply(WallpaperApplyTarget.BOTH) }
        ) {
            Image(
                painter = painterResource(id = wallpaper.drawableResId),
                contentDescription = stringResource(wallpaper.titleResId),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Text(
            text = stringResource(wallpaper.titleResId),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            SmallApplyPill(R.string.wallpaper_apply_home, Modifier.weight(1f)) {
                onApply(WallpaperApplyTarget.HOME)
            }
            SmallApplyPill(R.string.wallpaper_apply_lock, Modifier.weight(1f)) {
                onApply(WallpaperApplyTarget.LOCK)
            }
            SmallApplyPill(R.string.wallpaper_apply_both, Modifier.weight(1f)) {
                onApply(WallpaperApplyTarget.BOTH)
            }
        }
    }
}

@Composable
private fun SmallApplyPill(labelResId: Int, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
    ) {
        Text(stringResource(labelResId), style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun SystemWallpaperActions(
    preferences: LauncherPreferences,
    onApplySystemWallpaper: (String?, WallpaperApplyTarget) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = preferences.homeWallpaperUri != null,
                onClick = { onApplySystemWallpaper(preferences.homeWallpaperUri, WallpaperApplyTarget.HOME) },
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.apply_system_home_wallpaper), maxLines = 1) }
            Button(
                enabled = preferences.lockWallpaperUri != null,
                onClick = { onApplySystemWallpaper(preferences.lockWallpaperUri, WallpaperApplyTarget.LOCK) },
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.apply_system_lock_wallpaper), maxLines = 1) }
        }
        OutlinedButton(
            enabled = preferences.homeWallpaperUri != null || preferences.lockWallpaperUri != null,
            onClick = {
                val uri = preferences.homeWallpaperUri ?: preferences.lockWallpaperUri
                onApplySystemWallpaper(uri, WallpaperApplyTarget.BOTH)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.apply_system_both_wallpaper)) }
    }
}

@Composable
private fun DeviceAdminLockCard(isDeviceAdminActive: Boolean, accentColor: Color) {
    val context = LocalContext.current
    GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.lock_device_admin_title),
                style = MaterialTheme.typography.titleMedium,
                color = accentColor
            )
            Text(
                stringResource(R.string.lock_device_admin_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isDeviceAdminActive) {
                Text(
                    stringResource(R.string.lock_admin_active),
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val admin = ComponentName(context, LauncherDeviceAdminReceiver::class.java)
                            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                                putExtra(
                                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                    context.getString(R.string.lock_device_admin_desc)
                                )
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.lock_enable_device_admin))
                }
            }
        }
    }
}

@Composable
private fun ClockAndLockSettingsCard(
    preferences: LauncherPreferences,
    accentColor: Color,
    onSelectClockStyle: (ClockStyle) -> Unit,
    onSelectLockAnim: (LockAnimationStyle) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onPreviewLock: () -> Unit
) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.45f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.clock_style_label),
                style = MaterialTheme.typography.titleMedium,
                color = accentColor
            )
            ClockWidget(
                style = preferences.clockStyle,
                language = preferences.language,
                accentColor = accentColor
            )
            ClockStylePicker(preferences.clockStyle, onSelectClockStyle)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.lock_anim_label),
                style = MaterialTheme.typography.titleMedium,
                color = accentColor
            )
            LockAnimationPicker(preferences.lockAnimationStyle, onSelectLockAnim)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.reduced_motion))
                Switch(checked = preferences.reducedMotion, onCheckedChange = onToggleReducedMotion)
            }
            Button(
                onClick = onPreviewLock,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.preview_lock_anim))
            }
        }
    }
}

@Composable
private fun ClockStylePicker(selected: ClockStyle, onSelect: (ClockStyle) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ClockStyle.entries.forEach { style ->
            FilterChip(
                selected = selected == style,
                onClick = { onSelect(style) },
                label = { Text(clockStyleLabel(style)) }
            )
        }
    }
}

@Composable
private fun clockStyleLabel(style: ClockStyle): String = when (style) {
    ClockStyle.GLASS_STACKED -> stringResource(R.string.clock_glass_stacked)
    ClockStyle.MINIMAL_PILL -> stringResource(R.string.clock_minimal_pill)
    ClockStyle.ANALOG_CHRONO -> stringResource(R.string.clock_analog_chrono)
    ClockStyle.EDITORIAL_SPLIT -> stringResource(R.string.clock_editorial_split)
    ClockStyle.DIGITAL_MATRIX -> stringResource(R.string.clock_digital_matrix)
}

@Composable
private fun LockAnimationPicker(selected: LockAnimationStyle, onSelect: (LockAnimationStyle) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LockAnimationStyle.entries.forEach { animation ->
            FilterChip(
                selected = selected == animation,
                onClick = { onSelect(animation) },
                label = { Text(lockAnimationLabel(animation)) }
            )
        }
    }
}

@Composable
private fun lockAnimationLabel(animation: LockAnimationStyle): String = when (animation) {
    LockAnimationStyle.CRT_OFF -> stringResource(R.string.lock_anim_crt)
    LockAnimationStyle.GLASS_BLUR_FADE -> stringResource(R.string.lock_anim_blur)
    LockAnimationStyle.SHUTTER_SLIDE -> stringResource(R.string.lock_anim_shutter)
    LockAnimationStyle.RIPPLE_COLLAPSE -> stringResource(R.string.lock_anim_ripple)
}

@Composable
private fun WallpaperConfigCard(
    title: String,
    selectedMesh: MeshPreset,
    blurRadius: Float,
    accentColor: Color,
    onPickGallery: () -> Unit,
    onSelectMesh: (MeshPreset) -> Unit,
    onBlurChange: (Float) -> Unit
) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = accentColor)
                OutlinedButton(onClick = onPickGallery) {
                    Icon(
                        painter = painterResource(R.drawable.ic_studio_photo),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.pick_gallery))
                }
            }
            Text(stringResource(R.string.mesh_generator), style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MeshPreset.entries.forEach { preset ->
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(preset.primaryHex),
                                        Color(preset.secondaryHex),
                                        Color(preset.tertiaryHex)
                                    )
                                )
                            )
                            .border(
                                width = if (selectedMesh == preset) 3.dp else 1.dp,
                                color = if (selectedMesh == preset) {
                                    accentColor
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                },
                                shape = CircleShape
                            )
                            .clickable { onSelectMesh(preset) }
                    )
                }
            }
            Text(
                "${stringResource(R.string.blur_intensity)}: ${blurRadius.toInt()}dp",
                style = MaterialTheme.typography.labelMedium
            )
            Slider(value = blurRadius, onValueChange = onBlurChange, valueRange = 0f..32f)
        }
    }
}

@Composable
private fun iconPackLabel(style: IconPackStyle): String = when (style) {
    IconPackStyle.LIQUID_GLASS -> stringResource(R.string.pack_liquid_glass)
    IconPackStyle.CRYSTAL_CLEAR -> stringResource(R.string.pack_crystal_clear)
    IconPackStyle.SMOKED_GLASS -> stringResource(R.string.pack_smoked_glass)
    IconPackStyle.OBSIDIAN_MONO -> stringResource(R.string.pack_obsidian_mono)
    IconPackStyle.PASTEL_FROST -> stringResource(R.string.pack_pastel_frost)
    IconPackStyle.VIVID_GLASS -> stringResource(R.string.pack_vivid_glass)
    IconPackStyle.NEON_RIM -> stringResource(R.string.pack_neon_rim)
    IconPackStyle.AURORA_GLASS -> stringResource(R.string.pack_aurora_glass)
    IconPackStyle.VELVET_MATTE -> stringResource(R.string.pack_velvet_matte)
    IconPackStyle.ADAPTIVE_ORIGINAL -> stringResource(R.string.pack_adaptive_original)
}

@Composable
private fun glassTintLabel(tint: GlassTintPreset): String = when (tint) {
    GlassTintPreset.AUTO_MATCH -> stringResource(R.string.glass_tint_auto)
    GlassTintPreset.ICE_BLUE -> stringResource(R.string.glass_tint_ice_blue)
    GlassTintPreset.EMERALD -> stringResource(R.string.glass_tint_emerald)
    GlassTintPreset.ROSE -> stringResource(R.string.glass_tint_rose)
    GlassTintPreset.AMBER -> stringResource(R.string.glass_tint_amber)
}
