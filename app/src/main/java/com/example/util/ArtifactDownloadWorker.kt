package com.example.util

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.GlassGitApp
import com.example.R
import com.example.data.api.GitHubApiService
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WorkerEntryPoint {
  fun gitHubApiService(): GitHubApiService
}

object ApkInstaller {
  fun buildInstallIntent(context: Context, apkFile: File): Intent {
    val uri: Uri =
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  }

  fun canInstallPackages(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }

  fun launchInstallOrSettings(context: Context, apkFile: File) {
    if (!canInstallPackages(context)) {
      val settingsIntent =
        Intent(
          Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
          Uri.parse("package:${context.packageName}"),
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      context.startActivity(settingsIntent)
      return
    }
    context.startActivity(buildInstallIntent(context, apkFile))
  }
}

class ArtifactDownloadWorker(
  private val appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result =
    withContext(Dispatchers.IO) {
      val owner = inputData.getString(KEY_OWNER) ?: return@withContext Result.failure()
      val repo = inputData.getString(KEY_REPO) ?: return@withContext Result.failure()
      val artifactId = inputData.getLong(KEY_ARTIFACT_ID, -1L)
      val artifactName = inputData.getString(KEY_ARTIFACT_NAME) ?: "artifact"
      if (artifactId <= 0L) return@withContext Result.failure()

      val notifId = artifactId.toInt().and(0x7FFFFFFF)
      val entryPoint =
        EntryPointAccessors.fromApplication(appContext, WorkerEntryPoint::class.java)
      val api = entryPoint.gitHubApiService()

      showNotification(notifId, "Downloading $artifactName", "Preparing download...", indeterminate = true)

      try {
        val artifactsDir = File(appContext.filesDir, "apks").apply { mkdirs() }
        val zipFile = File(artifactsDir, "${artifactName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.zip")

        api.downloadArtifactZip(owner, repo, artifactId).use { body ->
          val total = body.contentLength()
          var downloaded = 0L
          body.byteStream().use { input ->
            FileOutputStream(zipFile).use { output ->
              val buffer = ByteArray(8192)
              var read: Int
              var lastNotify = 0L
              while (input.read(buffer).also { read = it } != -1) {
                output.write(buffer, 0, read)
                downloaded += read
                val now = System.currentTimeMillis()
                if (now - lastNotify > 450L) {
                  lastNotify = now
                  val pct = if (total > 0) ((downloaded * 100) / total).toInt() else -1
                  showNotification(
                    notifId,
                    "Downloading $artifactName",
                    if (pct >= 0) "$pct% (${TimeUtils.formatBytes(downloaded)})"
                    else TimeUtils.formatBytes(downloaded),
                    progress = pct,
                    indeterminate = pct < 0,
                  )
                }
              }
            }
          }
        }

        // Extract any .apk inside the artifact zip safely (with Zip-Slip protection)
        val extractedApk = extractFirstApk(zipFile, artifactsDir)
        if (extractedApk != null) {
          val installIntent = ApkInstaller.buildInstallIntent(appContext, extractedApk)
          val pending =
            PendingIntent.getActivity(
              appContext,
              notifId,
              installIntent,
              PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
          showNotification(
            notifId,
            "APK Ready: ${extractedApk.name}",
            "Tap to install build artifact",
            pendingIntent = pending,
          )
          Result.success(
            workDataOf(
              KEY_OUT_PATH to extractedApk.absolutePath,
              KEY_IS_APK to true,
            )
          )
        } else {
          showNotification(
            notifId,
            "Downloaded $artifactName",
            "Saved archive (${TimeUtils.formatBytes(zipFile.length())})",
          )
          Result.success(
            workDataOf(
              KEY_OUT_PATH to zipFile.absolutePath,
              KEY_IS_APK to false,
            )
          )
        }
      } catch (e: Exception) {
        showNotification(notifId, "Download failed", e.localizedMessage ?: "Could not download $artifactName")
        Result.failure(workDataOf(KEY_ERROR to (e.localizedMessage ?: "Download failed")))
      }
    }

  private fun extractFirstApk(zipFile: File, destDir: File): File? {
    val canonicalDest = destDir.canonicalPath
    ZipInputStream(zipFile.inputStream()).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
          val safeName = File(entry.name).name
          val outFile = File(destDir, safeName)
          if (!outFile.canonicalPath.startsWith(canonicalDest + File.separator)) {
            throw SecurityException("Blocked unsafe zip entry path")
          }
          FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
          return outFile
        }
        entry = zis.nextEntry
      }
    }
    return null
  }

  private fun showNotification(
    id: Int,
    title: String,
    text: String,
    progress: Int = -1,
    indeterminate: Boolean = false,
    pendingIntent: PendingIntent? = null,
  ) {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      return
    }
    val builder =
      NotificationCompat.Builder(appContext, GlassGitApp.CHANNEL_ARTIFACTS)
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentTitle(title)
        .setContentText(text)
        .setOnlyAlertOnce(true)
        .setAutoCancel(pendingIntent != null)

    if (indeterminate || progress in 0..100) {
      builder.setProgress(100, progress.coerceAtLeast(0), indeterminate)
    }
    if (pendingIntent != null) {
      builder.setContentIntent(pendingIntent)
    }

    val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.notify(id, builder.build())
  }

  companion object {
    const val KEY_OWNER = "owner"
    const val KEY_REPO = "repo"
    const val KEY_ARTIFACT_ID = "artifact_id"
    const val KEY_ARTIFACT_NAME = "artifact_name"
    const val KEY_OUT_PATH = "out_path"
    const val KEY_IS_APK = "is_apk"
    const val KEY_ERROR = "error"

    fun enqueue(
      context: Context,
      owner: String,
      repo: String,
      artifactId: Long,
      artifactName: String,
    ) =
      WorkManager.getInstance(context)
        .let { wm ->
          val data: Data =
            workDataOf(
              KEY_OWNER to owner,
              KEY_REPO to repo,
              KEY_ARTIFACT_ID to artifactId,
              KEY_ARTIFACT_NAME to artifactName,
            )
          val request =
            OneTimeWorkRequestBuilder<ArtifactDownloadWorker>()
              .setInputData(data)
              .build()
          wm.enqueue(request)
          request.id
        }
  }
}
