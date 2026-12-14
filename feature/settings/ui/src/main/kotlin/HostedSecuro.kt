package com.usesecuro.feature.settings.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.net.URI
import java.net.URLEncoder

/**
 * The hosted Securo this build ships with (`securo.defaultServer`). Its accounts are deleted by the
 * Securo team on request, unlike a self-hosted server, where only the administrator deletes them.
 */
internal object HostedSecuro {
    /** The address in the privacy policy that takes deletion requests. */
    const val SUPPORT_EMAIL = "info@usesecuro.com"

    /** The privacy policy, for phones without an e-mail app. */
    const val PRIVACY_URL = "https://usesecuro.com/privacidade"

    /** Whether the signed-in [serverHost] is the hosted Securo at [defaultServer] (blank: none). */
    fun isHosted(serverHost: String?, defaultServer: String): Boolean {
        if (serverHost.isNullOrBlank() || defaultServer.isBlank()) return false
        val host = runCatching { URI(defaultServer.trim()).host }.getOrNull() ?: return false
        return host.equals(serverHost.trim(), ignoreCase = true)
    }

    /** A `mailto:` link to [SUPPORT_EMAIL] with the request already written. */
    fun deletionMailto(subject: String, body: String): String =
        "mailto:$SUPPORT_EMAIL?subject=${encode(subject)}&body=${encode(body)}"

    // mailto wants %20 for spaces, not the form encoding's "+".
    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}

/** Whether the signed-in server is the hosted Securo this build ships with. */
@Composable
internal fun isHostedSecuro(serverHost: String?): Boolean =
    HostedSecuro.isHosted(serverHost, stringResource(R.string.feature_settings_ui_hosted_server))
