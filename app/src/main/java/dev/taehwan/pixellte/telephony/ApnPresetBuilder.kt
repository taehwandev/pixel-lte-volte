package dev.taehwan.pixellte.telephony

import dev.taehwan.pixellte.model.KoreaSetupConfig

object ApnPresetBuilder {
    const val LGU_DATA_APN = "internet.lguplus.co.kr"
    const val LGU_MMSC = "http://omammsc.uplus.co.kr:9084"
    const val LGU_MMS_PORT = "9084"
    const val IMS_APN = "ims"
    const val DEFAULT_KR_MCC = "450"
    const val DEFAULT_LGU_MNC = "06"

    fun resolveMccMnc(
        config: KoreaSetupConfig,
        detectedMcc: String,
        detectedMnc: String,
    ): Pair<String, String> {
        val cleanDetectedMcc = detectedMcc.trim()
        val cleanDetectedMnc = detectedMnc.trim()
        if (config.useDetectedSimMccMnc &&
            cleanDetectedMcc.matches(MCC_REGEX) &&
            cleanDetectedMnc.matches(MNC_REGEX)
        ) {
            return cleanDetectedMcc to cleanDetectedMnc
        }
        val mcc = config.customMcc.trim().takeIf { it.matches(MCC_REGEX) } ?: DEFAULT_KR_MCC
        val mnc = config.customMnc.trim().takeIf { it.matches(MNC_REGEX) } ?: DEFAULT_LGU_MNC
        return mcc to mnc
    }

    fun buildEntries(
        config: KoreaSetupConfig,
        detectedMcc: String,
        detectedMnc: String,
    ): List<Map<String, String>> {
        val (mcc, mnc) = resolveMccMnc(config, detectedMcc, detectedMnc)
        val numeric = "$mcc$mnc"
        return buildList {
            if (config.installLguDataApn) {
                add(
                    linkedMapOf(
                        "name" to "LG U+",
                        "apn" to LGU_DATA_APN,
                        "mmsc" to LGU_MMSC,
                        "mmsport" to LGU_MMS_PORT,
                        "mcc" to mcc,
                        "mnc" to mnc,
                        "numeric" to numeric,
                        "type" to "default,supl,mms",
                        "protocol" to "IPV4V6",
                        "roaming_protocol" to "IPV4V6",
                    ),
                )
            }
            if (config.installImsApn) {
                add(
                    linkedMapOf(
                        "name" to "LG U+ IMS",
                        "apn" to IMS_APN,
                        "mcc" to mcc,
                        "mnc" to mnc,
                        "numeric" to numeric,
                        "type" to "ims",
                        "protocol" to "IPV4V6",
                        "roaming_protocol" to "IPV4V6",
                    ),
                )
            }
        }
    }

    fun formatManualGuide(entries: List<Map<String, String>>): String {
        if (entries.isEmpty()) return ""
        return entries.mapIndexed { index, entry ->
            buildString {
                appendLine("[APN ${index + 1}] ${entry["name"].orEmpty()}")
                appendLine("- 이름(Name): ${entry["name"].orEmpty()}")
                appendLine("- APN: ${entry["apn"].orEmpty()}")
                entry["mmsc"]?.let { appendLine("- MMSC: $it") }
                entry["mmsport"]?.let { appendLine("- MMS 포트(MMS port): $it") }
                appendLine("- MCC: ${entry["mcc"].orEmpty()} / MNC: ${entry["mnc"].orEmpty()}")
                appendLine("- APN 유형(APN type): ${entry["type"].orEmpty()}")
                append("- APN 프로토콜 / 로밍 프로토콜: IPV4V6")
            }
        }.joinToString("\n\n")
    }

    private val MCC_REGEX = Regex("^\\d{3}$")
    private val MNC_REGEX = Regex("^\\d{2,3}$")
}
