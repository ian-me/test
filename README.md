# SPEAC for Android

SPEAC is an Android VPN client with its own Kotlin/Jetpack Compose codebase, SPEAC branding, and Mihomo tunnel integration. Its dashboard takes visual inspiration from the compact Material card layout in [FlClash](https://github.com/chen08209/FlClash); no FlClash source code is included. The launcher and VPN service use the Mihomo core through the pinned Android bridge; profiles and proxy nodes are supplied by the user. SPEAC does not bundle a VPN provider, server directory, or fabricated connection results. The application ID remains `com.speac.vpn`.

## What's new in 1.1.2

- Reworked the dashboard into compact connection, live traffic, public IP, location, and profile cards.
- Added labeled Material bottom navigation and refreshed dark/light surfaces while keeping SPEAC's emerald accent.
- Preserved the existing Mihomo VPN service, subscription import, profile management, and node latency controls.

## Requirements

- JDK 17 with `javac`
- Android SDK Platform 37 and Android Build Tools
- Android NDK 28.0.13004108
- ARM64-compatible Android device, Android 7.0 / API 24 or later
- The included Mihomo AAR at `app/libs/libmihomo-android-v0.3.22.aar`

Set `ANDROID_HOME` and `ANDROID_SDK_ROOT` to your SDK directory. If necessary, set `ANDROID_NDK_HOME` to the NDK 28.0.13004108 directory. The checked-in AAR is pinned and its SHA-256 and API notes are recorded in `MIHOMO-INTEGRATION-NOTES.md`.

## Build and install

From the project root, build the ARM64 evaluation APKs:

```sh
./gradlew :app:assembleOtherDebug :app:assembleOtherRelease
```

The output files are:

```text
app/build/outputs/apk/other/debug/SPEAC-1.1.2-vpn-arm64-v8a-debug.apk
app/build/outputs/apk/other/release/SPEAC-1.1.2-vpn-arm64-v8a.apk
```

Install the debug APK on an ARM64 Android device with:

```sh
adb install -r app/build/outputs/apk/other/debug/SPEAC-1.1.2-vpn-arm64-v8a-debug.apk
```

The build compiles against Android API 37, targets API 36, and packages only `arm64-v8a`. On first connection, approve Android's VPN permission. Import a compatible Clash Meta / Mihomo YAML profile or HTTPS subscription before connecting. XBoard `/api/v1/client/subscribe` URLs are requested with `flag=meta&types=all`, replacing any existing values while preserving the token and other query parameters.

The evaluation release is signed with Android's standard debug key, not a production publishing key. Its signing certificate matches the published 1.1.1 APK, so it can update that test release in place. Use a protected production signing key for a Play Store release.

## What works

- **Real VPN tunnel:** the SPEAC Android `VpnService` passes its TUN descriptor to the bundled Mihomo engine and reports connected only after tunnel startup succeeds.
- **Profiles:** import local Clash YAML or an HTTPS subscription, select profiles, and refresh subscriptions. XBoard client subscriptions are explicitly requested in Mihomo format and the response must validate as YAML before it is saved.
- **Locations:** list real outbounds from the imported profile, search, sort, favorite, review recent picks, and select supported nodes. Measure one node or all nodes with Mihomo's HTTP delay API before or during a VPN connection; these are not ICMP pings.
- **Home:** show tunnel state, separate upload/download rates, a public-IP lookup, and quick paths to locations and profiles.
- **DNS:** use the imported profile's DNS or choose Cloudflare, Quad9, or Google DNS-over-HTTPS. A changed resolver applies on the next connection.
- **Automatic connection:** optionally attempt connection with the active profile when SPEAC is opened. Android may request VPN and notification permissions.
- **Per-app node routing:** assign an installed launcher app to a specific proxy outbound from the active profile. Rules are generated in the runtime YAML; each app must have a unique Android UID, and routing changes apply after reconnecting. Apps sharing a UID are excluded because Android cannot reliably distinguish them through this resolver.
- **System kill switch:** the settings shortcut opens Android VPN settings. The user can enable SPEAC's Always-on VPN and Block connections without VPN there; Android, not an in-app toggle, enforces those controls.
- **Languages and appearance:** Korean, English, Simplified Chinese, and Arabic; charcoal-and-emerald dark theme by default with a selectable light theme.

## Verification and limits

The debug and release ARM64 APKs were built with JDK 17, and all four `XboardSubscriptionUrlTest` unit tests passed. The release APK passed `apksigner` verification, and its `com.speac.vpn` package ID, version, and `arm64-v8a` native libraries were checked.

An Android 11 x86_64 AVD was attempted in software TCG mode, but the system server and package manager did not finish starting, so the app could not be installed. An ARM64 AVD cannot run on this x86_64 host. The app therefore could not be launched on-device, and no VPN tunnel or node-delay test was performed on an Android device or emulator.

A user-provided HTTPS subscription was fetched successfully and parsed with the app's SnakeYAML version and validation rules. VPN tunnel startup against the user's service and actual node latency results remain unverified on-device. Before a VPN tunnel is started, SPEAC prepares Mihomo's local controller to allow HTTP delay tests; whether this works on the target Android device still needs on-device verification. Node availability and names come only from the profile the user imports; this app has no provider account, subscription purchase, or built-in global location catalog.

The inherited SagerNet client source remains in the repository, but the SPEAC launcher and the VPN service registered in the Android manifest use the Mihomo path. See `SOURCES.md`, `THIRD_PARTY_NOTICES.md`, and `LICENSE-GPL-3.0.txt` for provenance and license information.
