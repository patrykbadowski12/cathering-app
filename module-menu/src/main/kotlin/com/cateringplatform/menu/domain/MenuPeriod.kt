package com.cateringplatform.menu.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class MenuPeriod(
    val from: LocalDate,
    val to: LocalDate,
) {
    init {
        if (to.isBefore(from)) {
            throw InvalidMenuDayException("to", "End of the period ($to) must not be before its start ($from)")
        }
        if (ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw InvalidMenuDayException("to", "Period may span at most $MAX_DAYS days")
        }
    }

    companion object {
        const val MAX_DAYS = 31
    }
}
