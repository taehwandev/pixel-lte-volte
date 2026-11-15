package dev.taehwan.pixellte.model

data class ApnApplyOutcome(
    val directDatabaseApplied: Boolean,
    val appliedCount: Int,
    val manualClipboardText: String,
    val detailMessage: String,
)
