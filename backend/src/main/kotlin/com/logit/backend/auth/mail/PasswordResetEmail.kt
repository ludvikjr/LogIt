package com.logit.backend.auth.mail

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.common.config.LogItProperties
import com.logit.backend.mail.EmailType
import com.logit.backend.mail.OutgoingEmail
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component

/** Builds the password reset email (contracts/deep-links.md, "Email content"). */
@Component
class PasswordResetEmail(private val properties: LogItProperties) {
    private val template: String =
        ClassPathResource("templates/mail/password-reset.txt").inputStream.bufferedReader().use { it.readText() }

    /** The token is placed in the URL fragment, so it is never sent to a server in a request. */
    fun link(token: String): String = "${properties.publicBaseUrl.trimEnd('/')}/r/reset-password#token=$token"

    fun build(user: UserAccount, token: String) = OutgoingEmail(
        userId = user.id,
        recipient = user.email,
        type = EmailType.PASSWORD_RESET,
        subject = "Reset your LogIt password",
        body = template.replace("{{firstName}}", user.firstName).replace("{{link}}", link(token)),
    )
}
