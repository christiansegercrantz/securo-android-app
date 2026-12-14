package com.usesecuro.feature.onboarding.repositoryapi

/** How setting an account's first password went. */
sealed interface FirstPasswordResult {
    data object Set : FirstPasswordResult

    /** The link was used already (or expired): the account has a password, so signing in is the way. */
    data object LinkSpent : FirstPasswordResult

    /** The server refused the password itself (its length). */
    data object Rejected : FirstPasswordResult

    data class Failure(val error: ConnectionError) : FirstPasswordResult
}
