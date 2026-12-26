package com.getmoddevice.glassvaultlauncher

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationParityTest {

    @Test
    fun englishAndBanglaResourceFilesDefineTheSameStringKeys() {
        val keyPattern = Regex("""<string\s+name="([^"]+)"""")
        val englishKeys = stringKeys(File("src/main/res/values/strings.xml"), keyPattern)
        val banglaKeys = stringKeys(File("src/main/res/values-bn/strings.xml"), keyPattern)

        assertTrue(englishKeys.isNotEmpty())
        assertEquals(englishKeys, banglaKeys)
    }

    private fun stringKeys(file: File, keyPattern: Regex): Set<String> =
        keyPattern.findAll(file.readText()).map { it.groupValues[1] }.toSet()
}
