package dev.taehwan.pixellte.telephony

import dev.taehwan.pixellte.bridge.BridgeConstants
import dev.taehwan.pixellte.model.KoreaSetupConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApnAndCarrierOverrideTest {
    @Test
    fun buildsLgUplusDataAndImsApnWithDetectedSimMccMnc() {
        val config = KoreaSetupConfig(
            installLguDataApn = true,
            installImsApn = true,
            useDetectedSimMccMnc = true,
        )
        val entries = ApnPresetBuilder.buildEntries(config, detectedMcc = "450", detectedMnc = "06")
        assertEquals(2, entries.size)

        val dataApn = entries[0]
        assertEquals("internet.lguplus.co.kr", dataApn["apn"])
        assertEquals("http://omammsc.uplus.co.kr:9084", dataApn["mmsc"])
        assertEquals("9084", dataApn["mmsport"])
        assertEquals("45006", dataApn["numeric"])
        assertEquals("default,supl,mms", dataApn["type"])
        assertEquals("IPV4V6", dataApn["protocol"])

        val imsApn = entries[1]
        assertEquals("ims", imsApn["apn"])
        assertEquals("ims", imsApn["type"])
        assertEquals("45006", imsApn["numeric"])
    }

    @Test
    fun supportsCustomMccMncFallbackAndManualGuideFormatting() {
        val config = KoreaSetupConfig(
            useDetectedSimMccMnc = false,
            customMcc = "450",
            customMnc = "06",
        )
        val entries = ApnPresetBuilder.buildEntries(config, detectedMcc = "", detectedMnc = "")
        val guide = ApnPresetBuilder.formatManualGuide(entries)
        assertTrue(guide.contains("internet.lguplus.co.kr"))
        assertTrue(guide.contains("APN: ims"))
        assertTrue(guide.contains("MCC: 450 / MNC: 06"))
    }

    @Test
    fun buildsKoreaVolteApnUnlockAndLguUserAgentOverrides() {
        val overrides = CarrierOverrideSpecBuilder.buildKoreaSetupOverrides(KoreaSetupConfig())
        assertEquals(true, overrides[CarrierOverrideSpecBuilder.KEY_VOLTE_AVAILABLE])
        assertEquals(true, overrides[CarrierOverrideSpecBuilder.KEY_ALLOW_ADDING_APNS])
        assertEquals(false, overrides[CarrierOverrideSpecBuilder.KEY_HIDE_IMS_APN])
        assertEquals(
            BridgeConstants.LGU_IMS_USER_AGENT,
            overrides[BridgeConstants.KEY_IMS_USER_AGENT],
        )

        val ktVolte = CarrierOverrideSpecBuilder.buildKoreaSetupOverrides(
            KoreaSetupConfig(applyLguUserAgent = false),
        )
        assertEquals(true, ktVolte[CarrierOverrideSpecBuilder.KEY_SUPPORT_DYNAMIC_UA_UPDATE])
        assertEquals(
            CarrierOverrideSpecBuilder.KOREA_DEFAULT_TTA_USER_AGENT,
            ktVolte[BridgeConstants.KEY_IMS_USER_AGENT],
        )

        val noUa = CarrierOverrideSpecBuilder.buildKoreaSetupOverrides(
            KoreaSetupConfig(enableVolte = false, applyLguUserAgent = false),
        )
        assertFalse(noUa.containsKey(BridgeConstants.KEY_IMS_USER_AGENT))

        val soft5g = CarrierOverrideSpecBuilder.buildSoftDisable5gOverrides()
        val nrArray = soft5g[CarrierOverrideSpecBuilder.KEY_NR_AVAILABILITIES] as IntArray
        assertEquals(0, nrArray.size)

        val merged = CarrierOverrideSpecBuilder.buildMergedOverrides(
            TelephonyBackupStore.CarrierOverrideState(
                enableVolte = true,
                unlockApn = true,
                disable5g = true,
                imsUserAgent = BridgeConstants.LGU_IMS_USER_AGENT,
                carrierName = "LG U+",
            ),
        )
        assertEquals(true, merged[CarrierOverrideSpecBuilder.KEY_VOLTE_AVAILABLE])
        assertEquals(true, merged[CarrierOverrideSpecBuilder.KEY_ALLOW_ADDING_APNS])
        assertEquals(0, (merged[CarrierOverrideSpecBuilder.KEY_NR_AVAILABILITIES] as IntArray).size)
        assertEquals(BridgeConstants.LGU_IMS_USER_AGENT, merged[BridgeConstants.KEY_IMS_USER_AGENT])
        assertEquals(true, merged[CarrierOverrideSpecBuilder.KEY_CARRIER_NAME_OVERRIDE])
        assertEquals("LG U+", merged[CarrierOverrideSpecBuilder.KEY_CARRIER_NAME_STRING])
    }

    @Test
    fun recommendsLguPresetOnlyForLguMncAndPreservesKtSktApnByDefault() {
        val ktPreset = KoreaSetupConfig.recommendedForSim(mcc = "450", mnc = "08")
        assertTrue(ktPreset.enableVolte)
        assertFalse(ktPreset.installLguDataApn)
        assertFalse(ktPreset.installImsApn)
        assertFalse(ktPreset.applyLguUserAgent)
        assertTrue(ApnPresetBuilder.buildEntries(ktPreset, "450", "08").isEmpty())

        val lguPreset = KoreaSetupConfig.recommendedForSim(mcc = "450", mnc = "06", base = ktPreset)
        assertTrue(lguPreset.installLguDataApn)
        assertTrue(lguPreset.installImsApn)
        assertTrue(lguPreset.applyLguUserAgent)
        assertEquals(2, ApnPresetBuilder.buildEntries(lguPreset, "450", "06").size)
    }

    @Test
    fun uncheckingLguUserAgentDropsTheSavedLguValueButKeepsACustomOne() {
        val unchecked = KoreaSetupConfig(applyLguUserAgent = false)
        assertEquals(
            CarrierOverrideSpecBuilder.KOREA_DEFAULT_TTA_USER_AGENT,
            CarrierOverrideSpecBuilder.resolveImsUserAgent(unchecked, BridgeConstants.LGU_IMS_USER_AGENT),
        )
        assertEquals("custom", CarrierOverrideSpecBuilder.resolveImsUserAgent(unchecked, "custom"))
        assertEquals(
            BridgeConstants.LGU_IMS_USER_AGENT,
            CarrierOverrideSpecBuilder.resolveImsUserAgent(KoreaSetupConfig(), "custom"),
        )
    }
}
