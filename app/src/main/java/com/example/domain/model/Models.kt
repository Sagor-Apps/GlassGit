package com.example.domain.model

import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode

sealed interface Resource<out T> {
  data object Loading : Resource<Nothing>
  data class Success<T>(val data: T, val fromCache: Boolean = false) : Resource<T>
  data class Error(val error: AppError, val cachedData: Any? = null) : Resource<Nothing>
}

sealed interface AppError {
  val message: String

  data class Unauthorized(override val message: String = "Token expired or invalid. Please sign in again.") : AppError
  data class Forbidden(override val message: String = "Access forbidden or rate limit exceeded.") : AppError
  data class NotFound(override val message: String = "Requested resource was not found.") : AppError
  data class Validation(override val message: String) : AppError
  data class Network(override val message: String = "Network unavailable. Check your connection.") : AppError
  data class Timeout(override val message: String = "Request timed out. Please retry.") : AppError
  data class Unknown(override val message: String = "Unexpected error occurred.") : AppError
}

data class RateLimitState(
  val limit: Int = 5000,
  val remaining: Int = 5000,
  val resetEpochSeconds: Long = 0L,
) {
  val isLow: Boolean
    get() = limit > 0 && remaining <= 200
}

data class StoredAccount(
  val id: Long,
  val login: String,
  val name: String?,
  val avatarUrl: String?,
)

data class AppSettings(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val amoledBlack: Boolean = false,
  val accentPreset: AccentPreset = AccentPreset.OCEAN_CYAN,
  val codeFontSizeSp: Int = 13,
  val reduceTransparency: Boolean = false,
  val oauthClientId: String = "",
)

data class GitHubUser(
  val id: Long,
  val login: String,
  val name: String? = null,
  val avatarUrl: String? = null,
  val bio: String? = null,
  val company: String? = null,
  val location: String? = null,
  val blog: String? = null,
  val htmlUrl: String = "",
  val publicRepos: Int = 0,
  val totalPrivateRepos: Int = 0,
  val followers: Int = 0,
  val following: Int = 0,
  val publicGists: Int = 0,
  val type: String = "User",
  val createdAt: String? = null,
)

data class GitHubRepo(
  val id: Long,
  val name: String,
  val fullName: String,
  val ownerLogin: String,
  val ownerAvatarUrl: String?,
  val description: String?,
  val isPrivate: Boolean,
  val isFork: Boolean,
  val language: String?,
  val stargazersCount: Int,
  val forksCount: Int,
  val watchersCount: Int,
  val openIssuesCount: Int,
  val defaultBranch: String,
  val htmlUrl: String,
  val updatedAt: String,
  val pushedAt: String?,
  val licenseName: String?,
  val topics: List<String> = emptyList(),
  val archived: Boolean = false,
)

data class RepoContentItem(
  val name: String,
  val path: String,
  val sha: String,
  val size: Long,
  val type: String, // "file", "dir", "symlink", "submodule"
  val htmlUrl: String?,
  val downloadUrl: String?,
  val contentBase64: String? = null,
  val encoding: String? = null,
)

data class GitHubCommit(
  val sha: String,
  val message: String,
  val authorName: String,
  val authorLogin: String?,
  val authorAvatarUrl: String?,
  val date: String,
  val additions: Int = 0,
  val deletions: Int = 0,
  val files: List<DiffFile> = emptyList(),
)

data class DiffFile(
  val filename: String,
  val status: String,
  val additions: Int,
  val deletions: Int,
  val patch: String?,
)

data class GitHubLabel(
  val id: Long,
  val name: String,
  val colorHex: String,
  val description: String? = null,
)

data class GitHubIssue(
  val id: Long,
  val number: Int,
  val title: String,
  val body: String?,
  val state: String, // "open", "closed"
  val authorLogin: String,
  val authorAvatarUrl: String?,
  val commentsCount: Int,
  val createdAt: String,
  val updatedAt: String,
  val labels: List<GitHubLabel>,
  val assignees: List<String>,
  val isPullRequest: Boolean,
  val htmlUrl: String,
)

data class IssueComment(
  val id: Long,
  val body: String,
  val authorLogin: String,
  val authorAvatarUrl: String?,
  val createdAt: String,
  val updatedAt: String,
)

data class GitHubPullRequest(
  val id: Long,
  val number: Int,
  val title: String,
  val body: String?,
  val state: String,
  val merged: Boolean,
  val mergeable: Boolean?,
  val draft: Boolean,
  val authorLogin: String,
  val authorAvatarUrl: String?,
  val headRef: String,
  val baseRef: String,
  val commitsCount: Int,
  val additions: Int,
  val deletions: Int,
  val changedFiles: Int,
  val commentsCount: Int,
  val createdAt: String,
  val updatedAt: String,
  val labels: List<GitHubLabel>,
  val htmlUrl: String,
)

data class PullReview(
  val id: Long,
  val authorLogin: String,
  val authorAvatarUrl: String?,
  val state: String, // APPROVED, CHANGES_REQUESTED, COMMENTED
  val body: String?,
  val submittedAt: String?,
)

data class GitHubWorkflow(
  val id: Long,
  val name: String,
  val path: String,
  val state: String,
  val htmlUrl: String,
)

data class WorkflowRun(
  val id: Long,
  val name: String,
  val workflowId: Long,
  val repoFullName: String,
  val status: String, // queued, in_progress, completed
  val conclusion: String?, // success, failure, cancelled, skipped, timed_out
  val headBranch: String?,
  val headSha: String,
  val event: String,
  val runNumber: Int,
  val actorLogin: String?,
  val actorAvatarUrl: String?,
  val createdAt: String,
  val updatedAt: String,
  val htmlUrl: String,
)

data class WorkflowJob(
  val id: Long,
  val name: String,
  val status: String,
  val conclusion: String?,
  val startedAt: String?,
  val completedAt: String?,
  val steps: List<WorkflowStep>,
)

data class WorkflowStep(
  val name: String,
  val status: String,
  val conclusion: String?,
  val number: Int,
)

data class WorkflowArtifact(
  val id: Long,
  val name: String,
  val sizeInBytes: Long,
  val expired: Boolean,
  val archiveDownloadUrl: String,
  val createdAt: String,
)

data class GitHubNotification(
  val id: String,
  val unread: Boolean,
  val reason: String,
  val updatedAt: String,
  val subjectTitle: String,
  val subjectType: String, // Issue, PullRequest, Release, Commit, Discussion
  val subjectUrl: String?,
  val repoFullName: String,
)

data class GitHubEvent(
  val id: String,
  val type: String,
  val actorLogin: String,
  val actorAvatarUrl: String?,
  val repoName: String,
  val createdAt: String,
  val summary: String,
)

data class GitHubRelease(
  val id: Long,
  val tagName: String,
  val name: String?,
  val body: String?,
  val prerelease: Boolean,
  val publishedAt: String?,
  val authorLogin: String?,
)

data class GitHubGist(
  val id: String,
  val description: String?,
  val isPublic: Boolean,
  val updatedAt: String,
  val htmlUrl: String,
  val files: Map<String, GistFile>,
)

data class GistFile(
  val filename: String,
  val language: String?,
  val size: Int,
  val content: String? = null,
)
