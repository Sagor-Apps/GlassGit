package com.example.ui.components.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens

enum class GlassButtonStyle {
  PRIMARY,
  SECONDARY,
  DANGER,
  GHOST,
}

@Composable
fun GlassButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  style: GlassButtonStyle = GlassButtonStyle.PRIMARY,
  contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (enabled && isPressed) 0.96f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.7f),
      label = "glass_btn_scale",
    )

  val shape = RoundedCornerShape(999.dp)
  val bgBrush =
    when (style) {
      GlassButtonStyle.PRIMARY ->
        Brush.horizontalGradient(
          listOf(
            tokens.accent.primary.copy(alpha = if (enabled) 0.92f else 0.35f),
            tokens.accent.secondary.copy(alpha = if (enabled) 0.88f else 0.30f),
          )
        )
      GlassButtonStyle.DANGER ->
        Brush.horizontalGradient(
          listOf(
            GitHubColors.ClosedRed.copy(alpha = if (enabled) 0.88f else 0.35f),
            Color(0xFFDC2626).copy(alpha = if (enabled) 0.88f else 0.30f),
          )
        )
      GlassButtonStyle.SECONDARY ->
        Brush.linearGradient(listOf(tokens.surfaceElevatedTint, tokens.surfaceTint))
      GlassButtonStyle.GHOST ->
        Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
    }

  val contentColor =
    when (style) {
      GlassButtonStyle.PRIMARY -> Color(0xFF041222)
      GlassButtonStyle.DANGER -> Color.White
      GlassButtonStyle.SECONDARY, GlassButtonStyle.GHOST -> tokens.textPrimary
    }.copy(alpha = if (enabled) 1f else 0.45f)

  val border =
    when (style) {
      GlassButtonStyle.GHOST -> BorderStroke(1.dp, tokens.borderHighlightBottomRight)
      else -> BorderStroke(1.dp, tokens.borderHighlightTopLeft)
    }

  Box(
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(shape)
        .background(bgBrush)
        .border(border, shape)
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = ripple(),
          role = Role.Button,
          onClick = onClick,
        )
        .padding(contentPadding),
    contentAlignment = Alignment.Center,
  ) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
      )
    }
  }
}

@Composable
fun GlassIconButton(
  onClick: () -> Unit,
  icon: ImageVector,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  tint: Color? = null,
) {
  val tokens = LocalGlassTokens.current
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(44.dp)
        .clip(CircleShape)
        .background(tokens.surfaceTint)
        .border(1.dp, tokens.borderHighlightTopLeft.copy(alpha = 0.55f), CircleShape)
        .clickable(
          enabled = enabled,
          role = Role.Button,
          onClick = onClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = (tint ?: tokens.textPrimary).copy(alpha = if (enabled) 1f else 0.4f),
      modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
fun GlassChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
  accentColor: Color? = null,
) {
  val tokens = LocalGlassTokens.current
  val activeColor = accentColor ?: tokens.accent.primary
  val bg =
    if (selected) activeColor.copy(alpha = if (tokens.isDark) 0.28f else 0.22f)
    else tokens.surfaceTint
  val borderColor =
    if (selected) activeColor.copy(alpha = 0.78f) else tokens.borderHighlightBottomRight
  val textColor = if (selected) (if (tokens.isDark) Color.White else Color(0xFF0B132B)) else tokens.textSecondary

  Row(
    modifier =
      modifier
        .defaultMinSize(minHeight = 36.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(bg)
        .border(1.dp, borderColor, RoundedCornerShape(999.dp))
        .clickable(role = Role.Tab, onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (leadingIcon != null) {
      Icon(
        imageVector = leadingIcon,
        contentDescription = null,
        tint = textColor,
        modifier = Modifier.size(16.dp),
      )
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      color = textColor,
    )
  }
}
