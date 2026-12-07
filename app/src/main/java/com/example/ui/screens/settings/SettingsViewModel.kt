package com.example.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AuthRepository
import com.example.data.repository.GitHubRepository
import com.example.di.RateLimitTracker
import com.example.domain.model.AppSettings
import com.example.domain.model.RateLimitState
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
  private val settingsDataStore: SettingsDataStore,
  private val repository: GitHubRepository,
  private val authRepository: AuthRepository,
  rateLimitTracker: RateLimitTracker,
) : ViewModel() {

  val settings: StateFlow<AppSettings> =
    settingsDataStore.settingsFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      AppSettings(),
    )

  val rateLimit: StateFlow<RateLimitState> = rateLimitTracker.rateLimit
  val activeAccount = authRepository.activeAccount

  private val _feedback = MutableStateFlow<String?>(null)
  val feedback: StateFlow<String?> = _feedback.asStateFlow()

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
  }

  fun setAmoledBlack(enabled: Boolean) {
    viewModelScope.launch { settingsDataStore.setAmoledBlack(enabled) }
  }

  fun setAccentPreset(preset: AccentPreset) {
    viewModelScope.launch { settingsDataStore.setAccentPreset(preset) }
  }

  fun setCodeFontSize(sizeSp: Int) {
    viewModelScope.launch { settingsDataStore.setCodeFontSize(sizeSp) }
  }

  fun setReduceTransparency(enabled: Boolean) {
    viewModelScope.launch { settingsDataStore.setReduceTransparency(enabled) }
  }

  fun clearCache() {
    viewModelScope.launch {
      repository.clearAllCaches()
      _feedback.value = "Local Room & HTTP caches cleared."
    }
  }

  fun logoutCurrentAccount(onLoggedOut: () -> Unit) {
    authRepository.logoutCurrentAccount()
    if (!authRepository.hasActiveSession()) {
      onLoggedOut()
    } else {
      _feedback.value = "Switched to next saved account."
    }
  }

  fun clearFeedback() {
    _feedback.value = null
  }
}
