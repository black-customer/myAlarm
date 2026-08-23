package com.uplock.alarm.challenge

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeCompletionAuthorizerTest {
    private val expected = "uplock:7a891510-94a2-4bc5-b8e7-f1189a8a2d10"

    @Test
    fun `matching credential is authorized`() {
        val authorizer = ChallengeCompletionAuthorizer()

        assertTrue(authorizer.tryAuthorize(expected, expected))
    }

    @Test
    fun `wrong credential is rejected`() {
        val authorizer = ChallengeCompletionAuthorizer()

        assertFalse(authorizer.tryAuthorize(expected, "uplock:wrong"))
    }

    @Test
    fun `blank credentials are rejected`() {
        val authorizer = ChallengeCompletionAuthorizer()

        assertFalse(authorizer.tryAuthorize("", ""))
        assertFalse(authorizer.tryAuthorize(expected, null))
        assertFalse(authorizer.tryAuthorize(null, expected))
    }

    @Test
    fun `credential comparison is exact`() {
        val authorizer = ChallengeCompletionAuthorizer()

        assertFalse(authorizer.tryAuthorize(expected, "$expected "))
        assertFalse(authorizer.tryAuthorize(expected, expected.uppercase()))
    }

    @Test
    fun `successful completion can only be authorized once`() {
        val authorizer = ChallengeCompletionAuthorizer()

        assertTrue(authorizer.tryAuthorize(expected, expected))
        assertFalse(authorizer.tryAuthorize(expected, expected))
    }

    @Test
    fun `failed attempt does not consume the one successful completion`() {
        val authorizer = ChallengeCompletionAuthorizer()

        assertFalse(authorizer.tryAuthorize(expected, "uplock:wrong"))
        assertTrue(authorizer.tryAuthorize(expected, expected))
    }
}
