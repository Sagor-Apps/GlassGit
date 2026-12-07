package com.example.ui.screens.actions

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonStyle
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassChip
import com.example.ui.components.glass.GlassDialog
import com.example.ui.components.glass.GlassErrorState
import com.example.ui.components.glass.GlassIconButton
import com.example.ui.components.glass.GlassShimmerBox
import com.example.ui.components.glass.GlassSurface
import com.example.ui.components.glass.GlassTextField
import com.example.ui.components.glass.GlassTopBar
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens
import com.example.util.ApkInstaller
import com.example.util.TimeUtils
import java.io.File

@Composable
fun RunDetailScreen(
  owner: String,
  repo: String,
  runId: Long,
  onBack: () -> Unit,
  viewModel: ActionsViewModel = hiltViewModel(),
) {
  val state by viewModel.runDetailState.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current

  val notifPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  LaunchedEffect(owner, repo, runId) {
    viewModel.loadRunDetail(owner, repo, runId)
  }

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(
      title = state.bundle?.run?.name ?: "Workflow Run",
      subtitle = "$owner/$repo • #$runId",
      onBackClick = onBack,
      actions = {
        GlassIconButton(
          onClick = { viewModel.loadRunDetail(owner, repo, runId) },
          icon = Icons.Filled.Refresh,
          contentDescription = "Refresh run",
        )
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (!state.actionMessage.isNullOrBlank()) {
        item {
          GlassCard(
            onClick = viewModel::clearRunMessage,
            modifier = Modifier.fillMaxWidth().widthIn(max = 700.dp),
          ) {
            Text(state.actionMessage!!, style = MaterialTheme.typography.bodySmall, color = tokens.accent.primary)
          }
        }
      }

      state.downloadedApkPath?.let { apkPath ->
        item {
          GlassCard(
            modifier = Modifier.fillMaxWidth().widthIn(max = 700.dp),
            elevated = true,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Filled.Android, contentDescription = null, tint = GitHubColors.OpenGreen, modifier = Modifier.size(32.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("APK Ready to Install", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Text(File(apkPath).name, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
              }
              GlassButton(
                onClick = { ApkInstaller.launchInstallOrSettings(context, File(apkPath)) },
                modifier = Modifier.testTag("install_apk_button"),
              ) {
                Text("Install")
              }
            }
          }
        }
      }

      if (state.isLoading) {
        items(3) { GlassShimmerBox(modifier = Modifier.widthIn(max = 700.dp), height = 110.dp) }
      } else if (state.errorMessage != null && state.bundle == null) {
        item {
          GlassErrorState(
            message = state.errorMessage!!,
            onRetry = { viewModel.loadRunDetail(owner, repo, runId) },
            modifier = Modifier.widthIn(max = 700.dp),
          )
        }
      } else {
        val bundle = state.bundle ?: return@LazyColumn
        val run = bundle.run

        item {
          GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 700.dp), elevated = true) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              RunStatusIcon(status = run.status, conclusion = run.conclusion)
              Column(modifier = Modifier.weight(1f)) {
                Text("${run.name} #${run.runNumber}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Text(
                  text = "Status: ${run.conclusion ?: run.status} • Branch: ${run.headBranch ?: "-"}",
                  style = MaterialTheme.typography.bodySmall,
                  color = tokens.textSecondary,
                )
                Text(
                  text = "Triggered via ${run.event} • ${TimeUtils.relativeTime(run.updatedAt)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = tokens.textMuted,
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (run.status != "completed") {
                GlassButton(
                  onClick = { viewModel.cancelRun(owner, repo, runId) },
                  style = GlassButtonStyle.DANGER,
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                  Text("Cancel")
                }
                GlassButton(
                  onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                      notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    viewModel.monitorRunCompletion(context, owner, repo, runId)
                  },
                  style = GlassButtonStyle.SECONDARY,
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                  Text("Notify Me")
                }
              } else {
                GlassButton(
                  onClick = { viewModel.rerun(owner, repo, runId, failedOnly = false) },
                  style = GlassButtonStyle.SECONDARY,
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                  Text("Re-run All")
                }
                if (run.conclusion == "failure") {
                  GlassButton(
                    onClick = { viewModel.rerun(owner, repo, runId, failedOnly = true) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Re-run Failed")
                  }
                }
              }
            }
          }
        }

        // Artifacts (APK download & install!)
        if (bundle.artifacts.isNotEmpty()) {
          item {
            Text("Artifacts (${bundle.artifacts.size})", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
          }
          items(bundle.artifacts, key = { it.id }) { artifact ->
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 700.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(artifact.name, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                  Text(
                    text =
                      if (artifact.expired) "Expired"
                      else "${TimeUtils.formatBytes(artifact.sizeInBytes)} • ${TimeUtils.relativeTime(artifact.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                  )
                }
                if (!artifact.expired) {
                  val isDownloading = state.downloadingArtifactId == artifact.id
                  GlassButton(
                    onClick = {
                      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                      }
                      viewModel.downloadArtifact(context, owner, repo, artifact.id, artifact.name)
                    },
                    enabled = !isDownloading,
                    modifier = Modifier.testTag("download_artifact_${artifact.id}"),
                  ) {
                    if (isDownloading) {
                      CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                      Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Text(if (isDownloading) "Saving..." else "Download")
                  }
                }
              }
            }
          }
        }

        // Jobs & Steps
        item {
          Text("Jobs (${bundle.jobs.size})", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
        }
        items(bundle.jobs, key = { it.id }) { job ->
          GlassCard(
            onClick = { viewModel.loadJobLogs(owner, repo, job.id) },
            modifier = Modifier.fillMaxWidth().widthIn(max = 700.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              RunStatusIcon(status = job.status, conclusion = job.conclusion)
              Column(modifier = Modifier.weight(1f)) {
                Text(job.name, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Text("${job.steps.size} steps • Tap for logs", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
              }
              Icon(Icons.Filled.Terminal, contentDescription = "View logs", tint = tokens.accent.primary)
            }
            if (job.steps.isNotEmpty()) {
              Spacer(modifier = Modifier.height(8.dp))
              job.steps.take(8).forEach { step ->
                Row(
                  modifier = Modifier.padding(vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  RunStatusIcon(status = step.status, conclusion = step.conclusion, modifier = Modifier.size(14.dp))
                  Text(
                    text = step.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  // Searchable, Auto-scrolling Job Logs Dialog
  if (state.selectedJobId != null) {
    GlassDialog(onDismissRequest = viewModel::closeLogs, title = "Job Logs") {
      Column(
        modifier = Modifier.fillMaxWidth().height(460.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          GlassTextField(
            value = state.logSearchQuery,
            onValueChange = viewModel::setLogSearchQuery,
            placeholder = "Search logs...",
            leadingIcon = Icons.Filled.Search,
            showClearButton = true,
            modifier = Modifier.weight(1f),
          )
          GlassChip(
            label = "Auto",
            selected = state.autoScrollLogs,
            onClick = viewModel::toggleAutoScrollLogs,
          )
        }

        if (state.isLoadingLogs) {
          GlassShimmerBox(height = 300.dp)
        } else {
          val lines =
            remember(state.jobLogs, state.logSearchQuery) {
              val all = state.jobLogs.orEmpty().lines()
              if (state.logSearchQuery.isBlank()) all
              else all.filter { it.contains(state.logSearchQuery, ignoreCase = true) }
            }
          val listState = rememberLazyListState()
          LaunchedEffect(lines.size, state.autoScrollLogs) {
            if (state.autoScrollLogs && lines.isNotEmpty()) {
              listState.animateScrollToItem(lines.lastIndex)
            }
          }
          GlassSurface(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            solidForCode = true,
            shape = RoundedCornerShape(16.dp),
          ) {
            LazyColumn(
              state = listState,
              contentPadding = PaddingValues(10.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              items(lines) { line ->
                Text(
                  text = line,
                  fontFamily = CodeFontFamily,
                  fontSize = 11.sp,
                  color =
                    when {
                      line.contains("error", ignoreCase = true) -> GitHubColors.ClosedRed
                      line.contains("warn", ignoreCase = true) -> GitHubColors.PendingAmber
                      else -> tokens.textSecondary
                    },
                )
              }
            }
          }
        }

        GlassButton(
          onClick = viewModel::closeLogs,
          style = GlassButtonStyle.SECONDARY,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Close Logs")
        }
      }
    }
  }
}
