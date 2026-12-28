package com.homebar.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.compositeOver

/** The app's own colors in light and dark, never the wallpaper's. */
@Composable
fun HomeBarTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
  CompositionLocalProvider(
    LocalNeutralColors provides if (darkTheme) DarkNeutral else LightNeutral,
    LocalIngredientColors provides if (darkTheme) DarkIngredientColors else LightIngredientColors,
  ) {
    MaterialTheme(colorScheme = if (darkTheme) DarkAppColors else LightAppColors, content = content)
  }
}

internal val LightAppColors = appColorScheme(LightNeutral, LightWarning)
internal val DarkAppColors = appColorScheme(DarkNeutral, DarkWarning)

/**
 * Every Material role, because an unset one is Material's purple. The constructor has no defaults, so
 * a role that Material adds stops the build here.
 */
private fun appColorScheme(neutral: NeutralColors, warning: WarningColors): ColorScheme = with(neutral) {
  val grey = placeholder.compositeOver(page)
  // The "fixed" roles are the same in light and dark.
  val fixed = LightNeutral.placeholder.compositeOver(LightNeutral.page)
  ColorScheme(
    primary = ink,
    onPrimary = onInk,
    primaryContainer = grey,
    onPrimaryContainer = ink,
    inversePrimary = onInk,
    secondary = ink,
    onSecondary = onInk,
    secondaryContainer = grey,
    onSecondaryContainer = ink,
    tertiary = ink,
    onTertiary = onInk,
    tertiaryContainer = grey,
    onTertiaryContainer = ink,
    background = page,
    onBackground = ink,
    surface = page,
    onSurface = ink,
    // Not `panel`: Material matches a container to its content color by value, and this role comes
    // before the surface containers, so cards and the navigation bar would get quiet ink.
    surfaceVariant = grey,
    onSurfaceVariant = quietInk,
    // Raised surfaces are tinted with this over `surface`, so the same color tints nothing.
    surfaceTint = page,
    inverseSurface = ink,
    inverseOnSurface = page,
    error = warning.mark,
    onError = onInk,
    errorContainer = warning.fill,
    onErrorContainer = warning.text,
    outline = ring,
    outlineVariant = grey,
    scrim = LightNeutral.ink,
    surfaceBright = panel,
    surfaceDim = panel,
    surfaceContainer = panel,
    surfaceContainerHigh = panel,
    surfaceContainerHighest = panel,
    surfaceContainerLow = panel,
    surfaceContainerLowest = panel,
    primaryFixed = fixed,
    primaryFixedDim = fixed,
    onPrimaryFixed = LightNeutral.ink,
    onPrimaryFixedVariant = LightNeutral.quietInk,
    secondaryFixed = fixed,
    secondaryFixedDim = fixed,
    onSecondaryFixed = LightNeutral.ink,
    onSecondaryFixedVariant = LightNeutral.quietInk,
    tertiaryFixed = fixed,
    tertiaryFixedDim = fixed,
    onTertiaryFixed = LightNeutral.ink,
    onTertiaryFixedVariant = LightNeutral.quietInk,
  )
}
