package com.cateringplatform.account.web.security

import com.cateringplatform.account.application.LoginAccounts
import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.shared.tenant.TenantContext
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.authorization.AuthorizationDecision
import org.springframework.security.authorization.AuthorizationManager
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.intercept.RequestAuthorizationContext
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextHolderFilter
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.security.web.csrf.CsrfFilter
import org.springframework.security.web.csrf.CsrfTokenRepository
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher

@Configuration
class AccountSecurityConfig {

    @Bean
    fun securityContextRepository(): SecurityContextRepository = HttpSessionSecurityContextRepository()

    @Bean
    fun csrfTokenRepository(): CsrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse()

    @Bean
    fun userDetailsService(): UserDetailsService = UserDetailsService { throw UsernameNotFoundException("No user") }

    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        securityContextRepository: SecurityContextRepository,
        csrfTokenRepository: CsrfTokenRepository,
        accounts: LoginAccounts,
    ): SecurityFilterChain {
        http
            .securityContext { it.securityContextRepository(securityContextRepository) }
            .csrf { it.spa().csrfTokenRepository(csrfTokenRepository) }
            .addFilterAfter(ActiveAccountFilter(accounts), SecurityContextHolderFilter::class.java)
            .addFilterAfter(CsrfCookieFilter(), CsrfFilter::class.java)
            .authorizeHttpRequests {
                it.requestMatchers(*publicAuthEndpoints(PANEL_AUTH_PATH), *publicAuthEndpoints(SHOP_AUTH_PATH))
                    .permitAll()
                it.requestMatchers("/api/v1/admin/**").access(accountOfRequestTenant(AccountType.TEAM_MEMBER))
                it.requestMatchers("$SHOP_AUTH_PATH/me", "/api/v1/shop/account/**")
                    .access(accountOfRequestTenant(AccountType.CUSTOMER))
                it.anyRequest().permitAll()
            }
            .exceptionHandling {
                it.authenticationEntryPoint { _, response, _ ->
                    response.writeProblem(HttpStatus.UNAUTHORIZED, "Authentication required")
                }
                it.accessDeniedHandler { _, response, _ ->
                    response.writeProblem(HttpStatus.FORBIDDEN, "Access denied")
                }
            }
            .requestCache { it.disable() }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .logout { it.disable() }
        return http.build()
    }

    private fun publicAuthEndpoints(authPath: String) = arrayOf(
        PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "$authPath/login-codes"),
        PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "$authPath/session"),
        PathPatternRequestMatcher.pathPattern(HttpMethod.DELETE, "$authPath/session"),
    )

    private fun accountOfRequestTenant(accountType: AccountType) =
        AuthorizationManager<RequestAuthorizationContext> { authentication, _ ->
            val principal = authentication.get()?.principal as? AccountPrincipal
            AuthorizationDecision(
                principal != null &&
                    principal.accountType == accountType &&
                    principal.tenantId == TenantContext.get().value,
            )
        }

    private fun HttpServletResponse.writeProblem(status: HttpStatus, detail: String) {
        this.status = status.value()
        contentType = MediaType.APPLICATION_PROBLEM_JSON_VALUE
        writer.write(
            """{"type":"about:blank","title":"${status.reasonPhrase}","status":${status.value()},"detail":"$detail"}""",
        )
    }

    companion object {
        const val PANEL_AUTH_PATH = "/api/v1/admin/auth"
        const val SHOP_AUTH_PATH = "/api/v1/shop/auth"
    }
}
