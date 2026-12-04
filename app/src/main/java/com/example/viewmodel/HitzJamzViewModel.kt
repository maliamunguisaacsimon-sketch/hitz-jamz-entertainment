package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Advertisement
import com.example.data.model.Category
import com.example.data.model.Comment
import com.example.data.model.Track
import com.example.data.model.TrafficEvent
import com.example.data.model.TrafficEventType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.HitzJamzRepository
import com.example.media.AudioPlaybackState
import com.example.media.AudioPlayerManager
import com.example.media.DownloadStatus
import com.example.media.Mp3DownloadManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HitzJamzViewModel(
    private val repository: HitzJamzRepository,
    private val audioPlayerManager: AudioPlayerManager,
    private val downloadManager: Mp3DownloadManager,
    val currentUserId: String,
    initialIsAdmin: Boolean
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(initialIsAdmin)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow("ALL")
    val selectedCategoryId: StateFlow<String> = _selectedCategoryId.asStateFlow()

    private val _selectedTrackId = MutableStateFlow<String?>(null)
    val selectedTrackId: StateFlow<String?> = _selectedTrackId.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val playbackState: StateFlow<AudioPlaybackState> = audioPlayerManager.state
    val downloadStates: StateFlow<Map<String, DownloadStatus>> = downloadManager.downloads

    val categoriesState: StateFlow<UiState<List<Category>>> =
        repository.observeCategories()
            .asUiState("Failed to load categories")

    val tracksState: StateFlow<UiState<List<Track>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeTracks(admin)
        }.asUiState("Failed to load music catalog")

    val adsState: StateFlow<UiState<List<Advertisement>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeAds(admin)
        }.asUiState("Failed to load advertisements")

    val trafficState: StateFlow<UiState<List<TrafficEvent>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeTrafficEvents(admin)
        }.asUiState("Failed to load traffic analytics")

    val allCommentsState: StateFlow<UiState<List<Comment>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllComments() else flowOf(emptyList())
        }.asUiState("Failed to load comments")

    val selectedTrackCommentsState: StateFlow<UiState<List<Comment>>> =
        _selectedTrackId.flatMapLatest { trackId ->
            if (trackId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeCommentsForTrack(trackId)
        }.asUiState("Failed to load track comments")

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .asUiState("Failed to load listener profile")

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
            val verifiedAdmin = repository.checkIsAdmin(currentUserId)
            _isAdmin.value = verifiedAdmin
            if (verifiedAdmin) {
                repository.seedStarterCatalogIfEmpty()
            }
            repository.logTrafficEvent(TrafficEventType.PAGE_VIEW, label = "Home Feed")
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.trim().length >= 3) {
            viewModelScope.launch {
                repository.logTrafficEvent(TrafficEventType.SEARCH, label = query.trim().take(80))
            }
        }
    }

    fun selectCategory(categoryId: String) {
        _selectedCategoryId.value = categoryId
    }

    fun openTrack(track: Track) {
        _selectedTrackId.value = track.id
        viewModelScope.launch {
            repository.logTrafficEvent(TrafficEventType.PAGE_VIEW, track.id, track.title)
        }
    }

    fun playTrack(track: Track, queue: List<Track> = emptyList()) {
        val effectiveQueue = queue.ifEmpty {
            (tracksState.value as? UiState.Success)?.data ?: listOf(track)
        }
        val localPath = downloadManager.getLocalFilePath(track.id)
        audioPlayerManager.playTrack(track, localPath, effectiveQueue) { started ->
            viewModelScope.launch {
                repository.incrementTrackPlay(started.id, started.title)
            }
        }
    }

    fun togglePlayPause() = audioPlayerManager.togglePlayPause()

    fun seekToFraction(fraction: Float) = audioPlayerManager.seekToFraction(fraction)

    fun playNext() {
        audioPlayerManager.playNext(
            localPathResolver = { downloadManager.getLocalFilePath(it) },
            onTrackStarted = { started ->
                viewModelScope.launch {
                    repository.incrementTrackPlay(started.id, started.title)
                }
            }
        )
    }

    fun playPrevious() {
        audioPlayerManager.playPrevious(
            localPathResolver = { downloadManager.getLocalFilePath(it) },
            onTrackStarted = { started ->
                viewModelScope.launch {
                    repository.incrementTrackPlay(started.id, started.title)
                }
            }
        )
    }

    fun downloadTrack(track: Track) {
        downloadManager.downloadTrack(track) {
            viewModelScope.launch {
                repository.incrementTrackDownload(track.id, track.title)
                _statusMessage.value = "Downloaded \"${track.title}\" MP3 for offline play"
            }
        }
    }

    fun deleteDownloadedTrack(trackId: String) {
        downloadManager.deleteDownloadedTrack(trackId)
        _statusMessage.value = "Removed offline MP3 file"
    }

    fun toggleFavorite(trackId: String) {
        val currentFavs = (userProfileState.value as? UiState.Success)?.data?.favoriteTrackIds ?: emptyList()
        viewModelScope.launch {
            val res = repository.toggleFavorite(trackId, currentFavs)
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Unable to update favorite"
            }
        }
    }

    fun postComment(track: Track, text: String) {
        viewModelScope.launch {
            val res = repository.postComment(track.id, track.title, text)
            _statusMessage.value = if (res.isSuccess) {
                "Comment posted!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to post comment"
            }
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            val res = repository.deleteComment(commentId)
            _statusMessage.value = if (res.isSuccess) "Comment deleted" else "Unable to delete comment"
        }
    }

    fun moderateComment(commentId: String, approved: Boolean) {
        viewModelScope.launch {
            val res = repository.moderateComment(commentId, approved)
            _statusMessage.value = if (res.isSuccess) {
                if (approved) "Comment approved" else "Comment hidden"
            } else "Moderation failed"
        }
    }

    fun saveTrack(track: Track, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.saveTrack(track)
            if (res.isSuccess) {
                _statusMessage.value = if (track.id.isBlank()) "Track published to HITZ JAMZ!" else "Track updated!"
                onSuccess()
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save track"
            }
        }
    }

    fun deleteTrack(trackId: String) {
        viewModelScope.launch {
            val res = repository.deleteTrack(trackId)
            _statusMessage.value = if (res.isSuccess) "Track deleted" else "Failed to delete track"
        }
    }

    fun saveCategory(categoryId: String?, name: String, description: String, sortOrder: Long, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.saveCategory(categoryId, name, description, sortOrder)
            if (res.isSuccess) {
                _statusMessage.value = "Category saved!"
                onSuccess()
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save category"
            }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            val res = repository.deleteCategory(categoryId)
            _statusMessage.value = if (res.isSuccess) "Category removed" else "Failed to remove category"
        }
    }

    fun saveAd(ad: Advertisement, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.saveAd(ad)
            if (res.isSuccess) {
                _statusMessage.value = "Advertisement campaign saved!"
                onSuccess()
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save ad"
            }
        }
    }

    fun deleteAd(adId: String) {
        viewModelScope.launch {
            val res = repository.deleteAd(adId)
            _statusMessage.value = if (res.isSuccess) "Advertisement deleted" else "Failed to delete ad"
        }
    }

    fun recordAdImpression(adId: String) {
        viewModelScope.launch {
            repository.recordAdImpression(adId)
        }
    }

    fun recordAdClick(adId: String) {
        viewModelScope.launch {
            repository.recordAdClick(adId)
        }
    }

    fun seedStarterCatalog() {
        viewModelScope.launch {
            val res = repository.seedStarterCatalogIfEmpty()
            _statusMessage.value = if (res.isSuccess) {
                "Starter catalog verified & loaded!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to seed starter catalog"
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayerManager.release()
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "HitzJamzVM"
    }
}
