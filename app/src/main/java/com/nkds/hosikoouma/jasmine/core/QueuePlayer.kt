package com.nkds.hosikoouma.jasmine.core

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import com.nkds.hosikoouma.jasmine.core.utils.PlaybackOrder
import kotlin.random.Random

/** Changes playback order without replacing media sources or seeking the current track. */
@OptIn(UnstableApi::class)
open class QueuePlayer(private val exoPlayer: ExoPlayer) : ForwardingPlayer(exoPlayer) {
    override fun setShuffleModeEnabled(shuffleModeEnabled: Boolean) {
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
