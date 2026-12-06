package com.uv.picnexa

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.uv.picnexa.data.media.LocalGalleryStore
import dagger.hilt.android.HiltAndroidApp

/**
 * PICNEXA Application Class
 *
 * Entry point for Hilt dependency injection, Coil caching, and background media preloading.
 */
@HiltAndroidApp
class PicnexaApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        // Preload device media & warm thumbnail cache before the first screen renders
        LocalGalleryStore.preloadAsync(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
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
