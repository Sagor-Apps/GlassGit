package com.example.ui.screens.issues

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.data.repository.GitHubRepository
import com.example.domain.model.DiffFile
import com.example.domain.model.GitHubIssue
import com.example.domain.model.GitHubLabel
import com.example.domain.model.GitHubPullRequest
import com.example.domain.model.IssueComment
import com.example.domain.model.PullReview
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class IssuesFilterState(
  val owner: String = "",
  val repo: String = "",
  val selectedTab: Int = 0, // 0=Issues, 1=Pull Requests
  val stateFilter: String = "open", // "open", "closed", "all"
  val selectedLabel: String? = null,
  val authorFilter: String = "",
  val assigneeFilter: String = "",
  val refreshTick: Int = 0,
)

data class IssueDetailUiState(
  val isLoading: Boolean = true,
  val issue: GitHubIssue? = null,
  val comments: List<IssueComment> = emptyList(),
  val errorMessage: String? = null,
  val actionMessage: String? = null,
)

data class PullDetailUiState(
  val isLoading: Boolean = true,
  val pull: GitHubPullRequest? = null,
  val files: List<DiffFile> = emptyList(),
  val reviews: List<PullReview> = emptyList(),
  val comments: List<IssueComment> = emptyList(),
  val errorMessage: String? = null,
  val actionMessage: String? = null,
)

@HiltViewModel
class IssuesViewModel @Inject constructor(
  private val repository: GitHubRepository,
) : ViewModel() {

  private val _filter = MutableStateFlow(IssuesFilterState())
  val filter: StateFlow<IssuesFilterState> = _filter.asStateFlow()

  private val _labels = MutableStateFlow<List<GitHubLabel>>(emptyList())
  val labels: StateFlow<List<GitHubLabel>> = _labels.asStateFlow()

  private val _issueDetail = MutableStateFlow(IssueDetailUiState())
  val issueDetail: StateFlow<IssueDetailUiState> = _issueDetail.asStateFlow()

  private val _pullDetail = MutableStateFlow(PullDetailUiState())
  val pullDetail: StateFlow<PullDetailUiState> = _pullDetail.asStateFlow()

  private data class IssuesQueryKey(
    val owner: String,
    val repo: String,
    val stateFilter: String,
    val selectedLabel: String?,
    val authorFilter: String,
    val assigneeFilter: String,
    val refreshTick: Int,
  )

  private data class PullsQueryKey(
    val owner: String,
    val repo: String,
    val stateFilter: String,
    val refreshTick: Int,
  )

  @OptIn(ExperimentalCoroutinesApi::class)
  val pagedIssues: Flow<PagingData<GitHubIssue>> =
    _filter
      .map { f ->
        IssuesQueryKey(
          owner = f.owner,
          repo = f.repo,
          stateFilter = f.stateFilter,
          selectedLabel = f.selectedLabel,
          authorFilter = f.authorFilter,
          assigneeFilter = f.assigneeFilter,
          refreshTick = f.refreshTick,
        )
      }
      .distinctUntilChanged()
      .flatMapLatest { f ->
        if (f.owner.isBlank() || f.repo.isBlank()) flowOf(PagingData.empty())
        else {
          repository.pagedIssues(
            owner = f.owner,
            repo = f.repo,
            state = f.stateFilter,
            labels = f.selectedLabel,
            assignee = f.assigneeFilter.ifBlank { null },
            creator = f.authorFilter.ifBlank { null },
          )
        }
      }
      .cachedIn(viewModelScope)

  @OptIn(ExperimentalCoroutinesApi::class)
  val pagedPulls: Flow<PagingData<GitHubPullRequest>> =
    _filter
      .map { f -> PullsQueryKey(f.owner, f.repo, f.stateFilter, f.refreshTick) }
      .distinctUntilChanged()
      .flatMapLatest { f ->
        if (f.owner.isBlank() || f.repo.isBlank()) flowOf(PagingData.empty())
        else repository.pagedPullRequests(f.owner, f.repo, f.stateFilter)
      }
      .cachedIn(viewModelScope)

  fun init(owner: String, repo: String, initialTab: Int) {
    val cur = _filter.value
    if (cur.owner == owner && cur.repo == repo) return
    _filter.update { it.copy(owner = owner, repo = repo, selectedTab = initialTab) }
    viewModelScope.launch {
      repository.getRepoLabels(owner, repo).onSuccess { _labels.value = it }
    }
  }

  fun setTab(tab: Int) {
    _filter.update { it.copy(selectedTab = tab) }
  }

  fun setStateFilter(state: String) {
    _filter.update { it.copy(stateFilter = state) }
  }

  fun setLabelFilter(label: String?) {
    _filter.update { it.copy(selectedLabel = if (it.selectedLabel == label) null else label) }
  }

  fun setAuthorFilter(author: String) {
    _filter.update { it.copy(authorFilter = author) }
  }

  fun createIssue(title: String, body: String, labels: List<String>, onSuccess: (GitHubIssue) -> Unit) {
    val f = _filter.value
    viewModelScope.launch {
      repository
        .createIssue(f.owner, f.repo, title, body, labels)
        .onSuccess { created ->
          _filter.update { it.copy(refreshTick = it.refreshTick + 1) }
          onSuccess(created)
        }
    }
  }

  // --- Issue Detail ---
  fun loadIssueDetail(owner: String, repo: String, number: Int) {
    viewModelScope.launch {
      _issueDetail.update { it.copy(isLoading = it.issue == null, errorMessage = null) }
      val issueRes = repository.getIssueDetail(owner, repo, number)
      val commentsRes = repository.getIssueComments(owner, repo, number)
      issueRes
        .onSuccess { issue ->
          _issueDetail.update {
            it.copy(
              isLoading = false,
              issue = issue,
              comments = commentsRes.getOrDefault(emptyList()),
            )
          }
        }
        .onFailure { err ->
          _issueDetail.update {
            it.copy(isLoading = false, errorMessage = repository.friendlyMessage(err).message)
          }
        }
    }
  }

  fun toggleIssueState(owner: String, repo: String, number: Int) {
    val cur = _issueDetail.value.issue ?: return
    val nextState = if (cur.state == "open") "closed" else "open"
    viewModelScope.launch {
      repository
        .updateIssue(owner, repo, number, state = nextState)
        .onSuccess { updated ->
          _issueDetail.update {
            it.copy(issue = updated, actionMessage = "Issue ${if (nextState == "closed") "closed" else "reopened"}.")
          }
        }
        .onFailure { err ->
          _issueDetail.update { it.copy(actionMessage = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun editIssue(owner: String, repo: String, number: Int, title: String, body: String) {
    viewModelScope.launch {
      repository
        .updateIssue(owner, repo, number, title = title, body = body)
        .onSuccess { updated ->
          _issueDetail.update { it.copy(issue = updated, actionMessage = "Issue updated.") }
        }
        .onFailure { err ->
          _issueDetail.update { it.copy(actionMessage = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun addIssueComment(owner: String, repo: String, number: Int, body: String, isPr: Boolean = false) {
    if (body.isBlank()) return
    viewModelScope.launch {
      repository
        .addIssueComment(owner, repo, number, body)
        .onSuccess { comment ->
          if (isPr) {
            _pullDetail.update { it.copy(comments = it.comments + comment) }
          } else {
            _issueDetail.update { it.copy(comments = it.comments + comment) }
          }
        }
        .onFailure { err ->
          val msg = repository.friendlyMessage(err).message
          if (isPr) _pullDetail.update { it.copy(actionMessage = msg) }
          else _issueDetail.update { it.copy(actionMessage = msg) }
        }
    }
  }

  // --- PR Detail ---
  fun loadPullDetail(owner: String, repo: String, number: Int) {
    viewModelScope.launch {
      _pullDetail.update { it.copy(isLoading = it.pull == null, errorMessage = null) }
      val prRes = repository.getPullRequestDetail(owner, repo, number)
      val files = repository.getPullRequestFiles(owner, repo, number).getOrDefault(emptyList())
      val reviews = repository.getPullRequestReviews(owner, repo, number).getOrDefault(emptyList())
      val comments = repository.getIssueComments(owner, repo, number).getOrDefault(emptyList())
      prRes
        .onSuccess { pr ->
          _pullDetail.update {
            it.copy(
              isLoading = false,
              pull = pr,
              files = files,
              reviews = reviews,
              comments = comments,
            )
          }
        }
        .onFailure { err ->
          _pullDetail.update {
            it.copy(isLoading = false, errorMessage = repository.friendlyMessage(err).message)
          }
        }
    }
  }

  fun mergePull(owner: String, repo: String, number: Int, method: String, commitTitle: String?) {
    viewModelScope.launch {
      repository
        .mergePullRequest(owner, repo, number, method, commitTitle)
        .onSuccess {
          _pullDetail.update { it.copy(actionMessage = "Pull request merged ($method)!") }
          loadPullDetail(owner, repo, number)
        }
        .onFailure { err ->
          _pullDetail.update { it.copy(actionMessage = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun closeOrReopenPull(owner: String, repo: String, number: Int) {
    val cur = _pullDetail.value.pull ?: return
    val nextState = if (cur.state == "open") "closed" else "open"
    viewModelScope.launch {
      repository
        .updateIssue(owner, repo, number, state = nextState)
        .onSuccess {
          _pullDetail.update { it.copy(actionMessage = "Pull request $nextState.") }
          loadPullDetail(owner, repo, number)
        }
        .onFailure { err ->
          _pullDetail.update { it.copy(actionMessage = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun clearMessages() {
    _issueDetail.update { it.copy(actionMessage = null) }
    _pullDetail.update { it.copy(actionMessage = null) }
  }
}
