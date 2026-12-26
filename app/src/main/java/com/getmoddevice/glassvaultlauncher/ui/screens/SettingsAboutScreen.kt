package com.getmoddevice.glassvaultlauncher.ui.screens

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
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && backupPassphrase.length >= 8) {
            onImportFullBackup(uri, backupPassphrase)
            backupPassphrase = ""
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
            text = stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Language Toggle
        GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(GlassIcons.Language, contentDescription = null, tint = accentColor)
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
                    Icon(GlassIcons.Palette, contentDescription = null, tint = accentColor)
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

        // Drawer layout & Gestures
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.gesture_double_tap), modifier = Modifier.weight(1f))
                    Switch(checked = preferences.doubleTapLockEnabled, onCheckedChange = onToggleGestureDoubleTap)
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.open_notification_access))
                }
            }
        }

        // Local Encrypted Backup & Restore
        GlassCard(accentBorder = accentColor.copy(alpha = 0.4f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.backup_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor
                )
                OutlinedButton(onClick = { showBackupDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.backup_export_full))
                }
                OutlinedButton(onClick = { showBackupDialog = false }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.backup_import_full))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onOpenStudio,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.nav_personalize))
            }
            Button(
                onClick = onOpenControl,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.nav_control_center))
            }
        }

        Button(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Home, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.set_default_launcher))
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
                Text(
                    text = stringResource(R.string.developer_credit_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                Text(
                    text = stringResource(R.string.recovery_zero_billing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    val isExport = showBackupDialog
    if (isExport != null) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = null },
            title = {
                Text(
                    if (isExport) {
                        stringResource(
                            R.string.backup_export_full
                        )
                    } else {
                        stringResource(R.string.backup_import_full)
                    }
                )
            },
            text = {
                OutlinedTextField(
                    value = backupPassphrase,
                    onValueChange = { backupPassphrase = it },
                    label = { Text(stringResource(R.string.vault_passphrase_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    supportingText = {
                        if (backupPassphrase.isNotEmpty() && backupPassphrase.length < 8) {
                            Text(stringResource(R.string.vault_passphrase_min_error))
                        }
                    },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = backupPassphrase.length >= 8,
                    onClick = {
                        showBackupDialog = null
                        if (isExport) {
                            exportBackupLauncher.launch("glassvault-launcher-backup.vault")
                        } else {
                            importBackupLauncher.launch(arrayOf("*/*"))
                        }
                    }
                ) { Text(stringResource(R.string.action_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}
