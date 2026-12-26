package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.KittPhase
import com.example.ui.theme.BezelHighlight
import com.example.ui.theme.BezelInner
import com.example.ui.theme.BezelMid
import com.example.ui.theme.BezelOuter
import com.example.ui.theme.BezelScrew
import com.example.ui.theme.CockpitVoid
import com.example.ui.theme.KittAmber
import com.example.ui.theme.KittCrimson
import com.example.ui.theme.KittCrimsonBright
import com.example.ui.theme.KittCrimsonHot
import com.example.ui.theme.KittCrimsonOff
import com.example.ui.theme.RecessBlack
import kotlin.math.abs
import kotlin.math.exp

/**
 * Brushed dark-metal cockpit bezel housing with machined screws and recessed crimson cavity.
 */
@Composable
fun BrushedMetalBezel(
    glowIntensity: Float,
    phase: KittPhase,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val accentColor = when (phase) {
        KittPhase.PROCESSING -> KittAmber
        else -> KittCrimson
    }
    val outerShape = RoundedCornerShape(20.dp)
    val innerShape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .clip(outerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        BezelOuter,
                        BezelMid,
                        BezelInner,
                        BezelOuter.copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        BezelHighlight,
                        accentColor.copy(alpha = (0.14f + glowIntensity * 0.42f).coerceIn(0.12f, 0.58f)),
                        BezelHighlight.copy(alpha = 0.5f)
                    )
                ),
                shape = outerShape
            )
    ) {
        // Subtle horizontal brushed-metal micro-grain & corner hex screws
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 3.dp.toPx()
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = Color.White.copy(alpha = if (((y / step).toInt() % 3) == 0) 0.025f else 0.01f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += step
            }
            val inset = 11.dp.toPx()
            val screwRadius = 3.2.dp.toPx()
            drawMachinedScrew(Offset(inset, inset), screwRadius)
            drawMachinedScrew(Offset(size.width - inset, inset), screwRadius)
            drawMachinedScrew(Offset(inset, size.height - inset), screwRadius)
            drawMachinedScrew(Offset(size.width - inset, size.height - inset), screwRadius)
        }

        // Recessed black acrylic display chamber
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .clip(innerShape)
                .background(RecessBlack)
                .border(
                    width = 1.dp,
                    color = accentColor.copy(alpha = (0.08f + glowIntensity * 0.25f).coerceIn(0.08f, 0.35f)),
                    shape = innerShape
                ),
            content = content
        )
    }
}

private fun DrawScope.drawMachinedScrew(center: Offset, radius: Float) {
    drawCircle(color = Color.Black.copy(alpha = 0.7f), radius = radius + 1.2f, center = center)
    drawCircle(color = BezelScrew, radius = radius, center = center)
    drawLine(
        color = Color(0xFF141518),
        start = Offset(center.x - radius * 0.65f, center.y - radius * 0.3f),
        end = Offset(center.x + radius * 0.65f, center.y + radius * 0.3f),
        strokeWidth = 1.4f
    )
}

/**
 * Iconic Knight Rider 3-column symmetric center-mirrored segmented LED Voice Modulator.
 */
@Composable
fun KittVoiceModulatorCanvas(
    barLevels: List<Float>,
    phase: KittPhase,
    modifier: Modifier = Modifier,
    description: String = "KITT voice modulator visualizer"
) {
    val primaryLed = when (phase) {
        KittPhase.PROCESSING -> KittAmber
        else -> KittCrimson
    }
    val brightLed = when (phase) {
        KittPhase.PROCESSING -> Color(0xFFFFC15E)
        else -> KittCrimsonBright
    }
    val hotCore = when (phase) {
        KittPhase.PROCESSING -> Color(0xFFFFE5B4)
        else -> KittCrimsonHot
    }

    Canvas(
        modifier = modifier.semantics { contentDescription = description }
    ) {
        val w = size.width
        val h = size.height
        val padX = w * 0.11f
        val padY = h * 0.08f
        val usableW = (w - padX * 2f).coerceAtLeast(1f)
        val usableH = (h - padY * 2f).coerceAtLeast(1f)

        val columnCount = 3
        val colGap = usableW * 0.075f
        val colWidth = (usableW - colGap * (columnCount - 1)) / columnCount

        // Classic 15-segment odd matrix so exact middle bar sits dead center
        val segmentCount = 15
        val centerIndex = segmentCount / 2 // 7
        val rowGap = (usableH * 0.022f).coerceAtLeast(3.dp.toPx())
        val segHeight = ((usableH - rowGap * (segmentCount - 1)) / segmentCount).coerceAtLeast(3.dp.toPx())
        val radius = CornerRadius(segHeight * 0.28f, segHeight * 0.28f)

        // Subtle ambient chamber phosphor bleed behind active columns
        val avgEnergy = barLevels.average().toFloat().coerceIn(0f, 1f)
        if (avgEnergy > 0.04f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryLed.copy(alpha = (0.20f * avgEnergy).coerceIn(0f, 0.24f)),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = (maxOf(w, h) * 0.62f).coerceAtLeast(1f)
                )
            )
        }

        // Subtle vertical divider rails between the 3 columns
        for (c in 0 until columnCount) {
            val colX = padX + c * (colWidth + colGap)
            val level = barLevels.getOrElse(c) { 0.08f }.coerceIn(0f, 1f)
            val maxLitRadius = (level * (centerIndex + 0.65f))

            for (r in 0 until segmentCount) {
                val dist = abs(r - centerIndex).toFloat()
                val segY = padY + r * (segHeight + rowGap)
                val segTopLeft = Offset(colX, segY)
                val segSize = Size(colWidth, segHeight)

                // Dark unlit LED substrate cell
                drawRoundRect(
                    color = KittCrimsonOff,
                    topLeft = segTopLeft,
                    size = segSize,
                    cornerRadius = radius
                )

                val litAmount = (maxLitRadius - dist + 0.6f).coerceIn(0f, 1f)
                if (litAmount > 0.04f) {
                    val centerNorm = (1f - (dist / (centerIndex + 1f))).coerceIn(0f, 1f)

                    // Outer bloom halo layer 1
                    val bloomPadX = segHeight * 0.9f
                    val bloomPadY = segHeight * 0.65f
                    drawRoundRect(
                        color = primaryLed.copy(alpha = 0.22f * litAmount),
                        topLeft = Offset(colX - bloomPadX, segY - bloomPadY),
                        size = Size(colWidth + bloomPadX * 2f, segHeight + bloomPadY * 2f),
                        cornerRadius = CornerRadius(segHeight * 0.7f, segHeight * 0.7f)
                    )

                    // Mid bloom halo layer 2
                    val midPadX = segHeight * 0.35f
                    val midPadY = segHeight * 0.28f
                    drawRoundRect(
                        color = primaryLed.copy(alpha = 0.42f * litAmount),
                        topLeft = Offset(colX - midPadX, segY - midPadY),
                        size = Size(colWidth + midPadX * 2f, segHeight + midPadY * 2f),
                        cornerRadius = CornerRadius(segHeight * 0.45f, segHeight * 0.45f)
                    )

                    // Main glowing crimson LED segment
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                brightLed.copy(alpha = (0.72f + 0.28f * centerNorm) * litAmount),
                                primaryLed.copy(alpha = litAmount)
                            ),
                            startY = segY,
                            endY = segY + segHeight
                        ),
                        topLeft = segTopLeft,
                        size = segSize,
                        cornerRadius = radius
                    )

                    // Hot incandescent inner filament strip on high-energy segments
                    if (litAmount > 0.45f) {
                        val coreInsetX = colWidth * 0.14f
                        val coreHeight = segHeight * 0.34f
                        val coreY = segY + (segHeight - coreHeight) * 0.5f
                        drawRoundRect(
                            color = hotCore.copy(alpha = (0.35f + 0.55f * centerNorm) * litAmount),
                            topLeft = Offset(colX + coreInsetX, coreY),
                            size = Size(colWidth - coreInsetX * 2f, coreHeight),
                            cornerRadius = CornerRadius(coreHeight * 0.5f, coreHeight * 0.5f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Iconic Knight Rider 8-segment sweeping anamorphic front scanner bar with phosphor trail.
 */
@Composable
fun KittScannerCanvas(
    scannerPosition: Float,
    audioLevel: Float,
    phase: KittPhase,
    modifier: Modifier = Modifier,
    description: String = "KITT front scanner visualizer"
) {
    val primaryLed = when (phase) {
        KittPhase.PROCESSING -> KittAmber
        else -> KittCrimson
    }
    val hotCore = when (phase) {
        KittPhase.PROCESSING -> Color(0xFFFFE5B4)
        else -> KittCrimsonHot
    }

    Canvas(
        modifier = modifier.semantics { contentDescription = description }
    ) {
        val w = size.width
        val h = size.height
        val padX = w * 0.05f
        val padY = h * 0.22f
        val usableW = (w - padX * 2f).coerceAtLeast(1f)
        val segH = (h - padY * 2f).coerceAtLeast(8.dp.toPx())

        val nodeCount = 8
        val gap = (usableW * 0.018f).coerceAtLeast(3.dp.toPx())
        val nodeW = (usableW - gap * (nodeCount - 1)) / nodeCount
        val radius = CornerRadius(segH * 0.22f, segH * 0.22f)

        val headIndex = scannerPosition.coerceIn(0f, 1f) * (nodeCount - 1)
        val intensityBoost = (0.75f + audioLevel * 0.55f).coerceIn(0.7f, 1.25f)

        for (i in 0 until nodeCount) {
            val x = padX + i * (nodeW + gap)
            val dist = abs(i - headIndex)
            val trail = exp(-(dist * dist) / 1.15f).toFloat()
            val alpha = (trail * intensityBoost).coerceIn(0f, 1f)

            // Recessed unlit lens
            drawRoundRect(
                color = KittCrimsonOff,
                topLeft = Offset(x, padY),
                size = Size(nodeW, segH),
                cornerRadius = radius
            )

            if (alpha > 0.05f) {
                // Soft anamorphic glow bloom
                val glowPadX = nodeW * 0.16f
                val glowPadY = segH * 0.45f
                drawRoundRect(
                    color = primaryLed.copy(alpha = 0.28f * alpha),
                    topLeft = Offset(x - glowPadX, padY - glowPadY),
                    size = Size(nodeW + glowPadX * 2f, segH + glowPadY * 2f),
                    cornerRadius = CornerRadius(segH * 0.55f, segH * 0.55f)
                )

                // Main lit acrylic lens
                drawRoundRect(
                    color = primaryLed.copy(alpha = alpha),
                    topLeft = Offset(x, padY),
                    size = Size(nodeW, segH),
                    cornerRadius = radius
                )

                // Bright inner beam line
                if (alpha > 0.35f) {
                    val coreH = segH * 0.38f
                    drawRoundRect(
                        color = hotCore.copy(alpha = (alpha * 0.85f).coerceIn(0f, 1f)),
                        topLeft = Offset(x + nodeW * 0.1f, padY + (segH - coreH) * 0.5f),
                        size = Size(nodeW * 0.8f, coreH),
                        cornerRadius = CornerRadius(coreH * 0.5f, coreH * 0.5f)
                    )
                }
            }
        }
    }
}

/**
 * Full-screen subtle CRT scanline overlay + dark edge vignette.
 */
@Composable
fun CrtAtmosphereOverlay(
    scanlinesEnabled: Boolean,
    ambientGlow: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        // Subtle radial crimson atmospheric warmth from center modulator
        if (ambientGlow > 0.03f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        KittCrimson.copy(alpha = (0.09f * ambientGlow).coerceIn(0f, 0.14f)),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.maxDimension * 0.58f
                )
            )
        }

        // Micro CRT scanlines
        if (scanlinesEnabled) {
            val spacing = 3.5.dp.toPx()
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.28f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.2f
                )
                y += spacing
            }
        }

        // Deep obsidian edge vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    CockpitVoid.copy(alpha = 0.55f),
                    CockpitVoid.copy(alpha = 0.88f)
                ),
                center = Offset(size.width * 0.5f, size.height * 0.46f),
                radius = size.maxDimension * 0.72f
            )
        )
    }
}
