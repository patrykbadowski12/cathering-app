package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.domain.AccountType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface LoginCodeJpaRepository : JpaRepository<LoginCodeEntity, UUID> {
    fun findFirstByTenantIdAndAccountTypeAndAccountIdOrderByIssuedAtDesc(
        tenantId: UUID,
        accountType: AccountType,
        accountId: UUID,
    ): LoginCodeEntity?
}
