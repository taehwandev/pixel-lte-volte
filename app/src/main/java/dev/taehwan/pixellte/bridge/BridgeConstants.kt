package dev.taehwan.pixellte.bridge

object BridgeConstants {
    const val PACKAGE_NAME = "dev.taehwan.pixellte"
    const val PROVIDER_AUTHORITY = "dev.taehwan.pixellte.embedded.bridge"
    const val PROVIDER_METHOD_DELIVER = "deliver_server"
    const val PROVIDER_METHOD_CLAIM_USB = "claim_usb_challenge"
    const val BROKER_COMPONENT_CLASS = "dev.taehwan.pixellte.telephony.TelephonyBrokerInstrumentation"
    const val NATIVE_STARTER_NAME = "libpixellte_starter.so"

    const val KEY_OPERATION_ID = "operation_id"
    const val KEY_SESSION_BINDER = "session_binder"
    const val KEY_CHALLENGE = "challenge"
    const val KEY_SERVER_BINDER = "server_binder"
    const val KEY_INSTANCE_ID = "instance_id"
    const val KEY_SIGNER = "signer"
    const val KEY_VERSION_CODE = "version_code"
    const val KEY_RUNTIME_UID = "runtime_uid"

    const val KEY_ACTION = "action"
    const val KEY_SUB_ID = "sub_id"
    const val KEY_ERROR = "error"
    const val KEY_MESSAGE = "message"
    const val KEY_PAYLOAD_JSON = "payload_json"

    const val ACTION_LOAD_SIMS = "LOAD_SIMS"
    const val ACTION_APPLY_KOREA_SETUP = "APPLY_KOREA_SETUP"
    const val ACTION_APPLY_LTE_LOCK = "APPLY_LTE_LOCK"
    const val ACTION_APPLY_CUSTOM_OVERRIDE = "APPLY_CUSTOM_OVERRIDE"
    const val ACTION_REAPPLY_SAVED_OVERRIDES = "REAPPLY_SAVED_OVERRIDES"
    const val ACTION_RESTART_IMS = "ACTION_RESTART_IMS"
    const val ACTION_RESET_CARRIER_CONFIG = "RESET_CARRIER_CONFIG"
    const val ACTION_RESET_ALL = "ACTION_RESET_ALL"

    const val ARG_ENABLE_VOLTE = "enable_volte"
    const val ARG_APPLY_LGU_UA = "apply_lgu_ua"
    const val ARG_INSTALL_LGU_DATA_APN = "install_lgu_data_apn"
    const val ARG_INSTALL_IMS_APN = "install_ims_apn"
    const val ARG_PERSISTENT_VOLTE = "persistent_volte"
    const val ARG_USE_DETECTED_MCC_MNC = "use_detected_mcc_mnc"
    const val ARG_CUSTOM_MCC = "custom_mcc"
    const val ARG_CUSTOM_MNC = "custom_mnc"
    const val ARG_LTE_LOCK_MODE = "lte_lock_mode"
    const val ARG_FORCE_WITHOUT_IMS = "force_without_ims"
    const val ARG_CUSTOM_CARRIER_NAME = "custom_carrier_name"
    const val ARG_CUSTOM_IMS_USER_AGENT = "custom_ims_user_agent"

    const val OUT_DIRECT_APN_APPLIED = "direct_apn_applied"
    const val OUT_APPLIED_COUNT = "applied_count"
    const val OUT_CLIPBOARD_TEXT = "clipboard_text"

    const val LGU_IMS_USER_AGENT = "TTA-VoLTE/3.0 GB17L/T1B1.220819.007 Device-Type/Android_Phone OMD"
    const val KEY_IMS_USER_AGENT = "ims.ims_user_agent_string"
}
