# SubRadar (`io.appfactory.subradar`)

**无需银行登录的离线订阅、免费试用与周期账单雷达，自带支出分析。**

> **语言：** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

订阅雷达（SubRadar）是一款开源、隐私优先的 Android 订阅追踪与周期账单管理应用，采用 Kotlin 与 Jetpack Compose 构建，拥有清晰的 **Swiss Editorial Finance & Mint-Ink Ledger** 界面。无需绑定银行账户或上传财务记录，即可追踪无限订阅、在免费试用到期扣费前及时预警、离线换算外币并测算年度节省金额。

---

## 隐私与离线保证

- **零银行登录**：绝不索取 Plaid、银行凭据或邮箱收件箱读取权限。
- **FOSS 版零网络权限**：`foss` 分支 100% 离线运行，无分析统计、无崩溃追踪、无 Google Play 服务。
- **设备本地持久化**：订阅记录、涨价历史、付款日志与家庭席位分摊全部本地存储在 Room SQLite 和 DataStore Preferences 中。

---

## 免费版 vs Pro 功能

订阅雷达在 **设置** 中内置 **`免费版 ↔ Pro 预览模式`**，可随时一键体验全部 Pro 智能功能。

| 功能 | 免费版 | Pro（可通过预览模式体验） |
| :--- | :---: | :---: |
| 无限量离线订阅、账单与免费试用管理 | 支持 | 支持 |
| 月度与年度标准化支出 KPI + 分类占比条 | 支持 | 支持 |
| 30 天动态续费日历条 + 滑动记录付款 | 支持 | 支持 |
| 多币种支持与可编辑离线汇率 | 支持 | 支持 |
| 续费与试用前提醒（`标记已付`、`推迟 24 小时`、`退订清单`） | 支持 | 支持 |
| Jetpack Glance 桌面小组件与应用快捷方式 | 支持 | 支持 |
| 订阅 CSV 导出 | 支持 | 支持 |
| **What-If 年度省钱模拟器**（退订组合 + 转年付计算） | 预览提示 | **完整功能** |
| **涨价历史追踪器**（累计通胀 `%` 徽章） | 统计数量 | **完整功能** |
| **家庭与共享方案席位分摊**（按周期结算跟踪） | — | **完整功能** |
| **AES-256-GCM 加密本地保险库** + **年度支出 PDF & CSV 报告** | — | **完整功能** |

---

## 分发分支 (`foss` vs `play`)

| 分支 | 目标渠道 | Firebase / GMS / 云同步 | 可复现构建 |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid、IzzyOnDroid、GitHub Releases | 无（100% 开源且完全离线） | 已剥离 `dependenciesInfo` |
| `play` | Google Play | 可选 Google/邮箱登录、云备份与同步（连接 `maani-apps` Firebase、`sub-radar-c4yr3` 租户、`sub-radar` Firestore），未配置时自动回退至本地预览 | R8 发布混淆压缩 |

---

## 从源码构建

```bash
# 运行代码格式化检查、静态分析以及单元测试/Robolectric 测试
./gradlew spotlessCheck detekt testFossDebugUnitTest

# 构建 100% 开源的调试或发布 APK
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# 构建 Google Play 发布 APK/AAB
./gradlew assemblePlayRelease
```

---

## 架构亮点

- **纯 Kotlin 领域引擎** (`domain/engine/`): `RecurrenceEngine`（保持每月锚定日期不漂移、支持自定义 N 天周期）、`CurrencyNormalizer`、`BurnRateAnalyzer`、`SavingsSimulatorEngine`、`PriceHikeAnalyzer`、`SeatSplitterEngine`、`RenewalAlertPlanner`、`VaultCryptoEngine`（`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`）及 `BackupReportFormatter`。
- **原生 Android 特性**：
  - `SubRadarWidget`（Jetpack Glance 未来 7 天续费与试用预警）
  - `RenewalNotificationHelper` + `RenewalActionReceiver`（`标记已付` / `推迟 24 小时` / `退订清单`）
  - 静态启动器快捷方式（`shortcuts.xml`：**添加免费试用** 和 **添加订阅项目**）

基于 [Apache License 2.0](../../LICENSE) 开源许可发布。
