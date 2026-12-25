package com.getmoddevice.glassvaultlauncher.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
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
import android.media.AudioManager
import android.media.ImageReader
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.getmoddevice.glassvaultlauncher.data.icons.GlassIconEngine
import com.getmoddevice.glassvaultlauncher.domain.model.ControlTilesState
import com.getmoddevice.glassvaultlauncher.domain.model.LauncherAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import java.util.concurrent.atomic.AtomicBoolean

class LauncherDeviceAdminReceiver : DeviceAdminReceiver()

data class LoadedAppRecord(
    val info: LauncherAppInfo,
    val drawable: Drawable?,
    val dominantHue: Float
)

object InstalledAppsLoader {
    suspend fun loadLaunchableApps(context: Context): List<LoadedAppRecord> = withContext(Dispatchers.IO) {
        runCatching {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        resolved
            .asSequence()
            .filter { it.activityInfo?.packageName != context.packageName }
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                val pkg = activity.packageName
                val cls = activity.name
                val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                val drawable = runCatching { info.loadIcon(pm) }.getOrNull()
                val isSys = (activity.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val hue = GlassIconEngine.extractDominantHue(drawable, pkg)
                LoadedAppRecord(
                    info = LauncherAppInfo(pkg, cls, label, isSys),
                    drawable = drawable,
                    dominantHue = hue
                )
            }
            .distinctBy { it.info.packageName }
            .sortedBy { it.info.label.lowercase() }
            .toList()
        }.getOrDefault(emptyList())
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        return runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }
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
            } else 0.65f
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
            val target = (fraction.coerceIn(0f, 1f) * max).toInt()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun trySetSystemBrightness(fraction: Float): Boolean {
        return runCatching {
            if (!Settings.System.canWrite(context)) {
                openWriteSettingsPanel()
                return@runCatching false
            }
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                (fraction.coerceIn(0.05f, 1f) * 255f).toInt()
            )
            true
        }.getOrDefault(false)
    }

    private fun openWriteSettingsPanel(): Boolean = runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.getOrDefault(false)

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
                openWriteSettingsPanel()
                false
            }
        }.getOrDefault(false)
    }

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
}

class SensorParallaxController(
    context: Context,
    private val onTiltChanged: (pitchDeg: Float, rollDeg: Float) -> Unit,
    private val onFaceDownFlip: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var lastFaceDownMs = 0L
    private var lastTiltDispatchMs = 0L
    private var lastPitch = 0f
    private var lastRoll = 0f
    private var isListening = false
    var flipToLockEnabled: Boolean = true

    fun start() {
        if (isListening) return
        val sensor = accelSensor ?: return
        isListening = sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI) == true
    }

    fun stop() {
        if (!isListening) return
        sensorManager?.unregisterListener(this)
        isListening = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER || event.values.size < 3) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val roll = (x / 9.81f).coerceIn(-1f, 1f) * 10f
        val pitch = ((y - 4.5f) / 9.81f).coerceIn(-1f, 1f) * 10f
        val now = android.os.SystemClock.elapsedRealtime()
        // Limit UI-driven parallax invalidations to ~20fps and ignore sub-pixel sensor noise.
        if (now - lastTiltDispatchMs >= 50L &&
            (abs(pitch - lastPitch) >= 0.25f || abs(roll - lastRoll) >= 0.25f)
        ) {
            lastTiltDispatchMs = now
            lastPitch = pitch
            lastRoll = roll
            onTiltChanged(pitch, -roll)
        }

        if (flipToLockEnabled && z < -8.6f) {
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
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeText: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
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
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .build()
        prompt.authenticate(info)
    }
}

object IntruderSelfieCapture {
    @SuppressLint("MissingPermission")
    fun captureSilentFrontSnapshot(context: Context, onCaptured: (ByteArray?) -> Unit) {
        val callbackDelivered = AtomicBoolean(false)
        fun deliver(bytes: ByteArray?) {
            if (callbackDelivered.compareAndSet(false, true)) onCaptured(bytes)
        }

        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            deliver(null)
            return
        }

        val camMgr = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        if (camMgr == null) {
            deliver(null)
            return
        }

        val frontId = runCatching {
            camMgr.cameraIdList.firstOrNull { id ->
                camMgr.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_FRONT
            }
        }.getOrNull()

        if (frontId == null) {
            deliver(null)
            return
        }

        val thread = HandlerThread("IntruderCapture")
        runCatching { thread.start() }.onFailure {
            deliver(null)
            return
        }
        val handler = Handler(thread.looper)
        val reader = runCatching { ImageReader.newInstance(320, 240, ImageFormat.JPEG, 1) }
            .getOrElse {
                thread.quitSafely()
                deliver(null)
                return
            }

        val closed = AtomicBoolean(false)
        val sessionRef = java.util.concurrent.atomic.AtomicReference<CameraCaptureSession?>(null)
        var timeoutRunnable: Runnable? = null

        fun cleanup(device: CameraDevice?) {
            if (!closed.compareAndSet(false, true)) return
            timeoutRunnable?.let { handler.removeCallbacks(it) }
            runCatching { sessionRef.getAndSet(null)?.close() }
            runCatching { device?.close() }
            runCatching { reader.close() }
            runCatching { thread.quitSafely() }
        }

        timeoutRunnable = Runnable {
            cleanup(null)
            deliver(null)
        }
        handler.postDelayed(timeoutRunnable!!, 5_000L)

        runCatching {
            camMgr.openCamera(frontId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    if (closed.get()) {
                        camera.close()
                        return
                    }
                    reader.setOnImageAvailableListener({ imgReader ->
                        if (closed.get()) return@setOnImageAvailableListener
                        val image = imgReader.acquireLatestImage()
                        val bytes = image?.use { img ->
                            val buf = img.planes[0].buffer
                            ByteArray(buf.remaining()).also { buf.get(it) }
                        }
                        cleanup(camera)
                        deliver(bytes)
                    }, handler)

                    runCatching {
                        @Suppress("DEPRECATION")
                        camera.createCaptureSession(
                            listOf(reader.surface),
                            object : CameraCaptureSession.StateCallback() {
                                override fun onConfigured(session: CameraCaptureSession) {
                                    if (closed.get()) {
                                        session.close()
                                        return
                                    }
                                    sessionRef.set(session)
                                    runCatching {
                                        val request = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE)
                                        request.addTarget(reader.surface)
                                        request.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                                        session.capture(request.build(), null, handler)
                                    }.onFailure {
                                        cleanup(camera)
                                        deliver(null)
                                    }
                                }

                                override fun onConfigureFailed(session: CameraCaptureSession) {
                                    session.close()
                                    cleanup(camera)
                                    deliver(null)
                                }
                            },
                            handler
                        )
                    }.onFailure {
                        cleanup(camera)
                        deliver(null)
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    cleanup(camera)
                    deliver(null)
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    cleanup(camera)
                    deliver(null)
                }
            }, handler)
        }.onFailure {
            cleanup(null)
            deliver(null)
        }
    }
}
