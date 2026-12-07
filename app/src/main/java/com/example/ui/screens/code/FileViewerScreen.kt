package com.example.ui.screens.code

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.WrapText
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonStyle
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassChip
import com.example.ui.components.glass.GlassConfirmDialog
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
import com.example.util.MarkdownText
import com.example.util.SyntaxHighlighter

private val IMAGE_EXTS = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp")

@Composable
fun FileViewerScreen(
  owner: String,
  repo: String,
  branch: String,
  path: String,
  startInEdit: Boolean,
  onBack: () -> Unit,
  onOpenFileCommits: (owner: String, repo: String, branch: String, path: String) -> Unit,
  viewModel: CodeViewModel = hiltViewModel(),
) {
  val state by viewModel.fileState.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current

  var showCommitDialog by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var showDiscardDialog by remember { mutableStateOf(false) }

  val handleBackOrExitEdit: () -> Unit = {
    if (state.isEditing) {
      if (state.editedText != state.originalText) {
        showDiscardDialog = true
      } else {
        viewModel.setEditing(false)
      }
    } else {
      onBack()
    }
  }

  BackHandler(enabled = state.isEditing, onBack = handleBackOrExitEdit)

  LaunchedEffect(owner, repo, branch, path) {
    viewModel.loadFile(owner, repo, branch, path, startInEdit)
  }

  LaunchedEffect(state.deleted) {
    if (state.deleted) onBack()
  }

  val fileName = path.substringAfterLast('/')
  val ext = fileName.substringAfterLast('.', "")
  val isImage = ext.lowercase() in IMAGE_EXTS
  val isMarkdown = ext.lowercase() in setOf("md", "markdown")

  Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
    GlassTopBar(
      title = fileName,
      subtitle = "$branch • $path",
      onBackClick = handleBackOrExitEdit,
      actions = {
        if (!isImage && !state.isLoading && state.errorMessage == null) {
          if (state.isEditing) {
            GlassIconButton(
              onClick = { showCommitDialog = true },
              icon = Icons.Filled.Check,
              contentDescription = "Commit changes",
              tint = GitHubColors.OpenGreen,
              modifier = Modifier.testTag("file_commit_button"),
            )
          } else {
            GlassIconButton(
              onClick = { viewModel.setEditing(true) },
              icon = Icons.Filled.Edit,
              contentDescription = "Edit file",
              modifier = Modifier.testTag("file_edit_button"),
            )
          }
          GlassIconButton(
            onClick = { showDeleteDialog = true },
            icon = Icons.Filled.DeleteOutline,
            contentDescription = "Delete file",
            tint = GitHubColors.ClosedRed,
          )
        }
        GlassIconButton(
          onClick = { onOpenFileCommits(owner, repo, state.branch, path) },
          icon = Icons.Filled.History,
          contentDescription = "File commit history",
        )
      },
    )

    if (!isImage && !state.isLoading && state.errorMessage == null) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        GlassChip(
          label = if (state.wordWrap) "Wrap: On" else "Wrap: Off",
          selected = state.wordWrap,
          onClick = viewModel::toggleWordWrap,
          leadingIcon = Icons.Filled.WrapText,
        )
        if (isMarkdown && !state.isEditing) {
          GlassChip(
            label = if (state.isMarkdownPreview) "Preview" else "Source",
            selected = state.isMarkdownPreview,
            onClick = viewModel::toggleMarkdownPreview,
            leadingIcon = Icons.Filled.Preview,
          )
        }
        Spacer(modifier = Modifier.weight(1f))
        GlassIconButton(
          onClick = { viewModel.zoomFont(-1) },
          icon = Icons.Filled.ZoomOut,
          contentDescription = "Zoom out",
        )
        Text("${state.fontSizeSp}sp", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        GlassIconButton(
          onClick = { viewModel.zoomFont(1) },
          icon = Icons.Filled.ZoomIn,
          contentDescription = "Zoom in",
        )
      }
    }

    if (!state.actionMessage.isNullOrBlank()) {
      GlassCard(
        onClick = viewModel::clearFileMessage,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
      ) {
        Text(state.actionMessage!!, style = MaterialTheme.typography.bodySmall, color = tokens.accent.primary)
      }
    }

    Box(
      modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      when {
        state.isLoading -> {
          Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            GlassShimmerBox(height = 240.dp)
            GlassShimmerBox(height = 140.dp)
          }
        }
        state.errorMessage != null -> {
          GlassErrorState(
            message = state.errorMessage!!,
            onRetry = { viewModel.loadFile(owner, repo, branch, path, startInEdit) },
            modifier = Modifier.widthIn(max = 680.dp),
          )
        }
        isImage -> {
          GlassSurface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            solidForCode = true,
            shape = RoundedCornerShape(24.dp),
          ) {
            AsyncImage(
              model = state.item?.downloadUrl,
              contentDescription = fileName,
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
          }
        }
        state.isEditing -> {
          GlassSurface(
            modifier = Modifier.fillMaxSize().widthIn(max = 820.dp),
            solidForCode = true,
            shape = RoundedCornerShape(22.dp),
          ) {
            BasicTextField(
              value = state.editedText,
              onValueChange = viewModel::onEditedTextChange,
              cursorBrush = SolidColor(tokens.accent.primary),
              textStyle =
                TextStyle(
                  fontFamily = CodeFontFamily,
                  fontSize = state.fontSizeSp.sp,
                  lineHeight = (state.fontSizeSp + 6).sp,
                  color = tokens.textPrimary,
                ),
              modifier =
                Modifier.fillMaxSize()
                  .verticalScroll(rememberScrollState())
                  .then(if (!state.wordWrap) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                  .padding(14.dp)
                  .testTag("code_editor_textfield"),
            )
          }
        }
        state.isMarkdownPreview && isMarkdown -> {
          GlassSurface(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
            solidForCode = true,
            shape = RoundedCornerShape(22.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            ) {
              MarkdownText(markdown = state.originalText)
            }
          }
        }
        else -> {
          val lines = remember(state.originalText) { state.originalText.lines() }
          GlassSurface(
            modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
            solidForCode = true,
            shape = RoundedCornerShape(22.dp),
          ) {
            val hScroll = rememberScrollState()
            LazyColumn(
              modifier =
                Modifier.fillMaxSize()
                  .then(if (!state.wordWrap) Modifier.horizontalScroll(hScroll) else Modifier),
              contentPadding = PaddingValues(12.dp),
            ) {
              itemsIndexed(lines) { idx, line ->
                val highlighted =
                  remember(line, ext, tokens.isDark) {
                    SyntaxHighlighter.highlightLine(line, ext, tokens.isDark)
                  }
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  Text(
                    text = "${idx + 1}",
                    fontFamily = CodeFontFamily,
                    fontSize = (state.fontSizeSp - 1).sp,
                    color = tokens.textMuted,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(38.dp).padding(end = 10.dp),
                  )
                  Text(
                    text = highlighted,
                    fontFamily = CodeFontFamily,
                    fontSize = state.fontSizeSp.sp,
                    lineHeight = (state.fontSizeSp + 5).sp,
                    softWrap = state.wordWrap,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCommitDialog) {
    CommitEditDialog(
      branches = state.branches.ifEmpty { listOf(state.branch) },
      defaultBranch = state.branch,
      defaultMessage = "Update $fileName",
      isCommitting = state.isCommitting,
      onDismiss = { showCommitDialog = false },
      onCommit = { msg, targetBranch ->
        showCommitDialog = false
        viewModel.commitFileEdits(msg, targetBranch)
      },
    )
  }

  if (showDeleteDialog) {
    GlassConfirmDialog(
      title = "Delete $fileName?",
      message = "This will commit the deletion of $path on branch ${state.branch}.",
      confirmLabel = "Delete & Commit",
      destructive = true,
      onConfirm = {
        showDeleteDialog = false
        viewModel.deleteCurrentFile("Delete $fileName")
      },
      onDismiss = { showDeleteDialog = false },
    )
  }

  if (showDiscardDialog) {
    GlassConfirmDialog(
      title = "Discard unsaved edits?",
      message = "You have uncommitted changes in $fileName.",
      confirmLabel = "Discard",
      destructive = true,
      onConfirm = {
        showDiscardDialog = false
        viewModel.setEditing(false)
      },
      onDismiss = { showDiscardDialog = false },
    )
  }
}

@Composable
private fun CommitEditDialog(
  branches: List<String>,
  defaultBranch: String,
  defaultMessage: String,
  isCommitting: Boolean,
  onDismiss: () -> Unit,
  onCommit: (message: String, branch: String) -> Unit,
) {
  var message by remember { mutableStateOf(defaultMessage) }
  var selectedBranch by remember { mutableStateOf(defaultBranch) }

  GlassDialog(onDismissRequest = onDismiss, title = "Commit Changes") {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      GlassTextField(
        value = message,
        onValueChange = { message = it },
        label = "Commit message",
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(branches) { b ->
          GlassChip(label = b, selected = selectedBranch == b, onClick = { selectedBranch = b })
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
      ) {
        GlassButton(onClick = onDismiss, style = GlassButtonStyle.SECONDARY) { Text("Cancel") }
        GlassButton(
          onClick = { onCommit(message.ifBlank { defaultMessage }, selectedBranch) },
          enabled = !isCommitting,
        ) {
          Text(if (isCommitting) "Committing..." else "Commit")
        }
      }
    }
  }
}
