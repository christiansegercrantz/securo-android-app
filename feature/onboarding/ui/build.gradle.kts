plugins {
    alias(libs.plugins.securo.feature.ui)
    alias(libs.plugins.screenshot)
}

android {
    // The store build's subscribe steps, rendered at phone, foldable, tablet and desktop sizes.
    experimentalProperties["android.experimental.enableScreenshotTest"] = true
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

    screenshotTestImplementation(libs.screenshot.validation.api)
    screenshotTestImplementation(libs.androidx.compose.ui.tooling)
}
