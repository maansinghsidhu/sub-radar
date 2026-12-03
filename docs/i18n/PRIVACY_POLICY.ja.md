# SubRadar — プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージID:** `io.appfactory.subradar`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 銀行ログイン不要・ローカル台帳優先
SubRadarは、サブスクリプション、トライアル通知、支払い記録、為替レート、割り勘データをRoom SQLiteおよびDataStore Preferencesにより **100%端末内にローカル保存** します。銀行口座の認証情報、Plaidトークン、メール受信トレイへのアクセスを求めることは一切ありません。

## 2. 広告ゼロ・トラッカーゼロ
SubRadarには **広告SDK**、**行動分析ツール**、**サードパーティ製トラッキングライブラリ** は一切含まれていません。

## 3. オープンソース・オフラインモード (`foss` フレーバー)
オープンソース版の `foss` ビルド（F-Droid、IzzyOnDroid、GitHub Releasesで配布）は **`INTERNET` 権限を一切宣言せず**、Google Play ServicesやFirebase SDKを含みません。台帳データおよびエクスポートファイルは端末内にのみ保存されます。

## 4. 任意のクラウド同期 (`play` フレーバー)
アカウントへのログインは完全に任意です。Google Play版でGoogleまたはメール/パスワードでのログインを選択した場合のみ、台帳のバックアップと設定がSubRadarの分離されたFirebaseテナント (`sub-radar-c4yr3`) および専用Firestoreデータベース (`sub-radar`) に保存されます。**設定** からいつでもワンタップでログアウト、またはクラウドアカウントと同期データを完全に削除できます。

## 5. ローカル保存の管理とデータポータビリティ
データは常に利用者ご自身で完全に管理できます:
- アプリ内から直接、サブスク一覧や年間支出サマリーをCSV、印刷可能なPDF、または **AES-256-GCM 暗号化保管庫** ファイルとしてエクスポートできます。
- キャッシュされたエクスポートファイルの削除や、ローカルデータの全消去もワンタップで行えます。
- クラウドアカウントの完全削除は **設定** 内で直接実行できます。

## 6. 参考値としての財務試算について
支出合計、オフライン通貨換算、年間節約シミュレーションは、入力された金額と為替レートに基づく参考値です。暗号化保管庫ファイルのパスワードおよびローカルバックアップの管理は利用者ご自身の責任となります。
