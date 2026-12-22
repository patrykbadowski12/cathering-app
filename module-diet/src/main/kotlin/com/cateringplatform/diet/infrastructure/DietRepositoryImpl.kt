package com.cateringplatform.diet.infrastructure

import com.cateringplatform.diet.application.DietSlugAlreadyTakenException
import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.tenant.TenantId
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class DietRepositoryImpl(private val dietJpaRepository: DietJpaRepository) : DietRepository {
    @Transactional
    override fun save(diet: Diet) = dietJpaRepository.findByIdAndTenantId(diet.id.value, diet.tenantId.value)
        ?.apply {
            updateEntityFromDomain(diet)
        }?.toDomain()
        ?: insert(diet)

    private fun insert(diet: Diet): Diet = try {
        dietJpaRepository.saveAndFlush(DietEntity.fromDomain(diet)).toDomain()
    } catch (ex: DataIntegrityViolationException) {
        if (ex.violatedConstraint() == SLUG_UNIQUE_CONSTRAINT) throw DietSlugAlreadyTakenException(diet.slug)
        throw ex
    }

    private fun DataIntegrityViolationException.violatedConstraint(): String? =
        generateSequence<Throwable>(this) { it.cause }
            .filterIsInstance<ConstraintViolationException>()
            .firstOrNull()
            ?.constraintName

    override fun findByIdAndTenantId(id: DietId, tenantId: TenantId) =
        dietJpaRepository.findByIdAndTenantId(id.value, tenantId.value)?.toDomain()

    override fun findAllByTenantId(tenantId: TenantId) =
        dietJpaRepository.findAllByTenantId(tenantId.value).map(DietEntity::toDomain)

    override fun findBySlugAndTenantId(slug: String, tenantId: TenantId) =
        dietJpaRepository.findBySlugAndTenantId(slug, tenantId.value)?.toDomain()

    override fun existsBySlugAndTenantId(slug: String, tenantId: TenantId) =
        dietJpaRepository.existsBySlugAndTenantId(slug, tenantId.value)

    private companion object {
        const val SLUG_UNIQUE_CONSTRAINT = "uq_diets_tenant_id_slug"
    }
}
