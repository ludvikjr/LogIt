package com.logit.app.testing

import com.logit.app.auth.AuthApi
import com.logit.app.block.Block
import com.logit.app.block.BlockApi
import com.logit.app.block.BlockInput
import com.logit.app.block.ClientDetail
import com.logit.app.block.Exercise
import com.logit.app.block.PlanStatus
import com.logit.app.auth.CurrentUser
import com.logit.app.auth.EmailResponse
import com.logit.app.auth.LegalInfo
import com.logit.app.auth.SessionResponse
import com.logit.app.auth.SignupRequest
import com.logit.app.coach.CoachApi
import com.logit.app.coach.CoachClients
import com.logit.app.coach.InviteRequest
import com.logit.app.coach.InviteStatus
import com.logit.app.coach.InvitedClient
import com.logit.app.core.network.ApiResult
import com.logit.app.invite.ActivationRequest
import com.logit.app.invite.InviteApi
import com.logit.app.invite.InviteInfo
import com.logit.app.invite.LinkState
import com.logit.app.invite.VerifyResponse
import com.logit.app.core.session.SessionStore
import com.logit.app.core.session.StoredSession

val coach = CurrentUser("c1", "david@example.com", "David", "Cerny", "COACH", ownTrainingEnabled = false)
val client = CurrentUser("u1", "jana@example.com", "Jana", "Nova", "CLIENT", ownTrainingEnabled = false)

class InMemorySessionStore(var stored: StoredSession? = null) : SessionStore {
    override fun load() = stored
    override fun save(session: StoredSession) { stored = session }
    override fun clear() { stored = null }
}

/** Configurable fake of the API; every call is recorded. */
class FakeAuthApi : AuthApi {
    val calls = mutableListOf<String>()
    var lastSignup: SignupRequest? = null

    var legalResult: ApiResult<LegalInfo> = ApiResult.Success(LegalInfo("2026-11-v1", "https://x/terms", "https://x/privacy"))
    var signupResult: ApiResult<SessionResponse> = ApiResult.Success(SessionResponse("token-1", coach))
    var loginResult: ApiResult<SessionResponse> = ApiResult.Success(SessionResponse("token-1", coach))
    var meResult: ApiResult<CurrentUser> = ApiResult.Success(coach)
    var logoutResult: ApiResult<Unit> = ApiResult.Success(Unit)
    var resetRequestResult: ApiResult<Unit> = ApiResult.Success(Unit)
    var verifyResult: ApiResult<EmailResponse> = ApiResult.Success(EmailResponse("david@example.com"))
    var completeResult: ApiResult<EmailResponse> = ApiResult.Success(EmailResponse("david@example.com"))
    var resendResult: ApiResult<Unit> = ApiResult.Success(Unit)

    override suspend fun legal() = legalResult.also { calls += "legal" }
    override suspend fun signup(request: SignupRequest) = signupResult.also { calls += "signup"; lastSignup = request }
    override suspend fun login(email: String, password: String) = loginResult.also { calls += "login:$email" }
    override suspend fun me(sessionToken: String) = meResult.also { calls += "me" }
    override suspend fun logout(sessionToken: String) = logoutResult.also { calls += "logout" }
    override suspend fun requestPasswordReset(email: String) = resetRequestResult.also { calls += "reset:$email" }
    override suspend fun verifyResetToken(token: String) = verifyResult.also { calls += "verify" }
    override suspend fun completePasswordReset(token: String, newPassword: String) = completeResult.also { calls += "complete" }
    override suspend fun resendResetLink(token: String) = resendResult.also { calls += "resend" }
}

val pendingInvite = InvitedClient(
    clientId = "i1", firstName = "Jana", lastName = "Nova", email = "jana@example.com",
    sentAt = "2026-11-24T10:00:00Z", expiresAt = "2026-12-01T10:00:00Z", status = InviteStatus.PENDING,
)

/** Configurable fake of the coach endpoints; every call is recorded. */
class FakeCoachApi : CoachApi {
    val calls = mutableListOf<String>()
    var lastRequest: InviteRequest? = null
    var inviteResult: ApiResult<InvitedClient> = ApiResult.Success(pendingInvite)
    var resendResult: ApiResult<InvitedClient> = ApiResult.Success(pendingInvite)
    var clientsResult: ApiResult<CoachClients> = ApiResult.Success(CoachClients())

    override suspend fun invite(request: InviteRequest) =
        inviteResult.also { calls += "invite"; lastRequest = request }

    override suspend fun resend(clientId: String, request: InviteRequest) =
        resendResult.also { calls += "resend:$clientId"; lastRequest = request }

    override suspend fun clients() = clientsResult.also { calls += "clients" }

    var ownTrainingResult: ApiResult<CurrentUser> = ApiResult.Success(coach.copy(ownTrainingEnabled = true))
    override suspend fun enableOwnTraining() = ownTrainingResult.also { calls += "ownTraining" }
}

val validInvite = VerifyResponse(
    status = LinkState.VALID,
    coachFirstName = "David",
    invite = InviteInfo("David", "Jana", "Nova", "jana@example.com", "2026-12-01T10:00:00Z"),
)

/** Configurable fake of the public invite endpoints; every call is recorded. */
class FakeInviteApi : InviteApi {
    val calls = mutableListOf<String>()
    var lastActivation: ActivationRequest? = null
    var verifyResult: ApiResult<VerifyResponse> = ApiResult.Success(validInvite)
    var activateResult: ApiResult<SessionResponse> = ApiResult.Success(SessionResponse("token-2", client))
    var requestNewResult: ApiResult<Unit> = ApiResult.Success(Unit)

    override suspend fun verify(token: String) = verifyResult.also { calls += "verify" }
    override suspend fun activate(request: ActivationRequest) = activateResult.also { calls += "activate"; lastActivation = request }
    override suspend fun requestNew(token: String) = requestNewResult.also { calls += "requestNew" }
}

/** Configurable fake of the block endpoints (004); every call is recorded. */
class FakeBlockApi : BlockApi {
    val calls = mutableListOf<String>()
    var lastInput: BlockInput? = null
    var exercisesResult: ApiResult<List<Exercise>> = ApiResult.Success(emptyList())
    var detailResult: ApiResult<ClientDetail> =
        ApiResult.Success(ClientDetail("c1", "Ludvik", "Novak", self = false, plan = PlanStatus(suggestedStartDate = kotlinx.datetime.LocalDate(2026, 12, 14))))
    var blockResult: ApiResult<Block>? = null
    var saveResult: ApiResult<Block>? = null

    override suspend fun exercises() = exercisesResult.also { calls += "exercises" }
    override suspend fun clientDetail(clientId: String) = detailResult.also { calls += "detail:$clientId" }
    override suspend fun block(blockId: String) = (blockResult ?: ApiResult.Failure(404, "NOT_FOUND")).also { calls += "block:$blockId" }
    override suspend fun create(clientId: String, input: BlockInput): ApiResult<Block> {
        calls += "create:$clientId"; lastInput = input
        return saveResult ?: ApiResult.Success(echo(input, clientId))
    }
    override suspend fun update(input: BlockInput): ApiResult<Block> {
        calls += "update:${input.id}"; lastInput = input
        return saveResult ?: ApiResult.Success(echo(input, "c1"))
    }

    private fun echo(input: BlockInput, clientId: String) = Block(
        id = input.id, clientId = clientId, name = input.name, startDate = input.startDate,
        endDate = input.startDate, weeks = input.weeks, status = "UPCOMING",
    )
}

class FakePlanApi : com.logit.app.plan.PlanApi {
    val calls = mutableListOf<String>()
    var planResult: ApiResult<com.logit.app.plan.Plan> = ApiResult.NetworkError
    var blockResult: ApiResult<com.logit.app.plan.ClientBlock> = ApiResult.NetworkError
    var workoutResult: ApiResult<com.logit.app.plan.ClientWorkout> = ApiResult.NetworkError

    override suspend fun plan() = planResult.also { calls += "plan" }
    override suspend fun block(blockId: String) = blockResult.also { calls += "block:$blockId" }
    override suspend fun workout(workoutId: String) = workoutResult.also { calls += "workout:$workoutId" }
}

class FakeLogApi : com.logit.app.log.LogApi {
    val calls = mutableListOf<String>()
    val inputs = mutableListOf<com.logit.app.log.WorkoutLogInput>()
    var saveResult: ApiResult<com.logit.app.log.WorkoutLog>? = null
    var logResult: ApiResult<com.logit.app.log.WorkoutLog> = ApiResult.NetworkError
    var activityResult: ApiResult<List<com.logit.app.log.ActivityItem>> = ApiResult.Success(emptyList())

    private fun echo(workoutId: String, input: com.logit.app.log.WorkoutLogInput, byCoach: Boolean) = com.logit.app.log.WorkoutLog(
        id = input.id, clientId = "c1", workoutId = workoutId, workoutName = "Full body strength", blockId = "b1", date = input.date,
        startedAt = input.startedAt, finishedAt = input.finishedAt, durationSeconds = input.durationSeconds, durationManual = input.durationManual,
        loggedByCoach = byCoach, loggedByName = if (byCoach) "David" else "Ludvik", checkIn = input.checkIn,
        week = com.logit.app.log.WeekProgress(2, input.date, input.date, 1, 2),
    )

    override suspend fun saveOwn(workoutId: String, input: com.logit.app.log.WorkoutLogInput): ApiResult<com.logit.app.log.WorkoutLog> {
        calls += "save:$workoutId"; inputs += input
        return saveResult ?: ApiResult.Success(echo(workoutId, input, false))
    }
    override suspend fun saveForClient(clientId: String, workoutId: String, input: com.logit.app.log.WorkoutLogInput): ApiResult<com.logit.app.log.WorkoutLog> {
        calls += "coachSave:$clientId:$workoutId"; inputs += input
        return saveResult ?: ApiResult.Success(echo(workoutId, input, true))
    }
    override suspend fun ownLog(logId: String) = logResult.also { calls += "log:$logId" }
    override suspend fun clientLog(logId: String) = logResult.also { calls += "coachLog:$logId" }
    override suspend fun activity() = activityResult.also { calls += "activity" }
}

/** [com.logit.app.feedback.FeedbackApi] with programmable results (007). */
class FakeFeedbackApi : com.logit.app.feedback.FeedbackApi {
    val calls = mutableListOf<String>()
    val sentIds = mutableListOf<String>()
    var waiting: ApiResult<List<com.logit.app.feedback.ReviewListItem>> = ApiResult.Success(emptyList())
    var reviewed: ApiResult<List<com.logit.app.feedback.ReviewListItem>> = ApiResult.Success(emptyList())
    var reviewResult: ApiResult<com.logit.app.feedback.WorkoutReview> = ApiResult.NetworkError
    var commentResult: ApiResult<com.logit.app.feedback.CoachComment>? = null
    var feedbackResult: ApiResult<com.logit.app.feedback.OverallFeedback>? = null
    var clientResult: ApiResult<com.logit.app.feedback.ClientFeedback> = ApiResult.NetworkError

    override suspend fun reviews(waiting: Boolean) = (if (waiting) this.waiting else reviewed).also { calls += "reviews:$waiting" }
    override suspend fun review(logId: String) = reviewResult.also { calls += "review:$logId" }
    override suspend fun sendComment(logId: String, logExerciseId: String, input: com.logit.app.feedback.TextInput): ApiResult<com.logit.app.feedback.CoachComment> {
        calls += "comment:$logExerciseId"; sentIds += input.id
        return commentResult ?: ApiResult.Success(com.logit.app.feedback.CoachComment(input.id, logExerciseId, input.text, kotlin.time.Instant.parse("2026-11-16T18:52:00Z")))
    }
    override suspend fun sendFeedback(logId: String, input: com.logit.app.feedback.TextInput): ApiResult<com.logit.app.feedback.OverallFeedback> {
        calls += "feedback:$logId"; sentIds += input.id
        return feedbackResult ?: ApiResult.Success(com.logit.app.feedback.OverallFeedback(input.id, input.text, kotlin.time.Instant.parse("2026-11-16T19:02:00Z"), "David"))
    }
    override suspend fun clientFeedback(logId: String) = clientResult.also { calls += "client:$logId" }
    override suspend fun markSeen(logId: String): ApiResult<Unit> = ApiResult.Success(Unit).also { calls += "seen:$logId" }
}

/** [com.logit.app.progress.ProgressApi] with programmable results (008). */
class FakeProgressApi : com.logit.app.progress.ProgressApi {
    val calls = mutableListOf<String>()
    var myProgressResult: ApiResult<com.logit.app.progress.ClientProgress> = ApiResult.Success(com.logit.app.progress.ClientProgress())
    var exerciseResult: ApiResult<com.logit.app.progress.ExerciseProgress> = ApiResult.NetworkError
    var coachResult: ApiResult<com.logit.app.progress.CoachProgress> = ApiResult.NetworkError
    var activityResult: ApiResult<com.logit.app.progress.Activity> = ApiResult.Success(com.logit.app.progress.Activity())
    var historyResult: ApiResult<com.logit.app.plan.ClientBlock> = ApiResult.NetworkError

    override suspend fun myProgress() = myProgressResult.also { calls += "me" }
    override suspend fun exerciseProgress(exerciseId: String, clientId: String?, plannedExerciseId: String?) =
        exerciseResult.also { calls += "exercise:$exerciseId:$clientId" }
    override suspend fun coachProgress() = coachResult.also { calls += "coach" }
    override suspend fun activity(limit: Int?) = activityResult.also { calls += "activity:$limit" }
    override suspend fun blockHistory(blockId: String) = historyResult.also { calls += "history:$blockId" }
}

class FakeProfileApi : com.logit.app.profile.ProfileApi {
    val calls = mutableListOf<String>()
    var clientResult: ApiResult<com.logit.app.profile.ClientProfile> = ApiResult.NetworkError
    var coachResult: ApiResult<com.logit.app.profile.CoachProfile> = ApiResult.NetworkError

    override suspend fun myProfile() = clientResult.also { calls += "me" }
    override suspend fun coachProfile() = coachResult.also { calls += "coach" }
}

class FakeVideoApi : com.logit.app.video.VideoApi {
    val calls = mutableListOf<String>()
    var linkResult: ApiResult<com.logit.app.video.VideoLinkTarget> = ApiResult.Failure(404, "NOT_FOUND")
    override suspend fun link(videoId: String) = linkResult.also { calls += "link:$videoId" }
    var createResult: ApiResult<com.logit.app.video.Video>? = null
    var uploadResult: ApiResult<com.logit.app.video.Video>? = null

    private fun video(id: String, status: String) = com.logit.app.video.Video(id, 1, 24, status, status == "UPLOADED")

    override suspend fun create(id: String, setNumber: Int, durationSeconds: Int) =
        (createResult ?: ApiResult.Success(video(id, "PENDING"))).also { calls += "create:$id:$setNumber" }
    override suspend fun upload(id: String, video: com.logit.app.video.LocalVideo, onProgress: (Float) -> Unit): ApiResult<com.logit.app.video.Video> {
        calls += "upload:$id"
        onProgress(0.5f)
        return uploadResult ?: ApiResult.Success(video(id, "UPLOADED"))
    }
    override suspend fun delete(id: String) = ApiResult.Success(Unit).also { calls += "delete:$id" }
    override suspend fun review(videoId: String, reviewId: String, text: String) =
        ApiResult.Success(video(videoId, "UPLOADED")).also { calls += "review:$videoId" }
    override fun absolute(path: String) = "http://test$path"
    override suspend fun thumbnail(url: String): ByteArray? = null
}

class FakeVideoReducer(var fail: Boolean = false) : com.logit.app.video.VideoReducer {
    override suspend fun reduce(source: String): com.logit.app.video.LocalVideo {
        if (fail) error("Cannot reduce")
        return com.logit.app.video.LocalVideo("/tmp/$source.mp4", byteArrayOf(1), 24)
    }
}

class FakeExportApi : com.logit.app.export.ExportApi {
    val calls = mutableListOf<String>()
    var summaryResult: ApiResult<com.logit.app.export.ExportSummary> =
        ApiResult.Success(com.logit.app.export.ExportSummary(clientCount = 1, clientName = "Jana Nováková", blockCount = 3, workoutsLogged = 46))
    var fileResult: ApiResult<com.logit.app.export.ExportedFile> =
        ApiResult.Success(com.logit.app.export.ExportedFile("logit-jana.xlsx", com.logit.app.export.ExportFormat.XLSX, byteArrayOf(1, 2, 3)))
    val requests = mutableListOf<com.logit.app.export.ExportRequest>()

    override suspend fun summary(clientId: String?) = summaryResult.also { calls += "summary:$clientId" }
    override suspend fun file(request: com.logit.app.export.ExportRequest) = fileResult.also { requests += request }
}

class FakeFileSharer(var result: Boolean = true) : com.logit.app.export.FileSharer {
    val shared = mutableListOf<Pair<String, String>>()
    /** The callback of the last share; call it to simulate the coach sending or saving the file. */
    var onShared: (() -> Unit)? = null
    override suspend fun share(fileName: String, mimeType: String, bytes: ByteArray, onShared: () -> Unit) =
        result.also { shared += fileName to mimeType; this.onShared = onShared }
}
