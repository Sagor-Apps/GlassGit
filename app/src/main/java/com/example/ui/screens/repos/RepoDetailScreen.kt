package com.example.ui.screens.repos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonStyle
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassChip
import com.example.ui.components.glass.GlassConfirmDialog
import com.example.ui.components.glass.GlassErrorState
import com.example.ui.components.glass.GlassIconButton
import com.example.ui.components.glass.GlassShimmerBox
import com.example.ui.components.glass.GlassTopBar
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens
import com.example.util.MarkdownText
import com.example.util.TimeUtils

@Composable
fun RepoDetailScreen(
  onBack: () -> Unit,
  onOpenCode: (owner: String, repo: String, branch: String) -> Unit,
  onOpenIssues: (owner: String, repo: String, initialTab: Int) -> Unit,
  onOpenActions: (owner: String, repo: String) -> Unit,
  onOpenCommits: (owner: String, repo: String, branch: String) -> Unit,
  onOpenUser: (username: String) -> Unit,
  onForkedRepo: (owner: String, repo: String) -> Unit,
  viewModel: RepoDetailViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current
  var showDeleteDialog by remember { mutableStateOf(false) }
  var selectedMetaTab by remember { mutableIntStateOf(0) } // 0=README, 1=Branches/Tags, 2=Releases, 3=Contributors

  LaunchedEffect(state.isDeleted) {
    if (state.isDeleted) onBack()
  }

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(
      title = viewModel.repoName,
      subtitle = viewModel.owner,
      onBackClick = onBack,
      actions = {
        GlassIconButton(
          onClick = viewModel::load,
          icon = Icons.Filled.Refresh,
          contentDescription = stringResource(R.string.cd_refresh),
        )
        GlassIconButton(
          onClick = { showDeleteDialog = true },
          icon = Icons.Filled.DeleteForever,
          contentDescription = "Delete repository",
          tint = GitHubColors.ClosedRed,
        )
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (state.isLoading) {
        items(4) {
          GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 100.dp)
        }
      } else if (state.errorMessage != null && state.bundle == null) {
        item {
          GlassErrorState(
            message = state.errorMessage!!,
            onRetry = viewModel::load,
            modifier = Modifier.widthIn(max = 680.dp),
          )
        }
      } else {
        val bundle = state.bundle ?: return@LazyColumn
        val repo = bundle.repo

        if (!state.actionFeedback.isNullOrBlank()) {
          item {
            GlassCard(
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              onClick = viewModel::clearFeedback,
            ) {
              Text(
                text = state.actionFeedback!!,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.accent.primary,
              )
            }
          }
        }

        // Overview Card
        item {
          GlassCard(
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            elevated = true,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              AsyncImage(
                model = repo.ownerAvatarUrl,
                contentDescription = repo.ownerLogin,
                modifier =
                  Modifier.size(36.dp)
                    .clip(CircleShape)
                    .clickable { onOpenUser(repo.ownerLogin) },
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = repo.fullName,
                  style = MaterialTheme.typography.titleLarge,
                  color = tokens.textPrimary,
                )
                Text(
                  text =
                    listOfNotNull(
                      if (repo.isPrivate) "Private" else "Public",
                      repo.licenseName,
                      "Branch: ${repo.defaultBranch}",
                    ).joinToString(" • "),
                  style = MaterialTheme.typography.labelSmall,
                  color = tokens.textMuted,
                )
              }
            }

            if (!repo.description.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = repo.description,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
              )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              RepoCounter("Stars", repo.stargazersCount)
              RepoCounter("Forks", repo.forksCount)
              RepoCounter("Watchers", repo.watchersCount)
              RepoCounter("Issues", repo.openIssuesCount)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              GlassButton(
                onClick = viewModel::toggleStar,
                style = if (bundle.isStarred) GlassButtonStyle.PRIMARY else GlassButtonStyle.SECONDARY,
                modifier = Modifier.weight(1f).testTag("repo_star_button"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
              ) {
                Icon(
                  imageVector = if (bundle.isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                  contentDescription = stringResource(R.string.cd_star),
                  modifier = Modifier.size(16.dp),
                )
                Text(if (bundle.isStarred) "Starred" else "Star")
              }
              GlassButton(
                onClick = viewModel::toggleWatch,
                style = if (bundle.isWatching) GlassButtonStyle.PRIMARY else GlassButtonStyle.SECONDARY,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
              ) {
                Icon(
                  imageVector = if (bundle.isWatching) Icons.Filled.Visibility else Icons.Outlined.VisibilityOff,
                  contentDescription = stringResource(R.string.cd_watch),
                  modifier = Modifier.size(16.dp),
                )
                Text(if (bundle.isWatching) "Watching" else "Watch")
              }
              GlassButton(
                onClick = { viewModel.forkRepo(onForkedRepo) },
                style = GlassButtonStyle.SECONDARY,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
              ) {
                Icon(Icons.Filled.CallSplit, contentDescription = stringResource(R.string.cd_fork), modifier = Modifier.size(16.dp))
                Text("Fork")
              }
            }
          }
        }

        // Feature Navigation Grid
        item {
          Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              GlassCard(
                onClick = { onOpenCode(repo.ownerLogin, repo.name, repo.defaultBranch) },
                modifier = Modifier.weight(1f).testTag("repo_browse_code_card"),
              ) {
                Icon(Icons.Filled.Code, contentDescription = null, tint = tokens.accent.primary)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Code", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Text("Browse & edit", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
              }
              GlassCard(
                onClick = { onOpenActions(repo.ownerLogin, repo.name) },
                modifier = Modifier.weight(1f).testTag("repo_actions_card"),
              ) {
                Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = GitHubColors.OpenGreen)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Actions", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Text("Workflows & APKs", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              GlassCard(
                onClick = { onOpenIssues(repo.ownerLogin, repo.name, 0) },
                modifier = Modifier.weight(1f).testTag("repo_issues_card"),
              ) {
                Icon(Icons.Filled.BugReport, contentDescription = null, tint = GitHubColors.PendingAmber)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Issues & PRs", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Text("${repo.openIssuesCount} open", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
              }
              GlassCard(
                onClick = { onOpenCommits(repo.ownerLogin, repo.name, repo.defaultBranch) },
                modifier = Modifier.weight(1f).testTag("repo_commits_card"),
              ) {
                Icon(Icons.Filled.History, contentDescription = null, tint = tokens.accent.secondary)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Commits", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Text(repo.defaultBranch, style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
              }
            }
          }
        }

        // Languages Bar
        if (bundle.languages.isNotEmpty()) {
          item {
            val total = bundle.languages.values.sum().coerceAtLeast(1L).toFloat()
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
              Text("Languages", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(999.dp)),
              ) {
                bundle.languages.entries.take(6).forEach { (lang, bytes) ->
                  val weight = (bytes / total).coerceAtLeast(0.03f)
                  Box(
                    modifier =
                      Modifier.weight(weight)
                        .height(10.dp)
                        .background(GitHubColors.languageColor(lang))
                  )
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(bundle.languages.entries.toList()) { (lang, bytes) ->
                  val pct = ((bytes / total) * 100f)
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(8.dp)
                          .clip(CircleShape)
                          .background(GitHubColors.languageColor(lang))
                    )
                    Text(
                      text = "$lang ${String.format("%.1f", pct)}%",
                      style = MaterialTheme.typography.labelSmall,
                      color = tokens.textSecondary,
                    )
                  }
                }
              }
            }
          }
        }

        // Tabs for README / Branches & Tags / Releases / Contributors
        item {
          LazyRow(
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            item { GlassChip("README", selectedMetaTab == 0, { selectedMetaTab = 0 }) }
            item { GlassChip("Branches & Tags (${bundle.branches.size})", selectedMetaTab == 1, { selectedMetaTab = 1 }) }
            item { GlassChip("Releases (${bundle.releases.size})", selectedMetaTab == 2, { selectedMetaTab = 2 }) }
            item { GlassChip("Contributors (${bundle.contributors.size})", selectedMetaTab == 3, { selectedMetaTab = 3 }) }
          }
        }

        when (selectedMetaTab) {
          0 -> {
            item {
              GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                if (bundle.readmeMarkdown.isNullOrBlank()) {
                  Text(
                    text = "No README found in default branch.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textMuted,
                  )
                } else {
                  MarkdownText(markdown = bundle.readmeMarkdown)
                }
              }
            }
          }
          1 -> {
            item {
              GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Text("Branches", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                bundle.branches.forEach { branch ->
                  Row(
                    modifier =
                      Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenCode(repo.ownerLogin, repo.name, branch) }
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(branch, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                    Text("Browse →", style = MaterialTheme.typography.labelSmall, color = tokens.accent.primary)
                  }
                }
                if (bundle.tags.isNotEmpty()) {
                  Spacer(modifier = Modifier.height(10.dp))
                  Text("Tags", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                  Spacer(modifier = Modifier.height(6.dp))
                  bundle.tags.forEach { tag ->
                    Text(
                      text = "• $tag",
                      style = MaterialTheme.typography.bodySmall,
                      color = tokens.textSecondary,
                      modifier = Modifier.padding(vertical = 3.dp),
                    )
                  }
                }
              }
            }
          }
          2 -> {
            if (bundle.releases.isEmpty()) {
              item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                  Text("No releases published yet.", style = MaterialTheme.typography.bodyMedium, color = tokens.textMuted)
                }
              }
            } else {
              items(bundle.releases, key = { it.id }) { release ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = release.name ?: release.tagName,
                      style = MaterialTheme.typography.titleSmall,
                      color = tokens.textPrimary,
                    )
                    Text(
                      text = release.tagName,
                      style = MaterialTheme.typography.labelSmall,
                      color = tokens.accent.primary,
                    )
                  }
                  release.publishedAt?.let {
                    Text(
                      text = TimeUtils.relativeTime(it),
                      style = MaterialTheme.typography.labelSmall,
                      color = tokens.textMuted,
                    )
                  }
                  if (!release.body.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    MarkdownText(markdown = release.body)
                  }
                }
              }
            }
          }
          3 -> {
            items(bundle.contributors, key = { it.id }) { contrib ->
              GlassCard(
                onClick = { onOpenUser(contrib.login) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  AsyncImage(
                    model = contrib.avatarUrl,
                    contentDescription = contrib.login,
                    modifier = Modifier.size(38.dp).clip(CircleShape),
                  )
                  Text(
                    text = "@${contrib.login}",
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.textPrimary,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showDeleteDialog) {
    GlassConfirmDialog(
      title = "Delete Repository?",
      message = "This will permanently delete ${viewModel.owner}/${viewModel.repoName}. This action cannot be undone.",
      confirmLabel = "Delete",
      destructive = true,
      onConfirm = {
        showDeleteDialog = false
        viewModel.deleteRepo()
      },
      onDismiss = { showDeleteDialog = false },
    )
  }
}

@Composable
private fun RepoCounter(label: String, count: Int) {
  val tokens = LocalGlassTokens.current
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = "$count",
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
