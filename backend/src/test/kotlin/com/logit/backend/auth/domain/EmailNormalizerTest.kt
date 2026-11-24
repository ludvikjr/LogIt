package com.logit.backend.auth.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EmailNormalizerTest {

    @Test
    fun `normalizes case and surrounding spaces`() {
        assertEquals("david.cerny@example.com", EmailNormalizer.normalize("  David.Cerny@Example.COM \t"))
    }

    @Test
    fun `accepts common valid emails`() {
        listOf("a@b.cz", "jana.nova@example.com", "first+tag@sub.domain.org").forEach {
            assertTrue(EmailNormalizer.isValid(it), it)
        }
    }

    @Test
    fun `rejects invalid emails`() {
        listOf("", "plain", "@example.com", "a@b", "a@@b.cz", "a@b..cz", "a b@c.cz", "a@b.cz.", "a@.cz")
            .forEach { assertFalse(EmailNormalizer.isValid(it), it) }
    }

    @Test
    fun `rejects emails longer than 254 characters`() {
        val local = "a".repeat(64)
        val domain = "b".repeat(254 - 64 - 1 - 3) + ".cz"
        val exact = "$local@$domain"
        assertEquals(254, exact.length)
        assertTrue(EmailNormalizer.isValid(exact))
        assertFalse(EmailNormalizer.isValid("a$exact"))
    }
}
