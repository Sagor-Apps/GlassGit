package com.example.di

import android.content.Context
import com.example.BuildConfig
import com.example.data.api.GitHubApiService
import com.example.data.api.GitHubAuthApiService
import com.example.data.local.AccountTokenStore
import com.example.domain.model.RateLimitState
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class RateLimitTracker {
  private val _rateLimit = MutableStateFlow(RateLimitState())
  val rateLimit: StateFlow<RateLimitState> = _rateLimit.asStateFlow()

  fun update(limit: Int?, remaining: Int?, reset: Long?) {
    if (limit != null && remaining != null) {
      _rateLimit.value =
        RateLimitState(
          limit = limit,
          remaining = remaining,
          resetEpochSeconds = reset ?: _rateLimit.value.resetEpochSeconds,
        )
    }
  }
}

@Singleton
class UnauthorizedEventBus {
  private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
  val events: SharedFlow<Unit> = _events.asSharedFlow()

  fun emitUnauthorized() {
    _events.tryEmit(Unit)
  }
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

  @Provides
  @Singleton
  fun provideJson(): Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    encodeDefaults = true
  }

  @Provides
  @Singleton
  fun provideRateLimitTracker(): RateLimitTracker = RateLimitTracker()

  @Provides
  @Singleton
  fun provideUnauthorizedEventBus(): UnauthorizedEventBus = UnauthorizedEventBus()

  @Provides
  @Singleton
  fun provideHttpCache(@ApplicationContext context: Context): Cache {
    val cacheDir = File(context.cacheDir, "github_http_cache")
    return Cache(cacheDir, 25L * 1024L * 1024L)
  }

  @Provides
  @Singleton
  @Named("github_api_client")
  fun provideGitHubOkHttpClient(
    tokenStore: AccountTokenStore,
    rateLimitTracker: RateLimitTracker,
    unauthorizedEventBus: UnauthorizedEventBus,
    cache: Cache,
  ): OkHttpClient {
    val authAndHeadersInterceptor = Interceptor { chain ->
      val original = chain.request()
      val builder =
        original
          .newBuilder()
          .header("Accept", "application/vnd.github+json")
          .header("X-GitHub-Api-Version", "2022-11-28")
          .header("User-Agent", "GlassGit-Android/${BuildConfig.VERSION_NAME}")

      if (original.header("Authorization") == null) {
        tokenStore.getActiveToken()?.let { token ->
          builder.header("Authorization", "Bearer $token")
        }
      }

      val response = chain.proceed(builder.build())

      val limit = response.header("X-RateLimit-Limit")?.toIntOrNull()
      val remaining = response.header("X-RateLimit-Remaining")?.toIntOrNull()
      val reset = response.header("X-RateLimit-Reset")?.toLongOrNull()
      rateLimitTracker.update(limit, remaining, reset)

      if (response.code == 401 && original.header("X-Skip-Auth-Redirect") == null) {
        // Only emit if we had an active token that got rejected
        if (tokenStore.getActiveToken() != null) {
          unauthorizedEventBus.emitUnauthorized()
        }
      }
      response
    }

    val loggingInterceptor =
      HttpLoggingInterceptor().apply {
        redactHeader("Authorization")
        redactHeader("Cookie")
        level =
          if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
          else HttpLoggingInterceptor.Level.NONE
      }

    return OkHttpClient.Builder()
      .cache(cache)
      .addInterceptor(authAndHeadersInterceptor)
      .addInterceptor(loggingInterceptor)
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
      .build()
  }

  @Provides
  @Singleton
  @Named("github_oauth_client")
  fun provideOAuthOkHttpClient(): OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .build()

  @Provides
  @Singleton
  fun provideGitHubApiService(
    @Named("github_api_client") client: OkHttpClient,
    json: Json,
  ): GitHubApiService {
    val contentType = "application/json".toMediaType()
    return Retrofit.Builder()
      .baseUrl("https://api.github.com/")
      .client(client)
      .addConverterFactory(json.asConverterFactory(contentType))
      .build()
      .create(GitHubApiService::class.java)
  }

  @Provides
  @Singleton
  fun provideGitHubAuthApiService(
    @Named("github_oauth_client") client: OkHttpClient,
    json: Json,
  ): GitHubAuthApiService {
    val contentType = "application/json".toMediaType()
    return Retrofit.Builder()
      .baseUrl("https://github.com/")
      .client(client)
      .addConverterFactory(json.asConverterFactory(contentType))
      .build()
      .create(GitHubAuthApiService::class.java)
  }
}
