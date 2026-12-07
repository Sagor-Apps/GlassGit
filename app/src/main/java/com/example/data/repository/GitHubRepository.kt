package com.example.data.repository

import android.util.Base64
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.example.data.api.GitHubApiService
import com.example.data.dto.ContentDto
import com.example.data.dto.CreateCommentRequest
import com.example.data.dto.CreateIssueRequest
import com.example.data.dto.CreateOrUpdateGistRequest
import com.example.data.dto.CreateRepoRequest
import com.example.data.dto.DeleteFileRequest
import com.example.data.dto.GistFileContentRequest
import com.example.data.dto.MergePullRequest
import com.example.data.dto.PutFileRequest
import com.example.data.dto.SearchCodeItemDto
import com.example.data.dto.UpdateIssueRequest
import com.example.data.dto.WorkflowDispatchRequest
import com.example.data.dto.toDomain
import com.example.data.dto.toEntity
import com.example.data.local.AppDatabase
import com.example.data.local.CachedFileEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.paging.CommitsPagingSource
import com.example.data.paging.IssuesPagingSource
import com.example.data.paging.NotificationsPagingSource
import com.example.data.paging.PullRequestsPagingSource
import com.example.data.paging.RepoTab
import com.example.data.paging.ReposPagingSource
import com.example.data.paging.SearchReposPagingSource
import com.example.data.paging.SearchUsersPagingSource
import com.example.data.paging.WorkflowRunsPagingSource
import com.example.domain.model.AppError
import com.example.domain.model.DiffFile
import com.example.domain.model.GitHubCommit
import com.example.domain.model.GitHubEvent
import com.example.domain.model.GitHubGist
import com.example.domain.model.GitHubIssue
import com.example.domain.model.GitHubLabel
import com.example.domain.model.GitHubNotification
import com.example.domain.model.GitHubPullRequest
import com.example.domain.model.GitHubRelease
import com.example.domain.model.GitHubRepo
import com.example.domain.model.GitHubUser
import com.example.domain.model.GitHubWorkflow
import com.example.domain.model.IssueComment
import com.example.domain.model.PullReview
import com.example.domain.model.RepoContentItem
import com.example.domain.model.WorkflowArtifact
import com.example.domain.model.WorkflowJob
import com.example.domain.model.WorkflowRun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.Cache
import javax.inject.Inject
import javax.inject.Singleton

data class RepoDetailBundle(
  val repo: GitHubRepo,
  val readmeMarkdown: String?,
  val languages: Map<String, Long>,
  val isStarred: Boolean,
  val isWatching: Boolean,
  val branches: List<String>,
  val tags: List<String>,
  val releases: List<GitHubRelease>,
  val contributors: List<GitHubUser>,
)

data class RunDetailBundle(
  val run: WorkflowRun,
  val jobs: List<WorkflowJob>,
  val artifacts: List<WorkflowArtifact>,
)

@Singleton
class GitHubRepository @Inject constructor(
  private val api: GitHubApiService,
  private val db: AppDatabase,
  private val httpCache: Cache,
  private val json: Json,
) {

  // --- Home & Profile ---
  suspend fun getAuthenticatedUser(): Result<GitHubUser> =
    runCatching { api.getAuthenticatedUser().toDomain() }

  suspend fun getUserProfile(username: String): Result<GitHubUser> =
    runCatching { api.getUser(username).toDomain() }

  suspend fun getRecentOwnRepos(limit: Int = 6): Result<List<GitHubRepo>> =
    runCatching {
      val repos = api.getOwnRepos(sort = "updated", perPage = limit, page = 1).map { it.toDomain() }
      db.repoDao().upsertAll(repos.map { it.toEntity("owned") })
      repos
    }

  fun observeCachedRepos(scope: String = "owned"): Flow<List<GitHubRepo>> =
    db.repoDao().observeReposByScope(scope).map { list -> list.map { it.toDomain() } }

  suspend fun getUserActivity(username: String): Result<List<GitHubEvent>> =
    runCatching {
      val received = runCatching { api.getReceivedEvents(username, perPage = 20) }.getOrDefault(emptyList())
      val own = if (received.isEmpty()) api.getUserEvents(username, perPage = 20) else received
      own.map { it.toDomain() }
    }

  suspend fun getUserOrgs(): Result<List<GitHubUser>> =
    runCatching { api.getUserOrgs(perPage = 30).map { it.toDomain() } }

  suspend fun getUserRepos(username: String): Result<List<GitHubRepo>> =
    runCatching { api.getUserRepos(username, perPage = 30).map { it.toDomain() } }

  suspend fun getFollowers(username: String): Result<List<GitHubUser>> =
    runCatching { api.getFollowers(username).map { it.toDomain() } }

  suspend fun getFollowing(username: String): Result<List<GitHubUser>> =
    runCatching { api.getFollowing(username).map { it.toDomain() } }

  suspend fun isFollowingUser(username: String): Boolean =
    runCatching { api.checkFollowing(username).code() == 204 }.getOrDefault(false)

  suspend fun setFollowUser(username: String, follow: Boolean): Result<Unit> =
    runCatching {
      val resp = if (follow) api.followUser(username) else api.unfollowUser(username)
      if (!resp.isSuccessful) error("Failed to update follow status (${resp.code()})")
    }

  // --- Repositories Paging & CRUD ---
  fun pagedRepos(tab: RepoTab, orgLogin: String?, sort: String): Flow<PagingData<GitHubRepo>> =
    Pager(PagingConfig(pageSize = 30, enablePlaceholders = false)) {
      ReposPagingSource(api, db.repoDao(), tab, orgLogin, sort)
    }.flow

  suspend fun getRepoDetailBundle(owner: String, repoName: String): Result<RepoDetailBundle> =
    runCatching {
      val repo = api.getRepo(owner, repoName).toDomain()
      db.repoDao().upsertAll(listOf(repo.toEntity("owned")))
      val readme =
        runCatching {
          val dto = api.getReadme(owner, repoName, repo.defaultBranch)
          decodeBase64Content(dto.content)
        }.getOrNull()
      val languages = runCatching { api.getRepoLanguages(owner, repoName) }.getOrDefault(emptyMap())
      val starred = runCatching { api.checkStarred(owner, repoName).code() == 204 }.getOrDefault(false)
      val watching =
        runCatching {
          val sub = api.getSubscription(owner, repoName)
          sub.isSuccessful && (sub.body()?.subscribed == true)
        }.getOrDefault(false)
      val branches = runCatching { api.getBranches(owner, repoName).map { it.name } }.getOrDefault(listOf(repo.defaultBranch))
      val tags = runCatching { api.getTags(owner, repoName).map { it.name } }.getOrDefault(emptyList())
      val releases = runCatching { api.getReleases(owner, repoName).map { it.toDomain() } }.getOrDefault(emptyList())
      val contributors = runCatching { api.getContributors(owner, repoName).map { it.toDomain() } }.getOrDefault(emptyList())

      RepoDetailBundle(
        repo = repo,
        readmeMarkdown = readme,
        languages = languages,
        isStarred = starred,
        isWatching = watching,
        branches = branches,
        tags = tags,
        releases = releases,
        contributors = contributors,
      )
    }

  suspend fun getCachedRepo(owner: String, repoName: String): GitHubRepo? =
    db.repoDao().getRepoByFullName("$owner/$repoName")?.toDomain()

  suspend fun setStarred(owner: String, repo: String, star: Boolean): Result<Unit> =
    runCatching {
      val resp = if (star) api.starRepo(owner, repo) else api.unstarRepo(owner, repo)
      if (!resp.isSuccessful) error("HTTP ${resp.code()}")
    }

  suspend fun setWatching(owner: String, repo: String, watch: Boolean): Result<Unit> =
    runCatching {
      if (watch) {
        api.watchRepo(owner, repo)
      } else {
        val resp = api.unwatchRepo(owner, repo)
        if (!resp.isSuccessful) error("HTTP ${resp.code()}")
      }
    }

  suspend fun forkRepo(owner: String, repo: String): Result<GitHubRepo> =
    runCatching { api.forkRepo(owner, repo).toDomain() }

  suspend fun createRepo(name: String, description: String?, isPrivate: Boolean, autoInit: Boolean): Result<GitHubRepo> =
    runCatching {
      val created = api.createRepo(CreateRepoRequest(name.trim(), description?.takeIf { it.isNotBlank() }, isPrivate, autoInit)).toDomain()
      db.repoDao().upsertAll(listOf(created.toEntity("owned")))
      created
    }

  suspend fun deleteRepo(owner: String, repo: String): Result<Unit> =
    runCatching {
      val resp = api.deleteRepo(owner, repo)
      if (!resp.isSuccessful) error("Delete failed (${resp.code()})")
      db.repoDao().deleteByFullName("$owner/$repo")
    }

  // --- Code Browser & Editor ---
  suspend fun getBranches(owner: String, repo: String): Result<List<String>> =
    runCatching { api.getBranches(owner, repo).map { it.name } }

  suspend fun getDirectoryContents(owner: String, repo: String, path: String, branch: String): Result<List<RepoContentItem>> =
    runCatching {
      val cleanPath = path.trim('/')
      val element = api.getContentsRaw(owner, repo, cleanPath, ref = branch)
      val list =
        when (element) {
          is JsonArray -> json.decodeFromJsonElement<List<ContentDto>>(element).map { it.toDomain() }
          is JsonObject -> listOf(json.decodeFromJsonElement<ContentDto>(element).toDomain())
          else -> emptyList()
        }
      list.sortedWith(compareBy<RepoContentItem> { it.type != "dir" }.thenBy { it.name.lowercase() })
    }

  suspend fun getFileContent(owner: String, repo: String, path: String, branch: String): Result<Pair<RepoContentItem, String?>> =
    runCatching {
      val cleanPath = path.trim('/')
      val cacheKey = "$owner/$repo/$branch/$cleanPath"
      try {
        val element = api.getContentsRaw(owner, repo, cleanPath, ref = branch)
        val dto = json.decodeFromJsonElement<ContentDto>(element)
        val decoded = decodeBase64Content(dto.content)
        if (decoded != null) {
          db.fileContentDao().upsert(
            CachedFileEntity(
              cacheKey = cacheKey,
              repoFullName = "$owner/$repo",
              branch = branch,
              path = cleanPath,
              sha = dto.sha,
              decodedText = decoded,
            )
          )
        }
        dto.toDomain() to decoded
      } catch (e: Exception) {
        val cached = db.fileContentDao().getFile(cacheKey)
        if (cached != null) {
          RepoContentItem(
            name = cleanPath.substringAfterLast('/'),
            path = cached.path,
            sha = cached.sha,
            size = cached.decodedText.length.toLong(),
            type = "file",
            htmlUrl = null,
            downloadUrl = null,
          ) to cached.decodedText
        } else {
          throw e
        }
      }
    }

  suspend fun commitFileContent(
    owner: String,
    repo: String,
    path: String,
    branch: String,
    message: String,
    rawBytes: ByteArray,
    existingSha: String?,
  ): Result<Unit> =
    runCatching {
      val encoded = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
      api.putFileContent(
        owner = owner,
        repo = repo,
        path = path.trim('/'),
        request =
          PutFileRequest(
            message = message.ifBlank { "Update ${path.substringAfterLast('/')}" },
            content = encoded,
            sha = existingSha,
            branch = branch,
          ),
      )
    }

  suspend fun deleteFile(
    owner: String,
    repo: String,
    path: String,
    branch: String,
    sha: String,
    message: String,
  ): Result<Unit> =
    runCatching {
      val resp =
        api.deleteFileContent(
          owner = owner,
          repo = repo,
          path = path.trim('/'),
          request =
            DeleteFileRequest(
              message = message.ifBlank { "Delete ${path.substringAfterLast('/')}" },
              sha = sha,
              branch = branch,
            ),
        )
      if (!resp.isSuccessful) error("Delete failed (${resp.code()})")
    }

  fun pagedCommits(owner: String, repo: String, branchOrSha: String?, path: String?): Flow<PagingData<GitHubCommit>> =
    Pager(PagingConfig(pageSize = 30, enablePlaceholders = false)) {
      CommitsPagingSource(api, owner, repo, branchOrSha, path)
    }.flow

  suspend fun getCommitDetail(owner: String, repo: String, sha: String): Result<GitHubCommit> =
    runCatching { api.getCommitDetail(owner, repo, sha).toDomain() }

  // --- Issues & Pull Requests ---
  fun pagedIssues(
    owner: String,
    repo: String,
    state: String,
    labels: String?,
    assignee: String?,
    creator: String?,
  ): Flow<PagingData<GitHubIssue>> =
    Pager(PagingConfig(pageSize = 30, enablePlaceholders = false)) {
      IssuesPagingSource(api, db.issueDao(), owner, repo, state, labels, assignee, creator)
    }.flow

  suspend fun getCachedIssues(owner: String, repo: String): List<GitHubIssue> =
    db.issueDao().getIssuesForRepo("$owner/$repo").map { it.toDomain() }

  suspend fun getRepoLabels(owner: String, repo: String): Result<List<GitHubLabel>> =
    runCatching { api.getLabels(owner, repo).map { it.toDomain() } }

  suspend fun getIssueDetail(owner: String, repo: String, number: Int): Result<GitHubIssue> =
    runCatching { api.getIssueDetail(owner, repo, number).toDomain() }

  suspend fun getIssueComments(owner: String, repo: String, number: Int): Result<List<IssueComment>> =
    runCatching { api.getIssueComments(owner, repo, number).map { it.toDomain() } }

  suspend fun createIssue(owner: String, repo: String, title: String, body: String?, labels: List<String>): Result<GitHubIssue> =
    runCatching {
      api.createIssue(
        owner,
        repo,
        CreateIssueRequest(
          title = title.trim(),
          body = body?.takeIf { it.isNotBlank() },
          labels = labels.takeIf { it.isNotEmpty() },
        ),
      ).toDomain()
    }

  suspend fun updateIssue(owner: String, repo: String, number: Int, title: String? = null, body: String? = null, state: String? = null): Result<GitHubIssue> =
    runCatching {
      api.updateIssue(owner, repo, number, UpdateIssueRequest(title, body, state)).toDomain()
    }

  suspend fun addIssueComment(owner: String, repo: String, number: Int, body: String): Result<IssueComment> =
    runCatching { api.addIssueComment(owner, repo, number, CreateCommentRequest(body)).toDomain() }

  fun pagedPullRequests(owner: String, repo: String, state: String): Flow<PagingData<GitHubPullRequest>> =
    Pager(PagingConfig(pageSize = 30, enablePlaceholders = false)) {
      PullRequestsPagingSource(api, owner, repo, state)
    }.flow

  suspend fun getPullRequestDetail(owner: String, repo: String, number: Int): Result<GitHubPullRequest> =
    runCatching { api.getPullRequestDetail(owner, repo, number).toDomain() }

  suspend fun getPullRequestFiles(owner: String, repo: String, number: Int): Result<List<DiffFile>> =
    runCatching { api.getPullRequestFiles(owner, repo, number).map { it.toDomain() } }

  suspend fun getPullRequestReviews(owner: String, repo: String, number: Int): Result<List<PullReview>> =
    runCatching { api.getPullRequestReviews(owner, repo, number).map { it.toDomain() } }

  suspend fun mergePullRequest(owner: String, repo: String, number: Int, method: String, commitTitle: String?): Result<Unit> =
    runCatching {
      val resp = api.mergePullRequest(owner, repo, number, MergePullRequest(commitTitle?.takeIf { it.isNotBlank() }, method))
      if (!resp.isSuccessful) error("Merge failed (${resp.code()})")
    }

  // --- GitHub Actions ---
  suspend fun getWorkflows(owner: String, repo: String): Result<List<GitHubWorkflow>> =
    runCatching { api.getWorkflows(owner, repo).workflows.map { it.toDomain() } }

  fun pagedWorkflowRuns(owner: String, repo: String, workflowId: Long?, status: String?): Flow<PagingData<WorkflowRun>> =
    Pager(PagingConfig(pageSize = 25, enablePlaceholders = false)) {
      WorkflowRunsPagingSource(api, db.workflowRunDao(), owner, repo, workflowId, status)
    }.flow

  suspend fun getCachedWorkflowRuns(owner: String, repo: String): List<WorkflowRun> =
    db.workflowRunDao().getRunsForRepo("$owner/$repo").map { it.toDomain() }

  suspend fun getRunDetailBundle(owner: String, repo: String, runId: Long): Result<RunDetailBundle> =
    runCatching {
      val run = api.getWorkflowRun(owner, repo, runId).toDomain("$owner/$repo")
      val jobs = api.getWorkflowJobs(owner, repo, runId).jobs.map { it.toDomain() }
      val artifacts = api.getRunArtifacts(owner, repo, runId).artifacts.map { it.toDomain() }
      RunDetailBundle(run, jobs, artifacts)
    }

  suspend fun dispatchWorkflow(owner: String, repo: String, workflowId: Long, branch: String, inputs: Map<String, String>): Result<Unit> =
    runCatching {
      val resp = api.dispatchWorkflow(owner, repo, workflowId, WorkflowDispatchRequest(ref = branch, inputs = inputs))
      if (!resp.isSuccessful) error("Dispatch failed (${resp.code()})")
    }

  suspend fun rerunWorkflow(owner: String, repo: String, runId: Long, failedOnly: Boolean): Result<Unit> =
    runCatching {
      val resp = if (failedOnly) api.rerunFailedJobs(owner, repo, runId) else api.rerunWorkflow(owner, repo, runId)
      if (!resp.isSuccessful) error("Re-run failed (${resp.code()})")
    }

  suspend fun cancelRun(owner: String, repo: String, runId: Long): Result<Unit> =
    runCatching {
      val resp = api.cancelWorkflowRun(owner, repo, runId)
      if (!resp.isSuccessful) error("Cancel failed (${resp.code()})")
    }

  suspend fun fetchJobLogs(owner: String, repo: String, jobId: Long): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        api.downloadJobLogs(owner, repo, jobId).use { body ->
          body.string()
        }
      }
    }

  // --- Notifications ---
  fun pagedNotifications(all: Boolean, participating: Boolean): Flow<PagingData<GitHubNotification>> =
    Pager(PagingConfig(pageSize = 30, enablePlaceholders = false)) {
      NotificationsPagingSource(api, all, participating)
    }.flow

  suspend fun markNotificationRead(threadId: String): Result<Unit> =
    runCatching {
      val resp = api.markThreadRead(threadId)
      if (!resp.isSuccessful) error("HTTP ${resp.code()}")
    }

  suspend fun markAllNotificationsRead(): Result<Unit> =
    runCatching {
      val resp = api.markAllNotificationsRead()
      if (!resp.isSuccessful) error("HTTP ${resp.code()}")
    }

  // --- Search ---
  fun pagedSearchRepos(query: String): Flow<PagingData<GitHubRepo>> =
    Pager(PagingConfig(pageSize = 30, enablePlaceholders = false)) {
      SearchReposPagingSource(api, query)
    }.flow

  fun pagedSearchUsers(query: String): Flow<PagingData<GitHubUser>> =
    Pager(PagingConfig(pageSize = 30, enablePlaceholders = false)) {
      SearchUsersPagingSource(api, query)
    }.flow

  suspend fun searchCode(query: String): Result<List<SearchCodeItemDto>> =
    runCatching {
      if (query.isBlank()) emptyList() else api.searchCode(query, perPage = 30).items
    }

  suspend fun searchIssues(query: String): Result<List<GitHubIssue>> =
    runCatching {
      if (query.isBlank()) emptyList() else api.searchIssues(query, perPage = 30).items.map { it.toDomain() }
    }

  fun observeSearchHistory(): Flow<List<SearchHistoryEntity>> = db.searchHistoryDao().observeRecentSearches()

  suspend fun saveSearchQuery(query: String, type: String) {
    val clean = query.trim()
    if (clean.isNotBlank()) {
      db.searchHistoryDao().upsert(SearchHistoryEntity(query = clean, searchType = type))
    }
  }

  suspend fun removeSearchQuery(query: String) {
    db.searchHistoryDao().delete(query)
  }

  // --- Gists ---
  suspend fun getGists(): Result<List<GitHubGist>> =
    runCatching { api.getGists(perPage = 30).map { it.toDomain() } }

  suspend fun getGistDetail(gistId: String): Result<GitHubGist> =
    runCatching { api.getGist(gistId).toDomain() }

  suspend fun createGist(description: String?, isPublic: Boolean, filename: String, content: String): Result<GitHubGist> =
    runCatching {
      api.createGist(
        CreateOrUpdateGistRequest(
          description = description?.takeIf { it.isNotBlank() },
          isPublic = isPublic,
          files = mapOf(filename.trim() to GistFileContentRequest(content)),
        )
      ).toDomain()
    }

  suspend fun updateGist(gistId: String, description: String?, filename: String, content: String): Result<GitHubGist> =
    runCatching {
      api.updateGist(
        gistId,
        CreateOrUpdateGistRequest(
          description = description?.takeIf { it.isNotBlank() },
          files = mapOf(filename.trim() to GistFileContentRequest(content)),
        ),
      ).toDomain()
    }

  // --- Cache Management ---
  suspend fun clearAllCaches() =
    withContext(Dispatchers.IO) {
      db.repoDao().clearAll()
      db.issueDao().clearAll()
      db.fileContentDao().clearAll()
      db.workflowRunDao().clearAll()
      db.searchHistoryDao().clearAll()
      runCatching { httpCache.evictAll() }
    }

  fun decodeBase64Content(base64: String?): String? {
    if (base64.isNullOrBlank()) return null
    return runCatching {
      val cleaned = base64.replace("\n", "").replace("\r", "")
      String(Base64.decode(cleaned, Base64.DEFAULT), Charsets.UTF_8)
    }.getOrNull()
  }

  fun friendlyMessage(throwable: Throwable): AppError = ErrorMapper.map(throwable)
}
