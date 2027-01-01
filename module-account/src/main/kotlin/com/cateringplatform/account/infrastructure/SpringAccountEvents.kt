package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.application.AccountEvents
import com.cateringplatform.account.domain.ActivationLinkIssued
import com.cateringplatform.account.domain.LoginCodeIssued
import org.springframework.context.ApplicationEventPublisher

class SpringAccountEvents(private val publisher: ApplicationEventPublisher) : AccountEvents {
    override fun publish(event: ActivationLinkIssued) {
        publisher.publishEvent(event)
    }

    override fun publish(event: LoginCodeIssued) {
        publisher.publishEvent(event)
    }
}
