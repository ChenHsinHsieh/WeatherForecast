plugins {
    alias(libs.plugins.weather.kotlin.library)
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.core.common)
}
