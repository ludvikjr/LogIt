package com.logit.backend.video.domain

import com.logit.backend.video.persistence.ExerciseVideoRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration

/**
 * Daily retention of exercise videos (010 research R3, R4, R7; FR-022): files of videos reviewed 90
 * days ago, or never reviewed and saved 90 days ago, are deleted and the row is kept with
 * `deleted_at`; videos never attached and attached videos still pending 24 hours later are removed.
 */
@Component
class VideoRetentionJob(
    private val videos: ExerciseVideoRepository,
    private val service: VideoService,
    private val storage: VideoStorage,
    private val clock: Clock,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(cron = "0 45 3 * * *", zone = "UTC")
    @Transactional
    fun run() {
        val now = clock.instant()
        val expired = videos.dueForDeletion(now.minus(RETENTION))
        expired.forEach { video ->
            video.storageKey?.let(storage::delete)
            video.thumbnailKey?.let(storage::delete)
            video.deletedAt = now
        }
        val abandoned = videos.findByLogExerciseIdIsNullAndCreatedAtBefore(now.minus(UNFINISHED)) +
            videos.pendingOfLogsSavedBefore(now.minus(UNFINISHED))
        abandoned.forEach(service::remove)
        log.info("Video retention deleted {} expired and {} unfinished videos", expired.size, abandoned.size)
    }

    companion object {
        val RETENTION: Duration = Duration.ofDays(90)
        val UNFINISHED: Duration = Duration.ofHours(24)
    }
}
