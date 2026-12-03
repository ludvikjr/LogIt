package com.logit.app.export

/**
 * Hands an exported file to the system share menu (011 research R9). Implementations write the
 * file to the cache `exports/` directory after emptying it, so an export never lingers on the
 * device longer than until the next one (constitution III).
 */
interface FileSharer {
    /**
     * Returns false when the file could not be written or the share menu not opened. [onShared] is
     * called later on the main thread when the share menu reports that the file was sent or saved
     * (011 FR-016); closing the menu without a choice never calls it.
     */
    suspend fun share(fileName: String, mimeType: String, bytes: ByteArray, onShared: () -> Unit): Boolean
}

/** Used in tests and previews; sharing is not available. */
object UnsupportedFileSharer : FileSharer {
    override suspend fun share(fileName: String, mimeType: String, bytes: ByteArray, onShared: () -> Unit) = false
}
