package com.cateringplatform.account.web.security

import com.cateringplatform.account.application.LoginAccounts
import com.cateringplatform.shared.tenant.TenantId
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

class ActiveAccountFilter(private val accounts: LoginAccounts) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val context = SecurityContextHolder.getContext()
        val principal = context.authentication?.principal as? AccountPrincipal
        if (principal != null) {
            val tenantId = TenantId(principal.tenantId)
            val account = accounts.findActive(tenantId, principal.accountType, principal.accountId)
            if (account == null) {
                SecurityContextHolder.clearContext()
                request.getSession(false)?.invalidate()
            } else {
                context.authentication = accountAuthentication(tenantId, account)
            }
        }
        filterChain.doFilter(request, response)
    }
}
