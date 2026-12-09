package com.logit.app.navigation

import kotlinx.serialization.Serializable

/** Type-safe navigation routes (plan, Design Mapping → Screens). */
@Serializable
sealed interface Route {
    @Serializable data class Login(val email: String? = null) : Route
    @Serializable data object Signup : Route
    @Serializable data class AccountCreated(val firstName: String) : Route
    @Serializable data class ForgotPassword(val email: String? = null) : Route
    @Serializable data class ResetLinkSent(val email: String? = null) : Route
    @Serializable data class SetNewPassword(val token: String) : Route {
        override fun toString() = "SetNewPassword(token=***)"
    }
    @Serializable data class ResetLinkExpired(val token: String) : Route {
        override fun toString() = "ResetLinkExpired(token=***)"
    }
    @Serializable data object Home : Route

    /** Invite form of the coach (002 US1). */
    @Serializable data object InviteClient : Route

    /** Resend form prefilled from the client list (002 US3). */
    @Serializable data class ResendInvite(
        val clientId: String,
        val firstName: String,
        val lastName: String,
        val email: String,
        val expiredAt: String,
        val requested: Boolean,
    ) : Route

    /** Opened invite link; the activation steps below share its view model (002 US2). */
    @Serializable data class Invite(val token: String) : Route {
        override fun toString() = "Invite(token=***)"
    }
    @Serializable data object InvitePassword : Route
    @Serializable data object InviteDetails : Route
    @Serializable data class InviteActivated(val firstName: String, val coachFirstName: String) : Route

    /** Client detail of an active client or of the coach's own training (004 FR-001). */
    @Serializable data class ClientDetail(val clientId: String) : Route

    /** The sheet "Client details" (012 FR-006), opened from the client detail and the block form. */
    @Serializable data class ClientDetails(val clientId: String) : Route

    /** The client's block detail and workout preview (005). */
    @Serializable data class ClientBlock(val blockId: String) : Route
    @Serializable data class WorkoutPreview(val workoutId: String) : Route

    /** Logging a workout (006): the graph owns one `WorkoutLogViewModel` for its screens and sheets. */
    @Serializable data object LogFlow : Route
    @Serializable data object WorkoutLog : Route
    @Serializable data object CheckIn : Route
    @Serializable data object LogFeedback : Route

    /** 010: the set of a picked video (Figma 395:16026). */
    @Serializable data object LogVideoSet : Route

    /** 010: plays a video (the client's own or a reviewed one). */
    @Serializable data class WatchVideo(val streamUrl: String, val label: String) : Route

    /** 010: the coach's review of one video (Figma 190:12239). */
    @Serializable data class VideoReview(val logId: String, val videoId: String) : Route
    @Serializable data object LogSwap : Route
    @Serializable data object LogRequest : Route
    @Serializable data object LogFilter : Route

    /**
     * The coach loads the client's block before logging a workout for them (UC04 1a); with [self]
     * the coach's own training is logged as their own workout, without the "Logging for" banner.
     */
    @Serializable data class CoachLogStart(val clientId: String, val clientName: String, val blockId: String, val workoutId: String, val self: Boolean = false) : Route

    /** "To review": the workouts awaiting review and the reviewed ones (007 FR-002, FR-003). */
    @Serializable data object FeedbackInbox : Route

    /** The coach's review of a logged workout (007 FR-006). */
    @Serializable data class WorkoutReview(val logId: String) : Route

    /** The coach feedback on a workout for the client (007 FR-023). */
    @Serializable data class CoachFeedback(val logId: String) : Route

    /** The progress of an exercise; [clientId] for the coach (008 FR-008). */
    @Serializable data class ExerciseProgress(
        val exerciseId: String,
        val label: String,
        val prescription: String,
        val clientId: String? = null,
        val plannedExerciseId: String? = null,
    ) : Route

    /** The results of a logged exercise (013 FR-001); [coach] reads a client's log. */
    @Serializable data class ExerciseResults(val logId: String, val logExerciseId: String, val coach: Boolean = false) : Route

    /** A client's block for the coach, also finished (008 FR-018). */
    /** The export sheet (011); [clientId] null exports all active clients (UC07 1a). */
    @Serializable data class Export(val clientId: String? = null) : Route

    @Serializable data class CoachBlockHistory(val blockId: String, val clientName: String) : Route

    /** All activity of the coach's clients (008 FR-023). */
    @Serializable data object Activity : Route

    /** The summary of a saved workout (006 FR-021). */
    @Serializable data class LogSummary(val logId: String, val coach: Boolean = false) : Route

    /** "New block" sheet: copy the previous block or start from scratch (004 FR-005). */
    @Serializable data class NewBlock(val clientId: String) : Route

    /**
     * The block flow graph (004 research R10): [blockId] edits a block, [copy] copies the latest
     * block, otherwise a new empty block. Its entry owns the shared `BlockEditorViewModel`.
     */
    @Serializable data class BlockFlow(val clientId: String, val blockId: String? = null, val copy: Boolean = false) : Route
    @Serializable data object BlockForm : Route
    @Serializable data object WorkoutEditor : Route
    @Serializable data object ExercisePicker : Route
    @Serializable data object ExerciseFilter : Route
    @Serializable data object AdjustCopied : Route

    /** Confirmation after an invite was sent or resent. */
    @Serializable data class InviteSent(
        val firstName: String,
        val lastName: String,
        val email: String,
        val expiresAt: String,
        val resent: Boolean,
        val requestCleared: Boolean = false,
    ) : Route
}
