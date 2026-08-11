package com.interview.weatherforecast.buildlogic

/**
 * A version code derived from the version name, so that the two can never disagree.
 *
 * The name is `major.minor.patch` followed by an optional qualifier, and the code is those four
 * numbers packed into one ascending integer:
 *
 * ```
 * major * 1_000_000 + minor * 10_000 + patch * 100 + candidate
 * ```
 *
 * `candidate` is what orders two builds of the same `major.minor.patch`, from the earliest thing
 * anyone can install to the release itself:
 *
 * | Version name     | candidate | Meaning                                    |
 * |------------------|-----------|--------------------------------------------|
 * | `1.2.3-SNAPSHOT` | `0`       | Below every other build of `1.2.3`         |
 * | `1.2.3-RC4`      | `4`       | Release candidate 4, numbered 1 to 98      |
 * | `1.2.3`          | `99`      | The release, above every candidate for it  |
 *
 * A qualifier with no number is the release: the number is what distinguishes repeated attempts, so
 * having none means there was only one. Dashes and case are ignored, so `1.2.3-rc4`, `1.2.3-RC-4`
 * and `1.2.3RC4` are one version.
 *
 * @param versionName the name to derive from, as it will be shown to the user.
 * @param releaseCandidate numbers the release itself, which is how a build server numbers a run
 *   without editing the version name — the `-Prelease=` property, read by `Project.releaseCandidate`.
 *   A `-SNAPSHOT` ignores it, and a qualifier that carries its own number is already numbered.
 */
internal fun versionCodeOf(versionName: String, releaseCandidate: Int? = null): Int {
    val version = VERSION_NAME_PATTERN.matchEntire(versionName.lowercase().replace("-", ""))
    requireNotNull(version) {
        "Version name '$versionName' is not major.minor.patch with an optional " +
            "-SNAPSHOT or -RC<n>"
    }

    val (major, minor, patch, qualifier, number) = version.destructured

    releaseCandidate?.let {
        require(it in 0..RELEASE_CANDIDATE) {
            "-Prelease=$it is outside 0..$RELEASE_CANDIDATE, which would carry into the patch number"
        }
    }

    // A snapshot is a snapshot whatever the build server says, so the qualifier has the last word
    // over the override — the order the original rules ran in.
    val candidate = when {
        qualifier == SNAPSHOT -> SNAPSHOT_CANDIDATE
        number.isEmpty() -> releaseCandidate ?: RELEASE_CANDIDATE
        else -> number.toInt().also { numbered ->
            require(numbered in RC_NUMBERS) {
                "Version name '$versionName' is candidate $numbered, outside $RC_NUMBERS"
            }
        }
    }

    require(minor.toInt() <= MAX_PART && patch.toInt() <= MAX_PART) {
        "Version name '$versionName' has a minor or patch above $MAX_PART, which would carry " +
            "into the part above it"
    }

    return (major.toInt() * MAJOR_STEP) +
        (minor.toInt() * MINOR_STEP) +
        (patch.toInt() * PATCH_STEP) +
        candidate
}

private const val SNAPSHOT = "snapshot"
private const val RC = "rc"

/**
 * The qualifier and its number are separate groups so that a numberless `-RC` can be told from
 * `-RC0`: the first is the release, the second is out of bounds and says so.
 */
private val VERSION_NAME_PATTERN =
    Regex("""^(\d+)\.(\d+)\.(\d+)(?:($SNAPSHOT|$RC)(\d*))?$""")

/** Below every other build of the same `major.minor.patch`. */
private const val SNAPSHOT_CANDIDATE = 0

/** Above every other build of the same `major.minor.patch`, which is what makes it the release. */
private const val RELEASE_CANDIDATE = 99

/** One short of the release, so that shipping `1.2.3` always outranks every candidate for it. */
private val RC_NUMBERS = 1..98

/** Each part owns two digits of the code, so 99 is the most any of them can hold. */
private const val MAX_PART = 99

private const val MAJOR_STEP = 1_000_000
private const val MINOR_STEP = 10_000
private const val PATCH_STEP = 100
