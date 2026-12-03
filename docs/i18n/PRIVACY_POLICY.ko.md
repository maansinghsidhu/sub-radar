# SubRadar — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.subradar`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 은행 로그인 없음 및 기기 내 원장 우선
SubRadar는 구독, 무료 체험 알림, 결제 로그, 환율 및 가구 좌석 분담 데이터를 Room SQLite와 DataStore Preferences를 통해 **100% 기기 내에 로컬로 저장**합니다. SubRadar는 은행 자격 증명, Plaid 토큰 또는 이메일 수신함 접근 권한을 절대 요구하지 않습니다.

## 2. 광고 제로 및 추적기 제로
SubRadar에는 **광고 SDK**, **행동 분석 도구**, **타사 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 플레이버)
오픈소스 `foss` 빌드(F-Droid, IzzyOnDroid, GitHub Releases 배포)는 **`INTERNET` 권한을 전혀 선언하지 않으며** Google Play 서비스나 Firebase SDK가 포함되어 있지 않습니다. 원장과 내보내기 파일은 오직 기기 내에만 보관됩니다.

## 4. 선택적 클라우드 동기화 (`play` 플레이버)
계정 로그인은 전적으로 선택 사항입니다. Google Play 버전에서 Google 또는 이메일/비밀번호로 로그인을 선택하면, 원장 백업과 설정이 격리된 SubRadar Firebase 테넌트(`sub-radar-c4yr3`) 및 전용 Firestore 데이터베이스(`sub-radar`)의 비공개 사용자 ID 아래에 동기화됩니다. **설정**에서 언제든지 한 번의 탭으로 로그아웃하거나 클라우드 계정과 동기화된 백업을 영구 삭제할 수 있습니다.

## 5. 로컬 저장소 제어 및 데이터 이동성
언제든 데이터에 대한 완전한 제어권을 가집니다:
- 앱에서 직접 구독 목록이나 연간 지출 요약을 CSV, 인쇄용 PDF 또는 **AES-256-GCM 암호화 금고** 파일로 내보낼 수 있습니다.
- 캐시된 내보내기 파일을 비우거나 모든 로컬 구독을 한 번에 삭제할 수 있습니다.
- **설정** 내부에서 클라우드 계정을 직접 영구 삭제할 수 있습니다.

## 6. 참고용 금융 추정치 안내
지출 합계, 오프라인 환율 변환 및 What-If 연간 절감 시뮬레이션은 사용자가 설정한 구독 금액과 환율에 기반한 참고용 추정치입니다. 암호화 금고 파일의 비밀번호 및 백업 보관 책임은 사용자에게 있습니다.
