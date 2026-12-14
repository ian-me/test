# SPEAC for Android

## Downloads (ARM64 only)

### Mihomo edition

- [Release APK](https://github.com/ian-me/test/releases/download/mihomo-v1.0.0/SPEAC-1.0.0-vpn-ARM64-release.apk)
- [Debug APK](https://github.com/ian-me/test/releases/download/mihomo-v1.0.0/SPEAC-1.0.0-vpn-ARM64-debug.apk)
- [Complete source ZIP](https://github.com/ian-me/test/releases/download/mihomo-v1.0.0/SPEAC-Android-vpn-source.zip)
- [Build guide](mihomo/README.md) · [Mihomo integration notes](mihomo/MIHOMO-INTEGRATION-NOTES.md)

### sing-box edition

- [Release APK](https://github.com/ian-me/test/releases/download/v1.0.0/SPEAC-1.0.0-ARM64-release.apk)
- [Debug APK](https://github.com/ian-me/test/releases/download/v1.0.0/SPEAC-1.0.0-ARM64-debug.apk)
- [Complete source ZIP](https://github.com/ian-me/test/releases/download/v1.0.0/SPEAC-Android-source.zip)


SPEAC is an Android-only, sing-box-based VPN client. It uses user-imported profiles and does not bundle VPN servers or fabricate locations or latency results. The app package is `com.speac.vpn`; the included engine is sing-box 1.14.9.

## Requirements

- JDK 17
- Android SDK Platform 37 and Android Build Tools
- Android NDK 28.0.13004108 (used by native dependencies)
- ARM64 engine archives `app/libs/libbox.aar` and `app/libs/libbox-legacy.aar`

Set `ANDROID_HOME`/`ANDROID_SDK_ROOT` to the SDK directory. If needed, set `ANDROID_NDK_HOME` to its `ndk/28.0.13004108` directory. The engine archives are included in the source ZIP; they are excluded from Git by `.gitignore` because of their size.

## Build debug and release APKs

From the project root:

```sh
./gradlew :app:assembleOtherDebug :app:assembleOtherRelease
```

The direct-install `other` flavor outputs APKs under:

```text
app/build/outputs/apk/other/debug/
app/build/outputs/apk/other/release/
```

Install the generated debug APK on an ARM64 Android device with:

```sh
adb install -r app/build/outputs/apk/other/debug/SPEAC-1.0.0-arm64-v8a-debug.apk
```

This build compiles against Android API 37, targets Android API 36, packages `arm64-v8a` only, and requires Android API 24 or later. VPN use requires importing a compatible profile or subscription and granting Android's VPN permission when prompted.

## Signing note

The local release variant is signed with the standard debug key so it can be installed for evaluation. This key is not a publishing/upload key. Create and protect a user-owned signing key and update the `release` signing configuration before publishing. An APK signed by a different key cannot update this evaluation APK in place.

## Included features

- Home, Locations, Profiles, and Settings navigation
- Local profile/subscription import through the inherited sing-box client
- Android VPN service lifecycle and VPN permission flow
- Live traffic and session state when supplied by the service
- Korean, English, Simplified Chinese, and Arabic resources
- SPEAC dark theme with a user-selectable light theme

Locations and latency show only entries and measurements supplied by imported profiles and the client. This build has no commercial server directory, server purchase/login flow, or provider-specific subscription portal. Package-level VPN routing and sing-box capabilities depend on the Android version and imported configuration.

## Current limitations

- Locations displays real outbound groups and supports connection testing; built-in location search, sorting, favorites, and recent-location views are not implemented.
- The Home screen does not fetch or display the public IP address, and it does not provide a separate quick-connect location picker.
- The APKs were build- and signature-verified, but were not installed or runtime-tested because no Android device was connected during this build.

## Source, documentation, and license

See `SOURCES.md` and `THIRD_PARTY_NOTICES.md` for upstream provenance and dependencies. The SFA-derived client and sing-box engine are licensed under GPL-3.0-or-later; the complete GPL text is in `LICENSE-GPL-3.0.txt`. The inherited `LICENSE` notice is retained verbatim:

```
Copyright (C) 2022 by nekohasekai <contact-sagernet@sekai.icu>

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program. If not, see <http://www.gnu.org/licenses/>.

In addition, no derivative work may use the name or imply association
with this application without prior consent.
```

The inherited README also states: “Under the license, forks of the app are not allowed to be listed on F-Droid or other app stores under the original name.”
