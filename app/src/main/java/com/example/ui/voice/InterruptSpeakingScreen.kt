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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
fun InterruptSpeakingScreen(
    uiState: AssistantUiState,
    onStopSpeaking: () -> Unit,
    onReturnToConversation: () -> Unit
) {
    val colors = LocalNahiColors.current
    val speakingActive = uiState.isSpeaking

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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NahiBrandBadge()
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center
                ) {
                    NahiOrb(
                        mode = if (speakingActive) AssistantMode.SPEAKING else AssistantMode.IDLE,
                        size = 200.dp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = if (speakingActive) "Speaking Aloud..." else "Speech Stopped",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (speakingActive) colors.purpleAccent else colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    NahiWaveformBar(
                        isActive = speakingActive,
                        isListeningMode = false,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    if (uiState.speakingText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(18.dp))
                        NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = uiState.speakingText,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = smartFontFamilyFor(uiState.speakingText)
                                ),
                                color = colors.textPrimary,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onStopSpeaking,
                        enabled = speakingActive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("interrupt_stop_speaking_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.error,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (speakingActive) "Stop Speaking" else "Playback Stopped")
                    }

                    OutlinedButton(
                        onClick = onReturnToConversation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("interrupt_return_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Return to Conversation")
                    }
                }
            }
        }
    }
}
