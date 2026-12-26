package com.example.data

const val DEFAULT_KITT_PROMPT =
    "You are KITT (Knight Industries Two Thousand), the witty, polite, articulate, and fiercely loyal AI from Knight Rider. " +
        "Address the operator respectfully (use their callsign when natural). " +
        "Keep every reply concise—1 to 3 crisp spoken sentences—so it sounds natural when read aloud by your voice modulator. " +
        "Never use markdown, bullet lists, emojis, or asterisks."

enum class AiProvider(val displayName: String, val shortBadge: String) {
    GEMINI_AI_LOGIC("Gemini AI", "GEMINI"),
    POLLINATIONS("Pollinations Free", "POLLIN"),
    OFFLINE_DEMO("KITT Demo (Offline)", "DEMO")
}

enum class VisualizerMode(val label: String) {
    MODULATOR("BARS"),
    SCANNER("SCAN"),
    DUAL("DUAL")
}

enum class KittPhase {
    ONLINE,
    LISTENING,
    PROCESSING,
    TRANSMITTING,
    ERROR
}

enum class EngineState {
    OFF,
    STARTING,
    RUNNING
}

enum class DriveMode(val label: String) {
    AUTO_CRUISE("AUTO CRUISE"),
    NORMAL_CRUISE("NORMAL CRUISE"),
    PURSUIT("PURSUIT")
}

/**
 * All 11 authentic Knight Rider console switches visible in the classic dashboard reference.
 */
enum class DashboardSwitch(
    val label: String,
    val isCreamTone: Boolean,
    val statusPrompt: String
) {
    AIR("AIR", true, "Give a brief cabin air pressure and oxygen system status check."),
    OIL("OIL", true, "Give a brief turbine oil temperature and lubrication status report."),
    S1("S1", true, "Sensor bank S1 activated. Report our forward radar and scanner telemetry."),
    S2("S2", true, "Satellite uplink S2 check. Confirm our Gemini AI neural link is active."),
    P1("P1", false, "Auxiliary power bus P1 engaged. Report power distribution status."),
    P2("P2", false, "Perimeter circuit P2 engaged. Confirm external threat detection status."),
    P3("P3", false, "Turbo Boost staging P3 active! Give a dramatic brief readiness check."),
    P4("P4", false, "Molecular bonded shell P4 check. Report hull and defense status."),
    AUTO_CRUISE("AUTO CRUISE", true, "Auto Cruise engaged. Confirm autonomous guidance is active."),
    NORMAL_CRUISE("NORMAL CRUISE", true, "Normal Cruise engaged. Confirm smooth highway cruising status."),
    PURSUIT("PURSUIT", false, "Pursuit Mode engaged! Give speed, handling, and tactical readiness.")
}

val IGNITION_BOOT_SEQUENCE: List<DashboardSwitch> = listOf(
    DashboardSwitch.AIR,
    DashboardSwitch.OIL,
    DashboardSwitch.S1,
    DashboardSwitch.S2,
    DashboardSwitch.P1,
    DashboardSwitch.P2,
    DashboardSwitch.P3,
    DashboardSwitch.P4,
    DashboardSwitch.AUTO_CRUISE,
    DashboardSwitch.NORMAL_CRUISE,
    DashboardSwitch.PURSUIT
)

enum class MessageRole {
    USER,
    KITT,
    SYSTEM
}

data class MissionDirective(
    val id: String,
    val label: String,
    val prompt: String,
    val isTurbo: Boolean = false
)

val KITT_MISSION_DIRECTIVES = listOf(
    MissionDirective(
        id = "turbo",
        label = "TURBO BOOST",
        prompt = "KITT, engage Turbo Boost and give me a quick dramatic status check!",
        isTurbo = true
    ),
    MissionDirective(
        id = "pursuit",
        label = "PURSUIT MODE",
        prompt = "Activate Pursuit Mode! Give me our speed, handling, and tactical status."
    ),
    MissionDirective(
        id = "scan",
        label = "SCAN AREA",
        prompt = "Run a full perimeter radar scan and report anything unusual."
    ),
    MissionDirective(
        id = "diagnostics",
        label = "DIAGNOSTICS",
        prompt = "Run a quick systems diagnostic on your turbine, armor, and voicebox."
    ),
    MissionDirective(
        id = "trivia90s",
        label = "90S TRIVIA",
        prompt = "Hit me with one fun fast 1990s arcade, movie, or sci-fi trivia question!"
    ),
    MissionDirective(
        id = "peptalk",
        label = "PEP TALK",
        prompt = "Give me a short legendary Knight Rider co-pilot pep talk before we roll out."
    )
)

data class ChatMessage(
    val id: Long,
    val role: MessageRole,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class KittSettings(
    val provider: AiProvider = AiProvider.GEMINI_AI_LOGIC,
    val visualizerMode: VisualizerMode = VisualizerMode.DUAL,
    val personalityMode: PersonalityMode = PersonalityMode.CLASSIC_80S,
    val callsign: String = "Driver",
    val customPromptOverride: String = "",
    val sensitivity: Float = 1.25f,
    val noiseGate: Float = 0.08f,
    val ttsPitch: Float = 0.78f,
    val ttsRate: Float = 0.98f,
    val selectedVoiceName: String = "",
    val isMuted: Boolean = false,
    val isHandsFree: Boolean = false,
    val scanlinesEnabled: Boolean = true,
    val soundFxEnabled: Boolean = true
) {
    val effectiveSystemPrompt: String
        get() = customPromptOverride.ifBlank {
            personalityMode.promptTemplate.replace("%CALLSIGN%", callsign.ifBlank { "Driver" })
        }

    val systemPrompt: String
        get() = effectiveSystemPrompt
}
