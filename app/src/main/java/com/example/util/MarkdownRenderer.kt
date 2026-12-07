package com.example.util

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.LocalGlassTokens

private sealed interface MdBlock {
  data class Heading(val level: Int, val text: String) : MdBlock
  data class Paragraph(val text: String) : MdBlock
  data class CodeBlock(val language: String, val code: String) : MdBlock
  data class Quote(val text: String) : MdBlock
  data class Bullet(val text: String, val marker: String) : MdBlock
  data object Divider : MdBlock
}

@Composable
fun MarkdownText(
  markdown: String,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current
  val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    blocks.forEach { block ->
      when (block) {
        is MdBlock.Heading -> {
          val style =
            when (block.level) {
              1 -> MaterialTheme.typography.headlineMedium
              2 -> MaterialTheme.typography.titleLarge
              else -> MaterialTheme.typography.titleMedium
            }
          Text(
            text = formatInlineMarkdown(block.text, tokens.textPrimary, tokens.accent.primary, tokens.surfaceElevatedTint),
            style = style,
            color = tokens.textPrimary,
            modifier = Modifier.padding(top = 4.dp),
          )
        }
        is MdBlock.Divider -> {
          HorizontalDivider(color = tokens.borderHighlightBottomRight)
        }
        is MdBlock.Quote -> {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.surfaceTint)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.background(tokens.accent.primary, RoundedCornerShape(2.dp))
                  .padding(horizontal = 2.dp, vertical = 10.dp)
            )
            Text(
              text = formatInlineMarkdown(block.text, tokens.textSecondary, tokens.accent.primary, tokens.surfaceElevatedTint),
              style = MaterialTheme.typography.bodyMedium,
              color = tokens.textSecondary,
            )
          }
        }
        is MdBlock.Bullet -> {
          Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = block.marker,
              style = MaterialTheme.typography.bodyMedium,
              color = tokens.accent.primary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = formatInlineMarkdown(block.text, tokens.textPrimary, tokens.accent.primary, tokens.surfaceElevatedTint),
              style = MaterialTheme.typography.bodyMedium,
              color = tokens.textPrimary,
              modifier = Modifier.weight(1f),
            )
          }
        }
        is MdBlock.CodeBlock -> {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.surfaceSolidCode)
                .border(1.dp, tokens.borderHighlightBottomRight, RoundedCornerShape(14.dp))
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              if (block.language.isNotBlank()) {
                Text(
                  text = block.language.uppercase(),
                  style = MaterialTheme.typography.labelSmall,
                  color = tokens.accent.primary,
                  modifier = Modifier.padding(bottom = 4.dp),
                )
              }
              block.code.lines().forEach { codeLine ->
                Text(
                  text = SyntaxHighlighter.highlightLine(codeLine, block.language, tokens.isDark),
                  fontFamily = CodeFontFamily,
                  fontSize = tokens.codeFontSizeSp.sp,
                )
              }
            }
          }
        }
        is MdBlock.Paragraph -> {
          val annotated =
            remember(block.text, tokens.isDark, tokens.accent) {
              formatInlineMarkdown(block.text, tokens.textPrimary, tokens.accent.primary, tokens.surfaceElevatedTint)
            }
          @Suppress("DEPRECATION")
          ClickableText(
            text = annotated,
            style = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
            onClick = { offset ->
              annotated.getStringAnnotations("URL", offset, offset).firstOrNull()?.let { ann ->
                runCatching {
                  context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ann.item)))
                }
              }
            },
          )
        }
      }
    }
  }
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
  val result = mutableListOf<MdBlock>()
  val lines = raw.replace("\r\n", "\n").lines()
  var i = 0
  val paragraphBuffer = mutableListOf<String>()

  fun flushParagraph() {
    if (paragraphBuffer.isNotEmpty()) {
      result.add(MdBlock.Paragraph(paragraphBuffer.joinToString(" ")))
      paragraphBuffer.clear()
    }
  }

  while (i < lines.size) {
    val line = lines[i]
    val trimmed = line.trim()
    when {
      trimmed.startsWith("```") -> {
        flushParagraph()
        val lang = trimmed.removePrefix("```").trim()
        val codeLines = mutableListOf<String>()
        i++
        while (i < lines.size && !lines[i].trim().startsWith("```")) {
          codeLines.add(lines[i])
          i++
        }
        result.add(MdBlock.CodeBlock(lang, codeLines.joinToString("\n")))
      }
      trimmed.isBlank() -> flushParagraph()
      trimmed == "---" || trimmed == "***" -> {
        flushParagraph()
        result.add(MdBlock.Divider)
      }
      trimmed.startsWith("### ") -> {
        flushParagraph()
        result.add(MdBlock.Heading(3, trimmed.removePrefix("### ").trim()))
      }
      trimmed.startsWith("## ") -> {
        flushParagraph()
        result.add(MdBlock.Heading(2, trimmed.removePrefix("## ").trim()))
      }
      trimmed.startsWith("# ") -> {
        flushParagraph()
        result.add(MdBlock.Heading(1, trimmed.removePrefix("# ").trim()))
      }
      trimmed.startsWith("> ") -> {
        flushParagraph()
        result.add(MdBlock.Quote(trimmed.removePrefix("> ").trim()))
      }
      trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ") -> {
        flushParagraph()
        result.add(MdBlock.Bullet(trimmed.drop(6), "☑"))
      }
      trimmed.startsWith("- [ ] ") -> {
        flushParagraph()
        result.add(MdBlock.Bullet(trimmed.drop(6), "☐"))
      }
      trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
        flushParagraph()
        result.add(MdBlock.Bullet(trimmed.drop(2).trim(), "•"))
      }
      else -> paragraphBuffer.add(trimmed)
    }
    i++
  }
  flushParagraph()
  return result
}

private fun formatInlineMarkdown(
  text: String,
  baseColor: Color,
  accentColor: Color,
  codeBg: Color,
): AnnotatedString = buildAnnotatedString {
  var i = 0
  val n = text.length
  while (i < n) {
    when {
      // Link [label](url)
      text[i] == '[' -> {
        val closeBracket = text.indexOf(']', i + 1)
        if (closeBracket != -1 && closeBracket + 1 < n && text[closeBracket + 1] == '(') {
          val closeParen = text.indexOf(')', closeBracket + 2)
          if (closeParen != -1) {
            val label = text.substring(i + 1, closeBracket)
            val url = text.substring(closeBracket + 2, closeParen)
            pushStringAnnotation(tag = "URL", annotation = url)
            withStyle(SpanStyle(color = accentColor, textDecoration = TextDecoration.Underline)) {
              append(label)
            }
            pop()
            i = closeParen + 1
            continue
          }
        }
        withStyle(SpanStyle(color = baseColor)) { append(text[i]) }
        i++
      }
      // Inline code `code`
      text[i] == '`' -> {
        val end = text.indexOf('`', i + 1)
        if (end != -1) {
          withStyle(
            SpanStyle(
              fontFamily = FontFamily.Monospace,
              background = codeBg,
              color = accentColor,
            )
          ) {
            append(" ${text.substring(i + 1, end)} ")
          }
          i = end + 1
        } else {
          withStyle(SpanStyle(color = baseColor)) { append(text[i]) }
          i++
        }
      }
      // Bold **text**
      i + 1 < n && text[i] == '*' && text[i + 1] == '*' -> {
        val end = text.indexOf("**", i + 2)
        if (end != -1) {
          withStyle(SpanStyle(color = baseColor, fontWeight = FontWeight.Bold)) {
            append(text.substring(i + 2, end))
          }
          i = end + 2
        } else {
          withStyle(SpanStyle(color = baseColor)) { append(text[i]) }
          i++
        }
      }
      // Italic *text*
      text[i] == '*' -> {
        val end = text.indexOf('*', i + 1)
        if (end != -1) {
          withStyle(SpanStyle(color = baseColor, fontStyle = FontStyle.Italic)) {
            append(text.substring(i + 1, end))
          }
          i = end + 1
        } else {
          withStyle(SpanStyle(color = baseColor)) { append(text[i]) }
          i++
        }
      }
      else -> {
        withStyle(SpanStyle(color = baseColor)) { append(text[i]) }
        i++
      }
    }
  }
}
