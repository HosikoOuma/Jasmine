package com.nkds.hosikoouma.jasmine.ui.components

import android.os.Handler
import android.os.HandlerThread
import android.view.FrameMetrics
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.test.core.app.ActivityScenario
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/** A repeatable diagnostic, using real display frames instead of the Compose test clock. */
class PlayerTransitionPerformanceTest {
    @Test
    fun automaticOpenCloseFrameTimings() {
        val finished = CountDownLatch(1)
        val recording = AtomicBoolean(false)
        val samples = Collections.synchronizedList(mutableListOf<LongArray>())
        val thread = HandlerThread("player-frame-metrics").apply { start() }
        val listener = Window.OnFrameMetricsAvailableListener { _, frame, _ ->
            if (recording.get()) {
                samples.add(longArrayOf(
                    frame.getMetric(FrameMetrics.TOTAL_DURATION),
                    frame.getMetric(FrameMetrics.LAYOUT_MEASURE_DURATION),
                    frame.getMetric(FrameMetrics.DRAW_DURATION),
                    frame.getMetric(FrameMetrics.DEADLINE)
                ))
            }
        }
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { activity ->
                activity.window.addOnFrameMetricsAvailableListener(listener, Handler(thread.looper))
                activity.setContent {
                    val state = PlayerTransitionTestScene()
                    LaunchedEffect(state) {
                        // Warm both endpoints before comparing sustained transition work.
                        repeat(4) {
                            state.setExpanded(!state.isExpanded)
                            snapshotFlow { state.isSettling }.first { !it }
                            withFrameNanos { }
                        }
                        recording.set(true)
                        repeat(12) {
                            state.setExpanded(!state.isExpanded)
                            snapshotFlow { state.isSettling }.first { !it }
                            withFrameNanos { }
                        }
                        recording.set(false)
                        finished.countDown()
                    }
                }
            }
            assertTrue("Transition timing scenario timed out", finished.await(30, TimeUnit.SECONDS))
            val frames = synchronized(samples) { samples.toList() }
            assertTrue("No display frames were recorded", frames.isNotEmpty())
            fun percentile(column: Int, fraction: Double): Double {
                val sorted = frames.map { it[column] }.sorted()
                return sorted[((sorted.size - 1) * fraction).toInt()] / 1_000_000.0
            }
            println(
                "PLAYER_TRANSITION_FRAMES count=${frames.size}" +
                    " totalP50Ms=${percentile(0, 0.5)} totalP95Ms=${percentile(0, 0.95)}" +
                    " layoutP95Ms=${percentile(1, 0.95)} drawP95Ms=${percentile(2, 0.95)}" +
                    " overDeadline=${frames.count { it[3] > 0 && it[0] > it[3] }}"
            )
        } finally {
            scenario.onActivity { it.window.removeOnFrameMetricsAvailableListener(listener) }
            scenario.close()
            thread.quitSafely()
        }
    }
}
