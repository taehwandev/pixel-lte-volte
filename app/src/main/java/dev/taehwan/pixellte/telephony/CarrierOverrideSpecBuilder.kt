package dev.taehwan.pixellte.telephony

import dev.taehwan.pixellte.bridge.BridgeConstants
import dev.taehwan.pixellte.model.KoreaSetupConfig

object CarrierOverrideSpecBuilder {
    const val KEY_VOLTE_AVAILABLE = "carrier_volte_available_bool"
    const val KEY_VOLTE_PROVISIONED = "carrier_volte_provisioned_bool"
    const val KEY_VT_AVAILABLE = "carrier_vt_available_bool"
    const val KEY_SS_OVER_UT = "carrier_supports_ss_over_ut_bool"
    const val KEY_USE_AOSP_IMS_CONFIG = "vendor.ims.carrier_config_use_aosp_ims_config_bool"
    const val KEY_SUPPORT_DYNAMIC_UA_UPDATE = "vendor.ims.carrier_support_dynamic_ua_update_bool"
    const val KOREA_DEFAULT_TTA_USER_AGENT =
        "TTA-VoLTE/3.0 #MODEL#/#BUILD# Device-Type/#TYPE# #OPERATOR#"
    const val KEY_SHOW_IMS_STATUS = "show_ims_registration_status_bool"
    const val KEY_EDITABLE_ENHANCED_4G = "editable_enhanced_4g_lte_bool"
    const val KEY_ENHANCED_4G_DEFAULT_ON = "enhanced_4g_lte_on_by_default_bool"
    const val KEY_HIDE_ENHANCED_4G = "hide_enhanced_4g_lte_bool"
    const val KEY_ALLOW_ADDING_APNS = "allow_adding_apns_bool"
    const val KEY_READ_ONLY_APN_TYPES = "read_only_apn_types_string_array"
    const val KEY_APN_EXPAND = "apn_expand_bool"
    const val KEY_HIDE_IMS_APN = "hide_ims_apn_bool"
    const val KEY_NR_AVAILABILITIES = "carrier_nr_availabilities_int_array"
    const val KEY_CARRIER_NAME_OVERRIDE = "carrier_name_override_bool"
    const val KEY_CARRIER_NAME_STRING = "carrier_name_string"

    fun buildKoreaSetupOverrides(config: KoreaSetupConfig): Map<String, Any> =
        buildMergedOverrides(
            TelephonyBackupStore.CarrierOverrideState(
                enableVolte = config.enableVolte,
                unlockApn = config.installLguDataApn || config.installImsApn,
                imsUserAgent = resolveImsUserAgent(config, savedUserAgent = null),
            ),
        )

    /** Unchecking the LG U+ User-Agent drops a previously saved LG value; a custom value is kept. */
    fun resolveImsUserAgent(config: KoreaSetupConfig, savedUserAgent: String?): String? {
        if (config.applyLguUserAgent) return BridgeConstants.LGU_IMS_USER_AGENT
        val custom = savedUserAgent?.takeIf { it != BridgeConstants.LGU_IMS_USER_AGENT }
        return if (config.enableVolte) custom ?: KOREA_DEFAULT_TTA_USER_AGENT else custom
    }

    fun buildSoftDisable5gOverrides(): Map<String, Any> = mapOf(
        KEY_NR_AVAILABILITIES to intArrayOf(),
    )

    fun buildMergedOverrides(state: TelephonyBackupStore.CarrierOverrideState): Map<String, Any> = buildMap {
        if (state.enableVolte) {
            put(KEY_VOLTE_AVAILABLE, true)
            put(KEY_VOLTE_PROVISIONED, true)
            put(KEY_VT_AVAILABLE, true)
            put(KEY_SS_OVER_UT, false)
            put(KEY_USE_AOSP_IMS_CONFIG, true)
            put(KEY_SUPPORT_DYNAMIC_UA_UPDATE, true)
            put(KEY_SHOW_IMS_STATUS, true)
            put(KEY_EDITABLE_ENHANCED_4G, true)
            put(KEY_ENHANCED_4G_DEFAULT_ON, true)
            put(KEY_HIDE_ENHANCED_4G, false)
        }
        if (state.unlockApn) {
            put(KEY_ALLOW_ADDING_APNS, true)
            put(KEY_READ_ONLY_APN_TYPES, emptyArray<String>())
            put(KEY_APN_EXPAND, true)
            put(KEY_HIDE_IMS_APN, false)
        }
        if (state.disable5g) {
            put(KEY_NR_AVAILABILITIES, intArrayOf())
        }
        state.imsUserAgent?.takeIf { it.isNotBlank() }?.let { ua ->
            put(KEY_USE_AOSP_IMS_CONFIG, true)
            put(KEY_SUPPORT_DYNAMIC_UA_UPDATE, true)
            put(BridgeConstants.KEY_IMS_USER_AGENT, ua)
        }
        state.carrierName?.takeIf { it.isNotBlank() }?.let { name ->
            put(KEY_CARRIER_NAME_OVERRIDE, true)
            put(KEY_CARRIER_NAME_STRING, name)
        }
    }
}
