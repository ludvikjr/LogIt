package com.logit.backend.auth.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PasswordPolicyTest {
    private val policy = PasswordPolicy()

    @Test
    fun `bundled list has at least 3000 entries (ASVS)`() {
        assertTrue(PasswordPolicy.loadCommonPasswords().size >= 3000)
    }

    @Test
    fun `strength levels follow length boundaries`() {
        assertEquals(PasswordStrength.WEAK, policy.strength("x7#kq2m"))           // 7
        assertEquals(PasswordStrength.FAIR, policy.strength("x7#kq2mz"))          // 8
        assertEquals(PasswordStrength.FAIR, policy.strength("x7#kq2mzpl4")) // 11
        assertEquals(PasswordStrength.GOOD, policy.strength("x7#kq2mzpl4r"))      // 12
        assertEquals(PasswordStrength.GOOD, policy.strength("x7#kq2mzpl4rvw")) // 14
        assertEquals(PasswordStrength.STRONG, policy.strength("x7#kq2mzpl4rvw0"))  // 15
    }

    @Test
    fun `common passwords are weak regardless of case`() {
        assertEquals(PasswordStrength.WEAK, policy.strength("password1"))
        assertEquals(PasswordStrength.WEAK, policy.strength("PassWord1"))
        assertEquals(PasswordViolation.TOO_COMMON, policy.violation("Password1"))
    }

    @Test
    fun `length is counted in code points`() {
        // 8 emoji = 16 UTF-16 chars but 8 code points
        val emoji = "😀".repeat(8)
        assertNull(policy.violation(emoji))
        assertEquals(PasswordStrength.FAIR, policy.strength(emoji))
    }

    @Test
    fun `violations for length limits`() {
        assertEquals(PasswordViolation.TOO_SHORT, policy.violation("x7#kq2m"))
        assertNull(policy.violation("x7#kq2mz"))
        assertNull(policy.violation("a".repeat(63) + "Z" + "q".repeat(64)))   // 128
        assertEquals(PasswordViolation.TOO_LONG, policy.violation("q".repeat(129)))
    }

    @Test
    fun `no mandatory character types`() {
        assertNull(policy.violation("correct horse battery"))
        assertEquals(PasswordStrength.STRONG, policy.strength("correct horse battery"))
    }
}
