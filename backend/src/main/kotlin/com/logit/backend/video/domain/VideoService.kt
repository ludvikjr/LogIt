package com.logit.backend.video.domain

import com.logit.backend.auth.persistence.AccountStatus
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.block.domain.CoachClientAccess
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.common.api.ValidationException
import com.logit.backend.common.config.LogItProperties
import com.logit.backend.log.persistence.WorkoutLogExerciseRepository
import com.logit.backend.video.api.LoggedVideoInput
import com.logit.backend.video.api.ReviewInput
import com.logit.backend.video.api.VideoDto
import com.logit.backend.video.api.VideoInput
import com.logit.backend.video.api.VideoReviewDto
import com.logit.backend.video.persistence.ExerciseVideo
import com.logit.backend.video.persistence.ExerciseVideoRepository
import com.logit.backend.video.persistence.VideoStatus
import java.time.Clock
import java.util.UUID
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile

/** Called when an attached video finishes uploading, so that its log awaits review (010 FR-009). */
fun interface VideoUploadListener {
    fun uploaded(logExerciseId: UUID)
}

/**
 * Exercise videos of the client (UC08; 010 research R1 – R4): created before the upload, uploaded
 * with a thumbnail, removed before the save and attached by the saved log. Ids come from the app, so
 * every call can be repeated.
 */
@Service
class VideoService(
    private val videos: ExerciseVideoRepository,
    private val storage: VideoStorage,
    private val tokens: VideoTokens,
    private val properties: LogItProperties,
    private val listeners: List<VideoUploadListener>,
    private val access: CoachClientAccess,
    private val users: UserAccountRepository,
    private val logExercises: WorkoutLogExerciseRepository,
    private val clock: Clock,
) {
    @Transactional
    fun create(user: UserAccount, input: VideoInput): VideoDto {
        videos.findByIdOrNull(input.id)?.let { existing ->
            if (existing.clientId != user.id) throw notFound()
            return dto(existing, user.id)
        }
        val errors = buildList {
            if (input.setNumber < 1) add(FieldError("setNumber", ProblemCode.VALUE_OUT_OF_RANGE))
            if (input.durationSeconds < 1) add(FieldError("durationSeconds", ProblemCode.VALUE_OUT_OF_RANGE))
            if (input.durationSeconds > MAX_SECONDS) add(FieldError("durationSeconds", ProblemCode.VIDEO_TOO_LONG))
        }
        if (errors.isNotEmpty()) throw ValidationException(errors)
        val video = ExerciseVideo(input.id, user.id, input.setNumber, input.durationSeconds, clock.instant())
        videos.insert(video)
        return dto(video, user.id)
    }

    @Transactional
    fun upload(user: UserAccount, videoId: UUID, file: MultipartFile, thumbnail: MultipartFile): VideoDto {
        val video = own(user, videoId)
        if (video.status == VideoStatus.UPLOADED) return dto(video, user.id)
        if (file.isEmpty || file.size > properties.videos.maxBytes) {
            throw ApiException(HttpStatus.CONTENT_TOO_LARGE, ProblemCode.VIDEO_TOO_LARGE)
        }
        val (videoKey, size) = storage.save(video.id, "video", file.inputStream)
        val (thumbKey, _) = storage.save(video.id, "thumbnail", thumbnail.inputStream)
        video.storageKey = videoKey
        video.thumbnailKey = thumbKey
        video.sizeBytes = size
        video.status = VideoStatus.UPLOADED
        video.uploadedAt = clock.instant()
        video.logExerciseId?.let { id -> listeners.forEach { it.uploaded(id) } }
        return dto(video, user.id)
    }

    /** Removes a video before the workout is saved (5a) or of a discarded workout (FR-019). */
    @Transactional
    fun delete(user: UserAccount, videoId: UUID) {
        val video = videos.findByIdOrNull(videoId) ?: return
        if (video.clientId != user.id) throw notFound()
        if (video.logExerciseId != null) throw ApiException(HttpStatus.CONFLICT, ProblemCode.VIDEO_ATTACHED)
        remove(video)
    }

    /**
     * Attaches the videos listed for a logged exercise (research R3); [field] names the input path for
     * validation errors. A coach logging for a client cannot attach videos (spec, Edge Cases).
     */
    @Transactional
    fun attach(clientId: UUID, byCoach: Boolean, logExerciseId: UUID, inputs: List<LoggedVideoInput>, field: String) {
        if (inputs.isEmpty()) return
        if (byCoach) throw ValidationException(listOf(FieldError(field, ProblemCode.VIDEOS_NOT_ALLOWED)))
        val found = videos.findByIdInAndClientId(inputs.map { it.id }, clientId).associateBy { it.id }
        val errors = inputs.mapIndexedNotNull { i, input ->
            val video = found[input.id]
            when {
                video == null || (video.logExerciseId != null && video.logExerciseId != logExerciseId) -> FieldError("$field[$i]", ProblemCode.VIDEO_UNKNOWN)
                input.setNumber < 1 -> FieldError("$field[$i].setNumber", ProblemCode.VALUE_OUT_OF_RANGE)
                else -> null
            }
        }
        if (errors.isNotEmpty()) throw ValidationException(errors)
        inputs.forEach { input -> found.getValue(input.id).apply { this.logExerciseId = logExerciseId; setNumber = input.setNumber } }
    }

    /**
     * The coach's review of a video of an active client (UC05 6; research R6): one per video,
     * idempotent by the review id; the overall feedback of `007` is not blocked by unreviewed videos.
     */
    @Transactional
    fun review(coach: UserAccount, videoId: UUID, input: ReviewInput): VideoDto {
        val video = videos.findByIdOrNull(videoId)?.takeIf { it.logExerciseId != null && it.status == VideoStatus.UPLOADED } ?: throw notFound()
        access.client(coach, video.clientId).takeIf { it.id != coach.id } ?: throw notFound()
        if (video.reviewId == input.id) return dto(video, coach.id)
        if (video.reviewId != null) throw ApiException(HttpStatus.CONFLICT, ProblemCode.ALREADY_REVIEWED)
        val text = input.text.trim()
        if (text.isEmpty()) throw ValidationException(listOf(FieldError("text", ProblemCode.VALUE_OUT_OF_RANGE)))
        if (text.length > REVIEW_MAX) throw ValidationException(listOf(FieldError("text", ProblemCode.VALUE_OUT_OF_RANGE)))
        video.reviewId = input.id
        video.reviewText = text
        video.reviewedBy = coach.id
        video.reviewedAt = clock.instant()
        return dto(video, coach.id)
    }

    /**
     * A video the [viewerId] may play (research R5): their own, or attached to a log of a client they
     * actively coach; null otherwise.
     */
    @Transactional(readOnly = true)
    fun playable(videoId: UUID, viewerId: UUID): ExerciseVideo? {
        val video = videos.findByIdOrNull(videoId) ?: return null
        if (video.clientId == viewerId) return video
        if (video.logExerciseId == null) return null
        val client = users.findByIdAndCoachId(video.clientId, viewerId) ?: return null
        return video.takeIf { client.status == AccountStatus.ACTIVE }
    }

    /** A sent review of a video for the client's recent activity. */
    data class SentReview(val logId: UUID, val coachId: UUID, val reviewedAt: java.time.Instant, val seen: Boolean)

    /** The client's latest video reviews (FR-016). */
    @Transactional(readOnly = true)
    fun latestReviews(clientId: UUID): List<SentReview> {
        val reviewed = videos.findTop5ByClientIdAndReviewedAtIsNotNullOrderByReviewedAtDesc(clientId)
        if (reviewed.isEmpty()) return emptyList()
        val logOf = logExercises.findAllById(reviewed.mapNotNull { it.logExerciseId }).associate { it.id to it.logId }
        return reviewed.mapNotNull { v ->
            logOf[v.logExerciseId]?.let { SentReview(it, v.reviewedBy!!, v.reviewedAt!!, v.reviewSeenAt != null) }
        }
    }

    /** How many of [ids] of the client are uploaded (the review rule at save time, FR-009). */
    @Transactional(readOnly = true)
    fun uploadedCount(clientId: UUID, ids: Collection<UUID>): Int =
        if (ids.isEmpty()) 0 else videos.findByIdInAndClientId(ids, clientId).count { it.status == VideoStatus.UPLOADED }

    /** Videos of logged exercises with playback URLs for [viewerId], by logged exercise (research R5). */
    @Transactional(readOnly = true)
    fun forExercises(logExerciseIds: Collection<UUID>, viewerId: UUID): Map<UUID, List<VideoDto>> {
        if (logExerciseIds.isEmpty()) return emptyMap()
        return videos.findByLogExerciseIdIn(logExerciseIds)
            .sortedWith(compareBy({ it.setNumber }, { it.createdAt }))
            .groupBy({ it.logExerciseId!! }, { dto(it, viewerId) })
    }

    fun dto(video: ExerciseVideo, viewerId: UUID): VideoDto {
        val available = video.available
        return VideoDto(
            id = video.id,
            setNumber = video.setNumber,
            durationSeconds = video.durationSeconds,
            status = video.status.name,
            available = available,
            uploadedAt = video.uploadedAt,
            streamUrl = if (available) tokens.streamUrl(video.id, viewerId) else null,
            thumbnailUrl = if (available) tokens.thumbnailUrl(video.id, viewerId) else null,
            review = video.reviewText?.let { VideoReviewDto(it, video.reviewedAt!!) },
        )
    }

    /** Deletes the files and the row (research R3, R4). */
    fun remove(video: ExerciseVideo) {
        video.storageKey?.let(storage::delete)
        video.thumbnailKey?.let(storage::delete)
        videos.deleteVideo(video.id)
    }

    private fun own(user: UserAccount, videoId: UUID): ExerciseVideo =
        videos.findByIdOrNull(videoId)?.takeIf { it.clientId == user.id } ?: throw notFound()

    private fun notFound() = ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)

    companion object {
        /** UC08 limit (spec, Clarifications). */
        const val MAX_SECONDS = 180
        const val REVIEW_MAX = 1000
    }
}
