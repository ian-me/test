# SPEAC for Android

SPEAC is an Android VPN app derived from FlClash and powered by the Mihomo (Clash.Meta) core. The SPEAC distribution in this repository targets Android `arm64-v8a`.

[한국어](README.md) · [简体中文](README_zh_CN.md)

## Features

- Import an XBoard subscription link without creating an app account.
- Use Clash/Mihomo profiles and show measured node latency. The home screen displays ping in milliseconds only; it does not fabricate speed-test values.
- Show protection only while the VPN service is actually connected.
- UI languages: Korean, English, Simplified Chinese, and Arabic.
- The IP-quality card uses the live response from `https://my.ippure.com/v1/info`. Missing response fields stay empty, and quality details are hidden when IPPure's observed IP differs from the VPN exit IP.

## App details

- Application ID: release `com.speac.vpn`; debug `com.speac.vpn.dev`
- Version: `1.1.3` (ARM64 release versionCode `12103`)
- Minimum Android API: 24 · Target API: 37
- APK ABI: `arm64-v8a` only

Build outputs are written to `build/app/outputs/flutter-apk/`.

## Build from source

Requirements: Flutter 3.50.3, JDK 21, Android SDK Platform 37, NDK 28.2.13676358, Go, and Rust 1.99. The Rust toolchain is pinned in `plugins/rust_api/rust/rust-toolchain.toml`.

```bash
flutter pub get
flutter analyze --no-pub
flutter test --no-pub test/providers/ippure_info_test.dart test/common/xboard_subscription_url_test.dart
flutter build apk --no-pub --target-platform android-arm64 --split-per-abi --debug
flutter build apk --no-pub --target-platform android-arm64 --split-per-abi --release
```

The expected APKs are `app-arm64-v8a-debug.apk` and `app-arm64-v8a-release.apk`. The debug APK uses the `.dev` application ID and can be installed alongside the release app. If no release key is configured, the release build falls back to the Android debug key. For a distributable update, configure a private release key through `android/app/keystore.jks` and `android/local.properties` before building; never commit keys or passwords.

## License and attribution

This app is modified from [FlClash](https://github.com/chen08209/FlClash). The full GPL-3.0 text is in [LICENSE](LICENSE); component attribution is in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md), and the Mihomo license remains at `core/Clash.Meta/LICENSE`.
