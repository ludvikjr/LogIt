package com.logit.app.feedback

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.core.network.ApiResult
import com.logit.app.plan.LoadingViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** The workouts awaiting review for the coach's home card (007 FR-027). */
class ReviewCardViewModel(api: FeedbackApi) : LoadingViewModel<List<ReviewListItem>>({ api.reviews(waiting = true) })

data class InboxState(
    val tab: Int = 0,
    val waiting: List<ReviewListItem>? = null,
    val reviewed: List<ReviewListItem>? = null,
    val failed: Boolean = false,
)

/** "To review" with the waiting and the reviewed workouts (007 FR-002 – FR-005). */
class FeedbackInboxViewModel(private val api: FeedbackApi) : ViewModel() {
    private val _state = MutableStateFlow(InboxState())
    val state: StateFlow<InboxState> = _state.asStateFlow()

    fun select(tab: Int) = _state.update { it.copy(tab = tab) }

    fun refresh() {
        _state.update { it.copy(failed = false) }
        viewModelScope.launch {
            val waiting = api.reviews(waiting = true)
            val reviewed = api.reviews(waiting = false)
            if (waiting is ApiResult.Success && reviewed is ApiResult.Success) {
                _state.update { it.copy(waiting = waiting.value, reviewed = reviewed.value, failed = false) }
            } else {
                _state.update { it.copy(failed = true) }
            }
        }
    }
}

data class ReviewState(
    val review: WorkoutReview? = null,
    val loadFailed: Boolean = false,
    /** The exercise whose comment field is open (FR-011). */
    val replyTo: String? = null,
    val replyText: String = "",
    /** Comments that could not be sent, by logged exercise (FR-014). */
    val unsent: Map<String, CommentDraft> = emptyMap(),
    val sendingComment: String? = null,
    val feedbackText: String = "",
    val sendingFeedback: Boolean = false,
    val feedbackFailed: Boolean = false,
    /** Another device sent the feedback first (FR-020). */
    val alreadyReviewed: Boolean = false,
) {
    val reviewed: Boolean get() = review?.reviewed == true

    /** A change request of the workout is not answered yet (FR-017). */
    val pendingRequest: Boolean get() = review?.let { ReviewRules.hasPendingRequest(it) } == true

    /** Overall feedback needs text, no unsent comment and no pending change request (FR-017). */
    val canSendFeedback: Boolean
        get() = !reviewed && feedbackText.isNotBlank() && unsent.isEmpty() && !pendingRequest && !sendingFeedback && sendingComment == null
}

/**
 * The workout review (007 US1, US2, US5; research R3 – R5). A comment or the feedback is written to
 * the encrypted draft store with its id before it is sent and removed once the backend has it, so
 * a failed send survives closing the app and a retry never creates a second one (FR-014, FR-015,
 * FR-019, FR-020).
 */
@OptIn(ExperimentalUuidApi::class)
class WorkoutReviewViewModel(
    private val logId: String,
    private val api: FeedbackApi,
    private val drafts: FeedbackDraftStore,
    private val userId: String,
    private val now: () -> Instant = { Clock.System.now() },
) : ViewModel() {
    private val _state = MutableStateFlow(restored())
    val state: StateFlow<ReviewState> = _state.asStateFlow()

    private fun restored(): ReviewState {
        val d = drafts.drafts(userId, logId)
        return ReviewState(
            unsent = d.comments.associateBy { it.logExerciseId },
            feedbackText = d.feedback?.text.orEmpty(),
            feedbackFailed = d.feedback != null,
        )
    }

    fun time(): Instant = now()

    fun refresh() {
        _state.update { it.copy(loadFailed = false) }
        viewModelScope.launch {
            when (val result = api.review(logId)) {
                is ApiResult.Success -> _state.update { it.copy(review = result.value, loadFailed = false) }
                else -> _state.update { it.copy(loadFailed = true) }
            }
        }
    }

    // Exercise comments (FR-011 – FR-015)

    fun openReply(logExerciseId: String) = _state.update { it.copy(replyTo = logExerciseId, replyText = "") }

    fun setReply(text: String) = _state.update { it.copy(replyText = text.take(ReviewRules.TEXT_MAX)) }

    fun cancelReply() = _state.update { it.copy(replyTo = null, replyText = "") }

    fun sendReply() {
        val s = _state.value
        val exercise = s.replyTo ?: return
        val text = s.replyText.trim()
        val review = s.review ?: return
        if (text.isEmpty() || s.sendingComment != null || !ReviewRules.canReply(review, exercise)) return
        val draft = CommentDraft(exercise, Uuid.random().toString(), text)
        drafts.saveComment(userId, logId, draft)
        _state.update { it.copy(replyTo = null, replyText = "") }
        send(draft)
    }

    fun retry(logExerciseId: String) {
        val draft = _state.value.unsent[logExerciseId] ?: return
        if (_state.value.sendingComment == null) send(draft)
    }

    fun delete(logExerciseId: String) {
        drafts.removeComment(userId, logId, logExerciseId)
        _state.update { it.copy(unsent = it.unsent - logExerciseId) }
    }

    private fun send(draft: CommentDraft) {
        _state.update { it.copy(sendingComment = draft.logExerciseId, unsent = it.unsent - draft.logExerciseId) }
        viewModelScope.launch {
            val result = api.sendComment(logId, draft.logExerciseId, TextInput(draft.id, draft.text))
            when {
                result is ApiResult.Success -> {
                    drafts.removeComment(userId, logId, draft.logExerciseId)
                    _state.update { s -> s.copy(sendingComment = null, review = s.review?.withComment(result.value)) }
                    refreshQuietly()
                }
                result is ApiResult.Failure && result.status == 409 -> {
                    // Already answered or reviewed elsewhere: the review shows the stored state.
                    drafts.removeComment(userId, logId, draft.logExerciseId)
                    _state.update { it.copy(sendingComment = null, alreadyReviewed = result.code == WORKOUT_ALREADY_REVIEWED) }
                    refreshQuietly()
                }
                else -> _state.update { it.copy(sendingComment = null, unsent = it.unsent + (draft.logExerciseId to draft)) }
            }
        }
    }

    // Overall feedback (FR-016 – FR-021)

    fun setFeedback(text: String) = _state.update { it.copy(feedbackText = text.take(ReviewRules.TEXT_MAX)) }

    fun sendFeedback() {
        val s = _state.value
        if (!s.canSendFeedback) return
        val text = s.feedbackText.trim()
        val stored = drafts.drafts(userId, logId).feedback
        // A retry of the same text reuses the id, so a lost answer does not create a second feedback.
        val draft = stored?.takeIf { it.text == text } ?: FeedbackDraft(Uuid.random().toString(), text)
        drafts.saveFeedback(userId, logId, draft)
        _state.update { it.copy(sendingFeedback = true, feedbackFailed = false) }
        viewModelScope.launch {
            val result = api.sendFeedback(logId, TextInput(draft.id, draft.text))
            when {
                result is ApiResult.Success -> {
                    drafts.removeFeedback(userId, logId)
                    _state.update { it.copy(sendingFeedback = false, feedbackText = "") }
                    refreshQuietly()
                }
                result is ApiResult.Failure && result.code == WORKOUT_ALREADY_REVIEWED -> {
                    drafts.removeFeedback(userId, logId)
                    _state.update { it.copy(sendingFeedback = false, alreadyReviewed = true, feedbackText = "") }
                    refreshQuietly()
                }
                result is ApiResult.Failure && result.code == CHANGE_REQUEST_PENDING -> {
                    // The text stays; the refreshed review shows the request to answer first (FR-017).
                    _state.update { it.copy(sendingFeedback = false) }
                    refreshQuietly()
                }
                else -> _state.update { it.copy(sendingFeedback = false, feedbackFailed = true) }
            }
        }
    }

    private suspend fun refreshQuietly() {
        (api.review(logId) as? ApiResult.Success)?.let { r -> _state.update { it.copy(review = r.value) } }
    }

    private fun WorkoutReview.withComment(comment: CoachComment) = copy(
        exercises = exercises.map { if (it.logExerciseId == comment.logExerciseId) it.copy(coachComment = comment) else it },
    )

    companion object {
        const val WORKOUT_ALREADY_REVIEWED = "WORKOUT_ALREADY_REVIEWED"
        const val CHANGE_REQUEST_PENDING = "CHANGE_REQUEST_PENDING"
    }
}

/** The coach feedback for the client; opening it marks the review as seen (007 FR-022 – FR-025). */
class CoachFeedbackViewModel(private val api: FeedbackApi, private val logId: String) :
    LoadingViewModel<ClientFeedback>({ api.clientFeedback(logId) }) {
    private var marked = false

    fun markSeen() {
        if (marked) return
        marked = true
        viewModelScope.launch { api.markSeen(logId) }
    }
}
