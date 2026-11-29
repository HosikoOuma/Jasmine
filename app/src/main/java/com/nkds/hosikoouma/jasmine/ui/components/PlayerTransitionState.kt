package com.nkds.hosikoouma.jasmine.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal const val PlayerTransitionDuration = 450
internal const val PlayerContainerKey = "player_container"

@Composable
fun rememberPlayerTransitionState(initialExpanded: Boolean = false): PlayerTransitionState {
    val expanded = rememberSaveable { mutableStateOf(initialExpanded) }
    val scope = rememberCoroutineScope()
    return remember(scope) { PlayerTransitionState(expanded, scope) }
}

/** Owns the transition outside either endpoint, so settling survives their disposal. */
@Stable
class PlayerTransitionState internal constructor(
    private val expanded: MutableState<Boolean>,
    private val scope: CoroutineScope
) {
    val transitionState = SeekableTransitionState(expanded.value)

    val isExpanded: Boolean get() = expanded.value

    var isGestureInProgress by mutableStateOf(false)
        private set

    var isSettling by mutableStateOf(false)
        private set

    private var animationJob: Job? = null
    private var gestureUpdates: Channel<Float>? = null

    fun setExpanded(value: Boolean) {
        if (isExpanded == value && !isGestureInProgress) return
        expanded.value = value
        stopGesture()
        settle(value)
    }

    fun beginCollapse() {
        if (!isExpanded || isSettling || isGestureInProgress) return
        isGestureInProgress = true
        val updates = Channel<Float>(Channel.CONFLATED)
        gestureUpdates = updates
        animationJob = scope.launch {
            // Compose and measure the incoming endpoint before seeking its bounds.
            transitionState.seekTo(0f, targetState = false)
            withFrameNanos { }
            for (fraction in updates) {
                transitionState.seekTo(fraction, targetState = false)
            }
        }
    }

    fun seekCollapse(fraction: Float) {
        // Keep the outgoing screen composed until the gesture is released.
        gestureUpdates?.trySend(fraction.coerceIn(0f, 0.999f))
    }

    fun cancelCollapse() {
        if (!isGestureInProgress) return
        stopGesture()
        settle(true)
    }

    private fun stopGesture() {
        gestureUpdates?.close()
        gestureUpdates = null
        isGestureInProgress = false
    }

    private fun settle(target: Boolean) {
        animationJob?.cancel()
        isSettling = true
        val remaining = when (target) {
            transitionState.targetState -> 1f - transitionState.fraction
            transitionState.currentState -> transitionState.fraction
            else -> 1f
        }
        animationJob = scope.launch {
            try {
                transitionState.animateTo(
                    targetState = target,
                    animationSpec = tween(
                        durationMillis = (PlayerTransitionDuration * remaining).roundToInt().coerceAtLeast(100),
                        easing = FastOutSlowInEasing
                    )
                )
            } finally {
                if (isActive) isSettling = false
            }
        }
    }
}
