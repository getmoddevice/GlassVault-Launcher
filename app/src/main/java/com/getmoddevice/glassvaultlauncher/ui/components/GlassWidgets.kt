package com.getmoddevice.glassvaultlauncher.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.data.icons.GlassIconEngine
import com.getmoddevice.glassvaultlauncher.domain.model.AppLanguage
import com.getmoddevice.glassvaultlauncher.domain.model.AppOverride
import com.getmoddevice.glassvaultlauncher.domain.model.ClockStyle
import com.getmoddevice.glassvaultlauncher.domain.model.DisguisePreset
import com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle
import com.getmoddevice.glassvaultlauncher.domain.model.LockAnimationStyle
import com.getmoddevice.glassvaultlauncher.domain.model.MeshPreset
import com.getmoddevice.glassvaultlauncher.ui.theme.GlassCard
import com.getmoddevice.glassvaultlauncher.ui.theme.LocaleTimeFormatter
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun GlassAppIcon(
    packageName: String,
    drawable: Drawable?,
    dominantHue: Float,
    packStyle: IconPackStyle,
    override: AppOverride?,
    parallaxEnabled: Boolean,
    sensorPitch: Float,
    sensorRoll: Float,
    size: Dp = 60.dp,
    modifier: Modifier = Modifier
) {
    var touchPitch by remember { mutableFloatStateOf(0f) }
    var touchRoll by remember { mutableFloatStateOf(0f) }

    val activeStyle = override?.overridePack ?: packStyle
    val activeHue = override?.customHue ?: dominantHue
    val palette = remember(activeHue, activeStyle) {
        GlassIconEngine.computePalette(activeHue, activeStyle)
    }

    val effectivePitch = if (parallaxEnabled) (sensorPitch + touchPitch).coerceIn(-14f, 14f) else 0f
    val effectiveRoll = if (parallaxEnabled) (sensorRoll + touchRoll).coerceIn(-14f, 14f) else 0f

    val iconBitmap = remember(drawable, packageName, activeStyle) {
        runCatching {
            drawable?.toBitmap(96, 96, Bitmap.Config.ARGB_8888)?.asImageBitmap()
        }.getOrNull()
    }

    val touchModifier = if (parallaxEnabled) {
        Modifier.pointerInput(packageName) {
            detectDragGestures(
                onDragEnd = {
                    touchPitch = 0f
                    touchRoll = 0f
                },
                onDragCancel = {
                    touchPitch = 0f
                    touchRoll = 0f
                },
                onDrag = { _, dragAmount ->
                    touchRoll = (touchRoll + dragAmount.x * 0.25f).coerceIn(-12f, 12f)
                    touchPitch = (touchPitch - dragAmount.y * 0.25f).coerceIn(-12f, 12f)
                }
            )
        }
    } else Modifier

    Box(
        modifier = modifier
            .size(size)
            .then(touchModifier)
            .graphicsLayer {
                rotationX = effectivePitch
                rotationY = effectiveRoll
                cameraDistance = 12f * density
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = CornerRadius(this.size.width * 0.28f, this.size.height * 0.28f)
            // Soft outer drop shadow
            drawRoundRect(
                color = Color(palette.shadowArgb),
                topLeft = Offset(2f, 6f),
                size = Size(this.size.width - 4f, this.size.height - 4f),
                cornerRadius = radius
            )
            // 3D Glass body gradient
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(palette.baseTopArgb), Color(palette.baseBottomArgb)),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                cornerRadius = radius
            )
            // Shifting specular highlight sheen
            val sheenX = this.size.width * (0.28f + effectiveRoll * 0.015f)
            val sheenY = this.size.height * (0.22f - effectivePitch * 0.015f)
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(sheenX, sheenY),
                    radius = this.size.width * 0.65f
                ),
                cornerRadius = radius
            )
            // Specular rim & inner bevel
            drawRoundRect(
                color = Color(palette.rimGlowArgb),
                style = Stroke(width = if (activeStyle == IconPackStyle.NEON_RIM) 4f else 2.4f),
                cornerRadius = radius
            )
            drawRoundRect(
                color = Color(palette.innerBevelArgb),
                topLeft = Offset(3f, 3f),
                size = Size(this.size.width - 6f, this.size.height - 6f),
                style = Stroke(width = 1.2f),
                cornerRadius = CornerRadius(this.size.width * 0.25f, this.size.height * 0.25f)
            )
        }

        val disguise = override?.disguisePreset ?: DisguisePreset.NONE
        if (disguise != DisguisePreset.NONE) {
            val glyph = when (disguise) {
                DisguisePreset.NOTES -> Icons.Rounded.EditNote
                DisguisePreset.CALCULATOR -> Icons.Rounded.Calculate
                DisguisePreset.CLOCK -> Icons.Rounded.AccessTime
                DisguisePreset.NONE -> Icons.Rounded.Lock
            }
            Icon(
                imageVector = glyph,
                contentDescription = disguise.id,
                tint = Color(palette.glyphTintArgb),
                modifier = Modifier.size(size * 0.52f)
            )
        } else if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = packageName,
                modifier = Modifier
                    .size(size * 0.64f)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(
                text = packageName.substringAfterLast('.').take(2).uppercase(),
                color = Color(palette.glyphTintArgb),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }
    }
}

@Composable
fun WallpaperBackground(
    meshPreset: MeshPreset,
    wallpaperUri: String?,
    blurRadius: Float,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var decodedBitmap by remember(wallpaperUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(wallpaperUri) {
        decodedBitmap = if (wallpaperUri.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(wallpaperUri)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    }
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                        null
                    } else {
                        val maxDimension = maxOf(
                            context.resources.displayMetrics.widthPixels,
                            context.resources.displayMetrics.heightPixels
                        ).coerceIn(1080, 2560)
                        var sampleSize = 1
                        while (bounds.outWidth / sampleSize > maxDimension ||
                            bounds.outHeight / sampleSize > maxDimension
                        ) {
                            sampleSize *= 2
                        }
                        val options = BitmapFactory.Options().apply {
                            inSampleSize = sampleSize
                            inPreferredConfig = Bitmap.Config.ARGB_8888
                        }
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream, null, options)
                        }
                    }
                }.getOrNull()
            }
        }
    }

    DisposableEffect(decodedBitmap) {
        val bitmap = decodedBitmap
        onDispose {
            if (bitmap != null && !bitmap.isRecycled) bitmap.recycle()
        }
    }

    val blurMod = if (blurRadius > 0.5f) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.graphicsLayer {
                renderEffect = RenderEffect.createBlurEffect(
                    blurRadius * 1.5f,
                    blurRadius * 1.5f,
                    Shader.TileMode.CLAMP
                ).asComposeRenderEffect()
            }
        } else {
            Modifier.blur(blurRadius.dp)
        }
    } else Modifier

    Box(modifier = modifier.fillMaxSize()) {
        val bmp = decodedBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurMod)
            )
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurMod)
            ) {
                val base = Color(meshPreset.primaryHex)
                val accent1 = Color(meshPreset.secondaryHex)
                val accent2 = Color(meshPreset.tertiaryHex)
                drawRect(color = base)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent1.copy(alpha = 0.72f), Color.Transparent),
                        center = Offset(size.width * 0.2f, size.height * 0.25f),
                        radius = size.width * 0.85f
                    ),
                    center = Offset(size.width * 0.2f, size.height * 0.25f),
                    radius = size.width * 0.85f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent2.copy(alpha = 0.62f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.68f),
                        radius = size.width * 0.80f
                    ),
                    center = Offset(size.width * 0.82f, size.height * 0.68f),
                    radius = size.width * 0.80f
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) Color.Black.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.14f)
                )
        )
    }
}

@Composable
fun ClockWidget(
    style: ClockStyle,
    language: AppLanguage,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val (timeStr, dateStr) = remember(nowMs / 1000L, language) {
        LocaleTimeFormatter.formatClock(nowMs, language)
    }
    val parts = timeStr.split(":")
    val hh = parts.getOrElse(0) { "12" }
    val mm = parts.getOrElse(1) { "00" }

    when (style) {
        ClockStyle.GLASS_STACKED -> {
            GlassCard(
                modifier = modifier.fillMaxWidth(),
                accentBorder = accentColor.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = hh,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        lineHeight = 48.sp
                    )
                    Text(
                        text = mm,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Light,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 48.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        ClockStyle.MINIMAL_PILL -> {
            GlassCard(
                modifier = modifier.fillMaxWidth(),
                cornerRadius = 50.dp,
                accentBorder = accentColor.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = timeStr,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = accentColor.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = dateStr,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor
                        )
                    }
                }
            }
        }
        ClockStyle.ANALOG_CHRONO -> {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
            val hours = cal.get(Calendar.HOUR)
            val mins = cal.get(Calendar.MINUTE)
            val secs = cal.get(Calendar.SECOND)
            GlassCard(
                modifier = modifier.fillMaxWidth(),
                accentBorder = accentColor.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(modifier = Modifier.size(74.dp)) {
                        val r = size.minDimension / 2f
                        val c = center
                        drawCircle(color = accentColor.copy(alpha = 0.18f), radius = r)
                        drawCircle(color = accentColor, radius = r, style = Stroke(3f))
                        val hAngle = ((hours + mins / 60f) * 30f - 90f) * (PI / 180f)
                        val mAngle = (mins * 6f - 90f) * (PI / 180f)
                        val sAngle = (secs * 6f - 90f) * (PI / 180f)
                        drawLine(
                            color = Color.White,
                            start = c,
                            end = Offset(c.x + (r * 0.5f * cos(hAngle)).toFloat(), c.y + (r * 0.5f * sin(hAngle)).toFloat()),
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = accentColor,
                            start = c,
                            end = Offset(c.x + (r * 0.75f * cos(mAngle)).toFloat(), c.y + (r * 0.75f * sin(mAngle)).toFloat()),
                            strokeWidth = 3.5f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFFB7185),
                            start = c,
                            end = Offset(c.x + (r * 0.85f * cos(sAngle)).toFloat(), c.y + (r * 0.85f * sin(sAngle)).toFloat()),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            text = timeStr,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = accentColor
                        )
                    }
                }
            }
        }
        ClockStyle.EDITORIAL_SPLIT -> {
            GlassCard(
                modifier = modifier.fillMaxWidth(),
                accentBorder = accentColor.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = hh,
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = ":",
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Thin,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Text(
                            text = mm,
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Thin,
                            color = accentColor
                        )
                    }
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        ClockStyle.DIGITAL_MATRIX -> {
            GlassCard(
                modifier = modifier.fillMaxWidth(),
                accentBorder = accentColor.copy(alpha = 0.55f)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = timeStr,
                        fontSize = 44.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = dateStr,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun LockAnimationOverlay(
    animationStyle: LockAnimationStyle,
    reducedMotion: Boolean,
    meshPreset: MeshPreset,
    wallpaperUri: String?,
    blurRadius: Float,
    clockStyle: ClockStyle,
    language: AppLanguage,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(animationStyle, reducedMotion) {
        val duration = if (reducedMotion) 90 else 520
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing)
        )
    }

    val p = progress.value
    val scaleYVal = when {
        reducedMotion -> 1f
        animationStyle == LockAnimationStyle.CRT_OFF -> (1f - (p * 0.92f).coerceAtMost(0.92f))
        animationStyle == LockAnimationStyle.RIPPLE_COLLAPSE -> 1f - p * 0.15f
        else -> 1f
    }
    val alphaVal = if (reducedMotion) p else 1f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f * p))
            .clickable(onClick = onDismiss)
    ) {
        WallpaperBackground(
            meshPreset = meshPreset,
            wallpaperUri = wallpaperUri,
            blurRadius = if (animationStyle == LockAnimationStyle.GLASS_BLUR_FADE) blurRadius + (1f - p) * 14f else blurRadius,
            isDark = true,
            modifier = Modifier.graphicsLayer {
                scaleY = if (p < 0.7f && animationStyle == LockAnimationStyle.CRT_OFF && !reducedMotion) 0.12f + p else 1f
                translationY = if (animationStyle == LockAnimationStyle.SHUTTER_SLIDE && !reducedMotion) -(1f - p) * 420f else 0f
                alpha = alphaVal
            }
        )

        // CRT horizontal glow flash bar during transition
        if (animationStyle == LockAnimationStyle.CRT_OFF && !reducedMotion && p < 0.45f) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height((12f * (1f - p)).dp)
                    .background(accentColor.copy(alpha = 0.9f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            ClockWidget(
                style = clockStyle,
                language = language,
                accentColor = accentColor
            )

            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.22f),
                modifier = Modifier.border(1.dp, accentColor, CircleShape)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = accentColor)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(R.string.tap_to_lock)} • ${animationStyle.id.uppercase()}",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
