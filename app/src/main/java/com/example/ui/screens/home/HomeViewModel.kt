package com.example.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.GitHubRepository
import com.example.di.RateLimitTracker
import com.example.domain.model.GitHubEvent
import com.example.domain.model.GitHubRepo
import com.example.domain.model.GitHubUser
import com.example.domain.model.RateLimitState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val user: GitHubUser? = null,
  val recentRepos: List<GitHubRepo> = emptyList(),
  val events: List<GitHubEvent> = emptyList(),
  val errorMessage: String? = null,
  val isOfflineCache: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
  private val repository: GitHubRepository,
  rateLimitTracker: RateLimitTracker,
) : ViewModel() {

  private val _uiState = MutableStateFlow(HomeUiState())
  val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

  val rateLimit: StateFlow<RateLimitState> = rateLimitTracker.rateLimit

  init {
    refresh(initial = true)
  }

  fun refresh(initial: Boolean = false) {
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLoading = initial && it.user == null,
          isRefreshing = !initial,
          errorMessage = null,
        )
      }

      val userRes = repository.getAuthenticatedUser()
      val reposRes = repository.getRecentOwnRepos(limit = 6)

      val user = userRes.getOrNull()
      val events =
        if (user != null) {
          repository.getUserActivity(user.login).getOrDefault(emptyList())
        } else {
          emptyList()
        }

      if (user != null) {
        _uiState.update {
          it.copy(
            isLoading = false,
            isRefreshing = false,
            user = user,
            recentRepos = reposRes.getOrDefault(it.recentRepos),
            events = events,
            isOfflineCache = false,
            errorMessage = null,
          )
        }
      } else {
        val cached = repository.observeCachedRepos("owned").first().take(6)
        val err = userRes.exceptionOrNull()?.let { repository.friendlyMessage(it).message }
        _uiState.update {
          it.copy(
            isLoading = false,
            isRefreshing = false,
            recentRepos = cached,
            isOfflineCache = cached.isNotEmpty(),
            errorMessage = if (cached.isEmpty()) err else null,
          )
        }
      }
    }
  }
}
