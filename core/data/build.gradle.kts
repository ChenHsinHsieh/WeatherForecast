plugins {
    alias(libs.plugins.weather.android.library)
}

android { namespace = "com.interview.weatherforecast.core.data" }

dependencies {
    implementation(projects.core.domain)
}
