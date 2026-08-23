package com.uplock.alarm.challenge

import java.util.concurrent.atomic.AtomicBoolean

object ChallengeCredential {
    fun matches(expectedToken: String?, candidateToken: String?): Boolean =
        !expectedToken.isNullOrBlank() &&
            !candidateToken.isNullOrBlank() &&
            expectedToken == candidateToken
}

class ChallengeCompletionAuthorizer {
    private val completed = AtomicBoolean(false)

    fun tryAuthorize(expectedToken: String?, candidateToken: String?): Boolean =
        ChallengeCredential.matches(expectedToken, candidateToken) &&
            completed.compareAndSet(false, true)
}
