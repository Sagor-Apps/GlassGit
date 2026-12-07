package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

enum class AccentPreset(
  val label: String,
  val primary: Color,
  val secondary: Color,
  val tertiary: Color,
  val blobA: Color,
  val blobB: Color,
  val blobC: Color,
) {
  OCEAN_CYAN(
    label = "Ocean Cyan",
    primary = Color(0xFF38BDF8),
    secondary = Color(0xFF818CF8),
    tertiary = Color(0xFF2DD4BF),
    blobA = Color(0xFF0EA5E9),
    blobB = Color(0xFF6366F1),
    blobC = Color(0xFF14B8A6),
  ),
  NEBULA_VIOLET(
    label = "Nebula Violet",
    primary = Color(0xFFA78BFA),
    secondary = Color(0xFFF472B6),
    tertiary = Color(0xFF38BDF8),
    blobA = Color(0xFF8B5CF6),
    blobB = Color(0xFFEC4899),
    blobC = Color(0xFF3B82F6),
  ),
  EMERALD_MINT(
    label = "Emerald Mint",
    primary = Color(0xFF34D399),
    secondary = Color(0xFF22D3EE),
    tertiary = Color(0xFFA3E635),
    blobA = Color(0xFF10B981),
    blobB = Color(0xFF06B6D4),
    blobC = Color(0xFF84CC16),
  ),
  SOLAR_AMBER(
    label = "Solar Amber",
    primary = Color(0xFFFBBF24),
    secondary = Color(0xFFFB7185),
    tertiary = Color(0xFF38BDF8),
    blobA = Color(0xFFF59E0B),
    blobB = Color(0xFFF43F5E),
    blobC = Color(0xFF0EA5E9),
  ),
  CRIMSON_ROSE(
    label = "Crimson Rose",
    primary = Color(0xFFFB7185),
    secondary = Color(0xFFC084FC),
    tertiary = Color(0xFF60A5FA),
    blobA = Color(0xFFE11D48),
    blobB = Color(0xFF9333EA),
    blobC = Color(0xFF2563EB),
  ),
}

object GitHubColors {
  val OpenGreen = Color(0xFF22C55E)
  val MergedPurple = Color(0xFFA855F7)
  val ClosedRed = Color(0xFFEF4444)
  val PendingAmber = Color(0xFFF59E0B)
  val InProgressCyan = Color(0xFF38BDF8)
  val DiffAddedBgDark = Color(0x2E22C55E)
  val DiffRemovedBgDark = Color(0x2EEF4444)
  val DiffAddedBgLight = Color(0x2616A34A)
  val DiffRemovedBgLight = Color(0x26DC2626)

  fun languageColor(language: String?): Color =
    when (language?.lowercase()) {
      "kotlin" -> Color(0xFFA97BFF)
      "java" -> Color(0xFFB07219)
      "python" -> Color(0xFF3572A5)
      "typescript" -> Color(0xFF3178C6)
      "javascript" -> Color(0xFFF1E05A)
      "swift" -> Color(0xFFF05138)
      "go" -> Color(0xFF00ADD8)
      "rust" -> Color(0xFFDEA584)
      "c++" -> Color(0xFFF34B7D)
      "c" -> Color(0xFF555555)
      "c#" -> Color(0xFF178600)
      "dart" -> Color(0xFF00B4AB)
      "ruby" -> Color(0xFF701516)
      "shell", "bash" -> Color(0xFF89E051)
      "html" -> Color(0xFFE34C26)
      "css" -> Color(0xFF563D7C)
      else -> Color(0xFF64748B)
    }
}
