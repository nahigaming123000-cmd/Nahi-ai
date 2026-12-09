package com.example.ui.language

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.ui.components.NahiGlassCard
import com.example.ui.components.NahiGradientBackground
import com.example.ui.components.NahiTopBar
import com.example.ui.theme.LocalNahiColors
import com.example.ui.theme.smartFontFamilyFor

@Composable
fun LanguageSelectionScreen(
    currentLanguage: AppLanguage,
    onSaveLanguage: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalNahiColors.current
    var selected by remember(currentLanguage) { mutableStateOf(currentLanguage) }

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
                    title = "Preferred Language",
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Select your primary language for voice recognition, Text-to-Speech, and Gemini replies.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )

                    AppLanguage.entries.forEach { language ->
                        val isSelected = selected == language
                        NahiGlassCard(
                            onClick = { selected = language },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("language_option_${language.code}")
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
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) colors.purpleAccent
                                                else colors.glassElevated
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = language.shortBadge,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = smartFontFamilyFor(language.shortBadge)
                                            ),
                                            color = if (isSelected) Color.White else colors.textPrimary
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column {
                                        Text(
                                            text = language.nativeName,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = smartFontFamilyFor(language.nativeName)
                                            ),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "${language.englishName} (${language.bcp47Tag})" +
                                                if (language.uiLocalized) " • UI + AI + Voice" else " • AI + Device Voice",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = if (isSelected) {
                                        Icons.Filled.CheckCircle
                                    } else {
                                        Icons.Filled.RadioButtonUnchecked
                                    },
                                    contentDescription = if (isSelected) "Selected" else "Not selected",
                                    tint = if (isSelected) colors.purpleAccent else colors.textMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Note on Language Support",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.cyanActive
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Voice recognition and spoken playback depend on the speech packs installed on your Android device. If a language voice pack is unavailable, NAHI AI gracefully falls back to a supported device voice.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveLanguage(selected)
                            onBack()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("language_save_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.purpleAccent,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Save Language")
                    }
                }
            }
        }
    }
}
