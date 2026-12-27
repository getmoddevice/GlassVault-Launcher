package com.getmoddevice.glassvaultlauncher.domain.model

import kotlinx.serialization.Serializable

enum class IconPackStyle(val id: String) {
    LIQUID_GLASS("liquid_glass"),
    CRYSTAL_CLEAR("crystal_clear"),
    SMOKED_GLASS("smoked_glass"),
    OBSIDIAN_MONO("obsidian_mono"),
    PASTEL_FROST("pastel_frost"),
    VIVID_GLASS("vivid_glass"),
    NEON_RIM("neon_rim"),
    AURORA_GLASS("aurora_glass"),
    VELVET_MATTE("velvet_matte"),
    ADAPTIVE_ORIGINAL("adaptive_original")
}

enum class GlassTintPreset(val id: String, val fixedHue: Float?) {
    AUTO_MATCH("auto", null),
    ICE_BLUE("ice_blue", 202f),
    EMERALD("emerald", 158f),
    ROSE("rose", 345f),
    AMBER("amber", 38f)
}

enum class DisguisePreset(val id: String) {
    NONE("none"),
    NOTES("notes"),
    CALCULATOR("calculator"),
    CLOCK("clock")
}

enum class ControlCenterTheme(val id: String, val accentHex: Long) {
    AURORA_CYAN("aurora", 0xFF22D3EE),
    EMERALD_GLASS("emerald", 0xFF10B981),
    SUNSET_CORAL("sunset", 0xFFFB7185),
    ROYAL_VIOLET("violet", 0xFFA855F7),
    OBSIDIAN_CLEAR("obsidian", 0xFFE2E8F0),
    CUSTOM_ACCENT("custom", 0xFF38BDF8)
}

enum class ControlCenterLayout(val id: String) {
    COMPACT_GRID("compact"),
    SLIDERS_FIRST("sliders"),
    CAPSULE_DOCK("capsule")
}

enum class MeshPreset(val id: String, val primaryHex: Long, val secondaryHex: Long, val tertiaryHex: Long) {
    AURORA_MESH("aurora_mesh", 0xFF0F172A, 0xFF0891B2, 0xFF6366F1),
    EMERALD_NEBULA("emerald_nebula", 0xFF052E16, 0xFF059669, 0xFF2DD4BF),
    SUNSET_SILK("sunset_silk", 0xFF2E1065, 0xFFE11D48, 0xFFF59E0B),
    OBSIDIAN_PRISM("obsidian_prism", 0xFF09090B, 0xFF334155, 0xFF94A3B8),
    PASTEL_DAWN("pastel_dawn", 0xFF1E293B, 0xFF38BDF8, 0xFFF472B6)
}

enum class ClockStyle(val id: String) {
    GLASS_STACKED("glass_stacked"),
    MINIMAL_PILL("minimal_pill"),
    ANALOG_CHRONO("analog_chrono"),
    EDITORIAL_SPLIT("editorial_split"),
    DIGITAL_MATRIX("digital_matrix")
}

enum class LockAnimationStyle(val id: String) {
    CRT_OFF("crt"),
    GLASS_BLUR_FADE("blur"),
    SHUTTER_SLIDE("shutter"),
    RIPPLE_COLLAPSE("ripple")
}

enum class ThemeMode(val id: String) {
    DARK_GLASS("dark_glass"),
    LIGHT("light"),
    SYSTEM("system")
}

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    ENGLISH("en"),
    BANGLA("bn")
}

enum class DrawerLayoutMode(val id: String) {
    VERTICAL("vertical"),
    HORIZONTAL("horizontal")
}

@Serializable
data class DockSlot(
    val role: String,
    val packageName: String? = null
)

@Serializable
data class AppFolder(
    val id: String,
    val name: String,
    val packageNames: List<String> = emptyList()
)

@Serializable
data class AppOverride(
    val packageName: String,
    val customLabel: String = "",
    val customHue: Float? = null,
    val disguisePreset: DisguisePreset = DisguisePreset.NONE,
    val overridePack: IconPackStyle? = null
)

data class LauncherAppInfo(
    val packageName: String,
    val className: String,
    val label: String,
    val isSystemApp: Boolean = false
) {
    val componentKey: String
        get() = "ComponentInfo{$packageName/$className}"
}

data class AppFilterConfig(
    val mappings: Map<String, String> = emptyMap(),
    val iconBacks: List<String> = emptyList(),
    val iconUpons: List<String> = emptyList(),
    val scaleFactor: Float = 0.86f
)

@Serializable
data class VaultMediaItem(
    val id: String,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val addedAtEpochMs: Long,
    val exifStripped: Boolean
)

@Serializable
data class IntruderLogEntry(
    val id: String,
    val timestampEpochMs: Long,
    val failedAttemptCount: Int,
    val hasSnapshot: Boolean
)

data class ControlTilesState(
    val wifiEnabled: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val mobileDataEnabled: Boolean = false,
    val flashlightEnabled: Boolean = false,
    val dndEnabled: Boolean = false,
    val autoRotateEnabled: Boolean = true,
    val batterySaverEnabled: Boolean = false,
    val hotspotEnabled: Boolean = false,
    val brightness: Float = 0.72f,
    val volume: Float = 0.65f
)

data class VaultSecurityState(
    val isConfigured: Boolean = false,
    val isUnlocked: Boolean = false,
    val isDecoyMode: Boolean = false,
    val failedAttempts: Int = 0,
    val cooldownUntilEpochMs: Long = 0L,
    val biometricAvailable: Boolean = false,
    val hasPin: Boolean = false,
    val hasPattern: Boolean = false,
    val hasDecoyPin: Boolean = false,
    val recoveryKeyLast4: String = "",
    val localContactHint: String = "",
    val flagSecureEnabled: Boolean = true,
    val recentsBlurEnabled: Boolean = true,
    val flipToLockEnabled: Boolean = true,
    val intruderSelfieOptIn: Boolean = false
)

@Serializable
data class LauncherBackupPayload(
    val version: Int = 2,
    val exportedAtEpochMs: Long = 0L,
    val iconPackId: String = IconPackStyle.VIVID_GLASS.id,
    val parallaxTiltEnabled: Boolean = true,
    val controlCenterThemeId: String = ControlCenterTheme.AURORA_CYAN.id,
    val customAccentHex: Long = 0xFF38BDF8L,
    val controlCenterLayoutId: String = ControlCenterLayout.COMPACT_GRID.id,
    val homeMeshId: String = MeshPreset.AURORA_MESH.id,
    val lockMeshId: String = MeshPreset.SUNSET_SILK.id,
    val homeBlurRadius: Float = 10f,
    val lockBlurRadius: Float = 16f,
    val clockStyleId: String = ClockStyle.GLASS_STACKED.id,
    val lockAnimationId: String = LockAnimationStyle.CRT_OFF.id,
    val reducedMotion: Boolean = false,
    val themeModeId: String = ThemeMode.DARK_GLASS.id,
    val languageCode: String = AppLanguage.SYSTEM.code,
    val drawerLayoutId: String = DrawerLayoutMode.VERTICAL.id,
    val doubleTapLockEnabled: Boolean = true,
    val dockSlots: List<DockSlot> = emptyList(),
    val homeApps: List<String> = emptyList(),
    val homeWidgets: List<String> = emptyList(),
    val folders: List<AppFolder> = emptyList(),
    val hiddenPackages: List<String> = emptyList(),
    val appOverrides: List<AppOverride> = emptyList()
)

data class LauncherPreferences(
    val iconPackStyle: IconPackStyle = IconPackStyle.VIVID_GLASS,
    val glassTintPreset: GlassTintPreset = GlassTintPreset.AUTO_MATCH,
    val parallaxTiltEnabled: Boolean = true,
    val controlCenterTheme: ControlCenterTheme = ControlCenterTheme.AURORA_CYAN,
    val customAccentHex: Long = 0xFF38BDF8,
    val controlCenterLayout: ControlCenterLayout = ControlCenterLayout.COMPACT_GRID,
    val homeMeshPreset: MeshPreset = MeshPreset.AURORA_MESH,
    val lockMeshPreset: MeshPreset = MeshPreset.SUNSET_SILK,
    val homeWallpaperUri: String? = null,
    val lockWallpaperUri: String? = null,
    val homeBlurRadius: Float = 10f,
    val lockBlurRadius: Float = 16f,
    val clockStyle: ClockStyle = ClockStyle.GLASS_STACKED,
    val lockAnimationStyle: LockAnimationStyle = LockAnimationStyle.CRT_OFF,
    val reducedMotion: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK_GLASS,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val drawerLayoutMode: DrawerLayoutMode = DrawerLayoutMode.VERTICAL,
    val doubleTapLockEnabled: Boolean = true,
    val hasSeenHomeTipsPopup: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val dockSlots: List<DockSlot> = listOf(
        DockSlot("dialer"),
        DockSlot("messages"),
        DockSlot("browser"),
        DockSlot("camera")
    ),
    val homeApps: List<String> = emptyList(),
    val homeWidgets: List<String> = emptyList(),
    val folders: List<AppFolder> = emptyList(),
    val recentPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val appOverrides: Map<String, AppOverride> = emptyMap()
)
