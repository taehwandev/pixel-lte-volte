package dev.taehwan.pixellte.telephony

import dev.taehwan.pixellte.model.SimStatus
import java.util.Base64

object SimJsonCodec {
    fun encodeList(items: List<SimStatus>): String =
        items.joinToString("\n") { sim ->
            listOf(
                sim.subId.toString(),
                sim.slotIndex.toString(),
                b64(sim.displayName),
                b64(sim.carrierName),
                b64(sim.mcc),
                b64(sim.mnc),
                sim.imsRegistered.toString(),
                sim.volteEnabledByConfig.toString(),
                sim.persistentVolteOptIn.toString(),
                sim.persistentBackupAvailable.toString(),
                sim.fiveGDisabledByConfig.toString(),
                sim.hardLteOnlyLocked.toString(),
                sim.networkBackupAvailable.toString(),
                b64(sim.currentUserAgent),
                b64(sim.carrierNameOverride),
            ).joinToString("|")
        }

    fun decodeList(payload: String): List<SimStatus> {
        if (payload.isBlank()) return emptyList()
        return payload.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull(::decodeRow)
            .toList()
    }

    private fun decodeRow(row: String): SimStatus? {
        val parts = row.split('|')
        if (parts.size !in 14..15) return null
        return SimStatus(
            subId = parts[0].toIntOrNull() ?: return null,
            slotIndex = parts[1].toIntOrNull() ?: return null,
            displayName = unb64(parts[2]),
            carrierName = unb64(parts[3]),
            mcc = unb64(parts[4]),
            mnc = unb64(parts[5]),
            imsRegistered = parts[6].toBooleanStrictOrNull() ?: false,
            volteEnabledByConfig = parts[7].toBooleanStrictOrNull() ?: false,
            persistentVolteOptIn = parts[8].toBooleanStrictOrNull() ?: false,
            persistentBackupAvailable = parts[9].toBooleanStrictOrNull() ?: false,
            fiveGDisabledByConfig = parts[10].toBooleanStrictOrNull() ?: false,
            hardLteOnlyLocked = parts[11].toBooleanStrictOrNull() ?: false,
            networkBackupAvailable = parts[12].toBooleanStrictOrNull() ?: false,
            currentUserAgent = unb64(parts[13]),
            carrierNameOverride = if (parts.size >= 15) unb64(parts[14]) else "",
        )
    }

    private fun b64(text: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(text.toByteArray(Charsets.UTF_8))

    private fun unb64(encoded: String): String =
        if (encoded.isEmpty()) "" else String(Base64.getUrlDecoder().decode(encoded), Charsets.UTF_8)
}
