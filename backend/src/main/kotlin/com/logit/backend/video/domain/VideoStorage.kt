package com.logit.backend.video.domain

import com.logit.backend.common.config.LogItProperties
import org.springframework.core.io.FileSystemResource
import org.springframework.core.io.Resource
import org.springframework.stereotype.Component
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID

/** Where video files and thumbnails are kept (010 research R1). Keys never contain user input. */
interface VideoStorage {
    /** Stores [content] under a key of the video; returns the key and the number of bytes written. */
    fun save(videoId: UUID, kind: String, content: InputStream): Pair<String, Long>

    fun open(key: String): Resource?

    fun delete(key: String)
}

/** Keeps the files in the folder `logit.videos.dir` (a volume in production). */
@Component
class FileVideoStorage(properties: LogItProperties) : VideoStorage {
    private val root: Path = Path.of(properties.videos.dir).toAbsolutePath().normalize()

    override fun save(videoId: UUID, kind: String, content: InputStream): Pair<String, Long> {
        require(kind == "video" || kind == "thumbnail")
        val key = "$videoId-$kind"
        Files.createDirectories(root)
        val temp = Files.createTempFile(root, "upload-", ".part")
        try {
            val bytes = content.use { Files.copy(it, temp, StandardCopyOption.REPLACE_EXISTING) }
            Files.move(temp, root.resolve(key), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            return key to bytes
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    override fun open(key: String): Resource? = resolve(key)?.takeIf(Files::isRegularFile)?.let(::FileSystemResource)

    override fun delete(key: String) {
        resolve(key)?.let(Files::deleteIfExists)
    }

    private fun resolve(key: String): Path? = root.resolve(key).normalize().takeIf { it.parent == root }
}
