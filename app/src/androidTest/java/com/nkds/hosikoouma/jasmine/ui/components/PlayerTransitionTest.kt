package com.nkds.hosikoouma.jasmine.ui.components

import android.graphics.Bitmap
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.nkds.hosikoouma.jasmine.ui.screens.PlayerContent
import com.nkds.hosikoouma.jasmine.ui.screens.PlayerUiState
import com.nkds.hosikoouma.jasmine.ui.theme.JasmineTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

@OptIn(ExperimentalSharedTransitionApi::class)
class PlayerTransitionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var state: PlayerTransitionState

    @Test
    fun gestureMovesContainerAndCoverBeforeRelease() {
        showPlayer()
        val expanded = compose.onNodeWithTag("player").getUnclippedBoundsInRoot()
        captureFrame("expanded")
        compose.runOnIdle { state.beginCollapse(); state.seekCollapse(0.5f) }
        compose.waitForIdle()

        val container = compose.onNodeWithTag("mini").getUnclippedBoundsInRoot()
        val cover = compose.onNodeWithTag("miniCover").getUnclippedBoundsInRoot()
        captureFrame("halfway")
        val bounds = "expanded=$expanded, container=$container, cover=$cover, fraction=${state.transitionState.fraction}"
        assertTrue(bounds, container.bottom - container.top > 64.dp)
        assertTrue(bounds, container.bottom - container.top < expanded.bottom - expanded.top)
        assertTrue(bounds, cover.right - cover.left > 48.dp)
        assertEquals((cover.right - cover.left).value, (cover.bottom - cover.top).value, 1f)
        compose.runOnIdle {
            assertTrue(state.isExpanded)
            assertTrue(state.isGestureInProgress)
            assertEquals(0.5f, state.transitionState.fraction, 0.01f)
        }
    }

    @Test
    fun cancelledGestureRestoresExpandedPlayer() {
        showPlayer()
        compose.runOnIdle { state.beginCollapse(); state.seekCollapse(0.6f) }
        compose.waitForIdle()
        compose.runOnIdle { state.cancelCollapse() }
        compose.waitForIdle()

        compose.onNodeWithTag("player").assertExists()
        compose.onNodeWithTag("mini").assertDoesNotExist()
        assertExpanded()
    }

    @Test
    fun committedGestureCanReopenPlayer() {
        showPlayer()
        compose.runOnIdle { state.beginCollapse(); state.seekCollapse(0.6f) }
        compose.waitForIdle()
        compose.runOnIdle { state.setExpanded(false) }
        compose.waitForIdle()

        compose.onNodeWithTag("player").assertDoesNotExist()
        compose.onNodeWithTag("mini").assertExists()
        compose.runOnIdle { assertFalse(state.isSettling); state.setExpanded(true) }
        compose.waitForIdle()
        assertExpanded()
    }

    @Test
    fun downwardSwipeCollapsesActualPlayerContent() {
        showPlayer()
        compose.onRoot().performTouchInput {
            swipe(
                start = Offset(center.x, height * 0.1f),
                end = Offset(center.x, height * 0.65f),
                durationMillis = 500
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("player").assertDoesNotExist()
        compose.onNodeWithTag("mini").assertExists()
        compose.runOnIdle { assertFalse(state.isExpanded); assertFalse(state.isSettling) }
    }

    @Test
    fun shortSlowSwipeReturnsToExpandedPlayer() {
        showPlayer()
        compose.onRoot().performTouchInput {
            swipe(
                start = Offset(center.x, height * 0.1f),
                end = Offset(center.x, height * 0.15f),
                durationMillis = 700
            )
        }
        compose.waitForIdle()
        assertExpanded()
    }

    @Test
    fun shortFastSwipeCollapsesPlayer() {
        showPlayer()
        compose.onRoot().performTouchInput {
            swipe(
                start = Offset(center.x, height * 0.1f),
                end = Offset(center.x, height * 0.19f),
                durationMillis = 50
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("player").assertDoesNotExist()
        compose.runOnIdle { assertFalse(state.isExpanded) }
    }

    @Test
    fun predictiveBackSeeksAndCancels() {
        showPlayer()
        val dispatcher = compose.activity.onBackPressedDispatcher
        compose.runOnIdle {
            dispatcher.dispatchOnBackStarted(backEvent(0f))
            dispatcher.dispatchOnBackProgressed(backEvent(0.5f))
        }
        compose.waitForIdle()
        compose.runOnIdle {
            assertTrue(state.isGestureInProgress)
            assertEquals(0.5f, state.transitionState.fraction, 0.01f)
            dispatcher.dispatchOnBackCancelled()
        }
        compose.waitForIdle()
        assertExpanded()
    }

    @Test
    fun predictiveBackCommitsCollapse() {
        showPlayer()
        val dispatcher = compose.activity.onBackPressedDispatcher
        compose.runOnIdle {
            dispatcher.dispatchOnBackStarted(backEvent(0f))
            dispatcher.dispatchOnBackProgressed(backEvent(0.7f))
        }
        compose.waitForIdle()
        compose.runOnIdle { dispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithTag("player").assertDoesNotExist()
        compose.onNodeWithTag("mini").assertExists()
        compose.runOnIdle { assertFalse(state.isExpanded); assertFalse(state.isSettling) }
    }

    private fun backEvent(progress: Float) = BackEventCompat(0f, 300f, progress, BackEventCompat.EDGE_LEFT)

    private fun captureFrame(name: String) {
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir("transition-tests"), "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun assertExpanded() {
        compose.runOnIdle {
            assertTrue(state.isExpanded)
            assertTrue(state.transitionState.currentState)
            assertTrue(state.transitionState.targetState)
            assertFalse(state.isGestureInProgress)
            assertFalse(state.isSettling)
        }
    }

    private fun showPlayer() {
        compose.setContent { state = PlayerTransitionTestScene() }
        compose.waitForIdle()
    }
}

/** Shared by functional tests and the real-clock frame timing scenario. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun PlayerTransitionTestScene(): PlayerTransitionState {
    val state = rememberPlayerTransitionState(initialExpanded = true)
    JasmineTheme {
                val transition = rememberTransition(state.transitionState)
                SharedTransitionLayout {
                    Box(Modifier.fillMaxSize()) {
                        transition.AnimatedVisibility(
                            visible = { !it },
                            modifier = Modifier.align(Alignment.BottomCenter),
                            enter = EnterTransition.None,
                            exit = ExitTransition.None
                        ) {
                            val visibility = this
                            Box(
                                Modifier.padding(16.dp)
                                    .sharedBounds(
                                        rememberSharedContentState(PlayerContainerKey),
                                        visibility,
                                        boundsTransform = { _, _ -> tween(PlayerTransitionDuration, easing = LinearEasing) },
                                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
                                    )
                                    .fillMaxWidth().height(64.dp).testTag("mini")
                                    .background(Color.DarkGray)
                            ) {
                                Box(Modifier.skipToLookaheadSize().fillMaxSize().padding(8.dp)) {
                                    Box(
                                        Modifier.sharedElement(
                                            rememberSharedContentState("album_art_null"),
                                            visibility,
                                            boundsTransform = { _, _ -> tween(PlayerTransitionDuration, easing = LinearEasing) },
                                            zIndexInOverlay = 1f
                                        ).size(48.dp).testTag("miniCover").background(Color.Blue)
                                    )
                                }
                            }
                        }
                        transition.AnimatedVisibility(
                            visible = { it },
                            enter = EnterTransition.None,
                            exit = ExitTransition.None
                        ) {
                            Box(Modifier.testTag("player")) {
                                PlayerContent(
                                    uiState = PlayerUiState(isPlaying = true),
                                    onClose = { state.setExpanded(false) },
                                    sharedTransitionScope = this@SharedTransitionLayout,
                                    animatedVisibilityScope = this@AnimatedVisibility,
                                    playerTransitionState = state,
                                    onTogglePlayPause = {}, onSkipNext = {}, onSkipPrevious = {},
                                    onSeek = {}, onToggleShuffle = {}, onToggleRepeat = {},
                                    onToggleFavorite = {}, onSetSystemVolume = {},
                                    onSetPlaybackSpeed = {}, onSetPlaybackPitch = {},
                                    onAddToQueue = {}, onPrepareForDeletion = {}, onDeleteTracks = {},
                                    onLoadTracks = {}, onAddTrackToPlaylist = { _, _ -> },
                                    onSkipToItem = {}, onShowToast = { _, _, _ -> }
                                )
                            }
                        }
                    }
                }
    }
    return state
}
