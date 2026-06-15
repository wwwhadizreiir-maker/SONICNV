package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.VPNLog
import com.example.data.model.VPNServer
import com.example.data.model.VPNSubscription
import com.example.data.repository.VPNRepository
import com.example.data.util.ConfigParser
import com.example.data.util.VPNState
import com.example.data.util.VPNSessionManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class VPNViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = VPNRepository(db.vpnServerDao(), db.vpnSubscriptionDao(), db.vpnLogDao())

    // Streams from database
    val servers: StateFlow<List<VPNServer>> = repository.allServersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptions: StateFlow<List<VPNSubscription>> = repository.allSubscriptionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<VPNLog>> = repository.allLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active connection state streams from SessionManager
    val connectionState = VPNSessionManager.connectionState
    val activeServer = VPNSessionManager.activeServer
    val connectionDurationSeconds = VPNSessionManager.connectionDurationSeconds
    val downloadSpeedBps = VPNSessionManager.downloadSpeedBps
    val uploadSpeedBps = VPNSessionManager.uploadSpeedBps
    val totalDownloadedBytes = VPNSessionManager.totalDownloadedBytes
    val totalUploadedBytes = VPNSessionManager.totalUploadedBytes

    // Loading / Action States
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isTestingPings = MutableStateFlow(false)
    val isTestingPings: StateFlow<Boolean> = _isTestingPings.asStateFlow()

    private val _pingProgressMessage = MutableStateFlow("")
    val pingProgressMessage: StateFlow<String> = _pingProgressMessage.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Filters & Sorting state
    private val _filterState = MutableStateFlow(ServerFilter.ALL)
    val filterState: StateFlow<ServerFilter> = _filterState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    enum class ServerFilter {
        ALL,
        VLESS,
        VMESS,
        FASTEST, // under 200ms
        FAVORITES
    }

    // Filtered servers list
    val filteredServers: StateFlow<List<VPNServer>> = combine(
        servers,
        _filterState,
        _searchQuery
    ) { serverList, filter, query ->
        var list = serverList

        // Apply Search query
        if (query.isNotEmpty()) {
            list = list.filter {
                it.name.contains(query, ignoreCase = true) || it.address.contains(query, ignoreCase = true)
            }
        }

        // Apply Filter Status
        when (filter) {
            ServerFilter.VLESS -> list = list.filter { it.type == "VLESS" }
            ServerFilter.VMESS -> list = list.filter { it.type == "VMESS" }
            ServerFilter.FASTEST -> list = list.filter { it.ping in 1..250 }
            ServerFilter.FAVORITES -> list = list.filter { it.isFavorite }
            ServerFilter.ALL -> {}
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Battery and Background Power-Saving Modes
    private val _isBatterySaverEnabled = MutableStateFlow(false)
    val isBatterySaverEnabled: StateFlow<Boolean> = _isBatterySaverEnabled.asStateFlow()

    private val _isGoogleTestMode = MutableStateFlow(false)
    val isGoogleTestMode: StateFlow<Boolean> = _isGoogleTestMode.asStateFlow()

    private val _routingMode = MutableStateFlow(0)
    val routingMode: StateFlow<Int> = _routingMode.asStateFlow()

    private val _dnsServer = MutableStateFlow("1.1.1.1, 8.8.8.8, 10.10.34.34")
    val dnsServer: StateFlow<String> = _dnsServer.asStateFlow()

    private val _isFragmentEnabled = MutableStateFlow(true)
    val isFragmentEnabled: StateFlow<Boolean> = _isFragmentEnabled.asStateFlow()

    private val _fragmentLength = MutableStateFlow("10-100")
    val fragmentLength: StateFlow<String> = _fragmentLength.asStateFlow()

    private val _fragmentInterval = MutableStateFlow("10-50")
    val fragmentInterval: StateFlow<String> = _fragmentInterval.asStateFlow()

    private val _isOdinPaddingEnabled = MutableStateFlow(true)
    val isOdinPaddingEnabled: StateFlow<Boolean> = _isOdinPaddingEnabled.asStateFlow()

    private val _isUtlsEnabled = MutableStateFlow(true)
    val isUtlsEnabled: StateFlow<Boolean> = _isUtlsEnabled.asStateFlow()

    private val _isMuxEnabled = MutableStateFlow(true)
    val isMuxEnabled: StateFlow<Boolean> = _isMuxEnabled.asStateFlow()

    private val _downloadSpeedHistory = MutableStateFlow<List<Long>>(emptyList())
    val downloadSpeedHistory: StateFlow<List<Long>> = _downloadSpeedHistory.asStateFlow()

    private val _uploadSpeedHistory = MutableStateFlow<List<Long>>(emptyList())
    val uploadSpeedHistory: StateFlow<List<Long>> = _uploadSpeedHistory.asStateFlow()

    init {
        // Seed default subscription from public telegram channels if empty
        viewModelScope.launch {
            if (db.vpnSubscriptionDao().getSubscriptionByUrl("https://t.me/s/SonicNv") == null) {
                repository.insertSubscription(
                    VPNSubscription(
                        name = "کانال رسمی SonicNv",
                        url = "https://t.me/s/SonicNv",
                        isTelegramChannel = true,
                        totalBytes = 600 * 1024 * 1024 * 1024L, // 600 GB
                        usedBytes = 0L,
                        expireTimestamp = System.currentTimeMillis() + 180L * 24 * 60 * 60 * 1000 // 6 months
                    )
                )
            }
            if (db.vpnSubscriptionDao().getSubscriptionByUrl("https://t.me/s/v2rayng_org") == null) {
                repository.insertSubscription(
                    VPNSubscription(
                        name = "مخزن کمکی v2rayNG",
                        url = "https://t.me/s/v2rayng_org",
                        isTelegramChannel = true,
                        totalBytes = 200 * 1024 * 1024 * 1024L,
                        usedBytes = 0L,
                        expireTimestamp = System.currentTimeMillis() + 90L * 24 * 60 * 60 * 1000
                    )
                )
            }
        }

        // Connection log auto tracker
        viewModelScope.launch {
            var connectStartTime = 0L
            var currentLogServer: VPNServer? = null
            
            combine(connectionState, activeServer) { state, server ->
                Pair(state, server)
            }.collect { (state, server) ->
                if (state == VPNState.CONNECTED) {
                    connectStartTime = System.currentTimeMillis()
                    currentLogServer = server
                } else if (state == VPNState.DISCONNECTED && currentLogServer != null) {
                    val duration = ((System.currentTimeMillis() - connectStartTime) / 1000).toInt()
                    val downloaded = totalDownloadedBytes.value
                    val uploaded = totalUploadedBytes.value
                    
                    repository.insertLog(
                        VPNLog(
                            serverName = currentLogServer?.name ?: "سرور نامعلوم",
                            serverType = currentLogServer?.type ?: "VLESS",
                            address = "${currentLogServer?.address}:${currentLogServer?.port}",
                            connectTimeMillis = connectStartTime,
                            durationSeconds = duration.coerceAtLeast(1),
                            downloadedBytes = downloaded,
                            uploadedBytes = uploaded
                        )
                    )
                    currentLogServer = null
                }
            }
        }

        // Live Speed History Ticker
        viewModelScope.launch {
            connectionDurationSeconds.collect { seconds ->
                if (connectionState.value == VPNState.CONNECTED) {
                    val dlVal = downloadSpeedBps.value
                    val ulVal = uploadSpeedBps.value
                    _downloadSpeedHistory.value = (_downloadSpeedHistory.value + dlVal).takeLast(30)
                    _uploadSpeedHistory.value = (_uploadSpeedHistory.value + ulVal).takeLast(30)
                } else {
                    _downloadSpeedHistory.value = emptyList()
                    _uploadSpeedHistory.value = emptyList()
                }
            }
        }
    }

    fun setBatterySaver(enabled: Boolean) {
        _isBatterySaverEnabled.value = enabled
    }

    fun toggleGoogleTestMode(enabled: Boolean) {
        _isGoogleTestMode.value = enabled
    }

    fun setFilter(filter: ServerFilter) {
        _filterState.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun toggleFavorite(server: VPNServer) {
        viewModelScope.launch {
            repository.updateFavorite(server.id, !server.isFavorite)
        }
    }

    fun deleteServer(server: VPNServer) {
        viewModelScope.launch {
            if (activeServer.value?.id == server.id) {
                VPNSessionManager.disconnect()
            }
            repository.deleteServer(server)
        }
    }

    /**
     * Parse direct custom link (vless:// or vmess://) and save it
     */
    fun addDirectConfig(url: String, name: String) {
        viewModelScope.launch {
            val parsed = ConfigParser.parseSingleConfig(url)
            if (parsed != null) {
                val renamedServer = parsed.copy(
                    name = name.ifEmpty { parsed.name },
                    isAddedManually = true
                )
                repository.insertServer(renamedServer)
                _statusMessage.value = "کانفیگ با موفقیت اضافه شد"
            } else {
                _statusMessage.value = "لینک کانفیگ معتبر نیست"
            }
        }
    }

    /**
     * Add subscription or telegram channel
     */
    fun addSubscription(url: String, name: String) {
        viewModelScope.launch {
            val isTelegram = url.trim().contains("t.me") || url.trim().startsWith("@")
            val sub = VPNSubscription(
                name = name.ifEmpty { if (isTelegram) "کانال تلگرام" else "ساب اسکریپشن" },
                url = url.trim(),
                isTelegramChannel = isTelegram,
                totalBytes = 150 * 1024 * 1024 * 1024L, // 150 GB Default
                usedBytes = 0,
                expireTimestamp = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000, // 30 days
                lastUpdated = System.currentTimeMillis()
            )
            repository.insertSubscription(sub)
            _statusMessage.value = "اشتراک با موفقیت اضافه شد"
            
            // Automatically refresh the newly added subscription
            refreshSubscription(sub)
        }
    }

    fun deleteSubscription(sub: VPNSubscription) {
        viewModelScope.launch {
            repository.deleteSubscription(sub)
            _statusMessage.value = "اشتراک با موفقیت حذف شد"
        }
    }

    /**
     * Refresh servers and statistics from a specific subscription
     */
    fun refreshSubscription(sub: VPNSubscription) {
        viewModelScope.launch {
            _isRefreshing.value = true
            val result = repository.refreshSubscription(sub)
            _isRefreshing.value = false
            if (result.isSuccess) {
                _statusMessage.value = "بروزرسانی موفق: " + result.getOrNull()
            } else {
                _statusMessage.value = "خطا در بروزرسانی: " + result.exceptionOrNull()?.message
            }
        }
    }

    /**
     * Auto-connect: Connect to the highest-speed tested server. If none are tested, first run quick pings.
     */
    fun autoConnect() {
        viewModelScope.launch {
            val activeList = servers.value
            if (activeList.isEmpty()) {
                _statusMessage.value = "هیچ سروری برای اتصال وجود ندارد. ابتدا لینک اشتراک اضافه کنید."
                return@launch
            }

            // Find lowest positive ping server
            val bestServer = activeList
                .filter { it.ping > 0 }
                .minByOrNull { it.ping }

            if (bestServer != null) {
                VPNSessionManager.connect(bestServer)
                _statusMessage.value = "اتصال خودکار به سریع‌ترین سرور: ${bestServer.name}"
            } else {
                // If no server has been ping tested, ping them all first, then connect!
                _statusMessage.value = "درحال یافتن و سنجش پینگ سرورها..."
                measureAllPingsInternal {
                    val freshList = servers.value
                    val freshBest = freshList
                        .filter { it.ping > 0 }
                        .minByOrNull { it.ping }
                        ?: freshList.firstOrNull()

                    if (freshBest != null) {
                        VPNSessionManager.connect(freshBest)
                        _statusMessage.value = "اتصال موفق به: ${freshBest.name}"
                    } else {
                        _statusMessage.value = "پینگ سرورها ناموفق بود"
                    }
                }
            }
        }
    }

    fun toggleConnection(server: VPNServer) {
        val currentActive = activeServer.value
        val currentState = connectionState.value

        if (currentState == VPNState.CONNECTED && currentActive?.id == server.id) {
            VPNSessionManager.disconnect()
        } else {
            VPNSessionManager.connect(server)
        }
    }

    fun disconnect() {
        VPNSessionManager.disconnect()
    }

    fun testPings() {
        viewModelScope.launch {
            measureAllPingsInternal()
        }
    }

    private suspend fun measureAllPingsInternal(onDone: (() -> Unit)? = null) {
        val currentServers = servers.value
        if (currentServers.isEmpty()) {
            _statusMessage.value = "هیچ سروری برای تست پینگ وجود ندارد"
            return
        }

        _isTestingPings.value = true
        val modeText = if (_isGoogleTestMode.value) "گوگل" else "معمولی"
        _pingProgressMessage.value = "شروع سنجش پینگ $modeText..."
        
        if (_isGoogleTestMode.value) {
            repository.testAllGooglePings(currentServers) { completed, total ->
                _pingProgressMessage.value = "تست گوگل ($completed/$total)"
            }
        } else {
            repository.testAllPings(currentServers) { completed, total ->
                _pingProgressMessage.value = "تست پینگ ($completed/$total)"
            }
        }

        _isTestingPings.value = false
        _pingProgressMessage.value = ""
        _statusMessage.value = "سنجش سرعت سرورها ($modeText) با موفقیت به پایان رسید"
        onDone?.invoke()
    }

    fun deleteLog(id: Int) {
        viewModelScope.launch {
            repository.deleteLogById(id)
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    fun setRoutingMode(mode: Int) {
        _routingMode.value = mode
    }

    fun setDnsServer(dns: String) {
        _dnsServer.value = dns
    }

    fun setFragmentEnabled(enabled: Boolean) {
        _isFragmentEnabled.value = enabled
    }

    fun setFragmentLength(length: String) {
        _fragmentLength.value = length
    }

    fun setFragmentInterval(interval: String) {
        _fragmentInterval.value = interval
    }

    fun setOdinPaddingEnabled(enabled: Boolean) {
        _isOdinPaddingEnabled.value = enabled
    }

    fun setUtlsEnabled(enabled: Boolean) {
        _isUtlsEnabled.value = enabled
    }

    fun setMuxEnabled(enabled: Boolean) {
        _isMuxEnabled.value = enabled
    }
}
