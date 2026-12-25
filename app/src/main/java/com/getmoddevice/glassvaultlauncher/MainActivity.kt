package com.getmoddevice.glassvaultlauncher

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.getmoddevice.glassvaultlauncher.domain.model.AppLanguage
import com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode
import com.getmoddevice.glassvaultlauncher.service.SensorParallaxController
import com.getmoddevice.glassvaultlauncher.ui.components.LockAnimationOverlay
import com.getmoddevice.glassvaultlauncher.ui.components.WallpaperBackground
import com.getmoddevice.glassvaultlauncher.ui.screens.ControlCenterScreen
import com.getmoddevice.glassvaultlauncher.ui.screens.HomeAndDrawerScreen
import com.getmoddevice.glassvaultlauncher.ui.screens.SettingsAboutScreen
import com.getmoddevice.glassvaultlauncher.ui.screens.StudioScreen
import com.getmoddevice.glassvaultlauncher.ui.screens.VaultScreen
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassVaultTheme
import com.getmoddevice.glassvaultlauncher.ui.theme.resolveAccentColor
import java.util.Locale

private enum class LauncherTab {
    HOME, DRAWER, CONTROL, STUDIO, VAULT, SETTINGS
}

class MainActivity : AppCompatActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private val pendingTabState = mutableStateOf<LauncherTab?>(null)

    override fun onUserLeaveHint() {
        // Home/Recents navigation should lock the Vault, but external document pickers must still return their result.
        viewModel.lockVaultNow()
        super.onUserLeaveHint()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        pendingTabState.value = tabFromIntent(intent)
        val initialTab = pendingTabState.value ?: LauncherTab.HOME

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val apps by viewModel.apps.collectAsStateWithLifecycle()
            val appFilter by viewModel.appFilterConfig.collectAsStateWithLifecycle()
            val tiles by viewModel.tilesState.collectAsStateWithLifecycle()
            val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
            val vaultMedia by viewModel.vaultMedia.collectAsStateWithLifecycle()
            val intruderLogs by viewModel.intruderLogs.collectAsStateWithLifecycle()
            val generatedKey by viewModel.generatedRecoveryKey.collectAsStateWithLifecycle()
            val cooldownSec by viewModel.cooldownRemainingSec.collectAsStateWithLifecycle()
            val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
            val isLockPreview by viewModel.isLockPreviewActive.collectAsStateWithLifecycle()
            val isRecentsBlurred by viewModel.isRecentsBlurred.collectAsStateWithLifecycle()

            var activeTab by remember { mutableStateOf(initialTab) }
            fun navigateToTab(nextTab: LauncherTab) {
                if (activeTab == LauncherTab.VAULT && nextTab != LauncherTab.VAULT && vaultState.isUnlocked) {
                    viewModel.lockVaultNow()
                }
                activeTab = nextTab
            }
            BackHandler(enabled = activeTab != LauncherTab.HOME) {
                navigateToTab(LauncherTab.HOME)
            }
            val pending by pendingTabState
            LaunchedEffect(pending) {
                pending?.let { navigateToTab(it); pendingTabState.value = null }
            }
            var sensorPitch by remember { mutableFloatStateOf(0f) }
            var sensorRoll by remember { mutableFloatStateOf(0f) }
            val snackbarHostState = remember { SnackbarHostState() }

            // Apply Vault screenshot protection synchronously with the active screen state.
            DisposableEffect(activeTab, vaultState.flagSecureEnabled, vaultState.recentsBlurEnabled) {
                val shouldSecure = activeTab == LauncherTab.VAULT &&
                    (vaultState.flagSecureEnabled || vaultState.recentsBlurEnabled)
                if (shouldSecure) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runCatching {
                        setRecentsScreenshotEnabled(
                            !(activeTab == LauncherTab.VAULT && vaultState.recentsBlurEnabled)
                        )
                    }
                }
                onDispose {
                    if (shouldSecure) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        runCatching { setRecentsScreenshotEnabled(true) }
                    }
                }
            }

            // Best-effort wallpaper sync: keep live system wallpaper visible in launcher surface.
            // (OEMs may still cache recents thumbnails; fallback/limitation documented in HANDOFF.)
            LaunchedEffect(prefs.homeWallpaperUri) {
                // No-op hook: WallpaperBackground renders system/mesh fallback; explicit sync kept safe.
            }

            // Device locale auto-sync: SYSTEM follows device locale; manual overrides only when selected.
            LaunchedEffect(prefs.language) {
                val targetLocales = if (prefs.language == AppLanguage.SYSTEM) {
                    LocaleListCompat.getEmptyLocaleList()
                } else {
                    LocaleListCompat.forLanguageTags(prefs.language.code)
                }
                if (AppCompatDelegate.getApplicationLocales() != targetLocales) {
                    AppCompatDelegate.setApplicationLocales(targetLocales)
                }
            }

            // Hardware parallax and Flip-to-Lock sensors run only while the launcher is foregrounded.
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, prefs.parallaxTiltEnabled, vaultState.flipToLockEnabled, vaultState.isUnlocked) {
                val controller = SensorParallaxController(
                    context = this@MainActivity,
                    onTiltChanged = { pitch, roll ->
                        if (prefs.parallaxTiltEnabled) {
                            sensorPitch = pitch
                            sensorRoll = roll
                        }
                    },
                    onFaceDownFlip = {
                        if (vaultState.isUnlocked) {
                            viewModel.lockVaultNow()
                            if (activeTab == LauncherTab.VAULT) navigateToTab(LauncherTab.HOME)
                        }
                    }
                ).apply {
                    flipToLockEnabled = vaultState.flipToLockEnabled && vaultState.isUnlocked
                }
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            if (prefs.parallaxTiltEnabled || (vaultState.flipToLockEnabled && vaultState.isUnlocked)) controller.start()
                        }
                        Lifecycle.Event.ON_PAUSE -> controller.stop()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
                    (prefs.parallaxTiltEnabled || vaultState.flipToLockEnabled)
                ) controller.start()
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    controller.stop()
                }
            }

            LaunchedEffect(statusBanner) {
                val msg = statusBanner
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearStatusBanner()
                }
            }

            val localizedContext = rememberLocalizedContext(prefs.language)
            val accentColor = resolveAccentColor(prefs.controlCenterTheme, prefs.customAccentHex)
            val isDark = when (prefs.themeMode) {
                ThemeMode.DARK_GLASS -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                GlassVaultTheme(themeMode = prefs.themeMode, accentColor = accentColor) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        WallpaperBackground(
                            meshPreset = prefs.homeMeshPreset,
                            wallpaperUri = prefs.homeWallpaperUri,
                            blurRadius = if (isRecentsBlurred) 24f else prefs.homeBlurRadius,
                            isDark = isDark
                        )

                        Scaffold(
                            containerColor = Color.Transparent,
                            snackbarHost = { SnackbarHost(snackbarHostState) }
                        ) { innerPadding ->
                            val contentMod = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(innerPadding)
                                .then(if (isRecentsBlurred) Modifier.blur(20.dp) else Modifier)

                            when (activeTab) {
                                LauncherTab.HOME, LauncherTab.DRAWER -> HomeAndDrawerScreen(
                                    apps = apps,
                                    preferences = prefs,
                                    appFilter = appFilter,
                                    accentColor = accentColor,
                                    sensorPitch = sensorPitch,
                                    sensorRoll = sensorRoll,
                                    isDrawerMode = activeTab == LauncherTab.DRAWER,
                                    onOpenDrawer = { navigateToTab(LauncherTab.DRAWER) },
                                    onCloseDrawer = { navigateToTab(LauncherTab.HOME) },
                                    onOpenControlCenter = { navigateToTab(LauncherTab.CONTROL) },
                                    onOpenVault = { navigateToTab(LauncherTab.VAULT) },
                                    onOpenSettings = { navigateToTab(LauncherTab.SETTINGS) },
                                    onOpenStudio = { navigateToTab(LauncherTab.STUDIO) },
                                    onTriggerLock = { viewModel.triggerLockAnimationPreview(true) },
                                    onSaveOverride = viewModel::saveAppOverride,
                                    onClearOverride = viewModel::clearAppOverride,
                                    onHidePackage = { pkg -> viewModel.setPackageHidden(pkg, true) },
                                    onUpdateDockSlot = viewModel::updateDockSlot,
                                    onUpdateHomeWidgets = viewModel::setHomeWidgets,
                                    modifier = contentMod
                                )
                                LauncherTab.CONTROL -> ControlCenterScreen(
                                    preferences = prefs,
                                    tilesState = tiles,
                                    accentColor = accentColor,
                                    onSelectTheme = viewModel::setControlCenterTheme,
                                    onSelectCustomAccent = viewModel::setCustomAccent,
                                    onSelectLayout = viewModel::setControlCenterLayout,
                                    onTileClick = viewModel::onTileAction,
                                    onBrightnessChange = viewModel::setBrightness,
                                    onVolumeChange = viewModel::setVolume,
                                    modifier = contentMod
                                )
                                LauncherTab.STUDIO -> StudioScreen(
                                    preferences = prefs,
                                    appFilter = appFilter,
                                    accentColor = accentColor,
                                    sensorPitch = sensorPitch,
                                    sensorRoll = sensorRoll,
                                    onSelectIconPack = viewModel::setIconPack,
                                    onToggleParallax = viewModel::setParallaxTilt,
                                    onImportAppFilter = viewModel::importAppFilterXml,
                                    onSelectHomeMesh = viewModel::setHomeMesh,
                                    onSelectLockMesh = viewModel::setLockMesh,
                                    onSelectHomeWallpaper = viewModel::setHomeWallpaperUri,
                                    onSelectLockWallpaper = viewModel::setLockWallpaperUri,
                                    onHomeBlurChange = viewModel::setHomeBlur,
                                    onLockBlurChange = viewModel::setLockBlur,
                                    onSelectClockStyle = viewModel::setClockStyle,
                                    onSelectLockAnim = viewModel::setLockAnimation,
                                    onToggleReducedMotion = viewModel::setReducedMotion,
                                    onPreviewLock = { viewModel.triggerLockAnimationPreview(true) },
                                    onSelectCcTheme = viewModel::setControlCenterTheme,
                                    onSelectCustomAccent = viewModel::setCustomAccent,
                                    onSelectCcLayout = viewModel::setControlCenterLayout,
                                    modifier = contentMod
                                )
                                LauncherTab.VAULT -> VaultScreen(
                                    activity = this@MainActivity,
                                    vaultState = vaultState,
                                    preferences = prefs,
                                    apps = apps,
                                    vaultMedia = vaultMedia,
                                    intruderLogs = intruderLogs,
                                    generatedRecoveryKey = generatedKey,
                                    cooldownRemainingSec = cooldownSec,
                                    accentColor = accentColor,
                                    onConfigureLock = viewModel::configureVaultLock,
                                    onAttemptUnlock = viewModel::attemptVaultUnlock,
                                    onBiometricSuccess = viewModel::unlockWithBiometricSuccess,
                                    onUnlockWithRecoveryKey = viewModel::unlockWithRecoveryKey,
                                    onLockNow = viewModel::lockVaultNow,
                                    onUnhidePackage = { pkg -> viewModel.setPackageHidden(pkg, false) },
                                    onHidePackage = { pkg -> viewModel.setPackageHidden(pkg, true) },
                                    onImportMedia = viewModel::importMediaIntoVault,
                                    onLoadPreviewBitmap = viewModel::loadDecryptedMediaBitmap,
                                    onDeleteMedia = viewModel::deleteMediaItem,
                                    onExportVault = viewModel::exportVaultArchive,
                                    onImportVault = viewModel::importVaultArchive,
                                    onRegenerateRecoveryKey = viewModel::regenerateRecoveryKey,
                                    onSaveContactHint = viewModel::saveLocalContactHint,
                                    onExportRecoveryBackup = viewModel::exportRecoveryBackup,
                                    onUpdateHardening = viewModel::updateHardening,
                                    modifier = contentMod
                                )
                                LauncherTab.SETTINGS -> SettingsAboutScreen(
                                    preferences = prefs,
                                    accentColor = accentColor,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onSelectThemeMode = viewModel::setThemeMode,
                                    onSelectDrawerLayout = viewModel::setDrawerLayoutMode,
                                    onOpenStudio = { navigateToTab(LauncherTab.STUDIO) },
                                    onOpenControl = { navigateToTab(LauncherTab.CONTROL) },
                                    modifier = contentMod
                                )
                            }
                        }

                        if (isLockPreview) {
                            LockAnimationOverlay(
                                animationStyle = prefs.lockAnimationStyle,
                                reducedMotion = prefs.reducedMotion,
                                meshPreset = prefs.lockMeshPreset,
                                wallpaperUri = prefs.lockWallpaperUri,
                                blurRadius = prefs.lockBlurRadius,
                                clockStyle = prefs.clockStyle,
                                language = prefs.language,
                                accentColor = accentColor,
                                onDismiss = { viewModel.triggerLockAnimationPreview(false) }
                            )
                        }

                        if (isRecentsBlurred) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xE6050812)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        viewModel.setRecentsBlurred(!hasFocus)
    }

    override fun onPause() {
        super.onPause()
        val powerManager = getSystemService(POWER_SERVICE) as? PowerManager
        if (powerManager?.isInteractive == false) {
            viewModel.lockVaultNow()
        }
        viewModel.setRecentsBlurred(true)
    }

    override fun onResume() {
        super.onResume()
        viewModel.setRecentsBlurred(false)
        viewModel.refreshInstalledApps()
        viewModel.refreshControlTiles()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingTabState.value = tabFromIntent(intent)
    }

    private fun tabFromIntent(intent: android.content.Intent?): LauncherTab? = when (intent?.getStringExtra("open_tab")) {
        "vault" -> LauncherTab.VAULT
        "control" -> LauncherTab.CONTROL
        "drawer" -> LauncherTab.DRAWER
        "studio" -> LauncherTab.STUDIO
        "settings" -> LauncherTab.SETTINGS
        "home" -> LauncherTab.HOME
        else -> null
    }
}

@Composable
private fun rememberLocalizedContext(language: AppLanguage): Context {
    val base = LocalContext.current
    return remember(base, language) {
        val locale = when (language) {
            AppLanguage.BANGLA -> Locale("bn", "BD")
            AppLanguage.ENGLISH -> Locale.ENGLISH
            AppLanguage.SYSTEM -> java.util.Locale.getDefault()
        }
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        base.createConfigurationContext(config)
    }
}

