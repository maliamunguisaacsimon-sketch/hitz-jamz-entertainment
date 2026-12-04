package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MediaType(val label: String) {
    SONG("Song"),
    ALBUM_EP("Album & EP"),
    DJ_MIXTAPE("DJ Mixtape"),
    MUSIC_VIDEO("Music Video");

    companion object {
        fun fromRaw(raw: String?): MediaType =
            entries.firstOrNull { it.name == raw } ?: SONG
    }
}

enum class AdPlacement(val label: String) {
    BANNER_TOP("Top Banner"),
    LISTING_NATIVE("In-Feed Listing Ad"),
    ADSENSE_UNIT("Google AdSense Unit"),
    SPONSORED_PROMO("Sponsored Music Promo");

    companion object {
        fun fromRaw(raw: String?): AdPlacement =
            entries.firstOrNull { it.name == raw } ?: LISTING_NATIVE
    }
}

enum class TrafficEventType(val label: String) {
    PAGE_VIEW("Page View"),
    PLAY("Stream Play"),
    DOWNLOAD("MP3 Download"),
    SEARCH("Search Query");

    companion object {
        fun fromRaw(raw: String?): TrafficEventType =
            entries.firstOrNull { it.name == raw } ?: PAGE_VIEW
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val slug: String = "",
    val sortOrder: Long = 0L,
    val description: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Track(
    @DocumentId val id: String = "",
    val title: String = "",
    val artistName: String = "",
    val description: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val mediaType: String = MediaType.SONG.name,
    val coverUrl: String = "",
    val audioUrl: String = "",
    val videoUrl: String = "",
    val releaseDateLabel: String = "",
    val durationSeconds: Long = 0L,
    val playCount: Long = 0L,
    val downloadCount: Long = 0L,
    val trending: Boolean = false,
    val featuredArtist: Boolean = false,
    val sponsored: Boolean = false,
    val published: Boolean = true,
    val rightsConfirmed: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMediaType(): MediaType = MediaType.fromRaw(mediaType)
}

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val trackId: String = "",
    val trackTitle: String = "",
    val userId: String = "",
    val authorName: String = "",
    val text: String = "",
    val approved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Advertisement(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val placement: String = AdPlacement.LISTING_NATIVE.name,
    val ctaLabel: String = "Learn More",
    val targetUrl: String = "",
    val imageUrl: String = "",
    val adUnitCode: String = "",
    val active: Boolean = true,
    val impressions: Long = 0L,
    val clicks: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedPlacement(): AdPlacement = AdPlacement.fromRaw(placement)
}

@Keep
@IgnoreExtraProperties
data class TrafficEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = TrafficEventType.PAGE_VIEW.name,
    val trackId: String = "",
    val label: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun resolvedEventType(): TrafficEventType = TrafficEventType.fromRaw(eventType)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val favoriteTrackIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
