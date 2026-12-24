# kfdr

An offline Android and iOS app for remembering where you stashed things. Add an item, photograph
where you put it, circle the exact spot or point at it with an arrow, and look it up later instead
of searching.

## Privacy

- **No network access.**
  - On Android, the manifest strips the `INTERNET` and `ACCESS_NETWORK_STATE` permissions, so the
    OS refuses the app any socket. `./gradlew check` fails if a dependency ever brings them back
    (`verify<Variant>NoInternetPermission`).
  - On iOS, there is no networking code and no network-capable dependency.
- **Nothing leaves the device.**
  - Photos are taken in-app and never touch the gallery or iCloud Photos.
  - Data is excluded from backups and device-to-device transfer: on Android through
    `allowBackup="false"` plus `dataExtractionRules`; on iOS through the backup-exclusion flag on
    `Application Support/kfdr`.
  - Moving to a new phone does not carry the data over.
- **Re-encoded photos.** Photos are downscaled and re-encoded, which drops EXIF metadata.
  Location is stored separately and only if allowed.
- **Optional lock** with the phone's own biometrics or passcode. While it's on, the app's content is
  hidden in the app switcher, and Android also blocks screenshots.

## Design

The look is a Soviet-era engineering drawing: a cold grey sheet, graphite lines in two weights,
section hatching, dimension lines and drafting lettering. It is implemented in
`shared/src/commonMain/.../ui/theme/` (tokens, type, drafting primitives, framed controls, sheet
dialogs and menus, the logo).

- **Marks** on photos are numbered leader callouts, drawn by the same code in the mark editor and
  the place viewer.
- **Fonts:** NormStroke (ISO 3098 type B, CC0) for names, titles and annotations, built by
  [`tools/lettering`](tools/lettering); Iosevka Aile (OFL) for small text. Both are bundled under
  `composeResources/font`, with their licences in `composeResources/files/licenses`.
- **Logo:** the callout, what the app draws on a photo to point at a spot: a vermilion dot, a
  leader and a shelf with "kfdr" lettered on it. [`tools/logo`](tools/logo/generate.py) builds the
  Android and iOS launcher icons from NormStroke glyph outlines and prints the path data for
  `ui/theme/Logo.kt`.

## Layout

- [`shared/src/commonMain`](shared/src/commonMain/kotlin/org/example/kfdr): almost everything.
  - `model/`: data model and pure state transitions.
  - `storage/`: `store.json` and photo files.
  - `geo/`: distance and bearing math.
  - `ui/`: Compose Multiplatform screens.
  - `lock/`: the app lock.
  - `platform/`: interfaces for the OS.
- `shared/src/androidMain`, `shared/src/iosMain`: platform implementations (camera, image
  processing, location, compass, device authentication, app state).
- [`androidApp`](androidApp), [`iosApp`](iosApp): thin app shells.

## Building and running

- Android: `./gradlew :androidApp:assembleDebug`. Requires an Android SDK at the path in
  `local.properties`, with `minSdk` 30.
- iOS: open [`iosApp`](iosApp) in Xcode and run.
  - The simulator has no real camera; debug builds offer a generated test photo there.

## Tests

- `./gradlew :shared:allTests`: common tests on the Android host and the iOS simulator, plus the
  iOS image-processing tests.
- `./gradlew :shared:connectedAndroidDeviceTest`: the Android image-processing tests. Needs a
  device or emulator.
- `./gradlew check`: the above host tests, lint, and the network-permission check.

## Releasing

Raise both `versionName` and `versionCode` in
[`androidApp/build.gradle.kts`](androidApp/build.gradle.kts) and merge to `main`. The
[release workflow](.github/workflows/release.yml) runs the Android host tests and lint, builds a
signed APK, and publishes it as GitHub release `v<versionName>`. Merges that leave `versionName`
alone release nothing.

The workflow signs with the repository secrets `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD`. Local
release builds read the same key from `keystore.properties`, and are left unsigned without it.
