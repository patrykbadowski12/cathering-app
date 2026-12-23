package com.cateringplatform.diet.application

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional

class ShopDietNotFoundException(slug: String) : RuntimeException("Diet '$slug' not found")

@Transactional(readOnly = true)
class ListShopDietsUseCase(private val repository: DietRepository) {
    fun execute(tenantId: TenantId): List<Diet> =
        repository.findAllByTenantId(tenantId).filter { it.isVisibleInShop }.sortedBy { it.name }
}

@Transactional(readOnly = true)
class GetShopDietUseCase(private val repository: DietRepository) {
    fun execute(slug: String, tenantId: TenantId): Diet =
        repository.findBySlugAndTenantId(slug, tenantId)?.takeIf { it.isVisibleInShop }
            ?: throw ShopDietNotFoundException(slug)
}
