package com.example.ui.speech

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.DeviceVoiceOption
import com.example.ui.AssistantUiState
import com.example.ui.components.NahiGlassCard
import com.example.ui.components.NahiGradientBackground
import com.example.ui.components.NahiTopBar
import com.example.ui.theme.LocalNahiColors
import com.example.ui.theme.smartFontFamilyFor

@Composable
fun VoiceSpeechSettingsScreen(
    uiState: AssistantUiState,
    currentLanguage: AppLanguage,
    currentSpeechRate: Float,
    currentVoiceName: String,
    onTestVoice: (AppLanguage, Float, String) -> Unit,
    onStopTestVoice: () -> Unit,
    onSaveSpeechSettings: (Float, String) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalNahiColors.current
    var speechRate by remember(currentSpeechRate) { mutableFloatStateOf(currentSpeechRate) }
    var selectedVoiceName by remember(currentVoiceName) { mutableStateOf(currentVoiceName) }
    var filterByLanguage by remember { mutableStateOf(false) }

    val matchingVoices: List<DeviceVoiceOption> = remember(uiState.availableVoices, filterByLanguage, currentLanguage) {
        val all = uiState.availableVoices
        if (!filterByLanguage) {
            // Put matching language voices first, then others
            val preferred = all.filter { it.localeTag.startsWith(currentLanguage.code, ignoreCase = true) }
            val others = all.filterNot { it.localeTag.startsWith(currentLanguage.code, ignoreCase = true) }
            (preferred + others).take(30)
        } else {
            all.filter { it.localeTag.startsWith(currentLanguage.code, ignoreCase = true) }
        }
    }

    val speedCategory = when {
        speechRate < 0.85f -> "Slow"
        speechRate > 1.15f -> "Fast"
        else -> "Normal"
    }

    NahiGradientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
            ) {
                NahiTopBar(
                    title = "Voice & Speech",
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Speech Speed Card
                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Speech Speed",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "$speedCategory (${String.format("%.2fx", speechRate)})",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.purpleAccent
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Slider(
                            value = speechRate,
                            onValueChange = { speechRate = it },
                            valueRange = 0.6f..1.6f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.purpleAccent,
                                activeTrackColor = colors.purpleAccent
                            ),
                            modifier = Modifier.testTag("speech_rate_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Slow" to 0.75f, "Normal" to 1.0f, "Fast" to 1.35f).forEach { (label, rate) ->
                                FilterChip(
                                    selected = kotlin.math.abs(speechRate - rate) < 0.08f,
                                    onClick = { speechRate = rate },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("speech_preset_${label.lowercase()}")
                                )
                            }
                        }
                    }

                    // Test Voice Card
                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Voice Preview (${currentLanguage.nativeName})",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = smartFontFamilyFor(currentLanguage.nativeName)
                            ),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentLanguage.sampleTestPhrase,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = smartFontFamilyFor(currentLanguage.sampleTestPhrase)
                            ),
                            color = colors.textSecondary
                        )
                        if (uiState.ttsWarning != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = uiState.ttsWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.warning
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = {
                                if (uiState.isSpeaking) {
                                    onStopTestVoice()
                                } else {
                                    onTestVoice(currentLanguage, speechRate, selectedVoiceName)
                                }
                            },
                            enabled = uiState.ttsReady,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("speech_test_voice_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.isSpeaking) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when {
                                    uiState.ttsInitFailed -> "Text-to-Speech Unavailable"
                                    !uiState.ttsReady -> "Initializing Speech Engine..."
                                    uiState.isSpeaking -> "Stop Sample"
                                    else -> "Test Selected Voice"
                                }
                            )
                        }
                    }

                    // Installed Device Voices
                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Installed Device Voices",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            FilterChip(
                                selected = filterByLanguage,
                                onClick = { filterByLanguage = !filterByLanguage },
                                label = { Text("${currentLanguage.shortBadge} only") }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // System Default Option
                        VoiceOptionRow(
                            title = "Automatic (${currentLanguage.englishName} Default)",
                            subtitle = "Use device default voice for ${currentLanguage.bcp47Tag}",
                            selected = selectedVoiceName.isBlank(),
                            tag = "voice_option_default",
                            onClick = { selectedVoiceName = "" }
                        )

                        if (uiState.ttsInitFailed) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Text-to-Speech engine failed to initialize on this device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error
                            )
                        } else if (matchingVoices.isEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (filterByLanguage) {
                                    "No installed ${currentLanguage.englishName} voices were reported by this device's TTS engine."
                                } else {
                                    "No individual voices reported by device TTS engine. System default will be used."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        } else {
                            Spacer(modifier = Modifier.height(6.dp))
                            matchingVoices.forEachIndexed { index, voice ->
                                VoiceOptionRow(
                                    title = voice.displayName,
                                    subtitle = "${voice.languageDisplay} • ${if (voice.requiresNetwork) "Network voice" else "Offline ready"}",
                                    selected = selectedVoiceName == voice.name,
                                    tag = "voice_option_$index",
                                    onClick = { selectedVoiceName = voice.name }
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveSpeechSettings(speechRate, selectedVoiceName)
                            onBack()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("speech_save_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.purpleAccent,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Save Voice Settings")
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val colors = LocalNahiColors.current
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.purpleAccent.copy(alpha = 0.14f) else Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (selected) "Selected" else "Not selected",
                tint = if (selected) colors.purpleAccent else colors.textMuted
            )
        }
    }
}
