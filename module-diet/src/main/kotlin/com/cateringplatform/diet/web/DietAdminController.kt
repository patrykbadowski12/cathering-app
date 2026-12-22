package com.cateringplatform.diet.web

import com.cateringplatform.diet.application.ActivateDietUseCase
import com.cateringplatform.diet.application.ActivateDietVariantUseCase
import com.cateringplatform.diet.application.AddDietVariantUseCase
import com.cateringplatform.diet.application.ChangeDietVariantPriceUseCase
import com.cateringplatform.diet.application.CreateDietUseCase
import com.cateringplatform.diet.application.DeactivateDietUseCase
import com.cateringplatform.diet.application.DeactivateDietVariantUseCase
import com.cateringplatform.diet.application.GetDietUseCase
import com.cateringplatform.diet.application.GetDietsUseCase
import com.cateringplatform.diet.application.UpdateDietUseCase
import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietVariantId
import com.cateringplatform.shared.tenant.TenantContext
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.util.UriComponentsBuilder
import java.util.UUID

private const val PROBLEM_JSON = "application/problem+json"

@RestController
@RequestMapping("/api/v1/admin/diets")
@Tag(name = "DietAdmin", description = "Diet management for the catering owner")
class DietAdminController(
    private val getDietsUseCase: GetDietsUseCase,
    private val getDietUseCase: GetDietUseCase,
    private val createDietUseCase: CreateDietUseCase,
    private val updateDietUseCase: UpdateDietUseCase,
    private val activateDietUseCase: ActivateDietUseCase,
    private val deactivateDietUseCase: DeactivateDietUseCase,
    private val addDietVariantUseCase: AddDietVariantUseCase,
    private val changeDietVariantPriceUseCase: ChangeDietVariantPriceUseCase,
    private val activateDietVariantUseCase: ActivateDietVariantUseCase,
    private val deactivateDietVariantUseCase: DeactivateDietVariantUseCase,
) {

    @Operation(summary = "List all diets of the tenant, including inactive ones")
    @GetMapping
    fun getDiets(): List<DietAdminResponse> =
        getDietsUseCase.execute(TenantContext.get()).map { DietAdminResponse.fromDomain(it) }

    @Operation(summary = "Get a diet with its variants")
    @ApiResponse(responseCode = "200", description = "Diet")
    @ApiResponse(
        responseCode = "404",
        description = "Diet not found",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @GetMapping("/{dietId}")
    fun getDiet(@PathVariable dietId: UUID): DietAdminResponse =
        DietAdminResponse.fromDomain(getDietUseCase.execute(DietId(dietId), TenantContext.get()))

    @Operation(summary = "Create a diet with its first variant")
    @ApiResponse(responseCode = "201", description = "Diet created")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "409",
        description = "Slug derived from the name is already taken in the tenant (field error on `name`)",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PostMapping
    fun createDiet(
        @RequestBody @Valid request: CreateDietRequest,
        uriComponentsBuilder: UriComponentsBuilder,
    ): ResponseEntity<DietAdminResponse> {
        val response = DietAdminResponse.fromDomain(createDietUseCase.execute(request.toCommand(), TenantContext.get()))
        val location = uriComponentsBuilder
            .path("/api/v1/admin/diets/{id}")
            .buildAndExpand(response.id)
            .toUri()
        return ResponseEntity.created(location).body(response)
    }

    @Operation(summary = "Change name and description of a diet (the slug stays unchanged)")
    @ApiResponse(responseCode = "200", description = "Diet updated")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Diet not found",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PutMapping("/{dietId}")
    fun updateDiet(@PathVariable dietId: UUID, @RequestBody @Valid request: UpdateDietRequest): DietAdminResponse =
        DietAdminResponse.fromDomain(updateDietUseCase.execute(request.toCommand(DietId(dietId)), TenantContext.get()))

    @Operation(summary = "Activate a diet")
    @ApiResponse(responseCode = "200", description = "Diet activated")
    @ApiResponse(
        responseCode = "400",
        description = "Diet has no active variant",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Diet not found",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PostMapping("/{dietId}/activate")
    fun activateDiet(@PathVariable dietId: UUID): DietAdminResponse =
        DietAdminResponse.fromDomain(activateDietUseCase.execute(DietId(dietId), TenantContext.get()))

    @Operation(summary = "Deactivate a diet")
    @ApiResponse(responseCode = "200", description = "Diet deactivated")
    @ApiResponse(
        responseCode = "404",
        description = "Diet not found",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PostMapping("/{dietId}/deactivate")
    fun deactivateDiet(@PathVariable dietId: UUID): DietAdminResponse =
        DietAdminResponse.fromDomain(deactivateDietUseCase.execute(DietId(dietId), TenantContext.get()))

    @Operation(summary = "Add a variant to a diet")
    @ApiResponse(responseCode = "201", description = "Variant added, returns the whole diet")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request or a variant with this kcal already exists",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Diet not found",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PostMapping("/{dietId}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    fun addVariant(@PathVariable dietId: UUID, @RequestBody @Valid request: DietVariantRequest): DietAdminResponse =
        DietAdminResponse.fromDomain(
            addDietVariantUseCase.execute(request.toCommand(DietId(dietId)), TenantContext.get()),
        )

    @Operation(summary = "Change the price of a variant")
    @ApiResponse(responseCode = "200", description = "Price changed, returns the whole diet")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Diet or variant not found",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PatchMapping("/{dietId}/variants/{variantId}")
    fun changeVariantPrice(
        @PathVariable dietId: UUID,
        @PathVariable variantId: UUID,
        @RequestBody @Valid request: ChangeDietVariantPriceRequest,
    ): DietAdminResponse = DietAdminResponse.fromDomain(
        changeDietVariantPriceUseCase.execute(
            request.toCommand(DietId(dietId), DietVariantId(variantId)),
            TenantContext.get(),
        ),
    )

    @Operation(summary = "Activate a variant")
    @ApiResponse(responseCode = "200", description = "Variant activated, returns the whole diet")
    @ApiResponse(
        responseCode = "404",
        description = "Diet or variant not found",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PostMapping("/{dietId}/variants/{variantId}/activate")
    fun activateVariant(@PathVariable dietId: UUID, @PathVariable variantId: UUID): DietAdminResponse =
        DietAdminResponse.fromDomain(
            activateDietVariantUseCase.execute(DietId(dietId), DietVariantId(variantId), TenantContext.get()),
        )

    @Operation(summary = "Deactivate a variant")
    @ApiResponse(responseCode = "200", description = "Variant deactivated, returns the whole diet")
    @ApiResponse(
        responseCode = "400",
        description = "The variant is the last active variant of an active diet",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Diet or variant not found",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PostMapping("/{dietId}/variants/{variantId}/deactivate")
    fun deactivateVariant(@PathVariable dietId: UUID, @PathVariable variantId: UUID): DietAdminResponse =
        DietAdminResponse.fromDomain(
            deactivateDietVariantUseCase.execute(DietId(dietId), DietVariantId(variantId), TenantContext.get()),
        )
}
