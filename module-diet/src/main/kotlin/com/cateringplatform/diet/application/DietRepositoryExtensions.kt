package com.cateringplatform.diet.application

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.tenant.TenantId

internal fun DietRepository.getOwned(dietId: DietId, tenantId: TenantId): Diet =
    findByIdAndTenantId(dietId, tenantId) ?: throw DietNotFoundException(dietId)
