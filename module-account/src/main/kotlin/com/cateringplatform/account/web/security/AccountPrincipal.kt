package com.cateringplatform.account.web.security

import com.cateringplatform.account.application.LoginAccount
import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.authority.SimpleGrantedAuthority
import java.io.Serializable
import java.util.UUID

data class AccountPrincipal(
    val tenantId: UUID,
    val accountType: AccountType,
    val accountId: UUID,
) : Serializable {
    override fun toString(): String = accountId.toString()

    private companion object {
        private const val serialVersionUID = 1L
    }
}

fun accountAuthentication(tenantId: TenantId, account: LoginAccount): Authentication =
    authentication(AccountPrincipal(tenantId.value, account.accountType, account.accountId), account.teamRole)

fun teamMemberAuthentication(tenantId: TenantId, member: TeamMember): Authentication =
    authentication(AccountPrincipal(tenantId.value, AccountType.TEAM_MEMBER, member.id.value), member.role)

private fun authentication(principal: AccountPrincipal, teamRole: TeamRole?): Authentication {
    val role = teamRole?.name ?: principal.accountType.name
    return UsernamePasswordAuthenticationToken.authenticated(
        principal,
        null,
        listOf(SimpleGrantedAuthority("ROLE_$role")),
    )
}
