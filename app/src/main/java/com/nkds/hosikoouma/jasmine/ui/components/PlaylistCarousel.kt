package com.nkds.hosikoouma.jasmine.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nkds.hosikoouma.jasmine.R
import com.nkds.hosikoouma.jasmine.datamodels.Playlist
import com.nkds.hosikoouma.jasmine.viewmodels.TrackViewModel

@Composable
fun PlaylistCarousel(
    playlists: List<Playlist>,
    trackViewModel: TrackViewModel,
    onPlaylistClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(bottom = 6.dp)) {
        Text(
            text = stringResource(R.string.playlists),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(playlists, key = { it.id }, contentType = { "playlist" }) { playlist ->
                val tracks by remember(trackViewModel, playlist.id) {
                    trackViewModel.getTracksForPlaylist(playlist.id)
                }.collectAsStateWithLifecycle(initialValue = emptyList())
                val coverTrack = tracks.firstOrNull()

                Column(
                    modifier = Modifier
                        .width(104.dp)
                        .bouncingClickable(onClick = { onPlaylistClick(playlist.id) })
                ) {
                    AlbumArt(
                        albumArtUri = playlist.coverUri ?: coverTrack?.albumArtUri,
                        modifier = Modifier.size(104.dp),
                        shape = RoundedCornerShape(20.dp),
                        isLowRes = true,
                        updateTrigger = if (playlist.coverUri == null) coverTrack?.dateModified ?: 0L else 0L
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
