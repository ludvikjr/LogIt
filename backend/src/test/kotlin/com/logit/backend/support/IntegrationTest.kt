package com.logit.backend.support

import com.logit.backend.auth.domain.SessionService
import com.logit.backend.auth.persistence.AccountStatus
import com.logit.backend.auth.persistence.Role
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.auth.persistence.UserRoleRepository
import com.logit.backend.auth.persistence.require
import org.springframework.data.repository.findByIdOrNull
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext
import org.testcontainers.postgresql.PostgreSQLContainer
import java.util.UUID

/**
 * Base for tests that need the application context and a real PostgreSQL (research R19).
 * One container is shared by all test classes; tables are emptied before each test.
 */
@SpringBootTest
@Import(TestBeans::class)
abstract class IntegrationTest {

    @Autowired lateinit var context: WebApplicationContext
    @Autowired lateinit var jdbc: JdbcClient
    @Autowired lateinit var clock: MutableClock
    @Autowired lateinit var mail: CapturingMailSender
    @Autowired lateinit var users: UserAccountRepository
    @Autowired lateinit var roles: UserRoleRepository
    @Autowired lateinit var passwordEncoder: PasswordEncoder
    @Autowired lateinit var sessions: SessionService

    lateinit var mockMvc: MockMvc

    @BeforeEach
    fun resetState() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .apply<DefaultMockMvcBuilder>(springSecurity())
            .build()
        val tables = jdbc.sql(
            """
            SELECT table_name FROM information_schema.tables
            WHERE table_schema = 'public' AND table_type = 'BASE TABLE'
              AND table_name NOT IN ('user_role', 'databasechangelog', 'databasechangeloglock')
            """,
        ).query(String::class.java).list()
        if (tables.isNotEmpty()) jdbc.sql("TRUNCATE ${tables.joinToString()} CASCADE").update()
        clock.reset()
        mail.clear()
    }

    fun createUser(
        email: String = "coach-${UUID.randomUUID()}@example.com",
        password: String = DEFAULT_PASSWORD,
        role: Role? = Role.COACH,
        ownTraining: Boolean = false,
    ): UserAccount {
        val id = UUID.randomUUID()
        val now = clock.instant()
        val account = UserAccount(
            id = id, email = email, passwordHash = passwordEncoder.encode(password)!!,
            firstName = "Test", lastName = "User", roleRef = role?.let { roles.require(it) },
            coachId = if (ownTraining) id else null, createdAt = now, passwordChangedAt = now,
        )
        users.insert(account)
        return users.findByIdOrNull(id)!!
    }

    /** An invited client without a password, as created by an invite (002 data-model.md). */
    fun createInvitedClient(email: String, coachId: UUID? = null): UserAccount {
        val id = UUID.randomUUID()
        users.insert(
            UserAccount(
                id = id, email = email, passwordHash = null, firstName = "Invited", lastName = "Client",
                roleRef = roles.require(Role.CLIENT), coachId = coachId, createdAt = clock.instant(),
                passwordChangedAt = null, status = AccountStatus.INVITED,
            ),
        )
        return users.findByIdOrNull(id)!!
    }

    fun createSession(userId: UUID): String = sessions.create(userId)

    /** Emails are sent asynchronously; waits until [count] emails were captured. */
    fun awaitMails(count: Int): List<CapturedMail> {
        val deadline = System.nanoTime() + java.time.Duration.ofSeconds(10).toNanos()
        while (mail.sent.size < count && System.nanoTime() < deadline) Thread.sleep(20)
        check(mail.sent.size >= count) { "Expected $count emails, got ${mail.sent.size}" }
        return mail.sent.toList()
    }

    /** Waits until no `email_log` row is PENDING (the async sender has finished). */
    fun awaitEmailLogSettled() {
        val deadline = System.nanoTime() + java.time.Duration.ofSeconds(10).toNanos()
        while (System.nanoTime() < deadline) {
            val pending = jdbc.sql("SELECT count(*) FROM email_log WHERE status = 'PENDING'")
                .query(Long::class.javaObjectType).single()
            if (pending == 0L) return
            Thread.sleep(20)
        }
        error("email_log still has PENDING rows")
    }

    /** Extracts the token from the link in a captured email. */
    fun tokenFrom(message: CapturedMail): String =
        Regex("#token=([A-Za-z0-9_-]+)").find(message.text)!!.groupValues[1]

    companion object {
        const val DEFAULT_PASSWORD = "correct horse battery staple"

        private val postgres = PostgreSQLContainer("postgres:17").apply { start() }

        @JvmStatic
        @DynamicPropertySource
        fun databaseProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
        }
    }
}
