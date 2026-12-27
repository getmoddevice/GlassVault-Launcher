package com.getmoddevice.glassvaultlauncher.data.repository

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.getmoddevice.glassvaultlauncher.data.crypto.VaultCryptoEngine
import com.getmoddevice.glassvaultlauncher.domain.model.AppFolder
import com.getmoddevice.glassvaultlauncher.domain.model.AppLanguage
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.ClockStyle
import com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterLayout
import com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterTheme
import com.getmoddevice.glassvaultlauncher.domain.model.DisguisePreset
import com.getmoddevice.glassvaultlauncher.domain.model.DockSlot
import com.getmoddevice.glassvaultlauncher.domain.model.DrawerLayoutMode
import com.getmoddevice.glassvaultlauncher.domain.model.GlassTintPreset
import com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherBackupPayload
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.domain.model.LockAnimationStyle
import com.getmoddevice.glassvaultlauncher.domain.model.MeshPreset
import com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONArray

private val Context.glassVaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "glassvault_prefs")

class LauncherPreferencesRepository(
    private val context: Context,
    private val crypto: VaultCryptoEngine = VaultCryptoEngine()
) {
    private val store = context.glassVaultDataStore
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val preferencesFlow: Flow<LauncherPreferences> = store.data.map { prefs ->
        LauncherPreferences(
            iconPackStyle = enumById(prefs[KEY_ICON_PACK], IconPackStyle.VIVID_GLASS) { it.id },
            glassTintPreset = enumById(prefs[KEY_GLASS_TINT], GlassTintPreset.AUTO_MATCH) { it.id },
            parallaxTiltEnabled = prefs[KEY_PARALLAX_TILT] ?: true,
            controlCenterTheme = enumById(prefs[KEY_CC_THEME], ControlCenterTheme.AURORA_CYAN) { it.id },
            customAccentHex = prefs[KEY_CUSTOM_ACCENT] ?: 0xFF38BDF8L,
            controlCenterLayout = enumById(prefs[KEY_CC_LAYOUT], ControlCenterLayout.COMPACT_GRID) { it.id },
            homeMeshPreset = enumById(prefs[KEY_HOME_MESH], MeshPreset.AURORA_MESH) { it.id },
            lockMeshPreset = enumById(prefs[KEY_LOCK_MESH], MeshPreset.SUNSET_SILK) { it.id },
            homeWallpaperUri = prefs[KEY_HOME_WALLPAPER_URI],
            lockWallpaperUri = prefs[KEY_LOCK_WALLPAPER_URI],
            homeBlurRadius = prefs[KEY_HOME_BLUR] ?: 10f,
            lockBlurRadius = prefs[KEY_LOCK_BLUR] ?: 16f,
            clockStyle = enumById(prefs[KEY_CLOCK_STYLE], ClockStyle.GLASS_STACKED) { it.id },
            lockAnimationStyle = enumById(prefs[KEY_LOCK_ANIM], LockAnimationStyle.CRT_OFF) { it.id },
            reducedMotion = prefs[KEY_REDUCED_MOTION] ?: false,
            themeMode = enumById(prefs[KEY_THEME_MODE], ThemeMode.DARK_GLASS) { it.id },
            language = enumById(prefs[KEY_LANGUAGE], AppLanguage.SYSTEM) { it.code },
            drawerLayoutMode = enumById(prefs[KEY_DRAWER_LAYOUT], DrawerLayoutMode.VERTICAL) { it.id },
            doubleTapLockEnabled = prefs[KEY_DOUBLE_TAP_LOCK] ?: true,
            hasSeenHomeTipsPopup = prefs[KEY_HOME_TIPS_SEEN] ?: false,
            onboardingCompleted = prefs[KEY_ONBOARDING_DONE] ?: false,
            dockSlots = decodeDockSlots(prefs[KEY_DOCK_SLOTS_JSON]),
            homeApps = decodeStringList(prefs[KEY_HOME_APPS_JSON]),
            homeWidgets = decodeStringList(prefs[KEY_HOME_WIDGETS_JSON]),
            folders = decodeFolders(prefs[KEY_FOLDERS_JSON]),
            recentPackages = decodeStringList(prefs[KEY_RECENT_PACKAGES_JSON]),
            hiddenPackages = decodeHiddenPackages(prefs),
            appOverrides = decodeOverrides(prefs[KEY_APP_OVERRIDES_JSON])
        )
    }

    val customAppFilterXmlFlow: Flow<String?> = store.data.map { it[KEY_CUSTOM_APPFILTER_XML] }

    val vaultMetaFlow: Flow<VaultPersistedMeta> = store.data.map { prefs ->
        VaultPersistedMeta(
            pinHash = prefs[KEY_VAULT_PIN_HASH],
            patternHash = prefs[KEY_VAULT_PATTERN_HASH],
            decoyPinHash = prefs[KEY_VAULT_DECOY_PIN_HASH],
            recoveryHash = prefs[KEY_VAULT_RECOVERY_HASH],
            recoveryLast4 = decryptStringPref(prefs[KEY_VAULT_RECOVERY_LAST4]),
            localContactHint = decryptStringPref(prefs[KEY_VAULT_CONTACT_HINT]),
            failedAttempts = prefs[KEY_VAULT_FAILED_ATTEMPTS] ?: 0,
            cooldownUntilEpochMs = prefs[KEY_VAULT_COOLDOWN_UNTIL] ?: 0L,
            flagSecureEnabled = prefs[KEY_FLAG_SECURE] ?: true,
            recentsBlurEnabled = prefs[KEY_RECENTS_BLUR] ?: true,
            flipToLockEnabled = prefs[KEY_FLIP_TO_LOCK] ?: true,
            intruderSelfieOptIn = prefs[KEY_INTRUDER_SELFIE] ?: false
        )
    }

    suspend fun setIconPackStyle(style: IconPackStyle) = store.edit { it[KEY_ICON_PACK] = style.id }
    suspend fun setGlassTintPreset(tint: GlassTintPreset) = store.edit { it[KEY_GLASS_TINT] = tint.id }
    suspend fun setHasSeenHomeTipsPopup(seen: Boolean) = store.edit { it[KEY_HOME_TIPS_SEEN] = seen }
    suspend fun setParallaxTilt(enabled: Boolean) = store.edit { it[KEY_PARALLAX_TILT] = enabled }
    suspend fun setControlCenterTheme(theme: ControlCenterTheme) = store.edit { it[KEY_CC_THEME] = theme.id }
    suspend fun setCustomAccent(hex: Long) = store.edit { it[KEY_CUSTOM_ACCENT] = hex }
    suspend fun setControlCenterLayout(layout: ControlCenterLayout) = store.edit { it[KEY_CC_LAYOUT] = layout.id }
    suspend fun setHomeMeshPreset(preset: MeshPreset) = store.edit {
        it[KEY_HOME_MESH] = preset.id
        it.remove(KEY_HOME_WALLPAPER_URI)
    }
    suspend fun setLockMeshPreset(preset: MeshPreset) = store.edit {
        it[KEY_LOCK_MESH] = preset.id
        it.remove(KEY_LOCK_WALLPAPER_URI)
    }
    suspend fun setHomeWallpaperUri(uri: String?) = store.edit {
        if (uri == null) it.remove(KEY_HOME_WALLPAPER_URI) else it[KEY_HOME_WALLPAPER_URI] = uri
    }
    suspend fun setLockWallpaperUri(uri: String?) = store.edit {
        if (uri == null) it.remove(KEY_LOCK_WALLPAPER_URI) else it[KEY_LOCK_WALLPAPER_URI] = uri
    }
    suspend fun setHomeBlur(radius: Float) = store.edit { it[KEY_HOME_BLUR] = radius.coerceIn(0f, 32f) }
    suspend fun setLockBlur(radius: Float) = store.edit { it[KEY_LOCK_BLUR] = radius.coerceIn(0f, 32f) }
    suspend fun setClockStyle(style: ClockStyle) = store.edit { it[KEY_CLOCK_STYLE] = style.id }
    suspend fun setLockAnimation(style: LockAnimationStyle) = store.edit { it[KEY_LOCK_ANIM] = style.id }
    suspend fun setReducedMotion(enabled: Boolean) = store.edit { it[KEY_REDUCED_MOTION] = enabled }
    suspend fun setThemeMode(mode: ThemeMode) = store.edit { it[KEY_THEME_MODE] = mode.id }
    suspend fun setLanguage(language: AppLanguage) = store.edit { it[KEY_LANGUAGE] = language.code }
    suspend fun setDrawerLayoutMode(mode: DrawerLayoutMode) = store.edit { it[KEY_DRAWER_LAYOUT] = mode.id }
    suspend fun setDoubleTapLockEnabled(enabled: Boolean) = store.edit { it[KEY_DOUBLE_TAP_LOCK] = enabled }
    suspend fun setOnboardingCompleted(done: Boolean) = store.edit { it[KEY_ONBOARDING_DONE] = done }
    suspend fun setDockSlots(slots: List<DockSlot>) =
        store.edit { it[KEY_DOCK_SLOTS_JSON] = json.encodeToString(slots) }
    suspend fun setHomeApps(packages: List<String>) =
        store.edit { it[KEY_HOME_APPS_JSON] = json.encodeToString(packages.distinct()) }
    suspend fun setHomeWidgets(widgets: List<String>) =
        store.edit { it[KEY_HOME_WIDGETS_JSON] = json.encodeToString(widgets) }
    suspend fun setFolders(folders: List<AppFolder>) =
        store.edit { it[KEY_FOLDERS_JSON] = json.encodeToString(folders) }
    suspend fun setRecentPackages(recent: List<String>) =
        store.edit { it[KEY_RECENT_PACKAGES_JSON] = json.encodeToString(recent.take(12)) }
    suspend fun setCustomAppFilterXml(xml: String) = store.edit { it[KEY_CUSTOM_APPFILTER_XML] = xml }

    suspend fun setPackageHidden(packageName: String, hidden: Boolean) {
        store.edit { prefs ->
            val current = decodeHiddenPackages(prefs).toMutableSet()
            if (hidden) current.add(packageName) else current.remove(packageName)
            prefs[KEY_HIDDEN_PACKAGES_ENC] = encryptStringPref(json.encodeToString(current.toList()))
            prefs.remove(KEY_HIDDEN_PACKAGES)
        }
    }

    suspend fun saveAppOverride(override: AppOverride) {
        store.edit { prefs ->
            val current = decodeOverrides(prefs[KEY_APP_OVERRIDES_JSON]).toMutableMap()
            if (override.customLabel.isBlank() && override.customHue == null &&
                override.disguisePreset == DisguisePreset.NONE && override.overridePack == null
            ) {
                current.remove(override.packageName)
            } else {
                current[override.packageName] = override
            }
            prefs[KEY_APP_OVERRIDES_JSON] = json.encodeToString(current.values.toList())
        }
    }

    suspend fun clearAppOverride(packageName: String) {
        store.edit { prefs ->
            val current = decodeOverrides(prefs[KEY_APP_OVERRIDES_JSON]).toMutableMap()
            current.remove(packageName)
            prefs[KEY_APP_OVERRIDES_JSON] = json.encodeToString(current.values.toList())
        }
    }

    suspend fun saveVaultCredentials(
        pinHash: String? = null,
        patternHash: String? = null,
        decoyPinHash: String? = null,
        recoveryHash: String? = null,
        recoveryLast4: String? = null
    ) {
        store.edit { prefs ->
            if (pinHash != null) prefs[KEY_VAULT_PIN_HASH] = pinHash
            if (patternHash != null) prefs[KEY_VAULT_PATTERN_HASH] = patternHash
            if (decoyPinHash != null) prefs[KEY_VAULT_DECOY_PIN_HASH] = decoyPinHash
            if (recoveryHash != null) prefs[KEY_VAULT_RECOVERY_HASH] = recoveryHash
            if (recoveryLast4 != null) prefs[KEY_VAULT_RECOVERY_LAST4] = encryptStringPref(recoveryLast4)
        }
    }

    suspend fun setRecoveryContactHint(hint: String) = store.edit {
        it[KEY_VAULT_CONTACT_HINT] = encryptStringPref(hint.trim())
    }

    suspend fun recordAuthResult(success: Boolean, cooldownSeconds: Long = 30L): Int {
        var resultingAttempts = 0
        store.edit { prefs ->
            if (success) {
                prefs[KEY_VAULT_FAILED_ATTEMPTS] = 0
                prefs[KEY_VAULT_COOLDOWN_UNTIL] = 0L
                resultingAttempts = 0
            } else {
                val nextCount = (prefs[KEY_VAULT_FAILED_ATTEMPTS] ?: 0) + 1
                prefs[KEY_VAULT_FAILED_ATTEMPTS] = nextCount
                resultingAttempts = nextCount
                if (nextCount >= 5) {
                    prefs[KEY_VAULT_COOLDOWN_UNTIL] = SystemClock.elapsedRealtime() + (cooldownSeconds * 1000L)
                }
            }
        }
        return resultingAttempts
    }

    suspend fun setHardeningOption(
        flagSecure: Boolean? = null,
        recentsBlur: Boolean? = null,
        flipToLock: Boolean? = null,
        intruderSelfie: Boolean? = null
    ) {
        store.edit { prefs ->
            if (flagSecure != null) prefs[KEY_FLAG_SECURE] = flagSecure
            if (recentsBlur != null) prefs[KEY_RECENTS_BLUR] = recentsBlur
            if (flipToLock != null) prefs[KEY_FLIP_TO_LOCK] = flipToLock
            if (intruderSelfie != null) prefs[KEY_INTRUDER_SELFIE] = intruderSelfie
        }
    }

    suspend fun exportEncryptedBackup(destUri: Uri, passphrase: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(passphrase.length >= 8) { "Passphrase must be at least 8 characters" }
            val prefs = getSnapshot()
            val payload = LauncherBackupPayload(
                version = 2,
                exportedAtEpochMs = System.currentTimeMillis(),
                iconPackId = prefs.iconPackStyle.id,
                parallaxTiltEnabled = prefs.parallaxTiltEnabled,
                controlCenterThemeId = prefs.controlCenterTheme.id,
                customAccentHex = prefs.customAccentHex,
                controlCenterLayoutId = prefs.controlCenterLayout.id,
                homeMeshId = prefs.homeMeshPreset.id,
                lockMeshId = prefs.lockMeshPreset.id,
                homeBlurRadius = prefs.homeBlurRadius,
                lockBlurRadius = prefs.lockBlurRadius,
                clockStyleId = prefs.clockStyle.id,
                lockAnimationId = prefs.lockAnimationStyle.id,
                reducedMotion = prefs.reducedMotion,
                themeModeId = prefs.themeMode.id,
                languageCode = prefs.language.code,
                drawerLayoutId = prefs.drawerLayoutMode.id,
                doubleTapLockEnabled = prefs.doubleTapLockEnabled,
                dockSlots = prefs.dockSlots,
                homeApps = prefs.homeApps,
                homeWidgets = prefs.homeWidgets,
                folders = prefs.folders,
                hiddenPackages = prefs.hiddenPackages.toList(),
                appOverrides = prefs.appOverrides.values.toList()
            )
            val bytes = json.encodeToString(payload).toByteArray(StandardCharsets.UTF_8)
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                crypto.packPortableVaultStream(ByteArrayInputStream(bytes), out, passphrase)
                Unit
            } ?: error("Cannot write backup destination")
        }
    }

    suspend fun importEncryptedBackup(sourceUri: Uri, passphrase: String): Result<LauncherBackupPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val out = ByteArrayOutputStream()
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    crypto.unpackPortableVaultStream(input, out, passphrase)
                } ?: error("Cannot read backup file")
                val payload = json.decodeFromString<LauncherBackupPayload>(
                    out.toString(StandardCharsets.UTF_8.name())
                )
                store.edit { p ->
                    p[KEY_ICON_PACK] = payload.iconPackId
                    p[KEY_PARALLAX_TILT] = payload.parallaxTiltEnabled
                    p[KEY_CC_THEME] = payload.controlCenterThemeId
                    p[KEY_CUSTOM_ACCENT] = payload.customAccentHex
                    p[KEY_CC_LAYOUT] = payload.controlCenterLayoutId
                    p[KEY_HOME_MESH] = payload.homeMeshId
                    p[KEY_LOCK_MESH] = payload.lockMeshId
                    p[KEY_HOME_BLUR] = payload.homeBlurRadius.coerceIn(0f, 32f)
                    p[KEY_LOCK_BLUR] = payload.lockBlurRadius.coerceIn(0f, 32f)
                    p[KEY_CLOCK_STYLE] = payload.clockStyleId
                    p[KEY_LOCK_ANIM] = payload.lockAnimationId
                    p[KEY_REDUCED_MOTION] = payload.reducedMotion
                    p[KEY_THEME_MODE] = payload.themeModeId
                    p[KEY_LANGUAGE] = payload.languageCode
                    p[KEY_DRAWER_LAYOUT] = payload.drawerLayoutId
                    p[KEY_DOUBLE_TAP_LOCK] = payload.doubleTapLockEnabled
                    if (payload.dockSlots.isNotEmpty()) {
                        p[KEY_DOCK_SLOTS_JSON] = json.encodeToString(payload.dockSlots)
                    }
                    p[KEY_HOME_APPS_JSON] = json.encodeToString(payload.homeApps.distinct())
                    p[KEY_HOME_WIDGETS_JSON] = json.encodeToString(payload.homeWidgets)
                    p[KEY_FOLDERS_JSON] = json.encodeToString(payload.folders)
                    p[KEY_HIDDEN_PACKAGES_ENC] = encryptStringPref(json.encodeToString(payload.hiddenPackages))
                    p.remove(KEY_HIDDEN_PACKAGES)
                    p[KEY_APP_OVERRIDES_JSON] = json.encodeToString(payload.appOverrides)
                }
                payload
            }
        }

    suspend fun getSnapshot(): LauncherPreferences = preferencesFlow.first()

    private inline fun <reified T : Enum<T>> enumById(
        raw: String?,
        default: T,
        crossinline selector: (T) -> String
    ): T = enumValues<T>().firstOrNull { selector(it) == raw } ?: default

    private fun decodeOverrides(raw: String?): Map<String, AppOverride> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<List<AppOverride>>(raw).associateBy { it.packageName }
        }.getOrElse {
            // Backward compatibility with v1.0.0 manual JSON keys (`pkg`, `label`, `hue`, `disguise`, `pack`)
            runCatching {
                val array = JSONArray(raw)
                val result = LinkedHashMap<String, AppOverride>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val pkg = obj.optString("pkg")
                    if (pkg.isBlank()) continue
                    val hueVal = if (obj.has("hue") && !obj.isNull("hue")) obj.getDouble("hue").toFloat() else null
                    val disguise = enumById(obj.optString("disguise"), DisguisePreset.NONE) { it.id }
                    val packStr = obj.optString("pack")
                    val pack = if (packStr.isBlank()) null else enumById(packStr, IconPackStyle.VIVID_GLASS) { it.id }
                    result[pkg] = AppOverride(pkg, obj.optString("label"), hueVal, disguise, pack)
                }
                result
            }.getOrDefault(emptyMap())
        }
    }

    private fun decodeDockSlots(raw: String?): List<DockSlot> {
        val defaults = listOf(DockSlot("dialer"), DockSlot("messages"), DockSlot("browser"), DockSlot("camera"))
        if (raw.isNullOrBlank()) return defaults
        return runCatching {
            json.decodeFromString<List<DockSlot>>(raw).takeIf { it.size == 4 } ?: defaults
        }.getOrElse {
            runCatching {
                val arr = JSONArray(raw)
                val out = mutableListOf<DockSlot>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    out += DockSlot(obj.optString("role"), obj.optString("pkg").ifBlank { null })
                }
                if (out.size == 4) out else defaults
            }.getOrDefault(defaults)
        }
    }

    private fun decodeFolders(raw: String?): List<AppFolder> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<AppFolder>>(raw) }.getOrDefault(emptyList())
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrElse {
            runCatching {
                val arr = JSONArray(raw)
                List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
            }.getOrDefault(emptyList())
        }
    }

    private fun encryptStringPref(plain: String): String {
        if (plain.isEmpty()) return ""
        val raw = plain.toByteArray(StandardCharsets.UTF_8)
        return try {
            val encrypted = crypto.encryptWithKey(raw, crypto.getOrCreateKeystoreSecretKey())
            ENC_PREF_PREFIX + Base64.encodeToString(encrypted, Base64.NO_WRAP)
        } finally {
            raw.fill(0)
        }
    }

    private fun decryptStringPref(raw: String?): String = when {
        raw.isNullOrEmpty() -> ""
        !raw.startsWith(ENC_PREF_PREFIX) -> raw
        else -> decryptEncodedPref(raw.removePrefix(ENC_PREF_PREFIX))
    }

    private fun decryptEncodedPref(encoded: String): String {
        val blob = runCatching { Base64.decode(encoded, Base64.NO_WRAP) }.getOrNull() ?: return ""
        return try {
            val plaintext = crypto.decryptWithKey(blob, crypto.getOrCreateKeystoreSecretKey())
            try {
                String(plaintext, StandardCharsets.UTF_8)
            } finally {
                plaintext.fill(0)
            }
        } catch (_: Exception) {
            ""
        } finally {
            blob.fill(0)
        }
    }

    private fun decodeHiddenPackages(prefs: Preferences): Set<String> {
        val encrypted = prefs[KEY_HIDDEN_PACKAGES_ENC]
        if (!encrypted.isNullOrEmpty()) {
            val decoded = decryptStringPref(encrypted)
            return decodeStringList(decoded).toSet()
        }
        return prefs[KEY_HIDDEN_PACKAGES] ?: emptySet()
    }

    companion object {
        private const val ENC_PREF_PREFIX = "enc:"
        private val KEY_ICON_PACK = stringPreferencesKey("icon_pack_style")
        private val KEY_GLASS_TINT = stringPreferencesKey("glass_tint_preset")
        private val KEY_HOME_TIPS_SEEN = booleanPreferencesKey("home_tips_seen")
        private val KEY_PARALLAX_TILT = booleanPreferencesKey("parallax_tilt")
        private val KEY_CC_THEME = stringPreferencesKey("cc_theme")
        private val KEY_CUSTOM_ACCENT = longPreferencesKey("custom_accent")
        private val KEY_CC_LAYOUT = stringPreferencesKey("cc_layout")
        private val KEY_HOME_MESH = stringPreferencesKey("home_mesh")
        private val KEY_LOCK_MESH = stringPreferencesKey("lock_mesh")
        private val KEY_HOME_WALLPAPER_URI = stringPreferencesKey("home_wallpaper_uri")
        private val KEY_LOCK_WALLPAPER_URI = stringPreferencesKey("lock_wallpaper_uri")
        private val KEY_HOME_BLUR = floatPreferencesKey("home_blur")
        private val KEY_LOCK_BLUR = floatPreferencesKey("lock_blur")
        private val KEY_CLOCK_STYLE = stringPreferencesKey("clock_style")
        private val KEY_LOCK_ANIM = stringPreferencesKey("lock_animation")
        private val KEY_REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_LANGUAGE = stringPreferencesKey("language")
        private val KEY_DRAWER_LAYOUT = stringPreferencesKey("drawer_layout")
        private val KEY_DOUBLE_TAP_LOCK = booleanPreferencesKey("double_tap_lock")
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_DOCK_SLOTS_JSON = stringPreferencesKey("dock_slots_json")
        private val KEY_HOME_APPS_JSON = stringPreferencesKey("home_apps_json")
        private val KEY_HOME_WIDGETS_JSON = stringPreferencesKey("home_widgets_json")
        private val KEY_FOLDERS_JSON = stringPreferencesKey("folders_json")
        private val KEY_RECENT_PACKAGES_JSON = stringPreferencesKey("recent_packages_json")
        private val KEY_HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        private val KEY_HIDDEN_PACKAGES_ENC = stringPreferencesKey("hidden_packages_enc")
        private val KEY_APP_OVERRIDES_JSON = stringPreferencesKey("app_overrides_json")
        private val KEY_CUSTOM_APPFILTER_XML = stringPreferencesKey("custom_appfilter_xml")

        private val KEY_VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        private val KEY_VAULT_PATTERN_HASH = stringPreferencesKey("vault_pattern_hash")
        private val KEY_VAULT_DECOY_PIN_HASH = stringPreferencesKey("vault_decoy_pin_hash")
        private val KEY_VAULT_RECOVERY_HASH = stringPreferencesKey("vault_recovery_hash")
        private val KEY_VAULT_RECOVERY_LAST4 = stringPreferencesKey("vault_recovery_last4")
        private val KEY_VAULT_CONTACT_HINT = stringPreferencesKey("vault_contact_hint")
        private val KEY_VAULT_FAILED_ATTEMPTS = intPreferencesKey("vault_failed_attempts")
        private val KEY_VAULT_COOLDOWN_UNTIL = longPreferencesKey("vault_cooldown_until")

        private val KEY_FLAG_SECURE = booleanPreferencesKey("flag_secure")
        private val KEY_RECENTS_BLUR = booleanPreferencesKey("recents_blur")
        private val KEY_FLIP_TO_LOCK = booleanPreferencesKey("flip_to_lock")
        private val KEY_INTRUDER_SELFIE = booleanPreferencesKey("intruder_selfie")
    }
}

data class VaultPersistedMeta(
    val pinHash: String? = null,
    val patternHash: String? = null,
    val decoyPinHash: String? = null,
    val recoveryHash: String? = null,
    val recoveryLast4: String = "",
    val localContactHint: String = "",
    val failedAttempts: Int = 0,
    val cooldownUntilEpochMs: Long = 0L,
    val flagSecureEnabled: Boolean = true,
    val recentsBlurEnabled: Boolean = true,
    val flipToLockEnabled: Boolean = true,
    val intruderSelfieOptIn: Boolean = false
)
