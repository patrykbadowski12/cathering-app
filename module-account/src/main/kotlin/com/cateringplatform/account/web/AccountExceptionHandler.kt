package com.cateringplatform.account.web

import com.cateringplatform.account.application.LoginCodeRateLimitExceededException
import com.cateringplatform.account.domain.InvalidLoginCodeException
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice
import kotlin.math.ceil
import kotlin.math.max

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackageClasses = [AccountExceptionHandler::class])
class AccountExceptionHandler {

    @ExceptionHandler(InvalidLoginCodeException::class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    fun handleInvalidLoginCode(ex: InvalidLoginCodeException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Login code is invalid or has expired")

    @ExceptionHandler(LoginCodeRateLimitExceededException::class)
    fun handleRateLimit(ex: LoginCodeRateLimitExceededException): ResponseEntity<ProblemDetail> {
        val retryAfterSeconds = max(1, ceil(ex.retryAfter.toMillis() / 1000.0).toLong())
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
            .header(HttpHeaders.RETRY_AFTER, retryAfterSeconds.toString())
            .body(ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, "Too many login code requests"))
    }
}
