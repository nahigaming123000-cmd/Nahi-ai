package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.navigation.NahiNavRoot
import com.example.ui.theme.NahiTheme

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels {
        val container = (application as NahiApplication).container
        MainViewModel.Factory(
            settingsRepository = container.settingsRepository,
            conversationRepository = container.conversationRepository,
            geminiRepository = container.geminiRepository,
            speechRecognizer = container.speechRecognizer,
            textToSpeech = container.textToSpeech
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
            NahiTheme(themeMode = prefs.themeMode) {
                NahiNavRoot(viewModel = mainViewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        mainViewModel.onAppPausedOrStopped()
    }
}
