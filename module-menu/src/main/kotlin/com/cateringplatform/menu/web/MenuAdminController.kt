package com.cateringplatform.menu.web

import com.cateringplatform.menu.application.DeleteMenuDayUseCase
import com.cateringplatform.menu.application.GetDietMenuUseCase
import com.cateringplatform.menu.application.SaveMenuDayUseCase
import com.cateringplatform.menu.domain.MenuPeriod
import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.tenant.TenantContext
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.format.annotation.DateTimeFormat.ISO
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/admin/diets/{dietId}/menu")
@Tag(name = "MenuAdmin", description = "Menu of a diet managed by the catering owner")
class MenuAdminController(
    private val getDietMenuUseCase: GetDietMenuUseCase,
    private val saveMenuDayUseCase: SaveMenuDayUseCase,
    private val deleteMenuDayUseCase: DeleteMenuDayUseCase,
) {

    @Operation(summary = "Get menu days of a diet in a date range (both ends inclusive, at most 31 days)")
    @ApiResponse(responseCode = "200", description = "Menu days sorted by date; days without a menu are omitted")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid date range",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Diet not found",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @GetMapping
    fun getMenu(
        @PathVariable dietId: UUID,
        @RequestParam @DateTimeFormat(iso = ISO.DATE) from: LocalDate,
        @RequestParam @DateTimeFormat(iso = ISO.DATE) to: LocalDate,
    ): List<MenuDayAdminResponse> = getDietMenuUseCase
        .execute(DietId(dietId), MenuPeriod(from, to), TenantContext.get())
        .map { MenuDayAdminResponse.fromDomain(it) }

    @Operation(summary = "Create or replace the menu of a day")
    @ApiResponse(responseCode = "200", description = "Menu day saved")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid meals or a day in the past (field error on `date`)",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Diet not found",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "409",
        description = "The day was created concurrently by another request",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @PutMapping("/{date}")
    fun saveMenuDay(
        @PathVariable dietId: UUID,
        @PathVariable @DateTimeFormat(iso = ISO.DATE) date: LocalDate,
        @RequestBody @Valid request: SaveMenuDayRequest,
    ): MenuDayAdminResponse = MenuDayAdminResponse.fromDomain(
        saveMenuDayUseCase.execute(request.toCommand(DietId(dietId), date), TenantContext.get()),
    )

    @Operation(summary = "Delete the menu of a day")
    @ApiResponse(responseCode = "204", description = "Menu day deleted")
    @ApiResponse(
        responseCode = "400",
        description = "Day in the past (field error on `date`)",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Diet or menu day not found",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @DeleteMapping("/{date}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteMenuDay(@PathVariable dietId: UUID, @PathVariable @DateTimeFormat(iso = ISO.DATE) date: LocalDate) {
        deleteMenuDayUseCase.execute(DietId(dietId), date, TenantContext.get())
    }
}
