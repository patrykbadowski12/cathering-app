package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.domain.AccountActivation
import com.cateringplatform.account.domain.AccountActivationId
import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.shared.tenant.TenantId
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Table
import jakarta.persistence.Transient
import org.springframework.data.domain.Persistable
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "account_activations")
class AccountActivationEntity(
    @Id
    private val id: UUID,
    private val tenantId: UUID,
    @Enumerated(EnumType.STRING)
    private val accountType: AccountType,
    private val accountId: UUID,
    private val tokenHash: String,
    private val expiresAt: Instant,
    private var usedAt: Instant?,
    private var revokedAt: Instant?,
) : AuditableEntity(),
    Persistable<UUID> {

    @Transient
    private var newEntity: Boolean = true

    override fun getId(): UUID = id
    override fun isNew(): Boolean = newEntity

    @PostPersist
    @PostLoad
    private fun markNotNew() {
        newEntity = false
    }

    fun toDomain() = AccountActivation(
        id = AccountActivationId(id),
        tenantId = TenantId(tenantId),
        accountType = accountType,
        accountId = accountId,
        tokenHash = tokenHash,
        expiresAt = expiresAt,
        usedAt = usedAt,
        revokedAt = revokedAt,
    )

    internal fun updateFromDomain(activation: AccountActivation) {
        usedAt = activation.usedAt
        revokedAt = activation.revokedAt
    }

    override fun toString(): String = "AccountActivationEntity(id=$id)"

    companion object {
        fun fromDomain(activation: AccountActivation) = AccountActivationEntity(
            id = activation.id.value,
            tenantId = activation.tenantId.value,
            accountType = activation.accountType,
            accountId = activation.accountId,
            tokenHash = activation.tokenHash,
            expiresAt = activation.expiresAt,
            usedAt = activation.usedAt,
            revokedAt = activation.revokedAt,
        )
    }
}
