package com.uplock.alarm.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val Ink = Color(0xFF101B2D)
val Night = Color(0xFF14213D)
val DeepNight = Color(0xFF0E1930)
val Panel = Color(0xFF1A2948)
val Mist = Color(0xFFF4F7FB)
val Dawn = Color(0xFFFFB45A)
val Wake = Color(0xFFFF704D)
val Sky = Color(0xFF78C6E3)
val Cloud = Color(0xFFE6EBF2)
val Muted = Color(0xFF657185)
val Success = Color(0xFF2D8A68)

private val UpLockColors: ColorScheme = lightColorScheme(
    primary = Night,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6FF),
    onPrimaryContainer = Ink,
    secondary = Wake,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE2D9),
    onSecondaryContainer = Ink,
    tertiary = Sky,
    background = Mist,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Cloud,
    onSurfaceVariant = Muted,
    outline = Color(0xFFB7C0CD),
    error = Color(0xFFB3261E)
)

private val UpLockTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Light,
        fontSize = 64.sp,
        letterSpacing = (-3).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 44.sp,
        letterSpacing = (-2).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 1.sp
    )
)

private val UpLockShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun UpLockTheme(darkAlarmScreen: Boolean = false, content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = if (darkAlarmScreen) DeepNight.toArgb() else Mist.toArgb()
            window.navigationBarColor = if (darkAlarmScreen) DeepNight.toArgb() else Mist.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkAlarmScreen
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkAlarmScreen
        }
    }
    MaterialTheme(
        colorScheme = UpLockColors,
        typography = UpLockTypography,
        shapes = UpLockShapes,
        content = content
    )
}
