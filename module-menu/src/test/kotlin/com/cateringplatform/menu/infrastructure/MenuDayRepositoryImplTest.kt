package com.cateringplatform.menu.infrastructure

import com.cateringplatform.menu.JpaAuditingTestConfiguration
import com.cateringplatform.menu.TestcontainersConfiguration
import com.cateringplatform.menu.application.MenuDayAlreadyExistsException
import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.menu.domain.MenuDay
import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.tenant.TenantId
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.hibernate.SessionFactory
import org.hibernate.stat.Statistics
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID

@DataJpaTest(properties = ["spring.jpa.properties.hibernate.generate_statistics=true"])
@Import(MenuDayRepositoryImpl::class, TestcontainersConfiguration::class, JpaAuditingTestConfiguration::class)
class MenuDayRepositoryImplTest @Autowired constructor(
    private val repository: MenuDayRepositoryImpl,
    private val jpaRepository: MenuDayJpaRepository,
    private val entityManager: EntityManager,
) {
    private val tenantId = TenantId(UUID.randomUUID())
    private val otherTenantId = TenantId(UUID.randomUUID())
    private val dietId = DietId(UUID.randomUUID())
    private val otherDietId = DietId(UUID.randomUUID())
    private val monday = LocalDate.of(2027, 1, 11)

    private val breakfast = Meal(MealType.BREAKFAST, "Porridge", 400, vegetarian = true)
    private val lunch = Meal(MealType.LUNCH, "Chicken with rice", 700, vegetarian = false)
    private val dinner = Meal(MealType.DINNER, "Salmon salad", 500, vegetarian = false)

    private fun menuDay(
        date: LocalDate = monday,
        meals: List<Meal> = listOf(breakfast, lunch, dinner),
        tenant: TenantId = tenantId,
        diet: DietId = dietId,
    ) = MenuDay.create(tenant, diet, date, meals, today = monday)

    @Nested
    inner class SaveAndRead {

        @Test
        fun `should save day with meals and read it back by date`() {
            val day = menuDay()

            repository.save(day)
            flushAndClear()
            val result = repository.findByDate(tenantId, dietId, monday)

            assertThat(result).isNotNull
            assertThat(snapshot(result!!)).isEqualTo(snapshot(day))
        }

        @Test
        fun `should read meals in order of the day`() {
            repository.save(menuDay(meals = listOf(dinner, breakfast, lunch)))
            flushAndClear()

            val result = repository.findByDate(tenantId, dietId, monday)!!

            assertThat(result.meals.map { it.type })
                .containsExactly(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)
        }

        @Test
        fun `should fill audit columns on insert`() {
            val day = menuDay()

            repository.save(day)
            flushAndClear()
            val entity = jpaRepository.findById(day.id.value).orElseThrow()

            assertThat(entity.createdBy).isEqualTo(JpaAuditingTestConfiguration.TEST_AUDITOR)
            assertThat(entity.createdOn).isNotNull
        }
    }

    @Nested
    inner class Update {

        @Test
        fun `should replace meals without duplicating the day`() {
            val day = menuDay()
            repository.save(day)
            flushAndClear()

            val loaded = repository.findByDate(tenantId, dietId, monday)!!
            val newLunch = Meal(MealType.LUNCH, "Vegetable curry", 650, vegetarian = true)
            loaded.replaceMeals(listOf(newLunch, Meal(MealType.AFTERNOON_SNACK, "Hummus", 200, true)), today = monday)
            repository.save(loaded)
            flushAndClear()
            val result = repository.findByDate(tenantId, dietId, monday)!!

            assertThat(snapshot(result)).isEqualTo(snapshot(loaded))
            assertThat(countRows("menu_days", "id", day.id.value)).isEqualTo(1)
            assertThat(countRows("menu_day_meals", "menu_day_id", day.id.value)).isEqualTo(2)
        }

        @Test
        fun `should not write anything when meals did not change`() {
            val day = menuDay()
            repository.save(day)
            flushAndClear()
            val loaded = repository.findByDate(tenantId, dietId, monday)!!
            val statistics = statistics()

            repository.save(loaded)
            entityManager.flush()

            assertThat(statistics.prepareStatementCount)
                .describedAs("only the lookup by id")
                .isEqualTo(1)
        }

        @Test
        fun `should fill modification audit when only meals change`() {
            val day = menuDay()
            repository.save(day)
            flushAndClear()
            val beforeUpdate = jpaRepository.findById(day.id.value).orElseThrow()
            val createdOn = beforeUpdate.createdOn
            val modifiedOnBeforeUpdate = beforeUpdate.modifiedOn
            flushAndClear()

            val loaded = repository.findByDate(tenantId, dietId, monday)!!
            loaded.replaceMeals(listOf(lunch), today = monday)
            repository.save(loaded)
            flushAndClear()
            val entity = jpaRepository.findById(day.id.value).orElseThrow()

            assertThat(entity.createdOn).isEqualTo(createdOn)
            assertThat(entity.modifiedOn).isAfter(modifiedOnBeforeUpdate)
            assertThat(entity.modifiedBy).isEqualTo(JpaAuditingTestConfiguration.TEST_AUDITOR)
        }

        @Test
        @Transactional(propagation = Propagation.NOT_SUPPORTED)
        fun `should persist update when caller has no transaction`() {
            val day = menuDay(tenant = TenantId(UUID.randomUUID()))
            repository.save(day)

            val loaded = repository.findByDate(day.tenantId, dietId, monday)!!
            loaded.replaceMeals(listOf(dinner), today = monday)
            repository.save(loaded)
            val result = repository.findByDate(day.tenantId, dietId, monday)!!

            assertThat(result.meals).containsExactly(dinner)
            repository.delete(result)
        }
    }

    @Nested
    inner class Range {

        @Test
        fun `should return days of the diet within range ordered by date`() {
            val wednesday = repository.save(menuDay(date = monday.plusDays(2)))
            val mondayDay = repository.save(menuDay(date = monday))
            val sunday = repository.save(menuDay(date = monday.plusDays(6)))
            repository.save(menuDay(date = monday.plusDays(7)))
            repository.save(menuDay(date = monday.plusDays(1), diet = otherDietId))
            repository.save(menuDay(date = monday.plusDays(1), tenant = otherTenantId))
            flushAndClear()

            val result = repository.findAllBetween(tenantId, dietId, monday, monday.plusDays(6))

            assertThat(result.map { it.id }).containsExactly(mondayDay.id, wednesday.id, sunday.id)
        }

        @Test
        fun `should read a week with meals in a single query`() {
            (0L..6L).forEach { repository.save(menuDay(date = monday.plusDays(it))) }
            flushAndClear()
            val statistics = statistics()

            val result = repository.findAllBetween(tenantId, dietId, monday, monday.plusDays(6))
            result.forEach { it.meals.size }

            assertThat(result).hasSize(7)
            assertThat(result).allSatisfy { assertThat(it.meals).hasSize(3) }
            assertThat(statistics.prepareStatementCount).isEqualTo(1)
        }

        @Test
        fun `should not find day of another tenant or diet`() {
            repository.save(menuDay(tenant = otherTenantId))
            repository.save(menuDay(diet = otherDietId))
            flushAndClear()

            assertThat(repository.findByDate(tenantId, dietId, monday)).isNull()
        }
    }

    @Nested
    inner class Delete {

        @Test
        fun `should delete day with its meals`() {
            val day = repository.save(menuDay())
            flushAndClear()

            repository.delete(day)
            flushAndClear()

            assertThat(repository.findByDate(tenantId, dietId, monday)).isNull()
            assertThat(countRows("menu_day_meals", "menu_day_id", day.id.value)).isZero()
        }

        @Test
        fun `should not delete day of another tenant`() {
            val day = repository.save(menuDay(tenant = otherTenantId))
            flushAndClear()

            repository.delete(MenuDay(day.id, tenantId, dietId, monday, listOf(lunch)))
            flushAndClear()

            assertThat(repository.findByDate(otherTenantId, dietId, monday)).isNotNull
        }
    }

    @Nested
    inner class DatabaseConstraints {

        @Test
        fun `should translate second day for the same diet and date into exception`() {
            repository.save(menuDay())

            assertThatThrownBy { repository.save(menuDay(meals = listOf(lunch))) }
                .isInstanceOf(MenuDayAlreadyExistsException::class.java)
                .hasMessageContaining("for $monday already exists")
        }

        @Test
        fun `should allow the same date for different diets and tenants`() {
            repository.save(menuDay())
            repository.save(menuDay(diet = otherDietId))
            repository.save(menuDay(tenant = otherTenantId))

            entityManager.flush()
        }

        @Test
        fun `should reject duplicated meal type within day`() {
            jpaRepository.save(entity(MealEmbeddable.fromDomain(lunch), MealEmbeddable.fromDomain(lunch)))

            assertThatThrownBy { entityManager.flush() }
                .hasStackTraceContaining("pk_menu_day_meals")
        }

        @Test
        fun `should reject non-positive meal kcal`() {
            jpaRepository.save(entity(MealEmbeddable(MealType.LUNCH, "Soup", 0, vegetarian = true)))

            assertThatThrownBy { entityManager.flush() }
                .hasStackTraceContaining("ck_menu_day_meals_kcal_positive")
        }

        private fun entity(vararg meals: MealEmbeddable) = MenuDayEntity(
            id = UUID.randomUUID(),
            tenantId = tenantId.value,
            dietId = dietId.value,
            menuDate = monday,
            meals = meals.toMutableList(),
        )
    }

    private data class MenuDaySnapshot(
        val id: UUID,
        val tenantId: UUID,
        val dietId: UUID,
        val date: LocalDate,
        val meals: List<Meal>,
    )

    private fun snapshot(day: MenuDay) =
        MenuDaySnapshot(day.id.value, day.tenantId.value, day.dietId.value, day.date, day.meals)

    private fun statistics(): Statistics =
        entityManager.entityManagerFactory.unwrap(SessionFactory::class.java).statistics.apply { clear() }

    private fun countRows(table: String, column: String, id: UUID): Long = (
        entityManager.createNativeQuery("select count(*) from $table where $column = :id")
            .setParameter("id", id)
            .singleResult as Number
        ).toLong()

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }
}
