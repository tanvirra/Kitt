package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Login
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.data.KittPhase
import com.example.ui.theme.BezelHighlight
import com.example.ui.theme.BezelInner
import com.example.ui.theme.BezelMid
import com.example.ui.theme.CockpitVoid
import com.example.ui.theme.DividerMetal
import com.example.ui.theme.HudTextMuted
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.KittAmber
import com.example.ui.theme.KittCrimson
import com.example.ui.theme.KittCrimsonDim
import com.example.ui.theme.KittCrimsonHot
import com.example.ui.theme.KittGreen
import kotlinx.coroutines.delay
import kotlin.math.sin

/**
 * Retro-futuristic Knight Industries 2000 Google Sign-In Gate powered by Jetpack Credential Manager.
 */
@Composable
fun KittAuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingSession by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Live idle scanner & breathing voice modulator animation behind login card
    var scanPos by remember { mutableFloatStateOf(0.5f) }
    var scanDir by remember { mutableIntStateOf(1) }
    var pulse by remember { mutableFloatStateOf(0.2f) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isCheckingSession = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingSession = false
            }
        )
    }

    LaunchedEffect(Unit) {
        var t = 0.0
        while (true) {
            delay(33L)
            t += 0.033
            scanPos += 0.026f * scanDir
            if (scanPos >= 1f) {
                scanPos = 1f
                scanDir = -1
            } else if (scanPos <= 0f) {
                scanPos = 0f
                scanDir = 1
            }
            pulse = 0.16f + 0.14f * ((sin(t * 2.4) + 1.0) * 0.5).toFloat()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitVoid)
    ) {
        CrtAtmosphereOverlay(scanlinesEnabled = true, ambientGlow = pulse + 0.25f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Iconic brand badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(KittCrimsonDim.copy(alpha = 0.55f))
                        .border(1.dp, KittCrimson.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(KittGreen)
                    )
                    Text(
                        text = "FOUNDATION AI UPLINK • READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = KittCrimsonHot
                    )
                }

                // Brushed-Metal Mini Modulator Preview Card
                BrushedMetalBezel(
                    glowIntensity = pulse + 0.2f,
                    phase = KittPhase.ONLINE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KittScannerCanvas(
                            scannerPosition = scanPos,
                            audioLevel = pulse,
                            phase = KittPhase.ONLINE,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        )
                        HorizontalDivider(color = DividerMetal.copy(alpha = 0.65f))
                        KittVoiceModulatorCanvas(
                            barLevels = listOf(pulse * 0.72f, (pulse * 1.15f).coerceAtMost(1f), pulse * 0.68f),
                            phase = KittPhase.ONLINE,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }

                // Title & Value Prop
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "K.I.T.T.",
                        style = MaterialTheme.typography.displaySmall,
                        color = HudTextPrimary
                    )
                    Text(
                        text = "KNIGHT INDUSTRIES 2000",
                        style = MaterialTheme.typography.labelMedium,
                        color = KittCrimsonHot
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Talk live with a retro voice-reactive Gemini co-pilot. Sign in with Google to activate your personal pilot profile, rank, and cloud-synced comms log.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HudTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                // 3 Crisp Highlight Pills
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BezelInner.copy(alpha = 0.92f))
                        .border(1.dp, BezelHighlight.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PilotFeatureRow(
                        icon = Icons.Filled.GraphicEq,
                        title = "Real-Time Voice Modulator",
                        subtitle = "Classic 3-column LED matrix & sweeping hood scanner"
                    )
                    PilotFeatureRow(
                        icon = Icons.Filled.Bolt,
                        title = "Built-In Free Gemini AI",
                        subtitle = "Zero API keys needed via secure Firebase AI Logic"
                    )
                    PilotFeatureRow(
                        icon = Icons.Filled.CloudDone,
                        title = "Personal Pilot Memory",
                        subtitle = "Callsign, rank XP, personas & transcript synced privately"
                    )
                }

                AnimatedVisibility(visible = errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = KittAmber,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BezelMid)
                            .border(1.dp, KittAmber.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                // Primary Interactive Google Sign-In Button
                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading && !isCheckingSession,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KittCrimson,
                        contentColor = CockpitVoid,
                        disabledContainerColor = KittCrimsonDim,
                        disabledContentColor = HudTextSecondary
                    )
                ) {
                    if (isLoading || isCheckingSession) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = HudTextPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isCheckingSession) "VERIFYING LINK..." else "AUTHENTICATING...",
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Login,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "SIGN IN WITH GOOGLE",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Text(
                    text = "Uses Google Sign-In for your private profile & cloud history. Gemini AI connects securely via Firebase AI Logic in the background.",
                    style = MaterialTheme.typography.labelSmall,
                    color = HudTextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PilotFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(KittCrimsonDim.copy(alpha = 0.65f))
                .border(1.dp, KittCrimson.copy(alpha = 0.35f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KittCrimsonHot,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = HudTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = HudTextSecondary
            )
        }
    }
}
