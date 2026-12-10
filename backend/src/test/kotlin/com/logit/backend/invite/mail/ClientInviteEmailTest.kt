package com.logit.backend.invite.mail

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.common.config.LogItProperties
import com.logit.backend.mail.EmailType
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Content of the invite email (contracts/invite-link.md, Figma 144:9756). */
class ClientInviteEmailTest {
    private val email = ClientInviteEmail(
        LogItProperties(publicBaseUrl = "https://logit.example/", mailFrom = "no-reply@logit.example", legal = LogItProperties.Legal("v1")),
    )

    private fun account(firstName: String, email: String) = UserAccount(
        id = UUID.randomUUID(), email = email, passwordHash = null, firstName = firstName, lastName = "Test",
        roleRef = null, coachId = null, createdAt = Instant.EPOCH, passwordChangedAt = null,
    )

    private val client = account("Jana", "jana@example.com")
    private val expiresAt = Instant.parse("2026-12-01T10:00:00Z")

    @Test
    fun `subject, sender, recipient and text follow the contract`() {
        val message = email.build(client, account("David", "david@example.com"), "TOKEN123", expiresAt)

        assertEquals(client.id, message.userId)
        assertEquals("jana@example.com", message.recipient)
        assertEquals(EmailType.CLIENT_INVITE, message.type)
        assertEquals("David invited you to train together", message.subject)
        assertEquals("David via LogIt", message.fromName)
        assertTrue(message.body.contains("Hi Jana,"))
        assertTrue(message.body.contains("https://logit.example/r/invite#token=TOKEN123"))
        assertTrue(message.body.contains("This link expires on Dec 1, 2026."))
        assertTrue(message.body.contains("David entered your name and email to invite you."))
        assertTrue(message.body.contains("https://logit.example/legal/privacy"))
    }

    @Test
    fun `html version has the button link, the icon and escaped names`() {
        val message = email.build(account("<b>Jana</b>", "jana@example.com"), account("David", "david@example.com"), "TOKEN123", expiresAt)

        val html = assertNotNull(message.htmlBody)
        assertTrue(html.contains("""href="https://logit.example/r/invite#token=TOKEN123""""))
        assertTrue(html.contains("Accept invite"))
        assertTrue(html.contains("https://logit.example/email/logit-icon.png"))
        assertTrue(html.contains("""href="https://logit.example/legal/privacy""""))
        assertTrue(html.contains("Hi &lt;b&gt;Jana&lt;/b&gt;,"))
        assertFalse(html.contains("<b>Jana</b>"))
    }

    @Test
    fun `token never appears outside the link`() {
        val message = email.build(client, account("David", "david@example.com"), "TOKEN123", expiresAt)
        assertEquals("OutgoingEmail(userId=${client.id}, type=CLIENT_INVITE, body=***)", message.toString())
    }
}
