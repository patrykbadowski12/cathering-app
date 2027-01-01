package com.cateringplatform.account.web

import com.cateringplatform.account.application.FindActiveTeamMemberUseCase
import com.cateringplatform.account.application.VerifyTeamMemberLoginCodeUseCase
import com.cateringplatform.account.domain.InvalidLoginCodeException
import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamMemberId
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.account.web.security.PanelPrincipal
import com.cateringplatform.account.web.security.panelAuthentication
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantContext
import com.cateringplatform.shared.tenant.TenantId
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.security.core.Authentication
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.csrf.CsrfTokenRepository
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class PanelLoginRequest(
    @field:NotBlank
    @field:Size(max = EmailAddress.MAX_LENGTH)
    val email: String,
    @field:NotBlank
    @field:Pattern(regexp = "^\\d{6}$", message = "must be 6 digits")
    val code: String,
) {
    override fun toString(): String = "PanelLoginRequest(email=***, code=***)"
}

data class PanelUserResponse(
    val memberId: UUID,
    val email: String,
    val role: TeamRole,
) {
    override fun toString(): String = "PanelUserResponse(memberId=$memberId, role=$role)"

    companion object {
        fun from(member: TeamMember) = PanelUserResponse(member.id.value, member.email.value, member.role)
    }
}

@RestController
@RequestMapping("/api/v1/admin/auth")
@Tag(name = "PanelLogin", description = "Passwordless login of team members to the admin panel")
class PanelSessionController(
    private val verifyLoginCode: VerifyTeamMemberLoginCodeUseCase,
    private val findActiveMember: FindActiveTeamMemberUseCase,
    private val securityContextRepository: SecurityContextRepository,
    private val csrfTokenRepository: CsrfTokenRepository,
) {

    @Operation(
        summary = "Log in with a login code",
        description = "Starts a session cookie; requires the X-XSRF-TOKEN header like every other state-changing call",
    )
    @ApiResponse(responseCode = "200", description = "Logged in")
    @ApiResponse(
        responseCode = "400",
        description = "Email or code missing or malformed (field errors)",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "401",
        description = "Code wrong, expired, used, or the account is not active",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PostMapping("/session")
    fun logIn(
        @Valid @RequestBody body: PanelLoginRequest,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): PanelUserResponse {
        val tenantId = TenantContext.get()
        val memberId = verifyLoginCode.execute(tenantId, EmailAddress.of(body.email), body.code)
        val member = findActiveMember.execute(tenantId, memberId) ?: throw InvalidLoginCodeException()
        startSession(tenantId, member, request, response)
        return PanelUserResponse.from(member)
    }

    @Operation(summary = "Current panel user")
    @ApiResponse(responseCode = "200", description = "Logged-in team member")
    @ApiResponse(
        responseCode = "401",
        description = "Not logged in",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @GetMapping("/me")
    fun me(@AuthenticationPrincipal principal: PanelPrincipal): PanelUserResponse {
        val member = findActiveMember.execute(TenantId(principal.tenantId), TeamMemberId(principal.memberId))
            ?: throw IllegalStateException("Active member expected for an authenticated request")
        return PanelUserResponse.from(member)
    }

    @Operation(summary = "Log out", description = "Ends the session; succeeds also without one")
    @ApiResponse(responseCode = "204", description = "Logged out")
    @DeleteMapping("/session")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logOut(request: HttpServletRequest, response: HttpServletResponse, authentication: Authentication?) {
        SecurityContextLogoutHandler().logout(request, response, authentication)
        csrfTokenRepository.saveToken(null, request, response)
    }

    @ExceptionHandler(InvalidLoginCodeException::class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    fun handleInvalidCode(): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Login code is invalid or has expired")

    private fun startSession(
        tenantId: TenantId,
        member: TeamMember,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ) {
        request.getSession(false)?.let { request.changeSessionId() }
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = panelAuthentication(tenantId, member)
        SecurityContextHolder.setContext(context)
        securityContextRepository.saveContext(context, request, response)
        csrfTokenRepository.saveToken(csrfTokenRepository.generateToken(request), request, response)
    }
}
