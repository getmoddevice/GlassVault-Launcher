package com.getmoddevice.glassvaultlauncher.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.getmoddevice.glassvaultlauncher.BuildConfig
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.domain.model.AppLanguage
import com.getmoddevice.glassvaultlauncher.domain.model.DrawerLayoutMode
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode
import com.getmoddevice.glassvaultlauncher.ui.components.GlassIcons
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassCard

@Composable
fun SettingsAboutScreen(
    preferences: LauncherPreferences,
    accentColor: Color,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectDrawerLayout: (DrawerLayoutMode) -> Unit,
    onToggleGestureDoubleTap: (Boolean) -> Unit,
    onExportFullBackup: (Uri, String) -> Unit,
    onImportFullBackup: (Uri, String) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenControl: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var backupPassphrase by remember { mutableStateOf("") }
    var showBackupDialog by remember { mutableStateOf<Boolean?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null && backupPassphrase.length >= 8) {
            onExportFullBackup(uri, backupPassphrase)
            backupPassphrase = ""
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && backupPassphrase.length >= 8) {
            onImportFullBackup(uri, backupPassphrase)
            backupPassphrase = ""
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        LanguageSettingsCard(preferences, accentColor, onSelectLanguage)
        ThemeSettingsCard(preferences, accentColor, onSelectThemeMode)
        HomeSettingsCard(accentColor, context, onOpenControl)
        DrawerAndGestureSettingsCard(preferences, accentColor, context, onSelectDrawerLayout, onToggleGestureDoubleTap)
        BackupSettingsCard(accentColor) { showBackupDialog = it }
        DefaultLauncherAction(context, accentColor)
        AboutAttributionCard(accentColor)
    }

    showBackupDialog?.let { isExport ->
        BackupPassphraseDialog(
            isExport = isExport,
            passphrase = backupPassphrase,
            onPassphraseChange = { backupPassphrase = it },
            onDismiss = { showBackupDialog = null },
            onContinue = {
                showBackupDialog = null
                if (isExport) {
                    exportBackupLauncher.launch("glassvault-launcher-backup.vault")
                } else {
                    importBackupLauncher.launch(arrayOf("*/*"))
                }
            }
        )
    }
}

@Composable
private fun LanguageSettingsCard(
    preferences: LauncherPreferences,
    accentColor: Color,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(GlassIcons.Language, contentDescription = null, tint = accentColor)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.language_label), style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LanguageChip(preferences.language == AppLanguage.SYSTEM, stringResource(R.string.lang_system)) {
                    onSelectLanguage(AppLanguage.SYSTEM)
                }
                LanguageChip(preferences.language == AppLanguage.ENGLISH, stringResource(R.string.lang_english)) {
                    onSelectLanguage(AppLanguage.ENGLISH)
                }
                LanguageChip(preferences.language == AppLanguage.BANGLA, stringResource(R.string.lang_bangla)) {
                    onSelectLanguage(AppLanguage.BANGLA)
                }
            }
        }
    }
}

@Composable
private fun LanguageChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun ThemeSettingsCard(
    preferences: LauncherPreferences,
    accentColor: Color,
    onSelectThemeMode: (ThemeMode) -> Unit
) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(GlassIcons.Palette, contentDescription = null, tint = accentColor)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.theme_mode_label), style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = preferences.themeMode == mode,
                        onClick = { onSelectThemeMode(mode) },
                        label = { Text(themeModeLabel(mode)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.DARK_GLASS -> stringResource(R.string.theme_dark_glass)
    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
}

@Composable
private fun DrawerAndGestureSettingsCard(
    preferences: LauncherPreferences,
    accentColor: Color,
    context: Context,
    onSelectDrawerLayout: (DrawerLayoutMode) -> Unit,
    onToggleGestureDoubleTap: (Boolean) -> Unit
) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.drawer_layout_label), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = preferences.drawerLayoutMode == DrawerLayoutMode.VERTICAL,
                    onClick = { onSelectDrawerLayout(DrawerLayoutMode.VERTICAL) },
                    label = { Text(stringResource(R.string.drawer_vertical)) }
                )
                FilterChip(
                    selected = preferences.drawerLayoutMode == DrawerLayoutMode.HORIZONTAL,
                    onClick = { onSelectDrawerLayout(DrawerLayoutMode.HORIZONTAL) },
                    label = { Text(stringResource(R.string.drawer_horizontal)) }
                )
            }
            Text(
                stringResource(R.string.gestures_title),
                style = MaterialTheme.typography.labelLarge,
                color = accentColor
            )
            Text(stringResource(R.string.gesture_swipe_up), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.gesture_swipe_down), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.gesture_swipe_down_cc), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.gesture_pinch_studio), style = MaterialTheme.typography.bodySmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.gesture_double_tap), modifier = Modifier.weight(1f))
                Switch(checked = preferences.doubleTapLockEnabled, onCheckedChange = onToggleGestureDoubleTap)
            }
            Text(
                stringResource(R.string.gesture_double_tap_wake_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { openSettingsPage(context, Settings.ACTION_DISPLAY_SETTINGS) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.gesture_double_tap_wake)) }
            OutlinedButton(
                onClick = { openSettingsPage(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.open_notification_access)) }
        }
    }
}

@Composable
private fun BackupSettingsCard(accentColor: Color, onShowBackupDialog: (Boolean) -> Unit) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.backup_title),
                style = MaterialTheme.typography.titleMedium,
                color = accentColor
            )
            OutlinedButton(onClick = { onShowBackupDialog(true) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.backup_export_full))
            }
            OutlinedButton(onClick = { onShowBackupDialog(false) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.backup_import_full))
            }
        }
    }
}

@Composable
private fun HomeSettingsCard(accentColor: Color, context: Context, onOpenControl: () -> Unit) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.home_settings_title),
                style = MaterialTheme.typography.titleMedium,
                color = accentColor
            )
            Text(stringResource(R.string.home_setting_style), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_setting_layout), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_setting_sliding), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_setting_lock_layout), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_setting_dock), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_setting_autofill), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.home_setting_other),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { openSettingsPage(context, Settings.ACTION_APPLICATION_SETTINGS) },
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.home_setting_recents), maxLines = 1) }
                OutlinedButton(
                    onClick = onOpenControl,
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.nav_control_center), maxLines = 1) }
            }
        }
    }
}

@Composable
private fun DefaultLauncherAction(context: Context, accentColor: Color) {
    Button(
        onClick = { openSettingsPage(context, Settings.ACTION_HOME_SETTINGS) },
        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Rounded.Home, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.set_default_launcher))
    }
}

private fun openSettingsPage(context: Context, action: String) {
    runCatching {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
private fun AboutAttributionCard(accentColor: Color) {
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
                stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.developer_attribution),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                stringResource(R.string.developer_attribution_bn),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                stringResource(R.string.developer_credit_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            DeveloperImages()
            Text(
                stringResource(R.string.recovery_zero_billing),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DeveloperImages() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(id = R.drawable.brand_logo),
            contentDescription = "GETMODDEVICE logo",
            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop
        )
        Image(
            painter = painterResource(id = R.drawable.developer_photo),
            contentDescription = "Md Jubair",
            modifier = Modifier.size(72.dp).clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun BackupPassphraseDialog(
    isExport: Boolean,
    passphrase: String,
    onPassphraseChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onContinue: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(if (isExport) R.string.backup_export_full else R.string.backup_import_full)
            )
        },
        text = {
            OutlinedTextField(
                value = passphrase,
                onValueChange = onPassphraseChange,
                label = { Text(stringResource(R.string.vault_passphrase_label)) },
                visualTransformation = PasswordVisualTransformation(),
                supportingText = {
                    if (passphrase.isNotEmpty() && passphrase.length < 8) {
                        Text(stringResource(R.string.vault_passphrase_min_error))
                    }
                },
                singleLine = true
            )
        },
        confirmButton = {
            Button(enabled = passphrase.length >= 8, onClick = onContinue) {
                Text(stringResource(R.string.action_continue))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
