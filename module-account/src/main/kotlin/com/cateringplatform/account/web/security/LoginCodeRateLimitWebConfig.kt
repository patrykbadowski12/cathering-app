package com.cateringplatform.account.web.security

import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Configuration
class LoginCodeRateLimitWebConfig(private val properties: IpLoginCodeLimitProperties) : WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(LoginCodeIpRateLimitInterceptor(properties))
            .addPathPatterns(
                "${AccountSecurityConfig.PANEL_AUTH_PATH}/login-codes",
                "${AccountSecurityConfig.SHOP_AUTH_PATH}/login-codes",
            )
    }
}
