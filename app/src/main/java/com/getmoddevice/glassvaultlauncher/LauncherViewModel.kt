package com.getmoddevice.glassvaultlauncher

import android.app.Application
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.UserHandle
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.getmoddevice.glassvaultlauncher.data.icons.AppFilterParser
import com.getmoddevice.glassvaultlauncher.data.repository.VaultPersistedMeta
import com.getmoddevice.glassvaultlauncher.domain.model.AppFilterConfig
import com.getmoddevice.glassvaultlauncher.domain.model.AppFolder
import com.getmoddevice.glassvaultlauncher.domain.model.AppLanguage
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.ClockStyle
import com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterLayout
import com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterTheme
import com.getmoddevice.glassvaultlauncher.domain.model.ControlTilesState
import com.getmoddevice.glassvaultlauncher.domain.model.DrawerLayoutMode
import com.getmoddevice.glassvaultlauncher.domain.model.GlassTintPreset
import com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle
import com.getmoddevice.glassvaultlauncher.domain.model.IntruderLogEntry
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.domain.model.LockAnimationStyle
import com.getmoddevice.glassvaultlauncher.domain.model.MeshPreset
import com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode
import com.getmoddevice.glassvaultlauncher.domain.model.VaultMediaItem
import com.getmoddevice.glassvaultlauncher.domain.model.VaultSecurityState
import com.getmoddevice.glassvaultlauncher.service.BiometricAuthHelper
import com.getmoddevice.glassvaultlauncher.service.GlassNotificationListener
import com.getmoddevice.glassvaultlauncher.service.InstalledAppsLoader
import com.getmoddevice.glassvaultlauncher.service.IntruderSelfieCapture
import com.getmoddevice.glassvaultlauncher.service.LoadedAppRecord
import com.getmoddevice.glassvaultlauncher.service.SystemControlManager
import java.nio.charset.StandardCharsets
import java.util.UUID
import kotlinx.coroutines.Dispatchers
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
    private val localDb = app.localDatabase
    private val crypto = app.cryptoEngine
    private val controlMgr = SystemControlManager(application)
    private val launcherApps = application.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = refreshInstalledApps()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = refreshInstalledApps()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = refreshInstalledApps()
        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) =
            refreshInstalledApps()
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) =
            refreshInstalledApps()
    }

    val preferences: StateFlow<LauncherPreferences> = prefsRepo.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        LauncherPreferences()
    )

    val unreadBadges: StateFlow<Map<String, Int>> = GlassNotificationListener.badgeCounts

    private val _apps = MutableStateFlow<List<LoadedAppRecord>>(emptyList())
    val apps: StateFlow<List<LoadedAppRecord>> = _apps.asStateFlow()

    private val _appFilterConfig = MutableStateFlow(AppFilterConfig())
    val appFilterConfig: StateFlow<AppFilterConfig> = _appFilterConfig.asStateFlow()

    private val _tilesState = MutableStateFlow(controlMgr.readCurrentTileState())
    val tilesState: StateFlow<ControlTilesState> = _tilesState.asStateFlow()

    private val isVaultUnlockedState = MutableStateFlow(false)
    private val isDecoyModeState = MutableStateFlow(false)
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
        isVaultUnlockedState,
        isDecoyModeState
    ) { meta, unlocked, decoy ->
        VaultSecurityState(
            isConfigured = !meta.pinHash.isNullOrBlank() || !meta.patternHash.isNullOrBlank(),
            isUnlocked = unlocked,
            isDecoyMode = decoy,
            failedAttempts = meta.failedAttempts,
            cooldownUntilEpochMs = meta.cooldownUntilEpochMs,
            biometricAvailable = BiometricAuthHelper.isBiometricSupported(application),
            hasPin = !meta.pinHash.isNullOrBlank(),
            hasPattern = !meta.patternHash.isNullOrBlank(),
            hasDecoyPin = !meta.decoyPinHash.isNullOrBlank(),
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
        runCatching { launcherApps?.registerCallback(packageCallback, Handler(Looper.getMainLooper())) }
        refreshInstalledApps()
        loadDefaultAppFilter()
        observeCustomAppFilter()
        observeCooldownTicker()
    }

    override fun onCleared() {
        runCatching { launcherApps?.unregisterCallback(packageCallback) }
        super.onCleared()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val loaded = InstalledAppsLoader.loadLaunchableApps(getApplication())
            _apps.value = loaded
            autoResolveEmptyDockSlots(loaded)
        }
    }

    private suspend fun autoResolveEmptyDockSlots(loaded: List<LoadedAppRecord>) {
        val current = preferences.value.dockSlots
        if (current.none { it.packageName.isNullOrBlank() }) return
        val installed = loaded.map { it.info.packageName }.toSet()
        val resolved = InstalledAppsLoader.resolveDefaultDockPackages(getApplication(), installed)
        if (resolved.isEmpty()) return
        val updated = current.map { slot ->
            if (slot.packageName.isNullOrBlank()) {
                slot.copy(packageName = resolved[slot.role])
            } else {
                slot
            }
        }
        if (updated != current) {
            prefsRepo.setDockSlots(updated)
        }
    }

    fun refreshTileState() {
        val currentFlash = _tilesState.value.flashlightEnabled
        _tilesState.value = controlMgr.readCurrentTileState().copy(flashlightEnabled = currentFlash)
    }

    fun refreshUnreadBadges() {
        // Triggered on resume; GlassNotificationListener pushes live counts automatically when permitted.
    }

    private fun loadDefaultAppFilter() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val parser = getApplication<Application>().resources.getXml(R.xml.appfilter)
                AppFilterParser.parse(parser)
            }.onSuccess { parsed ->
                if (_appFilterConfig.value.mappings.isEmpty()) {
                    _appFilterConfig.value = parsed
                }
            }
        }
    }

    private fun observeCustomAppFilter() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                prefsRepo.customAppFilterXmlFlow.collect { customXml ->
                    if (!customXml.isNullOrBlank()) {
                        runCatching { AppFilterParser.parse(customXml) }
                            .onSuccess { _appFilterConfig.value = it }
                    }
                }
            }
        }
    }

    private fun observeCooldownTicker() {
        viewModelScope.launch {
            while (true) {
                val until = vaultMeta.value.cooldownUntilEpochMs
                val remMs = until - SystemClock.elapsedRealtime()
                _cooldownRemainingSec.value = if (remMs > 0) ((remMs + 999L) / 1000L).toInt() else 0
                delay(1000L)
            }
        }
    }

    fun refreshVaultInventory() {
        if (!isVaultUnlockedState.value) return
        val decoy = isDecoyModeState.value
        viewModelScope.launch {
            mediaRepo.listMediaItemsResult(decoy = decoy)
                .onSuccess { _vaultMedia.value = it }
                .onFailure { _statusBanner.value = str(R.string.msg_vault_import_failed) }
            _intruderLogs.value = if (decoy) emptyList() else mediaRepo.listIntruderLogs()
        }
    }

    fun setRecentsBlurred(blurred: Boolean) {
        _isRecentsBlurred.value = blurred && vaultMeta.value.recentsBlurEnabled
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

    fun postWidgetError() {
        _statusBanner.value = str(R.string.msg_widget_error)
    }

    fun setIconPack(style: IconPackStyle) = viewModelScope.launch {
        com.getmoddevice.glassvaultlauncher.data.icons.GlassIconEngine.clearPaletteCache()
        prefsRepo.setIconPackStyle(style)
    }

    fun setGlassTint(tint: GlassTintPreset) = viewModelScope.launch {
        com.getmoddevice.glassvaultlauncher.data.icons.GlassIconEngine.clearPaletteCache()
        prefsRepo.setGlassTintPreset(tint)
    }

    fun markHomeTipsSeen() = viewModelScope.launch { prefsRepo.setHasSeenHomeTipsPopup(true) }
    fun setParallaxTilt(enabled: Boolean) = viewModelScope.launch { prefsRepo.setParallaxTilt(enabled) }
    fun setControlCenterTheme(theme: ControlCenterTheme) =
        viewModelScope.launch { prefsRepo.setControlCenterTheme(theme) }
    fun setCustomAccent(hex: Long) = viewModelScope.launch { prefsRepo.setCustomAccent(hex) }
    fun setControlCenterLayout(layout: ControlCenterLayout) =
        viewModelScope.launch { prefsRepo.setControlCenterLayout(layout) }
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
    fun setDrawerLayoutMode(mode: DrawerLayoutMode) = viewModelScope.launch { prefsRepo.setDrawerLayoutMode(mode) }
    fun setDoubleTapLockEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDoubleTapLockEnabled(enabled) }
    fun completeOnboarding() = viewModelScope.launch { prefsRepo.setOnboardingCompleted(true) }
    fun setHomeWidgets(widgets: List<String>) = viewModelScope.launch { prefsRepo.setHomeWidgets(widgets) }

    fun applySystemWallpaper(
        uriString: String?,
        target: com.getmoddevice.glassvaultlauncher.ui.components.WallpaperApplyTarget
    ) = viewModelScope.launch {
        if (uriString.isNullOrBlank()) {
            _statusBanner.value = str(R.string.msg_wallpaper_failed)
            return@launch
        }
        controlMgr.applySystemWallpaper(uriString, target)
            .onSuccess { _statusBanner.value = str(R.string.msg_wallpaper_applied) }
            .onFailure { _statusBanner.value = str(R.string.msg_wallpaper_failed) }
    }

    fun isDeviceAdminActive(): Boolean = controlMgr.isDeviceAdminActive()

    fun recordAppLaunch(packageName: String) = viewModelScope.launch(Dispatchers.IO) {
        localDb.recordLaunch(packageName)
        val recent = localDb.loadRecentPackages(12)
        prefsRepo.setRecentPackages(recent)
    }

    fun createFolder(name: String, initialPackage: String? = null) = viewModelScope.launch {
        val clean = name.trim()
        if (clean.isEmpty()) return@launch
        val next = preferences.value.folders + AppFolder(
            id = UUID.randomUUID().toString(),
            name = clean,
            packageNames = listOfNotNull(initialPackage)
        )
        prefsRepo.setFolders(next)
        localDb.syncFolders(next)
    }

    fun renameFolder(folderId: String, newName: String) = viewModelScope.launch {
        val clean = newName.trim()
        if (clean.isEmpty()) return@launch
        val next = preferences.value.folders.map { if (it.id == folderId) it.copy(name = clean) else it }
        prefsRepo.setFolders(next)
        localDb.syncFolders(next)
    }

    fun deleteFolder(folderId: String) = viewModelScope.launch {
        val next = preferences.value.folders.filterNot { it.id == folderId }
        prefsRepo.setFolders(next)
        localDb.syncFolders(next)
    }

    fun toggleAppInFolder(folderId: String, packageName: String) = viewModelScope.launch {
        val next = preferences.value.folders.map { folder ->
            if (folder.id != folderId) {
                folder
            } else {
                val updated = if (packageName in folder.packageNames) {
                    folder.packageNames - packageName
                } else {
                    folder.packageNames + packageName
                }
                folder.copy(packageNames = updated)
            }
        }
        prefsRepo.setFolders(next)
        localDb.syncFolders(next)
    }

    fun addAppToHome(packageName: String, label: String) = viewModelScope.launch {
        val current = preferences.value.homeApps
        if (packageName !in current) {
            prefsRepo.setHomeApps(current + packageName)
        }
        _statusBanner.value = str(R.string.msg_added_to_home, label)
    }

    fun removeAppFromHome(packageName: String, label: String) = viewModelScope.launch {
        prefsRepo.setHomeApps(preferences.value.homeApps - packageName)
        _statusBanner.value = str(R.string.msg_removed_from_home, label)
    }

    fun moveDockSlot(fromIndex: Int, toIndex: Int) = viewModelScope.launch {
        val current = preferences.value.dockSlots.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return@launch
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        prefsRepo.setDockSlots(current)
    }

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

    fun importAppFilterXml(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            val stream = getApplication<Application>().contentResolver.openInputStream(uri)
                ?: error("Unable to open XML file")
            val bytes = stream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    require(total <= AppFilterParser.MAX_XML_BYTES) { "XML too large" }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
            val xml = String(bytes, StandardCharsets.UTF_8)
            val parsed = AppFilterParser.parse(xml)
            prefsRepo.setCustomAppFilterXml(xml)
            parsed
        }.onSuccess { parsed ->
            _appFilterConfig.value = parsed
            _statusBanner.value = str(R.string.msg_appfilter_loaded, parsed.mappings.size)
        }.onFailure {
            _statusBanner.value = str(R.string.msg_appfilter_error)
        }
    }

    fun onTileAction(tileId: String) {
        val current = _tilesState.value
        when (tileId) {
            "wifi" -> {
                if (controlMgr.openSafeConnectivityPanel(Settings.Panel.ACTION_WIFI)) {
                    _statusBanner.value = str(R.string.cc_safe_fallback_hint)
                }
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
                val changed = controlMgr.tryToggleAutoRotate(target)
                if (changed) {
                    _tilesState.value = current.copy(autoRotateEnabled = target)
                } else {
                    refreshTileState()
                }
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
        val clamped = fraction.coerceIn(0.05f, 1f)
        if (controlMgr.trySetSystemBrightness(clamped)) {
            _tilesState.value = _tilesState.value.copy(brightness = clamped)
        } else {
            refreshTileState()
        }
    }

    fun setVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _tilesState.value = _tilesState.value.copy(volume = clamped)
        controlMgr.setMediaVolumeFraction(clamped)
    }

    private fun isValidNumericPin(pin: String): Boolean = pin.length in 4..8 && pin.all { it.isDigit() }

    private fun canConfigureVault(meta: VaultPersistedMeta): Boolean {
        val isInitialSetup = meta.pinHash.isNullOrBlank() && meta.patternHash.isNullOrBlank()
        return isInitialSetup || isVaultUnlockedState.value
    }

    fun configureVaultLock(pin: String, pattern: String, decoyPin: String = "") = viewModelScope.launch {
        val meta = vaultMeta.value
        if (!canConfigureVault(meta)) return@launch

        val invalidPin = pin.isNotEmpty() && !isValidNumericPin(pin)
        val invalidDecoy = decoyPin.isNotEmpty() && (!isValidNumericPin(decoyPin) || decoyPin == pin)
        if (invalidPin || invalidDecoy) {
            _statusBanner.value = str(R.string.msg_vault_import_failed)
            return@launch
        }

        val pinHash = if (pin.isNotEmpty()) crypto.hashSecret(pin) else null
        val patternHash = if (pattern.length >= 4) crypto.hashSecret(pattern) else null
        val decoyHash = if (decoyPin.isNotEmpty()) crypto.hashSecret(decoyPin) else null
        if (pinHash == null && patternHash == null) return@launch

        val recoveryKey = crypto.generateRecoveryKey()
        val normalized = crypto.normalizeRecoveryKey(recoveryKey)
        prefsRepo.saveVaultCredentials(
            pinHash = pinHash,
            patternHash = patternHash,
            decoyPinHash = decoyHash,
            recoveryHash = crypto.hashSecret(normalized),
            recoveryLast4 = normalized.takeLast(4)
        )
        _generatedRecoveryKey.value = recoveryKey
        isDecoyModeState.value = false
        isVaultUnlockedState.value = true
    }

    fun regenerateRecoveryKey() = viewModelScope.launch {
        if (!isVaultUnlockedState.value) return@launch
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
        val meta = vaultMeta.value
        if (meta.cooldownUntilEpochMs > SystemClock.elapsedRealtime()) {
            onFailed()
            return@launch
        }
        val storedHash = if (isPattern) meta.patternHash else meta.pinHash
        val matchesReal = !storedHash.isNullOrBlank() && crypto.verifySecret(secret, storedHash)
        val matchesDecoy = !isPattern && !meta.decoyPinHash.isNullOrBlank() &&
            crypto.verifySecret(secret, meta.decoyPinHash)

        when {
            matchesReal -> {
                prefsRepo.recordAuthResult(success = true)
                isDecoyModeState.value = false
                isVaultUnlockedState.value = true
                refreshVaultInventory()
            }
            matchesDecoy -> {
                prefsRepo.recordAuthResult(success = true)
                isDecoyModeState.value = true
                isVaultUnlockedState.value = true
                _statusBanner.value = str(R.string.msg_decoy_active)
                refreshVaultInventory()
            }
            else -> {
                val newFailCount = prefsRepo.recordAuthResult(success = false)
                if (meta.intruderSelfieOptIn && newFailCount >= 3) {
                    IntruderSelfieCapture.captureSilentFrontSnapshot(getApplication()) { bytes ->
                        mediaRepo.recordIntruderEvent(newFailCount, bytes)
                        refreshVaultInventory()
                    }
                }
                onFailed()
            }
        }
    }

    fun unlockWithBiometricSuccess() = viewModelScope.launch {
        prefsRepo.recordAuthResult(success = true)
        isDecoyModeState.value = false
        isVaultUnlockedState.value = true
        refreshVaultInventory()
    }

    fun unlockWithRecoveryKey(keyInput: String, onFailed: () -> Unit) = viewModelScope.launch {
        val meta = vaultMeta.value
        if (meta.cooldownUntilEpochMs > SystemClock.elapsedRealtime()) {
            onFailed()
            return@launch
        }
        val normalized = crypto.normalizeRecoveryKey(keyInput)
        val ok = !meta.recoveryHash.isNullOrBlank() && crypto.verifySecret(normalized, meta.recoveryHash)
        if (ok) {
            prefsRepo.recordAuthResult(success = true)
            isDecoyModeState.value = false
            isVaultUnlockedState.value = true
            refreshVaultInventory()
        } else {
            val newFailCount = prefsRepo.recordAuthResult(success = false)
            if (meta.intruderSelfieOptIn && newFailCount >= 3) {
                IntruderSelfieCapture.captureSilentFrontSnapshot(getApplication()) { bytes ->
                    mediaRepo.recordIntruderEvent(newFailCount, bytes)
                }
            }
            onFailed()
        }
    }

    fun lockVaultNow() {
        isVaultUnlockedState.value = false
        isDecoyModeState.value = false
        _vaultMedia.value = emptyList()
        _intruderLogs.value = emptyList()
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
        if (!isVaultUnlockedState.value) return@launch
        mediaRepo.importFromUri(uri, decoy = isDecoyModeState.value)
            .onSuccess {
                refreshVaultInventory()
                _statusBanner.value = str(R.string.msg_vault_imported, it.originalName)
            }
            .onFailure {
                _statusBanner.value = str(R.string.msg_vault_import_failed)
            }
    }

    suspend fun loadDecryptedMediaBitmap(itemId: String): Bitmap? {
        if (!isVaultUnlockedState.value) return null
        return mediaRepo.decryptPreviewBitmap(itemId, decoy = isDecoyModeState.value)
    }

    fun deleteMediaItem(itemId: String) = viewModelScope.launch {
        if (!isVaultUnlockedState.value) return@launch
        mediaRepo.deleteItem(itemId, decoy = isDecoyModeState.value)
        refreshVaultInventory()
    }

    fun exportVaultArchive(destUri: Uri, passphrase: String) = viewModelScope.launch {
        if (!isVaultUnlockedState.value) return@launch
        mediaRepo.exportPortableVault(destUri, passphrase, decoy = isDecoyModeState.value)
            .onSuccess { count -> _statusBanner.value = str(R.string.msg_vault_exported, count) }
            .onFailure { _statusBanner.value = str(R.string.msg_vault_export_failed) }
    }

    fun importVaultArchive(sourceUri: Uri, passphrase: String) = viewModelScope.launch {
        if (!isVaultUnlockedState.value) return@launch
        mediaRepo.importPortableVault(sourceUri, passphrase, decoy = isDecoyModeState.value)
            .onSuccess { count ->
                refreshVaultInventory()
                _statusBanner.value = str(R.string.msg_vault_archive_imported, count)
            }
            .onFailure { _statusBanner.value = str(R.string.msg_vault_import_failed) }
    }

    fun exportRecoveryBackup(destUri: Uri, recoveryKey: String, hint: String) = viewModelScope.launch {
        mediaRepo.exportLocalRecoveryBackup(destUri, recoveryKey, hint)
            .onSuccess { _statusBanner.value = str(R.string.msg_backup_saved) }
            .onFailure { _statusBanner.value = str(R.string.msg_backup_failed) }
    }

    fun exportLauncherBackup(destUri: Uri, passphrase: String) = viewModelScope.launch {
        prefsRepo.exportEncryptedBackup(destUri, passphrase)
            .onSuccess { _statusBanner.value = str(R.string.msg_backup_saved) }
            .onFailure { _statusBanner.value = str(R.string.msg_backup_failed) }
    }

    fun importLauncherBackup(sourceUri: Uri, passphrase: String) = viewModelScope.launch {
        prefsRepo.importEncryptedBackup(sourceUri, passphrase)
            .onSuccess { payload ->
                localDb.syncFolders(payload.folders)
                _statusBanner.value = str(R.string.msg_backup_restored)
            }
            .onFailure { _statusBanner.value = str(R.string.msg_backup_failed) }
    }

    private fun str(resId: Int, vararg args: Any): String = getApplication<Application>().getString(resId, *args)
}
