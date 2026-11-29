package com.nkds.hosikoouma.jasmine.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistRemove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.nkds.hosikoouma.jasmine.datamodels.Track

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTrackCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onSwipeAction: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    isSelected: Boolean = false,
    enabled: Boolean = true,
    isManualMarkingEnabled: Boolean = true,
    onSwipeToRemove: (() -> Unit)? = null,
    trailingContent: @Composable RowScope.() -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val threshold = 0.35f
    
    val isAddedToQueue = track.isManual
    var isThresholdReached by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (isThresholdReached && enabled && !isSelected) {
                when (it) {
                    SwipeToDismissBoxValue.StartToEnd -> onSwipeAction()
                    SwipeToDismissBoxValue.EndToStart -> onSwipeToRemove?.invoke()
                    SwipeToDismissBoxValue.Settled -> Unit
                }
                isThresholdReached = false
            }
            false
        },
        positionalThreshold = { totalDistance -> totalDistance * threshold }
    )

    val swipeDirection = dismissState.dismissDirection
    val isSwipeToRemove = swipeDirection == SwipeToDismissBoxValue.EndToStart
    val currentProgress = if (swipeDirection == SwipeToDismissBoxValue.StartToEnd ||
        (isSwipeToRemove && onSwipeToRemove != null)) {
        dismissState.progress
    } else 0f

    val reached = currentProgress >= threshold && enabled && !isSelected

    LaunchedEffect(reached, swipeDirection) {
        if (reached) {
            if (!isThresholdReached) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isThresholdReached = true
            }
        } else {
            isThresholdReached = false
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = enabled && !isSelected, // Disable swipe if selected
        enableDismissFromEndToStart = enabled && !isSelected && onSwipeToRemove != null,
        backgroundContent = {
            if (enabled && !isSelected) {
                val isRemoval = isSwipeToRemove || isAddedToQueue
                val activeColor = if (isRemoval) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

                val bgColor by animateColorAsState(
                    if (isThresholdReached) activeColor.copy(alpha = 0.4f)
                    else activeColor.copy(alpha = 0.15f),
                    label = "swipeBg"
                )

                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(vertical = 2.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(bgColor),
                    contentAlignment = if (isSwipeToRemove) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Icon(
                        imageVector = if (isRemoval) Icons.Default.PlaylistRemove else Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .graphicsLayer {
                                val scale = if (isThresholdReached) 1.4f else 1.0f
                                scaleX = scale
                                scaleY = scale
                            },
                        tint = if (isThresholdReached) activeColor else activeColor.copy(alpha = 0.6f)
                    )
                }
            }
        }
    ) {
        TrackCard(
            track = track,
            isCurrent = isCurrent,
            isManual = if (isManualMarkingEnabled) track.isManual else false,
            isPlaying = isPlaying,
            isSelected = isSelected,
            onClick = onClick,
            onLongClick = onLongClick,
            trailingContent = trailingContent
        )
    }
}
