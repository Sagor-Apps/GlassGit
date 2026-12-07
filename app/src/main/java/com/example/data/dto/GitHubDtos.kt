package com.example.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
  val id: Long,
  val login: String,
  val name: String? = null,
  @SerialName("avatar_url") val avatarUrl: String? = null,
  val bio: String? = null,
  val company: String? = null,
  val location: String? = null,
  val blog: String? = null,
  @SerialName("html_url") val htmlUrl: String = "",
  @SerialName("public_repos") val publicRepos: Int = 0,
  @SerialName("total_private_repos") val totalPrivateRepos: Int = 0,
  val followers: Int = 0,
  val following: Int = 0,
  @SerialName("public_gists") val publicGists: Int = 0,
  val type: String = "User",
  @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class LicenseDto(
  val name: String? = null,
  @SerialName("spdx_id") val spdxId: String? = null,
)

@Serializable
data class RepoDto(
  val id: Long,
  val name: String,
  @SerialName("full_name") val fullName: String,
  val owner: UserDto,
  val description: String? = null,
  @SerialName("private") val isPrivate: Boolean = false,
  val fork: Boolean = false,
  val language: String? = null,
  @SerialName("stargazers_count") val stargazersCount: Int = 0,
  @SerialName("forks_count") val forksCount: Int = 0,
  @SerialName("watchers_count") val watchersCount: Int = 0,
  @SerialName("open_issues_count") val openIssuesCount: Int = 0,
  @SerialName("default_branch") val defaultBranch: String = "main",
  @SerialName("html_url") val htmlUrl: String = "",
  @SerialName("updated_at") val updatedAt: String = "",
  @SerialName("pushed_at") val pushedAt: String? = null,
  val license: LicenseDto? = null,
  val topics: List<String> = emptyList(),
  val archived: Boolean = false,
)

@Serializable
data class CreateRepoRequest(
  val name: String,
  val description: String? = null,
  @SerialName("private") val isPrivate: Boolean = false,
  @SerialName("auto_init") val autoInit: Boolean = true,
)

@Serializable
data class BranchDto(
  val name: String,
  @SerialName("protected") val isProtected: Boolean = false,
)

@Serializable
data class TagDto(
  val name: String,
)

@Serializable
data class ReleaseDto(
  val id: Long,
  @SerialName("tag_name") val tagName: String,
  val name: String? = null,
  val body: String? = null,
  val prerelease: Boolean = false,
  @SerialName("published_at") val publishedAt: String? = null,
  val author: UserDto? = null,
)

@Serializable
data class SubscriptionDto(
  val subscribed: Boolean = false,
  val ignored: Boolean = false,
)

@Serializable
data class SubscriptionRequest(
  val subscribed: Boolean = true,
  val ignored: Boolean = false,
)

@Serializable
data class ContentDto(
  val name: String,
  val path: String,
  val sha: String,
  val size: Long = 0,
  val type: String,
  @SerialName("html_url") val htmlUrl: String? = null,
  @SerialName("download_url") val downloadUrl: String? = null,
  val content: String? = null,
  val encoding: String? = null,
)

@Serializable
data class PutFileRequest(
  val message: String,
  val content: String,
  val sha: String? = null,
  val branch: String? = null,
)

@Serializable
data class DeleteFileRequest(
  val message: String,
  val sha: String,
  val branch: String? = null,
)

@Serializable
data class CommitListItemDto(
  val sha: String,
  val commit: CommitMetaDto,
  val author: UserDto? = null,
  val stats: CommitStatsDto? = null,
  val files: List<DiffFileDto> = emptyList(),
)

@Serializable
data class CommitMetaDto(
  val message: String,
  val author: CommitPersonDto? = null,
)

@Serializable
data class CommitPersonDto(
  val name: String = "Unknown",
  val date: String = "",
)

@Serializable
data class CommitStatsDto(
  val additions: Int = 0,
  val deletions: Int = 0,
  val total: Int = 0,
)

@Serializable
data class DiffFileDto(
  val filename: String,
  val status: String,
  val additions: Int = 0,
  val deletions: Int = 0,
  val patch: String? = null,
)

@Serializable
data class LabelDto(
  val id: Long,
  val name: String,
  val color: String,
  val description: String? = null,
)

@Serializable
data class IssueDto(
  val id: Long,
  val number: Int,
  val title: String,
  val body: String? = null,
  val state: String,
  val user: UserDto,
  val comments: Int = 0,
  @SerialName("created_at") val createdAt: String,
  @SerialName("updated_at") val updatedAt: String,
  val labels: List<LabelDto> = emptyList(),
  val assignees: List<UserDto> = emptyList(),
  @SerialName("pull_request") val pullRequest: PullRefDto? = null,
  @SerialName("html_url") val htmlUrl: String = "",
)

@Serializable
data class PullRefDto(
  val url: String? = null,
)

@Serializable
data class CreateIssueRequest(
  val title: String,
  val body: String? = null,
  val labels: List<String>? = null,
)

@Serializable
data class UpdateIssueRequest(
  val title: String? = null,
  val body: String? = null,
  val state: String? = null,
)

@Serializable
data class CommentDto(
  val id: Long,
  val body: String,
  val user: UserDto,
  @SerialName("created_at") val createdAt: String,
  @SerialName("updated_at") val updatedAt: String,
)

@Serializable
data class CreateCommentRequest(
  val body: String,
)

@Serializable
data class PullBranchRefDto(
  val ref: String,
  val sha: String,
)

@Serializable
data class PullRequestDto(
  val id: Long,
  val number: Int,
  val title: String,
  val body: String? = null,
  val state: String,
  val merged: Boolean = false,
  val mergeable: Boolean? = null,
  val draft: Boolean = false,
  val user: UserDto,
  val head: PullBranchRefDto,
  val base: PullBranchRefDto,
  val commits: Int = 0,
  val additions: Int = 0,
  val deletions: Int = 0,
  @SerialName("changed_files") val changedFiles: Int = 0,
  val comments: Int = 0,
  @SerialName("created_at") val createdAt: String,
  @SerialName("updated_at") val updatedAt: String,
  val labels: List<LabelDto> = emptyList(),
  @SerialName("html_url") val htmlUrl: String = "",
)

@Serializable
data class PullReviewDto(
  val id: Long,
  val user: UserDto,
  val state: String,
  val body: String? = null,
  @SerialName("submitted_at") val submittedAt: String? = null,
)

@Serializable
data class MergePullRequest(
  @SerialName("commit_title") val commitTitle: String? = null,
  @SerialName("merge_method") val mergeMethod: String = "merge",
)

@Serializable
data class WorkflowsResponseDto(
  @SerialName("total_count") val totalCount: Int = 0,
  val workflows: List<WorkflowDto> = emptyList(),
)

@Serializable
data class WorkflowDto(
  val id: Long,
  val name: String,
  val path: String,
  val state: String,
  @SerialName("html_url") val htmlUrl: String = "",
)

@Serializable
data class WorkflowRunsResponseDto(
  @SerialName("total_count") val totalCount: Int = 0,
  @SerialName("workflow_runs") val workflowRuns: List<WorkflowRunDto> = emptyList(),
)

@Serializable
data class WorkflowRunDto(
  val id: Long,
  val name: String? = null,
  @SerialName("workflow_id") val workflowId: Long = 0,
  val status: String? = null,
  val conclusion: String? = null,
  @SerialName("head_branch") val headBranch: String? = null,
  @SerialName("head_sha") val headSha: String = "",
  val event: String = "",
  @SerialName("run_number") val runNumber: Int = 0,
  val actor: UserDto? = null,
  @SerialName("created_at") val createdAt: String = "",
  @SerialName("updated_at") val updatedAt: String = "",
  @SerialName("html_url") val htmlUrl: String = "",
)

@Serializable
data class WorkflowDispatchRequest(
  val ref: String,
  val inputs: Map<String, String> = emptyMap(),
)

@Serializable
data class WorkflowJobsResponseDto(
  @SerialName("total_count") val totalCount: Int = 0,
  val jobs: List<WorkflowJobDto> = emptyList(),
)

@Serializable
data class WorkflowJobDto(
  val id: Long,
  val name: String,
  val status: String,
  val conclusion: String? = null,
  @SerialName("started_at") val startedAt: String? = null,
  @SerialName("completed_at") val completedAt: String? = null,
  val steps: List<WorkflowStepDto> = emptyList(),
)

@Serializable
data class WorkflowStepDto(
  val name: String,
  val status: String,
  val conclusion: String? = null,
  val number: Int = 0,
)

@Serializable
data class ArtifactsResponseDto(
  @SerialName("total_count") val totalCount: Int = 0,
  val artifacts: List<ArtifactDto> = emptyList(),
)

@Serializable
data class ArtifactDto(
  val id: Long,
  val name: String,
  @SerialName("size_in_bytes") val sizeInBytes: Long = 0,
  val expired: Boolean = false,
  @SerialName("archive_download_url") val archiveDownloadUrl: String = "",
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class NotificationDto(
  val id: String,
  val unread: Boolean,
  val reason: String,
  @SerialName("updated_at") val updatedAt: String,
  val subject: NotificationSubjectDto,
  val repository: NotificationRepoDto,
)

@Serializable
data class NotificationSubjectDto(
  val title: String,
  val type: String,
  val url: String? = null,
)

@Serializable
data class NotificationRepoDto(
  @SerialName("full_name") val fullName: String,
)

@Serializable
data class SearchReposResponseDto(
  @SerialName("total_count") val totalCount: Int = 0,
  val items: List<RepoDto> = emptyList(),
)

@Serializable
data class SearchUsersResponseDto(
  @SerialName("total_count") val totalCount: Int = 0,
  val items: List<UserDto> = emptyList(),
)

@Serializable
data class SearchIssuesResponseDto(
  @SerialName("total_count") val totalCount: Int = 0,
  val items: List<IssueDto> = emptyList(),
)

@Serializable
data class SearchCodeResponseDto(
  @SerialName("total_count") val totalCount: Int = 0,
  val items: List<SearchCodeItemDto> = emptyList(),
)

@Serializable
data class SearchCodeItemDto(
  val name: String,
  val path: String,
  val sha: String,
  @SerialName("html_url") val htmlUrl: String = "",
  val repository: NotificationRepoDto,
)

@Serializable
data class EventDto(
  val id: String,
  val type: String,
  val actor: EventActorDto,
  val repo: EventRepoDto,
  @SerialName("created_at") val createdAt: String,
)

@Serializable
data class EventActorDto(
  val login: String,
  @SerialName("avatar_url") val avatarUrl: String? = null,
)

@Serializable
data class EventRepoDto(
  val name: String,
)

@Serializable
data class GistDto(
  val id: String,
  val description: String? = null,
  @SerialName("public") val isPublic: Boolean = true,
  @SerialName("updated_at") val updatedAt: String = "",
  @SerialName("html_url") val htmlUrl: String = "",
  val files: Map<String, GistFileDto> = emptyMap(),
)

@Serializable
data class GistFileDto(
  val filename: String? = null,
  val language: String? = null,
  val size: Int = 0,
  val content: String? = null,
)

@Serializable
data class CreateOrUpdateGistRequest(
  val description: String? = null,
  @SerialName("public") val isPublic: Boolean? = null,
  val files: Map<String, GistFileContentRequest>,
)

@Serializable
data class GistFileContentRequest(
  val content: String,
)

@Serializable
data class DeviceCodeResponseDto(
  @SerialName("device_code") val deviceCode: String,
  @SerialName("user_code") val userCode: String,
  @SerialName("verification_uri") val verificationUri: String,
  @SerialName("expires_in") val expiresIn: Int = 900,
  val interval: Int = 5,
)

@Serializable
data class OAuthTokenResponseDto(
  @SerialName("access_token") val accessToken: String? = null,
  @SerialName("token_type") val tokenType: String? = null,
  val scope: String? = null,
  val error: String? = null,
  @SerialName("error_description") val errorDescription: String? = null,
)

@Serializable
data class GitHubApiErrorDto(
  val message: String? = null,
)
