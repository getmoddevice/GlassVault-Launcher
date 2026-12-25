package com.getmoddevice.glassvaultlauncher.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.getmoddevice.glassvaultlauncher.BuildConfig
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.domain.model.AppLanguage
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassCard

private fun Modifier.edgeScrims(surface: Color): Modifier = drawWithContent {
    drawContent()
    val top = 36.dp.toPx()
    val bottom = 76.dp.toPx()
    drawRect(Brush.verticalGradient(listOf(surface.copy(alpha = 0.92f), Color.Transparent), 0f, top), Offset.Zero, Size(size.width, top))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, surface.copy(alpha = 0.96f)), size.height - bottom, size.height), Offset(0f, size.height - bottom), Size(size.width, bottom))
}

@Composable
fun SettingsAboutScreen(
    preferences: LauncherPreferences,
    accentColor: Color,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectDrawerLayout: (com.getmoddevice.glassvaultlauncher.domain.model.DrawerLayoutMode) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenControl: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = when (preferences.themeMode) {
        ThemeMode.DARK_GLASS -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val onSurface = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val onSurfaceSecondary = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155)
    val scrimSurface = if (isDark) Color(0xFF05070A) else Color(0xFFF8FAFC)
    val scrollState = rememberScrollState()

    CompositionLocalProvider(LocalContentColor provides onSurface) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .edgeScrims(scrimSurface)
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Language Toggle
        GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = accentColor)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.language_label), style = MaterialTheme.typography.titleMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = preferences.language == AppLanguage.SYSTEM,
                        onClick = { onSelectLanguage(AppLanguage.SYSTEM) },
                        label = { Text(stringResource(R.string.lang_system)) }
                    )
                    FilterChip(
                        selected = preferences.language == AppLanguage.ENGLISH,
                        onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                        label = { Text(stringResource(R.string.lang_english)) }
                    )
                    FilterChip(
                        selected = preferences.language == AppLanguage.BANGLA,
                        onClick = { onSelectLanguage(AppLanguage.BANGLA) },
                        label = { Text(stringResource(R.string.lang_bangla)) }
                    )
                }
            }
        }

        // Theme Mode
        GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = accentColor)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.theme_mode_label), style = MaterialTheme.typography.titleMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            label = {
                                Text(
                                    when (mode) {
                                        ThemeMode.DARK_GLASS -> stringResource(R.string.theme_dark_glass)
                                        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                                        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }

        // Drawer layout (instant switch)
        GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.drawer_layout_label), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = preferences.drawerLayoutMode.id == "vertical",
                        onClick = { onSelectDrawerLayout(com.getmoddevice.glassvaultlauncher.domain.model.DrawerLayoutMode.VERTICAL) },
                        label = { Text(stringResource(R.string.drawer_vertical)) }
                    )
                    FilterChip(
                        selected = preferences.drawerLayoutMode.id == "horizontal",
                        onClick = { onSelectDrawerLayout(com.getmoddevice.glassvaultlauncher.domain.model.DrawerLayoutMode.HORIZONTAL) },
                        label = { Text(stringResource(R.string.drawer_horizontal)) }
                    )
                }
                Text(stringResource(R.string.settings_access_hint), style = MaterialTheme.typography.bodySmall, color = onSurfaceSecondary)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onOpenStudio, colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = onSurface), modifier = Modifier.weight(1f)) { Text(stringResource(R.string.nav_personalize), color = onSurface) }
            Button(onClick = onOpenControl, colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = onSurface), modifier = Modifier.weight(1f)) { Text(stringResource(R.string.nav_control_center), color = onSurface) }
        }

        Button(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = onSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Home, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.set_default_launcher), color = onSurface)
        }

        // About & Attribution Card
        GlassCard(accentBorder = accentColor.copy(alpha = 0.55f)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = accentColor)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.about_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.developer_attribution),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = stringResource(R.string.developer_attribution_bn),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.getmoddevice_logo_upload),
                        contentDescription = stringResource(R.string.getmoddevice_logo_content_description),
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Image(
                        painter = painterResource(id = R.drawable.developer_photo),
                        contentDescription = stringResource(R.string.developer_portrait_content_description),
                        modifier = Modifier.size(72.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCard(modifier = Modifier.weight(1f), accentBorder = accentColor.copy(alpha = 0.3f)) {
                        Column(Modifier.padding(10.dp)) {
                            Text("GETMODDEVICE", fontWeight = FontWeight.Bold, color = accentColor)
                            Text(stringResource(R.string.official_brand_label), style = MaterialTheme.typography.labelSmall, color = onSurfaceSecondary)
                        }
                    }
                    GlassCard(modifier = Modifier.weight(1f), accentBorder = accentColor.copy(alpha = 0.3f)) {
                        Column(Modifier.padding(10.dp)) {
                            Text("Md Jubair", fontWeight = FontWeight.Bold, color = onSurface)
                            Text(stringResource(R.string.founder_developer_label), style = MaterialTheme.typography.labelSmall, color = onSurfaceSecondary)
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.recovery_zero_billing),
                    style = MaterialTheme.typography.bodySmall,
                    color = onSurfaceSecondary
                )
            }
        }
    }
    }
}
