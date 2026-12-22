package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OxyzDao {

    @Query("SELECT * FROM posts ORDER BY createdAt DESC")
    fun observePosts(): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts ORDER BY createdAt DESC")
    suspend fun getAllPostsOnce(): List<PostEntity>

    @Query("SELECT * FROM posts WHERE cid = :cid LIMIT 1")
    suspend fun getPostByCid(cid: String): PostEntity?

    @Query("SELECT * FROM posts WHERE syncStatus IN ('QUEUED', 'FAILED', 'SYNCING') ORDER BY createdAt ASC")
    suspend fun getPendingPosts(): List<PostEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPost(post: PostEntity)

    @Query("DELETE FROM posts WHERE cid = :cid")
    suspend fun deletePost(cid: String)

    @Query(
        "UPDATE posts SET likesCount = :likes, likedByMe = :liked WHERE cid = :cid"
    )
    suspend fun updateLike(cid: String, likes: Int, liked: Boolean)

    @Query(
        "UPDATE posts SET syncStatus = :status, bytesTransferred = :transferred, " +
            "measuredSpeedKbps = :speedKbps, distributedPeerCount = :peerCount, lastError = :error WHERE cid = :cid"
    )
    suspend fun updateTransferProgress(
        cid: String,
        status: String,
        transferred: Long,
        speedKbps: Float,
        peerCount: Int,
        error: String?,
    )

    @Query("SELECT * FROM peers ORDER BY online DESC, lastSeenAt DESC")
    fun observePeers(): Flow<List<PeerEntity>>

    @Query("SELECT * FROM peers")
    suspend fun getAllPeersOnce(): List<PeerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPeer(peer: PeerEntity)

    @Query("DELETE FROM peers WHERE peerId = :peerId")
    suspend fun deletePeer(peerId: String)

    @Query("SELECT * FROM transfer_logs ORDER BY timestamp DESC LIMIT 120")
    fun observeLogs(): Flow<List<TransferLogEntity>>

    @Insert
    suspend fun insertLog(log: TransferLogEntity)

    @Query("DELETE FROM transfer_logs")
    suspend fun clearLogs()
}
