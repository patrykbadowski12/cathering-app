package com.cateringplatform.account.domain

import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.util.UUID

class CustomerAccountTest {

    private fun newAccount(fullName: String = "Anna Kowalska") = CustomerAccount.create(
        tenantId = TenantId(UUID.randomUUID()),
        email = EmailAddress.of("anna@example.pl"),
        fullName = fullName,
        phone = PhoneNumber.of("600100200"),
        address = null,
    )

    @Test
    fun `starts inactive with the owner as the only household member`() {
        // when
        val account = newAccount("  Anna   Maria Kowalska ")

        // then
        assertThat(account.status).isEqualTo(CustomerAccountStatus.INACTIVE)
        assertThat(account.fullName).isEqualTo("Anna Maria Kowalska")
        assertThat(account.householdMembers).extracting("name").containsExactly("Anna")
    }

    @Test
    fun `activates only once`() {
        // given
        val account = newAccount()
        account.activate()

        // when & then
        assertThat(account.status).isEqualTo(CustomerAccountStatus.ACTIVE)
        assertThatThrownBy { account.activate() }.isInstanceOf(InvalidCustomerAccountException::class.java)
    }

    @Test
    fun `adds, renames and removes household members`() {
        // given
        val account = newAccount()
        val owner = account.householdMembers.single()
        val piotr = account.addHouseholdMember(" Piotr ")

        // when
        account.renameHouseholdMember(owner.id, "Mama")
        account.removeHouseholdMember(piotr.id)

        // then
        assertThat(account.householdMembers).extracting("name").containsExactly("Mama")
    }

    @Test
    fun `keeps at least one household member`() {
        // given
        val account = newAccount()

        // when & then
        assertThatThrownBy { account.removeHouseholdMember(account.householdMembers.single().id) }
            .isInstanceOf(InvalidCustomerAccountException::class.java)
            .hasMessageContaining("at least one household member")
    }

    @Test
    fun `rejects a duplicate household member name ignoring case`() {
        // given
        val account = newAccount()
        val piotr = account.addHouseholdMember("Piotr")

        // when & then
        assertThatThrownBy {
            account.addHouseholdMember("anna")
        }.isInstanceOf(InvalidCustomerAccountException::class.java)
        assertThatThrownBy { account.renameHouseholdMember(piotr.id, "ANNA") }
            .isInstanceOf(InvalidCustomerAccountException::class.java)
        account.renameHouseholdMember(piotr.id, "piotr")
    }

    @Test
    fun `limits the number of household members`() {
        // given
        val account = newAccount()
        repeat(CustomerAccount.MAX_HOUSEHOLD_MEMBERS - 1) { account.addHouseholdMember("Osoba $it") }

        // when & then
        assertThatThrownBy { account.addHouseholdMember("Jedna za dużo") }
            .isInstanceOf(InvalidCustomerAccountException::class.java)
    }

    @Test
    fun `changes contact details and address`() {
        // given
        val account = newAccount()
        val address = DeliveryAddress.of("Długa", "5", "12", "00-950", "Warszawa", "Kod do bramy 1234")

        // when
        account.changeContactDetails("Anna Nowak", PhoneNumber.of("+380671234567"))
        account.changeAddress(address)

        // then
        assertThat(account.fullName).isEqualTo("Anna Nowak")
        assertThat(account.phone.value).isEqualTo("+380671234567")
        assertThat(account.address).isEqualTo(address)
    }

    @Test
    fun `rejects a blank full name`() {
        // when & then
        assertThatThrownBy { newAccount(" ") }.isInstanceOf(InvalidCustomerAccountException::class.java)
    }
}
