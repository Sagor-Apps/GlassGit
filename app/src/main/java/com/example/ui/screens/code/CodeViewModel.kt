package com.example.ui.screens.code

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.data.local.SettingsDataStore
import com.example.data.repository.GitHubRepository
import com.example.domain.model.GitHubCommit
import com.example.domain.model.RepoContentItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class CodeBrowserUiState(
  val owner: String = "",
  val repo: String = "",
  val branch: String = "main",
  val currentPath: String = "",
  val branches: List<String> = emptyList(),
  val items: List<RepoContentItem> = emptyList(),
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val actionMessage: String? = null,
)

data class FileViewerUiState(
  val owner: String = "",
  val repo: String = "",
  val branch: String = "main",
  val path: String = "",
  val branches: List<String> = emptyList(),
  val item: RepoContentItem? = null,
  val originalText: String = "",
  val editedText: String = "",
  val isEditing: Boolean = false,
  val isMarkdownPreview: Boolean = false,
  val wordWrap: Boolean = false,
  val fontSizeSp: Int = 13,
  val isLoading: Boolean = true,
  val isCommitting: Boolean = false,
  val errorMessage: String? = null,
  val actionMessage: String? = null,
  val deleted: Boolean = false,
)

data class CommitDetailUiState(
  val isLoading: Boolean = true,
  val commit: GitHubCommit? = null,
  val errorMessage: String? = null,
)

@HiltViewModel
class CodeViewModel @Inject constructor(
  private val repository: GitHubRepository,
  private val settingsDataStore: SettingsDataStore,
) : ViewModel() {

  private val _browserState = MutableStateFlow(CodeBrowserUiState())
  val browserState: StateFlow<CodeBrowserUiState> = _browserState.asStateFlow()

  private val _fileState = MutableStateFlow(FileViewerUiState())
  val fileState: StateFlow<FileViewerUiState> = _fileState.asStateFlow()

  private val _commitDetailState = MutableStateFlow(CommitDetailUiState())
  val commitDetailState: StateFlow<CommitDetailUiState> = _commitDetailState.asStateFlow()

  private val _commitQuery = MutableStateFlow<Triple<String, String, Pair<String, String>>?>(null)

  @OptIn(ExperimentalCoroutinesApi::class)
  val pagedCommits: Flow<PagingData<GitHubCommit>> =
    _commitQuery
      .flatMapLatest { params ->
        if (params == null) {
          kotlinx.coroutines.flow.flowOf(PagingData.empty())
        } else {
          val (owner, repo, branchPath) = params
          repository.pagedCommits(owner, repo, branchPath.first, branchPath.second.ifBlank { null })
        }
      }
      .cachedIn(viewModelScope)

  fun initBrowser(owner: String, repo: String, branch: String, path: String) {
    val cur = _browserState.value
    if (cur.owner == owner && cur.repo == repo && cur.branch == branch && cur.currentPath == path && cur.items.isNotEmpty()) {
      return
    }
    _browserState.update {
      it.copy(owner = owner, repo = repo, branch = branch, currentPath = path, isLoading = true, errorMessage = null)
    }
    viewModelScope.launch {
      val branches = repository.getBranches(owner, repo).getOrDefault(listOf(branch))
      _browserState.update { it.copy(branches = branches) }
      loadDirectory(owner, repo, path, branch)
    }
  }

  fun refreshDirectory() {
    val s = _browserState.value
    viewModelScope.launch { loadDirectory(s.owner, s.repo, s.currentPath, s.branch) }
  }

  fun switchBranch(branch: String) {
    val s = _browserState.value
    _browserState.update { it.copy(branch = branch) }
    viewModelScope.launch { loadDirectory(s.owner, s.repo, s.currentPath, branch) }
  }

  fun navigateToPath(path: String) {
    val s = _browserState.value
    _browserState.update { it.copy(currentPath = path) }
    viewModelScope.launch { loadDirectory(s.owner, s.repo, path, s.branch) }
  }

  private suspend fun loadDirectory(owner: String, repo: String, path: String, branch: String) {
    _browserState.update { it.copy(isLoading = true, errorMessage = null) }
    repository
      .getDirectoryContents(owner, repo, path, branch)
      .onSuccess { list ->
        _browserState.update { it.copy(isLoading = false, items = list, errorMessage = null) }
      }
      .onFailure { err ->
        _browserState.update {
          it.copy(isLoading = false, errorMessage = repository.friendlyMessage(err).message)
        }
      }
  }

  fun createNewFile(fileName: String, content: String, commitMessage: String, targetBranch: String) {
    val s = _browserState.value
    val fullPath = if (s.currentPath.isBlank()) fileName.trim() else "${s.currentPath.trim('/')}/${fileName.trim()}"
    viewModelScope.launch {
      _browserState.update { it.copy(isLoading = true) }
      repository
        .commitFileContent(
          owner = s.owner,
          repo = s.repo,
          path = fullPath,
          branch = targetBranch,
          message = commitMessage,
          rawBytes = content.toByteArray(Charsets.UTF_8),
          existingSha = null,
        )
        .onSuccess {
          _browserState.update { it.copy(branch = targetBranch, actionMessage = "Committed $fileName to $targetBranch") }
          loadDirectory(s.owner, s.repo, s.currentPath, targetBranch)
        }
        .onFailure { err ->
          _browserState.update {
            it.copy(isLoading = false, actionMessage = repository.friendlyMessage(err).message)
          }
        }
    }
  }

  fun uploadLocalFile(context: Context, uri: Uri, commitMessage: String, targetBranch: String) {
    val s = _browserState.value
    viewModelScope.launch {
      _browserState.update { it.copy(isLoading = true) }
      val fileData =
        withContext(Dispatchers.IO) {
          val name = resolveFileName(context, uri) ?: "uploaded_${System.currentTimeMillis()}"
          val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
          name to bytes
        }
      val bytes = fileData.second
      if (bytes == null) {
        _browserState.update { it.copy(isLoading = false, actionMessage = "Could not read selected file.") }
        return@launch
      }
      val fullPath = if (s.currentPath.isBlank()) fileData.first else "${s.currentPath.trim('/')}/${fileData.first}"
      repository
        .commitFileContent(
          owner = s.owner,
          repo = s.repo,
          path = fullPath,
          branch = targetBranch,
          message = commitMessage.ifBlank { "Upload ${fileData.first}" },
          rawBytes = bytes,
          existingSha = null,
        )
        .onSuccess {
          _browserState.update { it.copy(branch = targetBranch, actionMessage = "Uploaded ${fileData.first}") }
          loadDirectory(s.owner, s.repo, s.currentPath, targetBranch)
        }
        .onFailure { err ->
          _browserState.update {
            it.copy(isLoading = false, actionMessage = repository.friendlyMessage(err).message)
          }
        }
    }
  }

  private fun resolveFileName(context: Context, uri: Uri): String? {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
      val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
      if (idx != -1 && cursor.moveToFirst()) {
        return cursor.getString(idx)
      }
    }
    return uri.lastPathSegment?.substringAfterLast('/')
  }

  fun clearBrowserMessage() {
    _browserState.update { it.copy(actionMessage = null) }
  }

  // --- File Viewer / Editor ---
  fun loadFile(owner: String, repo: String, branch: String, path: String, startInEdit: Boolean) {
    viewModelScope.launch {
      val defaultFontSize = settingsDataStore.settingsFlow.first().codeFontSizeSp
      _fileState.update {
        it.copy(
          owner = owner,
          repo = repo,
          branch = branch,
          path = path,
          isLoading = true,
          fontSizeSp = defaultFontSize,
          isEditing = startInEdit,
          errorMessage = null,
        )
      }
      val branches = repository.getBranches(owner, repo).getOrDefault(listOf(branch))
      repository
        .getFileContent(owner, repo, path, branch)
        .onSuccess { (item, decoded) ->
          val text = decoded ?: ""
          val isMd = path.endsWith(".md", ignoreCase = true) || path.endsWith(".markdown", ignoreCase = true)
          _fileState.update {
            it.copy(
              branches = branches,
              item = item,
              originalText = text,
              editedText = text,
              isMarkdownPreview = isMd && !startInEdit,
              isLoading = false,
            )
          }
        }
        .onFailure { err ->
          _fileState.update {
            it.copy(branches = branches, isLoading = false, errorMessage = repository.friendlyMessage(err).message)
          }
        }
    }
  }

  fun setEditing(editing: Boolean) {
    _fileState.update { it.copy(isEditing = editing, isMarkdownPreview = if (editing) false else it.isMarkdownPreview) }
  }

  fun onEditedTextChange(text: String) {
    _fileState.update { it.copy(editedText = text) }
  }

  fun toggleWordWrap() {
    _fileState.update { it.copy(wordWrap = !it.wordWrap) }
  }

  fun toggleMarkdownPreview() {
    _fileState.update { it.copy(isMarkdownPreview = !it.isMarkdownPreview) }
  }

  fun zoomFont(delta: Int) {
    _fileState.update { it.copy(fontSizeSp = (it.fontSizeSp + delta).coerceIn(9, 24)) }
  }

  fun commitFileEdits(message: String, targetBranch: String) {
    val s = _fileState.value
    val existingSha = if (targetBranch == s.branch) s.item?.sha else null
    viewModelScope.launch {
      _fileState.update { it.copy(isCommitting = true) }
      repository
        .commitFileContent(
          owner = s.owner,
          repo = s.repo,
          path = s.path,
          branch = targetBranch,
          message = message,
          rawBytes = s.editedText.toByteArray(Charsets.UTF_8),
          existingSha = existingSha,
        )
        .onSuccess {
          _fileState.update {
            it.copy(
              isCommitting = false,
              isEditing = false,
              branch = targetBranch,
              actionMessage = "Committed to $targetBranch",
            )
          }
          loadFile(s.owner, s.repo, targetBranch, s.path, startInEdit = false)
        }
        .onFailure { err ->
          _fileState.update {
            it.copy(isCommitting = false, actionMessage = repository.friendlyMessage(err).message)
          }
        }
    }
  }

  fun deleteCurrentFile(message: String) {
    val s = _fileState.value
    val sha = s.item?.sha ?: return
    viewModelScope.launch {
      _fileState.update { it.copy(isCommitting = true) }
      repository
        .deleteFile(s.owner, s.repo, s.path, s.branch, sha, message)
        .onSuccess { _fileState.update { it.copy(isCommitting = false, deleted = true) } }
        .onFailure { err ->
          _fileState.update {
            it.copy(isCommitting = false, actionMessage = repository.friendlyMessage(err).message)
          }
        }
    }
  }

  fun clearFileMessage() {
    _fileState.update { it.copy(actionMessage = null) }
  }

  // --- Commits ---
  fun initCommits(owner: String, repo: String, branch: String, path: String) {
    _commitQuery.value = Triple(owner, repo, branch to path)
  }

  fun loadCommitDetail(owner: String, repo: String, sha: String) {
    viewModelScope.launch {
      _commitDetailState.update { it.copy(isLoading = true, errorMessage = null) }
      repository
        .getCommitDetail(owner, repo, sha)
        .onSuccess { commit ->
          _commitDetailState.update { it.copy(isLoading = false, commit = commit) }
        }
        .onFailure { err ->
          _commitDetailState.update {
            it.copy(isLoading = false, errorMessage = repository.friendlyMessage(err).message)
          }
        }
    }
  }
}
