package dev.taehwan.pixellte.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.taehwan.pixellte.model.KoreaSetupConfig
import dev.taehwan.pixellte.model.LteLockMode
import dev.taehwan.pixellte.model.PixelLteGateway
import dev.taehwan.pixellte.model.SimStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(
    private val gateway: PixelLteGateway,
) : ViewModel() {
    private val coordinator = SimSetupCoordinator(gateway)
    private var lateImsWatch: Job? = null
    // LG U+ boxes the user changed themselves; SIM defaults never overwrite these.
    private var userSetDataApn = false
    private var userSetImsApn = false
    private var userSetUserAgent = false
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            var wasReady = false
            gateway.bridgeState.collect { bridge ->
                _uiState.update { it.copy(bridgeState = bridge) }
                if (bridge.isReady && !wasReady) refreshSimsInternal(silent = true)
                wasReady = bridge.isReady
            }
        }
    }

    fun startWirelessPairing() = gateway.startWirelessPairingAndConnect()
    fun connectExistingWireless() = gateway.connectExistingWirelessDebugging()
    fun startUsbWait() = gateway.startUsbBootstrapWait()
    fun cancelConnection() = gateway.cancelConnectionAttempt()
    fun selectSim(subId: Int) = _uiState.update { state ->
        val sim = state.sims.firstOrNull { it.subId == subId }
        state.copy(selectedSubId = subId, setupConfig = withSimDefaults(state.setupConfig, sim))
    }
    fun updateSetupConfig(transform: (KoreaSetupConfig) -> KoreaSetupConfig) {
        val before = _uiState.value.setupConfig
        val after = transform(before)
        if (after.installLguDataApn != before.installLguDataApn) userSetDataApn = true
        if (after.installImsApn != before.installImsApn) userSetImsApn = true
        if (after.applyLguUserAgent != before.applyLguUserAgent) userSetUserAgent = true
        _uiState.update { it.copy(setupConfig = after) }
    }
    fun refreshSims() { viewModelScope.launch { refreshSimsInternal(silent = false) } }
    /** Re-reads SIM/IMS state when the screen comes back; IMS can register long after an apply. */
    fun refreshSimsOnResume() {
        if (!_uiState.value.bridgeState.isReady) return
        viewModelScope.launch { refreshSimsInternal(silent = true) }
    }
    fun dismissForceHardLteDialog() = _uiState.update { it.copy(showForceHardLteDialog = false) }

    fun applyKoreaSetup() {
        val subId = _uiState.value.selectedSim?.subId ?: return
        val config = _uiState.value.setupConfig
        runBusy {
            coordinator.applyKoreaSetup(subId, config)
                .onSuccess { outcome ->
                    val needsManual = !outcome.directDatabaseApplied && outcome.manualClipboardText.isNotBlank()
                    _uiState.update {
                        it.copy(
                            statusBanner = outcome.detailMessage,
                            isErrorBanner = needsManual,
                            actionMessageId = it.actionMessageId + 1,
                            manualApnClipboardText = outcome.manualClipboardText,
                            showManualApnFallback = needsManual,
                        )
                    }
                    awaitImsRefresh()
                    watchLateImsRegistration()
                }
                .onFailure(::publishError)
        }
    }

    fun requestLteLock(mode: LteLockMode) {
        val sim = _uiState.value.selectedSim ?: return
        if (mode == LteLockMode.HARD_LTE_ONLY && !sim.imsRegistered) {
            _uiState.update { it.copy(showForceHardLteDialog = true) }
            return
        }
        executeLteLock(sim.subId, mode, forceWithoutIms = false)
    }

    fun confirmForceHardLteLock() {
        val sim = _uiState.value.selectedSim ?: return
        _uiState.update { it.copy(showForceHardLteDialog = false) }
        executeLteLock(sim.subId, LteLockMode.HARD_LTE_ONLY, forceWithoutIms = true)
    }

    fun applyCustomCarrierName(carrierName: String) {
        val sim = _uiState.value.selectedSim ?: return
        val trimmed = carrierName.trim()
        if (trimmed.isEmpty()) {
            publishError(IllegalArgumentException("통신사 이름을 입력해 주세요."))
            return
        }
        runBusy {
            coordinator.applyCustomCarrierOverride(sim.subId, carrierName = trimmed)
                .onSuccess { publishSuccess(it); refreshSimsInternal(silent = true) }
                .onFailure(::publishError)
        }
    }

    fun applyCustomUserAgent(userAgent: String) {
        val sim = _uiState.value.selectedSim ?: return
        val trimmed = userAgent.trim()
        if (trimmed.isEmpty()) {
            publishError(IllegalArgumentException("IMS User-Agent 값을 입력해 주세요."))
            return
        }
        runBusy {
            coordinator.applyCustomCarrierOverride(sim.subId, imsUserAgent = trimmed)
                .onSuccess { publishSuccess(it); awaitImsRefresh() }
                .onFailure(::publishError)
        }
    }

    fun restartIms() {
        val subId = _uiState.value.selectedSim?.subId ?: return
        runBusy {
            publishSuccess("IMS 재등록을 요청했습니다. 등록 상태를 확인합니다 (미등록 시 모뎀 재시작까지 시도)...")
            coordinator.recoverImsRegistration(subId, onSimsLoaded = { applySimList(it, silent = true) })
                .onSuccess { outcome ->
                    if (outcome.registered) publishSuccess(outcome.message)
                    else publishError(IllegalStateException(outcome.message))
                }
                .onFailure(::publishError)
        }
    }
    fun resetCarrierConfiguration() = runSimAction({ coordinator.resetCarrierConfiguration(it) }) {
        "선택한 유심의 CarrierConfig 오버라이드와 백업된 VoLTE 설정을 초기화했습니다."
    }
    fun resetAll() = runSimAction({ coordinator.resetAll(it) }) { "모든 CarrierConfig 및 네트워크 비트마스크 설정을 초기 상태로 되돌렸습니다." }

    private fun executeLteLock(subId: Int, mode: LteLockMode, forceWithoutIms: Boolean) = runBusy {
        coordinator.applyLteLock(subId, mode, forceWithoutIms)
            .onSuccess { publishSuccess(it); refreshSimsInternal(silent = true) }.onFailure(::publishError)
    }

    private fun runSimAction(action: suspend (Int) -> Result<Unit>, successMessage: () -> String) {
        val subId = _uiState.value.selectedSim?.subId ?: return
        runBusy { action(subId).onSuccess { publishSuccess(successMessage()); awaitImsRefresh() }.onFailure(::publishError) }
    }

    private suspend fun awaitImsRefresh() = coordinator.pollUntilImsRegistered({ _uiState.value.selectedSubId }) {
        applySimList(it, silent = true)
    }

    /** Keeps the status fresh after the buttons unlock, without blocking further actions. */
    private fun watchLateImsRegistration() {
        lateImsWatch?.cancel()
        lateImsWatch = viewModelScope.launch {
            coordinator.pollUntilImsRegistered(
                selectedSubId = { _uiState.value.selectedSubId },
                onSimsLoaded = { applySimList(it, silent = true) },
                attempts = LATE_IMS_ATTEMPTS,
                intervalMillis = LATE_IMS_INTERVAL_MILLIS,
            )
        }
    }

    private suspend fun refreshSimsInternal(silent: Boolean) =
        coordinator.loadActiveSims().onSuccess { applySimList(it, silent) }.onFailure { if (!silent) publishError(it) }

    private fun applySimList(list: List<SimStatus>, silent: Boolean) = _uiState.update { state ->
        val chosen = state.selectedSubId?.takeIf { id -> list.any { it.subId == id } } ?: list.firstOrNull()?.subId
        state.copy(
            sims = list, selectedSubId = chosen,
            setupConfig = withSimDefaults(state.setupConfig, list.firstOrNull { it.subId == chosen }),
            statusBanner = if (!silent && list.isEmpty()) "활성 유심(SIM/eSIM)을 찾지 못했습니다." else state.statusBanner,
        )
    }

    /** A missing SIM counts as unreadable, which keeps the LG U+ default. */
    private fun withSimDefaults(config: KoreaSetupConfig, sim: SimStatus?): KoreaSetupConfig {
        val recommended = KoreaSetupConfig.recommendedForSim(sim?.mcc.orEmpty(), sim?.mnc.orEmpty(), config)
        return recommended.copy(
            installLguDataApn = if (userSetDataApn) config.installLguDataApn else recommended.installLguDataApn,
            installImsApn = if (userSetImsApn) config.installImsApn else recommended.installImsApn,
            applyLguUserAgent = if (userSetUserAgent) config.applyLguUserAgent else recommended.applyLguUserAgent,
        )
    }

    private fun runBusy(action: suspend () -> Unit) {
        if (_uiState.value.isWorking) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true) }
            try { action() } finally { _uiState.update { it.copy(isWorking = false) } }
        }
    }

    private fun publishSuccess(msg: String) = _uiState.update {
        it.copy(statusBanner = msg, isErrorBanner = false, actionMessageId = it.actionMessageId + 1)
    }
    private fun publishError(err: Throwable) = _uiState.update {
        it.copy(
            statusBanner = err.message ?: "작업 중 오류가 발생했습니다.",
            isErrorBanner = true,
            actionMessageId = it.actionMessageId + 1,
        )
    }
    private companion object {
        const val LATE_IMS_ATTEMPTS = 36
        const val LATE_IMS_INTERVAL_MILLIS = 5_000L
    }

    class Factory(private val gateway: PixelLteGateway) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(gateway) as T
    }
}
