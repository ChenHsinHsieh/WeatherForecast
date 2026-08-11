import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.interview.weatherforecast.buildlogic.APK_BASE_NAME
import com.interview.weatherforecast.buildlogic.APPLICATION_ID
import com.interview.weatherforecast.buildlogic.TARGET_SDK
import com.interview.weatherforecast.buildlogic.configureAndroid
import com.interview.weatherforecast.buildlogic.releaseCandidate
import com.interview.weatherforecast.buildlogic.releaseSigningCredentials
import com.interview.weatherforecast.buildlogic.versionCodeOf
import com.interview.weatherforecast.buildlogic.versionName
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")

        // One declaration, two fields: the code is derived from the name, so a bump that moves one
        // without the other is not expressible. Read out here because `defaultConfig` has a
        // `versionName` of its own.
        val name = versionName
        val code = versionCodeOf(name, releaseCandidate)

        extensions.configure<ApplicationExtension> {
            configureAndroid(this)
            defaultConfig {
                applicationId = APPLICATION_ID
                targetSdk = TARGET_SDK
                versionName = name
                versionCode = code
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

        // `WeatherForecast-1.0.0.apk` rather than `app-release.apk`: what an APK is a build of is
        // the first thing anyone asks of one sitting in a downloads folder. Debug and release are
        // still told apart by the directory they land in, which is where AGP puts them.
        extensions.configure<ApplicationAndroidComponentsExtension> {
            onVariants { variant ->
                variant.outputs.forEach { output ->
                    output.outputFileName.set("$APK_BASE_NAME-$name.apk")
                }
            }
        }
    }
}
