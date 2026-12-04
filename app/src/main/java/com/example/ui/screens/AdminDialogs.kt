package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdPlacement
import com.example.data.model.Advertisement
import com.example.data.model.Category
import com.example.data.model.MediaType
import com.example.data.model.Track
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@Composable
fun TrackEditorDialog(
    initialTrack: Track?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Track) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initialTrack?.title ?: "") }
    var artistName by remember { mutableStateOf(initialTrack?.artistName ?: "") }
    var description by remember { mutableStateOf(initialTrack?.description ?: "") }
    var selectedCatId by remember {
        mutableStateOf(initialTrack?.categoryId?.takeIf { it.isNotBlank() } ?: categories.firstOrNull()?.id ?: "")
    }
    var mediaType by remember { mutableStateOf(initialTrack?.resolvedMediaType() ?: MediaType.SONG) }
    var coverUrl by remember { mutableStateOf(initialTrack?.coverUrl?.ifBlank { "preset:afro_gold" } ?: "preset:afro_gold") }
    var audioUrl by remember {
        mutableStateOf(initialTrack?.audioUrl ?: "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3")
    }
    var videoUrl by remember { mutableStateOf(initialTrack?.videoUrl ?: "") }
    var releaseDate by remember { mutableStateOf(initialTrack?.releaseDateLabel?.ifBlank { "Dec 03, 2026" } ?: "Dec 03, 2026") }
    var trending by remember { mutableStateOf(initialTrack?.trending ?: false) }
    var featuredArtist by remember { mutableStateOf(initialTrack?.featuredArtist ?: false) }
    var sponsored by remember { mutableStateOf(initialTrack?.sponsored ?: false) }
    var published by remember { mutableStateOf(initialTrack?.published ?: true) }
    var rightsConfirmed by remember { mutableStateOf(initialTrack?.rightsConfirmed ?: false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                val savedPath = copyPickedImageToInternalFile(context, uri)
                if (savedPath != null) {
                    coverUrl = savedPath
                }
            }
        }
    )

    val presets = listOf(
        "preset:afro_gold" to "Afro Gold",
        "preset:dj_mixtape" to "DJ Vinyl",
        "preset:gospel_soul" to "Studio Mic",
        "preset:hero_banner" to "Stage Hero"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        titleContentColor = PureWhite,
        title = {
            Text(
                text = if (initialTrack == null) "Publish Music / Video" else "Edit Release",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminInputField(value = title, onValueChange = { title = it }, label = "Song / Video Title *")
                AdminInputField(value = artistName, onValueChange = { artistName = it }, label = "Artist Name *")
                AdminInputField(value = description, onValueChange = { description = it }, label = "Music Description")

                Text("Category", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MoltenGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ObsidianBlack,
                                labelColor = PureWhite
                            )
                        )
                    }
                }

                Text("Media Format", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MediaType.entries) { mt ->
                        FilterChip(
                            selected = mediaType == mt,
                            onClick = { mediaType = mt },
                            label = { Text(mt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MoltenGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ObsidianBlack,
                                labelColor = PureWhite
                            )
                        )
                    }
                }

                Text("Cover Artwork", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = BrightGold)
                    Spacer(Modifier.width(8.dp))
                    Text("Upload Cover From Gallery", color = PureWhite)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { (key, label) ->
                        FilterChip(
                            selected = coverUrl == key,
                            onClick = { coverUrl = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MoltenGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ObsidianBlack,
                                labelColor = PureWhite
                            )
                        )
                    }
                }
                AdminInputField(value = coverUrl, onValueChange = { coverUrl = it }, label = "Cover Artwork URL / Preset")
                AdminInputField(value = audioUrl, onValueChange = { audioUrl = it }, label = "MP3 Audio Stream / Download URL")
                if (mediaType == MediaType.MUSIC_VIDEO) {
                    AdminInputField(value = videoUrl, onValueChange = { videoUrl = it }, label = "MP4 Video URL")
                }
                AdminInputField(value = releaseDate, onValueChange = { releaseDate = it }, label = "Release Date")

                AdminSwitchRow("Trending Music", trending) { trending = it }
                AdminSwitchRow("Featured Artist Spotlight", featuredArtist) { featuredArtist = it }
                AdminSwitchRow("Sponsored Music Promotion", sponsored) { sponsored = it }
                AdminSwitchRow("Publish Immediately", published) { published = it }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = rightsConfirmed,
                        onCheckedChange = { rightsConfirmed = it },
                        colors = CheckboxDefaults.colors(checkedColor = MoltenGold, checkmarkColor = ObsidianBlack)
                    )
                    Text(
                        text = stringResource(R.string.rights_declaration),
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite
                    )
                }

                if (formError != null) {
                    Text(formError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cat = categories.firstOrNull { it.id == selectedCatId }
                    when {
                        title.trim().isEmpty() -> formError = "Title is required."
                        artistName.trim().isEmpty() -> formError = "Artist name is required."
                        cat == null -> formError = "Select or create a category first."
                        !rightsConfirmed -> formError = "Confirm distribution permissions before publishing."
                        else -> {
                            onSave(
                                Track(
                                    id = initialTrack?.id ?: "",
                                    title = title.trim(),
                                    artistName = artistName.trim(),
                                    description = description.trim(),
                                    categoryId = cat.id,
                                    categoryName = cat.name,
                                    mediaType = mediaType.name,
                                    coverUrl = coverUrl.trim(),
                                    audioUrl = audioUrl.trim(),
                                    videoUrl = videoUrl.trim(),
                                    releaseDateLabel = releaseDate.trim().ifBlank { "Dec 03, 2026" },
                                    durationSeconds = initialTrack?.durationSeconds ?: 210L,
                                    playCount = initialTrack?.playCount ?: 0L,
                                    downloadCount = initialTrack?.downloadCount ?: 0L,
                                    trending = trending,
                                    featuredArtist = featuredArtist,
                                    sponsored = sponsored,
                                    published = published,
                                    rightsConfirmed = true
                                )
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoltenGold, contentColor = ObsidianBlack),
                modifier = Modifier.testTag("admin_save_track_button")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MutedSilver) }
        }
    )
}

@Composable
fun CategoryEditorDialog(
    initialCategory: Category?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, Long) -> Unit
) {
    var name by remember { mutableStateOf(initialCategory?.name ?: "") }
    var description by remember { mutableStateOf(initialCategory?.description ?: "") }
    var sortOrderText by remember { mutableStateOf((initialCategory?.sortOrder ?: 11L).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        titleContentColor = PureWhite,
        title = { Text(if (initialCategory == null) "Create Music Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminInputField(value = name, onValueChange = { name = it }, label = "Category Name *")
                AdminInputField(value = description, onValueChange = { description = it }, label = "Description")
                AdminInputField(value = sortOrderText, onValueChange = { sortOrderText = it }, label = "Display Order (1-1000)")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val order = sortOrderText.toLongOrNull() ?: 11L
                    if (name.trim().isNotEmpty()) {
                        onSave(initialCategory?.id, name.trim(), description.trim(), order)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoltenGold, contentColor = ObsidianBlack)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MutedSilver) }
        }
    )
}

@Composable
fun AdEditorDialog(
    initialAd: Advertisement?,
    onDismiss: () -> Unit,
    onSave: (Advertisement) -> Unit
) {
    var title by remember { mutableStateOf(initialAd?.title ?: "") }
    var subtitle by remember { mutableStateOf(initialAd?.subtitle ?: "") }
    var placement by remember { mutableStateOf(initialAd?.resolvedPlacement() ?: AdPlacement.ADSENSE_UNIT) }
    var ctaLabel by remember { mutableStateOf(initialAd?.ctaLabel ?: "Explore") }
    var targetUrl by remember { mutableStateOf(initialAd?.targetUrl ?: "https://hitzjamz.example.com") }
    var imageUrl by remember { mutableStateOf(initialAd?.imageUrl ?: "preset:hero_banner") }
    var adUnitCode by remember { mutableStateOf(initialAd?.adUnitCode ?: "ca-app-pub-3940256099942544/6300978111") }
    var active by remember { mutableStateOf(initialAd?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        titleContentColor = PureWhite,
        title = { Text(if (initialAd == null) "Create Advertisement / AdSense" else "Edit Advertisement") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminInputField(value = title, onValueChange = { title = it }, label = "Ad Headline *")
                AdminInputField(value = subtitle, onValueChange = { subtitle = it }, label = "Ad Subtitle")
                Text("Placement", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AdPlacement.entries) { pl ->
                        FilterChip(
                            selected = placement == pl,
                            onClick = { placement = pl },
                            label = { Text(pl.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MoltenGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ObsidianBlack,
                                labelColor = PureWhite
                            )
                        )
                    }
                }
                AdminInputField(value = adUnitCode, onValueChange = { adUnitCode = it }, label = "Google AdSense / AdMob Unit ID")
                AdminInputField(value = ctaLabel, onValueChange = { ctaLabel = it }, label = "Button Label")
                AdminInputField(value = targetUrl, onValueChange = { targetUrl = it }, label = "Destination HTTPS URL")
                AdminInputField(value = imageUrl, onValueChange = { imageUrl = it }, label = "Banner Image URL / Preset")
                AdminSwitchRow("Active Campaign", active) { active = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isNotEmpty()) {
                        onSave(
                            Advertisement(
                                id = initialAd?.id ?: "",
                                title = title.trim(),
                                subtitle = subtitle.trim(),
                                placement = placement.name,
                                ctaLabel = ctaLabel.trim().ifBlank { "Open" },
                                targetUrl = targetUrl.trim(),
                                imageUrl = imageUrl.trim(),
                                adUnitCode = adUnitCode.trim(),
                                active = active
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoltenGold, contentColor = ObsidianBlack)
            ) {
                Text("Save Ad", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MutedSilver) }
        }
    )
}

@Composable
private fun AdminInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = MutedSilver) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MoltenGold,
            unfocusedBorderColor = BorderGoldSubtle,
            focusedContainerColor = ObsidianBlack,
            unfocusedContainerColor = ObsidianBlack,
            focusedTextColor = PureWhite,
            unfocusedTextColor = PureWhite
        )
    )
}

@Composable
private fun AdminSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = MoltenGold)
        )
    }
}

private fun copyPickedImageToInternalFile(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "covers").apply { if (!exists()) mkdirs() }
        val target = File(dir, "cover_${UUID.randomUUID().toString().take(8)}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        }
        target.absolutePath
    } catch (_: Exception) {
        null
    }
}
