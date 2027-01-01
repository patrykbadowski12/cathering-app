package com.cateringplatform.account.web.security

import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.authority.SimpleGrantedAuthority
import java.io.Serializable
import java.util.UUID

data class PanelPrincipal(
    val tenantId: UUID,
    val memberId: UUID,
) : Serializable {
    override fun toString(): String = memberId.toString()

    private companion object {
        private const val serialVersionUID = 1L
    }
}

fun panelAuthentication(tenantId: TenantId, member: TeamMember): Authentication =
    UsernamePasswordAuthenticationToken.authenticated(
        PanelPrincipal(tenantId.value, member.id.value),
        null,
        listOf(SimpleGrantedAuthority("ROLE_${member.role.name}")),
    )
