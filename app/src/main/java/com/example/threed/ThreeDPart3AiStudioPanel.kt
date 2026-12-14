package com.example.threed

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PART 3 · SECTION 2: AI 3D Studio Panel (All 10 AI 3D Tools).
 *
 * Implements:
 * Text to 3D Model, Image to 3D Model (zero-permission Photo Picker), AI Character Generator,
 * AI Auto Rigging, AI Motion Generator, AI Background Generator, AI Texture Generator,
 * AI Lip Sync, AI Voice Generator (real WAV synthesis + audio track), and AI Animation Assistant.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDPart3AiStudioPanel(
    aiState: ThreeDAiUiState,
    promptDraft: String,
    pickedImageUri: Uri?,
    onPromptChange: (String) -> Unit,
    onPickReferenceImage: () -> Unit,
    onRunAiTool: (ThreeDAi3DTool, String, Uri?) -> Unit,
    onOpenNccAiHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf(ThreeDAi3DTool.TEXT_TO_3D_MODEL) }
    val isRunning = aiState is ThreeDAiUiState.Running

    Surface(
        color = NavySurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_ai_studio_panel"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "AI 3D Studio",
                        tint = ProGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "AI 3D Studio (10 Tools)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Surface(
                    color = ProGold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = "Gemini 3D",
                        color = ProGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            // All 10 AI 3D Studio Tool Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ThreeDAi3DTool.entries.forEach { tool ->
                    val selected = activeTool == tool
                    Surface(
                        onClick = { activeTool = tool },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ElectricBlue.copy(alpha = 0.28f) else NavyCard,
                        border = BorderStroke(1.dp, if (selected) ProGold else NavyBorder),
                        modifier = Modifier.testTag("threed_ai_tool_${tool.id}"),
                    ) {
                        Text(
                            text = tool.label,
                            color = if (selected) ProGold else TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Active Tool Description
            Surface(
                color = NavyCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(activeTool.label, color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(activeTool.promptHint, color = TextSecondary, fontSize = 11.sp)
                }
            }

            // Zero-permission Photo Picker for Image to 3D Model
            if (activeTool == ThreeDAi3DTool.IMAGE_TO_3D_MODEL) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onPickReferenceImage,
                        border = BorderStroke(1.dp, ElectricCyan),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("threed_ai_pick_image_btn"),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = "Pick Reference Photo", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (pickedImageUri != null) "Change Photo" else "Pick Reference Photo",
                            color = ElectricCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = if (pickedImageUri != null) "Photo ready for 3D reconstruction" else "Optional: uses Android Photo Picker",
                        color = if (pickedImageUri != null) StatusEmerald else TextMuted,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Prompt / Dialogue Script Input
            val fieldLabel = when (activeTool) {
                ThreeDAi3DTool.AI_VOICE_GENERATOR,
                ThreeDAi3DTool.AI_LIP_SYNC,
                -> "Spoken Dialogue Script"
                ThreeDAi3DTool.AI_ANIMATION_ASSISTANT -> "Ask AI Animation Director"
                else -> "Describe your 3D ${activeTool.label}"
            }
            OutlinedTextField(
                value = promptDraft,
                onValueChange = onPromptChange,
                label = { Text(fieldLabel, color = TextSecondary, fontSize = 11.sp) },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ProGold,
                    unfocusedBorderColor = NavyBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("threed_ai_prompt_input"),
            )

            // Contextual Quick Presets
            val suggestions = remember(activeTool) {
                when (activeTool) {
                    ThreeDAi3DTool.TEXT_TO_3D_MODEL -> listOf("Gold Space Rocket", "Neon Sports Car", "Royal Crown")
                    ThreeDAi3DTool.IMAGE_TO_3D_MODEL -> listOf("Stylized 3D Toy", "Metallic Prop", "Crystal Trophy")
                    ThreeDAi3DTool.AI_CHARACTER_GENERATOR -> listOf("Cyber Fox Hero", "Human Film Director", "Cartoon Hoodie Star")
                    ThreeDAi3DTool.AI_AUTO_RIGGING -> listOf("Hybrid IK/FK Humanoid Rig", "Expressive Cartoon Rig")
                    ThreeDAi3DTool.AI_MOTION_GENERATOR -> listOf("Energetic Dance Loop", "Hero Walk & Wave", "Rocket Fly")
                    ThreeDAi3DTool.AI_BACKGROUND_GENERATOR -> listOf("Twilight Neon City", "Sunset Mountain Forest", "Village Story")
                    ThreeDAi3DTool.AI_TEXTURE_GENERATOR -> listOf("Brushed Gold Metal", "Cyber Hex Neon", "Marble Stone")
                    ThreeDAi3DTool.AI_LIP_SYNC -> listOf("Welcome to NCC PRO 3D Studio!", "Action! Let's animate in 3D!")
                    ThreeDAi3DTool.AI_VOICE_GENERATOR -> listOf("Welcome to NCC PRO 3D Animation Studio by ARIF SKP!", "Ready for lights, camera, 3D action!")
                    ThreeDAi3DTool.AI_ANIMATION_ASSISTANT -> listOf("Polish studio lighting & camera", "Boost cinematic shadows & bloom")
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                suggestions.forEach { idea ->
                    Surface(
                        onClick = { onPromptChange(idea) },
                        shape = RoundedCornerShape(8.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorder),
                    ) {
                        Text(
                            text = idea,
                            color = TextSecondary,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Execute AI Tool & Open Hub Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onRunAiTool(activeTool, promptDraft, pickedImageUri) },
                    enabled = !isRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("threed_ai_generate_scene_btn"),
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = ProGold,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Generating…", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Run AI Tool", tint = Color.White, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Run ${activeTool.label}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onOpenNccAiHub,
                    border = BorderStroke(1.dp, ProGold),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(0.75f)
                        .testTag("threed_ai_open_hub_btn"),
                ) {
                    Text("AI Hub", color = ProGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Live AI Result Feedback Card
            when (aiState) {
                is ThreeDAiUiState.Success -> {
                    Surface(
                        color = StatusEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("threed_ai_result_success"),
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "AI Success", tint = StatusEmerald, modifier = Modifier.size(16.dp))
                                    Text(aiState.tool.label, color = StatusEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = if (aiState.usedCloudGemini) "Cloud Gemini" else "Studio Engine",
                                    color = ProGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(aiState.headline, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            Text(aiState.details, color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
                is ThreeDAiUiState.Error -> {
                    Surface(
                        color = StatusCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StatusCrimson),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Warning, contentDescription = "AI Error", tint = StatusCrimson, modifier = Modifier.size(16.dp))
                            Text(aiState.message, color = TextPrimary, fontSize = 11.sp)
                        }
                    }
                }
                is ThreeDAiUiState.Running,
                ThreeDAiUiState.Idle,
                -> Unit
            }
        }
    }
}
