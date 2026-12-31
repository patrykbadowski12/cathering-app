package com.cateringplatform.account.web

import com.cateringplatform.account.application.ActivateAccountUseCase
import com.cateringplatform.shared.tenant.TenantContext
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

data class ActivateAccountRequest(
    @field:NotBlank
    @field:Size(max = 100)
    val token: String,
)

@RestController
@RequestMapping("/api/v1/shop/account-activations")
@Tag(name = "AccountActivation", description = "Activation of panel and customer accounts with a link from an email")
class AccountActivationController(private val activateAccountUseCase: ActivateAccountUseCase) {

    @Operation(summary = "Activate an account with the token from the activation link")
    @ApiResponse(responseCode = "204", description = "Account activated")
    @ApiResponse(
        responseCode = "400",
        description = "Token is unknown, used, revoked or expired (field error on `token`)",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun activate(@Valid @RequestBody request: ActivateAccountRequest) {
        activateAccountUseCase.execute(TenantContext.get(), request.token)
    }
}
