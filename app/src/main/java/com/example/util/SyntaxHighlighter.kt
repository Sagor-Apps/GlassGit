package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

object SyntaxHighlighter {
  private val keywordsCommon =
    setOf(
      "package", "import", "class", "interface", "object", "enum", "struct", "trait", "impl",
      "fun", "fn", "def", "function", "val", "var", "let", "const", "mut", "final", "static",
      "public", "private", "protected", "internal", "open", "abstract", "override", "sealed",
      "data", "suspend", "inline", "return", "if", "else", "when", "switch", "case", "default",
      "for", "while", "do", "break", "continue", "try", "catch", "finally", "throw", "throws",
      "true", "false", "null", "nil", "None", "True", "False", "this", "super", "self",
      "async", "await", "export", "from", "as", "is", "in", "by", "typealias", "companion",
      "extends", "implements", "new", "void", "int", "long", "double", "float", "boolean",
      "String", "Int", "Boolean", "Unit", "List", "Map", "Set", "Result", "Flow", "StateFlow",
    )

  data class Palette(
    val text: Color,
    val keyword: Color,
    val string: Color,
    val comment: Color,
    val number: Color,
    val annotation: Color,
    val typeOrTag: Color,
  )

  fun palette(isDark: Boolean): Palette =
    if (isDark) {
      Palette(
        text = Color(0xFFE2E8F0),
        keyword = Color(0xFFC084FC),
        string = Color(0xFF4ADE80),
        comment = Color(0xFF64748B),
        number = Color(0xFFFBBF24),
        annotation = Color(0xFF38BDF8),
        typeOrTag = Color(0xFF60A5FA),
      )
    } else {
      Palette(
        text = Color(0xFF0F172A),
        keyword = Color(0xFF7C3AED),
        string = Color(0xFF15803D),
        comment = Color(0xFF64748B),
        number = Color(0xFFB45309),
        annotation = Color(0xFF0284C7),
        typeOrTag = Color(0xFF1D4ED8),
      )
    }

  fun highlightLine(line: String, extension: String, isDark: Boolean): AnnotatedString {
    val p = palette(isDark)
    val ext = extension.lowercase()
    return buildAnnotatedString {
      val trimmed = line.trimStart()
      // Full-line comments
      if (trimmed.startsWith("//") || trimmed.startsWith("#") && ext !in setOf("md", "markdown") || trimmed.startsWith("<!--")) {
        withStyle(SpanStyle(color = p.comment, fontStyle = FontStyle.Italic)) {
          append(line)
        }
        return@buildAnnotatedString
      }

      // XML / HTML tags
      if (ext in setOf("xml", "html", "svg")) {
        highlightXmlLine(line, p)
        return@buildAnnotatedString
      }

      // Tokenize general code
      var i = 0
      val n = line.length
      while (i < n) {
        val ch = line[i]
        when {
          // Inline comment //
          ch == '/' && i + 1 < n && line[i + 1] == '/' -> {
            withStyle(SpanStyle(color = p.comment, fontStyle = FontStyle.Italic)) {
              append(line.substring(i))
            }
            i = n
          }
          // Strings
          ch == '"' || ch == '\'' -> {
            val quote = ch
            var j = i + 1
            while (j < n) {
              if (line[j] == '\\' && j + 1 < n) {
                j += 2
              } else if (line[j] == quote) {
                j++
                break
              } else {
                j++
              }
            }
            withStyle(SpanStyle(color = p.string)) {
              append(line.substring(i, j))
            }
            i = j
          }
          // Annotations / decorators
          ch == '@' -> {
            var j = i + 1
            while (j < n && (line[j].isLetterOrDigit() || line[j] == '_')) j++
            withStyle(SpanStyle(color = p.annotation)) {
              append(line.substring(i, j))
            }
            i = j
          }
          // Numbers
          ch.isDigit() && (i == 0 || !line[i - 1].isLetterOrDigit()) -> {
            var j = i
            while (j < n && (line[j].isLetterOrDigit() || line[j] == '.' || line[j] == '_')) j++
            withStyle(SpanStyle(color = p.number)) {
              append(line.substring(i, j))
            }
            i = j
          }
          // Identifiers / Keywords / Types
          ch.isLetter() || ch == '_' -> {
            var j = i + 1
            while (j < n && (line[j].isLetterOrDigit() || line[j] == '_')) j++
            val token = line.substring(i, j)
            val style =
              when {
                token in keywordsCommon -> SpanStyle(color = p.keyword, fontWeight = FontWeight.SemiBold)
                token.first().isUpperCase() -> SpanStyle(color = p.typeOrTag)
                else -> SpanStyle(color = p.text)
              }
            withStyle(style) { append(token) }
            i = j
          }
          else -> {
            withStyle(SpanStyle(color = p.text)) { append(ch) }
            i++
          }
        }
      }
    }
  }

  private fun AnnotatedString.Builder.highlightXmlLine(line: String, p: Palette) {
    var i = 0
    val n = line.length
    while (i < n) {
      val ch = line[i]
      when {
        ch == '<' -> {
          val close = line.indexOf(' ', i).let { sp ->
            val gt = line.indexOf('>', i)
            when {
              sp == -1 && gt == -1 -> n
              sp == -1 -> gt + 1
              gt == -1 -> sp
              else -> minOf(sp, gt + 1)
            }
          }
          withStyle(SpanStyle(color = p.typeOrTag, fontWeight = FontWeight.SemiBold)) {
            append(line.substring(i, close))
          }
          i = close
        }
        ch == '"' -> {
          val end = line.indexOf('"', i + 1).let { if (it == -1) n else it + 1 }
          withStyle(SpanStyle(color = p.string)) { append(line.substring(i, end)) }
          i = end
        }
        else -> {
          withStyle(SpanStyle(color = p.text)) { append(ch) }
          i++
        }
      }
    }
  }
}
