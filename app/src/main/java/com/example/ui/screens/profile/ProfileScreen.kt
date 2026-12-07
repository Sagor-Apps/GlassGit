package com.example.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonStyle
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassChip
import com.example.ui.components.glass.GlassErrorState
import com.example.ui.components.glass.GlassIconButton
import com.example.ui.components.glass.GlassShimmerBox
import com.example.ui.components.glass.GlassTopBar
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens

@Composable
fun ProfileScreen(
  username: String?,
  onBackIfNested: (() -> Unit)?,
  onOpenSettings: () -> Unit,
  onOpenGists: () -> Unit,
  onOpenAddAccount: () -> Unit,
  onOpenRepo: (owner: String, repo: String) -> Unit,
  onOpenUser: (username: String) -> Unit,
  viewModel: ProfileViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val accounts by viewModel.accounts.collectAsStateWithLifecycle()
  val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current
  var selectedTab by remember { mutableIntStateOf(0) } // 0=Top Repos, 1=Followers, 2=Following

  LaunchedEffect(username) {
    viewModel.loadProfile(username)
  }

  Column(modifier = Modifier.fillMaxSize()) {
    GlassTopBar(
      title = state.user?.login ?: "Profile",
      subtitle = state.user?.type ?: "GitHub User",
      onBackClick = onBackIfNested,
      actions = {
        if (state.isOwnProfile) {
          GlassIconButton(
            onClick = onOpenGists,
            icon = Icons.Filled.Code,
            contentDescription = "Gists",
          )
          GlassIconButton(
            onClick = onOpenSettings,
            icon = Icons.Filled.Settings,
            contentDescription = stringResource(R.string.cd_settings),
          )
        }
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (!state.actionMessage.isNullOrBlank()) {
        item {
          GlassCard(onClick = viewModel::clearMessage, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
            Text(state.actionMessage!!, style = MaterialTheme.typography.bodySmall, color = tokens.accent.primary)
          }
        }
      }

      if (state.isLoading) {
        items(3) { GlassShimmerBox(modifier = Modifier.widthIn(max = 680.dp), height = 110.dp) }
      } else if (state.errorMessage != null && state.user == null) {
        item {
          GlassErrorState(
            message = state.errorMessage!!,
            onRetry = { viewModel.loadProfile(username) },
            modifier = Modifier.widthIn(max = 680.dp),
          )
        }
      } else {
        val user = state.user ?: return@LazyColumn

        item {
          GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp), elevated = true) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              AsyncImage(
                model = user.avatarUrl,
                contentDescription = user.login,
                modifier = Modifier.size(70.dp).clip(CircleShape),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(user.name ?: user.login, style = MaterialTheme.typography.headlineMedium, color = tokens.textPrimary)
                Text("@${user.login}", style = MaterialTheme.typography.bodyMedium, color = tokens.accent.primary)
                if (!user.bio.isNullOrBlank()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(user.bio, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
              }
            }

            if (!user.company.isNullOrBlank() || !user.location.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (!user.company.isNullOrBlank()) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Business, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(15.dp))
                    Text(user.company, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                  }
                }
                if (!user.location.isNullOrBlank()) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(15.dp))
                    Text(user.location, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("${user.publicRepos} public repos", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
              Text("${user.followers} followers", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
              Text("${user.following} following", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
            }

            if (!state.isOwnProfile) {
              Spacer(modifier = Modifier.height(12.dp))
              GlassButton(
                onClick = viewModel::toggleFollow,
                style = if (state.isFollowingUser) GlassButtonStyle.SECONDARY else GlassButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(if (state.isFollowingUser) "Unfollow" else "Follow")
              }
            }
          }
        }

        // Multi-account switcher on own profile
        if (state.isOwnProfile && accounts.isNotEmpty()) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Accounts", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                GlassChip(
                  label = "Add Account",
                  selected = false,
                  onClick = onOpenAddAccount,
                  leadingIcon = Icons.Filled.PersonAdd,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              accounts.forEach { acct ->
                val isActive = acct.id == activeAccount?.id
                GlassCard(
                  onClick = { if (!isActive) viewModel.switchAccount(acct.id) },
                  elevated = isActive,
                  contentPadding = PaddingValues(10.dp),
                  modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AsyncImage(model = acct.avatarUrl, contentDescription = acct.login, modifier = Modifier.size(30.dp).clip(CircleShape))
                    Text("@${acct.login}", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                    if (isActive) {
                      Text("Active", style = MaterialTheme.typography.labelSmall, color = tokens.accent.primary)
                    }
                  }
                }
              }
            }
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            GlassChip("Top Repos (${state.repos.size})", selectedTab == 0, { selectedTab = 0 })
            GlassChip("Followers (${state.followers.size})", selectedTab == 1, { selectedTab = 1 })
            GlassChip("Following (${state.following.size})", selectedTab == 2, { selectedTab = 2 })
          }
        }

        when (selectedTab) {
          0 -> {
            items(state.repos, key = { it.id }) { repo ->
              GlassCard(
                onClick = { onOpenRepo(repo.ownerLogin, repo.name) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(repo.name, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = GitHubColors.PendingAmber, modifier = Modifier.size(14.dp))
                    Text("${repo.stargazersCount}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                  }
                }
                if (!repo.description.isNullOrBlank()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(repo.description, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
              }
            }
          }
          1 -> {
            items(state.followers, key = { it.id }) { follower ->
              GlassCard(
                onClick = { onOpenUser(follower.login) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  AsyncImage(model = follower.avatarUrl, contentDescription = follower.login, modifier = Modifier.size(34.dp).clip(CircleShape))
                  Text("@${follower.login}", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                }
              }
            }
          }
          2 -> {
            items(state.following, key = { it.id }) { followed ->
              GlassCard(
                onClick = { onOpenUser(followed.login) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  AsyncImage(model = followed.avatarUrl, contentDescription = followed.login, modifier = Modifier.size(34.dp).clip(CircleShape))
                  Text("@${followed.login}", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                }
              }
            }
          }
        }
      }
    }
  }
}
