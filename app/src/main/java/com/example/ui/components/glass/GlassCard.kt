package com.example.ui.components.glass

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  shape: Shape = RoundedCornerShape(24.dp),
  elevated: Boolean = false,
  enableBlur: Boolean = false,
  tintOverride: Color? = null,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  shadowElevation: Dp = 6.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (onClick != null && isPressed) 0.975f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.7f),
      label = "glass_card_scale",
    )

  GlassSurface(
    modifier =
      modifier
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .then(
          if (onClick != null) {
            Modifier.clickable(
              interactionSource = interactionSource,
              indication = ripple(),
              onClick = onClick,
            )
          } else {
            Modifier
          }
        ),
    shape = shape,
    elevated = elevated,
    enableBlur = enableBlur,
    tintOverride = tintOverride,
    shadowElevation = shadowElevation,
  ) {
    Column(
      modifier =
        Modifier.animateContentSize(
            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
          )
          .padding(contentPadding),
      content = content,
    )
  }
}
