package com.logit.app.export

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

/**
 * Writes the export to `Caches/exports/` (emptied first) and presents `UIActivityViewController`
 * from the top view controller (011 research R9); on iPad it is anchored to that controller's view.
 */
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
class IosFileSharer : FileSharer {

    override suspend fun share(fileName: String, mimeType: String, bytes: ByteArray): Boolean = runCatching {
        val caches = NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).first() as String
        val dir = "$caches/exports"
        withContext(Dispatchers.Default) {
            NSFileManager.defaultManager.removeItemAtPath(dir, null)
            NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
            SystemFileSystem.sink(Path("$dir/$fileName")).buffered().use { it.write(bytes) }
        }
        withContext(Dispatchers.Main) {
            val presenter = top() ?: return@withContext false
            val controller = UIActivityViewController(listOf(NSURL.fileURLWithPath("$dir/$fileName")), null)
            controller.popoverPresentationController?.sourceView = presenter.view
            presenter.presentViewController(controller, animated = true, completion = null)
            true
        }
    }.getOrDefault(false)

    private fun top(): UIViewController? {
        var vc = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (vc?.presentedViewController != null) vc = vc.presentedViewController
        return vc
    }
}
