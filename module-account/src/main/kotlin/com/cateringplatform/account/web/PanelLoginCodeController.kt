package com.cateringplatform.account.web

import com.cateringplatform.account.application.RequestTeamMemberLoginCodeUseCase
import com.cateringplatform.account.web.security.LoginCodeRateLimiter
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantContext
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.Duration
import kotlin.math.ceil
import kotlin.math.max

data class RequestLoginCodeRequest(
    @field:NotBlank
    @field:Size(max = EmailAddress.MAX_LENGTH)
    val email: String,
) {
    override fun toString(): String = "RequestLoginCodeRequest(email=***)"
}

@RestController
@RequestMapping("/api/v1/admin/auth/login-codes")
@Tag(name = "PanelLogin", description = "Passwordless login of team members to the admin panel")
class PanelLoginCodeController(
    private val requestLoginCodeUseCase: RequestTeamMemberLoginCodeUseCase,
    private val rateLimiter: LoginCodeRateLimiter,
) {

    @Operation(
        summary = "Request a login code by email",
        description = "Accepted within the limits per email and per IP; a code is mailed only to an active team member",
    )
    @ApiResponse(responseCode = "202", description = "Request accepted")
    @ApiResponse(
        responseCode = "400",
        description = "Email missing or malformed (field error on `email`)",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "429",
        description = "Too many requests for this email or IP; the Retry-After header gives the wait in seconds",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun requestCode(@Valid @RequestBody body: RequestLoginCodeRequest, request: HttpServletRequest) {
        val tenantId = TenantContext.get()
        val email = EmailAddress.of(body.email)
        rateLimiter.tryAcquire("${tenantId.value}:${email.value}", request.remoteAddr)
            ?.let { throw LoginCodeRateLimitExceededException(it) }
        requestLoginCodeUseCase.execute(tenantId, email)
    }

    @ExceptionHandler(LoginCodeRateLimitExceededException::class)
    fun handleRateLimit(ex: LoginCodeRateLimitExceededException): ResponseEntity<ProblemDetail> {
        val retryAfterSeconds = max(1, ceil(ex.retryAfter.toMillis() / 1000.0).toLong())
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
            .header(HttpHeaders.RETRY_AFTER, retryAfterSeconds.toString())
            .body(ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, "Too many login code requests"))
    }
}

class LoginCodeRateLimitExceededException(val retryAfter: Duration) : RuntimeException("Login code rate limit exceeded")
