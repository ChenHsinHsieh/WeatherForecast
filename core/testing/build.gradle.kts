plugins {
    alias(libs.plugins.weather.kotlin.library)
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.core.common)

    // `MainDispatcherRule` is a JUnit rule over a test dispatcher, so both belong to main here.
    implementation(libs.junit)
    implementation(libs.kotlinx.coroutines.test)
}
