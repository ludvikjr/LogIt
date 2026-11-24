package com.logit.backend.common.security

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.auth.domain.SessionService
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

/** Authentication carrying the resolved session; the principal is [AuthenticatedSession]. */
class SessionAuthentication(private val session: AuthenticatedSession) :
    AbstractAuthenticationToken(listOfNotNull(session.user.role?.let { SimpleGrantedAuthority("ROLE_${it.name}") })) {

    init {
        isAuthenticated = true
    }

    override fun getPrincipal(): AuthenticatedSession = session

    override fun getCredentials(): Any? = null
}

/**
 * Resolves `Authorization: Bearer <token>` to a session (research R2). An unknown, revoked or
 * expired token leaves the request unauthenticated, so protected endpoints answer `401`.
 */
class SessionTokenAuthenticationFilter(private val sessions: SessionService) : OncePerRequestFilter() {

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val header = request.getHeader("Authorization")
        if (header != null && header.startsWith(BEARER_PREFIX, ignoreCase = true)) {
            val token = header.substring(BEARER_PREFIX.length).trim()
            if (token.isNotEmpty()) {
                sessions.authenticate(token)?.let {
                    SecurityContextHolder.getContext().authentication = SessionAuthentication(it)
                }
            }
        }
        chain.doFilter(request, response)
    }

    private companion object {
        const val BEARER_PREFIX = "Bearer "
    }
}
