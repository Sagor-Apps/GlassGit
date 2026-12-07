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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.ui.components.glass.GlassDialog
import com.example.ui.components.glass.GlassErrorState
import com.example.ui.components.glass.GlassIconButton
import com.example.ui.components.glass.GlassShimmerBox
import com.example.ui.components.glass.GlassTextField
import com.example.ui.components.glass.GlassTopBar
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens
import com.example.util.MarkdownText
import com.example.util.TimeUtils

@Composable
fun IssueDetailScreen(
  owner: String,
  repo: String,
  number: Int,
  onBack: () -> Unit,
  viewModel: IssuesViewModel = hiltViewModel(),
) {
  val state by viewModel.issueDetail.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current
  var commentInput by remember { mutableStateOf("") }
  var showEditDialog by remember { mutableStateOf(false) }

  LaunchedEffect(owner, repo, number) {
    viewModel.loadIssueDetail(owner, repo, number)
  }

  Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
    GlassTopBar(
      title = "Issue #$number",
      subtitle = "$owner/$repo",
      onBackClick = onBack,
      actions = {
        if (state.issue != null) {
          GlassIconButton(
            onClick = { showEditDialog = true },
            icon = Icons.Filled.Edit,
            contentDescription = "Edit issue",
          )
        }
      },
    )

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (!state.actionMessage.isNullOrBlank()) {
        item {
          GlassCard(onClick = viewModel::clearMessages, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
            Text(state.actionMessage!!, style = MaterialTheme.typography.bodySmall, color = tokens.accent.primary)
          }
        }
      }

      if (state.isLoading) {
        items(3) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 100.dp) }
      } else if (state.errorMessage != null && state.issue == null) {
        item {
          GlassErrorState(
            message = state.errorMessage!!,
            onRetry = { viewModel.loadIssueDetail(owner, repo, number) },
            modifier = Modifier.widthIn(max = 680.dp),
          )
        }
      } else {
        val issue = state.issue ?: return@LazyColumn
        item {
          GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp), elevated = true) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = issue.state.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = if (issue.state == "open") GitHubColors.OpenGreen else GitHubColors.MergedPurple,
              )
              GlassButton(
                onClick = { viewModel.toggleIssueState(owner, repo, number) },
                style = GlassButtonStyle.SECONDARY,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              ) {
                Text(if (issue.state == "open") "Close Issue" else "Reopen")
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(issue.title, style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Opened by @${issue.authorLogin} • ${TimeUtils.relativeTime(issue.createdAt)}",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.textMuted,
            )
            if (!issue.body.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(12.dp))
              MarkdownText(markdown = issue.body)
            }
          }
        }

        item {
          Text("Comments (${state.comments.size})", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
        }

        items(state.comments, key = { it.id }) { comment ->
          GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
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
            Spacer(modifier = Modifier.height(8.dp))
            MarkdownText(markdown = comment.body)
          }
        }
      }
    }

    // Comment composer bar
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      GlassTextField(
        value = commentInput,
        onValueChange = { commentInput = it },
        placeholder = "Write a Markdown comment...",
        singleLine = false,
        maxLines = 4,
        modifier = Modifier.weight(1f),
      )
      GlassIconButton(
        onClick = {
          val text = commentInput
          commentInput = ""
          viewModel.addIssueComment(owner, repo, number, text, isPr = false)
        },
        icon = Icons.AutoMirrored.Filled.Send,
        contentDescription = "Send comment",
        enabled = commentInput.isNotBlank(),
      )
    }
  }

  if (showEditDialog && state.issue != null) {
    val cur = state.issue!!
    var title by remember { mutableStateOf(cur.title) }
    var body by remember { mutableStateOf(cur.body.orEmpty()) }
    GlassDialog(onDismissRequest = { showEditDialog = false }, title = "Edit Issue #$number") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassTextField(value = title, onValueChange = { title = it }, label = "Title")
        GlassTextField(value = body, onValueChange = { body = it }, label = "Body", singleLine = false, minLines = 4, maxLines = 8)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
          GlassButton(onClick = { showEditDialog = false }, style = GlassButtonStyle.SECONDARY) { Text("Cancel") }
          GlassButton(
            onClick = {
              showEditDialog = false
              viewModel.editIssue(owner, repo, number, title, body)
            },
            enabled = title.isNotBlank(),
          ) { Text("Save") }
        }
      }
    }
  }
}
