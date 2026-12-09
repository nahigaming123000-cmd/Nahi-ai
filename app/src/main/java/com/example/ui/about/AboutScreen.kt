package com.example.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.NahiBrandBadge
import com.example.ui.components.NahiGlassCard
import com.example.ui.components.NahiGradientBackground
import com.example.ui.components.NahiTopBar
import com.example.ui.theme.LocalNahiColors

@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val colors = LocalNahiColors.current

    NahiGradientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
            ) {
                NahiTopBar(
                    title = "App Information",
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        NahiBrandBadge(showSubtitle = true)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.cyanActive
                        )
                    }

                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "AI Integration",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Responses are generated via Google Gemini API (gemini-2.5-flash) using your configured Google AI Studio API key over HTTPS.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }

                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Speech-to-Text & Text-to-Speech",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Voice recognition uses Android's native SpeechRecognizer service. Spoken replies use Android's native TextToSpeech engine and installed device voices.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }

                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Android Technology",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Built with Kotlin, Jetpack Compose, Material 3, MVVM architecture, Navigation Compose, Retrofit + Moshi, Room Database, and Jetpack DataStore.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }

                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Privacy Policy & Terms of Service",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Public Privacy Policy and Terms of Service web pages are not yet hosted for this prototype build and should be supplied before production release.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.warning
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacySecurityScreen(
    onBack: () -> Unit
) {
    val colors = LocalNahiColors.current

    NahiGradientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
            ) {
                NahiTopBar(
                    title = "Privacy & Security",
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Conversation History Storage",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your questions and Gemini replies are stored locally on this device in an unencrypted Room SQLite database so you can review or continue past chats. Raw microphone audio is never saved by NAHI AI.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }

                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Microphone Usage",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Microphone access is requested via Android's runtime permission dialog and used only when you explicitly initiate voice listening. There is no background wake-word recording.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }

                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "API Key Handling",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your Google AI Studio API key is saved locally in Preferences DataStore and never logged. Client-side key storage is designed for personal prototype builds; production distribution should use a secure backend proxy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.warning
                        )
                    }
                }
            }
        }
    }
}
