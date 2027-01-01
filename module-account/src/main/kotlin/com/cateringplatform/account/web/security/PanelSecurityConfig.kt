package com.cateringplatform.account.web.security

import com.cateringplatform.account.application.FindActiveTeamMemberUseCase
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
class PanelSecurityConfig {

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
        findActiveMember: FindActiveTeamMemberUseCase,
    ): SecurityFilterChain {
        http
            .securityContext { it.securityContextRepository(securityContextRepository) }
            .csrf { it.spa().csrfTokenRepository(csrfTokenRepository) }
            .addFilterAfter(ActivePanelMemberFilter(findActiveMember), SecurityContextHolderFilter::class.java)
            .addFilterAfter(CsrfCookieFilter(), CsrfFilter::class.java)
            .authorizeHttpRequests {
                it.requestMatchers(
                    PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "$AUTH_PATH/login-codes"),
                    PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "$AUTH_PATH/session"),
                    PathPatternRequestMatcher.pathPattern(HttpMethod.DELETE, "$AUTH_PATH/session"),
                ).permitAll()
                it.requestMatchers("/api/v1/admin/**").access(panelMemberOfRequestTenant())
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

    private fun panelMemberOfRequestTenant() = AuthorizationManager<RequestAuthorizationContext> { authentication, _ ->
        val principal = authentication.get()?.principal as? PanelPrincipal
        AuthorizationDecision(principal != null && principal.tenantId == TenantContext.get().value)
    }

    private fun HttpServletResponse.writeProblem(status: HttpStatus, detail: String) {
        this.status = status.value()
        contentType = MediaType.APPLICATION_PROBLEM_JSON_VALUE
        writer.write(
            """{"type":"about:blank","title":"${status.reasonPhrase}","status":${status.value()},"detail":"$detail"}""",
        )
    }

    companion object {
        const val AUTH_PATH = "/api/v1/admin/auth"
    }
}
