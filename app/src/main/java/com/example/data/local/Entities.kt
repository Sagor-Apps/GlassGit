package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_repos")
data class CachedRepoEntity(
  @PrimaryKey val id: Long,
  val ownerLogin: String,
  val name: String,
  val fullName: String,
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
  val cachedScope: String, // "owned", "starred", "org:<name>"
  val cachedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_issues")
data class CachedIssueEntity(
  @PrimaryKey val id: Long,
  val repoFullName: String,
  val number: Int,
  val title: String,
  val body: String?,
  val state: String,
  val authorLogin: String,
  val authorAvatarUrl: String?,
  val commentsCount: Int,
  val createdAt: String,
  val updatedAt: String,
  val isPullRequest: Boolean,
  val htmlUrl: String,
  val cachedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_files")
data class CachedFileEntity(
  @PrimaryKey val cacheKey: String, // "$owner/$repo/$branch/$path"
  val repoFullName: String,
  val branch: String,
  val path: String,
  val sha: String,
  val decodedText: String,
  val cachedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_workflow_runs")
data class CachedWorkflowRunEntity(
  @PrimaryKey val id: Long,
  val repoFullName: String,
  val name: String,
  val workflowId: Long,
  val status: String,
  val conclusion: String?,
  val headBranch: String?,
  val headSha: String,
  val event: String,
  val runNumber: Int,
  val actorLogin: String?,
  val actorAvatarUrl: String?,
  val createdAt: String,
  val updatedAt: String,
  val htmlUrl: String,
  val cachedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
  @PrimaryKey val query: String,
  val searchType: String,
  val timestampMillis: Long = System.currentTimeMillis(),
)
