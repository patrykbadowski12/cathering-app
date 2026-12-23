package com.cateringplatform.diet.web

import com.cateringplatform.diet.application.GetShopDietUseCase
import com.cateringplatform.diet.application.ListShopDietsUseCase
import com.cateringplatform.shared.tenant.TenantContext
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/shop/diets")
@Tag(name = "DietShop", description = "Diets offered to customers")
class DietShopController(
    private val listShopDietsUseCase: ListShopDietsUseCase,
    private val getShopDietUseCase: GetShopDietUseCase,
) {

    @Operation(summary = "List active diets with their active variants, sorted by name")
    @GetMapping
    fun listDiets(): List<DietShopResponse> =
        listShopDietsUseCase.execute(TenantContext.get()).map { DietShopResponse.fromDomain(it) }

    @Operation(summary = "Get an active diet by its slug")
    @ApiResponse(responseCode = "200", description = "Diet")
    @ApiResponse(
        responseCode = "404",
        description = "Diet does not exist or is inactive",
        content = [Content(mediaType = "application/problem+json", schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @GetMapping("/{slug}")
    fun getDiet(@PathVariable slug: String): DietShopResponse =
        DietShopResponse.fromDomain(getShopDietUseCase.execute(slug, TenantContext.get()))
}
