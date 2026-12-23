package com.cateringplatform.diet.web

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
import com.cateringplatform.diet.application.InMemoryDietPlanRepository
import com.cateringplatform.diet.application.InMemoryDietRepository
import com.cateringplatform.diet.application.ListDietPlanUseCase
import com.cateringplatform.diet.application.ListShopDietsUseCase
import com.cateringplatform.diet.application.UpdateDietUseCase
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean

@TestConfiguration(proxyBeanMethods = false)
class DietWebTestConfiguration {
    @Bean
    fun inMemoryDietPlanRepository() = InMemoryDietPlanRepository()

    @Bean
    fun createDietPlanUseCase(repository: InMemoryDietPlanRepository) = CreateDietPlanUseCase(repository)

    @Bean
    fun getDietPlanUseCase(repository: InMemoryDietPlanRepository) = GetDietPlanUseCase(repository)

    @Bean
    fun listDietPlanUseCase(repository: InMemoryDietPlanRepository) = ListDietPlanUseCase(repository)

    @Bean
    fun inMemoryDietRepository() = InMemoryDietRepository()

    @Bean
    fun getDietsUseCase(repository: InMemoryDietRepository) = GetDietsUseCase(repository)

    @Bean
    fun getDietUseCase(repository: InMemoryDietRepository) = GetDietUseCase(repository)

    @Bean
    fun createDietUseCase(repository: InMemoryDietRepository) = CreateDietUseCase(repository)

    @Bean
    fun updateDietUseCase(repository: InMemoryDietRepository) = UpdateDietUseCase(repository)

    @Bean
    fun activateDietUseCase(repository: InMemoryDietRepository) = ActivateDietUseCase(repository)

    @Bean
    fun deactivateDietUseCase(repository: InMemoryDietRepository) = DeactivateDietUseCase(repository)

    @Bean
    fun addDietVariantUseCase(repository: InMemoryDietRepository) = AddDietVariantUseCase(repository)

    @Bean
    fun changeDietVariantPriceUseCase(repository: InMemoryDietRepository) = ChangeDietVariantPriceUseCase(repository)

    @Bean
    fun activateDietVariantUseCase(repository: InMemoryDietRepository) = ActivateDietVariantUseCase(repository)

    @Bean
    fun deactivateDietVariantUseCase(repository: InMemoryDietRepository) = DeactivateDietVariantUseCase(repository)

    @Bean
    fun listShopDietsUseCase(repository: InMemoryDietRepository) = ListShopDietsUseCase(repository)

    @Bean
    fun getShopDietUseCase(repository: InMemoryDietRepository) = GetShopDietUseCase(repository)
}
