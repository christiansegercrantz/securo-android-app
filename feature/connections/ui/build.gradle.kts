plugins {
    alias(libs.plugins.securo.feature.ui)
}

dependencies {
    // Pluggy's connect window: messages only from its own origin (addWebMessageListener).
    implementation(libs.androidx.webkit)
    // Its messages are small JSON objects.
    implementation(libs.kotlinx.serialization.json)
}
