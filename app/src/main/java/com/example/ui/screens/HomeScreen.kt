package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdPlacement
import com.example.data.model.Advertisement
import com.example.data.model.Category
import com.example.data.model.MediaType
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.media.AudioPlaybackState
import com.example.media.DownloadStatus
import com.example.ui.components.AdBannerSlot
import com.example.ui.components.ArtworkImage
import com.example.ui.components.HitzJamzBrandLogo
import com.example.ui.components.SectionHeader
import com.example.ui.components.SquareReleaseCard
import com.example.ui.components.TrackRowCard
import com.example.ui.components.openSafeExternalUrl
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldWhatsApp
import com.example.ui.theme.GoldWash
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

@Composable
fun HomeScreen(
    categoriesState: UiState<List<Category>>,
    tracksState: UiState<List<Track>>,
    adsState: UiState<List<Advertisement>>,
    playbackState: AudioPlaybackState,
    downloadStates: Map<String, DownloadStatus>,
    searchQuery: String,
    isAdmin: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectCategoryAndExplore: (String) -> Unit,
    onOpenTrack: (Track) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onAdImpression: (String) -> Unit,
    onAdClick: (Advertisement) -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val whatsappUrl = stringResource(R.string.whatsapp_channel_url)
    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val allTracks = (tracksState as? UiState.Success)?.data ?: emptyList()
    val ads = ((adsState as? UiState.Success)?.data ?: emptyList()).filter { it.active }

    val filteredTracks = remember(allTracks, searchQuery) {
        if (searchQuery.isBlank()) allTracks
        else {
            val q = searchQuery.trim().lowercase()
            allTracks.filter {
                it.title.lowercase().contains(q) ||
                    it.artistName.lowercase().contains(q) ||
                    it.categoryName.lowercase().contains(q) ||
                    it.description.lowercase().contains(q)
            }
        }
    }

    val latestSongs = remember(filteredTracks) { filteredTracks.take(8) }
    val trendingSongs = remember(filteredTracks) {
        filteredTracks.filter { it.trending }.ifEmpty { filteredTracks.take(5) }
    }
    val mostDownloaded = remember(filteredTracks) {
        filteredTracks.sortedByDescending { it.downloadCount }.take(5)
    }
    val featuredArtists = remember(filteredTracks) {
        filteredTracks.filter { it.featuredArtist }.distinctBy { it.artistName }.take(8)
    }
    val albumsAndEps = remember(filteredTracks) {
        filteredTracks.filter { it.resolvedMediaType() == MediaType.ALBUM_EP }
    }
    val djMixtapes = remember(filteredTracks) {
        filteredTracks.filter { it.resolvedMediaType() == MediaType.DJ_MIXTAPE }
    }
    val musicVideos = remember(filteredTracks) {
        filteredTracks.filter { it.resolvedMediaType() == MediaType.MUSIC_VIDEO }
    }

    val topBannerAd = ads.firstOrNull { it.resolvedPlacement() == AdPlacement.BANNER_TOP } ?: ads.firstOrNull()
    val nativeListingAd = ads.firstOrNull {
        it.resolvedPlacement() == AdPlacement.ADSENSE_UNIT || it.resolvedPlacement() == AdPlacement.LISTING_NATIVE
    }
    val sponsoredPromoAd = ads.firstOrNull { it.resolvedPlacement() == AdPlacement.SPONSORED_PROMO }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Brand Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(CharcoalSurface, ObsidianBlack))
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HitzJamzBrandLogo(compact = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isAdmin) {
                            IconButton(
                                onClick = onOpenAdmin,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("header_admin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Admin Dashboard",
                                    tint = BrightGold
                                )
                            }
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign Out",
                                tint = PureWhite
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = BrightGold,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input"),
                    placeholder = {
                        Text(
                            "Search songs, artists, albums, DJ mixtapes...",
                            color = MutedSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = "Search", tint = MoltenGold)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MoltenGold,
                        unfocusedBorderColor = BorderGoldSubtle,
                        focusedContainerColor = CharcoalSurface,
                        unfocusedContainerColor = CharcoalSurface,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    )
                )
            }
        }

        // 2. Category Strip (10 Official + Custom Admin Categories)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = true,
                        onClick = { onSelectCategoryAndExplore("ALL") },
                        label = { Text("All Hits") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MoltenGold,
                            selectedLabelColor = ObsidianBlack
                        )
                    )
                }
                items(categories, key = { it.id }) { category ->
                    FilterChip(
                        selected = false,
                        onClick = { onSelectCategoryAndExplore(category.id) },
                        label = { Text(category.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CharcoalSurface,
                            labelColor = PureWhite
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = false,
                            borderColor = BorderGoldSubtle
                        )
                    )
                }
            }
        }

        // 3. Hero Banner + WhatsApp Channel CTA
        if (searchQuery.isBlank()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.6f))
                ) {
                    Box(modifier = Modifier.height(196.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_banner),
                            contentDescription = "HITZ JAMZ ENTERTAINMENT Spotlight",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ObsidianBlack.copy(alpha = 0.25f),
                                            ObsidianBlack.copy(alpha = 0.9f)
                                        )
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.BottomStart),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = MoltenGold,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "AFRICAN MUSIC PREMIERE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ObsidianBlack,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.brand_full_name),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = PureWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { openSafeExternalUrl(context, whatsappUrl) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldWhatsApp,
                                            contentColor = ObsidianBlack
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("whatsapp_channel_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Forum,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.whatsapp_cta),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    val spotlight = trendingSongs.firstOrNull()
                                    if (spotlight != null) {
                                        Button(
                                            onClick = { onPlayTrack(spotlight, trendingSongs) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PureWhite,
                                                contentColor = ObsidianBlack
                                            ),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Play Hit", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Top Banner Ad
        if (topBannerAd != null) {
            item {
                AdBannerSlot(
                    ad = topBannerAd,
                    onImpression = onAdImpression,
                    onClick = onAdClick,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Loading / Error States
        when (tracksState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MoltenGold)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCard
                    ) {
                        Text(
                            text = tracksState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (filteredTracks.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = CharcoalSurface
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) "No tracks match \"$searchQuery\"" else "No releases published yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                Text(
                                    text = if (isAdmin) "Open Admin Dashboard to upload music or seed starter releases." else "Check back soon for fresh African music drops.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSilver
                                )
                            }
                        }
                    }
                } else {
                    // 5. Latest Songs Section
                    item {
                        SectionHeader(
                            title = if (searchQuery.isBlank()) "Latest Songs" else "Search Results (${filteredTracks.size})",
                            actionLabel = "Browse All",
                            onActionClick = { onSelectCategoryAndExplore("ALL") }
                        )
                    }
                    items(latestSongs, key = { "latest_${it.id}" }) { track ->
                        TrackRowCard(
                            track = track,
                            isPlayingNow = playbackState.currentTrack?.id == track.id,
                            downloadStatus = downloadStates[track.id] ?: DownloadStatus.Idle,
                            onOpenDetail = { onOpenTrack(track) },
                            onPlay = { onPlayTrack(track, latestSongs) },
                            onDownload = { onDownloadTrack(track) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // 6. Google AdSense / Native Listing Ad between music listings
                    if (nativeListingAd != null) {
                        item {
                            AdBannerSlot(
                                ad = nativeListingAd,
                                onImpression = onAdImpression,
                                onClick = onAdClick,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    // 7. Trending Music Section
                    if (trendingSongs.isNotEmpty() && searchQuery.isBlank()) {
                        item { SectionHeader(title = "Trending Music") }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(trendingSongs, key = { "trend_${it.id}" }) { track ->
                                    SquareReleaseCard(
                                        track = track,
                                        onClick = { onOpenTrack(track) }
                                    )
                                }
                            }
                        }
                    }

                    // 8. Most Downloaded Songs Section
                    if (mostDownloaded.isNotEmpty() && searchQuery.isBlank()) {
                        item { SectionHeader(title = "Most Downloaded Songs") }
                        itemsIndexed(mostDownloaded, key = { _, item -> "topdl_${item.id}" }) { idx, track ->
                            TrackRowCard(
                                track = track,
                                rank = idx + 1,
                                isPlayingNow = playbackState.currentTrack?.id == track.id,
                                downloadStatus = downloadStates[track.id] ?: DownloadStatus.Idle,
                                onOpenDetail = { onOpenTrack(track) },
                                onPlay = { onPlayTrack(track, mostDownloaded) },
                                onDownload = { onDownloadTrack(track) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    // 9. Featured Artists Section
                    if (featuredArtists.isNotEmpty() && searchQuery.isBlank()) {
                        item { SectionHeader(title = "Featured Artists") }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(featuredArtists, key = { "artist_${it.id}" }) { track ->
                                    Column(
                                        modifier = Modifier
                                            .width(104.dp)
                                            .clickable { onOpenTrack(track) },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        ArtworkImage(
                                            coverUrl = track.coverUrl,
                                            contentDescription = track.artistName,
                                            modifier = Modifier
                                                .size(86.dp)
                                                .clip(CircleShape)
                                                .border(2.dp, MoltenGold, CircleShape),
                                            cornerRadius = 43.dp
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = null,
                                                tint = BrightGold,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = track.artistName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = PureWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 10. Sponsored Promo Ad
                    if (sponsoredPromoAd != null && searchQuery.isBlank()) {
                        item {
                            AdBannerSlot(
                                ad = sponsoredPromoAd,
                                onImpression = onAdImpression,
                                onClick = onAdClick,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    // 11. Latest Albums & EPs
                    if (albumsAndEps.isNotEmpty() && searchQuery.isBlank()) {
                        item {
                            SectionHeader(
                                title = "Latest Albums & EPs",
                                actionLabel = "View All",
                                onActionClick = { onSelectCategoryAndExplore("cat_albums_ep") }
                            )
                        }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(albumsAndEps, key = { "album_${it.id}" }) { track ->
                                    SquareReleaseCard(track = track, onClick = { onOpenTrack(track) })
                                }
                            }
                        }
                    }

                    // 12. DJ Mixtapes
                    if (djMixtapes.isNotEmpty() && searchQuery.isBlank()) {
                        item {
                            SectionHeader(
                                title = "DJ Mixtapes",
                                actionLabel = "View All",
                                onActionClick = { onSelectCategoryAndExplore("cat_dj_mixtapes") }
                            )
                        }
                        items(djMixtapes.take(4), key = { "mix_${it.id}" }) { track ->
                            TrackRowCard(
                                track = track,
                                isPlayingNow = playbackState.currentTrack?.id == track.id,
                                downloadStatus = downloadStates[track.id] ?: DownloadStatus.Idle,
                                onOpenDetail = { onOpenTrack(track) },
                                onPlay = { onPlayTrack(track, djMixtapes) },
                                onDownload = { onDownloadTrack(track) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    // 13. Music Videos
                    if (musicVideos.isNotEmpty() && searchQuery.isBlank()) {
                        item {
                            SectionHeader(
                                title = "Music Videos",
                                actionLabel = "Watch All",
                                onActionClick = { onSelectCategoryAndExplore("cat_music_videos") }
                            )
                        }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(musicVideos, key = { "vid_${it.id}" }) { track ->
                                    SquareReleaseCard(track = track, onClick = { onOpenTrack(track) })
                                }
                            }
                        }
                    }

                    // 14. Footer WhatsApp & Licensing Banner
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = GoldWash),
                            border = BorderStroke(1.dp, MoltenGold)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = BrightGold)
                                    Text(
                                        text = "Never Miss a Drop on HITZ JAMZ",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Subscribe to our WhatsApp Channel for instant Nigerian, South Sudanese, Ghanaian, Gospel, and East African releases.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSilver
                                )
                                Button(
                                    onClick = { openSafeExternalUrl(context, whatsappUrl) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldWhatsApp,
                                        contentColor = ObsidianBlack
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.whatsapp_cta),
                                        fontWeight = FontWeight.Bold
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
