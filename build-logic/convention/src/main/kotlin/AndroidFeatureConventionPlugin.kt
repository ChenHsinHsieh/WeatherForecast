import com.interview.weatherforecast.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.project

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("weather.android.library")
        pluginManager.apply("weather.android.compose")

        dependencies {
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:common"))
            add("implementation", project(":core:ui"))
            // Declared rather than borrowed transitively: every feature ViewModel extends
            // `FsmViewModel`, whose supertype `ViewModel` lives here. `:core:common` uses no `api`.
            add("implementation", library("androidx-lifecycle-viewmodel"))
            add("implementation", library("androidx-lifecycle-viewmodel-compose"))
            add("implementation", library("androidx-lifecycle-runtime-compose"))
            add("implementation", library("androidx-navigation-compose"))
            add("implementation", platform(library("koin-bom")))
            add("implementation", library("koin-compose-viewmodel"))

            add("testImplementation", project(":core:testing"))
            add("testImplementation", library("junit"))
            add("testImplementation", library("kotlinx-coroutines-test"))
            add("testImplementation", library("turbine"))

            // An instrumented screen test drives the real ViewModel over the same fakes the unit
            // tests use, so it needs the repository doubles and a Koin graph to hand them through.
            add("androidTestImplementation", project(":core:testing"))
            add("androidTestImplementation", library("androidx-test-rules"))
            add("androidTestImplementation", platform(library("koin-bom")))
            add("androidTestImplementation", library("koin-core"))
        }
    }
}
