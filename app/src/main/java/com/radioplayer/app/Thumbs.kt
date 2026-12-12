package com.radioplayer.app

import android.graphics.Bitmap
import android.media.ThumbnailUtils
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import android.widget.ImageView
import java.io.File
import java.util.concurrent.Executors

/** Miniaturas perezosas: 1 hilo, caché LRU pequeña, se omiten al desplazar rápido. */
object Thumbs {
    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 12).toInt().coerceAtMost(24 * 1024 * 1024)) {
        override fun sizeOf(k: String, v: Bitmap) = v.byteCount
    }
    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    /** big = tarjetas grandes (pocas columnas): miniatura de mayor resolución. */
    fun load(path: String, iv: ImageView, big: Boolean = false) {
        iv.tag = path
        val key = if (big) "$path#L" else path
        val hit = cache.get(key)
        if (hit != null) { iv.setImageBitmap(hit); return }
        iv.setImageDrawable(null)
        exec.execute {
            if (iv.tag != path) return@execute          // la vista ya se reciclo
            val bmp = try {
                if (Build.VERSION.SDK_INT >= 29) ThumbnailUtils.createVideoThumbnail(File(path), if (big) Size(800, 450) else Size(360, 203), null)
                else @Suppress("DEPRECATION") ThumbnailUtils.createVideoThumbnail(path, MediaStore.Video.Thumbnails.MINI_KIND)
            } catch (e: Throwable) { null }
            if (bmp != null) {
                cache.put(key, bmp)
                main.post { if (iv.tag == path) iv.setImageBitmap(bmp) }
            }
        }
    }
}
