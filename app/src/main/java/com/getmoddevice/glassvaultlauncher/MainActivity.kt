package com.getmoddevice.glassvaultlauncher

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.getmoddevice.glassvaultlauncher.domain.model.AppLanguage
import com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode
import com.getmoddevice.glassvaultlauncher.service.SensorParallaxController
import com.getmoddevice.glassvaultlauncher.ui.components.LockAnimationOverlay
import com.getmoddevice.glassvaultlauncher.ui.components.WallpaperBackground
import com.getmoddevice.glassvaultlauncher.ui.screens.ControlCenterScreen
import com.getmoddevice.glassvaultlauncher.ui.screens.HomeAndDrawerScreen
import com.getmoddevice.glassvaultlauncher.ui.screens.OnboardingOverlay
import com.getmoddevice.glassvaultlauncher.ui.screens.SettingsAboutScreen
import com.getmoddevice.glassvaultlauncher.ui.screens.StudioScreen
import com.getmoddevice.glassvaultlauncher.ui.screens.VaultScreen
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassVaultTheme
import com.getmoddevice.glassvaultlauncher.ui.theme.resolveAccentColor

enum class LauncherRoute {
    HOME,
    DRAWER,
    CONTROL,
    STUDIO,
    VAULT,
    SETTINGS
}

internal fun shouldSetVaultSecureFlag(route: LauncherRoute, enabled: Boolean): Boolean =
    enabled && route == LauncherRoute.VAULT

internal fun shouldHideVaultRecentsScreenshot(route: LauncherRoute, enabled: Boolean): Boolean =
    enabled && route == LauncherRoute.VAULT

class MainActivity : AppCompatActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private val pendingTabState = mutableStateOf<LauncherRoute?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        pendingTabState.value = tabFromIntent(intent)
        val initialTab = pendingTabState.value ?: LauncherRoute.HOME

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
            val unreadBadges by viewModel.unreadBadges.collectAsStateWithLifecycle()

            var activeRoute by remember { mutableStateOf(initialTab) }
            val pending by pendingTabState
            LaunchedEffect(pending) {
                pending?.let {
                    activeRoute = it
                    pendingTabState.value = null
                }
            }

            // Predictable predictive-back: return non-HOME routes back to HOME.
            BackHandler(enabled = activeRoute != LauncherRoute.HOME || isLockPreview) {
                if (isLockPreview) {
                    viewModel.triggerLockAnimationPreview(false)
                } else {
                    activeRoute = LauncherRoute.HOME
                }
            }

            var sensorPitch by remember { mutableFloatStateOf(0f) }
            var sensorRoll by remember { mutableFloatStateOf(0f) }
            val snackbarHostState = remember { SnackbarHostState() }

            // Scoped FLAG_SECURE: only block screenshots on Vault, NEVER globally on Home screen.
            LaunchedEffect(activeRoute, vaultState.flagSecureEnabled, vaultState.recentsBlurEnabled) {
                val shouldSecure = shouldSetVaultSecureFlag(activeRoute, vaultState.flagSecureEnabled)
                if (shouldSecure) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val hideScreenshot = shouldHideVaultRecentsScreenshot(activeRoute, vaultState.recentsBlurEnabled)
                    runCatching { setRecentsScreenshotEnabled(!hideScreenshot) }
                }
            }

            // Single locale authority via AppCompatDelegate (zero conflicting createConfigurationContext).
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

            // Hardware 3D gyro/accel parallax + Flip-to-Lock Vault guard
            DisposableEffect(prefs.parallaxTiltEnabled, vaultState.flipToLockEnabled) {
                val controller = SensorParallaxController(
                    context = this@MainActivity,
                    onTiltChanged = { pitch, roll ->
                        if (prefs.parallaxTiltEnabled) {
                            sensorPitch = pitch
                            sensorRoll = roll
                        }
                    },
                    onFaceDownFlip = {
                        viewModel.lockVaultNow()
                        activeRoute = LauncherRoute.HOME
                    }
                ).apply {
                    flipToLockEnabled = vaultState.flipToLockEnabled
                    start()
                }
                onDispose { controller.stop() }
            }

            LaunchedEffect(statusBanner) {
                val msg = statusBanner
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearStatusBanner()
                }
            }

            val accentColor = resolveAccentColor(prefs.controlCenterTheme, prefs.customAccentHex)
            val isDark = when (prefs.themeMode) {
                ThemeMode.DARK_GLASS -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            GlassVaultTheme(themeMode = prefs.themeMode, accentColor = accentColor) {
                Box(modifier = Modifier.fillMaxSize()) {
                    WallpaperBackground(
                        meshPreset = prefs.homeMeshPreset,
                        wallpaperUri = prefs.homeWallpaperUri,
                        blurRadius = if (isRecentsBlurred && activeRoute == LauncherRoute.VAULT) {
                            24f
                        } else {
                            prefs.homeBlurRadius
                        },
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
                            .then(
                                if (isRecentsBlurred && activeRoute == LauncherRoute.VAULT) {
                                    Modifier.blur(20.dp)
                                } else {
                                    Modifier
                                }
                            )

                        when (activeRoute) {
                            LauncherRoute.HOME, LauncherRoute.DRAWER -> HomeAndDrawerScreen(
                                apps = apps,
                                preferences = prefs,
                                appFilter = appFilter,
                                unreadBadges = unreadBadges,
                                accentColor = accentColor,
                                sensorPitch = sensorPitch,
                                sensorRoll = sensorRoll,
                                isDrawerMode = activeRoute == LauncherRoute.DRAWER,
                                onOpenDrawer = { activeRoute = LauncherRoute.DRAWER },
                                onCloseDrawer = { activeRoute = LauncherRoute.HOME },
                                onOpenControlCenter = { activeRoute = LauncherRoute.CONTROL },
                                onOpenVault = { activeRoute = LauncherRoute.VAULT },
                                onOpenSettings = { activeRoute = LauncherRoute.SETTINGS },
                                onOpenStudio = { activeRoute = LauncherRoute.STUDIO },
                                onMarkHomeTipsSeen = viewModel::markHomeTipsSeen,
                                onTriggerLock = { viewModel.triggerLockAnimationPreview(true) },
                                onRecordAppLaunch = viewModel::recordAppLaunch,
                                onSaveOverride = viewModel::saveAppOverride,
                                onClearOverride = viewModel::clearAppOverride,
                                onHidePackage = { pkg -> viewModel.setPackageHidden(pkg, true) },
                                onAddToHome = viewModel::addAppToHome,
                                onRemoveFromHome = viewModel::removeAppFromHome,
                                onUpdateDockSlot = viewModel::updateDockSlot,
                                onMoveDockSlot = viewModel::moveDockSlot,
                                onUpdateHomeWidgets = viewModel::setHomeWidgets,
                                onCreateFolder = viewModel::createFolder,
                                onRenameFolder = viewModel::renameFolder,
                                onDeleteFolder = viewModel::deleteFolder,
                                onToggleAppInFolder = viewModel::toggleAppInFolder,
                                onWidgetError = viewModel::postWidgetError,
                                modifier = contentMod
                            )
                            LauncherRoute.CONTROL -> ControlCenterScreen(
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
                            LauncherRoute.STUDIO -> StudioScreen(
                                preferences = prefs,
                                appFilter = appFilter,
                                accentColor = accentColor,
                                sensorPitch = sensorPitch,
                                sensorRoll = sensorRoll,
                                onSelectIconPack = viewModel::setIconPack,
                                onSelectGlassTint = viewModel::setGlassTint,
                                onToggleParallax = viewModel::setParallaxTilt,
                                onImportAppFilter = viewModel::importAppFilterXml,
                                onSelectHomeMesh = viewModel::setHomeMesh,
                                onSelectLockMesh = viewModel::setLockMesh,
                                onSelectHomeWallpaper = viewModel::setHomeWallpaperUri,
                                onSelectLockWallpaper = viewModel::setLockWallpaperUri,
                                onApplySystemWallpaper = viewModel::applySystemWallpaper,
                                onHomeBlurChange = viewModel::setHomeBlur,
                                onLockBlurChange = viewModel::setLockBlur,
                                onSelectClockStyle = viewModel::setClockStyle,
                                onSelectLockAnim = viewModel::setLockAnimation,
                                onToggleReducedMotion = viewModel::setReducedMotion,
                                onPreviewLock = { viewModel.triggerLockAnimationPreview(true) },
                                isDeviceAdminActive = viewModel.isDeviceAdminActive(),
                                onSelectCcTheme = viewModel::setControlCenterTheme,
                                onSelectCustomAccent = viewModel::setCustomAccent,
                                onSelectCcLayout = viewModel::setControlCenterLayout,
                                modifier = contentMod
                            )
                            LauncherRoute.VAULT -> VaultScreen(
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
                            LauncherRoute.SETTINGS -> SettingsAboutScreen(
                                preferences = prefs,
                                accentColor = accentColor,
                                onSelectLanguage = viewModel::setLanguage,
                                onSelectThemeMode = viewModel::setThemeMode,
                                onSelectDrawerLayout = viewModel::setDrawerLayoutMode,
                                onToggleGestureDoubleTap = viewModel::setDoubleTapLockEnabled,
                                onExportFullBackup = viewModel::exportLauncherBackup,
                                onImportFullBackup = viewModel::importLauncherBackup,
                                onOpenStudio = { activeRoute = LauncherRoute.STUDIO },
                                onOpenControl = { activeRoute = LauncherRoute.CONTROL },
                                modifier = contentMod
                            )
                        }
                    }

                    if (!prefs.onboardingCompleted) {
                        OnboardingOverlay(
                            accentColor = accentColor,
                            onComplete = viewModel::completeOnboarding
                        )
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

                    if (isRecentsBlurred && activeRoute == LauncherRoute.VAULT) {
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

    override fun onPause() {
        super.onPause()
        viewModel.setRecentsBlurred(true)
    }

    override fun onResume() {
        super.onResume()
        viewModel.setRecentsBlurred(false)
        viewModel.refreshTileState()
        viewModel.refreshUnreadBadges()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingTabState.value = tabFromIntent(intent)
    }

    private fun tabFromIntent(intent: android.content.Intent?): LauncherRoute? = when (
        intent?.getStringExtra(
            "open_tab"
        )
    ) {
        "vault" -> LauncherRoute.VAULT
        "control" -> LauncherRoute.CONTROL
        "drawer" -> LauncherRoute.DRAWER
        "studio" -> LauncherRoute.STUDIO
        "settings" -> LauncherRoute.SETTINGS
        "home" -> LauncherRoute.HOME
        else -> null
    }
}
