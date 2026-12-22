package com.cateringplatform.diet.infrastructure

import com.cateringplatform.diet.JpaAuditingTestConfiguration
import com.cateringplatform.diet.TestcontainersConfiguration
import com.cateringplatform.diet.application.DietSlugAlreadyTakenException
import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietState
import com.cateringplatform.shared.money.Money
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
import java.util.UUID

@DataJpaTest(properties = ["spring.jpa.properties.hibernate.generate_statistics=true"])
@Import(DietRepositoryImpl::class, TestcontainersConfiguration::class, JpaAuditingTestConfiguration::class)
class DietRepositoryImplTest @Autowired constructor(
    private val repository: DietRepositoryImpl,
    private val jpaRepository: DietJpaRepository,
    private val entityManager: EntityManager,
) {
    private val tenantId = TenantId(UUID.randomUUID())
    private val otherTenantId = TenantId(UUID.randomUUID())

    private fun createDiet(
        name: String = "Keto",
        tenant: TenantId = tenantId,
        kcal: Int = 1500,
        price: Money = Money(5990),
    ) = Diet.create(tenant, name, "Low carb diet", variantPrice = price, variantKcal = kcal)

    @Nested
    inner class SaveAndRead {

        @Test
        fun `should save diet with variants and read it back from database`() {
            val diet = createDiet().apply { addVariant(2000, Money(6990)) }

            repository.save(diet)
            flushAndClear()
            val result = repository.findByIdAndTenantId(diet.id, tenantId)

            assertThat(result).isNotNull
            assertThat(snapshot(result!!)).isEqualTo(snapshot(diet))
        }

        @Test
        fun `should insert new diet with one lookup and no follow-up updates`() {
            val statistics = statistics()

            repository.save(createDiet())
            entityManager.flush()

            assertThat(statistics.prepareStatementCount)
                .describedAs("1 select by id + insert into diets + insert into diet_variants")
                .isEqualTo(3)
        }

        @Test
        fun `should fill audit columns of diet and variants on insert`() {
            val diet = createDiet()

            repository.save(diet)
            flushAndClear()
            val entity = jpaRepository.findById(diet.id.value).orElseThrow()

            assertThat(entity.createdBy).isEqualTo(JpaAuditingTestConfiguration.TEST_AUDITOR)
            assertThat(entity.createdOn).isNotNull
            assertThat(variantAudit(diet.id.value)).allSatisfy {
                assertThat(it.createdBy).isEqualTo(JpaAuditingTestConfiguration.TEST_AUDITOR)
                assertThat(it.createdOn).isNotNull
            }
        }
    }

    @Nested
    inner class Update {

        @Test
        fun `should update changed aggregate instead of duplicating rows`() {
            val diet = createDiet()
            repository.save(diet)
            flushAndClear()

            val loaded = repository.findByIdAndTenantId(diet.id, tenantId)!!
            val firstVariantId = loaded.dietVariants.single().id
            loaded.updateName("Keto Plus")
            loaded.updateDescription("Even lower carb")
            loaded.addVariant(2000, Money(6990))
            loaded.changeVariantPrice(firstVariantId, Money(6490))
            repository.save(loaded)
            flushAndClear()
            val result = repository.findByIdAndTenantId(diet.id, tenantId)!!

            assertThat(snapshot(result)).isEqualTo(snapshot(loaded))
            assertThat(countRows("diets", "id", diet.id.value)).isEqualTo(1)
            assertThat(countRows("diet_variants", "diet_id", diet.id.value)).isEqualTo(2)
        }

        @Test
        fun `should persist variant state changes`() {
            val diet = createDiet().apply { addVariant(2000, Money(6990)) }
            repository.save(diet)
            flushAndClear()

            val loaded = repository.findByIdAndTenantId(diet.id, tenantId)!!
            loaded.deactivateVariant(loaded.dietVariants.single { it.kcal == 2000 }.id)
            loaded.deactivate()
            repository.save(loaded)
            flushAndClear()
            val result = repository.findByIdAndTenantId(diet.id, tenantId)!!

            assertThat(result.state).isEqualTo(DietState.INACTIVE)
            assertThat(result.dietVariants.single { it.kcal == 2000 }.state).isEqualTo(DietState.INACTIVE)
            assertThat(result.dietVariants.single { it.kcal == 1500 }.state).isEqualTo(DietState.ACTIVE)
        }

        @Test
        fun `should keep creation audit and fill modification audit on update`() {
            val diet = createDiet()
            repository.save(diet)
            flushAndClear()
            val beforeUpdate = jpaRepository.findById(diet.id.value).orElseThrow()
            val createdOn = beforeUpdate.createdOn
            val variantCreatedOn = variantAudit(diet.id.value).single().createdOn
            flushAndClear()

            val loaded = repository.findByIdAndTenantId(diet.id, tenantId)!!
            loaded.updateName("Keto Plus")
            loaded.changeVariantPrice(loaded.dietVariants.single().id, Money(6490))
            repository.save(loaded)
            flushAndClear()
            val afterUpdate = jpaRepository.findById(diet.id.value).orElseThrow()

            assertThat(afterUpdate.createdOn).isEqualTo(createdOn)
            assertThat(afterUpdate.createdBy).isEqualTo(JpaAuditingTestConfiguration.TEST_AUDITOR)
            assertThat(afterUpdate.modifiedOn).isNotNull
            val variantAfterUpdate = variantAudit(diet.id.value).single()
            assertThat(variantAfterUpdate.createdOn).isEqualTo(variantCreatedOn)
            assertThat(variantAfterUpdate.modifiedOn).isNotNull
        }

        @Test
        @Transactional(propagation = Propagation.NOT_SUPPORTED)
        fun `should persist update when caller has no transaction`() {
            val diet = createDiet()
            repository.save(diet)

            val loaded = repository.findByIdAndTenantId(diet.id, tenantId)!!
            loaded.updateName("Keto Plus")
            loaded.addVariant(2000, Money(6990))
            repository.save(loaded)
            val result = repository.findByIdAndTenantId(diet.id, tenantId)!!

            assertThat(result.name).isEqualTo("Keto Plus")
            assertThat(result.dietVariants.map { it.kcal }).containsExactlyInAnyOrder(1500, 2000)
        }
    }

    @Nested
    inner class Queries {

        @Test
        fun `should return only diets of requested tenant`() {
            val keto = repository.save(createDiet("Keto"))
            val vege = repository.save(createDiet("Wege"))
            repository.save(createDiet("Sport", tenant = otherTenantId))
            flushAndClear()

            val result = repository.findAllByTenantId(tenantId)

            assertThat(result.map { it.id }).containsExactlyInAnyOrder(keto.id, vege.id)
        }

        @Test
        fun `should list diets with variants in a single query`() {
            repeat(3) { index ->
                repository.save(createDiet("Diet $index").apply { addVariant(2000, Money(6990)) })
            }
            flushAndClear()
            val statistics = statistics()

            val result = repository.findAllByTenantId(tenantId)
            result.forEach { it.dietVariants.size }

            assertThat(result).hasSize(3)
            assertThat(result).allSatisfy { assertThat(it.dietVariants).hasSize(2) }
            assertThat(statistics.prepareStatementCount).isEqualTo(1)
        }

        @Test
        fun `should not find diet of another tenant`() {
            val diet = repository.save(createDiet(tenant = otherTenantId))
            flushAndClear()

            assertThat(repository.findByIdAndTenantId(diet.id, tenantId)).isNull()
        }

        @Test
        fun `should not find unknown diet`() {
            assertThat(repository.findByIdAndTenantId(DietId(UUID.randomUUID()), tenantId)).isNull()
        }
    }

    @Nested
    inner class BySlug {

        @Test
        fun `should find diet with variants by slug in a single query`() {
            val diet = createDiet("Keto Plus").apply { addVariant(2000, Money(6990)) }
            repository.save(diet)
            flushAndClear()
            val statistics = statistics()

            val result = repository.findBySlugAndTenantId("keto-plus", tenantId)
            result?.dietVariants?.size

            assertThat(result).isNotNull
            assertThat(snapshot(result!!)).isEqualTo(snapshot(diet))
            assertThat(statistics.prepareStatementCount).isEqualTo(1)
        }

        @Test
        fun `should not find diet by slug of another tenant`() {
            repository.save(createDiet("Keto", tenant = otherTenantId))
            flushAndClear()

            assertThat(repository.findBySlugAndTenantId("keto", tenantId)).isNull()
        }

        @Test
        fun `should not find diet by unknown slug`() {
            repository.save(createDiet("Keto"))
            flushAndClear()

            assertThat(repository.findBySlugAndTenantId("wege", tenantId)).isNull()
        }

        @Test
        fun `should report slug as taken within tenant`() {
            repository.save(createDiet("Keto"))
            flushAndClear()

            assertThat(repository.existsBySlugAndTenantId("keto", tenantId)).isTrue()
        }

        @Test
        fun `should report slug as free when only another tenant uses it`() {
            repository.save(createDiet("Keto", tenant = otherTenantId))
            flushAndClear()

            assertThat(repository.existsBySlugAndTenantId("keto", tenantId)).isFalse()
        }

        @Test
        fun `should report unknown slug as free`() {
            repository.save(createDiet("Keto"))
            flushAndClear()

            assertThat(repository.existsBySlugAndTenantId("wege", tenantId)).isFalse()
        }
    }

    @Nested
    inner class DatabaseConstraints {

        @Test
        fun `should translate duplicated slug within tenant into domain-level exception`() {
            repository.save(createDiet("Keto"))

            assertThatThrownBy { repository.save(createDiet("KETO!")) }
                .isInstanceOf(DietSlugAlreadyTakenException::class.java)
                .hasMessage("Slug 'keto' is already taken")
        }

        @Test
        fun `should allow the same slug in different tenants`() {
            repository.save(createDiet("Keto"))
            repository.save(createDiet("Keto", tenant = otherTenantId))

            entityManager.flush()
        }

        @Test
        fun `should reject duplicated kcal within diet`() {
            jpaRepository.save(
                dietEntity(
                    variantEntity(kcal = 1500),
                    variantEntity(kcal = 1500),
                ),
            )

            assertThatThrownBy { entityManager.flush() }
                .hasStackTraceContaining("(diet_id, kcal)")
        }

        @Test
        fun `should reject non-positive variant price`() {
            jpaRepository.save(dietEntity(variantEntity(price = 0)))

            assertThatThrownBy { entityManager.flush() }
                .hasStackTraceContaining("\"diet_variants\" violates check constraint")
        }

        @Test
        fun `should reject non-positive variant kcal`() {
            jpaRepository.save(dietEntity(variantEntity(kcal = 0)))

            assertThatThrownBy { entityManager.flush() }
                .hasStackTraceContaining("\"diet_variants\" violates check constraint")
        }

        private fun dietEntity(vararg variants: DietVariantEntity) = DietEntity(
            id = UUID.randomUUID(),
            tenantId = tenantId.value,
            name = "Keto",
            state = DietState.ACTIVE,
            slug = "keto",
            description = "Low carb diet",
            dietVariants = variants.toMutableSet(),
        )

        private fun variantEntity(kcal: Int = 1500, price: Long = 5990) = DietVariantEntity(
            id = UUID.randomUUID(),
            kcal = kcal,
            price = price,
            state = DietState.ACTIVE,
        )
    }

    private data class VariantSnapshot(
        val id: UUID,
        val kcal: Int,
        val price: Long,
        val state: DietState,
    )

    private data class DietSnapshot(
        val id: UUID,
        val tenantId: UUID,
        val name: String,
        val slug: String,
        val description: String,
        val state: DietState,
        val variants: List<VariantSnapshot>,
    )

    private fun snapshot(diet: Diet) = DietSnapshot(
        id = diet.id.value,
        tenantId = diet.tenantId.value,
        name = diet.name,
        slug = diet.slug,
        description = diet.description,
        state = diet.state,
        variants = diet.dietVariants
            .map { VariantSnapshot(it.id.value, it.kcal, it.price.amount, it.state) }
            .sortedBy { it.kcal },
    )

    private data class AuditRow(
        val createdOn: Any?,
        val createdBy: String?,
        val modifiedOn: Any?,
    )

    private fun variantAudit(dietId: UUID): List<AuditRow> = entityManager.createNativeQuery(
        "select created_on, created_by, modified_on from diet_variants where diet_id = :id",
    )
        .setParameter("id", dietId)
        .resultList
        .map { row ->
            row as Array<*>
            AuditRow(createdOn = row[0], createdBy = row[1] as String?, modifiedOn = row[2])
        }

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
