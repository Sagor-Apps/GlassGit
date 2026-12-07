package com.example.util

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ln
import kotlin.math.pow

object TimeUtils {
  private val isoFormats =
    listOf(
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
      "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
      "yyyy-MM-dd'T'HH:mm:ssXXX",
    )

  fun parseIsoMillis(iso: String?): Long? {
    if (iso.isNullOrBlank()) return null
    for (pattern in isoFormats) {
      val sdf =
        SimpleDateFormat(pattern, Locale.US).apply {
          timeZone = TimeZone.getTimeZone("UTC")
        }
      val parsed = runCatching { sdf.parse(iso)?.time }.getOrNull()
      if (parsed != null) return parsed
    }
    return null
  }

  fun relativeTime(iso: String?): String {
    val millis = parseIsoMillis(iso) ?: return iso.orEmpty()
    val diffSec = ((System.currentTimeMillis() - millis) / 1000L).coerceAtLeast(0L)
    return when {
      diffSec < 60 -> "just now"
      diffSec < 3600 -> "${diffSec / 60}m ago"
      diffSec < 86400 -> "${diffSec / 3600}h ago"
      diffSec < 2592000 -> "${diffSec / 86400}d ago"
      diffSec < 31536000 -> "${diffSec / 2592000}mo ago"
      else -> "${diffSec / 31536000}y ago"
    }
  }

  fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val exp = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceAtMost(4)
    val prefix = "KMGT"[exp - 1]
    val value = bytes / 1024.0.pow(exp.toDouble())
    return String.format(Locale.US, "%.1f %sB", value, prefix)
  }
}
