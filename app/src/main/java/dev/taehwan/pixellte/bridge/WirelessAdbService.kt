/*
 * Based on Pixel-Tailor-CN/TensorIMS WirelessAdbService (Apache-2.0).
 * Short-service foreground workflow for inline notification 6-digit pairing & local TLS connect.
 */
package dev.taehwan.pixellte.bridge

import android.Manifest
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import dev.taehwan.pixellte.adb.AdbEndpoint
import dev.taehwan.pixellte.model.BridgeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class WirelessAdbService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeToken: String? = null
    private var job: Job? = null
    private var codeChannel: Channel<String>? = null
    private var overlayController: PairingOverlayController? = null

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        liveInstance = this
        overlayController = PairingOverlayController(
            context = this,
            onCodeSubmitted = { code -> codeChannel?.trySend(code) },
            onCancelled = { cancelActiveSession() },
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAIR -> startSession(intent.dataString, needPairing = true, startId = startId)
            ACTION_CONNECT -> startSession(intent.dataString, needPairing = false, startId = startId)
            WirelessNotifications.ACTION_REPLY -> handleCodeReply(intent)
            WirelessNotifications.ACTION_CANCEL -> cancelActiveSession()
            else -> if (activeToken == null) stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int) = completeSession(
        BridgeState(BridgeState.Phase.FAILED, "무선 디버깅 대기 시간이 초과되었습니다. 개발자 옵션에서 무선 디버깅을 확인해 주세요."),
    )

    override fun onTimeout(startId: Int, fgsType: Int) = onTimeout(startId)

    override fun onDestroy() {
        if (liveInstance === this) liveInstance = null
        overlayController?.dismiss()
        codeChannel?.close()
        scope.cancel()
        super.onDestroy()
    }

    private fun startSession(token: String?, needPairing: Boolean, startId: Int) {
        if (token == null || token != requestedToken) { if (activeToken == null) stopSelf(startId); return }
        job?.cancel(); codeChannel?.close()
        activeToken = token
        val channel = Channel<String>(Channel.CONFLATED).also { codeChannel = it }
        val initialState = BridgeState(
            phase = if (needPairing) BridgeState.Phase.SEARCHING_PAIRING else BridgeState.Phase.SEARCHING_CONNECT,
            detail = if (needPairing) "6자리 페어링 코드 입력 대기 중..." else "무선 디버깅 연결 포트를 검색하고 있습니다...",
        )
        runCatching {
            val notification = WirelessNotifications.build(this, token, initialState, alert = false)
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(WirelessNotifications.NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE)
            } else {
                startForeground(WirelessNotifications.NOTIFICATION_ID, notification)
            }
            _serviceState.value = initialState
        }.onFailure {
            completeSession(BridgeState(BridgeState.Phase.FAILED, "포그라운드 알림 서비스를 시작할 수 없습니다 (${it.javaClass.simpleName})."))
            return
        }
        val workflow = WirelessAdbWorkflow(this, token, channel, ::publish, ::completeSession)
        job = scope.launch { workflow.run(needPairing) }
    }

    private fun handleCodeReply(intent: Intent) {
        val token = activeToken ?: return
        if (intent.dataString != token) return
        val code = WirelessNotifications.extractPairingCode(intent)
        if (code == null || !AdbEndpoint.validPairCode(code)) {
            publish(token, BridgeState.Phase.WAITING_PAIRING_CODE, "숫자 6자리만 입력할 수 있습니다. 다시 입력해 주세요.", true)
            return
        }
        codeChannel?.trySend(code)
    }

    private fun publish(token: String, phase: BridgeState.Phase, detail: String?, alert: Boolean) {
        if (activeToken != token) return
        val next = BridgeState(phase = phase, detail = detail)
        _serviceState.value = next
        val canOverlay = android.provider.Settings.canDrawOverlays(this)
        val shouldAlertNotif = alert && !(phase == BridgeState.Phase.WAITING_PAIRING_CODE && canOverlay)
        getSystemService(NotificationManager::class.java)
            .notify(WirelessNotifications.NOTIFICATION_ID, WirelessNotifications.build(this, token, next, alert = shouldAlertNotif))
        if (phase == BridgeState.Phase.WAITING_PAIRING_CODE) {
            overlayController?.showOrUpdate(
                errorDetail = if (detail?.contains("실패") == true || detail?.contains("숫자 6자리만") == true) detail else null,
            )
        } else {
            overlayController?.dismiss()
        }
    }

    private fun completeSession(finalState: BridgeState) {
        val token = activeToken
        activeToken = null; requestedToken = null; codeChannel?.close()
        _serviceState.value = finalState
        overlayController?.dismiss()
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (WirelessNotifications.areNotificationsAvailable(this)) {
            getSystemService(NotificationManager::class.java)
                .notify(WirelessNotifications.NOTIFICATION_ID, WirelessNotifications.build(this, token, finalState))
        }
        stopSelf()
    }

    private fun cancelActiveSession() {
        activeToken = null; requestedToken = null; job?.cancel(); codeChannel?.close()
        _serviceState.value = BridgeState(phase = BridgeState.Phase.DISCONNECTED)
        overlayController?.dismiss()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        private const val ACTION_PAIR = "dev.taehwan.pixellte.action.START_PAIR"
        private const val ACTION_CONNECT = "dev.taehwan.pixellte.action.START_CONNECT"
        private const val ANDROID_17_SDK = 37
        private val _serviceState = MutableStateFlow(BridgeState())
        val serviceState: StateFlow<BridgeState> = _serviceState.asStateFlow()
        @Volatile private var requestedToken: String? = null
        @Volatile private var liveInstance: WirelessAdbService? = null

        fun startPairing(context: Context): Boolean = launch(context, ACTION_PAIR)
        fun startConnect(context: Context): Boolean = launch(context, ACTION_CONNECT)
        fun cancel() {
            requestedToken = null
            liveInstance?.cancelActiveSession() ?: run { _serviceState.value = BridgeState(BridgeState.Phase.DISCONNECTED) }
        }

        private fun launch(context: Context, action: String): Boolean {
            if (!WirelessNotifications.areNotificationsAvailable(context)) {
                _serviceState.value = BridgeState(BridgeState.Phase.FAILED, "알림 권한이 꺼져 있습니다. 페어링 코드 입력을 위해 알림 권한을 허용해 주세요.")
                return false
            }
            if (Build.VERSION.SDK_INT >= ANDROID_17_SDK &&
                context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
            ) {
                _serviceState.value = BridgeState(BridgeState.Phase.FAILED, "Android 17 무선 디버깅 검색을 위해 [로컬 네트워크 접근] 권한을 허용해 주세요.")
                return false
            }
            val token = "pixellte://session/${UUID.randomUUID()}"
            requestedToken = token
            context.startForegroundService(Intent(context, WirelessAdbService::class.java).setAction(action).setData(Uri.parse(token)))
            return true
        }
    }
}
