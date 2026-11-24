package com.logit.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Same cases as the backend PasswordPolicyTest, so both sides apply identical rules. */
class PasswordPolicyTest {

    @Test
    fun bundledListHasAtLeast3000Entries() {
        assertTrue(PasswordPolicy.commonPasswordCount >= 3000)
    }

    @Test
    fun strengthLevelsFollowLengthBoundaries() {
        assertEquals(PasswordStrength.WEAK, PasswordPolicy.assess("x7#kq2m").strength)
        assertEquals(PasswordStrength.FAIR, PasswordPolicy.assess("x7#kq2mz").strength)
        assertEquals(PasswordStrength.FAIR, PasswordPolicy.assess("x7#kq2mzpl4").strength)
        assertEquals(PasswordStrength.GOOD, PasswordPolicy.assess("x7#kq2mzpl4r").strength)
        assertEquals(PasswordStrength.GOOD, PasswordPolicy.assess("x7#kq2mzpl4rvw").strength)
        assertEquals(PasswordStrength.STRONG, PasswordPolicy.assess("x7#kq2mzpl4rvw0").strength)
    }

    @Test
    fun commonPasswordsAreWeakRegardlessOfCase() {
        assertEquals(PasswordStrength.WEAK, PasswordPolicy.assess("PassWord1").strength)
        assertEquals(PasswordViolation.TOO_COMMON, PasswordPolicy.assess("Password1").violation)
    }

    @Test
    fun lengthIsCountedInCodePoints() {
        val emoji = "😀".repeat(8)
        assertNull(PasswordPolicy.assess(emoji).violation)
        assertEquals(PasswordStrength.FAIR, PasswordPolicy.assess(emoji).strength)
    }

    @Test
    fun lengthLimits() {
        assertEquals(PasswordViolation.TOO_SHORT, PasswordPolicy.assess("x7#kq2m").violation)
        assertNull(PasswordPolicy.assess("a".repeat(63) + "Z" + "q".repeat(64)).violation)
        assertEquals(PasswordViolation.TOO_LONG, PasswordPolicy.assess("q".repeat(129)).violation)
    }

    @Test
    fun noMandatoryCharacterTypes() {
        assertNull(PasswordPolicy.assess("correct horse battery").violation)
        assertEquals(PasswordStrength.STRONG, PasswordPolicy.assess("correct horse battery").strength)
    }
}
