package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.KittSoundFx
import com.example.audio.KittVoiceEngine
import com.example.audio.TtsVoiceOption
import com.example.data.AiProvider
import com.example.data.ChatMessage
import com.example.data.DashboardSwitch
import com.example.data.DriveMode
import com.example.data.EngineState
import com.example.data.IGNITION_BOOT_SEQUENCE
import com.example.data.KittAiRepository
import com.example.data.KittCloudRepository
import com.example.data.KittPhase
import com.example.data.KittSettings
import com.example.data.KittSettingsStore
import com.example.data.MessageRole
import com.example.data.MissionDirective
import com.example.data.PersonalityMode
import com.example.data.PilotRank
import com.example.data.VisualizerMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

private const val TAG = "KittViewModel"

data class KittUiState(
    val userId: String = "",
    val pilotEmail: String = "",
    val pilotRank: PilotRank = PilotRank.ROOKIE,
    val missionCount: Long = 0L,
    val cloudSynced: Boolean = false,
    val geminiLinkOk: Boolean = false,
    val engineState: EngineState = EngineState.OFF,
    val activeDriveMode: DriveMode = DriveMode.NORMAL_CRUISE,
    val litSwitches: Set<DashboardSwitch> = emptySet(),
    val phase: KittPhase = KittPhase.ONLINE,
    val settings: KittSettings = KittSettings(),
    val messages: List<ChatMessage> = emptyList(),
    val liveCaption: String = "SYSTEMS STANDBY. Press ENGINE START to ignite K.I.T.T.",
    val isUserCaption: Boolean = false,
    val statusBanner: String? = null,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val hasMicPermission: Boolean = false,
    val isSpeechAvailable: Boolean = true,
    val audioLevel: Float = 0f,
    val dbReadout: Int = -60,
    val barLevels: List<Float> = listOf(0.02f, 0.02f, 0.02f),
    val scannerPosition: Float = 0.5f,
    val scannerDirection: Int = 1,
    val commandDraft: String = "",
    val availableVoices: List<TtsVoiceOption> = emptyList(),
    val showConfigSheet: Boolean = false,
    val showLogSheet: Boolean = false
)

class KittViewModel(
    appContext: Context,
    private val userId: String,
    private val userDisplayName: String?,
    private val userEmail: String?,
    private val cloudRepository: KittCloudRepository
) : ViewModel() {

    private val settingsStore = KittSettingsStore(appContext)
    private val aiRepository = KittAiRepository()
    private val soundFx = KittSoundFx()

    private val _uiState = MutableStateFlow(
        KittUiState(
            userId = userId,
            pilotEmail = userEmail.orEmpty(),
            settings = settingsStore.load().let { local ->
                if (local.callsign == "Driver" && !userDisplayName.isNullOrBlank()) {
                    local.copy(callsign = KittCloudRepository.sanitizeCallsign(userDisplayName))
                } else {
                    local
                }
            }
        )
    )
    val uiState: StateFlow<KittUiState> = _uiState.asStateFlow()

    private var nextMessageId = 1L
    private var generationJob: Job? = null
    private var ignitionJob: Job? = null
    private var statusClearJob: Job? = null
    private var cloudSyncJobs = mutableListOf<Job>()

    private val voiceEngine = KittVoiceEngine(
        context = appContext,
        onPartialTranscript = { partial ->
            _uiState.update {
                it.copy(
                    liveCaption = partial,
                    isUserCaption = true
                )
            }
        },
        onFinalTranscript = { finalText ->
            submitPrompt(finalText)
        },
        onListeningEnded = { hadResult, errorMsg ->
            _uiState.update { current ->
                val nextPhase = when {
                    hadResult -> KittPhase.PROCESSING
                    errorMsg != null -> KittPhase.ERROR
                    current.isSpeaking -> KittPhase.TRANSMITTING
                    else -> KittPhase.ONLINE
                }
                current.copy(
                    isListening = false,
                    phase = nextPhase,
                    statusBanner = errorMsg ?: current.statusBanner
                )
            }
            if (errorMsg != null) {
                scheduleBannerClear(5500L)
            } else if (!hadResult && _uiState.value.settings.isHandsFree && _uiState.value.hasMicPermission) {
                viewModelScope.launch {
                    delay(500L)
                    if (_uiState.value.settings.isHandsFree &&
                        _uiState.value.phase == KittPhase.ONLINE &&
                        !_uiState.value.isSpeaking
                    ) {
                        startListeningInternal()
                    }
                }
            }
        },
        onSpeechStarted = {
            _uiState.update {
                it.copy(
                    isSpeaking = true,
                    phase = KittPhase.TRANSMITTING
                )
            }
        },
        onSpeechFinished = {
            soundFx.playTransmissionDone()
            _uiState.update {
                it.copy(
                    isSpeaking = false,
                    phase = if (it.isListening) KittPhase.LISTENING else KittPhase.ONLINE
                )
            }
            if (_uiState.value.settings.isHandsFree &&
                _uiState.value.hasMicPermission &&
                !_uiState.value.isListening
            ) {
                viewModelScope.launch {
                    delay(420L)
                    if (_uiState.value.settings.isHandsFree &&
                        !_uiState.value.isSpeaking &&
                        _uiState.value.phase == KittPhase.ONLINE
                    ) {
                        startListeningInternal()
                    }
                }
            }
        }
    )

    init {
        val initial = _uiState.value.settings
        voiceEngine.updateAudioParams(initial.sensitivity, initial.noiseGate)
        soundFx.enabled = initial.soundFxEnabled

        viewModelScope.launch {
            voiceEngine.availableVoices.collect { voices ->
                _uiState.update { it.copy(availableVoices = voices) }
            }
        }
        viewModelScope.launch {
            voiceEngine.isSpeechAvailable.collect { available ->
                _uiState.update { it.copy(isSpeechAvailable = available) }
            }
        }
        startCloudSync()
        startTelemetryLoop()
    }

    private fun startCloudSync() {
        if (userId.isBlank()) return

        // Ensure profile document exists first, then stream updates
        val bootstrapJob = viewModelScope.launch {
            cloudRepository.ensureProfile(userDisplayName)
                .onSuccess { profile ->
                    applyCloudProfile(profile)
                }
                .onFailure { error ->
                    Log.w(TAG, "Profile sync bootstrap failed: ${error.message}")
                }
        }
        cloudSyncJobs.add(bootstrapJob)

        val profileJob = viewModelScope.launch {
            cloudRepository.observeProfile(userId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _uiState.update { it.copy(cloudSynced = false) }
                }
                .collect { profile ->
                    if (profile != null) {
                        applyCloudProfile(profile)
                    }
                }
        }
        cloudSyncJobs.add(profileJob)

        val messagesJob = viewModelScope.launch {
            cloudRepository.observeMessages(userId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _uiState.update { it.copy(cloudSynced = false) }
                }
                .collect { entries ->
                    val mapped = entries.mapIndexed { idx, entry ->
                        val role = enumValues<MessageRole>()
                            .firstOrNull { it.name == entry.role } ?: MessageRole.KITT
                        ChatMessage(
                            id = idx.toLong() + 1L,
                            role = role,
                            text = entry.text,
                            timestampMs = entry.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                    nextMessageId = (mapped.size + 1).toLong()
                    _uiState.update { state ->
                        val latestKitt = mapped.lastOrNull { it.role == MessageRole.KITT }?.text
                        state.copy(
                            messages = mapped,
                            cloudSynced = true,
                            liveCaption = if (state.messages.isEmpty() && latestKitt != null && state.phase == KittPhase.ONLINE) {
                                latestKitt
                            } else {
                                state.liveCaption
                            }
                        )
                    }
                }
        }
        cloudSyncJobs.add(messagesJob)
    }

    private fun applyCloudProfile(profile: com.example.data.PilotProfile) {
        val persona = enumValues<PersonalityMode>()
            .firstOrNull { it.name == profile.personalityMode } ?: PersonalityMode.CLASSIC_80S
        val provider = enumValues<AiProvider>()
            .firstOrNull { it.name == profile.provider } ?: AiProvider.GEMINI_AI_LOGIC
        val mode = enumValues<VisualizerMode>()
            .firstOrNull { it.name == profile.visualizerMode } ?: VisualizerMode.DUAL
        val rank = enumValues<PilotRank>()
            .firstOrNull { it.name == profile.pilotRank } ?: PilotRank.forMissionCount(profile.missionCount)

        _uiState.update { state ->
            val mergedSettings = state.settings.copy(
                callsign = profile.callsign.ifBlank { state.settings.callsign },
                personalityMode = persona,
                provider = provider,
                visualizerMode = mode
            )
            settingsStore.save(mergedSettings)
            state.copy(
                missionCount = profile.missionCount,
                pilotRank = rank,
                cloudSynced = true,
                settings = mergedSettings
            )
        }
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            var timeSec = 0.0
            var smoothedLevel = 0.06f
            var colLeft = 0.08f
            var colCenter = 0.14f
            var colRight = 0.08f
            var scanPos = 0.5f
            var scanDir = 1
            var wordPhase = 0.0

            while (isActive) {
                delay(33L)
                timeSec += 0.033
                val state = _uiState.value

                val targetLevel = when {
                    state.engineState == EngineState.OFF -> 0.0f
                    state.engineState == EngineState.STARTING -> {
                        val bootFrac = (state.litSwitches.size / IGNITION_BOOT_SEQUENCE.size.toFloat())
                            .coerceIn(0.05f, 1f)
                        (bootFrac * 0.85f + 0.15f * abs(sin(timeSec * 12.0)).toFloat())
                            .coerceIn(0.1f, 1f)
                    }
                    state.phase == KittPhase.LISTENING -> {
                        val mic = voiceEngine.rawMicLevel.value
                        val ambient = 0.08f + (sin(timeSec * 3.8).toFloat() * 0.03f)
                        maxOf(mic, ambient)
                    }
                    state.phase == KittPhase.PROCESSING -> {
                        0.30f + 0.24f * abs(sin(timeSec * 6.8)).toFloat()
                    }
                    state.phase == KittPhase.TRANSMITTING -> {
                        val ttsBurst = voiceEngine.ttsPulseTarget.value
                        wordPhase += 0.29
                        val syllableCadence =
                            0.36f +
                                0.34f * abs(sin(wordPhase)).toFloat() +
                                0.18f * abs(sin(wordPhase * 2.13 + 0.7)).toFloat()
                        val blended = if (ttsBurst > 0.05f) {
                            (ttsBurst * 0.65f + syllableCadence * 0.35f)
                        } else {
                            syllableCadence
                        }
                        (blended * (0.85f + (state.settings.sensitivity - 1f) * 0.18f))
                            .coerceIn(0.18f, 1.0f)
                    }
                    state.phase == KittPhase.ERROR -> {
                        if (sin(timeSec * 14.0) > 0.0) 0.52f else 0.10f
                    }
                    else -> {
                        // Subtle alive breathing pulse when engine is running & idle
                        0.12f + 0.07f * ((sin(timeSec * 2.4) + 1.0) * 0.5).toFloat()
                    }
                }

                val attack = if (targetLevel > smoothedLevel) 0.42f else 0.16f
                smoothedLevel += (targetLevel - smoothedLevel) * attack

                val targetCenter = if (state.engineState == EngineState.OFF) 0f else smoothedLevel.coerceIn(0.05f, 1.0f)
                val sideHarmonicA = 0.72f + 0.20f * sin(timeSec * 11.4 + 0.4).toFloat()
                val sideHarmonicB = 0.70f + 0.22f * sin(timeSec * 9.7 + 2.1).toFloat()

                val targetLeft = when {
                    state.engineState == EngineState.OFF -> 0f
                    state.phase == KittPhase.ONLINE && state.engineState == EngineState.RUNNING ->
                        (targetCenter * 0.62f).coerceIn(0.04f, 1f)
                    else -> (targetCenter * sideHarmonicA).coerceIn(0.04f, 1f)
                }
                val targetRight = when {
                    state.engineState == EngineState.OFF -> 0f
                    state.phase == KittPhase.ONLINE && state.engineState == EngineState.RUNNING ->
                        (targetCenter * 0.62f).coerceIn(0.04f, 1f)
                    else -> (targetCenter * sideHarmonicB).coerceIn(0.04f, 1f)
                }

                colLeft += (targetLeft - colLeft) * 0.35f
                colCenter += (targetCenter - colCenter) * 0.45f
                colRight += (targetRight - colRight) * 0.35f

                val scanSpeed = when {
                    state.engineState == EngineState.OFF -> 0f
                    state.engineState == EngineState.STARTING -> 0.08f
                    state.phase == KittPhase.ONLINE -> 0.024f
                    state.phase == KittPhase.LISTENING -> 0.038f + smoothedLevel * 0.025f
                    state.phase == KittPhase.PROCESSING -> 0.068f
                    state.phase == KittPhase.TRANSMITTING -> 0.044f + smoothedLevel * 0.03f
                    else -> 0.055f
                }
                if (scanSpeed > 0f) {
                    scanPos += scanSpeed * scanDir
                    if (scanPos >= 1f) {
                        scanPos = 1f
                        scanDir = -1
                    } else if (scanPos <= 0f) {
                        scanPos = 0f
                        scanDir = 1
                    }
                }

                val db = (-60f + smoothedLevel * 60f).toInt().coerceIn(-60, 0)

                _uiState.update {
                    it.copy(
                        audioLevel = smoothedLevel,
                        dbReadout = db,
                        barLevels = listOf(colLeft, colCenter, colRight),
                        scannerPosition = scanPos,
                        scannerDirection = scanDir
                    )
                }
            }
        }
    }

    fun onMicPermissionChanged(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasMicPermission = granted,
                statusBanner = if (!granted) {
                    "Microphone permission denied. Enable mic access or use quick directives below."
                } else {
                    null
                }
            )
        }
    }

    fun onIgnitionToggle() {
        ignitionJob?.cancel()
        val current = _uiState.value
        if (current.engineState == EngineState.OFF) {
            ignitionJob = viewModelScope.launch {
                soundFx.playEngineIgnition()
                _uiState.update {
                    it.copy(
                        engineState = EngineState.STARTING,
                        litSwitches = emptySet(),
                        phase = KittPhase.PROCESSING,
                        statusBanner = null,
                        liveCaption = "IGNITION ENGAGED... Initializing primary systems.",
                        isUserCaption = false
                    )
                }
                // Light every single switch sequentially one after another!
                val lit = linkedSetOf<DashboardSwitch>()
                IGNITION_BOOT_SEQUENCE.forEachIndexed { idx, sw ->
                    delay(115L)
                    lit.add(sw)
                    soundFx.playSwitchRelay(idx)
                    _uiState.update {
                        it.copy(
                            litSwitches = lit.toSet(),
                            liveCaption = "SYSTEM CHECK: ${sw.label} ONLINE"
                        )
                    }
                }
                delay(240L)
                val greeting = "All systems online. Good evening, ${_uiState.value.settings.callsign}. Knight Industries Two Thousand is at your command."
                // Leave the 8 indicator pills lit & highlight NORMAL CRUISE just like the iconic dashboard
                val runningLit = setOf(
                    DashboardSwitch.AIR,
                    DashboardSwitch.OIL,
                    DashboardSwitch.S1,
                    DashboardSwitch.S2,
                    DashboardSwitch.P1,
                    DashboardSwitch.P2,
                    DashboardSwitch.P3,
                    DashboardSwitch.P4,
                    DashboardSwitch.NORMAL_CRUISE
                )
                val muted = _uiState.value.settings.isMuted
                _uiState.update {
                    it.copy(
                        engineState = EngineState.RUNNING,
                        activeDriveMode = DriveMode.NORMAL_CRUISE,
                        litSwitches = runningLit,
                        phase = if (muted) KittPhase.ONLINE else KittPhase.TRANSMITTING,
                        liveCaption = greeting,
                        isUserCaption = false
                    )
                }
                if (!muted) {
                    val s = _uiState.value.settings
                    voiceEngine.speak(greeting, s.ttsPitch, s.ttsRate, s.selectedVoiceName)
                }
                // Confirm live Gemini connectivity in the background without delaying ignition audio
                val activeSettings = _uiState.value.settings
                if (activeSettings.provider == AiProvider.GEMINI_AI_LOGIC && !_uiState.value.geminiLinkOk) {
                    launch {
                        aiRepository.verifyGeminiLink(activeSettings.effectiveSystemPrompt)
                            .onSuccess {
                                _uiState.update { it.copy(geminiLinkOk = true) }
                            }
                            .onFailure { err ->
                                Log.w(TAG, "Gemini connectivity check failed: ${err.message}")
                                _uiState.update {
                                    it.copy(
                                        geminiLinkOk = false,
                                        statusBanner = "Gemini link pending: ${err.localizedMessage?.take(90) ?: "check network"}"
                                    )
                                }
                                scheduleBannerClear(6500L)
                            }
                    }
                }
            }
        } else {
            // Shutdown sequence in reverse order
            ignitionJob = viewModelScope.launch {
                generationJob?.cancel()
                voiceEngine.cancelListening()
                voiceEngine.stopSpeaking()
                soundFx.playEngineShutdown()
                val remaining = _uiState.value.litSwitches.toMutableSet()
                IGNITION_BOOT_SEQUENCE.asReversed().forEach { sw ->
                    if (remaining.remove(sw)) {
                        delay(55L)
                        _uiState.update { it.copy(litSwitches = remaining.toSet()) }
                    }
                }
                _uiState.update {
                    it.copy(
                        engineState = EngineState.OFF,
                        isListening = false,
                        isSpeaking = false,
                        litSwitches = emptySet(),
                        phase = KittPhase.ONLINE,
                        liveCaption = "SYSTEMS STANDBY. Press ENGINE START to ignite K.I.T.T.",
                        isUserCaption = false
                    )
                }
            }
        }
    }

    fun onDashboardSwitchTap(sw: DashboardSwitch) {
        val state = _uiState.value
        when {
            sw == DashboardSwitch.P3 -> soundFx.playTurboChime()
            sw == DashboardSwitch.AUTO_CRUISE ||
                sw == DashboardSwitch.NORMAL_CRUISE ||
                sw == DashboardSwitch.PURSUIT -> soundFx.playCruiseModeTap()
            sw.isCreamTone -> soundFx.playCreamSwitchTap()
            else -> soundFx.playRedSwitchTap()
        }

        if (state.engineState == EngineState.OFF) {
            _uiState.update {
                it.copy(
                    liveCaption = "Ignition is offline. Tap ENGINE START first to activate ${sw.label}.",
                    isUserCaption = false
                )
            }
            return
        }
        if (state.engineState == EngineState.STARTING) return

        when (sw) {
            DashboardSwitch.AUTO_CRUISE -> {
                val updatedLit = state.litSwitches - DashboardSwitch.NORMAL_CRUISE - DashboardSwitch.PURSUIT + DashboardSwitch.AUTO_CRUISE
                updateSettings { it.copy(isHandsFree = true) }
                _uiState.update {
                    it.copy(activeDriveMode = DriveMode.AUTO_CRUISE, litSwitches = updatedLit)
                }
                submitPrompt(sw.statusPrompt)
            }
            DashboardSwitch.NORMAL_CRUISE -> {
                val updatedLit = state.litSwitches - DashboardSwitch.AUTO_CRUISE - DashboardSwitch.PURSUIT + DashboardSwitch.NORMAL_CRUISE
                updateSettings { it.copy(isHandsFree = false, personalityMode = PersonalityMode.CLASSIC_80S, customPromptOverride = "") }
                syncCloudPreferences(personalityMode = PersonalityMode.CLASSIC_80S)
                _uiState.update {
                    it.copy(activeDriveMode = DriveMode.NORMAL_CRUISE, litSwitches = updatedLit)
                }
                submitPrompt(sw.statusPrompt)
            }
            DashboardSwitch.PURSUIT -> {
                val updatedLit = state.litSwitches - DashboardSwitch.AUTO_CRUISE - DashboardSwitch.NORMAL_CRUISE + DashboardSwitch.PURSUIT
                updateSettings { it.copy(personalityMode = PersonalityMode.TACTICAL_PURSUIT, customPromptOverride = "") }
                syncCloudPreferences(personalityMode = PersonalityMode.TACTICAL_PURSUIT)
                _uiState.update {
                    it.copy(activeDriveMode = DriveMode.PURSUIT, litSwitches = updatedLit)
                }
                submitPrompt(sw.statusPrompt)
            }
            else -> {
                val currentlyLit = sw in state.litSwitches
                val updatedLit = if (currentlyLit) state.litSwitches else state.litSwitches + sw
                _uiState.update { it.copy(litSwitches = updatedLit) }
                submitPrompt(sw.statusPrompt)
            }
        }
    }

    fun onTalkPressed() {
        val current = _uiState.value
        if (current.engineState == EngineState.OFF) {
            onIgnitionToggle()
            return
        }
        if (current.isListening) {
            voiceEngine.stopListening()
            _uiState.update { it.copy(isListening = false, phase = KittPhase.ONLINE) }
            return
        }
        soundFx.playCommsEngage()
        if (current.isSpeaking) {
            voiceEngine.stopSpeaking()
        }
        generationJob?.cancel()
        startListeningInternal()
    }

    fun onDirectiveClicked(directive: MissionDirective) {
        if (directive.isTurbo) {
            soundFx.playTurboChime()
        } else {
            soundFx.playButtonClick()
        }
        if (_uiState.value.engineState == EngineState.OFF) {
            onIgnitionToggle()
            return
        }
        submitPrompt(directive.prompt)
    }

    private fun startListeningInternal() {
        _uiState.update {
            it.copy(
                isListening = true,
                phase = KittPhase.LISTENING,
                statusBanner = null,
                liveCaption = "Listening for voice input...",
                isUserCaption = true
            )
        }
        voiceEngine.startListening()
    }

    fun onCommandDraftChange(value: String) {
        _uiState.update { it.copy(commandDraft = value) }
    }

    fun submitDraftCommand() {
        val text = _uiState.value.commandDraft.trim()
        if (text.isEmpty()) return
        soundFx.playButtonClick()
        _uiState.update { it.copy(commandDraft = "") }
        submitPrompt(text)
    }

    fun submitPrompt(rawText: String) {
        val prompt = rawText.trim()
        if (prompt.isEmpty()) return

        voiceEngine.cancelListening()
        voiceEngine.stopSpeaking()
        generationJob?.cancel()

        val userMsg = ChatMessage(id = nextMessageId++, role = MessageRole.USER, text = prompt)
        val historySnapshot = _uiState.value.messages
        val settings = _uiState.value.settings
        val personaName = settings.personalityMode.name

        _uiState.update {
            it.copy(
                isListening = false,
                isSpeaking = false,
                phase = KittPhase.PROCESSING,
                statusBanner = null,
                liveCaption = prompt,
                isUserCaption = true,
                messages = it.messages + userMsg
            )
        }

        // Persist operator message to Firestore asynchronously
        viewModelScope.launch {
            cloudRepository.saveMessage(
                role = MessageRole.USER,
                text = prompt,
                personaTag = personaName,
                incrementMissionCount = false,
                nextMissionTotal = _uiState.value.missionCount
            )
        }

        generationJob = viewModelScope.launch {
            try {
                val reply = aiRepository.generateReply(
                    provider = settings.provider,
                    userText = prompt,
                    history = historySnapshot,
                    systemPrompt = settings.effectiveSystemPrompt,
                    onPartialText = { partial ->
                        if (partial.isNotBlank()) {
                            _uiState.update {
                                it.copy(
                                    liveCaption = partial,
                                    isUserCaption = false
                                )
                            }
                        }
                    }
                )
                val kittMsg = ChatMessage(
                    id = nextMessageId++,
                    role = MessageRole.KITT,
                    text = reply
                )
                val muted = _uiState.value.settings.isMuted
                val nextCount = _uiState.value.missionCount + 1L
                val nextRank = PilotRank.forMissionCount(nextCount)
                _uiState.update {
                    it.copy(
                        messages = it.messages + kittMsg,
                        liveCaption = reply,
                        isUserCaption = false,
                        geminiLinkOk = settings.provider == AiProvider.GEMINI_AI_LOGIC || it.geminiLinkOk,
                        missionCount = nextCount,
                        pilotRank = nextRank,
                        phase = if (muted) KittPhase.ONLINE else KittPhase.TRANSMITTING
                    )
                }

                // Persist KITT reply + increment mission XP in Firestore
                launch {
                    cloudRepository.saveMessage(
                        role = MessageRole.KITT,
                        text = reply,
                        personaTag = personaName,
                        incrementMissionCount = true,
                        nextMissionTotal = nextCount
                    )
                }

                if (!muted) {
                    val s = _uiState.value.settings
                    voiceEngine.speak(
                        text = reply,
                        pitch = s.ttsPitch,
                        rate = s.ttsRate,
                        voiceName = s.selectedVoiceName
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                showError("Connection timed out. Please transmit again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                val detail = e.localizedMessage?.take(160) ?: "AI link error. Check network or engine config."
                showError(detail)
            }
        }
    }

    private fun showError(message: String) {
        val sysMsg = ChatMessage(id = nextMessageId++, role = MessageRole.SYSTEM, text = message)
        _uiState.update {
            it.copy(
                phase = KittPhase.ERROR,
                statusBanner = message,
                liveCaption = message,
                isUserCaption = false,
                messages = it.messages + sysMsg
            )
        }
        scheduleBannerClear(7000L)
    }

    private fun scheduleBannerClear(delayMs: Long) {
        statusClearJob?.cancel()
        statusClearJob = viewModelScope.launch {
            delay(delayMs)
            _uiState.update {
                if (it.phase == KittPhase.ERROR) {
                    it.copy(phase = KittPhase.ONLINE, statusBanner = null)
                } else {
                    it.copy(statusBanner = null)
                }
            }
        }
    }

    fun setVisualizerMode(mode: VisualizerMode) {
        soundFx.playButtonClick()
        updateSettings { it.copy(visualizerMode = mode) }
        syncCloudPreferences(visualizerMode = mode)
    }

    fun setProvider(provider: AiProvider) {
        soundFx.playButtonClick()
        updateSettings { it.copy(provider = provider) }
        _uiState.update { it.copy(statusBanner = null) }
        syncCloudPreferences(provider = provider)
    }

    fun setPersonalityMode(persona: PersonalityMode) {
        soundFx.playButtonClick()
        updateSettings { it.copy(personalityMode = persona, customPromptOverride = "") }
        syncCloudPreferences(personalityMode = persona)
    }

    fun setCallsign(raw: String) {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\- ]"), "").take(32)
        updateSettings { it.copy(callsign = cleaned.ifBlank { "Driver" }) }
        syncCloudPreferences(callsign = cleaned.ifBlank { "Driver" })
    }

    fun setSystemPrompt(prompt: String) {
        updateSettings { it.copy(customPromptOverride = prompt) }
    }

    fun restoreDefaultPrompt() {
        soundFx.playButtonClick()
        updateSettings { it.copy(customPromptOverride = "") }
    }

    fun setSensitivity(value: Float) {
        updateSettings { it.copy(sensitivity = value.coerceIn(0.4f, 2.5f)) }
    }

    fun setNoiseGate(value: Float) {
        updateSettings { it.copy(noiseGate = value.coerceIn(0.0f, 0.45f)) }
    }

    fun setTtsPitch(value: Float) = updateSettings { it.copy(ttsPitch = value.coerceIn(0.5f, 1.3f)) }

    fun setTtsRate(value: Float) = updateSettings { it.copy(ttsRate = value.coerceIn(0.6f, 1.5f)) }

    fun setSelectedVoice(voiceName: String) = updateSettings { it.copy(selectedVoiceName = voiceName) }

    fun setScanlinesEnabled(enabled: Boolean) {
        updateSettings { it.copy(scanlinesEnabled = enabled) }
    }

    fun setSoundFxEnabled(enabled: Boolean) {
        soundFx.enabled = enabled
        updateSettings { it.copy(soundFxEnabled = enabled) }
        if (enabled) soundFx.playButtonClick()
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.settings.isMuted
        if (nextMuted) {
            voiceEngine.stopSpeaking()
        } else {
            soundFx.playButtonClick()
        }
        updateSettings { it.copy(isMuted = nextMuted) }
        if (nextMuted && _uiState.value.isSpeaking) {
            _uiState.update { it.copy(isSpeaking = false, phase = KittPhase.ONLINE) }
        }
    }

    fun toggleHandsFree() {
        soundFx.playButtonClick()
        val nextHandsFree = !_uiState.value.settings.isHandsFree
        updateSettings { it.copy(isHandsFree = nextHandsFree) }
        if (!nextHandsFree && _uiState.value.isListening) {
            voiceEngine.stopListening()
        }
    }

    fun clearTranscript() {
        soundFx.playButtonClick()
        _uiState.update {
            it.copy(
                messages = emptyList(),
                liveCaption = "Transcript cleared. Standing by.",
                isUserCaption = false
            )
        }
        viewModelScope.launch {
            cloudRepository.clearMessages()
        }
    }

    fun setConfigSheetVisible(visible: Boolean) {
        if (visible) soundFx.playButtonClick()
        _uiState.update { it.copy(showConfigSheet = visible) }
    }

    fun setLogSheetVisible(visible: Boolean) {
        if (visible) soundFx.playButtonClick()
        _uiState.update { it.copy(showLogSheet = visible) }
    }

    fun detachCloudListenersBeforeSignOut() {
        cloudSyncJobs.forEach { it.cancel() }
        cloudSyncJobs.clear()
        ignitionJob?.cancel()
        generationJob?.cancel()
        voiceEngine.cancelListening()
        voiceEngine.stopSpeaking()
    }

    private fun syncCloudPreferences(
        callsign: String? = null,
        personalityMode: PersonalityMode? = null,
        provider: AiProvider? = null,
        visualizerMode: VisualizerMode? = null
    ) {
        viewModelScope.launch {
            cloudRepository.updatePreferences(
                callsign = callsign,
                personalityMode = personalityMode,
                provider = provider,
                visualizerMode = visualizerMode
            )
        }
    }

    private fun updateSettings(transform: (KittSettings) -> KittSettings) {
        val updated = transform(_uiState.value.settings)
        settingsStore.save(updated)
        voiceEngine.updateAudioParams(updated.sensitivity, updated.noiseGate)
        _uiState.update { it.copy(settings = updated) }
    }

    override fun onCleared() {
        super.onCleared()
        cloudSyncJobs.forEach { it.cancel() }
        ignitionJob?.cancel()
        generationJob?.cancel()
        statusClearJob?.cancel()
        voiceEngine.release()
    }
}
