package com.cateringplatform.shared.email

import com.cateringplatform.shared.error.DomainValidationException

class InvalidEmailAddressException(message: String) : DomainValidationException("email", message)

data class EmailAddress private constructor(val value: String) {

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 254
        private val FORMAT = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")

        fun of(raw: String): EmailAddress {
            val normalized = raw.trim().lowercase()
            if (normalized.length > MAX_LENGTH) {
                throw InvalidEmailAddressException("Email address must be at most $MAX_LENGTH characters")
            }
            if (!FORMAT.matches(normalized)) {
                throw InvalidEmailAddressException("Email address has an invalid format")
            }
            return EmailAddress(normalized)
        }
    }
}
