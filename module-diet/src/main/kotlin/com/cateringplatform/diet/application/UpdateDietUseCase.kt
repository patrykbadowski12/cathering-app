package com.cateringplatform.diet.application

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional

@Transactional
class UpdateDietUseCase(private val repository: DietRepository) {
    fun execute(command: UpdateDietCommand, tenantId: TenantId): Diet {
        val diet = repository.getOwned(command.dietId, tenantId)
        diet.updateName(command.name)
        diet.updateDescription(command.description)
        return repository.save(diet)
    }
}
