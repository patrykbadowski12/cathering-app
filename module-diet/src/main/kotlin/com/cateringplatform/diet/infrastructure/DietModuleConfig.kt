package com.cateringplatform.diet.infrastructure

import com.cateringplatform.diet.application.ActivateDietUseCase
import com.cateringplatform.diet.application.ActivateDietVariantUseCase
import com.cateringplatform.diet.application.AddDietVariantUseCase
import com.cateringplatform.diet.application.ChangeDietVariantPriceUseCase
import com.cateringplatform.diet.application.CreateDietPlanUseCase
import com.cateringplatform.diet.application.CreateDietUseCase
import com.cateringplatform.diet.application.DeactivateDietUseCase
import com.cateringplatform.diet.application.DeactivateDietVariantUseCase
import com.cateringplatform.diet.application.GetDietPlanUseCase
import com.cateringplatform.diet.application.GetDietUseCase
import com.cateringplatform.diet.application.GetDietsUseCase
import com.cateringplatform.diet.application.GetShopDietUseCase
import com.cateringplatform.diet.application.ListDietPlanUseCase
import com.cateringplatform.diet.application.ListShopDietsUseCase
import com.cateringplatform.diet.application.UpdateDietUseCase
import com.cateringplatform.diet.domain.DietPlanRepository
import com.cateringplatform.diet.domain.DietRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class DietModuleConfig {

    @Bean
    fun createDietPlanUseCase(repository: DietPlanRepository) = CreateDietPlanUseCase(repository)

    @Bean fun listDietPlanUseCase(repository: DietPlanRepository) = ListDietPlanUseCase(repository)

    @Bean fun getDietPlanUseCase(repository: DietPlanRepository) = GetDietPlanUseCase(repository)

    @Bean fun getDietsUseCase(repository: DietRepository) = GetDietsUseCase(repository)

    @Bean fun getDietUseCase(repository: DietRepository) = GetDietUseCase(repository)

    @Bean fun createDietUseCase(repository: DietRepository) = CreateDietUseCase(repository)

    @Bean fun updateDietUseCase(repository: DietRepository) = UpdateDietUseCase(repository)

    @Bean fun activateDietUseCase(repository: DietRepository) = ActivateDietUseCase(repository)

    @Bean fun deactivateDietUseCase(repository: DietRepository) = DeactivateDietUseCase(repository)

    @Bean fun addDietVariantUseCase(repository: DietRepository) = AddDietVariantUseCase(repository)

    @Bean fun changeDietVariantPriceUseCase(repository: DietRepository) = ChangeDietVariantPriceUseCase(repository)

    @Bean fun activateDietVariantUseCase(repository: DietRepository) = ActivateDietVariantUseCase(repository)

    @Bean fun deactivateDietVariantUseCase(repository: DietRepository) = DeactivateDietVariantUseCase(repository)

    @Bean fun listShopDietsUseCase(repository: DietRepository) = ListShopDietsUseCase(repository)

    @Bean fun getShopDietUseCase(repository: DietRepository) = GetShopDietUseCase(repository)
}
