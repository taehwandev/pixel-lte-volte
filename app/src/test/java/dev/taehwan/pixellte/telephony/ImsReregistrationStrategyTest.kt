package dev.taehwan.pixellte.telephony

import dev.taehwan.pixellte.telephony.ImsReregistrationStrategy.Step
import org.junit.Assert.assertEquals
import org.junit.Test

class ImsReregistrationStrategyTest {
    @Test
    fun volteSwitchOnUsesSingleResetImsNotBounce() {
        assertEquals(Step.RESET_IMS, ImsReregistrationStrategy.choose(advancedCallingEnabled = true, wantVolteOn = true))
    }

    @Test
    fun volteSwitchOffAndWantedOnOnlyEnablesSwitch() {
        assertEquals(
            Step.ENABLE_ADVANCED_CALLING,
            ImsReregistrationStrategy.choose(advancedCallingEnabled = false, wantVolteOn = true),
        )
    }

    @Test
    fun volteSwitchOffAndNotWantedDoesNothing() {
        assertEquals(Step.NONE, ImsReregistrationStrategy.choose(advancedCallingEnabled = false, wantVolteOn = false))
    }

    @Test
    fun unreadableSwitchFallsBackToResetIms() {
        assertEquals(Step.RESET_IMS, ImsReregistrationStrategy.choose(advancedCallingEnabled = null, wantVolteOn = true))
        assertEquals(Step.RESET_IMS, ImsReregistrationStrategy.choose(advancedCallingEnabled = null, wantVolteOn = false))
    }
}
