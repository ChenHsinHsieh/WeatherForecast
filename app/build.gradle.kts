plugins {
    alias(libs.plugins.weather.android.application)
    alias(libs.plugins.weather.android.compose)
    // Type-safe navigation routes are `@Serializable`.
    alias(libs.plugins.kotlin.serialization)
}

android { namespace = "com.interview.weatherforecast" }

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.domain)
    implementation(projects.core.ui)
    implementation(projects.features.detail)
    implementation(projects.features.search)

    implementation(libs.androidx.navigation.compose)
    // The routes are `@Serializable`, but nothing here speaks JSON: navigation encodes them itself.
    implementation(libs.kotlinx.serialization.core)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.compose.viewmodel)

    // The navigation test runs the real graph with `:core:data` swapped for the repository fakes,
    // which is the only reason this module's tests need to name them.
    androidTestImplementation(projects.core.testing)
    androidTestImplementation(libs.androidx.test.rules)
}
