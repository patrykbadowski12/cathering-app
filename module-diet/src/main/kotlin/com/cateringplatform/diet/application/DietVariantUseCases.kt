package com.cateringplatform.diet.application

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.diet.domain.DietVariantId
import com.cateringplatform.shared.money.Money
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional

@Transactional
class AddDietVariantUseCase(private val repository: DietRepository) {
    fun execute(command: AddDietVariantCommand, tenantId: TenantId): Diet = repository.save(
        repository.getOwned(command.dietId, tenantId).apply { addVariant(command.kcal, Money(command.price)) },
    )
}

@Transactional
class ChangeDietVariantPriceUseCase(private val repository: DietRepository) {
    fun execute(command: ChangeDietVariantPriceCommand, tenantId: TenantId): Diet = repository.save(
        repository.getOwned(command.dietId, tenantId)
            .apply { changeVariantPrice(command.variantId, Money(command.price)) },
    )
}

@Transactional
class ActivateDietVariantUseCase(private val repository: DietRepository) {
    fun execute(dietId: DietId, variantId: DietVariantId, tenantId: TenantId): Diet =
        repository.save(repository.getOwned(dietId, tenantId).apply { activateVariant(variantId) })
}

@Transactional
class DeactivateDietVariantUseCase(private val repository: DietRepository) {
    fun execute(dietId: DietId, variantId: DietVariantId, tenantId: TenantId): Diet =
        repository.save(repository.getOwned(dietId, tenantId).apply { deactivateVariant(variantId) })
}
