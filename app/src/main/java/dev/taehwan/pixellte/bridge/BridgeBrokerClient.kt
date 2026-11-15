package dev.taehwan.pixellte.bridge

import android.os.Bundle
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.util.UUID
import kotlin.coroutines.resume

internal object BridgeBrokerClient {
    suspend fun execute(request: Bundle): Bundle {
        val server = BridgeConnectionStore.currentServer()
            ?: throw IOException("내장 권한 브리지가 연결되지 않았습니다. 먼저 1단계 연결을 완료해 주세요.")
        val operationId = UUID.randomUUID().toString()
        request.putString(BridgeConstants.KEY_OPERATION_ID, operationId)
        val reply = withTimeout(25_000L) {
            suspendCancellableCoroutine<Bundle> { continuation ->
                val callback = object : IEmbeddedResult.Stub() {
                    override fun onResult(completedId: String, result: Bundle) {
                        if (completedId == operationId && continuation.isActive) {
                            continuation.resume(result)
                        }
                    }
                }
                server.execute(request, callback)
            }
        }
        reply.getString(BridgeConstants.KEY_ERROR)?.takeIf { it.isNotBlank() }?.let { err ->
            throw IOException(err)
        }
        return reply
    }
}
