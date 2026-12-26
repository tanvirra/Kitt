package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.TtsVoiceOption
import com.example.data.AiProvider
import com.example.data.ChatMessage
import com.example.data.KittSettings
import com.example.data.MessageRole
import com.example.data.PersonalityMode
import com.example.data.PilotRank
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KittConfigSheet(
    settings: KittSettings,
    pilotEmail: String,
    pilotRank: PilotRank,
    missionCount: Long,
    cloudSynced: Boolean,
    availableVoices: List<TtsVoiceOption>,
    messageCount: Int,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit,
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BezelInner,
        contentColor = HudTextPrimary,
        scrimColor = CockpitVoid.copy(alpha = 0.78f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_config_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = KittCrimson
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("config_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = HudTextSecondary
                    )
                }
            }

            // Authenticated Pilot Profile Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BezelMid)
                    .border(1.dp, if (cloudSynced) KittGreen.copy(alpha = 0.4f) else BezelHighlight, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (cloudSynced) KittGreen else HudTextMuted
                        )
                        Text(
                            text = "${pilotRank.label} · $missionCount MSNS",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (cloudSynced) KittGreen else HudTextSecondary
                        )
                    }
                    if (pilotEmail.isNotBlank()) {
                        Text(
                            text = pilotEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = HudTextSecondary
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BezelHighlight)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = KittCrimsonHot
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "EXIT",
                        style = MaterialTheme.typography.labelSmall,
                        color = HudTextPrimary
                    )
                }
            }

            // Pilot Callsign Input
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "OPERATOR CALLSIGN",
                    style = MaterialTheme.typography.labelLarge,
                    color = HudTextSecondary
                )
                OutlinedTextField(
                    value = settings.callsign,
                    onValueChange = onCallsignChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("callsign_input"),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = HudTextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KittCrimson,
                        unfocusedBorderColor = BezelHighlight,
                        focusedContainerColor = CockpitVoid,
                        unfocusedContainerColor = CockpitVoid,
                        cursorColor = KittCrimson
                    )
                )
            }

            HorizontalDivider(color = DividerMetal)

            // KITT Era / Personality Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PERSONALITY CORE",
                    style = MaterialTheme.typography.labelLarge,
                    color = HudTextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PersonalityMode.entries.forEach { persona ->
                        val selected = settings.personalityMode == persona
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) KittCrimsonDim else BezelMid)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) KittCrimson else BezelHighlight,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onPersonalityChange(persona) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("persona_${persona.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = persona.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) KittCrimsonHot else HudTextSecondary
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = DividerMetal)

            // AI Provider Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.label_provider),
                    style = MaterialTheme.typography.labelLarge,
                    color = HudTextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiProvider.entries.forEach { provider ->
                        val selected = settings.provider == provider
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) KittCrimsonDim else BezelMid)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) KittCrimson else BezelHighlight,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onProviderChange(provider) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("provider_${provider.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = provider.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) KittCrimsonHot else HudTextSecondary
                            )
                        }
                    }
                }
                val providerNote = when (settings.provider) {
                    AiProvider.GEMINI_AI_LOGIC -> stringResource(R.string.note_gemini_zero_key)
                    AiProvider.POLLINATIONS -> stringResource(R.string.note_pollinations_best_effort)
                    AiProvider.OFFLINE_DEMO -> stringResource(R.string.note_demo_offline)
                }
                Text(
                    text = providerNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (settings.provider == AiProvider.POLLINATIONS) KittAmber else HudTextMuted
                )
            }

            HorizontalDivider(color = DividerMetal)

            // System Prompt Editor
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.label_system_prompt),
                        style = MaterialTheme.typography.labelLarge,
                        color = HudTextSecondary
                    )
                    OutlinedButton(
                        onClick = onRestorePrompt,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("restore_prompt_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, BezelHighlight)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = KittCrimsonHot
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_restore_prompt),
                            style = MaterialTheme.typography.labelSmall,
                            color = HudTextPrimary
                        )
                    }
                }
                OutlinedTextField(
                    value = settings.systemPrompt,
                    onValueChange = onSystemPromptChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("system_prompt_input"),
                    minLines = 3,
                    maxLines = 5,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = HudTextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KittCrimson,
                        unfocusedBorderColor = BezelHighlight,
                        focusedContainerColor = CockpitVoid,
                        unfocusedContainerColor = CockpitVoid,
                        cursorColor = KittCrimson
                    )
                )
            }

            HorizontalDivider(color = DividerMetal)

            // Audio Reactivity Sliders
            KittSliderRow(
                label = stringResource(R.string.label_sensitivity),
                readout = String.format(Locale.US, "%.2fx", settings.sensitivity),
                value = settings.sensitivity,
                valueRange = 0.4f..2.5f,
                onValueChange = onSensitivityChange,
                testTag = "sensitivity_slider"
            )
            KittSliderRow(
                label = stringResource(R.string.label_noise_gate),
                readout = "${(settings.noiseGate * 100).toInt()}%",
                value = settings.noiseGate,
                valueRange = 0f..0.45f,
                onValueChange = onNoiseGateChange,
                testTag = "noise_gate_slider"
            )

            HorizontalDivider(color = DividerMetal)

            // TTS Voice Controls
            KittSliderRow(
                label = stringResource(R.string.label_tts_pitch),
                readout = String.format(Locale.US, "%.2f", settings.ttsPitch),
                value = settings.ttsPitch,
                valueRange = 0.5f..1.3f,
                onValueChange = onTtsPitchChange,
                testTag = "tts_pitch_slider"
            )
            KittSliderRow(
                label = stringResource(R.string.label_tts_rate),
                readout = String.format(Locale.US, "%.2fx", settings.ttsRate),
                value = settings.ttsRate,
                valueRange = 0.6f..1.5f,
                onValueChange = onTtsRateChange,
                testTag = "tts_rate_slider"
            )

            if (availableVoices.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.label_tts_voice),
                        style = MaterialTheme.typography.labelLarge,
                        color = HudTextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val defaultSelected = settings.selectedVoiceName.isBlank()
                        VoiceChip(
                            label = "DEFAULT",
                            selected = defaultSelected,
                            onClick = { onVoiceChange("") }
                        )
                        availableVoices.take(6).forEach { voice ->
                            VoiceChip(
                                label = voice.label,
                                selected = settings.selectedVoiceName == voice.name,
                                onClick = { onVoiceChange(voice.name) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = DividerMetal)

            // Retro Cockpit Switches
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COCKPIT SOUND FX",
                    style = MaterialTheme.typography.labelLarge,
                    color = HudTextSecondary
                )
                Switch(
                    checked = settings.soundFxEnabled,
                    onCheckedChange = onSoundFxChange,
                    modifier = Modifier.testTag("sound_fx_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = KittCrimsonHot,
                        checkedTrackColor = KittCrimsonDim,
                        uncheckedThumbColor = HudTextSecondary,
                        uncheckedTrackColor = BezelMid
                    )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_scanlines),
                    style = MaterialTheme.typography.labelLarge,
                    color = HudTextSecondary
                )
                Switch(
                    checked = settings.scanlinesEnabled,
                    onCheckedChange = onScanlinesChange,
                    modifier = Modifier.testTag("scanlines_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = KittCrimsonHot,
                        checkedTrackColor = KittCrimsonDim,
                        uncheckedThumbColor = HudTextSecondary,
                        uncheckedTrackColor = BezelMid
                    )
                )
            }

            // Clear Transcript + Done Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onClearTranscript,
                    enabled = messageCount > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("clear_transcript_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (messageCount > 0) KittCrimson.copy(alpha = 0.55f) else DividerMetal
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (messageCount > 0) KittCrimsonHot else HudTextMuted
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_clear_transcript),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (messageCount > 0) KittCrimsonHot else HudTextMuted
                    )
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("config_done_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KittCrimson,
                        contentColor = CockpitVoid
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_close),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) KittCrimsonDim else BezelMid)
            .border(
                width = 1.dp,
                color = if (selected) KittCrimson else BezelHighlight,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) KittCrimsonHot else HudTextSecondary
        )
    }
}

@Composable
private fun KittSliderRow(
    label: String,
    readout: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = HudTextSecondary
            )
            Text(
                text = readout,
                style = MaterialTheme.typography.bodyMedium,
                color = KittCrimsonHot
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = KittCrimsonHot,
                activeTrackColor = KittCrimson,
                inactiveTrackColor = BezelHighlight
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KittTranscriptSheet(
    messages: List<ChatMessage>,
    onDismiss: () -> Unit,
    onClearTranscript: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BezelInner,
        contentColor = HudTextPrimary,
        scrimColor = CockpitVoid.copy(alpha = 0.78f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_log_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = KittCrimson
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearTranscript,
                            modifier = Modifier.testTag("log_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_clear_transcript),
                                tint = KittCrimsonHot
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("log_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                            tint = HudTextSecondary
                        )
                    }
                }
            }

            HorizontalDivider(color = DividerMetal)

            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.label_log_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HudTextMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val (senderLabel, accent) = when (msg.role) {
                            MessageRole.USER -> "OPERATOR" to HudTextSecondary
                            MessageRole.KITT -> "K.I.T.T." to KittCrimsonHot
                            MessageRole.SYSTEM -> "SYSTEM" to KittAmber
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (msg.role == MessageRole.KITT) {
                                        KittCrimsonDim.copy(alpha = 0.35f)
                                    } else {
                                        BezelMid
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (msg.role == MessageRole.KITT) {
                                        KittCrimson.copy(alpha = 0.35f)
                                    } else {
                                        DividerMetal
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = senderLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                                Text(
                                    text = timeFormatter.format(Date(msg.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HudTextMuted
                                )
                            }
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = HudTextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
