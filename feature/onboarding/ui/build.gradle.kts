plugins {
    alias(libs.plugins.securo.feature.ui)
}

android {
    buildFeatures { resValues = true }
    defaultConfig {
        // The hosted Securo the welcome screen signs in to (gradle.properties); empty hides it.
        resValue(
            "string",
            "feature_onboarding_ui_default_server",
            providers.gradleProperty("securo.defaultServer").orElse("").get(),
        )
    }
}

dependencies {
    // Reading the picked client certificate file.
    implementation(projects.core.files)
}
