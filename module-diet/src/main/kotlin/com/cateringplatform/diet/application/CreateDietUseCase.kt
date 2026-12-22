package com.cateringplatform.diet.application

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.money.Money
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional

@Transactional
class CreateDietUseCase(private val repository: DietRepository) {
    fun execute(command: CreateDietCommand, tenantId: TenantId): Diet {
        val diet = Diet.create(
            tenantId = tenantId,
            name = command.name,
            description = command.description,
            variantPrice = Money(command.price),
            variantKcal = command.kcal,
        )
        if (repository.existsBySlugAndTenantId(diet.slug, tenantId)) {
            throw DietSlugAlreadyTakenException(diet.slug)
        }
        return repository.save(diet)
    }
}
