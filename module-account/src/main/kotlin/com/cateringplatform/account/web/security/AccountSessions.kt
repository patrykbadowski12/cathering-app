package com.cateringplatform.account.web.security

import com.cateringplatform.account.domain.AccountType
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.csrf.CsrfTokenRepository
import org.springframework.stereotype.Component
import java.time.Duration

@ConfigurationProperties(prefix = "catering.security.session")
data class SessionTimeoutProperties(
    val panelTimeout: Duration = Duration.ofHours(2),
    val customerTimeout: Duration = Duration.ofMinutes(30),
)

@Component
class AccountSessions(
    private val securityContextRepository: SecurityContextRepository,
    private val csrfTokenRepository: CsrfTokenRepository,
    private val timeouts: SessionTimeoutProperties,
) {
    fun start(authentication: Authentication, request: HttpServletRequest, response: HttpServletResponse) {
        val principal = authentication.principal as AccountPrincipal
        request.getSession(false)?.let { request.changeSessionId() }
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = authentication
        SecurityContextHolder.setContext(context)
        securityContextRepository.saveContext(context, request, response)
        request.getSession(true).maxInactiveInterval = timeoutOf(principal.accountType).toSeconds().toInt()
        csrfTokenRepository.saveToken(csrfTokenRepository.generateToken(request), request, response)
    }

    fun end(authentication: Authentication?, request: HttpServletRequest, response: HttpServletResponse) {
        SecurityContextLogoutHandler().logout(request, response, authentication)
        csrfTokenRepository.saveToken(null, request, response)
    }

    private fun timeoutOf(accountType: AccountType): Duration = when (accountType) {
        AccountType.TEAM_MEMBER -> timeouts.panelTimeout
        AccountType.CUSTOMER -> timeouts.customerTimeout
    }
}
