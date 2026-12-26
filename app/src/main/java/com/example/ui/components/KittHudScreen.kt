package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiProvider
import com.example.data.DashboardSwitch
import com.example.data.EngineState
import com.example.data.KittPhase
import com.example.data.PersonalityMode
import com.example.ui.KittUiState
import com.example.ui.theme.BezelHighlight
import com.example.ui.theme.BezelInner
import com.example.ui.theme.BezelMid
import com.example.ui.theme.CockpitVoid
import com.example.ui.theme.DividerMetal
import com.example.ui.theme.HudTextMuted
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.KittAmber
import com.example.ui.theme.KittAmberDim
import com.example.ui.theme.KittCrimson
import com.example.ui.theme.KittCrimsonBright
import com.example.ui.theme.KittCrimsonDim
import com.example.ui.theme.KittCrimsonHot
import com.example.ui.theme.KittGreen

@Composable
fun KittHudScreen(
    uiState: KittUiState,
    onIgnitionClick: () -> Unit,
    onSwitchTap: (DashboardSwitch) -> Unit,
    onTalkClick: () -> Unit,
    onHandsFreeToggle: () -> Unit,
    onMuteToggle: () -> Unit,
    onOpenConfig: () -> Unit,
    onOpenLog: () -> Unit,
    onSignOut: () -> Unit,
    onCommandDraftChange: (String) -> Unit,
    onSendCommand: () -> Unit,
    onDismissConfig: () -> Unit,
    onDismissLog: () -> Unit,
    onCallsignChange: (String) -> Unit,
    onPersonalityChange: (PersonalityMode) -> Unit,
    onProviderChange: (AiProvider) -> Unit,
    onSystemPromptChange: (String) -> Unit,
    onRestorePrompt: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onNoiseGateChange: (Float) -> Unit,
    onTtsPitchChange: (Float) -> Unit,
    onTtsRateChange: (Float) -> Unit,
    onVoiceChange: (String) -> Unit,
    onScanlinesChange: (Boolean) -> Unit,
    onSoundFxChange: (Boolean) -> Unit,
    onClearTranscript: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitVoid)
    ) {
        CrtAtmosphereOverlay(
            scanlinesEnabled = uiState.settings.scanlinesEnabled,
            ambientGlow = if (uiState.engineState == EngineState.OFF) 0.04f else uiState.audioLevel
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            val isWide = maxWidth >= 680.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KittTopBar(
                    uiState = uiState,
                    onOpenLog = onOpenLog,
                    onOpenConfig = onOpenConfig
                )

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KittClassicConsole(
                            uiState = uiState,
                            onSwitchTap = onSwitchTap,
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                        )
                        Column(
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KittCarFrontScannerBanner(
                                scannerPosition = uiState.scannerPosition,
                                audioLevel = uiState.audioLevel,
                                engineState = uiState.engineState,
                                phase = uiState.phase,
                                modifier = Modifier.fillMaxWidth()
                            )
                            KittIgnitionButton(
                                engineState = uiState.engineState,
                                onClick = onIgnitionClick,
                                modifier = Modifier.fillMaxWidth()
                            )
                            TelemetryCaptionPanel(
                                uiState = uiState,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ActuatorControlDeck(
                                uiState = uiState,
                                onTalkClick = onTalkClick,
                                onHandsFreeToggle = onHandsFreeToggle,
                                onMuteToggle = onMuteToggle,
                                onCommandDraftChange = onCommandDraftChange,
                                onSendCommand = onSendCommand
                            )
                        }
                    }
                } else {
                    // Portrait layout mirroring the exact Knight Rider reference photo:
                    // Top: 3-column switch console with central voicebox & cruise switches
                    // Mid: Front KITT car silhouette with live red bumper scanner
                    // Bottom: Engine Start ignition + Caption + Talk/Auto/Mute + Command input
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KittClassicConsole(
                            uiState = uiState,
                            onSwitchTap = onSwitchTap,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp)
                                .height(340.dp)
                        )

                        KittCarFrontScannerBanner(
                            scannerPosition = uiState.scannerPosition,
                            audioLevel = uiState.audioLevel,
                            engineState = uiState.engineState,
                            phase = uiState.phase,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 420.dp)
                        )

                        KittIgnitionButton(
                            engineState = uiState.engineState,
                            onClick = onIgnitionClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp)
                        )

                        TelemetryCaptionPanel(
                            uiState = uiState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp)
                        )
                    }

                    ActuatorControlDeck(
                        uiState = uiState,
                        onTalkClick = onTalkClick,
                        onHandsFreeToggle = onHandsFreeToggle,
                        onMuteToggle = onMuteToggle,
                        onCommandDraftChange = onCommandDraftChange,
                        onSendCommand = onSendCommand,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }

    if (uiState.showConfigSheet) {
        KittConfigSheet(
            settings = uiState.settings,
            pilotEmail = uiState.pilotEmail,
            pilotRank = uiState.pilotRank,
            missionCount = uiState.missionCount,
            cloudSynced = uiState.cloudSynced,
            availableVoices = uiState.availableVoices,
            messageCount = uiState.messages.size,
            onDismiss = onDismissConfig,
            onSignOut = onSignOut,
            onCallsignChange = onCallsignChange,
            onPersonalityChange = onPersonalityChange,
            onProviderChange = onProviderChange,
            onSystemPromptChange = onSystemPromptChange,
            onRestorePrompt = onRestorePrompt,
            onSensitivityChange = onSensitivityChange,
            onNoiseGateChange = onNoiseGateChange,
            onTtsPitchChange = onTtsPitchChange,
            onTtsRateChange = onTtsRateChange,
            onVoiceChange = onVoiceChange,
            onScanlinesChange = onScanlinesChange,
            onSoundFxChange = onSoundFxChange,
            onClearTranscript = onClearTranscript
        )
    }

    if (uiState.showLogSheet) {
        KittTranscriptSheet(
            messages = uiState.messages,
            onDismiss = onDismissLog,
            onClearTranscript = onClearTranscript
        )
    }
}

@Composable
private fun KittTopBar(
    uiState: KittUiState,
    onOpenLog: () -> Unit,
    onOpenConfig: () -> Unit
) {
    val statusColor by animateColorAsState(
        targetValue = when {
            uiState.engineState == EngineState.OFF -> HudTextMuted
            uiState.engineState == EngineState.STARTING -> KittAmber
            uiState.phase == KittPhase.ONLINE -> KittGreen
            uiState.phase == KittPhase.LISTENING -> KittCrimsonBright
            uiState.phase == KittPhase.PROCESSING -> KittAmber
            uiState.phase == KittPhase.TRANSMITTING -> KittCrimson
            else -> KittAmber
        },
        label = "status_color"
    )
    val statusText = when {
        uiState.engineState == EngineState.OFF -> "STANDBY"
        uiState.engineState == EngineState.STARTING -> "BOOTING"
        uiState.phase == KittPhase.LISTENING -> stringResource(R.string.status_listening)
        uiState.phase == KittPhase.PROCESSING -> stringResource(R.string.status_processing)
        uiState.phase == KittPhase.TRANSMITTING -> stringResource(R.string.status_transmitting)
        uiState.phase == KittPhase.ERROR -> stringResource(R.string.status_error)
        uiState.settings.isMuted -> stringResource(R.string.status_muted)
        else -> stringResource(R.string.status_online)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.hud_brand_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = HudTextPrimary
                )
                // Live Gemini link status badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (uiState.geminiLinkOk) KittGreen.copy(alpha = 0.14f) else KittCrimsonDim.copy(alpha = 0.65f))
                        .border(
                            1.dp,
                            if (uiState.geminiLinkOk) KittGreen.copy(alpha = 0.55f) else KittCrimson.copy(alpha = 0.45f),
                            RoundedCornerShape(5.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (uiState.geminiLinkOk) KittGreen else KittCrimsonHot)
                    )
                    Text(
                        text = uiState.settings.provider.shortBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.geminiLinkOk) KittGreen else KittCrimsonHot
                    )
                }
                if (uiState.cloudSynced) {
                    Icon(
                        imageVector = Icons.Outlined.CloudDone,
                        contentDescription = "Cloud synced",
                        modifier = Modifier.size(14.dp),
                        tint = KittGreen
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Text(
                    text = "$statusText · ${uiState.settings.callsign.uppercase()} [${uiState.pilotRank.label}]",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenLog,
                modifier = Modifier.testTag("log_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = stringResource(R.string.cd_log_button),
                    tint = HudTextSecondary
                )
            }
            IconButton(
                onClick = onOpenConfig,
                modifier = Modifier.testTag("config_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = stringResource(R.string.cd_config_button),
                    tint = KittCrimsonHot
                )
            }
        }
    }
}

@Composable
private fun TelemetryCaptionPanel(
    uiState: KittUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BezelInner.copy(alpha = 0.92f))
            .border(
                width = 1.dp,
                color = if (uiState.phase == KittPhase.ERROR) KittAmber.copy(alpha = 0.55f) else DividerMetal,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    uiState.phase == KittPhase.ERROR -> "TELEMETRY FAULT"
                    uiState.isUserCaption -> uiState.settings.callsign.uppercase()
                    else -> "K.I.T.T. · ${uiState.activeDriveMode.label}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    uiState.phase == KittPhase.ERROR -> KittAmber
                    uiState.isUserCaption -> HudTextSecondary
                    else -> KittCrimsonHot
                }
            )
            Text(
                text = "${uiState.dbReadout} dB · ${uiState.missionCount} MSNS",
                style = MaterialTheme.typography.labelSmall,
                color = if (uiState.audioLevel > 0.35f) KittCrimsonHot else HudTextMuted
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = uiState.liveCaption,
            style = MaterialTheme.typography.bodyMedium,
            color = if (uiState.phase == KittPhase.ERROR) KittAmber else HudTextPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start
        )

        AnimatedVisibility(
            visible = uiState.statusBanner != null && uiState.statusBanner != uiState.liveCaption,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Text(
                text = uiState.statusBanner.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = KittAmber,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun ActuatorControlDeck(
    uiState: KittUiState,
    onTalkClick: () -> Unit,
    onHandsFreeToggle: () -> Unit,
    onMuteToggle: () -> Unit,
    onCommandDraftChange: (String) -> Unit,
    onSendCommand: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val autoActive = uiState.settings.isHandsFree
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (autoActive) KittAmberDim else BezelMid)
                    .border(
                        width = 1.dp,
                        color = if (autoActive) KittAmber else BezelHighlight,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable(onClick = onHandsFreeToggle)
                    .testTag("hands_free_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (autoActive) KittAmber else HudTextSecondary
                    )
                    Text(
                        text = stringResource(R.string.action_hands_free),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (autoActive) KittAmber else HudTextSecondary
                    )
                }
            }

            val isListening = uiState.isListening
            Box(
                modifier = Modifier
                    .weight(1.45f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isListening) KittCrimson else KittCrimsonDim)
                    .border(
                        width = 1.5.dp,
                        color = if (isListening) KittCrimsonHot else KittCrimson,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(onClick = onTalkClick)
                    .testTag("push_to_talk_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = stringResource(R.string.cd_mic_button),
                        modifier = Modifier.size(20.dp),
                        tint = if (isListening) CockpitVoid else KittCrimsonHot
                    )
                    Text(
                        text = stringResource(
                            if (isListening) R.string.action_stop_listening else R.string.action_push_to_talk
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isListening) CockpitVoid else HudTextPrimary
                    )
                }
            }

            val muted = uiState.settings.isMuted
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (muted) BezelInner else BezelMid)
                    .border(
                        width = 1.dp,
                        color = if (muted) KittCrimson.copy(alpha = 0.6f) else BezelHighlight,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable(onClick = onMuteToggle)
                    .testTag("mute_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (muted) {
                            Icons.AutoMirrored.Outlined.VolumeOff
                        } else {
                            Icons.AutoMirrored.Outlined.VolumeUp
                        },
                        contentDescription = stringResource(R.string.cd_mute_button),
                        modifier = Modifier.size(16.dp),
                        tint = if (muted) KittCrimsonHot else HudTextSecondary
                    )
                    Text(
                        text = stringResource(if (muted) R.string.action_mute else R.string.action_unmute),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (muted) KittCrimsonHot else HudTextSecondary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.commandDraft,
                onValueChange = onCommandDraftChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag("command_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.hint_command_input),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HudTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = HudTextPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendCommand() }),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KittCrimson,
                    unfocusedBorderColor = DividerMetal,
                    focusedContainerColor = BezelInner,
                    unfocusedContainerColor = BezelInner,
                    cursorColor = KittCrimson
                )
            )
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (uiState.commandDraft.isNotBlank()) KittCrimson else BezelMid)
                    .border(
                        width = 1.dp,
                        color = if (uiState.commandDraft.isNotBlank()) KittCrimsonHot else BezelHighlight,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable(enabled = uiState.commandDraft.isNotBlank(), onClick = onSendCommand)
                    .testTag("send_command_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.cd_send_command),
                    tint = if (uiState.commandDraft.isNotBlank()) CockpitVoid else HudTextMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
