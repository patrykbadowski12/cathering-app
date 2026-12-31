package com.cateringplatform.account.domain

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ActivationTokenTest {

    @Test
    fun `generates distinct url-safe tokens`() {
        // when
        val tokens = List(100) { ActivationToken.generate().value }

        // then
        assertThat(tokens).doesNotHaveDuplicates()
        assertThat(tokens).allMatch { it.matches(Regex("[A-Za-z0-9_-]{43}")) }
    }

    @Test
    fun `hash is a stable sha-256 hex string`() {
        // given
        val token = ActivationToken.generate()

        // when
        val hash = ActivationToken.hashOf(token.value)

        // then
        assertThat(hash).matches("[0-9a-f]{64}").isEqualTo(token.hash)
    }

    @Test
    fun `does not reveal the token in toString`() {
        // given
        val token = ActivationToken.generate()

        // when
        val text = token.toString()

        // then
        assertThat(text).doesNotContain(token.value)
    }
}
