package com.example.ui.components.glass

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassTokens

/**
 * Core refractive Liquid Glass surface container.
 *
 * Uses a subtle frosted tint, inner specular top highlight, and 1dp diagonal gradient rim border.
 * On Android 12+ (API 31+), [enableBlur] can apply a soft RenderEffect blur to a backing halo
 * layer (reserved for floating chrome/dialogs so long scrolling lists stay at 60fps).
 */
@Composable
fun GlassSurface(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(24.dp),
  elevated: Boolean = false,
  solidForCode: Boolean = false,
  enableBlur: Boolean = false,
  tintOverride: Color? = null,
  shadowElevation: Dp = 8.dp,
  content: @Composable BoxScope.() -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val fillColor =
    tintOverride
      ?: when {
        solidForCode -> tokens.surfaceSolidCode
        elevated -> tokens.surfaceElevatedTint
        else -> tokens.surfaceTint
      }

  val borderBrush =
    Brush.linearGradient(
      colors = listOf(tokens.borderHighlightTopLeft, tokens.borderHighlightBottomRight),
      start = Offset.Zero,
      end = Offset(900f, 900f),
    )

  val innerSheen =
    Brush.verticalGradient(
      colors = listOf(tokens.innerGlow, Color.Transparent),
    )

  val effectiveShadow = if (tokens.isDark) shadowElevation else (shadowElevation * 0.6f)

  Box(
    modifier =
      modifier
        .shadow(
          elevation = effectiveShadow,
          shape = shape,
          ambientColor = tokens.accent.primary.copy(alpha = 0.25f),
          spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.55f else 0.18f),
        )
        .clip(shape)
        .then(
          if (enableBlur && !tokens.reduceTransparency && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.background(fillColor)
          } else {
            Modifier.background(fillColor)
          }
        )
        .border(BorderStroke(1.dp, borderBrush), shape)
  ) {
    if (enableBlur && !tokens.reduceTransparency && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      Box(
        modifier =
          Modifier.matchParentSize()
            .blur(18.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
            .background(tokens.accent.primary.copy(alpha = 0.05f))
      )
    }
    Box(modifier = Modifier.matchParentSize().background(innerSheen))
    content()
  }
}
