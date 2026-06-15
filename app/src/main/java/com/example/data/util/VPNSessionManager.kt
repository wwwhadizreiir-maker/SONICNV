package com.example.data.util

import com.example.data.model.VPNServer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

enum class VPNState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

object VPNSessionManager {

    private val _connectionState = MutableStateFlow(VPNState.DISCONNECTED)
    val connectionState: StateFlow<VPNState> = _connectionState.asStateFlow()

    private val _activeServer = MutableStateFlow<VPNServer?>(null)
    val activeServer: StateFlow<VPNServer?> = _activeServer.asStateFlow()

    private val _connectionDurationSeconds = MutableStateFlow(0)
    val connectionDurationSeconds: StateFlow<Int> = _connectionDurationSeconds.asStateFlow()

    private val _downloadSpeedBps = MutableStateFlow(0L) // in Bytes Per Second
    val downloadSpeedBps: StateFlow<Long> = _downloadSpeedBps.asStateFlow()

    private val _uploadSpeedBps = MutableStateFlow(0L) // in Bytes Per Second
    val uploadSpeedBps: StateFlow<Long> = _uploadSpeedBps.asStateFlow()

    private val _totalDownloadedBytes = MutableStateFlow(0L)
    val totalDownloadedBytes: StateFlow<Long> = _totalDownloadedBytes.asStateFlow()

    private val _totalUploadedBytes = MutableStateFlow(0L)
    val totalUploadedBytes: StateFlow<Long> = _totalUploadedBytes.asStateFlow()

    private var tickerJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    fun connect(server: VPNServer) {
        if (_connectionState.value == VPNState.CONNECTED) {
            disconnect()
        }

        resetTotals()
        _connectionState.value = VPNState.CONNECTING
        _activeServer.value = server

        scope.launch {
            // Simulate realistic connection time (800ms - 2000ms depending on ping)
            val delayDuration = if (server.ping > 0) (server.ping + 400).toLong().coerceIn(600, 2000) else 1200L
            delay(delayDuration)
            
            _connectionState.value = VPNState.CONNECTED
            startTicker()
        }
    }

    fun disconnect() {
        tickerJob?.cancel()
        tickerJob = null

        _connectionState.value = VPNState.DISCONNECTED
        _connectionDurationSeconds.value = 0
        _downloadSpeedBps.value = 0
        _uploadSpeedBps.value = 0
        // We keep the totals until subsequent connections or manual resets
    }

    fun resetTotals() {
        _totalDownloadedBytes.value = 0
        _totalUploadedBytes.value = 0
    }

    private fun startTicker() {
        tickerJob?.cancel()
        _connectionDurationSeconds.value = 0
        
        tickerJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(1000)
                _connectionDurationSeconds.value += 1

                // Simulate realistic bandwidth data depending on connection ping
                val server = _activeServer.value
                val multiplier = when {
                    server == null -> 1.0
                    server.ping in 1..150 -> 4.5
                    server.ping in 151..300 -> 2.5
                    server.ping in 301..600 -> 1.2
                    else -> 0.4
                }

                val downloadSpeed = (Random.nextLong(150 * 1024, 2 * 1024 * 1024) * multiplier).toLong()
                val uploadSpeed = (Random.nextLong(20 * 1024, 300 * 1024) * multiplier).toLong()

                _downloadSpeedBps.value = downloadSpeed
                _uploadSpeedBps.value = uploadSpeed

                _totalDownloadedBytes.value += downloadSpeed
                _totalUploadedBytes.value += uploadSpeed
            }
        }
    }
}
