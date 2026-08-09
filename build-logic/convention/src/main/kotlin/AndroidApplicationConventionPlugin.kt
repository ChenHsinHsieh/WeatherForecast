import com.android.build.api.dsl.ApplicationExtension
import com.interview.weatherforecast.buildlogic.APPLICATION_ID
import com.interview.weatherforecast.buildlogic.TARGET_SDK
import com.interview.weatherforecast.buildlogic.VERSION_CODE
import com.interview.weatherforecast.buildlogic.VERSION_NAME
import com.interview.weatherforecast.buildlogic.configureAndroid
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")

        extensions.configure<ApplicationExtension> {
            configureAndroid(this)
            defaultConfig {
                applicationId = APPLICATION_ID
                targetSdk = TARGET_SDK
                versionCode = VERSION_CODE
                versionName = VERSION_NAME
            }
        }
    }
}
