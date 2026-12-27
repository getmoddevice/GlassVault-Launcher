package com.getmoddevice.glassvaultlauncher.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.getmoddevice.glassvaultlauncher.R
import com.getmoddevice.glassvaultlauncher.domain.model.AppLanguage
import com.getmoddevice.glassvaultlauncher.domain.model.ClockStyle
import com.getmoddevice.glassvaultlauncher.domain.model.LockAnimationStyle

@Composable
internal fun LockAnimationContent(
    clockStyle: ClockStyle,
    language: AppLanguage,
    accentColor: Color,
    animationStyle: LockAnimationStyle
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ClockWidget(style = clockStyle, language = language, accentColor = accentColor)
        LockHint(accentColor, animationStyle)
    }
}

@Composable
private fun LockHint(accentColor: Color, animationStyle: LockAnimationStyle) {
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
                text = "${stringResource(R.string.lock_anim_preview_title)} • ${animationStyle.id.uppercase()}",
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
