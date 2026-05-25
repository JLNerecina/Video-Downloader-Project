package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloads")
data class DownloadItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val url: String,
    val title: String,
    val thumbnailUrl: String,
    val type: String, // "video", "audio", "image"
    val fileName: String,
    val filePath: String, // Can hold Media URI or absolute path
    val fileSize: Long,
    val status: String, // "Pending", "Downloading", "Completed", "Failed"
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
