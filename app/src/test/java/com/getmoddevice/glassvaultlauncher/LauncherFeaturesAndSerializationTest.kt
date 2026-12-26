package com.getmoddevice.glassvaultlauncher

import androidx.compose.ui.graphics.Color
import com.getmoddevice.glassvaultlauncher.data.icons.AppFilterParser
import com.getmoddevice.glassvaultlauncher.domain.model.AppFolder
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.DisguisePreset
import com.getmoddevice.glassvaultlauncher.domain.model.DockSlot
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherAppInfo
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherBackupPayload
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherPreferences
import com.getmoddevice.glassvaultlauncher.service.LoadedAppRecord
import com.getmoddevice.glassvaultlauncher.ui.components.BuiltInWallpapers
import com.getmoddevice.glassvaultlauncher.ui.screens.filterLauncherApps
import com.getmoddevice.glassvaultlauncher.ui.screens.fuzzyMatches
import com.getmoddevice.glassvaultlauncher.ui.theme.accessibleOnAccent
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherFeaturesAndSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun backupPayloadRoundTripsFoldersOverridesAndDockSlots() {
        val original = LauncherBackupPayload(
            version = 2,
            exportedAtEpochMs = 1700000000000L,
            dockSlots = listOf(
                DockSlot("dialer", "com.android.dialer"),
                DockSlot("messages", null),
                DockSlot("browser", "org.mozilla.firefox"),
                DockSlot("camera", "com.android.camera2")
            ),
            folders = listOf(
                AppFolder("f1", "Social", listOf("org.example.chat", "org.example.feed"))
            ),
            hiddenPackages = listOf("com.example.secret"),
            appOverrides = listOf(
                AppOverride("com.example.calc", "Math", 190f, DisguisePreset.CALCULATOR)
            )
        )
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<LauncherBackupPayload>(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun fuzzySearchMatchesExactSubstringAndSubsequence() {
        assertTrue(fuzzyMatches("Firefox Browser", "ff"))
        assertTrue(fuzzyMatches("GlassVault Settings", "set"))
        assertTrue(fuzzyMatches("Calculator", "calc"))
        assertTrue(fuzzyMatches("Messaging", ""))
        assertFalse(fuzzyMatches("Camera", "xyz"))
    }

    @Test
    fun hiddenAppsAreFilteredWhileVisibleLaunchComponentMetadataIsPreserved() {
        val visible = LoadedAppRecord(
            info = LauncherAppInfo(
                packageName = "org.example.visible",
                className = "org.example.visible.LaunchActivity",
                label = "Visible App"
            ),
            drawable = null,
            dominantHue = 210f
        )
        val hidden = LoadedAppRecord(
            info = LauncherAppInfo(
                packageName = "org.example.hidden",
                className = "org.example.hidden.LaunchActivity",
                label = "Hidden App"
            ),
            drawable = null,
            dominantHue = 12f
        )
        val preferences = LauncherPreferences(hiddenPackages = setOf(hidden.info.packageName))

        val result = filterLauncherApps(listOf(visible, hidden), preferences, query = "")

        assertEquals(listOf(visible), result)
        assertEquals("org.example.visible.LaunchActivity", result.single().info.className)
    }

    @Test
    fun vaultWindowSecurityIsScopedToVaultRouteAndEnabledOptions() {
        assertFalse(shouldSetVaultSecureFlag(LauncherRoute.HOME, enabled = true))
        assertFalse(shouldSetVaultSecureFlag(LauncherRoute.VAULT, enabled = false))
        assertTrue(shouldSetVaultSecureFlag(LauncherRoute.VAULT, enabled = true))

        assertFalse(shouldHideVaultRecentsScreenshot(LauncherRoute.DRAWER, enabled = true))
        assertFalse(shouldHideVaultRecentsScreenshot(LauncherRoute.VAULT, enabled = false))
        assertTrue(shouldHideVaultRecentsScreenshot(LauncherRoute.VAULT, enabled = true))
    }

    @Test
    fun appFilterParserRejectsXxeDoctype() {
        val maliciousXml = """
            <?xml version="1.0"?>
            <!DOCTYPE resources [
                <!ENTITY xxe SYSTEM "file:///etc/passwd">
            ]>
            <resources><item component="ComponentInfo{a/b}" drawable="&xxe;" /></resources>
        """.trimIndent()
        assertTrue(runCatching { AppFilterParser.parse(maliciousXml) }.isFailure)
    }

    @Test
    fun builtInWallpapersCatalogContainsSixUniqueEntriesAndResolvesUris() {
        assertTrue(BuiltInWallpapers.all.size >= 6)
        assertEquals(BuiltInWallpapers.all.size, BuiltInWallpapers.all.map { it.id }.distinct().size)
        BuiltInWallpapers.all.forEach { wp ->
            assertTrue(BuiltInWallpapers.isBuiltIn(wp.uriString))
            assertEquals(wp, BuiltInWallpapers.findByUri(wp.uriString))
        }
        assertFalse(BuiltInWallpapers.isBuiltIn("content://media/external/images/1"))
        assertEquals(null, BuiltInWallpapers.findByUri("content://media/external/images/1"))
    }

    @Test
    fun backupPayloadRoundTripsHomeAppsCopyList() {
        val original = LauncherBackupPayload(
            version = 2,
            homeApps = listOf("com.android.camera2", "org.mozilla.firefox", "com.android.settings")
        )
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<LauncherBackupPayload>(encoded)
        assertEquals(original.homeApps, decoded.homeApps)
    }

    @Test
    fun accessibleOnAccentChoosesHighContrastForeground() {
        assertEquals(Color(0xFF0F172A), accessibleOnAccent(Color(0xFF22D3EE)))
        assertEquals(Color(0xFF0F172A), accessibleOnAccent(Color(0xFFE2E8F0)))
        assertEquals(Color(0xFFF8FAFC), accessibleOnAccent(Color(0xFF0F172A)))
        assertEquals(Color(0xFFF8FAFC), accessibleOnAccent(Color(0xFF1E3A8A)))
    }
}
