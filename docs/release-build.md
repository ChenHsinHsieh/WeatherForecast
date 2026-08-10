# Release build

`./gradlew :app:assembleRelease` produces `app/build/outputs/apk/release/`. Everything below is
configured once in `AndroidApplicationConventionPlugin`, so `:app/build.gradle.kts` stays a
dependency list.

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
- **None supplied** — the build logs `No release signing credentials found` and emits
  `app-release-unsigned.apk`. A fresh clone with no keystore still builds.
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
