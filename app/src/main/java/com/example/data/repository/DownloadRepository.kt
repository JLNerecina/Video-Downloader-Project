package com.example.data.repository

import com.example.data.database.DownloadDao
import com.example.data.database.DownloadItem
import kotlinx.coroutines.flow.Flow

class DownloadRepository(private val downloadDao: DownloadDao) {
    val allDownloads: Flow<List<DownloadItem>> = downloadDao.getAllDownloads()

    suspend fun getDownloadById(id: Int): DownloadItem? = downloadDao.getDownloadById(id)

    suspend fun insert(download: DownloadItem): Long = downloadDao.insertDownload(download)

    suspend fun update(download: DownloadItem) = downloadDao.updateDownload(download)

    suspend fun delete(download: DownloadItem) = downloadDao.deleteDownload(download)

    suspend fun deleteById(id: Int) = downloadDao.deleteDownloadById(id)
}
