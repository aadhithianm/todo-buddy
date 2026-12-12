# TaskBuddy

**Plan • Focus • Grow** — A free, offline Android to-do app for college students, built with Jetpack Compose, Material 3, Room, Glance widgets, and an animated pet companion.

- **100% local & private:** No account, no ads, no analytics, and no `INTERNET` permission.
- **No artificial limits:** Unlimited tasks, categories, themes, fonts, wallpapers, and home screen widgets.
- **Streak & habit companion:** Priority-based daily streaks with configurable forgiveness modes (Strict, Gentle, Rest day), smart waking-hour water reminders, and an interactive pet companion.

## Screenshots

_Screenshots pending device capture before `v1.0.0` release._

## Installing (APK)

1. Download the APK for your device from the [GitHub Releases](../../releases) page:
   - Most modern phones: `app-arm64-v8a-release.apk` (smallest download)
   - Any device / unsure: `app-universal-release.apk`
2. Verify the SHA-256 checksum against the matching `.sha256` file on the release page.
3. Open the downloaded `.apk` on your phone. Android will prompt you to allow **"Install unknown apps"** (install from unknown sources) for your browser or file manager — enable it for that app and confirm the installation.
4. **Updates:** Because TaskBuddy is distributed directly via GitHub Releases rather than a store, updates are manual (download the newer release APK) or can be tracked with an open-source release tracker such as [Obtainium](https://github.com/ImranR98/Obtainium).

## Building from source

### Prerequisites
- JDK 17+
- Android SDK (API 37 / `compileSdk` 37, `minSdk` 29)

### Commands

```bash
# Run unit tests, lint, detekt, and build debug + release APKs
./gradlew testDebugUnitTest lintDebug lintRelease detekt assembleDebug assembleRelease

# Verify merged manifest has no INTERNET permission (Windows PowerShell)
powershell -File scripts/check-manifest.ps1
```

On Windows, use `.\gradlew.bat` instead of `./gradlew`.

### Release signing

Local release builds default to unsigned unless signing environment variables are provided (`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). Tagging `vX.Y.Z` triggers `.github/workflows/release.yml` to build, audit the merged manifest, sign, and publish APKs with SHA-256 checksums. See [docs/08-RELEASE.md](docs/08-RELEASE.md) for keystore setup.
