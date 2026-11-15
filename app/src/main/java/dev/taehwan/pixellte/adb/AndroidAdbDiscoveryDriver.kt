package dev.taehwan.pixellte.adb

import android.annotation.SuppressLint
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Handler
import android.os.ext.SdkExtensions

@Suppress("DEPRECATION")
internal class AndroidAdbDiscoveryDriver(
    private val nsd: NsdManager,
    private val handler: Handler,
) : AdbDiscoveryDriver {
    private class QueuedResolve(
        val service: AdbDiscoveredService,
        var callback: ((Result<AdbDiscoveredService>) -> Unit)?,
    ) {
        var handle: AdbDiscoveryDriver.Cancellation? = null
    }

    private val queue = ArrayDeque<QueuedResolve>()
    private var activeResolve: QueuedResolve? = null

    override fun later(delayMillis: Long, action: () -> Unit): AdbDiscoveryDriver.Cancellation {
        val runnable = Runnable(action)
        handler.postDelayed(runnable, delayMillis)
        return AdbDiscoveryDriver.Cancellation { handler.removeCallbacks(runnable) }
    }

    override fun discover(
        kind: AdbServiceKind,
        listener: AdbDiscoveryDriver.Listener,
    ): AdbDiscoveryDriver.Cancellation {
        var registered = false
        var cancelled = false
        val nsdListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {
                handler.post { registered = true; if (cancelled) runCatching { nsd.stopServiceDiscovery(this) } }
            }
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                handler.post { if (!cancelled) listener.failed(nsdFailure("start", errorCode)) }
            }
            override fun onDiscoveryStopped(serviceType: String) {
                handler.post { registered = false; if (!cancelled) listener.failed(AdbDiscoveryException("NSD stopped")) }
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onServiceFound(info: NsdServiceInfo) { handler.post { if (!cancelled) listener.found(info.toSnapshot()) } }
            override fun onServiceLost(info: NsdServiceInfo) { handler.post { if (!cancelled) listener.lost(info.toSnapshot()) } }
        }
        nsd.discoverServices(kind.serviceType, NsdManager.PROTOCOL_DNS_SD, nsdListener)
        return AdbDiscoveryDriver.Cancellation {
            cancelled = true
            if (registered) runCatching { nsd.stopServiceDiscovery(nsdListener) }
        }
    }

    override fun resolve(
        service: AdbDiscoveredService,
        result: (Result<AdbDiscoveredService>) -> Unit,
    ): AdbDiscoveryDriver.Cancellation {
        val item = QueuedResolve(service, result)
        queue.addLast(item)
        drainQueue()
        return AdbDiscoveryDriver.Cancellation {
            if (item.callback == null) return@Cancellation
            item.callback = null
            if (activeResolve === item) item.handle?.cancel() else queue.remove(item)
        }
    }

    private fun drainQueue() {
        if (activeResolve != null || queue.isEmpty()) return
        val next = queue.removeFirst()
        activeResolve = next
        try {
            val handle = startPlatformResolve(next.service) { outcome ->
                if (activeResolve !== next) return@startPlatformResolve
                activeResolve = null
                val cb = next.callback
                next.callback = null
                cb?.invoke(outcome)
                drainQueue()
            }
            if (activeResolve === next) next.handle = handle
        } catch (failure: Exception) {
            if (activeResolve === next) {
                activeResolve = null
                next.callback?.invoke(Result.failure(failure))
                next.callback = null
                drainQueue()
            }
        }
    }

    @SuppressLint("NewApi")
    private fun startPlatformResolve(
        service: AdbDiscoveredService,
        done: (Result<AdbDiscoveredService>) -> Unit,
    ): AdbDiscoveryDriver.Cancellation {
        val listener = object : NsdManager.ResolveListener {
            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                handler.post { done(Result.failure(nsdFailure("resolve", errorCode))) }
            }
            override fun onServiceResolved(info: NsdServiceInfo) { handler.post { done(runCatching { info.toSnapshot() }) } }
            override fun onResolutionStopped(info: NsdServiceInfo) {
                handler.post { done(Result.failure(AdbDiscoveryException("Resolution stopped"))) }
            }
            override fun onStopResolutionFailed(info: NsdServiceInfo, errorCode: Int) {
                handler.post {
                    if (errorCode == NsdManager.FAILURE_OPERATION_NOT_RUNNING) {
                        done(Result.failure(AdbDiscoveryException("Resolution not running")))
                    }
                }
            }
        }
        nsd.resolveService(service.platformInfo as NsdServiceInfo, listener)
        return AdbDiscoveryDriver.Cancellation {
            val canStop = Build.VERSION.SDK_INT >= 34 ||
                (Build.VERSION.SDK_INT >= 33 && SdkExtensions.getExtensionVersion(Build.VERSION_CODES.TIRAMISU) >= 7)
            if (canStop) {
                runCatching { nsd.stopServiceResolution(listener) }.onFailure {
                    if (it is IllegalArgumentException) done(Result.failure(AdbDiscoveryException("Resolution already removed")))
                }
            }
        }
    }

    private fun NsdServiceInfo.toSnapshot(): AdbDiscoveredService = AdbDiscoveredService(
        name = serviceName.orEmpty(),
        type = serviceType.orEmpty(),
        network = network,
        port = port,
        addresses = if (Build.VERSION.SDK_INT >= 34) hostAddresses else listOfNotNull(host),
        platformInfo = this,
    )

    private fun nsdFailure(stage: String, code: Int): AdbDiscoveryException =
        if (code == NsdManager.FAILURE_PERMISSION_DENIED) AdbDiscoveryPermissionException()
        else AdbDiscoveryException("NSD $stage failed ($code)")
}
