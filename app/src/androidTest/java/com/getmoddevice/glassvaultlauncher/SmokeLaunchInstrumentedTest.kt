package com.getmoddevice.glassvaultlauncher

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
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
    fun deliberatelyFailsForGateProof() {
        assertEquals("gate must catch this failure", "gate-must-fail", "reachable-result")
    }
}
