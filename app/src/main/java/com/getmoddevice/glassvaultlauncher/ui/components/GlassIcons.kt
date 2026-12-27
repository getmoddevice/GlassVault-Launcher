package com.getmoddevice.glassvaultlauncher.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight local Material-style vector icons used in place of `material-icons-extended`.
 * Keeps APK size small and builds fast with zero extra dependencies.
 */
object GlassIcons {

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        width: Float = 2f,
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
    ) {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            block()
        }
    }

    val Wifi: ImageVector by lazy {
        icon("Wifi") {
            strokePath(2f) {
                moveTo(2f, 9f)
                quadTo(12f, 1f, 22f, 9f)
                moveTo(5.5f, 12.5f)
                quadTo(12f, 7f, 18.5f, 12.5f)
                moveTo(9f, 16f)
                quadTo(12f, 13f, 15f, 16f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 19.5f)
                lineTo(12.01f, 19.5f)
                moveTo(10.7f, 19.5f)
                curveTo(10.7f, 20.22f, 11.28f, 20.8f, 12f, 20.8f)
                curveTo(12.72f, 20.8f, 13.3f, 20.22f, 13.3f, 19.5f)
                curveTo(13.3f, 18.78f, 12.72f, 18.2f, 12f, 18.2f)
                curveTo(11.28f, 18.2f, 10.7f, 18.78f, 10.7f, 19.5f)
                close()
            }
        }
    }

    val Bluetooth: ImageVector by lazy {
        icon("Bluetooth") {
            strokePath(2f) {
                moveTo(7f, 7f)
                lineTo(17f, 17f)
                lineTo(12f, 21f)
                lineTo(12f, 3f)
                lineTo(17f, 7f)
                lineTo(7f, 17f)
            }
        }
    }

    val SignalCellular: ImageVector by lazy {
        icon("SignalCellular") {
            strokePath(2.4f) {
                moveTo(5f, 19f)
                lineTo(5f, 16f)
                moveTo(10f, 19f)
                lineTo(10f, 12f)
                moveTo(15f, 19f)
                lineTo(15f, 8f)
                moveTo(20f, 19f)
                lineTo(20f, 4f)
            }
        }
    }

    val Flashlight: ImageVector by lazy {
        icon("Flashlight") {
            strokePath(1.9f) {
                moveTo(7f, 3f)
                lineTo(17f, 3f)
                lineTo(17f, 7f)
                lineTo(14.5f, 10f)
                lineTo(14.5f, 21f)
                lineTo(9.5f, 21f)
                lineTo(9.5f, 10f)
                lineTo(7f, 7f)
                close()
                moveTo(7f, 7f)
                lineTo(17f, 7f)
                moveTo(12f, 13f)
                lineTo(12f, 15f)
            }
        }
    }

    val DoNotDisturb: ImageVector by lazy {
        icon("DoNotDisturb") {
            strokePath(2f) {
                moveTo(12f, 3f)
                curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f)
                curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                close()
                moveTo(7.5f, 12f)
                lineTo(16.5f, 12f)
            }
        }
    }

    val ScreenRotation: ImageVector by lazy {
        icon("ScreenRotation") {
            strokePath(1.9f) {
                moveTo(8f, 6f)
                lineTo(16f, 6f)
                lineTo(16f, 18f)
                lineTo(8f, 18f)
                close()
                moveTo(4f, 10f)
                curveTo(4f, 5.5f, 7.5f, 2.5f, 12f, 2.5f)
                moveTo(20f, 14f)
                curveTo(20f, 18.5f, 16.5f, 21.5f, 12f, 21.5f)
            }
        }
    }

    val BatterySaver: ImageVector by lazy {
        icon("BatterySaver") {
            strokePath(1.9f) {
                moveTo(8f, 5f)
                lineTo(16f, 5f)
                lineTo(16f, 20f)
                lineTo(8f, 20f)
                close()
                moveTo(10f, 3f)
                lineTo(14f, 3f)
                moveTo(12f, 10f)
                lineTo(12f, 15f)
                moveTo(9.5f, 12.5f)
                lineTo(14.5f, 12.5f)
            }
        }
    }

    val Hotspot: ImageVector by lazy {
        icon("Hotspot") {
            strokePath(1.9f) {
                moveTo(5f, 17f)
                curveTo(2.5f, 12f, 4.5f, 5.5f, 12f, 5.5f)
                curveTo(19.5f, 5.5f, 21.5f, 12f, 19f, 17f)
                moveTo(8f, 15f)
                curveTo(6.8f, 12f, 8.2f, 9f, 12f, 9f)
                curveTo(15.8f, 9f, 17.2f, 12f, 16f, 15f)
                moveTo(12f, 13f)
                lineTo(12f, 19f)
            }
        }
    }

    val Brightness: ImageVector by lazy {
        icon("Brightness") {
            strokePath(1.9f) {
                moveTo(12f, 8f)
                curveTo(14.21f, 8f, 16f, 9.79f, 16f, 12f)
                curveTo(16f, 14.21f, 14.21f, 16f, 12f, 16f)
                curveTo(9.79f, 16f, 8f, 14.21f, 8f, 12f)
                curveTo(8f, 9.79f, 9.79f, 8f, 12f, 8f)
                close()
                moveTo(12f, 2.5f)
                lineTo(12f, 4.8f)
                moveTo(12f, 19.2f)
                lineTo(12f, 21.5f)
                moveTo(2.5f, 12f)
                lineTo(4.8f, 12f)
                moveTo(19.2f, 12f)
                lineTo(21.5f, 12f)
                moveTo(5.2f, 5.2f)
                lineTo(6.9f, 6.9f)
                moveTo(17.1f, 17.1f)
                lineTo(18.8f, 18.8f)
                moveTo(18.8f, 5.2f)
                lineTo(17.1f, 6.9f)
                moveTo(6.9f, 17.1f)
                lineTo(5.2f, 18.8f)
            }
        }
    }

    val VolumeUp: ImageVector by lazy {
        icon("VolumeUp") {
            strokePath(1.9f) {
                moveTo(4f, 9.5f)
                lineTo(8f, 9.5f)
                lineTo(13f, 5f)
                lineTo(13f, 19f)
                lineTo(8f, 14.5f)
                lineTo(4f, 14.5f)
                close()
                moveTo(16.5f, 9f)
                quadTo(19f, 12f, 16.5f, 15f)
                moveTo(19f, 6.5f)
                quadTo(22.5f, 12f, 19f, 17.5f)
            }
        }
    }

    val Fingerprint: ImageVector by lazy {
        icon("Fingerprint") {
            strokePath(1.8f) {
                moveTo(5f, 10f)
                curveTo(5f, 6f, 8f, 3.5f, 12f, 3.5f)
                curveTo(16f, 3.5f, 19f, 6f, 19f, 10f)
                moveTo(7.5f, 17f)
                curveTo(6.5f, 13f, 7f, 7f, 12f, 7f)
                curveTo(17f, 7f, 17.5f, 12f, 16.5f, 16f)
                moveTo(10.5f, 20f)
                curveTo(10f, 16f, 10f, 11f, 12f, 11f)
                curveTo(14f, 11f, 14f, 16f, 13.5f, 19.5f)
            }
        }
    }

    val Key: ImageVector by lazy {
        icon("Key") {
            strokePath(1.9f) {
                moveTo(7.5f, 8.5f)
                curveTo(9.43f, 8.5f, 11f, 10.07f, 11f, 12f)
                curveTo(11f, 13.93f, 9.43f, 15.5f, 7.5f, 15.5f)
                curveTo(5.57f, 15.5f, 4f, 13.93f, 4f, 12f)
                curveTo(4f, 10.07f, 5.57f, 8.5f, 7.5f, 8.5f)
                close()
                moveTo(11f, 12f)
                lineTo(20.5f, 12f)
                moveTo(17f, 12f)
                lineTo(17f, 15.5f)
                moveTo(20f, 12f)
                lineTo(20f, 15f)
            }
        }
    }

    val LockOpen: ImageVector by lazy {
        icon("LockOpen") {
            strokePath(1.9f) {
                moveTo(5f, 11f)
                lineTo(19f, 11f)
                lineTo(19f, 20f)
                lineTo(5f, 20f)
                close()
                moveTo(8f, 11f)
                lineTo(8f, 7.5f)
                curveTo(8f, 4.5f, 15.5f, 4.5f, 16f, 7.5f)
            }
        }
    }

    val Visibility: ImageVector by lazy {
        icon("Visibility") {
            strokePath(1.9f) {
                moveTo(2.5f, 12f)
                quadTo(12f, 4.5f, 21.5f, 12f)
                quadTo(12f, 19.5f, 2.5f, 12f)
                close()
                moveTo(12f, 9.5f)
                curveTo(13.38f, 9.5f, 14.5f, 10.62f, 14.5f, 12f)
                curveTo(14.5f, 13.38f, 13.38f, 14.5f, 12f, 14.5f)
                curveTo(10.62f, 14.5f, 9.5f, 13.38f, 9.5f, 12f)
                curveTo(9.5f, 10.62f, 10.62f, 9.5f, 12f, 9.5f)
                close()
            }
        }
    }

    val VisibilityOff: ImageVector by lazy {
        icon("VisibilityOff") {
            strokePath(1.9f) {
                moveTo(2.5f, 12f)
                quadTo(12f, 4.5f, 21.5f, 12f)
                quadTo(12f, 19.5f, 2.5f, 12f)
                close()
                moveTo(4f, 4f)
                lineTo(20f, 20f)
            }
        }
    }

    val AddPhoto: ImageVector by lazy {
        icon("AddPhoto") {
            strokePath(1.9f) {
                moveTo(3.5f, 6f)
                lineTo(18f, 6f)
                lineTo(18f, 20f)
                lineTo(3.5f, 20f)
                close()
                moveTo(5.5f, 17f)
                lineTo(9.5f, 12.5f)
                lineTo(12.5f, 15.5f)
                lineTo(15f, 13f)
                lineTo(16.5f, 17f)
                moveTo(19f, 3f)
                lineTo(19f, 9f)
                moveTo(16f, 6f)
                lineTo(22f, 6f)
            }
        }
    }

    val Archive: ImageVector by lazy {
        icon("Archive") {
            strokePath(1.9f) {
                moveTo(3f, 4.5f)
                lineTo(21f, 4.5f)
                lineTo(21f, 8.5f)
                lineTo(3f, 8.5f)
                close()
                moveTo(4.5f, 8.5f)
                lineTo(19.5f, 8.5f)
                lineTo(19.5f, 20f)
                lineTo(4.5f, 20f)
                close()
                moveTo(9.5f, 13f)
                lineTo(14.5f, 13f)
            }
        }
    }

    val Restore: ImageVector by lazy {
        icon("Restore") {
            strokePath(1.9f) {
                moveTo(4f, 12f)
                curveTo(4f, 7.5f, 7.6f, 4f, 12f, 4f)
                curveTo(16.4f, 4f, 20f, 7.6f, 20f, 12f)
                curveTo(20f, 16.4f, 16.4f, 20f, 12f, 20f)
                curveTo(9f, 20f, 6.4f, 18.4f, 5f, 16f)
                moveTo(4f, 7f)
                lineTo(4f, 12f)
                lineTo(9f, 12f)
                moveTo(12f, 8.5f)
                lineTo(12f, 12.5f)
                lineTo(15f, 14f)
            }
        }
    }

    val Language: ImageVector by lazy {
        icon("Language") {
            strokePath(1.9f) {
                moveTo(12f, 3f)
                curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f)
                curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                close()
                moveTo(3.5f, 12f)
                lineTo(20.5f, 12f)
                moveTo(12f, 3f)
                curveTo(15f, 6f, 15f, 18f, 12f, 21f)
                moveTo(12f, 3f)
                curveTo(9f, 6f, 9f, 18f, 12f, 21f)
            }
        }
    }

    val Palette: ImageVector by lazy {
        icon("Palette") {
            strokePath(1.9f) {
                moveTo(12f, 3f)
                curveTo(17f, 3f, 21f, 6.6f, 21f, 11f)
                curveTo(21f, 14f, 18.8f, 15.5f, 16.5f, 15.5f)
                lineTo(14.5f, 15.5f)
                curveTo(13.5f, 15.5f, 13f, 16.4f, 13.5f, 17.3f)
                curveTo(14.3f, 18.7f, 13.5f, 21f, 11.5f, 21f)
                curveTo(6.8f, 21f, 3f, 17f, 3f, 12f)
                curveTo(3f, 7f, 7f, 3f, 12f, 3f)
                close()
            }
        }
    }

    val UploadFile: ImageVector by lazy {
        icon("UploadFile") {
            strokePath(1.9f) {
                moveTo(6f, 3f)
                lineTo(14f, 3f)
                lineTo(18f, 7f)
                lineTo(18f, 21f)
                lineTo(6f, 21f)
                close()
                moveTo(12f, 17f)
                lineTo(12f, 10.5f)
                moveTo(9f, 13.5f)
                lineTo(12f, 10.5f)
                lineTo(15f, 13.5f)
            }
        }
    }

    val PhotoLibrary: ImageVector by lazy {
        icon("PhotoLibrary") {
            strokePath(1.9f) {
                moveTo(6.5f, 4f)
                lineTo(20.5f, 4f)
                lineTo(20.5f, 17f)
                lineTo(6.5f, 17f)
                close()
                moveTo(3.5f, 7.5f)
                lineTo(3.5f, 20f)
                lineTo(17f, 20f)
                moveTo(9f, 14f)
                lineTo(12f, 10.5f)
                lineTo(14.5f, 13f)
                lineTo(16.5f, 11f)
                lineTo(18.5f, 14f)
            }
        }
    }

    val EditNote: ImageVector by lazy {
        icon("EditNote") {
            strokePath(1.9f) {
                moveTo(4f, 6f)
                lineTo(16f, 6f)
                moveTo(4f, 11f)
                lineTo(16f, 11f)
                moveTo(4f, 16f)
                lineTo(11f, 16f)
                moveTo(14f, 19f)
                lineTo(20f, 13f)
            }
        }
    }

    val Calculate: ImageVector by lazy {
        icon("Calculate") {
            strokePath(1.9f) {
                moveTo(5f, 3f)
                lineTo(19f, 3f)
                lineTo(19f, 21f)
                lineTo(5f, 21f)
                close()
                moveTo(8f, 7f)
                lineTo(16f, 7f)
                moveTo(8.5f, 12f)
                lineTo(10.5f, 12f)
                moveTo(13.5f, 12f)
                lineTo(15.5f, 12f)
                moveTo(8.5f, 16.5f)
                lineTo(10.5f, 16.5f)
                moveTo(13.5f, 16.5f)
                lineTo(15.5f, 16.5f)
            }
        }
    }

    val AccessTime: ImageVector by lazy {
        icon("AccessTime") {
            strokePath(1.9f) {
                moveTo(12f, 3f)
                curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f)
                curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                close()
                moveTo(12f, 7.5f)
                lineTo(12f, 12f)
                lineTo(15.5f, 14f)
            }
        }
    }
}
