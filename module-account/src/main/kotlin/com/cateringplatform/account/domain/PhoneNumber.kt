package com.cateringplatform.account.domain

data class PhoneNumber private constructor(val value: String) {

    override fun toString(): String = "PhoneNumber(***)"

    companion object {
        private const val MIN_DIGITS = 9
        private const val MAX_DIGITS = 15
        private const val DEFAULT_COUNTRY_CODE = "48"
        private val SEPARATORS = Regex("[\\s-]")
        private val DIGITS = Regex("\\d+")

        fun of(raw: String): PhoneNumber {
            val compact = raw.trim().replace(SEPARATORS, "")
            val international = compact.startsWith("+")
            val digits = compact.removePrefix("+")
            if (!DIGITS.matches(digits) || digits.length !in MIN_DIGITS..MAX_DIGITS) {
                throw InvalidCustomerAccountException("phone", "Phone number must have 9 to 15 digits")
            }
            return when {
                international -> PhoneNumber("+$digits")

                digits.length == MIN_DIGITS -> PhoneNumber("+$DEFAULT_COUNTRY_CODE$digits")

                else -> throw InvalidCustomerAccountException(
                    "phone",
                    "Phone number from outside Poland must start with + and the country code",
                )
            }
        }
    }
}
