package com.example.ui.screens.repos

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.data.repository.GitHubRepository
import com.example.data.repository.RepoDetailBundle
import com.example.ui.navigation.AppRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RepoDetailUiState(
  val isLoading: Boolean = true,
  val bundle: RepoDetailBundle? = null,
  val errorMessage: String? = null,
  val actionFeedback: String? = null,
  val isDeleted: Boolean = false,
)

@HiltViewModel
class RepoDetailViewModel @Inject constructor(
  savedStateHandle: SavedStateHandle,
  private val repository: GitHubRepository,
) : ViewModel() {

  private val route = savedStateHandle.toRoute<AppRoute.RepoDetail>()
  val owner: String = route.owner
  val repoName: String = route.repo

  private val _uiState = MutableStateFlow(RepoDetailUiState())
  val uiState: StateFlow<RepoDetailUiState> = _uiState.asStateFlow()

  init {
    load()
  }

  fun load() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = it.bundle == null, errorMessage = null) }
      repository
        .getRepoDetailBundle(owner, repoName)
        .onSuccess { bundle ->
          _uiState.update { it.copy(isLoading = false, bundle = bundle, errorMessage = null) }
        }
        .onFailure { err ->
          val cached = repository.getCachedRepo(owner, repoName)
          if (cached != null && _uiState.value.bundle == null) {
            _uiState.update {
              it.copy(
                isLoading = false,
                bundle =
                  RepoDetailBundle(
                    repo = cached,
                    readmeMarkdown = null,
                    languages = emptyMap(),
                    isStarred = false,
                    isWatching = false,
                    branches = listOf(cached.defaultBranch),
                    tags = emptyList(),
                    releases = emptyList(),
                    contributors = emptyList(),
                  ),
                actionFeedback = "Loaded cached details (offline).",
              )
            }
          } else {
            _uiState.update {
              it.copy(isLoading = false, errorMessage = repository.friendlyMessage(err).message)
            }
          }
        }
    }
  }

  fun toggleStar() {
    val current = _uiState.value.bundle ?: return
    val nextStar = !current.isStarred
    viewModelScope.launch {
      repository
        .setStarred(owner, repoName, nextStar)
        .onSuccess {
          val delta = if (nextStar) 1 else -1
          _uiState.update {
            it.copy(
              bundle =
                current.copy(
                  isStarred = nextStar,
                  repo = current.repo.copy(stargazersCount = (current.repo.stargazersCount + delta).coerceAtLeast(0)),
                ),
              actionFeedback = if (nextStar) "Starred repository" else "Unstarred repository",
            )
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(actionFeedback = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun toggleWatch() {
    val current = _uiState.value.bundle ?: return
    val nextWatch = !current.isWatching
    viewModelScope.launch {
      repository
        .setWatching(owner, repoName, nextWatch)
        .onSuccess {
          _uiState.update {
            it.copy(
              bundle = current.copy(isWatching = nextWatch),
              actionFeedback = if (nextWatch) "Watching repository" else "Stopped watching",
            )
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(actionFeedback = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun forkRepo(onForked: (String, String) -> Unit) {
    viewModelScope.launch {
      repository
        .forkRepo(owner, repoName)
        .onSuccess { forked ->
          _uiState.update { it.copy(actionFeedback = "Forked to ${forked.fullName}") }
          onForked(forked.ownerLogin, forked.name)
        }
        .onFailure { err ->
          _uiState.update { it.copy(actionFeedback = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun deleteRepo() {
    viewModelScope.launch {
      repository
        .deleteRepo(owner, repoName)
        .onSuccess { _uiState.update { it.copy(isDeleted = true) } }
        .onFailure { err ->
          _uiState.update { it.copy(actionFeedback = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun clearFeedback() {
    _uiState.update { it.copy(actionFeedback = null) }
  }
}
