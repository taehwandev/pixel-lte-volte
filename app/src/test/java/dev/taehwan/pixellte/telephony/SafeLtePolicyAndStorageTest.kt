package dev.taehwan.pixellte.telephony

import dev.taehwan.pixellte.model.LteLockMode
import dev.taehwan.pixellte.model.SimStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SafeLtePolicyAndStorageTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun blocksHardLteOnlyWhenImsIsUnregisteredUnlessForced() {
        val blocked = SafeLteLockPolicy.evaluate(
            mode = LteLockMode.HARD_LTE_ONLY,
            imsRegistered = false,
            forceWithoutIms = false,
            savedOriginalBitmask = null,
        )
        assertTrue(blocked is SafeLteLockPolicy.Decision.BlockedImsRequired)

        val forced = SafeLteLockPolicy.evaluate(
            mode = LteLockMode.HARD_LTE_ONLY,
            imsRegistered = false,
            forceWithoutIms = true,
            savedOriginalBitmask = null,
        )
        assertTrue(forced is SafeLteLockPolicy.Decision.AllowBitmaskWrite)

        val safeRegistered = SafeLteLockPolicy.evaluate(
            mode = LteLockMode.HARD_LTE_ONLY,
            imsRegistered = true,
            forceWithoutIms = false,
            savedOriginalBitmask = null,
        ) as SafeLteLockPolicy.Decision.AllowBitmaskWrite
        assertEquals(SafeLteLockPolicy.BITMASK_LTE_ONLY, safeRegistered.targetBitmask)
        assertTrue(SafeLteLockPolicy.isHardLteOnly(SafeLteLockPolicy.BITMASK_LTE_ONLY))
        assertFalse(SafeLteLockPolicy.isHardLteOnly(SafeLteLockPolicy.BITMASK_DEFAULT_ALL_RATS))
    }

    @Test
    fun preservesFirstOriginalBitmaskAcrossRepeatedWritesAndRestoresCleanly() {
        val store = TelephonyBackupStore(tempFolder.newFolder("backup"))
        val original = SafeLteLockPolicy.BITMASK_DEFAULT_ALL_RATS
        store.saveOriginalNetworkBitmaskIfAbsent(subId = 2, currentBitmask = original)
        store.saveOriginalNetworkBitmaskIfAbsent(subId = 2, currentBitmask = SafeLteLockPolicy.BITMASK_LTE_ONLY)

        assertEquals(original, store.readOriginalNetworkBitmask(2))
        val restoreDecision = SafeLteLockPolicy.evaluate(
            mode = LteLockMode.RESTORE_ORIGINAL,
            imsRegistered = true,
            forceWithoutIms = false,
            savedOriginalBitmask = store.readOriginalNetworkBitmask(2),
        ) as SafeLteLockPolicy.Decision.AllowBitmaskWrite
        assertEquals(original, restoreDecision.targetBitmask)

        store.clearNetworkBitmask(2)
        assertNull(store.readOriginalNetworkBitmask(2))
    }

    @Test
    fun roundTripsKoreanSimStatusListWithoutAndroidJsonDependency() {
        val sample = listOf(
            SimStatus(
                subId = 3,
                slotIndex = 0,
                displayName = "LG U+ 알뜰폰",
                carrierName = "LG U+",
                mcc = "450",
                mnc = "06",
                imsRegistered = true,
                volteEnabledByConfig = true,
                persistentVolteOptIn = false,
                persistentBackupAvailable = false,
                fiveGDisabledByConfig = true,
                hardLteOnlyLocked = false,
                networkBackupAvailable = true,
                currentUserAgent = "TTA-VoLTE/3.0 GB17L/T1B1.220819.007 Device-Type/Android_Phone OMD",
                carrierNameOverride = "LG U+",
            ),
        )
        val encoded = SimJsonCodec.encodeList(sample)
        val decoded = SimJsonCodec.decodeList(encoded)
        assertEquals(sample, decoded)
    }

    @Test
    fun persistsAndClearsMergedCarrierOverrideState() {
        val store = TelephonyBackupStore(tempFolder.newFolder("overrides"))
        store.updateCarrierOverrideState(subId = 5) {
            it.copy(enableVolte = true, unlockApn = true, imsUserAgent = "TTA-VoLTE/3.0")
        }
        val afterCarrierName = store.updateCarrierOverrideState(subId = 5) {
            it.copy(carrierName = "LG U+", disable5g = true)
        }
        assertTrue(afterCarrierName.enableVolte)
        assertTrue(afterCarrierName.unlockApn)
        assertTrue(afterCarrierName.disable5g)
        assertEquals("TTA-VoLTE/3.0", afterCarrierName.imsUserAgent)
        assertEquals("LG U+", afterCarrierName.carrierName)

        store.clearCarrierOverrideState(subId = 5)
        val cleared = store.readCarrierOverrideState(subId = 5)
        assertFalse(cleared.enableVolte)
        assertFalse(cleared.disable5g)
        assertNull(cleared.carrierName)
        assertNull(cleared.imsUserAgent)
    }
}
