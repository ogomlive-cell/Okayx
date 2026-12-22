package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SonicSoundEngine
import com.example.crypto.CryptoEngine
import com.example.data.MediaKind
import com.example.data.NodeConfig
import com.example.data.OxyzRepository
import com.example.data.PeerEntity
import com.example.data.PostEntity
import com.example.data.SyncStatus
import com.example.data.TransferLogEntity
import com.example.mesh.ConnectivityState
import com.example.mesh.ServerStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class OxyzTab(val label: String) {
    FEED("Feed"),
    MESH("Mesh"),
    QUEUE("Sync"),
    NODE("Node"),
}

enum class FeedFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    MEDIA("Photos"),
    QUEUED("Queued"),
}

data class OxyzUiState(
    val config: NodeConfig = NodeConfig(),
    val configLoaded: Boolean = false,
    val posts: List<PostEntity> = emptyList(),
    val peers: List<PeerEntity> = emptyList(),
    val logs: List<TransferLogEntity> = emptyList(),
    val connectivity: ConnectivityState = ConnectivityState(),
    val serverStatus: ServerStatus = ServerStatus(),
    val isScanning: Boolean = false,
    val isQueueSyncing: Boolean = false,
    val activeThroughputKbps: Float = 0f,
    val cacheBytes: Long = 0L,
    val filter: FeedFilter = FeedFilter.ALL,
    val relayTestResult: String? = null,
    val relayTesting: Boolean = false,
) {
    val queuedCount: Int
        get() = posts.count {
            it.syncStatus == SyncStatus.QUEUED.name ||
                it.syncStatus == SyncStatus.SYNCING.name ||
                it.syncStatus == SyncStatus.FAILED.name
        }

    val onlinePeerCount: Int
        get() = peers.count { it.online }

    val hotspotUrl: String
        get() = "http://${connectivity.primaryIp}:${serverStatus.port}"

    val filteredPosts: List<PostEntity>
        get() = when (filter) {
            FeedFilter.ALL -> posts
            FeedFilter.VIDEOS -> posts.filter { it.mediaKind == MediaKind.VIDEO.name }
            FeedFilter.MEDIA -> posts.filter { it.mediaKind == MediaKind.IMAGE.name }
            FeedFilter.QUEUED -> posts.filter {
                it.syncStatus == SyncStatus.QUEUED.name ||
                    it.syncStatus == SyncStatus.SYNCING.name ||
                    it.syncStatus == SyncStatus.LOCAL_ONLY.name ||
                    it.syncStatus == SyncStatus.FAILED.name
            }
        }
}

class OxyzViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = OxyzRepository(application)

    private val _filter = MutableStateFlow(FeedFilter.ALL)
    private val _relayTestResult = MutableStateFlow<String?>(null)
    private val _relayTesting = MutableStateFlow(false)
    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    init {
        repository.initialize()
    }

    override fun onCleared() {
        repository.shutdown()
        super.onCleared()
    }

    private data class CoreBundle(
        val config: NodeConfig,
        val posts: List<PostEntity>,
        val peers: List<PeerEntity>,
        val logs: List<TransferLogEntity>,
        val net: ConnectivityState,
    )

    private data class StatusBundle(
        val server: ServerStatus,
        val scanning: Boolean,
        val syncing: Boolean,
        val throughput: Float,
        val cacheBytes: Long,
    )

    private val coreFlow = combine(
        repository.config,
        repository.postsFlow,
        repository.peersFlow,
        repository.logsFlow,
        repository.connectivityFlow,
    ) { config, posts, peers, logs, net ->
        CoreBundle(config, posts, peers, logs, net)
    }

    private val statusFlow = combine(
        repository.serverStatus,
        repository.isScanningFlow,
        repository.isQueueSyncing,
        repository.activeThroughputKbps,
        repository.cacheBytes,
    ) { server, scanning, syncing, throughput, cache ->
        StatusBundle(server, scanning, syncing, throughput, cache)
    }

    val uiState: StateFlow<OxyzUiState> = combine(
        coreFlow,
        statusFlow,
        _filter,
        _relayTestResult,
        _relayTesting,
    ) { core, status, filter, relayResult, relayTesting ->
        SonicSoundEngine.enabled = core.config.soundFxEnabled
        OxyzUiState(
            config = core.config,
            configLoaded = core.config.nodeId.isNotBlank(),
            posts = core.posts,
            peers = core.peers,
            logs = core.logs,
            connectivity = core.net,
            serverStatus = status.server,
            isScanning = status.scanning,
            isQueueSyncing = status.syncing,
            activeThroughputKbps = status.throughput,
            cacheBytes = status.cacheBytes,
            filter = filter,
            relayTestResult = relayResult,
            relayTesting = relayTesting,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OxyzUiState(),
    )

    fun setFilter(filter: FeedFilter) {
        _filter.value = filter
    }

    fun createPost(caption: String, mediaUri: Uri?, mediaKind: MediaKind) {
        viewModelScope.launch {
            repository.createPost(caption, mediaUri, mediaKind)
                .onSuccess {
                    SonicSoundEngine.playPublishChime()
                    _toast.tryEmit("Encrypted & queued in local mesh")
                }
                .onFailure { err ->
                    _toast.tryEmit(err.localizedMessage ?: "Failed to create post")
                }
        }
    }

    fun toggleLike(post: PostEntity) {
        viewModelScope.launch { repository.toggleLike(post) }
    }

    fun deletePost(post: PostEntity) {
        viewModelScope.launch {
            repository.deletePost(post)
            _toast.tryEmit("Post deleted from local cache")
        }
    }

    fun toggleLanServer(enable: Boolean) {
        repository.toggleLanServer(enable)
        _toast.tryEmit(if (enable) "Hotspot P2P node started" else "Hotspot P2P node stopped")
    }

    fun scanPeers() {
        repository.scanPeers()
        _toast.tryEmit("Scanning hotspot & LAN via NSD...")
    }

    fun addManualPeer(address: String) {
        viewModelScope.launch {
            repository.addManualPeer(address)
                .onSuccess { peer -> _toast.tryEmit("Added ${peer.host}:${peer.port}") }
                .onFailure { err -> _toast.tryEmit(err.localizedMessage ?: "Invalid address") }
        }
    }

    fun pullPeer(peer: PeerEntity) {
        viewModelScope.launch {
            val online = repository.pingPeer(peer)
            val added = if (online) repository.pullFromPeer(peer) else 0
            _toast.tryEmit(
                if (online) "Synced $added new posts from ${peer.displayName}"
                else "${peer.displayName} is offline"
            )
        }
    }

    fun removePeer(peer: PeerEntity) {
        viewModelScope.launch {
            repository.removePeer(peer)
            _toast.tryEmit("Removed peer")
        }
    }

    fun syncNow() {
        repository.processOutboxQueue()
        _toast.tryEmit("Processing encrypted outbox queue...")
    }

    fun updateSpeedLimit(kbps: Int) {
        viewModelScope.launch {
            repository.preferences.updateSpeedLimit(kbps)
            repository.logEvent("SYNC", "Speed cap updated", if (kbps == 0) "Unlimited" else "$kbps KB/s")
        }
    }

    fun updateWifiOnly(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.updateWifiOnly(enabled) }
    }

    fun updateAutoSync(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.updateAutoSync(enabled) }
    }

    fun updateLanPublicPreview(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.updateLanPublicPreview(enabled) }
    }

    fun updateIdentity(displayName: String, handle: String) {
        viewModelScope.launch {
            repository.preferences.updateIdentity(displayName, handle)
            repository.logEvent("CRYPTO", "Node identity updated", "$displayName ($handle)")
            _toast.tryEmit("Identity saved")
        }
    }

    fun saveFullProfile(
        displayName: String,
        username: String,
        instanceTag: String,
        bio: String,
        avatarPreset: String,
        avatarLocalPath: String,
        glowColorHex: String,
    ) {
        viewModelScope.launch {
            repository.preferences.saveFullProfile(
                displayName = displayName,
                username = username,
                instanceTag = instanceTag,
                bio = bio,
                avatarPreset = avatarPreset,
                avatarLocalPath = avatarLocalPath,
                glowColorHex = glowColorHex,
            )
            repository.logEvent("CRYPTO", "Holographic profile updated", "@$username@$instanceTag")
            _toast.tryEmit("Profile saved & synced across node")
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.preferences.setOnboardingCompleted(true)
        }
    }

    fun toggleSoundFx(enabled: Boolean) {
        SonicSoundEngine.enabled = enabled
        viewModelScope.launch {
            repository.preferences.updateSoundFxEnabled(enabled)
            if (enabled) SonicSoundEngine.playCrystallinePop()
        }
    }

    fun toggleReduceAnimations(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.updateReduceAnimations(enabled)
        }
    }

    fun saveRelayUrl(url: String) {
        viewModelScope.launch {
            repository.preferences.updateRelayUrl(url)
            _relayTestResult.value = null
            _toast.tryEmit(if (url.isBlank()) "Relay cleared (LAN-only mode)" else "Self-hosted relay saved")
        }
    }

    fun testRelay(url: String) {
        viewModelScope.launch {
            _relayTesting.value = true
            _relayTestResult.value = null
            val (ok, msg) = repository.testRelayEndpoint(url)
            _relayTestResult.value = if (ok) "Connected • $msg" else "Unreachable • $msg"
            _relayTesting.value = false
        }
    }

    fun rotateChannelKey() {
        viewModelScope.launch {
            val newKey = CryptoEngine.generateChannelKeyBase64()
            repository.preferences.updateChannelKey(newKey)
            repository.logEvent("CRYPTO", "Channel key rotated", "FP ${CryptoEngine.keyFingerprint(newKey)}")
            _toast.tryEmit("New AES-256-GCM key generated")
        }
    }

    fun importChannelKey(keyBase64: String) {
        if (!CryptoEngine.isValidChannelKey(keyBase64)) {
            _toast.tryEmit("Invalid key (requires 256-bit Base64 key)")
            return
        }
        viewModelScope.launch {
            repository.preferences.updateChannelKey(keyBase64)
            repository.logEvent("CRYPTO", "Paired shared channel key", "FP ${CryptoEngine.keyFingerprint(keyBase64)}")
            _toast.tryEmit("Channel key paired successfully")
        }
    }

    fun clearLogs() {
        repository.clearLogs()
        _toast.tryEmit("Telemetry log cleared")
    }

    fun clearTempCache() {
        repository.clearMediaCacheTemp()
        _toast.tryEmit("Temp thumbnails cleared")
    }

    fun exportSnapshot(onReady: (String) -> Unit) {
        viewModelScope.launch {
            onReady(repository.buildExportSnapshotJson())
        }
    }
}
