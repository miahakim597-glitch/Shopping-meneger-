package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PhotoStorageHelper {
    private const val PHOTOS_DIR = "photos"
    private const val MAX_DIM_PX = 1280

    suspend fun copyUriToInternalStorage(
        context: Context,
        sourceUri: Uri,
        prefix: String,
    ): String? = withContext(Dispatchers.IO) {
        try {
            val safePrefix = prefix.replace(Regex("[^a-zA-Z0-9_]"), "_").take(24).ifBlank { "img" }
            val dir = File(context.filesDir, PHOTOS_DIR).apply { mkdirs() }
            val dest = File(dir, "${safePrefix}_${System.currentTimeMillis()}.jpg")

            val savedBitmap = decodeScaledBitmap(context, sourceUri, MAX_DIM_PX)
            if (savedBitmap != null) {
                FileOutputStream(dest).use { out ->
                    savedBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
                savedBitmap.recycle()
            } else {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                } ?: return@withContext null
            }

            if (dest.exists() && dest.length() > 0L) {
                Uri.fromFile(dest).toString()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            var w = bounds.outWidth
            var h = bounds.outHeight
            while (w / sample > maxDim || h / sample > maxDim) {
                sample *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val maxSide = maxOf(decoded.width, decoded.height)
            if (maxSide <= maxDim) {
                decoded
            } else {
                val scale = maxDim.toFloat() / maxSide.toFloat()
                val matrix = Matrix().apply { postScale(scale, scale) }
                val resized = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (resized != decoded) decoded.recycle()
                resized
            }
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun deleteStoredPhoto(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        try {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                val path = uri.path ?: return
                val f = File(path)
                if (f.exists() && path.contains("/$PHOTOS_DIR/")) {
                    f.delete()
                }
            }
        } catch (_: Exception) {
            // Safe cleanup ignore
        }
    }
}
