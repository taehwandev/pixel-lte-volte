package dev.taehwan.pixellte.telephony

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.Properties

class TelephonyBackupStore(private val rootDir: File) {
    data class PersistentVolteBackup(
        val optInStatus: Int,
        val enhanced4gEnabled: Int,
    )

    data class CarrierOverrideState(
        val enableVolte: Boolean = false,
        val unlockApn: Boolean = false,
        val disable5g: Boolean = false,
        val imsUserAgent: String? = null,
        val carrierName: String? = null,
    )

    @Synchronized
    fun saveOriginalNetworkBitmaskIfAbsent(subId: Int, currentBitmask: Long) {
        val props = loadProps()
        val key = networkKey(subId)
        if (props.containsKey(key)) return
        props.setProperty(key, currentBitmask.toString())
        writePropsAtomically(props)
    }

    @Synchronized
    fun readOriginalNetworkBitmask(subId: Int): Long? =
        loadProps().getProperty(networkKey(subId))?.toLongOrNull()

    @Synchronized
    fun clearNetworkBitmask(subId: Int) {
        val props = loadProps()
        if (props.remove(networkKey(subId)) != null) {
            writePropsAtomically(props)
        }
    }

    @Synchronized
    fun savePersistentVolteIfAbsent(subId: Int, backup: PersistentVolteBackup) {
        val props = loadProps()
        val optInKey = volteOptInKey(subId)
        val uiKey = volteUiKey(subId)
        if (props.containsKey(optInKey)) return
        props.setProperty(optInKey, backup.optInStatus.toString())
        props.setProperty(uiKey, backup.enhanced4gEnabled.toString())
        writePropsAtomically(props)
    }

    @Synchronized
    fun readPersistentVolte(subId: Int): PersistentVolteBackup? {
        val props = loadProps()
        val optIn = props.getProperty(volteOptInKey(subId))?.toIntOrNull() ?: return null
        val ui = props.getProperty(volteUiKey(subId))?.toIntOrNull() ?: -1
        return PersistentVolteBackup(optInStatus = optIn, enhanced4gEnabled = ui)
    }

    @Synchronized
    fun clearPersistentVolte(subId: Int) {
        val props = loadProps()
        val removedOptIn = props.remove(volteOptInKey(subId)) != null
        val removedUi = props.remove(volteUiKey(subId)) != null
        if (removedOptIn || removedUi) {
            writePropsAtomically(props)
        }
    }

    @Synchronized
    fun readCarrierOverrideState(subId: Int): CarrierOverrideState {
        val props = loadProps()
        return CarrierOverrideState(
            enableVolte = props.getProperty(overrideVolteKey(subId)) == "1",
            unlockApn = props.getProperty(overrideApnUnlockKey(subId)) == "1",
            disable5g = props.getProperty(overrideDisable5gKey(subId)) == "1",
            imsUserAgent = props.getProperty(overrideUserAgentKey(subId))?.takeIf { it.isNotEmpty() },
            carrierName = props.getProperty(overrideCarrierNameKey(subId))?.takeIf { it.isNotEmpty() },
        )
    }

    @Synchronized
    fun updateCarrierOverrideState(
        subId: Int,
        transform: (CarrierOverrideState) -> CarrierOverrideState,
    ): CarrierOverrideState {
        val props = loadProps()
        val current = CarrierOverrideState(
            enableVolte = props.getProperty(overrideVolteKey(subId)) == "1",
            unlockApn = props.getProperty(overrideApnUnlockKey(subId)) == "1",
            disable5g = props.getProperty(overrideDisable5gKey(subId)) == "1",
            imsUserAgent = props.getProperty(overrideUserAgentKey(subId))?.takeIf { it.isNotEmpty() },
            carrierName = props.getProperty(overrideCarrierNameKey(subId))?.takeIf { it.isNotEmpty() },
        )
        val next = transform(current)
        props.setProperty(overrideVolteKey(subId), if (next.enableVolte) "1" else "0")
        props.setProperty(overrideApnUnlockKey(subId), if (next.unlockApn) "1" else "0")
        props.setProperty(overrideDisable5gKey(subId), if (next.disable5g) "1" else "0")
        if (next.imsUserAgent != null) {
            props.setProperty(overrideUserAgentKey(subId), next.imsUserAgent)
        } else {
            props.remove(overrideUserAgentKey(subId))
        }
        if (next.carrierName != null) {
            props.setProperty(overrideCarrierNameKey(subId), next.carrierName)
        } else {
            props.remove(overrideCarrierNameKey(subId))
        }
        writePropsAtomically(props)
        return next
    }

    @Synchronized
    fun clearCarrierOverrideState(subId: Int) {
        val props = loadProps()
        val changed = listOf(
            overrideVolteKey(subId),
            overrideApnUnlockKey(subId),
            overrideDisable5gKey(subId),
            overrideUserAgentKey(subId),
            overrideCarrierNameKey(subId),
        ).count { props.remove(it) != null } > 0
        if (changed) writePropsAtomically(props)
    }

    @Synchronized
    fun listSavedOverrideSubIds(): List<Int> {
        val props = loadProps()
        return props.stringPropertyNames()
            .asSequence()
            .mapNotNull { key ->
                val match = Regex("""^sub\.(\d+)\.override\.""").find(key)
                match?.groupValues?.getOrNull(1)?.toIntOrNull()
            }
            .distinct()
            .filter { subId ->
                val state = CarrierOverrideState(
                    enableVolte = props.getProperty(overrideVolteKey(subId)) == "1",
                    unlockApn = props.getProperty(overrideApnUnlockKey(subId)) == "1",
                    disable5g = props.getProperty(overrideDisable5gKey(subId)) == "1",
                    imsUserAgent = props.getProperty(overrideUserAgentKey(subId))?.takeIf { it.isNotEmpty() },
                    carrierName = props.getProperty(overrideCarrierNameKey(subId))?.takeIf { it.isNotEmpty() },
                )
                state.enableVolte || state.unlockApn || state.disable5g || state.imsUserAgent != null || state.carrierName != null
            }
            .toList()
    }

    private fun storeFile(): File = File(rootDir, "pixellte_telephony_backup.properties")

    private fun loadProps(): Properties {
        val file = storeFile()
        val props = Properties()
        if (!file.isFile) return props
        FileInputStream(file).use(props::load)
        return props
    }

    private fun writePropsAtomically(props: Properties) {
        if (!rootDir.exists() && !rootDir.mkdirs()) {
            throw IOException("Cannot create backup directory: $rootDir")
        }
        val target = storeFile()
        val tmp = File(rootDir, "${target.name}.tmp")
        FileOutputStream(tmp).use { out ->
            props.store(out, "Pixel LTE-VoLTE Backup")
            out.fd.sync()
        }
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    private fun networkKey(subId: Int): String = "sub.$subId.original_network_bitmask"
    private fun volteOptInKey(subId: Int): String = "sub.$subId.volte_opt_in"
    private fun volteUiKey(subId: Int): String = "sub.$subId.volte_enhanced_4g"
    private fun overrideVolteKey(subId: Int): String = "sub.$subId.override.volte"
    private fun overrideApnUnlockKey(subId: Int): String = "sub.$subId.override.apn_unlock"
    private fun overrideDisable5gKey(subId: Int): String = "sub.$subId.override.disable_5g"
    private fun overrideUserAgentKey(subId: Int): String = "sub.$subId.override.user_agent"
    private fun overrideCarrierNameKey(subId: Int): String = "sub.$subId.override.carrier_name"
}
