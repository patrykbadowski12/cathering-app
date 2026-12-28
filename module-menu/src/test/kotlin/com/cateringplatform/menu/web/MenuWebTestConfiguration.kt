package com.cateringplatform.menu.web

import com.cateringplatform.menu.application.DeleteMenuDayUseCase
import com.cateringplatform.menu.application.GetDietMenuUseCase
import com.cateringplatform.menu.application.GetShopMenuUseCase
import com.cateringplatform.menu.application.InMemoryDietRepository
import com.cateringplatform.menu.application.InMemoryMenuDayRepository
import com.cateringplatform.menu.application.MealSuggestion
import com.cateringplatform.menu.application.MealSuggestions
import com.cateringplatform.menu.application.SaveMenuDayUseCase
import com.cateringplatform.menu.application.SuggestMealsUseCase
import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

@TestConfiguration(proxyBeanMethods = false)
class MenuWebTestConfiguration {
    @Bean
    fun clock(): Clock = Clock.fixed(TODAY.atStartOfDay(ZONE).plusHours(12).toInstant(), ZONE)

    @Bean
    fun inMemoryMenuDayRepository() = InMemoryMenuDayRepository()

    @Bean
    fun inMemoryDietRepository() = InMemoryDietRepository()

    @Bean
    fun getDietMenuUseCase(menuDays: InMemoryMenuDayRepository, diets: InMemoryDietRepository) =
        GetDietMenuUseCase(menuDays, diets)

    @Bean
    fun saveMenuDayUseCase(menuDays: InMemoryMenuDayRepository, diets: InMemoryDietRepository, clock: Clock) =
        SaveMenuDayUseCase(menuDays, diets, clock)

    @Bean
    fun deleteMenuDayUseCase(menuDays: InMemoryMenuDayRepository, diets: InMemoryDietRepository, clock: Clock) =
        DeleteMenuDayUseCase(menuDays, diets, clock)

    @Bean
    fun getShopMenuUseCase(menuDays: InMemoryMenuDayRepository, diets: InMemoryDietRepository) =
        GetShopMenuUseCase(menuDays, diets)

    @Bean
    fun suggestMealsUseCase() = SuggestMealsUseCase(
        object : MealSuggestions {
            override fun find(tenantId: TenantId, phrase: String, preferredType: MealType?, limit: Int) =
                listOf(MealSuggestion("Gulasz wołowy ($phrase, ${preferredType ?: "any"})", 700, false))
        },
    )

    companion object {
        val TODAY: LocalDate = LocalDate.of(2027, 1, 11)
        private val ZONE: ZoneId = ZoneId.of("Europe/Warsaw")
    }
}
