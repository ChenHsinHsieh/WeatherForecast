import com.android.build.api.dsl.CommonExtension
import com.interview.weatherforecast.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

        extensions.configure<CommonExtension> {
            buildFeatures.compose = true
        }

        dependencies {
            add("implementation", platform(library("androidx-compose-bom")))
            add("implementation", library("androidx-activity-compose"))
            add("implementation", library("androidx-compose-foundation"))
            add("implementation", library("androidx-compose-material3"))
            add("implementation", library("androidx-compose-runtime"))
            add("implementation", library("androidx-compose-ui"))
            add("implementation", library("androidx-compose-ui-graphics"))
            add("implementation", library("androidx-compose-ui-tooling-preview"))
            add("debugImplementation", library("androidx-compose-ui-tooling"))

            // Every Compose module is testable the same way, so the harness is declared with the
            // Compose dependencies rather than repeated per module. `ui-test-manifest` is a debug
            // dependency because the empty host activity it contributes belongs to the app under
            // test, not to the test APK.
            add("androidTestImplementation", platform(library("androidx-compose-bom")))
            add("androidTestImplementation", library("androidx-compose-ui-test-junit4"))
            add("androidTestImplementation", library("junit"))
            add("androidTestImplementation", library("androidx-test-ext-junit"))
            add("androidTestImplementation", library("androidx-test-runner"))
            add("debugImplementation", library("androidx-compose-ui-test-manifest"))

            // No test names Espresso: `androidx.compose.ui:ui-test` depends on it to inject
            // gestures and sync with the main looper. A constraint rather than a dependency,
            // because the point is the version and not the artifact — the 3.5.0 it brings
            // reflects on `InputManager.getInstance`, which is gone by API 36.
            constraints {
                add("androidTestImplementation", library("androidx-test-espresso-core"))
            }
        }
    }
}
