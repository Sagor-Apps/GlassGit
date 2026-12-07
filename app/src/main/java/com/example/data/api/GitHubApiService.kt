package com.example.data.api

import com.example.data.dto.ArtifactsResponseDto
import com.example.data.dto.BranchDto
import com.example.data.dto.CommentDto
import com.example.data.dto.CommitListItemDto
import com.example.data.dto.ContentDto
import com.example.data.dto.CreateCommentRequest
import com.example.data.dto.CreateIssueRequest
import com.example.data.dto.CreateOrUpdateGistRequest
import com.example.data.dto.CreateRepoRequest
import com.example.data.dto.DeleteFileRequest
import com.example.data.dto.EventDto
import com.example.data.dto.GistDto
import com.example.data.dto.IssueDto
import com.example.data.dto.LabelDto
import com.example.data.dto.MergePullRequest
import com.example.data.dto.NotificationDto
import com.example.data.dto.PullRequestDto
import com.example.data.dto.PullReviewDto
import com.example.data.dto.DiffFileDto
import com.example.data.dto.PutFileRequest
import com.example.data.dto.ReleaseDto
import com.example.data.dto.RepoDto
import com.example.data.dto.SearchCodeResponseDto
import com.example.data.dto.SearchIssuesResponseDto
import com.example.data.dto.SearchReposResponseDto
import com.example.data.dto.SearchUsersResponseDto
import com.example.data.dto.SubscriptionDto
import com.example.data.dto.SubscriptionRequest
import com.example.data.dto.TagDto
import com.example.data.dto.UpdateIssueRequest
import com.example.data.dto.UserDto
import com.example.data.dto.WorkflowDispatchRequest
import com.example.data.dto.WorkflowJobsResponseDto
import com.example.data.dto.WorkflowRunDto
import com.example.data.dto.WorkflowRunsResponseDto
import com.example.data.dto.WorkflowsResponseDto
import kotlinx.serialization.json.JsonElement
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface GitHubApiService {

  // --- Auth & User ---
  @GET("user")
  suspend fun getAuthenticatedUser(
    @Header("Authorization") authOverride: String? = null,
    @Header("X-Skip-Auth-Redirect") skipAuthRedirect: String? = null,
  ): UserDto

  @GET("users/{username}")
  suspend fun getUser(@Path("username") username: String): UserDto

  @GET("users/{username}/events")
  suspend fun getUserEvents(
    @Path("username") username: String,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<EventDto>

  @GET("users/{username}/received_events")
  suspend fun getReceivedEvents(
    @Path("username") username: String,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<EventDto>

  @GET("users/{username}/followers")
  suspend fun getFollowers(
    @Path("username") username: String,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<UserDto>

  @GET("users/{username}/following")
  suspend fun getFollowing(
    @Path("username") username: String,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<UserDto>

  @GET("user/following/{username}")
  suspend fun checkFollowing(@Path("username") username: String): Response<Unit>

  @PUT("user/following/{username}")
  suspend fun followUser(@Path("username") username: String): Response<Unit>

  @DELETE("user/following/{username}")
  suspend fun unfollowUser(@Path("username") username: String): Response<Unit>

  @GET("user/orgs")
  suspend fun getUserOrgs(
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<UserDto>

  // --- Repositories ---
  @GET("user/repos")
  suspend fun getOwnRepos(
    @Query("sort") sort: String = "updated",
    @Query("direction") direction: String = "desc",
    @Query("affiliation") affiliation: String = "owner,collaborator,organization_member",
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<RepoDto>

  @GET("user/starred")
  suspend fun getStarredRepos(
    @Query("sort") sort: String = "updated",
    @Query("direction") direction: String = "desc",
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<RepoDto>

  @GET("orgs/{org}/repos")
  suspend fun getOrgRepos(
    @Path("org") org: String,
    @Query("sort") sort: String = "updated",
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<RepoDto>

  @GET("users/{username}/repos")
  suspend fun getUserRepos(
    @Path("username") username: String,
    @Query("sort") sort: String = "updated",
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<RepoDto>

  @GET("repos/{owner}/{repo}")
  suspend fun getRepo(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
  ): RepoDto

  @POST("user/repos")
  suspend fun createRepo(@Body request: CreateRepoRequest): RepoDto

  @DELETE("repos/{owner}/{repo}")
  suspend fun deleteRepo(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
  ): Response<Unit>

  @GET("repos/{owner}/{repo}/languages")
  suspend fun getRepoLanguages(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
  ): Map<String, Long>

  @GET("repos/{owner}/{repo}/branches")
  suspend fun getBranches(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 50,
  ): List<BranchDto>

  @GET("repos/{owner}/{repo}/tags")
  suspend fun getTags(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 30,
  ): List<TagDto>

  @GET("repos/{owner}/{repo}/releases")
  suspend fun getReleases(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 20,
  ): List<ReleaseDto>

  @GET("repos/{owner}/{repo}/contributors")
  suspend fun getContributors(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 30,
  ): List<UserDto>

  @GET("repos/{owner}/{repo}/readme")
  suspend fun getReadme(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("ref") ref: String? = null,
  ): ContentDto

  @GET("user/starred/{owner}/{repo}")
  suspend fun checkStarred(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
  ): Response<Unit>

  @PUT("user/starred/{owner}/{repo}")
  suspend fun starRepo(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
  ): Response<Unit>

  @DELETE("user/starred/{owner}/{repo}")
  suspend fun unstarRepo(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
  ): Response<Unit>

  @GET("repos/{owner}/{repo}/subscription")
  suspend fun getSubscription(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
  ): Response<SubscriptionDto>

  @PUT("repos/{owner}/{repo}/subscription")
  suspend fun watchRepo(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Body body: SubscriptionRequest = SubscriptionRequest(subscribed = true),
  ): SubscriptionDto

  @DELETE("repos/{owner}/{repo}/subscription")
  suspend fun unwatchRepo(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
  ): Response<Unit>

  @POST("repos/{owner}/{repo}/forks")
  suspend fun forkRepo(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
  ): RepoDto

  // --- Contents & Commits ---
  @GET("repos/{owner}/{repo}/contents/{path}")
  suspend fun getContentsRaw(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path(value = "path", encoded = true) path: String,
    @Query("ref") ref: String? = null,
  ): JsonElement

  @PUT("repos/{owner}/{repo}/contents/{path}")
  suspend fun putFileContent(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path(value = "path", encoded = true) path: String,
    @Body request: PutFileRequest,
  ): JsonElement

  @HTTP(method = "DELETE", path = "repos/{owner}/{repo}/contents/{path}", hasBody = true)
  suspend fun deleteFileContent(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path(value = "path", encoded = true) path: String,
    @Body request: DeleteFileRequest,
  ): Response<Unit>

  @GET("repos/{owner}/{repo}/commits")
  suspend fun getCommits(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("sha") sha: String? = null,
    @Query("path") path: String? = null,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<CommitListItemDto>

  @GET("repos/{owner}/{repo}/commits/{ref}")
  suspend fun getCommitDetail(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("ref") ref: String,
  ): CommitListItemDto

  // --- Issues & Pull Requests ---
  @GET("repos/{owner}/{repo}/issues")
  suspend fun getIssues(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("state") state: String = "open",
    @Query("labels") labels: String? = null,
    @Query("assignee") assignee: String? = null,
    @Query("creator") creator: String? = null,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<IssueDto>

  @GET("repos/{owner}/{repo}/issues/{issue_number}")
  suspend fun getIssueDetail(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("issue_number") issueNumber: Int,
  ): IssueDto

  @POST("repos/{owner}/{repo}/issues")
  suspend fun createIssue(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Body request: CreateIssueRequest,
  ): IssueDto

  @PATCH("repos/{owner}/{repo}/issues/{issue_number}")
  suspend fun updateIssue(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("issue_number") issueNumber: Int,
    @Body request: UpdateIssueRequest,
  ): IssueDto

  @GET("repos/{owner}/{repo}/issues/{issue_number}/comments")
  suspend fun getIssueComments(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("issue_number") issueNumber: Int,
    @Query("per_page") perPage: Int = 50,
    @Query("page") page: Int = 1,
  ): List<CommentDto>

  @POST("repos/{owner}/{repo}/issues/{issue_number}/comments")
  suspend fun addIssueComment(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("issue_number") issueNumber: Int,
    @Body request: CreateCommentRequest,
  ): CommentDto

  @GET("repos/{owner}/{repo}/labels")
  suspend fun getLabels(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 50,
  ): List<LabelDto>

  @GET("repos/{owner}/{repo}/pulls")
  suspend fun getPullRequests(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("state") state: String = "open",
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<PullRequestDto>

  @GET("repos/{owner}/{repo}/pulls/{pull_number}")
  suspend fun getPullRequestDetail(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("pull_number") pullNumber: Int,
  ): PullRequestDto

  @GET("repos/{owner}/{repo}/pulls/{pull_number}/files")
  suspend fun getPullRequestFiles(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("pull_number") pullNumber: Int,
    @Query("per_page") perPage: Int = 50,
  ): List<DiffFileDto>

  @GET("repos/{owner}/{repo}/pulls/{pull_number}/reviews")
  suspend fun getPullRequestReviews(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("pull_number") pullNumber: Int,
  ): List<PullReviewDto>

  @PUT("repos/{owner}/{repo}/pulls/{pull_number}/merge")
  suspend fun mergePullRequest(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("pull_number") pullNumber: Int,
    @Body request: MergePullRequest,
  ): Response<Unit>

  // --- GitHub Actions ---
  @GET("repos/{owner}/{repo}/actions/workflows")
  suspend fun getWorkflows(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 50,
  ): WorkflowsResponseDto

  @GET("repos/{owner}/{repo}/actions/runs")
  suspend fun getWorkflowRuns(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("workflow_id") workflowId: Long? = null,
    @Query("status") status: String? = null,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): WorkflowRunsResponseDto

  @GET("repos/{owner}/{repo}/actions/runs/{run_id}")
  suspend fun getWorkflowRun(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("run_id") runId: Long,
  ): WorkflowRunDto

  @POST("repos/{owner}/{repo}/actions/workflows/{workflow_id}/dispatches")
  suspend fun dispatchWorkflow(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("workflow_id") workflowId: Long,
    @Body request: WorkflowDispatchRequest,
  ): Response<Unit>

  @POST("repos/{owner}/{repo}/actions/runs/{run_id}/rerun")
  suspend fun rerunWorkflow(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("run_id") runId: Long,
  ): Response<Unit>

  @POST("repos/{owner}/{repo}/actions/runs/{run_id}/rerun-failed-jobs")
  suspend fun rerunFailedJobs(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("run_id") runId: Long,
  ): Response<Unit>

  @POST("repos/{owner}/{repo}/actions/runs/{run_id}/cancel")
  suspend fun cancelWorkflowRun(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("run_id") runId: Long,
  ): Response<Unit>

  @GET("repos/{owner}/{repo}/actions/runs/{run_id}/jobs")
  suspend fun getWorkflowJobs(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("run_id") runId: Long,
    @Query("per_page") perPage: Int = 50,
  ): WorkflowJobsResponseDto

  @Streaming
  @GET("repos/{owner}/{repo}/actions/jobs/{job_id}/logs")
  suspend fun downloadJobLogs(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("job_id") jobId: Long,
  ): ResponseBody

  @GET("repos/{owner}/{repo}/actions/runs/{run_id}/artifacts")
  suspend fun getRunArtifacts(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("run_id") runId: Long,
    @Query("per_page") perPage: Int = 50,
  ): ArtifactsResponseDto

  @Streaming
  @GET("repos/{owner}/{repo}/actions/artifacts/{artifact_id}/zip")
  suspend fun downloadArtifactZip(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("artifact_id") artifactId: Long,
  ): ResponseBody

  // --- Notifications ---
  @GET("notifications")
  suspend fun getNotifications(
    @Query("all") all: Boolean = false,
    @Query("participating") participating: Boolean = false,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<NotificationDto>

  @PATCH("notifications/threads/{thread_id}")
  suspend fun markThreadRead(@Path("thread_id") threadId: String): Response<Unit>

  @PUT("notifications")
  suspend fun markAllNotificationsRead(): Response<Unit>

  // --- Search ---
  @GET("search/repositories")
  suspend fun searchRepositories(
    @Query("q") query: String,
    @Query("sort") sort: String? = null,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): SearchReposResponseDto

  @GET("search/users")
  suspend fun searchUsers(
    @Query("q") query: String,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): SearchUsersResponseDto

  @GET("search/code")
  suspend fun searchCode(
    @Query("q") query: String,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): SearchCodeResponseDto

  @GET("search/issues")
  suspend fun searchIssues(
    @Query("q") query: String,
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): SearchIssuesResponseDto

  // --- Gists ---
  @GET("gists")
  suspend fun getGists(
    @Query("per_page") perPage: Int = 30,
    @Query("page") page: Int = 1,
  ): List<GistDto>

  @GET("gists/{gist_id}")
  suspend fun getGist(@Path("gist_id") gistId: String): GistDto

  @POST("gists")
  suspend fun createGist(@Body request: CreateOrUpdateGistRequest): GistDto

  @PATCH("gists/{gist_id}")
  suspend fun updateGist(
    @Path("gist_id") gistId: String,
    @Body request: CreateOrUpdateGistRequest,
  ): GistDto
}
