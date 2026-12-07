package com.example.ui.screens.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.domain.model.GitHubNotification
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassChip
import com.example.ui.components.glass.GlassEmptyState
import com.example.ui.components.glass.GlassErrorState
import com.example.ui.components.glass.GlassIconButton
import com.example.ui.components.glass.GlassShimmerBox
import com.example.ui.components.glass.GlassTopBar
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens
import com.example.util.TimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
  onOpenRepo: (owner: String, repo: String) -> Unit,
  onOpenIssue: (owner: String, repo: String, number: Int) -> Unit,
  onOpenPull: (owner: String, repo: String, number: Int) -> Unit,
  viewModel: NotificationsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val notifications = viewModel.pagedNotifications.collectAsLazyPagingItems()
  val tokens = LocalGlassTokens.current

  fun openLinkedItem(n: GitHubNotification) {
    if (n.unread) viewModel.markRead(n.id)
    val parts = n.repoFullName.split("/")
    if (parts.size != 2) return
    val owner = parts[0]
    val repo = parts[1]
    val num = n.subjectUrl?.substringAfterLast('/')?.toIntOrNull()
    when {
      n.subjectType == "Issue" && num != null -> onOpenIssue(owner, repo, num)
      n.subjectType == "PullRequest" && num != null -> onOpenPull(owner, repo, num)
      else -> onOpenRepo(owner, repo)
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(
      title = "Notifications",
      subtitle = state.filter.label,
      actions = {
        GlassIconButton(
          onClick = viewModel::markAllRead,
          icon = Icons.Filled.DoneAll,
          contentDescription = "Mark all read",
        )
      },
    )

    LazyRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(NotificationFilter.entries) { filter ->
        GlassChip(
          label = filter.label,
          selected = state.filter == filter,
          onClick = { viewModel.setFilter(filter) },
        )
      }
    }

    val isRefreshing = notifications.loadState.refresh is LoadState.Loading && notifications.itemCount > 0
    PullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = { notifications.refresh() },
      modifier = Modifier.fillMaxSize(),
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (!state.actionMessage.isNullOrBlank()) {
          item {
            GlassCard(onClick = viewModel::clearMessage, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
              Text(state.actionMessage!!, style = MaterialTheme.typography.bodySmall, color = tokens.accent.primary)
            }
          }
        }

        when (val refresh = notifications.loadState.refresh) {
          is LoadState.Loading if notifications.itemCount == 0 -> {
            items(5) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 84.dp) }
          }
          is LoadState.Error if notifications.itemCount == 0 -> {
            item {
              GlassErrorState(
                message = refresh.error.localizedMessage ?: "Failed to load notifications.",
                onRetry = { notifications.retry() },
                modifier = Modifier.widthIn(max = 680.dp),
              )
            }
          }
          else -> {
            if (notifications.itemCount == 0) {
              item {
                GlassEmptyState(
                  title = "Inbox zero",
                  subtitle = "You're all caught up on GitHub notifications.",
                  icon = Icons.Outlined.NotificationsOff,
                  modifier = Modifier.widthIn(max = 680.dp),
                )
              }
            } else {
              items(notifications.itemCount, key = { idx -> notifications[idx]?.id ?: idx }) { idx ->
                val item = notifications[idx] ?: return@items
                GlassCard(
                  onClick = { openLinkedItem(item) },
                  elevated = item.unread,
                  modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(
                      imageVector =
                        when (item.subjectType) {
                          "Issue" -> Icons.Filled.BugReport
                          "PullRequest" -> Icons.Filled.Merge
                          else -> Icons.Filled.Notifications
                        },
                      contentDescription = item.subjectType,
                      tint =
                        when (item.subjectType) {
                          "Issue" -> GitHubColors.OpenGreen
                          "PullRequest" -> GitHubColors.MergedPurple
                          else -> tokens.accent.primary
                        },
                      modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${item.repoFullName} • ${item.reason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                      )
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = item.subjectTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary,
                      )
                      Spacer(modifier = Modifier.height(3.dp))
                      Text(
                        text = TimeUtils.relativeTime(item.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                      )
                    }
                    if (item.unread) {
                      Box(
                        modifier = Modifier.size(8.dp).clip(CircleShape).background(tokens.accent.primary)
                      )
                      IconButton(onClick = { viewModel.markRead(item.id) }) {
                        Icon(
                          imageVector = Icons.Filled.MarkEmailRead,
                          contentDescription = "Mark read",
                          tint = tokens.textSecondary,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
