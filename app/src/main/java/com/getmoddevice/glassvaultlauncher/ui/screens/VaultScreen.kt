package com.getmoddevice.glassvaultlauncher.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.domain.model.IntruderLogEntry
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.domain.model.VaultMediaItem
import com.getmoddevice.glassvaultlauncher.domain.model.VaultSecurityState
import com.getmoddevice.glassvaultlauncher.service.BiometricAuthHelper
import com.getmoddevice.glassvaultlauncher.service.InstalledAppsLoader
import com.getmoddevice.glassvaultlauncher.service.LoadedAppRecord
import com.getmoddevice.glassvaultlauncher.service.findFragmentActivity
import com.getmoddevice.glassvaultlauncher.ui.components.GlassAppIcon
import com.getmoddevice.glassvaultlauncher.ui.components.GlassIcons
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassCard
import java.text.DateFormat
import java.util.Date
import kotlin.math.hypot

@Composable
fun VaultScreen(
    vaultState: VaultSecurityState,
    preferences: LauncherPreferences,
    apps: List<LoadedAppRecord>,
    vaultMedia: List<VaultMediaItem>,
    intruderLogs: List<IntruderLogEntry>,
    generatedRecoveryKey: String?,
    cooldownRemainingSec: Int,
    accentColor: Color,
    onConfigureLock: (pin: String, pattern: String, decoyPin: String) -> Unit,
    onAttemptUnlock: (secret: String, isPattern: Boolean, onFailed: () -> Unit) -> Unit,
    onBiometricSuccess: () -> Unit,
    onUnlockWithRecoveryKey: (String, () -> Unit) -> Unit,
    onLockNow: () -> Unit,
    onUnhidePackage: (String) -> Unit,
    onHidePackage: (String) -> Unit,
    onImportMedia: (Uri) -> Unit,
    onLoadPreviewBitmap: suspend (String) -> Bitmap?,
    onDeleteMedia: (String) -> Unit,
    onExportVault: (Uri, String) -> Unit,
    onImportVault: (Uri, String) -> Unit,
    onRegenerateRecoveryKey: () -> Unit,
    onSaveContactHint: (String) -> Unit,
    onExportRecoveryBackup: (Uri, String, String) -> Unit,
    onUpdateHardening: (
        flagSecure: Boolean?,
        recentsBlur: Boolean?,
        flipToLock: Boolean?,
        intruderSelfie: Boolean?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    if (!vaultState.isConfigured) {
        VaultSetupView(
            accentColor = accentColor,
            onSave = onConfigureLock,
            modifier = modifier
        )
        return
    }

    if (!vaultState.isUnlocked) {
        VaultGateView(
            vaultState = vaultState,
            cooldownRemainingSec = cooldownRemainingSec,
            accentColor = accentColor,
            onAttemptUnlock = onAttemptUnlock,
            onBiometricTrigger = {
                val activity = context.findFragmentActivity()
                if (activity != null) {
                    BiometricAuthHelper.authenticate(
                        activity = activity,
                        title = context.getString(R.string.vault_title),
                        subtitle = context.getString(R.string.vault_locked_subtitle),
                        negativeText = context.getString(R.string.vault_pin_label),
                        onSuccess = onBiometricSuccess,
                        onError = {}
                    )
                }
            },
            onUnlockWithRecoveryKey = onUnlockWithRecoveryKey,
            modifier = modifier
        )
        return
    }

    ConfiguredVaultContent(
        vaultState = vaultState,
        preferences = preferences,
        apps = apps,
        vaultMedia = vaultMedia,
        intruderLogs = intruderLogs,
        generatedRecoveryKey = generatedRecoveryKey,
        accentColor = accentColor,
        onLockNow = onLockNow,
        onUnhidePackage = onUnhidePackage,
        onHidePackage = onHidePackage,
        onImportMedia = onImportMedia,
        onLoadPreviewBitmap = onLoadPreviewBitmap,
        onDeleteMedia = onDeleteMedia,
        onExportVault = onExportVault,
        onImportVault = onImportVault,
        onRegenerateRecoveryKey = onRegenerateRecoveryKey,
        onSaveContactHint = onSaveContactHint,
        onExportRecoveryBackup = onExportRecoveryBackup,
        onUpdateHardening = onUpdateHardening,
        modifier = modifier
    )
}

@Composable
private fun ConfiguredVaultContent(
    vaultState: VaultSecurityState,
    preferences: LauncherPreferences,
    apps: List<LoadedAppRecord>,
    vaultMedia: List<VaultMediaItem>,
    intruderLogs: List<IntruderLogEntry>,
    generatedRecoveryKey: String?,
    accentColor: Color,
    onLockNow: () -> Unit,
    onUnhidePackage: (String) -> Unit,
    onHidePackage: (String) -> Unit,
    onImportMedia: (Uri) -> Unit,
    onLoadPreviewBitmap: suspend (String) -> Bitmap?,
    onDeleteMedia: (String) -> Unit,
    onExportVault: (Uri, String) -> Unit,
    onImportVault: (Uri, String) -> Unit,
    onRegenerateRecoveryKey: () -> Unit,
    onSaveContactHint: (String) -> Unit,
    onExportRecoveryBackup: (Uri, String, String) -> Unit,
    onUpdateHardening: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    modifier: Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = listOf(
        stringResource(R.string.vault_tab_apps),
        stringResource(R.string.vault_tab_media),
        stringResource(R.string.vault_tab_recovery),
        stringResource(R.string.vault_tab_hardening)
    )

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        VaultHeader(onLockNow)
        Spacer(Modifier.height(8.dp))
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            tabTitles.forEachIndexed { index, label ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    selectedContentColor = accentColor,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = { Text(label, maxLines = 1) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        VaultTabContent(
            selectedTab = selectedTab,
            vaultState = vaultState,
            preferences = preferences,
            apps = apps,
            vaultMedia = vaultMedia,
            intruderLogs = intruderLogs,
            generatedRecoveryKey = generatedRecoveryKey,
            accentColor = accentColor,
            onUnhidePackage = onUnhidePackage,
            onHidePackage = onHidePackage,
            onImportMedia = onImportMedia,
            onLoadPreviewBitmap = onLoadPreviewBitmap,
            onDeleteMedia = onDeleteMedia,
            onExportVault = onExportVault,
            onImportVault = onImportVault,
            onRegenerateRecoveryKey = onRegenerateRecoveryKey,
            onSaveContactHint = onSaveContactHint,
            onExportRecoveryBackup = onExportRecoveryBackup,
            onUpdateHardening = onUpdateHardening
        )
    }
}

@Composable
private fun VaultHeader(onLockNow: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.vault_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        OutlinedButton(onClick = onLockNow) {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.vault_lock_now))
        }
    }
}

@Composable
private fun VaultTabContent(
    selectedTab: Int,
    vaultState: VaultSecurityState,
    preferences: LauncherPreferences,
    apps: List<LoadedAppRecord>,
    vaultMedia: List<VaultMediaItem>,
    intruderLogs: List<IntruderLogEntry>,
    generatedRecoveryKey: String?,
    accentColor: Color,
    onUnhidePackage: (String) -> Unit,
    onHidePackage: (String) -> Unit,
    onImportMedia: (Uri) -> Unit,
    onLoadPreviewBitmap: suspend (String) -> Bitmap?,
    onDeleteMedia: (String) -> Unit,
    onExportVault: (Uri, String) -> Unit,
    onImportVault: (Uri, String) -> Unit,
    onRegenerateRecoveryKey: () -> Unit,
    onSaveContactHint: (String) -> Unit,
    onExportRecoveryBackup: (Uri, String, String) -> Unit,
    onUpdateHardening: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit
) {
    when (selectedTab) {
        0 -> HiddenAppsTab(
            apps = apps,
            preferences = preferences,
            hiddenPackages = preferences.hiddenPackages,
            accentColor = accentColor,
            onUnhide = onUnhidePackage,
            onHide = onHidePackage
        )
        1 -> MediaVaultTab(
            items = vaultMedia,
            accentColor = accentColor,
            onImportMedia = onImportMedia,
            onLoadPreviewBitmap = onLoadPreviewBitmap,
            onDeleteItem = onDeleteMedia,
            onExportVault = onExportVault,
            onImportVault = onImportVault
        )
        2 -> RecoveryTab(
            vaultState = vaultState,
            generatedRecoveryKey = generatedRecoveryKey,
            accentColor = accentColor,
            onRegenerateKey = onRegenerateRecoveryKey,
            onSaveHint = onSaveContactHint,
            onExportBackup = onExportRecoveryBackup
        )
        3 -> HardeningTab(
            vaultState = vaultState,
            intruderLogs = intruderLogs,
            accentColor = accentColor,
            onUpdateHardening = onUpdateHardening
        )
    }
}

@Composable
private fun VaultSetupView(
    accentColor: Color,
    onSave: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pin by remember { mutableStateOf("") }
    var decoyPin by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.vault_setup_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        GlassCard(accentBorder = accentColor.copy(alpha = 0.45f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.vault_choose_pin) + " / " + stringResource(R.string.vault_choose_pattern),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                    label = { Text(stringResource(R.string.vault_pin_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = decoyPin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) decoyPin = it },
                    label = { Text(stringResource(R.string.vault_decoy_pin_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "${stringResource(R.string.vault_pattern_label)} (${pattern.length})",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PatternGridInput(
                    accentColor = accentColor,
                    onPatternCompleted = { drawn -> pattern = drawn }
                )
                Button(
                    onClick = { onSave(pin, pattern, decoyPin) },
                    enabled = pin.length in 4..8 || pattern.length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(GlassIcons.LockOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.save_override))
                }
                Text(
                    stringResource(R.string.vault_biometric_unlock),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VaultGateView(
    vaultState: VaultSecurityState,
    cooldownRemainingSec: Int,
    accentColor: Color,
    onAttemptUnlock: (String, Boolean, () -> Unit) -> Unit,
    onBiometricTrigger: () -> Unit,
    onUnlockWithRecoveryKey: (String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val biometricAvailable = remember { BiometricAuthHelper.isBiometricSupported(context) }
    var modePattern by remember { mutableStateOf(!vaultState.hasPin && vaultState.hasPattern) }
    var showRecovery by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var recoveryInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val failText = stringResource(R.string.vault_invalid_auth, (vaultState.failedAttempts + 1).coerceAtMost(5), 5)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = accentColor, modifier = Modifier.size(44.dp))
        Text(
            stringResource(R.string.vault_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(stringResource(R.string.vault_locked_subtitle), style = MaterialTheme.typography.bodyMedium)

        if (cooldownRemainingSec > 0) {
            Text(
                text = stringResource(R.string.vault_cooldown_msg, cooldownRemainingSec),
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold
            )
        } else if (errorMsg != null) {
            Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error)
        }

        GlassCard(accentBorder = accentColor.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (vaultState.hasPin && vaultState.hasPattern && !showRecovery) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !modePattern, onClick = {
                            modePattern = false
                        }, label = { Text(stringResource(R.string.vault_choose_pin)) })
                        FilterChip(selected = modePattern, onClick = {
                            modePattern = true
                        }, label = { Text(stringResource(R.string.vault_choose_pattern)) })
                    }
                }
                if (showRecovery) {
                    OutlinedTextField(
                        value = recoveryInput,
                        onValueChange = { recoveryInput = it },
                        label = { Text(stringResource(R.string.recovery_key_title)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUnlockWithRecoveryKey(recoveryInput) { errorMsg = failText } },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.recover_with_key)) }
                } else if (modePattern && vaultState.hasPattern) {
                    Text(
                        stringResource(R.string.vault_pattern_label),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                    PatternGridInput(accentColor = accentColor, onPatternCompleted = { drawn ->
                        onAttemptUnlock(
                            drawn,
                            true
                        ) {
                            errorMsg = failText
                        }
                    })
                } else {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text(stringResource(R.string.vault_pin_label)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onAttemptUnlock(pinInput, false) {
                                errorMsg = failText
                                pinInput = ""
                            }
                        },
                        enabled = cooldownRemainingSec == 0 && pinInput.length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.open_vault)) }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showRecovery = !showRecovery }) {
                        Icon(GlassIcons.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (showRecovery) {
                                stringResource(
                                    R.string.action_back
                                )
                            } else {
                                stringResource(R.string.recover_with_key)
                            }
                        )
                    }
                }

                if (biometricAvailable && !showRecovery) {
                    OutlinedButton(onClick = onBiometricTrigger, modifier = Modifier.fillMaxWidth()) {
                        Icon(GlassIcons.Fingerprint, contentDescription = null, tint = accentColor)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.vault_use_biometric))
                    }
                } else if (!biometricAvailable && !showRecovery) {
                    Text(
                        stringResource(R.string.vault_bio_not_available),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PatternGridInput(accentColor: Color, onPatternCompleted: (String) -> Unit) {
    val selected = remember { mutableStateListOf<Int>() }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var dragPos by remember { mutableStateOf<Offset?>(null) }

    val inactiveDotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val dotCoreColor = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .onSizeChanged { boxSize = it }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        selected.clear()
                        dragPos = start
                        hitPatternNode(start, boxSize)?.let { selected.add(it) }
                    },
                    onDrag = { change, _ ->
                        dragPos = change.position
                        hitPatternNode(change.position, boxSize)?.let { idx ->
                            if (!selected.contains(idx)) selected.add(idx)
                        }
                    },
                    onDragEnd = {
                        dragPos = null
                        if (selected.size >= 4) {
                            onPatternCompleted(selected.joinToString("-"))
                        }
                        selected.clear()
                    },
                    onDragCancel = {
                        dragPos = null
                        selected.clear()
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centers = (0 until 9).map { idx ->
                val row = idx / 3
                val col = idx % 3
                Offset(
                    x = size.width * (0.2f + col * 0.3f),
                    y = size.height * (0.2f + row * 0.3f)
                )
            }
            if (selected.isNotEmpty()) {
                val path = Path()
                selected.forEachIndexed { i, nodeIdx ->
                    val pt = centers[nodeIdx]
                    if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                }
                dragPos?.let { path.lineTo(it.x, it.y) }
                drawPath(
                    path = path,
                    color = accentColor.copy(alpha = 0.85f),
                    style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            centers.forEachIndexed { idx, pt ->
                val active = selected.contains(idx)
                drawCircle(
                    color = if (active) accentColor else inactiveDotColor,
                    radius = if (active) 22f else 14f,
                    center = pt
                )
                drawCircle(
                    color = dotCoreColor,
                    radius = 6f,
                    center = pt
                )
            }
        }
    }
}

private fun hitPatternNode(pos: Offset, size: IntSize): Int? {
    if (size.width <= 0 || size.height <= 0) return null
    val threshold = size.width * 0.11f
    for (idx in 0 until 9) {
        val row = idx / 3
        val col = idx % 3
        val cx = size.width * (0.2f + col * 0.3f)
        val cy = size.height * (0.2f + row * 0.3f)
        if (hypot(pos.x - cx, pos.y - cy) <= threshold) return idx
    }
    return null
}

@Composable
private fun HiddenAppsTab(
    apps: List<LoadedAppRecord>,
    preferences: LauncherPreferences,
    hiddenPackages: Set<String>,
    accentColor: Color,
    onUnhide: (String) -> Unit,
    onHide: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val hiddenApps = remember(apps, hiddenPackages) {
        apps.filter { it.info.packageName in hiddenPackages }
    }
    val appsToHide = remember(apps, hiddenPackages, searchQuery) {
        apps.filter { record ->
            record.info.packageName !in hiddenPackages &&
                (
                    searchQuery.isBlank() ||
                        record.info.label.contains(searchQuery, ignoreCase = true) ||
                        record.info.packageName.contains(searchQuery, ignoreCase = true)
                    )
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NonRootVaultNotice()
        Text(stringResource(R.string.vault_tab_apps), style = MaterialTheme.typography.titleMedium)
        if (hiddenApps.isEmpty()) {
            Text(stringResource(R.string.no_hidden_apps), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            hiddenApps.forEach { record ->
                HiddenAppRow(
                    record = record,
                    preferences = preferences,
                    accentColor = accentColor,
                    onOpen = {
                        InstalledAppsLoader.launchApp(
                            context,
                            record.info.packageName,
                            record.userHandle,
                            record.info.className
                        )
                    },
                    onUnhide = { onUnhide(record.info.packageName) }
                )
            }
        }
        Text(stringResource(R.string.vault_all_apps_to_hide), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.search_apps_hint)) }
        )
        if (appsToHide.isEmpty()) {
            Text(stringResource(R.string.no_apps_found), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            appsToHide.forEach { record ->
                HideCandidateRow(
                    record = record,
                    preferences = preferences,
                    accentColor = accentColor,
                    onHide = { onHide(record.info.packageName) }
                )
            }
        }
    }
}

@Composable
private fun NonRootVaultNotice() {
    val warningColor = if (MaterialTheme.colorScheme.background.luminance() > 0.5f) {
        Color(0xFFB45309)
    } else {
        Color(0xFFFBBF24)
    }
    GlassCard(accentBorder = warningColor.copy(alpha = 0.65f)) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Warning, contentDescription = null, tint = warningColor)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    stringResource(R.string.non_root_honest_note_title),
                    fontWeight = FontWeight.Bold,
                    color = warningColor
                )
                Text(
                    stringResource(R.string.non_root_honest_note_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun HiddenAppRow(
    record: LoadedAppRecord,
    preferences: LauncherPreferences,
    accentColor: Color,
    onOpen: () -> Unit,
    onUnhide: () -> Unit
) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.3f)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppIdentityRow(record, preferences)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = onOpen) { Text(stringResource(R.string.action_open)) }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = onUnhide) { Text(stringResource(R.string.unhide_app)) }
            }
        }
    }
}

@Composable
private fun HideCandidateRow(
    record: LoadedAppRecord,
    preferences: LauncherPreferences,
    accentColor: Color,
    onHide: () -> Unit
) {
    GlassCard(accentBorder = accentColor.copy(alpha = 0.2f)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIdentityRow(record, preferences, Modifier.weight(1f))
            OutlinedButton(onClick = onHide) { Text(stringResource(R.string.hide_in_vault)) }
        }
    }
}

@Composable
private fun AppIdentityRow(record: LoadedAppRecord, preferences: LauncherPreferences, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        GlassAppIcon(
            packageName = record.info.packageName,
            drawable = record.drawable,
            dominantHue = record.dominantHue,
            packStyle = preferences.iconPackStyle,
            override = preferences.appOverrides[record.info.packageName],
            parallaxEnabled = false,
            sensorPitch = 0f,
            sensorRoll = 0f,
            size = 48.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(record.info.label, fontWeight = FontWeight.SemiBold)
            Text(
                record.info.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MediaVaultTab(
    items: List<VaultMediaItem>,
    accentColor: Color,
    onImportMedia: (Uri) -> Unit,
    onLoadPreviewBitmap: suspend (String) -> Bitmap?,
    onDeleteItem: (String) -> Unit,
    onExportVault: (Uri, String) -> Unit,
    onImportVault: (Uri, String) -> Unit
) {
    var previewItem by remember { mutableStateOf<VaultMediaItem?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var archivePassphrase by remember { mutableStateOf("") }
    var showArchiveDialog by remember { mutableStateOf<Boolean?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportMedia(uri)
    }
    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            if (uri != null) onExportVault(uri, archivePassphrase)
        }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportVault(uri, archivePassphrase)
    }

    LaunchedEffect(previewItem?.id) {
        val target = previewItem
        previewBitmap = if (target != null) onLoadPreviewBitmap(target.id) else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = { mediaPicker.launch(arrayOf("image/*", "video/*", "application/pdf")) },
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(GlassIcons.AddPhoto, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.import_media_vault))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showArchiveDialog = true }, modifier = Modifier.weight(1f)) {
                Icon(GlassIcons.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.export_vault_archive), maxLines = 1)
            }
            OutlinedButton(onClick = { showArchiveDialog = false }, modifier = Modifier.weight(1f)) {
                Icon(GlassIcons.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.import_vault_archive), maxLines = 1)
            }
        }

        Text(
            stringResource(R.string.exif_stripped_badge),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor
        )
        Text(
            stringResource(R.string.streaming_decrypt_badge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        items.forEach { item ->
            GlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.originalName, fontWeight = FontWeight.SemiBold)
                        val encryptionLabel = if (item.exifStripped) {
                            stringResource(R.string.exif_stripped_badge)
                        } else {
                            stringResource(R.string.vault_encrypted_badge)
                        }
                        Text(
                            "${item.sizeBytes / 1024} KB • $encryptionLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                    }
                    TextButton(onClick = { previewItem = item }) {
                        Text(stringResource(R.string.action_decrypt))
                    }
                    IconButton(onClick = { onDeleteItem(item.id) }) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    val openPreview = previewItem
    if (openPreview != null) {
        AlertDialog(
            onDismissRequest = { previewItem = null },
            title = { Text(openPreview.originalName) },
            text = {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = openPreview.originalName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                } else {
                    Text(
                        "Encrypted stream decrypted in memory (${openPreview.sizeBytes} bytes, ${openPreview.mimeType})"
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { previewItem = null }
                ) { Text(stringResource(R.string.action_close)) }
            }
        )
    }

    val isExport = showArchiveDialog
    if (isExport != null) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = null },
            title = {
                Text(
                    if (isExport) {
                        stringResource(
                            R.string.export_vault_archive
                        )
                    } else {
                        stringResource(R.string.import_vault_archive)
                    }
                )
            },
            text = {
                OutlinedTextField(
                    value = archivePassphrase,
                    onValueChange = { archivePassphrase = it },
                    label = { Text(stringResource(R.string.vault_passphrase_label)) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(enabled = archivePassphrase.length >= 8, onClick = {
                    showArchiveDialog = null
                    if (isExport) {
                        exportLauncher.launch("glassvault-backup.vault")
                    } else {
                        importLauncher.launch(arrayOf("*/*"))
                    }
                }) { Text(stringResource(R.string.action_continue)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showArchiveDialog = null }
                ) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun RecoveryTab(
    vaultState: VaultSecurityState,
    generatedRecoveryKey: String?,
    accentColor: Color,
    onRegenerateKey: () -> Unit,
    onSaveHint: (String) -> Unit,
    onExportBackup: (Uri, String, String) -> Unit
) {
    var hintInput by remember(vaultState.localContactHint) { mutableStateOf(vaultState.localContactHint) }
    val backupLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            val key = generatedRecoveryKey.orEmpty()
            if (uri != null && key.length >= 16) onExportBackup(uri, key, hintInput)
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(accentBorder = accentColor.copy(alpha = 0.45f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.recovery_key_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor
                )
                Text(
                    text = generatedRecoveryKey ?: "••••-••••-••••-••••-••••-${vaultState.recoveryKeyLast4}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(onClick = onRegenerateKey, modifier = Modifier.fillMaxWidth()) {
                    Icon(GlassIcons.Key, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.generate_recovery_key))
                }
            }
        }

        GlassCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = hintInput,
                    onValueChange = { hintInput = it },
                    label = { Text(stringResource(R.string.recovery_hint_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    stringResource(R.string.recovery_zero_billing),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onSaveHint(hintInput) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.save_override))
                    }
                    Button(
                        onClick = { backupLauncher.launch("glassvault-recovery.vault") },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.export_recovery_backup))
                    }
                }
            }
        }
    }
}

@Composable
private fun HardeningTab(
    vaultState: VaultSecurityState,
    intruderLogs: List<IntruderLogEntry>,
    accentColor: Color,
    onUpdateHardening: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit
) {
    val context = LocalContext.current
    val cameraPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) onUpdateHardening(null, null, null, true)
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HardeningToggleRow(
            label = stringResource(R.string.hardening_flag_secure),
            checked = vaultState.flagSecureEnabled,
            onCheckedChange = { onUpdateHardening(it, null, null, null) }
        )
        HardeningToggleRow(
            label = stringResource(R.string.hardening_recents_blur),
            checked = vaultState.recentsBlurEnabled,
            onCheckedChange = { onUpdateHardening(null, it, null, null) }
        )
        HardeningToggleRow(
            label = stringResource(R.string.hardening_flip_lock),
            checked = vaultState.flipToLockEnabled,
            onCheckedChange = { onUpdateHardening(null, null, it, null) }
        )
        HardeningToggleRow(
            label = stringResource(R.string.hardening_intruder_selfie),
            checked = vaultState.intruderSelfieOptIn,
            onCheckedChange = { wantEnable ->
                val cameraPermissionMissing = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) != PackageManager.PERMISSION_GRANTED
                if (wantEnable && cameraPermissionMissing) {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                } else {
                    onUpdateHardening(null, null, null, wantEnable)
                }
            }
        )

        Text(
            text = stringResource(R.string.intruder_logs_title, intruderLogs.size),
            style = MaterialTheme.typography.titleSmall,
            color = accentColor
        )
        intruderLogs.forEach { log ->
            GlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(DateFormat.getDateTimeInstance().format(Date(log.timestampEpochMs)))
                    Text("${log.failedAttemptCount} fails • ${if (log.hasSnapshot) "Photo Encrypted" else "Event"}")
                }
            }
        }
    }
}

@Composable
private fun HardeningToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    GlassCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
