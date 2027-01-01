package com.cateringplatform.account.web.security

import com.cateringplatform.account.application.FindActiveTeamMemberUseCase
import com.cateringplatform.account.domain.TeamMemberId
import com.cateringplatform.shared.tenant.TenantId
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

class ActivePanelMemberFilter(private val findActiveMember: FindActiveTeamMemberUseCase) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val context = SecurityContextHolder.getContext()
        val principal = context.authentication?.principal as? PanelPrincipal
        if (principal != null) {
            val tenantId = TenantId(principal.tenantId)
            val member = findActiveMember.execute(tenantId, TeamMemberId(principal.memberId))
            if (member == null) {
                SecurityContextHolder.clearContext()
                request.getSession(false)?.invalidate()
            } else {
                context.authentication = panelAuthentication(tenantId, member)
            }
        }
        filterChain.doFilter(request, response)
    }
}
