package dev.taehwan.pixellte.ui

import dev.taehwan.pixellte.model.ApnApplyOutcome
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

    suspend fun restartIms(subId: Int): Result<Unit> = gateway.restartImsRegistration(subId)

    suspend fun resetCarrierConfiguration(subId: Int): Result<Unit> = gateway.resetCarrierConfiguration(subId)

    suspend fun resetAll(subId: Int): Result<Unit> = gateway.resetAllOverrides(subId)

    suspend fun pollUntilImsRegistered(
        selectedSubId: () -> Int?,
        onSimsLoaded: (List<SimStatus>) -> Unit,
    ) {
        repeat(10) {
            delay(1_000L)
            val list = gateway.loadActiveSims().getOrNull() ?: return@repeat
            onSimsLoaded(list)
            val activeId = selectedSubId() ?: list.firstOrNull()?.subId
            if (list.firstOrNull { it.subId == activeId }?.imsRegistered == true) return
        }
    }
}
