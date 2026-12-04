package dev.taehwan.pixellte.telephony

/**
 * Chooses a single IMS re-registration trigger.
 *
 * Device evidence (Pixel 10 Pro XL, Android 17 beta DP11.261109.008, Shannon IMS): issuing both an
 * advanced-calling off/on bounce and `ITelephony.resetIms` de-registered IMS twice within ~3 s and
 * aborted every in-flight REGISTER. Exactly one trigger is issued per request:
 * - VoLTE switch off but wanted on → turning it on already starts registration; no extra reset.
 * - VoLTE switch on (or unreadable) → `resetIms` only; the bounce is kept as last-resort fallback.
 */
internal object ImsReregistrationStrategy {
    enum class Step { ENABLE_ADVANCED_CALLING, RESET_IMS, BOUNCE_ADVANCED_CALLING, NONE }

    fun choose(advancedCallingEnabled: Boolean?, wantVolteOn: Boolean): Step = when {
        advancedCallingEnabled == false && wantVolteOn -> Step.ENABLE_ADVANCED_CALLING
        advancedCallingEnabled == false -> Step.NONE
        else -> Step.RESET_IMS
    }

    fun describe(step: Step): String = when (step) {
        Step.ENABLE_ADVANCED_CALLING -> "꺼져 있던 VoLTE(4G 통화) 설정을 켜서 IMS 등록을 시작했습니다."
        Step.RESET_IMS -> "IMS 재등록(resetIms)을 1회 요청했습니다."
        Step.BOUNCE_ADVANCED_CALLING -> "resetIms를 사용할 수 없어 VoLTE 설정을 껐다 켜서 재등록을 요청했습니다."
        Step.NONE -> "VoLTE 설정이 꺼져 있어 IMS 재등록을 요청하지 않았습니다."
    }
}
