plugins {
    alias(libs.plugins.weather.kotlin.library)
}

dependencies {
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
}
