package com.example.ui.screens.actions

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
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.domain.model.GitHubWorkflow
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionsScreen(
  owner: String,
  repo: String,
  onBackIfNested: (() -> Unit)?,
  onOpenRunDetail: (owner: String, repo: String, runId: Long) -> Unit,
  viewModel: ActionsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val runs = viewModel.pagedRuns.collectAsLazyPagingItems()
  val tokens = LocalGlassTokens.current

  var showRepoPicker by remember { mutableStateOf(false) }
  var dispatchTarget by remember { mutableStateOf<GitHubWorkflow?>(null) }

  LaunchedEffect(owner, repo) {
    viewModel.init(owner, repo)
  }

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(
      title = "Actions",
      subtitle =
        if (state.selectedOwner.isNotBlank()) "${state.selectedOwner}/${state.selectedRepo}"
        else "Select a repository",
      onBackClick = onBackIfNested,
      actions = {
        if (state.availableRepos.isNotEmpty()) {
          GlassIconButton(
            onClick = { showRepoPicker = true },
            icon = Icons.Filled.SwapHoriz,
            contentDescription = "Switch repository",
          )
        }
        GlassIconButton(
          onClick = { runs.refresh() },
          icon = Icons.Filled.Refresh,
          contentDescription = "Refresh runs",
        )
      },
    )

    if (state.workflows.isNotEmpty()) {
      LazyRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          GlassChip(
            label = "All Workflows",
            selected = state.selectedWorkflowId == null,
            onClick = { viewModel.selectWorkflow(null) },
          )
        }
        items(state.workflows, key = { it.id }) { wf ->
          GlassChip(
            label = wf.name,
            selected = state.selectedWorkflowId == wf.id,
            onClick = { viewModel.selectWorkflow(wf.id) },
            leadingIcon = Icons.Filled.PlayArrow,
          )
        }
      }
    }

    LazyRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val statuses = listOf(null to "All", "in_progress" to "In Progress", "queued" to "Queued", "completed" to "Completed")
      items(statuses) { (apiVal, label) ->
        GlassChip(
          label = label,
          selected = state.statusFilter == apiVal,
          onClick = { viewModel.selectStatusFilter(apiVal) },
        )
      }
      if (state.selectedWorkflowId != null) {
        val wf = state.workflows.firstOrNull { it.id == state.selectedWorkflowId }
        if (wf != null) {
          item {
            GlassChip(
              label = "Trigger Run",
              selected = true,
              onClick = { dispatchTarget = wf },
              leadingIcon = Icons.Filled.PlayArrow,
              accentColor = GitHubColors.OpenGreen,
            )
          }
        }
      }
    }

    val isRefreshing = runs.loadState.refresh is LoadState.Loading && runs.itemCount > 0
    PullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = { runs.refresh() },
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
            GlassCard(
              onClick = viewModel::clearActionMessage,
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            ) {
              Text(state.actionMessage!!, style = MaterialTheme.typography.bodySmall, color = tokens.accent.primary)
            }
          }
        }

        if (state.workflows.isNotEmpty()) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
              Text("Trigger Workflow", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
              Spacer(modifier = Modifier.height(8.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.workflows, key = { it.id }) { wf ->
                  GlassButton(
                    onClick = { dispatchTarget = wf },
                    style = GlassButtonStyle.SECONDARY,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("trigger_wf_${wf.id}"),
                  ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(wf.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }
        }

        if (state.selectedOwner.isBlank() || state.selectedRepo.isBlank()) {
          item {
            GlassEmptyState(
              title = "No repository selected",
              subtitle = "Pick a repository to view GitHub Actions workflows and download APK builds.",
              icon = Icons.Outlined.PlayCircle,
              actionLabel = if (state.availableRepos.isNotEmpty()) "Choose Repo" else null,
              onAction = { showRepoPicker = true },
              modifier = Modifier.widthIn(max = 680.dp),
            )
          }
        } else {
          when (val refresh = runs.loadState.refresh) {
            is LoadState.Loading if runs.itemCount == 0 -> {
              items(5) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 88.dp) }
            }
            is LoadState.Error if runs.itemCount == 0 -> {
              item {
                GlassErrorState(
                  message = refresh.error.localizedMessage ?: "Could not load workflow runs.",
                  onRetry = { runs.retry() },
                  modifier = Modifier.widthIn(max = 680.dp),
                )
              }
            }
            else -> {
              if (runs.itemCount == 0) {
                item {
                  GlassEmptyState(
                    title = "No workflow runs",
                    subtitle = "Trigger a workflow above or push a commit to start GitHub Actions.",
                    icon = Icons.Outlined.PlayCircle,
                    modifier = Modifier.widthIn(max = 680.dp),
                  )
                }
              } else {
                items(runs.itemCount, key = { idx -> runs[idx]?.id ?: idx }) { idx ->
                  val run = runs[idx] ?: return@items
                  GlassCard(
                    onClick = { onOpenRunDetail(state.selectedOwner, state.selectedRepo, run.id) },
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      RunStatusIcon(status = run.status, conclusion = run.conclusion)
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = "${run.name} #${run.runNumber}",
                          style = MaterialTheme.typography.titleSmall,
                          color = tokens.textPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text =
                            listOfNotNull(
                              run.headBranch,
                              run.event,
                              run.actorLogin?.let { "@$it" },
                            ).joinToString(" • "),
                          style = MaterialTheme.typography.bodySmall,
                          color = tokens.textSecondary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      Text(
                        text = TimeUtils.relativeTime(run.updatedAt),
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

  if (showRepoPicker) {
    GlassDialog(onDismissRequest = { showRepoPicker = false }, title = "Choose Repository") {
      LazyColumn(
        modifier = Modifier.height(340.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(state.availableRepos, key = { it.id }) { r ->
          GlassCard(
            onClick = {
              showRepoPicker = false
              viewModel.selectRepo(r.ownerLogin, r.name)
            },
            elevated = r.ownerLogin == state.selectedOwner && r.name == state.selectedRepo,
            contentPadding = PaddingValues(12.dp),
          ) {
            Text(r.fullName, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
          }
        }
      }
    }
  }

  dispatchTarget?.let { wf ->
    WorkflowDispatchDialog(
      workflow = wf,
      defaultBranch = state.selectedBranch,
      onDismiss = { dispatchTarget = null },
      onDispatch = { branch, inputsRaw ->
        dispatchTarget = null
        viewModel.dispatchWorkflow(wf.id, branch, inputsRaw)
      },
    )
  }
}

@Composable
fun RunStatusIcon(status: String, conclusion: String?, modifier: Modifier = Modifier) {
  when {
    status == "in_progress" -> {
      CircularProgressIndicator(
        modifier = modifier.size(22.dp),
        strokeWidth = 2.5.dp,
        color = GitHubColors.InProgressCyan,
      )
    }
    status == "queued" || status == "waiting" -> {
      Icon(
        imageVector = Icons.Filled.Schedule,
        contentDescription = "Queued",
        tint = GitHubColors.PendingAmber,
        modifier = modifier.size(22.dp),
      )
    }
    conclusion == "success" -> {
      Icon(
        imageVector = Icons.Filled.CheckCircle,
        contentDescription = "Success",
        tint = GitHubColors.OpenGreen,
        modifier = modifier.size(22.dp),
      )
    }
    conclusion == "failure" || conclusion == "timed_out" -> {
      Icon(
        imageVector = Icons.Filled.Cancel,
        contentDescription = "Failed",
        tint = GitHubColors.ClosedRed,
        modifier = modifier.size(22.dp),
      )
    }
    else -> {
      Box(
        modifier =
          modifier.size(16.dp).clip(CircleShape).background(Color(0xFF94A3B8))
      )
    }
  }
}

@Composable
private fun WorkflowDispatchDialog(
  workflow: GitHubWorkflow,
  defaultBranch: String,
  onDismiss: () -> Unit,
  onDispatch: (branch: String, inputsRaw: String) -> Unit,
) {
  var branch by remember { mutableStateOf(defaultBranch) }
  var inputsRaw by remember { mutableStateOf("") }

  GlassDialog(onDismissRequest = onDismiss, title = "Run ${workflow.name}") {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      GlassTextField(
        value = branch,
        onValueChange = { branch = it },
        label = "Branch or tag (ref)",
        monospace = true,
      )
      GlassTextField(
        value = inputsRaw,
        onValueChange = { inputsRaw = it },
        label = "Workflow inputs (optional key=value per line)",
        placeholder = "environment=production\nbuild_type=release",
        singleLine = false,
        minLines = 3,
        maxLines = 6,
        monospace = true,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
      ) {
        GlassButton(onClick = onDismiss, style = GlassButtonStyle.SECONDARY) { Text("Cancel") }
        GlassButton(onClick = { onDispatch(branch, inputsRaw) }, enabled = branch.isNotBlank()) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
          Text("Dispatch")
        }
      }
    }
  }
}
