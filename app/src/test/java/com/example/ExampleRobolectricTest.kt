package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.ErrorMapper
import com.example.domain.model.AppError
import com.example.util.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("GlassGit", appName)
  }

  @Test
  fun `error mapper handles network and timeout`() {
    assertTrue(ErrorMapper.map(SocketTimeoutException()) is AppError.Timeout)
    assertTrue(ErrorMapper.map(UnknownHostException()) is AppError.Network)
  }

  @Test
  fun `time utils formats bytes cleanly`() {
    assertEquals("512 B", TimeUtils.formatBytes(512))
    assertEquals("1.5 KB", TimeUtils.formatBytes(1536))
  }
}
