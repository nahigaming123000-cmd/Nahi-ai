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
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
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

@Composable
fun ApiConfigurationScreen(
    existingKey: String,
    isExistingValidated: Boolean,
    apiTestState: ApiTestState,
    onTestConnection: (String) -> Unit,
    onSaveKey: (String, Boolean) -> Unit,
    onDeleteKey: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalNahiColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var editing by remember(existingKey) { mutableStateOf(existingKey.isBlank()) }
    var keyDraft by remember(existingKey) { mutableStateOf(existingKey) }
    var revealKey by remember { mutableStateOf(false) }
    var localValidationError by remember { mutableStateOf<String?>(null) }
    var confirmDeleteDialog by remember { mutableStateOf(false) }

    val isTestSuccess = apiTestState is ApiTestState.Success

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
                    title = "API Configuration",
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Current Key & Edit/Delete Card
                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Gemini API Key",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            if (existingKey.isNotBlank()) {
                                Row {
                                    IconButton(
                                        onClick = { editing = !editing },
                                        modifier = Modifier.testTag("apiconfig_edit_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit API Key",
                                            tint = colors.blueAccent
                                        )
                                    }
                                    IconButton(
                                        onClick = { confirmDeleteDialog = true },
                                        modifier = Modifier.testTag("apiconfig_delete_button")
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

                        Spacer(modifier = Modifier.height(8.dp))

                        if (existingKey.isBlank() && !editing) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = colors.warning
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "No Gemini API key is configured. Tap Edit or enter your key below to connect.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.warning
                                )
                            }
                        } else if (!editing) {
                            Text(
                                text = if (revealKey) existingKey else maskApiKey(existingKey),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary
                            )
                            TextButton(
                                onClick = { revealKey = !revealKey },
                                modifier = Modifier.testTag("apiconfig_reveal_button")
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
                                value = keyDraft,
                                onValueChange = {
                                    keyDraft = it
                                    localValidationError = null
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
                                        IconButton(onClick = {
                                            clipboard.getText()?.text?.let {
                                                keyDraft = it.trim()
                                                localValidationError = null
                                            }
                                        }) {
                                            Icon(Icons.Filled.ContentPaste, contentDescription = "Paste")
                                        }
                                        IconButton(onClick = { revealKey = !revealKey }) {
                                            Icon(
                                                imageVector = if (revealKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                contentDescription = "Toggle visibility"
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apiconfig_key_input")
                            )
                        }

                        if (localValidationError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = localValidationError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val candidate = if (editing) keyDraft.trim() else existingKey.trim()
                                    if (candidate.isEmpty()) {
                                        localValidationError = "Enter an API key to test."
                                    } else {
                                        localValidationError = null
                                        onTestConnection(candidate)
                                    }
                                },
                                enabled = apiTestState !is ApiTestState.Testing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("apiconfig_test_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (apiTestState is ApiTestState.Testing) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Testing")
                                } else {
                                    Text("Test Connection")
                                }
                            }

                            Button(
                                onClick = {
                                    val candidate = keyDraft.trim()
                                    if (candidate.isEmpty()) {
                                        localValidationError = "API key cannot be empty."
                                    } else {
                                        val validated = isTestSuccess ||
                                            (candidate == existingKey && isExistingValidated)
                                        onSaveKey(candidate, validated)
                                        editing = false
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("apiconfig_save_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.purpleAccent,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Save")
                            }
                        }
                    }

                    // Connection Status
                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Connection Status",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        when (apiTestState) {
                            ApiTestState.Idle -> {
                                Text(
                                    text = when {
                                        existingKey.isBlank() -> "Action required: No API key configured."
                                        isExistingValidated -> "Verified key saved. Tap Test Connection to check again."
                                        else -> "Key saved locally. Run Test Connection to verify with Gemini."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = when {
                                        existingKey.isBlank() -> colors.warning
                                        isExistingValidated -> colors.success
                                        else -> colors.textSecondary
                                    }
                                )
                            }
                            ApiTestState.Testing -> {
                                Text(
                                    text = "Testing real Gemini API connection...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.cyanActive
                                )
                            }
                            is ApiTestState.Success -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.success)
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
                                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = colors.error)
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

                    // Quota & Management Links
                    NahiGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Usage, Quota & Key Management",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Quota limits and billing status are managed directly by Google AI Studio. NAHI AI does not fabricate local quota counts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://aistudio.google.com/usage")
                                )
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("apiconfig_quota_link")
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View Usage & Quota in AI Studio")
                        }
                    }
                }
            }
        }
    }

    if (confirmDeleteDialog) {
        AlertDialog(
            onDismissRequest = { confirmDeleteDialog = false },
            title = { Text("Delete Gemini API Key?") },
            text = { Text("This clears your stored API key from this device. You can add a new key anytime.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteDialog = false
                        keyDraft = ""
                        editing = true
                        onDeleteKey()
                    },
                    modifier = Modifier.testTag("apiconfig_confirm_delete_button")
                ) {
                    Text("Delete", color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}
