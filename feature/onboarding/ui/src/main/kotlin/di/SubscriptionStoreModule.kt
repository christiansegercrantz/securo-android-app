package com.usesecuro.feature.onboarding.ui.di

import com.usesecuro.feature.onboarding.repositoryapi.SubscriptionStore
import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * The store that sells the hosted Securo. Builds sold in a store bind one (Google Play); the others
 * leave it absent, and the welcome screen only signs in.
 */
@Module
@InstallIn(SingletonComponent::class)
internal interface SubscriptionStoreModule {
    @BindsOptionalOf
    fun subscriptionStore(): SubscriptionStore
}
