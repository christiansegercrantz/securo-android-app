package com.usesecuro.feature.onboarding.ui.di

import android.content.Context
import com.usesecuro.feature.onboarding.ui.DefaultServer
import com.usesecuro.feature.onboarding.ui.R
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** The hosted server this build signs in to, from `securo.defaultServer` in gradle.properties. */
@Module
@InstallIn(SingletonComponent::class)
internal object DefaultServerModule {
    @Provides
    fun defaultServer(@ApplicationContext context: Context): DefaultServer =
        DefaultServer.from(context.getString(R.string.feature_onboarding_ui_default_server))
}
