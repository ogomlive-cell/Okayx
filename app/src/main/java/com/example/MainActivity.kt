package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.SonicSoundEngine
import com.example.data.PostEntity
import com.example.ui.OxyzTab
import com.example.ui.OxyzUiState
import com.example.ui.OxyzViewModel
import com.example.ui.components.AmbientMeshParticlesBackground
import com.example.ui.components.ComposePostSheet
import com.example.ui.components.LivePulseDot
import com.example.ui.components.StatusPill
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.components.parseHexColor
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.MeshScreen
import com.example.ui.screens.NodeScreen
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.WelcomeIntroScreen
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.IonAmber
import com.example.ui.theme.OnBrightAccent
import com.example.ui.theme.OxyzTheme
import com.example.ui.theme.PulseMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
        )
        setContent {
            OxyzTheme {
                OxyzApp()
            }
        }
    }
}

private enum class OverlayMode { NONE, INTRO, FIRST_PROFILE_SETUP, EDIT_PROFILE }

@Composable
private fun OxyzApp(vm: OxyzViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(OxyzTab.FEED) }
    var showComposer by remember { mutableStateOf(false) }
    var playingVideo by remember { mutableStateOf<PostEntity?>(null) }
    var overlayMode by remember { mutableStateOf(OverlayMode.NONE) }
    var checkedFirstLaunch by remember { mutableStateOf(false) }

    LaunchedEffect(state.configLoaded) {
        if (state.configLoaded && !checkedFirstLaunch) {
            checkedFirstLaunch = true
            if (!state.config.hasCompletedOnboarding) {
                overlayMode = OverlayMode.INTRO
            }
        }
    }

    BackHandler(enabled = overlayMode == OverlayMode.EDIT_PROFILE) {
        overlayMode = OverlayMode.NONE
    }
    BackHandler(enabled = overlayMode == OverlayMode.NONE && currentTab != OxyzTab.FEED) {
        SonicSoundEngine.playTabWhoosh()
        currentTab = OxyzTab.FEED
    }

    LaunchedEffect(Unit) {
        vm.toast.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val shareText: (String) -> Unit = { payload ->
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, payload)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share via oxyz"))
    }

    when (overlayMode) {
        OverlayMode.INTRO -> {
            WelcomeIntroScreen(
                reduceAnimations = state.config.reduceAnimations,
                onSkip = {
                    vm.completeOnboarding()
                    overlayMode = OverlayMode.NONE
                },
                onInitializeIdentity = {
                    overlayMode = OverlayMode.FIRST_PROFILE_SETUP
                },
            )
            return
        }
        OverlayMode.FIRST_PROFILE_SETUP, OverlayMode.EDIT_PROFILE -> {
            val isFirst = overlayMode == OverlayMode.FIRST_PROFILE_SETUP
            ProfileSetupScreen(
                config = state.config,
                isFirstTimeFlow = isFirst,
                onDismiss = { overlayMode = OverlayMode.NONE },
                onSaveProfile = { name, user, inst, bio, preset, path, glow ->
                    vm.saveFullProfile(name, user, inst, bio, preset, path, glow)
                    overlayMode = OverlayMode.NONE
                },
            )
            return
        }
        OverlayMode.NONE -> Unit
    }

    val accent = parseHexColor(state.config.glowColorHex)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1220), VoidObsidian, VoidObsidian)
                )
            ),
    ) {
        // Subtle Ambient Floating Network Particles reacting gently without hurting FPS
        AmbientMeshParticlesBackground(
            accentColor = accent,
            reduceAnimations = state.config.reduceAnimations,
        )

        val isWide = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                OxyzTopBar(
                    state = state,
                    currentTab = currentTab,
                    accent = accent,
                    onToggleSound = { vm.toggleSoundFx(!state.config.soundFxEnabled) },
                )
            },
            floatingActionButton = {
                if (currentTab == OxyzTab.FEED || currentTab == OxyzTab.MESH) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            SonicSoundEngine.playTabWhoosh()
                            showComposer = true
                        },
                        icon = {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = stringResource(R.string.action_broadcast),
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.action_broadcast),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        containerColor = accent,
                        contentColor = OnBrightAccent,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .testTag("fab_broadcast"),
                    )
                }
            },
            bottomBar = {
                if (!isWide) {
                    OxyzBottomNav(
                        currentTab = currentTab,
                        accent = accent,
                        queuedCount = state.queuedCount,
                        peerCount = state.onlinePeerCount,
                        onSelectTab = { next ->
                            if (next != currentTab) {
                                SonicSoundEngine.playTabWhoosh()
                                currentTab = next
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWide) {
                    OxyzNavRail(
                        currentTab = currentTab,
                        accent = accent,
                        queuedCount = state.queuedCount,
                        peerCount = state.onlinePeerCount,
                        onSelectTab = { next ->
                            if (next != currentTab) {
                                SonicSoundEngine.playTabWhoosh()
                                currentTab = next
                            }
                        },
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            if (state.config.reduceAnimations) {
                                fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                            } else {
                                (scaleIn(spring(stiffness = Spring.StiffnessMediumLow), initialScale = 0.96f) + fadeIn(tween(180)))
                                    .togetherWith(
                                        scaleOut(tween(140), targetScale = 1.02f) + fadeOut(tween(130))
                                    )
                            }
                        },
                        label = "tabWarp",
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp),
                    ) { tab ->
                        when (tab) {
                            OxyzTab.FEED -> FeedScreen(
                                state = state,
                                onFilterSelected = vm::setFilter,
                                onLike = vm::toggleLike,
                                onDelete = vm::deletePost,
                                onPlayVideo = { playingVideo = it },
                                onSharePost = { post ->
                                    shareText("${post.caption}\n\nCID: ${post.cid}\nNode: ${state.hotspotUrl}")
                                },
                                onCopyUrl = { url ->
                                    scope.launch { snackbarHostState.showSnackbar("Copied $url") }
                                },
                            )

                            OxyzTab.MESH -> MeshScreen(
                                state = state,
                                onToggleServer = vm::toggleLanServer,
                                onScanPeers = vm::scanPeers,
                                onAddPeer = vm::addManualPeer,
                                onPullPeer = vm::pullPeer,
                                onRemovePeer = vm::removePeer,
                                onCopyUrl = { url ->
                                    scope.launch { snackbarHostState.showSnackbar("Copied $url") }
                                },
                                onToggleLanPreview = vm::updateLanPublicPreview,
                            )

                            OxyzTab.QUEUE -> QueueScreen(
                                state = state,
                                onSpeedLimitChanged = vm::updateSpeedLimit,
                                onWifiOnlyChanged = vm::updateWifiOnly,
                                onAutoSyncChanged = vm::updateAutoSync,
                                onSyncNow = vm::syncNow,
                                onClearTempCache = vm::clearTempCache,
                                onClearLogs = vm::clearLogs,
                            )

                            OxyzTab.NODE -> NodeScreen(
                                state = state,
                                onEditProfile = { overlayMode = OverlayMode.EDIT_PROFILE },
                                onReplayIntro = { overlayMode = OverlayMode.INTRO },
                                onToggleSoundFx = vm::toggleSoundFx,
                                onToggleReduceAnimations = vm::toggleReduceAnimations,
                                onSaveRelayUrl = vm::saveRelayUrl,
                                onTestRelay = vm::testRelay,
                                onRotateKey = vm::rotateChannelKey,
                                onImportKey = vm::importChannelKey,
                                onExportSnapshot = {
                                    vm.exportSnapshot { json -> shareText(json) }
                                },
                                onNotify = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        ComposePostSheet(
            speedLimitKbps = state.config.speedLimitKbps,
            onDismiss = { showComposer = false },
            onSubmit = { caption, uri, kind ->
                vm.createPost(caption, uri, kind)
            },
        )
    }

    playingVideo?.let { videoPost ->
        VideoPlayerDialog(
            post = videoPost,
            onDismiss = { playingVideo = null },
        )
    }
}

@Composable
private fun OxyzTopBar(
    state: OxyzUiState,
    currentTab: OxyzTab,
    accent: Color,
    onToggleSound: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "oxyz",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.2).sp,
                ),
                color = accent,
            )
            LivePulseDot(
                color = if (state.serverStatus.running) PulseMint else IonAmber,
                size = 8.dp,
            )
            if (currentTab != OxyzTab.FEED) {
                Text(
                    text = "/ ${currentTab.label.lowercase()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextMuted,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier
                    .background(ElevatedCard.copy(alpha = 0.72f), CircleShape)
                    .testTag("header_sound_toggle"),
            ) {
                Icon(
                    imageVector = if (state.config.soundFxEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                    contentDescription = if (state.config.soundFxEnabled) "Sound FX On" else "Sound FX Off",
                    tint = if (state.config.soundFxEnabled) accent else TextMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
            StatusPill(
                text = when {
                    state.isQueueSyncing -> "%.0f KB/s".format(state.activeThroughputKbps)
                    state.connectivity.isOnline -> "ONLINE"
                    else -> "OFFLINE"
                },
                accent = when {
                    state.isQueueSyncing -> accent
                    state.connectivity.isOnline -> PulseMint
                    else -> IonAmber
                },
            )
        }
    }
}

@Composable
private fun OxyzBottomNav(
    currentTab: OxyzTab,
    accent: Color,
    queuedCount: Int,
    peerCount: Int,
    onSelectTab: (OxyzTab) -> Unit,
) {
    NavigationBar(
        containerColor = DeepSlateSurface.copy(alpha = 0.96f),
        contentColor = TextSecondary,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars,
    ) {
        OxyzTab.entries.forEach { tab ->
            val selected = tab == currentTab
            val badgeCount = when (tab) {
                OxyzTab.QUEUE -> queuedCount
                OxyzTab.MESH -> peerCount
                else -> 0
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    BadgedBox(
                        badge = {
                            if (badgeCount > 0) {
                                Badge(
                                    containerColor = if (tab == OxyzTab.QUEUE) IonAmber else PulseMint,
                                    contentColor = OnBrightAccent,
                                ) {
                                    Text("$badgeCount")
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = tabIcon(tab, selected),
                            contentDescription = tab.label,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = accent,
                    selectedTextColor = accent,
                    indicatorColor = accent.copy(alpha = 0.14f),
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted,
                ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun OxyzNavRail(
    currentTab: OxyzTab,
    accent: Color,
    queuedCount: Int,
    peerCount: Int,
    onSelectTab: (OxyzTab) -> Unit,
) {
    NavigationRail(
        containerColor = DeepSlateSurface,
        contentColor = TextSecondary,
        modifier = Modifier
            .fillMaxHeight()
            .width(84.dp),
    ) {
        Spacer(Modifier.weight(1f))
        OxyzTab.entries.forEach { tab ->
            val selected = tab == currentTab
            val badgeCount = when (tab) {
                OxyzTab.QUEUE -> queuedCount
                OxyzTab.MESH -> peerCount
                else -> 0
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    BadgedBox(
                        badge = {
                            if (badgeCount > 0) {
                                Badge(
                                    containerColor = if (tab == OxyzTab.QUEUE) IonAmber else PulseMint,
                                    contentColor = OnBrightAccent,
                                ) {
                                    Text("$badgeCount")
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = tabIcon(tab, selected),
                            contentDescription = tab.label,
                        )
                    }
                },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = accent,
                    selectedTextColor = accent,
                    indicatorColor = accent.copy(alpha = 0.14f),
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted,
                ),
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

private fun tabIcon(tab: OxyzTab, selected: Boolean) = when (tab) {
    OxyzTab.FEED -> if (selected) Icons.Filled.DynamicFeed else Icons.Outlined.DynamicFeed
    OxyzTab.MESH -> if (selected) Icons.Filled.Hub else Icons.Outlined.Hub
    OxyzTab.QUEUE -> if (selected) Icons.Filled.SyncAlt else Icons.Outlined.SyncAlt
    OxyzTab.NODE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
}
