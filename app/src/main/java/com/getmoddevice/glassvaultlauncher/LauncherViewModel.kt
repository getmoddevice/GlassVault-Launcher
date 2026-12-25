package com.getmoddevice.glassvaultlauncher

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import java.io.ByteArrayOutputStream
import java.util.concurrent.CancellationException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.getmoddevice.glassvaultlauncher.data.icons.AppFilterParser
import com.getmoddevice.glassvaultlauncher.domain.model.AppFilterConfig
import com.getmoddevice.glassvaultlauncher.domain.model.AppLanguage
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.ClockStyle
import com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterLayout
import com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterTheme
import com.getmoddevice.glassvaultlauncher.domain.model.ControlTilesState
import com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle
import com.getmoddevice.glassvaultlauncher.domain.model.IntruderLogEntry
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.domain.model.LockAnimationStyle
import com.getmoddevice.glassvaultlauncher.domain.model.MeshPreset
import com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode
import com.getmoddevice.glassvaultlauncher.domain.model.VaultMediaItem
import com.getmoddevice.glassvaultlauncher.domain.model.VaultSecurityState
import com.getmoddevice.glassvaultlauncher.service.BiometricAuthHelper
import com.getmoddevice.glassvaultlauncher.service.InstalledAppsLoader
import com.getmoddevice.glassvaultlauncher.service.IntruderSelfieCapture
import com.getmoddevice.glassvaultlauncher.service.LoadedAppRecord
import com.getmoddevice.glassvaultlauncher.service.SystemControlManager
import java.nio.charset.StandardCharsets
import com.getmoddevice.glassvaultlauncher.data.repository.VaultPersistedMeta
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GlassVaultApp
    private val prefsRepo = app.preferencesRepository
    private val mediaRepo = app.mediaVaultRepository
    private val crypto = app.cryptoEngine
    private val controlMgr = SystemControlManager(application)

    val preferences: StateFlow<LauncherPreferences> = prefsRepo.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        LauncherPreferences()
    )

    private val _apps = MutableStateFlow<List<LoadedAppRecord>>(emptyList())
    val apps: StateFlow<List<LoadedAppRecord>> = _apps.asStateFlow()

    private val _appFilterConfig = MutableStateFlow(AppFilterConfig())
    val appFilterConfig: StateFlow<AppFilterConfig> = _appFilterConfig.asStateFlow()

    private val _tilesState = MutableStateFlow(controlMgr.readCurrentTileState())
    val tilesState: StateFlow<ControlTilesState> = _tilesState.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    private val _vaultMedia = MutableStateFlow<List<VaultMediaItem>>(emptyList())
    val vaultMedia: StateFlow<List<VaultMediaItem>> = _vaultMedia.asStateFlow()

    private val _intruderLogs = MutableStateFlow<List<IntruderLogEntry>>(emptyList())
    val intruderLogs: StateFlow<List<IntruderLogEntry>> = _intruderLogs.asStateFlow()

    private val _generatedRecoveryKey = MutableStateFlow<String?>(null)
    val generatedRecoveryKey: StateFlow<String?> = _generatedRecoveryKey.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isLockPreviewActive = MutableStateFlow(false)
    val isLockPreviewActive: StateFlow<Boolean> = _isLockPreviewActive.asStateFlow()

    private val _isRecentsBlurred = MutableStateFlow(false)
    val isRecentsBlurred: StateFlow<Boolean> = _isRecentsBlurred.asStateFlow()

    private val vaultMeta: StateFlow<VaultPersistedMeta> = prefsRepo.vaultMetaFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        VaultPersistedMeta()
    )

    private val _cooldownRemainingSec = MutableStateFlow(0)
    val cooldownRemainingSec: StateFlow<Int> = _cooldownRemainingSec.asStateFlow()

    val vaultState: StateFlow<VaultSecurityState> = combine(
        prefsRepo.vaultMetaFlow,
        _isVaultUnlocked
    ) { meta, unlocked ->
        VaultSecurityState(
            isConfigured = !meta.pinHash.isNullOrBlank() || !meta.patternHash.isNullOrBlank(),
            isUnlocked = unlocked,
            failedAttempts = meta.failedAttempts,
            cooldownUntilEpochMs = meta.cooldownUntilEpochMs,
            biometricAvailable = BiometricAuthHelper.isBiometricSupported(application),
            hasPin = !meta.pinHash.isNullOrBlank(),
            hasPattern = !meta.patternHash.isNullOrBlank(),
            recoveryKeyLast4 = meta.recoveryLast4,
            localContactHint = meta.localContactHint,
            flagSecureEnabled = meta.flagSecureEnabled,
            recentsBlurEnabled = meta.recentsBlurEnabled,
            flipToLockEnabled = meta.flipToLockEnabled,
            intruderSelfieOptIn = meta.intruderSelfieOptIn
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        VaultSecurityState(biometricAvailable = BiometricAuthHelper.isBiometricSupported(application))
    )

    init {
        refreshInstalledApps()
        loadDefaultAppFilter()
        observeCustomAppFilter()
        observeCooldownTicker()
        refreshVaultInventory()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _apps.value = InstalledAppsLoader.loadLaunchableApps(getApplication())
        }
    }

    fun refreshControlTiles() {
        _tilesState.value = controlMgr.readCurrentTileState()
    }

    private fun loadDefaultAppFilter() {
        viewModelScope.launch {
            runCatching {
                val parser = getApplication<Application>().resources.getXml(R.xml.appfilter)
                AppFilterParser.parse(parser)
            }.onSuccess { parsed ->
                _appFilterConfig.value = parsed
            }
        }
    }

    private fun observeCustomAppFilter() {
        viewModelScope.launch {
            prefsRepo.customAppFilterXmlFlow.collect { customXml ->
                if (!customXml.isNullOrBlank()) {
                    runCatching { AppFilterParser.parse(customXml) }
                        .onSuccess { _appFilterConfig.value = it }
                        .onFailure {
                            _statusBanner.value = "Saved appfilter.xml was rejected: ${it.localizedMessage ?: "invalid XML"}"
                        }
                }
            }
        }
    }

    private fun observeCooldownTicker() {
        viewModelScope.launch {
            while (true) {
                val until = vaultState.value.cooldownUntilEpochMs
                val remMs = until - System.currentTimeMillis()
                _cooldownRemainingSec.value = if (remMs > 0) ((remMs + 999L) / 1000L).toInt() else 0
                delay(1000L)
            }
        }
    }

    fun refreshVaultInventory() {
        viewModelScope.launch {
            try {
                _vaultMedia.value = mediaRepo.listMediaItems()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _statusBanner.value = "Vault index could not be read safely: ${error.localizedMessage ?: "unknown error"}"
            }
            _intruderLogs.value = mediaRepo.listIntruderLogs()
        }
    }

    fun setRecentsBlurred(blurred: Boolean) {
        _isRecentsBlurred.value = blurred && vaultState.value.recentsBlurEnabled
    }

    fun triggerLockAnimationPreview(active: Boolean) {
        _isLockPreviewActive.value = active
        if (active) {
            controlMgr.tryLockDeviceWithAdmin()
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun postStatusBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun setIconPack(style: IconPackStyle) = viewModelScope.launch { prefsRepo.setIconPackStyle(style) }
    fun setParallaxTilt(enabled: Boolean) = viewModelScope.launch { prefsRepo.setParallaxTilt(enabled) }
    fun setControlCenterTheme(theme: ControlCenterTheme) = viewModelScope.launch { prefsRepo.setControlCenterTheme(theme) }
    fun setCustomAccent(hex: Long) = viewModelScope.launch { prefsRepo.setCustomAccent(hex) }
    fun setControlCenterLayout(layout: ControlCenterLayout) = viewModelScope.launch { prefsRepo.setControlCenterLayout(layout) }
    fun setHomeMesh(preset: MeshPreset) = viewModelScope.launch { prefsRepo.setHomeMeshPreset(preset) }
    fun setLockMesh(preset: MeshPreset) = viewModelScope.launch { prefsRepo.setLockMeshPreset(preset) }
    fun setHomeWallpaperUri(uri: String?) = viewModelScope.launch { prefsRepo.setHomeWallpaperUri(uri) }
    fun setLockWallpaperUri(uri: String?) = viewModelScope.launch { prefsRepo.setLockWallpaperUri(uri) }
    fun setHomeBlur(radius: Float) = viewModelScope.launch { prefsRepo.setHomeBlur(radius) }
    fun setLockBlur(radius: Float) = viewModelScope.launch { prefsRepo.setLockBlur(radius) }
    fun setClockStyle(style: ClockStyle) = viewModelScope.launch { prefsRepo.setClockStyle(style) }
    fun setLockAnimation(style: LockAnimationStyle) = viewModelScope.launch { prefsRepo.setLockAnimation(style) }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { prefsRepo.setReducedMotion(enabled) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setLanguage(language: AppLanguage) = viewModelScope.launch { prefsRepo.setLanguage(language) }
    fun setDrawerLayoutMode(mode: com.getmoddevice.glassvaultlauncher.domain.model.DrawerLayoutMode) = viewModelScope.launch { prefsRepo.setDrawerLayoutMode(mode) }
    fun setHomeWidgets(widgets: List<String>) = viewModelScope.launch { prefsRepo.setHomeWidgets(widgets) }
    fun updateDockSlot(role: String, packageName: String?) = viewModelScope.launch {
        val current = preferences.value.dockSlots.toMutableList()
        val idx = current.indexOfFirst { it.role == role }
        if (idx >= 0) current[idx] = current[idx].copy(packageName = packageName)
        prefsRepo.setDockSlots(current)
    }

    fun setPackageHidden(packageName: String, hidden: Boolean) = viewModelScope.launch {
        prefsRepo.setPackageHidden(packageName, hidden)
    }

    fun saveAppOverride(override: AppOverride) = viewModelScope.launch {
        prefsRepo.saveAppOverride(override)
    }

    fun clearAppOverride(packageName: String) = viewModelScope.launch {
        prefsRepo.clearAppOverride(packageName)
    }

    fun importAppFilterXml(uri: Uri) = viewModelScope.launch {
        try {
            val xml = getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= 1_048_576) { "appfilter.xml exceeds the 1 MiB safety limit" }
                    output.write(buffer, 0, count)
                }
                String(output.toByteArray(), StandardCharsets.UTF_8)
            }.orEmpty()
            require(xml.isNotBlank()) { "Selected appfilter.xml is empty or unreadable" }
            val parsed = AppFilterParser.parse(xml)
            prefsRepo.setCustomAppFilterXml(xml)
            _appFilterConfig.value = parsed
            _statusBanner.value = "appfilter.xml: ${parsed.mappings.size} items"
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _statusBanner.value = error.localizedMessage ?: "appfilter.xml error"
        }
    }

    fun onTileAction(tileId: String) {
        val current = _tilesState.value
        when (tileId) {
            "wifi" -> {
                val opened = controlMgr.openSafeConnectivityPanel(Settings.Panel.ACTION_WIFI)
                if (opened) _statusBanner.value = getApplication<Application>().getString(com.getmoddevice.glassvaultlauncher.R.string.cc_safe_fallback_hint)
            }
            "bluetooth" -> {
                controlMgr.openSafeConnectivityPanel(Settings.ACTION_BLUETOOTH_SETTINGS)
            }
            "data" -> {
                controlMgr.openSafeConnectivityPanel(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            }
            "flashlight" -> {
                val target = !current.flashlightEnabled
                controlMgr.toggleFlashlight(target)
                    .onSuccess { _tilesState.value = current.copy(flashlightEnabled = it) }
                    .onFailure { _statusBanner.value = it.localizedMessage }
            }
            "dnd" -> {
                controlMgr.openSafeConnectivityPanel(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            }
            "rotation" -> {
                val target = !current.autoRotateEnabled
                controlMgr.tryToggleAutoRotate(target)
                refreshControlTiles()
            }
            "battery" -> {
                controlMgr.openSafeConnectivityPanel(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            }
            "hotspot" -> {
                controlMgr.openSafeConnectivityPanel(Settings.ACTION_WIRELESS_SETTINGS)
            }
        }
    }

    fun setBrightness(fraction: Float) {
        _tilesState.value = _tilesState.value.copy(brightness = fraction.coerceIn(0.05f, 1f))
        if (!controlMgr.trySetSystemBrightness(fraction)) {
            _statusBanner.value = getApplication<Application>().getString(R.string.cc_write_settings_required)
        }
    }

    fun setVolume(fraction: Float) {
        _tilesState.value = _tilesState.value.copy(volume = fraction.coerceIn(0f, 1f))
        controlMgr.setMediaVolumeFraction(fraction)
    }

    fun configureVaultLock(pin: String, pattern: String) = viewModelScope.launch {
        val pinHash = if (pin.length in 4..8) crypto.hashSecret(pin) else null
        val patternHash = if (pattern.length >= 4) crypto.hashSecret(pattern) else null
        if (pinHash == null && patternHash == null) return@launch

        val recoveryKey = crypto.generateRecoveryKey()
        val normalized = crypto.normalizeRecoveryKey(recoveryKey)
        val recoveryHash = crypto.hashSecret(normalized)
        prefsRepo.saveVaultCredentials(
            pinHash = pinHash,
            patternHash = patternHash,
            recoveryHash = recoveryHash,
            recoveryLast4 = normalized.takeLast(4)
        )
        _generatedRecoveryKey.value = recoveryKey
        _isVaultUnlocked.value = true
    }

    fun regenerateRecoveryKey() = viewModelScope.launch {
        val recoveryKey = crypto.generateRecoveryKey()
        val normalized = crypto.normalizeRecoveryKey(recoveryKey)
        val recoveryHash = crypto.hashSecret(normalized)
        prefsRepo.saveVaultCredentials(
            recoveryHash = recoveryHash,
            recoveryLast4 = normalized.takeLast(4)
        )
        _generatedRecoveryKey.value = recoveryKey
    }

    fun attemptVaultUnlock(secret: String, isPattern: Boolean, onFailed: () -> Unit) = viewModelScope.launch {
        if (_cooldownRemainingSec.value > 0) {
            onFailed()
            return@launch
        }
        val meta = vaultMeta.value
        val storedHash = if (isPattern) meta.patternHash else meta.pinHash
        val ok = !storedHash.isNullOrBlank() && crypto.verifySecret(secret, storedHash)
        if (ok) {
            prefsRepo.recordAuthResult(success = true)
            _isVaultUnlocked.value = true
            refreshVaultInventory()
        } else {
            prefsRepo.recordAuthResult(success = false)
            val newFailCount = meta.failedAttempts + 1
            if (meta.intruderSelfieOptIn && newFailCount == 3) {
                IntruderSelfieCapture.captureSilentFrontSnapshot(getApplication()) { bytes ->
                    mediaRepo.recordIntruderEvent(newFailCount, bytes)
                    refreshVaultInventory()
                }
            }
            onFailed()
        }
    }

    fun unlockWithBiometricSuccess() = viewModelScope.launch {
        prefsRepo.recordAuthResult(success = true)
        _isVaultUnlocked.value = true
        refreshVaultInventory()
    }

    fun unlockWithRecoveryKey(keyInput: String, onFailed: () -> Unit) = viewModelScope.launch {
        if (_cooldownRemainingSec.value > 0) {
            onFailed()
            return@launch
        }
        val meta = vaultMeta.value
        val normalized = crypto.normalizeRecoveryKey(keyInput)
        val ok = !meta.recoveryHash.isNullOrBlank() && crypto.verifySecret(normalized, meta.recoveryHash)
        if (ok) {
            prefsRepo.recordAuthResult(success = true)
            _isVaultUnlocked.value = true
            refreshVaultInventory()
        } else {
            prefsRepo.recordAuthResult(success = false)
            onFailed()
        }
    }

    fun lockVaultNow() {
        _isVaultUnlocked.value = false
        _generatedRecoveryKey.value = null
    }

    fun saveLocalContactHint(hint: String) = viewModelScope.launch {
        prefsRepo.setRecoveryContactHint(hint)
    }

    fun updateHardening(
        flagSecure: Boolean? = null,
        recentsBlur: Boolean? = null,
        flipToLock: Boolean? = null,
        intruderSelfie: Boolean? = null
    ) = viewModelScope.launch {
        prefsRepo.setHardeningOption(flagSecure, recentsBlur, flipToLock, intruderSelfie)
    }

    fun importMediaIntoVault(uri: Uri) = viewModelScope.launch {
        mediaRepo.importFromUri(uri)
            .onSuccess {
                refreshVaultInventory()
                _statusBanner.value = "${it.originalName} • AES-256-GCM"
            }
            .onFailure {
                _statusBanner.value = it.localizedMessage ?: "Import failed"
            }
    }

    suspend fun loadDecryptedMediaBitmap(itemId: String): Bitmap? =
        mediaRepo.decryptPreviewBitmap(itemId)

    fun deleteMediaItem(itemId: String) = viewModelScope.launch {
        try {
            mediaRepo.deleteItem(itemId)
            refreshVaultInventory()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _statusBanner.value = error.localizedMessage ?: "Unable to delete vault item"
        }
    }

    fun exportVaultArchive(destUri: Uri, passphrase: String) = viewModelScope.launch {
        mediaRepo.exportPortableVault(destUri, passphrase)
            .onSuccess { count -> _statusBanner.value = "Exported $count items (.vault)" }
            .onFailure { _statusBanner.value = it.localizedMessage ?: "Export failed" }
    }

    fun importVaultArchive(sourceUri: Uri, passphrase: String) = viewModelScope.launch {
        mediaRepo.importPortableVault(sourceUri, passphrase)
            .onSuccess { count ->
                refreshVaultInventory()
                _statusBanner.value = "Imported $count items (.vault)"
            }
            .onFailure { _statusBanner.value = it.localizedMessage ?: "Import failed" }
    }

    fun exportRecoveryBackup(destUri: Uri, recoveryKey: String, hint: String) = viewModelScope.launch {
        mediaRepo.exportLocalRecoveryBackup(destUri, recoveryKey, hint)
            .onSuccess { _statusBanner.value = "Encrypted backup saved locally" }
            .onFailure { _statusBanner.value = it.localizedMessage ?: "Backup failed" }
    }
}
