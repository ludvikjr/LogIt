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
    fun videoLinksFromExportedFiles() {
        val id = "0b6c2f3e-8a1d-4c7e-9f00-1234567890ab"
        assertEquals(PendingLink.Video(id), DeepLinkParser.parse("https://logit.ludvikjr.dev/r/video#id=$id"))
        assertEquals(PendingLink.Video(id), DeepLinkParser.parse("logit://video#id=${id.uppercase()}"))
        assertNull(DeepLinkParser.parse("https://logit.ludvikjr.dev/r/video#id=not-a-uuid"))
        assertNull(DeepLinkParser.parse("https://logit.ludvikjr.dev/r/video?id=$id"))
        assertNull(DeepLinkParser.parse("logit://video#token=$token"))
    }

    @Test
    fun tokenIsNotPrinted() {
        assertEquals("Invite(token=***)", PendingLink.Invite(token).toString())
    }
}
