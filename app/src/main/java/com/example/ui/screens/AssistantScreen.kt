package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ConversationMode
import com.example.data.model.LanguageOption
import com.example.data.model.SituationTag
import com.example.ui.MainUiState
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
import com.example.ui.theme.VelvetElevated
import com.example.ui.theme.VelvetSurface
import com.example.ui.theme.VividPurple

@Composable
fun AssistantScreen(
    uiState: MainUiState,
    isFloatingRunning: Boolean,
    onConversationTextChange: (String) -> Unit,
    onContextTextChange: (String) -> Unit,
    onClear: () -> Unit,
    onPasteAndGenerate: () -> Unit,
    onCopyReply: () -> Unit,
    onRegenerate: () -> Unit,
    onSelectLanguage: (LanguageOption) -> Unit,
    onSelectMode: (ConversationMode) -> Unit,
    onSelectSituation: (SituationTag) -> Unit,
    onToggleFloating: () -> Unit,
    onBubbleAlphaChange: (Float) -> Unit,
    onOpenPermissionsTab: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LocalContext.current
    var showContextInput by remember { mutableStateOf(false) }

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
            // Header & Floating Bubble Launch Card
            GlassCard(
                borderColor = if (isFloatingRunning) MintSuccess.copy(alpha = 0.55f) else ElectricViolet.copy(alpha = 0.5f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Smart Flirt AI",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Agnes AI (${uiState.modelId}) • One crisp reply",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    if (uiState.selectedMode == ConversationMode.ADULT_18_PLUS) {
                        Surface(
                            color = RoseMagenta.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RoseMagenta.copy(alpha = 0.7f)),
                        ) {
                            Text(
                                text = "18+ ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoseMagenta,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            if (!uiState.overlayGranted && !isFloatingRunning) {
                                onOpenPermissionsTab()
                            } else {
                                onToggleFloating()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFloatingRunning) CrimsonError.copy(alpha = 0.9f) else VividPurple,
                            contentColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("toggle_floating_bubble_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BubbleChart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isFloatingRunning -> "Stop Floating Bubble"
                                !uiState.overlayGranted -> "Enable Overlay Permission"
                                else -> "Launch Floating Bubble"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                AnimatedVisibility(visible = isFloatingRunning) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Bubble Opacity",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Slider(
                            value = uiState.bubbleAlpha,
                            onValueChange = onBubbleAlphaChange,
                            valueRange = 0.45f..1.0f,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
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
                }
            }

            if (uiState.useDirectAgnesApi && !uiState.hasAgnesApiKey) {
                GlassCard(borderColor = AmberWarning.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Agnes.ai API Key Required",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Add your Agnes.ai key in Settings to generate replies.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                        Button(
                            onClick = onOpenSettingsTab,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberWarning,
                                contentColor = ObsidianBlack,
                            ),
                            modifier = Modifier.testTag("assistant_add_key_button"),
                        ) {
                            Text("Add Key")
                        }
                    }
                }
            }

            // Mode Selector: NORMAL vs 18+
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ModeSelectorCard(
                    title = "NORMAL Mode",
                    subtitle = "Relationship & Flirt",
                    selected = uiState.selectedMode == ConversationMode.NORMAL,
                    accent = ElectricViolet,
                    icon = Icons.Filled.Favorite,
                    onClick = { onSelectMode(ConversationMode.NORMAL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_normal_button"),
                )
                ModeSelectorCard(
                    title = "18+ Mode",
                    subtitle = "Consenting Adults",
                    selected = uiState.selectedMode == ConversationMode.ADULT_18_PLUS,
                    accent = RoseMagenta,
                    icon = Icons.Filled.LocalFireDepartment,
                    onClick = { onSelectMode(ConversationMode.ADULT_18_PLUS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_18_plus_button"),
                )
            }

            // Language Selector (5 languages + AUTO)
            GlassCard {
                Text(
                    text = "Reply Language",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LanguageOption.entries.forEach { lang ->
                        val selected = uiState.selectedLanguage == lang
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectLanguage(lang) },
                            label = {
                                Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                    Text(lang.label, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        lang.nativeSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ElectricViolet else TextMuted,
                                    )
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VividPurple.copy(alpha = 0.35f),
                                selectedLabelColor = TextPrimary,
                                containerColor = ObsidianBlack.copy(alpha = 0.45f),
                                labelColor = TextSecondary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = GlassBorder,
                                selectedBorderColor = ElectricViolet,
                            ),
                            modifier = Modifier.testTag("lang_chip_${lang.apiCode.lowercase()}"),
                        )
                    }
                }

                // Situation Analysis Focus Chips
                Text(
                    text = "Situation Focus",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SituationTag.entries.forEach { tag ->
                        val selected = uiState.selectedSituation == tag
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectSituation(tag) },
                            label = { Text(tag.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoseMagenta.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary,
                                containerColor = ObsidianBlack.copy(alpha = 0.4f),
                                labelColor = TextSecondary,
                            ),
                        )
                    }
                }
            }

            // Conversation Input + CLEAR + PASTE & GENERATE
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Conversation Message",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    TextButton(
                        onClick = { showContextInput = !showContextInput },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = if (showContextInput) "Hide Context" else "+ Add Context",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricViolet,
                        )
                        Icon(
                            imageVector = if (showContextInput) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = ElectricViolet,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                AnimatedVisibility(visible = showContextInput) {
                    OutlinedTextField(
                        value = uiState.contextText,
                        onValueChange = onContextTextChange,
                        label = { Text("Previous conversation context (optional)") },
                        placeholder = { Text("e.g., We matched yesterday and talked about coffee...") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricViolet,
                            unfocusedBorderColor = GlassBorder,
                            focusedContainerColor = ObsidianBlack.copy(alpha = 0.5f),
                            unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.5f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = uiState.conversationText,
                    onValueChange = onConversationTextChange,
                    placeholder = {
                        Text(
                            "Copy her message from WhatsApp or Instagram, then tap PASTE & GENERATE...",
                            color = TextMuted,
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricViolet,
                        unfocusedBorderColor = GlassBorder,
                        focusedContainerColor = ObsidianBlack.copy(alpha = 0.55f),
                        unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.55f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("conversation_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onClear,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("clear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Clear conversation text",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CLEAR", color = TextSecondary)
                    }

                    Button(
                        onClick = onPasteAndGenerate,
                        enabled = !uiState.isLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VividPurple,
                            contentColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("paste_generate_button"),
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = TextPrimary,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Analyzing & Crafting...")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.ContentPasteGo,
                                contentDescription = "Paste clipboard and generate reply",
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("PASTE & GENERATE")
                        }
                    }
                }
            }

            // Status / Error Notification Banner
            AnimatedVisibility(visible = !uiState.bannerMessage.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
                val color = if (uiState.isBannerError) CrimsonError else MintSuccess
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = color.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (uiState.isBannerError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = uiState.bannerMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = color,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onDismissBanner, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss notification",
                                tint = color,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // Generated Single Reply Display
            GlassCard(
                borderColor = if (uiState.generatedReply.isNotBlank()) ElectricViolet.copy(alpha = 0.7f) else GlassBorder,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = ElectricViolet,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Generated Reply",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }

                if (uiState.generatedReply.isBlank()) {
                    Text(
                        text = "Tap PASTE & GENERATE after copying a message, or type one above and tap REGENERATE to craft your single best reply.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VelvetElevated,
                        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = uiState.generatedReply,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary,
                            modifier = Modifier
                                .padding(14.dp)
                                .testTag("generated_reply_text"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onCopyReply,
                        enabled = uiState.generatedReply.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricViolet,
                            contentColor = ObsidianBlack,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy reply",
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("COPY")
                    }

                    OutlinedButton(
                        onClick = onRegenerate,
                        enabled = !uiState.isLoading && uiState.conversationText.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("regenerate_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Regenerate reply",
                            tint = TextPrimary,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("REGENERATE", color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSelectorCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else VelvetSurface.copy(alpha = 0.8f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else GlassBorder,
        ),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else TextMuted,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) accent else TextSecondary,
                )
            }
        }
    }
}
