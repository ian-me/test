# SPEAC implementation sources

This project retains inherited source from the SagerNet sing-box for Android (SFA) client. The SPEAC launcher and registered Android VPN service now use a separate Mihomo-based implementation in `app/src/main/java/com/speac/vpn/speac/`.

## Engine and Android bridge

- Android bridge: [oviron/libmihomo-android](https://github.com/oviron/libmihomo-android), release `v0.3.22`, GPL-3.0.
- Bundled core: [MetaCubeX/mihomo](https://github.com/MetaCubeX/mihomo/tree/v1.19.35), version `v1.19.35`, bridge ABI 4.
- Pinned AAR release: [libmihomo-android-v0.3.22.aar](https://github.com/oviron/libmihomo-android/releases/download/v0.3.22/libmihomo-android-v0.3.22.aar).
- SHA-256 checked against the public release checksum: `f283d6e79a329a53e65f3cfafe78df6cf52129e0e366689b8a194e18ed2f627c`.
- `MihomoVpnService` owns Android `VpnService`, passes its established TUN descriptor to the bridge, and updates connected state only after the bridge starts successfully. `MihomoProfileStore` handles Clash YAML, DNS choices, and profile-specific per-app proxy rules.

## Per-app routing references

- The bridge API documents `TunInterface.resolverProcess(protocol, source, target, uid)` and its Android UID callback: [libmihomo-android README](https://github.com/oviron/libmihomo-android).
- [FlClash Android core](https://github.com/chen08209/FlClash/blob/main/core/lib.go) is an implementation reference for resolving Android UIDs to package names in Mihomo process metadata.
- [Mihomo v1.19.35 process resolver source](https://github.com/MetaCubeX/mihomo/blob/v1.19.35/component/process/process.go) defines the package-name lookup hook used by process-name routing.
- SPEAC maps UIDs to unique package names and prepends `PROCESS-NAME,<package>,<outbound>` rules. Shared-UID apps are excluded. Physical-device validation of the exact bridge callback and routing outcome remains outstanding.

## Inherited client and Android references

- Original client repository: [SagerNet/sing-box-for-android](https://github.com/SagerNet/sing-box-for-android).
- Inherited engine source: [SagerNet/sing-box v1.14.9](https://github.com/SagerNet/sing-box/tree/v1.14.9).
- Android VPN service guide: [developer.android.com/develop/connectivity/vpn](https://developer.android.com/develop/connectivity/vpn).
- Mihomo TUN reference: [wiki.metacubex.one/config/inbound/tun](https://wiki.metacubex.one/en/config/inbound/tun/).
- Mihomo controller API: [wiki.metacubex.one/api](https://wiki.metacubex.one/en/api/).

See `THIRD_PARTY_NOTICES.md` and `LICENSE-GPL-3.0.txt` for license information. The product, app ID, and APK names remain SPEAC-branded; Mihomo is identified only as the underlying engine.
