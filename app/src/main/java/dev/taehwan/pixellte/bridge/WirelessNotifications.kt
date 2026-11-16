/*
 * Based on Pixel-Tailor-CN/TensorIMS WirelessAdbService notification builder (Apache-2.0).
 */
package dev.taehwan.pixellte.bridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.net.Uri
import dev.taehwan.pixellte.MainActivity
import dev.taehwan.pixellte.R
import dev.taehwan.pixellte.model.BridgeState

internal object WirelessNotifications {
    const val CHANNEL_ID = "pixellte_wireless_adb_v2"
    const val NOTIFICATION_ID = 8401
    const val ACTION_REPLY = "dev.taehwan.pixellte.action.PAIRING_REPLY"
    const val ACTION_CANCEL = "dev.taehwan.pixellte.action.PAIRING_CANCEL"
    const val KEY_REMOTE_CODE = "pairing_code"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.wireless_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 180L, 90L, 180L)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun areNotificationsAvailable(context: Context): Boolean {
        ensureChannel(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun extractPairingCode(intent: Intent): String? =
        RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_REMOTE_CODE)?.toString()?.trim()

    fun build(context: Context, sessionUri: String?, state: BridgeState, alert: Boolean = false): Notification {
        ensureChannel(context)
        val waitingCode = state.phase == BridgeState.Phase.WAITING_PAIRING_CODE
        val active = state.isBusy
        val title = context.getString(
            if (waitingCode) R.string.wireless_notif_code_ready_title else R.string.wireless_notif_title,
        )
        val body = state.detail ?: phaseSummary(context, state.phase)
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_wireless_adb)
            .setContentTitle(title)
            .setCategory(if (waitingCode) Notification.CATEGORY_MESSAGE else Notification.CATEGORY_SERVICE)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(!alert)
            .setOngoing(active)
            .setAutoCancel(!active)
        if (!waitingCode || state.detail != null) {
            builder.setContentText(body).setStyle(Notification.BigTextStyle().bigText(body))
        } else {
            val hintBody = context.getString(R.string.wireless_notif_enter_code)
            builder.setContentText(hintBody).setStyle(Notification.BigTextStyle().bigText(hintBody))
        }
        if (!active) {
            val openApp = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            builder.setContentIntent(openApp)
        }
        if (waitingCode && sessionUri != null) builder.addAction(buildReplyAction(context, sessionUri))
        if (active && sessionUri != null) builder.addAction(buildCancelAction(context, sessionUri))
        return builder.build()
    }

    private fun buildReplyAction(context: Context, sessionUri: String): Notification.Action {
        val remoteInput = RemoteInput.Builder(KEY_REMOTE_CODE)
            .setLabel(context.getString(R.string.wireless_notif_code_hint))
            .setAllowFreeFormInput(true)
            .build()
        val replyIntent = PendingIntent.getService(
            context, 1, serviceActionIntent(context, ACTION_REPLY, sessionUri),
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Action.Builder(null, context.getString(R.string.wireless_notif_code_button), replyIntent)
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(false)
            .build()
    }

    private fun buildCancelAction(context: Context, sessionUri: String): Notification.Action {
        val cancelIntent = PendingIntent.getService(
            context, 2, serviceActionIntent(context, ACTION_CANCEL, sessionUri),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Action.Builder(null, context.getString(android.R.string.cancel), cancelIntent).build()
    }

    private fun serviceActionIntent(context: Context, action: String, sessionUri: String): Intent =
        Intent(context, WirelessAdbService::class.java).setAction(action).setData(Uri.parse(sessionUri))

    private fun phaseSummary(context: Context, phase: BridgeState.Phase): String = when (phase) {
        BridgeState.Phase.SEARCHING_PAIRING -> context.getString(R.string.wireless_notif_searching_pair)
        BridgeState.Phase.WAITING_PAIRING_CODE -> context.getString(R.string.wireless_notif_enter_code)
        BridgeState.Phase.PAIRING -> context.getString(R.string.wireless_notif_pairing)
        BridgeState.Phase.SEARCHING_CONNECT -> context.getString(R.string.wireless_notif_searching_connect)
        BridgeState.Phase.STARTING_SERVER -> context.getString(R.string.wireless_notif_starting)
        BridgeState.Phase.READY -> context.getString(R.string.wireless_notif_ready)
        else -> context.getString(R.string.wireless_notif_stopped)
    }
}
