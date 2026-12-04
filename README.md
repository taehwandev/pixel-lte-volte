# Pixel LTE · 한국 VoLTE (LG U+ APN + 내장 무선 ADB)

한국에서 Google Pixel 기기(최신 **Android 16 / Android 17 QPR** 포함)를 사용할 때 **외부 Shizuku 앱 설치 없이 단일 앱만으로** 아래 3가지를 한 화면에서 해결하는 오픈소스(Apache-2.0) 유틸리티입니다.

1. **내장 무선 디버깅(Self-ADB) 및 USB 부트스트랩**: 최신 Android 16/17 Pixel에서 기존 Shizuku·패치 앱들이 강제 종료되던 원인을 수정하여 앱 단독으로 동작합니다.
2. **한국 VoLTE 활성화 + LG U+ 데이터/IMS APN 원탭 구성**: 한국(특히 3G 음성망이 없는 **LG U+ 및 LG U+ 망 알뜰폰**)에서 LTE 고정 시 통화 수·발신이 가능하도록 VoLTE CarrierConfig, LG U+ 공식 OMD IMS User-Agent, 데이터/MMS APN(`internet.lguplus.co.kr`), IMS APN(`ims`)을 한 번에 구성합니다.
3. **안전 LTE 고정 (Safe LTE Lock)**: VoLTE(IMS) 등록 여부를 실시간 확인한 뒤 **5G 비활성화(안전 LTE)** 또는 **재부팅 유지 LTE 전용 하드 고정**을 적용하며, IMS 미등록 상태에서 통화가 끊기는 사고를 방지합니다.

> **배포 및 설치 안내**: 본 프로젝트는 Google Play 스토어 배포 목적이 아닌 **오픈소스 GitHub 직접 배포/빌드용** 프로젝트입니다.
> - 저장소에 포함된 빌드 APK: [`releases/pixel-lte-volte-debug.apk`](./releases/pixel-lte-volte-debug.apk) (또는 GitHub Releases에서 다운로드 후 설치)
> - 실기기 검증: **Google Pixel 10 Pro XL (Android 17)** 에서 내장 권한 브리지 연결, 한국 VoLTE + LG U+ APN/UA 기본 활성화, LTE 전용 고정, 문자/통화 수·발신 동작을 확인했습니다.

## 앱 화면 (Pixel 10 Pro XL 실기기)

<p align="center">
  <img src="./docs/app-screen-full.png" alt="Pixel LTE · 한국 VoLTE 전체 화면" width="380" />
</p>

---

## 오픈소스 기반 및 라이선스 명시 (Upstream Attribution & License)

본 프로젝트는 **Apache License 2.0** 하에 공개되며, 내장 무선 ADB 페어링/연결 및 `app_process` 권한 브리지 아키텍처는 아래 오픈소스 프로젝트를 **기반(Based on)**으로 최신 Android 16/17 및 한국 통신 환경에 맞게 수정·확장하여 제작되었습니다.

| 업스트림 프로젝트 | 라이선스 | 본 프로젝트에서의 활용 및 주요 변경 사항 |
| :--- | :--- | :--- |
| **[Pixel-Tailor-CN/TensorIMS](https://github.com/Pixel-Tailor-CN/TensorIMS)** | Apache-2.0 | 내장 무선 ADB(mDNS 탐색, TLS 1.3 부트스트랩), `app_process` 단일 앱 권한 브리지, 네이티브 USB 스타터(`native_starter.cpp`), Android 17 `stopDelegateShellPermissionIdentity(int uid)` 호환 처리 기반. **변경점**: Android 17 무선 디버깅에서 `127.0.0.1` 루프백이 차단되는 문제를 해결하기 위해 mDNS로 확인된 기기 로컬 LAN IP 우선 연결(`AdbEndpoint` / `LocalAdbConnection`)로 개편하고, `WRITE_APN_SETTINGS` 권한 위임 및 한국 LG U+ APN·안전 LTE 고정 도메인을 추가함. |
| **[RikkaApps/Shizuku](https://github.com/RikkaApps/Shizuku)** | Apache-2.0 | Android 무선 디버깅 SPAKE2 페어링 네이티브 모듈(`libadb.so`, `PairingContext.java`), ADB RSA 2048 공개키 포맷 및 ADB 프로토콜 프레이밍 기반. |
| **[LSPosed/AndroidHiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass)** | Apache-2.0 | Android 13+ 숨김 API(Conscrypt TLS exporter, `ActivityThread`, `IActivityManager`) 런타임 접근에 사용. |
| **[Bouncy Castle](https://www.bouncycastle.org/)** | MIT | 내장 ADB 클라이언트용 자체 서명 X.509 인증서 생성에 사용. |

- 상세 저작권 및 변경 고지는 저장소 루트의 [`LICENSE`](./LICENSE), [`NOTICE`](./NOTICE), 그리고 [`app/src/main/assets/licenses/`](./app/src/main/assets/licenses/) 디렉터리에 함께 포함되어 있습니다.
- `kyujin-cho/pixel-volte-patch` (GPL-3.0)의 소스 코드는 복사하지 않았으며, 공개된 한국 통신사 규격(LG U+ APN 및 TTA-VoLTE OMD User-Agent 문자열)만을 참조하여 Apache-2.0으로 독립 구현했습니다.

---

## 왜 기존 Shizuku + Pixel VoLTE Patch가 최신 Pixel에서 죽거나 동작하지 않나요?

최신 Pixel (Android 16 QPR / Android 17) 환경에서는 아래 **4가지 플랫폼 변경**이 겹치며 기존 앱들이 연쇄적으로 실패합니다.

1. **`adb_wifi_enabled` 직접 쓰기 차단 (`SecurityException`)**: 일부 Shizuku 포크가 무선 디버깅 상태를 제어하려고 `Settings.Global`의 `adb_wifi_enabled`에 쓰기를 시도하다가 `MANAGE_DEBUGGING` 권한 거부로 즉시 크래시합니다. → **해결**: 본 앱은 시스템 설정값을 절대 직접 쓰지 않고 개발자 옵션 인텐트와 순수 NSD(mDNS) 탐색만 사용합니다.
2. **Android 17 무선 ADB의 `127.0.0.1` 루프백 차단 + `ACCESS_LOCAL_NETWORK` 요구**: Android 17부터 무선 디버깅 mDNS 탐색에 `android.permission.ACCESS_LOCAL_NETWORK` 런타임 권한이 필요하며, `127.0.0.1` 대신 **mDNS가 광고한 기기 자신의 Wi-Fi LAN IP**로 접속해야 페어링·연결이 성립합니다. → **해결**: `ACCESS_LOCAL_NETWORK` 권한 요청 + 기기 소유 네트워크 인터페이스와 대조 검증된 LAN IP 우선 접속(`LocalAdbConnection`)을 구현했습니다.
3. **`IActivityManager.stopDelegateShellPermissionIdentity` 시그니처 변경 (`LinkageError`)**: Android 17 QPR 이후 인자 없는 메서드가 `stopDelegateShellPermissionIdentity(int uid)`로 변경되어 기존 패치 앱이 크래시합니다. → **해결**: API 37+ `(uid)` 호출 후 `LinkageError` 시 구형 `()`으로 안전하게 폴백합니다.
4. **`CarrierConfigManager.overrideConfig`의 Shell UID 및 `persistent=true` 제한**: 최신 Pixel 빌드에서 Shell UID 직접 호출 또는 `persistent=true` 호출이 거부될 수 있습니다. → **해결**: 앱 자체 UID Instrumentation(`TelephonyBrokerInstrumentation`)에 최소 권한(`MODIFY_PHONE_STATE`, `READ_PRIVILEGED_PHONE_STATE`, `WRITE_APN_SETTINGS`)만 짧게 위임하고, `persistent=true` 실패 시 `persistent=false`로 자동 폴백합니다.

### OS/모뎀 업데이트 직후 IMS가 `등록 중`에서 멈추는 경우 (IMS 재등록 동작)

Pixel 10 Pro XL Android 17 베타(`DP11.261030.003 → DP11.261109.008`, 베이스밴드 `g5400i-260908 → g5400i-261027`) 업데이트 직후, Shannon IMS가 `IMS_REGISTERING`에서 멈춘 채 등록되지 않고, `resetIms`나 VoLTE 설정 토글로는 풀리지 않다가 **모뎀 재시작(RADIO_UNAVAILABLE) 직후 1초 안에 등록**되는 현상을 실기기에서 확인했습니다. 이에 맞춰 **[IMS 재등록]** 버튼은 다음 순서로 동작합니다.

1. **재등록 트리거는 요청당 1회만**: VoLTE(4G 통화) 설정이 켜져 있으면 `ITelephony.resetIms(slot)`만 호출하고, 꺼져 있으면 설정을 켜는 것으로 등록을 시작합니다. (예전처럼 VoLTE 토글 off/on과 `resetIms`를 함께 보내면 약 3초 간격으로 등록 해제가 두 번 일어나 진행 중이던 REGISTER가 `CODE_LOCAL_NOT_REGISTERED(1001)`로 계속 끊겼습니다.) 토글은 `resetIms`를 쓸 수 없을 때만 쓰는 마지막 대안이며, 실패하더라도 VoLTE 설정을 다시 켜 둡니다.
2. **최대 20초 동안 등록 확인**: `resetIms`는 호출 후 약 2.5~3초 뒤에 반영되므로, 등록 해제를 실제로 확인했거나 8초가 지난 뒤에 보이는 `등록됨`만 성공으로 판정합니다.
3. **모뎀 재시작으로 승격**: 그래도 등록되지 않고 **통화 중이 아닐 때만** 브리지(shell UID)에서 `ITelephony.rebootModem(slot)`을 호출한 뒤 최대 45초 동안 등록을 확인합니다. 통화 상태를 읽을 수 없거나 재시작이 거부되면 재시작하지 않고, 비행기 모드를 껐다 켜라고 안내합니다.

---

## 사용 방법 (3단계 원페이지 구성)

### 1단계: 내장 무선 디버깅 연결
1. **개발자 옵션 열기** → **무선 디버깅**을 켭니다 (Wi-Fi 연결 필요).
2. 앱에서 **[무선 페어링 및 연결]**을 누른 뒤, 무선 디버깅의 **[페어링 코드로 기기 페어링]**을 엽니다.
3. 상단 알림창에 뜬 **[코드 입력]** 버튼에 화면의 **6자리 숫자**를 입력하면 페어링과 권한 브리지 연결이 한 번에 완료됩니다.
   - 한 번 페어링한 뒤에는 다음부터 **[기존 페어링 연결]**만 누르면 됩니다.
   - Wi-Fi가 없는 환경에서는 **[PC USB ADB 연결]**을 눌러 표시되는 1줄 `adb shell ...` 명령어로도 즉시 활성화할 수 있습니다.

### 2단계: 한국 VoLTE + LG U+ APN 설정
- **LG U+ 데이터/MMS APN, IMS APN, 공식 OMD User-Agent는 기본값 On**으로 설정되어 있습니다. (KT/SKT 유심에서도 기존 기본 데이터 APN(`preferapn`)은 덮어쓰지 않고 안전하게 유지됩니다.)
- **[한국 VoLTE + LG U+ APN 원탭 적용]** 버튼을 누르면 아래 항목이 한 번에 적용되고 IMS 재등록이 요청됩니다.
  - VoLTE 활성화 및 APN 추가/수정 잠금 해제 (`allow_adding_apns_bool=true`, `hide_ims_apn_bool=false` 등)
  - **LG U+ 데이터/MMS APN**: `internet.lguplus.co.kr` (`mmsc=http://omammsc.uplus.co.kr:9084`, 포트 `9084`, `default,supl,mms`, `IPV4V6`)
  - **LG U+ IMS APN**: `ims` (`type=ims`, `IPV4V6`)
  - **LG U+ OMD IMS User-Agent**: `TTA-VoLTE/3.0 GB17L/T1B1.220819.007 Device-Type/Android_Phone OMD`
  - 유심의 `MCC/MNC`를 자동 감지하여 알뜰폰(MVNO) 유심에도 대응하며, 필요 시 수동(`450`/`06`) 지정도 가능합니다.
  - 기기 ROM 정책상 통신사 APN DB 직접 쓰기가 차단된 경우에도 APN 추가 잠금이 이미 해제되므로, **[APN 값 복사 후 설정 열기]** 버튼으로 즉시 붙여넣을 수 있습니다.

### 3단계: 안전 LTE 고정
- 상단 유심 상태가 **`IMS 등록됨 (통화 가능)`**으로 바뀐 것을 확인한 뒤 선택하세요.
  - **[5G 끄기 (안전 LTE 권장)]**: `carrier_nr_availabilities_int_array`를 비워 5G만 안전하게 끄고 LTE로 동작시킵니다.
  - **[LTE 전용 고정 (재부팅 유지)]**: 원래 네트워크 비트마스크를 백업한 뒤 `LTE / LTE+(CA)`만 허용합니다. IMS가 미등록이면 통화 두절 방지 경고가 먼저 표시됩니다.
  - **[원래 네트워크 복구]** / **[모든 VoLTE · 네트워크 오버라이드 초기화]**: 언제든 백업된 원래 상태로 복원합니다.

---

## 빌드 방법

- 요구 사항: **JDK 21**, Android SDK (`compileSdk 37`, Build-Tools `37.0.0`, NDK `30.0.16248370`, CMake `4.1.2`)

```bash
./gradlew testDebugUnitTest assembleDebug
```

빌드된 디버그 APK 경로: `app/build/outputs/apk/debug/app-debug.apk`
