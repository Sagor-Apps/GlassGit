package com.example.data.repository

import com.example.data.dto.GitHubApiErrorDto
import com.example.domain.model.AppError
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object ErrorMapper {
  private val json = Json { ignoreUnknownKeys = true }

  fun map(throwable: Throwable): AppError =
    when (throwable) {
      is SocketTimeoutException -> AppError.Timeout()
      is UnknownHostException, is IOException -> AppError.Network()
      is HttpException -> {
        val errorBody = runCatching { throwable.response()?.errorBody()?.string() }.getOrNull()
        val apiMsg =
          errorBody?.let { body ->
            runCatching { json.decodeFromString<GitHubApiErrorDto>(body).message }.getOrNull()
          }
        when (throwable.code()) {
          401 -> AppError.Unauthorized(apiMsg ?: "Token expired or invalid. Please sign in again.")
          403 -> AppError.Forbidden(apiMsg ?: "Permission denied or GitHub API rate limit reached.")
          404 -> AppError.NotFound(apiMsg ?: "Repository or resource not found.")
          422 -> AppError.Validation(apiMsg ?: "GitHub rejected this request (validation error).")
          else -> AppError.Unknown(apiMsg ?: "GitHub API error (${throwable.code()}).")
        }
      }
      else -> AppError.Unknown(throwable.localizedMessage ?: "Unexpected error occurred.")
    }
}
