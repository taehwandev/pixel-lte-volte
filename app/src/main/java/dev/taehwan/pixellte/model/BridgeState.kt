package dev.taehwan.pixellte.model

data class BridgeState(
    val phase: Phase = Phase.DISCONNECTED,
    val detail: String? = null,
    val usbBootstrapCommand: String? = null,
) {
    enum class Phase {
        DISCONNECTED,
        SEARCHING_PAIRING,
        WAITING_PAIRING_CODE,
        PAIRING,
        SEARCHING_CONNECT,
        STARTING_SERVER,
        WAITING_USB_ADB,
        READY,
        FAILED,
    }

    val isReady: Boolean get() = phase == Phase.READY
    val isBusy: Boolean
        get() = phase in setOf(
            Phase.SEARCHING_PAIRING,
            Phase.WAITING_PAIRING_CODE,
            Phase.PAIRING,
            Phase.SEARCHING_CONNECT,
            Phase.STARTING_SERVER,
            Phase.WAITING_USB_ADB,
        )
}
