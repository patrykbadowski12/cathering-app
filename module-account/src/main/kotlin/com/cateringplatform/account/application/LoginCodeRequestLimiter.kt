package com.cateringplatform.account.application

import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import java.time.Duration

interface LoginCodeRequestLimiter {
    fun tryAcquire(tenantId: TenantId, email: EmailAddress): Duration?
}
