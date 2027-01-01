package com.cateringplatform.account.application

import com.cateringplatform.account.domain.ActivationLinkIssued
import com.cateringplatform.account.domain.LoginCodeIssued

interface AccountEvents {
    fun publish(event: ActivationLinkIssued)
    fun publish(event: LoginCodeIssued)
}
