package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class GlassGitApp : Application(), ImageLoaderFactory {
  override fun onCreate() {
    super.onCreate()
    createNotificationChannels()
  }

  override fun newImageLoader(): ImageLoader =
    ImageLoader.Builder(this)
      .memoryCache {
        MemoryCache.Builder(this)
          .maxSizePercent(0.15)
          .build()
      }
      .diskCache {
        DiskCache.Builder()
          .directory(cacheDir.resolve("coil_image_cache"))
          .maxSizeBytes(20L * 1024L * 1024L)
          .build()
      }
      .crossfade(true)
      .respectCacheHeaders(true)
      .build()

  private fun createNotificationChannels() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(NotificationManager::class.java)
      val artifactsChannel =
        NotificationChannel(
          CHANNEL_ARTIFACTS,
          "Artifact Downloads",
          NotificationManager.IMPORTANCE_LOW,
        ).apply { description = "Progress and completion for GitHub Actions artifact downloads" }

      val workflowsChannel =
        NotificationChannel(
          CHANNEL_WORKFLOWS,
          "Workflow Alerts",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Notifications when monitored GitHub Actions runs finish" }

      manager.createNotificationChannel(artifactsChannel)
      manager.createNotificationChannel(workflowsChannel)
    }
  }

  companion object {
    const val CHANNEL_ARTIFACTS = "glassgit_artifacts"
    const val CHANNEL_WORKFLOWS = "glassgit_workflows"
  }
}
