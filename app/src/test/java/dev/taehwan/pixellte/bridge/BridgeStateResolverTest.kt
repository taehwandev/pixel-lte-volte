package dev.taehwan.pixellte.bridge

import dev.taehwan.pixellte.model.BridgeState
import org.junit.Assert.assertEquals
import org.junit.Test

class BridgeStateResolverTest {
    private val wirelessReady = BridgeState(BridgeState.Phase.READY, "내장 무선 ADB 권한 브리지 연결 완료")

    @Test
    fun liveBinderIsReady() {
        val state = resolveBridgeState(connected = true, wireless = BridgeState(), usb = null)
        assertEquals(BridgeState.Phase.READY, state.phase)
    }

    @Test
    fun staleWirelessReadyAfterBridgeDeathIsDisconnected() {
        val state = resolveBridgeState(connected = false, wireless = wirelessReady, usb = null)
        assertEquals(BridgeState.Phase.DISCONNECTED, state.phase)
        assertEquals(BRIDGE_LOST_DETAIL, state.detail)
    }

    @Test
    fun staleUsbReadyAfterBridgeDeathIsDisconnected() {
        val usbReady = BridgeState(BridgeState.Phase.READY)
        val state = resolveBridgeState(connected = false, wireless = BridgeState(), usb = usbReady)
        assertEquals(BridgeState.Phase.DISCONNECTED, state.phase)
    }

    @Test
    fun inProgressWorkflowStatesPassThrough() {
        val pairing = BridgeState(BridgeState.Phase.WAITING_PAIRING_CODE, "코드 입력")
        assertEquals(pairing, resolveBridgeState(connected = false, wireless = pairing, usb = null))

        val usbWait = BridgeState(BridgeState.Phase.WAITING_USB_ADB, usbBootstrapCommand = "adb shell ...")
        assertEquals(usbWait, resolveBridgeState(connected = false, wireless = wirelessReady, usb = usbWait))

        val failed = BridgeState(BridgeState.Phase.FAILED, "실패")
        assertEquals(failed, resolveBridgeState(connected = false, wireless = failed, usb = null))
    }
}
