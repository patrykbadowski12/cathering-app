package com.cateringplatform.menu.domain

import com.cateringplatform.shared.error.DomainValidationException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.LocalDate

class MenuPeriodTest {

    private val from = LocalDate.of(2027, 1, 11)

    @Test
    fun `should accept a single day`() {
        assertThat(MenuPeriod(from, from).to).isEqualTo(from)
    }

    @Test
    fun `should accept the longest allowed period`() {
        assertThat(MenuPeriod(from, from.plusDays(MenuPeriod.MAX_DAYS - 1L)).from).isEqualTo(from)
    }

    @Test
    fun `should reject end before start`() {
        assertViolationOnTo { MenuPeriod(from, from.minusDays(1)) }
    }

    @Test
    fun `should reject a period longer than allowed`() {
        assertViolationOnTo { MenuPeriod(from, from.plusDays(MenuPeriod.MAX_DAYS.toLong())) }
    }

    private fun assertViolationOnTo(call: () -> Unit) {
        assertThatThrownBy(call)
            .isInstanceOf(InvalidMenuDayException::class.java)
            .satisfies({
                assertThat((it as DomainValidationException).violations).extracting("field").containsExactly("to")
            })
    }
}
