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
    fun loadsSimsOnReadyAndAppliesLteLockAndCarrierOverrides() = runTest {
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

        // Switching to KT (450/08) keeps the LG U+ defaults on and preserves user-unchecked boxes
        vm.updateSetupConfig { it.copy(installImsApn = false) }
        vm.selectSim(9)
        val ktConfig = vm.uiState.value.setupConfig
        assertTrue(ktConfig.enableVolte)
        assertTrue(ktConfig.installLguDataApn)
        assertFalse(ktConfig.installImsApn)
        assertTrue(ktConfig.applyLguUserAgent)

        val msgBefore = vm.uiState.value.actionMessageId
        vm.applyCustomCarrierName("LG U+")
        assertEquals("LG U+", fake.lastCarrierName)
        assertTrue(vm.uiState.value.actionMessageId > msgBefore)

        vm.applyCustomUserAgent("TTA-VoLTE/3.0")
        testScheduler.advanceUntilIdle()
        assertEquals("TTA-VoLTE/3.0", fake.lastUserAgent)

        vm.resetCarrierConfiguration()
        testScheduler.advanceUntilIdle()
        assertTrue(fake.resetCarrierCalled)
    }

    @Test
    fun selectsLguDefaultsForLguSim() = assertLguDefaults(listOf(sim("06")), expected = true)

    @Test
    fun selectsLguDefaultsForKtSim() = assertLguDefaults(listOf(sim("08")), expected = true)

    @Test
    fun selectsLguDefaultsForSktSim() = assertLguDefaults(listOf(sim("05")), expected = true)

    @Test
    fun selectsLguDefaultsWhenNoSimCanBeRead() = assertLguDefaults(emptyList(), expected = true)

    @Test
    fun keepsLguDefaultsOnWhenUnreadSimLaterReadsAsKt() = runTest {
        val fake = FakeGateway().apply { sims = emptyList() }
        val vm = MainViewModel(fake)
        fake.emitBridge(BridgeState(phase = BridgeState.Phase.READY))
        assertLguFlags(vm, dataApn = true, imsApn = true, userAgent = true)

        fake.sims = listOf(sim("08"))
        vm.refreshSims()
        assertLguFlags(vm, dataApn = true, imsApn = true, userAgent = true)
    }

    @Test
    fun keepsUserChangedBoxesAcrossLoadRefreshAndSimSwitch() = runTest {
        val fake = FakeGateway().apply { sims = emptyList() }
        val vm = MainViewModel(fake)
        vm.updateSetupConfig { it.copy(installImsApn = false) }
        fake.emitBridge(BridgeState(phase = BridgeState.Phase.READY))
        assertLguFlags(vm, dataApn = true, imsApn = false, userAgent = true)

        fake.sims = listOf(sim("06", subId = 1), sim("08", subId = 9))
        vm.refreshSims()
        vm.selectSim(9)
        assertLguFlags(vm, dataApn = true, imsApn = false, userAgent = true)

        vm.updateSetupConfig { it.copy(applyLguUserAgent = false) }
        vm.refreshSims()
        vm.refreshSimsOnResume()
        assertLguFlags(vm, dataApn = true, imsApn = false, userAgent = false)
        vm.selectSim(1)
        assertLguFlags(vm, dataApn = true, imsApn = false, userAgent = false)
        vm.selectSim(9)
        assertLguFlags(vm, dataApn = true, imsApn = false, userAgent = false)
    }

    private fun assertLguDefaults(sims: List<SimStatus>, expected: Boolean) = runTest {
        val fake = FakeGateway().also { it.sims = sims }
        val vm = MainViewModel(fake)
        fake.emitBridge(BridgeState(phase = BridgeState.Phase.READY))
        assertLguFlags(vm, dataApn = expected, imsApn = expected, userAgent = expected)
    }

    private fun assertLguFlags(vm: MainViewModel, dataApn: Boolean, imsApn: Boolean, userAgent: Boolean) {
        val config = vm.uiState.value.setupConfig
        assertEquals(dataApn, config.installLguDataApn)
        assertEquals(imsApn, config.installImsApn)
        assertEquals(userAgent, config.applyLguUserAgent)
    }

    @Test
    fun showsImsRegistrationThatArrivesLongAfterApplyAndOnResume() = runTest {
        val fake = FakeGateway()
        val vm = MainViewModel(fake)
        fake.emitBridge(BridgeState(phase = BridgeState.Phase.READY))

        vm.applyKoreaSetup()
        testScheduler.advanceTimeBy(60_000L)
        assertFalse(vm.uiState.value.isWorking)
        fake.imsRegistered = true
        testScheduler.advanceTimeBy(6_000L)
        assertTrue(vm.uiState.value.selectedSim?.imsRegistered == true)

        fake.imsRegistered = false
        vm.refreshSimsOnResume()
        assertFalse(vm.uiState.value.selectedSim?.imsRegistered == true)
    }
}

private fun sim(mnc: String, subId: Int = 1) = SimStatus(
    subId = subId,
    slotIndex = 0,
    displayName = "SIM $mnc",
    carrierName = "SIM $mnc",
    mcc = "450",
    mnc = mnc,
    imsRegistered = false,
    volteEnabledByConfig = false,
    persistentVolteOptIn = false,
    persistentBackupAvailable = false,
    fiveGDisabledByConfig = false,
    hardLteOnlyLocked = false,
    networkBackupAvailable = false,
    currentUserAgent = "",
)

private class FakeGateway : PixelLteGateway {
    private val _bridge = MutableStateFlow(BridgeState())
    override val bridgeState: StateFlow<BridgeState> = _bridge
    var hardLteCalled = false
    var lastCarrierName: String? = null
    var lastUserAgent: String? = null
    var resetCarrierCalled = false
    var imsRegistered = false

    fun emitBridge(state: BridgeState) {
        _bridge.value = state
    }

    override fun startWirelessPairingAndConnect() = Unit
    override fun connectExistingWirelessDebugging() = Unit
    override fun startUsbBootstrapWait() = Unit
    override fun cancelConnectionAttempt() = Unit

    var sims = listOf(sim("06", subId = 1), sim("08", subId = 9))

    override suspend fun loadActiveSims(): Result<List<SimStatus>> =
        Result.success(sims.map { it.copy(imsRegistered = imsRegistered) })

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

    override suspend fun applyCustomCarrierOverride(
        subId: Int,
        carrierName: String?,
        imsUserAgent: String?,
    ): Result<String> {
        if (carrierName != null) lastCarrierName = carrierName
        if (imsUserAgent != null) lastUserAgent = imsUserAgent
        return Result.success("커스텀 오버라이드 적용 완료")
    }

    override suspend fun restartImsRegistration(subId: Int): Result<Unit> = Result.success(Unit)
    override suspend fun restartModem(subId: Int): Result<Unit> = Result.success(Unit)
    override suspend fun resetCarrierConfiguration(subId: Int): Result<Unit> {
        resetCarrierCalled = true
        return Result.success(Unit)
    }
    override suspend fun resetAllOverrides(subId: Int): Result<Unit> = Result.success(Unit)
}
