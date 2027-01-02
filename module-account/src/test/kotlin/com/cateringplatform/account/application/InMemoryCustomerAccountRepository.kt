package com.cateringplatform.account.application

import com.cateringplatform.account.domain.CustomerAccount
import com.cateringplatform.account.domain.CustomerAccountId
import com.cateringplatform.account.domain.CustomerAccountRepository
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId

class InMemoryCustomerAccountRepository : CustomerAccountRepository {

    private val accounts = LinkedHashMap<CustomerAccountId, CustomerAccount>()

    override fun save(account: CustomerAccount): CustomerAccount {
        accounts[account.id] = account
        return account
    }

    override fun findById(tenantId: TenantId, id: CustomerAccountId): CustomerAccount? =
        accounts[id]?.takeIf { it.tenantId == tenantId }

    override fun findByEmail(tenantId: TenantId, email: EmailAddress): CustomerAccount? =
        accounts.values.find { it.tenantId == tenantId && it.email == email }
}
