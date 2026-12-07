package com.example

import com.example.data.repository.ErrorMapper
import com.example.domain.model.AppError
import com.example.util.SyntaxHighlighter
import com.example.util.TimeUtils
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ExampleUnitTest {
  @Test
  fun errorMapper_mapsNetworkTimeoutAndHttpCodes() {
    assertTrue(ErrorMapper.map(SocketTimeoutException()) is AppError.Timeout)
    assertTrue(ErrorMapper.map(UnknownHostException()) is AppError.Network)

    val unauthorized =
      HttpException(Response.error<String>(401, "{}".toResponseBody("application/json".toMediaType())))
    val notFound =
      HttpException(Response.error<String>(404, "{}".toResponseBody("application/json".toMediaType())))
    assertTrue(ErrorMapper.map(unauthorized) is AppError.Unauthorized)
    assertTrue(ErrorMapper.map(notFound) is AppError.NotFound)
  }

  @Test
  fun timeUtils_formatsBytesCleanly() {
    assertEquals("512 B", TimeUtils.formatBytes(512))
    assertEquals("1.5 KB", TimeUtils.formatBytes(1536))
    assertEquals("2.0 MB", TimeUtils.formatBytes(2L * 1024L * 1024L))
  }

  @Test
  fun syntaxHighlighter_highlightsKeywordsAndXmlTags() {
    val ktLine = SyntaxHighlighter.highlightLine("suspend fun loadRepos(): List<String>", "kt", isDark = true)
    assertEquals("suspend fun loadRepos(): List<String>", ktLine.text)
    assertTrue(ktLine.spanStyles.isNotEmpty())

    val xmlLine = SyntaxHighlighter.highlightLine("<uses-permission android:name=\"INTERNET\"/>", "xml", isDark = false)
    assertEquals("<uses-permission android:name=\"INTERNET\"/>", xmlLine.text)
    assertTrue(xmlLine.spanStyles.any { it.item.color == SyntaxHighlighter.palette(false).typeOrTag })
  }
}
