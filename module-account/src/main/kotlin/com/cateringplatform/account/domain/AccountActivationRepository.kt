package com.cateringplatform.account.domain

import com.cateringplatform.shared.tenant.TenantId
import java.util.UUID

interface AccountActivationRepository {
    fun save(activation: AccountActivation): AccountActivation
    fun findByTokenHash(tenantId: TenantId, tokenHash: String): AccountActivation?
    fun findPendingByAccount(tenantId: TenantId, accountType: AccountType, accountId: UUID): List<AccountActivation>
}
