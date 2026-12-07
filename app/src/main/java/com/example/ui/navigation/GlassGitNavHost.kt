package com.example.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AuthRepository
import com.example.di.UnauthorizedEventBus
import com.example.domain.model.AppSettings
import com.example.ui.components.glass.GlassBottomBar
import com.example.ui.components.glass.GlassNavDestination
import com.example.ui.components.glass.GlassSurface
import com.example.ui.screens.actions.ActionsScreen
import com.example.ui.screens.actions.RunDetailScreen
import com.example.ui.screens.auth.LoginScreen
import com.example.ui.screens.code.CodeBrowserScreen
import com.example.ui.screens.code.CommitDetailScreen
import com.example.ui.screens.code.CommitHistoryScreen
import com.example.ui.screens.code.FileViewerScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.issues.IssueDetailScreen
import com.example.ui.screens.issues.IssuesScreen
import com.example.ui.screens.issues.PullDetailScreen
import com.example.ui.screens.notifications.NotificationsScreen
import com.example.ui.screens.profile.GistsScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.repos.RepoDetailScreen
import com.example.ui.screens.repos.ReposScreen
import com.example.ui.screens.search.SearchScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.theme.LocalGlassTokens
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AppRootViewModel @Inject constructor(
  val authRepository: AuthRepository,
  val unauthorizedEventBus: UnauthorizedEventBus,
  settingsDataStore: SettingsDataStore,
) : ViewModel() {
  val settings: StateFlow<AppSettings> =
    settingsDataStore.settingsFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      AppSettings(),
    )
}

@Composable
fun GlassGitRoot(
  rootViewModel: AppRootViewModel = hiltViewModel(),
) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = navBackStackEntry?.destination
  val tokens = LocalGlassTokens.current

  // Auto-handle 401 by clearing active token & returning to Login
  LaunchedEffect(Unit) {
    rootViewModel.unauthorizedEventBus.events.collect {
      rootViewModel.authRepository.logoutCurrentAccount()
      navController.navigate(AppRoute.Login) {
        popUpTo(0) { inclusive = true }
      }
    }
  }

  val startDest: AppRoute =
    if (rootViewModel.authRepository.hasActiveSession()) AppRoute.Home else AppRoute.Login

  val topDestinations =
    listOf(
      GlassNavDestination("home", stringResource(R.string.nav_home), Icons.Filled.Home, Icons.Outlined.Home),
      GlassNavDestination("repos", stringResource(R.string.nav_repos), Icons.Filled.Folder, Icons.Outlined.Folder),
      GlassNavDestination("actions", stringResource(R.string.nav_actions), Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
      GlassNavDestination("notifications", stringResource(R.string.nav_notifications), Icons.Filled.Notifications, Icons.Outlined.Notifications),
      GlassNavDestination("profile", stringResource(R.string.nav_profile), Icons.Filled.Person, Icons.Outlined.Person),
    )

  val selectedTopIndex =
    when {
      currentDest?.hasRoute<AppRoute.Home>() == true -> 0
      currentDest?.hasRoute<AppRoute.Repos>() == true -> 1
      currentDest?.hasRoute<AppRoute.Actions>() == true &&
        (navBackStackEntry?.toRoute<AppRoute.Actions>()?.owner.isNullOrBlank()) -> 2
      currentDest?.hasRoute<AppRoute.Notifications>() == true -> 3
      currentDest?.hasRoute<AppRoute.Profile>() == true -> 4
      else -> -1
    }

  val showMainNav = selectedTopIndex >= 0

  fun navigateTopLevel(index: Int) {
    val target: AppRoute =
      when (index) {
        0 -> AppRoute.Home
        1 -> AppRoute.Repos
        2 -> AppRoute.Actions()
        3 -> AppRoute.Notifications
        else -> AppRoute.Profile
      }
    navController.navigate(target) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpandedWidth = maxWidth >= 840.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (isExpandedWidth && showMainNav) {
        GlassSurface(
          modifier = Modifier.fillMaxHeight().statusBarsPadding().padding(12.dp),
          shape = RoundedCornerShape(28.dp),
          elevated = true,
          enableBlur = true,
          tintOverride = tokens.chromeTint,
        ) {
          NavigationRail(
            containerColor = Color.Transparent,
            modifier = Modifier.padding(vertical = 8.dp),
          ) {
            topDestinations.forEachIndexed { idx, dest ->
              val selected = idx == selectedTopIndex
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopLevel(idx) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
              )
            }
          }
        }
      }

      Box(modifier = Modifier.weight(1f).fillMaxSize()) {
        val topLevelRoutes = setOf(
          AppRoute.Home::class.qualifiedName,
          AppRoute.Repos::class.qualifiedName,
          AppRoute.Notifications::class.qualifiedName,
          AppRoute.Profile::class.qualifiedName,
        )
        NavHost(
          navController = navController,
          startDestination = startDest,
          enterTransition = {
            val isTopTab =
              targetState.destination.route in topLevelRoutes &&
                initialState.destination.route in topLevelRoutes
            if (isTopTab) {
              fadeIn(tween(190, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.985f, animationSpec = tween(190))
            } else {
              slideInHorizontally(
                animationSpec = tween(250, easing = FastOutSlowInEasing),
                initialOffsetX = { it / 4 },
              ) + fadeIn(tween(220))
            }
          },
          exitTransition = {
            val isTopTab =
              targetState.destination.route in topLevelRoutes &&
                initialState.destination.route in topLevelRoutes
            if (isTopTab) {
              fadeOut(tween(150)) + scaleOut(targetScale = 1.015f, animationSpec = tween(150))
            } else {
              slideOutHorizontally(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                targetOffsetX = { -it / 6 },
              ) + fadeOut(tween(180))
            }
          },
          popEnterTransition = {
            slideInHorizontally(
              animationSpec = tween(240, easing = FastOutSlowInEasing),
              initialOffsetX = { -it / 6 },
            ) + fadeIn(tween(210))
          },
          popExitTransition = {
            slideOutHorizontally(
              animationSpec = tween(220, easing = FastOutSlowInEasing),
              targetOffsetX = { it / 4 },
            ) + fadeOut(tween(180))
          },
        ) {
          composable<AppRoute.Login> {
            val canGoBack = navController.previousBackStackEntry != null
            LoginScreen(
              onAuthSuccess = {
                navController.navigate(AppRoute.Home) {
                  popUpTo(0) { inclusive = true }
                }
              },
              onBackIfAvailable = if (canGoBack) { { navController.popBackStack() } } else null,
            )
          }

          composable<AppRoute.Home> {
            HomeScreen(
              onOpenSearch = { navController.navigate(AppRoute.Search) },
              onOpenSettings = { navController.navigate(AppRoute.Settings) },
              onOpenGists = { navController.navigate(AppRoute.Gists) },
              onOpenRepo = { owner, repo -> navController.navigate(AppRoute.RepoDetail(owner, repo)) },
              onOpenActions = { owner, repo -> navController.navigate(AppRoute.Actions(owner, repo)) },
            )
          }

          composable<AppRoute.Repos> {
            ReposScreen(
              onOpenRepo = { owner, repo -> navController.navigate(AppRoute.RepoDetail(owner, repo)) },
            )
          }

          composable<AppRoute.Actions> { entry ->
            val args = entry.toRoute<AppRoute.Actions>()
            val isNested = args.owner.isNotBlank() && args.repo.isNotBlank()
            ActionsScreen(
              owner = args.owner,
              repo = args.repo,
              onBackIfNested = if (isNested) { { navController.popBackStack() } } else null,
              onOpenRunDetail = { owner, repo, runId ->
                navController.navigate(AppRoute.RunDetail(owner, repo, runId))
              },
            )
          }

          composable<AppRoute.Notifications> {
            NotificationsScreen(
              onOpenRepo = { owner, repo -> navController.navigate(AppRoute.RepoDetail(owner, repo)) },
              onOpenIssue = { owner, repo, number -> navController.navigate(AppRoute.IssueDetail(owner, repo, number)) },
              onOpenPull = { owner, repo, number -> navController.navigate(AppRoute.PullDetail(owner, repo, number)) },
            )
          }

          composable<AppRoute.Profile> {
            ProfileScreen(
              username = null,
              onBackIfNested = null,
              onOpenSettings = { navController.navigate(AppRoute.Settings) },
              onOpenGists = { navController.navigate(AppRoute.Gists) },
              onOpenAddAccount = { navController.navigate(AppRoute.Login) },
              onOpenRepo = { owner, repo -> navController.navigate(AppRoute.RepoDetail(owner, repo)) },
              onOpenUser = { username -> navController.navigate(AppRoute.UserProfile(username)) },
            )
          }

          composable<AppRoute.UserProfile> { entry ->
            val args = entry.toRoute<AppRoute.UserProfile>()
            ProfileScreen(
              username = args.username,
              onBackIfNested = { navController.popBackStack() },
              onOpenSettings = { navController.navigate(AppRoute.Settings) },
              onOpenGists = { navController.navigate(AppRoute.Gists) },
              onOpenAddAccount = { navController.navigate(AppRoute.Login) },
              onOpenRepo = { owner, repo -> navController.navigate(AppRoute.RepoDetail(owner, repo)) },
              onOpenUser = { username -> navController.navigate(AppRoute.UserProfile(username)) },
            )
          }

          composable<AppRoute.RepoDetail> {
            RepoDetailScreen(
              onBack = { navController.popBackStack() },
              onOpenCode = { owner, repo, branch ->
                navController.navigate(AppRoute.CodeBrowser(owner, repo, branch, ""))
              },
              onOpenIssues = { owner, repo, tab ->
                navController.navigate(AppRoute.Issues(owner, repo, tab))
              },
              onOpenActions = { owner, repo ->
                navController.navigate(AppRoute.Actions(owner, repo))
              },
              onOpenCommits = { owner, repo, branch ->
                navController.navigate(AppRoute.CommitHistory(owner, repo, branch, ""))
              },
              onOpenUser = { username -> navController.navigate(AppRoute.UserProfile(username)) },
              onForkedRepo = { owner, repo -> navController.navigate(AppRoute.RepoDetail(owner, repo)) },
            )
          }

          composable<AppRoute.CodeBrowser> { entry ->
            val args = entry.toRoute<AppRoute.CodeBrowser>()
            CodeBrowserScreen(
              owner = args.owner,
              repo = args.repo,
              initialBranch = args.branch,
              initialPath = args.path,
              onBack = { navController.popBackStack() },
              onOpenFile = { owner, repo, branch, path ->
                navController.navigate(AppRoute.FileViewer(owner, repo, branch, path))
              },
              onOpenCommits = { owner, repo, branch, path ->
                navController.navigate(AppRoute.CommitHistory(owner, repo, branch, path))
              },
            )
          }

          composable<AppRoute.FileViewer> { entry ->
            val args = entry.toRoute<AppRoute.FileViewer>()
            FileViewerScreen(
              owner = args.owner,
              repo = args.repo,
              branch = args.branch,
              path = args.path,
              startInEdit = args.startInEdit,
              onBack = { navController.popBackStack() },
              onOpenFileCommits = { owner, repo, branch, path ->
                navController.navigate(AppRoute.CommitHistory(owner, repo, branch, path))
              },
            )
          }

          composable<AppRoute.CommitHistory> { entry ->
            val args = entry.toRoute<AppRoute.CommitHistory>()
            CommitHistoryScreen(
              owner = args.owner,
              repo = args.repo,
              branch = args.branch,
              path = args.path,
              onBack = { navController.popBackStack() },
              onOpenCommitDetail = { owner, repo, sha ->
                navController.navigate(AppRoute.CommitDetail(owner, repo, sha))
              },
            )
          }

          composable<AppRoute.CommitDetail> { entry ->
            val args = entry.toRoute<AppRoute.CommitDetail>()
            CommitDetailScreen(
              owner = args.owner,
              repo = args.repo,
              sha = args.sha,
              onBack = { navController.popBackStack() },
            )
          }

          composable<AppRoute.Issues> { entry ->
            val args = entry.toRoute<AppRoute.Issues>()
            IssuesScreen(
              owner = args.owner,
              repo = args.repo,
              initialTab = args.initialTab,
              onBack = { navController.popBackStack() },
              onOpenIssue = { owner, repo, number ->
                navController.navigate(AppRoute.IssueDetail(owner, repo, number))
              },
              onOpenPull = { owner, repo, number ->
                navController.navigate(AppRoute.PullDetail(owner, repo, number))
              },
            )
          }

          composable<AppRoute.IssueDetail> { entry ->
            val args = entry.toRoute<AppRoute.IssueDetail>()
            IssueDetailScreen(
              owner = args.owner,
              repo = args.repo,
              number = args.number,
              onBack = { navController.popBackStack() },
            )
          }

          composable<AppRoute.PullDetail> { entry ->
            val args = entry.toRoute<AppRoute.PullDetail>()
            PullDetailScreen(
              owner = args.owner,
              repo = args.repo,
              number = args.number,
              onBack = { navController.popBackStack() },
            )
          }

          composable<AppRoute.RunDetail> { entry ->
            val args = entry.toRoute<AppRoute.RunDetail>()
            RunDetailScreen(
              owner = args.owner,
              repo = args.repo,
              runId = args.runId,
              onBack = { navController.popBackStack() },
            )
          }

          composable<AppRoute.Search> {
            SearchScreen(
              onBack = { navController.popBackStack() },
              onOpenRepo = { owner, repo -> navController.navigate(AppRoute.RepoDetail(owner, repo)) },
              onOpenUser = { username -> navController.navigate(AppRoute.UserProfile(username)) },
              onOpenFile = { owner, repo, branch, path ->
                navController.navigate(AppRoute.FileViewer(owner, repo, branch, path))
              },
            )
          }

          composable<AppRoute.Gists> {
            GistsScreen(onBack = { navController.popBackStack() })
          }

          composable<AppRoute.Settings> {
            SettingsScreen(
              onBack = { navController.popBackStack() },
              onManageAccounts = { navController.navigate(AppRoute.Login) },
              onLoggedOut = {
                navController.navigate(AppRoute.Login) {
                  popUpTo(0) { inclusive = true }
                }
              },
            )
          }
        }

        if (!isExpandedWidth && showMainNav) {
          GlassBottomBar(
            destinations = topDestinations,
            selectedIndex = selectedTopIndex,
            onSelect = ::navigateTopLevel,
            modifier = Modifier.align(Alignment.BottomCenter),
          )
        }
      }
    }
  }
}
