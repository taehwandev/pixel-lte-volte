package dev.taehwan.pixellte.bridge

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.taehwan.pixellte.MainActivity
import dev.taehwan.pixellte.R
import dev.taehwan.pixellte.telephony.TelephonyBackupStore

class BootReapplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val appContext = context.applicationContext
        val savedSubIds = TelephonyBackupStore(appContext.noBackupFilesDir).listSavedOverrideSubIds()
        if (savedSubIds.isEmpty()) return
        if (!WirelessNotifications.areNotificationsAvailable(appContext)) return

        val openApp = PendingIntent.getActivity(
            appContext,
            10,
            Intent(appContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val body = "순정 Android에서는 재부팅 시 CarrierConfig 오버라이드가 초기화됩니다. Wi-Fi 연결 후 앱을 열어 다시 적용하세요."
        val notification = Notification.Builder(appContext, WirelessNotifications.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_wireless_adb)
            .setContentTitle("재부팅됨 · VoLTE / 캐리어 설정 재적용 필요")
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        appContext.getSystemService(NotificationManager::class.java)
            ?.notify(BOOT_NOTIF_ID, notification)
    }

    companion object {
        private const val BOOT_NOTIF_ID = 8402
    }
}
