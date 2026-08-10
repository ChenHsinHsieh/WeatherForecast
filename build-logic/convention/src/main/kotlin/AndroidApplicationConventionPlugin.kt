import com.android.build.api.dsl.ApplicationExtension
import com.interview.weatherforecast.buildlogic.APPLICATION_ID
import com.interview.weatherforecast.buildlogic.TARGET_SDK
import com.interview.weatherforecast.buildlogic.VERSION_CODE
import com.interview.weatherforecast.buildlogic.VERSION_NAME
import com.interview.weatherforecast.buildlogic.configureAndroid
import com.interview.weatherforecast.buildlogic.releaseSigningCredentials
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

            // Absent credentials leave `signingConfig` null, which is AGP's own default: the release
            // APK comes out unsigned rather than the build coming out broken.
            val release = releaseSigningCredentials()?.let { credentials ->
                // `create` rather than `create(name) { }`: the container is `out`-projected, so the
                // configuring overload takes an `Action<in Nothing>` and cannot be called.
                signingConfigs.create("release").apply {
                    storeFile = credentials.storeFile
                    storePassword = credentials.storePassword
                    keyAlias = credentials.keyAlias
                    keyPassword = credentials.keyPassword
                }
            } ?: run {
                logger.lifecycle("No release signing credentials found; the release APK will be unsigned.")
                null
            }

            buildTypes {
                release {
                    isMinifyEnabled = true
                    // Only reachable from a minified build: R8 is what reports which resources the
                    // surviving code still refers to.
                    isShrinkResources = true
                    proguardFiles(
                        getDefaultProguardFile("proguard-android-optimize.txt"),
                        "proguard-rules.pro",
                    )
                    signingConfig = release
                }
            }
        }
    }
}
