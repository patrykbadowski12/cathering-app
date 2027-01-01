package com.cateringplatform.account.infrastructure

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "catering.security")
data class AccountSecurityProperties(val loginCodeKey: String) {
    override fun toString(): String = "AccountSecurityProperties(loginCodeKey=***)"
}
