package com.nkds.hosikoouma.jasmine.core

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import com.nkds.hosikoouma.jasmine.CrossfadeAudioProcessor
import com.nkds.hosikoouma.jasmine.core.utils.ListReplacement
import com.nkds.hosikoouma.jasmine.core.utils.PlaybackOrder
import kotlinx.coroutines.*

class CrossfadeManager(
    private val serviceScope: CoroutineScope,
    private val playerA: Player,
    private val processorA: CrossfadeAudioProcessor,
    private val playerB: Player,
    private val processorB: CrossfadeAudioProcessor,
    private val onPlayerSwapped: (Player) -> Unit
) {
    private var currentPlayer: Player = playerA
    var isCrossfading = false
        private set

    private var fadeJob: Job? = null
    private var preparationJob: Job? = null
    private var crossfadeCheckJob: Job? = null

    var isEnabled = true
    var durationMs = 3000L

    fun getCurrentPlayer() = currentPlayer

    fun cancelActiveCrossfade() {
        if (!isCrossfading) return
        preparationJob?.cancel()
        preparationJob = null
        fadeJob?.cancel()
        fadeJob = null

        val oldPlayer = if (currentPlayer == playerA) playerB else playerA
        val oldProcessor = if (oldPlayer == playerA) processorA else processorB
        val currentProcessor = if (currentPlayer == playerA) processorA else processorB

        oldPlayer.pause()
        oldPlayer.stop()
        oldProcessor.setVolumeScale(1.0f)
        currentProcessor.setVolumeScale(1.0f)

        isCrossfading = false
        scheduleCrossfade()
    }

    fun scheduleCrossfade() {
        val player = currentPlayer
        crossfadeCheckJob?.cancel()

        if (!isEnabled || isCrossfading || !player.isPlaying || player.playbackState != Player.STATE_READY) return

        val isRadio = player.currentMediaItem?.mediaMetadata?.extras?.getBoolean("isRadio") ?: false
        if (isRadio) return

        val duration = player.duration
        if (duration == C.TIME_UNSET || duration <= 0) return

        val remaining = duration - player.currentPosition

        // Если осталось слишком мало времени, не планируем
        if (remaining < 200) return

        val delayMs = remaining - durationMs

        crossfadeCheckJob = serviceScope.launch {
            // Если мы УЖЕ в зоне кроссфейда (например, после перемотки), 
            // мы НЕ запускаем его, чтобы избежать наложения "самого на себя" или 
            // двойного срабатывания. Кроссфейд должен быть запланирован заранее.
            if (delayMs <= 0) return@launch

            delay(delayMs)

            if (player == currentPlayer && player.isPlaying && !isCrossfading && player.playbackState == Player.STATE_READY) {
                val hasNext = player.nextMediaItemIndex != C.INDEX_UNSET ||
                        player.repeatMode != Player.REPEAT_MODE_OFF

                if (hasNext) startOverlappingCrossfade()
            }
        }
    }

    private fun startOverlappingCrossfade() {
        isCrossfading = true
        val oldPlayer = currentPlayer
        val nextPlayer = if (oldPlayer == playerA) playerB else playerA
        val nextProcessor = if (nextPlayer == playerA) processorA else processorB
        val oldProcessor = if (oldPlayer == playerA) processorA else processorB

        preparationJob = serviceScope.launch {
            delay(150) // Стабилизация

            if (!isActive || oldPlayer != currentPlayer || !oldPlayer.isPlaying) {
                isCrossfading = false
                return@launch
            }

            val repeatMode = oldPlayer.repeatMode
            val shuffleMode = oldPlayer.shuffleModeEnabled
            val sourceIndex = oldPlayer.currentMediaItemIndex
            val targetIndex = if (repeatMode == Player.REPEAT_MODE_ONE) {
                sourceIndex
            } else oldPlayer.nextMediaItemIndex
            if (targetIndex == C.INDEX_UNSET) {
                isCrossfading = false
                return@launch
            }

            val sourceTimeline = oldPlayer.currentTimeline
            val standbyTimeline = nextPlayer.currentTimeline
            val transfer = withContext(Dispatchers.Default) {
                val sourceItems = timelineItems(sourceTimeline)
                val standbyItems = timelineItems(standbyTimeline)
                val replacement = ListReplacement.between(standbyItems, sourceItems)
                ensureActive()
                val items = replacement?.let { change ->
                    List(change.newEndIndex - change.fromIndex) { offset ->
                        ensureActive()
                        sourceItems[change.fromIndex + offset]
                    }
                }.orEmpty()
                val order = if (shuffleMode) PlaybackOrder.indices(sourceTimeline, true) else IntArray(0)
                val updateOrder = shuffleMode && (replacement != null ||
                    !order.contentEquals(PlaybackOrder.indices(standbyTimeline, true)))
                QueueTransfer(replacement, items, order, updateOrder)
            }

            // Player access stays on its application thread. Discard a stale preparation
            // if a user command or a timeline update happened while computing the diff.
            if (oldPlayer != currentPlayer || !oldPlayer.isPlaying ||
                oldPlayer.currentMediaItemIndex != sourceIndex ||
                oldPlayer.repeatMode != repeatMode || oldPlayer.shuffleModeEnabled != shuffleMode ||
                oldPlayer.currentTimeline !== sourceTimeline || nextPlayer.currentTimeline !== standbyTimeline) {
                isCrossfading = false
                scheduleCrossfade()
                return@launch
            }

            nextProcessor.setVolumeScale(0f)
            transfer.replacement?.let { change ->
                nextPlayer.replaceMediaItems(change.fromIndex, change.oldEndIndex, transfer.items)
            }
            nextPlayer.seekTo(targetIndex, 0L)
            if (nextPlayer is QueuePlayer) {
                nextPlayer.restorePlaybackOrder(shuffleMode, transfer.order, transfer.updateOrder)
            } else {
                nextPlayer.shuffleModeEnabled = shuffleMode
            }
            nextPlayer.repeatMode = repeatMode
            if (nextPlayer is QueuePlayer) {
                // The standby seek is not an active-player transition. Consume on its copy only,
                // so the outgoing player can keep playing the old item throughout the fade.
                nextPlayer.removeConsumedManualItems(nextPlayer.consumedManualItemIds(sourceIndex, targetIndex))
            }
            nextPlayer.prepare()

            currentPlayer = nextPlayer
            onPlayerSwapped(nextPlayer)
            nextPlayer.play()
            startFadeAnimation(oldPlayer, oldProcessor, nextProcessor)
        }
    }

    private data class QueueTransfer(
        val replacement: ListReplacement?,
        val items: List<MediaItem>,
        val order: IntArray,
        val updateOrder: Boolean
    )

    private fun timelineItems(timeline: Timeline): List<MediaItem> = object : AbstractList<MediaItem>() {
        private val window = Timeline.Window()
        override val size: Int get() = timeline.windowCount
        override fun get(index: Int): MediaItem = timeline.getWindow(index, window).mediaItem
    }

    private fun startFadeAnimation(
        oldPlayer: Player,
        oldProcessor: CrossfadeAudioProcessor,
        nextProcessor: CrossfadeAudioProcessor
    ) {
        fadeJob?.cancel()
        fadeJob = serviceScope.launch(Dispatchers.Default) {
            val steps = 30
            val interval = (durationMs / steps).coerceAtLeast(16)
            for (i in 1..steps) {
                if (!isActive) break
                val progress = i.toFloat() / steps
                nextProcessor.setVolumeScale(progress)
                oldProcessor.setVolumeScale(1f - progress)
                delay(interval)
            }
            withContext(Dispatchers.Main) {
                oldPlayer.pause()
                oldPlayer.stop()
                oldProcessor.setVolumeScale(1.0f)
                isCrossfading = false
                scheduleCrossfade()
            }
        }
    }

    fun release() {
        crossfadeCheckJob?.cancel()
        preparationJob?.cancel()
        fadeJob?.cancel()
        processorA.release()
        processorB.release()
        playerA.release()
        playerB.release()
    }
}
