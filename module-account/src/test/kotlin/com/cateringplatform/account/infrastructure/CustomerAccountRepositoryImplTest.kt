package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.JpaAuditingTestConfiguration
import com.cateringplatform.account.TestcontainersConfiguration
import com.cateringplatform.account.application.CustomerAccountConcurrentlyModifiedException
import com.cateringplatform.account.application.CustomerEmailAlreadyTakenException
import com.cateringplatform.account.domain.CustomerAccount
import com.cateringplatform.account.domain.CustomerAccountStatus
import com.cateringplatform.account.domain.DeliveryAddress
import com.cateringplatform.account.domain.PhoneNumber
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.context.annotation.Import
import java.util.UUID

@DataJpaTest
@Import(CustomerAccountRepositoryImpl::class, TestcontainersConfiguration::class, JpaAuditingTestConfiguration::class)
class CustomerAccountRepositoryImplTest @Autowired constructor(
    private val repository: CustomerAccountRepositoryImpl,
    private val entityManager: EntityManager,
) {
    private val tenantId = TenantId(UUID.randomUUID())
    private val address = DeliveryAddress.of("Długa", "5", "12", "00-950", "Warszawa", "Kod do bramy 1234")

    private fun newAccount(email: String = "anna@example.pl", tenant: TenantId = tenantId) = CustomerAccount.create(
        tenantId = tenant,
        email = EmailAddress.of(email),
        fullName = "Anna Kowalska",
        phone = PhoneNumber.of("+380671234567"),
        address = address,
    )

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }

    @Test
    fun `saves an account with address and household members and reads it back`() {
        // given
        val account = newAccount().apply { addHouseholdMember("Piotr") }

        // when
        repository.save(account)
        flushAndClear()

        // then
        val loaded = repository.findByEmail(tenantId, EmailAddress.of("anna@example.pl"))!!
        assertThat(loaded.id).isEqualTo(account.id)
        assertThat(loaded.fullName).isEqualTo("Anna Kowalska")
        assertThat(loaded.phone.value).isEqualTo("+380671234567")
        assertThat(loaded.address).isEqualTo(address)
        assertThat(loaded.status).isEqualTo(CustomerAccountStatus.INACTIVE)
        assertThat(loaded.householdMembers).extracting("name").containsExactly("Anna", "Piotr")
        assertThat(repository.findById(TenantId(UUID.randomUUID()), account.id)).isNull()
    }

    @Test
    fun `saves changes, removed household members and an empty address`() {
        // given
        val saved = repository.save(newAccount().apply { addHouseholdMember("Piotr") })
        flushAndClear()
        val piotr = saved.householdMembers.last()
        saved.removeHouseholdMember(piotr.id)
        saved.renameHouseholdMember(saved.householdMembers.single().id, "Mama")
        saved.addHouseholdMember("Tata")
        saved.changeAddress(null)
        saved.activate()

        // when
        repository.save(saved)
        flushAndClear()

        // then
        val loaded = repository.findById(tenantId, saved.id)!!
        assertThat(loaded.householdMembers).extracting("name").containsExactly("Mama", "Tata")
        assertThat(loaded.address).isNull()
        assertThat(loaded.status).isEqualTo(CustomerAccountStatus.ACTIVE)
        assertThat(loaded.version).isEqualTo(1)
    }

    @Test
    fun `allows the same email in another tenant but not twice in one tenant`() {
        // given
        repository.save(newAccount())
        repository.save(newAccount(tenant = TenantId(UUID.randomUUID())))

        // when & then
        assertThatThrownBy { repository.save(newAccount()) }
            .isInstanceOf(CustomerEmailAlreadyTakenException::class.java)
    }

    @Test
    fun `rejects a save based on a stale version`() {
        // given
        val saved = repository.save(newAccount())
        flushAndClear()
        val first = repository.findById(tenantId, saved.id)!!
        val second = repository.findById(tenantId, saved.id)!!
        repository.save(first.apply { changeAddress(null) })
        flushAndClear()

        // when & then
        assertThatThrownBy { repository.save(second.apply { addHouseholdMember("Piotr") }) }
            .isInstanceOf(CustomerAccountConcurrentlyModifiedException::class.java)
    }
}
