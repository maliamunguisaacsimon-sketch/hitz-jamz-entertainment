package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.isBootstrapAdmin
import com.example.data.model.AdPlacement
import com.example.data.model.Advertisement
import com.example.data.model.Category
import com.example.data.model.Comment
import com.example.data.model.MediaType
import com.example.data.model.Track
import com.example.data.model.TrafficEvent
import com.example.data.model.TrafficEventType
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class HitzJamzRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun checkIsAdmin(userId: String): Boolean {
        val currentUser = auth.currentUser
        if (isBootstrapAdmin(currentUser)) return true
        return try {
            val doc = db.collection("admins").document(userId).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$userId")
            false
        }
    }

    fun observeCategories(): Flow<List<Category>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("categories")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "categories", uid); throw error }
        )
    }

    fun observeTracks(isAdmin: Boolean): Flow<List<Track>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("tracks")
        } else {
            db.collection("tracks").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Track::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "tracks", uid); throw error }
        )
    }

    fun observeCommentsForTrack(trackId: String): Flow<List<Comment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("comments")
                .whereEqualTo("trackId", trackId)
                .whereEqualTo("approved", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "comments", uid); throw error }
        )
    }

    fun observeAllComments(): Flow<List<Comment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("comments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "comments", uid); throw error }
        )
    }

    fun observeAds(isAdmin: Boolean): Flow<List<Advertisement>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("ads")
        } else {
            db.collection("ads").whereEqualTo("active", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Advertisement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "ads", uid); throw error }
        )
    }

    fun observeTrafficEvents(isAdmin: Boolean): Flow<List<TrafficEvent>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("traffic_events")
        } else {
            db.collection("traffic_events").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TrafficEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "traffic_events", uid); throw error }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> logFlowError(error, OperationType.GET, "users/$userId", uid); throw error }
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val displayName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Hitz Jamz Listener")
                    .take(80)
                val photoUrl = auth.currentUser?.photoUrl?.toString()?.take(1000)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "favoriteTrackIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoUrl.isNullOrBlank()) {
                    payload["photoUrl"] = photoUrl
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(trackId: String, currentFavorites: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            ensureUserProfile()
            val updated = if (currentFavorites.contains(trackId)) {
                currentFavorites.filterNot { it == trackId }
            } else {
                (currentFavorites + trackId).distinct().take(100)
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "favoriteTrackIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementTrackPlay(trackId: String, trackTitle: String): Result<Unit> {
        val path = "tracks/$trackId"
        return try {
            val uid = requireUserId()
            db.collection("tracks").document(trackId).update(
                mapOf(
                    "playCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logTrafficEventInternal(uid, TrafficEventType.PLAY, trackId, trackTitle)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementTrackDownload(trackId: String, trackTitle: String): Result<Unit> {
        val path = "tracks/$trackId"
        return try {
            val uid = requireUserId()
            db.collection("tracks").document(trackId).update(
                mapOf(
                    "downloadCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logTrafficEventInternal(uid, TrafficEventType.DOWNLOAD, trackId, trackTitle)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logTrafficEvent(type: TrafficEventType, trackId: String = "", label: String = ""): Result<Unit> {
        return try {
            val uid = requireUserId()
            logTrafficEventInternal(uid, type, trackId, label)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "traffic_events")
            Result.failure(e)
        }
    }

    private suspend fun logTrafficEventInternal(
        uid: String,
        type: TrafficEventType,
        trackId: String,
        label: String
    ) {
        val eventId = "ev_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        db.collection("traffic_events").document(eventId).set(
            mapOf(
                "userId" to uid,
                "eventType" to type.name,
                "trackId" to trackId.take(128),
                "label" to label.take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun postComment(trackId: String, trackTitle: String, text: String): Result<Unit> {
        val commentId = "cmt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "comments/$commentId"
        return try {
            val uid = requireUserId()
            val trimmed = text.trim()
            require(trimmed.isNotEmpty() && trimmed.length <= 500) {
                "Comment must be between 1 and 500 characters."
            }
            val authorName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Listener").take(80)
            db.collection("comments").document(commentId).set(
                mapOf(
                    "trackId" to trackId,
                    "trackTitle" to trackTitle.take(120),
                    "userId" to uid,
                    "authorName" to authorName,
                    "text" to trimmed,
                    "approved" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun moderateComment(commentId: String, approved: Boolean): Result<Unit> {
        val path = "comments/$commentId"
        return try {
            requireUserId()
            db.collection("comments").document(commentId).update(
                mapOf(
                    "approved" to approved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(commentId: String): Result<Unit> {
        val path = "comments/$commentId"
        return try {
            requireUserId()
            db.collection("comments").document(commentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(
        categoryId: String?,
        name: String,
        description: String,
        sortOrder: Long
    ): Result<Unit> {
        val cleanName = name.trim().take(60)
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "category" }.take(60)
        val targetId = categoryId?.takeIf { it.isNotBlank() }
            ?: "cat_${slug.replace("-", "_").take(40)}_${UUID.randomUUID().toString().take(6)}"
        val path = "categories/$targetId"
        return try {
            val uid = requireUserId()
            require(cleanName.isNotBlank()) { "Category name is required" }
            if (categoryId.isNullOrBlank()) {
                db.collection("categories").document(targetId).set(
                    mapOf(
                        "name" to cleanName,
                        "slug" to slug,
                        "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                        "description" to description.trim().take(300),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("categories").document(targetId).update(
                    mapOf(
                        "name" to cleanName,
                        "slug" to slug,
                        "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                        "description" to description.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTrack(track: Track): Result<Unit> {
        val isCreate = track.id.isBlank()
        val targetId = if (isCreate) {
            "trk_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        } else {
            track.id
        }
        val path = "tracks/$targetId"
        return try {
            val uid = requireUserId()
            require(track.title.trim().isNotEmpty()) { "Song title is required" }
            require(track.artistName.trim().isNotEmpty()) { "Artist name is required" }
            require(track.categoryId.trim().isNotEmpty()) { "Category is required" }
            require(track.rightsConfirmed) { "You must confirm music distribution permissions" }

            if (isCreate) {
                db.collection("tracks").document(targetId).set(
                    mapOf(
                        "title" to track.title.trim().take(120),
                        "artistName" to track.artistName.trim().take(100),
                        "description" to track.description.trim().take(1500),
                        "categoryId" to track.categoryId.trim().take(128),
                        "categoryName" to track.categoryName.trim().take(60),
                        "mediaType" to track.resolvedMediaType().name,
                        "coverUrl" to track.coverUrl.trim().take(1000),
                        "audioUrl" to track.audioUrl.trim().take(1000),
                        "videoUrl" to track.videoUrl.trim().take(1000),
                        "releaseDateLabel" to track.releaseDateLabel.trim().ifBlank { "Dec 03, 2026" }.take(40),
                        "durationSeconds" to track.durationSeconds.coerceIn(0L, 36000L),
                        "playCount" to 0L,
                        "downloadCount" to 0L,
                        "trending" to track.trending,
                        "featuredArtist" to track.featuredArtist,
                        "sponsored" to track.sponsored,
                        "published" to track.published,
                        "rightsConfirmed" to true,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("tracks").document(targetId).update(
                    mapOf(
                        "title" to track.title.trim().take(120),
                        "artistName" to track.artistName.trim().take(100),
                        "description" to track.description.trim().take(1500),
                        "categoryId" to track.categoryId.trim().take(128),
                        "categoryName" to track.categoryName.trim().take(60),
                        "mediaType" to track.resolvedMediaType().name,
                        "coverUrl" to track.coverUrl.trim().take(1000),
                        "audioUrl" to track.audioUrl.trim().take(1000),
                        "videoUrl" to track.videoUrl.trim().take(1000),
                        "releaseDateLabel" to track.releaseDateLabel.trim().ifBlank { "Dec 03, 2026" }.take(40),
                        "durationSeconds" to track.durationSeconds.coerceIn(0L, 36000L),
                        "trending" to track.trending,
                        "featuredArtist" to track.featuredArtist,
                        "sponsored" to track.sponsored,
                        "published" to track.published,
                        "rightsConfirmed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTrack(trackId: String): Result<Unit> {
        val path = "tracks/$trackId"
        return try {
            requireUserId()
            db.collection("tracks").document(trackId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAd(ad: Advertisement): Result<Unit> {
        val isCreate = ad.id.isBlank()
        val targetId = if (isCreate) {
            "ad_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        } else {
            ad.id
        }
        val path = "ads/$targetId"
        return try {
            val uid = requireUserId()
            require(ad.title.trim().isNotEmpty()) { "Ad title is required" }
            if (isCreate) {
                db.collection("ads").document(targetId).set(
                    mapOf(
                        "title" to ad.title.trim().take(100),
                        "subtitle" to ad.subtitle.trim().take(240),
                        "placement" to ad.resolvedPlacement().name,
                        "ctaLabel" to ad.ctaLabel.trim().ifBlank { "Open" }.take(40),
                        "targetUrl" to ad.targetUrl.trim().take(1000),
                        "imageUrl" to ad.imageUrl.trim().take(1000),
                        "adUnitCode" to ad.adUnitCode.trim().take(120),
                        "active" to ad.active,
                        "impressions" to 0L,
                        "clicks" to 0L,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("ads").document(targetId).update(
                    mapOf(
                        "title" to ad.title.trim().take(100),
                        "subtitle" to ad.subtitle.trim().take(240),
                        "placement" to ad.resolvedPlacement().name,
                        "ctaLabel" to ad.ctaLabel.trim().ifBlank { "Open" }.take(40),
                        "targetUrl" to ad.targetUrl.trim().take(1000),
                        "imageUrl" to ad.imageUrl.trim().take(1000),
                        "adUnitCode" to ad.adUnitCode.trim().take(120),
                        "active" to ad.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAd(adId: String): Result<Unit> {
        val path = "ads/$adId"
        return try {
            requireUserId()
            db.collection("ads").document(adId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordAdClick(adId: String): Result<Unit> {
        val path = "ads/$adId"
        return try {
            requireUserId()
            db.collection("ads").document(adId).update(
                mapOf(
                    "clicks" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordAdImpression(adId: String): Result<Unit> {
        val path = "ads/$adId"
        return try {
            requireUserId()
            db.collection("ads").document(adId).update(
                mapOf(
                    "impressions" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterCatalogIfEmpty(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val existingCats = db.collection("categories").limit(1).get().await()
            val batch = db.batch()
            var hasWrites = false

            val defaultCategories = listOf(
                Triple("cat_latest_music", "Latest Music", "Fresh Afrobeats & African premieres"),
                Triple("cat_nigerian_music", "Nigerian Music", "Naija Afrobeats, Amapiano & Street Pop"),
                Triple("cat_south_sudan_music", "South Sudan Music", "Juba rhythms, Afro-pop & Nile beats"),
                Triple("cat_gospel_music", "Gospel Music", "Uplifting African praise & worship"),
                Triple("cat_ghana_music", "Ghana Music", "Highlife, Hiplife & Asakaa drill"),
                Triple("cat_east_african_music", "East African Music", "Bongo Flava, Gengetone & Afro-fusion"),
                Triple("cat_albums_ep", "Albums & EP", "Full studio albums & curated EPs"),
                Triple("cat_dj_mixtapes", "DJ Mixtapes", "Nonstop party & street DJ mixes"),
                Triple("cat_music_videos", "Music Videos", "Official HD African music videos"),
                Triple("cat_international_music", "International Music", "Global diasporic hits & collaborations")
            )

            if (existingCats.isEmpty) {
                hasWrites = true
                defaultCategories.forEachIndexed { idx, (id, name, desc) ->
                    val slug = name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
                    batch.set(
                        db.collection("categories").document(id),
                        mapOf(
                            "name" to name,
                            "slug" to slug,
                            "sortOrder" to (idx + 1).toLong(),
                            "description" to desc,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val existingTracks = db.collection("tracks").limit(1).get().await()
            if (existingTracks.isEmpty) {
                hasWrites = true
                val starterTracks = listOf(
                    Track(
                        id = "trk_lagos_gold_01",
                        title = "Lagos Golden Hour",
                        artistName = "Kizz Ade",
                        description = "Sun-drenched Lagos Afrobeats groove blending talking drums with sleek synth basslines. Licensed showcase premiere on HITZ JAMZ ENTERTAINMENT.",
                        categoryId = "cat_nigerian_music",
                        categoryName = "Nigerian Music",
                        mediaType = MediaType.SONG.name,
                        coverUrl = "preset:afro_gold",
                        audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                        videoUrl = "",
                        releaseDateLabel = "Dec 03, 2026",
                        durationSeconds = 372L,
                        playCount = 1240L,
                        downloadCount = 680L,
                        trending = true,
                        featuredArtist = true,
                        sponsored = false,
                        published = true,
                        rightsConfirmed = true
                    ),
                    Track(
                        id = "trk_juba_crown_02",
                        title = "Nile Crown (Juba Anthem)",
                        artistName = "Lual Deng",
                        description = "South Sudan's signature Afro-pop celebration celebrating resilience, unity, and late-night Juba energy.",
                        categoryId = "cat_south_sudan_music",
                        categoryName = "South Sudan Music",
                        mediaType = MediaType.SONG.name,
                        coverUrl = "preset:hero_banner",
                        audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                        videoUrl = "",
                        releaseDateLabel = "Dec 02, 2026",
                        durationSeconds = 425L,
                        playCount = 980L,
                        downloadCount = 540L,
                        trending = true,
                        featuredArtist = true,
                        sponsored = true,
                        published = true,
                        rightsConfirmed = true
                    ),
                    Track(
                        id = "trk_accra_midnight_03",
                        title = "Accra Midnight Vibes",
                        artistName = "Kwame Blaze",
                        description = "Smooth Ghanaian highlife guitars infused with crisp Afropop percussion.",
                        categoryId = "cat_ghana_music",
                        categoryName = "Ghana Music",
                        mediaType = MediaType.SONG.name,
                        coverUrl = "preset:afro_gold",
                        audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
                        videoUrl = "",
                        releaseDateLabel = "Nov 30, 2026",
                        durationSeconds = 344L,
                        playCount = 740L,
                        downloadCount = 412L,
                        trending = true,
                        featuredArtist = true,
                        sponsored = false,
                        published = true,
                        rightsConfirmed = true
                    ),
                    Track(
                        id = "trk_grace_overflow_04",
                        title = "Grace Overflow",
                        artistName = "Mercy Amani",
                        description = "Soulful African gospel worship recorded live with choir harmonies and acoustic keys.",
                        categoryId = "cat_gospel_music",
                        categoryName = "Gospel Music",
                        mediaType = MediaType.SONG.name,
                        coverUrl = "preset:gospel_soul",
                        audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
                        videoUrl = "",
                        releaseDateLabel = "Nov 28, 2026",
                        durationSeconds = 302L,
                        playCount = 890L,
                        downloadCount = 610L,
                        trending = false,
                        featuredArtist = true,
                        sponsored = false,
                        published = true,
                        rightsConfirmed = true
                    ),
                    Track(
                        id = "trk_nairobi_lights_05",
                        title = "Nairobi Skyline",
                        artistName = "Zuri & Juma",
                        description = "East African Bongo & Afro-fusion crossover built for coastal drives and sunset rooftops.",
                        categoryId = "cat_east_african_music",
                        categoryName = "East African Music",
                        mediaType = MediaType.SONG.name,
                        coverUrl = "preset:gospel_soul",
                        audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3",
                        videoUrl = "",
                        releaseDateLabel = "Nov 26, 2026",
                        durationSeconds = 353L,
                        playCount = 615L,
                        downloadCount = 320L,
                        trending = false,
                        featuredArtist = false,
                        sponsored = false,
                        published = true,
                        rightsConfirmed = true
                    ),
                    Track(
                        id = "trk_kingdom_ep_06",
                        title = "Gold & Rhythm EP",
                        artistName = "Temson Royal",
                        description = "6-track Afro-soul & Amapiano studio EP highlighting Pan-African producers.",
                        categoryId = "cat_albums_ep",
                        categoryName = "Albums & EP",
                        mediaType = MediaType.ALBUM_EP.name,
                        coverUrl = "preset:afro_gold",
                        audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-6.mp3",
                        videoUrl = "",
                        releaseDateLabel = "Nov 24, 2026",
                        durationSeconds = 278L,
                        playCount = 520L,
                        downloadCount = 295L,
                        trending = true,
                        featuredArtist = true,
                        sponsored = false,
                        published = true,
                        rightsConfirmed = true
                    ),
                    Track(
                        id = "trk_dj_hitz_mix_07",
                        title = "Hitz Jamz Friday Detty Mix",
                        artistName = "DJ Vybz Africa",
                        description = "Nonstop 45-minute Afrobeats, Amapiano & East African club mixtape.",
                        categoryId = "cat_dj_mixtapes",
                        categoryName = "DJ Mixtapes",
                        mediaType = MediaType.DJ_MIXTAPE.name,
                        coverUrl = "preset:dj_mixtape",
                        audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-7.mp3",
                        videoUrl = "",
                        releaseDateLabel = "Dec 01, 2026",
                        durationSeconds = 420L,
                        playCount = 1490L,
                        downloadCount = 910L,
                        trending = true,
                        featuredArtist = false,
                        sponsored = false,
                        published = true,
                        rightsConfirmed = true
                    ),
                    Track(
                        id = "trk_video_stage_08",
                        title = "Golden Stage Live (Official Video)",
                        artistName = "Kizz Ade ft. Lual Deng",
                        description = "Official live performance music video filmed in high definition.",
                        categoryId = "cat_music_videos",
                        categoryName = "Music Videos",
                        mediaType = MediaType.MUSIC_VIDEO.name,
                        coverUrl = "preset:hero_banner",
                        audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3",
                        videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                        releaseDateLabel = "Dec 03, 2026",
                        durationSeconds = 15L,
                        playCount = 1120L,
                        downloadCount = 240L,
                        trending = true,
                        featuredArtist = true,
                        sponsored = true,
                        published = true,
                        rightsConfirmed = true
                    ),
                    Track(
                        id = "trk_london_lagos_09",
                        title = "London To Lagos",
                        artistName = "Ayo Sterling",
                        description = "Global diaspora Afro-swing crossover connecting UK club culture with West African bounce.",
                        categoryId = "cat_international_music",
                        categoryName = "International Music",
                        mediaType = MediaType.SONG.name,
                        coverUrl = "preset:dj_mixtape",
                        audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-9.mp3",
                        videoUrl = "",
                        releaseDateLabel = "Nov 20, 2026",
                        durationSeconds = 389L,
                        playCount = 430L,
                        downloadCount = 210L,
                        trending = false,
                        featuredArtist = false,
                        sponsored = false,
                        published = true,
                        rightsConfirmed = true
                    )
                )

                starterTracks.forEach { t ->
                    batch.set(
                        db.collection("tracks").document(t.id),
                        mapOf(
                            "title" to t.title,
                            "artistName" to t.artistName,
                            "description" to t.description,
                            "categoryId" to t.categoryId,
                            "categoryName" to t.categoryName,
                            "mediaType" to t.mediaType,
                            "coverUrl" to t.coverUrl,
                            "audioUrl" to t.audioUrl,
                            "videoUrl" to t.videoUrl,
                            "releaseDateLabel" to t.releaseDateLabel,
                            "durationSeconds" to t.durationSeconds,
                            "playCount" to t.playCount,
                            "downloadCount" to t.downloadCount,
                            "trending" to t.trending,
                            "featuredArtist" to t.featuredArtist,
                            "sponsored" to t.sponsored,
                            "published" to t.published,
                            "rightsConfirmed" to true,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val existingAds = db.collection("ads").limit(1).get().await()
            if (existingAds.isEmpty) {
                hasWrites = true
                val starterAds = listOf(
                    Advertisement(
                        id = "ad_banner_promo_01",
                        title = "Promote Your Music on HITZ JAMZ",
                        subtitle = "Feature your single, EP, or mixtape to Afrobeats & East African fans.",
                        placement = AdPlacement.BANNER_TOP.name,
                        ctaLabel = "Book Promo",
                        targetUrl = "https://whatsapp.com/channel/0029VaHitzJamzEntertainment",
                        imageUrl = "preset:hero_banner",
                        adUnitCode = "ca-app-pub-3940256099942544/6300978111",
                        active = true
                    ),
                    Advertisement(
                        id = "ad_adsense_listing_02",
                        title = "Afrobeats Producer Sample Pack",
                        subtitle = "Royalty-free drum kits, log drums & guitar loops for creators.",
                        placement = AdPlacement.ADSENSE_UNIT.name,
                        ctaLabel = "Explore Kit",
                        targetUrl = "https://hitzjamz.example.com/studio-packs",
                        imageUrl = "preset:dj_mixtape",
                        adUnitCode = "pub-hitzjamz-display-728x90",
                        active = true
                    ),
                    Advertisement(
                        id = "ad_sponsored_03",
                        title = "Sponsored Spotlight: Nile Crown",
                        subtitle = "Stream & download Lual Deng's chart-topping South Sudan anthem.",
                        placement = AdPlacement.SPONSORED_PROMO.name,
                        ctaLabel = "Listen Now",
                        targetUrl = "",
                        imageUrl = "preset:afro_gold",
                        adUnitCode = "sponsored-slot-01",
                        active = true
                    )
                )
                starterAds.forEach { ad ->
                    batch.set(
                        db.collection("ads").document(ad.id),
                        mapOf(
                            "title" to ad.title,
                            "subtitle" to ad.subtitle,
                            "placement" to ad.placement,
                            "ctaLabel" to ad.ctaLabel,
                            "targetUrl" to ad.targetUrl,
                            "imageUrl" to ad.imageUrl,
                            "adUnitCode" to ad.adUnitCode,
                            "active" to ad.active,
                            "impressions" to 0L,
                            "clicks" to 0L,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            if (hasWrites) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seedStarterCatalog")
            Result.failure(e)
        }
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
