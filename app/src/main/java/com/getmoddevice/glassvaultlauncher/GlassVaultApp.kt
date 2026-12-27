package com.getmoddevice.glassvaultlauncher

import android.app.Application
import com.getmoddevice.glassvaultlauncher.data.crypto.VaultCryptoEngine
import com.getmoddevice.glassvaultlauncher.data.db.LauncherLocalDatabase
import com.getmoddevice.glassvaultlauncher.data.repository.LauncherPreferencesRepository
import com.getmoddevice.glassvaultlauncher.data.repository.MediaVaultRepository

class GlassVaultApp : Application() {
    val cryptoEngine: VaultCryptoEngine by lazy { VaultCryptoEngine() }
    val localDatabase: LauncherLocalDatabase by lazy { LauncherLocalDatabase(this) }
    val preferencesRepository: LauncherPreferencesRepository by lazy {
        LauncherPreferencesRepository(this, cryptoEngine)
    }
    val mediaVaultRepository: MediaVaultRepository by lazy {
        MediaVaultRepository(this, cryptoEngine)
    }
}
