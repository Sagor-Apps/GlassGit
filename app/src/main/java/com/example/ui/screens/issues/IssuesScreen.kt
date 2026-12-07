package com.example.ui.screens.issues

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.domain.model.GitHubLabel
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonStyle
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassChip
import com.example.ui.components.glass.GlassDialog
import com.example.ui.components.glass.GlassEmptyState
import com.example.ui.components.glass.GlassErrorState
import com.example.ui.components.glass.GlassIconButton
import com.example.ui.components.glass.GlassShimmerBox
import com.example.ui.components.glass.GlassTextField
import com.example.ui.components.glass.GlassTopBar
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens
import com.example.util.TimeUtils

@Composable
fun IssuesScreen(
  owner: String,
  repo: String,
  initialTab: Int,
  onBack: () -> Unit,
  onOpenIssue: (owner: String, repo: String, number: Int) -> Unit,
  onOpenPull: (owner: String, repo: String, number: Int) -> Unit,
  viewModel: IssuesViewModel = hiltViewModel(),
) {
  val filter by viewModel.filter.collectAsStateWithLifecycle()
  val labels by viewModel.labels.collectAsStateWithLifecycle()
  val issues = viewModel.pagedIssues.collectAsLazyPagingItems()
  val pulls = viewModel.pagedPulls.collectAsLazyPagingItems()
  val tokens = LocalGlassTokens.current

  var showCreateIssue by remember { mutableStateOf(false) }

  LaunchedEffect(owner, repo, initialTab) {
    viewModel.init(owner, repo, initialTab)
  }

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(
      title = "Issues & PRs",
      subtitle = "$owner/$repo",
      onBackClick = onBack,
      actions = {
        GlassIconButton(
          onClick = { showCreateIssue = true },
          icon = Icons.Filled.Add,
          contentDescription = "New Issue",
          modifier = Modifier.testTag("create_issue_button"),
        )
      },
    )

    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassChip(
          label = "Issues",
          selected = filter.selectedTab == 0,
          onClick = { viewModel.setTab(0) },
          leadingIcon = Icons.Filled.BugReport,
        )
        GlassChip(
          label = "Pull Requests",
          selected = filter.selectedTab == 1,
          onClick = { viewModel.setTab(1) },
          leadingIcon = Icons.Filled.Merge,
        )
      }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("open" to "Open", "closed" to "Closed", "all" to "All").forEach { (api, label) ->
          item {
            GlassChip(
              label = label,
              selected = filter.stateFilter == api,
              onClick = { viewModel.setStateFilter(api) },
            )
          }
        }
        if (filter.selectedTab == 0) {
          items(labels.take(10), key = { it.id }) { lbl ->
            GlassChip(
              label = lbl.name,
              selected = filter.selectedLabel == lbl.name,
              onClick = { viewModel.setLabelFilter(lbl.name) },
            )
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (filter.selectedTab == 0) {
        when (val refresh = issues.loadState.refresh) {
          is LoadState.Loading if issues.itemCount == 0 -> {
            items(5) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 88.dp) }
          }
          is LoadState.Error if issues.itemCount == 0 -> {
            item {
              GlassErrorState(
                message = refresh.error.localizedMessage ?: "Failed to load issues.",
                onRetry = { issues.retry() },
                modifier = Modifier.widthIn(max = 680.dp),
              )
            }
          }
          else -> {
            if (issues.itemCount == 0) {
              item {
                GlassEmptyState(
                  title = "No issues found",
                  subtitle = "Everything looks clear for this filter.",
                  icon = Icons.Outlined.CheckCircle,
                  actionLabel = "New Issue",
                  onAction = { showCreateIssue = true },
                  modifier = Modifier.widthIn(max = 680.dp),
                )
              }
            } else {
              items(issues.itemCount, key = { idx -> issues[idx]?.id ?: idx }) { idx ->
                val item = issues[idx] ?: return@items
                GlassCard(
                  onClick = { onOpenIssue(owner, repo, item.number) },
                  modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "#${item.number} • ${item.state.uppercase()}",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (item.state == "open") GitHubColors.OpenGreen else GitHubColors.MergedPurple,
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(14.dp))
                      Text("${item.commentsCount}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    }
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(item.title, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                  if (item.labels.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      items(item.labels, key = { it.id }) { lbl ->
                        LabelPill(lbl)
                      }
                    }
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "by @${item.authorLogin} • ${TimeUtils.relativeTime(item.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textMuted,
                  )
                }
              }
            }
          }
        }
      } else {
        when (val refresh = pulls.loadState.refresh) {
          is LoadState.Loading if pulls.itemCount == 0 -> {
            items(5) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 88.dp) }
          }
          is LoadState.Error if pulls.itemCount == 0 -> {
            item {
              GlassErrorState(
                message = refresh.error.localizedMessage ?: "Failed to load pull requests.",
                onRetry = { pulls.retry() },
                modifier = Modifier.widthIn(max = 680.dp),
              )
            }
          }
          else -> {
            if (pulls.itemCount == 0) {
              item {
                GlassEmptyState(
                  title = "No pull requests",
                  subtitle = "No pull requests match this state filter.",
                  icon = Icons.Outlined.CheckCircle,
                  modifier = Modifier.widthIn(max = 680.dp),
                )
              }
            } else {
              items(pulls.itemCount, key = { idx -> pulls[idx]?.id ?: idx }) { idx ->
                val pr = pulls[idx] ?: return@items
                GlassCard(
                  onClick = { onOpenPull(owner, repo, pr.number) },
                  modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text =
                        "#${pr.number} • " +
                          when {
                            pr.merged -> "MERGED"
                            pr.draft -> "DRAFT"
                            else -> pr.state.uppercase()
                          },
                      style = MaterialTheme.typography.labelSmall,
                      color =
                        when {
                          pr.merged -> GitHubColors.MergedPurple
                          pr.state == "open" -> GitHubColors.OpenGreen
                          else -> GitHubColors.ClosedRed
                        },
                    )
                    Text("${pr.headRef} → ${pr.baseRef}", style = MaterialTheme.typography.labelSmall, color = tokens.accent.primary)
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(pr.title, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "by @${pr.authorLogin} • ${TimeUtils.relativeTime(pr.updatedAt)}",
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

  if (showCreateIssue) {
    CreateIssueDialog(
      labels = labels,
      onDismiss = { showCreateIssue = false },
      onCreate = { title, body, selectedLabels ->
        showCreateIssue = false
        viewModel.createIssue(title, body, selectedLabels) { created ->
          onOpenIssue(owner, repo, created.number)
        }
      },
    )
  }
}

@Composable
fun LabelPill(label: GitHubLabel) {
  val bg =
    runCatching { Color(android.graphics.Color.parseColor("#${label.colorHex}")) }
      .getOrDefault(Color(0xFF38BDF8))
  Box(
    modifier =
      Modifier.clip(RoundedCornerShape(999.dp))
        .background(bg.copy(alpha = 0.25f))
        .padding(horizontal = 8.dp, vertical = 3.dp)
  ) {
    Text(label.name, style = MaterialTheme.typography.labelSmall, color = LocalGlassTokens.current.textPrimary)
  }
}

@Composable
private fun CreateIssueDialog(
  labels: List<GitHubLabel>,
  onDismiss: () -> Unit,
  onCreate: (title: String, body: String, labels: List<String>) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }
  val chosenLabels = remember { mutableStateListOf<String>() }

  GlassDialog(onDismissRequest = onDismiss, title = "New Issue") {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      GlassTextField(value = title, onValueChange = { title = it }, label = "Title", placeholder = "Short summary")
      GlassTextField(
        value = body,
        onValueChange = { body = it },
        label = "Description (Markdown supported)",
        placeholder = "Steps to reproduce...",
        singleLine = false,
        minLines = 4,
        maxLines = 8,
      )
      if (labels.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(labels.take(12), key = { it.id }) { lbl ->
            val selected = lbl.name in chosenLabels
            GlassChip(
              label = lbl.name,
              selected = selected,
              onClick = { if (selected) chosenLabels.remove(lbl.name) else chosenLabels.add(lbl.name) },
            )
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
      ) {
        GlassButton(onClick = onDismiss, style = GlassButtonStyle.SECONDARY) { Text("Cancel") }
        GlassButton(
          onClick = { onCreate(title, body, chosenLabels.toList()) },
          enabled = title.isNotBlank(),
        ) { Text("Submit Issue") }
      }
    }
  }
}
