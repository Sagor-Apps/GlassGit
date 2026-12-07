package com.example.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.example.data.api.GitHubApiService
import com.example.data.dto.toDomain
import com.example.data.dto.toEntity
import com.example.data.local.IssueDao
import com.example.data.local.RepoDao
import com.example.data.local.WorkflowRunDao
import com.example.domain.model.GitHubCommit
import com.example.domain.model.GitHubIssue
import com.example.domain.model.GitHubNotification
import com.example.domain.model.GitHubPullRequest
import com.example.domain.model.GitHubRepo
import com.example.domain.model.GitHubUser
import com.example.domain.model.WorkflowRun

enum class RepoTab {
  OWN,
  STARRED,
  ORG,
}

class ReposPagingSource(
  private val api: GitHubApiService,
  private val repoDao: RepoDao,
  private val tab: RepoTab,
  private val orgLogin: String?,
  private val sort: String,
) : PagingSource<Int, GitHubRepo>() {
  override fun getRefreshKey(state: PagingState<Int, GitHubRepo>): Int? =
    state.anchorPosition?.let { pos ->
      state.closestPageToPosition(pos)?.prevKey?.plus(1)
        ?: state.closestPageToPosition(pos)?.nextKey?.minus(1)
    }

  override suspend fun load(params: LoadParams<Int>): LoadResult<Int, GitHubRepo> {
    val page = params.key ?: 1
    val scope =
      when (tab) {
        RepoTab.OWN -> "owned"
        RepoTab.STARRED -> "starred"
        RepoTab.ORG -> "org:${orgLogin.orEmpty()}"
      }
    return try {
      val dtos =
        when (tab) {
          RepoTab.OWN -> api.getOwnRepos(sort = sort, perPage = params.loadSize, page = page)
          RepoTab.STARRED -> api.getStarredRepos(sort = sort, perPage = params.loadSize, page = page)
          RepoTab.ORG -> {
            val org = orgLogin
            if (org.isNullOrBlank()) emptyList()
            else api.getOrgRepos(org = org, sort = sort, perPage = params.loadSize, page = page)
          }
        }
      val items = dtos.map { it.toDomain() }
      if (page == 1 && items.isNotEmpty()) {
        repoDao.upsertAll(items.map { it.toEntity(scope) })
      }
      LoadResult.Page(
        data = items,
        prevKey = if (page == 1) null else page - 1,
        nextKey = if (items.size < params.loadSize) null else page + 1,
      )
    } catch (e: Exception) {
      LoadResult.Error(e)
    }
  }
}

class IssuesPagingSource(
  private val api: GitHubApiService,
  private val issueDao: IssueDao,
  private val owner: String,
  private val repo: String,
  private val state: String,
  private val labels: String?,
  private val assignee: String?,
  private val creator: String?,
) : PagingSource<Int, GitHubIssue>() {
  override fun getRefreshKey(state: PagingState<Int, GitHubIssue>): Int? =
    state.anchorPosition?.let { pos ->
      state.closestPageToPosition(pos)?.prevKey?.plus(1)
        ?: state.closestPageToPosition(pos)?.nextKey?.minus(1)
    }

  override suspend fun load(params: LoadParams<Int>): LoadResult<Int, GitHubIssue> {
    val page = params.key ?: 1
    return try {
      val dtos =
        api.getIssues(
          owner = owner,
          repo = repo,
          state = state,
          labels = labels?.takeIf { it.isNotBlank() },
          assignee = assignee?.takeIf { it.isNotBlank() },
          creator = creator?.takeIf { it.isNotBlank() },
          perPage = params.loadSize,
          page = page,
        )
      // GitHub /issues endpoint also returns PRs; filter to issues only
      val items = dtos.filter { it.pullRequest == null }.map { it.toDomain() }
      if (page == 1 && items.isNotEmpty()) {
        issueDao.upsertAll(items.map { it.toEntity("$owner/$repo") })
      }
      LoadResult.Page(
        data = items,
        prevKey = if (page == 1) null else page - 1,
        nextKey = if (dtos.size < params.loadSize) null else page + 1,
      )
    } catch (e: Exception) {
      LoadResult.Error(e)
    }
  }
}

class PullRequestsPagingSource(
  private val api: GitHubApiService,
  private val owner: String,
  private val repo: String,
  private val state: String,
) : PagingSource<Int, GitHubPullRequest>() {
  override fun getRefreshKey(state: PagingState<Int, GitHubPullRequest>): Int? =
    state.anchorPosition?.let { pos ->
      state.closestPageToPosition(pos)?.prevKey?.plus(1)
        ?: state.closestPageToPosition(pos)?.nextKey?.minus(1)
    }

  override suspend fun load(params: LoadParams<Int>): LoadResult<Int, GitHubPullRequest> {
    val page = params.key ?: 1
    return try {
      val items =
        api.getPullRequests(owner, repo, state = state, perPage = params.loadSize, page = page)
          .map { it.toDomain() }
      LoadResult.Page(
        data = items,
        prevKey = if (page == 1) null else page - 1,
        nextKey = if (items.size < params.loadSize) null else page + 1,
      )
    } catch (e: Exception) {
      LoadResult.Error(e)
    }
  }
}

class CommitsPagingSource(
  private val api: GitHubApiService,
  private val owner: String,
  private val repo: String,
  private val branchOrSha: String?,
  private val path: String?,
) : PagingSource<Int, GitHubCommit>() {
  override fun getRefreshKey(state: PagingState<Int, GitHubCommit>): Int? =
    state.anchorPosition?.let { pos ->
      state.closestPageToPosition(pos)?.prevKey?.plus(1)
        ?: state.closestPageToPosition(pos)?.nextKey?.minus(1)
    }

  override suspend fun load(params: LoadParams<Int>): LoadResult<Int, GitHubCommit> {
    val page = params.key ?: 1
    return try {
      val items =
        api.getCommits(
          owner = owner,
          repo = repo,
          sha = branchOrSha,
          path = path?.takeIf { it.isNotBlank() },
          perPage = params.loadSize,
          page = page,
        ).map { it.toDomain() }
      LoadResult.Page(
        data = items,
        prevKey = if (page == 1) null else page - 1,
        nextKey = if (items.size < params.loadSize) null else page + 1,
      )
    } catch (e: Exception) {
      LoadResult.Error(e)
    }
  }
}

class WorkflowRunsPagingSource(
  private val api: GitHubApiService,
  private val workflowRunDao: WorkflowRunDao,
  private val owner: String,
  private val repo: String,
  private val workflowId: Long?,
  private val status: String?,
) : PagingSource<Int, WorkflowRun>() {
  override fun getRefreshKey(state: PagingState<Int, WorkflowRun>): Int? =
    state.anchorPosition?.let { pos ->
      state.closestPageToPosition(pos)?.prevKey?.plus(1)
        ?: state.closestPageToPosition(pos)?.nextKey?.minus(1)
    }

  override suspend fun load(params: LoadParams<Int>): LoadResult<Int, WorkflowRun> {
    val page = params.key ?: 1
    val fullName = "$owner/$repo"
    return try {
      val resp =
        api.getWorkflowRuns(
          owner = owner,
          repo = repo,
          workflowId = workflowId,
          status = status,
          perPage = params.loadSize,
          page = page,
        )
      val items = resp.workflowRuns.map { it.toDomain(fullName) }
      if (page == 1 && items.isNotEmpty()) {
        workflowRunDao.upsertAll(items.map { it.toEntity() })
      }
      LoadResult.Page(
        data = items,
        prevKey = if (page == 1) null else page - 1,
        nextKey = if (items.size < params.loadSize) null else page + 1,
      )
    } catch (e: Exception) {
      LoadResult.Error(e)
    }
  }
}

class NotificationsPagingSource(
  private val api: GitHubApiService,
  private val all: Boolean,
  private val participating: Boolean,
) : PagingSource<Int, GitHubNotification>() {
  override fun getRefreshKey(state: PagingState<Int, GitHubNotification>): Int? =
    state.anchorPosition?.let { pos ->
      state.closestPageToPosition(pos)?.prevKey?.plus(1)
        ?: state.closestPageToPosition(pos)?.nextKey?.minus(1)
    }

  override suspend fun load(params: LoadParams<Int>): LoadResult<Int, GitHubNotification> {
    val page = params.key ?: 1
    return try {
      val items =
        api.getNotifications(
          all = all,
          participating = participating,
          perPage = params.loadSize,
          page = page,
        ).map { it.toDomain() }
      LoadResult.Page(
        data = items,
        prevKey = if (page == 1) null else page - 1,
        nextKey = if (items.size < params.loadSize) null else page + 1,
      )
    } catch (e: Exception) {
      LoadResult.Error(e)
    }
  }
}

class SearchReposPagingSource(
  private val api: GitHubApiService,
  private val query: String,
) : PagingSource<Int, GitHubRepo>() {
  override fun getRefreshKey(state: PagingState<Int, GitHubRepo>): Int? = null

  override suspend fun load(params: LoadParams<Int>): LoadResult<Int, GitHubRepo> {
    if (query.isBlank()) return LoadResult.Page(emptyList(), null, null)
    val page = params.key ?: 1
    return try {
      val items = api.searchRepositories(query, perPage = params.loadSize, page = page).items.map { it.toDomain() }
      LoadResult.Page(
        data = items,
        prevKey = if (page == 1) null else page - 1,
        nextKey = if (items.size < params.loadSize) null else page + 1,
      )
    } catch (e: Exception) {
      LoadResult.Error(e)
    }
  }
}

class SearchUsersPagingSource(
  private val api: GitHubApiService,
  private val query: String,
) : PagingSource<Int, GitHubUser>() {
  override fun getRefreshKey(state: PagingState<Int, GitHubUser>): Int? = null

  override suspend fun load(params: LoadParams<Int>): LoadResult<Int, GitHubUser> {
    if (query.isBlank()) return LoadResult.Page(emptyList(), null, null)
    val page = params.key ?: 1
    return try {
      val items = api.searchUsers(query, perPage = params.loadSize, page = page).items.map { it.toDomain() }
      LoadResult.Page(
        data = items,
        prevKey = if (page == 1) null else page - 1,
        nextKey = if (items.size < params.loadSize) null else page + 1,
      )
    } catch (e: Exception) {
      LoadResult.Error(e)
    }
  }
}
