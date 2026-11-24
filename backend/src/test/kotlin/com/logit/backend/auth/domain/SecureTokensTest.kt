package com.logit.backend.auth.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SecureTokensTest {

    @Test
    fun `tokens are 43 base64url characters and unique`() {
        val tokens = List(100) { SecureTokens.generate() }
        tokens.forEach {
            assertEquals(43, it.length)
            assertTrue(it.all { c -> c.isLetterOrDigit() || c == '-' || c == '_' })
        }
        assertEquals(100, tokens.toSet().size)
    }

    @Test
    fun `hash is 64 lowercase hex characters and deterministic`() {
        val token = SecureTokens.generate()
        val hash = SecureTokens.hash(token)
        assertEquals(64, hash.length)
        assertTrue(hash.all { it in '0'..'9' || it in 'a'..'f' })
        assertEquals(hash, SecureTokens.hash(token))
        assertNotEquals(hash, SecureTokens.hash(token + "x"))
    }
}
