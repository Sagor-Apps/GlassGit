package com.example.util

import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.GlassGitApp
import com.example.R
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.delay
import java.util.UUID

class WorkflowMonitorWorker(
  private val appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val owner = inputData.getString(KEY_OWNER) ?: return Result.failure()
    val repo = inputData.getString(KEY_REPO) ?: return Result.failure()
    val runId = inputData.getLong(KEY_RUN_ID, -1L)
    if (runId <= 0L) return Result.failure()

    val api =
      EntryPointAccessors.fromApplication(appContext, WorkerEntryPoint::class.java)
        .gitHubApiService()

    repeat(30) {
      val run = runCatching { api.getWorkflowRun(owner, repo, runId) }.getOrNull()
      if (run != null && run.status == "completed") {
        val conclusion = run.conclusion ?: "completed"
        notifyCompletion(
          id = runId.toInt().and(0x7FFFFFFF),
          title = "${run.name ?: "Workflow"} #${run.runNumber}",
          text = "$owner/$repo finished with status: $conclusion",
        )
        return Result.success()
      }
      delay(15_000L)
    }
    return Result.success()
  }

  private fun notifyCompletion(id: Int, title: String, text: String) {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      return
    }
    val notification =
      NotificationCompat.Builder(appContext, GlassGitApp.CHANNEL_WORKFLOWS)
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentTitle(title)
        .setContentText(text)
        .setAutoCancel(true)
        .build()
    val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.notify(id, notification)
  }

  companion object {
    const val KEY_OWNER = "owner"
    const val KEY_REPO = "repo"
    const val KEY_RUN_ID = "run_id"

    fun enqueue(context: Context, owner: String, repo: String, runId: Long): UUID {
      val request =
        OneTimeWorkRequestBuilder<WorkflowMonitorWorker>()
          .setInputData(
            workDataOf(
              KEY_OWNER to owner,
              KEY_REPO to repo,
              KEY_RUN_ID to runId,
            )
          )
          .build()
      WorkManager.getInstance(context)
        .enqueueUniqueWork("monitor_run_$runId", ExistingWorkPolicy.REPLACE, request)
      return request.id
    }
  }
}
