package com.zeni.app.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Reads and writes backup files through Storage Access Framework URIs only.
 * No broad storage permission is requested or used.
 */
class AndroidBackupFileStorage(
    context: Context,
) : BackupFileStorage {

    private val resolver = context.applicationContext.contentResolver

    override suspend fun write(location: String, content: String) = withContext(Dispatchers.IO) {
        val uri = Uri.parse(location)
        val stream = resolver.openOutputStream(uri, "w")
            ?: throw IOException("Zeni cannot write to the selected location.")
        stream.use { output ->
            output.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(content)
                writer.flush()
            }
        }
    }

    override suspend fun read(location: String): String = withContext(Dispatchers.IO) {
        val uri = Uri.parse(location)
        val stream = resolver.openInputStream(uri)
            ?: throw IOException("Zeni cannot read the selected backup file.")
        stream.use { input ->
            input.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }

    override fun displayName(location: String): String? {
        val uri = Uri.parse(location)
        val cursor = resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        ) ?: return uri.lastPathSegment

        return cursor.use { result ->
            val nameIndex = result.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && result.moveToFirst()) result.getString(nameIndex) else uri.lastPathSegment
        }
    }
}
