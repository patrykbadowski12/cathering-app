package com.cateringplatform.account.web

import com.cateringplatform.account.application.LoginAccount
import com.cateringplatform.account.application.LoginAccounts
import com.cateringplatform.account.application.VerifyLoginCodeUseCase
import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.InvalidLoginCodeException
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.account.web.security.AccountPrincipal
import com.cateringplatform.account.web.security.AccountSessions
import com.cateringplatform.account.web.security.accountAuthentication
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
import org.springframework.security.core.Authentication
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class CodeLoginRequest(
    @field:NotBlank
    @field:Size(max = EmailAddress.MAX_LENGTH)
    val email: String,
    @field:NotBlank
    @field:Pattern(regexp = "^\\d{6}$", message = "must be 6 digits")
    val code: String,
) {
    override fun toString(): String = "CodeLoginRequest(email=***, code=***)"
}

data class PanelUserResponse(
    val memberId: UUID,
    val email: String,
    val role: TeamRole,
) {
    override fun toString(): String = "PanelUserResponse(memberId=$memberId, role=$role)"

    companion object {
        fun from(account: LoginAccount) =
            PanelUserResponse(account.accountId, account.email.value, checkNotNull(account.teamRole))
    }
}

@RestController
@RequestMapping("/api/v1/admin/auth")
@Tag(name = "PanelLogin", description = "Passwordless login of team members to the admin panel")
class PanelSessionController(
    private val verifyLoginCode: VerifyLoginCodeUseCase,
    private val accounts: LoginAccounts,
    private val sessions: AccountSessions,
) {

    @Operation(
        summary = "Log in to the panel with a login code",
        description = "Starts a session cookie and ends any other session in this browser; requires X-XSRF-TOKEN",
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
        @Valid @RequestBody body: CodeLoginRequest,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): PanelUserResponse {
        val tenantId = TenantContext.get()
        val accountId = verifyLoginCode.execute(
            tenantId,
            AccountType.TEAM_MEMBER,
            EmailAddress.of(body.email),
            body.code,
        )
        val account = accounts.findActive(tenantId, AccountType.TEAM_MEMBER, accountId)
            ?: throw InvalidLoginCodeException()
        sessions.start(accountAuthentication(tenantId, account), request, response)
        return PanelUserResponse.from(account)
    }

    @Operation(summary = "Current panel user")
    @ApiResponse(responseCode = "200", description = "Logged-in team member")
    @ApiResponse(
        responseCode = "401",
        description = "Not logged in",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "403",
        description = "Logged in as a shop customer or in another catering",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @GetMapping("/me")
    fun me(@AuthenticationPrincipal principal: AccountPrincipal): PanelUserResponse {
        val account = accounts.findActive(TenantId(principal.tenantId), principal.accountType, principal.accountId)
            ?: throw IllegalStateException("Active account expected for an authenticated request")
        return PanelUserResponse.from(account)
    }

    @Operation(summary = "Log out of the panel", description = "Ends the session; succeeds also without one")
    @ApiResponse(responseCode = "204", description = "Logged out")
    @DeleteMapping("/session")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logOut(request: HttpServletRequest, response: HttpServletResponse, authentication: Authentication?) {
        sessions.end(authentication, request, response)
    }
}
