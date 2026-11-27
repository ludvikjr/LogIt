package com.logit.backend.log.domain

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 007 FR-001, research R1: which saved logs await the coach's review. */
class ReviewRulesTest {
    @Test
    fun `a client comment needs a review`() = assertTrue(ReviewRules.needsReview(false, false, listOf(null, "Grind"), 0))

    @Test
    fun `a change request alone needs a review`() = assertTrue(ReviewRules.needsReview(false, false, listOf(null), 1))

    @Test
    fun `only actual RPEs or blank comments need no review`() = assertFalse(ReviewRules.needsReview(false, false, listOf(null, "  "), 0))

    @Test
    fun `a log by the coach needs no review`() = assertFalse(ReviewRules.needsReview(true, false, listOf("Note"), 1))

    @Test
    fun `own training needs no review`() = assertFalse(ReviewRules.needsReview(false, true, listOf("Note"), 1))
}
