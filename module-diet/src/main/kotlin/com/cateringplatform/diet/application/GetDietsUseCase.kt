package com.cateringplatform.diet.application

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional

@Transactional(readOnly = true)
class GetDietsUseCase(private val repository: DietRepository) {
    fun execute(tenantId: TenantId): List<Diet> = repository.findAllByTenantId(tenantId)
}
