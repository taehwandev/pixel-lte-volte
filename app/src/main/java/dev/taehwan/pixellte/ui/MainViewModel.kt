package dev.taehwan.pixellte.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.taehwan.pixellte.model.KoreaSetupConfig
import dev.taehwan.pixellte.model.LteLockMode
import dev.taehwan.pixellte.model.PixelLteGateway
import dev.taehwan.pixellte.model.SimStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(
    private val gateway: PixelLteGateway,
) : ViewModel() {
    private val coordinator = SimSetupCoordinator(gateway)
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
    fun selectSim(subId: Int) = _uiState.update { it.copy(selectedSubId = subId) }
    fun updateSetupConfig(transform: (KoreaSetupConfig) -> KoreaSetupConfig) =
        _uiState.update { it.copy(setupConfig = transform(it.setupConfig)) }
    fun refreshSims() { viewModelScope.launch { refreshSimsInternal(silent = false) } }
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
                            statusBanner = outcome.detailMessage, isErrorBanner = needsManual,
                            manualApnClipboardText = outcome.manualClipboardText, showManualApnFallback = needsManual,
                        )
                    }
                    awaitImsRefresh()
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

    fun restartIms() = runSimAction({ coordinator.restartIms(it) }) { "IMS 재등록을 요청했습니다. 등록 상태를 확인합니다..." }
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

    private suspend fun refreshSimsInternal(silent: Boolean) =
        coordinator.loadActiveSims().onSuccess { applySimList(it, silent) }.onFailure { if (!silent) publishError(it) }

    private fun applySimList(list: List<SimStatus>, silent: Boolean) = _uiState.update { state ->
        val chosen = state.selectedSubId?.takeIf { id -> list.any { it.subId == id } } ?: list.firstOrNull()?.subId
        state.copy(
            sims = list, selectedSubId = chosen,
            statusBanner = if (!silent && list.isEmpty()) "활성 유심(SIM/eSIM)을 찾지 못했습니다." else state.statusBanner,
        )
    }

    private fun runBusy(action: suspend () -> Unit) {
        if (_uiState.value.isWorking) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true) }
            try { action() } finally { _uiState.update { it.copy(isWorking = false) } }
        }
    }

    private fun publishSuccess(msg: String) = _uiState.update { it.copy(statusBanner = msg, isErrorBanner = false) }
    private fun publishError(err: Throwable) = _uiState.update { it.copy(statusBanner = err.message ?: "작업 중 오류가 발생했습니다.", isErrorBanner = true) }
    class Factory(private val gateway: PixelLteGateway) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(gateway) as T
    }
}
