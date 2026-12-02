package com.logit.app.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Writes the export to `cacheDir/exports/` (emptied first) and opens the system share menu through
 * the `FileProvider` `${applicationId}.exports` (011 research R9, `res/xml/export_paths.xml`).
 */
class AndroidFileSharer(private val context: Context) : FileSharer {

    override suspend fun share(fileName: String, mimeType: String, bytes: ByteArray): Boolean = runCatching {
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports")
            dir.deleteRecursively()
            dir.mkdirs()
            File(dir, fileName).apply { writeBytes(bytes) }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.exports", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, null).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        withContext(Dispatchers.Main) { context.startActivity(chooser) }
        true
    }.getOrDefault(false)
}
