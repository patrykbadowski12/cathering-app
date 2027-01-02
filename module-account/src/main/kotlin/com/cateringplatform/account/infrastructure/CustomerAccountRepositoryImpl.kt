package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.application.CustomerAccountConcurrentlyModifiedException
import com.cateringplatform.account.application.CustomerEmailAlreadyTakenException
import com.cateringplatform.account.domain.CustomerAccount
import com.cateringplatform.account.domain.CustomerAccountId
import com.cateringplatform.account.domain.CustomerAccountRepository
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class CustomerAccountRepositoryImpl(private val jpaRepository: CustomerAccountJpaRepository) :
    CustomerAccountRepository {

    @Transactional
    override fun save(account: CustomerAccount): CustomerAccount {
        if (!jpaRepository.existsById(account.id.value)) {
            return insert(account)
        }
        if (jpaRepository.incrementVersion(account.id.value, account.version) == 0) {
            throw CustomerAccountConcurrentlyModifiedException(account.id)
        }
        val entity = checkNotNull(
            jpaRepository.findWithHouseholdMembersByTenantIdAndId(account.tenantId.value, account.id.value),
        )
        entity.updateFromDomain(account, newVersion = account.version + 1)
        jpaRepository.flush()
        return entity.toDomain()
    }

    override fun findById(tenantId: TenantId, id: CustomerAccountId): CustomerAccount? =
        jpaRepository.findWithHouseholdMembersByTenantIdAndId(tenantId.value, id.value)?.toDomain()

    override fun findByEmail(tenantId: TenantId, email: EmailAddress): CustomerAccount? =
        jpaRepository.findByTenantIdAndEmail(tenantId.value, email.value)?.toDomain()

    private fun insert(account: CustomerAccount): CustomerAccount = try {
        jpaRepository.saveAndFlush(CustomerAccountEntity.fromDomain(account)).toDomain()
    } catch (ex: DataIntegrityViolationException) {
        if (ex.mostSpecificCause.message?.contains(EMAIL_CONSTRAINT) == true) {
            throw CustomerEmailAlreadyTakenException()
        }
        throw ex
    }

    private companion object {
        const val EMAIL_CONSTRAINT = "uq_customer_accounts_tenant_id_email"
    }
}
