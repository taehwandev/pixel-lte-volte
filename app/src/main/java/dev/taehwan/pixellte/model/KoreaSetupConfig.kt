package dev.taehwan.pixellte.model

/**
 * LG U+ APN and User-Agent are selected by default for every SIM (owner decision). The SIM's carrier
 * never changes these flags, so the user's own check state survives SIM loading and SIM switching.
 */
data class KoreaSetupConfig(
    val enableVolte: Boolean = true,
    val applyLguUserAgent: Boolean = true,
    val installLguDataApn: Boolean = true,
    val installImsApn: Boolean = true,
    val enablePersistentVolte: Boolean = false,
    val useDetectedSimMccMnc: Boolean = true,
    val customMcc: String = "450",
    val customMnc: String = "06",
)
