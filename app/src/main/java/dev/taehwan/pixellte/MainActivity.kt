package dev.taehwan.pixellte

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.taehwan.pixellte.ui.MainScreen
import dev.taehwan.pixellte.ui.MainViewModel
import dev.taehwan.pixellte.ui.PixelLteTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as PixelLteApp).gateway)
    }

    private var isWifiConnected by mutableStateOf(false)
    private var canDrawOverlays by mutableStateOf(false)
    private var wifiCallback: ConnectivityManager.NetworkCallback? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestRuntimePermissionsIfNeeded()
        registerWifiMonitor()
        setContent {
            PixelLteTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(uiState.actionMessageId) {
                    val msg = uiState.statusBanner
                    if (uiState.actionMessageId > 0L && !msg.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(msg)
                    }
                }
                MainScreen(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
                    isWifiConnected = isWifiConnected,
                    canDrawOverlays = canDrawOverlays,
                    onOpenWifiSettings = ::openWifiSettings,
                    onRequestOverlayPermission = ::openOverlaySettings,
                    onOpenDeveloperOptions = ::openDeveloperOptions,
                    onCopyUsbCommand = ::copyUsbCommand,
                    onCopyApnAndOpenSettings = ::copyApnGuideAndOpenSettings,
                    onReportIssue = ::openGitHubIssueReport,
                    onOpenUrl = ::openExternalUrl,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isWifiConnected = queryWifiConnected()
        canDrawOverlays = Settings.canDrawOverlays(this)
        viewModel.refreshSimsOnResume()
    }

    override fun onDestroy() {
        wifiCallback?.let { cb ->
            runCatching { getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cb) }
        }
        super.onDestroy()
    }

    private fun requestRuntimePermissionsIfNeeded() {
        val needed = buildList {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT >= ANDROID_17_SDK &&
                checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.ACCESS_LOCAL_NETWORK)
            }
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    private fun openWifiSettings() {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
            .onFailure { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }

    private fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
            .onFailure { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }

    private fun queryWifiConnected(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return false
        val active = cm.activeNetwork ?: return false
        return cm.getNetworkCapabilities(active)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }

    private fun registerWifiMonitor() {
        isWifiConnected = queryWifiConnected()
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                runOnUiThread { isWifiConnected = queryWifiConnected() }
            }

            override fun onLost(network: Network) {
                runOnUiThread { isWifiConnected = queryWifiConnected() }
            }
        }
        wifiCallback = callback
        runCatching { cm.registerNetworkCallback(request, callback) }
    }

    private fun openGitHubIssueReport() {
        val state = viewModel.uiState.value
        val sim = state.selectedSim
        val title = if (state.isErrorBanner && !state.statusBanner.isNullOrBlank()) {
            "[이슈 제보] ${state.statusBanner.take(60)}"
        } else {
            "[이슈 제보] ${Build.MODEL} (${sim?.carrierName?.ifBlank { sim.displayName } ?: "SIM 미확인"})"
        }
        val body = buildString {
            appendLine("### 증상 설명")
            appendLine("(여기에 겪으신 문제를 적어 주세요)")
            appendLine()
            appendLine("### 진단 정보 (개인정보 미포함)")
            appendLine("- 앱 버전: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("- 기기 / OS: ${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("- 브리지 상태: ${state.bridgeState.phase} (Wi-Fi=${isWifiConnected})")
            if (sim != null) {
                appendLine("- 통신사 / MCC-MNC: ${sim.carrierName.ifBlank { sim.displayName }} (${sim.mcc}/${sim.mnc})")
                appendLine("- IMS 등록: ${sim.imsRegistered}, VoLTE Config: ${sim.volteEnabledByConfig}")
                appendLine("- 망 고정: hardLte=${sim.hardLteOnlyLocked}, fiveGOff=${sim.fiveGDisabledByConfig}")
            } else {
                appendLine("- SIM 상태: 확인 전")
            }
            if (!state.statusBanner.isNullOrBlank()) {
                appendLine("- 최근 상태 메시지: ${state.statusBanner}")
            }
        }
        val uri = Uri.parse("https://github.com/taehwandev/pixel-lte-volte/issues/new")
            .buildUpon()
            .appendQueryParameter("title", title)
            .appendQueryParameter("body", body)
            .build()
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(this, "브라우저를 열 수 없습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openExternalUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(this, "브라우저를 열 수 없습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openDeveloperOptions() {
        val fragmentArgs = Bundle().apply {
            putString(EXTRA_FRAGMENT_ARG_KEY, KEY_WIRELESS_DEBUGGING)
        }
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            putExtra(EXTRA_FRAGMENT_ARG_KEY, KEY_WIRELESS_DEBUGGING)
            putExtra(EXTRA_SHOW_FRAGMENT_ARGS, fragmentArgs)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
            .onFailure { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }

    private fun copyUsbCommand() {
        val command = viewModel.uiState.value.bridgeState.usbBootstrapCommand ?: return
        copyToClipboard("USB ADB 명령어", command)
        Toast.makeText(this, "USB ADB 명령어를 복사했습니다.", Toast.LENGTH_SHORT).show()
    }

    private fun copyApnGuideAndOpenSettings() {
        val guide = viewModel.uiState.value.manualApnClipboardText
        if (guide.isNotBlank()) {
            copyToClipboard("LG U+ APN 설정값", guide)
            Toast.makeText(this, "APN 설정값을 클립보드에 복사했습니다.", Toast.LENGTH_SHORT).show()
        }
        val intent = Intent(Settings.ACTION_APN_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
            .onFailure { startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
    }

    private fun copyToClipboard(label: String, value: String) {
        val clipboard = getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
    }

    companion object {
        private const val ANDROID_17_SDK = 37
        private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
        private const val EXTRA_SHOW_FRAGMENT_ARGS = ":settings:show_fragment_args"
        private const val KEY_WIRELESS_DEBUGGING = "toggle_adb_wireless"
    }
}
