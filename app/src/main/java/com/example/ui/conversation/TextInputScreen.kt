package com.example.ui.conversation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.domain.model.AssistantMode
import com.example.domain.model.ChatMessage
import com.example.domain.model.MessageRole
import com.example.ui.AssistantUiState
import com.example.ui.components.NahiGlassCard
import com.example.ui.components.NahiGradientBackground
import com.example.ui.components.NahiTopBar
import com.example.ui.theme.LocalNahiColors
import com.example.ui.theme.smartFontFamilyFor

private val exampleQuestions = listOf(
    "What is AI?",
    "Explain the weather concept.",
    "Give me a coding example.",
    "Tell me a short story.",
    "How can I improve my English?"
)

@Composable
fun TextInputScreen(
    uiState: AssistantUiState,
    onBack: () -> Unit,
    onSubmitText: (String) -> Unit,
    onRetry: () -> Unit,
    onSpeakMessage: (ChatMessage) -> Unit,
    onStopSpeaking: () -> Unit,
    onNewConversation: () -> Unit
) {
    val colors = LocalNahiColors.current
    var inputText by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val isLoading = uiState.mode == AssistantMode.PROCESSING

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    fun submitCurrent() {
        if (isLoading) return
        val clean = inputText.trim()
        if (clean.isEmpty()) {
            inputError = "Please enter a question first."
            return
        }
        inputError = null
        inputText = ""
        onSubmitText(clean)
    }

    NahiGradientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            ) {
                NahiTopBar(
                    title = "Text Input Mode",
                    onBack = onBack,
                    trailingAction = {
                        TextButton(
                            onClick = onNewConversation,
                            modifier = Modifier.testTag("text_mode_new_chat_button")
                        ) {
                            Icon(Icons.Filled.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Chat")
                        }
                    }
                )

                // Example Question Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    exampleQuestions.forEachIndexed { idx, prompt ->
                        AssistChip(
                            onClick = {
                                if (!isLoading) {
                                    onSubmitText(prompt)
                                }
                            },
                            label = { Text(prompt) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = colors.purpleAccent
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = colors.glassSurface,
                                labelColor = colors.textPrimary
                            ),
                            modifier = Modifier.testTag("text_example_chip_$idx")
                        )
                    }
                }

                AnimatedVisibility(visible = isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        color = colors.purpleAccent
                    )
                }

                if (uiState.mode == AssistantMode.ERROR && uiState.errorMessage != null) {
                    NahiGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.error
                        )
                        if (uiState.canRetry) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onRetry,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("text_mode_retry_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.messages.isEmpty()) {
                        item {
                            NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Ask anything in Bengali, English, Hindi, Arabic, or Spanish. Tap any example chip above or type your message below.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    items(uiState.messages, key = { it.id }) { msg ->
                        if (msg.role == MessageRole.USER) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.purpleAccent,
                                    modifier = Modifier.widthIn(max = 320.dp)
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = smartFontFamilyFor(msg.text)
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "NAHI AI • Gemini",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.cyanActive
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = smartFontFamilyFor(msg.text)
                                    ),
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                val isThisSpeaking = uiState.isSpeaking && uiState.speakingMessageId == msg.id
                                OutlinedButton(
                                    onClick = {
                                        if (isThisSpeaking) onStopSpeaking() else onSpeakMessage(msg)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("text_speak_button_${msg.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isThisSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isThisSpeaking) "Stop" else "Speak Answer")
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    if (inputError != null) {
                        Text(
                            text = inputError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = {
                                inputText = it
                                inputError = null
                            },
                            placeholder = { Text("Ask NAHI AI anything...") },
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submitCurrent() }),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("text_mode_input")
                        )

                        IconButton(
                            onClick = { submitCurrent() },
                            enabled = !isLoading,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = colors.purpleAccent,
                                contentColor = Color.White,
                                disabledContainerColor = colors.glassSurface
                            ),
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("text_mode_send_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send Question"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
