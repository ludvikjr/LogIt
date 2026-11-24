package com.logit.app.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Invite links (002 contracts/invite-link.md); reset links are covered in PasswordResetTest. */
class DeepLinkParserTest {
    private val token = "AbCdEfGhIjKlMnOpQrStUvWxYz0123456789_-abcd"

    @Test
    fun inviteLinksFromHttpsAndTheCustomScheme() {
        assertEquals(PendingLink.Invite(token), DeepLinkParser.parse("https://api.logit.app/r/invite#token=$token"))
        assertEquals(PendingLink.Invite(token), DeepLinkParser.parse("logit://invite#token=$token"))
        assertEquals(PendingLink.ResetPassword(token), DeepLinkParser.parse("logit://reset-password#token=$token"))
    }

    @Test
    fun rejectsUnknownKindsTokensOutsideTheFragmentAndMalformedTokens() {
        assertNull(DeepLinkParser.parse("https://api.logit.app/r/other#token=$token"))
        assertNull(DeepLinkParser.parse("https://api.logit.app/invite#token=$token"))
        assertNull(DeepLinkParser.parse("https://api.logit.app/r/invite?token=$token"))
        assertNull(DeepLinkParser.parse("logit://invite#token=short"))
        assertNull(DeepLinkParser.parse("logit://invite#token=$token<script>"))
        assertNull(DeepLinkParser.resetToken("logit://invite#token=$token"))
    }

    @Test
    fun tokenIsNotPrinted() {
        assertEquals("Invite(token=***)", PendingLink.Invite(token).toString())
    }
}
