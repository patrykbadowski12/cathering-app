package com.cateringplatform.account.domain

import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId

interface CustomerAccountRepository {
    fun save(account: CustomerAccount): CustomerAccount
    fun findById(tenantId: TenantId, id: CustomerAccountId): CustomerAccount?
    fun findByEmail(tenantId: TenantId, email: EmailAddress): CustomerAccount?
}
