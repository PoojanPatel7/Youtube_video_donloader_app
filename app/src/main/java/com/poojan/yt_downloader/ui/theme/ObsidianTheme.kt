package com.poojan.yt_downloader.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val ObsidianColorScheme = darkColorScheme(
    primary = AppleBlue,
    onPrimary = PureWhite,
    primaryContainer = AppleBlueDim,
    onPrimaryContainer = AppleBlueHi,

    secondary = SystemIndigo,
    onSecondary = PureWhite,
    secondaryContainer = SystemIndigo.copy(alpha = 0.2f),
    onSecondaryContainer = PureWhite,

    tertiary = CyanLight,
    onTertiary = ObsidianBlack,

    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorDim,
    onErrorContainer = ErrorRed,

    background = ObsidianBlack,
    onBackground = TextPrimary,

    surface = MetalSlate,
    onSurface = TextPrimary,
    surfaceVariant = Surface,
    onSurfaceVariant = TextSecondary,

    outline = BorderSubtle,
    outlineVariant = BorderHighlight,

    inverseSurface = PureWhite,
    inverseOnSurface = ObsidianBlack,
    inversePrimary = AppleBlue,

    surfaceTint = AppleBlue,
)

@Composable
fun ObsidianTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = ObsidianBlack.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = ObsidianBlack.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = ObsidianColorScheme,
        typography = AppTypography,
        content = content,
    )
}
