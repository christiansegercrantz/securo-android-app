package com.usesecuro.feature.onboarding.ui

import com.usesecuro.feature.onboarding.repositoryapi.ServerUrl
import com.usesecuro.feature.onboarding.repositoryapi.ServerUrlParseResult

/**
 * The hosted Securo this build signs in to with one tap, or null on builds without one (the
 * self-hosted builds), which open straight on the server address step.
 */
internal class DefaultServer(val url: ServerUrl?) {
    companion object {
        /** A blank or invalid value means there is no default server. */
        fun from(value: String): DefaultServer =
            DefaultServer((ServerUrl.parse(value) as? ServerUrlParseResult.Valid)?.url)
    }
}
