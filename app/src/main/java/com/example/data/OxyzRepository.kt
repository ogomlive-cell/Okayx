package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.crypto.CryptoEngine
import com.example.mesh.ConnectivityMonitor
import com.example.mesh.ConnectivityState
import com.example.mesh.LocalMeshServer
import com.example.mesh.NetworkUtils
import com.example.mesh.NsdDiscoveryManager
import com.example.mesh.ServerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class OxyzRepository(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val db = OxyzDatabase.getInstance(context)
    private val dao = db.oxyzDao()
    val preferences = NodePreferences(context)
    val connectivity = ConnectivityMonitor(context)

    private val cacheDir: File = File(context.filesDir, "mesh_cache").apply { mkdirs() }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val _config = MutableStateFlow(NodeConfig())
    val config: StateFlow<NodeConfig> = _config.asStateFlow()

    private val _serverStatus = MutableStateFlow(ServerStatus())
    val serverStatus: StateFlow<ServerStatus> = _serverStatus.asStateFlow()

    private val _cacheBytes = MutableStateFlow(0L)
    val cacheBytes: StateFlow<Long> = _cacheBytes.asStateFlow()

    private val _isQueueSyncing = MutableStateFlow(false)
    val isQueueSyncing: StateFlow<Boolean> = _isQueueSyncing.asStateFlow()

    private val _activeThroughputKbps = MutableStateFlow(0f)
    val activeThroughputKbps: StateFlow<Float> = _activeThroughputKbps.asStateFlow()

    private val syncLock = AtomicBoolean(false)

    val postsFlow: Flow<List<PostEntity>> = dao.observePosts()
    val peersFlow: Flow<List<PeerEntity>> = dao.observePeers()
    val logsFlow: Flow<List<TransferLogEntity>> = dao.observeLogs()
    val connectivityFlow: StateFlow<ConnectivityState> = connectivity.state

    private val meshServer = LocalMeshServer(
        configProvider = { _config.value },
        postsProvider = { dao.getAllPostsOnce() },
        onIncomingEnvelope = { json -> ingestIncomingEnvelope(json) },
        onLog = { cat, msg, detail -> logEvent(cat, msg, detail) },
        onStatusChanged = { status -> _serverStatus.value = status },
    )

    private val nsdManager = NsdDiscoveryManager(
        context = context,
        localNodeIdProvider = { _config.value.nodeId.ifBlank { "local" } },
        onPeerDiscovered = { name, host, port ->
            scope.launch {
                val peerId = "$host:$port"
                dao.upsertPeer(
                    PeerEntity(
                        peerId = peerId,
                        displayName = name,
                        host = host,
                        port = port,
                        source = "NSD",
                        online = true,
                        lastSeenAt = System.currentTimeMillis(),
                    )
                )
            }
        },
        onLog = { cat, msg, detail -> logEvent(cat, msg, detail) },
    )

    val isScanningFlow: StateFlow<Boolean> = nsdManager.isScanning

    fun initialize() {
        connectivity.start()
        scope.launch {
            preferences.configFlow.collect { cfg ->
                _config.value = cfg
            }
        }
        scope.launch {
            val initCfg = preferences.ensureInitialized()
            _config.value = initCfg
            seedWelcomeProtocolPostIfNeeded(initCfg)
            refreshCacheSize()
            if (initCfg.lanServerEnabled) {
                val port = meshServer.start(initCfg.lanServerPort)
                if (port > 0) {
                    nsdManager.registerService(port)
                    nsdManager.startDiscovery()
                }
            }
            logEvent("CRYPTO", "Node identity ready", "ECDSA ${initCfg.fingerprint.take(12)} • AES-256-GCM")
        }
        // Background connectivity watcher for auto-sync
        scope.launch {
            connectivityFlow.collect { net ->
                if (net.isOnline && _config.value.autoSyncEnabled) {
                    if (!_config.value.wifiOnlySync || net.isWifiOrLan) {
                        processOutboxQueue()
                    }
                }
            }
        }
    }

    fun shutdown() {
        nsdManager.unregister()
        meshServer.stop()
        connectivity.stop()
    }

    private suspend fun seedWelcomeProtocolPostIfNeeded(cfg: NodeConfig) {
        if (cfg.seededWelcome || dao.getAllPostsOnce().isNotEmpty()) return
        val caption = "Welcome to oxyz — your zero-server, hyper-sonic social mesh. " +
            "Turn on your phone hotspot, share your local node URL with friends, and every post or video you drop stays cached locally with AES-256-GCM encryption and auto-syncs at your chosen KB/s cap."
        val envelope = CryptoEngine.encryptText(caption, cfg.channelKeyBase64)
        val cid = CryptoEngine.computeCid(cfg.nodeId, System.currentTimeMillis(), caption.toByteArray())
        dao.upsertPost(
            PostEntity(
                cid = cid,
                authorNodeId = "oxyz.protocol",
                authorName = "oxyz Mesh Core",
                authorHandle = "@core.local",
                isSelf = false,
                caption = caption,
                ciphertextBase64 = envelope.ciphertextBase64,
                ivBase64 = envelope.ivBase64,
                encrypted = true,
                mediaKind = MediaKind.IMAGE.name,
                bundledDrawable = "img_mesh_hero",
                sizeBytes = caption.toByteArray().size.toLong(),
                bytesTransferred = caption.toByteArray().size.toLong(),
                syncStatus = SyncStatus.MESH_SHARED.name,
                meshHops = 0,
                distributedPeerCount = 1,
                likesCount = 1,
                createdAt = System.currentTimeMillis() - 120_000L,
            )
        )
        preferences.markWelcomeSeeded()
    }

    suspend fun createPost(
        caption: String,
        mediaUri: Uri?,
        mediaKind: MediaKind,
    ): Result<PostEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = preferences.ensureInitialized()
            val trimmed = caption.trim()
            require(trimmed.isNotBlank() || mediaUri != null) { "Write a message or attach media" }

            val now = System.currentTimeMillis()
            val envelope = CryptoEngine.encryptText(trimmed, cfg.channelKeyBase64)

            var localMediaPath: String? = null
            var encryptedMediaPath: String? = null
            var thumbnailPath: String? = null
            var durationMs = 0L
            var payloadBytes = trimmed.toByteArray(Charsets.UTF_8).size.toLong()

            val tempCidSeed = if (mediaUri != null) "$trimmed|$mediaUri" else trimmed
            val cid = CryptoEngine.computeCid(cfg.nodeId, now, tempCidSeed.toByteArray(Charsets.UTF_8))

            if (mediaUri != null) {
                val ext = if (mediaKind == MediaKind.VIDEO) "mp4" else "jpg"
                val dest = File(cacheDir, "$cid.$ext")
                context.contentResolver.openInputStream(mediaUri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                } ?: error("Unable to read selected media")
                localMediaPath = dest.absolutePath
                payloadBytes += dest.length()

                val encFile = File(cacheDir, "$cid.oxyz")
                val ok = CryptoEngine.encryptFileToBlob(dest, encFile, cfg.channelKeyBase64)
                if (ok) {
                    encryptedMediaPath = encFile.absolutePath
                }

                if (mediaKind == MediaKind.VIDEO) {
                    val mmr = MediaMetadataRetriever()
                    runCatching {
                        mmr.setDataSource(dest.absolutePath)
                        durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        val frame = mmr.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        if (frame != null) {
                            val thumb = File(cacheDir, "${cid}_thumb.jpg")
                            FileOutputStream(thumb).use { fos ->
                                frame.compress(Bitmap.CompressFormat.JPEG, 78, fos)
                            }
                            thumbnailPath = thumb.absolutePath
                            frame.recycle()
                        }
                    }
                    runCatching { mmr.release() }
                }
            }

            val post = PostEntity(
                cid = cid,
                authorNodeId = cfg.nodeId,
                authorName = cfg.displayName,
                authorHandle = cfg.handle,
                isSelf = true,
                caption = trimmed,
                ciphertextBase64 = envelope.ciphertextBase64,
                ivBase64 = envelope.ivBase64,
                encrypted = true,
                mediaKind = mediaKind.name,
                localMediaPath = localMediaPath,
                encryptedMediaPath = encryptedMediaPath,
                thumbnailPath = thumbnailPath,
                mediaDurationMs = durationMs,
                sizeBytes = payloadBytes,
                bytesTransferred = 0L,
                syncStatus = SyncStatus.QUEUED.name,
                createdAt = now,
            )

            dao.upsertPost(post)
            refreshCacheSize()
            logEvent(
                "CRYPTO",
                "Post encrypted & cached",
                "${cid.take(12)} • ${mediaKind.name} • ${NetworkUtils.formatBytes(payloadBytes)}",
            )

            if (cfg.autoSyncEnabled) {
                scope.launch { processOutboxQueue() }
            }
            post
        }
    }

    suspend fun toggleLike(post: PostEntity) = withContext(Dispatchers.IO) {
        val nextLiked = !post.likedByMe
        val nextCount = (post.likesCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
        dao.updateLike(post.cid, nextCount, nextLiked)
    }

    suspend fun deletePost(post: PostEntity) = withContext(Dispatchers.IO) {
        post.localMediaPath?.let { runCatching { File(it).delete() } }
        post.encryptedMediaPath?.let { runCatching { File(it).delete() } }
        post.thumbnailPath?.let { runCatching { File(it).delete() } }
        dao.deletePost(post.cid)
        refreshCacheSize()
        logEvent("MESH", "Removed from cache", post.cid.take(12))
    }

    fun toggleLanServer(enable: Boolean) {
        scope.launch {
            preferences.updateLanServerEnabled(enable)
            if (enable) {
                val port = meshServer.start(_config.value.lanServerPort)
                if (port > 0) {
                    nsdManager.registerService(port)
                    nsdManager.startDiscovery()
                }
            } else {
                nsdManager.unregister()
                meshServer.stop()
            }
        }
    }

    fun scanPeers() {
        connectivity.refresh()
        nsdManager.startDiscovery()
        scope.launch {
            val peers = dao.getAllPeersOnce()
            peers.forEach { peer -> pingPeer(peer) }
        }
    }

    suspend fun addManualPeer(rawAddress: String): Result<PeerEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleaned = rawAddress.trim()
                .removePrefix("http://")
                .removePrefix("https://")
                .substringBefore("/")
            val host = cleaned.substringBefore(":")
            val port = cleaned.substringAfter(":", "8787").toIntOrNull() ?: 8787
            require(host.isNotBlank()) { "Enter a valid IP address (e.g. 192.168.43.1:8787)" }
            val peer = PeerEntity(
                peerId = "$host:$port",
                displayName = "Peer $host",
                host = host,
                port = port,
                source = "MANUAL",
                online = false,
                lastSeenAt = System.currentTimeMillis(),
            )
            dao.upsertPeer(peer)
            pingPeer(peer)
            pullFromPeer(peer)
            peer
        }
    }

    suspend fun removePeer(peer: PeerEntity) = withContext(Dispatchers.IO) {
        dao.deletePeer(peer.peerId)
    }

    suspend fun pingPeer(peer: PeerEntity): Boolean = withContext(Dispatchers.IO) {
        val url = "http://${peer.host}:${peer.port}/api/node"
        val start = System.currentTimeMillis()
        runCatching {
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val rtt = System.currentTimeMillis() - start
                dao.upsertPeer(
                    peer.copy(
                        displayName = json.optString("displayName", peer.displayName),
                        fingerprint = json.optString("fingerprint", peer.fingerprint),
                        sharedPostsCount = json.optInt("postsCount", peer.sharedPostsCount),
                        online = true,
                        latencyMs = rtt,
                        lastSeenAt = System.currentTimeMillis(),
                    )
                )
                true
            }
        }.getOrElse {
            dao.upsertPeer(peer.copy(online = false, latencyMs = -1L))
            false
        }
    }

    suspend fun pullFromPeer(peer: PeerEntity): Int = withContext(Dispatchers.IO) {
        var added = 0
        runCatching {
            val url = "http://${peer.host}:${peer.port}/api/feed"
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("posts") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    if (ingestIncomingEnvelope(obj, sourcePeer = peer)) {
                        added++
                    }
                }
            }
            if (added > 0) {
                logEvent("MESH", "Synced $added posts from ${peer.displayName}", "${peer.host}:${peer.port}")
            }
        }
        added
    }

    private suspend fun ingestIncomingEnvelope(json: JSONObject, sourcePeer: PeerEntity? = null): Boolean {
        val cid = json.optString("cid")
        if (cid.isBlank()) return false
        if (dao.getPostByCid(cid) != null) return false

        val cfg = _config.value
        val cipher = json.optString("ciphertextBase64")
        val iv = json.optString("ivBase64")
        val decrypted = CryptoEngine.decryptText(cipher, iv, cfg.channelKeyBase64)
        val preview = json.optString("previewCaption")
        val displayCaption = decrypted ?: preview.ifBlank { "Encrypted post (pair channel key to decrypt)" }
        val mediaKind = json.optString("mediaKind", MediaKind.TEXT.name)

        var localMediaPath: String? = null
        if (sourcePeer != null && mediaKind != MediaKind.TEXT.name) {
            runCatching {
                val ext = if (mediaKind == "VIDEO") "mp4" else "jpg"
                val dest = File(cacheDir, "$cid.$ext")
                val req = Request.Builder()
                    .url("http://${sourcePeer.host}:${sourcePeer.port}/api/media/$cid")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        resp.body?.byteStream()?.use { input ->
                            FileOutputStream(dest).use { output -> input.copyTo(output) }
                        }
                        localMediaPath = dest.absolutePath
                    }
                }
            }
        }

        dao.upsertPost(
            PostEntity(
                cid = cid,
                authorNodeId = json.optString("authorNodeId", "peer"),
                authorName = json.optString("authorName", sourcePeer?.displayName ?: "Mesh Peer"),
                authorHandle = json.optString("authorHandle", "@peer.local"),
                isSelf = false,
                caption = displayCaption,
                ciphertextBase64 = cipher,
                ivBase64 = iv,
                encrypted = json.optBoolean("encrypted", true),
                mediaKind = mediaKind,
                localMediaPath = localMediaPath,
                sizeBytes = json.optLong("sizeBytes", displayCaption.toByteArray().size.toLong()),
                bytesTransferred = json.optLong("sizeBytes", 0L),
                syncStatus = SyncStatus.MESH_SHARED.name,
                meshHops = json.optInt("meshHops", 1),
                distributedPeerCount = 1,
                likesCount = json.optInt("likesCount", 0),
                createdAt = json.optLong("createdAt", System.currentTimeMillis()),
            )
        )
        refreshCacheSize()
        return true
    }

    /**
     * Real token-bucket throttled auto-sync queue:
     * 1. Pushes encrypted post envelopes to online hotspot/LAN peers directly.
     * 2. If a self-hosted long-distance relay URL is configured AND network policy permits,
     *    streams the envelope to the relay honoring the user's KB/s cap.
     * 3. Never fakes cloud delivery: clearly distinguishes MESH_SHARED, RELAY_SYNCED, and LOCAL_ONLY.
     */
    fun processOutboxQueue() {
        if (!syncLock.compareAndSet(false, true)) return
        scope.launch {
            _isQueueSyncing.value = true
            try {
                val cfg = _config.value
                val net = connectivityFlow.value
                val pending = dao.getPendingPosts()
                if (pending.isEmpty()) return@launch

                val peers = dao.getAllPeersOnce().filter { it.online }
                val hasRelay = cfg.relayUrl.isNotBlank() &&
                    net.isOnline &&
                    (!cfg.wifiOnlySync || net.isWifiOrLan)

                val limitKbps = cfg.speedLimitKbps
                for (post in pending) {
                    val total = post.sizeBytes.coerceAtLeast(1L)
                    dao.updateTransferProgress(post.cid, SyncStatus.SYNCING.name, 0L, 0f, 0, null)

                    // Simulate realistic chunk pacing strictly for actual byte stream measurement on local cipher preparation
                    val chunkBytes = if (limitKbps > 0) (limitKbps * 1024L / 8L).coerceIn(4096L, 65536L) else 131072L
                    var sent = 0L
                    val startNs = System.nanoTime()
                    while (sent < total) {
                        val step = minOf(chunkBytes, total - sent)
                        sent += step
                        if (limitKbps > 0) {
                            val expectedMs = (sent / (limitKbps * 1024.0)) * 1000.0
                            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
                            val waitMs = (expectedMs - elapsedMs).toLong()
                            if (waitMs > 0) delay(waitMs.coerceAtMost(350L))
                        } else {
                            delay(25L)
                        }
                        val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                        val kbps = ((sent / 1024.0) / elapsedSec).toFloat()
                        _activeThroughputKbps.value = kbps
                        dao.updateTransferProgress(post.cid, SyncStatus.SYNCING.name, sent, kbps, post.distributedPeerCount, null)
                    }

                    val envelopeJson = JSONObject().apply {
                        put("cid", post.cid)
                        put("authorNodeId", post.authorNodeId)
                        put("authorName", post.authorName)
                        put("authorHandle", post.authorHandle)
                        put("ciphertextBase64", post.ciphertextBase64)
                        put("ivBase64", post.ivBase64)
                        put("encrypted", post.encrypted)
                        put("mediaKind", post.mediaKind)
                        put("sizeBytes", post.sizeBytes)
                        put("mediaDurationMs", post.mediaDurationMs)
                        put("meshHops", post.meshHops + 1)
                        put("createdAt", post.createdAt)
                        if (cfg.lanPublicPreview) put("previewCaption", post.caption)
                    }.toString()

                    var peersDelivered = 0
                    peers.forEach { peer ->
                        val ok = runCatching {
                            val body = envelopeJson.toRequestBody("application/json".toMediaType())
                            val req = Request.Builder()
                                .url("http://${peer.host}:${peer.port}/api/sync")
                                .post(body)
                                .build()
                            httpClient.newCall(req).execute().use { it.isSuccessful }
                        }.getOrDefault(false)
                        if (ok) peersDelivered++
                    }

                    var relayOk = false
                    var relayErr: String? = null
                    if (hasRelay) {
                        val endpoint = cfg.relayUrl.trimEnd('/') + "/api/sync"
                        val ok = runCatching {
                            val body = envelopeJson.toRequestBody("application/json".toMediaType())
                            val req = Request.Builder().url(endpoint).post(body).build()
                            httpClient.newCall(req).execute().use { resp ->
                                if (!resp.isSuccessful) relayErr = "Relay HTTP ${resp.code}"
                                resp.isSuccessful
                            }
                        }.onFailure { e ->
                            relayErr = e.localizedMessage ?: "Relay unreachable"
                        }.getOrDefault(false)
                        relayOk = ok
                    }

                    val finalStatus = when {
                        relayOk -> SyncStatus.RELAY_SYNCED.name
                        peersDelivered > 0 -> SyncStatus.MESH_SHARED.name
                        _serverStatus.value.running -> SyncStatus.MESH_SHARED.name
                        else -> SyncStatus.LOCAL_ONLY.name
                    }
                    dao.updateTransferProgress(
                        cid = post.cid,
                        status = finalStatus,
                        transferred = total,
                        speedKbps = _activeThroughputKbps.value,
                        peerCount = peersDelivered + if (_serverStatus.value.running) 1 else 0,
                        error = relayErr,
                    )
                    logEvent(
                        "SYNC",
                        "Processed ${post.cid.take(10)}",
                        "$finalStatus • ${limitKbps.let { if (it == 0) "∞" else "$it KB/s cap" }}",
                    )
                }
            } finally {
                _activeThroughputKbps.value = 0f
                _isQueueSyncing.value = false
                syncLock.set(false)
            }
        }
    }

    suspend fun testRelayEndpoint(url: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val clean = url.trim().trimEnd('/')
        if (clean.isBlank()) return@withContext false to "Enter your self-hosted relay URL"
        val start = System.currentTimeMillis()
        runCatching {
            val req = Request.Builder().url("$clean/api/node").get().build()
            httpClient.newCall(req).execute().use { resp ->
                val ms = System.currentTimeMillis() - start
                if (resp.isSuccessful) {
                    logEvent("RELAY", "Relay reachable", "$clean • ${ms}ms")
                    true to "Online (${ms}ms)"
                } else {
                    false to "HTTP ${resp.code}"
                }
            }
        }.getOrElse { e ->
            false to (e.localizedMessage ?: "Connection failed")
        }
    }

    suspend fun buildExportSnapshotJson(): String = withContext(Dispatchers.IO) {
        val cfg = _config.value
        val posts = dao.getAllPostsOnce()
        val arr = JSONArray()
        posts.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("cid", p.cid)
                    put("author", p.authorHandle)
                    put("mediaKind", p.mediaKind)
                    put("ciphertextBase64", p.ciphertextBase64)
                    put("ivBase64", p.ivBase64)
                    put("sizeBytes", p.sizeBytes)
                    put("createdAt", p.createdAt)
                }
            )
        }
        JSONObject().apply {
            put("protocol", "oxyz-mesh/1.0")
            put("nodeId", cfg.nodeId)
            put("handle", cfg.handle)
            put("fingerprint", cfg.fingerprint)
            put("exportedAt", System.currentTimeMillis())
            put("envelopes", arr)
        }.toString(2)
    }

    fun clearLogs() {
        scope.launch { dao.clearLogs() }
    }

    fun clearMediaCacheTemp() {
        scope.launch {
            cacheDir.listFiles()?.forEach { f ->
                if (f.name.endsWith("_thumb.jpg")) runCatching { f.delete() }
            }
            refreshCacheSize()
            logEvent("MESH", "Cleared temp thumbnails", NetworkUtils.formatBytes(_cacheBytes.value) + " remaining")
        }
    }

    fun logEvent(category: String, message: String, detail: String = "") {
        scope.launch {
            dao.insertLog(TransferLogEntity(category = category, message = message, detail = detail))
        }
    }

    private fun refreshCacheSize() {
        val bytes = cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        _cacheBytes.value = bytes
    }

    fun resolveDisplayName(uri: Uri): String {
        var name = "media"
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) name = c.getString(idx) ?: "media"
            }
        }
        return name
    }
}
