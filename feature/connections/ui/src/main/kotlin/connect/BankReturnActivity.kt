package com.usesecuro.feature.connections.ui.connect

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * Where a bank's own sign-in (its page or app) sends the user back (`APP_OAUTH_REDIRECT_URI`): it
 * brings Securo back to the front, where Pluggy's window, still open, sees the bank's answer
 * through Pluggy itself. The address's contents are never read, so any app opening it can do no
 * more than bring Securo to the front.
 */
class BankReturnActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
            // The task already open comes back as it was (no new screen on top of it).
            startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
        }
        finish()
    }
}
