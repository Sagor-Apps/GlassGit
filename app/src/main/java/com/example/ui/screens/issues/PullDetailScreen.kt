package com.example.ui.screens.issues

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Merge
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonStyle
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassChip
import com.example.ui.components.glass.GlassDialog
import com.example.ui.components.glass.GlassErrorState
import com.example.ui.components.glass.GlassIconButton
import com.example.ui.components.glass.GlassShimmerBox
import com.example.ui.components.glass.GlassTextField
import com.example.ui.components.glass.GlassTopBar
import com.example.ui.screens.code.DiffFileCard
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens
import com.example.util.MarkdownText
import com.example.util.TimeUtils

@Composable
fun PullDetailScreen(
  owner: String,
  repo: String,
  number: Int,
  onBack: () -> Unit,
  viewModel: IssuesViewModel = hiltViewModel(),
) {
  val state by viewModel.pullDetail.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current
  var selectedTab by remember { mutableIntStateOf(0) } // 0=Conversation, 1=Files, 2=Reviews
  var commentInput by remember { mutableStateOf("") }
  var showMergeDialog by remember { mutableStateOf(false) }

  LaunchedEffect(owner, repo, number) {
    viewModel.loadPullDetail(owner, repo, number)
  }

  Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
    GlassTopBar(
      title = "PR #$number",
      subtitle = "$owner/$repo",
      onBackClick = onBack,
    )

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (!state.actionMessage.isNullOrBlank()) {
        item {
          GlassCard(onClick = viewModel::clearMessages, modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
            Text(state.actionMessage!!, style = MaterialTheme.typography.bodySmall, color = tokens.accent.primary)
          }
        }
      }

      if (state.isLoading) {
        items(3) { GlassShimmerBox(modifier = Modifier.widthIn(max = 720.dp), height = 110.dp) }
      } else if (state.errorMessage != null && state.pull == null) {
        item {
          GlassErrorState(
            message = state.errorMessage!!,
            onRetry = { viewModel.loadPullDetail(owner, repo, number) },
            modifier = Modifier.widthIn(max = 720.dp),
          )
        }
      } else {
        val pr = state.pull ?: return@LazyColumn

        item {
          GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp), elevated = true) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = if (pr.merged) "MERGED" else pr.state.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color =
                  when {
                    pr.merged -> GitHubColors.MergedPurple
                    pr.state == "open" -> GitHubColors.OpenGreen
                    else -> GitHubColors.ClosedRed
                  },
              )
              Text("${pr.headRef} → ${pr.baseRef}", style = MaterialTheme.typography.labelSmall, color = tokens.accent.primary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(pr.title, style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "@${pr.authorLogin} • ${pr.commitsCount} commits • +${pr.additions}/-${pr.deletions} across ${pr.changedFiles} files",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.textMuted,
            )
            if (!pr.merged) {
              Spacer(modifier = Modifier.height(12.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pr.state == "open") {
                  GlassButton(onClick = { showMergeDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Merge, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Merge PR")
                  }
                }
                GlassButton(
                  onClick = { viewModel.closeOrReopenPull(owner, repo, number) },
                  style = GlassButtonStyle.SECONDARY,
                  modifier = Modifier.weight(1f),
                ) {
                  Text(if (pr.state == "open") "Close PR" else "Reopen PR")
                }
              }
            }
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            GlassChip("Conversation (${state.comments.size})", selectedTab == 0, { selectedTab = 0 })
            GlassChip("Files (${state.files.size})", selectedTab == 1, { selectedTab = 1 })
            GlassChip("Reviews (${state.reviews.size})", selectedTab == 2, { selectedTab = 2 })
          }
        }

        when (selectedTab) {
          0 -> {
            if (!pr.body.isNullOrBlank()) {
              item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                  MarkdownText(markdown = pr.body)
                }
              }
            }
            items(state.comments, key = { it.id }) { comment ->
              GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  AsyncImage(
                    model = comment.authorAvatarUrl,
                    contentDescription = comment.authorLogin,
                    modifier = Modifier.size(28.dp).clip(CircleShape),
                  )
                  Text("@${comment.authorLogin}", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                  Spacer(modifier = Modifier.weight(1f))
                  Text(TimeUtils.relativeTime(comment.createdAt), style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                }
                Spacer(modifier = Modifier.height(6.dp))
                MarkdownText(markdown = comment.body)
              }
            }
          }
          1 -> {
            items(state.files, key = { it.filename }) { file ->
              DiffFileCard(
                filename = file.filename,
                status = file.status,
                additions = file.additions,
                deletions = file.deletions,
                patch = file.patch,
              )
            }
          }
          2 -> {
            if (state.reviews.isEmpty()) {
              item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                  Text("No reviews submitted yet.", style = MaterialTheme.typography.bodyMedium, color = tokens.textMuted)
                }
              }
            } else {
              items(state.reviews, key = { it.id }) { review ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text("@${review.authorLogin}", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                    Text(
                      text = review.state,
                      style = MaterialTheme.typography.labelSmall,
                      color =
                        when (review.state) {
                          "APPROVED" -> GitHubColors.OpenGreen
                          "CHANGES_REQUESTED" -> GitHubColors.ClosedRed
                          else -> tokens.accent.primary
                        },
                    )
                  }
                  if (!review.body.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    MarkdownText(markdown = review.body)
                  }
                }
              }
            }
          }
        }
      }
    }

    if (selectedTab == 0) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        GlassTextField(
          value = commentInput,
          onValueChange = { commentInput = it },
          placeholder = "Comment on pull request...",
          modifier = Modifier.weight(1f),
        )
        GlassIconButton(
          onClick = {
            val text = commentInput
            commentInput = ""
            viewModel.addIssueComment(owner, repo, number, text, isPr = true)
          },
          icon = Icons.AutoMirrored.Filled.Send,
          contentDescription = "Send comment",
          enabled = commentInput.isNotBlank(),
        )
      }
    }
  }

  if (showMergeDialog) {
    var method by remember { mutableStateOf("merge") }
    var commitTitle by remember { mutableStateOf("") }
    GlassDialog(onDismissRequest = { showMergeDialog = false }, title = "Merge Pull Request #$number") {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          GlassChip("Merge", method == "merge", { method = "merge" })
          GlassChip("Squash", method == "squash", { method = "squash" })
          GlassChip("Rebase", method == "rebase", { method = "rebase" })
        }
        GlassTextField(
          value = commitTitle,
          onValueChange = { commitTitle = it },
          label = "Custom commit title (optional)",
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
          GlassButton(onClick = { showMergeDialog = false }, style = GlassButtonStyle.SECONDARY) { Text("Cancel") }
          GlassButton(
            onClick = {
              showMergeDialog = false
              viewModel.mergePull(owner, repo, number, method, commitTitle)
            },
          ) { Text("Confirm Merge") }
        }
      }
    }
  }
}
