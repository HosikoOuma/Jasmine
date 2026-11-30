package com.nkds.hosikoouma.jasmine.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nkds.hosikoouma.jasmine.R
import com.nkds.hosikoouma.jasmine.core.models.ProgressBarStyle
import com.nkds.hosikoouma.jasmine.datamodels.LyricsLine
import com.nkds.hosikoouma.jasmine.datamodels.Track
import com.nkds.hosikoouma.jasmine.ui.components.PlayerSeekBar
import com.nkds.hosikoouma.jasmine.ui.components.TrackCard
import com.nkds.hosikoouma.jasmine.ui.theme.JasmineTheme
import com.nkds.hosikoouma.jasmine.viewmodels.PlayerViewModel
import com.nkds.hosikoouma.jasmine.viewmodels.SettingsViewModel

// --- UI State ---
data class LyricsUiState(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val progress: Long = 0,
    val duration: Long = 0,
    val progressStyle: ProgressBarStyle = ProgressBarStyle.STANDARD,
    val showPlaybackPanel: Boolean = true,
    val playbackSpeed: Float = 1f,
    val localLyrics: String? = null,
    val remotePlainLyrics: String? = null,
    val syncedLocal: List<LyricsLine>? = null,
    val syncedRemote: List<LyricsLine>? = null,
    val isLoading: Boolean = false
)

// --- Stateful Screen ---
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LyricsScreen(
    viewModel: PlayerViewModel,
    onClose: () -> Unit
) {
    val currentTrack by viewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val duration by viewModel.duration.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()
    val settingsViewModel: SettingsViewModel = viewModel()
    val settings by settingsViewModel.settingsState.collectAsStateWithLifecycle()
    val localLyrics by viewModel.localLyrics.collectAsStateWithLifecycle()
    val remoteLyrics by viewModel.remoteLyrics.collectAsStateWithLifecycle()
    val syncedLocal by viewModel.syncedLocalLyrics.collectAsStateWithLifecycle()
    val syncedRemote by viewModel.syncedRemoteLyrics.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingLyrics.collectAsStateWithLifecycle()

    // Запускаем загрузку текста только при открытии экрана
    LaunchedEffect(currentTrack) {
        if (currentTrack != null) {
            viewModel.loadLyricsForCurrentTrack()
        }
    }

    val uiState = LyricsUiState(
        currentTrack = currentTrack,
        isPlaying = isPlaying,
        progress = progress,
        duration = duration,
        progressStyle = settings.progressBarStyle,
        showPlaybackPanel = settings.showLyricsPlaybackPanel,
        playbackSpeed = playbackSpeed,
        localLyrics = localLyrics,
        remotePlainLyrics = remoteLyrics?.plainLyrics,
        syncedLocal = syncedLocal,
        syncedRemote = syncedRemote,
        isLoading = isLoading
    )

    LyricsContent(
        uiState = uiState,
        onClose = onClose,
        onSeek = viewModel::seekTo,
        onTogglePlayPause = viewModel::togglePlayPause,
        onPrevious = viewModel::skipToPrevious,
        onNext = viewModel::skipToNext,
        onRetry = { viewModel.loadLyricsForCurrentTrack(forceReload = true) }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LyricsContent(
    uiState: LyricsUiState,
    onClose: () -> Unit,
    onSeek: (Long) -> Unit,
    onTogglePlayPause: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    var isLrcLibMode by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            // Header
            LyricsHeader(isLrcLibMode, onModeChange = { isLrcLibMode = it }, onClose = onClose)

            // Track Section
            uiState.currentTrack?.let { track ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        TrackCard(
                            track = track,
                            isCurrent = true,
                            isPlaying = uiState.isPlaying,
                            onClick = {},

                        )

                }
            }

            // Divider
            LyricsDivider()

            // Lyrics Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                if (uiState.isLoading) {
                    LoadingIndicator(modifier = Modifier.align(Alignment.Center))
                } else {
                    val currentSynced = if (isLrcLibMode) uiState.syncedRemote else uiState.syncedLocal
                    val currentPlain = if (isLrcLibMode) uiState.remotePlainLyrics else uiState.localLyrics

                    when {
                        !currentSynced.isNullOrEmpty() -> {
                            SyncedLyricsView(
                                lines = currentSynced,
                                currentProgress = uiState.progress,
                                haptic = haptic,
                                onSeek = onSeek,
                                isPlaying = uiState.isPlaying,
                                playbackSpeed = uiState.playbackSpeed
                            )
                        }
                        !currentPlain.isNullOrBlank() -> {
                            PlainLyricsView(currentPlain)
                        }
                        else -> {
                            val msg = if (isLrcLibMode) stringResource(R.string.no_lyrics_lrclib) else stringResource(R.string.no_lyrics_local)
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(msg, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                                TextButton(onClick = onRetry) {
                                    Text(stringResource(R.string.lyrics_retry))
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.showPlaybackPanel) {
                LyricsPlaybackControls(
                    uiState = uiState,
                    onSeek = onSeek,
                    onPrevious = onPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onNext = onNext,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LyricsPlaybackControls(
    uiState: LyricsUiState,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        PlayerSeekBar(
            progress = uiState.progress,
            duration = uiState.duration,
            style = uiState.progressStyle,
            isPlaying = uiState.isPlaying,
            onSeek = onSeek
        )

        Spacer(Modifier.height(4.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val gap = 8.dp
            val buttonWidth = ((maxWidth - gap * 2) / 3).coerceAtLeast(1.dp)
            val controls = listOf(
                "previous" to onPrevious,
                "play_pause" to onTogglePlayPause,
                "next" to onNext
            )

            ButtonGroup(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) },
                expandedRatio = 0.16f,
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                controls.forEach { (control, onClick) ->
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember(control) { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val pressScale by animateFloatAsState(
                                targetValue = if (isPressed) 0.92f else 1f,
                                animationSpec = spring(dampingRatio = 0.5f, stiffness = 420f),
                                label = "lyrics${control}PressScale"
                            )
                            val iconRotation by animateFloatAsState(
                                targetValue = when {
                                    !isPressed || control == "play_pause" -> 0f
                                    control == "previous" -> -12f
                                    else -> 12f
                                },
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
                                label = "lyrics${control}IconRotation"
                            )
                            val playCornerRadius by animateDpAsState(
                                targetValue = if (isPressed) 22.dp else 14.dp,
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                                label = "lyricsPlayCornerRadius"
                            )
                            val isPlayPause = control == "play_pause"
                            val label = when (control) {
                                "previous" -> stringResource(R.string.player_previous)
                                "next" -> stringResource(R.string.player_next)
                                else -> stringResource(if (uiState.isPlaying) R.string.player_pause else R.string.player_play)
                            }
                            val shape = IconButtonShapes(
                                shape = RoundedCornerShape(if (isPlayPause) 18.dp else 16.dp),
                                pressedShape = RoundedCornerShape(20.dp)
                            )

                            if (isPlayPause) {
                                FilledIconButton(
                                    onClick = onClick,
                                    modifier = Modifier
                                        .animateWidth(interactionSource, compressionLimit = 10.dp)
                                        .width(buttonWidth)
                                        .height(42.dp)
                                        .graphicsLayer { scaleX = pressScale; scaleY = pressScale },
                                    interactionSource = interactionSource,
                                    shape = RoundedCornerShape(playCornerRadius)
                                ) {
                                    AnimatedContent(
                                        targetState = uiState.isPlaying,
                                        transitionSpec = {
                                            (fadeIn(tween(100)) + scaleIn(
                                                animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
                                                initialScale = 0.65f
                                            ) + slideInVertically { it / 3 }) togetherWith
                                                (fadeOut(tween(80)) + scaleOut(targetScale = 0.7f) + slideOutVertically { -it / 4 })
                                        },
                                        label = "lyricsPlayPauseIcon"
                                    ) { playing ->
                                        Icon(
                                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = label,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            } else {
                                FilledTonalIconButton(
                                    onClick = onClick,
                                    modifier = Modifier
                                        .animateWidth(interactionSource, compressionLimit = 10.dp)
                                        .width(buttonWidth)
                                        .height(42.dp)
                                        .graphicsLayer { scaleX = pressScale; scaleY = pressScale },
                                    interactionSource = interactionSource,
                                    shapes = shape
                                ) {
                                    Icon(
                                        imageVector = if (control == "previous") Icons.Rounded.SkipPrevious else Icons.Rounded.SkipNext,
                                        contentDescription = label,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .graphicsLayer { rotationZ = iconRotation }
                                    )
                                }
                            }
                        },
                        menuContent = { menuState ->
                            val label = when (control) {
                                "previous" -> stringResource(R.string.player_previous)
                                "next" -> stringResource(R.string.player_next)
                                else -> stringResource(if (uiState.isPlaying) R.string.player_pause else R.string.player_play)
                            }
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { onClick(); menuState.dismiss() }
                            )
                        }
                    )
                }
            }
        }
    }
}

// --- Internal Components ---

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LyricsHeader(isLrcLibMode: Boolean, onModeChange: (Boolean) -> Unit, onClose: () -> Unit) {
    val localLabel = stringResource(R.string.lyrics_local)
    val lrcLibLabel = stringResource(R.string.lyrics_lrclib)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = stringResource(R.string.lyrics),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        ButtonGroup(
            modifier = Modifier.fillMaxWidth(),
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            }
        ) {
            toggleableItem(
                checked = !isLrcLibMode,
                label = localLabel,
                onCheckedChange = { onModeChange(false) },
                weight = 1f
            )
            toggleableItem(
                checked = isLrcLibMode,
                label = lrcLibLabel,
                onCheckedChange = { onModeChange(true) },
                weight = 1f
            )
        }
    }
}

@Composable
private fun LyricsDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    )
}

@Composable
fun SyncedLyricsView(
    lines: List<LyricsLine>,
    currentProgress: Long,
    haptic: HapticFeedback,
    onSeek: (Long) -> Unit,
    isPlaying: Boolean = false,
    playbackSpeed: Float = 1f
) {
    val listState = rememberLazyListState()
    var displayProgressMs by remember(lines) { mutableDoubleStateOf(currentProgress.toDouble()) }
    LaunchedEffect(currentProgress, isPlaying, playbackSpeed) {
        displayProgressMs = currentProgress.toDouble()
        if (!isPlaying) return@LaunchedEffect

        var firstFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (firstFrameNanos == 0L) {
                    firstFrameNanos = frameNanos
                } else {
                    val elapsedMs = (frameNanos - firstFrameNanos) / 1_000_000.0
                    displayProgressMs = currentProgress + elapsedMs * playbackSpeed.coerceAtLeast(0f)
                }
            }
        }
    }
    val currentLineIndex = lines.indexOfLast { it.timestamp <= displayProgressMs }
    var isFollowingCurrentLine by remember { mutableStateOf(true) }
    val isDragged by listState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(isDragged) {
        if (isDragged) isFollowingCurrentLine = false
    }

    LaunchedEffect(currentLineIndex, isFollowingCurrentLine) {
        if (currentLineIndex >= 0 && isFollowingCurrentLine) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            listState.animateScrollToItem(index = currentLineIndex, scrollOffset = -400)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            itemsIndexed(lines) { index, line ->
                val isCurrent = index == currentLineIndex
                val nextTimestamp = lines.getOrNull(index + 1)?.timestamp
                val fillDurationLimit = maxOf(2_000L, line.text.length * 200L)
                val timeUntilNextLine = (nextTimestamp ?: Long.MAX_VALUE) - line.timestamp
                val lineDuration = minOf(timeUntilNextLine.coerceAtLeast(1L), fillDurationLimit)
                val lineProgress = if (isCurrent) {
                    ((displayProgressMs - line.timestamp) / lineDuration).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
                LyricsLineItem(
                    line = line,
                    isCurrent = isCurrent,
                    haptic = haptic,
                    onSeek = { timestamp ->
                        isFollowingCurrentLine = true
                        onSeek(timestamp)
                    },
                    lineProgress = lineProgress,
                    wordPositionMs = displayProgressMs
                )
            }
            item { Spacer(modifier = Modifier.height(400.dp)) }
        }

        AnimatedVisibility(
            visible = !isFollowingCurrentLine && currentLineIndex >= 0,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Button(onClick = { isFollowingCurrentLine = true }) {
                Icon(Icons.Rounded.MyLocation, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.lyrics_follow_current))
            }
        }
    }
}

@Composable
fun LyricsLineItem(
    line: LyricsLine,
    isCurrent: Boolean,
    haptic: HapticFeedback,
    onSeek: (Long) -> Unit,
    lineProgress: Float = 0f,
    wordPositionMs: Double = 0.0
) {
    val color by animateColorAsState(
        targetValue = if (isCurrent) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
        animationSpec = tween(400),
        label = "color"
    )
    val scale by animateFloatAsState(
        targetValue = if (isCurrent) 1.0f else 0.9f,
        animationSpec = tween(400),
        label = "scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (isCurrent) 1f else 0.4f,
        animationSpec = tween(400),
        label = "alpha"
    )
    val animatedLineProgress = if (isCurrent) lineProgress.coerceIn(0f, 1f) else 0f
    var textLayoutResult by remember(line.text) {
        mutableStateOf<TextLayoutResult?>(null)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
            .scale(scale)
            .alpha(alpha)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onSeek(line.timestamp)
            },
        contentAlignment = Alignment.Center
    ) {
        if (line.text.isBlank() || line.text.contains("instrumental", ignoreCase = true) || line.text == "♪") {
            InstrumentalAnimation(isCurrent, color)
        } else {
            val inactiveColor = if (isCurrent) {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            } else {
                color
            }
            val textStyle = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Black,
                fontSize = 28.sp,
                lineHeight = 38.sp
            )
            Text(
                text = line.text,
                modifier = Modifier.fillMaxWidth(),
                style = textStyle,
                color = inactiveColor,
                textAlign = TextAlign.Center,
                onTextLayout = { layout ->
                    textLayoutResult = layout
                }
            )
            if (isCurrent && animatedLineProgress > 0f) {
                Text(
                    text = line.text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawWithContent {
                            val layout = textLayoutResult ?: return@drawWithContent
                            val timedWords = line.words
                            if (!timedWords.isNullOrEmpty()) {
                                drawWordSyncedText(layout, timedWords, wordPositionMs)
                            } else {
                                drawApproximateLineFill(layout.toLyricsLineBounds(), animatedLineProgress)
                            }
                        }
                        .clearAndSetSemantics { },
                    style = textStyle,
                    color = color,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.ContentDrawScope.drawWordSyncedText(
    layout: TextLayoutResult,
    words: List<com.nkds.hosikoouma.jasmine.datamodels.LyricsWord>,
    positionMs: Double
) {
    val drawTextContent = { this@drawWordSyncedText.drawContent() }
    val completedPaths = Path()
    var hasCompletedWords = false
    var activeWord: com.nkds.hosikoouma.jasmine.datamodels.LyricsWord? = null

    for (word in words) {
        when {
            positionMs >= word.endTime -> {
                completedPaths.addPath(layout.getPathForRange(word.startOffset, word.endOffset))
                hasCompletedWords = true
            }
            positionMs >= word.startTime -> {
                activeWord = word
                break
            }
        }
    }

    if (hasCompletedWords) {
        clipPath(completedPaths) { drawTextContent() }
    }

    val word = activeWord ?: return
    val progress = ((positionMs - word.startTime) / (word.endTime - word.startTime).coerceAtLeast(1L))
        .toFloat().coerceIn(0f, 1f)
    if (progress <= 0f) return

    val wordPath = layout.getPathForRange(word.startOffset, word.endOffset)
    val bounds = wordPath.getBounds()
    if (bounds.isEmpty || bounds.width <= 0f || bounds.height <= 0f) return

    val lineIndex = layout.getLineForOffset(word.startOffset.coerceAtMost(layout.layoutInput.text.length))
    val isRtl = layout.getParagraphDirection(lineIndex) == ResolvedTextDirection.Rtl
    val fillBounds = LyricsTextLineBounds(
        left = bounds.left,
        top = bounds.top,
        right = bounds.right,
        bottom = bounds.bottom,
        isRtl = isRtl
    )
    val filledWidth = bounds.width * progress
    val feather = 12.dp.toPx().coerceAtMost(bounds.width)
    val fillEdge = if (isRtl) bounds.right - filledWidth else bounds.left + filledWidth
    val clipLeft = if (isRtl) (fillEdge - feather).coerceAtLeast(bounds.left) else bounds.left
    val clipRight = if (isRtl) bounds.right else (fillEdge + feather).coerceAtMost(bounds.right)

    drawContext.canvas.saveLayer(bounds, Paint())
    try {
        clipPath(wordPath) {
            clipRect(clipLeft, bounds.top, clipRight, bounds.bottom) { drawTextContent() }
        }
        drawRect(
            brush = horizontalFillMask(fillBounds, filledWidth, feather),
            topLeft = Offset(bounds.left, bounds.top),
            size = Size(bounds.width, bounds.height),
            blendMode = BlendMode.DstIn
        )
    } finally {
        drawContext.canvas.restore()
    }
}

private fun androidx.compose.ui.graphics.drawscope.ContentDrawScope.drawApproximateLineFill(
    lineBounds: List<LyricsTextLineBounds>,
    progress: Float
) {
    val drawTextContent = { this@drawApproximateLineFill.drawContent() }
    if (lineBounds.isEmpty() || progress <= 0f) return

    var remainingWidth = lineBounds.sumOf { it.width.toDouble() }.toFloat() * progress
    lineBounds.forEach { bounds ->
        val filledWidth = remainingWidth.coerceIn(0f, bounds.width)
        if (filledWidth > 0f) {
            val lineRect = Rect(bounds.left, bounds.top, bounds.right, bounds.bottom)
            val feather = 28.dp.toPx().coerceAtMost(bounds.width)
            val fillEdge = if (bounds.isRtl) bounds.right - filledWidth else bounds.left + filledWidth
            val clipLeft = if (bounds.isRtl) (fillEdge - feather).coerceAtLeast(bounds.left) else bounds.left
            val clipRight = if (bounds.isRtl) bounds.right else (fillEdge + feather).coerceAtMost(bounds.right)

            drawContext.canvas.saveLayer(lineRect, Paint())
            try {
                clipRect(clipLeft, bounds.top, clipRight, bounds.bottom) { drawTextContent() }
                drawRect(
                    brush = horizontalFillMask(bounds, filledWidth, feather),
                    topLeft = Offset(bounds.left, bounds.top),
                    size = Size(bounds.width, bounds.bottom - bounds.top),
                    blendMode = BlendMode.DstIn
                )
            } finally {
                drawContext.canvas.restore()
            }
        }
        remainingWidth -= bounds.width
    }
}

private data class LyricsTextLineBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val isRtl: Boolean
) {
    val width: Float get() = right - left
}

private fun TextLayoutResult.toLyricsLineBounds(): List<LyricsTextLineBounds> =
    (0 until lineCount).map { line ->
        LyricsTextLineBounds(
            left = getLineLeft(line),
            top = getLineTop(line),
            right = getLineRight(line),
            bottom = getLineBottom(line),
            isRtl = getParagraphDirection(line) == ResolvedTextDirection.Rtl
        )
    }

private fun horizontalFillMask(
    bounds: LyricsTextLineBounds,
    filledWidth: Float,
    feather: Float
): Brush {
    val width = bounds.width.coerceAtLeast(1f)
    val fraction = (filledWidth / width).coerceIn(0f, 1f)
    if (fraction >= 1f) return Brush.horizontalGradient(listOf(Color.White, Color.White))

    val featherFraction = (feather / width).coerceIn(0f, 1f)
    val colorStops = if (bounds.isRtl) {
        val solidStart = 1f - fraction
        val fadeStart = (solidStart - featherFraction).coerceAtLeast(0f)
        if (fadeStart == 0f) {
            arrayOf(0f to Color.Transparent, solidStart to Color.White, 1f to Color.White)
        } else {
            arrayOf(
                0f to Color.Transparent,
                fadeStart to Color.Transparent,
                solidStart to Color.White,
                1f to Color.White
            )
        }
    } else {
        val fadeEnd = (fraction + featherFraction).coerceAtMost(1f)
        if (fadeEnd == 1f) {
            arrayOf(0f to Color.White, fraction to Color.White, 1f to Color.Transparent)
        } else {
            arrayOf(
                0f to Color.White,
                fraction to Color.White,
                fadeEnd to Color.Transparent,
                1f to Color.Transparent
            )
        }
    }

    return Brush.horizontalGradient(
        colorStops = colorStops,
        startX = bounds.left,
        endX = bounds.right
    )
}

@Composable
fun InstrumentalAnimation(active: Boolean, color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "notes")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(3000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "rotation"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.8f, targetValue = 1.3f,
        animationSpec = infiniteRepeatable(animation = tween(1000, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
        label = "pulse"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Icon(Icons.Default.MusicNote, null, tint = color, modifier = Modifier.size(32.dp).rotate(if (active) rotation else 0f))
        Icon(Icons.Default.MusicNote, null, tint = color, modifier = Modifier.size(32.dp).scale(if (active) pulseScale else 1f))
    }
}

@Composable
fun PlainLyricsView(lyrics: String) {
    Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            text = lyrics,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 32.sp, letterSpacing = 0.5.sp),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 100.dp)
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview(showBackground = true)
@Composable
fun LyricsPreview() {
    val sampleTrack = Track(1, "Luminous", "Jasmine", "Garden", 180000, android.net.Uri.EMPTY, null)
    JasmineTheme {
        SharedTransitionLayout {
            AnimatedVisibility(visible = true) {
                LyricsContent(
                    uiState = LyricsUiState(
                        currentTrack = sampleTrack,
                        isPlaying = true,
                        progress = 5000,
                        syncedLocal = listOf(
                            LyricsLine(0, "Welcome to the garden"),
                            LyricsLine(5000, "Where the flowers bloom"),
                            LyricsLine(10000, "In the moonlight")
                        )
                    ),
                    onClose = {},
                    onSeek = {},

                )
            }
        }
    }
}
