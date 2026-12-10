package com.logit.backend.invite.mail

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.common.config.LogItProperties
import com.logit.backend.mail.EmailType
import com.logit.backend.mail.OutgoingEmail
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component
import org.springframework.web.util.HtmlUtils
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Builds the client invite email (contracts/invite-link.md, Figma 144:9756). */
@Component
class ClientInviteEmail(private val properties: LogItProperties) {
    private val text = template("client-invite.txt")
    private val html = template("client-invite.html")
    private val dateFormat = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH).withZone(ZoneOffset.UTC)

    /** The token is placed in the URL fragment, so it is never sent to a server in a request. */
    fun link(token: String): String = "${baseUrl()}/r/invite#token=$token"

    fun build(client: UserAccount, coach: UserAccount, token: String, expiresAt: Instant): OutgoingEmail {
        val values = mapOf(
            "coachFirstName" to coach.firstName,
            "clientFirstName" to client.firstName,
            "link" to link(token),
            "expiresOn" to dateFormat.format(expiresAt),
            "iconUrl" to "${baseUrl()}/email/logit-icon.png",
            "privacyUrl" to properties.privacyUrl,
        )
        return OutgoingEmail(
            userId = client.id,
            recipient = client.email,
            type = EmailType.CLIENT_INVITE,
            subject = "${coach.firstName} invited you to train together",
            body = fill(text, values, escape = false),
            htmlBody = fill(html, values, escape = true),
            fromName = "${coach.firstName} via LogIt",
        )
    }

    private fun baseUrl() = properties.publicBaseUrl.trimEnd('/')

    private fun fill(template: String, values: Map<String, String>, escape: Boolean): String =
        values.entries.fold(template) { acc, (name, value) ->
            acc.replace("{{$name}}", if (escape) HtmlUtils.htmlEscape(value) else value)
        }

    private fun template(name: String) =
        ClassPathResource("templates/mail/$name").inputStream.bufferedReader().use { it.readText() }
}
