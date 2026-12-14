plugins {
    alias(libs.plugins.securo.android.library)
    alias(libs.plugins.securo.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    buildFeatures { resValues = true }
    defaultConfig {
        // The site that sells the hosted Securo (gradle.properties, securo.billingServer).
        resValue(
            "string",
            "feature_onboarding_play_billing_server",
            providers.gradleProperty("securo.billingServer").orElse("https://www.usesecuro.com").get(),
        )
    }
}

dependencies {
    implementation(projects.feature.onboarding.repositoryApi)
    implementation(libs.play.billing.ktx)
    implementation(libs.androidx.startup.runtime)
    implementation(libs.androidx.core.ktx)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.okhttp.mockwebserver)
}
