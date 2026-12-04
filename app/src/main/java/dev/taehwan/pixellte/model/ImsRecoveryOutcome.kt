package dev.taehwan.pixellte.model

/** Result of the user-triggered IMS re-registration flow (soft reset, then modem restart escalation). */
sealed interface ImsRecoveryOutcome {
    val message: String
    val registered: Boolean

    data object RegisteredAfterImsReset : ImsRecoveryOutcome {
        override val message = "IMS 등록 완료 (IMS 재등록 요청으로 회복)."
        override val registered = true
    }

    data object RegisteredAfterModemRestart : ImsRecoveryOutcome {
        override val message = "IMS 등록 완료 (IMS 재등록이 멈춰 있어 모뎀 재시작으로 회복)."
        override val registered = true
    }

    data class ModemRestartSkipped(val reason: String) : ImsRecoveryOutcome {
        override val message = "IMS가 아직 미등록입니다. $reason"
        override val registered = false
    }

    data object StillUnregistered : ImsRecoveryOutcome {
        override val message =
            "모뎀 재시작 후에도 IMS가 미등록입니다. 유심/요금제의 VoLTE 지원, IMS APN, 통신사 망 상태를 확인해 주세요."
        override val registered = false
    }
}
