package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.Advertisement
import com.example.data.model.Comment
import com.example.data.model.MediaType
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.media.AudioPlaybackState
import com.example.media.DownloadStatus
import com.example.ui.components.AdBannerSlot
import com.example.ui.components.ArtworkImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowCard
import com.example.ui.components.formatCount
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldWhatsApp
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackDetailScreen(
    track: Track,
    relatedTracks: List<Track>,
    commentsState: UiState<List<Comment>>,
    adsState: UiState<List<Advertisement>>,
    playbackState: AudioPlaybackState,
    downloadStatus: DownloadStatus,
    downloadStates: Map<String, DownloadStatus>,
    isFavorite: Boolean,
    currentUserId: String,
    isAdmin: Boolean,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPostComment: (Track, String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onOpenRelatedTrack: (Track) -> Unit,
    onAdImpression: (String) -> Unit,
    onAdClick: (Advertisement) -> Unit
) {
    val context = LocalContext.current
    var commentDraft by remember { mutableStateOf("") }
    val isThisPlaying = playbackState.currentTrack?.id == track.id
    val comments = (commentsState as? UiState.Success)?.data ?: emptyList()
    val ads = ((adsState as? UiState.Success)?.data ?: emptyList()).filter { it.active }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = track.categoryName.ifBlank { "Now Playing" },
                    style = MaterialTheme.typography.titleMedium,
                    color = BrightGold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = { onToggleFavorite(track.id) },
                    modifier = Modifier.testTag("detail_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) BrightGold else PureWhite
                    )
                }
                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Listen & Download \"${track.title}\" by ${track.artistName} on HITZ JAMZ ENTERTAINMENT — Your Number One Home of African Music! ${track.audioUrl}"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share via"))
                    },
                    modifier = Modifier.testTag("detail_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share Track",
                        tint = PureWhite
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Cover Artwork OR Live Music Video Player
            item {
                if (track.resolvedMediaType() == MediaType.MUSIC_VIDEO && track.videoUrl.isNotBlank()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MoltenGold),
                        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        val controller = MediaController(ctx)
                                        controller.setAnchorView(this)
                                        setMediaController(controller)
                                        setVideoURI(Uri.parse(track.videoUrl))
                                        setOnPreparedListener { it.isLooping = false }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                            )
                            Text(
                                text = "Tap video to play / pause • Official HD Music Video",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightGold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        ArtworkImage(
                            coverUrl = track.coverUrl,
                            contentDescription = "${track.title} Cover Artwork",
                            modifier = Modifier
                                .size(240.dp)
                                .border(2.dp, MoltenGold.copy(alpha = 0.7f), RoundedCornerShape(20.dp)),
                            cornerRadius = 20.dp
                        )
                    }
                }
            }

            // 2. Song Title, Artist, Release Date & Stats
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = MoltenGold,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = track.resolvedMediaType().label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianBlack,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            color = ElevatedCard,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = BrightGold,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Released: ${track.releaseDateLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite
                                )
                            }
                        }
                    }
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = track.artistName,
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${formatCount(track.playCount)} Streams • ${formatCount(track.downloadCount)} MP3 Downloads",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver
                    )
                }
            }

            // 3. Full MP3 Audio Player Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, BorderGoldSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isThisPlaying && playbackState.playingOfflineFile) "MP3 PLAYER • OFFLINE FILE" else "MP3 AUDIO PLAYER",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isThisPlaying) {
                                    "${formatDurationMs(playbackState.positionMs)} / ${formatDurationMs(playbackState.durationMs)}"
                                } else {
                                    "0:00 / ${formatDurationMs(track.durationSeconds * 1000L)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                        Slider(
                            value = if (isThisPlaying) playbackState.progress else 0f,
                            onValueChange = { if (isThisPlaying) onSeekToFraction(it) },
                            colors = SliderDefaults.colors(
                                thumbColor = BrightGold,
                                activeTrackColor = MoltenGold,
                                inactiveTrackColor = ObsidianBlack
                            )
                        )
                        if (isThisPlaying && playbackState.errorMessage != null) {
                            Text(
                                text = playbackState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onPrevious,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = PureWhite)
                            }
                            Spacer(Modifier.width(16.dp))
                            IconButton(
                                onClick = {
                                    if (isThisPlaying) onTogglePlayPause()
                                    else onPlayTrack(track, relatedTracks + track)
                                },
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(MoltenGold)
                                    .testTag("detail_play_pause_button")
                            ) {
                                if (isThisPlaying && playbackState.isBuffering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(26.dp),
                                        color = ObsidianBlack,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isThisPlaying && playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "Play or Pause",
                                        tint = ObsidianBlack,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            IconButton(
                                onClick = onNext,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = PureWhite)
                            }
                        }
                    }
                }
            }

            // 4. Download MP3 & Share Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onDownloadTrack(track) },
                            enabled = downloadStatus !is DownloadStatus.Downloading,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("detail_download_mp3_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (downloadStatus is DownloadStatus.Completed) EmeraldWhatsApp else MoltenGold,
                                contentColor = ObsidianBlack
                            )
                        ) {
                            Icon(
                                imageVector = if (downloadStatus is DownloadStatus.Completed) Icons.Filled.CheckCircle else Icons.Filled.Download,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when (downloadStatus) {
                                    is DownloadStatus.Downloading -> "Downloading ${(downloadStatus.progress * 100).toInt()}%"
                                    is DownloadStatus.Completed -> "MP3 Saved Offline"
                                    else -> "Download MP3"
                                },
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Stream & Download \"${track.title}\" by ${track.artistName} on HITZ JAMZ ENTERTAINMENT! ${track.audioUrl}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Song"))
                            },
                            modifier = Modifier.height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MoltenGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = BrightGold)
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                    if (downloadStatus is DownloadStatus.Downloading) {
                        LinearProgressIndicator(
                            progress = { downloadStatus.progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = BrightGold,
                            trackColor = CharcoalSurface
                        )
                    }
                    if (downloadStatus is DownloadStatus.Failed) {
                        Text(
                            text = downloadStatus.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // 5. Music Description
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, BorderGoldSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "About This Release",
                            style = MaterialTheme.typography.titleSmall,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = track.description.ifBlank { "Official release on HITZ JAMZ ENTERTAINMENT." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite
                        )
                    }
                }
            }

            // 6. Ad Placement
            if (ads.isNotEmpty()) {
                item {
                    AdBannerSlot(
                        ad = ads.first(),
                        onImpression = onAdImpression,
                        onClick = onAdClick
                    )
                }
            }

            // 7. Related Songs
            if (relatedTracks.isNotEmpty()) {
                item { SectionHeader(title = "Related Songs") }
                items(relatedTracks, key = { "rel_${it.id}" }) { rel ->
                    TrackRowCard(
                        track = rel,
                        isPlayingNow = playbackState.currentTrack?.id == rel.id,
                        downloadStatus = downloadStates[rel.id] ?: DownloadStatus.Idle,
                        onOpenDetail = { onOpenRelatedTrack(rel) },
                        onPlay = { onPlayTrack(rel, relatedTracks) },
                        onDownload = { onDownloadTrack(rel) }
                    )
                }
            }

            // 8. Listener Comments
            item { SectionHeader(title = "Listener Comments (${comments.size})") }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { if (it.length <= 500) commentDraft = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input"),
                        placeholder = { Text("Drop a comment about this track...", color = MutedSilver) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MoltenGold,
                            unfocusedBorderColor = BorderGoldSubtle,
                            focusedContainerColor = CharcoalSurface,
                            unfocusedContainerColor = CharcoalSurface,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        )
                    )
                    IconButton(
                        onClick = {
                            if (commentDraft.trim().isNotEmpty()) {
                                onPostComment(track, commentDraft)
                                commentDraft = ""
                            }
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoltenGold)
                            .testTag("post_comment_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Post Comment",
                            tint = ObsidianBlack
                        )
                    }
                }
            }

            if (comments.isEmpty()) {
                item {
                    Text(
                        text = "No comments yet. Be the first to hype this track!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver
                    )
                }
            } else {
                items(comments, key = { it.id }) { comment ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(0.75.dp, BorderGoldSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = comment.authorName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BrightGold
                                )
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite
                                )
                            }
                            if (isAdmin || comment.userId == currentUserId) {
                                IconButton(
                                    onClick = { onDeleteComment(comment.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete Comment",
                                        tint = MutedSilver
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
