package com.cateringplatform.diet.infrastructure

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class DietRepositoryImpl(private val dietJpaRepository: DietJpaRepository) : DietRepository {
    @Transactional
    override fun save(diet: Diet) = dietJpaRepository.findByIdAndTenantId(diet.id.value, diet.tenantId.value)
        ?.apply {
            updateEntityFromDomain(diet)
        }?.toDomain()
        ?: dietJpaRepository.save(DietEntity.fromDomain(diet)).toDomain()

    override fun findByIdAndTenantId(id: DietId, tenantId: TenantId) =
        dietJpaRepository.findByIdAndTenantId(id.value, tenantId.value)?.toDomain()

    override fun findAllByTenantId(tenantId: TenantId) =
        dietJpaRepository.findAllByTenantId(tenantId.value).map(DietEntity::toDomain)

    override fun findBySlugAndTenantId(slug: String, tenantId: TenantId) =
        dietJpaRepository.findBySlugAndTenantId(slug, tenantId.value)?.toDomain()

    override fun existsBySlugAndTenantId(slug: String, tenantId: TenantId) =
        dietJpaRepository.existsBySlugAndTenantId(slug, tenantId.value)
}
