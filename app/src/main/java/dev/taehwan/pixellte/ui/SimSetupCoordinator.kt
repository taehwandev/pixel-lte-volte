package dev.taehwan.pixellte.ui

import dev.taehwan.pixellte.model.ApnApplyOutcome
import dev.taehwan.pixellte.model.ImsRecoveryOutcome
import dev.taehwan.pixellte.model.KoreaSetupConfig
import dev.taehwan.pixellte.model.LteLockMode
import dev.taehwan.pixellte.model.PixelLteGateway
import dev.taehwan.pixellte.model.SimStatus
import kotlinx.coroutines.delay

internal class SimSetupCoordinator(private val gateway: PixelLteGateway) {
    suspend fun loadActiveSims(): Result<List<SimStatus>> = gateway.loadActiveSims()

    suspend fun applyKoreaSetup(subId: Int, config: KoreaSetupConfig): Result<ApnApplyOutcome> =
        gateway.applyKoreaVolteAndApn(subId, config)

    suspend fun applyLteLock(
        subId: Int,
        mode: LteLockMode,
        forceWithoutIms: Boolean,
    ): Result<String> = gateway.applyLteLock(subId, mode, forceWithoutIms)

    suspend fun applyCustomCarrierOverride(
        subId: Int,
        carrierName: String? = null,
        imsUserAgent: String? = null,
    ): Result<String> = gateway.applyCustomCarrierOverride(subId, carrierName, imsUserAgent)

    suspend fun resetCarrierConfiguration(subId: Int): Result<Unit> = gateway.resetCarrierConfiguration(subId)

    suspend fun resetAll(subId: Int): Result<Unit> = gateway.resetAllOverrides(subId)

    /**
     * User-triggered recovery. A single soft IMS reset first; if IMS is still not REGISTERED after
     * [softWaitSeconds], escalate to a modem restart (the only action that cleared the post-OTA
     * IMS_REGISTERING stall on Android 17 beta) and wait up to [modemWaitSeconds].
     */
    suspend fun recoverImsRegistration(
        subId: Int,
        onSimsLoaded: (List<SimStatus>) -> Unit,
        softWaitSeconds: Int = SOFT_RESET_WAIT_SECONDS,
        modemWaitSeconds: Int = MODEM_RESTART_WAIT_SECONDS,
    ): Result<ImsRecoveryOutcome> {
        gateway.restartImsRegistration(subId).onFailure { return Result.failure(it) }
        if (pollImsRegistered(subId, softWaitSeconds, onSimsLoaded)) {
            return Result.success(ImsRecoveryOutcome.RegisteredAfterImsReset)
        }
        gateway.restartModem(subId).onFailure { failure ->
            val reason = failure.message ?: "모뎀 재시작을 요청하지 못했습니다. 비행기 모드를 껐다 켜 주세요."
            return Result.success(ImsRecoveryOutcome.ModemRestartSkipped(reason))
        }
        val registered = pollImsRegistered(subId, modemWaitSeconds, onSimsLoaded)
        return Result.success(
            if (registered) ImsRecoveryOutcome.RegisteredAfterModemRestart else ImsRecoveryOutcome.StillUnregistered,
        )
    }

    /**
     * `resetIms` / `rebootModem` take effect ~2.5–3 s after the call returns (device log: request →
     * Shannon `turnOff VoLTE service` +2.5 s). A "registered" sample is only trusted once a
     * de-registration was observed or [settleSeconds] elapsed, so a stale pre-reset REGISTERED
     * state cannot mask a stuck IMS_REGISTERING and skip the modem escalation.
     */
    private suspend fun pollImsRegistered(
        subId: Int,
        seconds: Int,
        onSimsLoaded: (List<SimStatus>) -> Unit,
        settleSeconds: Int = RESET_SETTLE_SECONDS,
    ): Boolean {
        var sawUnregistered = false
        for (elapsed in 1..seconds) {
            delay(1_000L)
            val list = gateway.loadActiveSims().getOrNull()
            if (list == null) {
                sawUnregistered = true
                continue
            }
            onSimsLoaded(list)
            val registered = list.firstOrNull { it.subId == subId }?.imsRegistered == true
            if (!registered) sawUnregistered = true
            if (registered && (sawUnregistered || elapsed >= settleSeconds)) return true
        }
        return false
    }

    suspend fun pollUntilImsRegistered(
        selectedSubId: () -> Int?,
        attempts: Int = 10,
        intervalMillis: Long = 1_000L,
        onSimsLoaded: (List<SimStatus>) -> Unit,
    ) {
        repeat(attempts) {
            delay(intervalMillis)
            val list = gateway.loadActiveSims().getOrNull() ?: return@repeat
            onSimsLoaded(list)
            val activeId = selectedSubId() ?: list.firstOrNull()?.subId
            if (list.firstOrNull { it.subId == activeId }?.imsRegistered == true) return
        }
    }

    companion object {
        const val SOFT_RESET_WAIT_SECONDS = 20
        const val MODEM_RESTART_WAIT_SECONDS = 45
        const val RESET_SETTLE_SECONDS = 8
    }
}
