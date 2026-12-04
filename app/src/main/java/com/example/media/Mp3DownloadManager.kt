package com.example.media

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

sealed interface DownloadStatus {
    data object Idle : DownloadStatus
    data class Downloading(val progress: Float) : DownloadStatus
    data class Completed(val filePath: String, val fileName: String) : DownloadStatus
    data class Failed(val error: String) : DownloadStatus
}

class Mp3DownloadManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient()

    private val downloadsDir: File by lazy {
        val base = appContext.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: appContext.filesDir
        File(base, "HitzJamzDownloads").apply { if (!exists()) mkdirs() }
    }

    private val _downloads = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadStatus>> = _downloads.asStateFlow()

    init {
        scanExistingDownloads()
    }

    private fun sanitizedFileName(track: Track): String {
        val cleanArtist = track.artistName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val cleanTitle = track.title.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val idTag = track.id.replace(Regex("[^a-zA-Z0-9_-]"), "")
        return "${cleanArtist}_${cleanTitle}__${idTag}.mp3"
    }

    private fun scanExistingDownloads() {
        val existing = downloadsDir.listFiles().orEmpty()
        val mapped = mutableMapOf<String, DownloadStatus>()
        existing.filter { it.isFile && it.length() > 0L && it.name.endsWith(".mp3") }.forEach { file ->
            val idMatch = Regex("__([a-zA-Z0-9_-]+)\\.mp3$").find(file.name)
            val trackId = idMatch?.groupValues?.getOrNull(1)
            if (!trackId.isNullOrBlank()) {
                mapped[trackId] = DownloadStatus.Completed(file.absolutePath, file.name)
            }
        }
        _downloads.value = mapped
    }

    fun getLocalFilePath(trackId: String): String? =
        (_downloads.value[trackId] as? DownloadStatus.Completed)?.filePath

    fun downloadTrack(track: Track, onComplete: () -> Unit = {}) {
        val url = track.audioUrl.trim()
        if (url.isBlank() || (!url.startsWith("https://") && !url.startsWith("http://"))) {
            _downloads.update { it + (track.id to DownloadStatus.Failed("Invalid MP3 download URL")) }
            return
        }
        if (_downloads.value[track.id] is DownloadStatus.Downloading) return

        _downloads.update { it + (track.id to DownloadStatus.Downloading(0.05f)) }

        scope.launch {
            val fileName = sanitizedFileName(track)
            val targetFile = File(downloadsDir, fileName)
            try {
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Server returned HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty download response")
                    val totalBytes = body.contentLength()
                    var downloadedBytes = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(8192)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read
                                val pct = if (totalBytes > 0L) {
                                    (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0.05f, 0.98f)
                                } else {
                                    0.5f
                                }
                                _downloads.update { it + (track.id to DownloadStatus.Downloading(pct)) }
                            }
                            output.flush()
                        }
                    }
                }

                exportToMediaStoreIfSupported(track, targetFile)
                _downloads.update {
                    it + (track.id to DownloadStatus.Completed(targetFile.absolutePath, fileName))
                }
                onComplete()
            } catch (e: Exception) {
                if (targetFile.exists()) targetFile.delete()
                _downloads.update {
                    it + (track.id to DownloadStatus.Failed(e.localizedMessage ?: "Download failed"))
                }
            }
        }
    }

    fun deleteDownloadedTrack(trackId: String) {
        val status = _downloads.value[trackId] as? DownloadStatus.Completed ?: return
        val file = File(status.filePath)
        if (file.exists()) file.delete()
        _downloads.update { it - trackId }
    }

    private fun exportToMediaStoreIfSupported(track: Track, sourceFile: File) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        try {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, "${track.artistName} - ${track.title}.mp3")
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/HitzJamz")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val resolver = appContext.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Audio.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (_: Exception) {
            // App-specific storage copy remains available even if MediaStore insert is skipped
        }
    }
}
