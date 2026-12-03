# SubRadar (`io.appfactory.subradar`)

**은행 로그인 없이 오프라인으로 구독, 무료 체험, 정기 청구서를 추적하고 지출 분석을 제공하는 레이더.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SubRadar(서브레이더)는 Kotlin과 Jetpack Compose로 제작된 개인정보 보호 중심의 오픈소스 안드로이드 구독 및 정기 지출 관리 앱으로, 깔끔한 **Swiss Editorial Finance & Mint-Ink Ledger** 인터페이스를 갖추고 있습니다. 은행 계좌 연동이나 금융 기록 업로드 없이 무제한 구독 추적, 무료 체험 전환 전 알림, 오프라인 외화 환산, 연간 절감액 분석을 모두 이용할 수 있습니다.

---

## 개인정보 보호 및 오프라인 보장

- **은행 로그인 제로**: Plaid, 은행 자격 증명 또는 이메일 수신함 스크래핑을 절대 요구하지 않습니다.
- **FOSS 빌드의 인터넷 권한 제로**: `foss` 플레이버는 분석, 충돌 추적기 및 Google Play 서비스 없이 100% 오프라인으로 동작합니다.
- **기기 내 저장**: 구독, 가격 인상 이력, 결제 로그 및 가구 좌석 분담 데이터는 Room SQLite와 DataStore Preferences에 로컬 저장됩니다.

---

## 무료 vs Pro 기능

SubRadar는 **설정** 내에 **`무료 ↔ Pro 미리보기 모드`** 를 내장하여 모든 Pro 인텔리전스 기능을 즉시 테스트할 수 있습니다.

| 기능 | 무료 등급 | Pro (미리보기 모드 지원) |
| :--- | :---: | :---: |
| 무제한 오프라인 구독, 청구서 및 무료 체험 관리 | 지원 | 지원 |
| 월간/연간 정규화 지출 KPI + 카테고리 배분 막대 | 지원 | 지원 |
| 30일 갱신 캘린더 스트립 + 밀어서 결제 기록 | 지원 | 지원 |
| 오프라인 편집 가능한 환율 기반 다중 통화 지원 | 지원 | 지원 |
| 갱신·체험 사전 알림 (`결제 완료`, `24시간 미루기`, `해지 체크리스트`) | 지원 | 지원 |
| Jetpack Glance 홈 화면 위젯 및 앱 바로가기 | 지원 | 지원 |
| 구독 목록 CSV 내보내기 | 지원 | 지원 |
| **What-If 연간 절감 시뮬레이터** (해지 조합 + 연간 전환 계산) | 미리보기 티저 | **전체 지원** |
| **가격 인상 이력 추적기** (누적 인플레이션 `%` 배지) | 요약 개수 | **전체 지원** |
| **가구·공유 요금제 좌석 분담기** (주기별 정산 추적) | — | **전체 지원** |
| **AES-256-GCM 암호화 로컬 금고** + **연간 지출 PDF 및 CSV 리포트** | — | **전체 지원** |

---

## 배포 플레이버 (`foss` vs `play`)

| 플레이버 | 대상 채널 | Firebase / GMS / 클라우드 동기화 | 재현 가능한 빌드 |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid, IzzyOnDroid, GitHub Releases | 없음 (100% 오픈소스 및 오프라인) | `dependenciesInfo` 제거 |
| `play` | Google Play | 선택적 Google/이메일 로그인, 클라우드 백업 및 동기화 (`maani-apps` 프로젝트, `sub-radar-c4yr3` 테넌트, `sub-radar` Firestore DB), 미구성 시 로컬 미리보기 폴백 | R8 릴리스 난독화 |

---

## 소스에서 빌드하기

```bash
# 포맷 검사, 정적 분석 및 단위/Robolectric 테스트 실행
./gradlew spotlessCheck detekt testFossDebugUnitTest

# 100% 오픈소스 디버그 또는 릴리스 APK 빌드
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# Google Play 릴리스 APK/AAB 빌드
./gradlew assemblePlayRelease
```

---

## 아키텍처 하이라이트

- **순수 Kotlin 도메인 엔진** (`domain/engine/`): `RecurrenceEngine` (월별 기준일 오차 없는 계산 및 사용자 지정 N일 주기), `CurrencyNormalizer`, `BurnRateAnalyzer`, `SavingsSimulatorEngine`, `PriceHikeAnalyzer`, `SeatSplitterEngine`, `RenewalAlertPlanner`, `VaultCryptoEngine` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`), `BackupReportFormatter`.
- **네이티브 안드로이드 기능**:
  - `SubRadarWidget` (7일 갱신 및 체험 알림용 Jetpack Glance 위젯)
  - `RenewalNotificationHelper` + `RenewalActionReceiver` (`결제 완료` / `24시간 미루기` / `해지 체크리스트`)
  - 정적 런처 바로가기 (`shortcuts.xml`: **무료 체험 추가** 및 **구독 추가**)

[Apache License 2.0](../../LICENSE)에 따라 라이선스가 부여됩니다.
