package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object MediaStorageHelper {
    private const val TAG = "MediaStorageHelper"
    private const val MEDIA_DIR = "smartfruit_media"

    fun saveUriToInternalMedia(
        context: Context,
        shopId: String,
        uri: Uri,
        prefix: String
    ): String? {
        return try {
            val bitmap = decodeScaledBitmapFromUri(context, uri, 1024) ?: return null
            saveBitmapToInternalMedia(context, shopId, bitmap, prefix)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save URI to internal storage", e)
            null
        }
    }

    fun saveBitmapToInternalMedia(
        context: Context,
        shopId: String,
        bitmap: Bitmap,
        prefix: String
    ): String? {
        return try {
            val safeShop = shopId.ifBlank { "shared" }
            val dir = File(context.filesDir, "$MEDIA_DIR/$safeShop")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "${prefix}_${UUID.randomUUID().toString().take(8)}.jpg")
            val scaled = scaleBitmap(bitmap, 1024)
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            file.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save bitmap to internal storage", e)
            null
        }
    }

    fun decodeScaledBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? {
        return try {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null
            scaleBitmap(raw, maxDim)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode URI bitmap", e)
            null
        }
    }

    fun decodeBitmapFromPath(path: String?, maxDim: Int = 512): Bitmap? {
        if (path.isNullOrBlank()) return null
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            scaleBitmap(raw, maxDim)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode file bitmap", e)
            null
        }
    }

    fun scaleBitmap(source: Bitmap, maxDim: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDim && height <= maxDim) return source
        val ratio = width.toFloat() / height.toFloat()
        val targetW: Int
        val targetH: Int
        if (width >= height) {
            targetW = maxDim
            targetH = (maxDim / ratio).toInt().coerceAtLeast(1)
        } else {
            targetH = maxDim
            targetW = (maxDim * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    fun encodeBitmapToBase64(bitmap: Bitmap, maxDim: Int = 480, quality: Int = 68): String? {
        return try {
            val scaled = scaleBitmap(bitmap, maxDim)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encode bitmap to base64", e)
            null
        }
    }

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode base64 bitmap", e)
            null
        }
    }

    fun saveAudioUriToInternalMedia(
        context: Context,
        shopId: String,
        uri: Uri
    ): String? {
        return try {
            val safeShop = shopId.ifBlank { "shared" }
            val dir = File(context.filesDir, "$MEDIA_DIR/$safeShop/audio")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "aud_${UUID.randomUUID().toString().take(8)}.m4a")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    val copied = input.copyTo(output)
                    if (copied <= 0L || copied > 480_000L) {
                        file.delete()
                        return null
                    }
                }
            } ?: return null
            file.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save audio URI", e)
            null
        }
    }

    fun encodeFileToBase64(filePath: String?, maxBytes: Int = 480_000): String? {
        if (filePath.isNullOrBlank()) return null
        return try {
            val file = File(filePath)
            if (!file.exists() || file.length() <= 0L || file.length() > maxBytes) return null
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encode audio file", e)
            null
        }
    }

    fun materializeAudioFile(
        context: Context,
        messageId: String,
        mediaBase64: String?,
        mediaLocalPath: String?
    ): File? {
        if (!mediaLocalPath.isNullOrBlank()) {
            val local = File(mediaLocalPath)
            if (local.exists() && local.length() > 0L) return local
        }
        if (mediaBase64.isNullOrBlank()) return null
        return try {
            val cacheFile = File(context.cacheDir, "chat_aud_${messageId.ifBlank { "tmp" }}.m4a")
            if (!cacheFile.exists() || cacheFile.length() == 0L) {
                val bytes = Base64.decode(mediaBase64, Base64.DEFAULT)
                FileOutputStream(cacheFile).use { it.write(bytes) }
            }
            cacheFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to materialize audio file", e)
            null
        }
    }
}
