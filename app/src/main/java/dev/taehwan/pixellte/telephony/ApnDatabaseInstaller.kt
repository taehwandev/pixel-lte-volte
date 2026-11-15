package dev.taehwan.pixellte.telephony

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.Telephony
import android.util.Log
import dev.taehwan.pixellte.model.ApnApplyOutcome

internal class ApnDatabaseInstaller(private val context: Context) {
    fun installOrPrepareFallback(
        subId: Int,
        entries: List<Map<String, String>>,
    ): ApnApplyOutcome {
        val manualText = ApnPresetBuilder.formatManualGuide(entries)
        if (entries.isEmpty()) {
            return ApnApplyOutcome(
                directDatabaseApplied = true,
                appliedCount = 0,
                manualClipboardText = "",
                detailMessage = "선택된 APN 항목이 없어 VoLTE CarrierConfig만 적용했습니다.",
            )
        }
        return try {
            var count = 0
            var preferredDataApnId: Long? = null
            for (entry in entries) {
                val rowId = upsertSingleApn(entry)
                count++
                if (entry["apn"] == ApnPresetBuilder.LGU_DATA_APN &&
                    entry["mnc"] == ApnPresetBuilder.DEFAULT_LGU_MNC &&
                    rowId > 0L
                ) {
                    preferredDataApnId = rowId
                }
            }
            preferredDataApnId?.let { selectPreferredApnBestEffort(subId, it) }
            ApnApplyOutcome(
                directDatabaseApplied = true,
                appliedCount = count,
                manualClipboardText = manualText,
                detailMessage = "LG U+ APN ${count}건을 통신사 DB에 직접 등록했습니다.",
            )
        } catch (failure: Throwable) {
            Log.w(TAG, "Direct APN DB upsert blocked (${failure.javaClass.simpleName}); offering manual guide")
            ApnApplyOutcome(
                directDatabaseApplied = false,
                appliedCount = 0,
                manualClipboardText = manualText,
                detailMessage = "APN 추가 잠금은 해제했으나 기기 정책상 DB 직접 쓰기가 제한되었습니다. " +
                    "아래 [APN 값 복사 후 설정 열기] 버튼으로 바로 추가해 주세요.",
            )
        }
    }

    private fun upsertSingleApn(entry: Map<String, String>): Long {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            entry.forEach { (key, value) -> put(key, value) }
            put(Telephony.Carriers.CARRIER_ENABLED, 1)
            put("user_visible", 1)
            put("user_editable", 1)
        }
        val numeric = entry.getValue("numeric")
        val apn = entry.getValue("apn")
        val type = entry.getValue("type")
        val existingId = resolver.query(
            CARRIERS_URI,
            arrayOf(Telephony.Carriers._ID),
            "numeric = ? AND apn = ? AND type = ?",
            arrayOf(numeric, apn, type),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else null
        }
        if (existingId != null) {
            val rowUri = ContentUris.withAppendedId(CARRIERS_URI, existingId)
            val updated = resolver.update(rowUri, values, null, null)
            check(updated > 0) { "Carriers provider updated 0 rows for existing APN" }
            return existingId
        }
        val inserted = resolver.insert(CARRIERS_URI, values)
            ?: error("Carriers provider returned null URI")
        return ContentUris.parseId(inserted)
    }

    private fun selectPreferredApnBestEffort(subId: Int, apnId: Long) {
        runCatching {
            val preferUri = Uri.parse("content://telephony/carriers/preferapn/subId/$subId")
            val values = ContentValues().apply { put("apn_id", apnId) }
            context.contentResolver.update(preferUri, values, null, null)
        }
    }

    companion object {
        private const val TAG = "ApnInstaller"
        private val CARRIERS_URI: Uri = Telephony.Carriers.CONTENT_URI
    }
}
