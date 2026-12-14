# SPEAC for Android

SPEAC is an Android VPN client that keeps the screen layout of [VPN Mobile App](https://www.figma.com/community/file/1461690797433768415/vpn-mobile-app) by Fentago Design (CC BY 4.0) while using shadcn/ui-inspired neutral surfaces, compact controls, and SPEAC's emerald accent. The layout is adapted for SPEAC's own branding, content, and features. The launcher and VPN service use the Mihomo core through the pinned Android bridge; profiles and proxy nodes are supplied by the user. SPEAC does not bundle a VPN provider, server directory, or fabricated connection results. The application ID remains `com.speac.vpn`.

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
app/build/outputs/apk/other/debug/SPEAC-1.1.1-vpn-arm64-v8a-debug.apk
app/build/outputs/apk/other/release/SPEAC-1.1.1-vpn-arm64-v8a.apk
```

Install the debug APK on an ARM64 Android device with:

```sh
adb install -r app/build/outputs/apk/other/debug/SPEAC-1.1.1-vpn-arm64-v8a-debug.apk
```

The build compiles against Android API 37, targets API 36, and packages only `arm64-v8a`. On first connection, approve Android's VPN permission. Import a compatible Clash Meta / Mihomo YAML profile or HTTPS subscription before connecting. XBoard `/api/v1/client/subscribe` URLs are requested with `flag=meta&types=all`, replacing any existing values while preserving the token and other query parameters.

The evaluation release is signed with the standard debug key, not a publishing key. It is intended for local installation and testing; create and protect a user-owned signing key before publishing. An APK signed with a different key cannot update this evaluation APK in place.

## What works

- **Real VPN tunnel:** the SPEAC Android `VpnService` passes its TUN descriptor to the bundled Mihomo engine and reports connected only after tunnel startup succeeds.
- **Profiles:** import local Clash YAML or an HTTPS subscription, select profiles, and refresh subscriptions. XBoard client subscriptions are explicitly requested in Mihomo format and the response must validate as YAML before it is saved.
- **Locations:** list real outbounds from the imported profile, search, sort, favorite, review recent picks, and select supported nodes. Measure one node or all nodes with Mihomo's HTTP delay API before or during a VPN connection; these are not ICMP pings.
- **Home:** show tunnel state, live traffic counters, a public-IP lookup, and a quick path to locations.
- **DNS:** use the imported profile's DNS or choose Cloudflare, Quad9, or Google DNS-over-HTTPS. A changed resolver applies on the next connection.
- **Automatic connection:** optionally attempt connection with the active profile when SPEAC is opened. Android may request VPN and notification permissions.
- **Per-app node routing:** assign an installed launcher app to a specific proxy outbound from the active profile. Rules are generated in the runtime YAML; each app must have a unique Android UID, and routing changes apply after reconnecting. Apps sharing a UID are excluded because Android cannot reliably distinguish them through this resolver.
- **System kill switch:** the settings shortcut opens Android VPN settings. The user can enable SPEAC's Always-on VPN and Block connections without VPN there; Android, not an in-app toggle, enforces those controls.
- **Languages and appearance:** Korean, English, Simplified Chinese, and Arabic; charcoal-and-emerald dark theme by default with a selectable light theme.

## Verification and limits

An Android 11 x86_64 AVD was attempted in software TCG mode. ADB connected, but `sys.boot_completed` remained unset; installing the test APK failed because the incomplete system's package manager threw a `PackageManagerInternal.freeStorage` null-pointer exception. The app therefore could not be launched, and no VPN tunnel or on-device node-delay test was performed.

The Gradle build produces ARM64 APKs. A user-provided HTTPS subscription was fetched successfully and parsed with the app's SnakeYAML version and validation rules, but no Android device or working emulator was available for end-to-end testing. VPN tunnel startup against the user's service and actual node latency results remain unverified on-device. Before a VPN tunnel is started, SPEAC prepares Mihomo's local controller to allow HTTP delay tests; whether this works on the target Android device still needs on-device verification. Node availability and names come only from the profile the user imports; this app has no provider account, subscription purchase, or built-in global location catalog.

The inherited SagerNet client source remains in the repository, but the SPEAC launcher and the VPN service registered in the Android manifest use the Mihomo path. See `SOURCES.md`, `THIRD_PARTY_NOTICES.md`, and `LICENSE-GPL-3.0.txt` for provenance and license information.
