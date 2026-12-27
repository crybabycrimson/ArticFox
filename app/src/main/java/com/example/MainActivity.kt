package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.BrowserScreen
import com.example.ui.theme.PandaFoxTheme
import com.example.viewmodel.BrowserViewModel

class MainActivity : ComponentActivity() {

  private val browserViewModel: BrowserViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    if (savedInstanceState == null) {
      handleIncomingIntent(intent, isColdStart = true)
    }

    setContent {
      val uiState by browserViewModel.uiState.collectAsStateWithLifecycle()
      PandaFoxTheme(appearanceMode = uiState.settings.appearanceMode) {
        BrowserScreen(viewModel = browserViewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingIntent(intent, isColdStart = false)
  }

  private fun handleIncomingIntent(intent: Intent?, isColdStart: Boolean) {
    if (intent?.action == Intent.ACTION_VIEW) {
      val uri = intent.dataString ?: return
      if (isColdStart) {
        browserViewModel.queueInitialUrl(uri)
      } else {
        browserViewModel.navigateToUrl(uri)
      }
    }
  }
}
