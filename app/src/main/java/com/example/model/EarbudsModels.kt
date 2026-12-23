package com.example.model

enum class AppTab(val route: String, val label: String) {
    DEVICE("device", "Device"),
    SOUND("sound", "Sound"),
    TOOLS("tools", "Finder"),
    CONTROLS("controls", "Guide")
}

data class PairedDeviceInfo(
    val address: String,
    val name: String,
    val isConnected: Boolean,
    val isAudioConnected: Boolean,
    val batteryLevel: Int?, // null if not reported by Bluetooth stack
    val isLikelyGlaze: Boolean
)

data class BluetoothSnapshot(
    val isSupported: Boolean = true,
    val isEnabled: Boolean = false,
    val hasPermission: Boolean = false,
    val pairedDevices: List<PairedDeviceInfo> = emptyList(),
    val activeDevice: PairedDeviceInfo? = null,
    val audioRouteLabel: String = "Phone Speaker",
    val isBluetoothAudioActive: Boolean = false,
    val isCallScoActive: Boolean = false
)

data class EqBand(
    val index: Int,
    val frequencyHz: Int,
    val levelDb: Float, // e.g., -12f..+12f (scaled to AudioFX min..max)
    val label: String
)

data class EqPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val gainsDb: List<Float>, // 5 normalized bands in -10..+10 dB range
    val bassBoost: Int,       // 0..1000
    val virtualizer: Int,     // 0..1000
    val isCustom: Boolean = false
)

object DefaultEqPresets {
    val Signature = EqPreset(
        id = "signature",
        name = "Glaze Signature",
        subtitle = "Balanced 10mm tuning",
        gainsDb = listOf(2f, 0.5f, 1.5f, 2.5f, 2f),
        bassBoost = 220,
        virtualizer = 180
    )
    val VocalEnc = EqPreset(
        id = "vocal",
        name = "Call & Vocal",
        subtitle = "Crisp meetings & voice",
        gainsDb = listOf(-3f, -1f, 3.5f, 4.5f, 1.5f),
        bassBoost = 0,
        virtualizer = 120
    )
    val DeepBass = EqPreset(
        id = "bass",
        name = "Deep Bass",
        subtitle = "Warm punchy low-end",
        gainsDb = listOf(6.5f, 4f, -0.5f, 1f, 2f),
        bassBoost = 760,
        virtualizer = 240
    )
    val Cinema3D = EqPreset(
        id = "cinema",
        name = "Cinema 3D",
        subtitle = "Wide spatial stage",
        gainsDb = listOf(3.5f, 1f, 0f, 3f, 4.5f),
        bassBoost = 420,
        virtualizer = 820
    )
    val Podcast = EqPreset(
        id = "podcast",
        name = "Podcast",
        subtitle = "Zero mud, clear speech",
        gainsDb = listOf(-4.5f, -1.5f, 4f, 3.5f, 0.5f),
        bassBoost = 0,
        virtualizer = 0
    )
    val Flat = EqPreset(
        id = "flat",
        name = "Flat Studio",
        subtitle = "Neutral uncolored EQ",
        gainsDb = listOf(0f, 0f, 0f, 0f, 0f),
        bassBoost = 0,
        virtualizer = 0
    )

    val all: List<EqPreset> = listOf(
        Signature, VocalEnc, DeepBass, Cinema3D, Podcast, Flat
    )
}

enum class AudioFxStatus {
    ACTIVE_GLOBAL,
    RESTRICTED_FALLBACK,
    DISABLED_BY_USER
}

enum class FinderChannel(val label: String) {
    LEFT("Left"),
    BOTH("Both"),
    RIGHT("Right")
}

enum class StereoTestMode {
    IDLE,
    PING_LEFT,
    PING_RIGHT,
    PING_BOTH,
    TEST_LEFT,
    TEST_RIGHT,
    TEST_SWEEP
}

enum class GestureCategory(val label: String) {
    ALL("All"),
    MUSIC("Music"),
    CALLS("Calls"),
    VOICE("Assistant")
}

data class TouchGestureItem(
    val id: String,
    val side: String, // "L", "R", or "L / R"
    val gesture: String,
    val action: String,
    val detail: String,
    val category: GestureCategory
)

object GlazeReferenceData {
    val touchGestures = listOf(
        TouchGestureItem(
            id = "play_pause",
            side = "L / R",
            gesture = "Double Tap",
            action = "Play / Pause",
            detail = "Pauses or resumes active media playback.",
            category = GestureCategory.MUSIC
        ),
        TouchGestureItem(
            id = "next_track",
            side = "R",
            gesture = "Triple Tap",
            action = "Next Track",
            detail = "Skips forward to the next song or video.",
            category = GestureCategory.MUSIC
        ),
        TouchGestureItem(
            id = "prev_track",
            side = "L",
            gesture = "Triple Tap",
            action = "Previous Track",
            detail = "Returns to the previous song or restarts current track.",
            category = GestureCategory.MUSIC
        ),
        TouchGestureItem(
            id = "answer_call",
            side = "L / R",
            gesture = "Double Tap",
            action = "Answer / End Call",
            detail = "Picks up incoming calls or hangs up active calls.",
            category = GestureCategory.CALLS
        ),
        TouchGestureItem(
            id = "reject_call",
            side = "L / R",
            gesture = "Hold 2 sec",
            action = "Reject Call",
            detail = "Declines an incoming call while ringing.",
            category = GestureCategory.CALLS
        ),
        TouchGestureItem(
            id = "voice_assist",
            side = "L / R",
            gesture = "Hold 2 sec",
            action = "Voice Assistant",
            detail = "Triggers Google Assistant or Siri when no call is active.",
            category = GestureCategory.VOICE
        )
    )

    val specs = listOf(
        "Model" to "Ronin Glaze R-7145",
        "Bluetooth" to "V5.4 (A2DP / AVCTP / AVDTP / HFP)",
        "Wireless Range" to "Up to 10 meters",
        "Drivers" to "10mm Dynamic Drivers",
        "Noise Reduction" to "AI Quad-Mic ENC (No hardware ANC)",
        "Dual Connection" to "Supported (Phone + Laptop)",
        "Earbud Battery" to "40 mAh each (~5h playtime)",
        "Case Battery" to "380 mAh (~80h standby)",
        "Charge Time" to "Buds 1.5h • Case 2–2.5h (Type-C)",
        "Smart Case" to "Manual bottom button + Blue LED",
        "Water Resistance" to "IPX4 splash & sweat resistant"
    )

    val dualDeviceSteps = listOf(
        "Pair Ronin Glaze R-7145 with your Android phone first.",
        "Temporarily turn OFF Bluetooth on your phone so earbuds enter pairing mode.",
        "Pair R-7145 with your laptop or second phone via Bluetooth settings.",
        "Turn Bluetooth back ON on your phone and tap R-7145 to reconnect.",
        "Both devices stay connected simultaneously for smooth call & media switching."
    )
}
