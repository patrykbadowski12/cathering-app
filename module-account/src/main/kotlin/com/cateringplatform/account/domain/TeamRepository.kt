package com.cateringplatform.account.domain

import com.cateringplatform.shared.tenant.TenantId

interface TeamRepository {
    fun save(team: Team): Team
    fun findByTenantId(tenantId: TenantId): Team?
}
