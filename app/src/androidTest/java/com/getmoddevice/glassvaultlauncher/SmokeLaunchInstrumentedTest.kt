package com.getmoddevice.glassvaultlauncher

import android.view.WindowManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.getmoddevice.glassvaultlauncher.service.BiometricAuthHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SmokeLaunchInstrumentedTest {
    @Test
    fun appContextUsesExpectedPackageName() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.getmoddevice.glassvaultlauncher", appContext.packageName)
    }

    @Test
    fun launcherActivityStartsAndDoesNotSecureTheHomeWindow() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
                assertNotNull(activity.window)
                val secureFlag = activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE
                assertEquals("Home must not inherit Vault's secure-window flag", 0, secureFlag)
            }
        }
    }

    @Test
    fun biometricCapabilityCheckAcceptsApplicationContext() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
        val result = runCatching { BiometricAuthHelper.isBiometricSupported(context) }
        assertTrue("Biometric capability lookup should handle an application context", result.isSuccess)
        assertNotNull(result.getOrNull())
    }
}
