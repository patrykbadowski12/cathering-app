package com.cateringplatform.diet.application

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional

@Transactional
class ActivateDietUseCase(private val repository: DietRepository) {
    fun execute(dietId: DietId, tenantId: TenantId): Diet =
        repository.save(repository.getOwned(dietId, tenantId).apply { activate() })
}

@Transactional
class DeactivateDietUseCase(private val repository: DietRepository) {
    fun execute(dietId: DietId, tenantId: TenantId): Diet =
        repository.save(repository.getOwned(dietId, tenantId).apply { deactivate() })
}
