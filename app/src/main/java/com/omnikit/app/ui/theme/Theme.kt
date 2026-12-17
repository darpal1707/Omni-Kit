package com.omnikit.app.ui.theme

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class ElasticMotionMode(
    val label: String,
    val dampingRatio: Float,
    val stiffness: Float
) {
    EXPRESSIVE("Elastic Expressive", Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
    BALANCED("Balanced Spring", Spring.DampingRatioLowBouncy, Spring.StiffnessMedium),
    REDUCED("Calm / Reduced", Spring.DampingRatioNoBouncy, Spring.StiffnessHigh);

    fun <T> spatialSpring(): SpringSpec<T> = spring(
        dampingRatio = dampingRatio,
        stiffness = stiffness
    )

    fun <T> fastSpring(): SpringSpec<T> = spring(
        dampingRatio = if (this == REDUCED) Spring.DampingRatioNoBouncy else dampingRatio,
        stiffness = Spring.StiffnessMedium
    )
}

val LocalElasticMotion = staticCompositionLocalOf { ElasticMotionMode.EXPRESSIVE }

private val OmniLightColorScheme = lightColorScheme(
    primary = OmniPrimaryLight,
    onPrimary = OmniOnPrimaryLight,
    primaryContainer = OmniPrimaryContainerLight,
    onPrimaryContainer = OmniOnPrimaryContainerLight,
    secondary = OmniSecondaryLight,
    onSecondary = OmniOnSecondaryLight,
    secondaryContainer = OmniSecondaryContainerLight,
    onSecondaryContainer = OmniOnSecondaryContainerLight,
    tertiary = OmniTertiaryLight,
    onTertiary = OmniOnTertiaryLight,
    tertiaryContainer = OmniTertiaryContainerLight,
    onTertiaryContainer = OmniOnTertiaryContainerLight,
    background = OmniBackgroundLight,
    surface = OmniSurfaceLight,
    surfaceContainerLowest = OmniSurfaceContainerLowestLight,
    surfaceContainerLow = OmniSurfaceContainerLowLight,
    surfaceContainer = OmniSurfaceContainerLight,
    surfaceContainerHigh = OmniSurfaceContainerHighLight,
    surfaceContainerHighest = OmniSurfaceContainerHighestLight,
    onSurface = OmniOnSurfaceLight,
    onSurfaceVariant = OmniOnSurfaceVariantLight,
    outline = OmniOutlineLight,
    outlineVariant = OmniOutlineVariantLight
)

private val OmniDarkColorScheme = darkColorScheme(
    primary = OmniPrimaryDark,
    onPrimary = OmniOnPrimaryDark,
    primaryContainer = OmniPrimaryContainerDark,
    onPrimaryContainer = OmniOnPrimaryContainerDark,
    secondary = OmniSecondaryDark,
    onSecondary = OmniOnSecondaryDark,
    secondaryContainer = OmniSecondaryContainerDark,
    onSecondaryContainer = OmniOnSecondaryContainerDark,
    tertiary = OmniTertiaryDark,
    onTertiary = OmniOnTertiaryDark,
    tertiaryContainer = OmniTertiaryContainerDark,
    onTertiaryContainer = OmniOnTertiaryContainerDark,
    background = OmniBackgroundDark,
    surface = OmniSurfaceDark,
    surfaceContainerLowest = OmniSurfaceContainerLowestDark,
    surfaceContainerLow = OmniSurfaceContainerLowDark,
    surfaceContainer = OmniSurfaceContainerDark,
    surfaceContainerHigh = OmniSurfaceContainerHighDark,
    surfaceContainerHighest = OmniSurfaceContainerHighestDark,
    onSurface = OmniOnSurfaceDark,
    onSurfaceVariant = OmniOnSurfaceVariantDark,
    outline = OmniOutlineDark,
    outlineVariant = OmniOutlineVariantDark
)

val OmniShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OmniKitTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    motionMode: ElasticMotionMode = ElasticMotionMode.EXPRESSIVE,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> OmniDarkColorScheme
        else -> OmniLightColorScheme
    }

    val motionScheme = when (motionMode) {
        ElasticMotionMode.REDUCED -> MotionScheme.standard()
        else -> MotionScheme.expressive()
    }

    CompositionLocalProvider(LocalElasticMotion provides motionMode) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = OmniKitTypography,
            shapes = OmniShapes,
            motionScheme = motionScheme,
            content = content
        )
    }
}
