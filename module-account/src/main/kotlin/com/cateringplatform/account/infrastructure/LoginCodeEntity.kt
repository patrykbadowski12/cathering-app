package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.LoginCode
import com.cateringplatform.account.domain.LoginCodeId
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
@Table(name = "login_codes")
class LoginCodeEntity(
    @Id
    private val id: UUID,
    private val tenantId: UUID,
    @Enumerated(EnumType.STRING)
    private val accountType: AccountType,
    private val accountId: UUID,
    private val codeHash: String,
    private val issuedAt: Instant,
    private val expiresAt: Instant,
    private var failedAttempts: Int,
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

    fun toDomain() = LoginCode(
        id = LoginCodeId(id),
        tenantId = TenantId(tenantId),
        accountType = accountType,
        accountId = accountId,
        codeHash = codeHash,
        issuedAt = issuedAt,
        expiresAt = expiresAt,
        failedAttempts = failedAttempts,
        usedAt = usedAt,
        revokedAt = revokedAt,
    )

    internal fun updateFromDomain(loginCode: LoginCode) {
        failedAttempts = loginCode.failedAttempts
        usedAt = loginCode.usedAt
        revokedAt = loginCode.revokedAt
    }

    override fun toString(): String = "LoginCodeEntity(id=$id)"

    companion object {
        fun fromDomain(loginCode: LoginCode) = LoginCodeEntity(
            id = loginCode.id.value,
            tenantId = loginCode.tenantId.value,
            accountType = loginCode.accountType,
            accountId = loginCode.accountId,
            codeHash = loginCode.codeHash,
            issuedAt = loginCode.issuedAt,
            expiresAt = loginCode.expiresAt,
            failedAttempts = loginCode.failedAttempts,
            usedAt = loginCode.usedAt,
            revokedAt = loginCode.revokedAt,
        )
    }
}
