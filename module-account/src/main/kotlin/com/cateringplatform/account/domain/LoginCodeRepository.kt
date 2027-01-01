package com.cateringplatform.account.domain

import com.cateringplatform.shared.tenant.TenantId
import java.util.UUID

interface LoginCodeRepository {
    fun save(loginCode: LoginCode): LoginCode
    fun findLatestByAccount(tenantId: TenantId, accountType: AccountType, accountId: UUID): LoginCode?
}
