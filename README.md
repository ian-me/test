# SPEAC for Android

FlClash 소스 기반의 SPEAC Android VPN 앱입니다. Mihomo(Clash.Meta) 코어를 사용하며, 이 저장소의 배포 대상은 Android `arm64-v8a`입니다.

[English](README_EN.md) · [简体中文](README_zh_CN.md)

## 기능

- 계정 로그인 없이 XBoard 구독 링크를 가져와 프로필을 추가합니다.
- Clash/Mihomo 설정과 노드 구성을 사용하며, 실제 노드 지연 시간만 표시합니다. 홈 화면은 ping(ms)만 보여 주고 속도 테스트 수치를 꾸며 표시하지 않습니다.
- VPN 서비스가 실제로 연결된 상태에서만 보호 상태를 표시합니다.
- 한국어, 영어, 중국어(간체), 아랍어 UI를 지원합니다.
- IP 품질 카드는 `https://my.ippure.com/v1/info`의 실제 응답을 사용합니다. 응답에서 제공되지 않은 값은 비워 두며, IPPure가 확인한 IP와 VPN 출구 IP가 다르면 품질 정보를 표시하지 않습니다.

## 앱 정보

- 앱 ID: release `com.speac.vpn`, debug `com.speac.vpn.dev`
- 버전: `1.1.3` (ARM64 release versionCode `12103`)
- 최소 Android API: 24 · 대상 API: 37
- APK ABI: `arm64-v8a` 단일 ABI

빌드 결과는 `build/app/outputs/flutter-apk/`에 생성됩니다.

## 소스에서 빌드

필요한 도구는 Flutter 3.50.3, JDK 21, Android SDK Platform 37, NDK 28.2.13676358, Go 및 Rust 1.99입니다. Rust toolchain은 `plugins/rust_api/rust/rust-toolchain.toml`에 고정되어 있습니다.

```bash
flutter pub get
flutter analyze --no-pub
flutter test --no-pub test/providers/ippure_info_test.dart test/common/xboard_subscription_url_test.dart
flutter build apk --no-pub --target-platform android-arm64 --split-per-abi --debug
flutter build apk --no-pub --target-platform android-arm64 --split-per-abi --release
```

예상 결과는 `app-arm64-v8a-debug.apk`와 `app-arm64-v8a-release.apk`입니다. Debug APK에는 `.dev` 앱 ID가 붙어 release 설치본과 별도로 설치됩니다. Release 빌드는 현재 저장소에 release 키가 없으면 Android debug 키로 서명됩니다. 공식 업데이트용 APK는 `android/app/keystore.jks`와 `android/local.properties`에 비공개 release 서명 설정을 한 뒤 빌드해야 합니다. 키나 비밀번호를 저장소에 커밋하지 마세요.

## 라이선스와 출처

이 앱은 [FlClash](https://github.com/chen08209/FlClash) 소스에서 파생되어 수정되었습니다. 전체 GPL-3.0 라이선스는 [LICENSE](LICENSE), 구성 요소별 출처와 고지는 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md), Mihomo 라이선스는 `core/Clash.Meta/LICENSE`에서 확인할 수 있습니다.
