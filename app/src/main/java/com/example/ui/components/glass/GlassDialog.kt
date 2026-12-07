package com.example.ui.components.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens

@Composable
fun GlassDialog(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  title: String? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalGlassTokens.current
  Dialog(
    onDismissRequest = onDismissRequest,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    GlassSurface(
      modifier = modifier.fillMaxWidth(0.92f).widthIn(max = 520.dp),
      shape = RoundedCornerShape(28.dp),
      elevated = true,
      enableBlur = true,
      tintOverride = tokens.chromeTint,
      shadowElevation = 18.dp,
    ) {
      Column(modifier = Modifier.padding(22.dp)) {
        if (!title.isNullOrBlank()) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
            modifier = Modifier.padding(bottom = 14.dp),
          )
        }
        content()
      }
    }
  }
}

@Composable
fun GlassConfirmDialog(
  title: String,
  message: String,
  confirmLabel: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  destructive: Boolean = false,
) {
  val tokens = LocalGlassTokens.current
  GlassDialog(onDismissRequest = onDismiss, title = title) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = tokens.textSecondary,
    )
    Spacer(modifier = Modifier.height(20.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
    ) {
      GlassButton(onClick = onDismiss, style = GlassButtonStyle.SECONDARY) {
        Text("Cancel")
      }
      GlassButton(
        onClick = onConfirm,
        style = if (destructive) GlassButtonStyle.DANGER else GlassButtonStyle.PRIMARY,
      ) {
        Text(confirmLabel)
      }
    }
  }
}

@Composable
fun GlassShimmerBox(
  modifier: Modifier = Modifier,
  height: Dp = 84.dp,
) {
  val tokens = LocalGlassTokens.current
  val transition = rememberInfiniteTransition(label = "glass_shimmer")
  val shift by
    transition.animateFloat(
      initialValue = -300f,
      targetValue = 900f,
      animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
      label = "shimmer_shift",
    )
  val brush =
    Brush.linearGradient(
      colors =
        listOf(
          tokens.surfaceTint,
          tokens.surfaceElevatedTint,
          tokens.surfaceTint,
        ),
      start = Offset(shift, 0f),
      end = Offset(shift + 300f, 180f),
    )
  Box(
    modifier =
      modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(22.dp)).background(brush)
  )
}

@Composable
fun GlassEmptyState(
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  icon: ImageVector = Icons.Outlined.Inbox,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  val tokens = LocalGlassTokens.current
  GlassCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tokens.accent.primary,
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = tokens.textPrimary,
        textAlign = TextAlign.Center,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = tokens.textSecondary,
        textAlign = TextAlign.Center,
      )
      if (!actionLabel.isNullOrBlank() && onAction != null) {
        Spacer(modifier = Modifier.height(4.dp))
        GlassButton(onClick = onAction) { Text(actionLabel) }
      }
    }
  }
}

@Composable
fun GlassErrorState(
  message: String,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  GlassCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.CloudOff,
        contentDescription = null,
        tint = GitHubColors.ClosedRed,
        modifier = Modifier.size(40.dp),
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = tokens.textPrimary,
        textAlign = TextAlign.Center,
      )
      GlassButton(onClick = onRetry, style = GlassButtonStyle.SECONDARY) {
        Text("Retry")
      }
    }
  }
}
