# SubRadar — 隐私政策

**最后更新：** 2026-12-03 · **应用包名：** `io.appfactory.subradar`

> **语言：** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 零银行登录与本地账本优先
订阅雷达（SubRadar）通过 Room SQLite 和 DataStore Preferences 将您的订阅、试用提醒、付款日志、汇率及家庭席位分摊 **100% 本地存储在您的设备上**。SubRadar 绝不索取银行凭据、Plaid 令牌或邮箱收件箱访问权限。

## 2. 零广告与零追踪器
SubRadar 不包含 **任何广告 SDK**、**任何行为分析工具** 或 **任何第三方追踪库**。

## 3. 开源离线模式（`foss` 分支）
开源 `foss` 版本（分发于 F-Droid、IzzyOnDroid 和 GitHub Releases）声明 **零 `INTERNET` 权限**，且不包含任何 Google Play 服务或 Firebase SDK。您的账本与导出文件仅保留在您的设备上。

## 4. 可选云端同步（`play` 分支）
账号登录完全可选。如果您选择在 Google Play 版本中使用 Google 或邮箱/密码登录，您的账本备份和偏好设置将存储在 SubRadar 隔离的 Firebase 租户（`sub-radar-c4yr3`）和独立 Firestore 数据库（`sub-radar`）中您的私人用户 ID 下。您随时可以在 **设置** 中一键退出登录或永久删除云端账号及同步备份。

## 5. 本地存储控制与数据可移植性
您始终对自己的数据拥有完全控制权：
- 直接在应用内将订阅或年度支出汇总导出为 CSV、可打印 PDF 或 **AES-256-GCM 加密保险库** 文件。
- 一键清理缓存的导出文件或清空所有本地订阅。
- 直接在 **设置** 中永久删除您的云端账号。

## 6. 参考性财务估算说明
支出总计、离线货币换算和 What-If 年度省钱模拟均是根据您配置的订阅金额与汇率生成的参考性估算。您需自行妥善保管加密保险库文件的密码及备份。
