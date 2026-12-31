package com.cateringplatform.account.application

import com.cateringplatform.account.domain.ActivationLinkIssued

interface AccountEvents {
    fun publish(event: ActivationLinkIssued)
}
