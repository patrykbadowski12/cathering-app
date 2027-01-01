package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.LoginCode
import com.cateringplatform.account.domain.LoginCodeRepository
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
class LoginCodeRepositoryImpl(private val jpaRepository: LoginCodeJpaRepository) : LoginCodeRepository {

    @Transactional
    override fun save(loginCode: LoginCode): LoginCode {
        val existing = jpaRepository.findById(loginCode.id.value).orElse(null)
            ?: return jpaRepository.saveAndFlush(LoginCodeEntity.fromDomain(loginCode)).toDomain()
        existing.updateFromDomain(loginCode)
        jpaRepository.flush()
        return existing.toDomain()
    }

    override fun findLatestByAccount(tenantId: TenantId, accountType: AccountType, accountId: UUID): LoginCode? =
        jpaRepository.findFirstByTenantIdAndAccountTypeAndAccountIdOrderByIssuedAtDesc(
            tenantId.value,
            accountType,
            accountId,
        )?.toDomain()
}
