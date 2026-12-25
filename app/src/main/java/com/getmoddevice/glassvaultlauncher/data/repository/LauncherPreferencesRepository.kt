package com.getmoddevice.glassvaultlauncher.data.repository

import android.content.Context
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
import com.getmoddevice.glassvaultlauncher.domain.model.AppLanguage
import com.getmoddevice.glassvaultlauncher.domain.model.DockSlot
import com.getmoddevice.glassvaultlauncher.domain.model.DrawerLayoutMode
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.ClockStyle
import com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterLayout
import com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterTheme
import com.getmoddevice.glassvaultlauncher.domain.model.DisguisePreset
import com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.domain.model.LockAnimationStyle
import com.getmoddevice.glassvaultlauncher.domain.model.MeshPreset
import com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.glassVaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "glassvault_prefs")

class LauncherPreferencesRepository(private val context: Context) {

    private val store = context.glassVaultDataStore

    val preferencesFlow: Flow<LauncherPreferences> = store.data.map { prefs ->
        LauncherPreferences(
            iconPackStyle = enumById(prefs[KEY_ICON_PACK], IconPackStyle.VIVID_GLASS) { it.id },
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
            dockSlots = decodeDockSlots(prefs[KEY_DOCK_SLOTS_JSON]),
            homeWidgets = decodeStringList(prefs[KEY_HOME_WIDGETS_JSON]),
            hiddenPackages = prefs[KEY_HIDDEN_PACKAGES] ?: emptySet(),
            appOverrides = decodeOverrides(prefs[KEY_APP_OVERRIDES_JSON])
        )
    }

    val customAppFilterXmlFlow: Flow<String?> = store.data.map { it[KEY_CUSTOM_APPFILTER_XML] }

    val vaultMetaFlow: Flow<VaultPersistedMeta> = store.data.map { prefs ->
        VaultPersistedMeta(
            pinHash = prefs[KEY_VAULT_PIN_HASH],
            patternHash = prefs[KEY_VAULT_PATTERN_HASH],
            recoveryHash = prefs[KEY_VAULT_RECOVERY_HASH],
            recoveryLast4 = prefs[KEY_VAULT_RECOVERY_LAST4].orEmpty(),
            localContactHint = prefs[KEY_VAULT_CONTACT_HINT].orEmpty(),
            failedAttempts = prefs[KEY_VAULT_FAILED_ATTEMPTS] ?: 0,
            cooldownUntilEpochMs = prefs[KEY_VAULT_COOLDOWN_UNTIL] ?: 0L,
            flagSecureEnabled = prefs[KEY_FLAG_SECURE] ?: true,
            recentsBlurEnabled = prefs[KEY_RECENTS_BLUR] ?: true,
            flipToLockEnabled = prefs[KEY_FLIP_TO_LOCK] ?: true,
            intruderSelfieOptIn = prefs[KEY_INTRUDER_SELFIE] ?: false
        )
    }

    suspend fun setIconPackStyle(style: IconPackStyle) = store.edit { it[KEY_ICON_PACK] = style.id }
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
    suspend fun setDockSlots(slots: List<DockSlot>) = store.edit { it[KEY_DOCK_SLOTS_JSON] = encodeDockSlots(slots) }
    suspend fun setHomeWidgets(widgets: List<String>) = store.edit { it[KEY_HOME_WIDGETS_JSON] = encodeStringList(widgets) }
    suspend fun setCustomAppFilterXml(xml: String) = store.edit { it[KEY_CUSTOM_APPFILTER_XML] = xml }

    suspend fun setPackageHidden(packageName: String, hidden: Boolean) {
        store.edit { prefs ->
            val current = prefs[KEY_HIDDEN_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (hidden) current.add(packageName) else current.remove(packageName)
            prefs[KEY_HIDDEN_PACKAGES] = current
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
            prefs[KEY_APP_OVERRIDES_JSON] = encodeOverrides(current)
        }
    }

    suspend fun clearAppOverride(packageName: String) {
        store.edit { prefs ->
            val current = decodeOverrides(prefs[KEY_APP_OVERRIDES_JSON]).toMutableMap()
            current.remove(packageName)
            prefs[KEY_APP_OVERRIDES_JSON] = encodeOverrides(current)
        }
    }

    suspend fun saveVaultCredentials(
        pinHash: String? = null,
        patternHash: String? = null,
        recoveryHash: String? = null,
        recoveryLast4: String? = null
    ) {
        store.edit { prefs ->
            if (pinHash != null) prefs[KEY_VAULT_PIN_HASH] = pinHash
            if (patternHash != null) prefs[KEY_VAULT_PATTERN_HASH] = patternHash
            if (recoveryHash != null) prefs[KEY_VAULT_RECOVERY_HASH] = recoveryHash
            if (recoveryLast4 != null) prefs[KEY_VAULT_RECOVERY_LAST4] = recoveryLast4
        }
    }

    suspend fun setRecoveryContactHint(hint: String) = store.edit {
        it[KEY_VAULT_CONTACT_HINT] = hint.trim()
    }

    suspend fun recordAuthResult(success: Boolean, cooldownSeconds: Long = 30L) {
        store.edit { prefs ->
            if (success) {
                prefs[KEY_VAULT_FAILED_ATTEMPTS] = 0
                prefs[KEY_VAULT_COOLDOWN_UNTIL] = 0L
            } else {
                val nextCount = (prefs[KEY_VAULT_FAILED_ATTEMPTS] ?: 0) + 1
                prefs[KEY_VAULT_FAILED_ATTEMPTS] = nextCount
                if (nextCount >= 5) {
                    prefs[KEY_VAULT_COOLDOWN_UNTIL] = System.currentTimeMillis() + (cooldownSeconds * 1000L)
                }
            }
        }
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

    suspend fun getSnapshot(): LauncherPreferences = preferencesFlow.first()

    private inline fun <reified T : Enum<T>> enumById(
        raw: String?,
        default: T,
        crossinline selector: (T) -> String
    ): T = enumValues<T>().firstOrNull { selector(it) == raw } ?: default

    private fun decodeOverrides(raw: String?): Map<String, AppOverride> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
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
                result[pkg] = AppOverride(
                    packageName = pkg,
                    customLabel = obj.optString("label"),
                    customHue = hueVal,
                    disguisePreset = disguise,
                    overridePack = pack
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeOverrides(map: Map<String, AppOverride>): String {
        val array = JSONArray()
        map.values.forEach { item ->
            val obj = JSONObject().apply {
                put("pkg", item.packageName)
                put("label", item.customLabel)
                if (item.customHue != null) put("hue", item.customHue.toDouble())
                put("disguise", item.disguisePreset.id)
                if (item.overridePack != null) put("pack", item.overridePack.id)
            }
            array.put(obj)
        }
        return array.toString()
    }


    private fun decodeDockSlots(raw: String?): List<DockSlot> {
        val defaults = listOf(DockSlot("dialer"), DockSlot("messages"), DockSlot("browser"), DockSlot("camera"))
        if (raw.isNullOrBlank()) return defaults
        return runCatching {
            val arr = JSONArray(raw)
            val out = mutableListOf<DockSlot>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                out += DockSlot(obj.optString("role"), obj.optString("pkg").ifBlank { null })
            }
            if (out.size == 4) out else defaults
        }.getOrDefault(defaults)
    }

    private fun encodeDockSlots(slots: List<DockSlot>): String {
        val arr = JSONArray()
        slots.forEach { s -> arr.put(JSONObject().apply { put("role", s.role); put("pkg", s.packageName ?: "") }) }
        return arr.toString()
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringList(items: List<String>): String {
        val arr = JSONArray(); items.forEach { arr.put(it) }; return arr.toString()
    }
    companion object {
        private val KEY_ICON_PACK = stringPreferencesKey("icon_pack_style")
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
        private val KEY_DOCK_SLOTS_JSON = stringPreferencesKey("dock_slots_json")
        private val KEY_HOME_WIDGETS_JSON = stringPreferencesKey("home_widgets_json")
        private val KEY_HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        private val KEY_APP_OVERRIDES_JSON = stringPreferencesKey("app_overrides_json")
        private val KEY_CUSTOM_APPFILTER_XML = stringPreferencesKey("custom_appfilter_xml")

        private val KEY_VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        private val KEY_VAULT_PATTERN_HASH = stringPreferencesKey("vault_pattern_hash")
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
