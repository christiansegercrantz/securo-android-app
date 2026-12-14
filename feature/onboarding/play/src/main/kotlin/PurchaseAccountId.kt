package com.usesecuro.feature.onboarding.play

import android.content.Context
import androidx.core.content.edit
import java.util.UUID

/**
 * The id Play keeps on this app's purchases (`obfuscatedAccountId`), so the site files a renewal or a
 * change of plan under the same account. Random and made on the phone: it never carries the e-mail.
 */
internal class PurchaseAccountId(context: Context) {
    private val preferences = context.getSharedPreferences("play_billing", Context.MODE_PRIVATE)

    fun get(): String = preferences.getString(KEY, null) ?: UUID.randomUUID().toString().also { id ->
        preferences.edit { putString(KEY, id) }
    }

    private companion object {
        const val KEY = "account_id"
    }
}
