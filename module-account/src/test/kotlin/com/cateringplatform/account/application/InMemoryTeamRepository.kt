package com.cateringplatform.account.application

import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.shared.tenant.TenantId

class InMemoryTeamRepository : TeamRepository {

    private val teams = LinkedHashMap<TenantId, Team>()

    override fun save(team: Team): Team {
        teams[team.tenantId] = team
        return team
    }

    override fun findByTenantId(tenantId: TenantId): Team? = teams[tenantId]
}
