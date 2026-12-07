package com.example.data.repository

import com.example.data.api.GitHubApiService
import com.example.data.api.GitHubAuthApiService
import com.example.data.dto.DeviceCodeResponseDto
import com.example.data.dto.toDomain
import com.example.data.local.AccountTokenStore
import com.example.data.local.SettingsDataStore
import com.example.domain.model.AppError
import com.example.domain.model.GitHubUser
import com.example.domain.model.StoredAccount
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthResult {
  data class Success(val user: GitHubUser) : AuthResult
  data class Failure(val error: AppError) : AuthResult
}

@Singleton
class AuthRepository @Inject constructor(
  private val api: GitHubApiService,
  private val authApi: GitHubAuthApiService,
  private val tokenStore: AccountTokenStore,
  private val settingsDataStore: SettingsDataStore,
) {
  val accounts: StateFlow<List<StoredAccount>> = tokenStore.accountsFlow
  val activeAccount: StateFlow<StoredAccount?> = tokenStore.activeAccountFlow

  fun hasActiveSession(): Boolean = !tokenStore.getActiveToken().isNullOrBlank()

  suspend fun loginWithPat(rawToken: String): AuthResult {
    val cleanToken = rawToken.trim()
    if (cleanToken.isBlank()) {
      return AuthResult.Failure(AppError.Validation("Please paste a valid GitHub Personal Access Token."))
    }
    return try {
      val userDto =
        api.getAuthenticatedUser(
          authOverride = "Bearer $cleanToken",
          skipAuthRedirect = "true",
        )
      val user = userDto.toDomain()
      tokenStore.saveAccount(
        account =
          StoredAccount(
            id = user.id,
            login = user.login,
            name = user.name,
            avatarUrl = user.avatarUrl,
          ),
        token = cleanToken,
      )
      AuthResult.Success(user)
    } catch (e: Exception) {
      AuthResult.Failure(ErrorMapper.map(e))
    }
  }

  suspend fun startDeviceFlow(clientId: String): Result<DeviceCodeResponseDto> {
    val cleanId = clientId.trim()
    if (cleanId.isBlank()) {
      return Result.failure(IllegalArgumentException("Please enter your GitHub OAuth App Client ID."))
    }
    settingsDataStore.setOAuthClientId(cleanId)
    return runCatching { authApi.requestDeviceCode(cleanId) }
  }

  suspend fun pollDeviceFlowToken(
    clientId: String,
    deviceCode: String,
    intervalSeconds: Int,
    expiresInSeconds: Int,
  ): AuthResult {
    var pollIntervalMs = (intervalSeconds.coerceAtLeast(5)) * 1000L
    val deadline = System.currentTimeMillis() + (expiresInSeconds * 1000L)

    while (System.currentTimeMillis() < deadline) {
      delay(pollIntervalMs)
      val response =
        try {
          authApi.pollAccessToken(clientId = clientId.trim(), deviceCode = deviceCode)
        } catch (e: Exception) {
          return AuthResult.Failure(ErrorMapper.map(e))
        }

      if (!response.accessToken.isNullOrBlank()) {
        return loginWithPat(response.accessToken)
      }

      when (response.error) {
        "authorization_pending" -> Unit
        "slow_down" -> pollIntervalMs += 5000L
        "expired_token" ->
          return AuthResult.Failure(AppError.Timeout("Device code expired. Please request a new code."))
        "access_denied" ->
          return AuthResult.Failure(AppError.Unauthorized("Authorization was denied on GitHub."))
        else ->
          return AuthResult.Failure(
            AppError.Unknown(response.errorDescription ?: response.error ?: "OAuth failed.")
          )
      }
    }
    return AuthResult.Failure(AppError.Timeout("Device authorization timed out."))
  }

  suspend fun getSavedOAuthClientId(): String = settingsDataStore.settingsFlow.first().oauthClientId

  fun switchAccount(accountId: Long) {
    tokenStore.switchAccount(accountId)
  }

  fun removeAccount(accountId: Long) {
    tokenStore.removeAccount(accountId)
  }

  fun logoutCurrentAccount() {
    tokenStore.clearActiveSession()
  }
}
