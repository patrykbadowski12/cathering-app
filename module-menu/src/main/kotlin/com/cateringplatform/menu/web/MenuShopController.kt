package com.cateringplatform.menu.web

import com.cateringplatform.menu.application.GetShopMenuUseCase
import com.cateringplatform.menu.domain.MenuPeriod
import com.cateringplatform.shared.tenant.TenantContext
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.format.annotation.DateTimeFormat.ISO
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
@RequestMapping("/api/v1/shop/diets/{slug}/menu")
@Tag(name = "MenuShop", description = "Menu of a diet shown to customers")
class MenuShopController(private val getShopMenuUseCase: GetShopMenuUseCase) {

    @Operation(summary = "Get menu of an active diet in a date range (both ends inclusive, at most 31 days)")
    @ApiResponse(responseCode = "200", description = "Menu with meal kcal scaled to the chosen variant")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid date range (field error on `to`) or kcal of no active variant (field error on `kcal`)",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Diet does not exist or is inactive",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @GetMapping
    fun getMenu(
        @PathVariable slug: String,
        @RequestParam @DateTimeFormat(iso = ISO.DATE) from: LocalDate,
        @RequestParam @DateTimeFormat(iso = ISO.DATE) to: LocalDate,
        @Parameter(description = "Kcal of an active variant; the lowest active variant when omitted")
        @RequestParam(required = false)
        kcal: Int?,
    ): ShopMenuResponse = ShopMenuResponse.fromApplication(
        getShopMenuUseCase.execute(slug, MenuPeriod(from, to), kcal, TenantContext.get()),
    )
}
