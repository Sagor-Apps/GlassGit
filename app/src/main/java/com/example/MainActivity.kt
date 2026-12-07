package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.glass.GlassBackground
import com.example.ui.navigation.AppRootViewModel
import com.example.ui.navigation.GlassGitRoot
import com.example.ui.theme.GlassGitTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val rootViewModel: AppRootViewModel = hiltViewModel()
      val settings by rootViewModel.settings.collectAsStateWithLifecycle()

      GlassGitTheme(
        themeMode = settings.themeMode,
        amoledBlack = settings.amoledBlack,
        accentPreset = settings.accentPreset,
        reduceTransparency = settings.reduceTransparency,
        codeFontSizeSp = settings.codeFontSizeSp,
      ) {
        GlassBackground {
          GlassGitRoot(rootViewModel = rootViewModel)
        }
      }
    }
  }
}
