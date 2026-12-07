package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class GlassGitApp : Application() {
  override fun onCreate() {
    super.onCreate()
    createNotificationChannels()
  }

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
