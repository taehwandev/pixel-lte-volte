package dev.taehwan.pixellte.model

/**
 * The LG U+ APN and User-Agent defaults apply only to an LG U+ SIM, a non-Korean MCC, or a SIM that
 * could not be read. KT/SKT SIMs leave them off (see [recommendedForSim]).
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
) {
    companion object {
        private const val KR_MCC = "450"
        private const val LGU_MNC = "06"

        fun recommendedForSim(
            mcc: String,
            mnc: String,
            base: KoreaSetupConfig = KoreaSetupConfig(),
        ): KoreaSetupConfig {
            val cleanMcc = mcc.trim()
            val cleanMnc = mnc.trim()
            val useLguPreset = cleanMcc != KR_MCC || cleanMnc.isEmpty() || cleanMnc == LGU_MNC
            return base.copy(
                installLguDataApn = useLguPreset,
                installImsApn = useLguPreset,
                applyLguUserAgent = useLguPreset,
            )
        }
    }
}
