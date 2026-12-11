package com.example.floating

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Opacity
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ConversationMode
import com.example.data.model.LanguageOption
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepPlum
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

data class OverlayUiState(
    val inputText: String = "",
    val generatedReply: String = "",
    val selectedLanguage: LanguageOption = LanguageOption.AUTO,
    val selectedMode: ConversationMode = ConversationMode.NORMAL,
    val adultAgeConfirmed: Boolean = false,
    val bubbleAlpha: Float = 0.92f,
    val isLoading: Boolean = false,
    val statusBanner: String? = null,
    val isError: Boolean = false,
)

@Composable
fun FloatingBubbleView(
    alpha: Float,
    isAdultMode: Boolean,
    onTap: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    val pulseTransition = rememberInfiniteTransition(label = "bubblePulse")
    val glowScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glowScale",
    )

    val ringColors = if (isAdultMode) {
        listOf(RoseMagenta, VividPurple)
    } else {
        listOf(ElectricViolet, RoseMagenta)
    }

    var dragged by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .alpha(alpha.coerceIn(0.35f, 1.0f))
            .size(62.dp)
            .shadow(14.dp, CircleShape, ambientColor = ElectricViolet, spotColor = RoseMagenta)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(ObsidianBlack.copy(alpha = 0.95f), VelvetElevated.copy(alpha = 0.96f)),
                ),
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(ringColors),
                shape = CircleShape,
            )
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { dragged = false },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (dragAmount.getDistance() > 1.5f) {
                            dragged = true
                        }
                        onDrag(dragAmount.x, dragAmount.y)
                    },
                    onDragEnd = {
                        if (dragged) {
                            onDragEnd()
                        } else {
                            onTap()
                        }
                    },
                    onDragCancel = { onDragEnd() },
                )
            }
            .testTag("floating_bubble_button"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            onClick = onTap,
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isAdultMode) Icons.Filled.LocalFireDepartment else Icons.Filled.AutoAwesome,
                    contentDescription = "Open Smart Flirt AI reply window",
                    tint = if (isAdultMode) RoseMagenta else ElectricViolet,
                    modifier = Modifier
                        .size(28.dp)
                        .alpha(glowScale),
                )
            }
        }
    }
}

@Composable
fun FloatingExpandedPanel(
    state: OverlayUiState,
    onInputChange: (String) -> Unit,
    onClear: () -> Unit,
    onPasteAndGenerate: () -> Unit,
    onCopyReply: () -> Unit,
    onRegenerate: () -> Unit,
    onSelectLanguage: (LanguageOption) -> Unit,
    onSelectMode: (ConversationMode) -> Unit,
    onConfirmAdultAge: () -> Unit,
    onAlphaChange: (Float) -> Unit,
    onMinimize: () -> Unit,
    onCloseService: () -> Unit,
    onHeaderDrag: (dx: Float, dy: Float) -> Unit,
    onHeaderDragEnd: () -> Unit,
) {
    var showOpacityBar by remember { mutableStateOf(false) }
    var showAgeGate by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .alpha(state.bubbleAlpha.coerceIn(0.45f, 1.0f))
            .widthIn(min = 310.dp, max = 356.dp)
            .shadow(24.dp, RoundedCornerShape(26.dp), ambientColor = VividPurple),
        shape = RoundedCornerShape(26.dp),
        color = DeepPlum.copy(alpha = 0.94f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(ElectricViolet.copy(alpha = 0.65f), GlassBorder, RoseMagenta.copy(alpha = 0.45f)),
            ),
        ),
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Draggable Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onHeaderDrag(dragAmount.x, dragAmount.y)
                            },
                            onDragEnd = onHeaderDragEnd,
                            onDragCancel = onHeaderDragEnd,
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.DragIndicator,
                    contentDescription = "Drag floating panel",
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = if (state.selectedMode == ConversationMode.ADULT_18_PLUS) RoseMagenta else ElectricViolet,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Smart Flirt AI",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.selectedMode == ConversationMode.ADULT_18_PLUS) {
                    Surface(
                        color = RoseMagenta.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, RoseMagenta.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = "18+",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoseMagenta,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                IconButton(
                    onClick = { showOpacityBar = !showOpacityBar },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Opacity,
                        contentDescription = "Adjust overlay transparency",
                        tint = if (showOpacityBar) ElectricViolet else TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("overlay_minimize_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Minimize,
                        contentDescription = "Minimize to floating bubble",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onCloseService,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("overlay_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close floating assistant",
                        tint = CrimsonError,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            AnimatedVisibility(visible = showOpacityBar) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(VelvetSurface)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Opacity",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    Slider(
                        value = state.bubbleAlpha,
                        onValueChange = onAlphaChange,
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
                        text = "${(state.bubbleAlpha * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                    )
                }
            }

            // Language selector row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LanguageOption.entries.forEach { lang ->
                    val selected = state.selectedLanguage == lang
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectLanguage(lang) },
                        label = {
                            Text(
                                text = lang.shortChip,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VividPurple.copy(alpha = 0.45f),
                            selectedLabelColor = TextPrimary,
                            containerColor = VelvetSurface,
                            labelColor = TextSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = GlassBorder,
                            selectedBorderColor = ElectricViolet,
                        ),
                    )
                }
            }

            // Mode selector row: NORMAL vs 18+
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val isNormal = state.selectedMode == ConversationMode.NORMAL
                FilterChip(
                    selected = isNormal,
                    onClick = {
                        showAgeGate = false
                        onSelectMode(ConversationMode.NORMAL)
                    },
                    label = { Text("NORMAL", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VividPurple.copy(alpha = 0.45f),
                        selectedLabelColor = TextPrimary,
                        containerColor = VelvetSurface,
                        labelColor = TextSecondary,
                    ),
                )
                FilterChip(
                    selected = !isNormal,
                    onClick = {
                        if (state.adultAgeConfirmed) {
                            onSelectMode(ConversationMode.ADULT_18_PLUS)
                        } else {
                            showAgeGate = true
                        }
                    },
                    label = { Text("18+ MODE", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoseMagenta.copy(alpha = 0.28f),
                        selectedLabelColor = RoseMagenta,
                        containerColor = VelvetSurface,
                        labelColor = TextSecondary,
                    ),
                )
            }

            AnimatedVisibility(visible = showAgeGate && !state.adultAgeConfirmed) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VelvetElevated,
                    border = BorderStroke(1.dp, RoseMagenta.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "18+ Consenting Adults Only",
                            style = MaterialTheme.typography.labelLarge,
                            color = RoseMagenta,
                        )
                        Text(
                            text = "Confirm you are 18+ for respectful mature romantic replies. Never pressures or overrides boundaries.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { showAgeGate = false }) {
                                Text("Cancel", color = TextSecondary)
                            }
                            Button(
                                onClick = {
                                    onConfirmAdultAge()
                                    onSelectMode(ConversationMode.ADULT_18_PLUS)
                                    showAgeGate = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RoseMagenta),
                            ) {
                                Text("I am 18+", color = ObsidianBlack)
                            }
                        }
                    }
                }
            }

            // Input field
            OutlinedTextField(
                value = state.inputText,
                onValueChange = onInputChange,
                placeholder = {
                    Text(
                        text = "Copy a chat message, then tap Paste & Generate...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                },
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricViolet,
                    unfocusedBorderColor = GlassBorder,
                    focusedContainerColor = VelvetSurface,
                    unfocusedContainerColor = VelvetSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("overlay_conversation_input"),
            )

            // CLEAR + PASTE & GENERATE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onClear,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("overlay_clear_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = "Clear text",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("CLEAR", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }

                Button(
                    onClick = onPasteAndGenerate,
                    enabled = !state.isLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VividPurple,
                        contentColor = TextPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overlay_paste_generate_button"),
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generating...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.ContentPasteGo,
                            contentDescription = "Paste clipboard and generate reply",
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PASTE & GENERATE", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Status / Error Banner
            AnimatedVisibility(visible = !state.statusBanner.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
                val bannerColor = if (state.isError) CrimsonError else MintSuccess
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bannerColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = state.statusBanner.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = bannerColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }

            // Generated Reply Card
            AnimatedVisibility(visible = state.generatedReply.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VelvetElevated,
                    border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Best Reply",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricViolet,
                        )
                        Text(
                            text = state.generatedReply,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary,
                            modifier = Modifier.testTag("overlay_generated_reply"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onCopyReply,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricViolet,
                                    contentColor = ObsidianBlack,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("overlay_copy_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy reply",
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("COPY", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = onRegenerate,
                                enabled = !state.isLoading && state.inputText.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("overlay_regenerate_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Regenerate reply",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("REGENERATE", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
