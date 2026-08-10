plugins {
    alias(libs.plugins.weather.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android { namespace = "com.interview.weatherforecast.core.data" }

dependencies {
    implementation(projects.core.domain)
    implementation(projects.core.common)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    // The location provider, the geocoder and the fallback string all need the application context.
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.play.services.location)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)

    testImplementation(libs.junit)
}
