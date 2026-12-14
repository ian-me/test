# SPEAC implementation sources

This Android project is derived from the open-source SagerNet sing-box for Android client (SFA), pinned to its `main` branch snapshot used for the 1.14.9 release, and embeds the matching `SagerNet/sing-box` v1.14.9 `libbox` Android AAR. The app is rebranded as SPEAC and package-renamed to `com.speac.vpn`; see `LICENSE` and `THIRD_PARTY_NOTICES.md` for attribution and license details.

## References

- SFA source repository: https://github.com/SagerNet/sing-box-for-android
- sing-box v1.14.9 engine source/tag: https://github.com/SagerNet/sing-box/tree/v1.14.9
- sing-box Android client documentation: https://sing-box.sagernet.org/en/docs/clients/android/
- sing-box Android feature limits (VpnService/TUN, package routing, live traffic notification): https://sing-box.sagernet.org/en/docs/clients/android/features/
- Android `VpnService` guide: https://developer.android.com/develop/connectivity/vpn
- FlClash architecture reference (Android gomobile AAR integration, used only as architecture inspiration): https://github.com/chen08209/FlClash/blob/main/.agents/architecture.md
- Android SDK command-line-tools package reference: https://developer.android.com/tools/sdkmanager

## Verified implementation facts

- SFA manages local/remote sing-box configuration files and provides TUN through Android `VpnService`.
- Android VPN startup requires the user approval returned by `VpnService.prepare()`, a foreground service/ongoing notification, and an established TUN interface; this implementation delegates those lifecycle tasks to the upstream Android client code.
- Profiles are user supplied. No bundled servers, fabricated locations, fake ping values, or simulated successful tunnel status are added.
- The project compiles against Android API 37, targets Android API 36, and packages the ARM64 (`arm64-v8a`) engine variant; app profile and tunnel formats remain sing-box v1.14.9 compatible.
