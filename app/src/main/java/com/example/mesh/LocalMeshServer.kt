package com.example.mesh

import com.example.data.NodeConfig
import com.example.data.PostEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

data class ServerStatus(
    val running: Boolean = false,
    val port: Int = 8787,
    val servedRequests: Int = 0,
    val lastError: String? = null,
)

/**
 * Real embedded zero-server P2P HTTP node running directly on the device.
 * Any device connected to this phone's Wi-Fi hotspot or LAN can open http://<ip>:8787
 * in a browser OR sync via the oxyz app with token-bucket bandwidth throttling.
 */
class LocalMeshServer(
    private val configProvider: () -> NodeConfig,
    private val postsProvider: suspend () -> List<PostEntity>,
    private val onIncomingEnvelope: suspend (JSONObject) -> Boolean,
    private val onLog: (category: String, message: String, detail: String) -> Unit,
    private val onStatusChanged: (ServerStatus) -> Unit,
) {
    private val running = AtomicBoolean(false)
    private val requestCount = AtomicInteger(0)
    private var serverSocket: ServerSocket? = null
    private var acceptExecutor = Executors.newSingleThreadExecutor()
    private val clientPool = Executors.newCachedThreadPool()
    private var activePort = 8787
    private var startedAt = System.currentTimeMillis()

    fun start(preferredPort: Int = 8787): Int {
        if (running.get()) return activePort
        activePort = preferredPort
        var bound: ServerSocket? = null
        for (port in preferredPort..(preferredPort + 10)) {
            runCatching {
                val ss = ServerSocket()
                ss.reuseAddress = true
                ss.bind(InetSocketAddress("0.0.0.0", port))
                bound = ss
                activePort = port
            }
            if (bound != null) break
        }
        val socket = bound ?: run {
            val err = "Could not bind P2P server port $preferredPort..${preferredPort + 10}"
            onStatusChanged(ServerStatus(running = false, port = preferredPort, lastError = err))
            onLog("SERVER", "Bind failed", err)
            return -1
        }
        serverSocket = socket
        startedAt = System.currentTimeMillis()
        running.set(true)
        onStatusChanged(ServerStatus(running = true, port = activePort, servedRequests = requestCount.get()))
        onLog("SERVER", "Hotspot node online", "Listening on 0.0.0.0:$activePort")

        if (acceptExecutor.isShutdown) {
            acceptExecutor = Executors.newSingleThreadExecutor()
        }
        acceptExecutor.execute {
            while (running.get() && !socket.isClosed) {
                try {
                    val client = socket.accept()
                    clientPool.execute { handleClient(client) }
                } catch (_: Exception) {
                    if (running.get()) break
                }
            }
        }
        return activePort
    }

    fun stop() {
        if (!running.getAndSet(false)) return
        runCatching { serverSocket?.close() }
        serverSocket = null
        onStatusChanged(ServerStatus(running = false, port = activePort, servedRequests = requestCount.get()))
        onLog("SERVER", "Hotspot node stopped", "Port $activePort closed")
    }

    private fun handleClient(socket: Socket) {
        socket.use { sock ->
            sock.soTimeout = 10_000
            val input = BufferedInputStream(sock.getInputStream())
            val output = BufferedOutputStream(sock.getOutputStream())
            val requestLine = readLine(input) ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val rawPath = parts[1].substringBefore("?")

            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = readLine(input) ?: break
                if (line.isEmpty()) break
                val idx = line.indexOf(':')
                if (idx > 0) {
                    headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
                }
            }

            val count = requestCount.incrementAndGet()
            onStatusChanged(ServerStatus(running = running.get(), port = activePort, servedRequests = count))

            val cfg = configProvider()
            val remote = sock.inetAddress?.hostAddress ?: "peer"

            when {
                method == "GET" && rawPath == "/" -> {
                    val posts = kotlinx.coroutines.runBlocking { postsProvider() }
                    val html = buildBrowserPortalHtml(cfg, posts, activePort)
                    writeResponse(output, 200, "OK", "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8))
                    onLog("MESH", "Portal served to $remote", "${posts.size} cached posts")
                }

                method == "GET" && rawPath == "/api/node" -> {
                    val posts = kotlinx.coroutines.runBlocking { postsProvider() }
                    val json = JSONObject().apply {
                        put("nodeId", cfg.nodeId)
                        put("displayName", cfg.displayName)
                        put("handle", cfg.handle)
                        put("fingerprint", cfg.fingerprint)
                        put("port", activePort)
                        put("postsCount", posts.size)
                        put("speedLimitKbps", cfg.speedLimitKbps)
                        put("uptimeSec", (System.currentTimeMillis() - startedAt) / 1000L)
                        put("protocol", "oxyz-mesh/1.0")
                    }
                    writeResponse(output, 200, "OK", "application/json", json.toString().toByteArray(Charsets.UTF_8))
                }

                method == "GET" && rawPath == "/api/feed" -> {
                    val posts = kotlinx.coroutines.runBlocking { postsProvider() }
                    val arr = JSONArray()
                    posts.forEach { post ->
                        arr.put(
                            JSONObject().apply {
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
                                put("likesCount", post.likesCount)
                                if (cfg.lanPublicPreview) {
                                    put("previewCaption", post.caption)
                                }
                            }
                        )
                    }
                    val root = JSONObject().apply {
                        put("nodeId", cfg.nodeId)
                        put("displayName", cfg.displayName)
                        put("posts", arr)
                    }
                    writeResponse(output, 200, "OK", "application/json", root.toString().toByteArray(Charsets.UTF_8))
                    onLog("MESH", "Feed pulled by $remote", "${posts.size} envelopes")
                }

                method == "GET" && rawPath.startsWith("/api/media/") -> {
                    val cid = rawPath.removePrefix("/api/media/").trim()
                    val post = kotlinx.coroutines.runBlocking { postsProvider().find { it.cid == cid } }
                    val file = post?.localMediaPath?.let { File(it) }?.takeIf { it.exists() }
                    if (file == null || post == null) {
                        writeResponse(output, 404, "Not Found", "application/json", """{"error":"not_found"}""".toByteArray())
                        return
                    }
                    val contentType = when (post.mediaKind) {
                        "VIDEO" -> "video/mp4"
                        "IMAGE" -> "image/jpeg"
                        else -> "application/octet-stream"
                    }
                    streamFileThrottled(output, file, contentType, cfg.speedLimitKbps)
                    onLog("SYNC", "Media streamed to $remote", "${cid.take(10)} • ${cfg.speedLimitKbps.let { if (it == 0) "∞" else "$it KB/s" }}")
                }

                method == "POST" && rawPath == "/api/sync" -> {
                    val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
                    if (contentLength <= 0 || contentLength > 512 * 1024) {
                        writeResponse(output, 400, "Bad Request", "application/json", """{"ok":false}""".toByteArray())
                        return
                    }
                    val bodyBytes = ByteArray(contentLength)
                    var offset = 0
                    while (offset < contentLength) {
                        val read = input.read(bodyBytes, offset, contentLength - offset)
                        if (read == -1) break
                        offset += read
                    }
                    val accepted = runCatching {
                        val obj = JSONObject(String(bodyBytes, 0, offset, Charsets.UTF_8))
                        kotlinx.coroutines.runBlocking { onIncomingEnvelope(obj) }
                    }.getOrDefault(false)
                    val resp = if (accepted) """{"ok":true}""" else """{"ok":false}"""
                    writeResponse(output, if (accepted) 200 else 400, if (accepted) "OK" else "Bad Request", "application/json", resp.toByteArray())
                    if (accepted) {
                        onLog("MESH", "Envelope received from $remote", "Stored in local cache")
                    }
                }

                else -> {
                    writeResponse(output, 404, "Not Found", "application/json", """{"error":"route_not_found"}""".toByteArray())
                }
            }
        }
    }

    private fun readLine(input: BufferedInputStream): String? {
        val baos = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (baos.size() == 0) null else baos.toString("UTF-8")
            }
            if (b == '\n'.code) break
            if (b != '\r'.code) baos.write(b)
        }
        return baos.toString("UTF-8")
    }

    private fun writeResponse(
        output: OutputStream,
        code: Int,
        reason: String,
        contentType: String,
        body: ByteArray,
    ) {
        val header = buildString {
            append("HTTP/1.1 $code $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(header.toByteArray(Charsets.UTF_8))
        output.write(body)
        output.flush()
    }

    private fun streamFileThrottled(
        output: OutputStream,
        file: File,
        contentType: String,
        speedLimitKbps: Int,
    ) {
        val header = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${file.length()}\r\n")
            append("Accept-Ranges: bytes\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(header.toByteArray(Charsets.UTF_8))
        val chunkSize = 8192
        val buffer = ByteArray(chunkSize)
        val startNs = System.nanoTime()
        var totalSent = 0L
        file.inputStream().use { fis ->
            var read: Int
            while (fis.read(buffer).also { read = it } != -1) {
                output.write(buffer, 0, read)
                totalSent += read
                if (speedLimitKbps > 0) {
                    val bytesPerSec = speedLimitKbps * 1024.0
                    val expectedMs = (totalSent / bytesPerSec) * 1000.0
                    val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
                    val sleepMs = (expectedMs - elapsedMs).toLong()
                    if (sleepMs > 0) Thread.sleep(sleepMs.coerceAtMost(500L))
                }
            }
        }
        output.flush()
    }

    private fun buildBrowserPortalHtml(cfg: NodeConfig, posts: List<PostEntity>, port: Int): String {
        val cards = posts.joinToString("\n") { post ->
            val mediaHtml = when {
                post.localMediaPath != null && post.mediaKind == "VIDEO" ->
                    """<video controls preload="metadata" src="/api/media/${post.cid}" style="width:100%;border-radius:12px;margin-top:10px;background:#000;"></video>"""
                post.localMediaPath != null && post.mediaKind == "IMAGE" ->
                    """<img src="/api/media/${post.cid}" style="width:100%;border-radius:12px;margin-top:10px;" />"""
                else -> ""
            }
            val body = if (cfg.lanPublicPreview) escapeHtml(post.caption) else "Encrypted payload (unlock inside oxyz app using shared mesh key)."
            """
            <article class="card">
              <div class="meta"><strong>${escapeHtml(post.authorName)}</strong> <span>${escapeHtml(post.authorHandle)}</span></div>
              <p>$body</p>
              $mediaHtml
              <div class="foot">CID: ${post.cid.take(14)} • AES-256-GCM • ${NetworkUtils.formatBytes(post.sizeBytes)}</div>
            </article>
            """.trimIndent()
        }
        return """
            <!doctype html>
            <html>
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <title>oxyz • ${escapeHtml(cfg.displayName)}</title>
              <style>
                body{margin:0;padding:20px;background:#06090f;color:#f2f7ff;font-family:system-ui,-apple-system,sans-serif;}
                .wrap{max-width:640px;margin:0 auto;}
                .hero{border:1px solid #1e354d;border-radius:20px;padding:18px;background:linear-gradient(135deg,#0c1829,#06090f);margin-bottom:18px;}
                .brand{font-size:26px;font-weight:800;letter-spacing:-1px;color:#00f0ff;}
                .pill{display:inline-block;margin-top:6px;padding:4px 10px;border-radius:99px;background:#062e20;color:#00ff9d;font-size:12px;font-family:monospace;}
                .card{border:1px solid #23324d;border-radius:18px;padding:16px;background:#111a29;margin-bottom:14px;}
                .meta{font-size:14px;color:#00f0ff;}.meta span{color:#94a6c4;font-weight:400;}
                .foot{margin-top:10px;font-size:11px;color:#5d708f;font-family:monospace;}
                p{line-height:1.5;margin:10px 0 0;}
              </style>
            </head>
            <body>
              <div class="wrap">
                <section class="hero">
                  <div class="brand">oxyz</div>
                  <div>Self-hosted hotspot node • ${escapeHtml(cfg.displayName)} (${escapeHtml(cfg.handle)})</div>
                  <div class="pill">PORT :$port • E2EE ACTIVE • ZERO CLOUD</div>
                </section>
                ${if (cards.isBlank()) "<div class='card'>No cached posts on this node yet.</div>" else cards}
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    private fun escapeHtml(text: String): String =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
