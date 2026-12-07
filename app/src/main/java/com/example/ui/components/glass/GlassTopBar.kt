package com.example.ui.components.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.RateLimitState
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens

@Composable
fun GlassTopBar(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  onBackClick: (() -> Unit)? = null,
  rateLimit: RateLimitState? = null,
  actions: @Composable RowScope.() -> Unit = {},
) {
  val tokens = LocalGlassTokens.current
  Column(
    modifier = modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
  ) {
    GlassSurface(
      shape = RoundedCornerShape(24.dp),
      elevated = true,
      enableBlur = true,
      tintOverride = tokens.chromeTint,
      shadowElevation = 10.dp,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (onBackClick != null) {
          GlassIconButton(
            onClick = onBackClick,
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = tokens.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (rateLimit != null && rateLimit.isLow) {
          Text(
            text = "${rateLimit.remaining}/${rateLimit.limit}",
            style = MaterialTheme.typography.labelSmall,
            color = if (rateLimit.remaining <= 20) GitHubColors.ClosedRed else GitHubColors.PendingAmber,
            modifier =
              Modifier.clip(RoundedCornerShape(999.dp))
                .background(GitHubColors.PendingAmber.copy(alpha = 0.16f))
                .border(1.dp, GitHubColors.PendingAmber.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          content = actions,
        )
      }
    }
  }
}
