package com.example.cartoon

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirlineSeatReclineNormal
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MoodBad
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val ReadyDarkCard = Color(0xFF141822)
private val ReadyDarkSurface = Color(0xFF0E1119)
private val ReadyDarkBorder = Color(0xFF23293A)

/**
 * Ready-Made 1-Tap 2D Cartoon Library (TweenCraft / Chroma Toons style):
 * - People (12): Man, Woman, Boy, Girl, Child, Old Man, Police Officer, Doctor, Businessman, Villager, Shopkeeper, Driver
 * - Animals (5): Horse, Dog, Cat, Cow, Bull
 * - Vehicles (6): Car, Bike, Auto, Bus, Truck, Bullock Cart
 * Renders crisp live 2D vector mini-previews directly on each card.
 */
@Composable
fun CartoonReadyMadeLibrarySection(
    onAddActor: (CartoonReadyMadeActor) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf(CartoonActorCategory.PEOPLE) }
    val actors = remember(selectedCategory) { CartoonReadyMadeActor.byCategory(selectedCategory) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cartoon_ready_made_library"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "1-Tap Characters, Animals & Vehicles",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Tap to Add",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = ProGold,
            )
        }

        // Category Filter Row: People (10) | Animals (4) | Vehicles (4)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cartoon_library_categories_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(CartoonActorCategory.entries, key = { it.id }) { cat ->
                val count = CartoonReadyMadeActor.byCategory(cat).size
                val isSel = selectedCategory == cat
                val icon: ImageVector = when (cat) {
                    CartoonActorCategory.PEOPLE -> Icons.Rounded.Face
                    CartoonActorCategory.ANIMALS -> Icons.Rounded.Pets
                    CartoonActorCategory.VEHICLES -> Icons.Rounded.DirectionsCar
                }
                FilterChip(
                    selected = isSel,
                    onClick = { selectedCategory = cat },
                    leadingIcon = {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    label = {
                        Text(
                            text = "${cat.label} ($count)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ReadyDarkCard,
                        labelColor = TextSecondary,
                        iconColor = TextSecondary,
                        selectedContainerColor = ElectricBlueContainer,
                        selectedLabelColor = ProGold,
                        selectedLeadingIconColor = ProGold,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSel,
                        borderColor = ReadyDarkBorder,
                        selectedBorderColor = ProGold,
                    ),
                    modifier = Modifier.testTag("cartoon_library_cat_${cat.id}"),
                )
            }
        }

        // Horizontal 1-Tap Illustrated Cards
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cartoon_ready_actor_row"),
        ) {
            items(actors, key = { it.id }) { actor ->
                ReadyMadeActorCard(
                    actor = actor,
                    onClick = { onAddActor(actor) },
                )
            }
        }
    }
}

@Composable
private fun ReadyMadeActorCard(
    actor: CartoonReadyMadeActor,
    onClick: () -> Unit,
) {
    val previewSpec = remember(actor) {
        actor.toLayerSpec(
            sceneId = "thumb",
            startMs = 0L,
            durationMs = 8_000L,
            posX = 0.50f,
            posY = if (actor.actorKind == CartoonActorKind.PERSON) 0.56f else 0.54f,
            zOrder = 1,
        ).copy(
            scale = if (actor.actorKind == CartoonActorKind.PERSON) 1.50f else 1.32f,
            animationType = CartoonAnimationType.IDLE_BREATHING,
        )
    }
    val accentColor = Color(actor.primaryColorArgb)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = ReadyDarkCard,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .width(104.dp)
            .testTag("cartoon_ready_actor_${actor.id}"),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ReadyDarkSurface),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { composeCanvas ->
                        CartoonRenderer.drawCartoonLayer(
                            canvas = composeCanvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            spec = previewSpec,
                            globalTimeMs = 400L,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(ElectricBlueBright.copy(alpha = 0.90f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add ${actor.displayName}",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }

            Text(
                text = actor.displayName,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = actor.hindiName,
                fontSize = 10.sp,
                color = ElectricCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Compact dark CapCut-style Quick Action, Seating & Expression strip directly below the 2D Cartoon Stage.
 * Lets users toggle Idle, Walk, Run, Pace/Roam, Sit, Sleep, Talk, Laugh, Cry, Wave + Vehicle Seating + Scale slider in 1 tap.
 */
@Composable
fun CartoonQuickActionBar(
    selectedLayer: CartoonLayerSpec,
    onSelectAction: (CartoonAnimationType) -> Unit,
    onSelectExpression: (CartoonExpression) -> Unit,
    onScaleChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    vehiclesInScene: List<CartoonLayerSpec> = emptyList(),
    onQuickBoardVehicle: (String, CartoonSeatRole) -> Unit = { _, _ -> },
    onBoardActor: (String, String, CartoonSeatRole) -> Unit = { _, _, _ -> },
    onExitVehicle: (String) -> Unit = {},
) {
    val isCharacter = selectedLayer.layerType == CartoonLayerType.CHARACTER
    val isVehicle = selectedLayer.actorKind.isVehicle
    val isAnimal = selectedLayer.actorKind.isAnimal
    val isPerson = selectedLayer.actorKind == CartoonActorKind.PERSON

    val quickActions: List<Pair<CartoonAnimationType, ImageVector>> = when {
        isVehicle -> listOf(
            CartoonAnimationType.IDLE_BREATHING to Icons.Rounded.SelfImprovement,
            CartoonAnimationType.WALK_SLIDE to Icons.Rounded.DirectionsCar,
            CartoonAnimationType.RUN to Icons.AutoMirrored.Rounded.DirectionsRun,
            CartoonAnimationType.PACE_ROAM to Icons.Rounded.Loop,
            CartoonAnimationType.BOUNCE to Icons.Rounded.WavingHand,
        )
        isAnimal -> listOf(
            CartoonAnimationType.IDLE_BREATHING to Icons.Rounded.SelfImprovement,
            CartoonAnimationType.WALK_SLIDE to Icons.AutoMirrored.Rounded.DirectionsWalk,
            CartoonAnimationType.RUN to Icons.AutoMirrored.Rounded.DirectionsRun,
            CartoonAnimationType.PACE_ROAM to Icons.Rounded.Loop,
            CartoonAnimationType.SIT to Icons.Rounded.EventSeat,
            CartoonAnimationType.SLEEP to Icons.Rounded.Bedtime,
        )
        else -> listOf(
            CartoonAnimationType.IDLE_BREATHING to Icons.Rounded.SelfImprovement,
            CartoonAnimationType.WALK_SLIDE to Icons.AutoMirrored.Rounded.DirectionsWalk,
            CartoonAnimationType.RUN to Icons.AutoMirrored.Rounded.DirectionsRun,
            CartoonAnimationType.PACE_ROAM to Icons.Rounded.Loop,
            CartoonAnimationType.SIT to Icons.Rounded.EventSeat,
            CartoonAnimationType.SLEEP to Icons.Rounded.Bedtime,
            CartoonAnimationType.TALK_MOUTH_FLAP to Icons.Rounded.RecordVoiceOver,
            CartoonAnimationType.LAUGH_HAPPY to Icons.Rounded.Mood,
            CartoonAnimationType.CRY_SAD to Icons.Rounded.MoodBad,
            CartoonAnimationType.WAVE_HAND to Icons.Rounded.WavingHand,
        )
    }

    val quickExpressions = listOf(
        CartoonExpression.HAPPY,
        CartoonExpression.LAUGHING,
        CartoonExpression.ANGRY,
        CartoonExpression.SAD,
        CartoonExpression.SURPRISED,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cartoon_quick_action_bar"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (isCharacter) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(quickActions, key = { it.first.id }) { (action, icon) ->
                    val active = selectedLayer.animationType == action
                    val label = if (isVehicle && action == CartoonAnimationType.WALK_SLIDE) {
                        "Drive"
                    } else if (isVehicle && action == CartoonAnimationType.RUN) {
                        "Fast"
                    } else {
                        action.label
                    }
                    Surface(
                        onClick = { onSelectAction(action) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) ElectricBlueContainer else ReadyDarkCard,
                        border = BorderStroke(
                            1.dp,
                            if (active) ProGold else ReadyDarkBorder,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cartoon_quick_action_${action.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (active) ProGold else ElectricCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) ProGold else TextPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (!isVehicle) {
                    items(quickExpressions, key = { it.id }) { expr ->
                        val active = selectedLayer.baseExpression == expr
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) Color(0xFF28192A) else ReadyDarkCard,
                            border = BorderStroke(
                                1.dp,
                                if (active) Color(0xFFFF3B5C) else ReadyDarkBorder,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectExpression(expr) }
                                .testTag("cartoon_quick_expr_${expr.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(text = expr.badge, fontSize = 12.sp)
                                Text(
                                    text = expr.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color(0xFFFF7A90) else TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // 1-Tap Vehicle Driver & Passenger Seating Strip
            if (isVehicle) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cartoon_quick_seat_bar"),
                ) {
                    items(CartoonSeatRole.seatRoles, key = { it.id }) { role ->
                        Surface(
                            onClick = { onQuickBoardVehicle(selectedLayer.layerId, role) },
                            shape = RoundedCornerShape(10.dp),
                            color = ReadyDarkCard,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("cartoon_quick_board_${role.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AirlineSeatReclineNormal,
                                    contentDescription = "Seat ${role.label}",
                                    tint = ProGold,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "+ ${role.label}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ElectricCyan,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            } else if (isPerson && (vehiclesInScene.isNotEmpty() || selectedLayer.attachedVehicleId != null)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cartoon_person_seat_bar"),
                ) {
                    if (selectedLayer.attachedVehicleId != null) {
                        item("exit_seat") {
                            Surface(
                                onClick = { onExitVehicle(selectedLayer.layerId) },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF28192A),
                                border = BorderStroke(1.dp, StatusCrimson),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("cartoon_quick_exit_vehicle"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Exit ${selectedLayer.seatRole.label}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusCrimson,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    } else {
                        val firstVehicle = vehiclesInScene.first()
                        items(CartoonSeatRole.seatRoles, key = { it.id }) { role ->
                            Surface(
                                onClick = { onBoardActor(selectedLayer.layerId, firstVehicle.layerId, role) },
                                shape = RoundedCornerShape(10.dp),
                                color = ReadyDarkCard,
                                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("cartoon_quick_board_person_${role.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AirlineSeatReclineNormal,
                                        contentDescription = "Ride ${firstVehicle.label} as ${role.label}",
                                        tint = ProGold,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "${firstVehicle.label}: ${role.label}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Direct on-stage Scale slider for effortless resizing alongside pinch gestures
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Size ${(selectedLayer.scale * 100).roundToInt()}%",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                modifier = Modifier.width(62.dp),
            )
            Slider(
                value = selectedLayer.scale.coerceIn(0.4f, 2.2f),
                onValueChange = { if (!selectedLayer.isLocked) onScaleChange(it) },
                valueRange = 0.4f..2.2f,
                colors = SliderDefaults.colors(
                    thumbColor = ProGold,
                    activeTrackColor = ElectricCyan,
                    inactiveTrackColor = NavyBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .testTag("cartoon_stage_scale_slider"),
            )
        }
    }
}
