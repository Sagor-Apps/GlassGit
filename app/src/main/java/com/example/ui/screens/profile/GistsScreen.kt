package com.example.ui.screens.profile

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonStyle
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassDialog
import com.example.ui.components.glass.GlassEmptyState
import com.example.ui.components.glass.GlassErrorState
import com.example.ui.components.glass.GlassIconButton
import com.example.ui.components.glass.GlassShimmerBox
import com.example.ui.components.glass.GlassTextField
import com.example.ui.components.glass.GlassTopBar
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.LocalGlassTokens
import com.example.util.TimeUtils

@Composable
fun GistsScreen(
  onBack: () -> Unit,
  viewModel: ProfileViewModel = hiltViewModel(),
) {
  val state by viewModel.gistsState.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current
  var showCreateGist by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    viewModel.loadGists()
  }

  Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
    GlassTopBar(
      title = "Gists",
      onBackClick = onBack,
      actions = {
        GlassIconButton(
          onClick = { showCreateGist = true },
          icon = Icons.Filled.Add,
          contentDescription = "New Gist",
        )
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (!state.actionMessage.isNullOrBlank()) {
        item {
          GlassCard(onClick = viewModel::clearMessage, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
            Text(state.actionMessage!!, style = MaterialTheme.typography.bodySmall, color = tokens.accent.primary)
          }
        }
      }

      if (state.isLoading) {
        items(4) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 84.dp) }
      } else if (state.errorMessage != null) {
        item {
          GlassErrorState(
            message = state.errorMessage!!,
            onRetry = viewModel::loadGists,
            modifier = Modifier.widthIn(max = 680.dp),
          )
        }
      } else if (state.gists.isEmpty()) {
        item {
          GlassEmptyState(
            title = "No Gists",
            subtitle = "Create a snippet to share code quickly from your phone.",
            icon = Icons.Outlined.Code,
            actionLabel = "Create Gist",
            onAction = { showCreateGist = true },
            modifier = Modifier.widthIn(max = 680.dp),
          )
        }
      } else {
        items(state.gists, key = { it.id }) { gist ->
          val firstFile = gist.files.values.firstOrNull()
          GlassCard(
            onClick = { viewModel.openGistDetail(gist.id) },
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = firstFile?.filename ?: gist.id,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = CodeFontFamily,
                color = tokens.textPrimary,
              )
              Text(
                text = if (gist.isPublic) "Public" else "Secret",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.accent.primary,
              )
            }
            if (!gist.description.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(gist.description, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "${gist.files.size} file(s) • ${TimeUtils.relativeTime(gist.updatedAt)}",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.textMuted,
            )
          }
        }
      }
    }
  }

  if (showCreateGist) {
    var desc by remember { mutableStateOf("") }
    var filename by remember { mutableStateOf("snippet.kt") }
    var content by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(false) }

    GlassDialog(onDismissRequest = { showCreateGist = false }, title = "Create Gist") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassTextField(value = filename, onValueChange = { filename = it }, label = "Filename", monospace = true)
        GlassTextField(value = desc, onValueChange = { desc = it }, label = "Description")
        GlassTextField(
          value = content,
          onValueChange = { content = it },
          label = "Content",
          singleLine = false,
          minLines = 4,
          maxLines = 8,
          monospace = true,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Public gist", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
          Switch(checked = isPublic, onCheckedChange = { isPublic = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
          GlassButton(onClick = { showCreateGist = false }, style = GlassButtonStyle.SECONDARY) { Text("Cancel") }
          GlassButton(
            onClick = {
              showCreateGist = false
              viewModel.createGist(desc, filename, content, isPublic)
            },
            enabled = filename.isNotBlank() && content.isNotBlank(),
          ) { Text("Create") }
        }
      }
    }
  }

  state.selectedGist?.let { gist ->
    val first = gist.files.values.firstOrNull()
    var desc by remember(gist.id) { mutableStateOf(gist.description.orEmpty()) }
    var content by remember(gist.id) { mutableStateOf(first?.content.orEmpty()) }
    val filename = first?.filename ?: "snippet.txt"

    GlassDialog(onDismissRequest = viewModel::closeGistDetail, title = filename) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassTextField(value = desc, onValueChange = { desc = it }, label = "Description")
        GlassTextField(
          value = content,
          onValueChange = { content = it },
          label = "Content",
          singleLine = false,
          minLines = 6,
          maxLines = 10,
          monospace = true,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
          GlassButton(onClick = viewModel::closeGistDetail, style = GlassButtonStyle.SECONDARY) { Text("Close") }
          GlassButton(
            onClick = { viewModel.updateGist(gist.id, desc, filename, content) },
            enabled = content.isNotBlank(),
          ) { Text("Save Gist") }
        }
      }
    }
  }
}
