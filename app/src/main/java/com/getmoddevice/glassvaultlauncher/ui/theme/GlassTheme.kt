package com.getmoddevice.glassvaultlauncher.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.getmoddevice.glassvaultlauncher.domain.model.AppLanguage
import com.getmoddevice.glassvaultlauncher.domain.model.ControlCenterTheme
import com.getmoddevice.glassvaultlauncher.domain.model.ThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun resolveAccentColor(theme: ControlCenterTheme, customHex: Long): Color =
    if (theme == ControlCenterTheme.CUSTOM_ACCENT) Color(customHex) else Color(theme.accentHex)

internal fun accessibleContentColor(background: Color): Color =
    if (background.luminance() > 0.179f) Color(0xFF0F172A) else Color(0xFFF8FAFC)

internal fun accessibleOnAccent(accentColor: Color): Color = accessibleContentColor(accentColor)

@Composable
fun GlassVaultTheme(themeMode: ThemeMode, accentColor: Color, content: @Composable () -> Unit) {
    val isDark = when (themeMode) {
        ThemeMode.DARK_GLASS -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val onAccent = accessibleOnAccent(accentColor)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accentColor,
            secondary = accentColor.copy(alpha = 0.8f),
            tertiary = accentColor.copy(alpha = 0.7f),
            background = Color(0xFF060A14),
            surface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFF1E293B),
            onPrimary = onAccent,
            onSecondary = onAccent,
            onBackground = Color(0xFFF8FAFC),
            onSurface = Color(0xFFF8FAFC),
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color(0xFF94A3B8),
            error = Color(0xFFFB7185)
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            secondary = accentColor.copy(alpha = 0.85f),
            background = Color(0xFFF1F5F9),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE2E8F0),
            onPrimary = onAccent,
            onSecondary = onAccent,
            onBackground = Color(0xFF0F172A),
            onSurface = Color(0xFF0F172A),
            onSurfaceVariant = Color(0xFF334155),
            outline = Color(0xFF64748B),
            error = Color(0xFFBE123C)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentBorder: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
    containerColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, accentBorder),
        tonalElevation = 0.dp,
        shadowElevation = 6.dp,
        content = content
    )
}

object LocaleTimeFormatter {
    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBanglaDigits(input: String): String = buildString(input.length) {
        input.forEach { ch ->
            if (ch in '0'..'9') append(bnDigits[ch - '0']) else append(ch)
        }
    }

    fun formatClock(nowMs: Long, language: AppLanguage): Pair<String, String> {
        val locale = when (language) {
            AppLanguage.BANGLA -> Locale("bn", "BD")
            AppLanguage.ENGLISH -> Locale.ENGLISH
            AppLanguage.SYSTEM -> Locale.getDefault()
        }
        val timeFmt = SimpleDateFormat("HH:mm", locale)
        val dateFmt = SimpleDateFormat("EEEE, d MMM yyyy", locale)
        val timeStr = timeFmt.format(Date(nowMs))
        val dateStr = dateFmt.format(Date(nowMs))
        return if (language == AppLanguage.BANGLA) {
            toBanglaDigits(timeStr) to toBanglaDigits(dateStr)
        } else {
            timeStr to dateStr
        }
    }
}
