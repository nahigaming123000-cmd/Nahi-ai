package com.example.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.AssistantMode
import com.example.domain.model.UserPreferences
import com.example.ui.AssistantUiState
import com.example.ui.components.NahiBottomNavigationBar
import com.example.ui.components.NahiBrandBadge
import com.example.ui.components.NahiGlassCard
import com.example.ui.components.NahiGradientBackground
import com.example.ui.components.NahiOrb
import com.example.ui.navigation.NahiRoutes
import com.example.ui.theme.LocalNahiColors
import com.example.ui.theme.smartFontFamilyFor

private val quickPrompts = listOf(
    "Tell me a story",
    "Explain a topic",
    "Help me learn English",
    "Give me a coding example",
    "Answer a general question"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: AssistantUiState,
    preferences: UserPreferences,
    onMicClick: () -> Unit,
    onKeyboardClick: () -> Unit,
    onQuickPromptClick: (String) -> Unit,
    onOpenConversation: () -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenInterruptScreen: () -> Unit,
    onNewConversation: () -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    val colors = LocalNahiColors.current
    var showMenuSheet by remember { mutableStateOf(false) }
    val isBengali = preferences.preferredLanguage == AppLanguage.BENGALI

    val statusText = when (uiState.mode) {
        AssistantMode.IDLE -> if (isBengali) "শোনার জন্য প্রস্তুত" else "Ready to listen"
        AssistantMode.LISTENING -> if (isBengali) "শুনছি..." else "Listening..."
        AssistantMode.PROCESSING -> if (isBengali) "চিন্তা করছি..." else "Thinking..."
        AssistantMode.SPEAKING -> if (isBengali) "উত্তর বলছি..." else "Speaking..."
        AssistantMode.ERROR -> if (isBengali) "মনোযোগ দিন" else "Attention needed"
    }

    val instructionText = when (uiState.mode) {
        AssistantMode.IDLE -> if (isBengali) "মাইকে ট্যাপ করুন এবং কথা বলুন" else "Tap the mic and speak"
        AssistantMode.LISTENING -> "Recognizing your voice..."
        AssistantMode.PROCESSING -> "Generating answer with Gemini..."
        AssistantMode.SPEAKING -> "Tap Stop anytime to interrupt playback"
        AssistantMode.ERROR -> uiState.errorMessage ?: "Please check your input or API settings"
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NahiBottomNavigationBar(
                currentRoute = NahiRoutes.HOME,
                onNavigate = onNavigateRoute
            )
        }
    ) { innerPadding ->
        NahiGradientBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { showMenuSheet = true },
                            modifier = Modifier.testTag("home_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Open Menu",
                                tint = colors.textPrimary
                            )
                        }

                        NahiBrandBadge()

                        IconButton(
                            onClick = { onNavigateRoute(NahiRoutes.SETTINGS) },
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Settings",
                                tint = colors.textPrimary
                            )
                        }
                    }

                    // Active language & API badge row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { onNavigateRoute(NahiRoutes.LANGUAGE_SELECTION) },
                            shape = RoundedCornerShape(20.dp),
                            color = colors.glassSurface,
                            modifier = Modifier.testTag("home_language_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Translate,
                                    contentDescription = null,
                                    tint = colors.cyanActive,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = preferences.preferredLanguage.nativeName,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = smartFontFamilyFor(preferences.preferredLanguage.nativeName)
                                    ),
                                    color = colors.textPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            onClick = { onNavigateRoute(NahiRoutes.API_CONFIGURATION) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (preferences.apiKey.isBlank()) {
                                colors.warning.copy(alpha = 0.16f)
                            } else {
                                colors.glassSurface
                            },
                            modifier = Modifier.testTag("home_api_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Key,
                                    contentDescription = null,
                                    tint = if (preferences.apiKey.isBlank()) colors.warning else colors.success,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (preferences.apiKey.isBlank()) "Set API Key" else "Gemini Ready",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (preferences.apiKey.isBlank()) colors.warning else colors.textPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Prominent Animated AI Orb
                    Box(
                        modifier = Modifier
                            .clickable(onClick = onMicClick)
                            .testTag("home_orb"),
                        contentAlignment = Alignment.Center
                    ) {
                        NahiOrb(
                            mode = uiState.mode,
                            rmsLevel = uiState.rmsLevel,
                            size = 216.dp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = smartFontFamilyFor(statusText, MaterialTheme.typography.headlineMedium.fontFamily!!)
                        ),
                        color = if (uiState.mode == AssistantMode.ERROR) colors.error else colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = instructionText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = smartFontFamilyFor(instructionText)
                        ),
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    // Stop Speaking Banner when TTS active
                    AnimatedVisibility(visible = uiState.isSpeaking) {
                        NahiGlassCard(
                            onClick = onOpenInterruptScreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
                                .testTag("home_speaking_banner")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = colors.purpleAccent
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Speaking answer aloud...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                }
                                Button(
                                    onClick = onStopSpeaking,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.error,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("home_stop_speaking_button")
                                ) {
                                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Stop")
                                }
                            }
                        }
                    }

                    // Primary Controls: Keyboard + Large Mic + History
                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FilledTonalIconButton(
                                onClick = onKeyboardClick,
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("home_keyboard_button"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colors.glassElevated,
                                    contentColor = colors.textPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Keyboard,
                                    contentDescription = "Type question"
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Type",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }

                        // Primary Large Mic Button
                        Surface(
                            onClick = onMicClick,
                            shape = CircleShape,
                            color = Color.Transparent,
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .size(82.dp)
                                .testTag("home_mic_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(colors.purpleAccent, colors.blueAccent, colors.cyanActive)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Start Voice Listening",
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FilledTonalIconButton(
                                onClick = { onNavigateRoute(NahiRoutes.HISTORY) },
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("home_history_shortcut_button"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colors.glassElevated,
                                    contentColor = colors.textPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = "Conversation History"
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "History",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }

                    // Conversation Preview Card
                    val latestUser = uiState.latestUserMessage
                    val latestAssistant = uiState.latestAssistantMessage
                    if (latestUser != null || latestAssistant != null) {
                        Spacer(modifier = Modifier.height(22.dp))
                        NahiGlassCard(
                            onClick = onOpenConversation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_conversation_preview_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Current Conversation",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.purpleAccent
                                )
                                TextButton(onClick = onNewConversation) {
                                    Text("New Chat", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (latestUser != null) {
                                Text(
                                    text = "You: ${latestUser.text}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = smartFontFamilyFor(latestUser.text)
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (latestAssistant != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = latestAssistant.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = smartFontFamilyFor(latestAssistant.text)
                                    ),
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Quick Prompt Chips
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = "Quick Prompts",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPrompts.forEachIndexed { idx, prompt ->
                            AssistChip(
                                onClick = { onQuickPromptClick(prompt) },
                                label = { Text(prompt) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = colors.purpleAccent
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = colors.glassSurface,
                                    labelColor = colors.textPrimary
                                ),
                                modifier = Modifier.testTag("quick_prompt_$idx")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showMenuSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMenuSheet = false },
            containerColor = colors.backgroundBottom
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                NahiBrandBadge(showSubtitle = true)
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = colors.glassBorder)
                Spacer(modifier = Modifier.height(8.dp))

                HomeMenuRow(
                    icon = Icons.Filled.AddComment,
                    title = "Start New Conversation",
                    onClick = {
                        showMenuSheet = false
                        onNewConversation()
                    }
                )
                HomeMenuRow(
                    icon = Icons.Filled.Keyboard,
                    title = "Text Input Mode",
                    onClick = {
                        showMenuSheet = false
                        onKeyboardClick()
                    }
                )
                HomeMenuRow(
                    icon = Icons.Filled.Key,
                    title = "Gemini API Configuration",
                    onClick = {
                        showMenuSheet = false
                        onNavigateRoute(NahiRoutes.API_CONFIGURATION)
                    }
                )
                HomeMenuRow(
                    icon = Icons.Filled.Translate,
                    title = "Preferred Language (${preferences.preferredLanguage.nativeName})",
                    onClick = {
                        showMenuSheet = false
                        onNavigateRoute(NahiRoutes.LANGUAGE_SELECTION)
                    }
                )
                HomeMenuRow(
                    icon = Icons.Filled.RecordVoiceOver,
                    title = "Voice & Speech Settings",
                    onClick = {
                        showMenuSheet = false
                        onNavigateRoute(NahiRoutes.VOICE_SPEECH_SETTINGS)
                    }
                )
                HomeMenuRow(
                    icon = Icons.Filled.Info,
                    title = "About NAHI AI",
                    onClick = {
                        showMenuSheet = false
                        onNavigateRoute(NahiRoutes.ABOUT)
                    }
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun HomeMenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    val colors = LocalNahiColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.purpleAccent
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = smartFontFamilyFor(title)
            ),
            color = colors.textPrimary
        )
    }
}
