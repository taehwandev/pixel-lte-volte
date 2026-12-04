package dev.taehwan.pixellte.model

import kotlinx.coroutines.flow.StateFlow

interface PixelLteGateway {
    val bridgeState: StateFlow<BridgeState>

    fun startWirelessPairingAndConnect()

    fun connectExistingWirelessDebugging()

    fun startUsbBootstrapWait()

    fun cancelConnectionAttempt()

    suspend fun loadActiveSims(): Result<List<SimStatus>>

    suspend fun applyKoreaVolteAndApn(
        subId: Int,
        config: KoreaSetupConfig,
    ): Result<ApnApplyOutcome>

    suspend fun applyLteLock(
        subId: Int,
        mode: LteLockMode,
        forceWithoutIms: Boolean = false,
    ): Result<String>

    suspend fun applyCustomCarrierOverride(
        subId: Int,
        carrierName: String? = null,
        imsUserAgent: String? = null,
    ): Result<String>

    suspend fun restartImsRegistration(subId: Int): Result<Unit>

    /** Escalation when a soft IMS reset did not register: modem restart (refused during calls). */
    suspend fun restartModem(subId: Int): Result<Unit>

    suspend fun resetCarrierConfiguration(subId: Int): Result<Unit>

    suspend fun resetAllOverrides(subId: Int): Result<Unit>
}
