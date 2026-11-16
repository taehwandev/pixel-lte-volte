package dev.taehwan.pixellte.model

data class SimStatus(
    val subId: Int,
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
    val mcc: String,
    val mnc: String,
    val imsRegistered: Boolean,
    val volteEnabledByConfig: Boolean,
    val persistentVolteOptIn: Boolean,
    val persistentBackupAvailable: Boolean,
    val fiveGDisabledByConfig: Boolean,
    val hardLteOnlyLocked: Boolean,
    val networkBackupAvailable: Boolean,
    val currentUserAgent: String,
    val carrierNameOverride: String = "",
)
