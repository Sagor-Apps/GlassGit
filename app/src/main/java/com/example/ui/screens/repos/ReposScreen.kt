package com.example.ui.screens.repos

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.data.paging.RepoTab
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
fun ReposScreen(
  onOpenRepo: (owner: String, repo: String) -> Unit,
  viewModel: ReposViewModel = hiltViewModel(),
) {
  val filter by viewModel.filterState.collectAsStateWithLifecycle()
  val orgs by viewModel.orgs.collectAsStateWithLifecycle()
  val createError by viewModel.createResult.collectAsStateWithLifecycle()
  val isCreating by viewModel.isCreating.collectAsStateWithLifecycle()
  val pagingItems = viewModel.pagedRepos.collectAsLazyPagingItems()
  val tokens = LocalGlassTokens.current

  var showCreateDialog by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(
      title = "Repositories",
      subtitle =
        when (filter.tab) {
          RepoTab.OWN -> "Your repositories"
          RepoTab.STARRED -> "Starred repositories"
          RepoTab.ORG -> filter.selectedOrg?.let { "Org: $it" } ?: "Organizations"
        },
      actions = {
        GlassIconButton(
          onClick = {
            viewModel.clearCreateError()
            showCreateDialog = true
          },
          icon = Icons.Filled.Add,
          contentDescription = "Create repository",
          modifier = Modifier.testTag("create_repo_button"),
        )
      },
    )

    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        GlassTextField(
          value = filter.searchQuery,
          onValueChange = viewModel::setSearchQuery,
          placeholder = "Filter repositories...",
          leadingIcon = Icons.Filled.Search,
          showClearButton = true,
          modifier = Modifier.testTag("repos_filter_input"),
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            GlassChip(
              label = "Own",
              selected = filter.tab == RepoTab.OWN,
              onClick = { viewModel.setTab(RepoTab.OWN) },
            )
          }
          item {
            GlassChip(
              label = "Starred",
              selected = filter.tab == RepoTab.STARRED,
              onClick = { viewModel.setTab(RepoTab.STARRED) },
            )
          }
          item {
            GlassChip(
              label = "Orgs",
              selected = filter.tab == RepoTab.ORG,
              onClick = { viewModel.setTab(RepoTab.ORG) },
            )
          }
          items(RepoVisibilityFilter.entries) { vis ->
            GlassChip(
              label = vis.label,
              selected = filter.visibility == vis,
              onClick = { viewModel.setVisibilityFilter(vis) },
            )
          }
          items(RepoSortOption.entries.filter { it != RepoSortOption.STARS }) { sort ->
            GlassChip(
              label = "Sort: ${sort.label}",
              selected = filter.sortOption == sort,
              onClick = { viewModel.setSortOption(sort) },
            )
          }
        }

        if (filter.tab == RepoTab.ORG && orgs.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(orgs, key = { it.id }) { org ->
              GlassChip(
                label = org.login,
                selected = filter.selectedOrg == org.login,
                onClick = { viewModel.setSelectedOrg(org.login) },
              )
            }
          }
        }
      }
    }

    val isRefreshing = pagingItems.loadState.refresh is LoadState.Loading && pagingItems.itemCount > 0
    PullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = { pagingItems.refresh() },
      modifier = Modifier.fillMaxSize(),
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        when (val refreshState = pagingItems.loadState.refresh) {
          is LoadState.Loading if pagingItems.itemCount == 0 -> {
            items(5) {
              GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 96.dp)
            }
          }
          is LoadState.Error if pagingItems.itemCount == 0 -> {
            item {
              GlassErrorState(
                message = refreshState.error.localizedMessage ?: "Failed to load repositories.",
                onRetry = { pagingItems.retry() },
                modifier = Modifier.widthIn(max = 680.dp),
              )
            }
          }
          else -> {
            if (pagingItems.itemCount == 0) {
              item {
                GlassEmptyState(
                  title = "No matching repositories",
                  subtitle = "Try adjusting your search or filter chips, or create a new repository.",
                  icon = Icons.Outlined.FolderOpen,
                  actionLabel = "Create Repo",
                  onAction = { showCreateDialog = true },
                  modifier = Modifier.widthIn(max = 680.dp),
                )
              }
            } else {
              items(pagingItems.itemCount, key = { idx -> pagingItems[idx]?.id ?: idx }) { idx ->
                val repo = pagingItems[idx] ?: return@items
                GlassCard(
                  onClick = { onOpenRepo(repo.ownerLogin, repo.name) },
                  modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = repo.fullName,
                      style = MaterialTheme.typography.titleMedium,
                      color = tokens.textPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    if (repo.isPrivate) {
                      Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Private",
                        tint = GitHubColors.PendingAmber,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                    if (repo.isFork) {
                      Icon(
                        imageVector = Icons.Filled.CallSplit,
                        contentDescription = "Fork",
                        tint = tokens.textMuted,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }

                  if (!repo.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = repo.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = tokens.textSecondary,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }

                  Spacer(modifier = Modifier.height(10.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      if (!repo.language.isNullOrBlank()) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                          Box(
                            modifier =
                              Modifier.size(9.dp)
                                .clip(CircleShape)
                                .background(GitHubColors.languageColor(repo.language))
                          )
                          Text(
                            text = repo.language,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                          )
                        }
                      }
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Star,
                          contentDescription = null,
                          tint = GitHubColors.PendingAmber,
                          modifier = Modifier.size(14.dp),
                        )
                        Text(
                          text = "${repo.stargazersCount}",
                          style = MaterialTheme.typography.labelSmall,
                          color = tokens.textSecondary,
                        )
                      }
                      Text(
                        text = "${repo.forksCount} forks",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                      )
                    }
                    Text(
                      text = TimeUtils.relativeTime(repo.updatedAt),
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

  if (showCreateDialog) {
    CreateRepoDialog(
      isCreating = isCreating,
      errorMessage = createError,
      onDismiss = { showCreateDialog = false },
      onCreate = { name, desc, isPrivate ->
        viewModel.createRepo(name, desc, isPrivate) { created ->
          showCreateDialog = false
          onOpenRepo(created.ownerLogin, created.name)
        }
      },
    )
  }
}

@Composable
private fun CreateRepoDialog(
  isCreating: Boolean,
  errorMessage: String?,
  onDismiss: () -> Unit,
  onCreate: (name: String, description: String, isPrivate: Boolean) -> Unit,
) {
  val tokens = LocalGlassTokens.current
  var name by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var isPrivate by remember { mutableStateOf(false) }

  GlassDialog(onDismissRequest = onDismiss, title = "New Repository") {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      GlassTextField(
        value = name,
        onValueChange = { name = it },
        label = "Repository name",
        placeholder = "my-awesome-project",
        errorMessage = errorMessage,
      )
      GlassTextField(
        value = description,
        onValueChange = { description = it },
        label = "Description (optional)",
        placeholder = "Short summary...",
        singleLine = false,
        minLines = 2,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Private repository", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
          Text("Only visible to you and collaborators", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
        }
        Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
      ) {
        GlassButton(onClick = onDismiss, style = GlassButtonStyle.SECONDARY) { Text("Cancel") }
        GlassButton(
          onClick = { onCreate(name, description, isPrivate) },
          enabled = !isCreating && name.isNotBlank(),
        ) {
          Text(if (isCreating) "Creating..." else "Create")
        }
      }
    }
  }
}
