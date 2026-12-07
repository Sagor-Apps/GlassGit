package com.example.ui.screens.code

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.FolderOpen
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
fun CodeBrowserScreen(
  owner: String,
  repo: String,
  initialBranch: String,
  initialPath: String,
  onBack: () -> Unit,
  onOpenFile: (owner: String, repo: String, branch: String, path: String) -> Unit,
  onOpenCommits: (owner: String, repo: String, branch: String, path: String) -> Unit,
  viewModel: CodeViewModel = hiltViewModel(),
) {
  val state by viewModel.browserState.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current

  var showBranchPicker by remember { mutableStateOf(false) }
  var showCreateFileDialog by remember { mutableStateOf(false) }
  var pendingUploadUri by remember { mutableStateOf<Uri?>(null) }

  val uploadPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) pendingUploadUri = uri
    }

  LaunchedEffect(owner, repo, initialBranch, initialPath) {
    viewModel.initBrowser(owner, repo, initialBranch, initialPath)
  }

  BackHandler(enabled = state.currentPath.isNotBlank()) {
    val parent = state.currentPath.substringBeforeLast('/', missingDelimiterValue = "")
    viewModel.navigateToPath(parent)
  }

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(
      title = repo,
      subtitle = "Branch: ${state.branch}",
      onBackClick = {
        if (state.currentPath.isNotBlank()) {
          val parent = state.currentPath.substringBeforeLast('/', missingDelimiterValue = "")
          viewModel.navigateToPath(parent)
        } else {
          onBack()
        }
      },
      actions = {
        GlassIconButton(
          onClick = { showBranchPicker = true },
          icon = Icons.Filled.AccountTree,
          contentDescription = "Switch branch",
        )
        GlassIconButton(
          onClick = { onOpenCommits(owner, repo, state.branch, state.currentPath) },
          icon = Icons.Filled.History,
          contentDescription = "Commit history",
        )
        GlassIconButton(
          onClick = { uploadPicker.launch(arrayOf("*/*")) },
          icon = Icons.Filled.UploadFile,
          contentDescription = "Upload file",
        )
        GlassIconButton(
          onClick = { showCreateFileDialog = true },
          icon = Icons.Filled.Add,
          contentDescription = "New file",
          modifier = Modifier.testTag("code_new_file_button"),
        )
      },
    )

    // Breadcrumbs
    val segments = remember(state.currentPath) {
      state.currentPath.split('/').filter { it.isNotBlank() }
    }
    LazyRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      item {
        GlassChip(
          label = "root",
          selected = segments.isEmpty(),
          onClick = { viewModel.navigateToPath("") },
        )
      }
      items(segments.size) { index ->
        val pathUpTo = segments.take(index + 1).joinToString("/")
        GlassChip(
          label = segments[index],
          selected = index == segments.lastIndex,
          onClick = { viewModel.navigateToPath(pathUpTo) },
        )
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (!state.actionMessage.isNullOrBlank()) {
        item {
          GlassCard(
            onClick = viewModel::clearBrowserMessage,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          ) {
            Text(state.actionMessage!!, style = MaterialTheme.typography.bodySmall, color = tokens.accent.primary)
          }
        }
      }

      if (state.isLoading) {
        items(6) {
          GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 60.dp)
        }
      } else if (state.errorMessage != null) {
        item {
          GlassErrorState(
            message = state.errorMessage!!,
            onRetry = viewModel::refreshDirectory,
            modifier = Modifier.widthIn(max = 680.dp),
          )
        }
      } else if (state.items.isEmpty()) {
        item {
          GlassEmptyState(
            title = "Empty directory",
            subtitle = "Create or upload a file directly into ${state.branch}.",
            icon = Icons.Outlined.FolderOpen,
            actionLabel = "New File",
            onAction = { showCreateFileDialog = true },
            modifier = Modifier.widthIn(max = 680.dp),
          )
        }
      } else {
        items(state.items, key = { it.path }) { item ->
          val isDir = item.type == "dir"
          GlassCard(
            onClick = {
              if (isDir) viewModel.navigateToPath(item.path)
              else onOpenFile(owner, repo, state.branch, item.path)
            },
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = if (isDir) Icons.Filled.Folder else Icons.Filled.Description,
                contentDescription = item.type,
                tint = if (isDir) GitHubColors.PendingAmber else tokens.accent.primary,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              if (!isDir && item.size > 0) {
                Text(
                  text = TimeUtils.formatBytes(item.size),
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

  if (showBranchPicker) {
    GlassDialog(onDismissRequest = { showBranchPicker = false }, title = "Switch Branch") {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        state.branches.forEach { b ->
          GlassCard(
            onClick = {
              showBranchPicker = false
              viewModel.switchBranch(b)
            },
            elevated = b == state.branch,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
          ) {
            Text(
              text = b,
              style = MaterialTheme.typography.bodyLarge,
              color = if (b == state.branch) tokens.accent.primary else tokens.textPrimary,
            )
          }
        }
      }
    }
  }

  if (showCreateFileDialog) {
    NewFileCommitDialog(
      branches = state.branches.ifEmpty { listOf(state.branch) },
      defaultBranch = state.branch,
      onDismiss = { showCreateFileDialog = false },
      onCommit = { fileName, content, msg, branch ->
        showCreateFileDialog = false
        viewModel.createNewFile(fileName, content, msg, branch)
      },
    )
  }

  pendingUploadUri?.let { uri ->
    UploadConfirmDialog(
      branches = state.branches.ifEmpty { listOf(state.branch) },
      defaultBranch = state.branch,
      onDismiss = { pendingUploadUri = null },
      onUpload = { msg, branch ->
        pendingUploadUri = null
        viewModel.uploadLocalFile(context, uri, msg, branch)
      },
    )
  }
}

@Composable
private fun NewFileCommitDialog(
  branches: List<String>,
  defaultBranch: String,
  onDismiss: () -> Unit,
  onCommit: (fileName: String, content: String, message: String, branch: String) -> Unit,
) {
  var fileName by remember { mutableStateOf("") }
  var content by remember { mutableStateOf("") }
  var message by remember { mutableStateOf("") }
  var branch by remember { mutableStateOf(defaultBranch) }

  GlassDialog(onDismissRequest = onDismiss, title = "Create & Commit File") {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      GlassTextField(
        value = fileName,
        onValueChange = { fileName = it },
        label = "File name",
        placeholder = "notes.md",
        monospace = true,
      )
      GlassTextField(
        value = content,
        onValueChange = { content = it },
        label = "Content",
        placeholder = "Write file content...",
        singleLine = false,
        minLines = 4,
        maxLines = 8,
        monospace = true,
      )
      GlassTextField(
        value = message,
        onValueChange = { message = it },
        label = "Commit message",
        placeholder = "Add new file",
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(branches) { b ->
          GlassChip(label = b, selected = branch == b, onClick = { branch = b })
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
      ) {
        GlassButton(onClick = onDismiss, style = GlassButtonStyle.SECONDARY) { Text("Cancel") }
        GlassButton(
          onClick = { onCommit(fileName, content, message.ifBlank { "Create $fileName" }, branch) },
          enabled = fileName.isNotBlank(),
        ) { Text("Commit") }
      }
    }
  }
}

@Composable
private fun UploadConfirmDialog(
  branches: List<String>,
  defaultBranch: String,
  onDismiss: () -> Unit,
  onUpload: (message: String, branch: String) -> Unit,
) {
  var message by remember { mutableStateOf("Upload file via GlassGit") }
  var branch by remember { mutableStateOf(defaultBranch) }

  GlassDialog(onDismissRequest = onDismiss, title = "Upload & Commit File") {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      GlassTextField(
        value = message,
        onValueChange = { message = it },
        label = "Commit message",
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(branches) { b ->
          GlassChip(label = b, selected = branch == b, onClick = { branch = b })
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
      ) {
        GlassButton(onClick = onDismiss, style = GlassButtonStyle.SECONDARY) { Text("Cancel") }
        GlassButton(onClick = { onUpload(message, branch) }) { Text("Upload & Commit") }
      }
    }
  }
}
