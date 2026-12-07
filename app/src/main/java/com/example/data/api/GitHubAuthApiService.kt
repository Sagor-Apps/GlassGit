package com.example.data.api

import com.example.data.dto.DeviceCodeResponseDto
import com.example.data.dto.OAuthTokenResponseDto
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Headers
import retrofit2.http.POST

interface GitHubAuthApiService {
  @Headers("Accept: application/json")
  @FormUrlEncoded
  @POST("login/device/code")
  suspend fun requestDeviceCode(
    @Field("client_id") clientId: String,
    @Field("scope") scope: String = "repo workflow notifications read:user",
  ): DeviceCodeResponseDto

  @Headers("Accept: application/json")
  @FormUrlEncoded
  @POST("login/oauth/access_token")
  suspend fun pollAccessToken(
    @Field("client_id") clientId: String,
    @Field("device_code") deviceCode: String,
    @Field("grant_type") grantType: String = "urn:ietf:params:oauth:grant-type:device_code",
  ): OAuthTokenResponseDto
}
