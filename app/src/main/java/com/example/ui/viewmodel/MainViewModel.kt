package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.DownloadItem
import com.example.data.network.CobaltClient
import com.example.data.repository.DownloadRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(private val repository: DownloadRepository) : ViewModel() {

    private val cobaltClient = CobaltClient()

    // UI inputs
    private val _videoUrlInput = MutableStateFlow("")
    val videoUrlInput: StateFlow<String> = _videoUrlInput.asStateFlow()

    private val _selectedInstance = MutableStateFlow("https://api.cobalt.tools/")
    val selectedInstance: StateFlow<String> = _selectedInstance.asStateFlow()

    private val _selectedQuality = MutableStateFlow("720") // "max", "1080", "720", "480", "360"
    val selectedQuality: StateFlow<String> = _selectedQuality.asStateFlow()

    private val _audioOnly = MutableStateFlow(false)
    val audioOnly: StateFlow<Boolean> = _audioOnly.asStateFlow()

    private val _autoDownloadOnPaste = MutableStateFlow(false)
    val autoDownloadOnPaste: StateFlow<Boolean> = _autoDownloadOnPaste.asStateFlow()

    // Active downloading states
    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading.asStateFlow()

    private val _downloadProgress = MutableStateFlow(0f) // 0f to 1f
    val downloadProgress: StateFlow<Float> = _downloadProgress.asStateFlow()

    private val _downloadSpeed = MutableStateFlow(0.0) // KBps
    val downloadSpeed: StateFlow<Double> = _downloadSpeed.asStateFlow()

    private val _currentDownloadTitle = MutableStateFlow("")
    val currentDownloadTitle: StateFlow<String> = _currentDownloadTitle.asStateFlow()

    private val _activeDownloadStep = MutableStateFlow("") // "Contacting API", "Downloading bytes"
    val activeDownloadStep: StateFlow<String> = _activeDownloadStep.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // History log list
    val downloadHistory: StateFlow<List<DownloadItem>> = repository.allDownloads
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun onUrlInputChange(newUrl: String) {
        _videoUrlInput.value = newUrl
    }

    fun onInstanceChange(newInstance: String) {
        _selectedInstance.value = newInstance
    }

    fun onQualityChange(newQuality: String) {
        _selectedQuality.value = newQuality
    }

    fun onAudioOnlyChange(enabled: Boolean) {
        _audioOnly.value = enabled
    }

    fun onAutoDownloadChange(enabled: Boolean) {
        _autoDownloadOnPaste.value = enabled
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun triggerPaste(clipboardText: String, context: Context) {
        val trimmed = clipboardText.trim()
        if (trimmed.isNotEmpty() && (trimmed.startsWith("http://") || trimmed.startsWith("https://"))) {
            _videoUrlInput.value = trimmed
            _statusMessage.value = "Link pasted from clipboard!"
            if (_autoDownloadOnPaste.value) {
                startDownload(context)
            }
        } else {
            _statusMessage.value = "Clipboard does not contain a valid URL link."
        }
    }

    fun startDownload(context: Context) {
        val url = _videoUrlInput.value.trim()
        if (url.isEmpty()) {
            _statusMessage.value = "Please enter a valid link first!"
            return
        }

        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            _statusMessage.value = "Invalid URL link protocol."
            return
        }

        viewModelScope.launch {
            _isDownloading.value = true
            _downloadProgress.value = 0f
            _downloadSpeed.value = 0.0
            
            // Clean title based on domain
            val hostLower = url.lowercase()
            val platformLabel = when {
                hostLower.contains("youtube") || hostLower.contains("youtu.be") -> "YouTube"
                hostLower.contains("tiktok") -> "TikTok"
                hostLower.contains("instagram") -> "Instagram"
                hostLower.contains("twitter") || hostLower.contains("t.co") || hostLower.contains("x.com") -> "X (Twitter)"
                else -> "Shared"
            }
            
            val timestampString = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val defaultTitle = "${platformLabel}_Video_$timestampString"
            _currentDownloadTitle.value = defaultTitle
            
            val isAudio = _audioOnly.value
            val tempItem = DownloadItem(
                url = url,
                title = defaultTitle,
                thumbnailUrl = "",
                type = if (isAudio) "audio" else "video",
                fileName = "",
                filePath = "",
                fileSize = 0,
                status = "Pending",
                timestamp = System.currentTimeMillis()
            )

            val dbRowId = repository.insert(tempItem).toInt()

            try {
                // Step 1: Contact Cobalt API
                _activeDownloadStep.value = "Contacting link processor..."
                Log.d("MainViewModel", "Querying Cobalt API: ${selectedInstance.value} for URL: $url")
                
                val apiResponse = cobaltClient.getDownloadInfo(
                    videoUrl = url,
                    selectedInstance = _selectedInstance.value,
                    videoQuality = _selectedQuality.value,
                    audioOnly = isAudio
                )

                // If response is successful, we get a download url OR picker list
                val streamUrl = apiResponse.url
                
                if (streamUrl != null) {
                    // Update database item to 'Downloading'
                    repository.update(repository.getDownloadById(dbRowId)!!.copy(status = "Downloading"))

                    // Step 2: Stream raw bytes
                    _activeDownloadStep.value = "Downloading stream..."
                    Log.d("MainViewModel", "Starting stream download: $streamUrl")
                    
                    val destinationUri = cobaltClient.downloadMedia(
                        context = context,
                        mediaUrl = streamUrl,
                        isAudio = isAudio,
                        customTitle = defaultTitle
                    ) { bytesRead, totalBytes, speedKBps ->
                        _downloadSpeed.value = speedKBps
                        if (totalBytes > 0) {
                            _downloadProgress.value = bytesRead.toFloat() / totalBytes
                        } else {
                            _downloadProgress.value = -1f // Indeterminate
                        }
                    }

                    // Success!
                    val mediaFileLength = try {
                        val descriptor = context.contentResolver.openFileDescriptor(destinationUri, "r")
                        val len = descriptor?.statSize ?: 0L
                        descriptor?.close()
                        len
                    } catch (e: Exception) {
                        0L
                    }

                    val finalItem = repository.getDownloadById(dbRowId)!!.copy(
                        status = "Completed",
                        fileName = "$defaultTitle.${if (isAudio) "mp3" else "mp4"}",
                        filePath = destinationUri.toString(),
                        fileSize = mediaFileLength,
                        timestamp = System.currentTimeMillis()
                    )
                    repository.update(finalItem)
                    _videoUrlInput.value = "" // Clear input on success
                    _statusMessage.value = "Saved successfully directly to your device's gallery!"

                } else if (apiResponse.picker != null && apiResponse.picker.isNotEmpty()) {
                    // Handle multi-items like sliding images (TikTok slide posts)
                    _activeDownloadStep.value = "Processing slide photos..."
                    var count = 0
                    val countTotal = apiResponse.picker.size
                    
                    for (item in apiResponse.picker) {
                        val itemUrl = item.url ?: continue
                        count++
                        _activeDownloadStep.value = "Downloading image ($count / $countTotal)..."
                        
                        val imgTitle = "${defaultTitle}_Photo_$count"
                        // Since images are pictures, we'll download images
                        val destinationUri = cobaltClient.downloadMedia(
                            context = context,
                            mediaUrl = itemUrl,
                            isAudio = false, // downloads to standard images dir
                            customTitle = imgTitle
                        ) { _, _, _ -> }
                        
                        val imgFileLength = try {
                            val descriptor = context.contentResolver.openFileDescriptor(destinationUri, "r")
                            val len = descriptor?.statSize ?: 0L
                            descriptor?.close()
                            len
                        } catch (e: Exception) {
                            0L
                        }

                        // Save subsequent items to history
                        val extraItem = DownloadItem(
                            url = url,
                            title = imgTitle,
                            thumbnailUrl = item.thumb ?: "",
                            type = "image",
                            fileName = "$imgTitle.jpg",
                            filePath = destinationUri.toString(),
                            fileSize = imgFileLength,
                            status = "Completed",
                            timestamp = System.currentTimeMillis()
                        )
                        repository.insert(extraItem)
                    }

                    // Complete the original placeholder item to "Completed"
                    repository.update(
                        repository.getDownloadById(dbRowId)!!.copy(
                            status = "Completed",
                            title = "$defaultTitle (Multi-Slides)",
                            fileName = "Slideshow Bundle",
                            filePath = "",
                            fileSize = 0L
                        )
                    )
                    _videoUrlInput.value = ""
                    _statusMessage.value = "Downloaded slideshow images directly to your pictures gallery!"
                } else {
                    throw IOException("Link process succeeded, but no stream URLs were returned.")
                }

            } catch (e: Exception) {
                Log.e("MainViewModel", "Download cycle exception", e)
                _statusMessage.value = "Download failed: ${e.localizedMessage ?: "Unknown Error"}"
                
                val failedItem = repository.getDownloadById(dbRowId)?.copy(
                    status = "Failed",
                    errorMessage = e.localizedMessage ?: "Network or conversion error"
                )
                if (failedItem != null) {
                    repository.update(failedItem)
                }
            } finally {
                _isDownloading.value = false
                _downloadProgress.value = 0f
                _downloadSpeed.value = 0.0
            }
        }
    }

    fun deleteItem(item: DownloadItem, context: Context) {
        viewModelScope.launch {
            // Delete the physical file from Content Uri
            if (item.filePath.isNotEmpty()) {
                try {
                    val uri = Uri.parse(item.filePath)
                    context.contentResolver.delete(uri, null, null)
                } catch (e: Exception) {
                    Log.e("MainViewModel", "Failed to delete physical media file: ${item.filePath}", e)
                }
            }
            repository.delete(item)
            _statusMessage.value = "Item removed from history and gallery."
        }
    }
}

class MainViewModelFactory(private val repository: DownloadRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
