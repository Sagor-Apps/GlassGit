package com.example.ui.components.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val reduceTransparency = tokens.reduceTransparency

  val bgBase by animateColorAsState(tokens.backgroundBase, tween(500), label = "glass_bg_base")
  val blobAColor by animateColorAsState(tokens.accent.blobA, tween(600), label = "glass_blob_a")
  val blobBColor by animateColorAsState(tokens.accent.blobB, tween(600), label = "glass_blob_b")
  val blobCColor by animateColorAsState(tokens.accent.blobC, tween(600), label = "glass_blob_c")

  val phase =
    if (reduceTransparency) {
      0f
    } else {
      val transition = rememberInfiniteTransition(label = "glass_bg_transition")
      val animated by
        transition.animateFloat(
          initialValue = 0f,
          targetValue = (2f * PI).toFloat(),
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 18000, easing = LinearEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "glass_bg_phase",
        )
      animated
    }

  Box(modifier = modifier.fillMaxSize().background(bgBase)) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      if (w <= 0f || h <= 0f) return@Canvas

      val alphaScale =
        when {
          reduceTransparency -> 0.14f
          tokens.isAmoled -> 0.24f
          tokens.isDark -> 0.36f
          else -> 0.28f
        }

      val centerA =
        Offset(
          x = w * (0.22f + 0.14f * cos(phase)),
          y = h * (0.18f + 0.10f * sin(phase)),
        )
      val centerB =
        Offset(
          x = w * (0.82f + 0.12f * sin(phase * 0.8f)),
          y = h * (0.44f + 0.14f * cos(phase * 0.7f)),
        )
      val centerC =
        Offset(
          x = w * (0.35f + 0.16f * sin(phase + 1.4f)),
          y = h * (0.82f + 0.10f * cos(phase + 0.9f)),
        )

      val radiusA = maxOf(w, h) * 0.58f
      val radiusB = maxOf(w, h) * 0.52f
      val radiusC = maxOf(w, h) * 0.56f

      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(blobAColor.copy(alpha = alphaScale), Color.Transparent),
            center = centerA,
            radius = radiusA,
          ),
        radius = radiusA,
        center = centerA,
      )

      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(blobBColor.copy(alpha = alphaScale * 0.9f), Color.Transparent),
            center = centerB,
            radius = radiusB,
          ),
        radius = radiusB,
        center = centerB,
      )

      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(blobCColor.copy(alpha = alphaScale * 0.85f), Color.Transparent),
            center = centerC,
            radius = radiusC,
          ),
        radius = radiusC,
        center = centerC,
      )
    }
    content()
  }
}
