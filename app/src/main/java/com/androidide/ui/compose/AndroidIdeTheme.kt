package com.androidide.ui.compose

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.androidide.core.UiTheme

val IdeDarkBackground = Color(0xFF121212)
val IdeDarkSurface = Color(0xFF1E1E1E)
val IdeDarkSurfaceAlt = Color(0xFF252526)
val IdeDarkAccent = Color(0xFF4EC9B0)

val IdeLightPrimary = Color(0xFF1565C0)
val IdeLightAccent = Color(0xFF00796B)
val IdeLightBackground = Color(0xFFFAFBFC)
val IdeLightSurface = Color(0xFFFFFFFF)
val IdeLightSurfaceAlt = Color(0xFFF0F3F7)

private val DarkColors = darkColorScheme(
    primary = IdeDarkAccent,
    onPrimary = IdeDarkBackground,
    secondary = IdeDarkAccent,
    onSecondary = IdeDarkBackground,
    tertiary = Color(0xFF9CDCFE),
    onTertiary = IdeDarkBackground,
    background = IdeDarkBackground,
    onBackground = Color(0xFFECEFF1),
    surface = IdeDarkSurface,
    onSurface = Color(0xFFECEFF1),
    surfaceVariant = IdeDarkSurfaceAlt,
    onSurfaceVariant = Color(0xFFB0BEC5),
    outline = Color(0xFF3A4148),
    error = Color(0xFFF14C4C),
    onError = Color(0xFFFFFFFF)
)

private val LightColors = lightColorScheme(
    primary = IdeLightPrimary,
    onPrimary = Color(0xFFFFFFFF),
    secondary = IdeLightAccent,
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF00695C),
    onTertiary = Color(0xFFFFFFFF),
    background = IdeLightBackground,
    onBackground = Color(0xFF1C2430),
    surface = IdeLightSurface,
    onSurface = Color(0xFF1C2430),
    surfaceVariant = IdeLightSurfaceAlt,
    onSurfaceVariant = Color(0xFF4E5B6B),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF)
)

private val IdeTypography = Typography()

@Composable
fun AndroidIdeTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val darkTheme = UiTheme.isDark(context)
    DisposableEffect(darkTheme) {
        (context as? android.app.Activity)?.let(UiTheme::applySystemBars)
        onDispose { }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = IdeTypography,
        content = content
    )
}
