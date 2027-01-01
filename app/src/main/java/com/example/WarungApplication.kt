package com.example

import android.app.Application
import android.graphics.Bitmap
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.size.Precision

/**
 * Konfigurasi Coil global untuk rendering gambar resolusi tinggi (xxxhdpi) dengan warna 32-bit penuh.
 */
class WarungApplication : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .allowRgb565(false)
        .bitmapConfig(Bitmap.Config.ARGB_8888)
        .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        .precision(Precision.INEXACT)
        .crossfade(120)
        .memoryCache {
            MemoryCache.Builder(this)
                .maxSizePercent(0.25)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("warung_image_cache"))
                .maxSizeBytes(50L * 1024L * 1024L)
                .build()
        }
        .build()
}
