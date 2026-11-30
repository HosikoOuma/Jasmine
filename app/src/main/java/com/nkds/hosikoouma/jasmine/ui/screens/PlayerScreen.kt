package com.nkds.hosikoouma.jasmine.ui.screens

import android.app.Activity
import android.os.Vibrator
import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.nkds.hosikoouma.jasmine.R
import com.nkds.hosikoouma.jasmine.core.models.ProgressBarStyle
import com.nkds.hosikoouma.jasmine.core.utils.VibrationUtils
import com.nkds.hosikoouma.jasmine.data.ShareHelper
import com.nkds.hosikoouma.jasmine.datamodels.Track
import com.nkds.hosikoouma.jasmine.ui.components.*
import com.nkds.hosikoouma.jasmine.ui.theme.JasmineTheme
import com.nkds.hosikoouma.jasmine.viewmodels.PlayerViewModel
import com.nkds.hosikoouma.jasmine.viewmodels.SettingsViewModel
import com.nkds.hosikoouma.jasmine.viewmodels.TrackViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.math.absoluteValue

// --- UI State ---
data class PlayerUiState(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val progress: Long = 0,
    val duration: Long = 0,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val isFavorite: Boolean = false,
    val systemVolume: Float = 0f,
    val progressStyle: ProgressBarStyle = ProgressBarStyle.STANDARD,
    val playbackSpeed: Float = 1f,
    val playbackPitch: Float = 1f,
    val playlist: List<Track> = emptyList(),
    val currentQueueIndex: Int = 0,
    val sourceName: String? = null,
    val controlsOrder: List<String> = listOf("shuffle", "previous", "play_pause", "next", "repeat")
)

private enum class PlayerDestination { PLAYER, QUEUE, LYRICS }

// --- Stateful Screen ---
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    trackViewModel: TrackViewModel,
    navController: NavController,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClose: () -> Unit,
    playerTransitionState: PlayerTransitionState
) {
    val currentTrack by viewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val duration by viewModel.duration.collectAsStateWithLifecycle()
    val shuffleEnabled by viewModel.shuffleModeEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val isFavorite by viewModel.isCurrentFavorite.collectAsStateWithLifecycle()
    val systemVolume by viewModel.systemVolume.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()
    val playbackPitch by viewModel.playbackPitch.collectAsStateWithLifecycle()
    val playlist by viewModel.playlist.collectAsStateWithLifecycle()
    val currentQueueIndex by viewModel.currentQueueIndex.collectAsStateWithLifecycle()
    val currentSource by viewModel.currentSource.collectAsStateWithLifecycle()

    val settingsViewModel: SettingsViewModel = viewModel()
    val settings by settingsViewModel.settingsState.collectAsStateWithLifecycle()

    val uiState = PlayerUiState(
        currentTrack = currentTrack,
        isPlaying = isPlaying,
        progress = progress,
        duration = duration,
        shuffleEnabled = shuffleEnabled,
        repeatMode = repeatMode,
        isFavorite = isFavorite,
        systemVolume = systemVolume,
        progressStyle = settings.progressBarStyle,
        playbackSpeed = playbackSpeed,
        playbackPitch = playbackPitch,
        playlist = playlist,
        currentQueueIndex = currentQueueIndex,
        sourceName = currentSource,
        controlsOrder = settings.playerControlsOrder
    )

    PlayerContent(
        uiState = uiState,
        onClose = onClose,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        playerTransitionState = playerTransitionState,
        onTogglePlayPause = viewModel::togglePlayPause,
        onSkipNext = viewModel::skipToNext,
        onSkipPrevious = viewModel::skipToPrevious,
        onSeek = viewModel::seekTo,
        onToggleShuffle = viewModel::toggleShuffle,
        onToggleRepeat = viewModel::toggleRepeatMode,
        onToggleFavorite = viewModel::toggleFavoriteCurrent,
        onSetSystemVolume = viewModel::setSystemVolume,
        onSetPlaybackSpeed = viewModel::setPlaybackSpeed,
        onSetPlaybackPitch = viewModel::setPlaybackPitch,
        onAddToQueue = { viewModel.addToQueue(it, showToast = true) },
        onPrepareForDeletion = viewModel::prepareForDeletion,
        onDeleteTracks = trackViewModel::deleteTracks,
        onLoadTracks = trackViewModel::loadTracks,
        onAddTrackToPlaylist = trackViewModel::addTrackToPlaylist,
        onSkipToItem = viewModel::skipToQueueItem,
        onSkipToMediaId = { /* no longer needed if skipToItem works */ },
        onShowToast = viewModel::showToast,
        navController = navController,
        queueScreen = { onCloseQueue -> QueueScreen(viewModel = viewModel, onClose = onCloseQueue) },
        lyricsScreen = { onCloseLyrics -> LyricsScreen(viewModel = viewModel, onClose = onCloseLyrics) },
        trackViewModel = trackViewModel
    )
}

// --- Stateless Content ---
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun PlayerContent(
    uiState: PlayerUiState,
    onClose: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSetSystemVolume: (Float) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetPlaybackPitch: (Float) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onPrepareForDeletion: (List<Track>) -> Unit,
    onDeleteTracks: (List<Track>) -> Unit,
    onLoadTracks: () -> Unit,
    onAddTrackToPlaylist: (Long, Long) -> Unit,
    onSkipToItem: (Int) -> Unit,
    onSkipToMediaId: (String) -> Unit = {},
    onShowToast: (Track?, ToastType, String?) -> Unit,
    navController: NavController = rememberNavController(),
    queueScreen: @Composable (onClose: () -> Unit) -> Unit = {},
    lyricsScreen: @Composable (onClose: () -> Unit) -> Unit = {},
    trackViewModel: TrackViewModel? = null,
    playerTransitionState: PlayerTransitionState? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var destination by rememberSaveable { mutableStateOf(PlayerDestination.PLAYER) }
    var showMoreActions by remember { mutableStateOf(false) }
    var showTrackInfo by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    var showShareBottomSheet by remember { mutableStateOf(false) }

    var showSpeedSheet by remember { mutableStateOf(false) }
    var showPitchSheet by remember { mutableStateOf(false) }

    // Блокируем взаимодействие, пока экран полностью не открылся или начал закрываться.
    val isInteractionEnabled = animatedVisibilityScope.transition.currentState == EnterExitState.Visible &&
            animatedVisibilityScope.transition.targetState == EnterExitState.Visible &&
            playerTransitionState?.isGestureInProgress != true && playerTransitionState?.isSettling != true

    val albumArtPlaybackScale by animateFloatAsState(
        targetValue = if (uiState.isPlaying) 1f else 0.9f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "albumArtPlaybackScale"
    )
    val albumArtPlaybackCornerExtra = animateDpAsState(
        targetValue = if (uiState.isPlaying) 0.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "albumArtPlaybackCornerExtra"
    )
    val albumArtCornerRadius = animatedVisibilityScope.transition.animateDp(
        transitionSpec = { tween(PlayerTransitionDuration, easing = LinearEasing) },
        label = "playerAlbumArtCornerRadius"
    ) { state ->
        if (state == EnterExitState.Visible) 32.dp else 8.dp
    }

    // Pager State & Sync
    val currentIndex = uiState.currentQueueIndex.coerceAtLeast(0)
    
    val pagerState = rememberPagerState(
        initialPage = currentIndex,
        pageCount = { uiState.playlist.size.coerceAtLeast(1) }
    )

    val isCoverDragged by pagerState.interactionSource.collectIsDraggedAsState()
    var wasCoverDragged by remember { mutableStateOf(false) }

    LaunchedEffect(currentIndex, uiState.currentTrack?.uid, uiState.playlist.getOrNull(currentIndex)?.uid) {
        if (uiState.playlist.getOrNull(currentIndex)?.uid == uiState.currentTrack?.uid &&
            pagerState.currentPage != currentIndex) {
            wasCoverDragged = false
            pagerState.scrollToPage(currentIndex)
        }
    }

    LaunchedEffect(isCoverDragged, pagerState.isScrollInProgress) {
        if (isCoverDragged) wasCoverDragged = true
        if (wasCoverDragged && !isCoverDragged && !pagerState.isScrollInProgress) {
            wasCoverDragged = false
            val page = pagerState.settledPage
            if (page != currentIndex && page in uiState.playlist.indices) {
                onSkipToItem(page)
            }
        }
    }

    // Both gestures seek the same parent transition as the mini player and its cover.
    var isBackingPlayer by remember { mutableStateOf(false) }
    var isClosingPlayer by remember { mutableStateOf(false) }

    val playerVisibilityProgress = animatedVisibilityScope.transition.animateFloat(
        transitionSpec = { tween(PlayerTransitionDuration, easing = LinearEasing) },
        label = "playerVisibilityProgress"
    ) { state ->
        if (state == EnterExitState.Visible) 0f else 1f
    }

    val closePlayer = {
        if (!isClosingPlayer) {
            isClosingPlayer = true
            onClose()
        }
    }

    val isAnySheetShown = showMoreActions || showTrackInfo || showDeleteDialog || showAddToPlaylistDialog || showSpeedSheet || showPitchSheet || showShareBottomSheet
    val canDismissPlayer = (isInteractionEnabled || playerTransitionState?.isGestureInProgress == true) && !isClosingPlayer &&
            destination == PlayerDestination.PLAYER && !isAnySheetShown

    PredictiveBackHandler(enabled = isInteractionEnabled && !isClosingPlayer && (destination != PlayerDestination.PLAYER || isAnySheetShown)) { progressFlow ->
        try {
            progressFlow.collect { }
            if (isAnySheetShown) {
                showMoreActions = false
                showTrackInfo = false
                showDeleteDialog = false
                showAddToPlaylistDialog = false
                showSpeedSheet = false
                showPitchSheet = false
                showShareBottomSheet = false
            } else {
                destination = PlayerDestination.PLAYER
            }
        } catch (_: CancellationException) { }
    }

    PredictiveBackHandler(enabled = canDismissPlayer) { progressFlow ->
        try {
            isBackingPlayer = true
            playerTransitionState?.beginCollapse()
            progressFlow.collect { backEvent ->
                playerTransitionState?.seekCollapse(backEvent.progress)
            }
            closePlayer()
        } catch (_: CancellationException) {
            playerTransitionState?.cancelCollapse()
        } finally {
            isBackingPlayer = false
        }
    }

    val overlayShape = remember(playerVisibilityProgress) {
        PlayerOverlayShape { playerContainerShape(playerVisibilityProgress.value) }
    }
    Box(
        modifier = with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(PlayerContainerKey),
                animatedVisibilityScope = animatedVisibilityScope,
                enter = fadeIn(tween(PlayerTransitionDuration, easing = LinearEasing)),
                exit = fadeOut(tween(PlayerTransitionDuration, easing = LinearEasing)),
                boundsTransform = { _, _ -> tween(PlayerTransitionDuration, easing = LinearEasing) },
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                clipInOverlayDuringTransition = OverlayClip(overlayShape)
            )
        }
            .fillMaxSize()
            .graphicsLayer {
                shape = playerContainerShape(playerVisibilityProgress.value)
                clip = true
            }
            .pointerInput(canDismissPlayer, isBackingPlayer) {
                if (!canDismissPlayer || isBackingPlayer) return@pointerInput

                val dragRange = 320.dp.toPx()
                val dismissThreshold = dragRange * 0.35f
                val flingThreshold = 1000.dp.toPx()
                val velocityTracker = VelocityTracker()
                var dragDistance = 0f

                detectVerticalDragGestures(
                    onDragStart = {
                        dragDistance = 0f
                        velocityTracker.resetTracking()
                        playerTransitionState?.beginCollapse()
                    },
                    onDragEnd = {
                        val velocity = velocityTracker.calculateVelocity().y
                        if (dragDistance >= dismissThreshold || (dragDistance > 16.dp.toPx() && velocity > flingThreshold)) {
                            closePlayer()
                        } else {
                            playerTransitionState?.cancelCollapse()
                        }
                    },
                    onDragCancel = {
                        if (!isClosingPlayer && !isBackingPlayer) {
                            playerTransitionState?.cancelCollapse()
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        dragDistance = (dragDistance + dragAmount).coerceIn(0f, dragRange)
                        // The container moves during the drag; track distance in a stable space.
                        velocityTracker.addPosition(change.uptimeMillis, Offset(0f, dragDistance))
                        playerTransitionState?.seekCollapse(dragDistance / dragRange)
                    }
                )
            }
    ) {
        PlayerBackground(albumArtUri = uiState.currentTrack?.albumArtUri)

        AnimatedContent(
            targetState = destination,
            modifier = with(sharedTransitionScope) { Modifier.skipToLookaheadSize() }
                .fillMaxSize()
                .graphicsLayer {
                    alpha = (1f - playerVisibilityProgress.value * 1.75f).coerceIn(0f, 1f)
                },
            transitionSpec = {
                val direction = if (targetState == PlayerDestination.QUEUE || initialState == PlayerDestination.LYRICS) {
                    AnimatedContentTransitionScope.SlideDirection.Right
                } else {
                    AnimatedContentTransitionScope.SlideDirection.Left
                }
                slideIntoContainer(
                    towards = direction,
                    animationSpec = tween(220)
                ) togetherWith slideOutOfContainer(
                    towards = direction,
                    animationSpec = tween(220)
                )
            },
            label = "playerDestination"
        ) { currentDestination ->
            when (currentDestination) {
                PlayerDestination.QUEUE -> queueScreen { destination = PlayerDestination.PLAYER }
                PlayerDestination.PLAYER -> BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.systemBars)
                        .padding(horizontal = 24.dp)
                ) {
                    // Reserve the expanded cover size so playback animations do not move the controls.
                    val coverSize = minOf(maxWidth * 0.9f, (maxHeight - 448.dp).coerceAtLeast(96.dp))
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(32.dp))

                        Box(modifier = Modifier.height(72.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (uiState.currentTrack?.isManual == true) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    shape = CircleShape,
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.from_queue), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else if (uiState.sourceName != null) {
                                Text(
                                    text = uiState.sourceName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(0.2f))

                        Box(
                            modifier = Modifier
                                .size(coverSize)
                                .clip(RoundedCornerShape(32.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            // Keep the shared element square and match its actual displayed bounds.
                            val albumArtSize = (coverSize - 8.dp) * albumArtPlaybackScale

                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize(),
                                beyondViewportPageCount = if (isInteractionEnabled) 1 else 0,
                                pageSpacing = 24.dp,
                                key = { page -> "p_${uiState.playlist.getOrNull(page)?.uid ?: page}" }
                            ) { page ->
                                val track = uiState.playlist.getOrNull(page) ?: uiState.currentTrack
                                val isCurrentPage = page == currentIndex

                                Box(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    with(sharedTransitionScope) {
                                        AlbumArt(
                                            albumArtUri = track?.albumArtUri,
                                            updateTrigger = track?.dateModified ?: 0L,
                                            modifier = Modifier
                                                .requiredSize(albumArtSize)
                                                .then(
                                                    if (isCurrentPage) {
                                                        Modifier.sharedElement(
                                                            rememberSharedContentState(key = "album_art_${track?.id}"),
                                                            animatedVisibilityScope = animatedVisibilityScope,
                                                            boundsTransform = { _, _ -> tween(PlayerTransitionDuration, easing = LinearEasing) },
                                                            zIndexInOverlay = 1f
                                                        )
                                                    } else Modifier
                                                ),
                                            shapeProvider = {
                                                RoundedCornerShape(
                                                    albumArtCornerRadius.value +
                                                        albumArtPlaybackCornerExtra.value *
                                                        (1f - playerVisibilityProgress.value)
                                                )
                                            },
                                            shadowElevation = 20.dp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(0.3f))

                        TrackInfoSection(
                            title = uiState.currentTrack?.title,
                            artist = uiState.currentTrack?.artist,
                            onArtistClick = if (isInteractionEnabled && !isBackingPlayer) {
                                {
                                    uiState.currentTrack?.artist
                                        ?.takeIf(String::isNotBlank)
                                        ?.let { artist ->
                                            val encoded = URLEncoder.encode(artist, StandardCharsets.UTF_8.toString())
                                            navController.navigate("artist_detail/$encoded")
                                            closePlayer()
                                        }
                                }
                            } else null
                        )

                        PlaybackProgressSection(
                            currentTrack = uiState.currentTrack,
                            progress = uiState.progress,
                            duration = uiState.duration,
                            progressStyle = uiState.progressStyle,
                            isPlaying = uiState.isPlaying,
                            onSeek = onSeek
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        PlaybackControlsSection(
                            isPlaying = uiState.isPlaying,
                            repeatMode = uiState.repeatMode,
                            shuffleEnabled = uiState.shuffleEnabled,
                            controlsOrder = uiState.controlsOrder,
                            onToggleRepeat = onToggleRepeat,
                            onToggleShuffle = onToggleShuffle,
                            onPrevious = onSkipPrevious,
                            onNext = onSkipNext,
                            onTogglePlayPause = onTogglePlayPause
                        )

                        Spacer(modifier = Modifier.weight(0.5f))

                        BottomActionsSection(
                            isFavorite = uiState.isFavorite,
                            onShowQueue = { if (canDismissPlayer && !isBackingPlayer) destination = PlayerDestination.QUEUE },
                            onToggleFavorite = onToggleFavorite,
                            onShowLyrics = { if (canDismissPlayer && !isBackingPlayer) destination = PlayerDestination.LYRICS },
                            onShowMore = { showMoreActions = true }
                        )
                    }
                }
                PlayerDestination.LYRICS -> lyricsScreen { destination = PlayerDestination.PLAYER }
            }
        }

        if (showMoreActions) {
            ModalBottomSheet(
                onDismissRequest = { showMoreActions = false },
                sheetState = rememberModalBottomSheetState(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp)
                ) {
                    var localVolume by remember { mutableStateOf(uiState.systemVolume) }
                    LaunchedEffect(uiState.systemVolume) { localVolume = uiState.systemVolume }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeDown, null, modifier = Modifier.size(20.dp))
                            Slider(
                                value = localVolume,
                                onValueChange = { 
                                    localVolume = it
                                    onSetSystemVolume(it) 
                                },
                                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                            )
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(20.dp))
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.heightIn(max = 400.dp)
                    ) {
                        item {
                            ActionCard(icon = Icons.Rounded.Speed, label = stringResource(R.string.speed), onClick = { showMoreActions = false; showSpeedSheet = true })
                        }
                        item {
                            ActionCard(icon = Icons.Rounded.GraphicEq, label = stringResource(R.string.pitch), onClick = { showMoreActions = false; showPitchSheet = true })
                        }
                        item {
                            ActionCard(
                                icon = Icons.Rounded.Album,
                                label = stringResource(R.string.album),
                                onClick = {
                                    uiState.currentTrack?.let { track ->
                                        val encoded = URLEncoder.encode(track.album, StandardCharsets.UTF_8.toString())
                                        navController.navigate("album_detail/$encoded")
                                        showMoreActions = false
                                        closePlayer()
                                    }
                                }
                            )
                        }
                        item {
                            ActionCard(
                                icon = Icons.Rounded.Person,
                                label = stringResource(R.string.artist),
                                onClick = {
                                    uiState.currentTrack?.let { track ->
                                        val encoded = URLEncoder.encode(track.artist, StandardCharsets.UTF_8.toString())
                                        navController.navigate("artist_detail/$encoded")
                                        showMoreActions = false
                                        closePlayer()
                                    }
                                }
                            )
                        }
                        item {
                            ActionCard(icon = Icons.Rounded.Queue, label = stringResource(R.string.add_to_queue), onClick = { uiState.currentTrack?.let { onAddToQueue(it) }; showMoreActions = false })
                        }
                        item {
                            ActionCard(icon = Icons.AutoMirrored.Rounded.PlaylistAdd, label = stringResource(R.string.playlist), onClick = { showMoreActions = false; showAddToPlaylistDialog = true })
                        }
                        item {
                            ActionCard(icon = Icons.Rounded.Info, label = stringResource(R.string.details), onClick = { showMoreActions = false; showTrackInfo = true })
                        }
                        item {
                            ActionCard(
                                icon = Icons.Rounded.Share,
                                label = stringResource(R.string.share),
                                onClick = {
                                    showMoreActions = false
                                    showShareBottomSheet = true
                                }
                            )
                        }
                        item {
                            ActionCard(
                                icon = Icons.Rounded.ContentCut,
                                label = stringResource(R.string.trim),
                                onClick = {
                                    uiState.currentTrack?.let { track ->
                                        navController.navigate("track_trim/${track.id}")
                                        showMoreActions = false
                                        closePlayer()
                                    }
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Surface(
                        onClick = {
                            showMoreActions = false
                            showDeleteDialog = true
                        },
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(R.string.delete_from_device), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (showSpeedSheet) {
            ParameterAdjustmentSheet(
                title = stringResource(R.string.playback_speed),
                value = uiState.playbackSpeed,
                valueRange = 0.25f..2.0f,
                steps = 6,
                icon = Icons.Rounded.Speed,
                onValueChange = onSetPlaybackSpeed,
                onReset = { onSetPlaybackSpeed(1.0f) },
                onDismiss = { showSpeedSheet = false },
                valueFormatter = { "%.2fx".format(it) }
            )
        }

        if (showPitchSheet) {
            ParameterAdjustmentSheet(
                title = stringResource(R.string.playback_pitch),
                value = uiState.playbackPitch,
                valueRange = 0.5f..2.0f,
                steps = 5,
                icon = Icons.Rounded.GraphicEq,
                onValueChange = onSetPlaybackPitch,
                onReset = { onSetPlaybackPitch(1.0f) },
                onDismiss = { showPitchSheet = false },
                valueFormatter = { "%.2f".format(it) }
            )
        }

        if (showAddToPlaylistDialog && uiState.currentTrack != null && trackViewModel != null) {
            AddToPlaylistDialog(
                onDismissRequest = { showAddToPlaylistDialog = false },
                onPlaylistSelected = { playlistId ->
                    // Вызываем только метод ViewModel. Он сам решит, какой тост показать.
                    onAddTrackToPlaylist(playlistId, uiState.currentTrack.id)
                    showAddToPlaylistDialog = false
                },
                trackViewModel = trackViewModel
            )
        }

        if (showDeleteDialog && uiState.currentTrack != null) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text(stringResource(R.string.delete_track_title)) },
                text = { Text(stringResource(R.string.delete_track_message, uiState.currentTrack.title)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteDialog = false
                            onPrepareForDeletion(listOf(uiState.currentTrack))
                            onDeleteTracks(listOf(uiState.currentTrack))
                        }
                    ) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.cancel)) }
                },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp)
            )
        }

        if (showTrackInfo && uiState.currentTrack != null) {
            TrackInfoBottomSheet(
                track = uiState.currentTrack,
                onDismissRequest = { showTrackInfo = false },
                onArtistClick = { artist ->
                    val encodedName = URLEncoder.encode(artist, StandardCharsets.UTF_8.toString())
                    navController.navigate("artist_detail/$encodedName")
                    closePlayer()
                },
                onAlbumClick = { album ->
                    val encodedName = URLEncoder.encode(album, StandardCharsets.UTF_8.toString())
                    navController.navigate("album_detail/$encodedName")
                    closePlayer()
                }
            )
        }

        if (showShareBottomSheet && uiState.currentTrack != null) {
            TrackShareBottomSheet(
                track = uiState.currentTrack,
                onDismissRequest = { showShareBottomSheet = false }
            )
        }
    }
}

// --- Internal Components ---

@Composable
fun TrackInfoSection(title: String?, artist: String?, onArtistClick: (() -> Unit)? = null) {
    Column(modifier = Modifier.fillMaxWidth().height(72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title ?: stringResource(R.string.unknown_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.basicMarquee())
        Spacer(modifier = Modifier.height(4.dp))
        val canOpenArtist = artist?.isNotBlank() == true && onArtistClick != null
        Text(
            text = artist ?: stringResource(R.string.unknown_artist),
            style = MaterialTheme.typography.bodyLarge,
            color = if (canOpenArtist) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .basicMarquee()
                .clickable(enabled = canOpenArtist) { onArtistClick?.invoke() }
        )
    }
}

@Composable
fun PlaybackProgressSection(
    currentTrack: Track?,
    progress: Long,
    duration: Long,
    progressStyle: ProgressBarStyle,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit
) {
    key(currentTrack?.uid) {
        PlayerSeekBar(
            progress = progress,
            duration = duration,
            style = progressStyle,
            isPlaying = isPlaying,
            onSeek = onSeek
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlaybackControlsSection(
    isPlaying: Boolean,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    controlsOrder: List<String>,
    onToggleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTogglePlayPause: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    val repeatDescription = stringResource(
        when (repeatMode) {
            Player.REPEAT_MODE_ONE -> R.string.player_repeat_one
            Player.REPEAT_MODE_ALL -> R.string.player_repeat_all
            else -> R.string.player_repeat_off
        }
    )
    val labels = mapOf(
        "shuffle" to stringResource(R.string.player_shuffle),
        "previous" to stringResource(R.string.player_previous),
        "play_pause" to stringResource(if (isPlaying) R.string.player_pause else R.string.player_play),
        "next" to stringResource(R.string.player_next),
        "repeat" to stringResource(R.string.player_repeat)
    )
    val actions = mapOf(
        "shuffle" to onToggleShuffle,
        "previous" to onPrevious,
        "play_pause" to onTogglePlayPause,
        "next" to onNext,
        "repeat" to onToggleRepeat
    )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val visibleControls = controlsOrder.filter { it in actions }.distinct()
        val controlCount = visibleControls.size.coerceAtLeast(1)
        val gap = when {
            maxWidth >= 288.dp -> 4.dp
            maxWidth >= 260.dp -> 2.dp
            else -> 0.dp
        }
        val baseButtonSize = ((maxWidth - gap * (controlCount - 1)) / controlCount)
            .coerceAtMost(48.dp)
            .coerceAtLeast(1.dp)
        val skipCount = visibleControls.count { it == "previous" || it == "next" }
        val standardCount = controlCount - skipCount - if ("play_pause" in visibleControls) 1 else 0
        val skipSize = if (maxWidth >= 304.dp) 52.dp else baseButtonSize
        val playSize = (
            maxWidth - gap * (controlCount - 1) - skipSize * skipCount - baseButtonSize * standardCount
        ).coerceIn(baseButtonSize, 88.dp)

        ButtonGroup(
            modifier = Modifier.fillMaxWidth().height(88.dp),
            overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) },
            expandedRatio = 0.16f,
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleControls.forEach { control ->
                val onClick = {
                    VibrationUtils.performLongPressHaptic(haptic)
                    actions.getValue(control).invoke()
                }
                customItem(
                    buttonGroupContent = {
                        key(control) {
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val isPlay = control == "play_pause"
                            val isSkip = control == "previous" || control == "next"
                            val isPrimaryControl = isPlay || isSkip
                            val pressScale by animateFloatAsState(
                                targetValue = if (isPressed) {
                                    if (isPrimaryControl) 0.92f else 0.95f
                                } else 1f,
                                animationSpec = spring(
                                    dampingRatio = if (isPrimaryControl) 0.5f else 0.75f,
                                    stiffness = if (isPrimaryControl) 420f else Spring.StiffnessMedium
                                ),
                                label = "${control}PressScale"
                            )
                            val iconRotation by animateFloatAsState(
                                targetValue = when {
                                    !isPressed || !isSkip -> 0f
                                    control == "previous" -> -12f
                                    else -> 12f
                                },
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
                                label = "${control}IconRotation"
                            )
                            val buttonSize = if (isPlay) playSize else if (isSkip) skipSize else baseButtonSize
                            val buttonModifier = Modifier
                                .animateWidth(
                                    interactionSource,
                                    compressionLimit = (buttonSize - 48.dp).coerceIn(0.dp, if (isPrimaryControl) 10.dp else 4.dp)
                                )
                                .size(buttonSize)
                                .graphicsLayer { scaleX = pressScale; scaleY = pressScale }

                            when (control) {
                                "play_pause" -> {
                                    val cornerPercent by animateIntAsState(
                                        targetValue = if (isPressed) 35 else if (isPlaying) 50 else 28,
                                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                                        label = "playPauseCorner"
                                    )
                                    FilledIconButton(
                                        onClick = onClick,
                                        modifier = buttonModifier,
                                        interactionSource = interactionSource,
                                        shape = RoundedCornerShape(cornerPercent)
                                    ) {
                                        AnimatedContent(
                                            targetState = isPlaying,
                                            transitionSpec = {
                                                (fadeIn(tween(100)) + scaleIn(
                                                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
                                                    initialScale = 0.65f
                                                ) + slideInVertically { it / 3 }) togetherWith
                                                    (fadeOut(tween(80)) + scaleOut(targetScale = 0.7f) + slideOutVertically { -it / 4 })
                                            },
                                            label = "playerPlayPauseIcon"
                                        ) { playing ->
                                            Icon(
                                                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = labels.getValue(control),
                                                modifier = Modifier.size(40.dp)
                                            )
                                        }
                                    }
                                }
                                "shuffle" -> FilledTonalIconToggleButton(
                                    checked = shuffleEnabled,
                                    onCheckedChange = { onClick() },
                                    modifier = buttonModifier,
                                    interactionSource = interactionSource,
                                    shapes = IconToggleButtonShapes(
                                        shape = CircleShape,
                                        pressedShape = RoundedCornerShape(14.dp),
                                        checkedShape = RoundedCornerShape(16.dp)
                                    ),
                                    colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                ) {
                                    Icon(Icons.Rounded.Shuffle, labels.getValue(control), Modifier.size(24.dp))
                                }
                                "repeat" -> {
                                    val repeatEnabled = repeatMode != Player.REPEAT_MODE_OFF
                                    FilledTonalIconButton(
                                        onClick = onClick,
                                        modifier = buttonModifier.semantics { stateDescription = repeatDescription },
                                        interactionSource = interactionSource,
                                        shapes = IconButtonShapes(
                                            shape = if (repeatEnabled) RoundedCornerShape(16.dp) else CircleShape,
                                            pressedShape = RoundedCornerShape(14.dp)
                                        ),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = if (repeatEnabled) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                            contentColor = if (repeatEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    ) {
                                        Icon(
                                            if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                            labels.getValue(control),
                                            Modifier.size(24.dp)
                                        )
                                    }
                                }
                                else -> FilledTonalIconButton(
                                    onClick = onClick,
                                    modifier = buttonModifier,
                                    interactionSource = interactionSource,
                                    shapes = IconButtonShapes(
                                        shape = CircleShape,
                                        pressedShape = RoundedCornerShape(16.dp)
                                    )
                                ) {
                                    Icon(
                                        if (control == "previous") Icons.Rounded.SkipPrevious else Icons.Rounded.SkipNext,
                                        labels.getValue(control),
                                        Modifier.size(32.dp).graphicsLayer { rotationZ = iconRotation }
                                    )
                                }
                            }
                        }
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(labels.getValue(control)) },
                            onClick = { onClick(); menuState.dismiss() }
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun BottomActionsSection(
    isFavorite: Boolean,
    onShowQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShowLyrics: () -> Unit,
    onShowMore: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedControlIcon(Icons.AutoMirrored.Rounded.PlaylistPlay, size = 28.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant, onClick = { VibrationUtils.performLongPressHaptic(haptic); onShowQueue() })
        AnimatedControlIcon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, size = 26.dp, tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, onClick = { VibrationUtils.performLongPressHaptic(haptic); onToggleFavorite() })
        AnimatedControlIcon(Icons.Rounded.Lyrics, size = 26.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant, onClick = { VibrationUtils.performLongPressHaptic(haptic); onShowLyrics() })
        AnimatedControlIcon(Icons.Rounded.MoreHoriz, size = 28.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant, onClick = { VibrationUtils.performLongPressHaptic(haptic); onShowMore() })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParameterAdjustmentSheet(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    icon: ImageVector,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    valueFormatter: (Float) -> String
) {
    val context = LocalContext.current
    val vibrator = remember { context.getSystemService(Vibrator::class.java) }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = valueFormatter(value),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(32.dp))

            Slider(
                value = value,
                onValueChange = {
                    if (it != value) {
                        VibrationUtils.tickVibrate(vibrator)
                        onValueChange(it)
                    }
                },
                valueRange = valueRange,
                steps = steps,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
                presets.forEach { preset ->
                    if (preset in valueRange) {
                        FilterChip(
                            selected = value == preset,
                            onClick = {
                                if (value != preset) {
                                    VibrationUtils.tickVibrate(vibrator)
                                    onValueChange(preset)
                                }
                            },
                            label = { Text(valueFormatter(preset)) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    VibrationUtils.tickVibrate(vibrator)
                    onReset()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp).bouncingClickable { onReset() },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Text(stringResource(R.string.reset_to_default), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ActionCard(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .bouncingClickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AnimatedControlIcon(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 28.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.85f else 1f, animationSpec = spring(stiffness = Spring.StiffnessMedium), label = "iconScale")

    IconButton(onClick = onClick, interactionSource = interactionSource, modifier = modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(size))
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview(name = "Player", showBackground = true, widthDp = 412, heightDp = 892)
@Preview(name = "Compact player", showBackground = true, widthDp = 320, heightDp = 640)
@Composable
fun PlayerPreview() {
    JasmineTheme {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                PlayerContent(
                    uiState = PlayerUiState(
                        currentTrack = Track(
                            id = 1,
                            title = "Sample Song",
                            artist = "Sample Artist",
                            album = "Sample Album",
                            duration = 300000,
                            contentUri = android.net.Uri.EMPTY,
                            albumArtUri = null
                        ),
                        isPlaying = true,
                        progress = 120000,
                        duration = 300000,
                        isFavorite = true
                    ),
                    onClose = {},
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@AnimatedVisibility,
                    onTogglePlayPause = {},
                    onSkipNext = {},
                    onSkipPrevious = {},
                    onSeek = {},
                    onToggleShuffle = {},
                    onToggleRepeat = {},
                    onToggleFavorite = {},
                    onSetSystemVolume = {},
                    onSetPlaybackSpeed = {},
                    onSetPlaybackPitch = {},
                    onAddToQueue = {},
                    onPrepareForDeletion = {},
                    onDeleteTracks = {},
                    onLoadTracks = {},
                    onAddTrackToPlaylist = { _, _ -> },
                    onSkipToItem = {},
                    onShowToast = { _, _, _ -> }
                )
            }
        }
    }
}
