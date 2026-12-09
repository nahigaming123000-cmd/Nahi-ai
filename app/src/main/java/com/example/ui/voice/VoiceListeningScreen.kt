package com.example.ui.voice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.AssistantMode
import com.example.ui.AssistantUiState
import com.example.ui.components.NahiBrandBadge
import com.example.ui.components.NahiGlassCard
import com.example.ui.components.NahiGradientBackground
import com.example.ui.components.NahiOrb
import com.example.ui.components.NahiWaveformBar
import com.example.ui.theme.LocalNahiColors
import com.example.ui.theme.smartFontFamilyFor

@Composable
fun VoiceListeningScreen(
    uiState: AssistantUiState,
    preferredLanguage: AppLanguage,
    onStopListening: () -> Unit,
    onCancelListening: () -> Unit,
    onRetryListening: () -> Unit,
    onSwitchToTextInput: () -> Unit,
    onOpenLanguageSelector: () -> Unit,
    onNavigateToThinking: () -> Unit
) {
    val colors = LocalNahiColors.current

    LaunchedEffect(uiState.mode) {
        if (uiState.mode == AssistantMode.PROCESSING) {
            onNavigateToThinking()
        }
    }

    val isListening = uiState.mode == AssistantMode.LISTENING
    val hasError = uiState.mode == AssistantMode.ERROR

    NahiGradientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NahiBrandBadge()

                    Surface(
                        onClick = onOpenLanguageSelector,
                        shape = RoundedCornerShape(18.dp),
                        color = colors.glassSurface,
                        modifier = Modifier.testTag("listening_language_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = null,
                                tint = colors.cyanActive,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${preferredLanguage.nativeName} (${preferredLanguage.bcp47Tag})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = smartFontFamilyFor(preferredLanguage.nativeName)
                                ),
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NahiOrb(
                        mode = if (hasError) AssistantMode.ERROR else AssistantMode.LISTENING,
                        rmsLevel = uiState.rmsLevel,
                        size = 200.dp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = if (hasError) "Voice Recognition Stopped" else "Listening...",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (hasError) colors.error else colors.cyanActive,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    NahiWaveformBar(
                        isActive = isListening,
                        isListeningMode = true,
                        rmsLevel = uiState.rmsLevel,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        if (hasError) {
                            Text(
                                text = uiState.errorMessage ?: "Speech recognition failed.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            val transcriptText = uiState.partialTranscript.ifBlank {
                                if (preferredLanguage == AppLanguage.BENGALI) {
                                    "এখন কথা বলুন..."
                                } else {
                                    "Speak naturally now..."
                                }
                            }
                            Text(
                                text = transcriptText,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = smartFontFamilyFor(transcriptText)
                                ),
                                color = if (uiState.partialTranscript.isBlank()) {
                                    colors.textSecondary
                                } else {
                                    colors.textPrimary
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("listening_transcript_text")
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (hasError) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (uiState.isSpeechRecognizerAvailable) {
                                Button(
                                    onClick = onRetryListening,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("listening_retry_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.cyanActive,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Filled.Mic, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Try Again")
                                }
                            }

                            OutlinedButton(
                                onClick = onSwitchToTextInput,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("listening_text_fallback_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Filled.Keyboard, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Type Instead")
                            }
                        }
                        OutlinedButton(
                            onClick = onCancelListening,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("listening_close_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Back to Home")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onCancelListening,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("listening_cancel_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cancel")
                            }

                            Button(
                                onClick = onStopListening,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("listening_stop_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.cyanActive,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Finish & Ask")
                            }
                        }
                    }
                }
            }
        }
    }
}
