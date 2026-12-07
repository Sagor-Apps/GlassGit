package com.example.ui.components.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.abs

data class GlassNavDestination(
  val routeKey: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val badgeCount: Int = 0,
)

@Composable
fun GlassBottomBar(
  destinations: List<GlassNavDestination>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val safeIndex = selectedIndex.coerceIn(0, (destinations.size - 1).coerceAtLeast(0))
  var previousIndex by remember { mutableIntStateOf(safeIndex) }
  val movingForward = safeIndex >= previousIndex
  LaunchedEffect(safeIndex) { previousIndex = safeIndex }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    GlassSurface(
      modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).height(68.dp),
      shape = RoundedCornerShape(34.dp),
      elevated = true,
      enableBlur = true,
      tintOverride = tokens.chromeTint,
      shadowElevation = 14.dp,
    ) {
      BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 6.dp),
      ) {
        val count = destinations.size.coerceAtLeast(1)
        val slotWidth = maxWidth / count
        val targetStart = slotWidth * safeIndex
        val targetEnd = targetStart + slotWidth

        val fastSpec = spring<androidx.compose.ui.unit.Dp>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
        val trailingSpec = spring<androidx.compose.ui.unit.Dp>(dampingRatio = 0.76f, stiffness = Spring.StiffnessLow)

        val animatedStart by
          animateDpAsState(
            targetValue = targetStart,
            animationSpec = if (movingForward) trailingSpec else fastSpec,
            label = "liquid_droplet_start",
          )
        val animatedEnd by
          animateDpAsState(
            targetValue = targetEnd,
            animationSpec = if (movingForward) fastSpec else trailingSpec,
            label = "liquid_droplet_end",
          )
        val dropletLeft = minOf(animatedStart, animatedEnd)
        val dropletWidth = abs((animatedEnd - animatedStart).value).dp.coerceAtLeast(slotWidth * 0.85f)

        // Liquid droplet sliding indicator with organic stretch
        Box(
          modifier =
            Modifier.offset(x = dropletLeft)
              .width(dropletWidth)
              .fillMaxHeight()
              .padding(horizontal = 2.dp)
              .clip(RoundedCornerShape(28.dp))
              .background(
                Brush.verticalGradient(
                  listOf(
                    tokens.accent.primary.copy(alpha = if (tokens.isDark) 0.34f else 0.28f),
                    tokens.accent.secondary.copy(alpha = if (tokens.isDark) 0.20f else 0.16f),
                  )
                )
              )
              .border(
                width = 1.dp,
                color = tokens.accent.primary.copy(alpha = 0.55f),
                shape = RoundedCornerShape(28.dp),
              ),
        )

        Row(
          modifier = Modifier.fillMaxSize(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          destinations.forEachIndexed { index, dest ->
            val selected = index == safeIndex
            val itemColor by
              animateColorAsState(
                targetValue =
                  if (selected) {
                    if (tokens.isDark) Color.White else Color(0xFF091430)
                  } else {
                    tokens.textMuted
                  },
                label = "nav_item_color",
              )
            val iconScale by
              animateFloatAsState(
                targetValue = if (selected) 1.12f else 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                label = "nav_icon_scale",
              )
            Column(
              modifier =
                Modifier.weight(1f)
                  .fillMaxHeight()
                  .clip(RoundedCornerShape(26.dp))
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Tab,
                    onClick = { onSelect(index) },
                  ),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Box(
                contentAlignment = Alignment.TopEnd,
                modifier = Modifier.graphicsLayer {
                  scaleX = iconScale
                  scaleY = iconScale
                },
              ) {
                Icon(
                  imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                  contentDescription = dest.label,
                  tint = itemColor,
                  modifier = Modifier.size(22.dp),
                )
                if (dest.badgeCount > 0) {
                  Box(
                    modifier =
                      Modifier.offset(x = 6.dp, y = (-3).dp)
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(tokens.accent.primary)
                  )
                }
              }
              Text(
                text = dest.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = itemColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}
