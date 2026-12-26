package com.getmoddevice.glassvaultlauncher

import com.getmoddevice.glassvaultlauncher.data.icons.AppFilterParser
import com.getmoddevice.glassvaultlauncher.domain.model.AppFolder
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.DisguisePreset
import com.getmoddevice.glassvaultlauncher.domain.model.DockSlot
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherBackupPayload
import com.getmoddevice.glassvaultlauncher.ui.screens.fuzzyMatches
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
}
