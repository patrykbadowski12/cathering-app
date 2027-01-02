package com.cateringplatform.account.domain

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class PhoneNumberTest {

    @ParameterizedTest
    @CsvSource(
        "600 100 200, +48600100200",
        "600-100-200, +48600100200",
        "+48 600 100 200, +48600100200",
        "+380 67 123 4567, +380671234567",
        "+49 30 1234567, +49301234567",
    )
    fun `normalizes polish and international numbers`(raw: String, expected: String) {
        // when
        val phone = PhoneNumber.of(raw)

        // then
        assertThat(phone.value).isEqualTo(expected)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "12345", "600 100 20a", "+1234567890123456", "0067123456789"])
    fun `rejects malformed numbers`(raw: String) {
        // when & then
        assertThatThrownBy { PhoneNumber.of(raw) }.isInstanceOf(InvalidCustomerAccountException::class.java)
    }
}
