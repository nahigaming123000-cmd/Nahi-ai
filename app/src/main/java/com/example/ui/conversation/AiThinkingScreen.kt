package com.example.ui.conversation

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.AssistantMode
import com.example.domain.model.GeminiErrorType
import com.example.ui.AssistantUiState
import com.example.ui.components.NahiBrandBadge
import com.example.ui.components.NahiGlassCard
import com.example.ui.components.NahiGradientBackground
import com.example.ui.components.NahiOrb
import com.example.ui.theme.LocalNahiColors
import com.example.ui.theme.smartFontFamilyFor

@Composable
fun AiThinkingScreen(
    uiState: AssistantUiState,
    onCancelRequest: () -> Unit,
    onRetry: () -> Unit,
    onOpenApiConfig: () -> Unit,
    onNavigateToResponse: () -> Unit,
    onBackHome: () -> Unit
) {
    val colors = LocalNahiColors.current

    LaunchedEffect(uiState.mode, uiState.latestAssistantMessage?.id) {
        if (uiState.mode == AssistantMode.IDLE || uiState.mode == AssistantMode.SPEAKING) {
            if (uiState.latestAssistantMessage != null) {
                onNavigateToResponse()
            }
        }
    }

    val isError = uiState.mode == AssistantMode.ERROR
    val needsKey = uiState.errorType == GeminiErrorType.MISSING_KEY ||
        uiState.errorType == GeminiErrorType.INVALID_KEY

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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NahiOrb(
                        mode = if (isError) AssistantMode.ERROR else AssistantMode.PROCESSING,
                        size = 200.dp
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = if (isError) "Unable to Reach Gemini" else "Thinking...",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (isError) colors.error else colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (!isError) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(6.dp),
                            color = colors.purpleAccent,
                            trackColor = colors.glassSurface
                        )
                    }

                    if (uiState.submittedQuestion.isNotBlank()) {
                        Spacer(modifier = Modifier.height(20.dp))
                        NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Your Question",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.purpleAccent
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.submittedQuestion,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = smartFontFamilyFor(uiState.submittedQuestion)
                                ),
                                color = colors.textPrimary
                            )
                        }
                    }

                    if (isError && uiState.errorMessage != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.error
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isError) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (needsKey) {
                                Button(
                                    onClick = onOpenApiConfig,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("thinking_configure_api_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.purpleAccent,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Filled.Key, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Configure Key")
                                }
                            } else if (uiState.canRetry) {
                                Button(
                                    onClick = onRetry,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("thinking_retry_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.purpleAccent,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry")
                                }
                            }

                            OutlinedButton(
                                onClick = onBackHome,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("thinking_home_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Back to Home")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onCancelRequest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("thinking_cancel_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cancel Request")
                        }
                    }
                }
            }
        }
    }
}
