package com.example.ui.screens.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonStyle
import com.example.ui.components.glass.GlassCard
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
fun HomeScreen(
  onOpenSearch: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenGists: () -> Unit,
  onOpenRepo: (owner: String, repo: String) -> Unit,
  onOpenActions: (owner: String, repo: String) -> Unit,
  viewModel: HomeViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val rateLimit by viewModel.rateLimit.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(
      title = "GlassGit",
      subtitle = state.user?.let { "@${it.login}" } ?: "Dashboard",
      rateLimit = rateLimit,
      actions = {
        GlassIconButton(
          onClick = onOpenSearch,
          icon = Icons.Filled.Search,
          contentDescription = stringResource(R.string.cd_search),
          modifier = Modifier.testTag("home_search_button"),
        )
        GlassIconButton(
          onClick = onOpenSettings,
          icon = Icons.Filled.Settings,
          contentDescription = stringResource(R.string.cd_settings),
          modifier = Modifier.testTag("home_settings_button"),
        )
      },
    )

    PullToRefreshBox(
      isRefreshing = state.isRefreshing,
      onRefresh = { viewModel.refresh(initial = false) },
      modifier = Modifier.fillMaxSize(),
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (state.isLoading) {
          items(4) {
            GlassShimmerBox(modifier = Modifier.widthIn(max = 640.dp), height = 104.dp)
          }
        } else if (state.errorMessage != null && state.user == null && state.recentRepos.isEmpty()) {
          item {
            GlassErrorState(
              message = state.errorMessage!!,
              onRetry = { viewModel.refresh(initial = true) },
              modifier = Modifier.widthIn(max = 640.dp),
            )
          }
        } else {
          state.user?.let { user ->
            item {
              GlassCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                elevated = true,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  AsyncImage(
                    model = user.avatarUrl,
                    contentDescription = user.login,
                    modifier = Modifier.size(62.dp).clip(CircleShape),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = user.name ?: user.login,
                      style = MaterialTheme.typography.titleLarge,
                      color = tokens.textPrimary,
                    )
                    Text(
                      text = "@${user.login}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = tokens.accent.primary,
                    )
                    if (!user.bio.isNullOrBlank()) {
                      Text(
                        text = user.bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  StatBadge(label = "Repos", value = "${user.publicRepos + user.totalPrivateRepos}")
                  StatBadge(label = "Followers", value = "${user.followers}")
                  StatBadge(label = "Following", value = "${user.following}")
                  StatBadge(label = "API Left", value = "${rateLimit.remaining}")
                }
              }
            }
          }

          item {
            Row(
              modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              GlassButton(
                onClick = onOpenSearch,
                style = GlassButtonStyle.SECONDARY,
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Explore")
              }
              GlassButton(
                onClick = onOpenGists,
                style = GlassButtonStyle.SECONDARY,
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Gists")
              }
            }
          }

          if (state.isOfflineCache) {
            item {
              Text(
                text = "Offline mode — showing cached repositories",
                style = MaterialTheme.typography.labelMedium,
                color = GitHubColors.PendingAmber,
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
              )
            }
          }

          item {
            Text(
              text = "Recent Repositories",
              style = MaterialTheme.typography.titleMedium,
              color = tokens.textPrimary,
              modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
            )
          }

          if (state.recentRepos.isEmpty()) {
            item {
              GlassEmptyState(
                title = "No repositories yet",
                subtitle = "Create or star a repository to see quick shortcuts here.",
                icon = Icons.Outlined.Folder,
                modifier = Modifier.widthIn(max = 640.dp),
              )
            }
          } else {
            item {
              LazyRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                items(state.recentRepos, key = { it.id }) { repo ->
                  GlassCard(
                    onClick = { onOpenRepo(repo.ownerLogin, repo.name) },
                    modifier = Modifier.width(248.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = repo.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      if (repo.isPrivate) {
                        Text(
                          text = "Private",
                          style = MaterialTheme.typography.labelSmall,
                          color = GitHubColors.PendingAmber,
                        )
                      }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = repo.description ?: "No description",
                      style = MaterialTheme.typography.bodySmall,
                      color = tokens.textSecondary,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.height(34.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        if (!repo.language.isNullOrBlank()) {
                          Box(
                            modifier =
                              Modifier.size(9.dp)
                                .clip(CircleShape)
                                .background(GitHubColors.languageColor(repo.language))
                          )
                          Text(
                            text = repo.language,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                          )
                        }
                      }
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Star,
                          contentDescription = null,
                          tint = GitHubColors.PendingAmber,
                          modifier = Modifier.size(14.dp),
                        )
                        Text(
                          text = "${repo.stargazersCount}",
                          style = MaterialTheme.typography.labelSmall,
                          color = tokens.textSecondary,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          item {
            Text(
              text = "Activity Feed",
              style = MaterialTheme.typography.titleMedium,
              color = tokens.textPrimary,
              modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
            )
          }

          if (state.events.isEmpty()) {
            item {
              GlassEmptyState(
                title = "Quiet feed",
                subtitle = "Recent pushes, stars, pull requests, and workflow runs will appear here.",
                icon = Icons.Outlined.Bolt,
                modifier = Modifier.widthIn(max = 640.dp),
              )
            }
          } else {
            items(state.events, key = { it.id }) { event ->
              val parts = event.repoName.split("/")
              GlassCard(
                onClick =
                  if (parts.size == 2) {
                    { onOpenRepo(parts[0], parts[1]) }
                  } else null,
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  AsyncImage(
                    model = event.actorAvatarUrl,
                    contentDescription = event.actorLogin,
                    modifier = Modifier.size(36.dp).clip(CircleShape),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = event.summary,
                      style = MaterialTheme.typography.bodyMedium,
                      color = tokens.textPrimary,
                    )
                    Text(
                      text = TimeUtils.relativeTime(event.createdAt),
                      style = MaterialTheme.typography.labelSmall,
                      color = tokens.textMuted,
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

@Composable
private fun StatBadge(label: String, value: String) {
  val tokens = LocalGlassTokens.current
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = tokens.textPrimary,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = tokens.textMuted,
    )
  }
}
