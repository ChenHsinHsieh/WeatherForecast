plugins {
    alias(libs.plugins.weather.android.feature)
}

android { namespace = "com.interview.weatherforecast.feature.detail" }

dependencies {
    implementation(libs.androidx.annotation)

    // Every weather image is a vendored vector; the country flags are the one remote load.
    implementation(libs.coil.compose)
    runtimeOnly(libs.coil.network.okhttp)

    // The hero is the one place animation is affordable — a screen someone sits and reads.
    implementation(libs.lottie.compose)
}
