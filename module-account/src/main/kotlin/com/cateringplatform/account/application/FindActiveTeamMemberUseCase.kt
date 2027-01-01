package com.cateringplatform.account.application

import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamMemberId
import com.cateringplatform.account.domain.TeamMemberStatus
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional

@Transactional(readOnly = true)
class FindActiveTeamMemberUseCase(private val teams: TeamRepository) {
    fun execute(tenantId: TenantId, memberId: TeamMemberId): TeamMember? = teams.findByTenantId(tenantId)
        ?.members
        ?.firstOrNull { it.id == memberId && it.status == TeamMemberStatus.ACTIVE }
}
