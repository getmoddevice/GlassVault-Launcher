package com.getmoddevice.glassvaultlauncher.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.WallpaperManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.drawable.Drawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.media.AudioManager
import android.media.ImageReader
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.PowerManager
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.getmoddevice.glassvaultlauncher.data.icons.GlassIconEngine
import com.getmoddevice.glassvaultlauncher.domain.model.ControlTilesState
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherAppInfo
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Safely unwraps any [ContextWrapper] chain (such as locale/theme wrappers) to recover
 * the hosting [FragmentActivity] required by [BiometricPrompt].
 */
tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

class LauncherDeviceAdminReceiver : DeviceAdminReceiver()

data class LoadedAppRecord(
    val info: LauncherAppInfo,
    val drawable: Drawable?,
    val dominantHue: Float,
    val isWorkProfile: Boolean = false,
    val userHandle: UserHandle? = null
)

object InstalledAppsLoader {
    suspend fun loadLaunchableApps(context: Context): List<LoadedAppRecord> = withContext(Dispatchers.IO) {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val profiles = runCatching { userManager?.userProfiles.orEmpty() }.getOrDefault(emptyList())
        val profileApps = launcherApps?.let { loadProfileApps(context, it, profiles) }.orEmpty()
        val records = profileApps.ifEmpty { loadPackageManagerApps(context) }
        records.distinctBy { "${it.info.packageName}:${it.isWorkProfile}" }
            .sortedBy { it.info.label.lowercase() }
    }

    private fun loadProfileApps(
        context: Context,
        launcherApps: LauncherApps,
        profiles: List<UserHandle>
    ): List<LoadedAppRecord> {
        val currentUser = android.os.Process.myUserHandle()
        return profiles.flatMap { profile ->
            val isWorkProfile = profile != currentUser
            runCatching { launcherApps.getActivityList(null, profile) }.getOrDefault(emptyList())
                .mapNotNull { activity ->
                    val packageName = activity.applicationInfo.packageName
                    if (packageName == context.packageName && !isWorkProfile) {
                        null
                    } else {
                        val label = activity.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                            ?: packageName
                        val drawable = runCatching { activity.getBadgedIcon(0) }.getOrNull()
                        val systemApp = activity.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
                        LoadedAppRecord(
                            info = LauncherAppInfo(packageName, activity.name, label, systemApp),
                            drawable = drawable,
                            dominantHue = GlassIconEngine.extractDominantHue(drawable, packageName),
                            isWorkProfile = isWorkProfile,
                            userHandle = profile
                        )
                    }
                }
        }
    }

    private fun loadPackageManagerApps(context: Context): List<LoadedAppRecord> {
        val packageManager = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(launcherIntent, 0)
        }
        return activities.mapNotNull { resolveInfo ->
            val activity = resolveInfo.activityInfo ?: return@mapNotNull null
            val packageName = activity.packageName
            if (packageName == context.packageName) return@mapNotNull null
            val label = resolveInfo.loadLabel(packageManager)?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                ?: packageName
            val drawable = runCatching { resolveInfo.loadIcon(packageManager) }.getOrNull()
            val systemApp = activity.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
            LoadedAppRecord(
                info = LauncherAppInfo(packageName, activity.name, label, systemApp),
                drawable = drawable,
                dominantHue = GlassIconEngine.extractDominantHue(drawable, packageName)
            )
        }
    }

    fun launchApp(
        context: Context,
        packageName: String,
        userHandle: UserHandle? = null,
        className: String? = null
    ): Boolean = runCatching {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        if (launcherApps != null && userHandle != null && !className.isNullOrBlank()) {
            launcherApps.startMainActivity(ComponentName(packageName, className), userHandle, null, null)
            true
        } else {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent == null) {
                false
            } else {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            }
        }
    }.getOrDefault(false)

    fun queryAppShortcuts(context: Context, packageName: String, userHandle: UserHandle?): List<ShortcutInfo> {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        if (launcherApps == null || !launcherApps.hasShortcutHostPermission()) return emptyList()
        val handle = userHandle ?: android.os.Process.myUserHandle()
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(packageName)
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        }
        return runCatching { launcherApps.getShortcuts(query, handle).orEmpty().take(5) }.getOrDefault(emptyList())
    }

    fun startShortcut(context: Context, shortcut: ShortcutInfo): Boolean = runCatching {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return false
        launcherApps.startShortcut(shortcut, null, null)
        true
    }.getOrDefault(false)

    fun openAppInfo(context: Context, packageName: String): Boolean = runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun requestUninstall(context: Context, packageName: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    /**
     * Resolves the device's default packages for standard dock roles so dock slots show real
     * app icons immediately instead of fallback letters on first load.
     */
    fun resolveDefaultDockPackages(context: Context, installedPackages: Set<String>): Map<String, String> {
        val pm = context.packageManager
        val roleIntents = linkedMapOf(
            "dialer" to Intent(Intent.ACTION_DIAL),
            "messages" to Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
            "browser" to Intent(Intent.ACTION_VIEW, Uri.parse("https://")),
            "camera" to Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        )
        val fallbackKeywords = mapOf(
            "dialer" to listOf("dialer", "phone", "contacts"),
            "messages" to listOf("messaging", "mms", "sms", "messages"),
            "browser" to listOf("chrome", "firefox", "brave", "browser", "edge", "opera"),
            "camera" to listOf("camera", "opencamera")
        )
        return roleIntents.mapNotNull { (role, intent) ->
            val resolved = resolveIntentPackage(pm, intent)
                ?.takeIf { it != "android" && it in installedPackages }
                ?: fallbackKeywords[role].orEmpty().firstNotNullOfOrNull { kw ->
                    installedPackages.firstOrNull { pkg -> pkg.contains(kw, ignoreCase = true) }
                }
            resolved?.let { role to it }
        }.toMap()
    }

    private fun resolveIntentPackage(pm: PackageManager, intent: Intent): String? = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        info?.activityInfo?.packageName
    }.getOrNull()
}

class SystemControlManager(private val context: Context) {

    fun readCurrentTileState(): ControlTilesState {
        val wifiEnabled = runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            wm?.isWifiEnabled ?: false
        }.getOrDefault(false)

        val btEnabled = runCatching {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            bm?.adapter?.isEnabled ?: false
        }.getOrDefault(false)

        val dataEnabled = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ?: false
        }.getOrDefault(false)

        val autoRotate = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1
        }.getOrDefault(true)

        val dnd = runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val filter = nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
            filter != NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)

        val batterySaver = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode ?: false
        }.getOrDefault(false)

        val brightness = runCatching {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 180)
            (raw / 255f).coerceIn(0.05f, 1f)
        }.getOrDefault(0.72f)

        val volume = runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (am != null) {
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
            } else {
                0.65f
            }
        }.getOrDefault(0.65f)

        return ControlTilesState(
            wifiEnabled = wifiEnabled,
            bluetoothEnabled = btEnabled,
            mobileDataEnabled = dataEnabled,
            flashlightEnabled = false,
            dndEnabled = dnd,
            autoRotateEnabled = autoRotate,
            batterySaverEnabled = batterySaver,
            hotspotEnabled = false,
            brightness = brightness,
            volume = volume
        )
    }

    fun openSafeConnectivityPanel(action: String): Boolean {
        return runCatching {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
        }
    }

    fun toggleFlashlight(enable: Boolean): Result<Boolean> = runCatching {
        check(context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            "Flashlight hardware unavailable"
        }
        val camMgr = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = camMgr.cameraIdList.firstOrNull { id ->
            camMgr.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: error("No flash unit found")
        camMgr.setTorchMode(cameraId, enable)
        enable
    }

    fun setMediaVolumeFraction(fraction: Float) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = (fraction.coerceIn(0f, 1f) * max).roundToInt()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun trySetSystemBrightness(fraction: Float): Boolean {
        return runCatching {
            if (Settings.System.canWrite(context)) {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    (fraction.coerceIn(0.05f, 1f) * 255f).roundToInt()
                )
                true
            } else {
                openSafeConnectivityPanel(Settings.ACTION_DISPLAY_SETTINGS)
                false
            }
        }.getOrDefault(false)
    }

    fun tryToggleAutoRotate(enable: Boolean): Boolean {
        return runCatching {
            if (Settings.System.canWrite(context)) {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.ACCELEROMETER_ROTATION,
                    if (enable) 1 else 0
                )
                true
            } else {
                openSafeConnectivityPanel(Settings.ACTION_DISPLAY_SETTINGS)
                false
            }
        }.getOrDefault(false)
    }

    fun isDeviceAdminActive(): Boolean = runCatching {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val admin = ComponentName(context, LauncherDeviceAdminReceiver::class.java)
        dpm != null && dpm.isAdminActive(admin)
    }.getOrDefault(false)

    fun tryLockDeviceWithAdmin(): Boolean {
        return runCatching {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            val admin = ComponentName(context, LauncherDeviceAdminReceiver::class.java)
            if (dpm != null && dpm.isAdminActive(admin)) {
                dpm.lockNow()
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    suspend fun applySystemWallpaper(
        uriString: String,
        target: com.getmoddevice.glassvaultlauncher.ui.components.WallpaperApplyTarget
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val builtIn = com.getmoddevice.glassvaultlauncher.ui.components.BuiltInWallpapers.findByUri(uriString)
            val bitmap = if (builtIn != null) {
                BitmapFactory.decodeResource(context.resources, builtIn.drawableResId)
                    ?: error("Unable to decode built-in wallpaper")
            } else {
                decodeSampledBitmap(context, Uri.parse(uriString), maxWidth = 1440, maxHeight = 2560)
                    ?: error("Unable to decode wallpaper image")
            }
            try {
                val wm = WallpaperManager.getInstance(context)
                val flags = when (target) {
                    com.getmoddevice.glassvaultlauncher.ui.components.WallpaperApplyTarget.HOME ->
                        WallpaperManager.FLAG_SYSTEM
                    com.getmoddevice.glassvaultlauncher.ui.components.WallpaperApplyTarget.LOCK ->
                        WallpaperManager.FLAG_LOCK
                    com.getmoddevice.glassvaultlauncher.ui.components.WallpaperApplyTarget.BOTH ->
                        WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                wm.setBitmap(bitmap, null, true, flags)
                Unit
            } finally {
                bitmap.recycle()
            }
        }
    }

    companion object {
        fun decodeSampledBitmap(context: Context, uri: Uri, maxWidth: Int, maxHeight: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= maxWidth &&
                bounds.outHeight / (sampleSize * 2) >= maxHeight
            ) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            return context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }
    }
}

class SensorParallaxController(
    context: Context,
    private val onTiltChanged: (pitchDeg: Float, rollDeg: Float) -> Unit,
    private val onFaceDownFlip: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var lastFaceDownMs = 0L
    private var wasFaceUp = false
    var flipToLockEnabled: Boolean = true

    fun start() {
        accelSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER || event.values.size < 3) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val roll = (x / 9.81f).coerceIn(-1f, 1f) * 10f
        val pitch = ((y - 4.5f) / 9.81f).coerceIn(-1f, 1f) * 10f
        onTiltChanged(pitch, -roll)

        if (z > 6.0f) {
            wasFaceUp = true
        } else if (flipToLockEnabled && wasFaceUp && z < -8.6f) {
            wasFaceUp = false
            val now = System.currentTimeMillis()
            if (now - lastFaceDownMs > 2500L) {
                lastFaceDownMs = now
                onFaceDownFlip()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

object BiometricAuthHelper {
    fun isBiometricSupported(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeText: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        cryptoObject: BiometricPrompt.CryptoObject? = null
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onError("Activity unavailable")
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationFailed() {
                    // Handled by system prompt UI; keep prompt open for retry.
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errString.toString())
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeText)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
        if (cryptoObject != null) {
            prompt.authenticate(info, cryptoObject)
        } else {
            prompt.authenticate(info)
        }
    }
}

/**
 * Safely captures an opt-in intruder snapshot using modern Camera2 SessionConfiguration (API 28+),
 * bounded by a timeout guard and single-shot callback so threads/cameras never leak.
 */
object IntruderSelfieCapture {
    private const val CAPTURE_TIMEOUT_MS = 4_000L

    @SuppressLint("MissingPermission")
    fun captureSilentFrontSnapshot(context: Context, onCaptured: (ByteArray?) -> Unit) {
        val mainHandler = Handler(Looper.getMainLooper())
        fun deliverOnMain(bytes: ByteArray?) {
            mainHandler.post { onCaptured(bytes) }
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            deliverOnMain(null)
            return
        }

        val camMgr = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        if (camMgr == null) {
            deliverOnMain(null)
            return
        }

        val frontId = runCatching {
            camMgr.cameraIdList.firstOrNull { id ->
                camMgr.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_FRONT
            }
        }.getOrNull()

        if (frontId == null) {
            deliverOnMain(null)
            return
        }

        val captureSize = runCatching {
            val map = camMgr.getCameraCharacteristics(frontId)
                .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            map?.getOutputSizes(ImageFormat.JPEG)?.minByOrNull { it.width * it.height }
        }.getOrNull()

        val delivered = AtomicBoolean(false)
        var thread: HandlerThread? = null
        var handler: Handler? = null
        var reader: ImageReader? = null
        var activeCamera: CameraDevice? = null
        val sessionExecutor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Executors.newSingleThreadExecutor()
        } else {
            null
        }

        fun finish(result: ByteArray?) {
            if (!delivered.compareAndSet(false, true)) return
            handler?.removeCallbacksAndMessages(null)
            runCatching { activeCamera?.close() }
            runCatching { reader?.close() }
            runCatching { thread?.quitSafely() }
            runCatching { sessionExecutor?.shutdown() }
            deliverOnMain(result)
        }

        try {
            val startedThread = HandlerThread("IntruderCapture").apply { start() }
            thread = startedThread
            val bgHandler = Handler(startedThread.looper)
            handler = bgHandler
            val width = captureSize?.width ?: 320
            val height = captureSize?.height ?: 240
            val imageReader = ImageReader.newInstance(width, height, ImageFormat.JPEG, 1)
            reader = imageReader

            bgHandler.postDelayed({ finish(null) }, CAPTURE_TIMEOUT_MS)

            val sessionCallback = object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    val camera = activeCamera ?: run {
                        finish(null)
                        return
                    }
                    runCatching {
                        val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE)
                        req.addTarget(imageReader.surface)
                        req.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                        session.capture(req.build(), null, bgHandler)
                    }.onFailure {
                        finish(null)
                    }
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    finish(null)
                }
            }

            camMgr.openCamera(
                frontId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        activeCamera = camera
                        imageReader.setOnImageAvailableListener({ imgReader ->
                            val image = imgReader.acquireLatestImage()
                            val bytes = image?.use { img ->
                                val buf = img.planes[0].buffer
                                ByteArray(buf.remaining()).also { buf.get(it) }
                            }
                            finish(bytes)
                        }, bgHandler)

                        runCatching {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && sessionExecutor != null) {
                                val config = SessionConfiguration(
                                    SessionConfiguration.SESSION_REGULAR,
                                    listOf(OutputConfiguration(imageReader.surface)),
                                    sessionExecutor,
                                    sessionCallback
                                )
                                camera.createCaptureSession(config)
                            } else {
                                @Suppress("DEPRECATION")
                                camera.createCaptureSession(listOf(imageReader.surface), sessionCallback, bgHandler)
                            }
                        }.onFailure {
                            finish(null)
                        }
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        activeCamera = camera
                        finish(null)
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        activeCamera = camera
                        finish(null)
                    }
                },
                bgHandler
            )
        } catch (_: Exception) {
            finish(null)
        }
    }
}
