package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MediaKind
import com.example.data.PostEntity
import com.example.data.SyncStatus
import com.example.mesh.NetworkUtils
import com.example.ui.FeedFilter
import com.example.ui.OxyzUiState
import com.example.ui.components.LivePulseDot
import com.example.ui.components.SonicCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.IonAmber
import com.example.ui.theme.PlasmaCoral
import com.example.ui.theme.PulseMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltravioletRelay
import com.example.ui.theme.VoidObsidian
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FeedScreen(
    state: OxyzUiState,
    onFilterSelected: (FeedFilter) -> Unit,
    onLike: (PostEntity) -> Unit,
    onDelete: (PostEntity) -> Unit,
    onPlayVideo: (PostEntity) -> Unit,
    onSharePost: (PostEntity) -> Unit,
    onCopyUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("feed_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hyper-Sonic Hero Status Banner
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(ElevatedCard),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_mesh_hero),
                    contentDescription = stringResource(R.string.cd_mesh_hero),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    VoidObsidian.copy(alpha = 0.25f),
                                    VoidObsidian.copy(alpha = 0.88f),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            text = if (state.serverStatus.running) "LOCAL :${state.serverStatus.port}" else "NODE PAUSED",
                            accent = if (state.serverStatus.running) PulseMint else IonAmber,
                            leadingDot = state.serverStatus.running,
                        )
                        StatusPill(
                            text = if (state.config.speedLimitKbps == 0) "∞ SPEED" else "${state.config.speedLimitKbps} KB/s CAP",
                            accent = HyperCyan,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ZERO-SERVER MESH",
                            style = MaterialTheme.typography.labelMedium,
                            color = HyperCyan,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${state.posts.size} Cached • ${state.onlinePeerCount} Peers • ${state.queuedCount} Queued",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = state.hotspotUrl,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = HyperCyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clickable {
                                        clipboard.setText(AnnotatedString(state.hotspotUrl))
                                        onCopyUrl(state.hotspotUrl)
                                    }
                                    .testTag("hero_copy_url_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_url),
                                        tint = HyperCyan,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        "URL",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HyperCyan,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Connectivity Banner if Offline
        if (!state.connectivity.isOnline) {
            item(key = "offline_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IonAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, IonAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.WifiOff, contentDescription = null, tint = IonAmber, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Offline mode active — posts cache locally & share via hotspot P2P. Auto-sync resumes when online.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Filter Chips
        item(key = "filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FeedFilter.entries.forEach { f ->
                    val selected = f == state.filter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterSelected(f) },
                        label = {
                            Text(
                                text = if (f == FeedFilter.QUEUED && state.queuedCount > 0) "${f.label} (${state.queuedCount})" else f.label,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HyperCyan.copy(alpha = 0.18f),
                            selectedLabelColor = HyperCyan,
                            containerColor = DeepSlateSurface,
                            labelColor = TextSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = HairlineBorder,
                            selectedBorderColor = HyperCyan.copy(alpha = 0.65f),
                        ),
                        modifier = Modifier.testTag("filter_${f.name.lowercase()}"),
                    )
                }
            }
        }

        // Posts
        val posts = state.filteredPosts
        if (posts.isEmpty()) {
            item(key = "empty") {
                SonicCard(borderColor = HairlineBorder) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Default.Hub,
                            contentDescription = null,
                            tint = HyperCyan,
                            modifier = Modifier.size(42.dp),
                        )
                        Text(
                            text = "No posts in this view",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Tap Broadcast to drop an offline encrypted post or video to your local mesh.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else {
            items(posts, key = { it.cid }) { post ->
                PostMeshCard(
                    post = post,
                    onLike = { onLike(post) },
                    onDelete = { onDelete(post) },
                    onPlayVideo = { onPlayVideo(post) },
                    onShare = { onSharePost(post) },
                )
            }
        }
    }
}

@Composable
private fun PostMeshCard(
    post: PostEntity,
    onLike: () -> Unit,
    onDelete: () -> Unit,
    onPlayVideo: () -> Unit,
    onShare: () -> Unit,
) {
    val statusColor = when (post.syncStatus) {
        SyncStatus.RELAY_SYNCED.name -> UltravioletRelay
        SyncStatus.MESH_SHARED.name -> PulseMint
        SyncStatus.SYNCING.name -> HyperCyan
        SyncStatus.QUEUED.name -> IonAmber
        SyncStatus.FAILED.name -> PlasmaCoral
        else -> TextSecondary
    }
    val statusLabel = when (post.syncStatus) {
        SyncStatus.RELAY_SYNCED.name -> "RELAY SYNCED"
        SyncStatus.MESH_SHARED.name -> "MESH CACHED"
        SyncStatus.SYNCING.name -> "THROTTLED SYNC"
        SyncStatus.QUEUED.name -> "OFFLINE QUEUED"
        SyncStatus.FAILED.name -> "RETRY QUEUED"
        else -> "LOCAL ONLY"
    }
    val timeStr = SimpleDateFormat("HH:mm • dd MMM", Locale.getDefault()).format(Date(post.createdAt))

    SonicCard(
        borderColor = if (post.syncStatus == SyncStatus.SYNCING.name) HyperCyan else HairlineBorder,
        modifier = Modifier.testTag("post_card_${post.cid.take(8)}"),
    ) {
        // Author Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_node_avatar),
                contentDescription = stringResource(R.string.cd_node_avatar),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (post.encrypted) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = stringResource(R.string.label_e2ee),
                            tint = PulseMint,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Text(
                    text = "${post.authorHandle} • $timeStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            StatusPill(
                text = statusLabel,
                accent = statusColor,
                leadingDot = post.syncStatus == SyncStatus.SYNCING.name,
            )
        }

        // Caption
        if (post.caption.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = post.caption,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Bundled Artwork (Welcome Node Card)
        if (post.bundledDrawable == "img_mesh_hero") {
            Spacer(Modifier.height(12.dp))
            Image(
                painter = painterResource(id = R.drawable.img_mesh_hero),
                contentDescription = stringResource(R.string.cd_mesh_hero),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp)),
            )
        } else if (post.localMediaPath != null && post.mediaKind == MediaKind.IMAGE.name) {
            Spacer(Modifier.height(12.dp))
            AsyncImage(
                model = File(post.localMediaPath),
                contentDescription = "Encrypted cached post image",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(14.dp)),
            )
        } else if (post.localMediaPath != null && post.mediaKind == MediaKind.VIDEO.name) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VoidObsidian)
                    .clickable(onClick = onPlayVideo)
                    .testTag("play_video_${post.cid.take(8)}"),
            ) {
                if (post.thumbnailPath != null && File(post.thumbnailPath).exists()) {
                    AsyncImage(
                        model = File(post.thumbnailPath),
                        contentDescription = stringResource(R.string.cd_play_video),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_crypto_banner),
                        contentDescription = stringResource(R.string.cd_play_video),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(VoidObsidian.copy(alpha = 0.35f)),
                )
                Surface(
                    shape = CircleShape,
                    color = HyperCyan.copy(alpha = 0.92f),
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.Center),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_video),
                            tint = VoidObsidian,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                if (post.mediaDurationMs > 0L) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = VoidObsidian.copy(alpha = 0.78f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = NetworkUtils.formatDuration(post.mediaDurationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // Throttled transfer progress bar when syncing/queued
        if (post.syncStatus == SyncStatus.SYNCING.name) {
            Spacer(Modifier.height(12.dp))
            val frac = (post.bytesTransferred.toFloat() / post.sizeBytes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { frac },
                    color = HyperCyan,
                    trackColor = GlassHighlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "${NetworkUtils.formatBytes(post.bytesTransferred)} / ${NetworkUtils.formatBytes(post.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = HyperCyan,
                    )
                    Text(
                        "%.1f KB/s".format(post.measuredSpeedKbps),
                        style = MaterialTheme.typography.labelSmall,
                        color = PulseMint,
                    )
                }
            }
        }

        // Telemetry Meta Row
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(DeepSlateSurface)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "CID ${post.cid.take(12)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = NetworkUtils.formatBytes(post.sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Text(
                    text = "${post.meshHops} hops",
                    style = MaterialTheme.typography.labelSmall,
                    color = HyperCyan,
                )
            }
        }

        // Action Bar (48dp touch targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onLike,
                    modifier = Modifier.testTag("like_button_${post.cid.take(8)}"),
                ) {
                    Icon(
                        imageVector = if (post.likedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_like_post),
                        tint = if (post.likedByMe) PlasmaCoral else TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = "${post.likesCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_button_${post.cid.take(8)}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = stringResource(R.string.cd_share_cid),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            if (post.isSelf) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_button_${post.cid.take(8)}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_post),
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Icon(Icons.Default.CloudDone, contentDescription = null, tint = PulseMint, modifier = Modifier.size(14.dp))
                    Text("Verified", style = MaterialTheme.typography.labelSmall, color = PulseMint)
                }
            }
        }
    }
}
