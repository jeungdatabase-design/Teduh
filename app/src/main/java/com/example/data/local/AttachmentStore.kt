package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * App-private attachment store populated exclusively via Android's zero-permission Photo Picker.
 * Downscales images to max 1280px JPEG (82%) and enforces strict basename validation.
 */
object AttachmentStore {
    const val SCHEME_PREFIX = "teduh-img://"
    private const val DIR_NAME = "attachments"
    private const val MAX_DIM_PX = 1280
    private val safeNameRegex = Regex("^[a-zA-Z0-9_-]+\\.jpg$")

    private val bitmapCache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private fun attachmentsDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    suspend fun importFromUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.applicationContext.contentResolver
            // 1. Read bounds first to avoid decoding huge raw photos into memory
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: throw IllegalStateException("Tidak bisa membuka gambar.")

            val maxSide = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSide / (sampleSize * 2) >= MAX_DIM_PX) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: throw IllegalStateException("Gagal membaca berkas gambar.")

            val scaled = scaleDownIfNeeded(raw, MAX_DIM_PX)
            val filename = "${UUID.randomUUID().toString().replace("-", "")}.jpg"
            val outFile = File(attachmentsDir(context), filename)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            if (scaled !== raw) raw.recycle()
            bitmapCache.put(filename, scaled)
            filename
        }
    }

    suspend fun loadBitmap(context: Context, rawFilename: String): Bitmap? = withContext(Dispatchers.IO) {
        val name = rawFilename.removePrefix(SCHEME_PREFIX).trim()
        if (!safeNameRegex.matches(name)) return@withContext null
        bitmapCache.get(name)?.let { if (!it.isRecycled) return@withContext it }

        val dir = attachmentsDir(context).canonicalFile
        val file = File(dir, name).canonicalFile
        if (file.parentFile != dir || !file.exists()) return@withContext null

        val bmp = BitmapFactory.decodeFile(file.absolutePath)
        if (bmp != null) bitmapCache.put(name, bmp)
        bmp
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = max(w, h)
        if (longest <= maxDim) return src
        val ratio = maxDim.toFloat() / longest.toFloat()
        val nw = (w * ratio).roundToInt().coerceAtLeast(1)
        val nh = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }
}
