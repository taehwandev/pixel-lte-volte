package dev.taehwan.pixellte.ui

import dev.taehwan.pixellte.model.ApnApplyOutcome
import dev.taehwan.pixellte.model.BridgeState
import dev.taehwan.pixellte.model.KoreaSetupConfig
import dev.taehwan.pixellte.model.LteLockMode
import dev.taehwan.pixellte.model.PixelLteGateway
import dev.taehwan.pixellte.model.SimStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsSimsOnReadyAndKeepsLgApnsDefaultOnAcrossSims() = runTest {
        val fake = FakeGateway()
        val vm = MainViewModel(fake)
        fake.emitBridge(BridgeState(phase = BridgeState.Phase.READY))

        assertEquals(2, vm.uiState.value.sims.size)
        assertTrue(vm.uiState.value.setupConfig.installLguDataApn)
        assertTrue(vm.uiState.value.setupConfig.installImsApn)
        assertTrue(vm.uiState.value.setupConfig.applyLguUserAgent)

        vm.requestLteLock(LteLockMode.HARD_LTE_ONLY)
        assertTrue(vm.uiState.value.showForceHardLteDialog)
        assertFalse(fake.hardLteCalled)

        vm.confirmForceHardLteLock()
        assertFalse(vm.uiState.value.showForceHardLteDialog)
        assertTrue(fake.hardLteCalled)

        // Switching to KT (450/08) keeps LG U+ APNs and User-Agent enabled by default
        vm.selectSim(9)
        val ktConfig = vm.uiState.value.setupConfig
        assertTrue(ktConfig.enableVolte)
        assertTrue(ktConfig.installLguDataApn)
        assertTrue(ktConfig.installImsApn)
        assertTrue(ktConfig.applyLguUserAgent)
    }
}

private class FakeGateway : PixelLteGateway {
    private val _bridge = MutableStateFlow(BridgeState())
    override val bridgeState: StateFlow<BridgeState> = _bridge
    var hardLteCalled = false

    fun emitBridge(state: BridgeState) {
        _bridge.value = state
    }

    override fun startWirelessPairingAndConnect() = Unit
    override fun connectExistingWirelessDebugging() = Unit
    override fun startUsbBootstrapWait() = Unit
    override fun cancelConnectionAttempt() = Unit

    override suspend fun loadActiveSims(): Result<List<SimStatus>> = Result.success(
        listOf(
            SimStatus(
                subId = 1,
                slotIndex = 0,
                displayName = "LG U+",
                carrierName = "LG U+",
                mcc = "450",
                mnc = "06",
                imsRegistered = false,
                volteEnabledByConfig = false,
                persistentVolteOptIn = false,
                persistentBackupAvailable = false,
                fiveGDisabledByConfig = false,
                hardLteOnlyLocked = false,
                networkBackupAvailable = false,
                currentUserAgent = "",
            ),
            SimStatus(
                subId = 9,
                slotIndex = 1,
                displayName = "KT",
                carrierName = "KT",
                mcc = "450",
                mnc = "08",
                imsRegistered = false,
                volteEnabledByConfig = false,
                persistentVolteOptIn = false,
                persistentBackupAvailable = false,
                fiveGDisabledByConfig = false,
                hardLteOnlyLocked = false,
                networkBackupAvailable = false,
                currentUserAgent = "",
            ),
        ),
    )

    override suspend fun applyKoreaVolteAndApn(
        subId: Int,
        config: KoreaSetupConfig,
    ): Result<ApnApplyOutcome> = Result.success(
        ApnApplyOutcome(true, 2, "guide", "적용됨"),
    )

    override suspend fun applyLteLock(
        subId: Int,
        mode: LteLockMode,
        forceWithoutIms: Boolean,
    ): Result<String> {
        if (mode == LteLockMode.HARD_LTE_ONLY && forceWithoutIms) hardLteCalled = true
        return Result.success("LTE 고정 완료")
    }

    override suspend fun restartImsRegistration(subId: Int): Result<Unit> = Result.success(Unit)
    override suspend fun resetAllOverrides(subId: Int): Result<Unit> = Result.success(Unit)
}
