package com.uv.picnexa.data.media

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DeviceMediaFetcher {

    fun hasMediaPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val imagesGranted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED

            val videosGranted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED

            imagesGranted || videosGranted
        } else {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun fetchDeviceMedia(context: Context): List<MediaItem> {
        if (!hasMediaPermission(context)) return emptyList()

        val timedMediaList = mutableListOf<Pair<Long, MediaItem>>()
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val dateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
        val locale = Locale.getDefault()

        val todayStartMillis = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val yesterdayStartMillis = todayStartMillis - 86_400_000L

        fun fastRelativeDate(millis: Long): String {
            return when {
                millis >= todayStartMillis -> "Today"
                millis >= yesterdayStartMillis -> "Yesterday"
                else -> dateFormat.format(Date(millis))
            }
        }

        // 1. Fetch Images
        val imageProjection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME
        )

        val imageSortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC, ${MediaStore.Images.Media.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                imageProjection,
                null,
                null,
                imageSortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dateTakenColumn = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
                val dateAddedColumn = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                val sizeColumn = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
                val bucketColumn = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn) ?: "Photo"
                    val dateMillis = if (dateTakenColumn != -1 && cursor.getLong(dateTakenColumn) > 0) {
                        cursor.getLong(dateTakenColumn)
                    } else if (dateAddedColumn != -1 && cursor.getLong(dateAddedColumn) > 0) {
                        cursor.getLong(dateAddedColumn) * 1000L
                    } else {
                        System.currentTimeMillis()
                    }

                    val sizeBytes = if (sizeColumn != -1) cursor.getLong(sizeColumn) else 0L
                    val sizeMb = String.format(locale, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
                    val bucketName = if (bucketColumn != -1) cursor.getString(bucketColumn) ?: "Camera" else "Camera"

                    val contentUri: Uri = ContentUris.withAppendedId(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id
                    )

                    val groupDate = fastRelativeDate(dateMillis)
                    val formattedTime = timeFormat.format(Date(dateMillis))

                    timedMediaList.add(
                        dateMillis to MediaItem(
                            id = contentUri.toString(),
                            title = name,
                            url = contentUri.toString(),
                            date = formattedTime,
                            groupDate = groupDate,
                            location = bucketName,
                            size = sizeMb,
                            isVideo = false,
                            dateMillis = dateMillis
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. Fetch Videos
        val videoProjection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATE_TAKEN,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME
        )

        val videoSortOrder = "${MediaStore.Video.Media.DATE_TAKEN} DESC, ${MediaStore.Video.Media.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                videoProjection,
                null,
                null,
                videoSortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val dateTakenColumn = cursor.getColumnIndex(MediaStore.Video.Media.DATE_TAKEN)
                val dateAddedColumn = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val durationColumn = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val sizeColumn = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val bucketColumn = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn) ?: "Video"
                    val dateMillis = if (dateTakenColumn != -1 && cursor.getLong(dateTakenColumn) > 0) {
                        cursor.getLong(dateTakenColumn)
                    } else if (dateAddedColumn != -1 && cursor.getLong(dateAddedColumn) > 0) {
                        cursor.getLong(dateAddedColumn) * 1000L
                    } else {
                        System.currentTimeMillis()
                    }

                    val durationMs = if (durationColumn != -1) cursor.getLong(durationColumn) else 0L
                    val formattedDuration = formatDuration(durationMs)
                    val sizeBytes = if (sizeColumn != -1) cursor.getLong(sizeColumn) else 0L
                    val sizeMb = String.format(locale, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
                    val bucketName = if (bucketColumn != -1) cursor.getString(bucketColumn) ?: "Videos" else "Videos"

                    val contentUri: Uri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id
                    )

                    val groupDate = fastRelativeDate(dateMillis)
                    val formattedTime = timeFormat.format(Date(dateMillis))

                    timedMediaList.add(
                        dateMillis to MediaItem(
                            id = contentUri.toString(),
                            title = name,
                            url = contentUri.toString(),
                            date = formattedTime,
                            groupDate = groupDate,
                            location = bucketName,
                            size = sizeMb,
                            isVideo = true,
                            duration = formattedDuration,
                            dateMillis = dateMillis
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Sort all media by timestamp (most recent first)
        timedMediaList.sortByDescending { it.first }
        return timedMediaList.map { it.second }
    }

    /**
     * Fetches real trashed images & videos from Android MediaStore (Android 11+ / API 30+).
     */
    fun fetchTrashedDeviceMedia(context: Context): List<MediaItem> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !hasMediaPermission(context)) {
            return emptyList()
        }

        val trashedList = mutableListOf<Pair<Long, MediaItem>>()
        val queryArgs = Bundle().apply {
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_ONLY)
            putStringArray(
                ContentResolver.QUERY_ARG_SORT_COLUMNS,
                arrayOf(MediaStore.MediaColumns.DATE_MODIFIED)
            )
            putInt(
                ContentResolver.QUERY_ARG_SORT_DIRECTION,
                ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
            )
        }

        val imageProjection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_MODIFIED,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_EXPIRES
        )

        try {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                imageProjection,
                queryArgs,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val modCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)
                val sizeCol = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
                val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val expiresCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_EXPIRES)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "Photo"
                    val modMillis = if (modCol != -1) cursor.getLong(modCol) * 1000L else System.currentTimeMillis()
                    val sizeBytes = if (sizeCol != -1) cursor.getLong(sizeCol) else 0L
                    val bucket = if (bucketCol != -1) cursor.getString(bucketCol) ?: "Trash" else "Trash"
                    val expiresSec = if (expiresCol != -1) cursor.getLong(expiresCol) else 0L
                    val daysLeft = if (expiresSec > 0) {
                        ((expiresSec * 1000L - System.currentTimeMillis()) / 86_400_000L).toInt().coerceIn(1, 30)
                    } else 30

                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    trashedList.add(
                        modMillis to MediaItem(
                            id = uri.toString(),
                            title = name,
                            url = uri.toString(),
                            date = "",
                            groupDate = "Trash",
                            location = bucket,
                            size = String.format(Locale.getDefault(), "%.1f MB", sizeBytes / (1024.0 * 1024.0)),
                            isVideo = false,
                            isTrash = true,
                            retentionDaysLeft = daysLeft
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }

        val videoProjection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_EXPIRES
        )

        try {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                videoProjection,
                queryArgs,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val modCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val expiresCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_EXPIRES)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "Video"
                    val modMillis = if (modCol != -1) cursor.getLong(modCol) * 1000L else System.currentTimeMillis()
                    val durMs = if (durCol != -1) cursor.getLong(durCol) else 0L
                    val sizeBytes = if (sizeCol != -1) cursor.getLong(sizeCol) else 0L
                    val bucket = if (bucketCol != -1) cursor.getString(bucketCol) ?: "Trash" else "Trash"
                    val expiresSec = if (expiresCol != -1) cursor.getLong(expiresCol) else 0L
                    val daysLeft = if (expiresSec > 0) {
                        ((expiresSec * 1000L - System.currentTimeMillis()) / 86_400_000L).toInt().coerceIn(1, 30)
                    } else 30

                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    trashedList.add(
                        modMillis to MediaItem(
                            id = uri.toString(),
                            title = name,
                            url = uri.toString(),
                            date = "",
                            groupDate = "Trash",
                            location = bucket,
                            size = String.format(Locale.getDefault(), "%.1f MB", sizeBytes / (1024.0 * 1024.0)),
                            isVideo = true,
                            duration = formatDuration(durMs),
                            isTrash = true,
                            retentionDaysLeft = daysLeft
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }

        trashedList.sortByDescending { it.first }
        return trashedList.map { it.second }
    }

    fun fetchDeviceAlbums(context: Context): List<AlbumItem> {
        val media = fetchDeviceMedia(context)
        if (media.isEmpty()) return emptyList()

        val grouped = media.groupBy { it.location }
        val albums = mutableListOf<AlbumItem>()

        grouped.forEach { (bucketName, items) ->
            val firstItem = items.firstOrNull()
            if (firstItem != null) {
                val hasVideo = items.any { it.isVideo }
                albums.add(
                    AlbumItem(
                        id = bucketName,
                        title = bucketName,
                        coverUrl = firstItem.url,
                        itemCount = items.size,
                        type = bucketName.lowercase(Locale.getDefault()),
                        isVideo = hasVideo
                    )
                )
            }
        }

        return albums.sortedByDescending { it.itemCount }
    }

    private fun getRelativeDateString(timeMillis: Long): String {
        val targetCalendar = Calendar.getInstance().apply { timeInMillis = timeMillis }
        val todayCalendar = Calendar.getInstance()
        val yesterdayCalendar = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

        return when {
            isSameDay(targetCalendar, todayCalendar) -> "Today"
            isSameDay(targetCalendar, yesterdayCalendar) -> "Yesterday"
            else -> SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(Date(timeMillis))
        }
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    private fun formatDuration(durationMs: Long): String {
        val seconds = (durationMs / 1000) % 60
        val minutes = (durationMs / (1000 * 60)) % 60
        val hours = durationMs / (1000 * 60 * 60)

        return if (hours > 0) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
        }
    }
}
