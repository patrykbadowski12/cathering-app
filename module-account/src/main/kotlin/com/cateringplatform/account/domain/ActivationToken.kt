package com.cateringplatform.account.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

class ActivationToken private constructor(val value: String) {

    val hash: String
        get() = hashOf(value)

    override fun toString(): String = "ActivationToken(***)"

    companion object {
        private const val TOKEN_BYTES = 32
        private val random = SecureRandom()

        fun generate(): ActivationToken {
            val bytes = ByteArray(TOKEN_BYTES).also(random::nextBytes)
            return ActivationToken(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes))
        }

        fun hashOf(rawToken: String): String = MessageDigest.getInstance("SHA-256")
            .digest(rawToken.toByteArray(Charsets.UTF_8))
            .toHexString()
    }
}
