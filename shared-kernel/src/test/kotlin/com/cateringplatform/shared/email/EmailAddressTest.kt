package com.cateringplatform.shared.email

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class EmailAddressTest {

    @Test
    fun `trims and lowercases the address`() {
        // when
        val email = EmailAddress.of("  Anna.Kowalska@Example.PL ")

        // then
        assertEquals("anna.kowalska@example.pl", email.value)
    }

    @Test
    fun `addresses differing only in letter case are equal`() {
        // when
        val first = EmailAddress.of("anna@example.pl")
        val second = EmailAddress.of("ANNA@example.pl")

        // then
        assertEquals(first, second)
    }

    @Test
    fun `rejects addresses with an invalid format`() {
        // given
        val invalid = listOf("", "anna", "anna@", "@example.pl", "anna@example", "an na@example.pl", "anna@@example.pl")

        // when & then
        invalid.forEach { raw -> assertFailsWith<InvalidEmailAddressException>(raw) { EmailAddress.of(raw) } }
    }

    @Test
    fun `rejects addresses longer than the maximum length`() {
        // given
        val tooLong = "a".repeat(EmailAddress.MAX_LENGTH - "@example.pl".length + 1) + "@example.pl"

        // when & then
        assertFailsWith<InvalidEmailAddressException> { EmailAddress.of(tooLong) }
    }
}
