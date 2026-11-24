package com.logit.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EmailValidatorTest {

    @Test
    fun normalizesCaseAndSpaces() {
        assertEquals("david.cerny@example.com", EmailValidator.normalize("  David.Cerny@Example.COM "))
    }

    @Test
    fun acceptsValidEmails() {
        listOf("a@b.cz", " Jana.Nova@example.com ", "first+tag@sub.domain.org").forEach { assertTrue(EmailValidator.isValid(it), it) }
    }

    @Test
    fun rejectsInvalidEmails() {
        listOf("", "plain", "@example.com", "a@b", "a@@b.cz", "a@b..cz", "a b@c.cz", "a@b.cz.").forEach {
            assertFalse(EmailValidator.isValid(it), it)
        }
    }
}
