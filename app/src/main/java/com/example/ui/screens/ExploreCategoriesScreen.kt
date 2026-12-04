package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Advertisement
import com.example.data.model.Category
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.media.AudioPlaybackState
import com.example.media.DownloadStatus
import com.example.ui.components.AdBannerSlot
import com.example.ui.components.TrackRowCard
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

@Composable
fun ExploreCategoriesScreen(
    categoriesState: UiState<List<Category>>,
    tracksState: UiState<List<Track>>,
    adsState: UiState<List<Advertisement>>,
    selectedCategoryId: String,
    searchQuery: String,
    playbackState: AudioPlaybackState,
    downloadStates: Map<String, DownloadStatus>,
    onSelectCategory: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenTrack: (Track) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onAdImpression: (String) -> Unit,
    onAdClick: (Advertisement) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val allTracks = (tracksState as? UiState.Success)?.data ?: emptyList()
    val ads = ((adsState as? UiState.Success)?.data ?: emptyList()).filter { it.active }

    val filtered = remember(allTracks, selectedCategoryId, searchQuery) {
        allTracks.filter { track ->
            val catMatch = selectedCategoryId == "ALL" ||
                selectedCategoryId == "cat_latest_music" ||
                track.categoryId == selectedCategoryId ||
                track.categoryName.equals(
                    categories.firstOrNull { it.id == selectedCategoryId }?.name,
                    ignoreCase = true
                )
            val q = searchQuery.trim().lowercase()
            val queryMatch = q.isEmpty() ||
                track.title.lowercase().contains(q) ||
                track.artistName.lowercase().contains(q) ||
                track.categoryName.lowercase().contains(q) ||
                track.description.lowercase().contains(q)
            catMatch && queryMatch
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Explore Categories",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite,
                fontWeight = FontWeight.ExtraBold
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input"),
                placeholder = { Text("Filter by song, artist, genre...", color = MutedSilver) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = MoltenGold) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = MutedSilver)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MoltenGold,
                    unfocusedBorderColor = BorderGoldSubtle,
                    focusedContainerColor = ObsidianBlack,
                    unfocusedContainerColor = ObsidianBlack,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite
                )
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == "ALL",
                        onClick = { onSelectCategory("ALL") },
                        label = { Text("All (${allTracks.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MoltenGold,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = ObsidianBlack,
                            labelColor = PureWhite
                        )
                    )
                }
                items(categories, key = { it.id }) { cat ->
                    val selected = selectedCategoryId == cat.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(cat.id) },
                        label = { Text(cat.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MoltenGold,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = ObsidianBlack,
                            labelColor = PureWhite
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = BorderGoldSubtle
                        )
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CharcoalSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(24.dp)) {
                            Text(
                                text = "No releases in this filter yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Text(
                                text = "Try selecting another African music category or clearing your search query.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(filtered, key = { _, t -> "exp_${t.id}" }) { index, track ->
                    TrackRowCard(
                        track = track,
                        isPlayingNow = playbackState.currentTrack?.id == track.id,
                        downloadStatus = downloadStates[track.id] ?: DownloadStatus.Idle,
                        onOpenDetail = { onOpenTrack(track) },
                        onPlay = { onPlayTrack(track, filtered) },
                        onDownload = { onDownloadTrack(track) }
                    )
                    // Insert advertisement space every 4 music listings
                    if ((index + 1) % 4 == 0 && ads.isNotEmpty()) {
                        val ad = ads[((index + 1) / 4 - 1) % ads.size]
                        AdBannerSlot(
                            ad = ad,
                            onImpression = onAdImpression,
                            onClick = onAdClick,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
