package com.cateringplatform.account.web.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class LoginCodeRateLimitConfig {
    @Bean
    fun loginCodeRateLimiter(properties: LoginCodeRateLimitProperties) = LoginCodeRateLimiter(properties)
}
