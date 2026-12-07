package com.example.data.dto

import com.example.data.local.CachedIssueEntity
import com.example.data.local.CachedRepoEntity
import com.example.data.local.CachedWorkflowRunEntity
import com.example.domain.model.DiffFile
import com.example.domain.model.GistFile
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
import com.example.domain.model.WorkflowStep

fun UserDto.toDomain(): GitHubUser =
  GitHubUser(
    id = id,
    login = login,
    name = name,
    avatarUrl = avatarUrl,
    bio = bio,
    company = company,
    location = location,
    blog = blog,
    htmlUrl = htmlUrl,
    publicRepos = publicRepos,
    totalPrivateRepos = totalPrivateRepos,
    followers = followers,
    following = following,
    publicGists = publicGists,
    type = type,
    createdAt = createdAt,
  )

fun RepoDto.toDomain(): GitHubRepo =
  GitHubRepo(
    id = id,
    name = name,
    fullName = fullName,
    ownerLogin = owner.login,
    ownerAvatarUrl = owner.avatarUrl,
    description = description,
    isPrivate = isPrivate,
    isFork = fork,
    language = language,
    stargazersCount = stargazersCount,
    forksCount = forksCount,
    watchersCount = watchersCount,
    openIssuesCount = openIssuesCount,
    defaultBranch = defaultBranch,
    htmlUrl = htmlUrl,
    updatedAt = updatedAt,
    pushedAt = pushedAt,
    licenseName = license?.spdxId ?: license?.name,
    topics = topics,
    archived = archived,
  )

fun GitHubRepo.toEntity(scope: String): CachedRepoEntity =
  CachedRepoEntity(
    id = id,
    ownerLogin = ownerLogin,
    name = name,
    fullName = fullName,
    ownerAvatarUrl = ownerAvatarUrl,
    description = description,
    isPrivate = isPrivate,
    isFork = isFork,
    language = language,
    stargazersCount = stargazersCount,
    forksCount = forksCount,
    watchersCount = watchersCount,
    openIssuesCount = openIssuesCount,
    defaultBranch = defaultBranch,
    htmlUrl = htmlUrl,
    updatedAt = updatedAt,
    pushedAt = pushedAt,
    licenseName = licenseName,
    cachedScope = scope,
  )

fun CachedRepoEntity.toDomain(): GitHubRepo =
  GitHubRepo(
    id = id,
    name = name,
    fullName = fullName,
    ownerLogin = ownerLogin,
    ownerAvatarUrl = ownerAvatarUrl,
    description = description,
    isPrivate = isPrivate,
    isFork = isFork,
    language = language,
    stargazersCount = stargazersCount,
    forksCount = forksCount,
    watchersCount = watchersCount,
    openIssuesCount = openIssuesCount,
    defaultBranch = defaultBranch,
    htmlUrl = htmlUrl,
    updatedAt = updatedAt,
    pushedAt = pushedAt,
    licenseName = licenseName,
  )

fun ContentDto.toDomain(): RepoContentItem =
  RepoContentItem(
    name = name,
    path = path,
    sha = sha,
    size = size,
    type = type,
    htmlUrl = htmlUrl,
    downloadUrl = downloadUrl,
    contentBase64 = content,
    encoding = encoding,
  )

fun DiffFileDto.toDomain(): DiffFile =
  DiffFile(
    filename = filename,
    status = status,
    additions = additions,
    deletions = deletions,
    patch = patch,
  )

fun CommitListItemDto.toDomain(): GitHubCommit =
  GitHubCommit(
    sha = sha,
    message = commit.message,
    authorName = commit.author?.name ?: author?.login ?: "Unknown",
    authorLogin = author?.login,
    authorAvatarUrl = author?.avatarUrl,
    date = commit.author?.date ?: "",
    additions = stats?.additions ?: 0,
    deletions = stats?.deletions ?: 0,
    files = files.map { it.toDomain() },
  )

fun LabelDto.toDomain(): GitHubLabel =
  GitHubLabel(id = id, name = name, colorHex = color, description = description)

fun IssueDto.toDomain(): GitHubIssue =
  GitHubIssue(
    id = id,
    number = number,
    title = title,
    body = body,
    state = state,
    authorLogin = user.login,
    authorAvatarUrl = user.avatarUrl,
    commentsCount = comments,
    createdAt = createdAt,
    updatedAt = updatedAt,
    labels = labels.map { it.toDomain() },
    assignees = assignees.map { it.login },
    isPullRequest = pullRequest != null,
    htmlUrl = htmlUrl,
  )

fun GitHubIssue.toEntity(repoFullName: String): CachedIssueEntity =
  CachedIssueEntity(
    id = id,
    repoFullName = repoFullName,
    number = number,
    title = title,
    body = body,
    state = state,
    authorLogin = authorLogin,
    authorAvatarUrl = authorAvatarUrl,
    commentsCount = commentsCount,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPullRequest = isPullRequest,
    htmlUrl = htmlUrl,
  )

fun CachedIssueEntity.toDomain(): GitHubIssue =
  GitHubIssue(
    id = id,
    number = number,
    title = title,
    body = body,
    state = state,
    authorLogin = authorLogin,
    authorAvatarUrl = authorAvatarUrl,
    commentsCount = commentsCount,
    createdAt = createdAt,
    updatedAt = updatedAt,
    labels = emptyList(),
    assignees = emptyList(),
    isPullRequest = isPullRequest,
    htmlUrl = htmlUrl,
  )

fun CommentDto.toDomain(): IssueComment =
  IssueComment(
    id = id,
    body = body,
    authorLogin = user.login,
    authorAvatarUrl = user.avatarUrl,
    createdAt = createdAt,
    updatedAt = updatedAt,
  )

fun PullRequestDto.toDomain(): GitHubPullRequest =
  GitHubPullRequest(
    id = id,
    number = number,
    title = title,
    body = body,
    state = state,
    merged = merged,
    mergeable = mergeable,
    draft = draft,
    authorLogin = user.login,
    authorAvatarUrl = user.avatarUrl,
    headRef = head.ref,
    baseRef = base.ref,
    commitsCount = commits,
    additions = additions,
    deletions = deletions,
    changedFiles = changedFiles,
    commentsCount = comments,
    createdAt = createdAt,
    updatedAt = updatedAt,
    labels = labels.map { it.toDomain() },
    htmlUrl = htmlUrl,
  )

fun PullReviewDto.toDomain(): PullReview =
  PullReview(
    id = id,
    authorLogin = user.login,
    authorAvatarUrl = user.avatarUrl,
    state = state,
    body = body,
    submittedAt = submittedAt,
  )

fun WorkflowDto.toDomain(): GitHubWorkflow =
  GitHubWorkflow(id = id, name = name, path = path, state = state, htmlUrl = htmlUrl)

fun WorkflowRunDto.toDomain(repoFullName: String): WorkflowRun =
  WorkflowRun(
    id = id,
    name = name ?: "Workflow Run #$runNumber",
    workflowId = workflowId,
    repoFullName = repoFullName,
    status = status ?: "unknown",
    conclusion = conclusion,
    headBranch = headBranch,
    headSha = headSha,
    event = event,
    runNumber = runNumber,
    actorLogin = actor?.login,
    actorAvatarUrl = actor?.avatarUrl,
    createdAt = createdAt,
    updatedAt = updatedAt,
    htmlUrl = htmlUrl,
  )

fun WorkflowRun.toEntity(): CachedWorkflowRunEntity =
  CachedWorkflowRunEntity(
    id = id,
    repoFullName = repoFullName,
    name = name,
    workflowId = workflowId,
    status = status,
    conclusion = conclusion,
    headBranch = headBranch,
    headSha = headSha,
    event = event,
    runNumber = runNumber,
    actorLogin = actorLogin,
    actorAvatarUrl = actorAvatarUrl,
    createdAt = createdAt,
    updatedAt = updatedAt,
    htmlUrl = htmlUrl,
  )

fun CachedWorkflowRunEntity.toDomain(): WorkflowRun =
  WorkflowRun(
    id = id,
    name = name,
    workflowId = workflowId,
    repoFullName = repoFullName,
    status = status,
    conclusion = conclusion,
    headBranch = headBranch,
    headSha = headSha,
    event = event,
    runNumber = runNumber,
    actorLogin = actorLogin,
    actorAvatarUrl = actorAvatarUrl,
    createdAt = createdAt,
    updatedAt = updatedAt,
    htmlUrl = htmlUrl,
  )

fun WorkflowJobDto.toDomain(): WorkflowJob =
  WorkflowJob(
    id = id,
    name = name,
    status = status,
    conclusion = conclusion,
    startedAt = startedAt,
    completedAt = completedAt,
    steps = steps.map { WorkflowStep(it.name, it.status, it.conclusion, it.number) },
  )

fun ArtifactDto.toDomain(): WorkflowArtifact =
  WorkflowArtifact(
    id = id,
    name = name,
    sizeInBytes = sizeInBytes,
    expired = expired,
    archiveDownloadUrl = archiveDownloadUrl,
    createdAt = createdAt,
  )

fun NotificationDto.toDomain(): GitHubNotification =
  GitHubNotification(
    id = id,
    unread = unread,
    reason = reason,
    updatedAt = updatedAt,
    subjectTitle = subject.title,
    subjectType = subject.type,
    subjectUrl = subject.url,
    repoFullName = repository.fullName,
  )

fun EventDto.toDomain(): GitHubEvent {
  val actionLabel =
    when (type) {
      "PushEvent" -> "pushed commits to"
      "CreateEvent" -> "created branch/tag in"
      "PullRequestEvent" -> "updated a pull request in"
      "IssuesEvent" -> "updated an issue in"
      "IssueCommentEvent" -> "commented on"
      "WatchEvent" -> "starred"
      "ForkEvent" -> "forked"
      "ReleaseEvent" -> "published a release in"
      "WorkflowRunEvent" -> "triggered workflow in"
      else -> "interacted with"
    }
  return GitHubEvent(
    id = id,
    type = type,
    actorLogin = actor.login,
    actorAvatarUrl = actor.avatarUrl,
    repoName = repo.name,
    createdAt = createdAt,
    summary = "${actor.login} $actionLabel ${repo.name}",
  )
}

fun ReleaseDto.toDomain(): GitHubRelease =
  GitHubRelease(
    id = id,
    tagName = tagName,
    name = name,
    body = body,
    prerelease = prerelease,
    publishedAt = publishedAt,
    authorLogin = author?.login,
  )

fun GistDto.toDomain(): GitHubGist =
  GitHubGist(
    id = id,
    description = description,
    isPublic = isPublic,
    updatedAt = updatedAt,
    htmlUrl = htmlUrl,
    files =
      files.mapValues { (key, value) ->
        GistFile(
          filename = value.filename ?: key,
          language = value.language,
          size = value.size,
          content = value.content,
        )
      },
  )
