package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.media.AudioPlaybackState
import com.example.media.DownloadStatus
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowCard
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.EmeraldWhatsApp
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

@Composable
fun DownloadsLibraryScreen(
    tracksState: UiState<List<Track>>,
    userProfileState: UiState<UserProfile?>,
    downloadStates: Map<String, DownloadStatus>,
    playbackState: AudioPlaybackState,
    onOpenTrack: (Track) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onRemoveDownload: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val allTracks = (tracksState as? UiState.Success)?.data ?: emptyList()
    val favoriteIds = (userProfileState as? UiState.Success)?.data?.favoriteTrackIds ?: emptyList()

    val downloadedTracks = allTracks.filter { downloadStates[it.id] is DownloadStatus.Completed }
    val favoriteTracks = allTracks.filter { favoriteIds.contains(it.id) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Downloads & Favorites",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Offline MP3 library & saved African hits",
                style = MaterialTheme.typography.bodySmall,
                color = BrightGold
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(title = "Offline MP3 Downloads (${downloadedTracks.size})")
            }
            if (downloadedTracks.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CharcoalSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DownloadDone,
                                contentDescription = null,
                                tint = EmeraldWhatsApp,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "No offline MP3s yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite
                                )
                                Text(
                                    text = "Tap Download MP3 on any track to save it for instant offline listening.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSilver
                                )
                            }
                        }
                    }
                }
            } else {
                items(downloadedTracks, key = { "dl_${it.id}" }) { track ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrackRowCard(
                            track = track,
                            isPlayingNow = playbackState.currentTrack?.id == track.id,
                            downloadStatus = downloadStates[track.id] ?: DownloadStatus.Idle,
                            onOpenDetail = { onOpenTrack(track) },
                            onPlay = { onPlayTrack(track, downloadedTracks) },
                            onDownload = { onDownloadTrack(track) },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onRemoveDownload(track.id) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove Offline MP3",
                                tint = MutedSilver
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Favorite Tracks (${favoriteTracks.size})")
            }
            if (favoriteTracks.isEmpty()) {
                item {
                    Text(
                        text = "Tap the heart icon on any song detail page to save favorites here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            } else {
                items(favoriteTracks, key = { "fav_${it.id}" }) { track ->
                    TrackRowCard(
                        track = track,
                        isPlayingNow = playbackState.currentTrack?.id == track.id,
                        downloadStatus = downloadStates[track.id] ?: DownloadStatus.Idle,
                        onOpenDetail = { onOpenTrack(track) },
                        onPlay = { onPlayTrack(track, favoriteTracks) },
                        onDownload = { onDownloadTrack(track) }
                    )
                }
            }
        }
    }
}
