# SubRadar (`io.appfactory.subradar`)

**銀行ログイン不要・完全オフラインで動作するサブスクリプション、無料トライアル、定期支払いの管理レーダー（支出分析付き）。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SubRadar（サブレーダー）は、KotlinとJetpack Composeで構築された、プライバシー重視のオープンソースAndroidサブスク・固定費管理アプリです。洗練された **Swiss Editorial Finance & Mint-Ink Ledger** デザインを採用し、銀行口座を連携したり財務データをアップロードしたりすることなく、無制限のサブスク管理、無料トライアルの本契約移行前アラート、オフライン外貨換算、年間節約シミュレーションを行えます。

---

## プライバシーとオフライン保証

- **銀行ログイン不要**: 金融機関の認証情報、Plaidトークン、メール受信トレイへのアクセスを一切求めません。
- **FOSS版のインターネット権限ゼロ**: `foss` フレーバーは解析SDK・クラッシュトラッカー・Google Play Servicesを含まず、100%オフラインで動作します。
- **端末内保存**: サブスク、値上げ履歴、支払記録、割り勘データはすべてRoom SQLiteとDataStore Preferencesにローカル保存されます。

---

## 無料版 vs Pro版の機能

SubRadarの **設定** 画面には **`無料 ↔ Pro プレビュー切替`** が組み込まれており、すべてのPro機能を即座に試すことができます。

| 機能 | 無料プラン | Pro（プレビュー対応） |
| :--- | :---: | :---: |
| 無制限のオフライン・サブスク、請求、無料トライアル管理 | 対応 | 対応 |
| 月間・年間支出KPI + カテゴリー配分バー | 対応 | 対応 |
| 30日間更新カレンダーバー + スワイプで支払記録 | 対応 | 対応 |
| 編集可能なオフライン為替レートによる多通貨対応 | 対応 | 対応 |
| 更新・トライアル事前通知 (`支払済` / `24時間延期` / `解約チェックリスト`) | 対応 | 対応 |
| Jetpack Glance ホームウィジェット & アプリアイコンショートカット | 対応 | 対応 |
| サブスク一覧のCSVエクスポート | 対応 | 対応 |
| **What-If 年間節約シミュレーター**（解約組み合わせ + 年払い切替計算） | プレビュー | **フル機能** |
| **値上げ履歴トラッカー**（累計インフレ率 `%` バッジ表示） | 件数のみ | **フル機能** |
| **家族・共有プランの割り勘管理**（サイクル精算ステータス管理） | — | **フル機能** |
| **AES-256-GCM 暗号化ローカル保管庫** + **年次PDF・CSVレポート** | — | **フル機能** |

---

## 配布フレーバー (`foss` vs `play`)

| フレーバー | 配布チャネル | Firebase / GMS / クラウド同期 | 再現可能ビルド |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid, IzzyOnDroid, GitHub Releases | なし（100%オープンソース & オフライン） | `dependenciesInfo` 除外 |
| `play` | Google Play | 任意のGoogle/メールログイン、クラウドバックアップ・同期（Firebase `maani-apps`、テナント `sub-radar-c4yr3`、Firestore `sub-radar`）、未構成時は自動でローカルプレビューにフォールバック | R8 リリース難読化・最適化 |

---

## ソースからのビルド

```bash
# フォーマット確認、静的解析、ユニット/Robolectricテストを実行
./gradlew spotlessCheck detekt testFossDebugUnitTest

# 100%オープンソースのデバッグ / リリースAPKをビルド
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# Google Play用リリースAPK/AABをビルド
./gradlew assemblePlayRelease
```

---

## アーキテクチャの特徴

- **純粋Kotlinドメインエンジン** (`domain/engine/`): `RecurrenceEngine`（日付ズレのない月次アンカー日維持・カスタムN日周期）、`CurrencyNormalizer`、`BurnRateAnalyzer`、`SavingsSimulatorEngine`、`PriceHikeAnalyzer`、`SeatSplitterEngine`、`RenewalAlertPlanner`、`VaultCryptoEngine` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`)、`BackupReportFormatter`。
- **Androidネイティブ機能**:
  - `SubRadarWidget`（7日間の更新とトライアル通知を表示するJetpack Glanceウィジェット）
  - `RenewalNotificationHelper` + `RenewalActionReceiver`（`支払済` / `24時間延期` / `解約チェックリスト`）
  - 静的ランチャーショートカット (`shortcuts.xml`: **無料トライアルを追加** / **サブスクリプションを追加**)

[Apache License 2.0](../../LICENSE) の下でライセンスされています。
