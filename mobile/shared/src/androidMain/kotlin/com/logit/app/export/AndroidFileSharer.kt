package com.logit.app.export

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Writes the export to `cacheDir/exports/` (emptied first) and opens the system share menu through
 * the `FileProvider` `${applicationId}.exports` (011 research R9, `res/xml/export_paths.xml`).
 * The chooser reports the chosen target through a one-off broadcast, which is passed on as
 * `onShared` (FR-016); closing the chooser without a choice sends nothing.
 */
class AndroidFileSharer(private val context: Context) : FileSharer {
    private var receiver: BroadcastReceiver? = null

    override suspend fun share(fileName: String, mimeType: String, bytes: ByteArray, onShared: () -> Unit): Boolean = runCatching {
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
        withContext(Dispatchers.Main) {
            val chosen = Intent(ACTION_CHOSEN).setPackage(context.packageName)
            val callback = PendingIntent.getBroadcast(
                context, 0, chosen, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            listen(onShared)
            val chooser = Intent.createChooser(send, null, callback.intentSender)
                .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            context.startActivity(chooser)
        }
        true
    }.getOrDefault(false)

    /** Only the latest export is confirmed; an earlier chooser left open is no longer listened to. */
    private fun listen(onShared: () -> Unit) {
        receiver?.let { runCatching { context.unregisterReceiver(it) } }
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                context.unregisterReceiver(this)
                receiver = null
                onShared()
            }
        }.also {
            ContextCompat.registerReceiver(context, it, IntentFilter(ACTION_CHOSEN), ContextCompat.RECEIVER_NOT_EXPORTED)
        }
    }

    private companion object {
        const val ACTION_CHOSEN = "com.logit.app.export.CHOSEN"
    }
}
