package com.example

import com.example.data.repository.ErrorMapper
import com.example.domain.model.AppError
import com.example.util.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ExampleUnitTest {
  @Test
  fun errorMapper_mapsNetworkAndTimeout() {
    assertTrue(ErrorMapper.map(SocketTimeoutException()) is AppError.Timeout)
    assertTrue(ErrorMapper.map(UnknownHostException()) is AppError.Network)
  }

  @Test
  fun timeUtils_formatsBytesCleanly() {
    assertEquals("512 B", TimeUtils.formatBytes(512))
    assertEquals("1.5 KB", TimeUtils.formatBytes(1536))
  }
}
