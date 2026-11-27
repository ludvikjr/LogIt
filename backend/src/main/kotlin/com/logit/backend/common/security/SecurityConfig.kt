package com.logit.backend.common.security

import com.logit.backend.auth.domain.SessionService
import com.logit.backend.common.api.ProblemCode
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.provisioning.InMemoryUserDetailsManager
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
class SecurityConfig {

    @Bean
    fun securityFilterChain(http: HttpSecurity, sessions: SessionService): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .httpBasic { it.disable() }
            .formLogin { it.disable() }
            .logout { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                it.requestMatchers(HttpMethod.POST, "/api/v1/auth/signup", "/api/v1/auth/login").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/v1/auth/password-reset", "/api/v1/auth/password-reset/**").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/v1/invites/**").permitAll()
                    // Coach endpoints; every query is additionally scoped by the caller (002 research R11).
                    .requestMatchers("/api/v1/coach/**").hasRole("COACH")
                    // The caller's own data; scoped to the caller in the services, no role (005 research R1).
                    .requestMatchers("/api/v1/me/**").authenticated()
                    .requestMatchers(HttpMethod.GET, "/api/v1/legal", "/r/**", "/.well-known/**", "/legal/**", "/email/**").permitAll()
                    .requestMatchers("/error").permitAll()
                    // Video playback carries a signed token instead of the session (010 research R5).
                    .requestMatchers(HttpMethod.GET, "/api/v1/videos/*/stream", "/api/v1/videos/*/thumbnail").permitAll()
                    .anyRequest().authenticated()
            }
            // Spring Security's default headers include `Cache-Control: no-cache, no-store`, so
            // no API response is cached by Cloudflare or the device (research R16).
            .exceptionHandling { it.authenticationEntryPoint(problemEntryPoint()).accessDeniedHandler(problemAccessDenied()) }
            .addFilterBefore(SessionTokenAuthenticationFilter(sessions), UsernamePasswordAuthenticationFilter::class.java)
        return http.build()
    }

    /** Argon2id password hashes (research R3). */
    @Bean
    fun passwordEncoder(): PasswordEncoder = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()

    /** Empty user store; prevents Spring Boot from generating and logging a default password. */
    @Bean
    fun userDetailsService(): UserDetailsService = InMemoryUserDetailsManager()

    private fun problemEntryPoint() = AuthenticationEntryPoint { _, response, _ ->
        response.status = 401
        response.contentType = MediaType.APPLICATION_PROBLEM_JSON_VALUE
        response.writer.write(
            """{"type":"about:blank","title":"Unauthorized","status":401,"code":"${ProblemCode.UNAUTHENTICATED}"}""",
        )
    }

    private fun problemAccessDenied() = AccessDeniedHandler { _, response, _ ->
        response.status = 403
        response.contentType = MediaType.APPLICATION_PROBLEM_JSON_VALUE
        response.writer.write(
            """{"type":"about:blank","title":"Forbidden","status":403,"code":"${ProblemCode.FORBIDDEN}"}""",
        )
    }
}
