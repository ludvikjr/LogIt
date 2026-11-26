package com.logit.app.feedback

import com.logit.app.core.storage.InMemoryTextStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The coach's unsent drafts on the device (007 FR-014, FR-019, research R5). */
class FeedbackDraftStoreTest {
    private val text = InMemoryTextStore()
    private val store = FeedbackDraftStore(text)

    @Test
    fun draftsSurviveARestartAndAreRemovedOneByOne() {
        store.saveComment("u1", "l1", CommentDraft("e1", "id1", "Push the knees out"))
        store.saveComment("u1", "l1", CommentDraft("e2", "id2", "Use straps"))
        store.saveFeedback("u1", "l1", FeedbackDraft("f1", "Great session"))
        val reopened = FeedbackDraftStore(text)
        assertEquals(listOf("e1", "e2"), reopened.drafts("u1", "l1").comments.map { it.logExerciseId })
        assertEquals("f1", reopened.drafts("u1", "l1").feedback?.id)
        reopened.removeComment("u1", "l1", "e1")
        reopened.removeFeedback("u1", "l1")
        assertEquals(listOf("e2"), reopened.drafts("u1", "l1").comments.map { it.logExerciseId })
        reopened.removeComment("u1", "l1", "e2")
        assertNull(text.text) // nothing left on the device
    }

    @Test
    fun draftsOfAnotherUserAreIgnoredAndLogoutClearsThem() {
        store.saveComment("u1", "l1", CommentDraft("e1", "id1", "Text"))
        assertTrue(store.drafts("u2", "l1").isEmpty)
        store.clear()
        assertTrue(store.drafts("u1", "l1").isEmpty)
    }

    @Test
    fun theTextNeverAppearsInToString() {
        assertTrue("Secret" !in CommentDraft("e1", "id1", "Secret").toString())
        assertTrue("Secret" !in FeedbackDraft("f1", "Secret").toString())
    }
}
