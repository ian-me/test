# SPEAC VPN (Android, arm64, Android 10+)

## 빌드
1. Go와 Android SDK/NDK를 설치한 뒤 `sh core/build.sh`를 실행해 `app/libs/core.aar`를 생성합니다.
2. `./gradlew assembleDebug`를 실행합니다. 래퍼는 Gradle 8.9을 사용합니다.
3. 앱 설정에서 구독 URL을 입력한 뒤 연결합니다.

## 빌드 상태
- `assembleDebug` 컴파일 성공 (Gradle 8.9).
- 실기기에서의 설치·연결 동작은 아직 확인하지 않았습니다.
- 엔진: Mihomo (GPL-3.0). 앱 배포 시 해당 라이선스의 소스 공개 의무를 따르세요.
