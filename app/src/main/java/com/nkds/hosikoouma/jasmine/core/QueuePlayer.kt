package com.nkds.hosikoouma.jasmine.core

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import com.nkds.hosikoouma.jasmine.core.utils.ManualQueueConsumption
import com.nkds.hosikoouma.jasmine.core.utils.PlaybackOrder
import kotlin.random.Random

/** Changes playback order without replacing media sources or seeking the current track. */
@OptIn(UnstableApi::class)
open class QueuePlayer(private val exoPlayer: ExoPlayer) : ForwardingPlayer(exoPlayer) {
    override fun setShuffleModeEnabled(shuffleModeEnabled: Boolean) {
        if (shuffleModeEnabled != this.shuffleModeEnabled) {
            // Also discard old manual history restored from queues saved before consumption existed.
            val firstIndex = currentTimeline.getFirstWindowIndex(this.shuffleModeEnabled)
            removeConsumedManualItems(consumedManualItemIds(firstIndex, currentMediaItemIndex))
        }
        if (shuffleModeEnabled && !this.shuffleModeEnabled) {
            val manualIndices = buildSet {
                for (index in currentMediaItemIndex + 1 until mediaItemCount) {
                    if (getMediaItemAt(index).isManual()) add(index)
                }
            }
            setPlaybackOrder(PlaybackOrder.shuffled(mediaItemCount, currentMediaItemIndex, manualIndices))
        }
        super.setShuffleModeEnabled(shuffleModeEnabled)
    }

    fun restorePlaybackOrder(shuffle: Boolean, order: IntArray, updateOrder: Boolean = true) {
        if (shuffle && updateOrder) setPlaybackOrder(order)
        // Bypass the override: a crossfade must retain the already chosen order.
        super.setShuffleModeEnabled(shuffle)
    }

    private fun setPlaybackOrder(order: IntArray) {
        require(order.size == mediaItemCount)
        exoPlayer.setShuffleOrder(DefaultShuffleOrder(order, Random.nextLong()))
    }

    fun consumedManualItemIds(fromIndex: Int, toIndex: Int): Set<String> {
        val timeline = currentTimeline
        if (fromIndex !in 0 until timeline.windowCount || toIndex !in 0 until timeline.windowCount || fromIndex == toIndex) {
            return emptySet()
        }
        val shuffle = shuffleModeEnabled
        val window = Timeline.Window()
        val goingBack = (!shuffle && toIndex < fromIndex) ||
                timeline.getPreviousWindowIndex(fromIndex, Player.REPEAT_MODE_OFF, shuffle) == toIndex
        val passed = if (goingBack) {
            // A previous-track command must not walk the rest of a large queue.
            if (timeline.getWindow(fromIndex, window).mediaItem.isManual()) listOf(fromIndex) else emptyList()
        } else {
            ManualQueueConsumption.passedIndices(
                size = timeline.windowCount,
                fromIndex = fromIndex,
                toIndex = toIndex,
                nextIndex = { timeline.getNextWindowIndex(it, Player.REPEAT_MODE_OFF, shuffle) },
                isManual = { timeline.getWindow(it, window).mediaItem.isManual() }
            )
        }
        return passed.mapTo(HashSet()) { timeline.getWindow(it, window).mediaItem.mediaId }
    }

    fun removeConsumedManualItems(mediaIds: Set<String>): Boolean {
        if (mediaIds.isEmpty()) return false
        val timeline = currentTimeline
        val currentUid = currentMediaItem?.mediaId
        val window = Timeline.Window()
        val ranges = mutableListOf<IntRange>()
        var endIndex = -1
        for (index in timeline.windowCount - 1 downTo 0) {
            val item = timeline.getWindow(index, window).mediaItem
            if (item.mediaId in mediaIds && item.mediaId != currentUid && item.isManual()) {
                if (endIndex == -1) endIndex = index + 1
            } else if (endIndex != -1) {
                ranges.add(index + 1 until endIndex)
                endIndex = -1
            }
        }
        if (endIndex != -1) ranges.add(0 until endIndex)
        // Remove from the end so indices stay valid, without seeking the current item.
        for (range in ranges) super.removeMediaItems(range.first, range.last + 1)
        return ranges.isNotEmpty()
    }

    override fun addMediaItem(mediaItem: MediaItem) = addMediaItems(mediaItemCount, listOf(mediaItem))

    override fun addMediaItem(index: Int, mediaItem: MediaItem) = addMediaItems(index, listOf(mediaItem))

    override fun addMediaItems(mediaItems: List<MediaItem>) = addMediaItems(mediaItemCount, mediaItems)

    override fun addMediaItems(index: Int, mediaItems: List<MediaItem>) {
        if (!shuffleModeEnabled || mediaItems.isEmpty() || mediaItems.any { !it.isManual() }) {
            super.addMediaItems(index, mediaItems)
            return
        }
        val order = PlaybackOrder.indices(currentTimeline, true)
        var position = order.indexOf(currentMediaItemIndex)
        while (position + 1 < order.size && getMediaItemAt(order[position + 1]).isManual()) position++
        val afterIndex = order.getOrElse(position) { -1 }
        val insertionIndex = index.coerceAtMost(mediaItemCount)
        val newOrder = PlaybackOrder.insertAfter(order, insertionIndex, mediaItems.size, afterIndex)
        super.addMediaItems(insertionIndex, mediaItems)
        setPlaybackOrder(newOrder)
    }

    /** Resolve stable IDs at execution time, including after other pending queue edits. */
    fun moveQueueItem(fromUid: String, toUid: String): Boolean {
        val timeline = currentTimeline
        val window = Timeline.Window()
        var from = -1
        var to = -1
        for (index in 0 until timeline.windowCount) {
            val uid = timeline.getWindow(index, window).mediaItem.mediaId
            if (uid == fromUid) from = index
            if (uid == toUid) to = index
            if (from != -1 && to != -1) break
        }
        if (from == -1 || to == -1) return false
        if (from != to) {
            if (shuffleModeEnabled) {
                setPlaybackOrder(PlaybackOrder.move(PlaybackOrder.indices(timeline, true), from, to))
            } else {
                super.moveMediaItem(from, to)
            }
        }
        return true
    }

    private fun MediaItem.isManual() = mediaMetadata.extras?.getBoolean("isManual") == true

    companion object {
        const val MOVE_QUEUE_ITEM = "com.nkds.hosikoouma.jasmine.MOVE_QUEUE_ITEM"
        const val FROM_UID = "fromUid"
        const val TO_UID = "toUid"
    }
}
