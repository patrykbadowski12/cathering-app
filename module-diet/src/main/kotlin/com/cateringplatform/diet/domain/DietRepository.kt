package com.cateringplatform.diet.domain

import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.tenant.TenantId

interface DietRepository {
    fun save(diet: Diet): Diet
    fun findByIdAndTenantId(id: DietId, tenantId: TenantId): Diet?
    fun findAllByTenantId(tenantId: TenantId): List<Diet>
    fun findBySlugAndTenantId(slug: String, tenantId: TenantId): Diet?
    fun existsBySlugAndTenantId(slug: String, tenantId: TenantId): Boolean
}
