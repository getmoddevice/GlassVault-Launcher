package com.getmoddevice.glassvaultlauncher

import android.app.Application
import com.getmoddevice.glassvaultlauncher.data.crypto.VaultCryptoEngine
import com.getmoddevice.glassvaultlauncher.data.repository.LauncherPreferencesRepository
import com.getmoddevice.glassvaultlauncher.data.repository.MediaVaultRepository

class GlassVaultApp : Application() {
    val cryptoEngine: VaultCryptoEngine by lazy { VaultCryptoEngine() }
    val preferencesRepository: LauncherPreferencesRepository by lazy {
        LauncherPreferencesRepository(this)
    }
    val mediaVaultRepository: MediaVaultRepository by lazy {
        MediaVaultRepository(this, cryptoEngine)
    }
}
