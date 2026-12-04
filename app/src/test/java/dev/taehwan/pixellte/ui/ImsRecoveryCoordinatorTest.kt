package dev.taehwan.pixellte.ui

import dev.taehwan.pixellte.model.ApnApplyOutcome
import dev.taehwan.pixellte.model.BridgeState
import dev.taehwan.pixellte.model.ImsRecoveryOutcome
import dev.taehwan.pixellte.model.KoreaSetupConfig
import dev.taehwan.pixellte.model.LteLockMode
import dev.taehwan.pixellte.model.PixelLteGateway
import dev.taehwan.pixellte.model.SimStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ImsRecoveryCoordinatorTest {
    @Test
    fun softResetThatRegistersDoesNotRestartModem() = runTest {
        val gateway = RecoveryGateway(registerAfterLoads = 3)
        val outcome = SimSetupCoordinator(gateway).recoverImsRegistration(SUB_ID, {}).getOrThrow()

        assertEquals(ImsRecoveryOutcome.RegisteredAfterImsReset, outcome)
        assertEquals(1, gateway.imsResetCalls)
        assertEquals(0, gateway.modemRestartCalls)
    }

    @Test
    fun stuckRegisteringEscalatesToModemRestartOnce() = runTest {
        val gateway = RecoveryGateway(registerOnlyAfterModemRestart = true)
        val outcome = SimSetupCoordinator(gateway).recoverImsRegistration(SUB_ID, {}).getOrThrow()

        assertEquals(ImsRecoveryOutcome.RegisteredAfterModemRestart, outcome)
        assertEquals(1, gateway.imsResetCalls)
        assertEquals(1, gateway.modemRestartCalls)
    }

    @Test
    fun refusedModemRestartReportsReasonWithoutRegistering() = runTest {
        val gateway = RecoveryGateway(
            registerOnlyAfterModemRestart = true,
            modemFailure = IOException("통화 중이거나 통화 상태를 확인할 수 없어 모뎀 재시작을 건너뛰었습니다."),
        )
        val outcome = SimSetupCoordinator(gateway).recoverImsRegistration(SUB_ID, {}).getOrThrow()

        assertTrue(outcome is ImsRecoveryOutcome.ModemRestartSkipped)
        assertTrue(outcome.message.contains("통화 중"))
        assertEquals(false, outcome.registered)
    }

    @Test
    fun stalePreResetRegisteredSampleDoesNotMaskStuckRegistration() = runTest {
        // Registered for the first 2 polls (reset not yet applied), then stuck unregistered until modem restart.
        val gateway = RecoveryGateway(registeredUntilLoad = 2, registerOnlyAfterModemRestart = true)
        val outcome = SimSetupCoordinator(gateway).recoverImsRegistration(SUB_ID, {}).getOrThrow()

        assertEquals(ImsRecoveryOutcome.RegisteredAfterModemRestart, outcome)
        assertEquals(1, gateway.modemRestartCalls)
    }

    @Test
    fun resetThatNeverVisiblyDeregistersIsAcceptedAfterSettleWindow() = runTest {
        val gateway = RecoveryGateway(registerAfterLoads = 1)
        val outcome = SimSetupCoordinator(gateway).recoverImsRegistration(SUB_ID, {}).getOrThrow()

        assertEquals(ImsRecoveryOutcome.RegisteredAfterImsReset, outcome)
        assertEquals(SimSetupCoordinator.RESET_SETTLE_SECONDS, gateway.loadCount)
        assertEquals(0, gateway.modemRestartCalls)
    }

    @Test
    fun neverRegisteringReportsStillUnregistered() = runTest {
        val gateway = RecoveryGateway()
        val outcome = SimSetupCoordinator(gateway)
            .recoverImsRegistration(SUB_ID, {}, softWaitSeconds = 2, modemWaitSeconds = 2)
            .getOrThrow()

        assertEquals(ImsRecoveryOutcome.StillUnregistered, outcome)
        assertEquals(1, gateway.modemRestartCalls)
    }

    @Test
    fun imsResetFailureIsPropagatedAndSkipsModem() = runTest {
        val gateway = RecoveryGateway(imsResetFailure = IOException("bridge down"))
        val result = SimSetupCoordinator(gateway).recoverImsRegistration(SUB_ID, {})

        assertTrue(result.isFailure)
        assertEquals(0, gateway.modemRestartCalls)
    }

    private companion object {
        const val SUB_ID = 9
    }
}

private class RecoveryGateway(
    private val registerAfterLoads: Int = Int.MAX_VALUE,
    private val registeredUntilLoad: Int = 0,
    private val registerOnlyAfterModemRestart: Boolean = false,
    private val modemFailure: Throwable? = null,
    private val imsResetFailure: Throwable? = null,
) : PixelLteGateway {
    override val bridgeState: StateFlow<BridgeState> = MutableStateFlow(BridgeState())
    var imsResetCalls = 0
    var modemRestartCalls = 0
    private var loads = 0
    val loadCount: Int get() = loads

    override fun startWirelessPairingAndConnect() = Unit
    override fun connectExistingWirelessDebugging() = Unit
    override fun startUsbBootstrapWait() = Unit
    override fun cancelConnectionAttempt() = Unit

    override suspend fun loadActiveSims(): Result<List<SimStatus>> {
        loads++
        val registered = if (loads <= registeredUntilLoad) {
            true
        } else if (registerOnlyAfterModemRestart) {
            modemRestartCalls > 0 && modemFailure == null
        } else {
            loads >= registerAfterLoads
        }
        return Result.success(listOf(sim(registered)))
    }

    override suspend fun restartImsRegistration(subId: Int): Result<Unit> {
        imsResetCalls++
        return imsResetFailure?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    override suspend fun restartModem(subId: Int): Result<Unit> {
        modemRestartCalls++
        return modemFailure?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    override suspend fun applyKoreaVolteAndApn(subId: Int, config: KoreaSetupConfig): Result<ApnApplyOutcome> =
        Result.success(ApnApplyOutcome(true, 0, "", ""))

    override suspend fun applyLteLock(subId: Int, mode: LteLockMode, forceWithoutIms: Boolean): Result<String> =
        Result.success("")

    override suspend fun applyCustomCarrierOverride(subId: Int, carrierName: String?, imsUserAgent: String?): Result<String> =
        Result.success("")

    override suspend fun resetCarrierConfiguration(subId: Int): Result<Unit> = Result.success(Unit)
    override suspend fun resetAllOverrides(subId: Int): Result<Unit> = Result.success(Unit)

    private fun sim(registered: Boolean) = SimStatus(
        subId = 9,
        slotIndex = 0,
        displayName = "KT",
        carrierName = "KT",
        mcc = "450",
        mnc = "08",
        imsRegistered = registered,
        volteEnabledByConfig = true,
        persistentVolteOptIn = false,
        persistentBackupAvailable = false,
        fiveGDisabledByConfig = false,
        hardLteOnlyLocked = false,
        networkBackupAvailable = false,
        currentUserAgent = "",
    )
}
