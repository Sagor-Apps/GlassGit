package com.example.ui.screens.repos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.example.data.paging.RepoTab
import com.example.data.repository.GitHubRepository
import com.example.domain.model.GitHubRepo
import com.example.domain.model.GitHubUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class RepoVisibilityFilter(val label: String) {
  ALL("All"),
  PUBLIC("Public"),
  PRIVATE("Private"),
  FORKS("Forks"),
}

enum class RepoSortOption(val apiValue: String, val label: String) {
  UPDATED("updated", "Updated"),
  PUSHED("pushed", "Pushed"),
  NAME("full_name", "Name"),
  CREATED("created", "Created"),
}

data class ReposFilterState(
  val tab: RepoTab = RepoTab.OWN,
  val selectedOrg: String? = null,
  val searchQuery: String = "",
  val sortOption: RepoSortOption = RepoSortOption.UPDATED,
  val visibility: RepoVisibilityFilter = RepoVisibilityFilter.ALL,
  val languageFilter: String? = null,
  val refreshTick: Int = 0,
)

@HiltViewModel
class ReposViewModel @Inject constructor(
  private val repository: GitHubRepository,
) : ViewModel() {

  private val _filterState = MutableStateFlow(ReposFilterState())
  val filterState: StateFlow<ReposFilterState> = _filterState.asStateFlow()

  private val _orgs = MutableStateFlow<List<GitHubUser>>(emptyList())
  val orgs: StateFlow<List<GitHubUser>> = _orgs.asStateFlow()

  private val _createResult = MutableStateFlow<String?>(null)
  val createResult: StateFlow<String?> = _createResult.asStateFlow()

  private val _isCreating = MutableStateFlow(false)
  val isCreating: StateFlow<Boolean> = _isCreating.asStateFlow()

  init {
    viewModelScope.launch {
      repository.getUserOrgs().onSuccess { list ->
        _orgs.value = list
        if (_filterState.value.selectedOrg == null && list.isNotEmpty()) {
          _filterState.update { it.copy(selectedOrg = list.first().login) }
        }
      }
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  val pagedRepos: Flow<PagingData<GitHubRepo>> =
    _filterState
      .map { Triple(it.tab, it.selectedOrg, it.sortOption) to it.refreshTick }
      .distinctUntilChanged()
      .flatMapLatest { (params, _) ->
        val (tab, org, sort) = params
        repository.pagedRepos(tab, org, sort.apiValue)
      }
      .cachedIn(viewModelScope)
      .combine(_filterState) { pagingData, filter ->
        pagingData.filter { repo ->
          val matchesQuery =
            filter.searchQuery.isBlank() ||
              repo.fullName.contains(filter.searchQuery, ignoreCase = true) ||
              (repo.description?.contains(filter.searchQuery, ignoreCase = true) == true)
          val matchesVis =
            when (filter.visibility) {
              RepoVisibilityFilter.ALL -> true
              RepoVisibilityFilter.PUBLIC -> !repo.isPrivate
              RepoVisibilityFilter.PRIVATE -> repo.isPrivate
              RepoVisibilityFilter.FORKS -> repo.isFork
            }
          val matchesLang =
            filter.languageFilter.isNullOrBlank() ||
              repo.language.equals(filter.languageFilter, ignoreCase = true)
          matchesQuery && matchesVis && matchesLang
        }
      }

  fun setTab(tab: RepoTab) {
    _filterState.update { it.copy(tab = tab) }
  }

  fun setSelectedOrg(org: String) {
    _filterState.update { it.copy(selectedOrg = org) }
  }

  fun setSearchQuery(q: String) {
    _filterState.update { it.copy(searchQuery = q) }
  }

  fun setSortOption(sort: RepoSortOption) {
    _filterState.update { it.copy(sortOption = sort) }
  }

  fun setVisibilityFilter(filter: RepoVisibilityFilter) {
    _filterState.update { it.copy(visibility = filter) }
  }

  fun setLanguageFilter(lang: String?) {
    _filterState.update { it.copy(languageFilter = lang) }
  }

  fun createRepo(name: String, description: String, isPrivate: Boolean, onSuccess: (GitHubRepo) -> Unit) {
    viewModelScope.launch {
      _isCreating.value = true
      _createResult.value = null
      repository
        .createRepo(name, description, isPrivate, autoInit = true)
        .onSuccess { repo ->
          _isCreating.value = false
          _filterState.update { it.copy(refreshTick = it.refreshTick + 1) }
          onSuccess(repo)
        }
        .onFailure { err ->
          _isCreating.value = false
          _createResult.value = repository.friendlyMessage(err).message
        }
    }
  }

  fun clearCreateError() {
    _createResult.value = null
  }
}
