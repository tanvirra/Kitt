package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DashboardSwitch
import com.example.data.EngineState
import com.example.data.KittPhase
import com.example.ui.KittUiState
import com.example.ui.theme.BezelHighlight
import com.example.ui.theme.BezelInner
import com.example.ui.theme.BezelMid
import com.example.ui.theme.BezelOuter
import com.example.ui.theme.CockpitVoid
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.KittCreamCore
import com.example.ui.theme.KittCreamDim
import com.example.ui.theme.KittCreamOn
import com.example.ui.theme.KittCreamTextOff
import com.example.ui.theme.KittCrimson
import com.example.ui.theme.KittCrimsonBright
import com.example.ui.theme.KittCrimsonDim
import com.example.ui.theme.KittCrimsonHot
import com.example.ui.theme.KittGreen
import com.example.ui.theme.KittRedSwitchDim
import com.example.ui.theme.KittRedSwitchOn
import com.example.ui.theme.KittRedSwitchTextOff
import com.example.ui.theme.RecessBlack
import kotlin.math.abs
import kotlin.math.exp

/**
 * Classic Knight Rider dashboard console faithfully matching the reference layout:
 * Left Pod (AIR, OIL, P1, P2) | Center Voice Modulator + (AUTO CRUISE, NORMAL CRUISE, PURSUIT) | Right Pod (S1, S2, P3, P4)
 */
@Composable
fun KittClassicConsole(
    uiState: KittUiState,
    onSwitchTap: (DashboardSwitch) -> Unit,
    modifier: Modifier = Modifier
) {
    val lit = uiState.litSwitches
    val frameShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .clip(frameShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(BezelOuter, BezelInner, CockpitVoid)
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        BezelHighlight,
                        if (uiState.engineState != EngineState.OFF) KittCrimson.copy(alpha = 0.45f) else BezelHighlight.copy(alpha = 0.4f),
                        BezelHighlight.copy(alpha = 0.35f)
                    )
                ),
                shape = frameShape
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Switch Pod: AIR, OIL, P1, P2
            Column(
                modifier = Modifier
                    .weight(0.29f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RecessBlack.copy(alpha = 0.9f))
                    .border(1.dp, BezelHighlight.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                listOf(
                    DashboardSwitch.AIR,
                    DashboardSwitch.OIL,
                    DashboardSwitch.P1,
                    DashboardSwitch.P2
                ).forEach { sw ->
                    PillIndicatorSwitch(
                        sw = sw,
                        isLit = sw in lit,
                        onClick = { onSwitchTap(sw) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Center Stack: 3-column Voice Modulator + AUTO CRUISE / NORMAL CRUISE / PURSUIT
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RecessBlack)
                    .border(
                        width = 1.dp,
                        color = if (uiState.engineState != EngineState.OFF) {
                            KittCrimson.copy(alpha = (0.18f + uiState.audioLevel * 0.45f).coerceIn(0.18f, 0.65f))
                        } else {
                            BezelHighlight.copy(alpha = 0.35f)
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Iconic 3-column red LED voice modulator
                KittVoiceModulatorCanvas(
                    barLevels = uiState.barLevels,
                    phase = uiState.phase,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("voice_modulator_canvas")
                )

                // Cruise / Drive Mode Switches stacked vertically beneath voicebox
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CruiseRectSwitch(
                        sw = DashboardSwitch.AUTO_CRUISE,
                        isLit = DashboardSwitch.AUTO_CRUISE in lit,
                        activeBg = KittRedSwitchOn,
                        dimBg = KittRedSwitchDim,
                        textOff = KittRedSwitchTextOff,
                        onClick = { onSwitchTap(DashboardSwitch.AUTO_CRUISE) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    CruiseRectSwitch(
                        sw = DashboardSwitch.NORMAL_CRUISE,
                        isLit = DashboardSwitch.NORMAL_CRUISE in lit,
                        activeBg = KittCreamOn,
                        dimBg = KittCreamDim,
                        textOff = KittCreamTextOff,
                        onClick = { onSwitchTap(DashboardSwitch.NORMAL_CRUISE) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    CruiseRectSwitch(
                        sw = DashboardSwitch.PURSUIT,
                        isLit = DashboardSwitch.PURSUIT in lit,
                        activeBg = KittCrimsonBright,
                        dimBg = KittRedSwitchDim,
                        textOff = KittRedSwitchTextOff,
                        onClick = { onSwitchTap(DashboardSwitch.PURSUIT) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Right Switch Pod: S1, S2, P3, P4
            Column(
                modifier = Modifier
                    .weight(0.29f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RecessBlack.copy(alpha = 0.9f))
                    .border(1.dp, BezelHighlight.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                listOf(
                    DashboardSwitch.S1,
                    DashboardSwitch.S2,
                    DashboardSwitch.P3,
                    DashboardSwitch.P4
                ).forEach { sw ->
                    PillIndicatorSwitch(
                        sw = sw,
                        isLit = sw in lit,
                        onClick = { onSwitchTap(sw) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun PillIndicatorSwitch(
    sw: DashboardSwitch,
    isLit: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetBg = when {
        isLit && sw.isCreamTone -> KittCreamOn
        isLit && !sw.isCreamTone -> KittRedSwitchOn
        sw.isCreamTone -> KittCreamDim
        else -> KittRedSwitchDim
    }
    val targetText = when {
        isLit -> RecessBlack
        sw.isCreamTone -> KittCreamTextOff
        else -> KittRedSwitchTextOff
    }
    val glowColor = if (sw.isCreamTone) KittCreamCore else KittCrimsonBright

    val bg by animateColorAsState(targetBg, label = "pill_bg_${sw.name}")
    val textColor by animateColorAsState(targetText, label = "pill_txt_${sw.name}")

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag("switch_${sw.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .then(
                    if (isLit) {
                        Modifier.shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(50),
                            ambientColor = glowColor,
                            spotColor = glowColor
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(50))
                .background(
                    if (isLit) {
                        Brush.verticalGradient(
                            colors = listOf(glowColor, bg, bg)
                        )
                    } else {
                        Brush.verticalGradient(listOf(bg, bg.copy(alpha = 0.85f)))
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (isLit) glowColor else Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(50)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = sw.label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 11.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CruiseRectSwitch(
    sw: DashboardSwitch,
    isLit: Boolean,
    activeBg: Color,
    dimBg: Color,
    textOff: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(if (isLit) activeBg else dimBg, label = "cruise_bg_${sw.name}")
    val textColor by animateColorAsState(
        if (isLit) RecessBlack else textOff,
        label = "cruise_txt_${sw.name}"
    )
    val shape = RoundedCornerShape(6.dp)

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag("switch_${sw.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .then(
                    if (isLit) {
                        Modifier.shadow(
                            elevation = 10.dp,
                            shape = shape,
                            ambientColor = activeBg,
                            spotColor = activeBg
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(shape)
                .background(
                    if (isLit) {
                        Brush.verticalGradient(listOf(activeBg.copy(alpha = 1f), bg))
                    } else {
                        Brush.verticalGradient(listOf(bg, RecessBlack.copy(alpha = 0.9f)))
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (isLit) activeBg else Color.White.copy(alpha = 0.08f),
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = sw.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 11.sp,
                    letterSpacing = 1.0.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

/**
 * Iconic Knight Rider front car nose with live animated crimson scanner aligned directly
 * inside the car's bumper slot!
 */
@Composable
fun KittCarFrontScannerBanner(
    scannerPosition: Float,
    audioLevel: Float,
    engineState: EngineState,
    phase: KittPhase,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(864f / 510f)
            .clip(RoundedCornerShape(14.dp))
            .background(CockpitVoid),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.kitt_car_front),
            contentDescription = "Knight Rider KITT front hood and scanner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Seamless dark vignette fade into obsidian background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to CockpitVoid.copy(alpha = 0.72f),
                        0.20f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1.0f to CockpitVoid
                    )
                )
        )

        // Live animated sweeping scanner aligned precisely inside KITT's bumper slot
        if (engineState != EngineState.OFF) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val slotLeft = size.width * 0.352f
                val slotRight = size.width * 0.650f
                val slotWidth = slotRight - slotLeft
                val slotHeight = (size.height * 0.044f).coerceAtLeast(4.dp.toPx())
                val slotTop = size.height * 0.556f - slotHeight * 0.5f

                val nodes = 8
                val gap = (slotWidth * 0.014f).coerceAtLeast(1.dp.toPx())
                val nodeW = (slotWidth - gap * (nodes - 1)) / nodes
                val headIndex = scannerPosition.coerceIn(0f, 1f) * (nodes - 1)
                val boost = (0.85f + audioLevel * 0.55f).coerceIn(0.8f, 1.35f)
                val ledColor = if (phase == KittPhase.PROCESSING) Color(0xFFFF6A24) else KittCrimson

                for (i in 0 until nodes) {
                    val x = slotLeft + i * (nodeW + gap)
                    val dist = abs(i - headIndex)
                    val trail = exp(-(dist * dist) / 1.15f).toFloat()
                    val alpha = (trail * boost).coerceIn(0f, 1f)
                    if (alpha > 0.08f) {
                        // Wide anamorphic hood reflection glow
                        drawRoundRect(
                            color = ledColor.copy(alpha = 0.34f * alpha),
                            topLeft = Offset(x - nodeW * 0.8f, slotTop - slotHeight * 1.4f),
                            size = Size(nodeW * 2.6f, slotHeight * 3.8f),
                            cornerRadius = CornerRadius(slotHeight * 1.8f, slotHeight * 1.8f)
                        )
                        // Sharp crimson scanner segment
                        drawRoundRect(
                            color = ledColor.copy(alpha = alpha),
                            topLeft = Offset(x, slotTop),
                            size = Size(nodeW, slotHeight),
                            cornerRadius = CornerRadius(slotHeight * 0.35f, slotHeight * 0.35f)
                        )
                        // Hot incandescent core
                        if (alpha > 0.4f) {
                            drawRoundRect(
                                color = KittCrimsonHot.copy(alpha = alpha * 0.9f),
                                topLeft = Offset(x + nodeW * 0.1f, slotTop + slotHeight * 0.25f),
                                size = Size(nodeW * 0.8f, slotHeight * 0.5f),
                                cornerRadius = CornerRadius(slotHeight * 0.25f, slotHeight * 0.25f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tactile illuminated ENGINE START / IGNITION actuator button with pulsing standby ring.
 */
@Composable
fun KittIgnitionButton(
    engineState: EngineState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ignition_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ignition_alpha"
    )

    val isRunning = engineState == EngineState.RUNNING
    val isStarting = engineState == EngineState.STARTING

    val ringColor = when (engineState) {
        EngineState.OFF -> KittCrimson.copy(alpha = pulseAlpha)
        EngineState.STARTING -> KittCreamOn
        EngineState.RUNNING -> KittGreen
    }
    val label = when (engineState) {
        EngineState.OFF -> "ENGINE START"
        EngineState.STARTING -> "IGNITING..."
        EngineState.RUNNING -> "ENGINE ON · STOP"
    }
    val bgColor = when (engineState) {
        EngineState.OFF -> KittCrimsonDim.copy(alpha = 0.72f)
        EngineState.STARTING -> KittCreamDim
        EngineState.RUNNING -> BezelMid
    }

    Box(
        modifier = modifier
            .height(54.dp)
            .shadow(
                elevation = if (engineState == EngineState.OFF) 14.dp else 8.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = ringColor,
                spotColor = ringColor
            )
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(width = 1.8.dp, color = ringColor, shape = RoundedCornerShape(14.dp))
            .clickable(enabled = !isStarting, onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag("ignition_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ringColor.copy(alpha = 0.22f))
                    .border(1.2.dp, ringColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PowerSettingsNew,
                    contentDescription = "Engine Ignition",
                    tint = if (isRunning) KittGreen else if (isStarting) KittCreamCore else KittCrimsonHot,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                color = if (isStarting) KittCreamCore else HudTextPrimary
            )
        }
    }
}
