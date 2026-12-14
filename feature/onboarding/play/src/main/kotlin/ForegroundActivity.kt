package com.usesecuro.feature.onboarding.play

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.startup.Initializer
import java.lang.ref.WeakReference

/**
 * The activity on screen, which Play's payment sheet opens over. Followed from the app's start
 * (androidx.startup, before any screen), and held weakly so no closed screen is kept in memory.
 */
internal object ForegroundActivity : Application.ActivityLifecycleCallbacks {
    private var resumed: WeakReference<Activity>? = null

    val current: Activity? get() = resumed?.get()?.takeUnless { it.isFinishing || it.isDestroyed }

    override fun onActivityResumed(activity: Activity) {
        resumed = WeakReference(activity)
    }

    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) {
        if (resumed?.get() === activity) resumed = null
    }
}

/** Starts following [ForegroundActivity] as the app starts. Declared in this module's manifest. */
internal class ForegroundActivityInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        (context.applicationContext as Application).registerActivityLifecycleCallbacks(ForegroundActivity)
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
