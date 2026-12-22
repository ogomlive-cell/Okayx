package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MediaKind {
    TEXT,
    IMAGE,
    VIDEO,
}

enum class SyncStatus {
    LOCAL_ONLY,
    QUEUED,
    SYNCING,
    MESH_SHARED,
    RELAY_SYNCED,
    FAILED,
}

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val cid: String,
    val authorNodeId: String,
    val authorName: String,
    val authorHandle: String,
    val isSelf: Boolean,
    val caption: String,
    val ciphertextBase64: String,
    val ivBase64: String,
    val encrypted: Boolean = true,
    val mediaKind: String = MediaKind.TEXT.name,
    val localMediaPath: String? = null,
    val encryptedMediaPath: String? = null,
    val thumbnailPath: String? = null,
    val bundledDrawable: String? = null,
    val mediaDurationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val bytesTransferred: Long = 0L,
    val syncStatus: String = SyncStatus.QUEUED.name,
    val measuredSpeedKbps: Float = 0f,
    val meshHops: Int = 0,
    val distributedPeerCount: Int = 0,
    val likesCount: Int = 0,
    val likedByMe: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastError: String? = null,
)

@Entity(tableName = "peers")
data class PeerEntity(
    @PrimaryKey val peerId: String,
    val displayName: String,
    val host: String,
    val port: Int,
    val fingerprint: String = "",
    val source: String = "NSD", // NSD, MANUAL, HOTSPOT
    val online: Boolean = false,
    val latencyMs: Long = -1L,
    val sharedPostsCount: Int = 0,
    val lastSeenAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "transfer_logs")
data class TransferLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // CRYPTO, MESH, SYNC, NSD, RELAY, SERVER
    val message: String,
    val detail: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)
