# SPEAC Android

SPEAC 是基于 FlClash 源码改造的 Android VPN 应用，使用 Mihomo（Clash.Meta）内核。本仓库中的 SPEAC 安装包面向 Android `arm64-v8a`。

[한국어](README.md) · [English](README_EN.md)

## 功能

- 无需创建应用账号，即可导入 XBoard 订阅链接。
- 支持 Clash/Mihomo 配置并显示实测节点延迟。首页只显示毫秒级 ping，不会编造测速数据。
- 只有 VPN 服务实际连接时才显示受保护状态。
- 支持韩语、英语、简体中文和阿拉伯语界面。
- IP 质量卡片使用 `https://my.ippure.com/v1/info` 的实时响应。接口未提供的字段保持为空；当 IPPure 观测到的 IP 与 VPN 出口 IP 不同时，不显示质量详情。

## 应用信息

- 应用 ID：release `com.speac.vpn`；debug `com.speac.vpn.dev`
- 版本：`1.1.3`（ARM64 release versionCode `12103`）
- 最低 Android API：24 · 目标 API：37
- APK ABI：仅 `arm64-v8a`

构建产物位于 `build/app/outputs/flutter-apk/`。

## 从源码构建

需要 Flutter 3.50.3、JDK 21、Android SDK Platform 37、NDK 28.2.13676358、Go 和 Rust 1.99。Rust 工具链版本固定在 `plugins/rust_api/rust/rust-toolchain.toml`。

```bash
flutter pub get
flutter analyze --no-pub
flutter test --no-pub test/providers/ippure_info_test.dart test/common/xboard_subscription_url_test.dart
flutter build apk --no-pub --target-platform android-arm64 --split-per-abi --debug
flutter build apk --no-pub --target-platform android-arm64 --split-per-abi --release
```

预期产物为 `app-arm64-v8a-debug.apk` 和 `app-arm64-v8a-release.apk`。Debug APK 的应用 ID 带有 `.dev` 后缀，可与 release 版本并存。如果没有配置 release 密钥，release 构建会使用 Android debug 密钥签名。正式发布更新前，请通过 `android/app/keystore.jks` 和 `android/local.properties` 配置私有 release 密钥；不要将密钥或密码提交到仓库。

## 许可证与来源

本应用基于 [FlClash](https://github.com/chen08209/FlClash) 源码修改。完整 GPL-3.0 文本见 [LICENSE](LICENSE)，组件归属与声明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)，Mihomo 许可证保留在 `core/Clash.Meta/LICENSE`。
