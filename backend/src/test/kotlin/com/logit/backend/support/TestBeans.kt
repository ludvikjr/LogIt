package com.logit.backend.support

import jakarta.mail.Session
import jakarta.mail.internet.MimeMessage
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import java.io.InputStream
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Properties
import java.util.concurrent.CopyOnWriteArrayList

@TestConfiguration
class TestBeans {
    @Bean
    @Primary
    fun mutableClock() = MutableClock()

    @Bean
    fun capturingMailSender() = CapturingMailSender()
}

/** A clock the tests can move forward. */
class MutableClock : Clock() {
    @Volatile private var now: Instant = START

    fun reset() { now = START }

    fun advance(duration: java.time.Duration) { now = now.plus(duration) }

    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    companion object {
        val START: Instant = Instant.parse("2026-11-24T10:00:00Z")
    }
}

/** Records sent emails instead of talking to an SMTP server; can be told to fail. */
class CapturingMailSender : JavaMailSender {
    val sent = CopyOnWriteArrayList<SimpleMailMessage>()

    @Volatile var failWith: RuntimeException? = null

    fun clear() {
        sent.clear()
        failWith = null
    }

    override fun send(simpleMessage: SimpleMailMessage) {
        failWith?.let { throw it }
        sent += simpleMessage
    }

    override fun send(vararg simpleMessages: SimpleMailMessage) = simpleMessages.forEach { send(it) }

    override fun createMimeMessage(): MimeMessage = MimeMessage(Session.getInstance(Properties()))

    override fun createMimeMessage(contentStream: InputStream): MimeMessage =
        MimeMessage(Session.getInstance(Properties()), contentStream)

    override fun send(vararg mimeMessages: MimeMessage) = throw UnsupportedOperationException("Only plain text emails are sent")
}
