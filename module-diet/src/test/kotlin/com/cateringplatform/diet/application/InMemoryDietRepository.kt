package com.cateringplatform.diet.application

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.tenant.TenantId

class InMemoryDietRepository : DietRepository {

    private val diets = LinkedHashMap<DietId, Diet>()

    override fun save(diet: Diet): Diet {
        diets[diet.id] = diet
        return diet
    }

    override fun findByIdAndTenantId(id: DietId, tenantId: TenantId): Diet? =
        diets[id]?.takeIf { it.tenantId == tenantId }

    override fun findAllByTenantId(tenantId: TenantId): List<Diet> = diets.values.filter { it.tenantId == tenantId }

    override fun findBySlugAndTenantId(slug: String, tenantId: TenantId): Diet? =
        diets.values.find { it.slug == slug && it.tenantId == tenantId }

    override fun existsBySlugAndTenantId(slug: String, tenantId: TenantId): Boolean =
        findBySlugAndTenantId(slug, tenantId) != null
}
