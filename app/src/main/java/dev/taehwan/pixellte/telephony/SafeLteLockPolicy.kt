package dev.taehwan.pixellte.telephony

import dev.taehwan.pixellte.model.LteLockMode

object SafeLteLockPolicy {
    const val BITMASK_LTE: Long = 1L shl (13 - 1) // 4096L
    const val BITMASK_LTE_CA: Long = 1L shl (19 - 1) // 262144L
    const val BITMASK_NR: Long = 1L shl (20 - 1) // 524288L
    const val BITMASK_LTE_ONLY: Long = BITMASK_LTE or BITMASK_LTE_CA // 266240L

    const val BITMASK_LEGACY_VOICE_FALLBACK: Long =
        (1L shl 0) or // GPRS
            (1L shl 1) or // EDGE
            (1L shl 2) or // UMTS
            (1L shl 7) or // HSDPA
            (1L shl 8) or // HSUPA
            (1L shl 9) or // HSPA
            (1L shl 14) or // HSPAP
            (1L shl 15) // GSM

    const val BITMASK_DEFAULT_ALL_RATS: Long =
        BITMASK_LEGACY_VOICE_FALLBACK or BITMASK_LTE_ONLY or BITMASK_NR

    sealed interface Decision {
        data class AllowSoftDisable5g(val summary: String) : Decision
        data class AllowBitmaskWrite(val targetBitmask: Long, val summary: String) : Decision
        data class BlockedImsRequired(val reason: String) : Decision
    }

    fun isHardLteOnly(bitmask: Long): Boolean =
        bitmask != 0L &&
            (bitmask and BITMASK_LTE_ONLY) != 0L &&
            (bitmask and BITMASK_NR) == 0L &&
            (bitmask and BITMASK_LEGACY_VOICE_FALLBACK) == 0L

    fun evaluate(
        mode: LteLockMode,
        imsRegistered: Boolean,
        forceWithoutIms: Boolean,
        savedOriginalBitmask: Long?,
    ): Decision = when (mode) {
        LteLockMode.SOFT_DISABLE_5G -> Decision.AllowSoftDisable5g(
            summary = "5G(NR)를 비활성화하여 안전하게 LTE 우선 모드로 전환했습니다 (음성 폴백 유지).",
        )
        LteLockMode.HARD_LTE_ONLY -> {
            if (!imsRegistered && !forceWithoutIms) {
                Decision.BlockedImsRequired(
                    reason = "현재 VoLTE(IMS)가 미등록 상태입니다. LG U+ 등 한국 통신사에서 IMS 등록 전에 " +
                        "LTE 전용 하드 고정을 걸면 전화 수·발신이 완전히 차단될 수 있습니다. 먼저 2단계 " +
                        "[한국 VoLTE + LG U+ APN 원탭 적용] 후 IMS가 [등록됨]으로 바뀐 뒤 적용해 주세요.",
                )
            } else {
                Decision.AllowBitmaskWrite(
                    targetBitmask = BITMASK_LTE_ONLY,
                    summary = if (imsRegistered) {
                        "VoLTE(IMS) 등록 확인 후 LTE 전용(LTE/LTE+) 하드 고정을 적용했습니다 (재부팅 후에도 유지)."
                    } else {
                        "주의: IMS 미등록 상태에서 강제로 LTE 전용 하드 고정을 적용했습니다."
                    },
                )
            }
        }
        LteLockMode.RESTORE_ORIGINAL -> {
            val target = savedOriginalBitmask ?: BITMASK_DEFAULT_ALL_RATS
            Decision.AllowBitmaskWrite(
                targetBitmask = target,
                summary = if (savedOriginalBitmask != null) {
                    "백업해 둔 원래 네트워크 유형 비트마스크로 복구했습니다."
                } else {
                    "기본 전체 네트워크(5G/LTE/3G) 허용 상태로 복구했습니다."
                },
            )
        }
    }
}
