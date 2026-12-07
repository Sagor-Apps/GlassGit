package com.example.ui.components.glass

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.GitHubColors
import com.example.ui.theme.LocalGlassTokens

@Composable
fun GlassTextField(
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  placeholder: String = "",
  label: String? = null,
  leadingIcon: ImageVector? = null,
  trailingContent: (@Composable () -> Unit)? = null,
  showClearButton: Boolean = false,
  singleLine: Boolean = true,
  minLines: Int = 1,
  maxLines: Int = if (singleLine) 1 else 8,
  monospace: Boolean = false,
  errorMessage: String? = null,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
  val tokens = LocalGlassTokens.current
  Column(modifier = modifier) {
    if (!label.isNullOrBlank()) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = tokens.textSecondary,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
      )
    }

    GlassSurface(
      shape = RoundedCornerShape(if (singleLine) 20.dp else 18.dp),
      elevated = true,
      shadowElevation = 3.dp,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
      ) {
        if (leadingIcon != null) {
          Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = tokens.textMuted,
          )
          Spacer(modifier = Modifier.width(10.dp))
        }

        BasicTextField(
          value = value,
          onValueChange = onValueChange,
          modifier = Modifier.weight(1f),
          singleLine = singleLine,
          minLines = minLines,
          maxLines = maxLines,
          visualTransformation = visualTransformation,
          keyboardOptions = keyboardOptions,
          keyboardActions = keyboardActions,
          cursorBrush = SolidColor(tokens.accent.primary),
          textStyle =
            TextStyle(
              fontFamily = if (monospace) CodeFontFamily else MaterialTheme.typography.bodyLarge.fontFamily,
              fontSize = MaterialTheme.typography.bodyLarge.fontSize,
              color = tokens.textPrimary,
            ),
          decorationBox = { innerTextField ->
            if (value.isEmpty() && placeholder.isNotEmpty()) {
              Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textMuted,
              )
            }
            innerTextField()
          },
        )

        if (showClearButton && value.isNotEmpty()) {
          IconButton(onClick = { onValueChange("") }) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Clear",
              tint = tokens.textMuted,
            )
          }
        }

        if (trailingContent != null) {
          trailingContent()
        }
      }
    }

    if (!errorMessage.isNullOrBlank()) {
      Text(
        text = errorMessage,
        style = MaterialTheme.typography.bodySmall,
        color = GitHubColors.ClosedRed,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp),
      )
    }
  }
}
