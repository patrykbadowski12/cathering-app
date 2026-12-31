package com.cateringplatform.account.application

import com.cateringplatform.account.domain.AccountActivation
import com.cateringplatform.account.domain.AccountActivationId
import com.cateringplatform.account.domain.AccountActivationRepository
import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.shared.tenant.TenantId
import java.util.UUID

class InMemoryAccountActivationRepository : AccountActivationRepository {

    private val activations = LinkedHashMap<AccountActivationId, AccountActivation>()

    val all: List<AccountActivation>
        get() = activations.values.toList()

    override fun save(activation: AccountActivation): AccountActivation {
        activations[activation.id] = activation
        return activation
    }

    override fun findByTokenHash(tenantId: TenantId, tokenHash: String): AccountActivation? =
        activations.values.find { it.tenantId == tenantId && it.tokenHash == tokenHash }

    override fun findPendingByAccount(tenantId: TenantId, accountType: AccountType, accountId: UUID) =
        activations.values.filter {
            it.tenantId == tenantId &&
                it.accountType == accountType &&
                it.accountId == accountId &&
                it.usedAt == null &&
                it.revokedAt == null
        }
}
