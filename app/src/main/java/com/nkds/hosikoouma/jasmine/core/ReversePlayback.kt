package com.nkds.hosikoouma.jasmine.core

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes

object ReversePlayback {
    const val TOGGLE_COMMAND = "com.nkds.hosikoouma.jasmine.TOGGLE_REVERSE"
    const val MEDIA_ID = "media_id"
    private const val IS_REVERSED = "jasmine.is_reversed"
    private const val ORIGINAL_URI = "jasmine.original_uri"
    private const val ORIGINAL_MIME = "jasmine.original_mime"

    fun isReversed(item: MediaItem?): Boolean =
        item?.mediaMetadata?.extras?.getBoolean(IS_REVERSED, false) == true

    fun originalUri(item: MediaItem): Uri? =
        item.mediaMetadata.extras?.getString(ORIGINAL_URI)?.let(Uri::parse)
            ?: item.localConfiguration?.uri

    fun withDirection(item: MediaItem, uri: Uri, reversed: Boolean): MediaItem {
        val extras = Bundle(item.mediaMetadata.extras ?: Bundle.EMPTY)
        val mimeType = if (reversed) {
            extras.putString(ORIGINAL_URI, originalUri(item)?.toString())
            extras.putString(ORIGINAL_MIME, item.localConfiguration?.mimeType)
            extras.putBoolean(IS_REVERSED, true)
            MimeTypes.AUDIO_WAV
        } else {
            val originalMime = extras.getString(ORIGINAL_MIME)
            extras.remove(ORIGINAL_URI)
            extras.remove(ORIGINAL_MIME)
            extras.remove(IS_REVERSED)
            originalMime
        }
        return item.buildUpon()
            .setUri(uri)
            .setMimeType(mimeType)
            .setMediaMetadata(item.mediaMetadata.buildUpon().setExtras(extras).build())
            .build()
    }
}
