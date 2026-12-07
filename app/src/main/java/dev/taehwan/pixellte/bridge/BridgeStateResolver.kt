package dev.taehwan.pixellte.bridge

import dev.taehwan.pixellte.model.BridgeState

internal const val BRIDGE_LOST_DETAIL = "권한 브리지 연결이 끊겼어요. 1단계에서 다시 연결해 주세요."

/**
 * Combines the live bridge binder state with the last wireless/USB workflow state.
 *
 * The wireless and USB workflows publish READY once the bridge server starts and never
 * clear it. When the bridge server dies later (reboot, Wi-Fi change, wireless debugging
 * turned off), that READY is stale: only a live binder counts as connected.
 */
internal fun resolveBridgeState(
    connected: Boolean,
    wireless: BridgeState,
    usb: BridgeState?,
): BridgeState {
    if (connected) {
        return BridgeState(BridgeState.Phase.READY, "내장 권한 브리지 활성됨 (외부 Shizuku 불필요)")
    }
    val workflow = usb ?: wireless
    return if (workflow.isReady) {
        BridgeState(BridgeState.Phase.DISCONNECTED, BRIDGE_LOST_DETAIL)
    } else {
        workflow
    }
}
