package com.example.ui.screens.actions

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.data.repository.GitHubRepository
import com.example.data.repository.RunDetailBundle
import com.example.domain.model.GitHubRepo
import com.example.domain.model.GitHubWorkflow
import com.example.domain.model.WorkflowRun
import com.example.util.ArtifactDownloadWorker
import com.example.util.WorkflowMonitorWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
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
import java.io.File
import java.util.UUID
import javax.inject.Inject

data class ActionsUiState(
  val availableRepos: List<GitHubRepo> = emptyList(),
  val selectedOwner: String = "",
  val selectedRepo: String = "",
  val selectedBranch: String = "main",
  val workflows: List<GitHubWorkflow> = emptyList(),
  val selectedWorkflowId: Long? = null,
  val statusFilter: String? = null,
  val refreshTick: Int = 0,
  val isLoadingRepos: Boolean = false,
  val actionMessage: String? = null,
)

data class RunDetailUiState(
  val isLoading: Boolean = true,
  val bundle: RunDetailBundle? = null,
  val selectedJobId: Long? = null,
  val jobLogs: String? = null,
  val isLoadingLogs: Boolean = false,
  val logSearchQuery: String = "",
  val autoScrollLogs: Boolean = true,
  val downloadedApkPath: String? = null,
  val downloadingArtifactId: Long? = null,
  val errorMessage: String? = null,
  val actionMessage: String? = null,
)

@HiltViewModel
class ActionsViewModel @Inject constructor(
  private val repository: GitHubRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ActionsUiState())
  val uiState: StateFlow<ActionsUiState> = _uiState.asStateFlow()

  private val _runDetailState = MutableStateFlow(RunDetailUiState())
  val runDetailState: StateFlow<RunDetailUiState> = _runDetailState.asStateFlow()

  private data class ActionsQueryKey(
    val owner: String,
    val repo: String,
    val workflowId: Long?,
    val statusFilter: String?,
    val refreshTick: Int,
  )

  @OptIn(ExperimentalCoroutinesApi::class)
  val pagedRuns: Flow<PagingData<WorkflowRun>> =
    _uiState
      .map { s ->
        ActionsQueryKey(
          owner = s.selectedOwner,
          repo = s.selectedRepo,
          workflowId = s.selectedWorkflowId,
          statusFilter = s.statusFilter,
          refreshTick = s.refreshTick,
        )
      }
      .distinctUntilChanged()
      .flatMapLatest { q ->
        if (q.owner.isBlank() || q.repo.isBlank()) {
          flowOf(PagingData.empty())
        } else {
          repository.pagedWorkflowRuns(q.owner, q.repo, q.workflowId, q.statusFilter)
        }
      }
      .cachedIn(viewModelScope)

  fun init(owner: String, repo: String) {
    viewModelScope.launch {
      if (_uiState.value.availableRepos.isEmpty()) {
        _uiState.update { it.copy(isLoadingRepos = true) }
        val repos = repository.getRecentOwnRepos(limit = 20).getOrDefault(emptyList())
        _uiState.update { it.copy(availableRepos = repos, isLoadingRepos = false) }
      }
      val targetOwner: String
      val targetRepo: String
      if (owner.isNotBlank() && repo.isNotBlank()) {
        targetOwner = owner
        targetRepo = repo
      } else if (_uiState.value.selectedOwner.isBlank()) {
        val first = _uiState.value.availableRepos.firstOrNull()
        targetOwner = first?.ownerLogin.orEmpty()
        targetRepo = first?.name.orEmpty()
      } else {
        return@launch
      }
      if (targetOwner.isNotBlank() && targetRepo.isNotBlank()) {
        selectRepo(targetOwner, targetRepo)
      }
    }
  }

  fun selectRepo(owner: String, repo: String) {
    val match = _uiState.value.availableRepos.firstOrNull {
      it.ownerLogin.equals(owner, ignoreCase = true) && it.name.equals(repo, ignoreCase = true)
    }
    _uiState.update {
      it.copy(
        selectedOwner = owner,
        selectedRepo = repo,
        selectedBranch = match?.defaultBranch ?: "main",
        selectedWorkflowId = null,
        refreshTick = it.refreshTick + 1,
      )
    }
    viewModelScope.launch {
      val workflows = repository.getWorkflows(owner, repo).getOrDefault(emptyList())
      _uiState.update { it.copy(workflows = workflows) }
    }
  }

  fun selectWorkflow(workflowId: Long?) {
    _uiState.update { it.copy(selectedWorkflowId = workflowId, refreshTick = it.refreshTick + 1) }
  }

  fun selectStatusFilter(status: String?) {
    _uiState.update { it.copy(statusFilter = status, refreshTick = it.refreshTick + 1) }
  }

  fun dispatchWorkflow(workflowId: Long, branch: String, inputsRaw: String) {
    val s = _uiState.value
    val inputs =
      inputsRaw
        .lines()
        .mapNotNull { line ->
          val idx = line.indexOf('=')
          if (idx > 0) line.substring(0, idx).trim() to line.substring(idx + 1).trim() else null
        }
        .toMap()
    viewModelScope.launch {
      repository
        .dispatchWorkflow(s.selectedOwner, s.selectedRepo, workflowId, branch, inputs)
        .onSuccess {
          _uiState.update {
            it.copy(actionMessage = "Workflow triggered on $branch!", refreshTick = it.refreshTick + 1)
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(actionMessage = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun clearActionMessage() {
    _uiState.update { it.copy(actionMessage = null) }
  }

  // --- Run Detail ---
  fun loadRunDetail(owner: String, repo: String, runId: Long) {
    viewModelScope.launch {
      _runDetailState.update { it.copy(isLoading = it.bundle == null, errorMessage = null) }
      repository
        .getRunDetailBundle(owner, repo, runId)
        .onSuccess { bundle ->
          _runDetailState.update { it.copy(isLoading = false, bundle = bundle, errorMessage = null) }
          if (bundle.run.status != "completed") {
            delay(6000)
            refreshRunQuietly(owner, repo, runId)
          }
        }
        .onFailure { err ->
          _runDetailState.update {
            it.copy(isLoading = false, errorMessage = repository.friendlyMessage(err).message)
          }
        }
    }
  }

  private suspend fun refreshRunQuietly(owner: String, repo: String, runId: Long) {
    repository.getRunDetailBundle(owner, repo, runId).onSuccess { bundle ->
      _runDetailState.update { it.copy(bundle = bundle) }
    }
  }

  fun rerun(owner: String, repo: String, runId: Long, failedOnly: Boolean) {
    viewModelScope.launch {
      repository
        .rerunWorkflow(owner, repo, runId, failedOnly)
        .onSuccess {
          _runDetailState.update { it.copy(actionMessage = "Re-run queued.") }
          loadRunDetail(owner, repo, runId)
        }
        .onFailure { err ->
          _runDetailState.update { it.copy(actionMessage = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun cancelRun(owner: String, repo: String, runId: Long) {
    viewModelScope.launch {
      repository
        .cancelRun(owner, repo, runId)
        .onSuccess {
          _runDetailState.update { it.copy(actionMessage = "Cancellation requested.") }
          loadRunDetail(owner, repo, runId)
        }
        .onFailure { err ->
          _runDetailState.update { it.copy(actionMessage = repository.friendlyMessage(err).message) }
        }
    }
  }

  fun loadJobLogs(owner: String, repo: String, jobId: Long) {
    viewModelScope.launch {
      _runDetailState.update { it.copy(selectedJobId = jobId, isLoadingLogs = true, jobLogs = null) }
      repository
        .fetchJobLogs(owner, repo, jobId)
        .onSuccess { logs ->
          _runDetailState.update { it.copy(isLoadingLogs = false, jobLogs = logs) }
        }
        .onFailure { err ->
          _runDetailState.update {
            it.copy(isLoadingLogs = false, jobLogs = "Unable to load logs: ${repository.friendlyMessage(err).message}")
          }
        }
    }
  }

  fun closeLogs() {
    _runDetailState.update { it.copy(selectedJobId = null, jobLogs = null, logSearchQuery = "") }
  }

  fun setLogSearchQuery(q: String) {
    _runDetailState.update { it.copy(logSearchQuery = q) }
  }

  fun toggleAutoScrollLogs() {
    _runDetailState.update { it.copy(autoScrollLogs = !it.autoScrollLogs) }
  }

  fun downloadArtifact(context: Context, owner: String, repo: String, artifactId: Long, name: String) {
    val workId: UUID = ArtifactDownloadWorker.enqueue(context, owner, repo, artifactId, name)
    _runDetailState.update {
      it.copy(downloadingArtifactId = artifactId, actionMessage = "Downloading $name in background...")
    }
    viewModelScope.launch {
      WorkManager.getInstance(context).getWorkInfoByIdFlow(workId).collect { info ->
        if (info == null) return@collect
        when (info.state) {
          WorkInfo.State.SUCCEEDED -> {
            val path = info.outputData.getString(ArtifactDownloadWorker.KEY_OUT_PATH)
            val isApk = info.outputData.getBoolean(ArtifactDownloadWorker.KEY_IS_APK, false)
            _runDetailState.update {
              it.copy(
                downloadingArtifactId = null,
                downloadedApkPath = if (isApk) path else null,
                actionMessage =
                  if (isApk && path != null) "APK extracted: ${File(path).name}. Ready to install!"
                  else "Artifact saved to $path",
              )
            }
          }
          WorkInfo.State.FAILED -> {
            val err = info.outputData.getString(ArtifactDownloadWorker.KEY_ERROR) ?: "Download failed"
            _runDetailState.update { it.copy(downloadingArtifactId = null, actionMessage = err) }
          }
          else -> Unit
        }
      }
    }
  }

  fun monitorRunCompletion(context: Context, owner: String, repo: String, runId: Long) {
    WorkflowMonitorWorker.enqueue(context, owner, repo, runId)
    _runDetailState.update { it.copy(actionMessage = "You will be notified when this workflow finishes.") }
  }

  fun clearRunMessage() {
    _runDetailState.update { it.copy(actionMessage = null) }
  }
}
