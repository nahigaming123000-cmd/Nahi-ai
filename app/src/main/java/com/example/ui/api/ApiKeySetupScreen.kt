package com.example.ui.api

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.ApiTestState
import com.example.ui.components.NahiGlassCard
import com.example.ui.components.NahiGradientBackground
import com.example.ui.components.NahiTopBar
import com.example.ui.theme.LocalNahiColors

fun maskApiKey(key: String): String {
    val trimmed = key.trim()
    if (trimmed.isEmpty()) return "Not configured"
    if (trimmed.length <= 8) return "••••••••"
    return "${trimmed.take(4)}••••••••••••${trimmed.takeLast(4)}"
}

@Composable
fun ApiKeySetupScreen(
    existingKey: String,
    isExistingValidated: Boolean,
    apiTestState: ApiTestState,
    onTestConnection: (String) -> Unit,
    onSaveKey: (String, Boolean) -> Unit,
    onDeleteKey: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = LocalNahiColors.current
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    var keyInput by remember(existingKey) { mutableStateOf(existingKey) }
    var isEditing by remember(existingKey) { mutableStateOf(existingKey.isBlank()) }
    var revealKey by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val testPassedForInput = apiTestState is ApiTestState.Success && keyInput.trim().isNotEmpty()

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
                    title = "Configure Gemini API",
                    onBack = onCancel
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Enter your Google AI Studio API key to connect NAHI AI with Gemini.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary
                    )

                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Key,
                                    contentDescription = null,
                                    tint = colors.purpleAccent
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (existingKey.isBlank()) "API Key Setup" else "Configured Key",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                            }
                            if (existingKey.isNotBlank() && !isEditing) {
                                Row {
                                    IconButton(
                                        onClick = { isEditing = true },
                                        modifier = Modifier.testTag("api_edit_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit API Key",
                                            tint = colors.blueAccent
                                        )
                                    }
                                    IconButton(
                                        onClick = { showDeleteDialog = true },
                                        modifier = Modifier.testTag("api_delete_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete API Key",
                                            tint = colors.error
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (!isEditing && existingKey.isNotBlank()) {
                            Text(
                                text = if (revealKey) existingKey else maskApiKey(existingKey),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = { revealKey = !revealKey },
                                modifier = Modifier.testTag("api_toggle_reveal_button")
                            ) {
                                Icon(
                                    imageVector = if (revealKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (revealKey) "Hide Key" else "Reveal Key")
                            }
                        } else {
                            OutlinedTextField(
                                value = keyInput,
                                onValueChange = {
                                    keyInput = it
                                    validationError = null
                                },
                                label = { Text("Google AI Studio API Key") },
                                placeholder = { Text("AIza...") },
                                singleLine = true,
                                visualTransformation = if (revealKey) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    Row {
                                        IconButton(
                                            onClick = {
                                                val clip = clipboardManager.getText()?.text
                                                if (!clip.isNullOrBlank()) {
                                                    keyInput = clip.trim()
                                                    validationError = null
                                                }
                                            },
                                            modifier = Modifier.testTag("api_paste_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentPaste,
                                                contentDescription = "Paste API Key"
                                            )
                                        }
                                        IconButton(
                                            onClick = { revealKey = !revealKey },
                                            modifier = Modifier.testTag("api_visibility_button")
                                        ) {
                                            Icon(
                                                imageVector = if (revealKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                contentDescription = if (revealKey) "Hide API Key" else "Show API Key"
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("api_key_input")
                            )
                        }

                        if (validationError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = validationError!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.error
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val candidate = keyInput.trim()
                                    if (candidate.isEmpty()) {
                                        validationError = "Please enter an API key first."
                                    } else {
                                        validationError = null
                                        onTestConnection(candidate)
                                    }
                                },
                                enabled = apiTestState !is ApiTestState.Testing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("api_test_connection_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (apiTestState is ApiTestState.Testing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Testing...")
                                } else {
                                    Text("Test Connection")
                                }
                            }

                            Button(
                                onClick = {
                                    val candidate = keyInput.trim()
                                    if (candidate.isEmpty()) {
                                        validationError = "Enter an API key to save."
                                    } else {
                                        val isValidated = testPassedForInput ||
                                            (candidate == existingKey && isExistingValidated)
                                        onSaveKey(candidate, isValidated)
                                        isEditing = false
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("api_save_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.purpleAccent,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Save")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        TextButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("api_cancel_button")
                        ) {
                            Text(
                                text = if (existingKey.isBlank()) "Skip for Now" else "Cancel",
                                color = colors.textSecondary
                            )
                        }
                    }

                    // Connection Status Panel
                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Connection Status",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        when (apiTestState) {
                            ApiTestState.Idle -> {
                                val statusText = when {
                                    existingKey.isBlank() -> "Not configured. Enter your key and tap Test Connection."
                                    isExistingValidated -> "Key saved and previously verified. Tap Test Connection to re-verify."
                                    else -> "Key saved locally (not yet verified with a test request)."
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isExistingValidated) colors.success else colors.textSecondary
                                )
                            }
                            ApiTestState.Testing -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Sending minimal verification request to Gemini...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.cyanActive
                                    )
                                }
                            }
                            is ApiTestState.Success -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Success",
                                        tint = colors.success
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = apiTestState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.success
                                    )
                                }
                            }
                            is ApiTestState.Failure -> {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = "Connection error",
                                        tint = colors.error
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = apiTestState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.error
                                    )
                                }
                            }
                        }
                    }

                    // Instructions Card
                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "How to get a Gemini API key",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "1. Open Google AI Studio in your browser.\n" +
                                "2. Sign in with your Google account and select Get API key.\n" +
                                "3. Create or copy your key, paste it above, and tap Test Connection.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://aistudio.google.com/apikey")
                                )
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier.testTag("open_ai_studio_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Google AI Studio")
                        }
                    }

                    // Security Notice Card
                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = colors.warning
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Security & Prototype Notice",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Your API key is stored locally on this device via Preferences DataStore and sent only in the x-goog-api-key request header. Storing user-entered API keys directly inside a client mobile app is intended for personal prototypes; for a distributed production app, route requests through a secure backend proxy with server-side secret management.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete API Key?") },
            text = { Text("Removing your Gemini API key will disable AI responses until you enter a new key.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        keyInput = ""
                        isEditing = true
                        onDeleteKey()
                    }
                ) {
                    Text("Delete", color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
