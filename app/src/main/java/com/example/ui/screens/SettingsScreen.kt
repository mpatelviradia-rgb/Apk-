package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.MainUiState
import com.example.ui.ModelHealthState
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoseMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VelvetSurface
import com.example.ui.theme.VividPurple

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onSetConnectionMode: (Boolean) -> Unit,
    onSaveAgnesApiKey: (rawKey: String, modelId: String) -> Unit,
    onClearAgnesApiKey: () -> Unit,
    onBubbleAlphaChange: (Float) -> Unit,
    onResetBubblePosition: () -> Unit,
    onSaveBackendConfig: (url: String, modelId: String) -> Unit,
    onVerifyModelAvailability: (url: String, modelId: String, overrideKey: String?) -> Unit,
    onResetAdultConfirmation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var apiKeyInput by remember { mutableStateOf("") }
    var showApiKey by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf(uiState.backendBaseUrl) }
    var modelInput by remember { mutableStateOf(uiState.modelId) }

    LaunchedEffect(uiState.backendBaseUrl, uiState.modelId) {
        urlInput = uiState.backendBaseUrl
        modelInput = uiState.modelId
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )

            // Agnes AI API Key & Connection Configuration
            GlassCard(
                borderColor = if (uiState.useDirectAgnesApi && !uiState.hasAgnesApiKey) {
                    AmberWarning.copy(alpha = 0.55f)
                } else {
                    ElectricViolet.copy(alpha = 0.5f)
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = ElectricViolet,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Agnes AI Configuration",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    if (uiState.useDirectAgnesApi) {
                        val badgeColor = if (uiState.hasAgnesApiKey) MintSuccess else AmberWarning
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (uiState.hasAgnesApiKey) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (uiState.hasAgnesApiKey) uiState.maskedAgnesKey else "Key Needed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                )
                            }
                        }
                    }
                }

                // Connection Mode Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = uiState.useDirectAgnesApi,
                        onClick = { onSetConnectionMode(true) },
                        label = { Text("Direct Agnes.ai Key") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_direct_agnes_chip"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VividPurple.copy(alpha = 0.4f),
                            selectedLabelColor = TextPrimary,
                            containerColor = VelvetSurface,
                            labelColor = TextSecondary,
                        ),
                    )
                    FilterChip(
                        selected = !uiState.useDirectAgnesApi,
                        onClick = { onSetConnectionMode(false) },
                        label = { Text("Django Backend") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_django_backend_chip"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VividPurple.copy(alpha = 0.4f),
                            selectedLabelColor = TextPrimary,
                            containerColor = VelvetSurface,
                            labelColor = TextSecondary,
                        ),
                    )
                }

                if (uiState.useDirectAgnesApi) {
                    Text(
                        text = "Enter your Agnes.ai API key below. It is encrypted with Android Keystore on your device and sent only to apihub.agnes-ai.com.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )

                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("Agnes.ai API Key") },
                        placeholder = {
                            Text(
                                if (uiState.hasAgnesApiKey) {
                                    "Saved (${uiState.maskedAgnesKey}) — paste new key to replace"
                                } else {
                                    "Paste your Agnes.ai Bearer API key"
                                },
                            )
                        },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showApiKey) "Hide API key" else "Show API key",
                                    tint = TextSecondary,
                                )
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricViolet,
                            unfocusedBorderColor = GlassBorder,
                            focusedContainerColor = ObsidianBlack.copy(alpha = 0.5f),
                            unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.5f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agnes_api_key_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                onSaveAgnesApiKey(apiKeyInput, modelInput)
                                if (apiKeyInput.isNotBlank()) {
                                    apiKeyInput = ""
                                    showApiKey = false
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VividPurple),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_agnes_key_button"),
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Agnes Key")
                        }

                        if (uiState.hasAgnesApiKey) {
                            OutlinedButton(
                                onClick = {
                                    apiKeyInput = ""
                                    onClearAgnesApiKey()
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("clear_agnes_key_button"),
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "Remove saved Agnes key",
                                    tint = CrimsonError,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Remove", color = CrimsonError)
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Dns,
                            contentDescription = null,
                            tint = ElectricViolet,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Django Backend holds AGNES_API_KEY server-side.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Django Backend URL") },
                        placeholder = { Text("http://10.0.2.2:8000 or https://your-api.example.com") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricViolet,
                            unfocusedBorderColor = GlassBorder,
                            focusedContainerColor = ObsidianBlack.copy(alpha = 0.5f),
                            unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.5f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_backend_url_input"),
                    )
                }

                OutlinedTextField(
                    value = modelInput,
                    onValueChange = { modelInput = it },
                    label = { Text("Agnes AI Model ID") },
                    placeholder = { Text("agnes-3.0-flash") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricViolet,
                        unfocusedBorderColor = GlassBorder,
                        focusedContainerColor = ObsidianBlack.copy(alpha = 0.5f),
                        unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.5f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_model_id_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!uiState.useDirectAgnesApi) {
                        Button(
                            onClick = { onSaveBackendConfig(urlInput, modelInput) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VividPurple),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_backend_button"),
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onSaveBackendConfig(urlInput, modelInput) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_model_id_button"),
                        ) {
                            Icon(
                                Icons.Filled.Save,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Model", color = TextPrimary)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onVerifyModelAvailability(
                                urlInput,
                                modelInput,
                                apiKeyInput.takeIf { it.isNotBlank() },
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("verify_model_button"),
                    ) {
                        Icon(
                            Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = ElectricViolet,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verify Model", color = TextPrimary)
                    }
                }

                AnimatedVisibility(visible = !uiState.keyFeedbackMessage.isNullOrBlank()) {
                    val color = if (uiState.keyFeedbackIsError) CrimsonError else MintSuccess
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = color.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = uiState.keyFeedbackMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = color,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                when (val health = uiState.healthState) {
                    ModelHealthState.Idle -> Unit
                    ModelHealthState.Checking -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking Agnes AI model availability...", color = TextSecondary)
                        }
                    }
                    is ModelHealthState.Healthy -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MintSuccess.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.45f)),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Connected • Model '${health.modelId}' ${if (health.modelAvailable) "verified available" else "not in list"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MintSuccess,
                                )
                                if (health.availableModels.isNotEmpty()) {
                                    Text(
                                        text = "Models: ${health.availableModels.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                    is ModelHealthState.Unhealthy -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CrimsonError.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = health.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrimsonError,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }

            // Floating Bubble Preferences
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Opacity,
                        contentDescription = null,
                        tint = ElectricViolet,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Floating Bubble Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Transparency",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Slider(
                        value = uiState.bubbleAlpha,
                        onValueChange = onBubbleAlphaChange,
                        valueRange = 0.45f..1.0f,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricViolet,
                            activeTrackColor = ElectricViolet,
                        ),
                    )
                    Text(
                        text = "${(uiState.bubbleAlpha * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }

                OutlinedButton(
                    onClick = onResetBubblePosition,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Bubble Position", color = TextPrimary)
                }
            }

            // 18+ Verification Card
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = RoseMagenta,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Adult Age Verification",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }
                Text(
                    text = if (uiState.adultAgeConfirmed) {
                        "18+ consenting adult confirmation is active."
                    } else {
                        "Not confirmed. App remains in standard Relationship Mode."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
                if (uiState.adultAgeConfirmed) {
                    OutlinedButton(
                        onClick = onResetAdultConfirmation,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RoseMagenta.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text("Lock 18+ Mode", color = RoseMagenta)
                    }
                }
            }
        }
    }
}
