package com.cateringplatform.menu.infrastructure

import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.menu.application.DeleteMenuDayUseCase
import com.cateringplatform.menu.application.GetDietMenuUseCase
import com.cateringplatform.menu.application.GetShopMenuUseCase
import com.cateringplatform.menu.application.MealSuggestions
import com.cateringplatform.menu.application.SaveMenuDayUseCase
import com.cateringplatform.menu.application.SuggestMealsUseCase
import com.cateringplatform.menu.domain.MenuDayRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class MenuModuleConfig {

    @Bean
    fun getDietMenuUseCase(menuDays: MenuDayRepository, diets: DietRepository) = GetDietMenuUseCase(menuDays, diets)

    @Bean
    fun saveMenuDayUseCase(menuDays: MenuDayRepository, diets: DietRepository, clock: Clock) =
        SaveMenuDayUseCase(menuDays, diets, clock)

    @Bean
    fun deleteMenuDayUseCase(menuDays: MenuDayRepository, diets: DietRepository, clock: Clock) =
        DeleteMenuDayUseCase(menuDays, diets, clock)

    @Bean
    fun getShopMenuUseCase(menuDays: MenuDayRepository, diets: DietRepository) = GetShopMenuUseCase(menuDays, diets)

    @Bean
    fun suggestMealsUseCase(suggestions: MealSuggestions) = SuggestMealsUseCase(suggestions)
}
