package com.example.data

import android.content.Context

class KittSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): KittSettings {
        val providerName = prefs.getString(KEY_PROVIDER, AiProvider.GEMINI_AI_LOGIC.name)
        val provider = AiProvider.entries.firstOrNull { it.name == providerName }
            ?: AiProvider.GEMINI_AI_LOGIC

        val modeName = prefs.getString(KEY_MODE, VisualizerMode.DUAL.name)
        val mode = VisualizerMode.entries.firstOrNull { it.name == modeName }
            ?: VisualizerMode.DUAL

        val personaName = prefs.getString(KEY_PERSONA, PersonalityMode.CLASSIC_80S.name)
        val persona = PersonalityMode.entries.firstOrNull { it.name == personaName }
            ?: PersonalityMode.CLASSIC_80S

        return KittSettings(
            provider = provider,
            visualizerMode = mode,
            personalityMode = persona,
            callsign = prefs.getString(KEY_CALLSIGN, "Driver")?.ifBlank { "Driver" } ?: "Driver",
            customPromptOverride = prefs.getString(KEY_CUSTOM_PROMPT, "").orEmpty(),
            sensitivity = prefs.getFloat(KEY_SENSITIVITY, 1.25f).coerceIn(0.4f, 2.5f),
            noiseGate = prefs.getFloat(KEY_NOISE_GATE, 0.08f).coerceIn(0.0f, 0.45f),
            ttsPitch = prefs.getFloat(KEY_TTS_PITCH, 0.78f).coerceIn(0.5f, 1.3f),
            ttsRate = prefs.getFloat(KEY_TTS_RATE, 0.98f).coerceIn(0.6f, 1.5f),
            selectedVoiceName = prefs.getString(KEY_VOICE_NAME, "").orEmpty(),
            isMuted = prefs.getBoolean(KEY_MUTED, false),
            isHandsFree = prefs.getBoolean(KEY_HANDS_FREE, false),
            scanlinesEnabled = prefs.getBoolean(KEY_SCANLINES, true),
            soundFxEnabled = prefs.getBoolean(KEY_SOUND_FX, true)
        )
    }

    fun save(settings: KittSettings) {
        prefs.edit()
            .putString(KEY_PROVIDER, settings.provider.name)
            .putString(KEY_MODE, settings.visualizerMode.name)
            .putString(KEY_PERSONA, settings.personalityMode.name)
            .putString(KEY_CALLSIGN, settings.callsign)
            .putString(KEY_CUSTOM_PROMPT, settings.customPromptOverride)
            .putFloat(KEY_SENSITIVITY, settings.sensitivity)
            .putFloat(KEY_NOISE_GATE, settings.noiseGate)
            .putFloat(KEY_TTS_PITCH, settings.ttsPitch)
            .putFloat(KEY_TTS_RATE, settings.ttsRate)
            .putString(KEY_VOICE_NAME, settings.selectedVoiceName)
            .putBoolean(KEY_MUTED, settings.isMuted)
            .putBoolean(KEY_HANDS_FREE, settings.isHandsFree)
            .putBoolean(KEY_SCANLINES, settings.scanlinesEnabled)
            .putBoolean(KEY_SOUND_FX, settings.soundFxEnabled)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "kitt_voicebox_prefs"
        const val KEY_PROVIDER = "provider"
        const val KEY_MODE = "visualizer_mode"
        const val KEY_PERSONA = "personality_mode"
        const val KEY_CALLSIGN = "callsign"
        const val KEY_CUSTOM_PROMPT = "custom_prompt"
        const val KEY_SENSITIVITY = "sensitivity"
        const val KEY_NOISE_GATE = "noise_gate"
        const val KEY_TTS_PITCH = "tts_pitch"
        const val KEY_TTS_RATE = "tts_rate"
        const val KEY_VOICE_NAME = "voice_name"
        const val KEY_MUTED = "muted"
        const val KEY_HANDS_FREE = "hands_free"
        const val KEY_SCANLINES = "scanlines"
        const val KEY_SOUND_FX = "sound_fx"
    }
}
