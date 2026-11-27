package com.logit.app.feedback

import com.logit.app.core.storage.SecureTextStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** An unsent comment on a logged exercise with the id of its send, reused by a retry (007 research R3). */
@Serializable
data class CommentDraft(val logExerciseId: String, val id: String, val text: String) {
    override fun toString() = "CommentDraft(exercise=$logExerciseId)"
}

/** The unsent overall feedback with the id of its send (research R4). */
@Serializable
data class FeedbackDraft(val id: String, val text: String) {
    override fun toString() = "FeedbackDraft(id=$id)"
}

@Serializable
data class LogDrafts(val logId: String, val comments: List<CommentDraft> = emptyList(), val feedback: FeedbackDraft? = null) {
    val isEmpty: Boolean get() = comments.isEmpty() && feedback == null
}

@Serializable
private data class DraftFile(val userId: String, val logs: List<LogDrafts> = emptyList())

/**
 * The coach's unsent comments and overall feedback, encrypted on the device (007 FR-014, FR-019,
 * research R5). They survive closing the app, are never sent to the client and are deleted on
 * logout. Drafts of another user are ignored.
 */
class FeedbackDraftStore(private val store: SecureTextStore) {
    private val json = Json { ignoreUnknownKeys = true }

    fun drafts(userId: String, logId: String): LogDrafts = read(userId).logs.firstOrNull { it.logId == logId } ?: LogDrafts(logId)

    fun saveComment(userId: String, logId: String, draft: CommentDraft) = update(userId, logId) { d ->
        d.copy(comments = d.comments.filterNot { it.logExerciseId == draft.logExerciseId } + draft)
    }

    fun removeComment(userId: String, logId: String, logExerciseId: String) = update(userId, logId) { d ->
        d.copy(comments = d.comments.filterNot { it.logExerciseId == logExerciseId })
    }

    fun saveFeedback(userId: String, logId: String, draft: FeedbackDraft) = update(userId, logId) { it.copy(feedback = draft) }

    fun removeFeedback(userId: String, logId: String) = update(userId, logId) { it.copy(feedback = null) }

    fun clear() = store.delete()

    private fun update(userId: String, logId: String, change: (LogDrafts) -> LogDrafts) {
        val file = read(userId)
        val changed = change(file.logs.firstOrNull { it.logId == logId } ?: LogDrafts(logId))
        val logs = file.logs.filterNot { it.logId == logId } + listOfNotNull(changed.takeUnless { it.isEmpty })
        if (logs.isEmpty()) store.delete() else store.write(json.encodeToString(DraftFile.serializer(), DraftFile(userId, logs)))
    }

    private fun read(userId: String): DraftFile {
        val text = store.read() ?: return DraftFile(userId)
        val file = try {
            json.decodeFromString(DraftFile.serializer(), text)
        } catch (_: Exception) {
            store.delete()
            return DraftFile(userId)
        }
        return file.takeIf { it.userId == userId } ?: DraftFile(userId)
    }
}
