package com.example.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AuthRepository
import com.example.data.repository.GitHubRepository
import com.example.domain.model.GitHubGist
import com.example.domain.model.GitHubRepo
import com.example.domain.model.GitHubUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
  val isLoading: Boolean = true,
  val isOwnProfile: Boolean = true,
  val user: GitHubUser? = null,
  val repos: List<GitHubRepo> = emptyList(),
  val followers: List<GitHubUser> = emptyList(),
  val following: List<GitHubUser> = emptyList(),
  val isFollowingUser: Boolean = false,
  val errorMessage: String? = null,
  val actionMessage: String? = null,
)

data class GistsUiState(
  val isLoading: Boolean = true,
  val gists: List<GitHubGist> = emptyList(),
  val selectedGist: GitHubGist? = null,
  val errorMessage: String? = null,
  val actionMessage: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
  private val repository: GitHubRepository,
  private val authRepository: AuthRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ProfileUiState())
  val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

  private val _gistsState = MutableStateFlow(GistsUiState())
  val gistsState: StateFlow<GistsUiState> = _gistsState.asStateFlow()

  val accounts = authRepository.accounts
  val activeAccount = authRepository.activeAccount

  fun loadProfile(username: String?) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      val res =
        if (username.isNullOrBlank()) repository.getAuthenticatedUser()
        else repository.getUserProfile(username)

      res
        .onSuccess { user ->
          val ownLogin = authRepository.activeAccount.value?.login
          val isOwn = username.isNullOrBlank() || user.login.equals(ownLogin, ignoreCase = true)
          val repos =
            if (isOwn) repository.getRecentOwnRepos(10).getOrDefault(emptyList())
            else repository.getUserRepos(user.login).getOrDefault(emptyList())
          val followers = repository.getFollowers(user.login).getOrDefault(emptyList())
          val following = repository.getFollowing(user.login).getOrDefault(emptyList())
          val isFollowing = if (!isOwn) repository.isFollowingUser(user.login) else false
          _uiState.update {
            it.copy(
              isLoading = false,
              isOwnProfile = isOwn,
              user = user,
              repos = repos.sortedByDescending { r -> r.stargazersCount },
              followers = followers,
              following = following,
              isFollowingUser = isFollowing,
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(isLoading = false, errorMessage = repository.friendlyMessage(err).message)
          }
        }
    }
  }

  fun toggleFollow() {
    val user = _uiState.value.user ?: return
    val next = !_uiState.value.isFollowingUser
    viewModelScope.launch {
      repository
        .setFollowUser(user.login, next)
        .onSuccess {
          val delta = if (next) 1 else -1
          _uiState.update {
            it.copy(
              isFollowingUser = next,
              user = user.copy(followers = (user.followers + delta).coerceAtLeast(0)),
              actionMessage = if (next) "Following @${user.login}" else "Unfollowed @${user.login}",
            )
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(actionMessage = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun switchAccount(accountId: Long) {
    authRepository.switchAccount(accountId)
    loadProfile(null)
  }

  // --- Gists ---
  fun loadGists() {
    viewModelScope.launch {
      _gistsState.update { it.copy(isLoading = true, errorMessage = null) }
      repository
        .getGists()
        .onSuccess { list -> _gistsState.update { it.copy(isLoading = false, gists = list) } }
        .onFailure { err ->
          _gistsState.update {
            it.copy(isLoading = false, errorMessage = repository.friendlyMessage(err).message)
          }
        }
    }
  }

  fun openGistDetail(gistId: String) {
    viewModelScope.launch {
      repository.getGistDetail(gistId).onSuccess { gist ->
        _gistsState.update { it.copy(selectedGist = gist) }
      }
    }
  }

  fun closeGistDetail() {
    _gistsState.update { it.copy(selectedGist = null) }
  }

  fun createGist(description: String, filename: String, content: String, isPublic: Boolean) {
    viewModelScope.launch {
      repository
        .createGist(description, isPublic, filename, content)
        .onSuccess { created ->
          _gistsState.update {
            it.copy(gists = listOf(created) + it.gists, actionMessage = "Gist created!")
          }
        }
        .onFailure { err ->
          _gistsState.update { it.copy(actionMessage = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun updateGist(gistId: String, description: String, filename: String, content: String) {
    viewModelScope.launch {
      repository
        .updateGist(gistId, description, filename, content)
        .onSuccess { updated ->
          _gistsState.update {
            it.copy(
              selectedGist = updated,
              gists = it.gists.map { g -> if (g.id == updated.id) updated else g },
              actionMessage = "Gist updated!",
            )
          }
        }
        .onFailure { err ->
          _gistsState.update { it.copy(actionMessage = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun clearMessage() {
    _uiState.update { it.copy(actionMessage = null) }
    _gistsState.update { it.copy(actionMessage = null) }
  }
}
