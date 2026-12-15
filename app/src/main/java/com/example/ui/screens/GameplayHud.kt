package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.model.AppLanguage
import com.example.game.model.GameHudState
import com.example.game.model.JinnAiState
import com.example.game.model.Localization
import com.example.ui.theme.AgedPlaster
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.CharcoalMist
import com.example.ui.theme.DeepFearRed
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.LanternGold
import com.example.ui.theme.MoonlightSlate
import com.example.ui.theme.ObsidianVoid
import kotlin.math.hypot

@Composable
fun GameplayHud(
    hud: GameHudState,
    lang: AppLanguage,
    onJoystickMove: (Float, Float) -> Unit,
    onCameraLook: (Float, Float) -> Unit,
    onSprintChange: (Boolean) -> Unit,
    onToggleCrouch: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onInteract: () -> Unit,
    onExitHiding: () -> Unit,
    onToggleInventory: () -> Unit,
    onTogglePause: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Fear & Chase Radial Vignette Overlay
        val fearAlpha = ((hud.fearLevel - 20f) / 80f).coerceIn(0f, 0.72f)
        val chaseBoost = if (hud.jinnState == JinnAiState.CHASING) 0.25f else 0f
        if (fearAlpha + chaseBoost > 0.02f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            DeepFearRed.copy(alpha = (fearAlpha * 0.55f + chaseBoost).coerceAtMost(0.85f))
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.maxDimension * 0.65f
                    )
                )
            }
        }

        // 2. Closet / Under-Bed Hiding Slats Overlay
        if (hud.isHiding) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barW = size.width * 0.14f
                drawRect(ObsidianVoid.copy(alpha = 0.72f), Offset.Zero, androidx.compose.ui.geometry.Size(barW, size.height))
                drawRect(ObsidianVoid.copy(alpha = 0.72f), Offset(size.width - barW, 0f), androidx.compose.ui.geometry.Size(barW, size.height))
            }
        }

        // 3. Right-Half Camera Touch Look Pad (behind buttons)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.55f)
                .align(Alignment.CenterEnd)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onCameraLook(dragAmount.x, dragAmount.y)
                    }
                }
        )

        // 4. Center Crosshair & Interaction Prompt
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(if (hud.interactionPrompt != null) 10.dp else 5.dp)
                    .background(
                        if (hud.interactionPrompt != null) LanternGold else AgedPlaster.copy(alpha = 0.65f),
                        CircleShape
                    )
            )
            AnimatedVisibility(visible = hud.interactionPrompt != null, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, EmberAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    Text(
                        text = hud.interactionPrompt.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LanternGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // 5. Top Safe-Area Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Chapter + Objective + Zone
            Surface(
                color = ObsidianVoid.copy(alpha = 0.68f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MoonlightSlate.copy(alpha = 0.25f)),
                modifier = Modifier.widthIn(max = 330.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = hud.zoneName,
                            style = MaterialTheme.typography.labelLarge,
                            color = LanternGold
                        )
                        if (hud.headphonesConnected) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Filled.Headphones,
                                contentDescription = "Headphones",
                                tint = EmberAmber,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = hud.chapterTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MoonlightSlate
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = hud.objectiveText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AgedPlaster
                    )
                }
            }

            // Center: Auto-save badge
            AnimatedVisibility(visible = hud.autoSaveBadgeVisible) {
                Surface(
                    color = CharcoalMist.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, EmberAmber.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = Localization.ui("autosaved", lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = LanternGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Right: Fear, Battery, Sanity, Inventory & Pause
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MoonlightSlate.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .width(136.dp)
                    ) {
                        StatMiniBar(
                            label = Localization.ui("fear", lang),
                            value = hud.fearLevel / 100f,
                            color = if (hud.fearLevel > 65f) BloodCrimson else EmberAmber
                        )
                        Spacer(Modifier.height(3.dp))
                        StatMiniBar(
                            label = Localization.ui("sprint", lang),
                            value = hud.stamina / 100f,
                            color = MoonlightSlate
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.BatteryChargingFull,
                                contentDescription = "Battery",
                                tint = if (hud.batteryLevel < 20f) BloodCrimson else LanternGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${hud.batteryLevel.toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hud.batteryLevel < 20f) BloodCrimson else AgedPlaster
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "${Localization.ui("health", lang)} ${hud.playerHealth.toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MoonlightSlate
                            )
                        }
                    }
                }

                FilledIconButton(
                    onClick = onToggleInventory,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("inventory_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = CharcoalMist.copy(alpha = 0.85f),
                        contentColor = LanternGold
                    )
                ) {
                    Icon(Icons.Filled.Backpack, contentDescription = Localization.ui("bag", lang))
                }

                FilledIconButton(
                    onClick = onTogglePause,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pause_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = CharcoalMist.copy(alpha = 0.85f),
                        contentColor = AgedPlaster
                    )
                ) {
                    Icon(Icons.Filled.Pause, contentDescription = Localization.ui("pause", lang))
                }
            }
        }

        // 6. Left Bottom: Virtual Movement Joystick (disabled while inside closet/under bed)
        if (!hud.isHiding) {
            VirtualJoystick(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .safeDrawingPadding()
                    .padding(start = 24.dp, bottom = 20.dp)
                    .testTag("virtual_joystick"),
                onMove = onJoystickMove
            )
        } else {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .safeDrawingPadding()
                    .padding(start = 24.dp, bottom = 24.dp),
                color = ObsidianVoid.copy(alpha = 0.82f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BloodCrimson.copy(alpha = 0.6f))
            ) {
                Text(
                    text = Localization.ui("hiding_msg", lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AgedPlaster,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // 7. Right Bottom: Action Cluster (Interact, Sprint, Crouch, Flashlight)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .safeDrawingPadding()
                .padding(end = 20.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (hud.isHiding) {
                    Button(
                        onClick = onExitHiding,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("exit_hiding_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BloodCrimson, contentColor = AgedPlaster)
                    ) {
                        Text(Localization.ui("hide_exit", lang))
                    }
                } else {
                    // Sprint (Hold)
                    Surface(
                        color = CharcoalMist.copy(alpha = 0.82f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MoonlightSlate.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(52.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        onSprintChange(true)
                                        tryAwaitRelease()
                                        onSprintChange(false)
                                    }
                                )
                            }
                            .testTag("sprint_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.DirectionsRun, contentDescription = Localization.ui("sprint", lang), tint = AgedPlaster)
                        }
                    }

                    // Crouch
                    FilledIconButton(
                        onClick = onToggleCrouch,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("crouch_button"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (hud.isCrouching) EmberAmber else CharcoalMist.copy(alpha = 0.82f),
                            contentColor = if (hud.isCrouching) ObsidianVoid else AgedPlaster
                        )
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = Localization.ui("crouch", lang))
                    }
                }

                // Flashlight toggle
                FilledIconButton(
                    onClick = onToggleFlashlight,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("flashlight_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (hud.flashlightOn) LanternGold else CharcoalMist.copy(alpha = 0.82f),
                        contentColor = if (hud.flashlightOn) ObsidianVoid else AgedPlaster
                    )
                ) {
                    Icon(
                        if (hud.flashlightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        contentDescription = Localization.ui("flashlight", lang)
                    )
                }

                // Primary Contextual Interact Button
                FilledIconButton(
                    onClick = onInteract,
                    enabled = hud.interactionPrompt != null || hud.isHiding,
                    modifier = Modifier
                        .size(62.dp)
                        .testTag("interact_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = EmberAmber,
                        contentColor = ObsidianVoid,
                        disabledContainerColor = CharcoalMist.copy(alpha = 0.45f),
                        disabledContentColor = AgedPlaster.copy(alpha = 0.35f)
                    )
                ) {
                    Icon(
                        Icons.Filled.TouchApp,
                        contentDescription = Localization.ui("interact", lang),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        // 8. Bottom Center: Pickup Toast + Algerian Darija Subtitles
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 14.dp)
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            hud.pickupToast?.let { toast ->
                Surface(
                    color = CharcoalMist.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LanternGold.copy(alpha = 0.7f)),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text(toast.title, style = MaterialTheme.typography.labelLarge, color = LanternGold)
                        Text(toast.description, style = MaterialTheme.typography.bodyMedium, color = AgedPlaster)
                    }
                }
            }

            hud.activeSubtitle?.let { sub ->
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MoonlightSlate.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) sub.textAr else "${sub.textAr}\n${sub.textEn}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = AgedPlaster,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatMiniBar(label: String, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = AgedPlaster, modifier = Modifier.width(42.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(6.dp),
            color = color,
            trackColor = CharcoalMist
        )
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    onMove: (Float, Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 92f

    Box(
        modifier = modifier
            .size(132.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val candidate = knobOffset + dragAmount
                    val dist = hypot(candidate.x, candidate.y)
                    knobOffset = if (dist > maxRadiusPx) {
                        Offset(candidate.x / dist * maxRadiusPx, candidate.y / dist * maxRadiusPx)
                    } else candidate
                    onMove(knobOffset.x / maxRadiusPx, knobOffset.y / maxRadiusPx)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = CharcoalMist.copy(alpha = 0.55f),
                radius = size.minDimension * 0.46f,
                center = center
            )
            drawCircle(
                color = MoonlightSlate.copy(alpha = 0.45f),
                radius = size.minDimension * 0.46f,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f)
            )
            drawCircle(
                color = EmberAmber.copy(alpha = 0.88f),
                radius = size.minDimension * 0.19f,
                center = center + knobOffset
            )
        }
    }
}
