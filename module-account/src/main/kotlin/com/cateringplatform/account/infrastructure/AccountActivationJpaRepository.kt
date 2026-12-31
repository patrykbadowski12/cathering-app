package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.domain.AccountType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface AccountActivationJpaRepository : JpaRepository<AccountActivationEntity, UUID> {
    fun findByTenantIdAndTokenHash(tenantId: UUID, tokenHash: String): AccountActivationEntity?

    fun findAllByTenantIdAndAccountTypeAndAccountIdAndUsedAtIsNullAndRevokedAtIsNull(
        tenantId: UUID,
        accountType: AccountType,
        accountId: UUID,
    ): List<AccountActivationEntity>
}
