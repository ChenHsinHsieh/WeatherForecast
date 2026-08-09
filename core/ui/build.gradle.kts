plugins {
    alias(libs.plugins.weather.android.library)
    alias(libs.plugins.weather.android.compose)
}

android { namespace = "com.interview.weatherforecast.core.ui" }

dependencies {
    // The drawable providers speak in `WeatherCondition`, which is the only type this module borrows.
    implementation(projects.core.domain)

    implementation(libs.androidx.annotation)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
}
