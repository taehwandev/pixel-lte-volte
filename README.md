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

## 사용 방법

한 번 설정해 두면 **재부팅하기 전까지는 다시 할 일이 없습니다.** 재부팅(OS 업데이트 포함)을 하면 1, 2단계를 다시 해 주세요.

### 1단계: 기기 연결
앱이 통신 설정을 바꿀 수 있도록, 폰의 "무선 디버깅" 기능으로 앱과 폰을 연결합니다. 컴퓨터는 필요 없습니다.

1. 폰을 **Wi-Fi에 연결**합니다.
2. 앱의 **[개발자 옵션]** 버튼으로 설정을 열고 **무선 디버깅**을 켭니다. (개발자 옵션이 안 보이면 설정 → 휴대전화 정보 → 빌드 번호를 7번 누르세요.)
3. 처음 한 번은 **[무선으로 연결하기]**를 누르고, 무선 디버깅 화면의 **[페어링 코드로 기기 페어링]**을 엽니다. 알림창에 뜬 **[코드 입력]**에 화면의 6자리 숫자를 넣으면 연결이 끝납니다.
4. 다음부터는 **[기존 연결로 시작]**만 누르면 됩니다.

상단 카드가 **연결됨**으로 바뀌면 다음 단계로 넘어갑니다. Wi-Fi가 없는 곳에서는 **[PC USB로 연결 (고급)]**으로 컴퓨터와 USB 케이블을 이용해 연결할 수도 있습니다.

### 2단계: VoLTE 켜기
유심을 자동으로 알아보고, 그 통신사에 맞는 설정을 미리 골라 둡니다. **버튼 하나만 누르면 됩니다.**

1. **[한국 VoLTE 원탭 적용]**을 누릅니다. (LG U+ 유심이면 **[VoLTE · LG U+ 설정 적용]**으로 보입니다.)
2. 상태가 **VoLTE 등록됨 (통화 가능)**으로 바뀌면 전화를 쓸 수 있습니다.
3. 한참 지나도 등록되지 않으면 **[IMS 재등록]**을 누르세요. 그래도 안 되면 앱이 통화 중이 아닐 때 모뎀을 한 번 다시 시작해 봅니다.

**세부 옵션 · 고급 설정**은 열지 않아도 됩니다. 통신사별 세부 값을 직접 바꾸고 싶을 때만 쓰세요.

### 3단계: 네트워크 고정 (선택)
VoLTE가 등록된 뒤, 통화를 더 안정적으로 쓰고 싶을 때만 고릅니다. 안 해도 전화는 됩니다.

- **5G 끄기 (권장)**: 5G만 끄고 LTE로 씁니다. 재부팅하면 VoLTE와 함께 원래대로 돌아가서 안전합니다.
- **LTE 전용**: 3G·5G를 모두 막고 LTE만 씁니다. 재부팅해도 이 설정은 남지만 VoLTE는 꺼지기 때문에, 재부팅 뒤 2단계를 다시 하기 전까지는 **전화가 안 됩니다.**
- **원래 네트워크로 되돌리기**: 3단계에서 바꾼 것을 처음 상태로 돌립니다.

---

## 자주 묻는 질문 (Q&A)

### Q. 재부팅하고 나니 전화가 안 돼요.
순정(user) 빌드에서는 VoLTE 설정이 재부팅 뒤에 남지 않습니다(`overrideConfig`를 `persistent=false`로만 적용할 수 있습니다). 재부팅할 때마다 앱을 열어 **1단계 연결 → 2단계 원탭 적용**을 다시 해 주세요.

특히 **LTE 전용**으로 고정해 둔 상태라면 주의가 필요합니다. LTE 전용 설정은 재부팅 뒤에도 남지만 VoLTE 설정은 사라지기 때문에, 다시 적용하기 전까지는 전화를 걸 수도 받을 수도 없습니다. 그래서 앱은 LTE 전용보다 **5G 끄기**를 권장합니다.

### Q. 화면에는 `연결됨`인데 "내장 권한 브리지가 연결되지 않았습니다"가 떠요.
권한 브리지가 중간에 끊긴 상태입니다. 재부팅하거나 앱이 강제 종료되면 끊기고, 그 밖에도 원인을 확인하지 못한 채 한 시간쯤 뒤에 끊긴 사례가 있었습니다. 이전 버전은 끊긴 뒤에도 `연결됨`을 그대로 보여 주는 버그가 있었고, 다음 버전에서 `연결 전`으로 바뀌도록 고쳤습니다. **1단계 연결을 다시** 하면 됩니다. 이미 적용한 VoLTE 설정은 브리지가 끊겨도 재부팅 전까지 유지됩니다.

### Q. 이동하면서 망이 바뀌거나 신호가 끊기면 다시 적용해야 하나요?
아닙니다. 앱이 넣은 VoLTE 설정은 재부팅 전까지 폰에 남아 있고, 망이 바뀌거나 신호가 끊겼다 돌아오면 폰이 알아서 VoLTE를 다시 등록합니다.

실기 확인 결과(2026-12-07, Pixel 10 Pro XL · KT 유심): 비행기 모드를 켰다 끄자 앱 조작 없이 약 4초 뒤 VoLTE가 다시 등록됐고, 앱이 넣은 설정 11개도 그대로 남아 있었습니다.

### Q. IMS 재등록은 Wi-Fi가 있어야만 되나요?
[IMS 재등록] 버튼은 앱과 폰이 연결(1단계)된 상태에서만 동작합니다. Wi-Fi는 그 연결을 **처음 만들 때만** 필요하고, 버튼 자체는 폰 안에서 처리됩니다.

실기 확인 결과(2026-12-07): USB로 연결해 둔 상태에서 Wi-Fi를 꺼도 연결이 유지됐고, 그 상태에서 [IMS 재등록]이 정상적으로 동작했습니다. 무선 디버깅으로 만든 연결이 Wi-Fi가 끊긴 뒤에도 남는지는 아직 확인하지 못했습니다.

연결이 끊겼는데 Wi-Fi도 PC도 없다면 **비행기 모드를 껐다 켜세요.** 앱 없이 VoLTE를 다시 등록하는 방법입니다.

### Q. 5G도 같이 쓸 수 있나요? 왜 "5G 끄기 권장"인가요?
쓸 수는 있습니다. 3단계는 선택 사항이고 앱이 5G를 강제로 끄지 않습니다. 국내 5G(NSA)는 LTE에 붙은 채로 데이터만 5G를 더하는 방식이라, 통화는 5G를 켜 둬도 LTE 위의 VoLTE로 처리됩니다.

그래도 끄기를 권장하는 이유는 세 가지입니다.
- **통신사 5G 허용 목록**: 통신사는 단말 모델별로 5G 접속을 허용합니다. 국내 출시 모델이 아닌 Pixel은 5G가 안 잡히거나 붙었다 떨어졌다 할 수 있고, 그 과정에서 IMS 등록이 흔들릴 수 있습니다.
- **5G 단독(SA)망**: SA망에서는 통화를 LTE로 넘겨서(EPS fallback) 처리해야 하는데, 비공식 설정에서는 이 전환이 실패할 수 있습니다.
- **재부팅 대칭**: `5G 끄기`도 VoLTE와 같은 비영구 설정이라 재부팅하면 둘 다 함께 원래대로 돌아갑니다. 위 질문의 "VoLTE는 꺼졌는데 LTE에만 묶인" 상태가 생기지 않습니다.

실기 확인 결과(2026-12-07, Pixel 10 Pro XL · Android 17 베타 · KT 유심): 시스템 설정에서 `5G (권장)`을 켜도 VoLTE는 LTE로 등록된 상태를 유지했습니다. 다만 KT 망이 이 단말의 5G 이중 연결을 제한(`isDcNrRestricted=true`)해서 실제로는 5G에 붙지 않고 LTE-A로만 동작했습니다. 5G가 실제로 붙은 상태에서 통화가 유지되는지는 아직 확인하지 못했습니다.

시스템 설정의 5G 스위치(설정 → 네트워크 → SIM → 선호하는 네트워크 유형)와 이 앱의 `5G 끄기`는 별개입니다. 둘 중 하나라도 꺼져 있으면 5G는 쓰지 않습니다.

### Q. 통화 중에 끊기는 근본 원인은 앱으로 못 고치나요?
이 앱이 하는 일은 **통신사 설정값(CarrierConfig)과 APN을 바꿔 VoLTE 등록을 허용하는 것까지**입니다. 실제 통화는 Pixel 모뎀의 IMS 스택과 통신사 망이 처리하고, 앱은 통화 도중에 끼어들 수 없습니다. 끊김은 대략 세 가지로 나뉩니다.

| 증상 | 원인 | 앱에서 할 수 있는 것 |
| --- | --- | --- |
| 재부팅 뒤 전화가 안 됨 | VoLTE 설정 초기화 | 1·2단계 다시 적용 |
| 통화 전부터 VoLTE가 `등록 중`/`미등록` | OS·모뎀 업데이트, 망 이동 중 IMS 등록 해제 | **IMS 재등록** (필요하면 모뎀 재시작까지 자동 시도) |
| 통화 중 일정 시간이 지나면 끊김 | 모뎀 IMS 스택과 통신사 망 사이의 동작 차이 (추정) | 없음. 아래 질문 참고 |

Pixel은 국내 통신사 인증을 받은 단말이 아니어서, 모뎀 안의 IMS 설정이 국내 망에 맞춰져 있지 않습니다. 이 영역은 순정 상태에서 앱이 바꿀 수 있는 범위 밖입니다.

### Q. 30분 넘게 통화하면 끊겨요. 어떻게 해야 하나요?
아직 실기기에서 재현하지 못했습니다. 가장 유력한 원인은 **SIP 세션 타이머**입니다(추정). VoLTE 통화는 일정 주기(흔히 1800초 = 30분)마다 "통화가 아직 살아 있다"는 갱신 신호를 주고받는데, 단말과 망의 갱신 방식이 맞지 않으면 그 시점에 망이 통화를 끊습니다. 이 갱신은 모뎀 IMS 스택이 처리하므로 이 앱이 바꾸는 값으로는 조정할 수 없습니다.

지금 할 수 있는 방법:
- 끊기면 다시 거는 것 말고는 순정 상태에서 확실한 해결책이 없습니다. 오래 걸릴 통화는 데이터 기반 음성 통화 앱을 쓰는 것도 방법입니다.
- 제보해 주시면 원인 확인에 큰 도움이 됩니다: 통신사, 통화 시작·끊긴 시각(몇 분 몇 초째인지), 5G 켜짐 여부, 가능하면 끊긴 직후의 버그 리포트(개발자 옵션 → 버그 신고).

### Q. 원래는 부트로더 언락하고 루팅해서 패치하는 거 아닌가요?
맞습니다. 예전부터 쓰던 방식은 **부트로더 언락 → 루팅(Magisk 등) → VoLTE/IMS 모듈 설치**입니다. 이 앱은 그 과정 없이 순정 상태에서 쓸 수 있게 만든 대안입니다. 차이는 다음과 같습니다.

| | 이 앱 (순정) | 부트로더 언락 + 루팅 |
| --- | --- | --- |
| 기기 초기화 | 없음 | **부트로더 언락 시 전체 데이터 초기화** |
| 재부팅 후 | 다시 적용 필요 | 설정 유지 |
| 바꿀 수 있는 범위 | CarrierConfig, APN, 네트워크 유형 | 위 항목 + 모뎀·IMS 쪽 설정까지 (모듈에 따라 다름) |
| 은행·결제·일부 게임 앱 | 영향 없음 | Play Integrity 검사 실패로 막힐 수 있음 |
| OS 업데이트 | 그대로 받으면 됨 | 업데이트마다 다시 루팅·패치 필요 |
| 보증·보안 | 영향 없음 | 기기 보안 수준이 낮아짐 |

통화 중 끊김처럼 모뎀 IMS 쪽이 원인인 문제는 루팅해야만 손댈 수 있는 경우가 있습니다. 다만 그렇다고 반드시 해결되는 것도 아니고 위 단점이 크기 때문에, **재부팅 후 다시 적용하는 것만 감수할 수 있다면 순정 + 이 앱**을 먼저 권합니다. 루팅 방법 자체는 기기 초기화와 보안 위험이 따르므로 이 문서에서 단계별로 안내하지 않습니다.

---

## 빌드 방법

- 요구 사항: **JDK 21**, Android SDK (`compileSdk 37`, Build-Tools `37.0.0`, NDK `30.0.16248370`, CMake `4.1.2`)

```bash
./gradlew testDebugUnitTest assembleDebug
```

빌드된 디버그 APK 경로: `app/build/outputs/apk/debug/app-debug.apk`
