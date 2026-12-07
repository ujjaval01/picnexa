package com.uv.picnexa.data.media

import android.content.Context
import coil.decode.VideoFrameDecoder
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Local-only, in-memory reactive store for gallery media, favorites, and Recently Deleted / Trash.
 * Keeps all operations on-device without requiring cloud sync or login.
 */
object LocalGalleryStore {

    data class TrashedRecord(
        val item: MediaItem,
        val originalIndex: Int
    )

    private val _activeMedia = MutableStateFlow<List<MediaItem>>(emptyList())
    val activeMedia: StateFlow<List<MediaItem>> = _activeMedia.asStateFlow()

    private val _trashMedia = MutableStateFlow<List<MediaItem>>(emptyList())
    val trashMedia: StateFlow<List<MediaItem>> = _trashMedia.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var initializedWithDeviceMedia = false
    private var initialized = false
    @Volatile
    private var isLoading = false

    fun ensureInitialized(context: Context, forceRefresh: Boolean = false) {
        preloadAsync(context, forceRefresh)
    }

    suspend fun refreshMedia(context: Context) {
        val appContext = context.applicationContext
        val hasPermission = DeviceMediaFetcher.hasMediaPermission(appContext)
        if (!hasPermission) {
            _activeMedia.value = emptyList()
            _trashMedia.value = emptyList()
            initializedWithDeviceMedia = false
            initialized = true
            return
        }
        isLoading = true
        try {
            withContext(Dispatchers.IO) {
                val source = DeviceMediaFetcher.fetchDeviceMedia(appContext)
                initializedWithDeviceMedia = source.isNotEmpty()
                val trashedIds = _trashMedia.value.map { it.id }.toSet()
                val active = source.filter { !it.isTrash && !it.isVault && it.id !in trashedIds }
                _activeMedia.value = active
                _trashMedia.value = DeviceMediaFetcher.fetchTrashedDeviceMedia(appContext)
                initialized = true
                prewarmThumbnails(appContext, active)
            }
        } finally {
            isLoading = false
        }
    }

    fun preloadAsync(context: Context, forceRefresh: Boolean = false) {
        val appContext = context.applicationContext
        val hasPermission = DeviceMediaFetcher.hasMediaPermission(appContext)
        if (initialized && !forceRefresh && (initializedWithDeviceMedia || !hasPermission)) {
            return
        }
        if (isLoading && !forceRefresh) return

        // Do not show fake/sample media when storage permission is not granted
        if (!hasPermission) {
            _activeMedia.value = emptyList()
            _trashMedia.value = emptyList()
            initializedWithDeviceMedia = false
            initialized = true
            return
        }

        isLoading = true
        scope.launch {
            try {
                val source = if (hasPermission) {
                    DeviceMediaFetcher.fetchDeviceMedia(appContext)
                } else {
                    emptyList()
                }
                initializedWithDeviceMedia = hasPermission && source.isNotEmpty()

                val trashedIds = _trashMedia.value.map { it.id }.toSet()
                val active = source.filter { !it.isTrash && !it.isVault && it.id !in trashedIds }
                _activeMedia.value = active
                if (hasPermission && initializedWithDeviceMedia) {
                    val realTrashed = DeviceMediaFetcher.fetchTrashedDeviceMedia(appContext)
                    _trashMedia.value = realTrashed
                } else if (!initialized) {
                    _trashMedia.value = source.filter { it.isTrash || it.isDuplicate || it.isBlurry }
                }
                initialized = true
                prewarmThumbnails(appContext, active)
            } finally {
                isLoading = false
            }
        }
    }

    private fun prewarmThumbnails(context: Context, items: List<MediaItem>) {
        val loader = context.imageLoader
        items.take(30).forEach { media ->
            val requestBuilder = ImageRequest.Builder(context)
                .data(media.url)
                .size(320, 320)
            if (media.isVideo) {
                requestBuilder.decoderFactory(VideoFrameDecoder.Factory())
            }
            loader.enqueue(requestBuilder.build())
        }
    }

    fun toggleFavorite(mediaId: String) {
        _activeMedia.update { list ->
            list.map { item ->
                if (item.id == mediaId) item.copy(isFavorite = !item.isFavorite) else item
            }
        }
        _trashMedia.update { list ->
            list.map { item ->
                if (item.id == mediaId) item.copy(isFavorite = !item.isFavorite) else item
            }
        }
    }

    fun setFavoriteForIds(mediaIds: Set<String>, isFavorite: Boolean) {
        if (mediaIds.isEmpty()) return
        _activeMedia.update { list ->
            list.map { item ->
                if (item.id in mediaIds) item.copy(isFavorite = isFavorite) else item
            }
        }
        _trashMedia.update { list ->
            list.map { item ->
                if (item.id in mediaIds) item.copy(isFavorite = isFavorite) else item
            }
        }
    }

    fun moveMultipleToTrash(mediaIds: Set<String>) {
        if (mediaIds.isEmpty()) return
        val toTrash = _activeMedia.value.filter { it.id in mediaIds }
        if (toTrash.isEmpty()) return

        _activeMedia.update { list -> list.filterNot { it.id in mediaIds } }
        _trashMedia.update { currentTrash ->
            val trashedCopies = toTrash.map { it.copy(isTrash = true, retentionDaysLeft = 30) }
            trashedCopies + currentTrash.filterNot { it.id in mediaIds }
        }
    }

    /**
     * Moves [mediaId] to Trash storage and returns a [TrashedRecord] with its exact original index
     * so an Undo action can restore it to the exact same position in the gallery.
     */
    fun moveToTrash(mediaId: String): TrashedRecord? {
        val currentList = _activeMedia.value
        val index = currentList.indexOfFirst { it.id == mediaId }
        if (index == -1) return null

        val target = currentList[index]
        _activeMedia.value = currentList.toMutableList().apply { removeAt(index) }
        _trashMedia.update { currentTrash ->
            listOf(target.copy(isTrash = true, retentionDaysLeft = 30)) +
                currentTrash.filterNot { it.id == mediaId }
        }
        return TrashedRecord(item = target, originalIndex = index)
    }

    /**
     * Restores a previously trashed photo back to its exact original position in [activeMedia].
     * Returns the index where it was restored.
     */
    fun restoreFromTrash(record: TrashedRecord): Int {
        _trashMedia.update { list -> list.filterNot { it.id == record.item.id } }

        var restoredIndex = 0
        _activeMedia.update { currentList ->
            val mutable = currentList.filterNot { it.id == record.item.id }.toMutableList()
            val targetIndex = record.originalIndex.coerceIn(0, mutable.size)
            mutable.add(targetIndex, record.item.copy(isTrash = false))
            restoredIndex = targetIndex
            mutable
        }
        return restoredIndex
    }

    fun restoreFromTrash(mediaId: String) {
        val target = _trashMedia.value.firstOrNull { it.id == mediaId } ?: return
        _trashMedia.update { list -> list.filterNot { it.id == mediaId } }
        _activeMedia.update { current ->
            if (current.any { it.id == mediaId }) current else listOf(target.copy(isTrash = false)) + current
        }
    }

    fun restoreItemsFromTrash(mediaIds: Set<String>) {
        if (mediaIds.isEmpty()) return
        val toRestore = _trashMedia.value.filter { it.id in mediaIds }.map { it.copy(isTrash = false) }
        _trashMedia.update { list -> list.filterNot { it.id in mediaIds } }
        _activeMedia.update { current ->
            val existingIds = current.map { it.id }.toSet()
            toRestore.filterNot { it.id in existingIds } + current
        }
    }

    fun deletePermanently(mediaIds: Set<String>) {
        if (mediaIds.isEmpty()) return
        _trashMedia.update { list -> list.filterNot { it.id in mediaIds } }
    }

    fun restoreAllFromTrash() {
        val toRestore = _trashMedia.value.map { it.copy(isTrash = false) }
        _trashMedia.value = emptyList()
        _activeMedia.update { current ->
            val existingIds = current.map { it.id }.toSet()
            current + toRestore.filterNot { it.id in existingIds }
        }
    }

    fun emptyTrash() {
        _trashMedia.value = emptyList()
    }
}
