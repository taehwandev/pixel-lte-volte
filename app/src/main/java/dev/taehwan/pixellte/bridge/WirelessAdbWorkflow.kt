/*
 * Based on Pixel-Tailor-CN/TensorIMS WirelessAdbService (Apache-2.0).
 */
package dev.taehwan.pixellte.bridge

import android.content.Context
import dev.taehwan.pixellte.adb.AdbServiceDiscovery
import dev.taehwan.pixellte.adb.AdbServiceKind
import dev.taehwan.pixellte.model.BridgeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeout

internal class WirelessAdbWorkflow(
    private val context: Context,
    private val token: String,
    private val codeChannel: Channel<String>,
    private val publish: (token: String, phase: BridgeState.Phase, detail: String?, alert: Boolean) -> Unit,
    private val onComplete: (BridgeState) -> Unit,
) {
    suspend fun run(needPairing: Boolean) {
        try {
            withTimeout(150_000L) {
                val discovery = AdbServiceDiscovery(context)
                val launcher = BridgeLauncher(context)
                if (needPairing) {
                    discovery.findEndpoint(AdbServiceKind.PAIRING, 110_000L)
                    publish(
                        token,
                        BridgeState.Phase.WAITING_PAIRING_CODE,
                        "알림창의 [코드 입력] 버튼을 눌러 화면의 6자리 페어링 코드를 입력하세요.",
                        true,
                    )
                    pairLoop(discovery, launcher)
                }
                publish(token, BridgeState.Phase.SEARCHING_CONNECT, "페어링 확인됨 · 무선 디버깅 연결 포트를 찾는 중...", false)
                val connectEndpoint = discovery.findEndpoint(AdbServiceKind.CONNECT, 25_000L)
                publish(
                    token,
                    BridgeState.Phase.STARTING_SERVER,
                    "내장 권한 브리지를 시작하고 있습니다 (${connectEndpoint.address.hostAddress}:${connectEndpoint.port})...",
                    false,
                )
                val error = launcher.startWireless(connectEndpoint)
                val finalState = if (error == null) {
                    BridgeState(phase = BridgeState.Phase.READY, detail = "내장 무선 ADB 권한 브리지 연결 완료")
                } else {
                    BridgeState(phase = BridgeState.Phase.FAILED, detail = error)
                }
                onComplete(finalState)
            }
        } catch (_: TimeoutCancellationException) {
            onComplete(BridgeState(BridgeState.Phase.FAILED, "무선 디버깅 포트를 찾지 못했습니다. Wi-Fi 연결과 무선 디버깅 스위치를 확인해 주세요."))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            onComplete(BridgeState(BridgeState.Phase.FAILED, "무선 디버깅 검색 실패: ${failure.message ?: failure.javaClass.simpleName}"))
        }
    }

    private suspend fun pairLoop(discovery: AdbServiceDiscovery, launcher: BridgeLauncher) {
        while (true) {
            val code = codeChannel.receive()
            publish(token, BridgeState.Phase.PAIRING, "6자리 코드로 무선 디버깅 페어링 중...", false)
            val pairEndpoint = discovery.findEndpoint(AdbServiceKind.PAIRING, 12_000L)
            val pairError = launcher.pair(pairEndpoint, code)
            if (pairError == null) return
            publish(token, BridgeState.Phase.WAITING_PAIRING_CODE, pairError, false)
        }
    }
}
