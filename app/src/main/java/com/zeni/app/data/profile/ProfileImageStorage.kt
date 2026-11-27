package com.zeni.app.data.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil
import kotlin.math.max

/** Local, app-private storage for the optional profile photograph. */
interface ProfileImageStorage {
    /** Copies and normalises the picked image, returning a persistent internal path. */
    suspend fun save(uri: Uri): String?

    /** Deletes a stored image. Paths outside the app-private profile folder are ignored. */
    suspend fun remove(path: String?)

    /** Decodes a display-sized bitmap; returns null when the file is missing or unreadable. */
    fun load(path: String?, maxDimension: Int = 256): ImageBitmap?
}

class AndroidProfileImageStorage(
    context: Context,
) : ProfileImageStorage {

    private val appContext = context.applicationContext
    private val directory = File(appContext.filesDir, "profile")
    private val finalFile = File(directory, "avatar.jpg")
    private val sourceFile = File(directory, "avatar_source.tmp")

    init {
        directory.mkdirs()
    }

    override suspend fun save(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val input = appContext.contentResolver.openInputStream(uri) ?: return@withContext null
            sourceFile.parentFile?.mkdirs()
            input.use { source -> FileOutputStream(sourceFile).use { source.copyTo(it) } }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                sourceFile.delete()
                return@withContext null
            }

            val longestSide = max(bounds.outWidth, bounds.outHeight)
            val options = BitmapFactory.Options().apply {
                inSampleSize = max(1, ceil(longestSide / MAX_STORED_DIMENSION.toDouble()).toInt())
            }
            var bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath, options)
                ?: return@withContext null
            bitmap = rotateAccordingToExif(bitmap)

            FileOutputStream(finalFile).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
            }
            finalFile.absolutePath
        } catch (_: Exception) {
            null
        } finally {
            sourceFile.delete()
        }
    }

    override suspend fun remove(path: String?) = withContext(Dispatchers.IO) {
        val target = path ?: return@withContext
        if (target == finalFile.absolutePath || target.startsWith(directory.absolutePath + File.separator)) {
            runCatching { File(target).delete() }
        }
    }

    override fun load(path: String?, maxDimension: Int): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val longestSide = max(bounds.outWidth, bounds.outHeight)
            val options = BitmapFactory.Options().apply {
                inSampleSize = max(1, ceil(longestSide / maxDimension.toDouble()).toInt())
            }
            BitmapFactory.decodeFile(path, options)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    private fun rotateAccordingToExif(source: Bitmap): Bitmap {
        val orientation = ExifInterface(sourceFile.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return source
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private companion object {
        const val MAX_STORED_DIMENSION = 1024
    }
}
