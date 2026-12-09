package com.example.ui.settings

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.AppThemeMode
import com.example.domain.model.UserPreferences
import com.example.ui.api.maskApiKey
import com.example.ui.components.NahiBottomNavigationBar
import com.example.ui.components.NahiBrandBadge
import com.example.ui.components.NahiGlassCard
import com.example.ui.components.NahiGradientBackground
import com.example.ui.components.NahiTopBar
import com.example.ui.navigation.NahiRoutes
import com.example.ui.theme.LocalNahiColors
import com.example.ui.theme.smartFontFamilyFor

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    conversationCount: Int,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onClearHistory: () -> Unit,
    onResetSettings: () -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    val colors = LocalNahiColors.current
    val context = LocalContext.current
    val micGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    var showClearDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val speedLabel = when {
        preferences.speechRate < 0.85f -> "Slow (${String.format("%.1fx", preferences.speechRate)})"
        preferences.speechRate > 1.15f -> "Fast (${String.format("%.1fx", preferences.speechRate)})"
        else -> "Normal (${String.format("%.1fx", preferences.speechRate)})"
    }

    val voiceSummary = preferences.selectedVoiceName
        .takeIf { it.isNotBlank() }
        ?.substringAfterLast("-")
        ?: "System Default"

    val apiSummary = if (preferences.apiKey.isBlank()) {
        "Not configured"
    } else {
        maskApiKey(preferences.apiKey)
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NahiBottomNavigationBar(
                currentRoute = NahiRoutes.SETTINGS,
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
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                ) {
                    NahiTopBar(title = "Settings")

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Profile-style Header
                        NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                            NahiBrandBadge(showSubtitle = true)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Personal Assistant • Customize speech, language, theme, and Gemini API.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }

                        // Core Preferences Rows
                        SettingsRowCard(
                            icon = Icons.Filled.Translate,
                            title = "Preferred Language",
                            value = "${preferences.preferredLanguage.nativeName} (${preferences.preferredLanguage.englishName})",
                            tag = "settings_language_row",
                            onClick = { onNavigateRoute(NahiRoutes.LANGUAGE_SELECTION) }
                        )

                        SettingsRowCard(
                            icon = Icons.Filled.Speed,
                            title = "Speech Speed",
                            value = speedLabel,
                            tag = "settings_speed_row",
                            onClick = { onNavigateRoute(NahiRoutes.VOICE_SPEECH_SETTINGS) }
                        )

                        SettingsRowCard(
                            icon = Icons.Filled.RecordVoiceOver,
                            title = "Voice Selection",
                            value = voiceSummary,
                            tag = "settings_voice_row",
                            onClick = { onNavigateRoute(NahiRoutes.VOICE_SPEECH_SETTINGS) }
                        )

                        SettingsRowCard(
                            icon = Icons.Filled.Key,
                            title = "API Configuration",
                            value = apiSummary,
                            tag = "settings_api_row",
                            onClick = { onNavigateRoute(NahiRoutes.API_CONFIGURATION) }
                        )

                        SettingsRowCard(
                            icon = Icons.Filled.History,
                            title = "Conversation History",
                            value = "$conversationCount saved conversation(s)",
                            tag = "settings_history_row",
                            onClick = { onNavigateRoute(NahiRoutes.HISTORY) }
                        )

                        SettingsRowCard(
                            icon = Icons.Filled.Mic,
                            title = "Microphone Permission",
                            value = if (micGranted) "Granted" else "Not granted — tap to configure",
                            tag = "settings_mic_row",
                            onClick = { onNavigateRoute(NahiRoutes.MIC_PERMISSION) }
                        )

                        // Auto-Speak Playback Toggle
                        NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Speak Responses Automatically",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Read Gemini answers aloud via Text-to-Speech",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Switch(
                                    checked = preferences.autoSpeakResponses,
                                    onCheckedChange = onToggleAutoSpeak,
                                    modifier = Modifier.testTag("settings_autospeak_switch")
                                )
                            }
                        }

                        // Theme Selector
                        NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = colors.purpleAccent
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Appearance Theme",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = preferences.themeMode == mode,
                                        onClick = { onSelectThemeMode(mode) },
                                        label = { Text(mode.label.substringBefore(" ")) },
                                        modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        SettingsRowCard(
                            icon = Icons.Filled.Security,
                            title = "Privacy and Security",
                            value = "Local storage & API key handling",
                            tag = "settings_privacy_row",
                            onClick = { onNavigateRoute(NahiRoutes.PRIVACY_SECURITY) }
                        )

                        SettingsRowCard(
                            icon = Icons.Filled.Info,
                            title = "App Information",
                            value = "NAHI AI version & capabilities",
                            tag = "settings_about_row",
                            onClick = { onNavigateRoute(NahiRoutes.ABOUT) }
                        )

                        // Destructive maintenance actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NahiGlassCard(
                                onClick = { showClearDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_clear_history_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteSweep,
                                        contentDescription = null,
                                        tint = colors.error
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Clear History",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.error
                                    )
                                }
                            }

                            NahiGlassCard(
                                onClick = { showResetDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_reset_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.RestartAlt,
                                        contentDescription = null,
                                        tint = colors.warning
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Reset Settings",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.warning
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Conversation History?") },
            text = { Text("All saved chats will be removed from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    }
                ) {
                    Text("Clear All", color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Preferences?") },
            text = { Text("Language, speech speed, voice selection, and theme will return to defaults. Your saved API key will remain intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetSettings()
                    }
                ) {
                    Text("Reset", color = colors.warning)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    value: String,
    tag: String,
    onClick: () -> Unit
) {
    val colors = LocalNahiColors.current
    NahiGlassCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.purpleAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = smartFontFamilyFor(value)
                        ),
                        color = colors.textSecondary
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = colors.textMuted
            )
        }
    }
}
