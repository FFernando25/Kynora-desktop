package com.kynora.desktop.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp

val Silver = Color(0xFFC9CED6)
val SilverDim = Color(0xFF8C939D)
val Ink = Color(0xFF060B11)
val Panel = Color(0xF2141820)
val Glass = Color(0xD910141B)
val Stroke = Color(0x33D7DCE5)

val Metal = Brush.linearGradient(listOf(Color(0xFF4A505A), Color(0xFF1C2028), Color(0xFF33383F)))

@Composable
fun KynoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Silver,
            onPrimary = Ink,
            secondary = SilverDim,
            background = Ink,
            onBackground = Color(0xFFE8EBF0),
            surface = Color(0xFF12161D),
            onSurface = Color(0xFFE8EBF0),
            surfaceVariant = Color(0xFF1B2029),
            onSurfaceVariant = Color(0xFFB7BDC7),
        ),
        content = content,
    )
}

fun Modifier.glass(radius: Dp) = this
    .clip(RoundedCornerShape(radius))
    .background(Glass)
    .border(Dp.Hairline, Stroke, RoundedCornerShape(radius))

/** Ícone metálico dos aplicativos nativos. */
@Composable
fun AppTile(icon: ImageVector, tint: Color, size: Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(Metal).border(Dp.Hairline, Stroke, RoundedCornerShape(size / 4)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.6f)) }
}
