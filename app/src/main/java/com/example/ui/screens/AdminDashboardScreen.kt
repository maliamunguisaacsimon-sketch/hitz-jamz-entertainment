package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Advertisement
import com.example.data.model.Category
import com.example.data.model.Comment
import com.example.data.model.Track
import com.example.data.model.TrafficEvent
import com.example.data.model.TrafficEventType
import com.example.data.model.UiState
import com.example.ui.components.ArtworkImage
import com.example.ui.components.formatCount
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
fun AdminDashboardScreen(
    isAdmin: Boolean,
    categoriesState: UiState<List<Category>>,
    tracksState: UiState<List<Track>>,
    adsState: UiState<List<Advertisement>>,
    trafficState: UiState<List<TrafficEvent>>,
    commentsState: UiState<List<Comment>>,
    onSaveTrack: (Track, () -> Unit) -> Unit,
    onDeleteTrack: (String) -> Unit,
    onSaveCategory: (String?, String, String, Long, () -> Unit) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveAd: (Advertisement, () -> Unit) -> Unit,
    onDeleteAd: (String) -> Unit,
    onModerateComment: (String, Boolean) -> Unit,
    onDeleteComment: (String) -> Unit,
    onSeedStarterCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isAdmin) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = MoltenGold,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Private Administrator Studio",
                style = MaterialTheme.typography.headlineSmall,
                color = PureWhite
            )
            Text(
                text = "Protected by Google Sign-In & Firebase Security Rules.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )
        }
        return
    }

    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val tracks = (tracksState as? UiState.Success)?.data ?: emptyList()
    val ads = (adsState as? UiState.Success)?.data ?: emptyList()
    val traffic = (trafficState as? UiState.Success)?.data ?: emptyList()
    val comments = (commentsState as? UiState.Success)?.data ?: emptyList()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showTrackDialog by remember { mutableStateOf(false) }
    var editingTrack by remember { mutableStateOf<Track?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var showAdDialog by remember { mutableStateOf(false) }
    var editingAd by remember { mutableStateOf<Advertisement?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Admin Control Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "HITZ JAMZ ENTERTAINMENT • Private Management",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrightGold
                    )
                }
                Surface(
                    color = GoldWash,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MoltenGold)
                ) {
                    Text(
                        text = "ADMIN VERIFIED",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        val tabs = listOf("Analytics", "Music & Video", "Categories", "Ads & Comments")
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CharcoalSurface,
            contentColor = BrightGold,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = MoltenGold
                )
            }
        ) {
            tabs.forEachIndexed { index, label ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selectedContentColor = BrightGold,
                    unselectedContentColor = MutedSilver
                )
            }
        }

        when (selectedTab) {
            0 -> AnalyticsTab(
                tracks = tracks,
                ads = ads,
                traffic = traffic,
                onSeedStarterCatalog = onSeedStarterCatalog
            )
            1 -> MusicManagerTab(
                tracks = tracks,
                onPublishNew = {
                    editingTrack = null
                    showTrackDialog = true
                },
                onEditTrack = {
                    editingTrack = it
                    showTrackDialog = true
                },
                onDeleteTrack = onDeleteTrack
            )
            2 -> CategoriesManagerTab(
                categories = categories,
                onAddCategory = {
                    editingCategory = null
                    showCategoryDialog = true
                },
                onEditCategory = {
                    editingCategory = it
                    showCategoryDialog = true
                },
                onDeleteCategory = onDeleteCategory
            )
            3 -> AdsAndCommentsTab(
                ads = ads,
                comments = comments,
                onCreateAd = {
                    editingAd = null
                    showAdDialog = true
                },
                onEditAd = {
                    editingAd = it
                    showAdDialog = true
                },
                onDeleteAd = onDeleteAd,
                onModerateComment = onModerateComment,
                onDeleteComment = onDeleteComment
            )
        }
    }

    if (showTrackDialog) {
        TrackEditorDialog(
            initialTrack = editingTrack,
            categories = categories,
            onDismiss = { showTrackDialog = false },
            onSave = { track ->
                onSaveTrack(track) { showTrackDialog = false }
            }
        )
    }

    if (showCategoryDialog) {
        CategoryEditorDialog(
            initialCategory = editingCategory,
            onDismiss = { showCategoryDialog = false },
            onSave = { id, name, desc, order ->
                onSaveCategory(id, name, desc, order) { showCategoryDialog = false }
            }
        )
    }

    if (showAdDialog) {
        AdEditorDialog(
            initialAd = editingAd,
            onDismiss = { showAdDialog = false },
            onSave = { ad ->
                onSaveAd(ad) { showAdDialog = false }
            }
        )
    }
}

@Composable
private fun AnalyticsTab(
    tracks: List<Track>,
    ads: List<Advertisement>,
    traffic: List<TrafficEvent>,
    onSeedStarterCatalog: () -> Unit
) {
    val totalPlays = tracks.sumOf { it.playCount }
    val totalDownloads = tracks.sumOf { it.downloadCount }
    val totalImpressions = ads.sumOf { it.impressions }
    val totalClicks = ads.sumOf { it.clicks }
    val pageViews = traffic.count { it.resolvedEventType() == TrafficEventType.PAGE_VIEW }
    val topDownloaded = tracks.sortedByDescending { it.downloadCount }.take(5)
    val maxDl = (topDownloaded.maxOfOrNull { it.downloadCount } ?: 1L).coerceAtLeast(1L)

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBox("Total Streams", formatCount(totalPlays), Modifier.weight(1f))
                MetricBox("MP3 Downloads", formatCount(totalDownloads), Modifier.weight(1f))
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricBox("Page Views", formatCount(pageViews.toLong()), Modifier.weight(1f))
                MetricBox("Ad Impressions", "$totalImpressions ($totalClicks clicks)", Modifier.weight(1f))
            }
        }
        item {
            OutlinedButton(
                onClick = onSeedStarterCatalog,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MoltenGold)
            ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = BrightGold)
                Spacer(Modifier.width(8.dp))
                Text("Verify / Load 10 Categories & Starter Releases", color = PureWhite)
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, BorderGoldSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, tint = BrightGold)
                        Text("Downloads Breakdown", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    topDownloaded.forEach { t ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(t.title, style = MaterialTheme.typography.bodySmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text("${t.downloadCount} DL", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                            }
                            LinearProgressIndicator(
                                progress = { (t.downloadCount.toFloat() / maxDl.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                color = MoltenGold,
                                trackColor = ObsidianBlack
                            )
                        }
                    }
                }
            }
        }
        item {
            Text("Live Traffic Feed (${traffic.size})", style = MaterialTheme.typography.titleMedium, color = PureWhite)
        }
        items(traffic.take(15), key = { it.id }) { ev ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CharcoalSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ev.label.ifBlank { ev.resolvedEventType().label },
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(color = MoltenGold.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = ev.resolvedEventType().label,
                            style = MaterialTheme.typography.labelSmall,
                            color = BrightGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
        border = BorderStroke(1.dp, BorderGoldSubtle)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MutedSilver)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = BrightGold, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun MusicManagerTab(
    tracks: List<Track>,
    onPublishNew: () -> Unit,
    onEditTrack: (Track) -> Unit,
    onDeleteTrack: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onPublishNew,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_publish_track_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoltenGold, contentColor = ObsidianBlack)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Upload & Publish Song / Mixtape / Video", fontWeight = FontWeight.ExtraBold)
            }
        }
        items(tracks, key = { it.id }) { track ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, BorderGoldSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ArtworkImage(
                        coverUrl = track.coverUrl,
                        contentDescription = track.title,
                        modifier = Modifier.size(52.dp),
                        cornerRadius = 8.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artistName} • ${track.categoryName}", style = MaterialTheme.typography.bodySmall, color = MutedSilver, maxLines = 1)
                        Text(
                            text = "${if (track.published) "Published" else "Draft"} • ${track.playCount} plays • ${track.downloadCount} DL",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrightGold
                        )
                    }
                    IconButton(onClick = { onEditTrack(track) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Track", tint = BrightGold)
                    }
                    IconButton(onClick = { onDeleteTrack(track.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Track", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoriesManagerTab(
    categories: List<Category>,
    onAddCategory: () -> Unit,
    onEditCategory: (Category) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onAddCategory,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoltenGold, contentColor = ObsidianBlack)
            ) {
                Icon(Icons.Filled.Category, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Create Music Category", fontWeight = FontWeight.ExtraBold)
            }
        }
        items(categories, key = { it.id }) { cat ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, BorderGoldSubtle)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = BrightGold)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${cat.sortOrder}. ${cat.name}", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        if (cat.description.isNotBlank()) {
                            Text(cat.description, style = MaterialTheme.typography.bodySmall, color = MutedSilver, maxLines = 1)
                        }
                    }
                    IconButton(onClick = { onEditCategory(cat) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Category", tint = BrightGold)
                    }
                    IconButton(onClick = { onDeleteCategory(cat.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Category", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdsAndCommentsTab(
    ads: List<Advertisement>,
    comments: List<Comment>,
    onCreateAd: () -> Unit,
    onEditAd: (Advertisement) -> Unit,
    onDeleteAd: (String) -> Unit,
    onModerateComment: (String, Boolean) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onCreateAd,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoltenGold, contentColor = ObsidianBlack)
            ) {
                Icon(Icons.Filled.Campaign, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add Google AdSense / Banner / Promo", fontWeight = FontWeight.ExtraBold)
            }
        }
        item {
            Text("Advertisements & Monetization (${ads.size})", style = MaterialTheme.typography.titleMedium, color = PureWhite)
        }
        items(ads, key = { it.id }) { ad ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = ElevatedCard),
                border = BorderStroke(1.dp, BorderGoldSubtle)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ad.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text("${ad.resolvedPlacement().label} • ${if (ad.active) "Active" else "Paused"}", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        Text("${ad.impressions} views • ${ad.clicks} clicks", style = MaterialTheme.typography.bodySmall, color = MutedSilver)
                    }
                    IconButton(onClick = { onEditAd(ad) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Ad", tint = BrightGold)
                    }
                    IconButton(onClick = { onDeleteAd(ad.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Ad", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("Manage Comments (${comments.size})", style = MaterialTheme.typography.titleMedium, color = PureWhite)
        }
        if (comments.isEmpty()) {
            item {
                Text("No comments submitted yet.", style = MaterialTheme.typography.bodySmall, color = MutedSilver)
            }
        } else {
            items(comments, key = { it.id }) { comment ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, BorderGoldSubtle)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${comment.authorName} on ${comment.trackTitle}", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                            Text(comment.text, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                        }
                        IconButton(
                            onClick = { onModerateComment(comment.id, !comment.approved) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (comment.approved) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = "Toggle Visibility",
                                tint = if (comment.approved) EmeraldWhatsApp else MutedSilver
                            )
                        }
                        IconButton(onClick = { onDeleteComment(comment.id) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Comment", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
