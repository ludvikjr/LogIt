package com.logit.app.export

/**
 * Hands an exported file to the system share menu (011 research R9). Implementations write the
 * file to the cache `exports/` directory after emptying it, so an export never lingers on the
 * device longer than until the next one (constitution III).
 */
interface FileSharer {
    /** Returns false when the file could not be written or the share menu not opened. */
    suspend fun share(fileName: String, mimeType: String, bytes: ByteArray): Boolean
}

/** Used in tests and previews; sharing is not available. */
object UnsupportedFileSharer : FileSharer {
    override suspend fun share(fileName: String, mimeType: String, bytes: ByteArray) = false
}
