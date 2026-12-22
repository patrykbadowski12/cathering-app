package com.cateringplatform.diet.application

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional

@Transactional(readOnly = true)
class GetDietUseCase(private val repository: DietRepository) {
    fun execute(dietId: DietId, tenantId: TenantId): Diet = repository.getOwned(dietId, tenantId)
}
