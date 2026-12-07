package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class GlassTokens(
  val isDark: Boolean,
  val isAmoled: Boolean,
  val reduceTransparency: Boolean,
  val accent: AccentPreset,
  val codeFontSizeSp: Int,
  val backgroundBase: Color,
  val surfaceTint: Color,
  val surfaceElevatedTint: Color,
  val surfaceSolidCode: Color,
  val chromeTint: Color,
  val borderHighlightTopLeft: Color,
  val borderHighlightBottomRight: Color,
  val innerGlow: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
)

val LocalGlassTokens =
  staticCompositionLocalOf {
    GlassTokens(
      isDark = true,
      isAmoled = false,
      reduceTransparency = false,
      accent = AccentPreset.OCEAN_CYAN,
      codeFontSizeSp = 13,
      backgroundBase = Color(0xFF070C1B),
      surfaceTint = Color(0x1FFFFFFF),
      surfaceElevatedTint = Color(0x2EFFFFFF),
      surfaceSolidCode = Color(0xEB0D1326),
      chromeTint = Color(0x380F172A),
      borderHighlightTopLeft = Color(0x66FFFFFF),
      borderHighlightBottomRight = Color(0x14FFFFFF),
      innerGlow = Color(0x1AFFFFFF),
      textPrimary = Color(0xFFF8FAFC),
      textSecondary = Color(0xFFCBD5E1),
      textMuted = Color(0xFF94A3B8),
    )
  }

private val GlassShapes =
  Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun GlassGitTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  amoledBlack: Boolean = false,
  accentPreset: AccentPreset = AccentPreset.OCEAN_CYAN,
  reduceTransparency: Boolean = false,
  codeFontSizeSp: Int = 13,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark =
    when (themeMode) {
      ThemeMode.SYSTEM -> systemDark
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
    }

  val backgroundBase =
    when {
      isDark && amoledBlack -> Color(0xFF000000)
      isDark -> Color(0xFF070B19)
      else -> Color(0xFFEFF4FF)
    }

  val glassTokens =
    if (isDark) {
      val baseAlpha = if (reduceTransparency) 0.88f else 0.14f
      val elevatedAlpha = if (reduceTransparency) 0.94f else 0.22f
      val chromeAlpha = if (reduceTransparency) 0.95f else 0.62f
      val cardColorBase = if (amoledBlack) Color(0xFF101420) else Color(0xFF1E293B)
      val fillSurface =
        if (reduceTransparency) cardColorBase.copy(alpha = baseAlpha)
        else Color.White.copy(alpha = baseAlpha)
      val fillElevated =
        if (reduceTransparency) cardColorBase.copy(alpha = elevatedAlpha)
        else Color.White.copy(alpha = elevatedAlpha)
      GlassTokens(
        isDark = true,
        isAmoled = amoledBlack,
        reduceTransparency = reduceTransparency,
        accent = accentPreset,
        codeFontSizeSp = codeFontSizeSp,
        backgroundBase = backgroundBase,
        surfaceTint = fillSurface,
        surfaceElevatedTint = fillElevated,
        surfaceSolidCode = if (amoledBlack) Color(0xF507090F) else Color(0xF00B1120),
        chromeTint = (if (amoledBlack) Color(0xFF06080F) else Color(0xFF0D1528)).copy(alpha = chromeAlpha),
        borderHighlightTopLeft = Color.White.copy(alpha = if (reduceTransparency) 0.20f else 0.36f),
        borderHighlightBottomRight = Color.White.copy(alpha = 0.08f),
        innerGlow = Color.White.copy(alpha = if (reduceTransparency) 0.04f else 0.12f),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF94A3B8),
      )
    } else {
      val baseAlpha = if (reduceTransparency) 0.92f else 0.56f
      val elevatedAlpha = if (reduceTransparency) 0.96f else 0.72f
      val chromeAlpha = if (reduceTransparency) 0.96f else 0.78f
      GlassTokens(
        isDark = false,
        isAmoled = false,
        reduceTransparency = reduceTransparency,
        accent = accentPreset,
        codeFontSizeSp = codeFontSizeSp,
        backgroundBase = backgroundBase,
        surfaceTint = Color.White.copy(alpha = baseAlpha),
        surfaceElevatedTint = Color.White.copy(alpha = elevatedAlpha),
        surfaceSolidCode = Color(0xF7F8FAFC),
        chromeTint = Color(0xFFF8FAFC).copy(alpha = chromeAlpha),
        borderHighlightTopLeft = Color.White.copy(alpha = 0.90f),
        borderHighlightBottomRight = Color(0xFF94A3B8).copy(alpha = 0.22f),
        innerGlow = Color.White.copy(alpha = 0.35f),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF334155),
        textMuted = Color(0xFF64748B),
      )
    }

  val colorScheme =
    if (isDark) {
      darkColorScheme(
        primary = accentPreset.primary,
        onPrimary = Color(0xFF04101D),
        primaryContainer = accentPreset.primary.copy(alpha = 0.22f),
        onPrimaryContainer = Color(0xFFF8FAFC),
        secondary = accentPreset.secondary,
        onSecondary = Color(0xFF090D1C),
        secondaryContainer = accentPreset.secondary.copy(alpha = 0.22f),
        onSecondaryContainer = Color(0xFFF8FAFC),
        tertiary = accentPreset.tertiary,
        background = backgroundBase,
        onBackground = glassTokens.textPrimary,
        surface = if (amoledBlack) Color(0xFF080A10) else Color(0xFF0F172A),
        onSurface = glassTokens.textPrimary,
        surfaceVariant = Color(0xFF1E293B),
        onSurfaceVariant = glassTokens.textSecondary,
        outline = Color.White.copy(alpha = 0.22f),
        outlineVariant = Color.White.copy(alpha = 0.12f),
        error = GitHubColors.ClosedRed,
        onError = Color.White,
      )
    } else {
      lightColorScheme(
        primary = accentPreset.blobA,
        onPrimary = Color.White,
        primaryContainer = accentPreset.primary.copy(alpha = 0.20f),
        onPrimaryContainer = Color(0xFF0F172A),
        secondary = accentPreset.blobB,
        onSecondary = Color.White,
        secondaryContainer = accentPreset.secondary.copy(alpha = 0.18f),
        onSecondaryContainer = Color(0xFF0F172A),
        tertiary = accentPreset.blobC,
        background = backgroundBase,
        onBackground = glassTokens.textPrimary,
        surface = Color(0xFFF8FAFC),
        onSurface = glassTokens.textPrimary,
        surfaceVariant = Color(0xFFE2E8F0),
        onSurfaceVariant = glassTokens.textSecondary,
        outline = Color(0xFF64748B).copy(alpha = 0.35f),
        outlineVariant = Color(0xFF94A3B8).copy(alpha = 0.22f),
        error = Color(0xFFDC2626),
        onError = Color.White,
      )
    }

  CompositionLocalProvider(LocalGlassTokens provides glassTokens) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = GlassTypography,
      shapes = GlassShapes,
      content = content,
    )
  }
}
