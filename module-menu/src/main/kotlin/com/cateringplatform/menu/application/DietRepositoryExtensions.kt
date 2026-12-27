package com.cateringplatform.menu.application

import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.tenant.TenantId

internal fun DietRepository.ensureOwned(dietId: DietId, tenantId: TenantId) {
    findByIdAndTenantId(dietId, tenantId) ?: throw MenuDietNotFoundException(dietId)
}
