package com.example.ui.screens.code

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import coil.compose.AsyncImage
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassEmptyState
import com.example.ui.components.glass.GlassErrorState
import com.example.ui.components.glass.GlassShimmerBox
import com.example.ui.components.glass.GlassSurface
import com.example.ui.components.glass.GlassTopBar
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens
import com.example.util.TimeUtils

@Composable
fun CommitHistoryScreen(
  owner: String,
  repo: String,
  branch: String,
  path: String,
  onBack: () -> Unit,
  onOpenCommitDetail: (owner: String, repo: String, sha: String) -> Unit,
  viewModel: CodeViewModel = hiltViewModel(),
) {
  val tokens = LocalGlassTokens.current
  val commits = viewModel.pagedCommits.collectAsLazyPagingItems()

  LaunchedEffect(owner, repo, branch, path) {
    viewModel.initCommits(owner, repo, branch, path)
  }

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(
      title = "Commits",
      subtitle = if (path.isBlank()) "$repo • $branch" else "$path • $branch",
      onBackClick = onBack,
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      when (val refresh = commits.loadState.refresh) {
        is LoadState.Loading if commits.itemCount == 0 -> {
          items(5) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 82.dp) }
        }
        is LoadState.Error if commits.itemCount == 0 -> {
          item {
            GlassErrorState(
              message = refresh.error.localizedMessage ?: "Failed to load commits.",
              onRetry = { commits.retry() },
              modifier = Modifier.widthIn(max = 680.dp),
            )
          }
        }
        else -> {
          if (commits.itemCount == 0) {
            item {
              GlassEmptyState(
                title = "No commits found",
                subtitle = "No commit history returned for this path.",
                icon = Icons.Outlined.History,
                modifier = Modifier.widthIn(max = 680.dp),
              )
            }
          } else {
            items(commits.itemCount, key = { idx -> commits[idx]?.sha ?: idx }) { idx ->
              val c = commits[idx] ?: return@items
              GlassCard(
                onClick = { onOpenCommitDetail(owner, repo, c.sha) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  AsyncImage(
                    model = c.authorAvatarUrl,
                    contentDescription = c.authorName,
                    modifier = Modifier.size(34.dp).clip(CircleShape),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = c.message.lines().firstOrNull().orEmpty(),
                      style = MaterialTheme.typography.titleSmall,
                      color = tokens.textPrimary,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                      text = "${c.authorName} • ${TimeUtils.relativeTime(c.date)} • ${c.sha.take(7)}",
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
fun CommitDetailScreen(
  owner: String,
  repo: String,
  sha: String,
  onBack: () -> Unit,
  viewModel: CodeViewModel = hiltViewModel(),
) {
  val state by viewModel.commitDetailState.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current

  LaunchedEffect(owner, repo, sha) {
    viewModel.loadCommitDetail(owner, repo, sha)
  }

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(
      title = "Commit ${sha.take(7)}",
      subtitle = "$owner/$repo",
      onBackClick = onBack,
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (state.isLoading) {
        items(3) { GlassShimmerBox(modifier = Modifier.widthIn(max = 720.dp), height = 100.dp) }
      } else if (state.errorMessage != null) {
        item {
          GlassErrorState(
            message = state.errorMessage!!,
            onRetry = { viewModel.loadCommitDetail(owner, repo, sha) },
            modifier = Modifier.widthIn(max = 720.dp),
          )
        }
      } else {
        val commit = state.commit ?: return@LazyColumn
        item {
          GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp), elevated = true) {
            Text(
              text = commit.message,
              style = MaterialTheme.typography.titleMedium,
              color = tokens.textPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "${commit.authorName} • ${TimeUtils.relativeTime(commit.date)}",
              style = MaterialTheme.typography.bodySmall,
              color = tokens.textSecondary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              Text("+${commit.additions}", color = GitHubColors.OpenGreen, fontWeight = FontWeight.Bold)
              Text("-${commit.deletions}", color = GitHubColors.ClosedRed, fontWeight = FontWeight.Bold)
              Text("${commit.files.size} files changed", color = tokens.textMuted)
            }
          }
        }

        items(commit.files, key = { it.filename }) { file ->
          DiffFileCard(filename = file.filename, status = file.status, additions = file.additions, deletions = file.deletions, patch = file.patch)
        }
      }
    }
  }
}

@Composable
fun DiffFileCard(
  filename: String,
  status: String,
  additions: Int,
  deletions: Int,
  patch: String?,
) {
  val tokens = LocalGlassTokens.current
  GlassSurface(
    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
    solidForCode = true,
    shape = RoundedCornerShape(20.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = filename,
          style = MaterialTheme.typography.labelLarge,
          fontFamily = CodeFontFamily,
          color = tokens.textPrimary,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "$status (+$additions/-$deletions)",
          style = MaterialTheme.typography.labelSmall,
          color = tokens.accent.primary,
        )
      }
      if (!patch.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Column(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
          patch.lines().forEach { line ->
            val bg =
              when {
                line.startsWith("+") ->
                  if (tokens.isDark) GitHubColors.DiffAddedBgDark else GitHubColors.DiffAddedBgLight
                line.startsWith("-") ->
                  if (tokens.isDark) GitHubColors.DiffRemovedBgDark else GitHubColors.DiffRemovedBgLight
                line.startsWith("@@") -> tokens.accent.primary.copy(alpha = 0.14f)
                else -> Color.Transparent
              }
            val fg =
              when {
                line.startsWith("+") -> GitHubColors.OpenGreen
                line.startsWith("-") -> GitHubColors.ClosedRed
                line.startsWith("@@") -> tokens.accent.primary
                else -> tokens.textSecondary
              }
            Text(
              text = line,
              fontFamily = CodeFontFamily,
              fontSize = 12.sp,
              color = fg,
              modifier = Modifier.fillMaxWidth().background(bg).padding(horizontal = 6.dp, vertical = 1.dp),
            )
          }
        }
      }
    }
  }
}
