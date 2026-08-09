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
        }
    }
}
