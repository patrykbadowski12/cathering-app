package com.cateringplatform.account.domain

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class DeliveryAddressTest {

    @Test
    fun `trims fields, normalizes the postal code and drops blank optional fields`() {
        // when
        val address = DeliveryAddress.of(" Długa ", " 5A ", " ", "00950", " Warszawa ", "  ")

        // then
        assertThat(address.street).isEqualTo("Długa")
        assertThat(address.buildingNumber).isEqualTo("5A")
        assertThat(address.apartmentNumber).isNull()
        assertThat(address.postalCode).isEqualTo("00-950")
        assertThat(address.city).isEqualTo("Warszawa")
        assertThat(address.deliveryNotes).isNull()
    }

    @Test
    fun `rejects a malformed postal code`() {
        // when & then
        assertThatThrownBy { DeliveryAddress.of("Długa", "5", null, "00-95", "Warszawa", null) }
            .isInstanceOf(InvalidCustomerAccountException::class.java)
            .hasMessageContaining("address.postalCode")
    }

    @Test
    fun `rejects a blank required field`() {
        // when & then
        assertThatThrownBy { DeliveryAddress.of("Długa", " ", null, "00-950", "Warszawa", null) }
            .isInstanceOf(InvalidCustomerAccountException::class.java)
            .hasMessageContaining("address.buildingNumber")
    }

    @Test
    fun `rejects too long delivery notes`() {
        // when & then
        assertThatThrownBy { DeliveryAddress.of("Długa", "5", null, "00-950", "Warszawa", "x".repeat(501)) }
            .isInstanceOf(InvalidCustomerAccountException::class.java)
            .hasMessageContaining("address.deliveryNotes")
    }
}
