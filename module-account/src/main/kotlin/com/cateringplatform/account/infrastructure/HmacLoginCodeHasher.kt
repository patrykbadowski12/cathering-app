package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.application.LoginCodeHasher
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class HmacLoginCodeHasher(key: String) : LoginCodeHasher {

    private val keySpec = SecretKeySpec(key.toByteArray(Charsets.UTF_8), ALGORITHM)

    init {
        require(key.length >= MIN_KEY_LENGTH) { "Login code key must have at least $MIN_KEY_LENGTH characters" }
    }

    override fun hash(code: String): String = Mac.getInstance(ALGORITHM)
        .apply { init(keySpec) }
        .doFinal(code.toByteArray(Charsets.UTF_8))
        .toHexString()

    private companion object {
        const val ALGORITHM = "HmacSHA256"
        const val MIN_KEY_LENGTH = 32
    }
}
