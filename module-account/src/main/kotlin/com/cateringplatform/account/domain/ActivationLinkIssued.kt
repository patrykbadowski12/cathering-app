package com.cateringplatform.account.domain

import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import java.time.Instant

class ActivationLinkIssued(
    val tenantId: TenantId,
    val accountType: AccountType,
    val email: EmailAddress,
    val token: ActivationToken,
    val expiresAt: Instant,
) {
    override fun toString(): String =
        "ActivationLinkIssued(tenantId=$tenantId, accountType=$accountType, expiresAt=$expiresAt)"
}
