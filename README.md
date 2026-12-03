# إيبك عربي (Android app for apk3rade.mangoad.online)
Java, no Kotlin. Gradle 8.7, AGP 8.5.2, JDK 17, compileSdk/targetSdk 35, minSdk 29. Package online.mangoad.apk3rade.
Release build: export KS_FILE=<path to .jks> KS_PASS=<password> (key alias: ebekarabi), then `gradle assembleRelease`.
APK: app/build/outputs/apk/release/app-release.apk. Needs ANDROID_HOME with platforms;android-35 and build-tools;35.0.0.
Unit test (Robolectric launch test): `gradle testDebugUnitTest`.
Version: app/build.gradle (versionCode/versionName). Never regenerate the signing key after the first release.

## Releases
Push a tag like `v2.0.0` and GitHub Actions builds, signs and publishes `ebek-arabi-<version>.apk` as a Release. The signing key lives only in repository secrets (KEYSTORE_BASE64, KEYSTORE_PASSWORD). Never replace it, or updates will not install.
