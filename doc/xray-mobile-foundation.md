# XRay-Mobile 0.1.0 — Foundation

## Scope and baseline

- Base: Eternal-Entropia/openxray-android, commit `1b84cfbc5efa3e9af942164e5a3c2dde43b77f51`.
- Android application: 0.1.0 (versionCode 2); engine version remains upstream 1.6.02.
- ARM64 only; Android API 24+ as configured upstream; compile/target API 34.
- JDK 17, Gradle wrapper 8.2, AGP 8.2.2, NDK 27.0.12077973, CMake 3.22.1.
- Preserve Java namespace, JNI names, application ID org.openxray, storage root and existing game modes. The upstream app and this fork cannot be installed side by side under the same application ID. Back up saves and settings before any migration; signature mismatches may prevent upgrades.
- Graphics backend and touch input unchanged. No Vulkan or device performance guarantees.
- Existing nine Git submodules must be checked out recursively. Do not build from a GitHub source ZIP.
- No credentials should be passed as build properties; crash report submission is off in ordinary builds. Review logs before sharing them; the manual tracker now points to this fork. The inherited gitreports integration is not validated.
- Preserve upstream copyright and license files. Do not distribute original game databases, binaries or other unlicensed proprietary game content; review the bundled overlay rights before public distribution.

## Build on Linux

Install the SDK command-line tools, JDK 17, Git, a C/C++ host toolchain and Ninja. From a Git clone:

```sh
git submodule update --init --recursive
sdkmanager "platforms;android-34" "build-tools;34.0.0" "ndk;27.0.12077973" "cmake;3.22.1"
cd android
bash gradlew --no-daemon :app:assembleDebug
cd ..
python3 scripts/verify_mobile_apk.py android/app/build/outputs/apk/debug/app-debug.apk
```

Accept Android SDK licenses as required. The Android Foundation workflow is designed to upload a debug APK, checksum and build metadata. It is not a production-signed release. GitHub may require enabling Actions on the fork.

## Device validation matrix

| Game | Directory under OpenXRay | Launcher support (inherited) | Device validation |
| --- | --- | --- | --- |
| Shadow of Chernobyl | soc | Present | Not run |
| Clear Sky | cs | Present | Not run |
| Call of Pripyat | cop | Present | Not run |

Use the original README's game-specific file layout and a lawful PC installation. Preserve independent saves. For each game, record device, Android version, GPU, renderer and exact PC game version. Check launcher start, menu, new game, movement, UI, sound, save/load, transition, clean exit and restart. Test at least one Adreno and one Mali device when available. Collect logs for failures; remove personal details before sharing.

## Acceptance criteria

1. Recursive clone and native debug build succeed.
2. APK contains ARM64 libraries and all three overlay directories; app ID and version match the intended build.
3. APK installs and launcher opens on a physical ARM64 device.
4. Each game passes its device validation checklist.

Steps 1–4 are pending until supported by actual logs/results. A package inspection alone cannot establish gameplay compatibility.
