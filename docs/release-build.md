# Release build

`./gradlew :app:assembleRelease` produces `app/build/outputs/apk/release/`. Everything below is
configured once in `AndroidApplicationConventionPlugin`, so `:app/build.gradle.kts` stays a
dependency list.

## Versioning

`versionCode` is derived from `versionName` by `versionCodeOf` in
`build-logic/.../buildlogic/VersionCode.kt`, so the two cannot disagree and a bump is one edit:

```
major * 1_000_000 + minor * 10_000 + patch * 100 + candidate
```

The version name is `major.minor.patch` plus an optional qualifier, and the qualifier decides
`candidate` — which is what orders repeated builds of one `major.minor.patch`:

| Version name | `versionCode` | Meaning |
| --- | --- | --- |
| `1.2.3-SNAPSHOT` | `1020300` | Below every other build of `1.2.3` |
| `1.2.3-RC4` | `1020304` | Release candidate 4, numbered 1 to 98 |
| `1.2.3` | `1020399` | The release, above every candidate for it |

Dashes and case are noise: `1.2.3-rc4`, `1.2.3-RC-4` and `1.2.3RC4` are one version. A qualifier
with no number — `1.2.3-RC` — is the release, since the number is what tells repeated attempts
apart.

Two properties override the declaration in `AppIdentity.kt`, so a build server never edits a file:

| Property | Effect |
| --- | --- |
| `-PversionName=1.2.3-RC4` | the version name this build stamps |
| `-Prelease=5` | numbers a release the name does not number itself: `1.2.3` becomes `1020305` |

`-Prelease` is ignored by a `-SNAPSHOT` and by any name that carries its own number.

**Each part holds two digits**, so a minor or patch of 100, an `-RC99`, or an `-RC0` fails the build
rather than carrying into the part above it and silently reordering releases. A name that is not
three numbers and a qualifier the rules know fails the same way.

`./gradlew :app:processDebugMainManifest`, then reading
`app/build/intermediates/merged_manifest/debug/.../AndroidManifest.xml`, shows what a given set of
properties actually stamps.

## APK file name

Each APK is named for what it is a build of — `WeatherForecast-1.0.0.apk`, `WeatherForecast-1.2.3-RC4.apk`
— rather than `app-release.apk`. The base name is `APK_BASE_NAME` in `AppIdentity.kt`; the rest is
the version name this build stamped.

Debug and release are told apart by the directory AGP puts them in, `app/build/outputs/apk/debug/`
and `.../release/`, and not by the file name. One consequence: an unsigned release APK is no longer
called `app-release-unsigned.apk`, so the build log line below is what says it went out unsigned.

## Signing

The credentials are four values — `storeFile`, `storePassword`, `keyAlias`, `keyPassword` — read
from whichever of two sources has them:

| Source | Used by | How |
| --- | --- | --- |
| `keystore.properties` at the repo root | a developer's machine | copy `keystore.properties.example` and fill it in; the file is untracked |
| `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` | CI | secrets exported into the build's environment |

`keystore.properties` wins when both exist, so a developer can override whatever their shell profile
exports. `storeFile` may be absolute, `~`-prefixed, or relative to the repo root — but the keystore
itself belongs outside the repo, and `*.jks` / `*.keystore` are gitignored to keep it that way.

Three outcomes, and they are deliberate:

- **All four supplied** — the APK is signed with that key.
- **None supplied** — the build logs `No release signing credentials found; the release APK will be
  unsigned` and emits the APK anyway. A fresh clone with no keystore still builds. That log line is
  the only marker: the file name carries the version, not the signing state.
- **Some supplied** — the build fails, naming what is missing. The alternative is silently shipping
  an unsigned APK from a build that was asked to sign one.

To create a key:

```
keytool -genkeypair -keystore ~/.keystores/weatherforecast-release.jks -storetype PKCS12 \
  -alias weatherforecast -keyalg RSA -keysize 2048 -validity 10950 \
  -dname "CN=WeatherForecast, OU=Development, O=Interview, L=Taipei, C=TW"
```

## Shrinking

Release runs R8 with `isMinifyEnabled` and `isShrinkResources`, over
`proguard-android-optimize.txt` plus `app/proguard-rules.pro`.

`app/proguard-rules.pro` is short on purpose. Every library this app reflects through ships its own
consumer rules and they are already on the classpath — Retrofit keeps its service interfaces and the
`Signature` attribute its converter reads return types from, kotlinx.serialization keeps the
`Companion` field and the `serializer()` that both the JSON converter and Navigation's type-safe
routes look up. What the file adds is `SourceFile,LineNumberTable`, which AGP's defaults omit and
which is what makes a release stack trace retraceable.

After a release build, three files under `app/build/outputs/mapping/release/` answer most questions:

- `configuration.txt` — every rule R8 ran with, consumer rules included. Check here before adding a
  keep rule; it is usually already there.
- `seeds.txt` — what the keep rules matched. A missing `Companion` or `serializer()` shows up here.
- `mapping.txt` — the deobfuscation map for `retrace`. Archive it for anything you ship.
