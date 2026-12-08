package com.uv.picnexa

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.uv.picnexa.data.media.LocalGalleryStore
import com.uv.picnexa.domain.vault.repository.VaultRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * PICNEXA Application Class
 *
 * Entry point for Hilt dependency injection, Coil caching, and background media preloading.
 */
@HiltAndroidApp
class PicnexaApplication : Application(), ImageLoaderFactory {

    @Inject
    lateinit var vaultRepository: VaultRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Preload device media & warm thumbnail cache before the first screen renders
        LocalGalleryStore.preloadAsync(this)
        // Clean up any orphaned .tmp files from interrupted vault imports
        appScope.launch {
            vaultRepository.cleanupOrphanedTempFiles()
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())

//                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(150L * 1024 * 1024)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(120)
            .build()
    }
}
