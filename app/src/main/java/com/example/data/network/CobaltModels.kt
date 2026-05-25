package com.example.data.network

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CobaltRequest(
    val url: String,
    val videoQuality: String = "720", // "max", "1080", "720", "480", "360"
    val audioFormat: String = "mp3",  // "mp3", "ogg", "wav", "opus"
    val audioOnly: Boolean = false,
    val isNoTTWatermark: Boolean = true
)

@JsonClass(generateAdapter = true)
data class CobaltResponse(
    val status: String? = null, // "redirect", "stream", "tunnel", "picker", "error"
    val url: String? = null,
    val text: String? = null, // Used for error descriptive text keys
    val error: String? = null, // Optional backup error field
    val picker: List<PickerItem>? = null
)

@JsonClass(generateAdapter = true)
data class PickerItem(
    val id: String? = null,
    val type: String? = null, // "photo", "audio", "video"
    val url: String? = null,
    val thumb: String? = null
)
