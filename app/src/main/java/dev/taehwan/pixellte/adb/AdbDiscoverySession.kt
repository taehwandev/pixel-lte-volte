/*
 * Based on Pixel-Tailor-CN/TensorIMS AdbDiscoverySession (Apache-2.0).
 * Modified to resolve and return full AdbEndpoint (device LAN IP + port) for Android 17.
 */
package dev.taehwan.pixellte.adb

import java.net.InetAddress

internal class AdbDiscoverySession(
    private val kind: AdbServiceKind,
    private val driver: AdbDiscoveryDriver,
    private val selectLocalAddress: (List<InetAddress>) -> InetAddress?,
    private val onResult: (Result<AdbEndpoint>) -> Unit,
) : AdbDiscoveryDriver.Listener {
    private class Candidate(val service: AdbDiscoveredService) {
        var pending = true
        var attempts = 0
        var endpoint: AdbEndpoint? = null
        var work: AdbDiscoveryDriver.Cancellation? = null
    }

    private val candidates = linkedMapOf<AdbDiscoveredService.Key, Candidate>()
    private var active = true
    private var started = false
    private var discovery: AdbDiscoveryDriver.Cancellation? = null
    private var settle: AdbDiscoveryDriver.Cancellation? = null

    fun start() {
        if (!active || started) return
        started = true
        try {
            val handle = driver.discover(kind, this)
            if (active) discovery = handle else handle.cancel()
        } catch (failure: Exception) {
            failed(failure)
        }
    }

    override fun found(service: AdbDiscoveredService) {
        if (!active || !kind.matches(service.type) || service.name.isBlank()) return
        if (service.key in candidates) return
        if (candidates.size >= 32) {
            failed(AdbDiscoveryException("Too many mDNS candidates"))
            return
        }
        settle?.cancel()
        settle = null
        val candidate = Candidate(service)
        candidates[service.key] = candidate
        resolve(candidate)
    }

    override fun lost(service: AdbDiscoveredService) {
        if (!active) return
        candidates.remove(service.key)?.work?.cancel()
        scheduleResult()
    }

    override fun failed(failure: Exception) {
        if (active) finish(Result.failure(failure))
    }

    fun cancel() {
        if (!active) return
        active = false
        settle?.cancel()
        settle = null
        candidates.values.forEach { it.work?.cancel() }
        candidates.clear()
        discovery?.cancel()
        discovery = null
    }

    private fun resolve(candidate: Candidate) {
        if (!isCurrent(candidate)) return
        candidate.attempts++
        var completedInline = false
        val handle = driver.resolve(candidate.service) resolved@{ outcome ->
            completedInline = true
            if (!isCurrent(candidate)) return@resolved
            candidate.work = null
            val resolved = outcome.getOrNull()
            val error = outcome.exceptionOrNull()
            if (error is SecurityException || error is AdbDiscoveryPermissionException) {
                failed(error)
                return@resolved
            }
            if (resolved == null && candidate.attempts < 3) {
                candidate.work = driver.later(250L * candidate.attempts) { resolve(candidate) }
                return@resolved
            }
            candidate.pending = false
            candidate.endpoint = resolved?.let(::toVerifiedEndpoint)
                ?.takeIf { resolved.name == candidate.service.name }
            scheduleResult()
        }
        if (!isCurrent(candidate)) handle.cancel()
        else if (!completedInline) candidate.work = handle
    }

    private fun toVerifiedEndpoint(resolved: AdbDiscoveredService): AdbEndpoint? {
        if (!kind.matches(resolved.type) || !AdbEndpoint.validPort(resolved.port)) return null
        val chosen = selectLocalAddress(resolved.addresses) ?: return null
        return AdbEndpoint(chosen, resolved.port)
    }

    private fun scheduleResult() {
        settle?.cancel()
        settle = null
        if (!active || candidates.values.any { it.pending }) return
        if (candidates.values.none { it.endpoint != null }) return
        settle = driver.later(350L) {
            settle = null
            if (!active || candidates.values.any { it.pending }) return@later
            val byPort = candidates.values.mapNotNull { it.endpoint }.distinctBy { it.port }
            when {
                byPort.size > 1 -> failed(AdbDiscoveryException("Multiple local Wireless ADB endpoints"))
                byPort.size == 1 -> finish(Result.success(byPort.single()))
            }
        }
    }

    private fun isCurrent(candidate: Candidate): Boolean =
        active && candidates[candidate.service.key] === candidate

    private fun finish(value: Result<AdbEndpoint>) {
        cancel()
        onResult(value)
    }
}
