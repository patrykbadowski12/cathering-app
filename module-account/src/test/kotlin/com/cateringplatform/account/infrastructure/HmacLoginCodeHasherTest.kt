package com.cateringplatform.account.infrastructure

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class HmacLoginCodeHasherTest {

    private val key = "test-login-code-key-with-32-chars!"

    @Test
    fun `hashes the same code to the same hex value`() {
        // given
        val hasher = HmacLoginCodeHasher(key)

        // when
        val first = hasher.hash("123456")
        val second = hasher.hash("123456")

        // then
        assertThat(first).isEqualTo(second).matches("[0-9a-f]{64}").isNotEqualTo("123456")
    }

    @Test
    fun `depends on the key`() {
        // when
        val withKey = HmacLoginCodeHasher(key).hash("123456")
        val withOtherKey = HmacLoginCodeHasher("other-login-code-key-with-32-chars").hash("123456")

        // then
        assertThat(withKey).isNotEqualTo(withOtherKey)
    }

    @Test
    fun `rejects a short key`() {
        // when & then
        assertThatThrownBy { HmacLoginCodeHasher("too-short") }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
