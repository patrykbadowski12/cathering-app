package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.domain.AccountActivation
import com.cateringplatform.account.domain.AccountActivationRepository
import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
class AccountActivationRepositoryImpl(private val jpaRepository: AccountActivationJpaRepository) :
    AccountActivationRepository {

    @Transactional
    override fun save(activation: AccountActivation): AccountActivation {
        val existing = jpaRepository.findById(activation.id.value).orElse(null)
            ?: return jpaRepository.saveAndFlush(AccountActivationEntity.fromDomain(activation)).toDomain()
        existing.updateFromDomain(activation)
        jpaRepository.flush()
        return existing.toDomain()
    }

    override fun findByTokenHash(tenantId: TenantId, tokenHash: String): AccountActivation? =
        jpaRepository.findByTenantIdAndTokenHash(tenantId.value, tokenHash)?.toDomain()

    override fun findPendingByAccount(tenantId: TenantId, accountType: AccountType, accountId: UUID) =
        jpaRepository.findAllByTenantIdAndAccountTypeAndAccountIdAndUsedAtIsNullAndRevokedAtIsNull(
            tenantId.value,
            accountType,
            accountId,
        ).map(AccountActivationEntity::toDomain)
}
