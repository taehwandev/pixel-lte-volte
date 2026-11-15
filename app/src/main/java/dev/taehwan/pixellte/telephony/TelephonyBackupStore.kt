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
}
