package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonStyle
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassChip
import com.example.ui.components.glass.GlassConfirmDialog
import com.example.ui.components.glass.GlassTopBar
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.ThemeMode
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(
  onBack: () -> Unit,
  onManageAccounts: () -> Unit,
  onLoggedOut: () -> Unit,
  viewModel: SettingsViewModel = hiltViewModel(),
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val rateLimit by viewModel.rateLimit.collectAsStateWithLifecycle()
  val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
  val feedback by viewModel.feedback.collectAsStateWithLifecycle()
  val tokens = LocalGlassTokens.current
  var showLogoutConfirm by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
    GlassTopBar(title = "Settings", onBackClick = onBack)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (!feedback.isNullOrBlank()) {
        item {
          GlassCard(onClick = viewModel::clearFeedback, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
            Text(feedback!!, style = MaterialTheme.typography.bodySmall, color = tokens.accent.primary)
          }
        }
      }

      // Appearance
      item {
        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
          Text("Appearance", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
          Spacer(modifier = Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
              GlassChip(
                label = mode.label,
                selected = settings.themeMode == mode,
                onClick = { viewModel.setThemeMode(mode) },
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("AMOLED Black", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
              Text("Pure black backdrop in dark mode", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
            }
            Switch(checked = settings.amoledBlack, onCheckedChange = viewModel::setAmoledBlack)
          }

          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Reduce Transparency", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
              Text("Higher opacity surfaces & paused animations", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
            }
            Switch(checked = settings.reduceTransparency, onCheckedChange = viewModel::setReduceTransparency)
          }

          Spacer(modifier = Modifier.height(12.dp))
          Text("Accent Color", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(AccentPreset.entries) { preset ->
              val selected = settings.accentPreset == preset
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { viewModel.setAccentPreset(preset) },
              ) {
                Box(
                  modifier =
                    Modifier.size(38.dp)
                      .clip(CircleShape)
                      .background(preset.primary)
                      .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) tokens.textPrimary else tokens.borderHighlightBottomRight,
                        shape = CircleShape,
                      )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(preset.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
              }
            }
          }
        }
      }

      // Code Editor
      item {
        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
          Text("Code Viewer & Editor", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
          Spacer(modifier = Modifier.height(6.dp))
          Text("Font Size: ${settings.codeFontSizeSp} sp", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
          Slider(
            value = settings.codeFontSizeSp.toFloat(),
            onValueChange = { viewModel.setCodeFontSize(it.toInt()) },
            valueRange = 10f..22f,
            steps = 11,
          )
        }
      }

      // Rate Limit & Storage
      item {
        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
          Text("GitHub API & Cache", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Rate limit remaining: ${rateLimit.remaining} / ${rateLimit.limit}",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
          )
          if (rateLimit.resetEpochSeconds > 0L) {
            val resetTime = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(rateLimit.resetEpochSeconds * 1000L))
            Text(
              text = "Resets at $resetTime",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.textMuted,
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          GlassButton(
            onClick = viewModel::clearCache,
            style = GlassButtonStyle.SECONDARY,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Clear Offline & HTTP Cache")
          }
        }
      }

      // Account & About
      item {
        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
          Text("Account & About", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = activeAccount?.let { "Signed in as @${it.login}" } ?: "Not signed in",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
          )
          Text(
            text = "GlassGit v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textMuted,
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton(
              onClick = onManageAccounts,
              style = GlassButtonStyle.SECONDARY,
              modifier = Modifier.weight(1f),
            ) { Text("Accounts") }
            GlassButton(
              onClick = { showLogoutConfirm = true },
              style = GlassButtonStyle.DANGER,
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
              Text("Sign Out")
            }
          }
        }
      }
    }
  }

  if (showLogoutConfirm) {
    GlassConfirmDialog(
      title = "Sign Out?",
      message = "This removes the encrypted token for @${activeAccount?.login ?: "this account"} from this device.",
      confirmLabel = "Sign Out",
      destructive = true,
      onConfirm = {
        showLogoutConfirm = false
        viewModel.logoutCurrentAccount(onLoggedOut)
      },
      onDismiss = { showLogoutConfirm = false },
    )
  }
}
