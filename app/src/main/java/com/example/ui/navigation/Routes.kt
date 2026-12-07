package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
  @Serializable data object Login : AppRoute
  @Serializable data object Home : AppRoute
  @Serializable data object Repos : AppRoute
  @Serializable data class Actions(val owner: String = "", val repo: String = "") : AppRoute
  @Serializable data object Notifications : AppRoute
  @Serializable data object Profile : AppRoute

  @Serializable data class RepoDetail(val owner: String, val repo: String) : AppRoute
  @Serializable data class CodeBrowser(val owner: String, val repo: String, val branch: String, val path: String = "") : AppRoute
  @Serializable data class FileViewer(val owner: String, val repo: String, val branch: String, val path: String, val startInEdit: Boolean = false) : AppRoute
  @Serializable data class CommitHistory(val owner: String, val repo: String, val branch: String, val path: String = "") : AppRoute
  @Serializable data class CommitDetail(val owner: String, val repo: String, val sha: String) : AppRoute

  @Serializable data class Issues(val owner: String, val repo: String, val initialTab: Int = 0) : AppRoute
  @Serializable data class IssueDetail(val owner: String, val repo: String, val number: Int) : AppRoute
  @Serializable data class PullDetail(val owner: String, val repo: String, val number: Int) : AppRoute

  @Serializable data class RunDetail(val owner: String, val repo: String, val runId: Long) : AppRoute

  @Serializable data object Search : AppRoute
  @Serializable data class UserProfile(val username: String) : AppRoute
  @Serializable data object Gists : AppRoute
  @Serializable data object Settings : AppRoute
}
