package dev.taehwan.pixellte.ui

import dev.taehwan.pixellte.model.BridgeState
import dev.taehwan.pixellte.model.KoreaSetupConfig
import dev.taehwan.pixellte.model.SimStatus

data class MainUiState(
    val bridgeState: BridgeState = BridgeState(),
    val sims: List<SimStatus> = emptyList(),
    val selectedSubId: Int? = null,
    val setupConfig: KoreaSetupConfig = KoreaSetupConfig(),
    val isWorking: Boolean = false,
    val statusBanner: String? = null,
    val isErrorBanner: Boolean = false,
    val actionMessageId: Long = 0L,
    val manualApnClipboardText: String = "",
    val showManualApnFallback: Boolean = false,
    val showForceHardLteDialog: Boolean = false,
) {
    val selectedSim: SimStatus?
        get() = sims.firstOrNull { it.subId == selectedSubId } ?: sims.firstOrNull()
}
