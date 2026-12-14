# Mihomo Android integration notes

- Mihomo Android AAR reference: https://github.com/oviron/libmihomo-android
- Pinned wrapper release: `v0.3.22` (bundled Mihomo core `v1.19.35`, bridge ABI 4 per upstream release matrix).
- AAR asset: https://github.com/oviron/libmihomo-android/releases/download/v0.3.22/libmihomo-android-v0.3.22.aar
- SHA-256 verified against the release checksum: `f283d6e79a329a53e65f3cfafe78df6cf52129e0e366689b8a194e18ed2f627c`.
- The AAR exposes `Clash.load(nativeLibraryDir)`, `Clash.quickSetup(initJson, setupJson, callback)`, `Clash.startTUN(detachedFd, TunInterface, device, stack, address, dns, mtu)`, `Clash.stopTun()`, `Clash.getTraffic()`, and the `TunInterface.protect` callback. The app hands its Android `VpnService.Builder.establish()` file descriptor to Mihomo; the connection status is set only after `startTUN` succeeds.
- Upstream Mihomo TUN configuration reference: https://wiki.metacubex.one/en/config/inbound/tun/ . Android `VpnService` owns the routes; the SPEAC-generated runtime config enables Mihomo TUN and uses the `system` stack.
- Mihomo controller API reference: https://wiki.metacubex.one/en/api/ . `PUT /proxies/{groupName}` with `Authorization: Bearer <secret>` and `{"name":"<proxy>"}` changes a selectable group member; SPEAC binds the controller to loopback and generates a private local secret.
- FlClash Android core architecture reference: https://github.com/chen08209/FlClash/blob/main/.agents/architecture.md .
- AAR includes native libraries for `arm64-v8a`, `armeabi-v7a`, and `x86_64`; SPEAC's Gradle ABI split remains ARM64-only.
- This app integrates the third-party wrapper AAR; it does not reproduce the Go/cgo build pipeline. See upstream licensing and maintenance notes before redistributing modified engine binaries.

## XBoard subscriptions and node latency

- XBoard's client subscription endpoint is `/api/v1/client/subscribe`; its client controller selects the subscription format from the request's `flag` or User-Agent: https://github.com/cedar2025/xboard/blob/master/app/Http/Controllers/V1/Client/ClientController.php . XBoard's documented Meta-compatible format uses `flag=meta` (and commonly `types=all`): https://github.com/cedar2025/Xboard/issues/105 . SPEAC replaces existing `flag` and `types` values with `meta` and `all`, preserving the token and other query parameters, and validates the downloaded response as a Mihomo YAML mapping before saving it. Subscription URLs must use HTTPS and the token-bearing URL is kept in the app's private profile storage for refresh; subscription URLs and response bodies are not written to logs or this repository.
- Node delay checks use Mihomo's `GET /proxies/{name}/delay` endpoint with `url=https://www.gstatic.com/generate_204` and a 5-second core timeout: https://wiki.metacubex.one/en/api/ . These are HTTP delay measurements through individual Mihomo outbounds, not ICMP echo pings. SPEAC calls `Clash.quickSetup` to prepare the local controller before establishing the Android TUN, then polls its loopback `/version` endpoint before testing. The wrapper documents a setup-then-`startTUN` flow: https://raw.githubusercontent.com/oviron/libmihomo-android/v0.3.22/README.md . Whether the controller responds before TUN startup and how actual nodes route still require tests on an Android device with the user's XBoard subscription.

## Android per-app proxy rules

The Mihomo Android bridge exposes `TunInterface.resolverProcess(protocol, source, target, uid): String`. The pinned wrapper README documents that this callback runs on Go worker threads and should avoid slow work: https://github.com/oviron/libmihomo-android . SPEAC maps the supplied Android UID to a unique installed package name (pre-cached before TUN starts), enables Mihomo `find-process-mode: strict`, and prepends rules of the form `PROCESS-NAME,<package>,<proxy-name>` to the imported profile rules. Matching app connections therefore use the selected actual proxy outbound; unmatched apps continue through the profile's rules. Upstream FlClash shows the Android bridge feeding socket UID and package name into Mihomo process metadata: https://github.com/chen08209/FlClash/blob/main/core/lib.go . Mihomo v1.19.35's package resolver hook is in source: https://github.com/metacubex/mihomo/blob/v1.19.35/component/process/process.go . Some Android apps share UIDs; the SPEAC picker excludes apps with a shared UID because the bridge cannot reliably distinguish those packages. Physical-device testing is still needed to validate the exact UID callback behavior of the bundled wrapper/core combination.

## License and branding notes verified from upstream

- The pinned `oviron/libmihomo-android` Android bridge repository states GPL-3.0 and its v0.3.22 release matrix identifies bundled MetaCubeX Mihomo v1.19.35 and bridge ABI 4: https://github.com/oviron/libmihomo-android . The upstream license is at https://github.com/oviron/libmihomo-android/blob/main/LICENSE .
- MetaCubeX Mihomo v1.19.35's license text is GPL-3.0: https://github.com/MetaCubeX/mihomo/blob/v1.19.35/LICENSE .
- The upstream README asks downstream projects unaffiliated with MetaCubeX not to use the engine name in their project names: https://github.com/MetaCubeX/mihomo/blob/Meta/README.md . The app/product remains SPEAC-branded; the engine name appears only as technical attribution.
