package com.interview.weatherforecast.buildlogic

import org.gradle.api.Project
import java.io.File
import java.util.Properties

/** The four values a keystore needs, wherever they came from. */
internal class SigningCredentials(
    val storeFile: File,
    val storePassword: String,
    val keyAlias: String,
    val keyPassword: String,
)

private const val KEYSTORE_PROPERTIES = "keystore.properties"

/** Every credential, as the property file spells it next to the environment variable that stands in. */
private val CREDENTIALS = listOf(
    "storeFile" to "RELEASE_STORE_FILE",
    "storePassword" to "RELEASE_STORE_PASSWORD",
    "keyAlias" to "RELEASE_KEY_ALIAS",
    "keyPassword" to "RELEASE_KEY_PASSWORD",
)

/**
 * The release credentials, or `null` when this checkout has none.
 *
 * A missing keystore is not an error: whoever clones the repo without one still has to be able to
 * run `assembleRelease`, and what they get back is simply an unsigned APK. A *half* supplied one is
 * an error, because the alternative is a build that silently drops the signature it was asked for.
 *
 * `keystore.properties` wins over the environment when both exist, so a developer can always
 * override whatever a shell profile happens to export.
 */
internal fun Project.releaseSigningCredentials(): SigningCredentials? {
    val (source, values) = keystoreProperties() ?: environmentVariables()
    if (values.isEmpty()) return null

    val missing = CREDENTIALS.map { (key, _) -> key }.filterNot(values::containsKey)
    check(missing.isEmpty()) {
        "Release signing is only half configured: $source supplies ${values.keys}, but $missing " +
            "is missing. Supply all four or none."
    }

    val storeFile = resolveStore(values.getValue("storeFile"))
    check(storeFile.isFile) { "Release keystore '$storeFile', named by $source, does not exist." }

    return SigningCredentials(
        storeFile = storeFile,
        storePassword = values.getValue("storePassword"),
        keyAlias = values.getValue("keyAlias"),
        keyPassword = values.getValue("keyPassword"),
    )
}

/** The local path: an untracked property file at the repo root. */
private fun Project.keystoreProperties(): Pair<String, Map<String, String>>? {
    val file = isolated.rootProject.projectDirectory.file(KEYSTORE_PROPERTIES)
    // `fileContents` is empty for a file that does not exist, and — unlike reading the `File` — it
    // registers as a configuration-cache input, so adding the keystore later invalidates the cache.
    val text = providers.fileContents(file).asText.orNull ?: return null
    val properties = Properties().apply { text.reader().use(::load) }
    return KEYSTORE_PROPERTIES to collect(properties::getProperty)
}

/** The CI path: the same four values, screamed. */
private fun Project.environmentVariables(): Pair<String, Map<String, String>> {
    val variables = CREDENTIALS.toMap()
    return "the environment" to collect { key ->
        providers.environmentVariable(variables.getValue(key)).orNull
    }
}

/** Reads every credential out of [read], dropping the ones this source has nothing to say about. */
private fun collect(read: (String) -> String?): Map<String, String> =
    CREDENTIALS.mapNotNull { (key, _) -> read(key)?.takeIf(String::isNotBlank)?.let { key to it } }
        .toMap()

/**
 * A relative `storeFile` resolves against the repo root, which is what makes the same
 * `keystore.properties` work from any subproject. `~` is expanded because a keystore belongs
 * outside the repo, and that is how a person writes a path in their home directory.
 */
private fun Project.resolveStore(path: String): File {
    val home = providers.systemProperty("user.home").get()
    val expanded = if (path.startsWith("~/")) "$home/${path.removePrefix("~/")}" else path
    return File(expanded).takeIf(File::isAbsolute) ?: isolated.rootProject.projectDirectory.file(expanded).asFile
}
