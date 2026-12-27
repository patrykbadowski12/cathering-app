package com.cateringplatform.menu.infrastructure

import com.cateringplatform.menu.application.MenuDayAlreadyExistsException
import com.cateringplatform.menu.domain.MenuDay
import com.cateringplatform.menu.domain.MenuDayRepository
import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.tenant.TenantId
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

@Repository
class MenuDayRepositoryImpl(private val jpaRepository: MenuDayJpaRepository) : MenuDayRepository {

    @Transactional
    override fun save(menuDay: MenuDay): MenuDay =
        jpaRepository.findByIdAndTenantId(menuDay.id.value, menuDay.tenantId.value)
            ?.apply { updateFromDomain(menuDay) }
            ?.toDomain()
            ?: insert(menuDay)

    private fun insert(menuDay: MenuDay): MenuDay = try {
        jpaRepository.saveAndFlush(MenuDayEntity.fromDomain(menuDay)).toDomain()
    } catch (ex: DataIntegrityViolationException) {
        if (ex.violatedConstraint() == DAY_UNIQUE_CONSTRAINT) {
            throw MenuDayAlreadyExistsException(menuDay.dietId, menuDay.date)
        }
        throw ex
    }

    private fun DataIntegrityViolationException.violatedConstraint(): String? =
        generateSequence<Throwable>(this) { it.cause }
            .filterIsInstance<ConstraintViolationException>()
            .firstOrNull()
            ?.constraintName

    override fun findByDate(tenantId: TenantId, dietId: DietId, date: LocalDate): MenuDay? =
        jpaRepository.findByTenantIdAndDietIdAndMenuDate(tenantId.value, dietId.value, date)?.toDomain()

    override fun findAllBetween(tenantId: TenantId, dietId: DietId, from: LocalDate, to: LocalDate): List<MenuDay> =
        jpaRepository.findAllByTenantIdAndDietIdAndMenuDateBetweenOrderByMenuDate(
            tenantId.value,
            dietId.value,
            from,
            to,
        ).map(MenuDayEntity::toDomain)

    @Transactional
    override fun delete(menuDay: MenuDay) {
        jpaRepository.findByIdAndTenantId(menuDay.id.value, menuDay.tenantId.value)
            ?.let(jpaRepository::delete)
    }

    private companion object {
        const val DAY_UNIQUE_CONSTRAINT = "uq_menu_days_tenant_id_diet_id_menu_date"
    }
}
