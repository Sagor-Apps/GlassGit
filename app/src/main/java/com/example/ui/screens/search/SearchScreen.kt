package com.example.ui.screens.search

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import coil.compose.AsyncImage
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassChip
import com.example.ui.components.glass.GlassEmptyState
import com.example.ui.components.glass.GlassErrorState
import com.example.ui.components.glass.GlassShimmerBox
import com.example.ui.components.glass.GlassTextField
import com.example.ui.components.glass.GlassTopBar
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens

@Composable
fun SearchScreen(
  onBack: () -> Unit,
  onOpenRepo: (owner: String, repo: String) -> Unit,
  onOpenUser: (username: String) -> Unit,
  onOpenFile: (owner: String, repo: String, branch: String, path: String) -> Unit,
  viewModel: SearchViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val history by viewModel.recentHistory.collectAsStateWithLifecycle()
  val pagedRepos = viewModel.pagedRepos.collectAsLazyPagingItems()
  val pagedUsers = viewModel.pagedUsers.collectAsLazyPagingItems()
  val tokens = LocalGlassTokens.current

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(title = "Search GitHub", onBackClick = onBack)

    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassTextField(
          value = state.inputQuery,
          onValueChange = viewModel::onQueryChange,
          placeholder = "Search repos, users, code, issues...",
          leadingIcon = Icons.Filled.Search,
          showClearButton = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(SearchTab.entries) { tab ->
            GlassChip(
              label = tab.label,
              selected = state.activeTab == tab,
              onClick = { viewModel.setTab(tab) },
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
      if (state.submittedQuery.isBlank()) {
        if (history.isNotEmpty()) {
          item {
            Text(
              text = "Recent Searches",
              style = MaterialTheme.typography.titleSmall,
              color = tokens.textPrimary,
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            )
          }
          items(history, key = { it.query }) { entry ->
            GlassCard(
              onClick = { viewModel.submitSearch(entry.query) },
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(Icons.Filled.History, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                Text(entry.query, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                IconButton(onClick = { viewModel.deleteHistoryItem(entry.query) }) {
                  Icon(Icons.Filled.Close, contentDescription = "Delete", tint = tokens.textMuted, modifier = Modifier.size(16.dp))
                }
              }
            }
          }
        } else {
          item {
            GlassEmptyState(
              title = "Search GitHub",
              subtitle = "Type a query above and press Search to explore repositories, developers, code, and issues.",
              icon = Icons.Filled.Search,
              modifier = Modifier.widthIn(max = 680.dp),
            )
          }
        }
      } else {
        when (state.activeTab) {
          SearchTab.REPOS -> {
            if (pagedRepos.loadState.refresh is LoadState.Loading && pagedRepos.itemCount == 0) {
              items(4) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 84.dp) }
            } else if (pagedRepos.itemCount == 0) {
              item {
                GlassEmptyState("No repositories found", "Try broader keywords.", icon = Icons.Outlined.SearchOff, modifier = Modifier.widthIn(max = 680.dp))
              }
            } else {
              items(pagedRepos.itemCount, key = { idx -> pagedRepos[idx]?.id ?: idx }) { idx ->
                val repo = pagedRepos[idx] ?: return@items
                GlassCard(
                  onClick = { onOpenRepo(repo.ownerLogin, repo.name) },
                  modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                ) {
                  Text(repo.fullName, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                  if (!repo.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(repo.description, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = GitHubColors.PendingAmber, modifier = Modifier.size(14.dp))
                    Text("${repo.stargazersCount}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    repo.language?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.accent.primary) }
                  }
                }
              }
            }
          }
          SearchTab.USERS -> {
            if (pagedUsers.loadState.refresh is LoadState.Loading && pagedUsers.itemCount == 0) {
              items(4) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 72.dp) }
            } else if (pagedUsers.itemCount == 0) {
              item {
                GlassEmptyState("No users found", "Check username spelling.", icon = Icons.Outlined.SearchOff, modifier = Modifier.widthIn(max = 680.dp))
              }
            } else {
              items(pagedUsers.itemCount, key = { idx -> pagedUsers[idx]?.id ?: idx }) { idx ->
                val user = pagedUsers[idx] ?: return@items
                GlassCard(
                  onClick = { onOpenUser(user.login) },
                  modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AsyncImage(model = user.avatarUrl, contentDescription = user.login, modifier = Modifier.size(40.dp).clip(CircleShape))
                    Column {
                      Text("@${user.login}", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                      Text(user.type, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    }
                  }
                }
              }
            }
          }
          SearchTab.CODE -> {
            if (state.isLoadingExtra) {
              items(4) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 76.dp) }
            } else if (state.errorMessage != null) {
              item {
                GlassErrorState(state.errorMessage!!, onRetry = { viewModel.submitSearch() }, modifier = Modifier.widthIn(max = 680.dp))
              }
            } else if (state.codeResults.isEmpty()) {
              item {
                GlassEmptyState("No code matches", "Try another symbol or filename.", icon = Icons.Outlined.SearchOff, modifier = Modifier.widthIn(max = 680.dp))
              }
            } else {
              items(state.codeResults, key = { "${it.repository.fullName}/${it.path}/${it.sha}" }) { code ->
                val parts = code.repository.fullName.split("/")
                GlassCard(
                  onClick = {
                    if (parts.size == 2) onOpenFile(parts[0], parts[1], "HEAD", code.path)
                  },
                  modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                ) {
                  Text(code.repository.fullName, style = MaterialTheme.typography.labelSmall, color = tokens.accent.primary)
                  Text(code.path, style = MaterialTheme.typography.titleSmall, fontFamily = CodeFontFamily, color = tokens.textPrimary)
                }
              }
            }
          }
          SearchTab.ISSUES -> {
            if (state.isLoadingExtra) {
              items(4) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 76.dp) }
            } else if (state.errorMessage != null) {
              item {
                GlassErrorState(state.errorMessage!!, onRetry = { viewModel.submitSearch() }, modifier = Modifier.widthIn(max = 680.dp))
              }
            } else if (state.issueResults.isEmpty()) {
              item {
                GlassEmptyState("No matching issues", "Try another keyword.", icon = Icons.Outlined.SearchOff, modifier = Modifier.widthIn(max = 680.dp))
              }
            } else {
              items(state.issueResults, key = { it.id }) { issue ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                  Text("#${issue.number} • ${issue.state.uppercase()}", style = MaterialTheme.typography.labelSmall, color = GitHubColors.OpenGreen)
                  Text(issue.title, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                  Text("by @${issue.authorLogin}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                }
              }
            }
          }
        }
      }
    }
  }
}
