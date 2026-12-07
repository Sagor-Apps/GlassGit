package com.example.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.dto.DeviceCodeResponseDto
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthResult
import com.example.domain.model.StoredAccount
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
  val patInput: String = "",
  val oauthClientId: String = "",
  val useDeviceFlow: Boolean = false,
  val isLoading: Boolean = false,
  val deviceCode: DeviceCodeResponseDto? = null,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
  val savedAccounts: List<StoredAccount> = emptyList(),
  val authenticated: Boolean = false,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
  private val authRepository: AuthRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(LoginUiState())
  val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

  private var pollJob: Job? = null

  init {
    viewModelScope.launch {
      val savedId = authRepository.getSavedOAuthClientId()
      authRepository.accounts.collect { list ->
        _uiState.update { it.copy(savedAccounts = list, oauthClientId = it.oauthClientId.ifBlank { savedId }) }
      }
    }
  }

  fun onPatChanged(value: String) {
    _uiState.update { it.copy(patInput = value, errorMessage = null) }
  }

  fun onClientIdChanged(value: String) {
    _uiState.update { it.copy(oauthClientId = value, errorMessage = null) }
  }

  fun toggleAuthMode(deviceFlow: Boolean) {
    pollJob?.cancel()
    _uiState.update {
      it.copy(
        useDeviceFlow = deviceFlow,
        deviceCode = null,
        statusMessage = null,
        errorMessage = null,
        isLoading = false,
      )
    }
  }

  fun submitPat() {
    val token = _uiState.value.patInput
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = "Verifying token with GitHub...") }
      when (val result = authRepository.loginWithPat(token)) {
        is AuthResult.Success -> {
          _uiState.update { it.copy(isLoading = false, patInput = "", authenticated = true, statusMessage = null) }
        }
        is AuthResult.Failure -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = result.error.message, statusMessage = null) }
        }
      }
    }
  }

  fun startDeviceFlow() {
    val clientId = _uiState.value.oauthClientId
    pollJob?.cancel()
    pollJob =
      viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = "Requesting GitHub device code...") }
        val codeRes = authRepository.startDeviceFlow(clientId)
        codeRes.fold(
          onSuccess = { dto ->
            _uiState.update {
              it.copy(
                isLoading = true,
                deviceCode = dto,
                statusMessage = "Enter code ${dto.userCode} on GitHub, then wait for confirmation...",
              )
            }
            when (
              val authRes =
                authRepository.pollDeviceFlowToken(
                  clientId = clientId,
                  deviceCode = dto.deviceCode,
                  intervalSeconds = dto.interval,
                  expiresInSeconds = dto.expiresIn,
                )
            ) {
              is AuthResult.Success -> {
                _uiState.update {
                  it.copy(isLoading = false, deviceCode = null, statusMessage = null, authenticated = true)
                }
              }
              is AuthResult.Failure -> {
                _uiState.update {
                  it.copy(isLoading = false, errorMessage = authRes.error.message, statusMessage = null)
                }
              }
            }
          },
          onFailure = { err ->
            _uiState.update {
              it.copy(
                isLoading = false,
                errorMessage = err.localizedMessage ?: "Unable to start OAuth Device Flow.",
                statusMessage = null,
              )
            }
          },
        )
      }
  }

  fun selectExistingAccount(accountId: Long) {
    authRepository.switchAccount(accountId)
    _uiState.update { it.copy(authenticated = true) }
  }

  fun removeAccount(accountId: Long) {
    authRepository.removeAccount(accountId)
  }

  override fun onCleared() {
    pollJob?.cancel()
    super.onCleared()
  }
}
