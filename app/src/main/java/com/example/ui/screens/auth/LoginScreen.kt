package com.example.ui.screens.auth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonStyle
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassChip
import com.example.ui.components.glass.GlassSurface
import com.example.ui.components.glass.GlassTextField
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens

private const val GITHUB_PAT_CREATE_URL =
  "https://github.com/settings/tokens/new?scopes=repo,workflow,notifications,read:user&description=GlassGit%20Android"

@Composable
fun LoginScreen(
  onAuthSuccess: () -> Unit,
  onBackIfAvailable: (() -> Unit)? = null,
  viewModel: AuthViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current
  var revealToken by remember { mutableStateOf(false) }

  LaunchedEffect(state.authenticated) {
    if (state.authenticated) onAuthSuccess()
  }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Banner Card
      GlassSurface(
        shape = RoundedCornerShape(28.dp),
        elevated = true,
        enableBlur = true,
        shadowElevation = 14.dp,
      ) {
        Box(modifier = Modifier.fillMaxWidth().height(176.dp)) {
          Image(
            painter = painterResource(id = R.drawable.img_glass_git_hero_1796631851045),
            contentDescription = "GlassGit liquid glass hero illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(tokens.backgroundBase.copy(alpha = if (tokens.isDark) 0.45f else 0.25f))
          )
          Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.ic_glassgit_symbol_1796631850839),
                contentDescription = "GlassGit symbol",
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
              )
              Column {
                Text(
                  text = "GlassGit",
                  style = MaterialTheme.typography.headlineMedium,
                  color = tokens.textPrimary,
                )
                Text(
                  text = "Native GitHub Workspace",
                  style = MaterialTheme.typography.bodySmall,
                  color = tokens.textSecondary,
                )
              }
            }
            Text(
              text = "Encrypted on-device token vault. Direct HTTPS connection to GitHub API.",
              style = MaterialTheme.typography.bodyMedium,
              color = tokens.textPrimary,
            )
          }
        }
      }

      // Saved Multi-Account Switcher
      if (state.savedAccounts.isNotEmpty()) {
        GlassCard {
          Text(
            text = "Saved Accounts",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
          )
          Spacer(modifier = Modifier.height(10.dp))
          state.savedAccounts.forEach { acct ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { viewModel.selectExistingAccount(acct.id) }
                  .padding(vertical = 8.dp, horizontal = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              AsyncImage(
                model = acct.avatarUrl,
                contentDescription = acct.login,
                modifier = Modifier.size(38.dp).clip(CircleShape),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = acct.name ?: acct.login,
                  style = MaterialTheme.typography.titleSmall,
                  color = tokens.textPrimary,
                )
                Text(
                  text = "@${acct.login}",
                  style = MaterialTheme.typography.bodySmall,
                  color = tokens.textMuted,
                )
              }
              IconButton(onClick = { viewModel.removeAccount(acct.id) }) {
                Icon(
                  imageVector = Icons.Filled.DeleteOutline,
                  contentDescription = "Remove ${acct.login}",
                  tint = tokens.textMuted,
                )
              }
            }
          }
        }
      }

      // Auth Mode Selector
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassChip(
          label = "Personal Access Token",
          selected = !state.useDeviceFlow,
          onClick = { viewModel.toggleAuthMode(false) },
          leadingIcon = Icons.Filled.Key,
          modifier = Modifier.testTag("auth_mode_pat"),
        )
        GlassChip(
          label = "OAuth Device Flow",
          selected = state.useDeviceFlow,
          onClick = { viewModel.toggleAuthMode(true) },
          leadingIcon = Icons.Outlined.PhonelinkLock,
          modifier = Modifier.testTag("auth_mode_oauth"),
        )
      }

      if (!state.useDeviceFlow) {
        GlassCard {
          Text(
            text = "Sign in with Personal Access Token",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Recommended scopes for full functionality:",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
          )
          Spacer(modifier = Modifier.height(10.dp))

          val scopes =
            listOf(
              "repo" to "Browse, edit & commit code, manage issues & PRs",
              "workflow" to "Trigger, rerun & monitor GitHub Actions",
              "notifications" to "Read & clear inbox notifications",
              "read:user" to "Read profile, orgs & followers",
            )
          scopes.forEach { (scope, desc) ->
            Row(
              modifier = Modifier.padding(vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = GitHubColors.OpenGreen,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = scope,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = CodeFontFamily,
                color = tokens.accent.primary,
              )
              Text(
                text = "— $desc",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          GlassButton(
            onClick = {
              runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_PAT_CREATE_URL)))
              }
            },
            style = GlassButtonStyle.SECONDARY,
            modifier = Modifier.fillMaxWidth().testTag("create_pat_link_button"),
          ) {
            Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Create Token on GitHub")
          }

          Spacer(modifier = Modifier.height(14.dp))
          GlassTextField(
            value = state.patInput,
            onValueChange = viewModel::onPatChanged,
            label = "GitHub Token (ghp_... or github_pat_...)",
            placeholder = "Paste your token here",
            leadingIcon = Icons.Outlined.Lock,
            monospace = true,
            visualTransformation =
              if (revealToken) VisualTransformation.None else PasswordVisualTransformation(),
            trailingContent = {
              IconButton(onClick = { revealToken = !revealToken }) {
                Icon(
                  imageVector = if (revealToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = if (revealToken) "Hide token" else "Show token",
                  tint = tokens.textMuted,
                )
              }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { viewModel.submitPat() }),
            errorMessage = state.errorMessage,
            modifier = Modifier.testTag("pat_input_field"),
          )

          Spacer(modifier = Modifier.height(16.dp))
          GlassButton(
            onClick = viewModel::submitPat,
            enabled = !state.isLoading && state.patInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("login_submit_button"),
          ) {
            if (state.isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = tokens.backgroundBase,
              )
            }
            Text(if (state.isLoading) "Verifying..." else "Connect Account")
          }
        }
      } else {
        GlassCard {
          Text(
            text = "OAuth Device Flow (Optional)",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text =
              "Uses any public GitHub OAuth App Client ID with Device Flow enabled — no backend server needed.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
          )
          Spacer(modifier = Modifier.height(12.dp))
          GlassTextField(
            value = state.oauthClientId,
            onValueChange = viewModel::onClientIdChanged,
            label = "GitHub OAuth App Client ID",
            placeholder = "Ov23li...",
            monospace = true,
            errorMessage = state.errorMessage,
          )
          Spacer(modifier = Modifier.height(14.dp))
          GlassButton(
            onClick = viewModel::startDeviceFlow,
            enabled = !state.isLoading && state.oauthClientId.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(if (state.isLoading) "Waiting for GitHub..." else "Get Device Code")
          }

          state.deviceCode?.let { code ->
            Spacer(modifier = Modifier.height(14.dp))
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(18.dp))
                  .background(tokens.accent.primary.copy(alpha = 0.14f))
                  .border(1.dp, tokens.accent.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                  .padding(14.dp)
            ) {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text("Enter this code on GitHub", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                Text(
                  text = code.userCode,
                  style = MaterialTheme.typography.headlineMedium,
                  fontFamily = CodeFontFamily,
                  fontWeight = FontWeight.Bold,
                  color = tokens.textPrimary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  GlassButton(
                    onClick = {
                      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                      cm.setPrimaryClip(ClipData.newPlainText("GitHub Code", code.userCode))
                    },
                    style = GlassButtonStyle.SECONDARY,
                  ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Copy Code")
                  }
                  GlassButton(
                    onClick = {
                      runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(code.verificationUri)))
                      }
                    },
                  ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Open GitHub")
                  }
                }
              }
            }
          }
        }
      }

      if (!state.statusMessage.isNullOrBlank()) {
        Text(
          text = state.statusMessage!!,
          style = MaterialTheme.typography.bodySmall,
          color = tokens.accent.primary,
          modifier = Modifier.padding(horizontal = 6.dp),
        )
      }

      if (onBackIfAvailable != null) {
        GlassButton(
          onClick = onBackIfAvailable,
          style = GlassButtonStyle.GHOST,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Cancel")
        }
      }
    }
  }
}
