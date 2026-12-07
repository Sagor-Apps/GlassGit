package com.example.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.data.dto.SearchCodeItemDto
import com.example.data.local.SearchHistoryEntity
import com.example.data.repository.GitHubRepository
import com.example.domain.model.GitHubIssue
import com.example.domain.model.GitHubRepo
import com.example.domain.model.GitHubUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SearchTab(val label: String) {
  REPOS("Repositories"),
  USERS("Users"),
  CODE("Code"),
  ISSUES("Issues"),
}

data class SearchUiState(
  val inputQuery: String = "",
  val submittedQuery: String = "",
  val activeTab: SearchTab = SearchTab.REPOS,
  val codeResults: List<SearchCodeItemDto> = emptyList(),
  val issueResults: List<GitHubIssue> = emptyList(),
  val isLoadingExtra: Boolean = false,
  val errorMessage: String? = null,
)

@HiltViewModel
class SearchViewModel @Inject constructor(
  private val repository: GitHubRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(SearchUiState())
  val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

  val recentHistory: StateFlow<List<SearchHistoryEntity>> =
    repository
      .observeSearchHistory()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val pagedRepos: Flow<PagingData<GitHubRepo>> =
    _uiState
      .map { it.submittedQuery }
      .distinctUntilChanged()
      .flatMapLatest { query ->
        if (query.isBlank()) flowOf(PagingData.empty())
        else repository.pagedSearchRepos(query)
      }
      .cachedIn(viewModelScope)

  @OptIn(ExperimentalCoroutinesApi::class)
  val pagedUsers: Flow<PagingData<GitHubUser>> =
    _uiState
      .map { it.submittedQuery }
      .distinctUntilChanged()
      .flatMapLatest { query ->
        if (query.isBlank()) flowOf(PagingData.empty())
        else repository.pagedSearchUsers(query)
      }
      .cachedIn(viewModelScope)

  fun onQueryChange(q: String) {
    _uiState.update { it.copy(inputQuery = q) }
  }

  fun setTab(tab: SearchTab) {
    _uiState.update { it.copy(activeTab = tab) }
    val q = _uiState.value.submittedQuery
    if (q.isNotBlank() && (tab == SearchTab.CODE || tab == SearchTab.ISSUES)) {
      loadNonPagedTab(q, tab)
    }
  }

  fun submitSearch(queryOverride: String? = null) {
    val q = (queryOverride ?: _uiState.value.inputQuery).trim()
    if (q.isBlank()) return
    _uiState.update { it.copy(inputQuery = q, submittedQuery = q, errorMessage = null) }
    viewModelScope.launch {
      repository.saveSearchQuery(q, _uiState.value.activeTab.name)
    }
    val tab = _uiState.value.activeTab
    if (tab == SearchTab.CODE || tab == SearchTab.ISSUES) {
      loadNonPagedTab(q, tab)
    }
  }

  private fun loadNonPagedTab(query: String, tab: SearchTab) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingExtra = true, errorMessage = null) }
      if (tab == SearchTab.CODE) {
        repository
          .searchCode(query)
          .onSuccess { list -> _uiState.update { it.copy(isLoadingExtra = false, codeResults = list) } }
          .onFailure { err ->
            _uiState.update { it.copy(isLoadingExtra = false, errorMessage = repository.friendlyMessage(err).message) }
          }
      } else {
        repository
          .searchIssues(query)
          .onSuccess { list -> _uiState.update { it.copy(isLoadingExtra = false, issueResults = list) } }
          .onFailure { err ->
            _uiState.update { it.copy(isLoadingExtra = false, errorMessage = repository.friendlyMessage(err).message) }
          }
      }
    }
  }

  fun deleteHistoryItem(query: String) {
    viewModelScope.launch { repository.removeSearchQuery(query) }
  }
}
